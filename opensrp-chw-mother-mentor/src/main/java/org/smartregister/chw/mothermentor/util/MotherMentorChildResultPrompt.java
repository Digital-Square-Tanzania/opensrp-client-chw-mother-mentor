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
    private static final String SUFFIX = "_pending_note";

    private MotherMentorChildResultPrompt() {}

    public static void addPendingNotes(JSONObject form, Context context, String... resultKeys)
            throws JSONException {
        if (context == null) return;
        List<String> results = Arrays.asList(resultKeys);
        List<String> notes = new ArrayList<>();
        for (String key : resultKeys) notes.add(noteKey(key));
        JSONObject step = form.getJSONObject("step1");
        JSONArray fields = step.getJSONArray("fields");
        JSONArray ordered = new JSONArray();
        for (int i = 0; i < fields.length(); i++) {
            JSONObject field = fields.getJSONObject(i);
            String key = field.getString("key");
            // Replace the earlier Mama Kadi labels while keeping their form IDs.
            if (notes.contains(key)) {
                continue;
            }
            ordered.put(field);
            if (results.contains(key)) {
                ordered.put(pendingNote(context, key, field.getJSONObject("relevance")));
            }
        }
        step.put("fields", ordered);
    }

    static JSONObject pendingNote(Context context, String result, String condition) throws JSONException {
        return pendingNote(context, result, MotherMentorChildArt.relevance(noteKey(result), condition));
    }

    private static JSONObject pendingNote(Context context, String result, JSONObject relevance) throws JSONException {
        String key = noteKey(result);
        return new JSONObject().put("key", key).put("type", "toaster_notes").put("toaster_type", "info")
                .put("text", context.getString(R.string.mothermentor_child_result_pending_follow_up))
                .put("openmrs_entity", "ui_only").put("openmrs_entity_id", key).put("openmrs_entity_parent", "")
                .put("value", "").put("relevance", relevance);
    }

    private static String noteKey(String result) {
        if (MAMA_BIRTH_TEST_RESULT.equals(result)) return "mama_birth_test_pending_note";
        if (MAMA_HEI_TEST_RESULT.equals(result)) return "mama_hei_test_pending_note";
        return result + SUFFIX;
    }
}
