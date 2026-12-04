package org.smartregister.chw.mothermentor.actionhelper;

import org.apache.commons.lang3.StringUtils;
import org.joda.time.LocalDate;
import org.smartregister.chw.mothermentor.domain.MemberObject;
import org.smartregister.chw.mothermentor.util.MotherMentorFollowUpType;
import org.smartregister.chw.mothermentor.model.BaseMotherMentorVisitAction;
import org.smartregister.chw.mothermentor.repository.MotherMentorIitRepository;
import org.smartregister.chw.mothermentor.util.DBConstants;
import org.smartregister.chw.mothermentor.util.MotherMentorFollowUpArea;

import java.util.HashMap;
import java.util.Map;

public class MotherMentorIitStatusActionHelper extends MotherMentorDeathDateActionHelper {
    private final Runnable onStatusChanged;

    public MotherMentorIitStatusActionHelper(Runnable onStatusChanged) {
        this(onStatusChanged, null, null);
    }

    public MotherMentorIitStatusActionHelper(Runnable onStatusChanged, MemberObject member, LocalDate visitDay) {
        super(member, visitDay, MotherMentorFollowUpType.MOTHER_IIT);
        this.onStatusChanged = onStatusChanged;
    }

    @Override
    public void onPayloadReceived(BaseMotherMentorVisitAction action) {
        onStatusChanged.run();
    }

    @Override
    public String evaluateSubTitle() {
        String status = getValue(DBConstants.KEY.FOLLOW_UP_STATUS);
        String label = translate("mothermentor_status_", status);
        String reason = "not_found".equals(status)
                ? translate("mothermentor_iit_reason_", getValue(DBConstants.KEY.IIT_NOT_FOUND_REASON))
                : null;
        return StringUtils.isBlank(reason) ? label : label + " · " + reason;
    }

    @Override
    public BaseMotherMentorVisitAction.Status evaluateStatusOnPayload() {
        if ("not_found".equals(getValue(DBConstants.KEY.FOLLOW_UP_STATUS))
                && "moved_area".equals(getValue(DBConstants.KEY.IIT_NOT_FOUND_REASON))) {
            return completed(MotherMentorFollowUpArea.isValid(getValue(DBConstants.KEY.FOLLOW_UP_MOVED_AREA)));
        }
        Map<String, String> values = new HashMap<>();
        for (String key : new String[] {DBConstants.KEY.FOLLOW_UP_STATUS,
                DBConstants.KEY.IIT_NOT_FOUND_REASON, DBConstants.KEY.IIT_NOT_FOUND_OTHER,
                DBConstants.KEY.IIT_KITUO_KIPYA}) {
            values.put(key, getValue(key));
        }
        return completed(MotherMentorIitRepository.isStatusComplete(values)
                && (!"not_found".equals(values.get(DBConstants.KEY.FOLLOW_UP_STATUS))
                        || completeDeathDate(values.get(DBConstants.KEY.IIT_NOT_FOUND_REASON))));
    }

    @Override
    public String postProcess(String source) {
        String reason = "not_found".equals(getValue(DBConstants.KEY.FOLLOW_UP_STATUS))
                ? getValue(DBConstants.KEY.IIT_NOT_FOUND_REASON) : null;
        if (!"deceased".equals(reason)) source = clearField(source, DBConstants.KEY.MOTHERMENTOR_DEATH_DATE);
        if (reason == null) source = clearField(source, DBConstants.KEY.IIT_NOT_FOUND_REASON);
        if (!"moved_area".equals(reason)) source = clearField(source, DBConstants.KEY.FOLLOW_UP_MOVED_AREA);
        if (!"moved_facility".equals(reason)) source = clearField(source, DBConstants.KEY.IIT_KITUO_KIPYA);
        if (!"other".equals(reason)) source = clearField(source, DBConstants.KEY.IIT_NOT_FOUND_OTHER);
        return source;
    }

}
