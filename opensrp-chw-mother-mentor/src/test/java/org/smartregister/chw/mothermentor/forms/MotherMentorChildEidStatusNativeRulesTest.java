package org.smartregister.chw.mothermentor.forms;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.*;

import android.app.Application;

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
import org.smartregister.chw.mothermentor.util.MotherMentorChildEidDirectEnrollment;

import java.io.InputStream;
import java.util.Collections;
import java.util.Map;
import java.util.Scanner;

/** Exercise the SDK's dependency discovery before evaluating relevance; never supply facts manually. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, manifest = Config.NONE)
public class MotherMentorChildEidStatusNativeRulesTest {
    private static final String RULES = "mothermentor_child_eid_status_relevance.yml";
    private static final String DIRECT_RULES = "mothermentor_child_eid_direct_enrollment.yml";
    private static final String[] LANGUAGES = {"json.form", "json.form-sw"};

    @Test
    public void childStatusAndDeathQuestionsReceiveActualNativeStatusFacts() throws Exception {
        for (String language : LANGUAGES) {
            JSONObject form = form(language, "mothermentor_child_eid_follow_up_status");
            assertFalse(FormUtils.getFieldFromForm(form, MTOTO_ALIVE_NOTE).has("key"));
            JsonFormActivity activity = nativeActivity(form);
            for (String status : new String[] {"", "found", "not_found"}) {
                set(form, FOLLOW_UP_STATUS, status);
                Facts childFacts = nativeFacts(activity, field(form, MAMA_CHILD_STATUS));
                assertFact(childFacts, FOLLOW_UP_STATUS, status);
                assertEquals("found".equals(status), relevant(activity, childFacts));
                for (String child : new String[] {"", "alive", "deceased"}) {
                    set(form, MAMA_CHILD_STATUS, child);
                    Facts deathFacts = nativeFacts(activity, field(form, MAMA_TAREHE_MTOTO_ALIFARIKI));
                    assertFact(deathFacts, FOLLOW_UP_STATUS, status);
                    assertFact(deathFacts, MAMA_CHILD_STATUS, child);
                    assertEquals(language + ":" + status + ":" + child,
                            "found".equals(status) && "deceased".equals(child), relevant(activity, deathFacts));
                }
            }
        }
    }

    @Test
    public void deathDateFollowsTheDeathBranchInBothLanguages() throws Exception {
        for (String language : LANGUAGES) {
            for (String[] route : new String[][] {
                    {"mothermentor_visit_type", MAMA_NOT_FOUND_REASON, "mothermentor_mother_visit_relevance.yml"},
                    {"mothermentor_iit_follow_up_status", IIT_NOT_FOUND_REASON, "mothermentor_iit_status_relevance.yml"},
                    {"mothermentor_partner_follow_up_status", PARTNER_NOT_FOUND_REASON, "mothermentor_partner_follow_up_workflow.yml"},
                    {"mothermentor_partner_arrival", PARTNER_NOT_FOUND_REASON, "mothermentor_partner_follow_up_workflow.yml"},
                    {"mothermentor_followup_visit", FOLLOW_UP_OUTCOME, "mothermentor_followup_visit.yml"},
                    {"mothermentor_follow_up_status", FOLLOW_UP_STATUS, "mothermentor_death_date_relevance.yml"},
                    {"mothermentor_child_eid_follow_up_status_legacy", FOLLOW_UP_STATUS, "mothermentor_death_date_relevance.yml"}
            }) {
                JSONObject form = form(language, route[0]);
                JsonFormActivity activity = nativeActivity(form);
                if ("mothermentor_visit_type".equals(route[0])) {
                    set(form, ATTENDANCE_TYPE, "repeat");
                }
                if (!FOLLOW_UP_STATUS.equals(route[1]) && !FOLLOW_UP_OUTCOME.equals(route[1])) {
                    set(form, FOLLOW_UP_STATUS, "not_found");
                }
                JSONObject date = field(form, MOTHERMENTOR_DEATH_DATE);
                assertEquals("json.form-sw".equals(language) ? "Tarehe ya kifo" : "Date of death",
                        date.getString("hint"));
                assertTrue(date.getJSONObject("v_required").getBoolean("value"));
                set(form, route[1], FOLLOW_UP_OUTCOME.equals(route[1]) ? "client_deceased" : "deceased");
                assertTrue(language + ":" + route[0], activity.getRulesEngineFactory()
                        .getRelevance(nativeFacts(activity, date, route[2]), route[2]));
                String nonDeathAnswer = FOLLOW_UP_STATUS.equals(route[1]) ? "found"
                        : FOLLOW_UP_OUTCOME.equals(route[1]) ? "client_not_found" : "other";
                set(form, route[1], nonDeathAnswer);
                assertFalse(language + ":" + route[0], activity.getRulesEngineFactory()
                        .getRelevance(nativeFacts(activity, date, route[2]), route[2]));
            }
        }
    }

    @Test
    public void notFoundDeathShowsRequiredDateAndOtherReasonsHideIt() throws Exception {
        for (String language : LANGUAGES) {
            JSONObject form = form(language, "mothermentor_child_eid_follow_up_status");
            JsonFormActivity activity = nativeActivity(form);
            set(form, FOLLOW_UP_STATUS, "not_found");
            JSONObject death = field(form, MAMA_TAREHE_MTOTO_ALIFARIKI);
            assertTrue(death.getJSONObject("v_required").getBoolean("value"));
            for (String option : new String[] {"deceased", "moved_area", "moved_facility", "other"}) {
                set(form, MTOTO_NOT_FOUND_REASON, option);
                Facts facts = nativeFacts(activity, death);
                assertFact(facts, MTOTO_NOT_FOUND_REASON, option);
                assertEquals(language + ":" + option, "deceased".equals(option), relevant(activity, facts));
            }
        }
    }

    @Test
    public void optionalHeiNumberAndGuidanceFollowTheLiveChildStatusInBothLanguages() throws Exception {
        for (String language : LANGUAGES) {
            JSONObject form = form(language, "mothermentor_child_eid_follow_up_status");
            MotherMentorChildEidDirectEnrollment.addOptionalVisitNumber(RuntimeEnvironment.getApplication(), form);
            JsonFormActivity activity = nativeActivity(form);
            for (String status : new String[] {"", "found", "not_found"}) {
                set(form, FOLLOW_UP_STATUS, status);
                for (String child : new String[] {"", "alive", "deceased"}) {
                    set(form, MAMA_CHILD_STATUS, child);
                    boolean childFoundAlive = "found".equals(status) && "alive".equals(child);
                    for (String key : new String[] {HEI_NUMBER, "direct_hei_help"}) {
                        Facts facts = nativeFacts(activity, field(form, key), DIRECT_RULES);
                        assertFact(facts, FOLLOW_UP_STATUS, status);
                        assertFact(facts, MAMA_CHILD_STATUS, child);
                        assertEquals(childFoundAlive, activity.getRulesEngineFactory().getRelevance(facts, DIRECT_RULES));
                    }
                }
            }
        }
    }

    @Test
    public void missingReasonsAndFacilitiesAreExclusiveAcrossAllBranches() throws Exception {
        for (String language : LANGUAGES) {
            JSONObject form = form(language, "mothermentor_child_eid_follow_up_status");
            JsonFormActivity activity = nativeActivity(form);
            for (String status : new String[] {"found", "not_found"}) {
                set(form, FOLLOW_UP_STATUS, status);
                Facts reasonFacts = nativeFacts(activity, field(form, MTOTO_NOT_FOUND_REASON));
                assertFact(reasonFacts, FOLLOW_UP_STATUS, status);
                assertEquals("not_found".equals(status), relevant(activity, reasonFacts));
                for (String reason : new String[] {"", "moved_area", "moved_facility", "other"}) {
                    set(form, MTOTO_NOT_FOUND_REASON, reason);
                    for (String[] branch : new String[][] {
                            {FOLLOW_UP_MOVED_AREA, "moved_area"},
                            {MTOTO_NEW_FACILITY, "moved_facility"},
                            {MTOTO_NOT_FOUND_REASON_OTHER, "other"}}) {
                        Facts facts = nativeFacts(activity, field(form, branch[0]));
                        assertFact(facts, FOLLOW_UP_STATUS, status);
                        assertFact(facts, MTOTO_NOT_FOUND_REASON, reason);
                        assertEquals(language + ":" + status + ":" + reason + ":" + branch[0],
                                "not_found".equals(status) && branch[1].equals(reason), relevant(activity, facts));
                    }
                }
            }
        }
    }

    @Test
    public void bilingualFormsHaveTheExactChoicesAndDistinctRequiredFacilityControl() throws Exception {
        for (String language : LANGUAGES) {
            JSONObject form = form(language, "mothermentor_child_eid_follow_up_status");
            assertOptions(form, FOLLOW_UP_STATUS, "found", "not_found");
            assertOptions(form, MAMA_CHILD_STATUS, "alive", "deceased");
            assertOptions(form, MTOTO_NOT_FOUND_REASON, "deceased", "moved_area", "moved_facility", "other");
            assertEquals("3", field(form, CHILD_EID_FOLLOW_UP_SCHEMA).getString("value"));
            assertEquals("ui_only", field(form, CHILD_DOB).getString("openmrs_entity"));
            assertEquals("concept", field(form, FOLLOW_UP_MOVED_AREA).getString("openmrs_entity"));
            assertTrue(field(form, FOLLOW_UP_MOVED_AREA).getJSONObject("v_required").getBoolean("value"));
            assertTrue(field(form, MTOTO_NEW_FACILITY).getJSONObject("v_required").getBoolean("value"));
            assertTrue(field(form, MAMA_TAREHE_MTOTO_ALIFARIKI).getJSONObject("v_required").getBoolean("value"));
            assertTrue(field(form, MTOTO_NOT_FOUND_REASON_OTHER).getJSONObject("v_required").getBoolean("value"));
            String label = field(form, MAMA_CHILD_STATUS).getString("label");
            assertEquals("json.form-sw".equals(language) ? "Hali ya mtoto" : "Child status", label);
        }
    }

    @Test
    public void nativeEventSerializationKeepsMovedAreaSeparateFromTheFacility() throws Exception {
        for (String language : LANGUAGES) {
            JSONObject form = form(language, "mothermentor_child_eid_follow_up_status");
            set(form, FOLLOW_UP_STATUS, "not_found");
            set(form, MTOTO_NOT_FOUND_REASON, "moved_area");
            set(form, FOLLOW_UP_MOVED_AREA, "Test ward");
            set(form, MTOTO_NEW_FACILITY, "Stale facility");
            set(form, CHILD_DOB, "2026-01-20");
            org.smartregister.chw.mothermentor.util.MotherMentorChildEidStatusUtils
                    .clearInactiveAnswers(form);
            org.smartregister.domain.tag.FormTag tag = new org.smartregister.domain.tag.FormTag();
            tag.providerId = "test-provider"; tag.locationId = "test-location";
            tag.appVersion = 1; tag.databaseVersion = 65;
            Object event = org.smartregister.util.JsonFormUtils.createEvent(
                    form.getJSONObject("step1").getJSONArray("fields"), form.getJSONObject("metadata"),
                    tag, "test-child", "Mother Mentor Child EID Follow Up", "ec_mothermentor_enroll_child_eid");
            Map<String, String> values = org.smartregister.chw.mothermentor.util.MotherMentorVisitCompletion
                    .observationValues(new JSONObject(new com.google.gson.Gson().toJson(event)).getJSONArray("obs"));
            assertEquals("3", values.get(CHILD_EID_FOLLOW_UP_SCHEMA));
            assertEquals("not_found", values.get(FOLLOW_UP_STATUS));
            assertEquals("Test ward", values.get(FOLLOW_UP_MOVED_AREA));
            assertFalse(values.containsKey(MTOTO_NEW_FACILITY));
            for (String key : new String[] {CHILD_DOB, MTOTO_MOVED_AREA_FACILITY, MTOTO_ALIVE_NOTE}) {
                assertFalse(key, values.containsKey(key));
            }
        }
    }

    private void assertOptions(JSONObject form, String key, String... expected) throws Exception {
        JSONArray options = field(form, key).getJSONArray("options");
        assertEquals(expected.length, options.length());
        for (int i = 0; i < expected.length; i++) assertEquals(expected[i], options.getJSONObject(i).getString("key"));
    }

    private JsonFormActivity nativeActivity(JSONObject form) throws Exception {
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
        return activity;
    }

    private Facts nativeFacts(JsonFormActivity activity, JSONObject field) throws Exception {
        return nativeFacts(activity, field, RULES);
    }

    private Facts nativeFacts(JsonFormActivity activity, JSONObject field, String rules) throws Exception {
        JSONObject configuration = field.getJSONObject("relevance")
                .getJSONObject("rules-engine").getJSONObject("ex-rules");
        assertEquals(rules, configuration.getString("rules-file"));
        String[] address = {"rules-engine", rules, "step1_" + field.getString("key")};
        JSONObject source = activity.getObjectUsingAddress(address, false);
        Facts facts = ReflectionHelpers.callInstanceMethod(activity, "getEntries",
                ClassParameter.from(String[].class, address), ClassParameter.from(JSONObject.class, source));
        assertFalse(facts.asMap().containsKey("value"));
        return facts;
    }

    private void assertFact(Facts facts, String key, String expected) {
        String name = "step1_" + key;
        assertTrue(name, facts.asMap().containsKey(name));
        Object actual = facts.get(name);
        assertEquals(name, expected, String.valueOf(actual));
    }

    private boolean relevant(JsonFormActivity activity, Facts facts) {
        return activity.getRulesEngineFactory().getRelevance(facts, RULES);
    }

    private JSONObject field(JSONObject form, String key) throws Exception {
        JSONObject field = FormUtils.getFieldFromForm(form, key);
        assertTrue(key, field != null && field.length() > 0);
        return field;
    }

    private void set(JSONObject form, String key, String value) throws Exception {
        field(form, key).put("value", value);
    }

    private JSONObject form(String language, String name) throws Exception {
        try (InputStream input = RuntimeEnvironment.getApplication().getAssets()
                        .open(language + "/" + name + ".json");
                Scanner scanner = new Scanner(input, "UTF-8").useDelimiter("\\A")) {
            return new JSONObject(scanner.next());
        }
    }
}
