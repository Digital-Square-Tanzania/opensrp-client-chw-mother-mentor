package org.smartregister.chw.mothermentor.util;

import static org.junit.Assert.*;

import org.joda.time.LocalDate;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class MotherMentorDeceasedVisitUtilsTest {
    private TimeZone previousZone;

    @Before
    public void useLocalTimeZone() {
        previousZone = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone("Africa/Dar_es_Salaam"));
    }

    @After
    public void restoreTimeZone() {
        TimeZone.setDefault(previousZone);
    }

    @Test
    public void deathRequiresACodedDeathOutcome() throws Exception {
        assertTrue(MotherMentorDeceasedVisitUtils.isDeceased(event("follow_up_status", "deceased")));
        assertTrue(MotherMentorDeceasedVisitUtils.isDeceased(event("iit_tracing_outcome", "deceased")));
        assertTrue(MotherMentorDeceasedVisitUtils.isDeceased(event("follow_up_outcome", "client_deceased")));
        for (String value : new String[] {"found", "not_found", "completed", "refused_return"}) {
            assertFalse(MotherMentorDeceasedVisitUtils.isDeceased(event("follow_up_status", value)));
        }
        assertFalse(MotherMentorDeceasedVisitUtils.isDeceased(event("comments", "deceased")));
        assertFalse(MotherMentorDeceasedVisitUtils.isDeceased(event("visit_pregnancy_status", "deceased")));
    }

    @Test
    public void supportedPartnerSchemasRequireTheCompletePartnerTracingDeathOutcome() throws Exception {
        assertPartnerDeath("2", "tracing");
        assertPartnerDeath(MotherMentorPartnerFollowUpVisitUtils.REFERRAL_SCHEMA, "tracing");
    }

    @Test
    public void attendanceDeathUsesTheSameCompleteOutcomeAsTracing() throws Exception {
        assertPartnerDeath(MotherMentorPartnerFollowUpVisitUtils.REFERRAL_SCHEMA, "attendance");
    }

    private static void assertPartnerDeath(String schema, String phase) throws Exception {
        JSONObject death = new JSONObject().put("obs", new JSONArray()
                .put(observation(DBConstants.KEY.FOLLOW_UP_CATEGORY, "PARTNER"))
                .put(observation(DBConstants.KEY.PARTNER_FOLLOW_UP_SCHEMA, schema))
                .put(observation(DBConstants.KEY.PARTNER_FOLLOW_UP_PHASE, phase))
                .put(observation(DBConstants.KEY.FOLLOW_UP_STATUS, "not_found"))
                .put(observation(DBConstants.KEY.PARTNER_NOT_FOUND_REASON, "deceased"))
                .put(observation(DBConstants.KEY.PARTNER_FOLLOW_UP_END, "deceased")));
        assertTrue(MotherMentorDeceasedVisitUtils.isDeceased(death.toString()));
        death.put("voided", true);
        assertFalse(MotherMentorDeceasedVisitUtils.isDeceased(death.toString()));
        JSONArray observations = death.getJSONArray("obs");
        for (int index = 0; index < observations.length(); index++) {
            JSONArray incomplete = new JSONArray(observations.toString());
            incomplete.remove(index);
            assertFalse("Missing " + observations.getJSONObject(index).getString("fieldCode"),
                    MotherMentorDeceasedVisitUtils.isDeceased(
                            new JSONObject().put("obs", incomplete).toString()));
        }
    }

    @Test
    public void unknownPartnerSchemaDoesNotTriggerSharedDeath() throws Exception {
        JSONArray observations = new JSONArray()
                .put(observation(DBConstants.KEY.FOLLOW_UP_CATEGORY, "PARTNER"))
                .put(observation(DBConstants.KEY.PARTNER_FOLLOW_UP_SCHEMA, "999"))
                .put(observation(DBConstants.KEY.PARTNER_FOLLOW_UP_PHASE, "tracing"))
                .put(observation(DBConstants.KEY.FOLLOW_UP_STATUS, "not_found"))
                .put(observation(DBConstants.KEY.PARTNER_NOT_FOUND_REASON, "deceased"))
                .put(observation(DBConstants.KEY.PARTNER_FOLLOW_UP_END, "deceased"));
        assertFalse(MotherMentorDeceasedVisitUtils.isDeceased(
                new JSONObject().put("obs", observations).toString()));
    }

    @Test
    public void routineCompletionAndOtherCategoryReasonsAreNotDeaths() throws Exception {
        JSONArray observations = new JSONArray()
                .put(observation(DBConstants.KEY.FOLLOW_UP_CATEGORY, "PARTNER"))
                .put(observation(DBConstants.KEY.PARTNER_FOLLOW_UP_SCHEMA, "2"))
                .put(observation(DBConstants.KEY.PARTNER_FOLLOW_UP_PHASE, "attendance"))
                .put(observation(DBConstants.KEY.PARTNER_FOLLOW_UP_END, "completed"));
        assertFalse(MotherMentorDeceasedVisitUtils.isDeceased(
                new JSONObject().put("obs", observations).toString()));
        observations = new JSONArray()
                .put(observation(DBConstants.KEY.FOLLOW_UP_CATEGORY, "CHILD_EID"))
                .put(observation(DBConstants.KEY.PARTNER_FOLLOW_UP_SCHEMA, "2"))
                .put(observation(DBConstants.KEY.PARTNER_FOLLOW_UP_PHASE, "tracing"))
                .put(observation(DBConstants.KEY.FOLLOW_UP_STATUS, "not_found"))
                .put(observation(DBConstants.KEY.PARTNER_NOT_FOUND_REASON, "deceased"))
                .put(observation(DBConstants.KEY.PARTNER_FOLLOW_UP_END, "deceased"));
        assertFalse(MotherMentorDeceasedVisitUtils.isDeceased(
                new JSONObject().put("obs", observations).toString()));
    }

    @Test
    public void explicitDeathDatePrecedesServiceAndImportDates() throws Exception {
        JSONObject json = new JSONObject(event(DBConstants.KEY.DOD, "2026-10-10"));
        json.getJSONArray("obs").put(observation(DBConstants.KEY.MOTHERMENTOR_VISIT_DATE, "25-10-2026"));
        json.put(DBConstants.KEY.EVENT_DATE_TIMESTAMP, "2026-10-26T12:00:00+03:00");
        assertEquals(date("2026-10-10"),
                MotherMentorDeceasedVisitUtils.getRecordedDate(json.toString(), "123456"));
    }

    @Test
    public void recordedServiceDatePrecedesEventAndVisitTimestamps() throws Exception {
        JSONObject json = new JSONObject(event(DBConstants.KEY.MOTHERMENTOR_VISIT_DATE, "25-10-2026"));
        json.put(DBConstants.KEY.EVENT_DATE_TIMESTAMP, "2026-10-26T12:00:00+03:00");
        assertEquals(date("2026-10-25"),
                MotherMentorDeceasedVisitUtils.getRecordedDate(json.toString(), "123456"));
    }

    @Test
    public void supportsLegacyEventAndPersistedVisitDatesWithoutInventingToday() throws Exception {
        JSONObject json = new JSONObject().put(DBConstants.KEY.EVENT_DATE_TIMESTAMP, "2026-10-25T12:00:00+03:00");
        assertEquals(date("2026-10-25T12:00:00+03:00"),
                MotherMentorDeceasedVisitUtils.getRecordedDate(json.toString(), null));
        assertEquals(new Date(123456),
                MotherMentorDeceasedVisitUtils.getRecordedDate("{}", "123456"));
        assertNull(MotherMentorDeceasedVisitUtils.getRecordedDate("{}", null));
        assertNull(MotherMentorDeceasedVisitUtils.getRecordedDate("{}", "not-a-date"));
    }

    @Test
    public void timestampOffsetsPreserveTheRecordedCalendarDate() throws Exception {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH);
        for (String timestamp : new String[] {
            "2026-10-25T00:30:00+14:00", "2026-10-25T23:30:00-12:00"
        }) {
            assertEquals("2026-10-25", format.format(date(timestamp)));
            String json = new JSONObject()
                    .put(DBConstants.KEY.EVENT_DATE_TIMESTAMP, timestamp).toString();
            assertEquals("2026-10-25", format.format(
                    MotherMentorDeceasedVisitUtils.getRecordedDate(json, null)));
        }
    }

    @Test
    public void rejectsMalformedOutcomesAndImpossibleDates() {
        assertFalse(MotherMentorDeceasedVisitUtils.isDeceased("{"));
        assertFalse(MotherMentorDeceasedVisitUtils.isDeceased(null));
        for (String value : new String[] {null, "", "41", "2026-02-30", "30-02-2026", "2026-10-25oops"}) {
            assertNull(value, date(value));
        }
        assertEquals(date("2026-10-25"), date("25-10-2026"));
    }

    @Test
    public void enteredDateAndClosureDayAreIndependentAcrossCalendarFormats() throws Exception {
        JSONObject visit = new JSONObject(event(DBConstants.KEY.MOTHERMENTOR_DEATH_DATE, "10/10/2026"));
        visit.getJSONArray("obs").put(observation(DBConstants.KEY.MOTHERMENTOR_VISIT_DATE, "25-10-2026"));
        assertEquals(date("2026-10-10"),
                MotherMentorDeceasedVisitUtils.getRecordedDate(visit.toString(), null));
        assertEquals(date("2026-10-25"),
                MotherMentorDeceasedVisitUtils.getServiceDate(visit.toString(), null));
    }

    @Test
    public void deathDateMustBeOnOrBetweenTheLaterLowerBoundAndVisit() {
        LocalDate birth = new LocalDate(2018, 2, 1);
        LocalDate enrolment = new LocalDate(2026, 6, 1);
        LocalDate visit = new LocalDate(2026, 6, 8);
        LocalDate earliest = MotherMentorDeceasedVisitUtils.laterDate(birth, enrolment);
        for (String invalid : new String[] {null, "", "2018-01-31", "31/05/2026", "2026-06-09", "31-06-2026"}) {
            assertFalse(invalid, MotherMentorDeceasedVisitUtils.validDeathDate(invalid, earliest, visit));
        }
        assertTrue(MotherMentorDeceasedVisitUtils.validDeathDate("01-06-2026", earliest, visit));
        assertTrue(MotherMentorDeceasedVisitUtils.validDeathDate("08/06/2026", earliest, visit));
    }

    @Test
    public void childNotFoundDeathUsesTheExistingChildDateKey() throws Exception {
        JSONObject child = new JSONObject()
                .put("eventType", MotherMentorFollowUpType.CHILD_EID.getEventType())
                .put("obs", new JSONArray().put(observation(DBConstants.KEY.FOLLOW_UP_STATUS, "not_found"))
                        .put(observation(DBConstants.KEY.MTOTO_NOT_FOUND_REASON, "deceased"))
                        .put(observation(DBConstants.KEY.MAMA_TAREHE_MTOTO_ALIFARIKI, "03-06-2026")));
        assertTrue(MotherMentorDeceasedVisitUtils.isDeceased(child.toString()));
        assertEquals(date("2026-06-03"),
                MotherMentorDeceasedVisitUtils.getRecordedDate(child.toString(), null));
    }

    private static String event(String key, String value) throws Exception {
        return new JSONObject().put("obs", new JSONArray().put(observation(key, value))).toString();
    }

    private static JSONObject observation(String key, String value) throws Exception {
        return new JSONObject().put("fieldCode", key).put("values", new JSONArray().put(value));
    }

    private static Date date(String value) {
        return MotherMentorDeceasedVisitUtils.parseDate(value);
    }
}
