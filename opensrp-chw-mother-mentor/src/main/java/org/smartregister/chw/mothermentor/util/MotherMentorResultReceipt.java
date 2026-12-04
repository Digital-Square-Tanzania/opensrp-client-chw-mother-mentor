package org.smartregister.chw.mothermentor.util;

import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.MAMA_BIRTH_TEST_RECEIVED_DATE;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.MAMA_HEI_TEST_RECEIVED_DATE;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.MTOTO_RESULT_RECEIVED_DATE;

import org.smartregister.clientandeventmodel.Event;
import org.smartregister.clientandeventmodel.Obs;

import java.util.regex.Pattern;

/** Identifies retired observations for storage compatibility on same-day edits and filtering in History. */
public final class MotherMentorResultReceipt {
    private static final Pattern FIELD_PREFIX = Pattern.compile("^(?:step\\d+:)?(?:mama_child_\\d+_)?");

    private MotherMentorResultReceipt() {}

    public static boolean isHistoricalField(String key) {
        if (key == null) return false;
        String field = FIELD_PREFIX.matcher(key).replaceFirst("");
        return MAMA_BIRTH_TEST_RECEIVED_DATE.equals(field)
                || MAMA_HEI_TEST_RECEIVED_DATE.equals(field)
                || MTOTO_RESULT_RECEIVED_DATE.equals(field)
                || field.startsWith("mama_awaited_") && field.endsWith("_" + MotherMentorAwaitedResults.RECEIPT);
    }

    public static void preserve(Event original, Event replacement) {
        if (original == null || original.getObs() == null) return;
        for (Obs observation : original.getObs()) {
            if (isHistoricalField(observation.getFormSubmissionField())
                    || isHistoricalField(observation.getFieldCode())) replacement.addObs(observation);
        }
    }
}
