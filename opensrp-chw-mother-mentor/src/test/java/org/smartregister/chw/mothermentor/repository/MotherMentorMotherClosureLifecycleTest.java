package org.smartregister.chw.mothermentor.repository;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.*;

import android.app.Application;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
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
import org.smartregister.chw.mothermentor.util.Constants;
import org.smartregister.chw.mothermentor.util.MotherMentorMotherClosure;
import org.smartregister.chw.mothermentor.util.MotherMentorMotherClosure.VisitOutcome;
import org.smartregister.chw.mothermentor.util.MotherMentorVisitCompletion;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.smartregister.chw.mothermentor.MotherMentorLibrary;
import org.smartregister.chw.mothermentor.dao.MotherMentorMotherVisitDao;
import org.smartregister.chw.mothermentor.repository.MotherMentorMotherResultEvent.Answers;
import org.smartregister.chw.mothermentor.repository.MotherMentorMotherResultEvent.Entry;
import org.smartregister.chw.mothermentor.util.MotherMentorHeiSchedule.Stage;
import org.smartregister.chw.mothermentor.util.MotherMentorMotherChildUtilsTest;
import org.smartregister.chw.mothermentor.domain.Visit;
import org.smartregister.chw.mothermentor.util.NCUtils;
import org.smartregister.domain.db.EventClient;
import org.smartregister.repository.AllSharedPreferences;
import org.smartregister.repository.BaseRepository;
import org.smartregister.repository.Repository;
import org.smartregister.sync.helper.ECSyncHelper;
import org.robolectric.util.ReflectionHelpers;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, manifest = Config.NONE)
public class MotherMentorMotherClosureLifecycleTest {
    private SQLiteDatabase data;
    private net.zetetic.database.sqlcipher.SQLiteDatabase db;
    private MotherMentorLibrary previous;

    @Before
    public void setUp() throws Exception {
        data = SQLiteDatabase.create(null);
        data.execSQL(
                "CREATE TABLE ec_mothermentor_enrollment (base_entity_id TEXT, pregnancy_status TEXT,"
                + " child_dob TEXT, event_date TEXT, enrollment_date TEXT, last_interacted_with INTEGER, is_closed INTEGER)");
        data.execSQL(
                "CREATE TABLE ec_family_member (base_entity_id TEXT, relational_id TEXT, date_died TEXT)");
        data.execSQL(
                "CREATE TABLE event (baseEntityId TEXT, eventType TEXT, eventDate TEXT, formSubmissionId TEXT, json TEXT)");
        data.execSQL("CREATE TABLE visits (visit_id TEXT, base_entity_id TEXT, visit_type TEXT,"
                + " form_submission_id TEXT, processed INTEGER, visit_date INTEGER, updated_at INTEGER,"
                + " created_at INTEGER, visit_json TEXT, pre_processed TEXT, visit_group TEXT, parent_visit_id TEXT)");
        data.execSQL("CREATE TABLE visit_details (visit_id TEXT)");
        data.execSQL("INSERT INTO ec_mothermentor_enrollment VALUES ('mother','pregnant','',"
                + "'2026-07-01T08:00:00.000+03:00','2026-07-01',1,0)");
        data.execSQL("INSERT INTO ec_family_member VALUES ('mother','household','')");
        db = mock(net.zetetic.database.sqlcipher.SQLiteDatabase.class);
        when(db.rawQuery(anyString(), nullable(String[].class)))
                .thenAnswer(call -> data.rawQuery(call.getArgument(0), call.getArgument(1)));
        doAnswer(call -> {
            data.execSQL(call.getArgument(0));
            return null;
        })
                .when(db)
                .execSQL(anyString());
        doAnswer(call -> {
            data.execSQL(call.getArgument(0), call.getArgument(1));
            return null;
        })
                .when(db)
                .execSQL(anyString(), any(Object[].class));
        when(db.update(anyString(), any(ContentValues.class), anyString(), any(String[].class)))
                .thenAnswer(call -> data.update(call.getArgument(0), call.getArgument(1),
                                call.getArgument(2), call.getArgument(3)));
        when(db.insert(anyString(), nullable(String.class), any(ContentValues.class)))
                .thenAnswer(call -> data.insert(
                                call.getArgument(0), call.getArgument(1), call.getArgument(2)));
        when(db.delete(anyString(), anyString(), any(String[].class)))
                .thenAnswer(call -> data.delete(
                                call.getArgument(0), call.getArgument(1), call.getArgument(2)));
        when(db.inTransaction()).thenAnswer(call -> data.inTransaction());
        doAnswer(call -> {
            data.beginTransaction();
            return null;
        })
                .when(db)
                .beginTransaction();
        doAnswer(call -> {
            data.setTransactionSuccessful();
            return null;
        })
                .when(db)
                .setTransactionSuccessful();
        doAnswer(call -> {
            data.endTransaction();
            return null;
        })
                .when(db)
                .endTransaction();
        enrollment("one", "2026-07-01T08:00:00.000+03:00");
        previous = ReflectionHelpers.getStaticField(MotherMentorLibrary.class, "instance");
        MotherMentorLibrary library = mock(MotherMentorLibrary.class);
        when(library.getSourceDateFormat()).thenReturn("dd-MM-yyyy");
        when(library.getSaveDateFormat()).thenReturn("yyyy-MM-dd");
        Repository repository = mock(Repository.class);
        when(library.getRepository()).thenReturn(repository);
        when(repository.getWritableDatabase()).thenReturn(db);
        when(library.visitRepository()).thenReturn(new FixtureVisits());
        when(library.visitDetailsRepository()).thenReturn(mock(VisitDetailsRepository.class));
        ReflectionHelpers.setStaticField(MotherMentorLibrary.class, "instance", library);
    }

    @After
    public void tearDown() {
        ReflectionHelpers.setStaticField(MotherMentorLibrary.class, "instance", previous);
        data.close();
    }

    @Test
    public void completingAndDeletingTheThreeMonthVisitRebuildsClosureFromFinalizedHistory()
            throws Exception {
        visit("one", "one", "one", "2026-07-02", 1, true, other());
        visit("two", "two", "one", "2026-07-03", 1, true, other());
        visit("draft", "three", "one", "2026-10-04", 1, false, other());
        MotherMentorMotherClosureRepository.upgrade(db);
        assertEquals("active", column(MAMA_STATUS));
        FixtureVisits visits = new FixtureVisits();
        visits.completeProcessing("draft");
        assertEquals("not_found_other_3", column(MAMA_STATUS));
        assertEquals("1", column(IS_CLOSED));
        visits.deleteVisit("draft");
        assertEquals("active", column(MAMA_STATUS));
        assertEquals("0", column(IS_CLOSED));
        assertEquals("2", column(MAMA_COUNTER_NYINGINE));
        assertEquals(2, count("visits"));
    }

    @Test
    public void savingFinalizedEvidenceUpdatesClosureWithoutAnExtraProcessingPass()
            throws Exception {
        visit("one", "one", "one", "2026-07-02", 1, true, other());
        visit("two", "two", "one", "2026-07-03", 1, true, other());
        MotherMentorMotherClosureRepository.upgrade(db);
        visit("third", "three", "one", "2026-10-04", 1, true, other());
        FixtureVisits visits = new FixtureVisits();
        Visit finalized = visits.getVisitByVisitId("third");
        data.delete("visits", "visit_id = ?", new String[] {"third"});
        visits.addVisit(finalized, db);
        assertEquals("not_found_other_3", column(MAMA_STATUS));
        assertEquals(3, count("visits"));
    }

    @Test
    public void synchronizedCorrectionRebuildsClosureUsingTheUpdatedCanonicalVisit()
            throws Exception {
        visit("one", "one", "one", "2026-07-02", 1, true, other());
        visit("two", "two", "one", "2026-07-03", 1, true, other());
        visit("third", "three", "one", "2026-10-04", 1, true, other());
        MotherMentorMotherClosureRepository.upgrade(db);
        assertEquals("not_found_other_3", column(MAMA_STATUS));
        Map<String, String> answers = found();
        answers.put(MAMA_ENROLLMENT_ID, "one");
        answers.put(MOTHERMENTOR_VISIT_DATE, "2026-10-04");
        JSONObject json = new JSONObject()
                                    .put("baseEntityId", "mother")
                                    .put("eventType", Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES)
                                    .put("formSubmissionId", "three")
                                    .put("version", 2)
                                    .put("eventDate", "2026-10-04T14:00:00.000+03:00")
                                    .put("obs", obs(answers));
        org.smartregister.domain.Event event = org.smartregister.util.JsonFormUtils.gson.fromJson(
                json.toString(), org.smartregister.domain.Event.class);
        NCUtils.processHomeVisit(new EventClient(event), db);
        assertEquals("active", column(MAMA_STATUS));
        assertEquals("0", column(IS_CLOSED));
        assertEquals(3, count("visits"));
        assertEquals("third", new FixtureVisits().getVisitByFormSubmissionID("three").getVisitId());
    }

    @Test
    public void householdEnrollmentReplayRebuildsOnlyMothersInTheCurrentFamily() throws Exception {
        visit("one", "one", "one", "2026-07-02", 1, true, other());
        visit("two", "two", "one", "2026-07-03", 1, true, other());
        visit("three", "three", "one", "2026-10-04", 1, true, other());
        MotherMentorMotherClosureRepository.upgrade(db);
        data.execSQL("UPDATE ec_mothermentor_enrollment SET is_closed=0,mama_status='active'");
        MotherMentorMotherClosureRepository.rebuildForHousehold(db, "different-household");
        assertEquals("0", column(IS_CLOSED));
        MotherMentorMotherClosureRepository.rebuildForHousehold(db, "household");
        assertEquals("1", column(IS_CLOSED));
        assertEquals("not_found_other_3", column(MAMA_STATUS));
    }

    @Test
    public void sameDayBirthResultReplaysAndKeepsAnExistingReceiptOnCorrection() throws Exception {
        LocalDate today = LocalDate.now();
        LocalDate birthSample = today.minusDays(42);
        String episode = setupPostpartumEnrollment(birthSample);
        Map<String, String> answers = MotherMentorMotherChildUtilsTest.test("six_weeks", "pending", today);
        answers.put(MAMA_TAREHE_KUJIFUNGUA, birthSample.toString());
        answers.put(MAMA_BIRTH_TEST_WORKFLOW, "true");
        answers.put(MAMA_BIRTH_TEST_DONE, "yes");
        answers.put(MAMA_BIRTH_TEST_DATE, birthSample.toString());
        answers.put(MAMA_BIRTH_TEST_RESULT, "pending");
        // Existing visit serialization can write the device's wall time as if it were UTC.
        visit("sample", "sample-source", episode, today.toString(), 1, true, answers,
                DateTime.now(DateTimeZone.UTC).plusHours(3).toString());
        MotherMentorMotherClosureRepository.upgrade(db);
        stubResultEventWrites();

        List<Entry> before = MotherMentorMotherResultEvent.visible(db, "mother", today);
        assertEquals(2, before.size());
        Entry birth = before.get(0);
        assertEquals(Stage.AT_BIRTH, birth.getSample().getStage());
        assertTrue(MotherMentorMotherResultEvent.save(db, "mother", birth.getId(), birth.getRevision(),
                new Answers("negative", null, "", "")));

        List<Entry> after = MotherMentorMotherResultEvent.visible(db, "mother", today);
        assertEquals(2, after.size());
        assertEquals(Stage.SIX_WEEKS, after.get(0).getSample().getStage());
        assertFalse(after.get(0).isRecorded());
        Entry recorded = after.get(1);
        assertEquals(Stage.AT_BIRTH, recorded.getSample().getStage());
        assertEquals(birthSample, recorded.getSample().getTestDate());
        assertNull(recorded.getAnswers().getReceivedDate());
        assertEquals(1, count("visits"));
        assertEquals(1, count("event"));

        String legacyReceipt = today.minusDays(2).toString("dd-MM-yyyy");
        JSONObject oldEvent;
        try (Cursor row = data.rawQuery("SELECT json FROM event WHERE formSubmissionId = ?",
                new String[] {recorded.getId()})) {
            assertTrue(row.moveToFirst());
            oldEvent = new JSONObject(row.getString(0));
        }
        oldEvent.getJSONArray("obs").put(new JSONObject().put("fieldCode", MTOTO_RESULT_RECEIVED_DATE)
                .put("formSubmissionField", MTOTO_RESULT_RECEIVED_DATE)
                .put("values", new JSONArray().put(legacyReceipt)));
        ContentValues stored = new ContentValues();
        stored.put("json", oldEvent.toString());
        data.update("event", stored, "formSubmissionId = ?", new String[] {recorded.getId()});
        assertTrue(MotherMentorMotherResultEvent.save(db, "mother", recorded.getId(), recorded.getRevision(),
                new Answers("negative", null, "", "")));
        MotherMentorMotherResultEvent.rebuild(db, "mother");
        List<Entry> history = MotherMentorMotherResultEvent.history(db, "mother", today);
        assertEquals(1, history.size());
        assertEquals(recorded.getId(), history.get(0).getId());
        assertEquals(recorded.getRecordedAt(), history.get(0).getRecordedAt());
        assertEquals(today.minusDays(2), history.get(0).getAnswers().getReceivedDate());
        try (Cursor row = data.rawQuery("SELECT json FROM event WHERE formSubmissionId = ?",
                new String[] {recorded.getId()})) {
            assertTrue(row.moveToFirst());
            JSONArray observations = new JSONObject(row.getString(0)).getJSONArray("obs");
            assertEquals(legacyReceipt, MotherMentorVisitCompletion.observationValues(observations)
                    .get(MTOTO_RESULT_RECEIVED_DATE));
        }
        assertTrue(history.get(0).isCorrected());
        assertEquals(Stage.SIX_WEEKS, MotherMentorMotherResultEvent.pending(db, "mother", today).get(0).getStage());
        assertEquals(1, count("visits"));
        assertEquals(1, count("event"));
    }

    @Test
    public void profileResultCorrectsTheSameEventAndReopensTheCardWithoutAddingAVisit() throws Exception {
        LocalDate today = LocalDate.now();
        LocalDate sampleDate = today.minusDays(16);
        setupPendingProfileTest(sampleDate);
        stubResultEventWrites();

        Entry pending = MotherMentorMotherResultEvent.visible(db, "mother", today).get(0);
        String id = pending.getId();
        assertEquals(Stage.SIX_WEEKS, pending.getSample().getStage());
        assertFalse(pending.isRecorded());
        assertTrue(MotherMentorMotherResultEvent.save(db, "mother", id, 0,
                new Answers("positive", today.minusDays(1), "yes", "positive")));
        assertEquals("1", column(IS_CLOSED));
        assertEquals(today.toString(), column(MAMA_TAREHE_YA_KUFUNGWA));
        Entry recorded = MotherMentorMotherResultEvent.visible(db, "mother", today).get(0);
        assertNotNull(recorded);
        assertTrue(recorded.isRecorded());
        assertFalse(recorded.isCorrected());
        assertNull(MotherMentorMotherResultEvent.editable(db, "mother", recorded.getId(), today.plusDays(1)));

        assertTrue(MotherMentorMotherResultEvent.save(db, "mother", recorded.getId(), recorded.getRevision(),
                new Answers("negative", today, "yes", "positive")));
        assertFalse(MotherMentorMotherResultEvent.save(db, "mother", recorded.getId(), recorded.getRevision(),
                new Answers("positive", today, "yes", "positive")));
        assertEquals("0", column(IS_CLOSED));
        assertEquals(1, count("visits"));
        assertEquals(1, count("event"));
        Entry corrected = MotherMentorMotherResultEvent.history(db, "mother", today).get(0);
        assertTrue(corrected.isCorrected());
        assertEquals(recorded.getId(), corrected.getId());
        assertEquals("negative", corrected.getAnswers().getResult());
        assertNull(corrected.getAnswers().getReceivedDate());
        assertEquals("", corrected.getAnswers().getConfirmationResult());
        assertTrue(MotherMentorMotherResultEvent.visible(db, "mother", today.plusDays(1)).isEmpty());
        assertEquals(1, MotherMentorMotherResultEvent.history(db, "mother", today.plusDays(1)).size());
    }

    @Test
    public void aNegativeConfirmationResolvesFollowUpWithoutChangingTheOriginalPositiveResult() throws Exception {
        LocalDate today = LocalDate.now();
        setupPendingProfileTest(today.minusDays(2));
        stubResultEventWrites();

        Entry pending = MotherMentorMotherResultEvent.visible(db, "mother", today).get(0);
        String id = pending.getId();
        assertFalse(MotherMentorMotherResultEvent.save(db, "mother", id, 0,
                new Answers("positive", today, "yes", "")));
        assertTrue(MotherMentorMotherResultEvent.save(db, "mother", id, 0,
                new Answers("positive", today, "no", "")));
        assertEquals("0", column(IS_CLOSED));
        Entry confirmation = MotherMentorMotherResultEvent.visible(db, "mother", today.plusDays(1)).get(0);
        assertTrue(confirmation.getSample().isAwaitingConfirmation());
        assertNotEquals(id, confirmation.getId());

        Entry recorded = MotherMentorMotherResultEvent.history(db, "mother", today).get(0);
        assertTrue(MotherMentorMotherResultEvent.save(db, "mother", recorded.getId(), recorded.getRevision(),
                new Answers("positive", today, "yes", "negative")));
        MotherMentorMotherChildRepository.State state =
                MotherMentorMotherChildRepository.getState(db, "mother", null);
        assertEquals("positive", state.getTests().get(Stage.SIX_WEEKS).getResult());
        assertFalse(state.getTests().get(Stage.SIX_WEEKS).requiresFollowUp());
        assertTrue(MotherMentorMotherResultEvent.visible(db, "mother", today.plusDays(1)).isEmpty());
    }

    @Test
    public void separateConfirmationKeepsItsOwnDatesAndDoesNotReplaceScreeningInHistory() throws Exception {
        LocalDate today = LocalDate.now();
        LocalDate sampleDate = today.minusDays(3);
        LocalDate screeningReceipt = today.minusDays(2);
        setupPendingProfileTest(sampleDate);
        stubResultEventWrites();

        Entry pending = MotherMentorMotherResultEvent.visible(db, "mother", today).get(0);
        assertTrue(MotherMentorMotherResultEvent.save(db, "mother", pending.getId(), pending.getRevision(),
                new Answers("positive", screeningReceipt, "no", "")));

        List<Entry> queue = MotherMentorMotherResultEvent.visible(db, "mother", today);
        assertEquals(2, queue.size());
        Entry confirmation = queue.get(0);
        Entry screening = queue.get(1);
        assertTrue(confirmation.getSample().isAwaitingConfirmation());
        assertFalse(confirmation.isRecorded());
        assertTrue(screening.isRecorded());
        assertNull(screening.getAnswers().getReceivedDate());
        assertEquals(screening.getId(),
                MotherMentorMotherResultEvent.editable(db, "mother", screening.getId(), today).getId());

        assertTrue(MotherMentorMotherResultEvent.save(db, "mother", confirmation.getId(), confirmation.getRevision(),
                new Answers("positive", today, "", "")));
        assertEquals("1", column(IS_CLOSED));
        List<Entry> history = MotherMentorMotherResultEvent.history(db, "mother", today);
        assertEquals(2, history.size());
        Entry savedConfirmation = history.get(1);
        assertNotEquals(screening.getId(), savedConfirmation.getId());
        assertEquals(sampleDate, savedConfirmation.getSample().getTestDate());
        assertEquals(today, savedConfirmation.getRecordedDate());
        assertNull(savedConfirmation.getAnswers().getReceivedDate());
        assertEquals(2, MotherMentorMotherResultEvent.visible(db, "mother", today).size());

        LocalDate correctedReceipt = today.minusDays(1);
        assertTrue(MotherMentorMotherResultEvent.save(db, "mother", savedConfirmation.getId(),
                savedConfirmation.getRevision(), new Answers("negative", correctedReceipt, "", "")));
        assertEquals("0", column(IS_CLOSED));
        assertEquals(1, count("visits"));
        assertEquals(2, count("event"));
        List<Entry> nextDay = MotherMentorMotherResultEvent.history(db, "mother", today.plusDays(1));
        assertEquals(2, nextDay.size());
        assertEquals(screening.getId(), nextDay.get(0).getId());
        assertEquals(sampleDate, nextDay.get(0).getSample().getTestDate());
        assertNull(nextDay.get(0).getAnswers().getReceivedDate());
        assertEquals("positive", nextDay.get(0).getAnswers().getResult());
        assertFalse(nextDay.get(0).isCorrected());
        Entry corrected = nextDay.get(1);
        assertEquals(savedConfirmation.getId(), corrected.getId());
        assertEquals(savedConfirmation.getRecordedAt(), corrected.getRecordedAt());
        assertNull(corrected.getAnswers().getReceivedDate());
        assertEquals("negative", corrected.getAnswers().getResult());
        assertTrue(corrected.isCorrected());
        assertTrue(MotherMentorMotherResultEvent.visible(db, "mother", today.plusDays(1)).isEmpty());
    }

    @Test
    public void aVisitThatClosedChildFollowUpIsEligibleForCorrectionOnlyOnTheVisitDate() throws Exception {
        LocalDate today = LocalDate.now();
        String episode = setupPostpartumEnrollment(today.minusMonths(2));
        Map<String, String> answers = MotherMentorMotherChildUtilsTest.child(today.minusMonths(2));
        answers.put(MAMA_CHILD_STATUS, "deceased");
        answers.put(MAMA_TAREHE_MTOTO_ALIFARIKI, today.toString());
        visit("closing", "closing-source", episode, today.toString(), 1, true, answers);
        MotherMentorMotherClosureRepository.upgrade(db);
        assertEquals(MotherMentorMotherClosure.CHILD_DECEASED, column(MAMA_STATUS));

        Visit closing = new FixtureVisits().getVisitByVisitId("closing");
        assertTrue(MotherMentorMotherClosureRepository.isSameDayClosingVisit(db, closing, today));
        assertFalse(MotherMentorMotherClosureRepository.isSameDayClosingVisit(db, closing, today.plusDays(1)));
        answers.put(MAMA_CHILD_STATUS, "alive");
        answers.put(MAMA_HEI_TEST_DONE, "no");
        answers.remove(MAMA_TAREHE_MTOTO_ALIFARIKI);
        data.delete("visits", "visit_id = ?", new String[] {"closing"});
        visit("closing", "closing-source", episode, today.toString(), 2, true, answers);
        MotherMentorMotherClosureRepository.rebuild(db, "mother");
        assertEquals("0", column(IS_CLOSED));
        assertEquals(1, count("visits"));
    }

    private void setupPendingProfileTest(LocalDate sampleDate) throws Exception {
        LocalDate dob = sampleDate.minusWeeks(6);
        String episode = setupPostpartumEnrollment(dob);
        Map<String, String> pending = MotherMentorMotherChildUtilsTest.test("six_weeks", "pending", sampleDate);
        pending.put(MAMA_TAREHE_KUJIFUNGUA, dob.toString());
        visit("sample", "sample-source", episode, sampleDate.toString(), 1, true, pending);
        MotherMentorMotherClosureRepository.upgrade(db);
    }

    private String setupPostpartumEnrollment(LocalDate dob) {
        data.delete("event", null, null);
        data.execSQL("UPDATE ec_mothermentor_enrollment SET pregnancy_status = 'breast_feeding', "
                + "child_dob = ?, event_date = ?, enrollment_date = ?",
                new Object[] {dob.toString(), dob.plusDays(1).toString(), dob.plusDays(1).toString()});
        return MotherMentorMotherVisitDao.getContext(db, "mother").getEnrollmentId();
    }

    private void stubResultEventWrites() {
        MotherMentorLibrary library = MotherMentorLibrary.getInstance();
        org.smartregister.Context context = mock(org.smartregister.Context.class);
        ECSyncHelper sync = mock(ECSyncHelper.class);
        when(library.context()).thenReturn(context);
        when(context.allSharedPreferences()).thenReturn(mock(AllSharedPreferences.class));
        when(library.getEcSyncHelper()).thenReturn(sync);
        doAnswer(call -> {
            JSONObject event = call.getArgument(1);
            String id = event.getString("formSubmissionId");
            data.delete("event", "formSubmissionId = ?", new String[] {id});
            data.execSQL("INSERT INTO event VALUES (?,?,?,?,?)", new Object[] {
                    call.getArgument(0), event.getString("eventType"), event.getString("eventDate"), id,
                    event.toString()});
            return null;
        }).when(sync).addEvent(eq("mother"), any(JSONObject.class), eq(BaseRepository.TYPE_Unsynced));
    }

    private final class FixtureVisits extends VisitRepository {
        @Override
        public net.zetetic.database.sqlcipher.SQLiteDatabase getReadableDatabase() {
            return db;
        }
        @Override
        public net.zetetic.database.sqlcipher.SQLiteDatabase getWritableDatabase() {
            return db;
        }
        @Override
        public Visit getVisitByVisitId(String id) {
            return one("visit_id", id);
        }
        @Override
        public Visit getVisitByFormSubmissionID(String id) {
            return one("form_submission_id", id);
        }
        private Visit one(String column, String id) {
            java.util.List<Visit> visits = readVisits(data.rawQuery(
                    "SELECT * FROM visits WHERE " + column + " = ?", new String[] {id}));
            return visits.isEmpty() ? null : visits.get(0);
        }
    }

    private static Map<String, String> other() {
        Map<String, String> v = new HashMap<>();
        v.put(ATTENDANCE_TYPE, "repeat");
        v.put(FOLLOW_UP_STATUS, "not_found");
        v.put(MAMA_NOT_FOUND_REASON, "other");
        v.put(MAMA_SABABU_NYINGINE_TEXT, "away");
        return v;
    }
    private static Map<String, String> found() {
        Map<String, String> v = other();
        v.put(FOLLOW_UP_STATUS, "found");
        v.put(VISIT_PREGNANCY_STATUS, "pregnant");
        return v;
    }
    private void enrollment(String source, String date) throws Exception {
        JSONObject event = new JSONObject()
                .put("formSubmissionId", source)
                .put("eventDate", date)
                .put("obs",
                                            obs(java.util.Collections.singletonMap(
                                                    PREGNANCY_STATUS, "pregnant")));
        data.execSQL("INSERT INTO event VALUES (?,?,?,?,?)",
                new Object[] {"mother", Constants.EVENT_TYPE.MOTHER_MENTOR_ENROLLMENT, date, source,
                        event.toString()});
    }
    private void visit(String id, String source, String episode, String date, int version,
            boolean processed, Map<String, String> values) throws Exception {
        visit(id, source, episode, date, version, processed, values, date + "T14:00:00.000+03:00");
    }

    private void visit(String id, String source, String episode, String date, int version,
            boolean processed, Map<String, String> values, String eventTime) throws Exception {
        Map<String, String> all = new HashMap<>(values);
        all.put(MAMA_ENROLLMENT_ID, episode);
        all.put(MOTHERMENTOR_VISIT_DATE, date);
        JSONObject event = new JSONObject()
                .put("formSubmissionId", source)
                .put("eventDate", eventTime)
                .put("version", version)
                .put("obs", obs(all));
        data.execSQL(
                "INSERT INTO visits (visit_id,base_entity_id,visit_type,form_submission_id,processed,visit_date,updated_at,created_at,visit_json,pre_processed) VALUES (?,?,?,?,?,?,?,?,?,?)",
                new Object[] {id, "mother", Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES, source,
                        processed ? 1 : 0, new LocalDate(date).toDate().getTime(), version, version,
                        event.toString(), ""});
    }
    private static JSONArray obs(Map<String, String> values) throws Exception {
        JSONArray obs = new JSONArray();
        for (Map.Entry<String, String> e : values.entrySet()) {
            obs.put(new JSONObject()
                            .put("fieldCode", e.getKey())
                            .put("formSubmissionField", e.getKey())
                            .put("values", new JSONArray().put(e.getValue()))
                            .put("humanReadableValues", new JSONArray().put(e.getValue())));
        }
        return obs;
    }
    private String column(String key) {
        try (Cursor c = data.rawQuery("SELECT " + key + " FROM ec_mothermentor_enrollment", null)) {
            assertTrue(c.moveToFirst());
            return c.getString(0);
        }
    }
    private int count(String table) {
        try (Cursor c = data.rawQuery("SELECT COUNT(*) FROM " + table, null)) {
            assertTrue(c.moveToFirst());
            return c.getInt(0);
        }
    }
}
