package org.smartregister.chw.mothermentor.interactor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.app.Application;
import android.database.sqlite.SQLiteDatabase;
import android.widget.TextView;

import com.google.gson.Gson;

import org.joda.time.LocalDate;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import org.smartregister.chw.mothermentor.MotherMentorLibrary;
import org.smartregister.chw.mothermentor.activity.BaseMotherMentorVisitActivity;
import org.smartregister.chw.mothermentor.adapter.BaseMotherMentorVisitAdapter;
import org.smartregister.chw.mothermentor.contract.BaseMotherMentorVisitContract;
import org.smartregister.chw.mothermentor.dao.MotherMentorPartnerFollowUpDao;
import org.smartregister.chw.mothermentor.domain.MemberObject;
import org.smartregister.chw.mothermentor.domain.Visit;
import org.smartregister.chw.mothermentor.domain.VisitDetail;
import org.smartregister.chw.mothermentor.model.BaseMotherMentorVisitAction;
import org.smartregister.chw.mothermentor.repository.VisitDetailsRepository;
import org.smartregister.chw.mothermentor.util.AppExecutors;
import org.smartregister.chw.mothermentor.util.Constants;
import org.smartregister.chw.mothermentor.util.DBConstants;
import org.smartregister.chw.mothermentor.util.MotherMentorFollowUpType;
import org.smartregister.chw.mothermentor.util.MotherMentorJsonFormUtils;
import org.smartregister.chw.mothermentor.util.MotherMentorPartnerFollowUpVisitUtils;
import org.smartregister.chw.mothermentor.util.MotherMentorPartnerClosure;
import org.smartregister.chw.mothermentor.util.MotherMentorVisitCompletion;
import org.smartregister.chw.mothermentor.util.NCUtils;
import org.smartregister.clientandeventmodel.Event;
import org.smartregister.clientandeventmodel.Obs;
import org.smartregister.repository.AllSharedPreferences;
import org.smartregister.repository.Repository;
import org.smartregister.util.FormUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, manifest = Config.NONE)
public class PartnerFollowUpWorkflowInteractorTest {
    private MotherMentorLibrary previousLibrary;
    private FormUtils previousForms;
    private FormUtils forms;
    private VisitDetailsRepository detailsRepository;
    private TestInteractor interactor;
    private LinkedHashMap<String, BaseMotherMentorVisitAction> actions;
    private SQLiteDatabase data;

    @Before
    public void setUp() throws Exception {
        previousLibrary = ReflectionHelpers.getStaticField(MotherMentorLibrary.class, "instance");
        MotherMentorLibrary library = mock(MotherMentorLibrary.class);
        org.smartregister.Context context = mock(org.smartregister.Context.class);
        when(library.context()).thenReturn(context);
        when(library.getSourceDateFormat()).thenReturn("dd-MM-yyyy");
        when(library.getSaveDateFormat()).thenReturn("yyyy-MM-dd");
        data = SQLiteDatabase.create(null);
        data.execSQL("CREATE TABLE event (baseEntityId TEXT, eventType TEXT, formSubmissionId TEXT, json TEXT)");
        String enrollment = new JSONObject()
                .put(DBConstants.KEY.EVENT_FORM_SUBMISSION_ID, "test-partner-enrollment")
                .put(DBConstants.KEY.EVENT_DATE_TIMESTAMP, "2025-01-01T08:00:00.000+03:00")
                .put("version", 1).toString();
        data.execSQL("INSERT INTO event VALUES (?, ?, ?, ?)", new Object[] {
                "partner", Constants.EVENT_TYPE.MOTHER_MENTOR_ENROLL_PARTNER, "test-partner-enrollment", enrollment});
        net.zetetic.database.sqlcipher.SQLiteDatabase db = mock(net.zetetic.database.sqlcipher.SQLiteDatabase.class);
        when(db.rawQuery(anyString(), nullable(String[].class)))
                .thenAnswer(call -> data.rawQuery(call.getArgument(0), call.getArgument(1)));
        Repository repository = mock(Repository.class);
        when(repository.getReadableDatabase()).thenReturn(db);
        when(library.getRepository()).thenReturn(repository);
        when(context.applicationContext()).thenReturn(RuntimeEnvironment.application);
        detailsRepository = mock(VisitDetailsRepository.class);
        when(detailsRepository.getVisits(anyString())).thenReturn(Collections.emptyList());
        when(library.visitDetailsRepository()).thenReturn(detailsRepository);
        ReflectionHelpers.setStaticField(MotherMentorLibrary.class, "instance", library);
        previousForms = ReflectionHelpers.getStaticField(FormUtils.class, "instance");
        forms = mock(FormUtils.class);
        when(forms.getFormJson(anyString())).thenAnswer(invocation -> {
            String language = RuntimeEnvironment.application.getResources().getConfiguration().locale.getLanguage();
            String folder = "sw".equals(language) ? "json.form-sw" : "json.form";
            try (Scanner scanner = new Scanner(RuntimeEnvironment.application.getAssets()
                    .open(folder + "/" + invocation.getArgument(0) + ".json"), "UTF-8")) {
                return new JSONObject(scanner.useDelimiter("\\A").next());
            }
        });
        ReflectionHelpers.setStaticField(FormUtils.class, "instance", forms);
    }

    @After
    public void tearDown() {
        data.close();
        ReflectionHelpers.setStaticField(MotherMentorLibrary.class, "instance", previousLibrary);
        ReflectionHelpers.setStaticField(FormUtils.class, "instance", previousForms);
    }

    @Test
    @Config(qualifiers = "en")
    public void englishTracingRequiresAgreementOrMissingReasonAndKeepsCommentsOptional() throws Exception {
        tracingBranches();
    }

    @Test
    @Config(qualifiers = "sw")
    public void swahiliTracingRequiresAgreementOrMissingReasonAndKeepsCommentsOptional() throws Exception {
        tracingBranches();
    }

    private void tracingBranches() throws Exception {
        start(false);
        assertVisible("mothermentor_partner_follow_up_status", true);
        assertVisible("mothermentor_partner_arrival", false);
        assertVisible("mothermentor_partner_education", false);
        assertVisible("mothermentor_partner_follow_up_comment", false);
        assertVisitCanBeSubmitted(false);
        answer("mothermentor_partner_follow_up_status", "follow_up_status", "found");
        assertStatus("mothermentor_partner_follow_up_status", false);
        assertVisitCanBeSubmitted(false);
        answer("mothermentor_partner_follow_up_status", "partner_facility_agreement", "agreed");
        assertStatus("mothermentor_partner_follow_up_status", false);
        assertVisitCanBeSubmitted(false);
        answer("mothermentor_partner_follow_up_status", "partner_testing_referral_given", "no");
        assertStatus("mothermentor_partner_follow_up_status", true);
        assertVisible("mothermentor_partner_education", true);
        assertVisible("mothermentor_partner_arrival", false);
        answer("mothermentor_partner_education", "partner_education_provided", "yes",
                "partner_education_topics", new JSONArray().put("hiv"));
        assertStatus("mothermentor_partner_education", true);
        assertVisible("mothermentor_partner_follow_up_comment", false);
        assertVisitCanBeSubmitted(true);
        answer("mothermentor_partner_follow_up_status", "comments", "Follow-up notes");
        assertEquals("", observation(interactor.event(), DBConstants.KEY.PARTNER_FOLLOW_UP_END));
        answer("mothermentor_partner_follow_up_status", "partner_facility_agreement", "refused");
        assertEquals("", value("mothermentor_partner_follow_up_status", "partner_testing_referral_given"));
        assertStatus("mothermentor_partner_follow_up_status", true);
        answer("mothermentor_partner_follow_up_status", "follow_up_status", "not_found",
                "partner_not_found_reason", "other");
        assertStatus("mothermentor_partner_follow_up_status", false);
        assertVisible("mothermentor_partner_education", false);
        assertVisible("mothermentor_partner_follow_up_comment", false);
        assertNull(action("mothermentor_partner_education").getJsonPayload());
        assertEquals("", value("mothermentor_partner_follow_up_status", "partner_facility_agreement"));
        assertEquals("Follow-up notes", value("mothermentor_partner_follow_up_status", "comments"));
        assertVisitCanBeSubmitted(false);
        answer("mothermentor_partner_follow_up_status", "partner_not_found_reason_other", "Away for work");
        assertStatus("mothermentor_partner_follow_up_status", true);
        answer("mothermentor_partner_follow_up_status", "partner_not_found_reason", "moved");
        assertStatus("mothermentor_partner_follow_up_status", false);
        answer("mothermentor_partner_follow_up_status", DBConstants.KEY.FOLLOW_UP_MOVED_AREA, "Test ward");
        assertEquals("Test ward", observation(aggregateNativeEvent(), DBConstants.KEY.FOLLOW_UP_MOVED_AREA));
        answer("mothermentor_partner_follow_up_status", "partner_not_found_reason", "travelled");
        assertStatus("mothermentor_partner_follow_up_status", true);
        assertEquals("", value("mothermentor_partner_follow_up_status", "partner_not_found_reason_other"));
        answer("mothermentor_partner_follow_up_status", "partner_not_found_reason", "deceased");
        assertStatus("mothermentor_partner_follow_up_status", false);
        answer("mothermentor_partner_follow_up_status", DBConstants.KEY.MOTHERMENTOR_DEATH_DATE,
                LocalDate.now().minusDays(1).toString("dd-MM-yyyy"));
        assertStatus("mothermentor_partner_follow_up_status", true);
        assertEquals("", value("mothermentor_partner_follow_up_status", "partner_not_found_reason_other"));
        assertEquals("deceased", observation(interactor.event(), DBConstants.KEY.PARTNER_FOLLOW_UP_END));
        answer("mothermentor_partner_follow_up_status", "comments", "");
        assertVisitCanBeSubmitted(true);
    }

    @Test
    @Config(qualifiers = "en")
    public void englishInlineTracingCommentsSurviveNativeEventAndDraftResume() throws Exception {
        resumeTracingComments();
    }

    @Test
    @Config(qualifiers = "sw")
    public void swahiliInlineTracingCommentsSurviveNativeEventAndDraftResume() throws Exception {
        resumeTracingComments();
    }

    private void resumeTracingComments() throws Exception {
        start(false);
        answer("mothermentor_partner_follow_up_status", "follow_up_status", "found",
                "partner_facility_agreement", "agreed", "partner_testing_referral_given", "yes",
                "comments", "Return after work");
        answer("mothermentor_partner_education", "partner_education_provided", "no");
        assertVisitCanBeSubmitted(true);
        Event event = aggregateNativeEvent();
        assertEquals("Return after work", observation(event, DBConstants.KEY.COMMENTS));
        Visit visit = NCUtils.eventToVisit(event, "tracing-visit");
        ArrayList<VisitDetail> restored = new ArrayList<>();
        for (java.util.List<VisitDetail> section : visit.getVisitDetails().values()) restored.addAll(section);
        when(detailsRepository.getVisits("tracing-visit")).thenReturn(restored);
        interactor = new TestInteractor();
        interactor.editing = visit;
        interactor.forbidContextRead = true;
        calculate(true);
        assertVisible("mothermentor_partner_follow_up_status", true);
        assertVisible("mothermentor_partner_follow_up_comment", false);
        assertEquals("agreed", value("mothermentor_partner_follow_up_status", "partner_facility_agreement"));
        assertEquals("Return after work", value("mothermentor_partner_follow_up_status", "comments"));
        assertVisitCanBeSubmitted(true);
        assertEquals("Return after work", observation(aggregateNativeEvent(), DBConstants.KEY.COMMENTS));
        answer("mothermentor_partner_follow_up_status", "comments", "");
        assertStatus("mothermentor_partner_follow_up_status", true);
        assertVisitCanBeSubmitted(true);
    }

    @Test
    public void attendanceWithADateClosesWithoutTestsOrEducation() throws Exception {
        start(true);
        assertNoTestActions();
        assertVisible("mothermentor_partner_arrival", true);
        assertVisible("mothermentor_partner_testing_referral", false);
        answer("mothermentor_partner_arrival", "follow_up_status", "found",
                "partner_arrived_at_facility", "yes");
        assertVisitCanBeSubmitted(false);
        answer("mothermentor_partner_arrival", "partner_facility_arrival_date", "01-02-2025");
        assertVisitCanBeSubmitted(true);
        Event event = aggregateNativeEvent();
        assertEquals("completed", observation(event, DBConstants.KEY.PARTNER_FOLLOW_UP_END));
        assertEquals("attended", observation(event, DBConstants.KEY.MWENZI_STATUS));
    }

    @Test
    public void referralRetryRequiresAnAnswerAndDoesNotExposeSameVisitAttendance() throws Exception {
        interactor = new TestInteractor();
        interactor.state = new MotherMentorPartnerFollowUpDao.Context(
                "link", "mother", "episode", "yes", "referral", true);
        calculate(false);
        assertVisible("mothermentor_partner_follow_up_status", false);
        assertVisible("mothermentor_partner_testing_referral", true);
        assertVisible("mothermentor_partner_arrival", false);
        assertVisitCanBeSubmitted(false);
        for (String referral : new String[] {"no", "yes"}) {
            answer("mothermentor_partner_testing_referral", "partner_testing_referral_given", referral);
            assertVisitCanBeSubmitted(true);
            assertVisible("mothermentor_partner_arrival", false);
            assertEquals(referral, observation(aggregateNativeEvent(),
                    DBConstants.KEY.PARTNER_TESTING_REFERRAL_GIVEN));
        }
    }

    private void assertNoTestActions() {
        assertFalse(actions.values().stream().anyMatch(action -> action.getFormName().endsWith("_test")));
    }

    @Test
    @Config(qualifiers = "en")
    public void englishNoAttendanceRequiresOnlyAttendanceAndKeepsCommentsOptional() throws Exception {
        noAttendanceBranches();
    }

    @Test
    @Config(qualifiers = "sw")
    public void swahiliNoAttendanceRequiresOnlyAttendanceAndKeepsCommentsOptional() throws Exception {
        noAttendanceBranches();
    }

    private void noAttendanceBranches() throws Exception {
        start(true);
        assertVisible("mothermentor_partner_arrival", true);
        assertVisible("mothermentor_partner_education", false);
        assertVisible("mothermentor_partner_follow_up_comment", false);
        answer("mothermentor_partner_arrival", "follow_up_status", "found",
                "partner_arrived_at_facility", "no");
        assertStatus("mothermentor_partner_arrival", true);
        assertVisible("mothermentor_partner_follow_up_comment", true);
        assertVisible("mothermentor_partner_education", false);
        assertNull(action("mothermentor_partner_education").getJsonPayload());
        assertNoTestActions();
        assertBlankCommentDoesNotBlockSave();
        Event event = aggregateNativeEvent();
        Map<String, String> saved = MotherMentorVisitCompletion.observationValues(
                new JSONArray(new Gson().toJson(event.getObs())));
        assertEquals("no", saved.get(DBConstants.KEY.PARTNER_ARRIVED_AT_FACILITY));
        assertFalse(saved.containsKey(DBConstants.KEY.PARTNER_EDUCATION_PROVIDED));
        assertTrue(MotherMentorPartnerFollowUpVisitUtils.isWorkflowComplete(saved));
    }

    @Test
    @Config(qualifiers = "en")
    public void attendanceNotFoundRequiresAReasonAndStaleAttendanceIsDropped() throws Exception {
        checkAttendanceNotFound();
    }

    @Test
    @Config(qualifiers = "sw")
    public void swahiliAttendanceNotFoundRequiresAReasonAndStaleAttendanceIsDropped() throws Exception {
        checkAttendanceNotFound();
    }

    private void checkAttendanceNotFound() throws Exception {
        start(true);
        String form = "mothermentor_partner_arrival";
        answer(form, "partner_arrived_at_facility", "no");
        assertVisitCanBeSubmitted(false);
        answer(form, "follow_up_status", "found", "partner_arrived_at_facility", "yes",
                "partner_facility_arrival_date", "01-02-2025");
        assertVisible("mothermentor_partner_education", true);
        answer(form, "follow_up_status", "not_found");
        assertVisitCanBeSubmitted(false);
        assertVisible("mothermentor_partner_education", false);
        assertVisible("mothermentor_partner_follow_up_comment", false);
        assertEquals("", value(form, "partner_arrived_at_facility"));
        assertEquals("", value(form, "partner_facility_arrival_date"));

        answer(form, "partner_not_found_reason", "other",
                "partner_not_found_reason_other", "   ");
        assertVisitCanBeSubmitted(false);
        answer(form, "partner_not_found_reason_other", "Return tomorrow");
        assertVisitCanBeSubmitted(true);
        Event event = aggregateNativeEvent();
        assertEquals("not_found", observation(event, DBConstants.KEY.FOLLOW_UP_STATUS));
        assertEquals("other", observation(event, DBConstants.KEY.PARTNER_NOT_FOUND_REASON));
        assertEquals("Return tomorrow", observation(event, DBConstants.KEY.PARTNER_NOT_FOUND_REASON_OTHER));
        assertEquals("attendance", interactor.previewClosure().getNextPhase());

        answer(form, "follow_up_status", "found", "partner_arrived_at_facility", "no");
        assertVisitCanBeSubmitted(true);
        assertEquals("", value(form, "partner_not_found_reason"));
        assertEquals("", value(form, "partner_not_found_reason_other"));
    }

    @Test
    public void malformedAttendanceDateCannotAdvanceToEducation() throws Exception {
        start(true);
        answer("mothermentor_partner_arrival", "follow_up_status", "found",
                "partner_arrived_at_facility", "yes",
                "partner_facility_arrival_date", "31-02-2026");
        assertStatus("mothermentor_partner_arrival", false);
        assertVisible("mothermentor_partner_education", false);
        answer("mothermentor_partner_arrival", "partner_facility_arrival_date", "2026-02-28");
        assertStatus("mothermentor_partner_arrival", true);
        assertVisible("mothermentor_partner_education", true);
        assertVisible("mothermentor_partner_follow_up_comment", true);
    }

    @Test
    public void educationRequiresAllowedTopicsAndClearsThemWhenNotProvided() throws Exception {
        start(false);
        answer("mothermentor_partner_follow_up_status", "follow_up_status", "found",
                "partner_facility_agreement", "agreed");
        answer("mothermentor_partner_education", "partner_education_provided", "yes");
        assertStatus("mothermentor_partner_education", false);
        answer("mothermentor_partner_education", "partner_education_topics", new JSONArray().put("tb"));
        assertStatus("mothermentor_partner_education", false);
        answer("mothermentor_partner_education", "partner_education_topics",
                new JSONArray().put("hiv").put("syphilis").put("hepatitis_b"));
        assertStatus("mothermentor_partner_education", true);
        answer("mothermentor_partner_education", "partner_education_provided", "no");
        assertStatus("mothermentor_partner_education", true);
        JSONObject topic = field(new JSONObject(action("mothermentor_partner_education").getJsonPayload()),
                "partner_education_topics");
        assertEquals(0, topic.getJSONArray("value").length());
    }

    @Test
    public void nativeEventAggregationRetainsAllEducationTopicsAndOmitsTestResults()
            throws Exception {
        Event event = nativeCompletedEvent();
        Map<String, String> values = MotherMentorVisitCompletion.observationValues(
                new JSONArray(new Gson().toJson(event.getObs())));
        assertTrue(MotherMentorPartnerFollowUpVisitUtils.isWorkflowComplete(values));
        assertEquals("completed", values.get(DBConstants.KEY.PARTNER_FOLLOW_UP_END));
        Obs education = null;
        for (Obs obs : event.getObs()) {
            if (DBConstants.KEY.PARTNER_EDUCATION_TOPICS.equals(obs.getFieldCode())) education = obs;
        }
        assertNotNull(education);
        String topics = new Gson().toJson(education.getValues());
        for (String topic : new String[] {"hiv", "syphilis", "hepatitis_b"}) {
            assertTrue(topics, topics.contains(topic));
        }
        assertFalse(values.containsKey(DBConstants.KEY.PARTNER_HIV_RESULT));
        assertFalse(values.containsKey(DBConstants.KEY.PARTNER_SYPHILIS_RESULT));
        assertFalse(values.containsKey(DBConstants.KEY.PARTNER_HEPATITIS_B_RESULT));
    }

    private Event nativeCompletedEvent() throws Exception {
        start(true);
        answer("mothermentor_partner_arrival", "follow_up_status", "found",
                "partner_arrived_at_facility", "yes",
                "partner_facility_arrival_date", "01-02-2025");
        answer("mothermentor_partner_education", "partner_education_provided", "yes",
                "partner_education_topics", new JSONArray().put("hiv").put("syphilis").put("hepatitis_b"));
        return aggregateNativeEvent();
    }

    private Event aggregateNativeEvent() throws Exception {
        Map<String, String> forms = new LinkedHashMap<>();
        for (Map.Entry<String, BaseMotherMentorVisitAction> entry : actions.entrySet()) {
            if (entry.getValue().isValid() && entry.getValue().getJsonPayload() != null) {
                forms.put(entry.getKey(), entry.getValue().getJsonPayload());
            }
        }
        Event event = MotherMentorJsonFormUtils.processVisitJsonForm(
                mock(AllSharedPreferences.class), "partner",
                MotherMentorFollowUpType.PARTNER.getEventType(), forms,
                MotherMentorFollowUpType.FOLLOW_UP_TABLE);
        assertNotNull(event);
        interactor.prepareEvent(event);
        return event;
    }

    @Test
    @Config(qualifiers = "en")
    public void englishNativeEventVisitDetailsResumePreservesRawAnswersAndFrozenContext()
            throws Exception {
        resumeNativeEvent();
    }

    @Test
    @Config(qualifiers = "sw")
    public void swahiliNativeEventVisitDetailsResumePreservesRawAnswersAndFrozenContext()
            throws Exception {
        resumeNativeEvent();
    }

    private void resumeNativeEvent() throws Exception {
        Event event = nativeCompletedEvent();
        String originalDate = observation(event, DBConstants.KEY.MOTHERMENTOR_VISIT_DATE);
        Visit visit = NCUtils.eventToVisit(event, "saved-visit");
        visit.setDate(new Date(visit.getDate().getTime() + 30L * 24 * 60 * 60 * 1000));
        ArrayList<VisitDetail> restored = new ArrayList<>();
        for (java.util.List<VisitDetail> section : visit.getVisitDetails().values()) restored.addAll(section);
        when(detailsRepository.getVisits("saved-visit")).thenReturn(restored);
        interactor = new TestInteractor();
        interactor.editing = visit;
        interactor.forbidContextRead = true;
        calculate(true);
        assertVisible("mothermentor_partner_follow_up_status", false);
        assertEquals("yes", value("mothermentor_partner_arrival", "partner_arrived_at_facility"));
        assertNoTestActions();
        assertStatus("mothermentor_partner_education", true);
        JSONArray topics = field(new JSONObject(action("mothermentor_partner_education").getJsonPayload()),
                "partner_education_topics").getJSONArray("value");
        assertEquals(3, topics.length());
        for (String topic : new String[] {"hiv", "syphilis", "hepatitis_b"}) {
            assertTrue(topics.toString().contains('"' + topic + '"'));
        }
        Event resumed = interactor.event();
        assertEquals(originalDate, observation(resumed, DBConstants.KEY.MOTHERMENTOR_VISIT_DATE));
        assertEquals("link", observation(resumed, DBConstants.KEY.PARTNER_LINKAGE_ID));
        assertEquals("mother", observation(resumed, DBConstants.KEY.MOTHER_BASE_ENTITY_ID));
        assertEquals("episode", observation(resumed, DBConstants.KEY.MOTHER_PREGNANCY_EPISODE_ID));
        assertEquals("yes", observation(resumed, DBConstants.KEY.PARTNER_MOTHER_PREGNANT));
        assertEquals("attendance", observation(resumed, DBConstants.KEY.PARTNER_FOLLOW_UP_PHASE));
        assertEquals("completed", observation(resumed, DBConstants.KEY.PARTNER_FOLLOW_UP_END));
    }

    @Test
    @Config(qualifiers = "en")
    public void englishEditingHistoricalNonAttendancePreservesRawEducation() throws Exception {
        preserveHistoricalNonAttendanceEducation();
    }

    @Test
    @Config(qualifiers = "sw")
    public void swahiliEditingHistoricalNonAttendancePreservesRawEducation() throws Exception {
        preserveHistoricalNonAttendanceEducation();
    }

    private void preserveHistoricalNonAttendanceEducation() throws Exception {
        Event original = historicalNonAttendanceEvent();
        Map<String, String> education = rawEducation(original);
        editNativeEvent(original);
        assertEquals("found", value("mothermentor_partner_arrival", "follow_up_status"));
        assertEquals("no", value("mothermentor_partner_arrival", "partner_arrived_at_facility"));
        assertVisible("mothermentor_partner_education", false);
        assertNull(action("mothermentor_partner_education").getJsonPayload());
        Event saved = aggregateNativeEvent();
        assertEquals("no", observation(saved, DBConstants.KEY.PARTNER_ARRIVED_AT_FACILITY));
        assertEquals(education, rawEducation(saved));
    }

    @Test
    public void correctingHistoricalNonAttendanceUsesNewEducationAnswers() throws Exception {
        editNativeEvent(historicalNonAttendanceEvent());
        answer("mothermentor_partner_arrival", "follow_up_status", "found",
                "partner_arrived_at_facility", "yes",
                "partner_facility_arrival_date", "01-02-2025");
        assertVisible("mothermentor_partner_education", true);
        assertStatus("mothermentor_partner_education", false);
        answer("mothermentor_partner_education", "partner_education_provided", "yes",
                "partner_education_topics", new JSONArray().put("syphilis"));
        Event saved = aggregateNativeEvent();
        Map<String, String> values = MotherMentorVisitCompletion.observationValues(
                new JSONArray(new Gson().toJson(saved.getObs())));
        assertTrue(MotherMentorPartnerFollowUpVisitUtils.isWorkflowComplete(values));
        assertEquals("yes", values.get(DBConstants.KEY.PARTNER_EDUCATION_PROVIDED));
        String topics = rawEducation(saved).get(DBConstants.KEY.PARTNER_EDUCATION_TOPICS);
        assertTrue(topics, topics.contains("syphilis"));
        assertFalse(topics, topics.contains("hepatitis_b"));
        assertFalse(topics, topics.contains("hiv"));
    }

    @Test
    public void correctingOriginalAttendanceToNoDoesNotRestoreHiddenEducation() throws Exception {
        editNativeEvent(nativeCompletedEvent());
        answer("mothermentor_partner_arrival", "follow_up_status", "found",
                "partner_arrived_at_facility", "no");
        assertTrue(rawEducation(aggregateNativeEvent()).isEmpty());
    }

    private Event historicalNonAttendanceEvent() throws Exception {
        Event attended = nativeCompletedEvent();
        start(true);
        answer("mothermentor_partner_arrival", "follow_up_status", "found",
                "partner_arrived_at_facility", "no");
        Event event = aggregateNativeEvent();
        event.getObs().removeIf(obs -> DBConstants.KEY.FOLLOW_UP_STATUS.equals(obs.getFieldCode()));
        for (Obs obs : attended.getObs()) {
            if (educationObservation(obs)) event.addObs(obs);
        }
        return event;
    }

    private void editNativeEvent(Event event) throws Exception {
        Visit visit = NCUtils.eventToVisit(event, "saved-visit");
        ArrayList<VisitDetail> restored = new ArrayList<>();
        for (java.util.List<VisitDetail> section : visit.getVisitDetails().values()) restored.addAll(section);
        when(detailsRepository.getVisits("saved-visit")).thenReturn(restored);
        interactor = new TestInteractor();
        interactor.editing = visit;
        interactor.forbidContextRead = true;
        calculate(true);
    }

    private Map<String, String> rawEducation(Event event) {
        Map<String, String> result = new LinkedHashMap<>();
        for (Obs obs : event.getObs()) {
            if (educationObservation(obs)) {
                assertFalse("Duplicate education observation", result.containsKey(obs.getFieldCode()));
                result.put(obs.getFieldCode(), new Gson().toJson(obs));
            }
        }
        return result;
    }

    private boolean educationObservation(Obs obs) {
        return DBConstants.KEY.PARTNER_EDUCATION_PROVIDED.equals(obs.getFieldCode())
                || DBConstants.KEY.PARTNER_EDUCATION_TOPICS.equals(obs.getFieldCode());
    }

    @Test
    public void referralWorkflowDraftRetainsOriginalPhaseLinkagePregnancyAndServiceDate() throws Exception {
        interactor = new TestInteractor();
        interactor.editing = savedVisit(true);
        interactor.forbidContextRead = true;
        calculate(true);
        Event event = interactor.event();
        assertEquals("attendance", observation(event, DBConstants.KEY.PARTNER_FOLLOW_UP_PHASE));
        assertEquals("original-link", observation(event, DBConstants.KEY.PARTNER_LINKAGE_ID));
        assertEquals("original-mother", observation(event, DBConstants.KEY.MOTHER_BASE_ENTITY_ID));
        assertEquals("original-episode", observation(event, DBConstants.KEY.MOTHER_PREGNANCY_EPISODE_ID));
        assertEquals("yes", observation(event, DBConstants.KEY.PARTNER_MOTHER_PREGNANT));
        assertEquals("01-02-2025", observation(event, DBConstants.KEY.MOTHERMENTOR_VISIT_DATE));
        assertEquals("01-02-2025", new SimpleDateFormat("dd-MM-yyyy", Locale.US).format(event.getEventDate()));
        assertVisible("mothermentor_partner_arrival", true);
        assertVisible("mothermentor_partner_follow_up_status", false);
    }

    @Test
    public void preReferralDraftKeepsHistoricalTestsWhenItResumesWithReferral() throws Exception {
        interactor = new TestInteractor();
        interactor.editing = savedVisit(true);
        JSONObject json = new JSONObject(interactor.editing.getJson());
        JSONArray observations = json.getJSONArray("obs");
        observations.getJSONObject(1).put("values", new JSONArray().put("2"));
        observations.put(new JSONObject().put("fieldCode", DBConstants.KEY.PARTNER_HIV_RESULT)
                .put("values", new JSONArray().put("negative")));
        interactor.editing.setJson(json.toString());
        interactor.state = new MotherMentorPartnerFollowUpDao.Context(
                "original-link", "original-mother", "original-episode", "yes", "referral", true);
        calculate(true);
        assertVisible("mothermentor_partner_testing_referral", true);
        assertVisible("mothermentor_partner_arrival", false);
        assertNoTestActions();
        answer("mothermentor_partner_testing_referral", "partner_testing_referral_given", "yes");
        Event event = aggregateNativeEvent();
        assertEquals("negative", observation(event, DBConstants.KEY.PARTNER_HIV_RESULT));
        assertEquals("yes", observation(event, DBConstants.KEY.PARTNER_TESTING_REFERRAL_GIVEN));
    }

    @Test
    public void legacyDraftContextLookupExcludesItselfAndUsesOriginalServiceDay() throws Exception {
        for (String recorded : new String[] {"01-02-2025", "2025-02-01", "01/02/2025"}) {
            interactor = new TestInteractor();
            interactor.editing = savedVisit(false);
            JSONObject json = new JSONObject(interactor.editing.getJson());
            json.getJSONArray("obs").getJSONObject(0).put("values", new JSONArray().put(recorded));
            interactor.editing.setJson(json.toString());
            interactor.editing.setDate(new SimpleDateFormat("dd-MM-yyyy", Locale.US).parse("20-03-2026"));
            calculate(true);
            assertEquals("editing-visit", interactor.excludedId);
            assertEquals(recorded, "01-02-2025",
                    new SimpleDateFormat("dd-MM-yyyy", Locale.US).format(interactor.contextDate));
        }
    }

    @Test
    public void recordClosedAfterOpeningCannotSaveANewVisit() throws Exception {
        start(false);
        answer("mothermentor_partner_follow_up_status", "follow_up_status", "found",
                "partner_facility_agreement", "refused");
        answer("mothermentor_partner_education", "partner_education_provided", "no");
        interactor.closureState = MotherMentorPartnerClosure.legacyCompleted("2026-11-04");
        BaseMotherMentorVisitContract.InteractorCallBack callback =
                mock(BaseMotherMentorVisitContract.InteractorCallBack.class);
        interactor.submitVisit(false, "partner", actions, callback);
        verify(callback).onSubmitted(null);
        assertFalse(interactor.persisted);
        assertEquals("", interactor.closureExcludedId);
    }

    @Test
    public void editingExcludesItsOwnVisitFromTheSaveTimeClosureCheck() throws Exception {
        interactor = new TestInteractor();
        interactor.editing = savedVisit(true);
        interactor.forbidContextRead = true;
        calculate(true);
        answer("mothermentor_partner_arrival", "follow_up_status", "found",
                "partner_arrived_at_facility", "no");
        BaseMotherMentorVisitContract.InteractorCallBack callback =
                mock(BaseMotherMentorVisitContract.InteractorCallBack.class);
        interactor.submitVisit(true, "partner", actions, callback);
        assertTrue(interactor.persisted);
        assertEquals("editing-visit", interactor.closureExcludedId);
        verify(callback).onSubmitted("saved");
    }

    private Visit savedVisit(boolean currentSchema) throws Exception {
        Visit visit = new Visit();
        visit.setVisitId("editing-visit");
        visit.setDate(new SimpleDateFormat("dd-MM-yyyy", Locale.US).parse("01-02-2025"));
        JSONArray obs = new JSONArray();
        for (String[] pair : new String[][] {{"mothermentor_visit_date", "01-02-2025"},
                {"partner_follow_up_schema", currentSchema ? "3" : ""},
                {"partner_follow_up_phase", "attendance"}, {"partner_linkage_id", "original-link"},
                {"mother_base_entity_id", "original-mother"}, {"mother_pregnancy_episode_id", "original-episode"},
                {"partner_mother_pregnant", "yes"}}) {
            obs.put(new JSONObject().put("fieldCode", pair[0]).put("values", new JSONArray().put(pair[1])));
        }
        visit.setJson(new JSONObject().put("obs", obs).toString());
        return visit;
    }

    private void start(boolean pending) throws Exception {
        interactor = new TestInteractor();
        interactor.state = new MotherMentorPartnerFollowUpDao.Context("link", "mother", "episode", "yes", pending, true);
        calculate(false);
    }

    private void calculate(boolean edit) throws Exception {
        AppExecutors executors = new AppExecutors(Runnable::run, Runnable::run, Runnable::run);
        interactor.appExecutors = executors;
        ((BaseMotherMentorVisitInteractor) interactor).appExecutors = executors;
        BaseMotherMentorVisitContract.View view = mock(BaseMotherMentorVisitContract.View.class);
        when(view.getContext()).thenReturn(RuntimeEnvironment.application);
        when(view.getEditMode()).thenReturn(edit);
        MemberObject member = new MemberObject();
        member.setBaseEntityId("partner");
        BaseMotherMentorVisitContract.InteractorCallBack callback = mock(BaseMotherMentorVisitContract.InteractorCallBack.class);
        interactor.calculateActions(view, member, callback);
        ArgumentCaptor<LinkedHashMap> captor = ArgumentCaptor.forClass(LinkedHashMap.class);
        verify(callback).preloadActions(captor.capture());
        actions = captor.getValue();
    }

    private BaseMotherMentorVisitAction action(String form) {
        for (BaseMotherMentorVisitAction action : actions.values()) {
            if (form.equals(action.getFormName())) return action;
        }
        throw new AssertionError("Missing action " + form);
    }

    private void answer(String formName, Object... values) throws Exception {
        BaseMotherMentorVisitAction action = action(formName);
        JSONObject form = action.getJsonPayload() == null ? forms.getFormJson(formName)
                : new JSONObject(action.getJsonPayload());
        for (int i = 0; i < values.length; i += 2) {
            JSONObject field = field(form, (String) values[i]);
            field.put("value", values[i + 1]);
            if (values[i + 1] instanceof JSONArray && "check_box".equals(field.optString("type"))) {
                JSONArray options = field.getJSONArray("options");
                for (int j = 0; j < options.length(); j++) {
                    JSONObject option = options.getJSONObject(j);
                    option.put("value", values[i + 1].toString().contains('"' + option.getString("key") + '"'));
                }
            }
        }
        action.setJsonPayload(form.toString());
    }

    private JSONObject field(JSONObject form, String key) throws Exception {
        JSONObject field = com.vijay.jsonwizard.utils.FormUtils.getFieldFromForm(form, key);
        assertNotNull(key, field);
        return field;
    }

    private String value(String form, String key) throws Exception {
        return field(new JSONObject(action(form).getJsonPayload()), key).optString("value");
    }

    private void assertVisible(String form, boolean expected) {
        assertEquals(form, expected, action(form).isValid());
        assertEquals(form, expected, action(form).isEnabled());
    }

    private void assertStatus(String form, boolean complete) {
        assertEquals(form, complete ? BaseMotherMentorVisitAction.Status.COMPLETED
                : BaseMotherMentorVisitAction.Status.PENDING, action(form).getActionStatus());
    }

    private String observation(Event event, String key) {
        for (Obs obs : event.getObs()) {
            if (key.equals(obs.getFieldCode())) return obs.getValues().get(0).toString();
        }
        throw new AssertionError("Missing observation " + key);
    }

    private void assertBlankCommentDoesNotBlockSave() {
        BaseMotherMentorVisitAction comment = action("mothermentor_partner_follow_up_comment");
        assertTrue(comment.isOptional());
        comment.setActionStatus(BaseMotherMentorVisitAction.Status.PENDING);
        assertVisitCanBeSubmitted(true);
    }

    private void assertVisitCanBeSubmitted(boolean expected) {
        BaseMotherMentorVisitActivity activity = Robolectric.buildActivity(BaseMotherMentorVisitActivity.class).get();
        ReflectionHelpers.setField(activity, "tvSubmit", new TextView(activity));
        ReflectionHelpers.setField(activity, "actionList", actions);
        ReflectionHelpers.setField(activity, "mAdapter", new BaseMotherMentorVisitAdapter(activity, activity, actions));
        activity.redrawVisitUI();
        assertEquals(expected,
                ((TextView) ReflectionHelpers.getField(activity, "tvSubmit")).hasOnClickListeners());
    }

    private static class TestInteractor extends PartnerFollowUpVisitInteractor {
        MotherMentorPartnerFollowUpDao.Context state = new MotherMentorPartnerFollowUpDao.Context(
                "new-link", "new-mother", "new-episode", "no", false, true);
        Visit editing;
        boolean forbidContextRead;
        String excludedId;
        Date contextDate;
        MotherMentorPartnerClosure closureState = MotherMentorPartnerClosure.active();
        String closureExcludedId;
        boolean persisted;

        TestInteractor() { super(MotherMentorFollowUpType.PARTNER.getEventType()); }

        @Override protected Visit loadEditingVisit(String memberId) { return editing; }

        @Override protected MotherMentorPartnerClosure loadClosureState(String memberId, String excluded) {
            closureExcludedId = excluded;
            return closureState;
        }

        @Override protected boolean shouldSubmitOnSave() { return false; }

        @Override protected Visit saveVisit(boolean edit, String memberId, String encounterType,
                Map<String, String> json, String parentEventType) {
            persisted = true;
            Visit visit = new Visit();
            visit.setJson("saved");
            return visit;
        }

        @Override protected MotherMentorPartnerFollowUpDao.Context loadContext(String memberId, String exclude, Date date) {
            if (forbidContextRead) throw new AssertionError("Saved draft context was re-evaluated");
            excludedId = exclude;
            contextDate = date;
            return state;
        }

        Event event() {
            Event event = new Event();
            prepareEvent(event);
            return event;
        }
    }
}
