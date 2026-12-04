package org.smartregister.chw.mothermentor.actionhelper;

import android.content.Context;

import com.vijay.jsonwizard.constants.JsonFormConstants;
import com.vijay.jsonwizard.utils.FormUtils;

import org.apache.commons.lang3.StringUtils;
import org.joda.time.LocalDate;
import org.json.JSONObject;
import org.smartregister.chw.mothermentor.dao.MotherMentorDao;
import org.smartregister.chw.mothermentor.domain.MemberObject;
import org.smartregister.chw.mothermentor.domain.VisitDetail;
import org.smartregister.chw.mothermentor.model.BaseMotherMentorVisitAction;
import org.smartregister.chw.mothermentor.util.DBConstants;
import org.smartregister.chw.mothermentor.util.JsonFormUtils;
import org.smartregister.chw.mothermentor.util.MotherMentorChildEidDirectEnrollment;
import org.smartregister.chw.mothermentor.util.MotherMentorChildEidStatusUtils;
import org.smartregister.chw.mothermentor.util.MotherMentorFollowUpArea;
import org.smartregister.chw.mothermentor.util.MotherMentorDeceasedVisitUtils;
import org.smartregister.chw.mothermentor.util.MotherMentorFollowUpType;
import org.smartregister.chw.mothermentor.util.MotherMentorHeiSchedule;
import org.smartregister.chw.mothermentor.util.MotherMentorMotherChildUtils;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import timber.log.Timber;

/** One saved tracing action decides whether the current Child EID visit can offer HEI services. */
public class MotherMentorChildEidFollowUpStatusActionHelper extends BaseMotherMentorActionHelper {
    private final MemberObject member;
    private final LocalDate serviceDate;
    private final Runnable onStatusChanged;
    private final boolean offerHeiNumber;
    private String savedHeiNumber;

    public MotherMentorChildEidFollowUpStatusActionHelper(Runnable onStatusChanged) {
        this(null, null, onStatusChanged);
    }

    public MotherMentorChildEidFollowUpStatusActionHelper(MemberObject member,
            LocalDate serviceDate, Runnable onStatusChanged) {
        this(member, serviceDate, onStatusChanged, false);
    }

    public MotherMentorChildEidFollowUpStatusActionHelper(MemberObject member,
            LocalDate serviceDate, Runnable onStatusChanged, boolean offerHeiNumber) {
        this.member = member;
        this.serviceDate = serviceDate;
        this.onStatusChanged = onStatusChanged;
        this.offerHeiNumber = offerHeiNumber;
    }

    @Override
    public void onJsonFormLoaded(String jsonPayload, Context context, Map<String, List<VisitDetail>> details) {
        super.onJsonFormLoaded(jsonPayload, context, details);
        List<VisitDetail> numbers = details == null ? null : details.get(DBConstants.KEY.HEI_NUMBER);
        savedHeiNumber = numbers == null || numbers.isEmpty() ? ""
                : MotherMentorChildEidDirectEnrollment.normalizeHeiNumber(numbers.get(0).getDetails());
    }

    @Override
    public void onPayloadReceived(BaseMotherMentorVisitAction action) {
        if (onStatusChanged != null) onStatusChanged.run();
    }

    protected LocalDate assessmentDate() {
        return serviceDate == null ? LocalDate.now() : serviceDate;
    }

    protected Map<String, String> loadEnrollmentValues() {
        return member == null || StringUtils.isBlank(member.getBaseEntityId())
                ? Collections.emptyMap()
                : MotherMentorDao.getChildEidTestEnrollmentValues(member.getBaseEntityId());
    }

    protected LocalDate childDob() {
        LocalDate dob = member == null ? null
                : MotherMentorHeiSchedule.parseBirthDate(member.getDob());
        if (dob != null) return dob;
        try {
            return MotherMentorHeiSchedule.parseBirthDate(
                    loadEnrollmentValues().get(DBConstants.KEY.DOB));
        } catch (Exception e) {
            Timber.e(e, "Unable to load the Child EID birth date");
            return null;
        }
    }

    @Override
    public String getPreProcessed() {
        if (StringUtils.isBlank(sourceForm)) return null;
        try {
            JSONObject form = new JSONObject(sourceForm);
            LocalDate dob = childDob();
            boolean current = MotherMentorChildEidStatusUtils.isSchema3(
                    MotherMentorChildEidStatusUtils.values(form));
            MotherMentorDeceasedVisitUtils.setDateBounds(context, form, current
                            ? DBConstants.KEY.MAMA_TAREHE_MTOTO_ALIFARIKI : DBConstants.KEY.MOTHERMENTOR_DEATH_DATE,
                    earliestDeathDate(dob), assessmentDate());
            if (!current) return form.toString();
            JSONObject context = FormUtils.getFieldFromForm(form, DBConstants.KEY.CHILD_DOB);
            if (context != null) context.put(JsonFormConstants.VALUE, dob == null ? "" : dob.toString());
            if (offerHeiNumber && MotherMentorMotherChildUtils.field(form, DBConstants.KEY.HEI_NUMBER) == null) {
                MotherMentorChildEidDirectEnrollment.addOptionalVisitNumber(this.context, form);
                MotherMentorMotherChildUtils.put(form, DBConstants.KEY.HEI_NUMBER, savedHeiNumber);
            }
            return form.toString();
        } catch (Exception e) {
            Timber.e(e, "Unable to prepare the Child EID status form");
            return sourceForm;
        }
    }

    private LocalDate earliestDeathDate(LocalDate dob) {
        return MotherMentorDeceasedVisitUtils.earliestDeathDate(
                member == null ? null : member.getBaseEntityId(), dob == null ? null : dob.toString(),
                MotherMentorFollowUpType.CHILD_EID, assessmentDate());
    }

    @Override
    public String evaluateSubTitle() {
        String status = getValue(DBConstants.KEY.FOLLOW_UP_STATUS);
        String label = translate("mothermentor_status_", status);
        if (!MotherMentorChildEidStatusUtils.isSchema3(
                MotherMentorChildEidStatusUtils.values(payload))) return label;
        String detail = "found".equals(status)
                ? translate("mothermentor_child_eid_child_status_",
                        getValue(DBConstants.KEY.MAMA_CHILD_STATUS))
                : translate("mothermentor_child_eid_missing_",
                        getValue(DBConstants.KEY.MTOTO_NOT_FOUND_REASON));
        return StringUtils.isBlank(detail) ? label : label + " · " + detail;
    }

    @Override
    public BaseMotherMentorVisitAction.Status evaluateStatusOnPayload() {
        Map<String, String> values = MotherMentorChildEidStatusUtils.values(payload);
        if (!MotherMentorChildEidStatusUtils.isSchema3(values)) {
            String status = getValue(DBConstants.KEY.FOLLOW_UP_STATUS);
            return completed(StringUtils.isNotBlank(status) && (!"deceased".equals(status)
                    || MotherMentorDeceasedVisitUtils.validDeathDate(getValue(DBConstants.KEY.MOTHERMENTOR_DEATH_DATE),
                            earliestDeathDate(childDob()), assessmentDate())));
        }
        if ("not_found".equals(values.get(DBConstants.KEY.FOLLOW_UP_STATUS))
                && "moved_area".equals(values.get(DBConstants.KEY.MTOTO_NOT_FOUND_REASON))
                && !MotherMentorFollowUpArea.isValid(values.get(DBConstants.KEY.FOLLOW_UP_MOVED_AREA))) {
            return completed(false);
        }
        return completed(MotherMentorChildEidStatusUtils.isStatusComplete(
                values, childDob(), assessmentDate()) && (!MotherMentorChildEidStatusUtils.isDeath(values)
                || MotherMentorDeceasedVisitUtils.validDeathDate(values.get(DBConstants.KEY.MAMA_TAREHE_MTOTO_ALIFARIKI),
                        earliestDeathDate(childDob()), assessmentDate())));
    }

    @Override
    public String postProcess(String source) {
        if (StringUtils.isBlank(source)) return source;
        try {
            if (!"deceased".equals(getValue(DBConstants.KEY.FOLLOW_UP_STATUS))) {
                source = clearField(source, DBConstants.KEY.MOTHERMENTOR_DEATH_DATE);
            }
            JSONObject form = MotherMentorChildEidStatusUtils.clearInactiveAnswers(new JSONObject(source));
            JSONObject hei = MotherMentorMotherChildUtils.field(form, DBConstants.KEY.HEI_NUMBER);
            if (hei != null) {
                boolean foundAlive = MotherMentorChildEidStatusUtils.isFoundAlive(
                        MotherMentorChildEidStatusUtils.values(form));
                hei.put(JsonFormConstants.VALUE, foundAlive ? MotherMentorChildEidDirectEnrollment.normalizeHeiNumber(
                        JsonFormUtils.getValue(form, DBConstants.KEY.HEI_NUMBER)) : "");
            }
            String cleaned = form.toString();
            super.onPayloadReceived(cleaned);
            return cleaned;
        } catch (Exception e) {
            Timber.e(e, "Unable to clear inactive Child EID tracing answers");
            return source;
        }
    }
}
