package org.smartregister.chw.mothermentor.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Test;
import org.smartregister.chw.mothermentor.util.MotherMentorMotherClosure;
import org.smartregister.chw.mothermentor.util.MotherMentorMotherClosure.VisitOutcome;

public class MotherMentorStrikeHistoryTest {
    @Test
    public void onlyMatchingPublishedClosureCanReplayUnderTheOldRule() {
        String status = MotherMentorMotherClosure.NOT_FOUND_OTHER_3;
        MotherMentorMotherClosure before = MotherMentorMotherClosure.active()
                .advance(VisitOutcome.NOT_FOUND_OTHER, "2026-10-01")
                .advance(VisitOutcome.NOT_FOUND_OTHER, "2026-10-02");
        String day = "2026-10-03";
        assertEquals(status, before.advance(VisitOutcome.NOT_FOUND_OTHER, day, "", "",
                MotherMentorStrikeHistory.recordedReason(72, day, day, status)).getStatus());
        assertFalse(before.advance(VisitOutcome.NOT_FOUND_OTHER, day, "", "",
                MotherMentorStrikeHistory.recordedReason(73, day, day, status)).isClosed());
        assertFalse(before.advance(VisitOutcome.NOT_FOUND_OTHER, day, "", "",
                MotherMentorStrikeHistory.recordedReason(72, day, "2026-10-04", status)).isClosed());
        assertFalse(MotherMentorMotherClosure.active()
                .advance(VisitOutcome.NOT_FOUND_OTHER, "2026-10-02")
                .advance(VisitOutcome.NOT_FOUND_OTHER, day, "", "", status).isClosed());
    }
}
