package org.smartregister.chw.mothermentor.util;

import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.MAMA_BREASTFEEDING_STATUS;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.MAMA_CHILD_FEEDING_TYPE;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.MAMA_CHILD_PATH;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.MAMA_CHILD_STATUS;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.MAMA_CHILD_UNDER_SIX_MONTHS;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.OTHER_FOOD_CHILD_FEEDS;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.OTHER_FOOD_CHILD_FEEDS_SPECIFY;
import static org.smartregister.chw.mothermentor.util.MotherMentorMotherChildUtils.field;
import static org.smartregister.chw.mothermentor.util.MotherMentorMotherChildUtils.put;
import static org.smartregister.chw.mothermentor.util.MotherMentorMotherChildUtils.values;

import org.apache.commons.lang3.StringUtils;
import org.joda.time.LocalDate;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import timber.log.Timber;

/** Visit-specific feeding answers for one Mama Kadi child section. */
public final class MotherMentorChildFeeding {
    private static final String BREAST_MILK_ONLY = "breast_milk_only";
    private static final String OTHER_FEEDS = "other_feeds";
    private static final String OTHER = "chk_something_else";
    private static final int MAX_SPECIFY_LENGTH = 100;

    private MotherMentorChildFeeding() {}

    public static void prepare(JSONObject form, LocalDate visitDate) {
        LocalDate dob = MotherMentorMotherChildUtils.birth(values(form));
        boolean underSix = dob != null && !visitDate.isBefore(dob)
                && visitDate.isBefore(dob.plusMonths(6));
        put(form, MAMA_CHILD_UNDER_SIX_MONTHS, Boolean.toString(underSix));
        normalize(form);
    }

    static boolean isAnswerField(String key) {
        return MAMA_CHILD_FEEDING_TYPE.equals(key) || OTHER_FOOD_CHILD_FEEDS.equals(key)
                || OTHER_FOOD_CHILD_FEEDS_SPECIFY.equals(key);
    }

    public static void normalize(JSONObject form) {
        Map<String, String> answers = values(form);
        boolean applies = asksFeeding(answers);
        if (!applies) put(form, MAMA_CHILD_FEEDING_TYPE, "");
        JSONObject checklist = field(form, OTHER_FOOD_CHILD_FEEDS);
        if (checklist == null) return;
        List<String> feeds = applies && OTHER_FEEDS.equals(answers.get(MAMA_CHILD_FEEDING_TYPE))
                ? selectedFeeds(checklist) : Collections.emptyList();
        put(form, OTHER_FOOD_CHILD_FEEDS, feeds.isEmpty() ? "" : new JSONArray(feeds).toString());
        // Native relevance reads option flags, including before the restored widgets are attached.
        try {
            JSONArray options = checklist.getJSONArray("options");
            for (int i = 0; i < options.length(); i++) {
                JSONObject option = options.getJSONObject(i);
                option.put("value", feeds.contains(option.getString("key")));
            }
        } catch (JSONException error) {
            Timber.w(error, "Unable to restore the Mama Kadi feeding checklist");
        }
        if (!feeds.contains(OTHER)) put(form, OTHER_FOOD_CHILD_FEEDS_SPECIFY, "");
    }

    public static boolean isComplete(JSONObject form) {
        Map<String, String> answers = values(form);
        if (!asksFeeding(answers)) return true;
        String feeding = answers.get(MAMA_CHILD_FEEDING_TYPE);
        if (BREAST_MILK_ONLY.equals(feeding)) return true;
        if (!OTHER_FEEDS.equals(feeding)) return false;
        List<String> feeds = selectedFeeds(field(form, OTHER_FOOD_CHILD_FEEDS));
        String description = answers.get(OTHER_FOOD_CHILD_FEEDS_SPECIFY);
        return !feeds.isEmpty() && (!feeds.contains(OTHER)
                || StringUtils.isNotBlank(description) && description.length() <= MAX_SPECIFY_LENGTH);
    }

    private static boolean asksFeeding(Map<String, String> answers) {
        return "true".equals(answers.get(MAMA_CHILD_PATH))
                && "alive".equals(answers.get(MAMA_CHILD_STATUS))
                && "true".equals(answers.get(MAMA_CHILD_UNDER_SIX_MONTHS))
                && "breastfeeding".equals(answers.get(MAMA_BREASTFEEDING_STATUS));
    }

    private static List<String> selectedFeeds(JSONObject checklist) {
        if (checklist == null) return Collections.emptyList();
        List<String> selected = new ArrayList<>();
        try {
            JSONArray raw = new JSONArray(StringUtils.defaultIfBlank(checklist.optString("value"), "[]"));
            for (int i = 0; i < raw.length(); i++) {
                String code = raw.optString(i);
                // Native Forms may wrap a code together with translated text.
                selected.add(code.startsWith("{") ? new JSONObject(code).optString("value") : code);
            }
        } catch (JSONException invalidValue) {
            return Collections.emptyList();
        }
        List<String> feeds = new ArrayList<>();
        JSONArray options = checklist.optJSONArray("options");
        for (int i = 0; i < options.length(); i++) {
            String code = options.optJSONObject(i).optString("key");
            if (selected.contains(code)) feeds.add(code);
        }
        return feeds;
    }
}
