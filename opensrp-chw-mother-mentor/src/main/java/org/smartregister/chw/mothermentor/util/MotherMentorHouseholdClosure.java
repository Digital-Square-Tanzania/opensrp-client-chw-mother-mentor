package org.smartregister.chw.mothermentor.util;

import org.joda.time.LocalDate;

/** Closure and consecutive not-found counters for one household enrolment. */
public final class MotherMentorHouseholdClosure {
    public static final String ACTIVE = "active";
    public static final String MOVED = "moved";
    public static final String HOUSE_CLOSED_3 = "house_closed_3";
    public static final String OTHER_3 = "other_3";
    public static final String LOST_TO_FOLLOW_UP = "lost_to_follow_up";
    public static final String MOTHER_DECEASED = "mother_deceased";
    public static final String CHILD_DECEASED = "child_deceased";
    public static final String LAST_MEMBER_EXITED = "last_member_exited";

    private final String status;
    private final String closedDate;
    private final int houseClosedCount;
    private final int otherCount;
    private final int notFoundCount;
    private final MotherMentorStrikeRun absence;

    private MotherMentorHouseholdClosure(String status, String closedDate,
            int houseClosedCount, int otherCount, int notFoundCount, MotherMentorStrikeRun absence) {
        this.status = status;
        this.closedDate = closedDate;
        this.houseClosedCount = houseClosedCount;
        this.otherCount = otherCount;
        this.notFoundCount = notFoundCount;
        this.absence = absence;
    }

    public static MotherMentorHouseholdClosure active() {
        return new MotherMentorHouseholdClosure(ACTIVE, "", 0, 0, 0, MotherMentorStrikeRun.EMPTY);
    }

    /** Member exit projections use the same closed state without fabricating household visits. */
    public MotherMentorHouseholdClosure withMemberClosure(String reason, String date) {
        if (!isMemberClosure(reason)) {
            throw new IllegalArgumentException("Unsupported member closure");
        }
        return new MotherMentorHouseholdClosure(reason, date,
                houseClosedCount, otherCount, notFoundCount, absence);
    }

    public static boolean isMemberClosure(String reason) {
        return MOTHER_DECEASED.equals(reason) || CHILD_DECEASED.equals(reason)
                || LAST_MEMBER_EXITED.equals(reason);
    }

    /** Apply valid finalized evidence; the caller orders and deduplicates this enrolment's visits. */
    public MotherMentorHouseholdClosure advance(String visitType, String visitStatus,
            String reason, String serviceDateIso) {
        return advance(visitType, visitStatus, reason, serviceDateIso, "");
    }

    public MotherMentorHouseholdClosure advance(String visitType, String visitStatus,
            String reason, String serviceDateIso, String recordedLegacyReason) {
        if (isClosed()) return this;
        if ("new".equals(visitType)
                || ("repeat".equals(visitType) && "found".equals(visitStatus))) return active();
        if (!"repeat".equals(visitType) || !"not_found".equals(visitStatus)
                || !(MOVED.equals(reason) || "house_closed".equals(reason)
                        || "other".equals(reason))) return this;

        int houseClosed = "house_closed".equals(reason) ? houseClosedCount + 1 : 0;
        int other = "other".equals(reason) ? otherCount + 1 : 0;
        int missing = notFoundCount + 1;
        LocalDate day = MotherMentorStrikeRun.isoDate(serviceDateIso);
        MotherMentorStrikeRun nextAbsence = absence.advance(MOVED.equals(reason) ? null : "not_found", day);
        String nextStatus = ACTIVE;
        if (MOVED.equals(reason)) {
            nextStatus = MOVED;
        } else if ((houseClosed >= 3 && HOUSE_CLOSED_3.equals(recordedLegacyReason))
                || (other >= 3 && OTHER_3.equals(recordedLegacyReason))
                || (missing >= 3 && LOST_TO_FOLLOW_UP.equals(recordedLegacyReason))) {
            nextStatus = recordedLegacyReason;
        } else if (nextAbsence.hasElapsed(day)) {
            nextStatus = houseClosed == missing ? HOUSE_CLOSED_3
                    : other == missing ? OTHER_3 : LOST_TO_FOLLOW_UP;
        }
        return new MotherMentorHouseholdClosure(nextStatus,
                ACTIVE.equals(nextStatus) ? "" : serviceDateIso, houseClosed, other, missing, nextAbsence);
    }

    public boolean isClosed() {
        return !ACTIVE.equals(status);
    }

    public boolean isConsecutiveClosure() {
        return HOUSE_CLOSED_3.equals(status) || OTHER_3.equals(status)
                || LOST_TO_FOLLOW_UP.equals(status);
    }

    public String getStatus() {
        return status;
    }

    public String getClosedDate() {
        return closedDate;
    }

    public String getClosureReason() {
        return isClosed() ? status : "";
    }

    public int getHouseClosedCount() {
        return houseClosedCount;
    }

    public int getOtherCount() {
        return otherCount;
    }

    public int getNotFoundCount() {
        return notFoundCount;
    }
}
