package org.smartregister.chw.mothermentor.forms;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.smartregister.chw.mothermentor.model.BaseMotherMentorVisitAction.Status.COMPLETED;
import static org.smartregister.chw.mothermentor.model.BaseMotherMentorVisitAction.Status.PENDING;
import static org.smartregister.chw.mothermentor.util.DBConstants.KEY.*;

import android.app.Application;

import com.google.gson.Gson;
import com.vijay.jsonwizard.utils.FormUtils;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.smartregister.chw.mothermentor.actionhelper.BaseMotherMentorActionHelper;
import org.smartregister.chw.mothermentor.actionhelper.MotherMentorChildEidFollowUpStatusActionHelper;
import org.smartregister.chw.mothermentor.actionhelper.MotherMentorIitStatusActionHelper;
import org.smartregister.chw.mothermentor.actionhelper.MotherMentorPartnerArrivalActionHelper;
import org.smartregister.chw.mothermentor.actionhelper.MotherMentorPartnerFollowUpStatusActionHelper;
import org.smartregister.chw.mothermentor.util.MotherMentorVisitCompletion;
import org.smartregister.domain.tag.FormTag;

import java.util.Collections;
import java.util.Map;
import java.util.Scanner;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, manifest = Config.NONE)
public class MotherMentorMoveDestinationFormTest {
    @Test
    public void englishFormsRequireAndStoreTheActiveDestination() throws Exception {
        assertDestinations("json.form", "Area moved to (specify)", "Facility transferred to");
    }

    @Test
    public void swahiliFormsRequireAndStoreTheActiveDestination() throws Exception {
        assertDestinations("json.form-sw", "Eneo alilohamia (Taja)", "Kituo alichohamia");
    }

    private void assertDestinations(String folder, String areaLabel, String facilityLabel) throws Exception {
        assertDestinations(folder, areaLabel, facilityLabel, "iit_follow_up_status",
                IIT_NOT_FOUND_REASON, "moved_area", "moved_facility", IIT_KITUO_KIPYA,
                new MotherMentorIitStatusActionHelper(() -> {}));
        assertDestinations(folder, areaLabel, facilityLabel, "child_eid_follow_up_status",
                MTOTO_NOT_FOUND_REASON, "moved_area", "moved_facility", MTOTO_NEW_FACILITY,
                new MotherMentorChildEidFollowUpStatusActionHelper(null));
        assertDestinations(folder, areaLabel, facilityLabel, "partner_follow_up_status",
                PARTNER_NOT_FOUND_REASON, "moved", "transferred_facility", PARTNER_TRANSFERRED_FACILITY,
                new MotherMentorPartnerFollowUpStatusActionHelper(null));
        assertDestinations(folder, areaLabel, facilityLabel, "partner_arrival",
                PARTNER_NOT_FOUND_REASON, "moved", "transferred_facility", PARTNER_TRANSFERRED_FACILITY,
                new MotherMentorPartnerArrivalActionHelper());
    }

    private void assertDestinations(String folder, String areaLabel, String facilityLabel,
            String formName, String reasonKey, String moveReason, String transferReason,
            String facilityKey, BaseMotherMentorActionHelper helper) throws Exception {
        JSONObject form = form(folder, formName);
        JSONObject area = FormUtils.getFieldFromForm(form, FOLLOW_UP_MOVED_AREA);
        assertEquals(areaLabel, area.getString("hint"));
        assertTrue(area.getJSONObject("v_required").getBoolean("value"));
        assertEquals("100", area.getJSONObject("v_max_length").getString("value"));
        assertTrue(area.getJSONObject("v_max_length").getBoolean("is_fixed_size"));
        JSONObject facility = FormUtils.getFieldFromForm(form, facilityKey);
        assertEquals(facilityLabel, facility.getString("hint"));
        assertTrue(facility.getJSONObject("v_required").getBoolean("value"));

        FormUtils.getFieldFromForm(form, FOLLOW_UP_STATUS).put("value", "not_found");
        JSONObject reason = FormUtils.getFieldFromForm(form, reasonKey).put("value", moveReason);
        facility.put("value", "Old facility");
        for (String invalid : new String[] {"", "   ", String.join("", Collections.nCopies(101, "x"))}) {
            area.put("value", invalid);
            helper.onPayloadReceived(form.toString());
            assertEquals(formName, PENDING, helper.evaluateStatusOnPayload());
        }
        String maxLengthArea = String.join("", Collections.nCopies(100, "x"));
        area.put("value", maxLengthArea);
        helper.onPayloadReceived(form.toString());
        assertEquals(formName, COMPLETED, helper.evaluateStatusOnPayload());
        Map<String, String> moved = observations(helper.postProcess(form.toString()));
        assertEquals(maxLengthArea, moved.get(FOLLOW_UP_MOVED_AREA));
        assertFalse(moved.containsKey(facilityKey));

        reason.put("value", transferReason);
        facility.put("value", "");
        helper.onPayloadReceived(form.toString());
        assertEquals(formName, PENDING, helper.evaluateStatusOnPayload());
        facility.put("value", "Receiving facility");
        helper.onPayloadReceived(form.toString());
        assertEquals(formName, COMPLETED, helper.evaluateStatusOnPayload());
        Map<String, String> transferred = observations(helper.postProcess(form.toString()));
        assertEquals("Receiving facility", transferred.get(facilityKey));
        assertFalse(transferred.containsKey(FOLLOW_UP_MOVED_AREA));
    }

    private JSONObject form(String folder, String name) throws Exception {
        try (Scanner scanner = new Scanner(RuntimeEnvironment.getApplication().getAssets()
                .open(folder + "/mothermentor_" + name + ".json"), "UTF-8").useDelimiter("\\A")) {
            return new JSONObject(scanner.next());
        }
    }

    private Map<String, String> observations(String payload) throws Exception {
        JSONObject form = new JSONObject(payload);
        FormTag tag = new FormTag();
        tag.providerId = "test-provider";
        tag.locationId = "test-location";
        tag.appVersion = 1;
        tag.databaseVersion = 66;
        Object event = org.smartregister.util.JsonFormUtils.createEvent(
                form.getJSONObject("step1").getJSONArray("fields"), form.getJSONObject("metadata"),
                tag, "test-client", form.getString("encounter_type"), "ec_mothermentor_followup_visit");
        return MotherMentorVisitCompletion.observationValues(
                new JSONObject(new Gson().toJson(event)).getJSONArray("obs"));
    }
}
