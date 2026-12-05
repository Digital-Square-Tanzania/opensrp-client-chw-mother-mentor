package org.smartregister.chw.mothermentor.util;

import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.MAMA_BIRTH_TEST_RESULT;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.MAMA_HEI_TEST_RESULT;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.smartregister.chw.mothermentor.R;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Inserts display-only follow-up notes beside the child HIV result fields. */
public final class MotherMentorChildResultPrompt {
    private static final String PENDING_SUFFIX = "_pending_note";
    private static final String CONFIRMED_POSITIVE_SUFFIX = "_confirmed_positive_note";

    private MotherMentorChildResultPrompt() {}

    public static void addPendingNotes(JSONObject form, Context context, String... resultKeys)
            throws JSONException {
        addNotes(form, context, false, resultKeys);
    }

    public static void addConfirmationNotes(JSONObject form, Context context, String... resultKeys)
            throws JSONException {
        addNotes(form, context, true, resultKeys);
    }

    private static void addNotes(JSONObject form, Context context, boolean confirmation, String... resultKeys)
            throws JSONException {
        if (context == null) return;
        List<String> results = Arrays.asList(resultKeys);
        List<String> notes = new ArrayList<>();
        for (String key : resultKeys) notes.add(noteKey(key, confirmation));
        JSONObject step = form.getJSONObject("step1");
        JSONArray fields = step.getJSONArray("fields");
        JSONArray ordered = new JSONArray();
        for (int i = 0; i < fields.length(); i++) {
            JSONObject field = fields.getJSONObject(i);
            String key = field.getString("key");
            // Keep one instance of each generated prompt if the form is prepared again.
            if (notes.contains(key)) {
                continue;
            }
            ordered.put(field);
            if (results.contains(key)) {
                ordered.put(note(context, noteKey(key, confirmation), confirmation, field.getJSONObject("relevance")));
            }
        }
        step.put("fields", ordered);
    }

    static JSONObject pendingNote(Context context, String result, String condition) throws JSONException {
        String key = noteKey(result, false);
        return note(context, key, false, MotherMentorChildArt.relevance(key, condition));
    }

    static JSONObject confirmationNote(Context context, String result, String condition) throws JSONException {
        String key = noteKey(result, true);
        return note(context, key, true, MotherMentorChildArt.relevance(key,
                condition + " && step1_" + result + " == 'positive'"));
    }

    private static JSONObject note(Context context, String key, boolean confirmation, JSONObject relevance)
            throws JSONException {
        return new JSONObject().put("key", key).put("type", "toaster_notes").put("toaster_type", "info")
                .put("text", context.getString(confirmation ? R.string.mothermentor_child_confirmed_positive_art_linkage
                        : R.string.mothermentor_child_result_pending_follow_up))
                .put("openmrs_entity", "ui_only").put("openmrs_entity_id", key).put("openmrs_entity_parent", "")
                .put("value", "").put("relevance", relevance);
    }

    private static String noteKey(String result, boolean confirmation) {
        if (confirmation) return result + CONFIRMED_POSITIVE_SUFFIX;
        if (MAMA_BIRTH_TEST_RESULT.equals(result)) return "mama_birth_test_pending_note";
        if (MAMA_HEI_TEST_RESULT.equals(result)) return "mama_hei_test_pending_note";
        return result + PENDING_SUFFIX;
    }
}
