package org.smartregister.chw.mothermentor.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.joda.time.LocalDate;
import org.junit.Test;

public class MotherMentorStrikeRunTest {
    @Test
    public void kayaStaysOpenForThreeShortVisitsAndClosesOnAprilFirst() {
        MotherMentorHouseholdClosure state = MotherMentorHouseholdClosure.active();
        for (String date : new String[] {"2027-01-01", "2027-01-15", "2027-02-01", "2027-03-31"}) {
            state = state.advance("repeat", "not_found", "house_closed", date);
            assertFalse(state.isClosed());
        }
        state = state.advance("repeat", "not_found", "house_closed", "2027-04-01");
        assertEquals(MotherMentorHouseholdClosure.HOUSE_CLOSED_3, state.getClosureReason());
        assertEquals("2027-04-01", state.getClosedDate());
    }

    @Test
    public void twoVisitsCanCloseAtTheClampedCalendarBoundary() {
        LocalDate start = LocalDate.parse("2027-01-31");
        MotherMentorStrikeRun run = MotherMentorStrikeRun.EMPTY.advance("refused", start);
        assertFalse(run.hasElapsed(LocalDate.parse("2027-04-29")));
        assertTrue(run.advance("refused", LocalDate.parse("2027-04-30"))
                .hasElapsed(LocalDate.parse("2027-04-30")));
    }

    @Test
    public void progressAndTypeChangesStartNewRuns() {
        MotherMentorStrikeRun run = MotherMentorStrikeRun.EMPTY
                .advance("refused", LocalDate.parse("2027-01-01"))
                .advance("not_attended", LocalDate.parse("2027-02-01"))
                .advance("refused", LocalDate.parse("2027-03-01"));
        assertFalse(run.hasElapsed(LocalDate.parse("2027-04-01")));
        assertTrue(run.hasElapsed(LocalDate.parse("2027-06-01")));
        run = run.advance(null, LocalDate.parse("2027-04-01"))
                .advance("refused", LocalDate.parse("2027-05-01"));
        assertFalse(run.hasElapsed(LocalDate.parse("2027-06-01")));
    }

    @Test
    public void iitNotReturnedAfterAgreementUsesTheNewRun() {
        MotherMentorIitState state = MotherMentorIitState.active()
                .advance(MotherMentorIitState.Outcome.REFUSED, LocalDate.parse("2027-01-01"), "", 0)
                .advance(MotherMentorIitState.Outcome.AGREED, LocalDate.parse("2027-02-01"), "", 0)
                .advance(MotherMentorIitState.Outcome.NOT_RETURNED, LocalDate.parse("2027-02-02"), "", 0)
                .advance(MotherMentorIitState.Outcome.NOT_RETURNED, LocalDate.parse("2027-05-01"), "", 0);
        assertFalse(state.isClosed());
        state = state.advance(MotherMentorIitState.Outcome.NOT_RETURNED, LocalDate.parse("2027-05-02"), "", 0);
        assertEquals(MotherMentorIitState.NOT_RETURNED_THREE_TIMES, state.getStatus());
    }
}
