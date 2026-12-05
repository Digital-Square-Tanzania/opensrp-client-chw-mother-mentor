package org.smartregister.chw.mothermentor.util;

import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.*;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.smartregister.chw.mothermentor.R;
import org.smartregister.chw.mothermentor.repository.MotherMentorMotherResultEvent.PendingTest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Native controls and the single observation stored for a child's ART answer. */
public final class MotherMentorChildArt {
    private static final String VISIT_QUESTION_PREFIX = CHILD_ART_STARTED + "_after_";

    private MotherMentorChildArt() {}

    public static String answer(String value) {
        return "yes".equals(value) || "no".equals(value) ? value : "";
    }

    public static String replay(String previous, String recorded) {
        return "yes".equals(previous) || answer(recorded).isEmpty() ? previous : recorded;
    }

    public static boolean requiresInitialAnswer(String prior, String result) {
        return !"yes".equals(prior) && "positive".equals(result);
    }

    public static int answerLabel(String answer) {
        return "yes".equals(answer) ? R.string.mothermentor_awaited_yes : R.string.mothermentor_awaited_no;
    }

    public static List<Question> motherQuestions(String prior, List<PendingTest> samples) {
        List<Question> questions = new ArrayList<>();
        if ("yes".equals(prior)) return questions;
        if ("no".equals(prior)) {
            questions.add(new Question(MAMA_CHILD_STATUS, MAMA_CHILD_STATUS, "alive"));
            return questions;
        }
        questions.add(new Question(MAMA_BIRTH_TEST_RESULT, MAMA_CHILD_STATUS, "alive",
                MAMA_BIRTH_TEST_REQUIRED, "true", MAMA_BIRTH_TEST_DONE, "yes", MAMA_BIRTH_TEST_RESULT, "positive"));
        questions.add(new Question(MAMA_HEI_TEST_RESULT, MAMA_CHILD_STATUS, "alive",
                MAMA_HEI_TEST_DONE, "yes", MAMA_HEI_DUE_TESTS, "![]", MAMA_HEI_TEST_RESULT, "positive"));
        for (PendingTest sample : samples) {
            if (sample.isAwaitingConfirmation()) continue;
            String result = MotherMentorAwaitedResults.key(sample.getStage(), MotherMentorAwaitedResults.RESULT);
            String received = MotherMentorAwaitedResults.key(sample.getStage(), MotherMentorAwaitedResults.RECEIVED);
            questions.add(new Question(result, MAMA_CHILD_STATUS, "alive", received, "yes", result, "positive"));
        }
        return questions;
    }

    public static List<Question> eidQuestions(String prior) {
        List<Question> questions = new ArrayList<>();
        if ("yes".equals(prior)) return questions;
        if ("no".equals(prior)) {
            questions.add(new Question(MAMA_BREASTFEEDING_STATUS, CHILD_EID_FOLLOW_UP_SCHEMA, "3"));
            return questions;
        }
        questions.add(new Question(MAMA_HEI_TEST_RESULT, MTOTO_RETURN_FLOW, "1",
                MTOTO_RUFAA_STATE_BEFORE, "referred", CHILD_EID_ARRIVED_AT_FACILITY, "yes",
                MAMA_HEI_TEST_DONE, "yes", CHILD_EID_TEST_TYPE, "!", MAMA_HEI_DUE_TESTS, "![]",
                MAMA_HEI_TEST_RESULT, "positive"));
        questions.add(new Question(MTOTO_RECEIVED_RESULT, MTOTO_RETURN_FLOW, "1",
                MTOTO_RUFAA_STATE_BEFORE, "awaiting_result", MTOTO_RESULT_RECEIVED, "yes",
                MTOTO_RECEIVED_RESULT, "positive"));
        questions.add(new Question(CHILD_EID_FINAL_HIV_RESULT, MTOTO_RETURN_FLOW, "!1",
                CHILD_EID_TEST_TYPE, "eighteen_months", CHILD_EID_ARRIVED_AT_FACILITY, "yes",
                CHILD_EID_FINAL_HIV_TEST_DONE, "yes", CHILD_EID_FINAL_HIV_RESULT, "positive"));
        return questions;
    }

    /** The legacy wording flag is kept for callers compiled against this helper. */
    public static void prepareVisit(JSONObject form, Context context, List<Question> questions,
            boolean legacyCaregiverWording, String saved) throws JSONException {
        if (context == null) return;
        JSONObject step = form.getJSONObject("step1");
        JSONArray fields = step.getJSONArray("fields");
        JSONArray ordered = new JSONArray();
        Map<String, String> values = MotherMentorMotherChildUtils.values(form);
        Question active = activeQuestion(questions, values);
        for (int i = 0; i < fields.length(); i++) {
            JSONObject field = fields.getJSONObject(i);
            if (isGeneratedVisitField(field.optString("key"))) continue;
            ordered.put(field);
            List<String> earlier = new ArrayList<>();
            for (Question question : questions) {
                String condition = question.condition();
                if (question.anchor.equals(field.optString("key"))) {
                    for (String previous : earlier) condition += " && !(" + previous + ")";
                    String selected = "";
                    if (question == active) {
                        selected = values.containsKey(question.key())
                                ? visitAnswer(fields, question.key()) : answer(saved);
                    }
                    addQuestion(ordered, context, question.key(), condition, selected, false);
                    break;
                }
                earlier.add(condition);
            }
        }
        step.put("fields", ordered.put(field(CHILD_ART_STARTED, "hidden", true)));
    }

    /** Both profile actions use the same advice while retaining the existing method signature. */
    public static void prepareResult(JSONObject form, Context context, boolean legacyCaregiverWording,
            String prior, String state, String saved) throws JSONException {
        if ("yes".equals(prior) || !MotherMentorChildEidReturnVisit.AWAITING_RESULT.equals(state)) return;
        JSONObject step = form.getJSONObject("step1");
        JSONArray fields = step.getJSONArray("fields");
        JSONArray ordered = new JSONArray();
        for (int i = 0; i < fields.length(); i++) {
            JSONObject field = fields.getJSONObject(i);
            ordered.put(field);
            if (MTOTO_RECEIVED_RESULT.equals(field.optString("key"))) {
                addQuestion(ordered, context, CHILD_ART_STARTED,
                        "step1_" + MTOTO_RUFAA_STATE_BEFORE + " == 'awaiting_result' && step1_"
                                + MTOTO_RECEIVED_RESULT + " == 'positive'", answer(saved), true);
            }
        }
        step.put("fields", ordered);
    }

    /** Clears answers from abandoned result branches and writes the child-scoped observation. */
    public static boolean captureVisit(JSONObject form, List<Question> questions) {
        if (MotherMentorMotherChildUtils.field(form, CHILD_ART_STARTED) == null) return true;
        Question active = activeQuestion(questions, MotherMentorMotherChildUtils.values(form));
        JSONArray fields = form.optJSONObject("step1").optJSONArray("fields");
        String recorded = active == null ? "" : visitAnswer(fields, active.key());

        // A draft created before this fix can already contain duplicate generated widgets.
        Set<String> seen = new HashSet<>();
        int index = 0;
        while (index < fields.length()) {
            JSONObject field = fields.optJSONObject(index);
            String key = field == null ? "" : field.optString("key");
            if (isGeneratedVisitField(key) && !seen.add(key)) fields.remove(index);
            else index++;
        }
        for (Question question : questions) {
            MotherMentorMotherChildUtils.put(form, question.key(), question == active ? recorded : "");
        }
        MotherMentorMotherChildUtils.put(form, CHILD_ART_STARTED, recorded);
        return active == null || !recorded.isEmpty();
    }

    private static boolean isGeneratedVisitField(String key) {
        return CHILD_ART_STARTED.equals(key) || key.startsWith(VISIT_QUESTION_PREFIX);
    }

    private static String visitAnswer(JSONArray fields, String key) {
        for (int i = fields.length() - 1; i >= 0; i--) {
            JSONObject field = fields.optJSONObject(i);
            if (field == null || !key.equals(field.optString("key"))) continue;
            String selected = answer(field.optString("value"));
            if (!selected.isEmpty()) return selected;
        }
        return "";
    }

    private static Question activeQuestion(List<Question> questions, Map<String, String> values) {
        for (Question question : questions) {
            if (question.matches(values)) return question;
        }
        return null;
    }

    private static void addQuestion(JSONArray fields, Context context, String key, String condition,
            String saved, boolean stored) throws JSONException {
        String label = context.getString(R.string.mothermentor_child_art_started);
        JSONArray options = new JSONArray();
        for (String value : new String[] {"yes", "no"}) {
            options.put(new JSONObject().put("key", value).put("text", context.getString(answerLabel(value)))
                    .put("openmrs_entity", "concept").put("openmrs_entity_id", value)
                    .put("openmrs_entity_parent", ""));
        }
        fields.put(field(key, "native_radio", stored).put("label", label).put("value", saved)
                .put("options", options).put("v_required", new JSONObject().put("value", true).put("err", label))
                .put("relevance", relevance(key, condition)));
        String note = key + "_advice";
        fields.put(field(note, "toaster_notes", false).put("toaster_type", "info")
                .put("text", context.getString(R.string.mothermentor_child_art_caregiver))
                .put("relevance", relevance(note, condition + " && step1_" + key + " == 'no'")));
    }

    private static JSONObject field(String key, String type, boolean stored) throws JSONException {
        return new JSONObject().put("key", key).put("type", type).put("value", "")
                .put("openmrs_entity", stored ? "concept" : "ui_only")
                .put("openmrs_entity_id", key).put("openmrs_entity_parent", "");
    }

    static JSONObject relevance(String key, String condition) throws JSONException {
        JSONArray rules = new JSONArray().put(new JSONObject().put("key", key))
                .put(new JSONObject().put("name", "step1_" + key).put("priority", 1)
                        .put("condition", condition).put("actions", "isRelevant = true"));
        return new JSONObject().put("rules-engine", new JSONObject().put("ex-rules",
                new JSONObject().put("rules-dynamic", rules)));
    }

    /** One placement, with the same prerequisites for native relevance and save. */
    public static final class Question {
        private final String anchor;
        private final String[] checks;

        private Question(String anchor, String... checks) {
            this.anchor = anchor;
            this.checks = checks;
        }

        private String key() {
            return VISIT_QUESTION_PREFIX + anchor;
        }

        private boolean matches(Map<String, String> values) {
            for (int i = 0; i < checks.length; i += 2) {
                String expected = checks[i + 1];
                boolean excluded = expected.startsWith("!");
                String value = excluded ? expected.substring(1) : expected;
                if (value.equals(values.getOrDefault(checks[i], "")) == excluded) return false;
            }
            return true;
        }

        private String condition() {
            List<String> terms = new ArrayList<>();
            for (int i = 0; i < checks.length; i += 2) {
                String expected = checks[i + 1];
                boolean excluded = expected.startsWith("!");
                terms.add("step1_" + checks[i] + (excluded ? " != '" + expected.substring(1) : " == '" + expected) + "'");
            }
            return String.join(" && ", terms);
        }
    }
}
