package org.smartregister.chw.mothermentor.forms;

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
import org.joda.time.LocalDate;
import org.smartregister.chw.mothermentor.util.MotherMentorChildEidResultForm;
import org.smartregister.chw.mothermentor.util.MotherMentorChildResultPrompt;

import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;

import static org.junit.Assert.*;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.*;

/** Actual SDK dependency discovery, rather than manually supplied MVEL facts. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, manifest = Config.NONE)
public class MotherMentorChildEidHeiNativeRulesTest {
    private static final String RULES = "mothermentor_child_eid_hei_relevance.yml";

    @Test
    public void directConfirmationReferralAndTestingUseOnlyTheirOwnQuestionsInBothLanguages() throws Exception {
        for (String directory : new String[] {"json.form", "json.form-sw"}) {
            NativeForm form = new NativeForm(directory);
            form.answer(MTOTO_ENTRY_SOURCE, "direct");
            form.answer(MTOTO_RUFAA_STATE_BEFORE, "confirmation_needed");
            assertFalse(form.relevant(MTOTO_REFERRAL_AGREEMENT));
            form.answer(MTOTO_RUFAA_TEST, "at_birth");
            assertTrue(form.relevant(MTOTO_REFERRAL_AGREEMENT));
            form.answer(MTOTO_REFERRAL_AGREEMENT, "agreed");
            assertFalse(form.relevant(CHILD_EID_ARRIVED_AT_FACILITY));

            form.answer(MTOTO_RETURN_FLOW, "1");
            form.answer(MTOTO_RUFAA_STATE_BEFORE, "confirmation_referred");
            assertFalse(form.relevant(MTOTO_REFERRAL_AGREEMENT));
            assertTrue(form.relevant(CHILD_EID_ARRIVED_AT_FACILITY));
            form.answer(CHILD_EID_ARRIVED_AT_FACILITY, "no");
            assertTrue(form.relevant(MTOTO_SABABU_KUTOFIKA));
            assertFalse(form.relevant(MAMA_HEI_TEST_DONE));
            form.answer(CHILD_EID_ARRIVED_AT_FACILITY, "yes");
            assertTrue(form.relevant(CHILD_EID_FACILITY_ARRIVAL_DATE));
            assertTrue(form.relevant(MAMA_HEI_TEST_DONE));
            form.answer(MAMA_HEI_TEST_DONE, "no");
            assertTrue(form.relevant(MTOTO_SABABU_KUTOPIMWA));
            form.answer(MAMA_HEI_TEST_DONE, "yes");
            assertFalse(form.relevant(CHILD_EID_TEST_TYPE));
            assertTrue(form.relevant(MAMA_HEI_TEST_DATE));
            assertFalse(form.field(MTOTO_RESULT_RECEIVED_DATE).has("key"));
            assertTrue(form.relevant(MAMA_HEI_TEST_RESULT));
            form.answer(MAMA_HEI_TEST_RESULT, "positive");
            assertFalse(form.relevant(MTOTO_CONFIRMATORY_RESULT));
        }
    }

    @Test
    public void standaloneFormKeepsTheSampleReadOnlyAndShowsQuestionsForThePendingState() throws Exception {
        String resultRules = "mothermentor_child_eid_record_result_relevance.yml";
        for (String directory : new String[] {"json.form", "json.form-sw"}) {
            NativeForm form = new NativeForm(directory, MotherMentorChildEidResultForm.FORM_NAME, resultRules);
            LocalDate sampleDate = new LocalDate(2026, 10, 20);
            MotherMentorChildEidResultForm.prepare(form.form, RuntimeEnvironment.getApplication(),
                    "six_weeks", sampleDate, "awaiting_result");
            assertTrue(form.field("child_eid_result_sample_label").getBoolean("read_only"));
            assertTrue(form.field("child_eid_result_sample_date_label").getBoolean("read_only"));
            assertFalse(form.field(MTOTO_RESULT_RECEIVED_DATE).has("key"));
            assertEquals(3, form.field(MTOTO_CONFIRMATORY_RESULT).getJSONArray("options").length());

            assertTrue(form.relevant(MTOTO_RECEIVED_RESULT));
            assertFalse(form.relevant(MTOTO_CONFIRMATORY_TEST_DONE));
            form.answer(MTOTO_RECEIVED_RESULT, "positive");
            assertTrue(form.relevant(MTOTO_CONFIRMATORY_TEST_DONE));
            assertFalse(form.relevant(MTOTO_CONFIRMATORY_RESULT));
            form.answer(MTOTO_CONFIRMATORY_TEST_DONE, "yes");
            assertTrue(form.relevant(MTOTO_CONFIRMATORY_RESULT));
            form.answer(MTOTO_RECEIVED_RESULT, "negative");
            assertFalse(form.relevant(MTOTO_CONFIRMATORY_RESULT));
            NativeForm confirmation = new NativeForm(directory, MotherMentorChildEidResultForm.FORM_NAME, resultRules);
            MotherMentorChildEidResultForm.prepare(confirmation.form, RuntimeEnvironment.getApplication(),
                    "six_weeks", sampleDate, "awaiting_confirm");
            assertTrue(confirmation.relevant(MTOTO_CONFIRMATORY_TEST_DONE));
            assertFalse(confirmation.relevant(MTOTO_RECEIVED_RESULT));
            assertFalse(confirmation.relevant(MTOTO_CONFIRMATORY_RESULT));
            confirmation.answer(MTOTO_CONFIRMATORY_TEST_DONE, "yes");
            assertTrue(confirmation.relevant(MTOTO_CONFIRMATORY_RESULT));
            assertEquals(3, confirmation.field(MTOTO_CONFIRMATORY_RESULT).getJSONArray("options").length());
            confirmation.answer(MTOTO_CONFIRMATORY_RESULT, "pending");
            confirmation.answer(MTOTO_CONFIRMATORY_RESULT, "negative");

            NativeForm finalResult = new NativeForm(directory, MotherMentorChildEidResultForm.FORM_NAME, resultRules);
            MotherMentorChildEidResultForm.prepare(finalResult.form, RuntimeEnvironment.getApplication(),
                    "eighteen_months", sampleDate, "awaiting_confirm");
            assertTrue(finalResult.relevant(MTOTO_CONFIRMATORY_TEST_DONE));
            assertEquals(2, finalResult.field(MTOTO_CONFIRMATORY_RESULT).getJSONArray("options").length());
        }
    }

    @Test
    public void firstReferralShowsNoTestingOrArrivalQuestionsInEitherLanguage() throws Exception {
        for (String directory : new String[] {"json.form", "json.form-sw"}) {
            NativeForm form = new NativeForm(directory);
            form.answer(MTOTO_RUFAA_STATE_BEFORE, "none");
            form.answer(MAMA_HEI_DUE_TESTS, "[\"nine_months\"]");
            assertTrue(form.relevant(MTOTO_REFERRAL_AGREEMENT));
            assertEquals("none", form.facts(MTOTO_REFERRAL_AGREEMENT)
                    .get("step1_" + MTOTO_RUFAA_STATE_BEFORE));
            assertEquals("[\"nine_months\"]", form.facts(MTOTO_REFERRAL_AGREEMENT)
                    .get("step1_" + MAMA_HEI_DUE_TESTS));
            form.answer(CHILD_EID_TEST_TYPE, "eighteen_months");
            form.answer(CHILD_EID_ARRIVED_AT_FACILITY, "yes");
            form.answer(CHILD_EID_FINAL_HIV_TEST_DONE, "yes");
            for (String key : new String[] {CHILD_EID_TEST_TYPE, CHILD_EID_ARRIVED_AT_FACILITY,
                    CHILD_EID_FACILITY_ARRIVAL_DATE, CHILD_EID_FINAL_HIV_TEST_DONE,
                    CHILD_EID_FINAL_HIV_TEST_DATE, CHILD_EID_FINAL_HIV_RESULT}) {
                assertFalse(directory + ":" + key, form.relevant(key));
            }
            for (String key : new String[] {"child_eid_referral_agreed_note", "child_eid_referral_refused_note"}) {
                assertFalse(key, form.field(key).has("key"));
            }
            form.answer(MAMA_HEI_DUE_TESTS, "[]");
            assertFalse(form.relevant(MTOTO_REFERRAL_AGREEMENT));
        }
    }

    @Test
    public void existingReturnQuestionsAppearOnlyForTheEligibleStageAndArrivalBranch() throws Exception {
        for (String directory : new String[] {"json.form", "json.form-sw"}) {
            NativeForm form = new NativeForm(directory);
            form.answer(MTOTO_RUFAA_STATE_BEFORE, "referred");
            form.answer(MAMA_HEI_DUE_TESTS, "[\"nine_months\"]");
            form.answer(CHILD_EID_HEI_REVIEW_TESTS, "[\"nine_months\"]");
            assertFalse(form.relevant(MTOTO_REFERRAL_AGREEMENT));
            assertTrue(form.relevant(CHILD_EID_TEST_TYPE));
            form.answer(CHILD_EID_TEST_TYPE, "nine_months");
            assertTrue(form.relevant(CHILD_EID_ARRIVED_AT_FACILITY));
            assertFalse(form.relevant(CHILD_EID_FACILITY_ARRIVAL_DATE));
            form.answer(CHILD_EID_ARRIVED_AT_FACILITY, "yes");
            assertTrue(form.relevant(CHILD_EID_FACILITY_ARRIVAL_DATE));
            assertFalse(form.relevant(CHILD_EID_FINAL_HIV_TEST_DONE));
            form.answer(CHILD_EID_TEST_TYPE, "eighteen_months");
            assertFalse(form.relevant(CHILD_EID_ARRIVED_AT_FACILITY));
            assertFalse(form.relevant(CHILD_EID_FINAL_HIV_TEST_DONE));
            form.answer(MAMA_HEI_DUE_TESTS, "[\"eighteen_months\"]");
            form.answer(CHILD_EID_HEI_REVIEW_TESTS, "[\"eighteen_months\"]");
            assertTrue(form.relevant(CHILD_EID_ARRIVED_AT_FACILITY));
            assertTrue(form.relevant(CHILD_EID_FINAL_HIV_TEST_DONE));
            form.answer(CHILD_EID_FINAL_HIV_TEST_DONE, "yes");
            assertTrue(form.relevant(CHILD_EID_FINAL_HIV_RESULT));
            assertTrue(form.relevant(CHILD_EID_FINAL_HIV_TEST_DATE));
            form.answer(MAMA_HEI_DUE_TESTS, "[]");
            form.answer(CHILD_EID_HEI_REVIEW_TESTS, "[]");
            assertFalse(form.relevant(CHILD_EID_FINAL_HIV_TEST_DONE));
            assertFalse(form.relevant(CHILD_EID_FINAL_HIV_RESULT));
        }
    }

    @Test
    public void cessationDateTracksBreastfeedingWithoutDeveloperHint() throws Exception {
        for (String directory : new String[] {"json.form", "json.form-sw"}) {
            NativeForm form = new NativeForm(directory);
            form.answer(MAMA_BREASTFEEDING_STATUS, "breastfeeding");
            assertFalse(form.relevant(MAMA_TAREHE_ACHA_KUNYONYESHA));
            form.answer(MAMA_BREASTFEEDING_STATUS, "never_breastfed");
            assertFalse(form.relevant(MAMA_TAREHE_ACHA_KUNYONYESHA));
            form.answer(MAMA_BREASTFEEDING_STATUS, "not_breastfeeding");
            assertEquals("not_breastfeeding", form.facts(MAMA_TAREHE_ACHA_KUNYONYESHA)
                    .get("step1_" + MAMA_BREASTFEEDING_STATUS));
            assertTrue(form.relevant(MAMA_TAREHE_ACHA_KUNYONYESHA));
            assertFalse(form.field("child_eid_weaning_hint").has("key"));
        }
    }

    @Test
    public void newReturnBranchesUseOnlyTheirOwnQuestionsInBothLanguages() throws Exception {
        for (String directory : new String[] {"json.form", "json.form-sw"}) {
            NativeForm form = new NativeForm(directory);
            form.answer(MTOTO_RETURN_FLOW, "1");
            form.answer(MTOTO_RUFAA_STATE_BEFORE, "referred");
            assertTrue(form.relevant(CHILD_EID_ARRIVED_AT_FACILITY));
            assertFalse(form.relevant(CHILD_EID_TEST_TYPE));
            assertFalse(form.relevant(MTOTO_RESULT_RECEIVED));
            form.answer(CHILD_EID_ARRIVED_AT_FACILITY, "no");
            assertTrue(form.relevant(MTOTO_SABABU_KUTOFIKA));
            form.answer(MTOTO_SABABU_KUTOFIKA, "other");
            assertTrue(form.relevant(MTOTO_SABABU_KUTOFIKA_OTHER));
            form.answer(CHILD_EID_ARRIVED_AT_FACILITY, "yes");
            assertFalse(form.relevant(MTOTO_SABABU_KUTOFIKA_OTHER));
            assertTrue(form.relevant(CHILD_EID_FACILITY_ARRIVAL_DATE));
            assertTrue(form.relevant(MAMA_HEI_TEST_DONE));
            form.answer(MAMA_HEI_TEST_DONE, "no");
            assertTrue(form.relevant(MTOTO_SABABU_KUTOPIMWA));
            form.answer(MAMA_HEI_TEST_DONE, "yes");
            form.answer(MAMA_HEI_DUE_TESTS, "[\"nine_months\"]");
            assertTrue(form.relevant(CHILD_EID_TEST_TYPE));
            form.answer(CHILD_EID_TEST_TYPE, "nine_months");
            assertTrue(form.relevant(MAMA_HEI_TEST_DATE));
            assertFalse(form.field(MTOTO_RESULT_RECEIVED_DATE).has("key"));
            assertTrue(form.relevant(MAMA_HEI_TEST_RESULT));
            assertFalse(form.relevant(CHILD_EID_FINAL_HIV_TEST_DONE));
            form.answer(MAMA_HEI_TEST_RESULT, "positive");
            assertTrue(form.relevant(MTOTO_CONFIRMATORY_TEST_DONE));
            assertFalse(form.relevant(MTOTO_CONFIRMATORY_RESULT));
            form.answer(MTOTO_RUFAA_STATE_BEFORE, "awaiting_result");
            assertFalse(form.relevant(CHILD_EID_ARRIVED_AT_FACILITY));
            assertTrue(form.relevant(MTOTO_RESULT_RECEIVED));
            assertFalse(form.relevant(MTOTO_CONFIRMATORY_TEST_DONE));
            form.answer(MTOTO_RESULT_RECEIVED, "yes");
            assertTrue(form.relevant(MTOTO_RECEIVED_RESULT));
            assertFalse(form.relevant(MAMA_HEI_TEST_DATE));
            form.answer(MTOTO_RECEIVED_RESULT, "positive");
            assertTrue(form.relevant(MTOTO_CONFIRMATORY_TEST_DONE));
            form.answer(MTOTO_CONFIRMATORY_TEST_DONE, "no");
            assertFalse(form.relevant(MTOTO_CONFIRMATORY_RESULT));
            form.answer(MTOTO_CONFIRMATORY_TEST_DONE, "yes");
            assertTrue(form.relevant(MTOTO_CONFIRMATORY_RESULT));
            form.answer(MTOTO_RECEIVED_RESULT, "negative");
            assertFalse(form.relevant(MTOTO_CONFIRMATORY_TEST_DONE));
            assertFalse(form.relevant(MTOTO_CONFIRMATORY_RESULT));
            form.answer(MTOTO_RUFAA_STATE_BEFORE, "awaiting_confirm");
            assertFalse(form.relevant(MTOTO_RECEIVED_RESULT));
            assertTrue(form.relevant(MTOTO_CONFIRMATORY_TEST_DONE));
            assertTrue(form.relevant(MTOTO_CONFIRMATORY_RESULT));
            assertEquals("hidden", form.field(MTOTO_CONFIRMATION_RECEIVED).getString("type"));
            assertEquals("true", form.field(MTOTO_CONFIRMATORY_TEST_DONE)
                    .getJSONObject("v_required").getString("value"));
            assertEquals("true", form.field(MTOTO_CONFIRMATORY_RESULT)
                    .getJSONObject("v_required").getString("value"));
        }
    }

    @Test
    public void pendingScreeningAndConfirmationShowTheLocalizedToastOnlyOnActiveHeiPaths() throws Exception {
        for (String language : new String[] {"en", "sw"}) {
            Context context = RuntimeEnvironment.getApplication();
            Configuration config = new Configuration(context.getResources().getConfiguration());
            config.setLocale(new Locale(language));
            NativeForm form = new NativeForm("sw".equals(language) ? "json.form-sw" : "json.form",
                    "mothermentor_child_eid_hei", RULES, context.createConfigurationContext(config));

            form.answer(MTOTO_RETURN_FLOW, "1");
            form.answer(MTOTO_RUFAA_STATE_BEFORE, "referred");
            form.answer(CHILD_EID_ARRIVED_AT_FACILITY, "yes");
            form.answer(MAMA_HEI_TEST_DONE, "yes");
            form.answer(MAMA_HEI_DUE_TESTS, "[\"nine_months\"]");
            form.answer(CHILD_EID_TEST_TYPE, "nine_months");
            String expected = "sw".equals(language) ? "Fuatilia majibu ya kipimo cha mtoto kituoni."
                    : "Follow up the child's test result at the facility.";
            assertPendingToast(form, MAMA_HEI_TEST_RESULT, expected);

            form.answer(MAMA_HEI_TEST_RESULT, "positive");
            form.answer(MTOTO_CONFIRMATORY_TEST_DONE, "yes");
            assertPendingToast(form, MTOTO_CONFIRMATORY_RESULT, expected);
            form.answer(MTOTO_CONFIRMATORY_RESULT, "pending");
            form.answer(MAMA_HEI_TEST_RESULT, "negative");
            assertFalse(form.relevant(MTOTO_CONFIRMATORY_RESULT + "_pending_note"));

            form.answer(MTOTO_RUFAA_STATE_BEFORE, "confirmation_referred");
            form.answer(MTOTO_RUFAA_TEST, "at_birth");
            assertPendingToast(form, MAMA_HEI_TEST_RESULT, expected);
            form.answer(MAMA_HEI_TEST_RESULT, "pending");
            form.answer(MTOTO_RUFAA_TEST, "miezi18");
            assertFalse(form.relevant("mama_hei_test_pending_note"));

            form.answer(MTOTO_RUFAA_STATE_BEFORE, "awaiting_result");
            form.answer(MTOTO_RESULT_RECEIVED, "yes");
            form.answer(MTOTO_RECEIVED_RESULT, "positive");
            form.answer(MTOTO_CONFIRMATORY_TEST_DONE, "yes");
            assertPendingToast(form, MTOTO_CONFIRMATORY_RESULT, expected);
            form.answer(MTOTO_RESULT_RECEIVED, "no");
            form.answer(MTOTO_CONFIRMATORY_RESULT, "pending");
            assertFalse(form.relevant(MTOTO_CONFIRMATORY_RESULT + "_pending_note"));

            form.answer(MTOTO_RUFAA_STATE_BEFORE, "awaiting_confirm");
            form.answer(MTOTO_PENDING_TEST, "miezi9");
            assertPendingToast(form, MTOTO_CONFIRMATORY_RESULT, expected);
            form.answer(MTOTO_CONFIRMATORY_RESULT, "pending");
            form.answer(MTOTO_PENDING_TEST, "miezi18");
            assertFalse(form.relevant(MTOTO_CONFIRMATORY_RESULT + "_pending_note"));
        }
    }

    @Test
    public void confirmedPositiveAdviceAppearsOnlyBesideAnActiveConfirmationInBothLanguages() throws Exception {
        for (String language : new String[] {"en", "sw"}) {
            Context context = RuntimeEnvironment.getApplication();
            Configuration config = new Configuration(context.getResources().getConfiguration());
            config.setLocale(new Locale(language));
            NativeForm form = new NativeForm("sw".equals(language) ? "json.form-sw" : "json.form",
                    "mothermentor_child_eid_hei", RULES, context.createConfigurationContext(config));
            form.answer(MTOTO_RETURN_FLOW, "1");
            form.answer(MTOTO_RUFAA_STATE_BEFORE, "referred");
            form.answer(CHILD_EID_ARRIVED_AT_FACILITY, "yes");
            form.answer(MAMA_HEI_TEST_DONE, "yes");
            form.answer(MAMA_HEI_DUE_TESTS, "[\"nine_months\"]");
            form.answer(CHILD_EID_TEST_TYPE, "nine_months");
            form.answer(MAMA_HEI_TEST_RESULT, "positive");
            assertFalse(form.relevant(MAMA_HEI_TEST_RESULT + "_confirmed_positive_note"));
            form.answer(MTOTO_CONFIRMATORY_TEST_DONE, "yes");
            assertConfirmationToast(form, MTOTO_CONFIRMATORY_RESULT, language);
            form.answer(MTOTO_CONFIRMATORY_TEST_DONE, "no");
            assertFalse(form.relevant(MTOTO_CONFIRMATORY_RESULT + "_confirmed_positive_note"));

            form.answer(MTOTO_RUFAA_STATE_BEFORE, "confirmation_referred");
            form.answer(MTOTO_RUFAA_TEST, "at_birth");
            assertConfirmationToast(form, MAMA_HEI_TEST_RESULT, language);
            assertFalse(form.relevant(MTOTO_CONFIRMATORY_RESULT + "_confirmed_positive_note"));

            form.answer(MTOTO_RUFAA_STATE_BEFORE, "awaiting_result");
            form.answer(MTOTO_RESULT_RECEIVED, "yes");
            form.answer(MTOTO_RECEIVED_RESULT, "positive");
            form.answer(MTOTO_CONFIRMATORY_TEST_DONE, "yes");
            assertConfirmationToast(form, MTOTO_CONFIRMATORY_RESULT, language);
            form.answer(MTOTO_RUFAA_STATE_BEFORE, "awaiting_confirm");
            assertConfirmationToast(form, MTOTO_CONFIRMATORY_RESULT, language);
        }
    }

    private void assertConfirmationToast(NativeForm form, String result, String language) throws Exception {
        String note = result + "_confirmed_positive_note";
        JSONObject field = form.field(note);
        assertEquals("sw".equals(language) ? "Hakikisha mtoto ameunganishwa na huduma za ART."
                : "Make sure the child is linked to ART services.", field.getString("text"));
        assertEquals("toaster_notes", field.getString("type"));
        assertEquals("info", field.getString("toaster_type"));
        assertEquals("ui_only", field.getString("openmrs_entity"));
        assertFalse(field.has("v_required"));
        JSONArray fields = form.form.getJSONObject("step1").getJSONArray("fields");
        for (int i = 1; i < fields.length(); i++) {
            if (note.equals(fields.getJSONObject(i).getString("key"))) {
                assertEquals(result, fields.getJSONObject(i - 1).getString("key"));
                break;
            }
        }
        for (String answer : new String[] {"", "negative", "pending", "positive"}) {
            form.answer(result, answer);
            assertEquals("positive".equals(answer), form.relevant(note));
        }
    }

    private void assertPendingToast(NativeForm form, String result, String text) throws Exception {
        String note = MAMA_HEI_TEST_RESULT.equals(result) ? "mama_hei_test_pending_note" : result + "_pending_note";
        JSONObject field = form.field(note);
        assertEquals("toaster_notes", field.getString("type"));
        assertEquals("info", field.getString("toaster_type"));
        assertEquals("ui_only", field.getString("openmrs_entity"));
        assertFalse(field.has("v_required"));
        assertEquals(text, field.getString("text"));
        JSONArray fields = form.form.getJSONObject("step1").getJSONArray("fields");
        int count = 0;
        for (int i = 1; i < fields.length(); i++) {
            if (note.equals(fields.getJSONObject(i).getString("key"))) {
                assertEquals(result, fields.getJSONObject(i - 2).getString("key"));
                assertEquals(result + "_confirmed_positive_note", fields.getJSONObject(i - 1).getString("key"));
                count++;
            }
        }
        assertEquals(1, count);
        for (String code : new String[] {"", "pending", "negative", "positive"}) {
            form.answer(result, code);
            assertEquals("pending".equals(code), form.relevant(note));
        }
    }

    private static final class NativeForm {
        private final JSONObject form;
        private final JsonFormActivity activity;
        private final String rules;

        NativeForm(String directory) throws Exception {
            this(directory, "mothermentor_child_eid_hei", RULES);
        }

        NativeForm(String directory, String formName, String rules) throws Exception {
            this(directory, formName, rules, null);
        }

        NativeForm(String directory, String formName, String rules, Context locale) throws Exception {
            this.rules = rules;
            try (Scanner scanner = new Scanner(RuntimeEnvironment.getApplication().getAssets()
                    .open(directory + "/" + formName + ".json"), "UTF-8").useDelimiter("\\A")) {
                form = new JSONObject(scanner.next());
            }
            if (locale != null) {
                MotherMentorChildResultPrompt.addPendingNotes(form, locale, MAMA_HEI_TEST_RESULT, MTOTO_CONFIRMATORY_RESULT);
                MotherMentorChildResultPrompt.addConfirmationNotes(form, locale,
                        MAMA_HEI_TEST_RESULT, MTOTO_CONFIRMATORY_RESULT);
            }
            activity = Robolectric.buildActivity(JsonFormActivity.class).get();
            ReflectionHelpers.setField(activity, "mJSONObject", form);
            activity.setRulesEngineFactory(new RulesEngineFactory(
                    RuntimeEnvironment.getApplication(), Collections.emptyMap()));
            Map<String, JSONObject> fields = ReflectionHelpers.getField(activity, "formFields");
            JSONArray definitions = form.getJSONObject("step1").getJSONArray("fields");
            for (int i = 0; i < definitions.length(); i++) {
                JSONObject field = definitions.getJSONObject(i);
                fields.put("step1_" + field.getString("key"), field);
            }
        }

        void answer(String key, String value) throws Exception {
            field(key).put("value", value);
        }

        JSONObject field(String key) throws Exception {
            return FormUtils.getFieldFromForm(form, key);
        }

        Facts facts(String key) throws Exception {
            JSONObject field = FormUtils.getFieldFromForm(form, key);
            String file = field.getJSONObject("relevance").getJSONObject("rules-engine")
                    .getJSONObject("ex-rules").getString("rules-file");
            assertEquals(rules, file);
            String[] address = {"rules-engine", file, "step1_" + key};
            JSONObject source = activity.getObjectUsingAddress(address, false);
            return ReflectionHelpers.callInstanceMethod(activity, "getEntries",
                    ClassParameter.from(String[].class, address),
                    ClassParameter.from(JSONObject.class, source));
        }

        boolean relevant(String key) throws Exception {
            return activity.getRulesEngineFactory().getRelevance(facts(key), rules);
        }
    }
}
