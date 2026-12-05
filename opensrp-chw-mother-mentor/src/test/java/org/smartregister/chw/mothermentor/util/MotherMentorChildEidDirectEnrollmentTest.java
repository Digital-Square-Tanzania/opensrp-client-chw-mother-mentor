package org.smartregister.chw.mothermentor.util;

import android.app.Application;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.view.View;
import android.widget.LinearLayout;

import androidx.appcompat.view.ContextThemeWrapper;

import com.vijay.jsonwizard.activities.JsonFormActivity;
import com.vijay.jsonwizard.rules.RulesEngineFactory;
import com.vijay.jsonwizard.widgets.MaskEditTextFactory;

import org.jeasy.rules.api.Facts;
import org.joda.time.LocalDate;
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
import org.smartregister.chw.mothermentor.R;
import org.smartregister.chw.mothermentor.repository.MotherMentorChildEidRepository;
import org.smartregister.clientandeventmodel.Event;
import org.smartregister.domain.tag.FormTag;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import io.github.softmedtanzania.MaskedEditText;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.*;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, manifest = Config.NONE)
public class MotherMentorChildEidDirectEnrollmentTest {
    private static final String WEANED_LAST_TEST = "direct_enrollment_last_test_weaned";
    private static final String CTC_KNOWN = "direct_enrollment_mother_ctc_known";
    private static final String STANDARD_HEI = "direct_enrollment_hei_standard";
    private static final String NM_HEI = "direct_enrollment_hei_nm";
    private static final String STANDARD_NUMBER = "01-02-0300-000201-C01";
    private static final String NM_NUMBER = "01-02-0300-NM0001-C01";
    private final Context context = RuntimeEnvironment.getApplication();
    private final LocalDate day = LocalDate.now();

    @Test
    @Config(qualifiers = "en")
    public void priorBirthTestDoesNotPreventEnrollmentForMissedSixWeekTest() throws Exception {
        Map<String, String> child = child(day.minusWeeks(10));
        JSONObject form = prepare(child, "");
        MotherMentorMotherChildUtils.put(form, LAST_TEST, "at_birth");
        MotherMentorMotherChildUtils.put(form, LAST_TEST_RESULT, "negative");
        MotherMentorChildEidDirectEnrollment.prepareForEvent(context, null, form, child, "Family");
        Map<String, String> values = MotherMentorMotherChildUtils.values(form);
        assertEquals("direct", values.get(MTOTO_ENTRY_SOURCE));
        assertEquals("wiki6", values.get(MTOTO_MISSED_TEST));
        assertEquals(day.minusWeeks(4).toString(), values.get(MTOTO_MISSED_DUE));
        assertEquals("", values.get(HEI_NUMBER));
        assertEquals("", values.get(MOTHER_BASE_ENTITY_ID));
        assertEquals("never_breastfed", values.get(BREASTFEEDING_STATUS));
        assertEquals("", values.get(WEANING_DATE));
    }

    @Test
    @Config(qualifiers = "sw")
    public void twentyDayOldChildGetsNextTestRatherThanAnEnrollment() throws Exception {
        Map<String, String> child = child(day.minusDays(20));
        JSONObject form = prepare(child, "-sw");
        assertNull(MotherMentorMotherChildUtils.field(form, MOTHER_CTC_NUMBER));
        assertNull(MotherMentorMotherChildUtils.field(form, HEI_FOLLOW_UP_NUMBER));
        assertNull(MotherMentorMotherChildUtils.field(form, STANDARD_HEI).optJSONObject("v_required"));
        assertEquals("mask_edit_text", MotherMentorMotherChildUtils.field(form, STANDARD_HEI).optString("type"));
        MotherMentorMotherChildUtils.put(form, LAST_TEST, "no_test_has_been_done_yet");
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> MotherMentorChildEidDirectEnrollment.prepareForEvent(context, null, form, child, "Family"));
        assertTrue(error.getMessage().contains("Kipimo kinachofuata"));
        assertTrue(error.getMessage().contains(MotherMentorMotherPregnancyUtils.displayDate(day.plusDays(22))));
    }

    @Test
    public void pendingRequiresADateAndPositiveUsesConfirmationReferral() throws Exception {
        Map<String, String> child = child(day.minusWeeks(10));
        JSONObject form = prepare(child, "");
        MotherMentorMotherChildUtils.put(form, LAST_TEST, "dbs_6");
        MotherMentorMotherChildUtils.put(form, LAST_TEST_RESULT, "pending");
        assertThrows(IllegalArgumentException.class,
                () -> MotherMentorChildEidDirectEnrollment.prepareForEvent(context, null, form, child, "Family"));
        MotherMentorMotherChildUtils.put(form, MTOTO_ENTRY_TEST_DATE, day.minusWeeks(3).toString());
        MotherMentorChildEidDirectEnrollment.prepareForEvent(context, null, form, child, "Family");
        assertEquals("awaiting_result", MotherMentorMotherChildUtils.values(form).get(MTOTO_RUFAA_STATE));
        assertEquals(day.minusWeeks(3).toString(), MotherMentorMotherChildUtils.values(form).get(MTOTO_ENTRY_TEST_DATE));

        JSONObject positive = prepare(child, "");
        MotherMentorMotherChildUtils.put(positive, LAST_TEST, "at_birth");
        MotherMentorMotherChildUtils.put(positive, LAST_TEST_RESULT, "positive");
        MotherMentorChildEidDirectEnrollment.prepareForEvent(context, null, positive, child, "Family");
        assertEquals("confirmation_needed", MotherMentorMotherChildUtils.values(positive).get(MTOTO_RUFAA_STATE));
        assertEquals("at_birth", MotherMentorMotherChildUtils.values(positive).get(MTOTO_RUFAA_TEST));
    }

    @Test
    public void wizardUsesOneLastTestGroupAndChecksTheResultOfTheActiveGroup() throws Exception {
        for (String locale : new String[] {"", "-sw"}) {
            JSONObject form = prepare(child(day.minusMonths(15)), locale);
            JsonFormActivity activity = nativeActivity(form);
            assertTrue(relevant(activity, form, LAST_TEST));
            assertFalse(relevant(activity, form, WEANED_LAST_TEST));
            assertFalse(relevant(activity, form, LAST_TEST_RESULT));
            MotherMentorMotherChildUtils.put(form, LAST_TEST, "no_test_has_been_done_yet");
            assertFalse(relevant(activity, form, LAST_TEST_RESULT));
            MotherMentorMotherChildUtils.put(form, LAST_TEST, "at_birth");
            assertTrue(relevant(activity, form, LAST_TEST_RESULT));
            MotherMentorMotherChildUtils.put(form, LAST_TEST_RESULT, "pending");
            assertTrue(relevant(activity, form, MTOTO_ENTRY_TEST_DATE));

            MotherMentorMotherChildUtils.put(form, BREASTFEEDING_STATUS, "stop_breast_feeding");
            assertFalse(relevant(activity, form, LAST_TEST));
            assertTrue(relevant(activity, form, WEANED_LAST_TEST));
            assertFalse(relevant(activity, form, LAST_TEST_RESULT));
            MotherMentorMotherChildUtils.put(form, WEANED_LAST_TEST, "three_months_after_weaning");
            assertTrue(relevant(activity, form, LAST_TEST_RESULT));
        }
    }

    @Test
    public void lastTestOptionsFollowWeaningDateAndClearIneligibleDraftAnswers() throws Exception {
        for (String locale : new String[] {"", "-sw"}) {
            LocalDate dob = day.minusMonths(14);
            JSONObject form = prepare(child(dob), locale);
            MotherMentorMotherChildUtils.put(form, BREASTFEEDING_STATUS, "stop_breast_feeding");
            MotherMentorMotherChildUtils.put(form, WEANING_DATE, dob.plusMonths(5).toString());
            MotherMentorChildEidDirectEnrollment.refreshLastTestOptions(context, form, day);
            JSONArray options = MotherMentorMotherChildUtils.field(form, WEANED_LAST_TEST).getJSONArray("options");
            assertFalse(options.toString().contains("three_months_after_weaning"));

            MotherMentorMotherChildUtils.put(form, WEANING_DATE, dob.plusMonths(10).toString());
            MotherMentorChildEidDirectEnrollment.refreshLastTestOptions(context, form, day);
            assertEquals("three_months_after_weaning", options.getJSONObject(options.length() - 1).getString("key"));
            MotherMentorMotherChildUtils.put(form, WEANED_LAST_TEST, "three_months_after_weaning");
            MotherMentorMotherChildUtils.put(form, LAST_TEST_RESULT, "pending");
            MotherMentorMotherChildUtils.put(form, MTOTO_ENTRY_TEST_DATE, day.toString());

            MotherMentorMotherChildUtils.put(form, WEANING_DATE, dob.plusMonths(9).toString());
            MotherMentorChildEidDirectEnrollment.refreshLastTestOptions(context, form, day);
            assertFalse(options.toString().contains("three_months_after_weaning"));
            assertEquals("", MotherMentorMotherChildUtils.values(form).get(WEANED_LAST_TEST));
            assertEquals("", MotherMentorMotherChildUtils.values(form).get(LAST_TEST_RESULT));
            assertEquals("", MotherMentorMotherChildUtils.values(form).get(MTOTO_ENTRY_TEST_DATE));
        }
    }

    @Test
    public void lastTestListOmitsPostWeaningDatesAtOrAfterEighteenMonths() throws Exception {
        for (String locale : new String[] {"", "-sw"}) {
            LocalDate dob = day.minusMonths(20).withDayOfMonth(15);
            LocalDate cutoff = dob.plusMonths(18);
            JSONObject form = prepare(child(dob), locale);
            MotherMentorMotherChildUtils.put(form, BREASTFEEDING_STATUS, "stop_breast_feeding");
            JSONArray options = MotherMentorMotherChildUtils.field(form, WEANED_LAST_TEST).getJSONArray("options");
            for (int offset : new int[]{-1, 0, 1}) {
                MotherMentorMotherChildUtils.put(form, WEANING_DATE, cutoff.plusDays(offset).minusMonths(3).toString());
                MotherMentorChildEidDirectEnrollment.refreshLastTestOptions(context, form, day);
                assertEquals(offset < 0, options.toString().contains("three_months_after_weaning"));
            }
        }
    }

    @Test
    public void nativeOptionalHeiPlaceholderRemainsBlankOnEnrollment() throws Exception {
        Map<String, String> child = child(day.minusWeeks(10));
        String[][] inputs = {{"yes", STANDARD_HEI, "00-00-0000-000000-C00"},
                {"no", NM_HEI, "00-00-0000-NM0000-C00"}};
        for (String[] input : inputs) {
            for (String number : new String[] {"", input[2]}) {
                JSONObject form = prepare(child, "");
                MotherMentorMotherChildUtils.put(form, CTC_KNOWN, input[0]);
                MotherMentorMotherChildUtils.put(form, input[1], number);
                MotherMentorChildEidDirectEnrollment.prepareForEvent(context, null, form, child, "Family");
                assertEquals("", MotherMentorMotherChildUtils.values(form).get(HEI_NUMBER));
            }
        }
        assertEquals("01-00-0000-000000-C00",
                MotherMentorChildEidDirectEnrollment.normalizeHeiNumber("01-00-0000-000000-C00"));
    }

    @Test
    @Config(qualifiers = "en")
    public void englishHeiChoiceShowsClearsAndFormatsTheActiveInput() throws Exception {
        assertHeiChoice("", "Is the mother's CTC number known?", "Yes", "No");
    }

    @Test
    @Config(qualifiers = "sw")
    public void swahiliHeiChoiceShowsClearsAndFormatsTheActiveInput() throws Exception {
        assertHeiChoice("-sw", "Namba ya CTC ya mama inajulikana?", "Ndiyo", "Hapana");
    }

    @Test
    public void directEnrollmentRequiresTheChoiceAndRejectsWrongFormats() throws Exception {
        Map<String, String> child = child(day.minusWeeks(10));
        JSONObject form = prepare(child, "");
        MotherMentorMotherChildUtils.put(form, CTC_KNOWN, "");
        assertEquals(context.getString(R.string.mothermentor_eid_direct_required),
                assertThrows(IllegalArgumentException.class, () -> save(form, child, null)).getMessage());

        MotherMentorMotherChildUtils.put(form, CTC_KNOWN, "no");
        MotherMentorMotherChildUtils.put(form, NM_HEI, STANDARD_NUMBER);
        assertEquals(context.getString(R.string.mothermentor_eid_direct_hei_nm_invalid),
                assertThrows(IllegalArgumentException.class, () -> save(form, child, null)).getMessage());
        MotherMentorMotherChildUtils.put(form, CTC_KNOWN, "yes");
        MotherMentorMotherChildUtils.put(form, STANDARD_HEI, NM_NUMBER);
        assertEquals(context.getString(R.string.mothermentor_eid_direct_hei_invalid),
                assertThrows(IllegalArgumentException.class, () -> save(form, child, null)).getMessage());

        MotherMentorMotherChildUtils.put(form, HEI_REGISTERED, "no");
        MotherMentorMotherChildUtils.put(form, CTC_KNOWN, "");
        assertEquals(context.getString(R.string.mothermentor_eid_direct_required),
                assertThrows(IllegalArgumentException.class, () -> save(form, child, null)).getMessage());
        MotherMentorMotherChildUtils.put(form, CTC_KNOWN, "no");
        save(form, child, null);
        assertEquals("", MotherMentorMotherChildUtils.values(form).get(HEI_NUMBER));
    }

    @Test
    public void bothFormatsUseTheSharedDuplicateCheckAndReplayTheCanonicalObservation() throws Exception {
        Map<String, String> child = child(day.minusWeeks(10));
        String table = Constants.TABLES.MOTHERMENTOR_ENROLL_CHILD_EID;
        String[][] inputs = {{"yes", STANDARD_HEI, STANDARD_NUMBER}, {"no", NM_HEI, NM_NUMBER}};
        for (String[] input : inputs) {
            try (SQLiteDatabase data = SQLiteDatabase.create(null)) {
                data.execSQL("CREATE TABLE " + table + " (base_entity_id TEXT, hei_number TEXT)");
                data.execSQL("CREATE TABLE event (baseEntityId TEXT, eventType TEXT, json TEXT)");
                net.zetetic.database.sqlcipher.SQLiteDatabase db = mock(net.zetetic.database.sqlcipher.SQLiteDatabase.class);
                when(db.rawQuery(anyString(), nullable(String[].class))).thenAnswer(
                        call -> data.rawQuery(call.getArgument(0), call.getArgument(1)));
                JSONObject form = prepare(child, "");
                MotherMentorMotherChildUtils.put(form, CTC_KNOWN, input[0]);
                MotherMentorMotherChildUtils.put(form, STANDARD_HEI, STANDARD_NUMBER);
                MotherMentorMotherChildUtils.put(form, NM_HEI, NM_NUMBER);
                data.execSQL("INSERT INTO " + table + " VALUES ('another-child', ?)", new Object[] {input[2]});
                assertEquals(context.getString(R.string.mothermentor_eid_direct_hei_duplicate),
                        assertThrows(IllegalArgumentException.class, () -> save(form, child, db)).getMessage());
                data.execSQL("UPDATE " + table + " SET base_entity_id='child'");

                save(form, child, db);
                FormTag tag = new FormTag();
                tag.providerId = "test-provider";
                tag.locationId = "test-location";
                Event event = org.smartregister.util.JsonFormUtils.createEvent(
                        JsonFormUtils.fields(form), form.getJSONObject("metadata"), tag,
                        form.getString("entity_id"), form.getString("encounter_type"), table);
                JSONObject serialized = new JSONObject(MotherMentorJsonFormUtils.gson.toJson(event));
                Map<String, String> observations = MotherMentorVisitCompletion.observationValues(
                        serialized.getJSONArray("obs"));
                assertEquals(input[2], observations.get(HEI_NUMBER));
                for (String transientKey : new String[] {CTC_KNOWN, STANDARD_HEI, NM_HEI}) {
                    assertFalse(observations.containsKey(transientKey));
                }
                data.execSQL("INSERT INTO event VALUES (?, ?, ?)",
                        new Object[] {event.getBaseEntityId(), event.getEventType(), serialized.toString()});
                data.execSQL("UPDATE " + table + " SET hei_number=''");
                assertEquals(input[2], MotherMentorChildEidRepository.getState(db, "child", null)
                        .getEnrollmentValues().get(HEI_NUMBER));
            }
        }
    }

    private void assertHeiChoice(String locale, String label, String yes, String no) throws Exception {
        Map<String, String> child = child(day.minusWeeks(10));
        JSONObject template = template(locale);
        assertNull(MotherMentorMotherChildUtils.field(template, CTC_KNOWN));
        assertTrue(MotherMentorMotherChildUtils.field(template, HEI_NUMBER).getBoolean("read_only"));
        assertTrue(MotherMentorMotherChildUtils.field(template, HEI_NUMBER).has("calculation"));

        JSONObject form = prepare(child, locale);
        JSONObject question = MotherMentorMotherChildUtils.field(form, CTC_KNOWN);
        assertEquals(label, question.getString("label"));
        assertEquals(yes, question.getJSONArray("options").getJSONObject(0).getString("text"));
        assertEquals(no, question.getJSONArray("options").getJSONObject(1).getString("text"));
        assertTrue(question.getJSONObject("v_required").getBoolean("value"));
        JsonFormActivity activity = nativeActivity(form);
        MotherMentorMotherChildUtils.put(form, CTC_KNOWN, "");
        assertFalse(question.has("relevance"));
        assertFalse(relevant(activity, form, STANDARD_HEI));
        assertFalse(relevant(activity, form, NM_HEI));
        MotherMentorMotherChildUtils.put(form, HEI_REGISTERED, "no");
        MotherMentorMotherChildUtils.put(form, CTC_KNOWN, "no");
        assertTrue(relevant(activity, form, "hei_toaster_info"));
        assertFalse(relevant(activity, form, STANDARD_HEI));
        assertFalse(relevant(activity, form, NM_HEI));
        MotherMentorMotherChildUtils.put(form, HEI_REGISTERED, "yes");

        MaskedEditText standard = enrollInput(form, STANDARD_HEI);
        MaskedEditText nm = enrollInput(form, NM_HEI);
        assertEquals("00-00-0000-000000-C00", standard.getText().toString());
        assertEquals("00-00-0000-NM0000-C00", nm.getText().toString());
        assertTrue(MaskEditTextFactory.validate(null, standard).isValid());
        assertTrue(MaskEditTextFactory.validate(null, nm).isValid());

        MotherMentorMotherChildUtils.put(form, CTC_KNOWN, "yes");
        assertTrue(relevant(activity, form, STANDARD_HEI));
        assertFalse(relevant(activity, form, NM_HEI));
        assertNull(MotherMentorMotherChildUtils.field(form, "direct_hei_format"));
        standard.setText("0102030000020101");
        assertEquals(STANDARD_NUMBER, standard.getText().toString());
        MotherMentorMotherChildUtils.put(form, STANDARD_HEI, STANDARD_NUMBER);
        standard.setText("01020");
        assertEquals("01020", standard.getRawText());

        MotherMentorMotherChildUtils.put(form, CTC_KNOWN, "no");
        assertFalse(relevant(activity, form, STANDARD_HEI));
        assertTrue(relevant(activity, form, NM_HEI));
        hideInput(activity, standard);
        assertEquals("", standard.getRawText());
        assertFalse(MotherMentorMotherChildUtils.field(form, STANDARD_HEI).has("value"));
        nm.setText("01020300000101");
        assertEquals(NM_NUMBER, nm.getText().toString());
        assertTrue(MaskEditTextFactory.validate(null, nm).isValid());
        nm.setText("0102030000010");
        assertEquals("0102030000010", nm.getRawText());
        assertFalse(MaskEditTextFactory.validate(null, nm).isValid());
        MotherMentorMotherChildUtils.put(form, NM_HEI, NM_NUMBER);

        MotherMentorMotherChildUtils.put(form, CTC_KNOWN, "yes");
        assertFalse(relevant(activity, form, NM_HEI));
        hideInput(activity, nm);
        assertEquals("", nm.getRawText());
        assertFalse(MotherMentorMotherChildUtils.field(form, NM_HEI).has("value"));
    }

    private MaskedEditText enrollInput(JSONObject form, String key) throws Exception {
        JSONObject field = MotherMentorMotherChildUtils.field(form, key);
        MaskEditTextFactory factory = new MaskEditTextFactory();
        LinearLayout canvas = new LinearLayout(context);
        canvas.setId(View.generateViewId());
        View layout = factory.getRelativeLayout(
                new ContextThemeWrapper(context, androidx.appcompat.R.style.Theme_AppCompat));
        canvas.addView(layout);
        MaskedEditText input = layout.findViewById(com.vijay.jsonwizard.R.id.edit_text);
        input.setMask(field.getString("mask"));
        input.setAllowedChars(field.getString("allowed_chars"));
        input.setHint(field.getString("mask_hint"));
        input.setText("");
        input.setTag(com.vijay.jsonwizard.R.id.address, "step1:" + key);
        input.setTag(com.vijay.jsonwizard.R.id.canvas_ids, new JSONArray().put(canvas.getId()).toString());
        ReflectionHelpers.callInstanceMethod(factory, "addRegexValidator",
                ClassParameter.from(JSONObject.class, field), ClassParameter.from(MaskedEditText.class, input));
        return input;
    }

    private void hideInput(JsonFormActivity activity, MaskedEditText input) {
        ReflectionHelpers.callInstanceMethod(activity, "toggleViewVisibility",
                ClassParameter.from(View.class, input), ClassParameter.from(boolean.class, false),
                ClassParameter.from(boolean.class, false));
    }

    private void save(JSONObject form, Map<String, String> child,
            net.zetetic.database.sqlcipher.SQLiteDatabase db) throws Exception {
        MotherMentorChildEidDirectEnrollment.prepareForEvent(context, db, form, child, "Family");
    }

    @Test
    @Config(qualifiers = "en")
    public void englishRegistrationShowsSexAndSavesTheChildIdentityValue() throws Exception {
        assertChildSex("", "Male", "Female");
    }

    @Test
    @Config(qualifiers = "sw")
    public void swahiliRegistrationShowsSexAndSavesTheChildIdentityValue() throws Exception {
        assertChildSex("-sw", "Wa kiume", "Wa kike");
    }

    private void assertChildSex(String directory, String male, String female) throws Exception {
        String[] storedValues = {"male", "female", "Ke (Msichana)", "Me (Mvulana)"};
        String[] captions = {male, female, female, male};
        for (int i = 0; i < storedValues.length; i++) {
            Map<String, String> child = child(day.minusWeeks(10));
            child.put(GENDER, storedValues[i]);
            JSONObject form = prepare(child, directory);
            JSONObject sex = MotherMentorMotherChildUtils.field(form, CHILD_SEX);
            assertEquals(captions[i], sex.getString("value"));
            assertTrue(sex.getBoolean("read_only"));
            assertFalse(sex.has("relevance"));
            assertEquals("concept", sex.getString("openmrs_entity"));
            assertEquals(CHILD_SEX, sex.getString("openmrs_entity_id"));
            assertTrue(MotherMentorChildEidLabels.cardSummary(context, child).startsWith(captions[i]));

            MotherMentorMotherChildUtils.put(form, LAST_TEST, "no_test_has_been_done_yet");
            MotherMentorChildEidDirectEnrollment.prepareForEvent(context, null, form, child, "Family");
            assertEquals(storedValues[i], sex.getString("value"));
            assertEquals(storedValues[i], child.get(GENDER));
            assertEquals(child.get(BASE_ENTITY_ID), form.getString("entity_id"));
        }
    }

    private JsonFormActivity nativeActivity(JSONObject form) throws Exception {
        JsonFormActivity activity = Robolectric.buildActivity(JsonFormActivity.class).get();
        ReflectionHelpers.setField(activity, "mJSONObject", form);
        activity.setRulesEngineFactory(new RulesEngineFactory(context, Collections.emptyMap()));
        ReflectionHelpers.callInstanceMethod(activity, "initComparisons");
        Map<String, JSONObject> fields = ReflectionHelpers.getField(activity, "formFields");
        for (int i = 1; i <= form.getInt("count"); i++) {
            String step = "step" + i;
            JSONArray definitions = form.getJSONObject(step).getJSONArray("fields");
            for (int j = 0; j < definitions.length(); j++) {
                JSONObject field = definitions.getJSONObject(j);
                fields.put(step + "_" + field.getString("key"), field);
            }
        }
        return activity;
    }

    private boolean relevant(JsonFormActivity activity, JSONObject form, String key) throws Exception {
        JSONObject relevance = MotherMentorMotherChildUtils.field(form, key).getJSONObject("relevance");
        String source = relevance.keys().next();
        JSONObject comparison = relevance.getJSONObject(source);
        String ruleStep = LAST_TEST_RESULT.equals(key) ? "step4_" : "step1_";
        String[] address = "rules-engine".equals(source)
                ? new String[]{source, comparison.getJSONObject("ex-rules").getString("rules-file"), ruleStep + key}
                : source.split(":");
        Facts facts = ReflectionHelpers.callInstanceMethod(activity, "getValueFromAddress",
                ClassParameter.from(String[].class, address), ClassParameter.from(boolean.class, false));
        return ReflectionHelpers.callInstanceMethod(activity, "isRelevant",
                ClassParameter.from(Facts.class, facts), ClassParameter.from(JSONObject.class, comparison));
    }

    private JSONObject prepare(Map<String, String> child, String locale) throws Exception {
        JSONObject form = template(locale);
        MotherMentorChildEidDirectEnrollment.prepareForm(context, form, child, "Family");
        MotherMentorMotherChildUtils.put(form, HEI_REGISTERED, "yes");
        MotherMentorMotherChildUtils.put(form, CTC_KNOWN, "yes");
        MotherMentorMotherChildUtils.put(form, MTOTO_CAREGIVER_NAME, "Test Caregiver");
        MotherMentorMotherChildUtils.put(form, MTOTO_CAREGIVER_RELATIONSHIP, "father");
        MotherMentorMotherChildUtils.put(form, BREASTFEEDING_STATUS, "never_breastfed");
        MotherMentorMotherChildUtils.put(form, LAST_TEST, "no_test_has_been_done_yet");
        return form;
    }

    private JSONObject template(String locale) throws Exception {
        File file = new File("src/main/assets/json.form" + locale + "/mothermentor_enroll_child_eid.json");
        return new JSONObject(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
    }

    private Map<String, String> child(LocalDate birthday) {
        Map<String, String> identity = new LinkedHashMap<>();
        identity.put(BASE_ENTITY_ID, "child");
        identity.put(FIRST_NAME, "Test Child");
        identity.put(RELATIONAL_ID, "family");
        identity.put(DOB, birthday.toString());
        return identity;
    }
}
