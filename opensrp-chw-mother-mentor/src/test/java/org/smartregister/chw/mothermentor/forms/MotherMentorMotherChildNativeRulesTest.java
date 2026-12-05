package org.smartregister.chw.mothermentor.forms;

import static org.junit.Assert.*;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.*;

import android.app.Application;
import android.content.Context;
import android.content.res.Configuration;
import com.vijay.jsonwizard.activities.JsonFormActivity;
import com.vijay.jsonwizard.rules.RulesEngineFactory;
import com.vijay.jsonwizard.utils.FormUtils;
import org.jeasy.rules.api.Facts;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import org.robolectric.util.ReflectionHelpers.ClassParameter;
import org.smartregister.chw.mothermentor.util.MotherMentorChildResultPrompt;
import org.smartregister.chw.mothermentor.util.MotherMentorDeliveryChildren;
import org.smartregister.chw.mothermentor.util.MotherMentorHeiSchedule.Stage;
import org.smartregister.chw.mothermentor.util.MotherMentorMotherChildUtils;

import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;

/** Exercises dependency discovery and fact extraction from the actual native SDK. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, manifest = Config.NONE)
public class MotherMentorMotherChildNativeRulesTest {
    @Test
    public void nativeFactsIncludeTheHiddenPathAndEveryActiveBranchDependencyInBothLanguages() throws Exception {
        for (String language : new String[] {"json.form", "json.form-sw"}) {
            NativeForm nativeForm = new NativeForm(language);
            nativeForm.answer(MAMA_CHILD_PATH, "true");
            nativeForm.answer(MAMA_CHILD_STATUS, "alive");
            nativeForm.answer(MAMA_BREASTFEEDING_STATUS, "not_breastfeeding");
            nativeForm.answer(MAMA_HEI_DUE_TESTS, "[\"nine_months\",\"three_months_after_weaning\"]");
            nativeForm.answer(MAMA_HEI_TEST_DONE, "yes");
            nativeForm.answer(MAMA_HEI_TEST_RESULT, "positive");
            for (String key : new String[] {MAMA_CHILD_STATUS, MAMA_CHILD_AGE_NOTE,
                    MAMA_HEI_NEXT_TEST_NOTE, MAMA_BREASTFEEDING_STATUS,
                    MAMA_TAREHE_ACHA_KUNYONYESHA, MAMA_HEI_TEST_DONE,
                    MAMA_HEI_TEST_TYPE_CHOICE, MAMA_HEI_TEST_DATE,
                    MAMA_HEI_TEST_RESULT, MAMA_HEI_CONFIRMATORY_TEST_DONE}) {
                Facts facts = nativeForm.facts(key);
                assertTrue(language + ":" + key + " missing path fact: " + facts.asMap().keySet(),
                        facts.asMap().containsKey("step1_" + MAMA_CHILD_PATH));
                assertEquals("true", facts.get("step1_" + MAMA_CHILD_PATH));
                assertTrue(language + ":" + key, nativeForm.relevant(key));
            }
            Facts confirmation = nativeForm.facts(MAMA_HEI_CONFIRMATORY_TEST_DONE);
            assertEquals("alive", confirmation.get("step1_" + MAMA_CHILD_STATUS));
            assertEquals("yes", confirmation.get("step1_" + MAMA_HEI_TEST_DONE));
            assertEquals("positive", confirmation.get("step1_" + MAMA_HEI_TEST_RESULT));
            assertEquals("[\"nine_months\",\"three_months_after_weaning\"]",
                    confirmation.get("step1_" + MAMA_HEI_DUE_TESTS));
            assertFalse(nativeForm.relevant(MAMA_HEI_CONFIRMATORY_RESULT));
            nativeForm.answer(MAMA_HEI_CONFIRMATORY_TEST_DONE, "yes");
            assertTrue(nativeForm.relevant(MAMA_HEI_CONFIRMATORY_RESULT));
            nativeForm.answer(MAMA_HEI_CONFIRMATORY_TEST_DONE, "no");
            assertFalse(nativeForm.relevant(MAMA_HEI_CONFIRMATORY_RESULT));
            assertFalse(nativeForm.relevant(MAMA_TAREHE_MTOTO_ALIFARIKI));
        }
    }

    @Test
    public void nativeVisibilityTracksNoDueTestSingleStageResultsAndChildDeath() throws Exception {
        for (String language : new String[] {"json.form", "json.form-sw"}) {
            NativeForm nativeForm = new NativeForm(language);
            nativeForm.answer(MAMA_CHILD_PATH, "true");
            assertTrue(nativeForm.relevant(MAMA_CHILD_STATUS));
            assertFalse(nativeForm.relevant(MAMA_BREASTFEEDING_STATUS));
            nativeForm.answer(MAMA_CHILD_STATUS, "alive");
            nativeForm.answer(MAMA_BREASTFEEDING_STATUS, "breastfeeding");
            assertTrue(nativeForm.relevant(MAMA_BREASTFEEDING_STATUS));
            assertFalse(nativeForm.relevant(MAMA_TAREHE_ACHA_KUNYONYESHA));
            assertFalse(nativeForm.relevant(MAMA_HEI_TEST_DONE));
            nativeForm.answer(MAMA_BREASTFEEDING_STATUS, "never_breastfed");
            assertFalse(nativeForm.relevant(MAMA_TAREHE_ACHA_KUNYONYESHA));
            nativeForm.answer(MAMA_BREASTFEEDING_STATUS, "not_breastfeeding");
            assertTrue(nativeForm.relevant(MAMA_TAREHE_ACHA_KUNYONYESHA));
            nativeForm.answer(MAMA_HEI_DUE_TESTS, "[\"eighteen_months\"]");
            assertTrue(nativeForm.relevant(MAMA_HEI_TEST_DONE));
            nativeForm.answer(MAMA_HEI_TEST_DONE, "yes");
            assertFalse(nativeForm.relevant(MAMA_HEI_TEST_TYPE_CHOICE));
            assertTrue(nativeForm.relevant(MAMA_HEI_TEST_DATE));
            assertFalse(FormUtils.getFieldFromForm(nativeForm.form, MAMA_HEI_TEST_RECEIVED_DATE).has("key"));
            assertFalse(FormUtils.getFieldFromForm(nativeForm.form, MAMA_BIRTH_TEST_RECEIVED_DATE).has("key"));
            assertTrue(nativeForm.relevant(MAMA_HEI_TEST_RESULT));
            nativeForm.answer(MAMA_HEI_TEST_RESULT, "positive");
            assertTrue(nativeForm.relevant(MAMA_HEI_CONFIRMATORY_TEST_DONE));
            nativeForm.answer(MAMA_HEI_TEST_RESULT, "negative");
            assertFalse(nativeForm.relevant(MAMA_HEI_CONFIRMATORY_TEST_DONE));
            nativeForm.answer(MAMA_HEI_TEST_RESULT, "pending");
            nativeForm.answer(MAMA_HEI_TEST_DONE, "no");
            assertFalse(nativeForm.relevant(MAMA_HEI_TEST_DATE));
            assertFalse(nativeForm.relevant(MAMA_HEI_TEST_RESULT));
            nativeForm.answer(MAMA_CHILD_STATUS, "deceased");
            assertTrue(nativeForm.relevant(MAMA_TAREHE_MTOTO_ALIFARIKI));
            assertFalse(nativeForm.relevant(MAMA_BREASTFEEDING_STATUS));
            assertFalse(nativeForm.relevant(MAMA_HEI_TEST_DONE));
            nativeForm.answer(MAMA_CHILD_PATH, "false");
            assertFalse(nativeForm.relevant(MAMA_CHILD_STATUS));
            assertFalse(nativeForm.relevant(MAMA_TAREHE_MTOTO_ALIFARIKI));
        }
    }

    @Test
    public void packagedScreeningPromptsAreLocalizedNativeNotesBeforePreparation() throws Exception {
        for (String language : new String[] {"en", "sw"}) {
            NativeForm form = new NativeForm("sw".equals(language) ? "json.form-sw" : "json.form");
            String expected = "sw".equals(language) ? "Fuatilia majibu ya kipimo cha mtoto kituoni."
                    : "Follow up the child's test result at the facility.";
            form.form.put(MotherMentorDeliveryChildren.NUMBER, 2);
            form.answer(MAMA_CHILD_PATH, "true");
            form.answer(MAMA_CHILD_STATUS, "alive");
            form.answer(MAMA_BIRTH_TEST_REQUIRED, "true");
            form.answer(MAMA_BIRTH_TEST_DONE, "yes");
            assertPendingToast(form, MAMA_BIRTH_TEST_RESULT, "mama_birth_test_pending_note", expected);
            form.answer(MAMA_HEI_TEST_DONE, "yes");
            form.answer(MAMA_HEI_DUE_TESTS, "[\"six_weeks\"]");
            form.answer(MAMA_HEI_TEST_TYPE, "six_weeks");
            assertPendingToast(form, MAMA_HEI_TEST_RESULT, "mama_hei_test_pending_note", expected);
        }
    }

    @Test
    public void pendingScreeningAndConfirmationUseTheLocalizedToastAtEveryEligibleStage() throws Exception {
        for (String language : new String[] {"en", "sw"}) {
            Context context = RuntimeEnvironment.getApplication();
            Configuration config = new Configuration(context.getResources().getConfiguration());
            config.setLocale(new Locale(language));
            Context locale = context.createConfigurationContext(config);
            String directory = "sw".equals(language) ? "json.form-sw" : "json.form";
            NativeForm form = new NativeForm(directory, locale);
            String expected = "sw".equals(language) ? "Fuatilia majibu ya kipimo cha mtoto kituoni."
                    : "Follow up the child's test result at the facility.";
            form.answer(MAMA_CHILD_PATH, "true");
            form.answer(MAMA_CHILD_STATUS, "alive");
            form.form.put(MotherMentorDeliveryChildren.NUMBER, 2);

            form.answer(MAMA_BIRTH_TEST_REQUIRED, "true");
            form.answer(MAMA_BIRTH_TEST_DONE, "yes");
            assertPendingToast(form, MAMA_BIRTH_TEST_RESULT, "mama_birth_test_pending_note", expected);
            form.answer(MAMA_BIRTH_TEST_RESULT, "positive");
            form.answer(MAMA_BIRTH_TEST_CONFIRMATION_DONE, "yes");
            assertPendingToast(form, MAMA_BIRTH_TEST_CONFIRMATION_RESULT,
                    MAMA_BIRTH_TEST_CONFIRMATION_RESULT + "_pending_note", expected);
            form.answer(MAMA_BIRTH_TEST_CONFIRMATION_RESULT, "pending");
            form.answer(MAMA_BIRTH_TEST_RESULT, "negative");
            assertFalse(form.relevant(MAMA_BIRTH_TEST_CONFIRMATION_RESULT + "_pending_note"));

            form.answer(MAMA_HEI_TEST_DONE, "yes");
            for (Stage stage : new Stage[] {Stage.SIX_WEEKS, Stage.NINE_MONTHS, Stage.AFTER_WEANING}) {
                form.answer(MAMA_HEI_DUE_TESTS, new JSONArray().put(stage.getCode()).toString());
                form.answer(MAMA_HEI_TEST_TYPE, stage.getCode());
                assertPendingToast(form, MAMA_HEI_TEST_RESULT, "mama_hei_test_pending_note", expected);
                form.answer(MAMA_HEI_TEST_RESULT, "positive");
                form.answer(MAMA_HEI_CONFIRMATORY_TEST_DONE, "yes");
                assertPendingToast(form, MAMA_HEI_CONFIRMATORY_RESULT,
                        MAMA_HEI_CONFIRMATORY_RESULT + "_pending_note", expected);
            }
            form.answer(MAMA_HEI_TEST_RESULT, "pending");
            form.answer(MAMA_HEI_TEST_TYPE, Stage.EIGHTEEN_MONTHS.getCode());
            form.answer(MAMA_HEI_DUE_TESTS, "[\"eighteen_months\"]");
            assertFalse(form.relevant("mama_hei_test_pending_note"));
            form.answer(MAMA_HEI_TEST_RESULT, "positive");
            form.answer(MAMA_HEI_CONFIRMATORY_RESULT, "pending");
            assertFalse(form.relevant(MAMA_HEI_CONFIRMATORY_RESULT + "_pending_note"));
        }
    }

    @Test
    public void confirmedPositiveAdviceUsesTheActiveBirthOrRoutineConfirmationAndIsDisplayOnly() throws Exception {
        for (String language : new String[] {"en", "sw"}) {
            Context context = RuntimeEnvironment.getApplication();
            Configuration config = new Configuration(context.getResources().getConfiguration());
            config.setLocale(new Locale(language));
            NativeForm form = new NativeForm("sw".equals(language) ? "json.form-sw" : "json.form",
                    context.createConfigurationContext(config));
            String expected = "sw".equals(language) ? "Hakikisha mtoto ameunganishwa na huduma za ART."
                    : "Make sure the child is linked to ART services.";
            form.answer(MAMA_CHILD_PATH, "true");
            form.answer(MAMA_CHILD_STATUS, "alive");
            form.form.put(MotherMentorDeliveryChildren.NUMBER, 2);
            form.answer(MAMA_BIRTH_TEST_REQUIRED, "true");
            form.answer(MAMA_BIRTH_TEST_DONE, "yes");
            form.answer(MAMA_BIRTH_TEST_RESULT, "positive");
            form.answer(MAMA_BIRTH_TEST_CONFIRMATION_DONE, "yes");
            assertConfirmationToast(form, MAMA_BIRTH_TEST_CONFIRMATION_RESULT, expected);

            form.answer(MAMA_HEI_TEST_DONE, "yes");
            form.answer(MAMA_HEI_TEST_RESULT, "positive");
            form.answer(MAMA_HEI_CONFIRMATORY_TEST_DONE, "yes");
            for (Stage stage : new Stage[] {Stage.SIX_WEEKS, Stage.NINE_MONTHS, Stage.AFTER_WEANING,
                    Stage.EIGHTEEN_MONTHS}) {
                form.answer(MAMA_HEI_DUE_TESTS, new JSONArray().put(stage.getCode()).toString());
                form.answer(MAMA_HEI_TEST_TYPE, stage.getCode());
                assertConfirmationToast(form, MAMA_HEI_CONFIRMATORY_RESULT, expected);
            }
            form.answer(MAMA_CHILD_STATUS, "deceased");
            assertFalse(form.relevant(MAMA_HEI_CONFIRMATORY_RESULT + "_confirmed_positive_note"));
            assertFalse(form.relevant(MAMA_BIRTH_TEST_CONFIRMATION_RESULT + "_confirmed_positive_note"));
        }
    }

    private void assertConfirmationToast(NativeForm form, String result, String text) throws Exception {
        String note = result + "_confirmed_positive_note";
        JSONObject field = FormUtils.getFieldFromForm(form.form, note);
        assertEquals("toaster_notes", field.getString("type"));
        assertEquals("info", field.getString("toaster_type"));
        assertEquals("ui_only", field.getString("openmrs_entity"));
        assertEquals(text, field.getString("text"));
        assertFalse(field.has("v_required"));
        for (String answer : new String[] {"", "negative", "pending", "positive"}) {
            form.answer(result, answer);
            assertEquals("positive".equals(answer), form.relevant(note));
        }
        Map<String, String> stored = MotherMentorDeliveryChildren.actionValues(form.form);
        assertEquals("positive", stored.get(MotherMentorDeliveryChildren.observationKey(2, result)));
        assertFalse(stored.containsKey(MotherMentorDeliveryChildren.observationKey(2, note)));
    }

    private void assertPendingToast(NativeForm form, String result, String note, String text) throws Exception {
        JSONObject field = FormUtils.getFieldFromForm(form.form, note);
        assertEquals("toaster_notes", field.getString("type"));
        assertEquals("info", field.getString("toaster_type"));
        assertEquals("ui_only", field.getString("openmrs_entity"));
        assertFalse(field.has("v_required"));
        assertEquals(text, field.getString("text"));
        JSONArray fields = form.form.getJSONObject("step1").getJSONArray("fields");
        int count = 0;
        for (int i = 1; i < fields.length(); i++) {
            if (note.equals(fields.getJSONObject(i).getString("key"))) {
                int offset = result.equals(MAMA_BIRTH_TEST_RESULT) || result.equals(MAMA_HEI_TEST_RESULT) ? 1 : 2;
                assertEquals(result, fields.getJSONObject(i - offset).getString("key"));
                count++;
            }
        }
        assertEquals(1, count);
        for (String code : new String[] {"", "pending", "negative", "positive"}) {
            form.answer(result, code);
            assertEquals("pending".equals(code), form.relevant(note));
        }
        form.answer(result, "pending");
        Map<String, String> stored = MotherMentorDeliveryChildren.actionValues(form.form);
        assertEquals("pending", stored.get(MotherMentorDeliveryChildren.observationKey(2, result)));
        assertFalse(stored.containsKey(MotherMentorDeliveryChildren.observationKey(2, note)));
        assertEquals("pending", MotherMentorMotherChildUtils.values(form.form).get(result));
    }

    private static final class NativeForm {
        private final JSONObject form;
        private final JsonFormActivity activity;

        NativeForm(String language) throws Exception {
            this(language, null);
        }

        NativeForm(String language, Context locale) throws Exception {
            try (Scanner scanner = new Scanner(RuntimeEnvironment.getApplication().getAssets()
                    .open(language + "/mothermentor_visit_child.json"), "UTF-8").useDelimiter("\\A")) {
                form = new JSONObject(scanner.next());
            }
            if (locale != null) {
                MotherMentorChildResultPrompt.addPendingNotes(form, locale,
                        MAMA_BIRTH_TEST_CONFIRMATION_RESULT, MAMA_HEI_CONFIRMATORY_RESULT);
                MotherMentorChildResultPrompt.addConfirmationNotes(form, locale,
                        MAMA_BIRTH_TEST_CONFIRMATION_RESULT, MAMA_HEI_CONFIRMATORY_RESULT);
            }
            activity = Robolectric.buildActivity(JsonFormActivity.class).get();
            ReflectionHelpers.setField(activity, "mJSONObject", form);
            activity.setRulesEngineFactory(new RulesEngineFactory(
                    RuntimeEnvironment.getApplication(), Collections.emptyMap()));
            Map<String, JSONObject> fields = ReflectionHelpers.getField(activity, "formFields");
            JSONArray definitions = form.getJSONObject("step1").getJSONArray("fields");
            for (int index = 0; index < definitions.length(); index++) {
                JSONObject field = definitions.getJSONObject(index);
                fields.put("step1_" + field.getString("key"), field);
            }
        }

        void answer(String key, String value) throws Exception {
            FormUtils.getFieldFromForm(form, key).put("value", value);
        }

        Facts facts(String key) throws Exception {
            JSONObject field = FormUtils.getFieldFromForm(form, key);
            String file = field.getJSONObject("relevance").getJSONObject("rules-engine")
                    .getJSONObject("ex-rules").getString("rules-file");
            String[] address = {"rules-engine", file, "step1_" + key};
            JSONObject source = activity.getObjectUsingAddress(address, false);
            return ReflectionHelpers.callInstanceMethod(activity, "getEntries",
                    ClassParameter.from(String[].class, address),
                    ClassParameter.from(JSONObject.class, source));
        }

        boolean relevant(String key) throws Exception {
            String file = FormUtils.getFieldFromForm(form, key).getJSONObject("relevance")
                    .getJSONObject("rules-engine").getJSONObject("ex-rules").getString("rules-file");
            return activity.getRulesEngineFactory().getRelevance(facts(key), file);
        }
    }
}
