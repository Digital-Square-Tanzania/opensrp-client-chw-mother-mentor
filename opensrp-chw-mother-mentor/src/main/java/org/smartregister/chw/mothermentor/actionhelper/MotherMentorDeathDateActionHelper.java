package org.smartregister.chw.mothermentor.actionhelper;

import org.joda.time.LocalDate;
import org.json.JSONException;
import org.json.JSONObject;
import org.smartregister.chw.mothermentor.domain.MemberObject;
import org.smartregister.chw.mothermentor.util.DBConstants;
import org.smartregister.chw.mothermentor.util.MotherMentorDeceasedVisitUtils;
import org.smartregister.chw.mothermentor.util.MotherMentorFollowUpType;

import timber.log.Timber;

abstract class MotherMentorDeathDateActionHelper extends BaseMotherMentorActionHelper {
    private final MemberObject member;
    private final LocalDate visitDay;
    private final MotherMentorFollowUpType type;

    MotherMentorDeathDateActionHelper(MemberObject member, LocalDate visitDay,
            MotherMentorFollowUpType type) {
        this.member = member;
        this.visitDay = visitDay == null ? LocalDate.now() : visitDay;
        this.type = type;
    }

    protected final LocalDate deathDateMinimum() {
        return member == null ? null : MotherMentorDeceasedVisitUtils.earliestDeathDate(
                member.getBaseEntityId(), member.getDob(), type, visitDay);
    }

    protected final boolean completeDeathDate(String outcome) {
        return !"deceased".equals(outcome) || MotherMentorDeceasedVisitUtils.validDeathDate(
                getValue(DBConstants.KEY.MOTHERMENTOR_DEATH_DATE), deathDateMinimum(), visitDay);
    }

    @Override
    public String getPreProcessed() {
        if (sourceForm == null) return null;
        try {
            JSONObject form = new JSONObject(sourceForm);
            prepareDeathDate(form);
            return form.toString();
        } catch (JSONException e) {
            Timber.e(e, "Unable to set death date bounds");
            return sourceForm;
        }
    }

    protected final void prepareDeathDate(JSONObject form) throws JSONException {
        MotherMentorDeceasedVisitUtils.setDateBounds(context, form, DBConstants.KEY.MOTHERMENTOR_DEATH_DATE,
                deathDateMinimum(), visitDay);
    }
}
