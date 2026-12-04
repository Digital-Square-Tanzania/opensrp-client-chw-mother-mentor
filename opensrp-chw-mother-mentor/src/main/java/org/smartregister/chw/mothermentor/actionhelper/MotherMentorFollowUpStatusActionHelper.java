package org.smartregister.chw.mothermentor.actionhelper;

import org.apache.commons.lang3.StringUtils;
import org.joda.time.LocalDate;
import org.smartregister.chw.mothermentor.domain.MemberObject;
import org.smartregister.chw.mothermentor.util.MotherMentorFollowUpType;
import org.smartregister.chw.mothermentor.model.BaseMotherMentorVisitAction;
import org.smartregister.chw.mothermentor.util.DBConstants;

public class MotherMentorFollowUpStatusActionHelper extends MotherMentorDeathDateActionHelper {
    private final Runnable onStatusChanged;

    public MotherMentorFollowUpStatusActionHelper(Runnable onStatusChanged) {
        this(onStatusChanged, null, null);
    }

    public MotherMentorFollowUpStatusActionHelper(Runnable onStatusChanged, MemberObject member, LocalDate visitDay) {
        super(member, visitDay, MotherMentorFollowUpType.MOTHER_IIT);
        this.onStatusChanged = onStatusChanged;
    }

    @Override
    public void onPayloadReceived(String jsonPayload) {
        super.onPayloadReceived(jsonPayload);
        if (onStatusChanged != null) onStatusChanged.run();
    }

    @Override
    public String postProcess(String source) {
        return "deceased".equals(getValue(DBConstants.KEY.FOLLOW_UP_STATUS))
                ? source : clearField(source, DBConstants.KEY.MOTHERMENTOR_DEATH_DATE);
    }

    @Override
    public String evaluateSubTitle() {
        return translate("mothermentor_status_", getValue(DBConstants.KEY.FOLLOW_UP_STATUS));
    }

    @Override
    public BaseMotherMentorVisitAction.Status evaluateStatusOnPayload() {
        String status = getValue(DBConstants.KEY.FOLLOW_UP_STATUS);
        return completed(StringUtils.isNotBlank(status) && completeDeathDate(status));
    }
}
