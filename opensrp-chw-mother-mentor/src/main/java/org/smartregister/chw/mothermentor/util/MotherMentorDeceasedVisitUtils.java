package org.smartregister.chw.mothermentor.util;

import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.*;

import android.content.Context;

import net.zetetic.database.sqlcipher.SQLiteDatabase;

import org.apache.commons.lang3.StringUtils;
import org.joda.time.LocalDate;
import org.joda.time.format.ISODateTimeFormat;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.smartregister.chw.mothermentor.MotherMentorLibrary;
import org.smartregister.chw.mothermentor.R;
import org.smartregister.chw.mothermentor.dao.MotherMentorChildEidDao;
import org.smartregister.chw.mothermentor.dao.MotherMentorMotherVisitDao;
import org.smartregister.chw.mothermentor.domain.Visit;
import org.smartregister.chw.mothermentor.repository.MotherMentorMotherCascadeRepository;

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Reads the coded death outcomes shared by maternal and category-specific visits. */
public final class MotherMentorDeceasedVisitUtils {
    private MotherMentorDeceasedVisitUtils() {}

    public static LocalDate earliestDeathDate(String personId, String rawDob,
            MotherMentorFollowUpType type, LocalDate visitDay) {
        LocalDate birth = MotherMentorHeiSchedule.parseBirthDate(rawDob);
        if (StringUtils.isBlank(personId)) return birth;
        SQLiteDatabase db = MotherMentorLibrary.getInstance().getRepository().getReadableDatabase();
        LocalDate enrolled;
        if (type == MotherMentorFollowUpType.CHILD_EID) {
            enrolled = MotherMentorChildEidDao.latestEnrollment(db, personId, visitDay).day();
            if (enrolled == null) enrolled = MotherMentorMotherCascadeRepository.enrollmentDay(db, personId, type);
        } else if (type != null) {
            enrolled = MotherMentorMotherCascadeRepository.enrollmentDay(db, personId, type);
        } else {
            long enrollmentTime = MotherMentorMotherVisitDao.getContext(db, personId).getEnrollmentTime();
            enrolled = enrollmentTime > 0 ? new LocalDate(enrollmentTime)
                    : MotherMentorHeiSchedule.parseDate(MotherMentorChildEidDao.motherEnrollment(db, personId)
                            .get(ENROLLMENT_DATE));
        }
        return laterDate(birth, enrolled);
    }

    public static LocalDate laterDate(LocalDate first, LocalDate second) {
        return first == null || second != null && second.isAfter(first) ? second : first;
    }

    public static boolean validDeathDate(String answer, LocalDate earliest, LocalDate visitDay) {
        LocalDate date = deathDay(answer);
        return date != null && visitDay != null && !date.isAfter(visitDay)
                && (earliest == null || !date.isBefore(earliest));
    }

    public static LocalDate deathDay(String answer) {
        return MotherMentorHeiSchedule.parseBirthDate(answer);
    }

    public static void setDateBounds(Context context, JSONObject form, String key,
            LocalDate earliest, LocalDate latest) throws JSONException {
        JSONObject field = MotherMentorMotherChildUtils.field(form, key);
        if (field == null || latest == null) return;
        String max = latest.toString("dd-MM-yyyy");
        field.put("max_date", max);
        JSONArray constraints = new JSONArray();
        if (context != null) {
            constraints.put(dateConstraint("lessThanEqualTo", max,
                    context.getString(R.string.mothermentor_death_date_after_visit)));
        }
        if (earliest != null) {
            String min = earliest.toString("dd-MM-yyyy");
            if (!earliest.isAfter(latest)) field.put("min_date", min);
            if (context != null) constraints.put(dateConstraint("greaterThanEqualTo", min,
                    context.getString(R.string.mothermentor_death_date_before_eligibility)));
        }
        if (constraints.length() > 0) field.put("constraints", constraints);
    }

    private static JSONObject dateConstraint(String comparator, String bound, String message) throws JSONException {
        return new JSONObject().put("type", "date").put("err", message)
                .put("ex", comparator + "(., \"" + bound + "\")");
    }

    public static boolean isDeceased(String json) {
        try {
            JSONObject event = new JSONObject(json);
            if (event.optBoolean("voided")) return false;
            return isClientDeath(MotherMentorVisitCompletion.observationValues(event.optJSONArray("obs")),
                    event.optString("eventType"));
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean isClientDeath(Map<String, String> values, String eventType) {
        if (values.containsKey(DBConstants.KEY.ATTENDANCE_TYPE)) {
            return "repeat".equals(values.get(DBConstants.KEY.ATTENDANCE_TYPE))
                    && "not_found".equals(values.get(DBConstants.KEY.FOLLOW_UP_STATUS))
                    && "deceased".equals(values.get(DBConstants.KEY.MAMA_NOT_FOUND_REASON));
        }
        return "deceased".equalsIgnoreCase(values.get(DBConstants.KEY.FOLLOW_UP_STATUS))
                || (MotherMentorFollowUpType.CHILD_EID.getEventType().equals(eventType)
                        && MotherMentorChildEidStatusUtils.isDeath(values)
                        && deathDay(values.get(MAMA_TAREHE_MTOTO_ALIFARIKI)) != null)
                || (MotherMentorFollowUpType.MOTHER_IIT.getEventType().equals(eventType)
                        && "not_found".equals(values.get(FOLLOW_UP_STATUS))
                        && "deceased".equals(values.get(IIT_NOT_FOUND_REASON)))
                || "deceased".equalsIgnoreCase(values.get(DBConstants.KEY.IIT_TRACING_OUTCOME))
                || "client_deceased".equalsIgnoreCase(
                        values.get(DBConstants.KEY.FOLLOW_UP_OUTCOME))
                || ("PARTNER".equals(values.get(DBConstants.KEY.FOLLOW_UP_CATEGORY))
                        && MotherMentorPartnerFollowUpVisitUtils.isWorkflowDeath(values));
    }

    public static boolean isSameDayDeathVisit(Visit visit, LocalDate today) {
        if (visit == null || !Boolean.TRUE.equals(visit.getProcessed())
                || !today.equals(MotherMentorMotherVisitDao.getServiceDate(visit))) return false;
        JSONObject event = MotherMentorChildEidDao.json(visit);
        Map<String, String> values = MotherMentorVisitCompletion.observationValues(event.optJSONArray("obs"));
        if (isDeceased(visit.getJson())) return true;
        return Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES.equals(visit.getVisitType())
                && hasMaternalChildDeath(values);
    }

    public static boolean hasMaternalChildDeath(Map<String, String> values) {
        if ("deceased".equals(values.get(MAMA_CHILD_STATUS))) return true;
        for (int number = 1; number <= MotherMentorDeliveryChildren.MAX_COUNT; number++) {
            if ("deceased".equals(values.get(MotherMentorDeliveryChildren.observationKey(number, MAMA_CHILD_STATUS)))) {
                return true;
            }
        }
        return false;
    }

    public static boolean retainsDeathOutcomes(String originalJson, Map<String, String> staged) {
        try {
            JSONObject event = new JSONObject(originalJson);
            String type = event.optString("eventType");
            Map<String, String> original = MotherMentorVisitCompletion.observationValues(event.optJSONArray("obs"));
            if (isDeceased(originalJson) && !isClientDeath(staged, type)
                    && !(MotherMentorFollowUpType.PARTNER.getEventType().equals(type)
                            && "not_found".equals(staged.get(FOLLOW_UP_STATUS))
                            && "deceased".equals(staged.get(PARTNER_NOT_FOUND_REASON)))) return false;
            if (!Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES.equals(type)) return true;
            for (int number = 1; number <= MotherMentorDeliveryChildren.MAX_COUNT; number++) {
                Map<String, String> previousChild = MotherMentorDeliveryChildren.childVisit(original, number);
                if (!"deceased".equals(previousChild.get(MAMA_CHILD_STATUS))) continue;
                Map<String, String> child = MotherMentorDeliveryChildren.childVisit(staged, number);
                if (!"deceased".equals(child.get(MAMA_CHILD_STATUS))
                        || !java.util.Objects.equals(previousChild.get(MotherMentorDeliveryChildren.LINK),
                                child.get(MotherMentorDeliveryChildren.LINK))) return false;
            }
            return true;
        } catch (JSONException e) {
            return false;
        }
    }

    /** Maternal assessments record the child's death on the mother's event. */
    public static Map<String, LocalDate> linkedChildDeaths(SQLiteDatabase db, String motherId,
            Map<String, String> values, LocalDate serviceDay) {
        Map<String, LocalDate> deaths = new LinkedHashMap<>();
        boolean sectioned = MotherMentorDeliveryChildren.hasSections(values);
        List<String> visited = sectioned
                ? Arrays.asList(values.getOrDefault(MotherMentorDeliveryChildren.VISITED, "").split(","))
                : Collections.singletonList("1");
        for (int number = 1; number <= (sectioned ? MotherMentorDeliveryChildren.MAX_COUNT : 1); number++) {
            if (!visited.contains(Integer.toString(number))) continue;
            Map<String, String> child = MotherMentorDeliveryChildren.childVisit(values, number);
            LocalDate date = maternalChildDeathDate(child, serviceDay);
            if (date == null) continue;

            LocalDate dob = MotherMentorMotherChildUtils.birth(child);
            Set<String> matches = MotherMentorChildEidDao.childrenBornOn(db, motherId, dob);
            String explicitLink = child.get(MotherMentorDeliveryChildren.LINK);
            if (StringUtils.isNotBlank(explicitLink)) {
                if (matches.contains(explicitLink)) deaths.putIfAbsent(explicitLink, date);
            } else if (matches.size() == 1
                    && (!sectioned || number == 1 && MotherMentorDeliveryChildren.count(values) <= 1)) {
                deaths.putIfAbsent(matches.iterator().next(), date);
            }
        }
        return deaths;
    }

    public static LocalDate maternalChildDeathDate(Map<String, String> child, LocalDate serviceDay) {
        if (!"deceased".equals(child.get(MAMA_CHILD_STATUS))
                || !MotherMentorMotherChildUtils.applies(child)
                || !MotherMentorMotherChildUtils.isRoutineAssessmentComplete(child, serviceDay, false)) {
            return null;
        }
        return MotherMentorHeiSchedule.parseDate(child.get(MAMA_TAREHE_MTOTO_ALIFARIKI));
    }

    public static Date getRecordedDate(String json, String visitTimestamp) {
        try {
            JSONObject event = new JSONObject(json);
            Map<String, String> values = MotherMentorVisitCompletion.observationValues(
                    event.optJSONArray("obs"));
            if (MotherMentorFollowUpType.CHILD_EID.getEventType().equals(event.optString("eventType"))
                    && MotherMentorChildEidStatusUtils.isDeath(values)) {
                LocalDate childDay = deathDay(values.get(MAMA_TAREHE_MTOTO_ALIFARIKI));
                if (childDay != null) return childDay.toDate();
            }
            LocalDate entered = deathDay(values.get(MOTHERMENTOR_DEATH_DATE));
            if (entered != null) return entered.toDate();
            for (String key : new String[] {DOD, DATE_DIED}) {
                Date date = parseDate(values.get(key));
                if (date != null) return date;
            }
        } catch (Exception e) {
            // Historical visits can still supply their service timestamp.
        }
        return getServiceDate(json, visitTimestamp);
    }

    public static Date getServiceDate(String json, String visitTimestamp) {
        try {
            JSONObject event = new JSONObject(json);
            Map<String, String> values = MotherMentorVisitCompletion.observationValues(event.optJSONArray("obs"));
            Date visitDay = parseDate(values.get(MOTHERMENTOR_VISIT_DATE));
            if (visitDay != null) return visitDay;
            Object eventDate = event.opt(DBConstants.KEY.EVENT_DATE_TIMESTAMP);
            if (eventDate instanceof Number) return new Date(((Number) eventDate).longValue());
            Date date = parseDate(event.optString(DBConstants.KEY.EVENT_DATE_TIMESTAMP));
            if (date != null) return date;
        } catch (Exception e) {
            // An older persisted visit can still supply its own service timestamp.
        }
        try {
            return visitTimestamp == null ? null : new Date(Long.parseLong(visitTimestamp));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static Date parseDate(String value) {
        if (value == null || value.trim().isEmpty()) return null;
        for (String pattern : new String[] {"dd-MM-yyyy", "yyyy-MM-dd"}) {
            SimpleDateFormat format = new SimpleDateFormat(pattern, Locale.ENGLISH);
            format.setLenient(false);
            ParsePosition position = new ParsePosition(0);
            Date date = format.parse(value, position);
            if (date != null && position.getIndex() == value.length()) return date;
        }
        if (!value.matches("^\\d{4}-\\d{2}-\\d{2}T.+$")) return null;
        try {
            // The recorded calendar date must survive offsets near midnight. The host
            // formats this Date in its own timezone when creating the shared death event.
            return ISODateTimeFormat.dateOptionalTimeParser()
                    .withOffsetParsed()
                    .parseDateTime(value)
                    .toLocalDate()
                    .toDate();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
