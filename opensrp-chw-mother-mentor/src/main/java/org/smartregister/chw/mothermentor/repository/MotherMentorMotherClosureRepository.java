package org.smartregister.chw.mothermentor.repository;

import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.*;
import static org.smartregister.chw.mothermentor.util.MotherMentorChildEidHeiUtils.NEVER_BREASTFED;

import android.content.ContentValues;
import android.database.Cursor;

import net.zetetic.database.sqlcipher.SQLiteDatabase;

import org.apache.commons.lang3.StringUtils;
import org.joda.time.LocalDate;
import org.json.JSONException;
import org.json.JSONObject;
import org.smartregister.chw.mothermentor.dao.MotherMentorChildEidDao;
import org.smartregister.chw.mothermentor.dao.MotherMentorDao;
import org.smartregister.chw.mothermentor.dao.MotherMentorMotherVisitDao;
import org.smartregister.chw.mothermentor.domain.Visit;
import org.smartregister.chw.mothermentor.util.Constants;
import org.smartregister.chw.mothermentor.util.MotherMentorMotherChildUtils;
import org.smartregister.chw.mothermentor.util.MotherMentorMotherChildUtils.TerminalOutcome;
import org.smartregister.chw.mothermentor.util.MotherMentorDeliveryChildren;
import org.smartregister.chw.mothermentor.util.MotherMentorChildEidExit;
import org.smartregister.chw.mothermentor.util.MotherMentorMotherClosure;
import org.smartregister.chw.mothermentor.util.MotherMentorMotherClosure.VisitOutcome;
import org.smartregister.chw.mothermentor.util.MotherMentorMotherPregnancyUtils;
import org.smartregister.chw.mothermentor.util.MotherMentorMotherVisitUtils;
import org.smartregister.chw.mothermentor.util.MotherMentorFollowUpType;
import org.smartregister.chw.mothermentor.util.MotherMentorIitState;
import org.smartregister.chw.mothermentor.util.MotherMentorVisitCompletion;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashSet;
import java.util.Set;

/** Current-episode closure projection. Raw visit and enrollment history remains unchanged. */
public final class MotherMentorMotherClosureRepository {
    public static final List<String> COLUMNS = Collections.unmodifiableList(Arrays.asList(
            MAMA_STATUS, MAMA_TAREHE_YA_KUFUNGWA, MAMA_SABABU_YA_KUFUNGWA,
            MAMA_SABABU_NYINGINE_TEXT, MAMA_KITUO_KIPYA, MAMA_COUNTER_NYINGINE));
    private static final String TABLE = Constants.TABLES.MOTHERMENTOR_ENROLLMENT;
    private static final String EXTERNALLY_CLOSED = "closed";

    private MotherMentorMotherClosureRepository() {}

    /** Called only by the explicit database-65 migration and fresh database initialization. */
    public static void upgrade(SQLiteDatabase db) {
        MotherMentorMotherCascadeRepository.upgrade(db);
        List<String> columns = columns(db, TABLE);
        if (columns.isEmpty()) return;
        for (String column : COLUMNS) {
            if (!columns.contains(column)) db.execSQL("ALTER TABLE " + TABLE + " ADD COLUMN "
                    + column + (MAMA_COUNTER_NYINGINE.equals(column) ? " INTEGER" : " VARCHAR"));
        }
        List<String> mothers = new ArrayList<>();
        try (Cursor cursor = db.rawQuery("SELECT DISTINCT " + BASE_ENTITY_ID + " FROM " + TABLE,
                new String[0])) {
            while (cursor.moveToNext()) mothers.add(cursor.getString(0));
        }
        for (String motherId : mothers) rebuild(db, motherId);
    }

    public static MotherMentorMotherClosure getState(SQLiteDatabase db, String motherId,
            String excludedVisitId) {
        return replay(db, motherId, excludedVisitId, null, null, true).state;
    }

    static ClosureSource ownClosure(SQLiteDatabase db, String motherId) {
        return replay(db, motherId, null, null, null, false);
    }

    /** Unsaved answers are inserted in service-date order; this method never writes anything. */
    public static MotherMentorMotherClosure preview(SQLiteDatabase db, String motherId,
            String excludedVisitId, Map<String, String> answers, LocalDate serviceDate) {
        return replay(db, motherId, excludedVisitId, answers, serviceDate, true).state;
    }

    public static boolean hasOpenSibling(SQLiteDatabase db, String motherId, String childId) {
        if (StringUtils.isBlank(motherId)) return false;
        MotherMentorMotherVisitDao.Context context = MotherMentorMotherVisitDao.getContext(db, motherId);
        List<MotherMentorMotherChildRepository.State> assessed =
                MotherMentorMotherChildRepository.getStates(db, motherId, null, LocalDate.now());
        if (assessed.size() > 1) {
            return assessed.stream().anyMatch(child -> !childId.equals(child.getChildBaseEntityId())
                    && child.getTerminalServiceDate() == null);
        }
        MotherMentorMotherChildRepository.State primary = assessed.get(0);
        Set<String> children = MotherMentorChildEidDao.followedChildren(db, motherId, context, primary.getChildDob());
        if (children.size() < 2) return false;
        String subject = StringUtils.defaultIfBlank(childId, primary.getChildBaseEntityId());
        for (String sibling : children) {
            if (!subject.equals(sibling) && linkedChildEnding(db, motherId, context, sibling, null, null) == null) {
                return true;
            }
        }
        return false;
    }

    private static ClosureSource replay(SQLiteDatabase db, String motherId,
            String excludedVisitId, Map<String, String> answers, LocalDate date, boolean includeIit) {
        MotherMentorMotherClosure state = MotherMentorMotherClosure.active();
        MotherMentorMotherVisitDao.Context context = MotherMentorMotherVisitDao.getContext(db, motherId);
        if (context.getEnrollmentId().isEmpty()) return new ClosureSource(state, 0);
        boolean replayIit = MotherMentorIitRepository.hasProjection(db);
        if (includeIit && replayIit) {
            ClosureSource earlier = preservedIitClosure(db, motherId, state);
            if (earlier != null) return earlier;
        }
        List<Evidence> evidence = new ArrayList<>();
        for (Visit visit : MotherMentorMotherVisitDao.getFinalizedVisits(db, motherId, excludedVisitId)) {
            try {
                JSONObject event = new JSONObject(visit.getJson());
                Map<String, String> values = MotherMentorVisitCompletion.observationValues(
                        event.optJSONArray("obs"));
                evidence.add(new Evidence(visit.getVisitId(), values,
                        MotherMentorMotherVisitDao.getServiceDate(visit),
                        visit.getDate() == null ? 0 : visit.getDate().getTime(),
                        MotherMentorIitRepository.timestamp(event.opt(EVENT_DATE_TIMESTAMP)),
                        event.optInt("clientApplicationVersion")));
            } catch (JSONException ignored) {
                // Malformed source events cannot close a card or advance a counter.
            }
        }
        Evidence preview = null;
        if (answers != null && date != null && !date.isAfter(LocalDate.now())
                && (context.getEnrollmentTime() == 0
                        || !date.isBefore(new LocalDate(context.getEnrollmentTime())))) {
            preview = new Evidence("~preview", new HashMap<>(answers), date,
                    System.currentTimeMillis(), 0, 0);
            for (Visit previous : MotherMentorMotherVisitDao.getFinalizedVisits(db, motherId, null)) {
                if (StringUtils.isNotBlank(excludedVisitId)
                        && (excludedVisitId.equals(previous.getVisitId())
                                || excludedVisitId.equals(previous.getFormSubmissionId()))) {
                    preview = new Evidence(previous.getVisitId(), new HashMap<>(answers), date,
                            previous.getDate() == null ? 0 : previous.getDate().getTime(), 0, 0);
                    break;
                }
            }
            evidence.add(preview);
        }
        List<MotherMentorMotherChildRepository.State> children = preview == null
                ? MotherMentorMotherChildRepository.getStates(db, motherId, excludedVisitId, LocalDate.now())
                : MotherMentorMotherChildRepository.getStatesBeforeMotherVisit(db, motherId, excludedVisitId);
        boolean numberedSiblings = children.size() > 1 || preview != null && MotherMentorDeliveryChildren.count(answers) > 1;
        boolean multiple = numberedSiblings;
        if (numberedSiblings) {
            TerminalOutcome outcome = MotherMentorMotherChildRepository.closingOutcome(
                    children, preview == null ? java.util.Collections.emptyMap() : preview.values, date);
            if (outcome != TerminalOutcome.NONE) {
                LocalDate ended = date;
                long order = preview == null ? 0 : preview.order;
                if (preview == null) {
                    for (MotherMentorMotherChildRepository.State child : children) {
                        LocalDate ending = child.getTerminalServiceDate();
                        if (ended == null || ending.isAfter(ended)) {
                            ended = ending;
                            order = child.getTerminalResultTime();
                        } else if (ending.equals(ended)) {
                            order = Math.max(order, child.getTerminalResultTime());
                        }
                    }
                }
                evidence.add(new Evidence("~children", childOutcome(outcome), ended, order, "", ""));
            }
        } else {
            MotherMentorMotherChildRepository.State child = children.get(0);
            Set<String> followed = MotherMentorChildEidDao.followedChildren(db, motherId, context, child.getChildDob());
            multiple = followed.size() > 1;
            boolean linkedStandaloneResult = child.getTerminalResultTime() > 0 && !followed.isEmpty();
            Evidence childEnding = multiple || linkedStandaloneResult
                    ? allChildrenFinished(db, motherId, context, followed, child, evidence, excludedVisitId, preview)
                    : linkedChildEnding(db, motherId, context, child.getChildBaseEntityId(), child, excludedVisitId);
            if (childEnding != null) evidence.add(childEnding);
        }
        if (includeIit && replayIit) {
            MotherMentorIitState iit = MotherMentorIitRepository.ownClosure(db, motherId);
            LocalDate iitDate = MotherMentorMotherPregnancyUtils.parseDate(iit.getClosedDate());
            if (iit.requiresConfirmation() && MotherMentorIitRepository.duringEpisode(
                    context.getEnrollmentTime(), iitDate, iit.getClosureTime())) {
                VisitOutcome exit = MotherMentorIitState.DECEASED.equals(iit.getStatus())
                        ? VisitOutcome.DECEASED : MotherMentorIitState.MOVED_AREA.equals(iit.getStatus())
                                ? VisitOutcome.MOVED_AREA : VisitOutcome.MOVED_FACILITY;
                evidence.add(new Evidence("~linked-iit", exit, iitDate,
                        iit.getClosureTime(), iit.getNewFacility(), iit.getEnrollmentId()));
            }
        }
        evidence.sort(Comparator.comparing((Evidence item) -> item.date)
                .thenComparingLong(item -> replayIit && item.sourceTime > 0 ? item.sourceTime : item.order)
                .thenComparing(item -> item.id));
        Map<String, String> row = enrollment(db, motherId);
        for (Evidence item : evidence) {
            Map<String, String> values = new HashMap<>(item.values);
            values.put(MAMA_ENROLLMENT_PREGNANCY_STATUS, context.getEnrollmentPregnancyStatus());
            values.put(MAMA_ENROLLMENT_CHILD_DOB, context.getEnrollmentChildDob());
            VisitOutcome outcome = item.outcome;
            if (outcome == null) {
                boolean hasBreastfeedingHistory = NEVER_BREASTFED.equals(values.get(MAMA_BREASTFEEDING_STATUS))
                        && MotherMentorMotherChildRepository.getStateBeforeMotherVisit(db, motherId, item.id)
                                .hasBreastfeedingHistory();
                outcome = classify(values, item.date, hasBreastfeedingHistory, item == preview);
                if (multiple && isChildOutcome(outcome)
                        && !(outcome == VisitOutcome.STILLBIRTH && "stillbirth".equals(values.get(MAMA_PREGNANCY_OUTCOME)))) outcome = VisitOutcome.CONTINUE;
            }
            state = state.advance(outcome, item.date.toString(),
                    value(values, outcome == VisitOutcome.PREGNANCY_ENDED_OTHER
                            ? MAMA_PREGNANCY_OUTCOME_OTHER : MAMA_SABABU_NYINGINE_TEXT),
                    value(values, MAMA_KITUO_KIPYA),
                    MotherMentorStrikeHistory.recordedReason(item.appVersion, item.date.toString(),
                            value(row, MAMA_TAREHE_YA_KUFUNGWA), value(row, MAMA_STATUS)));
            if (state.isClosed()) return new ClosureSource(state, item.sourceTime, item.cascadeEpisode);
        }
        // A corrected module visit can never resurrect a client whose shared record is deceased.
        String death = sharedDeath(db, motherId);
        LocalDate died = MotherMentorMotherPregnancyUtils.parseDate(death);
        if (!death.isEmpty()) {
            LocalDate recorded = MotherMentorDao.getDeathRecordedOn(db, motherId);
            LocalDate closed = recorded == null ? died : recorded;
            return new ClosureSource(state.advance(VisitOutcome.DECEASED,
                    closed == null ? "" : closed.toString()), 0);
        }
        return new ClosureSource(state, 0);
    }

    private static Evidence linkedChildEnding(SQLiteDatabase db, String motherId,
            MotherMentorMotherVisitDao.Context context, String childId,
            MotherMentorMotherChildRepository.State clinical, String excludedVisitId) {
        if (!childId.isEmpty()) {
            MotherMentorChildEidRepository.State tracing = MotherMentorChildEidRepository.getState(db, childId, excludedVisitId);
            MotherMentorChildEidExit exit = tracing.getVisitExit();
            if (exit != null && exit.getMotherOutcome() != null && motherId.equals(tracing.getMotherId())
                    && (context.getEnrollmentId().equals(tracing.getMotherEnrollmentId())
                        || tracing.getMotherEnrollmentId().isEmpty() && duringEpisode(context, tracing.getVisitExitDate()))) {
                return new Evidence("~linked-child", exit.getMotherOutcome(), tracing.getVisitExitDate(),
                        tracing.getVisitExitTime(), tracing.getExitFacility(), "");
            }
            if (clinical == null) clinical = tracing.getClinicalState();
        }
        if (clinical != null && clinical.getTerminalResultTime() > 0) {
            return motherTestEnding(clinical);
        }
        VisitOutcome outcome = clinical == null ? null : childOutcome(clinical.getTerminalOutcome());
        return outcome != null && duringEpisode(context, clinical.getTerminalServiceDate())
                ? new Evidence("~linked-child", outcome, clinical.getTerminalServiceDate(), "") : null;
    }

    private static Evidence motherTestEnding(MotherMentorMotherChildRepository.State clinical) {
        return new Evidence("~mama-test-result", childOutcome(clinical.getTerminalOutcome()),
                clinical.getTerminalServiceDate(), clinical.getTerminalResultTime(), "", "");
    }

    private static Evidence allChildrenFinished(SQLiteDatabase db, String motherId,
            MotherMentorMotherVisitDao.Context context, Set<String> children,
            MotherMentorMotherChildRepository.State child, List<Evidence> visits, String excludedVisitId,
            Evidence preview) {
        Evidence last = null;
        VisitOutcome reason = null;
        for (String childId : children) {
            boolean primary = childId.equals(child.getChildBaseEntityId());
            MotherMentorMotherChildRepository.State shared = primary && child.getTerminalResultTime() == 0
                    ? child : null;
            Evidence ending = linkedChildEnding(db, motherId, context, childId, shared, excludedVisitId);
            if (primary) {
                for (Evidence item : visits) {
                    if (!duringEpisode(context, item.date) || ending != null && !item.date.isBefore(ending.date)) continue;
                    Map<String, String> values = new HashMap<>(item.values);
                    values.put(MAMA_ENROLLMENT_PREGNANCY_STATUS, context.getEnrollmentPregnancyStatus());
                    values.put(MAMA_ENROLLMENT_CHILD_DOB, context.getEnrollmentChildDob());
                    boolean hasBreastfeedingHistory = NEVER_BREASTFED.equals(values.get(MAMA_BREASTFEEDING_STATUS))
                            && MotherMentorMotherChildRepository.getStateBeforeMotherVisit(db, motherId, item.id)
                                    .hasBreastfeedingHistory();
                    VisitOutcome outcome = classify(values, item.date, hasBreastfeedingHistory, item == preview);
                    if (childEndingPriority(outcome) > 0) {
                        ending = new Evidence(item.id, outcome, item.date, item.sourceTime, "", "");
                    }
                }
            }
            if (ending == null) return null;
            if (last == null || ending.date.isAfter(last.date)
                    || ending.date.equals(last.date) && ending.sourceTime > last.sourceTime) last = ending;
            if (reason == null || childEndingPriority(ending.outcome) > childEndingPriority(reason)) {
                reason = ending.outcome;
            }
        }
        return new Evidence("~linked-children", reason, last.date, last.sourceTime,
                value(last.values, MAMA_KITUO_KIPYA), "");
    }

    private static boolean duringEpisode(MotherMentorMotherVisitDao.Context context, LocalDate date) {
        return date != null && (context.getEnrollmentTime() == 0
                || !date.isBefore(new LocalDate(context.getEnrollmentTime())));
    }

    private static int childEndingPriority(VisitOutcome outcome) {
        if (outcome == VisitOutcome.GRADUATED) return 3;
        if (outcome == VisitOutcome.CHILD_CONFIRMED_POSITIVE) return 2;
        return outcome == VisitOutcome.CHILD_DECEASED ? 1 : 0;
    }

    private static ClosureSource preservedIitClosure(SQLiteDatabase db, String motherId,
            MotherMentorMotherClosure active) {
        Map<String, String> row = enrollment(db, motherId);
        String previous = value(row, IIT_CASCADE_SOURCE_EPISODE);
        if (!"1".equals(value(row, IS_CLOSED)) || previous.isEmpty()) return null;
        String current = MotherMentorIitRepository.currentEpisodeId(db, motherId);
        if (current.isEmpty() || previous.equals(current)) return null;
        VisitOutcome exit;
        switch (value(row, MAMA_STATUS)) {
            case MotherMentorMotherClosure.DECEASED: exit = VisitOutcome.DECEASED; break;
            case MotherMentorMotherClosure.MOVED_AREA: exit = VisitOutcome.MOVED_AREA; break;
            case MotherMentorMotherClosure.MOVED_FACILITY: exit = VisitOutcome.MOVED_FACILITY; break;
            default: return null;
        }
        return new ClosureSource(active.advance(exit, value(row, MAMA_TAREHE_YA_KUFUNGWA), "",
                value(row, MAMA_KITUO_KIPYA)), 0, previous);
    }

    /** Checklist and draft completion use the same validated outcome as finalized replay. */
    public static VisitOutcome outcome(Map<String, String> values) {
        if (values == null) return null;
        String recorded = value(values, MOTHERMENTOR_VISIT_DATE);
        if (recorded.isEmpty()) recorded = value(values, MAMA_HEI_ASSESSMENT_DATE);
        LocalDate date = recorded.isEmpty() ? LocalDate.now()
                : org.smartregister.chw.mothermentor.util.MotherMentorHeiSchedule.parseDate(recorded);
        return classify(values, date);
    }

    /** Null means invalid/incomplete evidence, so it must not reset a valid consecutive counter. */
    public static VisitOutcome classify(Map<String, String> values, LocalDate date) {
        return classify(values, date, false, true);
    }

    private static VisitOutcome classify(
            Map<String, String> values, LocalDate date, boolean hasBreastfeedingHistory, boolean preview) {
        if (values == null || date == null || date.isAfter(LocalDate.now())
                || !MotherMentorMotherVisitUtils.isEntryComplete(values)) return null;
        if ("new".equals(value(values, ATTENDANCE_TYPE))
                && !MotherMentorMotherVisitUtils.hasFirstVisitAssessment(values)) return VisitOutcome.CONTINUE;
        if ("repeat".equals(value(values, ATTENDANCE_TYPE))
                && "not_found".equals(value(values, FOLLOW_UP_STATUS))) {
            switch (value(values, MAMA_NOT_FOUND_REASON)) {
                case "deceased": return VisitOutcome.DECEASED;
                case "moved_area": return VisitOutcome.MOVED_AREA;
                case "moved_facility": return VisitOutcome.MOVED_FACILITY;
                case "other": return VisitOutcome.NOT_FOUND_OTHER;
                default: return null;
            }
        }
        if (!MotherMentorMotherPregnancyUtils.isComplete(values, date)) return null;
        switch (MotherMentorMotherPregnancyUtils.terminalOutcome(values, date)) {
            case "pregnancy_loss": return VisitOutcome.PREGNANCY_LOSS;
            case "stillbirth": return VisitOutcome.STILLBIRTH;
            case "other": return VisitOutcome.PREGNANCY_ENDED_OTHER;
            default: break;
        }
        if (!MotherMentorMotherPregnancyUtils.isChildPath(values, date)) return VisitOutcome.CONTINUE;
        if (MotherMentorDeliveryChildren.hasSections(values)) {
            if (MotherMentorDeliveryChildren.count(values) > 1) return VisitOutcome.CONTINUE;
            values = MotherMentorDeliveryChildren.childVisit(values, 1);
            if (!values.containsKey(MAMA_CHILD_STATUS)) return VisitOutcome.CONTINUE;
        }
        // Finalized birth-test outcomes come from the child projection, which can see earlier answers.
        boolean complete = preview
                ? MotherMentorMotherChildUtils.isComplete(values, date, hasBreastfeedingHistory)
                : MotherMentorMotherChildUtils.isRoutineAssessmentComplete(values, date, hasBreastfeedingHistory);
        if (!complete) return null;
        VisitOutcome child = childOutcome(preview ? MotherMentorMotherChildUtils.terminalOutcome(values, date)
                : MotherMentorMotherChildUtils.routineTerminalOutcome(values, date));
        return child == null ? VisitOutcome.CONTINUE : child;
    }

    private static boolean isChildOutcome(VisitOutcome outcome) {
        return outcome == VisitOutcome.STILLBIRTH || outcome == VisitOutcome.CHILD_DECEASED
                || outcome == VisitOutcome.CHILD_CONFIRMED_POSITIVE || outcome == VisitOutcome.GRADUATED;
    }

    public static MotherMentorMotherClosure previewResult(SQLiteDatabase db, String motherId,
            MotherMentorMotherResultEvent.PendingTest sample, TerminalOutcome result, LocalDate day) {
        MotherMentorMotherClosure open = MotherMentorMotherClosure.active();
        if (result == TerminalOutcome.NONE) return open;
        List<MotherMentorMotherChildRepository.State> states =
                MotherMentorMotherChildRepository.getStates(db, motherId, null, day);
        if (states.size() == 1) {
            MotherMentorMotherVisitDao.Context context = MotherMentorMotherVisitDao.getContext(db, motherId);
            VisitOutcome reason = childOutcome(result);
            for (String child : MotherMentorChildEidDao.followedChildren(db, motherId, context, states.get(0).getChildDob())) {
                if (child.equals(sample.getChildId())) continue;
                Evidence ending = linkedChildEnding(db, motherId, context, child, null, null);
                if (ending == null) return open;
                if (childEndingPriority(ending.outcome) > childEndingPriority(reason)) reason = ending.outcome;
            }
            return open.advance(reason, day.toString());
        }
        TerminalOutcome reason = result;
        for (MotherMentorMotherChildRepository.State child : states) {
            if (child.getNumber() == sample.getChildNumber()) continue;
            TerminalOutcome outcome = child.getTerminalOutcome();
            if (outcome == TerminalOutcome.NONE) return open;
            if (outcome.ordinal() > reason.ordinal()) reason = outcome;
        }
        return reason == TerminalOutcome.NONE ? open : open.advance(childOutcome(reason), day.toString());
    }

    private static VisitOutcome childOutcome(MotherMentorMotherChildUtils.TerminalOutcome value) {
        switch (value) {
            case STILLBIRTH: return VisitOutcome.STILLBIRTH;
            case CHILD_DECEASED: return VisitOutcome.CHILD_DECEASED;
            case CHILD_CONFIRMED_POSITIVE: return VisitOutcome.CHILD_CONFIRMED_POSITIVE;
            case GRADUATED: return VisitOutcome.GRADUATED;
            default: return null;
        }
    }

    static boolean canRebuild(SQLiteDatabase db, String motherId) {
        return StringUtils.isNotBlank(motherId) && columns(db, TABLE).containsAll(COLUMNS)
                && !enrollment(db, motherId).isEmpty();
    }

    public static void rebuild(SQLiteDatabase db, String motherId) {
        if (!columns(db, TABLE).containsAll(COLUMNS)) return;
        boolean ownTransaction = !db.inTransaction();
        if (ownTransaction) db.beginTransaction();
        try {
            Map<String, String> row = enrollment(db, motherId);
            if (row.isEmpty()) return;
            ClosureSource closure = replay(db, motherId, null, null, null, true);
            MotherMentorMotherClosure state = closure.state;
            boolean external = "1".equals(value(row, IS_CLOSED))
                    && !isManagedStatus(value(row, MAMA_STATUS));
            ContentValues values = new ContentValues();
            for (Map.Entry<String, String> entry : observationValues(state).entrySet()) {
                values.put(entry.getKey(), entry.getValue());
            }
            if (external && !state.isClosed()) values.put(MAMA_STATUS, EXTERNALLY_CLOSED);
            if (row.containsKey(IIT_CASCADE_SOURCE_EPISODE)) {
                values.put(IIT_CASCADE_SOURCE_EPISODE, closure.cascadeEpisode);
            }
            values.put(IS_CLOSED, state.isClosed() || external ? 1 : 0);
            db.update(TABLE, values, BASE_ENTITY_ID + " = ?", new String[] {motherId});
            MotherMentorMotherCascadeRepository.rebuild(db, motherId, state);
            MotherMentorIitRepository.rebuildFromMother(db, motherId);
            if (ownTransaction) db.setTransactionSuccessful();
        } finally {
            if (ownTransaction) db.endTransaction();
        }
    }

    public static Map<String, String> observationValues(MotherMentorMotherClosure state) {
        Map<String, String> values = new LinkedHashMap<>();
        values.put(MAMA_STATUS, state.getStatus());
        values.put(MAMA_TAREHE_YA_KUFUNGWA, state.getClosedDate());
        values.put(MAMA_SABABU_YA_KUFUNGWA, state.getClosureReason());
        values.put(MAMA_SABABU_NYINGINE_TEXT, state.getOtherReason());
        values.put(MAMA_KITUO_KIPYA, state.getNewFacility());
        values.put(MAMA_COUNTER_NYINGINE, Integer.toString(state.getOtherCount()));
        return values;
    }

    public static boolean isClosed(SQLiteDatabase db, String motherId) {
        return "1".equals(value(enrollment(db, motherId), IS_CLOSED))
                || !sharedDeath(db, motherId).isEmpty() || getState(db, motherId, null).isClosed();
    }

    /** Only an editable child outcome in the same-day, current, finalized visit can bypass closure. */
    public static boolean isSameDayClosingVisit(SQLiteDatabase db, Visit visit, LocalDate today) {
        if (visit == null || !Boolean.TRUE.equals(visit.getProcessed())
                || !Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES.equals(visit.getVisitType())
                || !today.equals(MotherMentorMotherVisitDao.getServiceDate(visit))
                || !MotherMentorMotherVisitDao.belongsToCurrentEnrollment(db,
                        visit.getBaseEntityId(), visit.getJson())) return false;

        MotherMentorMotherVisitDao.Context context = MotherMentorMotherVisitDao.getContext(db, visit.getBaseEntityId());
        Map<String, String> answers = MotherMentorVisitCompletion.observationValues(
                MotherMentorChildEidDao.json(visit).optJSONArray("obs"));
        answers.put(MAMA_ENROLLMENT_PREGNANCY_STATUS, context.getEnrollmentPregnancyStatus());
        answers.put(MAMA_ENROLLMENT_CHILD_DOB, context.getEnrollmentChildDob());
        VisitOutcome outcome = classify(answers, today);
        if (MotherMentorDeliveryChildren.hasSections(answers)) {
            List<MotherMentorMotherChildRepository.State> children =
                    MotherMentorMotherChildRepository.getStatesBeforeMotherVisit(db, visit.getBaseEntityId(), visit.getVisitId());
            VisitOutcome childExit = childOutcome(MotherMentorMotherChildRepository.closingOutcome(children, answers, today));
            if (childExit != null) outcome = childExit;
        }
        if (outcome != VisitOutcome.DECEASED && outcome != VisitOutcome.STILLBIRTH
                && outcome != VisitOutcome.CHILD_DECEASED
                && outcome != VisitOutcome.CHILD_CONFIRMED_POSITIVE && outcome != VisitOutcome.GRADUATED) {
            return false;
        }
        MotherMentorMotherClosure closure = getState(db, visit.getBaseEntityId(), null);
        return today.toString().equals(closure.getClosedDate())
                && closure.getStatus().equals(MotherMentorMotherClosure.active()
                        .advance(outcome, today.toString()).getStatus());
    }

    /** An already-open linked follow-up must also respect a finalized mother cascade. */
    public static boolean isFollowUpEnrollmentClosed(SQLiteDatabase db, String clientId,
            MotherMentorFollowUpType type) {
        if (type != MotherMentorFollowUpType.MOTHER_IIT && type != MotherMentorFollowUpType.CHILD_EID) {
            return false;
        }
        if (!sharedDeath(db, clientId).isEmpty()) return true;
        String table = type.getEnrollmentTable();
        if (!columns(db, table).contains(IS_CLOSED)) return false;
        try (Cursor cursor = db.rawQuery("SELECT " + IS_CLOSED + " FROM " + table
                + " WHERE " + BASE_ENTITY_ID + " = ?", new String[] {clientId})) {
            return cursor.moveToFirst() && "1".equals(cursor.getString(0));
        }
    }

    public static void rebuildForVisit(SQLiteDatabase db, Visit visit) {
        if (visit == null || !Boolean.TRUE.equals(visit.getProcessed())) return;
        if (MotherMentorMotherDeliveryRepository.isMotherVisit(visit)) {
            rebuild(db, visit.getBaseEntityId());
        } else if (MotherMentorFollowUpType.CHILD_EID.getEventType().equals(visit.getVisitType())) {
            rebuildForChild(db, visit.getBaseEntityId());
        }
    }

    /** Capture before replacing/deleting a source alias, including a changed client identity. */
    static Set<String> affectedMothers(SQLiteDatabase db, String visitId) {
        Set<String> mothers = new LinkedHashSet<>();
        if (columns(db, VisitRepository.VISIT_TABLE).isEmpty()) return mothers;
        try (Cursor cursor = db.rawQuery("SELECT " + BASE_ENTITY_ID + ", " + VISIT_TYPE
                + " FROM " + VisitRepository.VISIT_TABLE + " WHERE " + VISIT_ID + " = ?",
                new String[] {visitId})) {
            while (cursor.moveToNext()) {
                if (Constants.EVENT_TYPE.MOTHER_MENTOR_SERVICES.equals(cursor.getString(1))) {
                    mothers.add(cursor.getString(0));
                } else if (MotherMentorFollowUpType.CHILD_EID.getEventType().equals(cursor.getString(1))) {
                    mothers.addAll(linkedMothers(db, cursor.getString(0)));
                }
            }
        }
        return mothers;
    }

    public static void rebuildForChild(SQLiteDatabase db, String childId) {
        Set<String> mothers = linkedMothers(db, childId);
        for (String motherId : mothers) rebuild(db, motherId);
        String family = MotherMentorMotherCascadeRepository.row(db, "ec_family_member", childId)
                .get(RELATIONAL_ID);
        if (StringUtils.isNotBlank(family) && mothers.stream().noneMatch(motherId ->
                family.equals(MotherMentorMotherVisitDao.getContext(db, motherId).getFamilyId()))) {
            MotherMentorHouseholdClosureRepository.rebuildMemberExit(db, family);
        }
    }

    /** A replayed household enrollment must retain closure from its current enrolled mother. */
    public static void rebuildForHousehold(SQLiteDatabase db, String householdId) {
        String members = "ec_family_member";
        if (StringUtils.isBlank(householdId)
                || !columns(db, members).containsAll(Arrays.asList(BASE_ENTITY_ID, RELATIONAL_ID))
                || !columns(db, TABLE).contains(BASE_ENTITY_ID)) return;
        Set<String> mothers = new LinkedHashSet<>();
        try (Cursor cursor = db.rawQuery("SELECT DISTINCT mother." + BASE_ENTITY_ID
                + " FROM " + TABLE + " mother INNER JOIN " + members + " member ON mother."
                + BASE_ENTITY_ID + " = member." + BASE_ENTITY_ID + " WHERE member."
                + RELATIONAL_ID + " = ?", new String[] {householdId})) {
            while (cursor.moveToNext()) mothers.add(cursor.getString(0));
        }
        if (mothers.isEmpty()) MotherMentorHouseholdClosureRepository.rebuildMemberExit(db, householdId);
        else for (String motherId : mothers) rebuild(db, motherId);
    }

    private static Set<String> linkedMothers(SQLiteDatabase db, String childId) {
        Set<String> mothers = new LinkedHashSet<>();
        String table = Constants.TABLES.MOTHERMENTOR_ENROLL_CHILD_EID;
        if (!columns(db, table).contains(MOTHER_BASE_ENTITY_ID)) return mothers;
        try (Cursor cursor = db.rawQuery("SELECT DISTINCT " + MOTHER_BASE_ENTITY_ID + " FROM "
                + table + " WHERE " + BASE_ENTITY_ID + " = ?", new String[] {childId})) {
            while (cursor.moveToNext()) {
                if (StringUtils.isNotBlank(cursor.getString(0))) mothers.add(cursor.getString(0));
            }
        }
        return mothers;
    }

    private static Map<String, String> enrollment(SQLiteDatabase db, String motherId) {
        Map<String, String> values = new HashMap<>();
        if (columns(db, TABLE).isEmpty()) return values;
        try (Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE + " WHERE " + BASE_ENTITY_ID
                + " = ? LIMIT 1", new String[] {motherId})) {
            if (cursor.moveToFirst()) for (String key : cursor.getColumnNames()) {
                values.put(key, cursor.getString(cursor.getColumnIndexOrThrow(key)));
            }
        }
        return values;
    }

    private static String sharedDeath(SQLiteDatabase db, String motherId) {
        List<String> columns = columns(db, "ec_family_member");
        if (!columns.contains(DOD) && !columns.contains(DATE_DIED)) return "";
        try (Cursor cursor = db.rawQuery("SELECT * FROM ec_family_member WHERE "
                + BASE_ENTITY_ID + " = ?", new String[] {motherId})) {
            if (!cursor.moveToFirst()) return "";
            for (String key : new String[] {DOD, DATE_DIED}) {
                int index = cursor.getColumnIndex(key);
                String value = index < 0 ? "" : StringUtils.trimToEmpty(cursor.getString(index));
                if (!value.isEmpty() && !"null".equalsIgnoreCase(value)) return value;
            }
        }
        return "";
    }

    private static boolean isManagedStatus(String status) {
        return MotherMentorMotherClosure.ACTIVE.equals(status)
                || Arrays.asList(MotherMentorMotherClosure.DECEASED, MotherMentorMotherClosure.MOVED_AREA,
                        MotherMentorMotherClosure.MOVED_FACILITY, MotherMentorMotherClosure.NOT_FOUND_OTHER_3,
                        MotherMentorMotherClosure.PREGNANCY_LOSS, MotherMentorMotherClosure.STILLBIRTH,
                        MotherMentorMotherClosure.PREGNANCY_ENDED_OTHER, MotherMentorMotherClosure.CHILD_DECEASED,
                        MotherMentorMotherClosure.CHILD_CONFIRMED_POSITIVE, MotherMentorMotherClosure.GRADUATED)
                        .contains(status);
    }

    private static List<String> columns(SQLiteDatabase db, String table) {
        List<String> columns = new ArrayList<>();
        try (Cursor cursor = db.rawQuery("PRAGMA table_info(" + table + ")", new String[0])) {
            while (cursor.moveToNext()) columns.add(cursor.getString(cursor.getColumnIndexOrThrow("name")));
        }
        return columns;
    }

    private static String value(Map<String, String> values, String key) {
        return StringUtils.trimToEmpty(values.get(key));
    }

    private static final class Evidence {
        final String id;
        final Map<String, String> values;
        final VisitOutcome outcome;
        final LocalDate date;
        final long order;
        final long sourceTime;
        final String cascadeEpisode;
        final int appVersion;

        Evidence(String id, Map<String, String> values, LocalDate date, long order, long sourceTime, int appVersion) {
            this.id = id;
            this.values = values;
            this.date = date;
            this.outcome = null;
            this.order = order;
            this.sourceTime = sourceTime;
            this.cascadeEpisode = "";
            this.appVersion = appVersion;
        }

        Evidence(String id, VisitOutcome outcome, LocalDate date, String facility) {
            this(id, outcome, date, 0, facility, "");
        }

        Evidence(String id, VisitOutcome outcome, LocalDate date, long sourceTime, String facility,
                String cascadeEpisode) {
            this.id = id;
            this.values = Collections.singletonMap(MAMA_KITUO_KIPYA, facility);
            this.date = date;
            this.outcome = outcome;
            this.order = Long.MAX_VALUE;
            this.sourceTime = sourceTime;
            this.cascadeEpisode = cascadeEpisode;
            this.appVersion = 0;
        }
    }

    static final class ClosureSource {
        final MotherMentorMotherClosure state;
        final long time;
        final String cascadeEpisode;

        ClosureSource(MotherMentorMotherClosure state, long time) {
            this(state, time, "");
        }

        ClosureSource(MotherMentorMotherClosure state, long time, String cascadeEpisode) {
            this.state = state;
            this.time = time;
            this.cascadeEpisode = cascadeEpisode;
        }
    }
}
