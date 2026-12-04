package org.smartregister.chw.mothermentor.util;

public interface Constants {

    int REQUEST_CODE_GET_JSON = 2244;
    String ENCOUNTER_TYPE = "encounter_type";
    String STEP_ONE = "step1";
    String STEP_TWO = "step2";
    String MOTHERMENTOR_VISIT_GROUP = "mothermentor_visit_group";

    interface GROUP_LINKAGE {
        String ALREADY_IN_GROUP = "already_in_group";
    }

    interface JSON_FORM_EXTRA {
        String JSON = "json";
        String ENCOUNTER_TYPE = "encounter_type";
        String EVENT_TYPE = DBConstants.KEY.EVENT_TYPE;
    }

    interface EVENT_TYPE {
        String MOTHER_MENTOR_SCREENING = "MotherMentor Screening";
        String MOTHER_MENTOR_ENROLLMENT = "MotherMentor Enrollment";
        String MOTHER_MENTOR_ENROLLMENT_FORM = "Mother Mentor Enrollment";
        String MOTHER_MENTOR_SERVICES = "MotherMentor Services";
        String MOTHER_MENTOR_FOLLOW_UP_VISIT = "MotherMentor Follow-up Visit";
        String VOID_EVENT = "Void Event";
        String DELETE_EVENT = "Delete Event";
        String CLOSE_MOTHER_MENTOR_SERVICE = "Close MotherMentor Service";
        String MOTHER_MENTOR_MOBILIZATION = "MotherMentor Mobilization Session";
        String MOTHERMENTOR_CONTACT_VISIT = "MotherMentor Contact Visit";
        String MOTHER_MENTOR_OBSERVATIONS_RESULT = "MOTHERMENTOR Contact Observation Results";
        String MOTHER_MENTOR_RECORD_VISIT = "MotherMentor Visit";
        String MOTHER_MENTOR_CLIENT_OBSERVATION = "MOTHERMENTOR Observation Results";
        String MOTHERMENTOR_CONTACTS = "MotherMentor Contact Registration";
        String RECORD_LEPROSY_TREATMENT_START_DATE = "Record MotherMentor Treatment Start Date";
        String MAMA_KINARA_HOUSEHOLD_ENROLMENT = "mama_kinara_household_enrolment";
        String MAMA_KINARA_HOUSEHOLD_CLOSURE_UNDO = "Mama Kinara Household Closure Undo";
        String MOTHER_MENTOR_ENROLL_IIT = "Mother Mentor Enroll IIT";
        String MOTHER_MENTOR_ENROLL_PARTNER = "Mother Mentor Enroll Partner";
        String MOTHER_MENTOR_ENROLL_CHILD_EID = "Mother Mentor Enroll Child Eid";
    }

    interface FORMS {
        String MOTHER_MENTOR_SCREENING = "mothermentor_enrollment";
        String MOTHER_MENTOR_ENROLLMENT = "mothermentor_enrollment";
        String MOTHERMENTOR_ENROLL_IIT = "mothermentor_enroll_iit";
        String MOTHERMENTOR_ENROLL_PARTNER = "mothermentor_enroll_partner";
        String MOTHERMENTOR_ENROLL_CHILD_EID = "mothermentor_enroll_child_eid";
        String MAMA_KINARA_HOUSEHOLD_ENROLMENT = "mama_kinara_household_enrolment";
        String MOTHERMENTOR_MOBILIZATION_SESSION = "mothermentor_mobilization_session";
        String MOTHERMENTOR_CONTACT_REGISTRATION = "mothermentor_contact_registration";
        String RECORD_MOTHERMENTOR_VISIT = "mothermentor_record_visit";
        String OBSERVATION_RESULTS = "mothermentor_observation_results";
        String CONTACT_OBSERVATION_RESULTS = "mothermentor_contact_observation_results";
        String MOTHERMENTOR_FOLLOWUP_VISIT = "mothermentor_followup_visit";
        String RECORD_LEPROSY_TREATMENT_START_DATE = "mothermentor_record_mother_mentor_start_date";
    }

    interface MotherMentor_FOLLOWUP_FORMS {

        String MOTHERMENTOR_CONTACT_LEPROSY_INVESTIGATION =
                "mother_mentor_contact_mother_mentor_investigation";
        String MOTHERMENTOR_INDEX_CLIENT_DETAILS_SOURCE = "mothermentor_index_client_details";
    }

    interface TABLES {
        String MOTHERMENTOR_ENROLLMENT = "ec_mothermentor_enrollment";
        String MOTHERMENTOR_MOTHER_CONTEXT = "mothermentor_mother_enrollment_context";
        String MOTHERMENTOR_MOTHER_CASCADE = "mothermentor_mother_cascade";
        String MOTHERMENTOR_CONTACTS = "ec_mothermentor_contacts";
        String MOTHERMENTOR_SERVICES = "ec_mothermentor_services";
        String MOTHERMENTOR_MOBILIZATION = "ec_mothermentor_mobilization";
        String MOTHERMENTOR_FOLLOWUP_VISIT = "ec_mothermentor_followup_visit";
        String MOTHERMENTOR_VISIT = "ec_mothermentor_visit";
        String MOTHERMENTOR_ENROLL_IIT = "ec_mothermentor_enroll_it";
        String MOTHERMENTOR_ENROLL_PARTNER = "ec_mothermentor_enroll_partner";
        String MOTHERMENTOR_ENROLL_CHILD_EID = "ec_mothermentor_enroll_child_eid";
        String MAMA_KINARA_HOUSEHOLD_ENROLMENT = "ec_mothermentor_household_enrolment";
    }

    interface ACTIVITY_PAYLOAD {
        String BASE_ENTITY_ID = "BASE_ENTITY_ID";
        String FAMILY_BASE_ENTITY_ID = "FAMILY_BASE_ENTITY_ID";
        String MOTHER_MENTOR_FORM_NAME = "MOTHERMENTOR_FORM_NAME";
        String MEMBER_PROFILE_OBJECT = "MemberObject";
        String EDIT_MODE = "editMode";
        String PROFILE_TYPE = "profile_type";
    }

    interface ACTIVITY_PAYLOAD_TYPE {
        String REGISTRATION = "REGISTRATION";
        String FOLLOW_UP_VISIT = "FOLLOW_UP_VISIT";
    }

    interface CONFIGURATION {
        String MOTHERMENTOR_ENROLLMENT = "mothermentor_enrollment";
    }

    interface MOTHERMENTOR_MEMBER_OBJECT {
        String MEMBER_OBJECT = "memberObject";
    }

    interface PROFILE_TYPES {
        String MOTHERMENTOR_PROFILE = "mothermentor_profile";
        String MOTHERMENTOR_HISTORY_PROFILE = "mothermentor_history_profile";
    }
}
