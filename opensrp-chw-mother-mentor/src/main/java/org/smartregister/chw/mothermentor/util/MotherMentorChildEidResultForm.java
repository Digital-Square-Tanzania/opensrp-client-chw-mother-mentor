package org.smartregister.chw.mothermentor.util;

import android.content.Context;

import org.joda.time.LocalDate;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public final class MotherMentorChildEidResultForm {
    public static final String FORM_NAME = "mothermentor_child_eid_record_result";
    private static final String CONFIRMATION_SAMPLE_DOCUMENTED = "child_eid_confirmation_sample_documented";

    private MotherMentorChildEidResultForm() {}

    public static void prepare(JSONObject form, Context context, String stageCode, LocalDate sampleDate,
            String state) throws JSONException {
        prepare(form, context, stageCode, sampleDate, state, null);
    }

    /** The confirmation date comes from the recorded confirmation sample, when one is available. */
    public static void prepare(JSONObject form, Context context, String stageCode, LocalDate sampleDate,
            String state, LocalDate confirmationSampleDate) throws JSONException {
        boolean awaitingConfirmation = MotherMentorChildEidReturnVisit.AWAITING_CONFIRM.equals(state);
        boolean documentedConfirmation = awaitingConfirmation && confirmationSampleDate != null;
        LocalDate displayedDate = documentedConfirmation ? confirmationSampleDate : sampleDate;
        MotherMentorMotherChildUtils.put(form, DBConstants.KEY.MTOTO_PENDING_TEST, stageCode);
        MotherMentorMotherChildUtils.put(form, DBConstants.KEY.MTOTO_PENDING_TEST_DATE, sampleDate.toString());
        MotherMentorMotherChildUtils.put(form, DBConstants.KEY.MTOTO_RUFAA_STATE_BEFORE, state);
        MotherMentorMotherChildUtils.put(form, CONFIRMATION_SAMPLE_DOCUMENTED, documentedConfirmation ? "yes" : "no");
        MotherMentorMotherChildUtils.put(form, "child_eid_result_sample_label",
                MotherMentorChildEidLabels.test(context, stageCode));
        MotherMentorMotherChildUtils.put(form, "child_eid_result_sample_date_label",
                MotherMentorMotherPregnancyUtils.displayDate(displayedDate));
        MotherMentorChildResultPrompt.addPendingNotes(form, context, DBConstants.KEY.MTOTO_CONFIRMATORY_RESULT);
        MotherMentorChildResultPrompt.addConfirmationNotes(form, context, DBConstants.KEY.MTOTO_CONFIRMATORY_RESULT);
        if (documentedConfirmation || MotherMentorHeiSchedule.Stage.fromCode(stageCode)
                == MotherMentorHeiSchedule.Stage.EIGHTEEN_MONTHS) {
            JSONArray options = MotherMentorMotherChildUtils.field(form, DBConstants.KEY.MTOTO_CONFIRMATORY_RESULT)
                    .getJSONArray("options");
            for (int i = 0; i < options.length(); i++) {
                if ("pending".equals(options.getJSONObject(i).getString("key"))) {
                    options.remove(i);
                    break;
                }
            }
        }
    }
}
