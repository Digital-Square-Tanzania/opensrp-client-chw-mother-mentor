package org.smartregister.chw.mothermentor.forms;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.*;
import static org.smartregister.chw.mothermentor.util.MotherMentorMotherChildUtils.field;
import static org.smartregister.chw.mothermentor.util.MotherMentorMotherChildUtils.put;
import static org.smartregister.chw.mothermentor.util.MotherMentorMotherChildUtils.values;

import android.app.Application;

import com.vijay.jsonwizard.activities.JsonFormActivity;
import com.vijay.jsonwizard.rules.RulesEngineFactory;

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
import org.smartregister.chw.mothermentor.actionhelper.MotherMentorVisitChildActionHelper;
import org.smartregister.chw.mothermentor.actionhelper.MotherMentorVisitTypeActionHelper;
import org.smartregister.chw.mothermentor.model.BaseMotherMentorVisitAction.Status;
import org.smartregister.chw.mothermentor.repository.MotherMentorMotherChildRepository.State;
import org.smartregister.chw.mothermentor.util.MotherMentorChildFeeding;
import org.smartregister.chw.mothermentor.util.MotherMentorDeliveryChildren;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.Scanner;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, manifest = Config.NONE)
public class MamaKadiChildFeedingTest {
    private static final LocalDate BIRTH = new LocalDate(2026, 8, 31);
    private static final String RULES = "mothermentor_mother_child_relevance.yml";
    private static final String WATER = "chk_plain_water";
    private static final String OTHER = "chk_something_else";

    @Test
    public void nativeRelevanceUsesTheSavedVisitDateAndCurrentSelectionsInBothLocales() throws Exception {
        for (String directory : new String[] {"json.form", "json.form-sw"}) {
            JSONObject form = form(directory);
            JsonFormActivity activity = Robolectric.buildActivity(JsonFormActivity.class).get();
            ReflectionHelpers.setField(activity, "mJSONObject", form);
            activity.setRulesEngineFactory(new RulesEngineFactory(
                    RuntimeEnvironment.getApplication(), Collections.emptyMap()));
            Map<String, JSONObject> nativeFields = ReflectionHelpers.getField(activity, "formFields");
            JSONArray fields = form.getJSONObject("step1").getJSONArray("fields");
            for (int i = 0; i < fields.length(); i++) {
                JSONObject field = fields.getJSONObject(i);
                nativeFields.put("step1_" + field.getString("key"), field);
            }

            MotherMentorChildFeeding.prepare(form, BIRTH.plusMonths(2));
            assertTrue(relevant(activity, MAMA_CHILD_FEEDING_TYPE));
            assertFalse(relevant(activity, OTHER_FOOD_CHILD_FEEDS));
            put(form, MAMA_CHILD_FEEDING_TYPE, "breast_milk_only");
            assertFalse(relevant(activity, OTHER_FOOD_CHILD_FEEDS));
            put(form, MAMA_CHILD_FEEDING_TYPE, "other_feeds");
            assertTrue(relevant(activity, OTHER_FOOD_CHILD_FEEDS));
            assertFalse(relevant(activity, OTHER_FOOD_CHILD_FEEDS_SPECIFY));
            selectNativeFeeds(form, WATER, OTHER);
            assertTrue(relevant(activity, OTHER_FOOD_CHILD_FEEDS_SPECIFY));
            selectNativeFeeds(form, WATER);
            assertFalse(relevant(activity, OTHER_FOOD_CHILD_FEEDS_SPECIFY));

            MotherMentorChildFeeding.prepare(form, BIRTH.plusMonths(6).minusDays(1));
            assertTrue(relevant(activity, MAMA_CHILD_FEEDING_TYPE));
            MotherMentorChildFeeding.prepare(form, BIRTH.plusMonths(6));
            assertFalse(relevant(activity, MAMA_CHILD_FEEDING_TYPE));
            MotherMentorChildFeeding.prepare(form, BIRTH.plusMonths(7));
            assertFalse(relevant(activity, MAMA_CHILD_FEEDING_TYPE));
            MotherMentorChildFeeding.prepare(form, BIRTH.plusMonths(2));
            for (String answer : new String[] {"never_breastfed", "not_breastfeeding"}) {
                put(form, MAMA_BREASTFEEDING_STATUS, answer);
                assertFalse(relevant(activity, MAMA_CHILD_FEEDING_TYPE));
            }
            assertEquals("100", field(form, OTHER_FOOD_CHILD_FEEDS_SPECIFY)
                    .getJSONObject("v_max_length").getString("value"));
        }
    }

    @Test
    public void completenessRequiresValidFeedsAndNonblankOtherTextUpTo100Characters() throws Exception {
        JSONObject form = form("json.form");
        MotherMentorChildFeeding.prepare(form, BIRTH.plusMonths(2));
        assertFalse(MotherMentorChildFeeding.isComplete(form));
        put(form, MAMA_CHILD_FEEDING_TYPE, "other_feeds");
        assertFalse(MotherMentorChildFeeding.isComplete(form));
        put(form, OTHER_FOOD_CHILD_FEEDS, "[\"chk_none\"]");
        assertFalse(MotherMentorChildFeeding.isComplete(form));
        put(form, OTHER_FOOD_CHILD_FEEDS, new JSONArray().put(WATER).put(OTHER).toString());
        put(form, OTHER_FOOD_CHILD_FEEDS_SPECIFY, "   ");
        assertFalse(MotherMentorChildFeeding.isComplete(form));
        String max = String.join("", Collections.nCopies(100, "a"));
        put(form, OTHER_FOOD_CHILD_FEEDS_SPECIFY, max);
        assertTrue(MotherMentorChildFeeding.isComplete(form));
        put(form, OTHER_FOOD_CHILD_FEEDS_SPECIFY, max + "a");
        assertFalse(MotherMentorChildFeeding.isComplete(form));

        put(form, OTHER_FOOD_CHILD_FEEDS, new JSONArray().put(WATER).toString());
        MotherMentorChildFeeding.normalize(form);
        assertEquals("", values(form).get(OTHER_FOOD_CHILD_FEEDS_SPECIFY));
        assertTrue(MotherMentorChildFeeding.isComplete(form));
        put(form, MAMA_CHILD_FEEDING_TYPE, "breast_milk_only");
        MotherMentorChildFeeding.normalize(form);
        assertEquals("", values(form).get(OTHER_FOOD_CHILD_FEEDS));
        assertTrue(MotherMentorChildFeeding.isComplete(form));
        put(form, MAMA_BREASTFEEDING_STATUS, "not_breastfeeding");
        MotherMentorChildFeeding.normalize(form);
        assertEquals("", values(form).get(MAMA_CHILD_FEEDING_TYPE));
    }

    @Test
    public void twinsStoreIndependentCodesAndRestoreOnlyTheirOwnAnswers() throws Exception {
        JSONObject first = form("json.form");
        first.put(MotherMentorDeliveryChildren.NUMBER, 1);
        put(first, MAMA_CHILD_FEEDING_TYPE, "breast_milk_only");
        MotherMentorChildFeeding.prepare(first, BIRTH.plusMonths(2));

        JSONObject second = form("json.form-sw");
        second.put(MotherMentorDeliveryChildren.NUMBER, 2);
        put(second, MAMA_CHILD_FEEDING_TYPE, "other_feeds");
        put(second, OTHER_FOOD_CHILD_FEEDS, new JSONArray()
                .put(new JSONObject().put("value", WATER).put("text", "Maji").toString()).put(OTHER).toString());
        put(second, OTHER_FOOD_CHILD_FEEDS_SPECIFY, "Synthetic feed");
        MotherMentorChildFeeding.prepare(second, BIRTH.plusMonths(2));

        Map<String, String> saved = MotherMentorDeliveryChildren.actionValues(first);
        saved.putAll(MotherMentorDeliveryChildren.actionValues(second));
        saved.put(MotherMentorDeliveryChildren.SECTIONS, "true");
        Map<String, String> firstAnswers = MotherMentorDeliveryChildren.section(saved, 1);
        Map<String, String> secondAnswers = MotherMentorDeliveryChildren.section(saved, 2);
        assertEquals("breast_milk_only", firstAnswers.get(MAMA_CHILD_FEEDING_TYPE));
        assertEquals("", firstAnswers.get(OTHER_FOOD_CHILD_FEEDS));
        assertEquals("other_feeds", secondAnswers.get(MAMA_CHILD_FEEDING_TYPE));
        assertEquals(new JSONArray().put(WATER).put(OTHER).toString(), secondAnswers.get(OTHER_FOOD_CHILD_FEEDS));
        assertEquals("Synthetic feed", secondAnswers.get(OTHER_FOOD_CHILD_FEEDS_SPECIFY));
        assertFalse(secondAnswers.containsKey(MAMA_CHILD_UNDER_SIX_MONTHS));
        assertFalse(saved.containsKey(OTHER_FOOD_CHILD_FEEDS));
    }

    @Test
    public void childActionRequiresFeedingAndReopensTheSavedChecklist() throws Exception {
        JSONObject entry = new JSONObject().put("encounter_type", "Mother Mentor Services")
                .put("metadata", new JSONObject()).put("step1", new JSONObject()
                        .put("fields", new JSONArray()
                                .put(answer(ATTENDANCE_TYPE, "repeat"))
                                .put(answer(FOLLOW_UP_STATUS, "found"))
                                .put(answer(MAMA_ENROLLMENT_PREGNANCY_STATUS, "breast_feeding"))
                                .put(answer(MAMA_TAREHE_KUJIFUNGUA, BIRTH.toString()))));
        MotherMentorVisitChildActionHelper helper = new MotherMentorVisitChildActionHelper(
                new MotherMentorVisitTypeActionHelper(null), () -> {}, 2);
        helper.onJsonFormLoaded(asset("json.form").toString(), RuntimeEnvironment.getApplication(), null);
        LocalDate visitDate = BIRTH.plusMonths(2);
        State child = new State(BIRTH);
        JSONObject payload = new JSONObject(helper.prepare(entry, Collections.emptyMap(), child,
                Collections.emptyMap(), visitDate));
        put(payload, MotherMentorDeliveryChildren.SEX, "female");
        put(payload, MAMA_CHILD_STATUS, "alive");
        put(payload, MAMA_BREASTFEEDING_STATUS, "breastfeeding");
        put(payload, MAMA_HEI_TEST_DONE, "no");
        helper.onPayloadReceived(payload.toString());
        assertEquals(Status.PENDING, helper.evaluateStatusOnPayload());
        put(payload, MAMA_CHILD_FEEDING_TYPE, "other_feeds");
        selectNativeFeeds(payload, WATER, OTHER);
        put(payload, OTHER_FOOD_CHILD_FEEDS_SPECIFY, "Synthetic feed");
        helper.onPayloadReceived(payload.toString());
        assertEquals(Status.COMPLETED, helper.evaluateStatusOnPayload());

        JSONObject normalized = new JSONObject(helper.postProcess(payload.toString()));
        Map<String, String> observations = MotherMentorDeliveryChildren.actionValues(normalized);
        JSONObject reopened = new JSONObject(helper.prepare(entry,
                MotherMentorDeliveryChildren.section(observations, 2), child, Collections.emptyMap(), visitDate));
        assertEquals("other_feeds", values(reopened).get(MAMA_CHILD_FEEDING_TYPE));
        assertEquals(new JSONArray().put(WATER).put(OTHER).toString(), values(reopened).get(OTHER_FOOD_CHILD_FEEDS));
        assertEquals("Synthetic feed", values(reopened).get(OTHER_FOOD_CHILD_FEEDS_SPECIFY));
        JSONArray options = field(reopened, OTHER_FOOD_CHILD_FEEDS).getJSONArray("options");
        for (int i = 0; i < options.length(); i++) {
            JSONObject option = options.getJSONObject(i);
            if (OTHER.equals(option.getString("key"))) assertTrue(option.getBoolean("value"));
        }
    }

    private JSONObject form(String directory) throws Exception {
        JSONObject form = asset(directory);
        put(form, MAMA_CHILD_PATH, "true");
        put(form, MAMA_CHILD_STATUS, "alive");
        put(form, MAMA_BREASTFEEDING_STATUS, "breastfeeding");
        form.getJSONObject("step1").getJSONArray("fields")
                .put(answer(MAMA_TAREHE_KUJIFUNGUA, BIRTH.toString()).put("type", "hidden"));
        return form;
    }

    private JSONObject asset(String directory) throws Exception {
        try (Scanner scanner = new Scanner(RuntimeEnvironment.getApplication().getAssets()
                .open(directory + "/mothermentor_visit_child.json"), "UTF-8")) {
            return new JSONObject(scanner.useDelimiter("\\A").next());
        }
    }

    private JSONObject answer(String key, String value) throws Exception {
        return new JSONObject().put("key", key).put("value", value);
    }

    private boolean relevant(JsonFormActivity activity, String key) throws Exception {
        String[] address = {"rules-engine", RULES, "step1_" + key};
        JSONObject source = activity.getObjectUsingAddress(address, false);
        Facts facts = ReflectionHelpers.callInstanceMethod(activity, "getEntries",
                ClassParameter.from(String[].class, address), ClassParameter.from(JSONObject.class, source));
        return activity.getRulesEngineFactory().getRelevance(facts, RULES);
    }

    private void selectNativeFeeds(JSONObject form, String... selected) throws Exception {
        JSONObject checklist = field(form, OTHER_FOOD_CHILD_FEEDS);
        checklist.put("value", new JSONArray(Arrays.asList(selected)));
        JSONArray options = checklist.getJSONArray("options");
        for (int i = 0; i < options.length(); i++) {
            JSONObject option = options.getJSONObject(i);
            option.put("value", Arrays.asList(selected).contains(option.getString("key")));
        }
    }
}
