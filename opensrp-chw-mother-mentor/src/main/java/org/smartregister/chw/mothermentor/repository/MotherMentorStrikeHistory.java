package org.smartregister.chw.mothermentor.repository;

/** Matches a recorded terminal state to evidence from the published strike-count workflow. */
final class MotherMentorStrikeHistory {
    // Afya Jamii nacp Beta.12, the last app before the calendar closure rule.
    private static final int LAST_STRIKE_COUNT_APP_VERSION = 72;

    private MotherMentorStrikeHistory() {}

    static String recordedReason(int appVersion, String visitDate, String closedDate, String status) {
        return appVersion > 0 && appVersion <= LAST_STRIKE_COUNT_APP_VERSION && visitDate.equals(closedDate)
                ? status : "";
    }
}
