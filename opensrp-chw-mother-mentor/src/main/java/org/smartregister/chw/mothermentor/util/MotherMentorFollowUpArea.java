package org.smartregister.chw.mothermentor.util;

import android.content.Context;

import org.apache.commons.lang3.StringUtils;
import org.smartregister.chw.mothermentor.R;

public final class MotherMentorFollowUpArea {
    private MotherMentorFollowUpArea() {}

    public static boolean isValid(String area) {
        return StringUtils.isNotBlank(area) && area.length() <= 100;
    }

    public static String appendTo(Context context, String summary, String area) {
        if (StringUtils.isBlank(area)) return summary;
        return summary + "\n" + context.getString(R.string.mothermentor_follow_up_moved_area_value, area);
    }
}
