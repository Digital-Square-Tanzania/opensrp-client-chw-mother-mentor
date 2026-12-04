package org.smartregister.chw.mothermentor.dao;

import android.database.Cursor;

import net.zetetic.database.sqlcipher.SQLiteDatabase;

import org.apache.commons.lang3.StringUtils;
import org.smartregister.chw.mothermentor.MotherMentorLibrary;
import org.smartregister.chw.mothermentor.util.Constants;

import java.util.Date;

/** Resolves the applicable Mother Mentor profile from the current local enrollment data. */
public final class MotherMentorAllClientsDao {
    public enum Enrollment {
        MOTHER,
        MOTHER_IIT,
        PARTNER,
        CHILD_EID,
        NONE
    }

    private static final String MOTHER = Constants.TABLES.MOTHERMENTOR_ENROLLMENT;
    private static final String IIT = Constants.TABLES.MOTHERMENTOR_ENROLL_IIT;
    private static final String PARTNER = Constants.TABLES.MOTHERMENTOR_ENROLL_PARTNER;
    private static final String CHILD_EID = Constants.TABLES.MOTHERMENTOR_ENROLL_CHILD_EID;
    private static final String QUERY = applicableEnrollmentQuery(null);
    private static final String QUERY_WITHOUT_PARTNER = applicableEnrollmentQuery(null, false);

    private MotherMentorAllClientsDao() {}

    public static Enrollment findApplicableEnrollment(String baseEntityId) {
        if (StringUtils.isBlank(baseEntityId)) return Enrollment.NONE;
        SQLiteDatabase database = MotherMentorLibrary.getInstance().getRepository().getReadableDatabase();
        Enrollment enrollment = find(database, baseEntityId, QUERY);
        // A finalized closure can sync before the Partner enrollment summary is rebuilt.
        if (enrollment == Enrollment.PARTNER
                && !MotherMentorPartnerFollowUpDao.getContext(baseEntityId, null, null).isActive()) {
            return find(database, baseEntityId, QUERY_WITHOUT_PARTNER);
        }
        return enrollment;
    }

    private static Enrollment find(SQLiteDatabase database, String baseEntityId, String query) {
        try (Cursor cursor = database.rawQuery(query, new String[]{baseEntityId})) {
            return cursor.moveToFirst() ? Enrollment.valueOf(cursor.getString(0)) : Enrollment.NONE;
        }
    }

    static String applicableEnrollmentQuery(Date serviceDate) {
        return applicableEnrollmentQuery(serviceDate, true);
    }

    private static String applicableEnrollmentQuery(Date serviceDate, boolean includePartner) {
        String partnerCondition = serviceDate == null
                ? MotherMentorPartnerFollowUpDao.activeEnrollmentCondition(PARTNER)
                : MotherMentorPartnerFollowUpDao.activeEnrollmentCondition(PARTNER, serviceDate);
        String motherCondition = MotherMentorDao.getActiveClientCondition(MOTHER)
                + " AND (" + MOTHER + ".status IS NULL OR " + MOTHER + ".status = 'client')"
                + " AND (" + MOTHER + ".screening_status IS NULL OR "
                + MOTHER + ".screening_status <> '-')";
        // The primary card precedes follow-up cards. The follow-up order matches All Clients.
        return "WITH selected_client(id) AS (VALUES (?)) SELECT CASE"
                + whenEnrolled(MOTHER, motherCondition, Enrollment.MOTHER)
                + whenEnrolled(IIT, MotherMentorIitFollowUpDao.registerCondition(false),
                        Enrollment.MOTHER_IIT)
                + (includePartner ? whenEnrolled(PARTNER, partnerCondition, Enrollment.PARTNER) : "")
                + whenEnrolled(CHILD_EID, MotherMentorDao.getActiveClientCondition(CHILD_EID),
                        Enrollment.CHILD_EID)
                + " ELSE '" + Enrollment.NONE + "' END FROM selected_client";
    }

    private static String whenEnrolled(String table, String condition, Enrollment enrollment) {
        return " WHEN EXISTS (SELECT 1 FROM " + table + " WHERE " + table
                + ".base_entity_id = selected_client.id AND " + condition + ") THEN '" + enrollment + "'";
    }
}
