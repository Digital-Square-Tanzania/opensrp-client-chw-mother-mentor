package org.smartregister.chw.mothermentor.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.*;

import android.app.Application;
import android.content.ContentValues;
import android.database.Cursor;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TimeZone;
import org.joda.time.DateTime;
import org.joda.time.DateTimeZone;
import org.joda.time.LocalDate;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import org.smartregister.chw.mothermentor.MotherMentorLibrary;
import org.smartregister.chw.mothermentor.dao.MotherMentorChildEidDao;
import org.smartregister.chw.mothermentor.dao.MotherMentorMotherVisitDao;
import org.smartregister.chw.mothermentor.domain.Visit;
import org.smartregister.chw.mothermentor.util.Constants;
import org.smartregister.chw.mothermentor.util.JsonFormUtils;
import org.smartregister.chw.mothermentor.util.MotherMentorFollowUpType;
import org.smartregister.chw.mothermentor.util.MotherMentorIitState;
import org.smartregister.chw.mothermentor.util.MotherMentorJsonFormUtils;
import org.smartregister.chw.mothermentor.util.MotherMentorMotherClosure;
import org.smartregister.chw.mothermentor.util.NCUtils;
import org.smartregister.clientandeventmodel.Event;
import org.smartregister.clientandeventmodel.Obs;
import org.smartregister.domain.tag.FormTag;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, manifest = Config.NONE)
public class MotherMentorIitExitRepositoryTest {
    private static final String IIT = Constants.TABLES.MOTHERMENTOR_ENROLL_IIT;
    private static final String MOTHERS = Constants.TABLES.MOTHERMENTOR_ENROLLMENT;
    private static final String CLIENT = "test-client";
    private static final String IIT_EVENT = MotherMentorFollowUpType.MOTHER_IIT.getEventType();
    private static final String MOTHER_EVENT = Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES;
    private android.database.sqlite.SQLiteDatabase data;
    private net.zetetic.database.sqlcipher.SQLiteDatabase db;

    @Before
    public void setUp() throws Exception {
        data = android.database.sqlite.SQLiteDatabase.create(null);
        data.execSQL("CREATE TABLE " + IIT + " (base_entity_id TEXT PRIMARY KEY, "
                + "expected_return_date TEXT, is_closed INTEGER, last_interacted_with INTEGER)");
        data.execSQL("CREATE TABLE " + MOTHERS + " (base_entity_id TEXT PRIMARY KEY, "
                + "pregnancy_status TEXT, child_dob TEXT, is_closed INTEGER, last_interacted_with INTEGER)");
        data.execSQL("CREATE TABLE event (baseEntityId TEXT, eventType TEXT, formSubmissionId TEXT, json TEXT)");
        db = mock(net.zetetic.database.sqlcipher.SQLiteDatabase.class);
        when(db.rawQuery(anyString(), nullable(String[].class)))
                .thenAnswer(call -> data.rawQuery(call.getArgument(0), call.getArgument(1)));
        doAnswer(call -> { data.execSQL(call.getArgument(0)); return null; }).when(db).execSQL(anyString());
        doAnswer(call -> { data.execSQL(call.getArgument(0), call.getArgument(1)); return null; })
                .when(db).execSQL(anyString(), any(Object[].class));
        when(db.update(anyString(), any(ContentValues.class), anyString(), any(String[].class)))
                .thenAnswer(call -> data.update(call.getArgument(0), call.getArgument(1),
                        call.getArgument(2), call.getArgument(3)));
        when(db.insert(anyString(), isNull(), any(ContentValues.class)))
                .thenAnswer(call -> data.insertOrThrow(call.getArgument(0), null, call.getArgument(2)));
        when(db.query(anyString(), any(String[].class), anyString(), any(String[].class),
                isNull(), isNull(), anyString(), isNull()))
                .thenAnswer(call -> data.query(call.getArgument(0), call.getArgument(1),
                        call.getArgument(2), call.getArgument(3), null, null, call.getArgument(6)));
        when(db.inTransaction()).thenAnswer(call -> data.inTransaction());
        doAnswer(call -> { data.beginTransaction(); return null; }).when(db).beginTransaction();
        doAnswer(call -> { data.setTransactionSuccessful(); return null; }).when(db).setTransactionSuccessful();
        doAnswer(call -> { data.endTransaction(); return null; }).when(db).endTransaction();
        VisitRepository.createTable(db);
        db.execSQL(VisitRepository.ADD_VISIT_GROUP_COLUMN);
        data.execSQL("INSERT INTO " + IIT + " VALUES (?, '2020-04-08', 0, 1)", new Object[] {CLIENT});
        enrollment(Constants.EVENT_TYPE.MOTHER_MENTOR_ENROLL_IIT, "iit-one", "2020-04-10T08:00:00+03:00");
        MotherMentorMotherClosureRepository.upgrade(db);
        MotherMentorIitRepository.upgrade(db);
    }

    @After
    public void tearDown() { data.close(); }

    @Test
    public void mixedNotFoundPreviewDoesNotMutateAndFinalizedVisitsCloseOverall() throws Exception {
        iitVisit("travel-first", "travel-first", "2020-04-11", 1, true, notFound("travelled"));
        iitVisit("travel-copy", "travel-first", "2020-04-11", 1, true, notFound("travelled"));
        iitVisit("other", "other", "2020-04-12", 1, true, notFound("other"));
        iitVisit("pending", "pending", "2020-07-11", 1, false, notFound("travelled"));
        MotherMentorIitRepository.rebuild(db, CLIENT);
        MotherMentorIitState state = state();
        assertEquals(2, state.getVisitCount());
        assertEquals(2, state.getNotFoundCount());
        assertEquals(0, state.getTravelledCount());
        assertEquals(1, state.getOtherCount());
        assertFalse(state.isClosed());
        MotherMentorIitState preview = MotherMentorIitRepository.preview(db, CLIENT, null,
                notFound("travelled"), LocalDate.parse("2020-07-11"));
        assertEquals(MotherMentorIitState.LOST_TO_FOLLOW_UP, preview.getStatus());
        assertFalse(preview.requiresConfirmation());
        assertEquals("0", field(IIT, IS_CLOSED));

        data.execSQL("UPDATE visits SET processed = 1 WHERE visit_id = 'pending'");
        MotherMentorIitRepository.rebuild(db, CLIENT);
        assertEquals("I9", field(IIT, IIT_STATUS));
        assertEquals("3", field(IIT, IIT_COUNTER_HAJAPATIKANA));
        assertEquals("2020-07-11", field(IIT, IIT_TAREHE_YA_KUFUNGWA));
        data.execSQL("DELETE FROM visits WHERE visit_id = 'pending'");
        MotherMentorIitRepository.rebuild(db, CLIENT);
        assertEquals("active", field(IIT, IIT_STATUS));
        assertEquals("2", field(IIT, IIT_COUNTER_HAJAPATIKANA));

        iitVisit("death", "death", "2020-04-13", 1, true, notFound("deceased"));
        MotherMentorIitRepository.rebuild(db, CLIENT);
        assertEquals("I2", field(IIT, IIT_STATUS));
        assertEquals("2", field(IIT, IIT_COUNTER_HAJAPATIKANA));
    }

    @Test
    public void eachSpecificConsecutiveStrikeWinsAndUnrelatedOutcomesResetIt() throws Exception {
        String[] reasons = {"travelled", "other"};
        for (int index = 0; index < reasons.length; index++) {
            data.execSQL("DELETE FROM visits");
            for (int visit = 0; visit < 3; visit++) {
                String id = "visit-" + visit;
                iitVisit(id, id, visit == 2 ? "2020-07-11" : "2020-04-" + (11 + visit), 1, true, notFound(reasons[index]));
            }
            assertEquals(index == 0 ? "I7" : "I8", state().getStatus());
        }
        data.execSQL("DELETE FROM visits");
        iitVisit("refuse", "refuse", "2020-04-11", 1, true, initial("refused"));
        iitVisit("agree", "agree", "2020-04-12", 1, true, initial("agreed"));
        iitVisit("miss-1", "miss-1", "2020-04-13", 1, true, notReturned());
        iitVisit("travel", "travel", "2020-04-14", 1, true, notFound("travelled"));
        iitVisit("miss-2", "miss-2", "2020-04-15", 1, true, notReturned());
        assertEquals(1, state().getNotReturnedCount());
        assertEquals(0, state().getRefusedCount());
        assertEquals(0, state().getNotFoundCount());
        iitVisit("miss-3", "miss-3", "2020-04-16", 1, true, notReturned());
        iitVisit("miss-4", "miss-4", "2020-07-15", 1, true, notReturned());
        assertEquals("I6", state().getStatus());

        data.execSQL("DELETE FROM visits");
        for (int visit = 0; visit < 3; visit++) {
            String id = "refuse-" + visit;
            iitVisit(id, id, visit == 2 ? "2020-07-11" : "2020-04-" + (11 + visit), 1, true, initial("refused"));
        }
        assertEquals("I5", state().getStatus());
    }

    @Test
    public void movedAreaReplaysFromTheConfirmedVisitAndLegacyFacilityStaysASeparateValue()
            throws Exception {
        LocalDate day = LocalDate.parse("2020-04-11");
        Map<String, String> answers = notFound("moved_area");
        answers.remove(IIT_KITUO_KIPYA);
        answers.put(FOLLOW_UP_MOVED_AREA, "Test ward");
        MotherMentorIitState preview = MotherMentorIitRepository.preview(db, CLIENT, null, answers, day);
        assertTrue(preview.requiresConfirmation());
        assertEquals("Test ward", preview.getMovedArea());
        assertFalse(state().isClosed());
        iitVisit("move", "move", day.toString(), 1, true, answers);
        MotherMentorIitRepository.rebuild(db, CLIENT);
        assertEquals(MotherMentorIitState.MOVED_AREA, state().getStatus());
        assertEquals("Test ward", state().getMovedArea());
        assertEquals("", field(IIT, IIT_KITUO_KIPYA));

        data.execSQL("DELETE FROM visits");
        iitVisit("legacy", "legacy", day.toString(), 1, true, notFound("moved_area"));
        MotherMentorIitRepository.rebuild(db, CLIENT);
        assertEquals(MotherMentorIitState.MOVED_AREA, state().getStatus());
        assertEquals("", state().getMovedArea());
        assertEquals("Referral facility", state().getNewFacility());
    }

    @Test
    public void iitImmediateExitsProjectToMamaAndCorrectedSourceReopensBothCards() throws Exception {
        linkMama();
        String[] reasons = {"deceased", "moved_area", "moved_facility"};
        for (int index = 0; index < reasons.length; index++) {
            data.execSQL("DELETE FROM visits");
            iitVisit("original", "transfer", "2020-04-11", 1, true, notFound(reasons[index]));
            MotherMentorIitRepository.rebuild(db, CLIENT);
            assertTrue(state().requiresConfirmation());
            assertEquals("I" + (index + 2), field(IIT, IIT_STATUS));
            assertEquals(reasons[index], field(MOTHERS, MAMA_STATUS));
            assertEquals("1", field(MOTHERS, IS_CLOSED));
            if (index > 0) assertEquals("Referral facility", field(MOTHERS, MAMA_KITUO_KIPYA));
            iitVisit("corrected", "transfer", "2020-04-11", 2, true, notFound("travelled"));
            MotherMentorIitRepository.rebuild(db, CLIENT);
            assertEquals("active", field(IIT, IIT_STATUS));
            assertEquals("active", field(MOTHERS, MAMA_STATUS));
            assertEquals("1", field(IIT, IIT_COUNTER_AMESAFIRI));
        }
    }

    @Test
    public void mamaExitClosesOpenIitAndCannotCloseAnIitReenrolledLaterThatDay() throws Exception {
        linkMama();
        mamaVisit("mother-move", "2020-04-11", "moved_facility");
        MotherMentorMotherClosureRepository.rebuild(db, CLIENT);
        assertEquals("I4", field(IIT, IIT_STATUS));
        assertEquals("Referral facility", field(IIT, IIT_KITUO_KIPYA));
        enrollment(Constants.EVENT_TYPE.MOTHER_MENTOR_ENROLL_IIT, "iit-two",
                "2020-04-11T17:00:00+03:00");
        data.execSQL("UPDATE " + IIT + " SET is_closed = 0");
        MotherMentorIitRepository.rebuild(db, CLIENT);
        assertEquals("active", field(IIT, IIT_STATUS));
        assertEquals("iit-two", state().getEnrollmentId());
        assertEquals("moved_facility", field(MOTHERS, MAMA_STATUS));
    }

    @Test
    public void sourceReenrollmentDoesNotReopenTheOtherAlreadyClosedEpisode() throws Exception {
        linkMama();
        iitVisit("transfer", "transfer", "2020-04-11", 1, true, notFound("moved_area"));
        MotherMentorIitRepository.rebuild(db, CLIENT);
        assertEquals("moved_area", field(MOTHERS, MAMA_STATUS));
        enrollment(Constants.EVENT_TYPE.MOTHER_MENTOR_ENROLL_IIT, "iit-two",
                "2020-04-11T17:00:00+03:00");
        data.execSQL("UPDATE " + IIT + " SET is_closed = 0");
        MotherMentorIitRepository.rebuild(db, CLIENT);
        assertEquals("moved_area", field(MOTHERS, MAMA_STATUS));
        assertEquals("active", field(IIT, IIT_STATUS));
        assertEquals(0, state().getVisitCount());
        assertFalse(MotherMentorIitRepository.belongsToCurrentEnrollment(db, CLIENT, field("visits", VISIT_JSON)));
    }

    @Test
    public void newMamaEpisodeDoesNotReopenItsPreviouslyClosedIitTarget() throws Exception {
        linkMama();
        mamaVisit("mother-move", "2020-04-11", "moved_area");
        MotherMentorMotherClosureRepository.rebuild(db, CLIENT);
        assertEquals("I3", field(IIT, IIT_STATUS));
        enrollment(Constants.EVENT_TYPE.MOTHER_MENTOR_ENROLLMENT, "mama-two",
                "2020-04-11T17:00:00+03:00");
        data.execSQL("UPDATE " + MOTHERS + " SET is_closed = 0");
        MotherMentorMotherClosureRepository.rebuild(db, CLIENT);
        assertEquals("active", field(MOTHERS, MAMA_STATUS));
        assertEquals("I3", field(IIT, IIT_STATUS));
        assertEquals("mama-one", field(IIT, IIT_CASCADE_SOURCE_EPISODE));
    }

    @Test
    public void confirmedIitMoveClosesOnlyTheWizardEpisodeAlreadyOpenThatDay() throws Exception {
        assertIitMoveBeforeSecondWizard(false);
    }

    @Test
    public void locallySavedIitDateCannotMakeTheEarlierClosureLookNewerThanTheSecondWizard()
            throws Exception {
        DateTimeZone previousJoda = DateTimeZone.getDefault();
        TimeZone previousJava = TimeZone.getDefault();
        DateTimeZone.setDefault(DateTimeZone.forID("Africa/Dar_es_Salaam"));
        TimeZone.setDefault(TimeZone.getTimeZone("Africa/Dar_es_Salaam"));
        try {
            assertIitMoveBeforeSecondWizard(true);
        } finally {
            DateTimeZone.setDefault(previousJoda);
            TimeZone.setDefault(previousJava);
        }
    }

    private void assertIitMoveBeforeSecondWizard(boolean saveWithVisitRepository) throws Exception {
        data.execSQL("INSERT INTO " + MOTHERS + " (base_entity_id, pregnancy_status, is_closed, "
                + "last_interacted_with) VALUES (?, 'bf', 0, 1)", new Object[] {CLIENT});
        LocalDate day = new LocalDate(2020, 4, 11);
        DateTime first = DateTime.parse(day + (saveWithVisitRepository
                ? "T23:27:08.630+03:00" : "T08:00:00+03:00"));
        DateTime second = DateTime.parse(day + (saveWithVisitRepository
                ? "T23:30:37.762+03:00" : "T12:00:00+03:00"));
        wizardEnrollment("mama-a", day, first, "bf", "01-03-2020");
        if (saveWithVisitRepository) {
            DateTime iitEnrollment = DateTime.parse(day + "T23:28:50.027+03:00");
            JSONObject saved = new JSONObject().put(EVENT_TYPE, Constants.EVENT_TYPE.MOTHER_MENTOR_ENROLL_IIT)
                    .put(EVENT_FORM_SUBMISSION_ID, "iit-one")
                    .put(EVENT_DATE_TIMESTAMP, day + "T00:00:00.000Z")
                    .put("dateCreated", day + "T23:28:50.027Z")
                    .put(EVENT_VERSION, iitEnrollment.getMillis());
            data.execSQL("UPDATE event SET json = ? WHERE formSubmissionId = 'iit-one'",
                    new Object[] {saved.toString()});
        }
        MotherMentorMotherDeliveryRepository.upgrade(db);
        rebuildWizardProjection();

        Map<String, String> breastFeedingVisit = new LinkedHashMap<>();
        breastFeedingVisit.put(MAMA_ENROLLMENT_ID, "mama-a");
        breastFeedingVisit.put(MAMA_ENROLLMENT_PREGNANCY_STATUS, "breast_feeding");
        breastFeedingVisit.put(ATTENDANCE_TYPE, "new");
        visit("old-mother-visit", "old-mother-visit", MOTHER_EVENT, day.toString(),
                saveWithVisitRepository ? "23:28:00" : "09:00:00", 1, true, breastFeedingVisit);

        Map<String, String> move = notFound("moved_area");
        move.remove(IIT_KITUO_KIPYA);
        move.put(FOLLOW_UP_MOVED_AREA, "Synthetic test area");
        assertTrue(MotherMentorIitRepository.preview(db, CLIENT, null, move, day).requiresConfirmation());
        assertFalse(MotherMentorMotherClosureRepository.isClosed(db, CLIENT));

        move.put(FOLLOW_UP_CATEGORY, MotherMentorFollowUpType.MOTHER_IIT.getValue());
        move.put(IIT_FOLLOW_UP_SCHEMA, "2");
        move.put(IIT_ENROLLMENT_ID, "iit-one");
        move.put(IIT_MISSED_APPOINTMENT_DATE, "2020-04-08");
        if (saveWithVisitRepository) {
            saveConfirmedIitVisit(day, move);
        } else {
            visit("confirmed-iit-move", "confirmed-iit-move", IIT_EVENT, day.toString(),
                    "10:00:00", 1, true, move);
            MotherMentorIitRepository.rebuild(db, CLIENT);
        }
        assertEquals("moved_area", field(MOTHERS, MAMA_STATUS));
        assertEquals("iit-one", field(MOTHERS, IIT_CASCADE_SOURCE_EPISODE));
        assertTrue(MotherMentorMotherClosureRepository.isClosed(db, CLIENT));
        assertEquals("I3", field(IIT, IIT_STATUS));

        // Both wizard records have a midnight encounter date. Keep the old projected closure
        // while applying the pregnancy field, as the generic client processor does.
        wizardEnrollment("mama-z", day, second, "pregnant", "");
        data.execSQL("UPDATE " + MOTHERS + " SET pregnancy_status = 'pregnant', child_dob = ''");
        rebuildWizardProjection();
        rebuildWizardProjection();

        assertEquals("mama-z", MotherMentorMotherVisitDao.getContext(db, CLIENT).getEnrollmentId());
        assertEquals("pregnant", field(MOTHERS, PREGNANCY_STATUS));
        assertFalse("A new PMTCT episode should allow visits",
                MotherMentorMotherClosureRepository.isClosed(db, CLIENT));
        assertEquals("", field(MOTHERS, IIT_CASCADE_SOURCE_EPISODE));
        try (Cursor rows = data.rawQuery("SELECT COUNT(*) FROM " + MOTHERS
                + " WHERE base_entity_id = ? AND is_closed = 0", new String[] {CLIENT})) {
            assertTrue(rows.moveToFirst());
            assertEquals(1, rows.getInt(0));
        }

        assertTrue(MotherMentorMotherVisitDao.getFinalizedVisits(db, CLIENT, null).isEmpty());
        Visit previous = MotherMentorChildEidDao.findVisit(db, "old-mother-visit");
        assertFalse(MotherMentorMotherVisitDao.belongsToCurrentEnrollment(db, CLIENT, previous.getJson()));
        Visit closure = MotherMentorChildEidDao.findVisit(db, "confirmed-iit-move");
        assertTrue(closure.getJson().contains("Synthetic test area"));
        assertEquals("I3", state().getStatus());
        assertEquals("Synthetic test area", state().getMovedArea());
        if (saveWithVisitRepository) {
            try (Cursor rows = data.rawQuery("SELECT COUNT(*) FROM event WHERE eventType = ?",
                    new String[] {IIT_EVENT})) {
                assertTrue(rows.moveToFirst());
                assertEquals(0, rows.getInt(0));
            }
            long occurred = DateTime.parse(day + "T23:29:17+03:00").getMillis();
            assertEquals(occurred, state().getClosureTime());
            JSONObject laterRevision = new JSONObject(closure.getJson())
                    .put(EVENT_VERSION, second.plusMinutes(4).getMillis());
            VisitRepository visits = fixtureVisits();
            Visit existing = visits.getVisitByVisitId(closure.getVisitId());
            Visit replay = visits.getVisitByVisitId(closure.getVisitId());
            replay.setJson(laterRevision.toString());
            replay.setCreatedAt(second.plusMinutes(4).toDate());
            replay.setUpdatedAt(second.plusMinutes(4).toDate());
            visits.refreshIitVisit(existing, replay, db, mock(VisitDetailsRepository.class));
            Visit retained = visits.getVisitByVisitId(closure.getVisitId());
            assertEquals(existing.getCreatedAt(), retained.getCreatedAt());
            assertEquals(second.plusMinutes(4).getMillis(),
                    new JSONObject(retained.getJson()).getLong(EVENT_VERSION));
            assertEquals(occurred, state().getClosureTime());
            assertFalse(MotherMentorMotherClosureRepository.isClosed(db, CLIENT));
            assertEquals("I3", state().getStatus());
        }
    }

    @Test
    public void iitSaveAndDomainReplayRepresentTheSameInstantInEastAfricaTime() throws Exception {
        DateTimeZone previousJoda = DateTimeZone.getDefault();
        TimeZone previousJava = TimeZone.getDefault();
        DateTimeZone.setDefault(DateTimeZone.forID("Africa/Dar_es_Salaam"));
        TimeZone.setDefault(TimeZone.getTimeZone("Africa/Dar_es_Salaam"));
        try {
            DateTime confirmedAt = DateTime.parse("2020-04-11T23:29:17.929+03:00");
            Event event = new Event();
            event.setBaseEntityId(CLIENT);
            event.setEventType(IIT_EVENT);
            event.setDateCreated(confirmedAt.toDate());
            event.setEventDate(confirmedAt.toDate());
            Visit visit = NCUtils.eventToVisit(event, "confirmed-iit-move");
            org.smartregister.domain.Event replay = JsonFormUtils.gson.fromJson(
                    visit.getJson(), org.smartregister.domain.Event.class);
            assertEquals(confirmedAt.getMillis(), replay.getEventDate().getMillis());
            assertEquals(confirmedAt.getMillis(), replay.getDateCreated().getMillis());
        } finally {
            DateTimeZone.setDefault(previousJoda);
            TimeZone.setDefault(previousJava);
        }
    }

    private void saveConfirmedIitVisit(LocalDate day, Map<String, String> answers) throws Exception {
        String source = "confirmed-iit-move";
        DateTime confirmedAt = DateTime.parse(day + "T23:29:17.929+03:00");
        Event event = new Event();
        event.setBaseEntityId(CLIENT);
        event.setEventType(IIT_EVENT);
        event.setEntityType(IIT);
        event.setFormSubmissionId(source);
        event.setEventDate(confirmedAt.toDate());
        event.setDateCreated(confirmedAt.toDate());
        event.setVersion(confirmedAt.getMillis());
        answers.put(MOTHERMENTOR_VISIT_DATE, day.toString("dd-MM-yyyy"));
        for (Map.Entry<String, String> entry : answers.entrySet()) {
            Obs answer = new Obs();
            answer.setFieldCode(entry.getKey());
            answer.setFormSubmissionField(entry.getKey());
            answer.setValues(Collections.singletonList(entry.getValue()));
            answer.setHumanReadableValues(Collections.singletonList(entry.getValue()));
            event.addObs(answer);
        }

        Visit visit;
        Visit replay;
        MotherMentorLibrary previous = ReflectionHelpers.getStaticField(MotherMentorLibrary.class, "instance");
        MotherMentorLibrary library = mock(MotherMentorLibrary.class);
        when(library.getSourceDateFormat()).thenReturn("dd-MM-yyyy");
        when(library.getSaveDateFormat()).thenReturn("yyyy-MM-dd");
        ReflectionHelpers.setStaticField(MotherMentorLibrary.class, "instance", library);
        try {
            visit = NCUtils.eventToVisit(event, source);
            // The affected version stored local wall time with a literal Z. The sync
            // reader interpreted it as UTC, then replay stored the shifted offset and epoch.
            DateTime shifted = confirmedAt.plusHours(3).withMillisOfSecond(0);
            JSONObject persisted = new JSONObject(visit.getJson())
                    .put(EVENT_DATE_TIMESTAMP, shifted.toString())
                    .put("dateCreated", shifted.toString());
            org.smartregister.domain.Event incoming = JsonFormUtils.gson.fromJson(
                    persisted.toString(), org.smartregister.domain.Event.class);
            replay = NCUtils.eventToVisit(incoming);
        } finally {
            ReflectionHelpers.setStaticField(MotherMentorLibrary.class, "instance", previous);
        }
        VisitRepository repository = fixtureVisits();
        visit.setCreatedAt(confirmedAt.toDate());
        visit.setUpdatedAt(confirmedAt.toDate());
        repository.addVisit(visit, db);
        assertFalse(MotherMentorMotherClosureRepository.isClosed(db, CLIENT));
        repository.completeProcessing(visit.getVisitId());
        assertTrue(repository.getVisitByVisitId(visit.getVisitId()).getProcessed());
        repository.refreshIitVisit(repository.getVisitByVisitId(visit.getVisitId()),
                replay, db, mock(VisitDetailsRepository.class));
        assertEquals(replay.getDate(), repository.getVisitByVisitId(visit.getVisitId()).getDate());
    }

    private VisitRepository fixtureVisits() {
        return new VisitRepository() {
            @Override public net.zetetic.database.sqlcipher.SQLiteDatabase getWritableDatabase() {
                return db;
            }
            @Override public net.zetetic.database.sqlcipher.SQLiteDatabase getReadableDatabase() {
                return db;
            }
        };
    }

    @Test
    public void wizardCreationTimeOrdersSameDayEnrollmentsBeforeTheirRandomIds() throws Exception {
        data.execSQL("INSERT INTO " + MOTHERS + " (base_entity_id, pregnancy_status, is_closed, "
                + "last_interacted_with) VALUES (?, 'pregnant', 0, 1)", new Object[] {CLIENT});
        LocalDate day = new LocalDate(2020, 4, 11);
        wizardEnrollment("later-a", day, 12, "pregnant", "");
        wizardEnrollment("earlier-z", day, 8, "bf", "01-03-2020");
        MotherMentorMotherVisitDao.Context current = MotherMentorMotherVisitDao.getContext(db, CLIENT);
        assertEquals("later-a", current.getEnrollmentId());
        assertEquals("pregnant", current.getEnrollmentPregnancyStatus());
    }

    private void wizardEnrollment(String id, LocalDate day, int submitHour, String pregnancy,
            String childDob) throws Exception {
        wizardEnrollment(id, day, DateTime.parse(day + "T00:00:00+03:00").plusHours(submitHour),
                pregnancy, childDob);
    }

    private void wizardEnrollment(String id, LocalDate day, DateTime submitted, String pregnancy,
            String childDob) throws Exception {
        JSONObject form = new JSONObject(new String(Files.readAllBytes(Paths.get(
                "src/main/assets/json.form/mothermentor_enrollment.json")), StandardCharsets.UTF_8));
        JSONObject metadata = form.getJSONObject("metadata");
        metadata.getJSONObject("today").put("value", day.toString("dd-MM-yyyy"));
        JSONArray fields = MotherMentorJsonFormUtils.mothermentorFormFields(form);
        for (int i = 0; i < fields.length(); i++) {
            JSONObject field = fields.getJSONObject(i);
            if (PREGNANCY_STATUS.equals(field.optString("key"))) field.put("value", pregnancy);
            if (CHILD_DOB.equals(field.optString("key"))) field.put("value", childDob);
        }
        FormTag tag = new FormTag();
        tag.formSubmissionId = id;
        String encounter = form.getString("encounter_type");
        Event event = JsonFormUtils.createEvent(fields, metadata, tag, CLIENT, encounter, encounter);
        event.withDateCreated(submitted.toDate());
        event.setVersion(submitted.getMillis());
        assertEquals(0, new DateTime(event.getEventDate()).getMillisOfDay());
        data.execSQL("INSERT INTO event VALUES (?, ?, ?, ?)",
                new Object[] {CLIENT, encounter, id, JsonFormUtils.gson.toJson(event)});
    }

    private void rebuildWizardProjection() {
        MotherMentorMotherDeliveryRepository.rebuild(db, CLIENT);
        MotherMentorMotherChildRepository.rebuild(db, CLIENT);
        MotherMentorMotherClosureRepository.rebuild(db, CLIENT);
    }

    @Test
    public void sameDayMidnightLegacyTimestampUsesTheExactEpisodeAndReturnUsesMissedDateSnapshot()
            throws Exception {
        Map<String, String> agreement = initial("agreed");
        agreement.put(IIT_FOLLOW_UP_SCHEMA, "2");
        agreement.put(IIT_ENROLLMENT_ID, "iit-one");
        visit("agreement", "agreement", IIT_EVENT, "2020-04-10", "00:00:00", 1, true, agreement);
        assertEquals("referred", state().getReturnState());

        Map<String, String> returned = new LinkedHashMap<>();
        returned.put(FOLLOW_UP_STATUS, "found");
        returned.put(RETURNED_TO_FACILITY, "yes");
        returned.put(IIT_MISSED_APPOINTMENT_DATE, "2020-04-08");
        returned.put(FACILITY_RETURN_DATE, "2020-04-07");
        iitVisit("return-invalid", "return", "2020-04-11", 1, true, returned);
        assertFalse(state().isClosed());

        data.execSQL("UPDATE " + IIT + " SET expected_return_date = '2020-04-09'");
        returned.put(FACILITY_RETURN_DATE, "2020-04-08");
        iitVisit("return-valid", "return", "2020-04-11", 2, true, returned);
        assertEquals("I1", state().getStatus());
        assertFalse(state().requiresConfirmation());
        assertFalse(state().isMamaKinaraLinked());
    }

    @Test
    public void voidedIitImportPreservesTheSourceTimestampButSuppliesNoReportDetails() throws Exception {
        String date = "2020-04-10T11:30:00+03:00";
        JSONObject event = new JSONObject().put(EVENT_FORM_SUBMISSION_ID, "source")
                .put(EVENT_BASE_ENTITY_ID, CLIENT).put(EVENT_TYPE, IIT_EVENT)
                .put(EVENT_DATE_TIMESTAMP, date).put(EVENT_VOIDED, true)
                .put("obs", new JSONArray().put(new JSONObject().put("fieldCode", FOLLOW_UP_STATUS)
                        .put("formSubmissionField", FOLLOW_UP_STATUS)
                        .put("values", new JSONArray().put("not_found"))
                        .put("humanReadableValues", new JSONArray().put("Not found"))));
        org.smartregister.domain.Event source = JsonFormUtils.gson.fromJson(
                event.toString(), org.smartregister.domain.Event.class);
        org.smartregister.chw.mothermentor.domain.Visit visit = NCUtils.eventToVisit(source);
        assertEquals(DateTime.parse(date).getMillis(), visit.getDate().getTime());
        assertTrue(visit.getVisitDetails().isEmpty());
    }

    @Test
    public void aCorrectedLegacyAppointmentDateKeepsTheSavedTracingEpisode() throws Exception {
        data.execSQL("DELETE FROM event");
        Map<String, String> agreement = initial("agreed");
        agreement.put(IIT_FOLLOW_UP_SCHEMA, "2");
        agreement.put(IIT_ENROLLMENT_ID, "legacy:" + CLIENT + ":2020-04-08");
        visit("agreement", "agreement", IIT_EVENT, "2020-04-10", 1, true, agreement);
        data.execSQL("UPDATE " + IIT + " SET expected_return_date = '2020-04-09'");
        assertEquals("2020-04-09", state().getMissedAppointmentDate());
        assertEquals("referred", state().getReturnState());
    }

    private void linkMama() throws Exception {
        data.execSQL("INSERT INTO " + MOTHERS + " (base_entity_id, pregnancy_status, is_closed, "
                + "last_interacted_with) VALUES (?, 'pregnant', 0, 1)", new Object[] {CLIENT});
        enrollment(Constants.EVENT_TYPE.MOTHER_MENTOR_ENROLLMENT, "mama-one",
                "2020-04-10T09:00:00+03:00");
    }

    private void enrollment(String eventType, String id, String date) throws Exception {
        JSONObject event = new JSONObject().put(EVENT_FORM_SUBMISSION_ID, id)
                .put(EVENT_DATE_TIMESTAMP, date).put(EVENT_VERSION, 1);
        data.execSQL("INSERT INTO event VALUES (?, ?, ?, ?)",
                new Object[] {CLIENT, eventType, id, event.toString()});
    }

    private void iitVisit(String id, String source, String day, int version, boolean processed,
            Map<String, String> values) throws Exception {
        values.put(IIT_FOLLOW_UP_SCHEMA, "2");
        values.put(IIT_ENROLLMENT_ID, "iit-one");
        visit(id, source, IIT_EVENT, day, version, processed, values);
    }

    private void mamaVisit(String id, String day, String reason) throws Exception {
        Map<String, String> values = new LinkedHashMap<>();
        values.put(ATTENDANCE_TYPE, "repeat");
        values.put(FOLLOW_UP_STATUS, "not_found");
        values.put(MAMA_NOT_FOUND_REASON, reason);
        values.put(MAMA_KITUO_KIPYA, "Referral facility");
        values.put(MAMA_ENROLLMENT_ID, "mama-one");
        visit(id, id, MOTHER_EVENT, day, 1, true, values);
    }

    private void visit(String id, String source, String type, String day, int version,
            boolean processed, Map<String, String> values) throws Exception {
        visit(id, source, type, day, "12:00:00", version, processed, values);
    }

    private void visit(String id, String source, String type, String day, String clock, int version,
            boolean processed, Map<String, String> values) throws Exception {
        values.put(MOTHERMENTOR_VISIT_DATE, day);
        JSONArray answers = new JSONArray();
        for (Map.Entry<String, String> entry : values.entrySet()) {
            answers.put(new JSONObject().put("fieldCode", entry.getKey())
                    .put("values", new JSONArray().put(entry.getValue())));
        }
        String date = day + "T" + clock + "+03:00";
        long time = DateTime.parse(date).getMillis();
        JSONObject event = new JSONObject().put(EVENT_FORM_SUBMISSION_ID, source)
                .put(EVENT_DATE_TIMESTAMP, date).put(EVENT_VERSION, version).put("obs", answers);
        data.execSQL("INSERT INTO visits (visit_id, base_entity_id, visit_type, form_submission_id,"
                + " processed, visit_date, updated_at, created_at, visit_json, pre_processed)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, '')",
                new Object[] {id, CLIENT, type, source, processed ? 1 : 0, time, time, time, event.toString()});
    }

    private static Map<String, String> notFound(String reason) {
        Map<String, String> result = new LinkedHashMap<>();
        result.put(FOLLOW_UP_STATUS, "not_found");
        result.put(IIT_NOT_FOUND_REASON, reason);
        if ("other".equals(reason)) result.put(IIT_NOT_FOUND_OTHER, "Client was unavailable");
        if (reason.startsWith("moved")) result.put(IIT_KITUO_KIPYA, "Referral facility");
        return result;
    }

    private static Map<String, String> initial(String agreement) {
        Map<String, String> result = new LinkedHashMap<>();
        result.put(FOLLOW_UP_STATUS, "found");
        result.put(SERVICE_INTERRUPTION_REASON, "forgot");
        result.put(IIT_RETURN_AGREEMENT, agreement);
        return result;
    }

    private static Map<String, String> notReturned() {
        Map<String, String> result = new LinkedHashMap<>();
        result.put(FOLLOW_UP_STATUS, "found");
        result.put(RETURNED_TO_FACILITY, "no");
        result.put(IIT_NOT_RETURNED_REASON, "forgot");
        return result;
    }

    private MotherMentorIitState state() {
        return MotherMentorIitRepository.getState(db, CLIENT, null);
    }

    private String field(String table, String field) {
        try (Cursor rows = data.rawQuery("SELECT " + field + " FROM " + table
                + " WHERE base_entity_id = ?", new String[] {CLIENT})) {
            assertTrue(rows.moveToFirst());
            return rows.getString(0);
        }
    }
}
