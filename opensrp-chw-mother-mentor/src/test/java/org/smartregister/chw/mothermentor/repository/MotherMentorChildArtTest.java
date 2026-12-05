package org.smartregister.chw.mothermentor.repository;

import static org.junit.Assert.*;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.*;

import android.app.Application;
import android.content.Context;
import android.content.res.Configuration;

import com.vijay.jsonwizard.rules.RulesEngineFactory;
import com.vijay.jsonwizard.utils.Utils;

import org.jeasy.rules.api.Facts;
import org.joda.time.LocalDate;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.smartregister.chw.mothermentor.util.MotherMentorAwaitedResults;
import org.smartregister.chw.mothermentor.util.MotherMentorChildArt;
import org.smartregister.chw.mothermentor.util.MotherMentorChildEidResultForm;
import org.smartregister.chw.mothermentor.util.MotherMentorDeliveryChildren;
import org.smartregister.chw.mothermentor.util.MotherMentorHeiSchedule.Stage;
import org.smartregister.chw.mothermentor.util.MotherMentorMotherChildUtils;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, manifest = Config.NONE)
public class MotherMentorChildArtTest {
    private final Context context = RuntimeEnvironment.getApplication();

    @Test
    public void mamaKadiShowsLocalizedArtToastAtBirthAndEachRoutineStage() throws Exception {
        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.setLocale(new Locale("sw"));
        Context swahili = context.createConfigurationContext(config);
        for (Stage stage : Stage.values()) {
            verifyMamaKadiArtToast(stage, context, "json.form",
                    "Advise the caregiver to take the child to the facility to start treatment (ART).");
            verifyMamaKadiArtToast(stage, swahili, "json.form-sw",
                    "Mshauri mlezi ampeleke mtoto kituoni kwa ajili ya kuanzishiwa matibabu (ART).");
        }
    }

    private void verifyMamaKadiArtToast(Stage stage, Context locale, String assetDirectory, String text)
            throws Exception {
        JSONObject form = form(assetDirectory, "mothermentor_visit_child");
        form.put(MotherMentorDeliveryChildren.NUMBER, 2);
        set(form, MAMA_CHILD_PATH, "true");
        set(form, MAMA_CHILD_STATUS, "alive");
        boolean birth = stage == Stage.AT_BIRTH;
        String result = birth ? MAMA_BIRTH_TEST_RESULT : MAMA_HEI_TEST_RESULT;
        if (birth) {
            set(form, MAMA_BIRTH_TEST_REQUIRED, "true");
            set(form, MAMA_BIRTH_TEST_DONE, "yes");
        } else {
            set(form, MAMA_HEI_DUE_TESTS, new JSONArray().put(stage.getCode()).toString());
            set(form, MAMA_HEI_TEST_TYPE, stage.getCode());
            set(form, MAMA_HEI_TEST_DONE, "yes");
        }
        List<MotherMentorChildArt.Question> questions =
                MotherMentorChildArt.motherQuestions("", Collections.emptyList());
        MotherMentorChildArt.prepareVisit(form, locale, questions, false, "");
        String art = after(result);
        String note = art + "_advice";
        set(form, result, "positive");
        assertTrue(stage.name(), relevant(form, art));
        assertFalse(stage.name(), relevant(form, note));
        set(form, art, "no");
        assertTrue(stage.name(), relevant(form, note));
        assertEquals(stage.name(), index(form, result) + 1, index(form, art));
        assertEquals(stage.name(), index(form, art) + 1, index(form, note));
        String confirmation = birth ? MAMA_BIRTH_TEST_CONFIRMATION_DONE : MAMA_HEI_CONFIRMATORY_TEST_DONE;
        assertTrue(stage.name(), index(form, note) < index(form, confirmation));
        assertArtToast(form, note, text);
        assertTrue(stage.name(), MotherMentorChildArt.captureVisit(form, questions));
        Map<String, String> stored = MotherMentorDeliveryChildren.actionValues(form);
        assertEquals("no", stored.get(MotherMentorDeliveryChildren.observationKey(2, CHILD_ART_STARTED)));
        assertFalse(stored.containsKey(MotherMentorDeliveryChildren.observationKey(2, note)));

        set(form, art, "yes");
        assertFalse(stage.name(), relevant(form, note));
        set(form, art, "no");
        for (String otherResult : new String[] {"negative", "pending"}) {
            set(form, result, otherResult);
            assertFalse(stage.name(), relevant(form, art));
            assertFalse(stage.name(), relevant(form, note));
        }
    }

    @Test
    public void mamaKadiAwaitedScreeningUsesTheSameToastAndConfirmationDoesNotAddAnArtQuestion() throws Exception {
        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.setLocale(new Locale("sw"));
        verifyMamaKadiAwaitedArtToast(context, "json.form",
                "Advise the caregiver to take the child to the facility to start treatment (ART).");
        verifyMamaKadiAwaitedArtToast(context.createConfigurationContext(config), "json.form-sw",
                "Mshauri mlezi ampeleke mtoto kituoni kwa ajili ya kuanzishiwa matibabu (ART).");
    }

    private void verifyMamaKadiAwaitedArtToast(Context locale, String directory, String expected) throws Exception {
        Stage stage = Stage.AFTER_WEANING;
        LocalDate sampleDate = new LocalDate(2026, 11, 20);
        for (boolean awaitingConfirmation : new boolean[] {false, true}) {
            JSONObject form = form(directory, "mothermentor_visit_child");
            List<MotherMentorMotherResultEvent.PendingTest> samples = Collections.singletonList(
                    new MotherMentorMotherResultEvent.PendingTest("synthetic", stage, sampleDate, awaitingConfirmation));
            MotherMentorAwaitedResults.append(locale, form, samples, Collections.emptyMap());
            List<MotherMentorChildArt.Question> questions = MotherMentorChildArt.motherQuestions("", samples);
            MotherMentorChildArt.prepareVisit(form, locale, questions, false, "");
            String result = MotherMentorAwaitedResults.key(stage, MotherMentorAwaitedResults.RESULT);
            String art = after(result);
            String note = art + "_advice";
            if (awaitingConfirmation) {
                assertNull(field(form, art));
                assertNull(field(form, note));
                continue;
            }

            set(form, MAMA_CHILD_STATUS, "alive");
            set(form, MotherMentorAwaitedResults.key(stage, MotherMentorAwaitedResults.RECEIVED), "yes");
            set(form, result, "positive");
            set(form, art, "no");
            assertTrue(relevant(form, note));
            assertEquals(index(form, art) + 1, index(form, note));
            assertArtToast(form, note, expected);
            assertTrue(MotherMentorChildArt.captureVisit(form, questions));
            set(form, art, "yes");
            assertFalse(relevant(form, note));
            set(form, art, "no");
            set(form, result, "negative");
            assertFalse(relevant(form, note));
        }
    }

    @Test
    public void mamaKadiAwaitedScreeningConfirmationUsesThePendingToastAndCanSave() throws Exception {
        Stage stage = Stage.SIX_WEEKS;
        LocalDate date = new LocalDate(2026, 11, 20);
        List<MotherMentorMotherResultEvent.PendingTest> samples = Collections.singletonList(
                new MotherMentorMotherResultEvent.PendingTest("synthetic", stage, date, false));
        String result = MotherMentorAwaitedResults.key(stage, MotherMentorAwaitedResults.RESULT);
        String done = MotherMentorAwaitedResults.key(stage, MotherMentorAwaitedResults.CONFIRMATION_DONE);
        String confirmation = MotherMentorAwaitedResults.key(stage, MotherMentorAwaitedResults.CONFIRMATION);
        String note = confirmation + "_pending_note";
        for (String language : new String[] {"en", "sw"}) {
            Configuration config = new Configuration(context.getResources().getConfiguration());
            config.setLocale(new Locale(language));
            Context locale = context.createConfigurationContext(config);
            JSONObject form = form("sw".equals(language) ? "json.form-sw" : "json.form", "mothermentor_visit_child");
            MotherMentorAwaitedResults.append(locale, form, samples, Collections.emptyMap());
            set(form, MAMA_CHILD_STATUS, "alive");
            set(form, MotherMentorAwaitedResults.key(stage, MotherMentorAwaitedResults.RECEIVED), "yes");
            set(form, result, "positive");
            set(form, done, "yes");
            assertArtToast(form, note, "sw".equals(language) ? "Fuatilia majibu ya kipimo cha mtoto kituoni."
                    : "Follow up the child's test result at the facility.");
            assertEquals(index(form, confirmation) + 1, index(form, note));
            for (String code : new String[] {"", "pending", "negative", "positive"}) {
                set(form, confirmation, code);
                assertEquals("pending".equals(code), relevant(form, note));
            }
            set(form, confirmation, "pending");
            List<MotherMentorChildArt.Question> art = MotherMentorChildArt.motherQuestions("", samples);
            MotherMentorChildArt.prepareVisit(form, locale, art, false, "");
            set(form, after(result), "no");
            assertTrue(MotherMentorChildArt.captureVisit(form, art));
            assertTrue(MotherMentorAwaitedResults.isComplete(samples, MotherMentorMotherChildUtils.values(form), date));
            set(form, done, "no");
            assertFalse(relevant(form, note));
        }
    }

    @Test
    public void mamaKadiAwaitedConfirmationShowsTheLocalizedLinkageToastAndCanSave() throws Exception {
        Stage stage = Stage.SIX_WEEKS;
        LocalDate date = new LocalDate(2026, 11, 20);
        String result = MotherMentorAwaitedResults.key(stage, MotherMentorAwaitedResults.RESULT);
        String received = MotherMentorAwaitedResults.key(stage, MotherMentorAwaitedResults.RECEIVED);
        String done = MotherMentorAwaitedResults.key(stage, MotherMentorAwaitedResults.CONFIRMATION_DONE);
        String confirmation = MotherMentorAwaitedResults.key(stage, MotherMentorAwaitedResults.CONFIRMATION);
        String note = confirmation + "_confirmed_positive_note";
        for (String language : new String[] {"en", "sw"}) {
            Configuration config = new Configuration(context.getResources().getConfiguration());
            config.setLocale(new Locale(language));
            Context locale = context.createConfigurationContext(config);
            for (boolean awaitingConfirmation : new boolean[] {false, true}) {
                List<MotherMentorMotherResultEvent.PendingTest> samples = Collections.singletonList(
                        new MotherMentorMotherResultEvent.PendingTest("synthetic", stage, date, awaitingConfirmation));
                JSONObject form = form("sw".equals(language) ? "json.form-sw" : "json.form", "mothermentor_visit_child");
                form.put(MotherMentorDeliveryChildren.NUMBER, 2);
                MotherMentorAwaitedResults.append(locale, form, samples, Collections.emptyMap());
                set(form, MAMA_CHILD_STATUS, "alive");
                set(form, received, "yes");
                if (!awaitingConfirmation) {
                    set(form, result, "positive");
                    set(form, done, "yes");
                }
                assertArtToast(form, note, "sw".equals(language) ? "Hakikisha mtoto ameunganishwa na huduma za ART."
                        : "Make sure the child is linked to ART services.");
                assertEquals(index(form, confirmation) + (awaitingConfirmation ? 1 : 2), index(form, note));
                for (String answer : new String[] {"", "negative", "pending", "positive"}) {
                    set(form, confirmation, answer);
                    assertEquals("positive".equals(answer), relevant(form, note));
                }
                Map<String, String> values = MotherMentorMotherChildUtils.values(form);
                assertTrue(MotherMentorAwaitedResults.isComplete(samples, values, date));
                assertEquals("positive", values.get(confirmation));
                Map<String, String> stored = MotherMentorDeliveryChildren.actionValues(form);
                assertEquals("positive", stored.get(MotherMentorDeliveryChildren.observationKey(2, confirmation)));
                assertFalse(stored.containsKey(MotherMentorDeliveryChildren.observationKey(2, note)));
                set(form, received, "no");
                assertFalse(relevant(form, note));
            }
        }
    }

    private static void assertArtToast(JSONObject form, String note, String text) throws Exception {
        JSONObject advice = field(form, note);
        assertEquals("toaster_notes", advice.getString("type"));
        assertEquals("info", advice.getString("toaster_type"));
        assertEquals("ui_only", advice.getString("openmrs_entity"));
        assertFalse(advice.has("v_required"));
        assertEquals(text, advice.getString("text"));
    }

    @Test
    public void firstPositiveAsksOnceBeforeConfirmationAndSavesUnderTheCorrectChild() throws Exception {
        JSONObject form = form("mothermentor_visit_child");
        form.put(MotherMentorDeliveryChildren.NUMBER, 2);
        set(form, MAMA_CHILD_STATUS, "alive");
        set(form, MAMA_HEI_DUE_TESTS, "[six_weeks]");
        set(form, MAMA_HEI_TEST_DONE, "yes");
        List<MotherMentorChildArt.Question> questions = MotherMentorChildArt.motherQuestions("", Collections.emptyList());
        MotherMentorChildArt.prepareVisit(form, context, questions, false, "");
        String art = after(MAMA_HEI_TEST_RESULT);
        assertEquals(index(form, MAMA_HEI_TEST_RESULT) + 1, index(form, art));
        assertTrue(index(form, art) < index(form, MAMA_HEI_CONFIRMATORY_TEST_DONE));
        assertTrue(field(form, art).getJSONObject("v_required").getBoolean("value"));

        for (String result : new String[] {"negative", "pending", "positive"}) {
            set(form, MAMA_HEI_TEST_RESULT, result);
            assertEquals("positive".equals(result), relevant(form, art));
            assertEquals(!"positive".equals(result), MotherMentorChildArt.captureVisit(form, questions));
        }
        set(form, art, "no");
        assertTrue(relevant(form, art + "_advice"));
        assertTrue(MotherMentorChildArt.captureVisit(form, questions));
        Map<String, String> stored = MotherMentorDeliveryChildren.actionValues(form);
        assertEquals("no", stored.get(MotherMentorDeliveryChildren.observationKey(2, CHILD_ART_STARTED)));
        assertFalse(stored.containsKey(MotherMentorDeliveryChildren.observationKey(1, CHILD_ART_STARTED)));
        assertFalse(stored.containsKey(MotherMentorDeliveryChildren.observationKey(2, art)));

        set(form, MAMA_BIRTH_TEST_REQUIRED, "true");
        set(form, MAMA_BIRTH_TEST_DONE, "yes");
        set(form, MAMA_BIRTH_TEST_RESULT, "positive");
        assertTrue(relevant(form, after(MAMA_BIRTH_TEST_RESULT)));
        assertFalse(relevant(form, art));
        assertFalse(MotherMentorChildArt.captureVisit(form, questions));
        assertEquals("", field(form, CHILD_ART_STARTED).getString("value"));
    }

    @Test
    public void awaitedScreeningAndEidReturnUseTheInitialResultAndCaregiverWording() throws Exception {
        LocalDate sampleDate = new LocalDate(2026, 11, 20);
        MotherMentorMotherResultEvent.PendingTest sample =
                new MotherMentorMotherResultEvent.PendingTest("synthetic", Stage.SIX_WEEKS, sampleDate, false);
        JSONObject mother = form("mothermentor_visit_child");
        List<MotherMentorMotherResultEvent.PendingTest> samples = Collections.singletonList(sample);
        MotherMentorAwaitedResults.append(context, mother, samples, Collections.emptyMap());
        MotherMentorChildArt.prepareVisit(mother, context, MotherMentorChildArt.motherQuestions("", samples), false, "");
        String awaited = MotherMentorAwaitedResults.key(Stage.SIX_WEEKS, MotherMentorAwaitedResults.RESULT);
        set(mother, MAMA_CHILD_STATUS, "alive");
        set(mother, MotherMentorAwaitedResults.key(Stage.SIX_WEEKS, MotherMentorAwaitedResults.RECEIVED), "yes");
        set(mother, awaited, "positive");
        assertNull(field(mother, MTOTO_RESULT_RECEIVED_DATE));
        assertTrue(relevant(mother, after(awaited)));
        assertTrue(index(mother, after(awaited)) < index(mother,
                MotherMentorAwaitedResults.key(Stage.SIX_WEEKS, MotherMentorAwaitedResults.CONFIRMATION_DONE)));

        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.setLocale(new Locale("sw"));
        Context swahili = context.createConfigurationContext(config);
        JSONObject eid = form("mothermentor_child_eid_hei");
        MotherMentorChildArt.prepareVisit(eid, swahili, MotherMentorChildArt.eidQuestions(""), true, "");
        set(eid, MTOTO_RETURN_FLOW, "1");
        set(eid, MTOTO_RUFAA_STATE_BEFORE, "awaiting_result");
        set(eid, MTOTO_RESULT_RECEIVED, "yes");
        set(eid, MTOTO_RECEIVED_RESULT, "positive");
        assertNull(field(eid, MTOTO_RESULT_RECEIVED_DATE));
        String art = after(MTOTO_RECEIVED_RESULT);
        assertTrue(relevant(eid, art));
        assertEquals("Mtoto ameanzishiwa matibabu (ART)?", field(eid, art).getString("label"));
        set(eid, art, "no");
        assertTrue(relevant(eid, art + "_advice"));
        assertEquals("Mshauri mlezi ampeleke mtoto kituoni kwa ajili ya kuanzishiwa matibabu (ART).",
                field(eid, art + "_advice").getString("text"));
        set(eid, MTOTO_RUFAA_STATE_BEFORE, "awaiting_confirm");
        assertFalse(relevant(eid, art));
        assertFalse(relevant(eid, art + "_advice"));

        set(eid, MTOTO_RUFAA_STATE_BEFORE, "referred");
        set(eid, CHILD_EID_ARRIVED_AT_FACILITY, "yes");
        set(eid, MAMA_HEI_TEST_DONE, "yes");
        set(eid, CHILD_EID_TEST_TYPE, "six_weeks");
        set(eid, MAMA_HEI_DUE_TESTS, "[six_weeks]");
        set(eid, MAMA_HEI_TEST_RESULT, "positive");
        String screening = after(MAMA_HEI_TEST_RESULT);
        assertTrue(relevant(eid, screening));
        assertEquals(index(eid, MAMA_HEI_TEST_RESULT) + 1, index(eid, screening));
        assertTrue(index(eid, screening) < index(eid, MTOTO_CONFIRMATORY_TEST_DONE));
        set(eid, MTOTO_RUFAA_STATE_BEFORE, "confirmation_referred");
        assertFalse(relevant(eid, screening));
    }

    @Test
    public void childEidShowsLocalizedArtToastBelowEachPositiveScreeningQuestion() throws Exception {
        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.setLocale(new Locale("sw"));
        Context swahili = context.createConfigurationContext(config);
        verifyChildEidArtToasts(context, "json.form", false,
                "Advise the caregiver to take the child to the facility to start treatment (ART).");
        verifyChildEidArtToasts(swahili, "json.form-sw", true,
                "Mshauri mlezi ampeleke mtoto kituoni kwa ajili ya kuanzishiwa matibabu (ART).");
    }

    private void verifyChildEidArtToasts(Context locale, String assetDirectory, boolean directEnrollment,
            String text) throws Exception {
        List<MotherMentorChildArt.Question> questions = MotherMentorChildArt.eidQuestions("");

        JSONObject referred = form(assetDirectory, "mothermentor_child_eid_hei");
        set(referred, MTOTO_RETURN_FLOW, "1");
        set(referred, MTOTO_RUFAA_STATE_BEFORE, "referred");
        set(referred, CHILD_EID_ARRIVED_AT_FACILITY, "yes");
        set(referred, MAMA_HEI_TEST_DONE, "yes");
        set(referred, CHILD_EID_TEST_TYPE, Stage.SIX_WEEKS.getCode());
        set(referred, MAMA_HEI_DUE_TESTS, new JSONArray().put(Stage.SIX_WEEKS.getCode()).toString());
        MotherMentorChildArt.prepareVisit(referred, locale, questions, directEnrollment, "");
        verifyChildEidArtToast(referred, questions, MAMA_HEI_TEST_RESULT, text);

        JSONObject awaited = form(assetDirectory, "mothermentor_child_eid_hei");
        set(awaited, MTOTO_RETURN_FLOW, "1");
        set(awaited, MTOTO_RUFAA_STATE_BEFORE, "awaiting_result");
        set(awaited, MTOTO_RESULT_RECEIVED, "yes");
        MotherMentorChildArt.prepareVisit(awaited, locale, questions, directEnrollment, "");
        verifyChildEidArtToast(awaited, questions, MTOTO_RECEIVED_RESULT, text);

        JSONObject finalTest = form(assetDirectory, "mothermentor_child_eid_hei");
        set(finalTest, CHILD_EID_TEST_TYPE, Stage.EIGHTEEN_MONTHS.getCode());
        set(finalTest, CHILD_EID_ARRIVED_AT_FACILITY, "yes");
        set(finalTest, CHILD_EID_FINAL_HIV_TEST_DONE, "yes");
        MotherMentorChildArt.prepareVisit(finalTest, locale, questions, directEnrollment, "");
        verifyChildEidArtToast(finalTest, questions, CHILD_EID_FINAL_HIV_RESULT, text);
    }

    private void verifyChildEidArtToast(JSONObject form, List<MotherMentorChildArt.Question> questions,
            String result, String text) throws Exception {
        String art = after(result);
        String note = art + "_advice";
        set(form, result, "positive");
        assertTrue(relevant(form, art));
        assertFalse(relevant(form, note));
        set(form, art, "no");
        assertTrue(relevant(form, note));
        assertEquals(index(form, result) + 1, index(form, art));
        assertEquals(index(form, art) + 1, index(form, note));
        assertArtToast(form, note, text);
        assertTrue(MotherMentorChildArt.captureVisit(form, questions));
        assertEquals("no", field(form, CHILD_ART_STARTED).getString("value"));

        set(form, art, "yes");
        assertFalse(relevant(form, note));
        for (String otherResult : new String[] {"negative", "pending"}) {
            set(form, art, "no");
            set(form, result, otherResult);
            assertFalse(relevant(form, art));
            assertFalse(relevant(form, note));
            assertTrue(MotherMentorChildArt.captureVisit(form, questions));
            assertEquals("", field(form, CHILD_ART_STARTED).getString("value"));
        }
    }

    @Test
    public void replayRepeatsNoUntilYesAndRestoreOnlyUsesTheCurrentVisitAnswer() throws Exception {
        String prior = MotherMentorChildArt.replay("", "no");
        assertEquals("no", MotherMentorChildArt.replay(prior, ""));
        JSONObject form = form("mothermentor_child_eid_hei");
        List<MotherMentorChildArt.Question> repeat = MotherMentorChildArt.eidQuestions(prior);
        MotherMentorChildArt.prepareVisit(form, context, repeat, false, "");
        String art = after(MAMA_BREASTFEEDING_STATUS);
        assertTrue(relevant(form, art));
        assertFalse(MotherMentorChildArt.captureVisit(form, repeat));
        set(form, art, "yes");
        assertTrue(MotherMentorChildArt.captureVisit(form, repeat));
        prior = MotherMentorChildArt.replay(prior, field(form, CHILD_ART_STARTED).getString("value"));
        assertEquals("yes", MotherMentorChildArt.replay(prior, "no"));
        assertTrue(MotherMentorChildArt.eidQuestions(prior).isEmpty());
        assertTrue(MotherMentorChildArt.motherQuestions(prior, Collections.emptyList()).isEmpty());

        JSONObject reopened = form("mothermentor_child_eid_hei");
        MotherMentorChildArt.prepareVisit(reopened, context, repeat, false, "yes");
        assertEquals("yes", field(reopened, art).getString("value"));
    }

    @Test
    public void standaloneArtAdviceUsesTheSameLocalizedNoteForBothProfileRoutes() throws Exception {
        for (String language : new String[] {"en", "sw"}) {
            Configuration config = new Configuration(context.getResources().getConfiguration());
            config.setLocale(new Locale(language));
            Context locale = context.createConfigurationContext(config);
            String directory = "sw".equals(language) ? "json.form-sw" : "json.form";
            String expected = "sw".equals(language)
                    ? "Mshauri mlezi ampeleke mtoto kituoni kwa ajili ya kuanzishiwa matibabu (ART)."
                    : "Advise the caregiver to take the child to the facility to start treatment (ART).";
            String note = CHILD_ART_STARTED + "_advice";
            for (boolean directEnrollment : new boolean[] {false, true}) {
                JSONObject form = form(directory, "mothermentor_child_eid_record_result");
                MotherMentorChildEidResultForm.prepare(form, locale, "six_weeks",
                        new LocalDate(2026, 11, 20), "awaiting_result");
                MotherMentorChildArt.prepareResult(form, locale, directEnrollment, "", "awaiting_result", "");
                assertArtToast(form, note, expected);
                assertEquals(index(form, CHILD_ART_STARTED) + 1, index(form, note));
                set(form, MTOTO_RECEIVED_RESULT, "positive");
                set(form, CHILD_ART_STARTED, "no");
                assertTrue(relevant(form, note));
                set(form, CHILD_ART_STARTED, "yes");
                assertFalse(relevant(form, note));
                set(form, CHILD_ART_STARTED, "no");
                set(form, MTOTO_RECEIVED_RESULT, "negative");
                assertFalse(relevant(form, note));
            }
        }
    }

    @Test
    public void resultActionPreservesConfirmationAndValidatesAnInitialArtAnswer() throws Exception {
        JSONObject form = form("mothermentor_child_eid_record_result");
        set(form, MTOTO_RUFAA_STATE_BEFORE, "awaiting_result");
        MotherMentorChildArt.prepareResult(form, context, false, "", "awaiting_result", "");
        assertTrue(index(form, CHILD_ART_STARTED) < index(form, MTOTO_CONFIRMATORY_TEST_DONE));
        set(form, MTOTO_RECEIVED_RESULT, "positive");
        assertTrue(relevant(form, CHILD_ART_STARTED));
        set(form, CHILD_ART_STARTED, "no");
        assertArtToast(form, CHILD_ART_STARTED + "_advice",
                "Advise the caregiver to take the child to the facility to start treatment (ART).");
        LocalDate today = new LocalDate(2026, 12, 4);
        MotherMentorMotherResultEvent.PendingTest sample =
                new MotherMentorMotherResultEvent.PendingTest("synthetic", Stage.SIX_WEEKS, today.minusDays(7), false);
        assertFalse(new MotherMentorMotherResultEvent.Answers("positive", null, "no", "").isArtComplete(sample));
        MotherMentorMotherResultEvent.Answers answered =
                new MotherMentorMotherResultEvent.Answers("positive", null, "no", "", "no");
        assertTrue(answered.isArtComplete(sample));
        assertTrue(answered.isValid(sample, today));
        assertEquals("", new MotherMentorMotherResultEvent.Answers("negative", today, "", "", "yes").getArtAnswer());

        JSONObject confirmation = form("mothermentor_child_eid_record_result");
        MotherMentorChildArt.prepareResult(confirmation, context, true, "", "awaiting_confirm", "");
        assertNull(field(confirmation, CHILD_ART_STARTED));
    }

    private JSONObject form(String name) throws Exception {
        return form("json.form", name);
    }

    private JSONObject form(String directory, String name) throws Exception {
        try (Scanner source = new Scanner(context.getAssets().open(directory + "/" + name + ".json"), "UTF-8")) {
            return new JSONObject(source.useDelimiter("\\A").next());
        }
    }

    private boolean relevant(JSONObject form, String key) throws Exception {
        JSONArray rules = field(form, key).getJSONObject("relevance").getJSONObject("rules-engine")
                .getJSONObject("ex-rules").getJSONArray("rules-dynamic");
        Facts facts = new Facts();
        facts.put("selected-rule", "step1_" + key);
        Map<String, String> values = MotherMentorMotherChildUtils.values(form);
        for (String dependency : Utils.getConditionKeys(rules.getJSONObject(1).getString("condition"))) {
            facts.put(dependency, values.getOrDefault(dependency.substring("step1_".length()), ""));
        }
        return new RulesEngineFactory(context, null).getDynamicRelevance(facts, rules);
    }

    private static JSONObject field(JSONObject form, String key) {
        return MotherMentorMotherChildUtils.field(form, key);
    }

    private static void set(JSONObject form, String key, String value) {
        MotherMentorMotherChildUtils.put(form, key, value);
    }

    private static int index(JSONObject form, String key) throws Exception {
        JSONArray fields = form.getJSONObject("step1").getJSONArray("fields");
        for (int i = 0; i < fields.length(); i++) {
            if (key.equals(fields.getJSONObject(i).getString("key"))) return i;
        }
        fail("Missing field " + key);
        return -1;
    }

    private static String after(String key) {
        return CHILD_ART_STARTED + "_after_" + key;
    }
}
