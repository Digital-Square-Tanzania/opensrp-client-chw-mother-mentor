package org.smartregister.chw.mothermentor.util;

import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.FOLLOW_UP_MOVED_AREA;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.FOLLOW_UP_STATUS;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.PARTNER_ARRIVED_AT_FACILITY;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.PARTNER_FACILITY_AGREEMENT;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.PARTNER_FOLLOW_UP_PHASE;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.PARTNER_FOLLOW_UP_SCHEMA;
import static org.smartregister.chw.mothermentor.util.MotherMentorPartnerFollowUpVisitUtils.REFERRAL_SCHEMA;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.PARTNER_HEPATITIS_B_RESULT;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.PARTNER_HEPATITIS_B_TESTED;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.PARTNER_HIV_RESULT;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.PARTNER_HIV_TESTED;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.PARTNER_NOT_FOUND_REASON;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.PARTNER_SYPHILIS_RESULT;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.PARTNER_SYPHILIS_TESTED;

import org.apache.commons.lang3.StringUtils;
import org.joda.time.LocalDate;

import java.util.Map;

/** Closure and consecutive-visit counters for one partner linkage. */
public final class MotherMentorPartnerClosure {
    public static final String ACTIVE = "active";
    public static final String ATTENDED = "attended";
    public static final String ATTENDED_TESTED = "attended_tested";
    public static final String DECEASED = "deceased";
    public static final String MOVED = "moved";
    public static final String TRANSFERRED_FACILITY = "transferred_facility";
    public static final String REFUSED_3 = "refused_3";
    public static final String NOT_ATTENDED_3 = "not_attended_3";
    public static final String TRAVELLED_3 = "travelled_3";
    public static final String OTHER_3 = "other_3";
    public static final String LOST_TO_FOLLOW_UP = "lost_to_follow_up";
    public static final String LEGACY_COMPLETED = "completed";

    private final String status;
    private final String closedDate;
    private final String nextPhase;
    private final String movedArea;
    private final int refusedCount;
    private final int nonAttendanceCount;
    private final int travelledCount;
    private final int otherCount;
    private final int notFoundCount;
    private final MotherMentorStrikeRun strikeRun;

    private MotherMentorPartnerClosure(String status, String closedDate, String nextPhase, String movedArea, int refusedCount,
            int nonAttendanceCount, int travelledCount, int otherCount, int notFoundCount,
            MotherMentorStrikeRun strikeRun) {
        this.status = status;
        this.closedDate = closedDate;
        this.nextPhase = nextPhase;
        this.movedArea = movedArea;
        this.refusedCount = refusedCount;
        this.nonAttendanceCount = nonAttendanceCount;
        this.travelledCount = travelledCount;
        this.otherCount = otherCount;
        this.notFoundCount = notFoundCount;
        this.strikeRun = strikeRun;
    }

    public static MotherMentorPartnerClosure active() {
        return new MotherMentorPartnerClosure(ACTIVE, "", MotherMentorPartnerFollowUpVisitUtils.TRACING, "", 0, 0, 0, 0, 0, MotherMentorStrikeRun.EMPTY);
    }

    /** Preserve a linkage closed by the earlier attended, but not tested, workflow. */
    public static MotherMentorPartnerClosure legacyCompleted(String date) {
        return new MotherMentorPartnerClosure(LEGACY_COMPLETED, date, "", "", 0, 0, 0, 0, 0, MotherMentorStrikeRun.EMPTY);
    }

    /** Apply a finalized, valid visit; the caller orders and deduplicates the linkage's visits. */
    public MotherMentorPartnerClosure advance(Map<String, String> values, String serviceDateIso) {
        return advance(values, serviceDateIso, "");
    }

    public MotherMentorPartnerClosure advance(Map<String, String> values, String serviceDateIso,
            String recordedLegacyReason) {
        if (isClosed()) return this;
        boolean tracing = "tracing".equals(values.get(PARTNER_FOLLOW_UP_PHASE));
        boolean attendance = "attendance".equals(values.get(PARTNER_FOLLOW_UP_PHASE));
        boolean referralSchema = REFERRAL_SCHEMA.equals(values.get(PARTNER_FOLLOW_UP_SCHEMA));
        boolean found = tracing && "found".equals(values.get(FOLLOW_UP_STATUS));
        boolean notFound = (tracing || (attendance && referralSchema))
                && "not_found".equals(values.get(FOLLOW_UP_STATUS));
        String agreement = found ? values.get(PARTNER_FACILITY_AGREEMENT) : "";
        String reason = notFound ? values.get(PARTNER_NOT_FOUND_REASON) : "";
        String attended = attendance && !notFound ? values.get(PARTNER_ARRIVED_AT_FACILITY) : "";
        boolean referral = MotherMentorPartnerFollowUpVisitUtils.REFERRAL.equals(
                values.get(PARTNER_FOLLOW_UP_PHASE));
        if (!(referral && MotherMentorPartnerFollowUpVisitUtils.hasReferralAnswer(values))
                && !(found && matches(agreement, "agreed", "refused"))
                && !(notFound && (isImmediateNotFoundReason(reason)
                        || matches(reason, "travelled", "other")))
                && !(attendance && matches(attended, "yes", "no"))) return this;

        int refused = "refused".equals(agreement) ? refusedCount + 1 : 0;
        int nonAttendance = "no".equals(attended) ? nonAttendanceCount + 1 : 0;
        int travelled = "travelled".equals(reason) ? travelledCount + 1 : 0;
        int other = "other".equals(reason) ? otherCount + 1 : 0;
        int missing = notFound ? notFoundCount + 1 : 0;
        LocalDate day = MotherMentorStrikeRun.isoDate(serviceDateIso);
        String strike = refused > 0 ? REFUSED_3 : nonAttendance > 0 ? NOT_ATTENDED_3
                : notFound && !isImmediateNotFoundReason(reason) ? LOST_TO_FOLLOW_UP : null;
        MotherMentorStrikeRun nextRun = strikeRun.advance(strike, day);
        String nextStatus = ACTIVE;
        if ("yes".equals(attended) && referralSchema) {
            nextStatus = ATTENDED;
        } else if ("yes".equals(attended) && hasTestResult(values)) {
            nextStatus = ATTENDED_TESTED;
        } else if (isImmediateNotFoundReason(reason)) {
            nextStatus = reason;
        } else if ((refused >= 3 && REFUSED_3.equals(recordedLegacyReason))
                || (nonAttendance >= 3 && NOT_ATTENDED_3.equals(recordedLegacyReason))
                || (travelled >= 3 && TRAVELLED_3.equals(recordedLegacyReason))
                || (other >= 3 && OTHER_3.equals(recordedLegacyReason))
                || (missing >= 3 && LOST_TO_FOLLOW_UP.equals(recordedLegacyReason))) {
            nextStatus = recordedLegacyReason;
        } else if (strike != null && nextRun.hasElapsed(day)) {
            nextStatus = notFound && travelled == missing ? TRAVELLED_3
                    : notFound && other == missing ? OTHER_3 : strike;
        }
        return new MotherMentorPartnerClosure(nextStatus,
                ACTIVE.equals(nextStatus) ? "" : serviceDateIso,
                MotherMentorPartnerFollowUpVisitUtils.nextPhase(values),
                MOVED.equals(nextStatus) ? StringUtils.trimToEmpty(values.get(FOLLOW_UP_MOVED_AREA)) : "",
                refused, nonAttendance, travelled, other, missing, nextRun);
    }

    private static boolean hasTestResult(Map<String, String> values) {
        return tested(values, PARTNER_HIV_TESTED, PARTNER_HIV_RESULT)
                || tested(values, PARTNER_SYPHILIS_TESTED, PARTNER_SYPHILIS_RESULT)
                || tested(values, PARTNER_HEPATITIS_B_TESTED, PARTNER_HEPATITIS_B_RESULT);
    }

    private static boolean tested(Map<String, String> values, String tested, String result) {
        return "yes".equals(values.get(tested))
                && matches(values.get(result), "positive", "negative");
    }

    private static boolean matches(String value, String... choices) {
        for (String choice : choices) if (choice.equals(value)) return true;
        return false;
    }

    public static boolean isImmediateNotFoundReason(String reason) {
        return matches(reason, DECEASED, MOVED, TRANSFERRED_FACILITY);
    }

    public boolean isClosed() {
        return !ACTIVE.equals(status);
    }

    public boolean isConsecutiveClosure() {
        return REFUSED_3.equals(status) || NOT_ATTENDED_3.equals(status)
                || TRAVELLED_3.equals(status) || OTHER_3.equals(status)
                || LOST_TO_FOLLOW_UP.equals(status);
    }

    public String getStatus() {
        return status;
    }

    public String getClosedDate() {
        return closedDate;
    }

    public String getMovedArea() {
        return movedArea;
    }

    public String getClosureReason() {
        return isClosed() ? status : "";
    }

    public String getNextPhase() {
        return nextPhase;
    }

    public int getRefusedCount() {
        return refusedCount;
    }

    public int getNonAttendanceCount() {
        return nonAttendanceCount;
    }

    public int getTravelledCount() {
        return travelledCount;
    }

    public int getOtherCount() {
        return otherCount;
    }

    public int getNotFoundCount() {
        return notFoundCount;
    }
}
