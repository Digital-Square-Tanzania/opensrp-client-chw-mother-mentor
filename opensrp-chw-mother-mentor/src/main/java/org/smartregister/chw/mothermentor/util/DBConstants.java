package org.smartregister.chw.mothermentor.util;

public final class DBConstants {

    private DBConstants() {}

    public static final class KEY {
        private KEY() {}

        public static final String MOTHERMENTOR_CURRENT_STATUS = "mothermentor_current_status";
        public static final String MOTHERMENTOR_COMPLETED_VISITS = "mothermentor_completed_visits";
        public static final String MAMA_STATUS = "mama_status";
        public static final String MAMA_TAREHE_YA_KUFUNGWA = "mama_tarehe_ya_kufungwa";
        public static final String MAMA_SABABU_YA_KUFUNGWA = "mama_sababu_ya_kufungwa";
        public static final String MAMA_COUNTER_NYINGINE = "mama_counter_nyingine";
        // Durable ownership for reversible cross-module closure projections.
        public static final String MAMA_CASCADE_TARGET_TABLE = "mama_cascade_target_table";
        public static final String MAMA_CASCADE_TARGET_ID = "mama_cascade_target_id";
        public static final String MAMA_CASCADE_TARGET_ENROLLMENT_ID = "mama_cascade_target_enrollment_id";
        public static final String MAMA_CASCADE_PREVIOUS_VALUES = "mama_cascade_previous_values";
        public static final String MAMA_CASCADE_APPLIED_VALUES = "mama_cascade_applied_values";
        public static final String MAMA_CASCADE_CLAIMS = "mama_cascade_claims";
        public static final String FIRST_NAME = "first_name";
        public static final String MIDDLE_NAME = "middle_name";
        public static final String LAST_NAME = "last_name";
        public static final String BASE_ENTITY_ID = "base_entity_id";
        public static final String FAMILY_BASE_ENTITY_ID = "family_base_entity_id";
        public static final String DOB = "dob";
        public static final String DOD = "dod";
        public static final String MOTHERMENTOR_DEATH_DATE = "mothermentor_death_date";
        public static final String DATE_DIED = "date_died";
        public static final String REMOVE_REASON = "remove_reason";
        public static final String UNIQUE_ID = "unique_id";
        public static final String MARITAL_STATUS = "marital_status";
        public static final String LAST_INTERACTED_WITH = "last_interacted_with";
        public static final String VILLAGE_TOWN = "village_town";
        public static final String DATE_REMOVED = "date_removed";
        public static final String GENDER = "gender";
        public static final String RELATIONALID = "relationalid";
        public static final String DETAILS = "details";
        public static final String IS_CLOSED = "is_closed";
        public static final String IS_ANC_CLOSED = "is_anc_closed";
        public static final String IS_PNC_CLOSED = "is_pnc_closed";
        public static final String RELATIONAL_ID = "relational_id";
        public static final String FAMILY_HEAD = "family_head";
        public static final String PRIMARY_CARE_GIVER = "primary_caregiver";
        public static final String LAST_HOME_VISIT = "last_home_visit";
        public static final String VISIT_NOT_DONE = "visit_not_done";
        public static final String FAMILY_NAME = "family_name";
        public static final String PHONE_NUMBER = "phone_number";
        public static final String CHILD = "ec_child";
        public static final String MOBILIZATION_DATE = "mobilization_date";
        public static final String FEMALE_CLIENTS_REACHED = "female_clients_reached";
        public static final String MALE_CLIENTS_REACHED = "male_clients_reached";
        public static final String SH_TAREHE = "sh_tarehe";
        public static final String SH_AINA = "sh_aina";
        public static final String SH_AINA_OTHER = "sh_aina_other";
        public static final String SH_MADA = "sh_mada";
        public static final String SH_MADA_OTHER = "sh_mada_other";
        public static final String ELIM_F = "elim_f";
        public static final String ELIM_M = "elim_m";
        public static final String ELIM_TOTAL = "elim_total";
        public static final String GPS = "gps";
        public static final String MAONI = "maoni";

        public static final String KIT_CODE = "kit_code";
        public static final String KIT_FOR = "kit_for";
        public static final String HIVST_RESULT = "hivst_result";
        public static final String COLLECTION_DATE = "collection_date";
        public static final String INDEX_CLIENT_ID = "index_client_id";
        public static final String TB_CLIENT_NUMBER = "tb_client_number";
        public static final String LEPROSY_CLIENT_NUMBER = "mother_mentor_client_number";

        // ec_mothermentor_enrollment.
        public static final String ART_NO_REASON = "art_no_reason";
        public static final String ART_NO_REASON_OTHER = "art_no_reason_other";
        public static final String ART_START_DATE = "art_start_date";
        public static final String CHILD_ART_STARTED = "child_art_started";
        public static final String ART_INITIATED_BEFORE_VISIT = "art_initiated_before_visit";
        public static final String ART_STATUS = "art_status";
        public static final String ART_STATUS_REGISTRATION = "art_status_registration";
        public static final String BELONGS_TO_SPECIAL_GROUP = "belongs_to_special_group";
        public static final String CHILD_DOB = "child_dob";
        public static final String CLIENT_SPECIAL_GROUP = "client_special_group";
        public static final String CONTACT_LIVES_WITH_PATIENT_TYPE =
                "contact_lives_with_patient_type";
        public static final String CTC_NUMBER = "ctc_number";
        public static final String ENTITY_ID = "entity_id";
        public static final String EVENT_DATE = "event_date";
        public static final String MOTHER_MENTOR_INDEX_CLIENT_NUMBER =
                "mother_mentor_index_client_number";
        public static final String PREGNANCY_STATUS = "pregnancy_status";
        public static final String REGISTRATION_DATE = "registration_date";
        public static final String SCREENING_STATUS = "screening_status";
        public static final String STATUS = "status";
        public static final String TB_INDEX_CLIENT_NUMBER = "tb_index_client_number";

        // ec_mothermentor_observation_results.
        public static final String CLINICAL_DECISION = "clinical_decision";
        public static final String INVESTIGATION_TYPE = "investigation_type";
        public static final String MOTHER_MENTOR_DIAGNOSTIC_METHOD =
                "mother_mentor_diagnostic_method";
        public static final String MOTHER_MENTOR_INVESTIGATION_RESULTS =
                "mother_mentor_investigation_results";
        public static final String MOTHER_MENTOR_TREATMENT_START_DATE =
                "mother_mentor_treatment_start_date";
        public static final String TB_SCREENING_FINDINGS = "tb_screening_findings";
        public static final String LEGACY_TB_INVESTIGATION_FINDINGS = "majibu_ya_uchunguzi_tb";
        public static final String MOTHER_MENTOR_INTERVIEW_FINDINGS =
                "mother_mentor_interview_findings";
        public static final String LEGACY_MOTHER_MENTOR_INVESTIGATION_FINDINGS =
                "majibu_ya_uchunguzi_ukoma";
        public static final String TB_DIAGNOSTIC_TEST_TYPE = "tb_diagnostic_test_type";
        public static final String TB_SAMPLE_TEST_RESULTS = "tb_sample_test_results";
        public static final String TB_TREATMENT_START_DATE = "tb_treatment_start_date";

        // ec_mothermentor_followup_visit.
        public static final String CHILD_EID_ARRIVED_AT_FACILITY = "child_eid_arrived_at_facility";
        public static final String CHILD_EID_EXPECTED_FACILITY_VISIT_DATE =
                "child_eid_expected_facility_visit_date";
        public static final String CHILD_EID_FACILITY_ARRIVAL_DATE =
                "child_eid_facility_arrival_date";
        public static final String CHILD_EID_NON_ATTENDANCE_REASON =
                "child_eid_non_attendance_reason";
        public static final String CHILD_EID_NON_ATTENDANCE_REASON_OTHER =
                "child_eid_non_attendance_reason_other";
        public static final String CHILD_EID_TEST_RECOMMENDATION = "child_eid_test_recommendation";
        public static final String CHILD_EID_TEST_TYPE = "child_eid_test_type";
        public static final String CHILD_EID_HEI_REVIEW_TESTS = "child_eid_hei_review_tests";
        public static final String CLIENT_CHALLENGE_TYPES = "client_challenge_types";
        public static final String COMMENTS = "comments";
        public static final String EXPECTED_FACILITY_VISIT_DATE = "expected_facility_visit_date";
        public static final String FACILITY_RETURN_DATE = "facility_return_date";
        public static final String FOLLOW_UP_CATEGORY = "follow_up_category";
        public static final String FOLLOW_UP_OUTCOME = "follow_up_outcome";
        public static final String FOLLOW_UP_REASON = "follow_up_reason";
        public static final String FOLLOW_UP_STATUS = "follow_up_status";
        public static final String FOLLOW_UP_MOVED_AREA = "follow_up_moved_area";
        public static final String PARTNER_ARRIVED_AT_FACILITY = "partner_arrived_at_facility";
        public static final String PARTNER_EXPECTED_FACILITY_VISIT_DATE =
                "partner_expected_facility_visit_date";
        public static final String PARTNER_FACILITY_ARRIVAL_DATE = "partner_facility_arrival_date";
        public static final String PARTNER_NON_ATTENDANCE_REASON = "partner_non_attendance_reason";
        public static final String PARTNER_NON_ATTENDANCE_REASON_OTHER =
                "partner_non_attendance_reason_other";
        public static final String RETURNED_TO_FACILITY = "returned_to_facility";
        public static final String RETURNED_TO_TREATMENT = "returned_to_treatment";
        public static final String SERVICE_ACCESS_CHALLENGES = "service_access_challenges";
        public static final String SERVICE_INTERRUPTION_REASON = "service_interruption_reason";
        public static final String SERVICE_INTERRUPTION_REASON_OTHER =
                "service_interruption_reason_other";
        public static final String TAJA_SABABU_YA_HAJAPATIKANA = "taja_sababu_ya_hajapatikana";
        public static final String TAREHE_YA_MIADI = "tarehe_ya_miadi";

        // ec_mothermentor_visit.
        public static final String HAS_SAMPLE_BEEN_COLLECTED = "has_sample_been_collected";
        public static final String SAMPLE_CONTAINER_PROVIDED = "sample_container_provided";

        // ec_mothermentor_contact_visit.
        public static final String NAMBA_YA_MTEJA = "namba_ya_mteja";
        public static final String RELATIONSHIP_TO_INDEX_CLIENT = "relationship_to_index_client";
        public static final String SAMPLE_FOLLOW_UP_RESULTS = "sample_follow_up_results";

        // ec_mothermentor_household_enrolment.
        public static final String CONSENT = "consent";
        public static final String ENROLLMENT_DATE = "enrollment_date";
        public static final String ENTITY_TYPE = "entity_type";
        public static final String HOUSEHOLD_ID = "household_id";
        public static final String KAYA_STATUS = "kaya_status";
        public static final String KAYA_TAREHE_YA_KUFUNGWA = "kaya_tarehe_ya_kufungwa";
        public static final String KAYA_SABABU_YA_KUFUNGWA = "kaya_sababu_ya_kufungwa";
        public static final String KAYA_COUNTER_NYUMBA_IMEFUNGWA = "kaya_counter_nyumba_imefungwa";
        public static final String KAYA_COUNTER_NYINGINE = "kaya_counter_nyingine";
        public static final String KAYA_COUNTER_HAIJAPATIKANA = "kaya_counter_haijapatikana";

        // ec_mothermentor_mobilization.
        public static final String FACILITY_REFERRAL_OTHER = "facility_referral_other";
        public static final String FACILITY_REFERRAL_SERVICES = "facility_referral_services";
        public static final String MOBILIZATION_AREA = "mobilization_area";
        public static final String MOBILIZATION_TOPICS = "mobilization_topics";
        public static final String NUMBER_OF_IEC_MATERIALS_PROVIDED =
                "number_of_IEC_materials_provided";
        public static final String OTHER_MOBILIZATION_AREA = "other_mobilization_area";
        public static final String OTHER_POPULATION_TYPE = "other_population_type";
        public static final String POPULATION_TYPE = "population_type";
        public static final String REFERRED_FEMALE = "referred_female";
        public static final String REFERRED_MALE = "referred_male";
        public static final String REFERRED_TOTAL = "referred_total";

        // ec_mothermentor_enroll_it.
        public static final String DANGER_FLAG = "danger_flag";
        public static final String EXPECTED_RETURN_DATE = "expected_return_date";
        public static final String WEEKS_LOST = "weeks_lost";

        public static final String MAMA_PREVIOUS_BREASTFEEDING_STATUS = "mama_previous_breastfeeding_status";
        public static final String MAMA_PREVIOUS_WEANING_DATE = "mama_previous_weaning_date";
        public static final String MAMA_HEI_TEST_TYPE_CHOICE = "mama_hei_test_type_choice";
        public static final String MAMA_CHILD_PATH = "mama_child_path";

        // Mama routine child assessment and serial HEI test observations (#1142).
        public static final String MAMA_CHILD_STATUS = "mama_child_status";
        public static final String MAMA_BREASTFEEDING_STATUS = "mama_breastfeeding_status";
        public static final String MAMA_CHILD_UNDER_SIX_MONTHS = "mama_child_under_six_months";
        public static final String MAMA_CHILD_FEEDING_TYPE = "mama_child_feeding_type";
        public static final String OTHER_FOOD_CHILD_FEEDS = "other_food_child_feeds";
        public static final String OTHER_FOOD_CHILD_FEEDS_SPECIFY = "other_food_child_feeds_specify";
        public static final String MAMA_TAREHE_ACHA_KUNYONYESHA = "mama_tarehe_acha_kunyonyesha";
        public static final String MAMA_TAREHE_MTOTO_ALIFARIKI = "mama_tarehe_mtoto_alifariki";
        public static final String MAMA_HEI_TEST_DONE = "mama_hei_test_done";
        public static final String MAMA_HEI_TEST_TYPE = "mama_hei_test_type";
        public static final String MAMA_HEI_TEST_DATE = "mama_hei_test_date";
        public static final String MAMA_HEI_TEST_RESULT = "mama_hei_test_result";
        public static final String MAMA_HEI_SAMPLE_CHILD_ID = "mama_hei_sample_child_id";
        public static final String MAMA_HEI_TEST_RECEIVED_DATE = "mama_hei_test_received_date";
        public static final String HEI_CHANYA_IMETHIBITISHWA = "hei_chanya_imethibitishwa";
        public static final String MAMA_HEI_TEST_HISTORY = "mama_hei_test_history";
        public static final String MAMA_HEI_ASSESSMENT_DATE = "mama_hei_assessment_date";
        public static final String MAMA_HEI_DUE_TESTS = "mama_hei_due_tests";
        public static final String MAMA_HEI_DUE_TEST = "mama_hei_due_test";
        public static final String MAMA_HEI_DUE_DATE = "mama_hei_due_date";
        public static final String MAMA_CHILD_AGE_NOTE = "mama_child_age_note";
        public static final String MAMA_HEI_NEXT_TEST_NOTE = "mama_hei_next_test_note";
        public static final String HEI_TEST_WIKI6_RESULT = "hei_test_wiki6_result";
        public static final String HEI_TEST_WIKI6_DATE = "hei_test_wiki6_date";
        public static final String HEI_TEST_MIEZI9_RESULT = "hei_test_miezi9_result";
        public static final String HEI_TEST_MIEZI9_DATE = "hei_test_miezi9_date";
        public static final String HEI_TEST_MIEZI15_RESULT = "hei_test_miezi15_result";
        public static final String HEI_TEST_MIEZI15_DATE = "hei_test_miezi15_date";
        public static final String HEI_TEST_MIEZI18_RESULT = "hei_test_miezi18_result";
        public static final String HEI_TEST_MIEZI18_DATE = "hei_test_miezi18_date";

        // ec_mothermentor_enroll_child_eid.
        public static final String BREASTFEEDING_STATUS = "breastfeeding_status";
        public static final String CHILD_NAME = "child_name";
        public static final String CHILD_SEX = "child_sex";
        public static final String HEI_NUMBER = "hei_number";
        public static final String HEI_FOLLOW_UP_NUMBER = "hei_follow_up_number";
        public static final String HEI_REGISTERED = "hei_registered";
        public static final String LAST_TEST = "last_test";
        public static final String LAST_TEST_RESULTS_RETURNED = "last_test_results_returned";
        public static final String LAST_TEST_RESULT = "last_test_result";
        public static final String MOTHER_BASE_ENTITY_ID = "mother_base_entity_id";
        public static final String MOTHER_NAME = "mother_name";
        public static final String WEANING_DATE = "weaning_date";

        // ec_mothermentor_enroll_partner.
        public static final String HIV_DISCLOSURE = "hiv_disclosure";
        public static final String HIV_TESTED = "hiv_tested";
        public static final String MOTHER_CTC_NUMBER = "mother_ctc_number";
        public static final String ON_CTC = "on_ctc";
        public static final String OTHER_RELATIONSHIP = "other_relationship";
        public static final String PARTNER_CTC = "partner_ctc";
        public static final String PARTNER_DOB = "partner_dob";
        public static final String PARTNER_NAME = "partner_name";
        public static final String PARTNER_PHONE_NUMBER = "partner_phone_number";
        public static final String PARTNER_SEX = "partner_sex";
        public static final String RELATIONSHIP_TO_MOTHER = "relationship_to_mother";
        public static final String TEST_RESULT = "test_result";

        // Visit observations.
        public static final String ART_RETURN_DATE = "art_return_date";
        public static final String ATTENDANCE_TYPE = "attendance_type";
        public static final String MAMA_NOT_FOUND_REASON = "mama_not_found_reason";
        public static final String MAMA_SABABU_NYINGINE_TEXT = "mama_sababu_nyingine_text";
        public static final String MAMA_KITUO_KIPYA = "mama_kituo_kipya";
        // Optional area-transfer control; normalized into MAMA_KITUO_KIPYA before saving.
        public static final String MAMA_KITUO_ANACHOHAMIA = "mama_kituo_anachohamia";
        public static final String MAMA_ENROLLMENT_ID = "mama_enrollment_id";
        public static final String MAMA_ENROLLMENT_PREGNANCY_STATUS =
                "mama_enrollment_pregnancy_status";
        public static final String CHILD_EID_ENROLLED = "child_eid_enrolled";
        public static final String CHILD_FACILITY_DATE = "child_facility_date";
        public static final String CHILD_FOLLOWUP_TEST_STAGE = "child_followup_test_stage";
        public static final String CHILD_LINKING = "child_linking";
        public static final String CHILD_REACHED_FACILITY = "child_reached_facility";
        public static final String HOUSEHOLD_COUNSELLING_SCHEMA = "household_counselling_schema";
        public static final String COUNSELLED_CHILD_COUNT = "counselled_child_count";
        public static final String COUNSELLED_RELATIVE_COUNT = "counselled_relative_count";
        public static final String COUNSELLED_NEIGHBOUR_COUNT = "counselled_neighbour_count";
        public static final String COUNSELLED_OTHER_COUNT = "counselled_other_count";
        public static final String COUNSELLED_FEMALE = "counselled_female";
        public static final String COUNSELLED_MALE = "counselled_male";
        public static final String COUNSELLED_TOTAL = "counselled_total";
        public static final String EDUCATION_OTHER = "education_other";
        public static final String EDUCATION_PROVIDED = "education_provided";
        public static final String HAS_BEEN_LINKED_TO_IGA_GROUP = "has_been_linked_to_iga_group";
        public static final String HAS_BEEN_LINKED_TO_PSYCHOSOCIAL_SUPPORT_GROUP =
                "has_been_linked_to_psychosocial_support_group";
        public static final String HOUSEHOLD_FOLLOW_UP_SCHEMA = "household_follow_up_schema";
        public static final String HOUSEHOLD_VISIT_TYPE = "household_visit_type";
        public static final String HOUSEHOLD_FOLLOW_UP_STATUS = "household_follow_up_status";
        public static final String HOUSEHOLD_NOT_FOUND_REASON = "household_not_found_reason";
        public static final String HOUSEHOLD_NOT_FOUND_REASON_OTHER =
                "household_not_found_reason_other";
        public static final String HOUSEHOLD_ENROLLMENT_ID = "household_enrollment_id";
        public static final String HOUSEHOLD_MEMBERS_FOUND = "household_members_found";
        public static final String HOUSEHOLD_REFERRAL_GIVEN = "household_referral_given";
        public static final String HOUSEHOLD_REFERRAL_OTHER = "household_referral_other";
        public static final String HOUSEHOLD_REFERRAL_SERVICES = "household_referral_services";
        public static final String IIT_ENROLLED = "iit_enrolled";
        public static final String IIT_INTERRUPTION_OTHER = "iit_interruption_other";
        public static final String IIT_INTERRUPTION_REASON = "iit_interruption_reason";
        public static final String IIT_ENROLLMENT_ID = "iit_enrollment_id";
        public static final String IIT_EXPECTED_RETURN_DATE = "expected_return_date";
        public static final String IIT_MISSED_APPOINTMENT_DATE = "iit_tarehe_miadi_aliyokosa";
        public static final String IIT_FOLLOW_UP_SCHEMA = "iit_follow_up_schema";
        public static final String IIT_KITUO_KIPYA = "iit_kituo_kipya";
        public static final String IIT_NOT_FOUND_REASON = "iit_sababu_kutopatikana";
        public static final String IIT_NOT_FOUND_OTHER = "iit_sababu_nyingine";
        public static final String IIT_NOT_RETURNED_REASON = "iit_sababu_kutorudi";
        public static final String IIT_NOT_RETURNED_REASON_OTHER = "iit_sababu_kutorudi_other";
        public static final String IIT_RETURN_AGREEMENT = "iit_return_agreement";
        public static final String IIT_RETURN_STATE = "iit_return_state";
        public static final String IIT_STATUS = "iit_status";
        public static final String IIT_TAREHE_YA_KUFUNGWA = "iit_tarehe_ya_kufungwa";
        public static final String IIT_SABABU_YA_KUFUNGWA = "iit_sababu_ya_kufungwa";
        public static final String IIT_COUNTER_AMEKATAA = "iit_counter_amekataa";
        public static final String IIT_COUNTER_HAJARUDI = "iit_counter_hajarudi";
        public static final String IIT_COUNTER_AMESAFIRI = "iit_counter_amesafiri";
        public static final String IIT_COUNTER_NYINGINE = "iit_counter_nyingine";
        public static final String IIT_COUNTER_HAJAPATIKANA = "iit_counter_hajapatikana";
        public static final String IIT_MAMA_KINARA_LINK = "iit_mama_kinara_link";
        public static final String IIT_CASCADE_SOURCE_EPISODE = "iit_cascade_source_episode";
        public static final String IIT_TRACING_OUTCOME = "iit_tracing_outcome";
        public static final String IIT_TRACING_VISIT = "iit_tracing_visit";
        public static final String MOTHERMENTOR_REPORTING_VERSION =
                "mothermentor_reporting_version";
        public static final String NEW_PMTCT_ART_INITIATION = "new_pmtct_art_initiation";
        public static final String NEXT_APPOINTMENT_DATE = "next_appointment_date";
        public static final String OTHER = "other";
        public static final String OTHER_PURPOSE = "other_purpose";
        public static final String OTHER_REASONS_ART_NO_REASON = "other_reasons_art_no_reason";
        public static final String OTHER_TOPIC = "other_topic";
        public static final String PARTICIPANTS = "participants";
        public static final String PARTNER_ENROLLED = "partner_enrolled";
        public static final String PARTNER_FACILITY_DATE = "partner_facility_date";
        public static final String PARTNER_LINKING = "partner_linking";
        public static final String PARTNER_REACHED_FACILITY = "partner_reached_facility";
        public static final String PRIMARY_MOTHERMENTOR_CLIENT = "primary_mothermentor_client";
        public static final String PURPOSE_OF_VISIT = "purpose_of_visit";
        public static final String REFERRAL_GIVEN = "referral_given";
        public static final String REFERRAL_OTHER = "referral_other";
        public static final String RETURNED_TO_ART = "returned_to_art";
        public static final String TOPICS_BEING_PROVIDED = "topics_being_provided";
        public static final String TOPICS_TAUGHT = "topics_taught";
        public static final String TYPE_OF_REFERRAL_GIVEN = "type_of_referral_given";
        public static final String VISIT_ART_START_DATE = "visit_art_start_date";
        public static final String VISIT_PREGNANCY_STATUS = "visit_pregnancy_status";
        public static final String WAY_EDUCATION_PROVIDED = "way_education_provided";

        // Mother pregnancy outcome observations and native-form delivery inputs.
        public static final String MAMA_PREGNANCY_OUTCOME = "mama_pregnancy_outcome";
        public static final String MAMA_PREGNANCY_OUTCOME_OTHER = "mama_pregnancy_outcome_other";
        public static final String MAMA_TAREHE_KUJIFUNGUA = "mama_tarehe_kujifungua";
        public static final String MAMA_PREGNANCY_LOSS_DATE = "mama_pregnancy_loss_date";
        public static final String MAMA_ENROLLMENT_CHILD_DOB = "mama_enrollment_child_dob";
        public static final String MAMA_DELIVERY_DATE_INPUT = "mama_delivery_date_input";
        public static final String MAMA_PRETERM_DELIVERY_DATE_INPUT = "mama_preterm_delivery_date_input";
        public static final String MAMA_STILLBIRTH_DATE_INPUT = "mama_stillbirth_date_input";
        public static final String MAMA_ENROLLMENT_DELIVERY_DATE = "mama_enrollment_delivery_date";
        public static final String MAMA_CARRIED_DELIVERY = "mama_carried_delivery";
        public static final String MAMA_CARRIED_WEANING_DATE = "mama_carried_weaning_date";
        public static final String MAMA_FIRST_VISIT_ASSESSMENT = "mama_first_visit_assessment";
        public static final String MAMA_FIRST_ENROLLMENT_DELIVERY = "mama_first_enrollment_delivery";
        public static final String MAMA_BIRTH_TEST_REQUIRED = "mama_birth_test_required";
        public static final String MAMA_BIRTH_TEST_WORKFLOW = "mama_birth_test_workflow";
        public static final String MAMA_BIRTH_TEST_ANSWERED_DOB = "mama_birth_test_answered_dob";
        public static final String MAMA_BIRTH_TEST_DONE = "mama_birth_test_done";
        public static final String MAMA_BIRTH_TEST_DATE = "mama_birth_test_date";
        public static final String MAMA_BIRTH_TEST_RESULT = "mama_birth_test_result";
        public static final String MAMA_BIRTH_TEST_RECEIVED_DATE = "mama_birth_test_received_date";
        public static final String MAMA_BIRTH_TEST_CONFIRMED = "mama_birth_test_confirmed";
        public static final String MAMA_HEI_CONFIRMATORY_TEST_DONE = "mama_hei_confirmatory_test_done";
        public static final String MAMA_HEI_CONFIRMATORY_RESULT = "mama_hei_confirmatory_result";
        public static final String MAMA_BIRTH_TEST_CONFIRMATION_DONE = "mama_birth_test_confirmation_done";
        public static final String MAMA_BIRTH_TEST_CONFIRMATION_RESULT = "mama_birth_test_confirmation_result";

        // Shared visit and event columns.
        public static final String AGE = "age";
        public static final String EVENT_BASE_ENTITY_ID = "baseEntityId";
        public static final String EVENT_JSON = "json";
        public static final String EVENT_VERSION = "version";
        public static final String EVENT_VOIDED = "voided";
        public static final String DELETED_FORM_SUBMISSION_ID = "deleted_form_submission_id";
        public static final String EVENT_FORM_SUBMISSION_ID = "formSubmissionId";
        public static final String DOB_UNKNOWN = "dob_unknown";
        public static final String EVENT_DATE_TIMESTAMP = "eventDate";
        public static final String EVENT_TYPE = "eventType";
        public static final String FAMILY_HEAD_PHONE_NUMBER = "family_head_phone_number";
        public static final String ID = "id";
        public static final String MOTHERMENTOR_VISIT_DATE = "mothermentor_visit_date";
        public static final String OTHER_PHONE_NUMBER = "other_phone_number";
        public static final String PROCESSED = "processed";
        public static final String SERVICE_INTERRUPTION_DURATION_WEEKS =
                "service_interruption_duration_weeks";
        public static final String VISIT_DATE = "visit_date";
        public static final String VISIT_ID = "visit_id";
        public static final String VISIT_KEY = "visit_key";
        public static final String VISIT_TYPE = "visit_type";
        // Visit storage and profile projections.
        public static final String CREATED_AT = "created_at";
        public static final String FAMILY_HEAD_FIRST_NAME = "family_head_first_name";
        public static final String FAMILY_HEAD_LAST_NAME = "family_head_last_name";
        public static final String FAMILY_HEAD_MIDDLE_NAME = "family_head_middle_name";
        public static final String FORM_SUBMISSION_ID = "form_submission_id";
        public static final String HEALTH_FACILITY_CHALLENGES_DETAIL =
                "health_facility_challenges_detail";
        public static final String HUMAN_READABLE_DETAILS = "human_readable_details";
        public static final String JSON_DETAILS = "json_details";
        public static final String MOTHERMENTOR_CLIENT_ID = "mothermentor_client_id";
        public static final String MOTHERMENTOR_TEST_DATE = "mothermentor_test_date";
        public static final String PARENT_CODE = "parent_code";
        public static final String PARENT_VISIT_ID = "parent_visit_id";
        public static final String PCG_FIRST_NAME = "pcg_first_name";
        public static final String PCG_LAST_NAME = "pcg_last_name";
        public static final String PCG_MIDDLE_NAME = "pcg_middle_name";
        public static final String PCG_PHONE_NUMBER = "pcg_phone_number";
        public static final String PRE_PROCESSED = "pre_processed";
        public static final String PREPROCESSED_DETAILS = "preprocessed_details";
        public static final String PREPROCESSED_TYPE = "preprocessed_type";
        public static final String PRIMARY_CLIENT = "primary_client";
        public static final String REASON_CLIENT_NOT_FOUND = "reason_client_not_found";
        public static final String
                REASONS_FOR_NOT_RETURNING_TO_SERVICES_WHILE_NOT_FACING_CHALLENGES =
                        "reasons_for_not_returning_to_services_while_not_facing_challenges";
        public static final String RETURN_TO_TREATMENT_PROMPT = "return_to_treatment_prompt";
        public static final String UPDATED_AT = "updated_at";
        public static final String VISIT_DETAILS_ID = "visit_details_id";
        public static final String VISIT_GROUP = "visit_group";
        public static final String VISIT_JSON = "visit_json";
        public static final String VISIT_NUMBER = "visit_number";

        public static final String PARTNER_FOLLOW_UP_SCHEMA = "partner_follow_up_schema";
        public static final String PARTNER_LINKAGE_ID = "partner_linkage_id";
        public static final String MOTHER_PREGNANCY_EPISODE_ID = "mother_pregnancy_episode_id";
        public static final String PARTNER_MOTHER_PREGNANT = "partner_mother_pregnant";
        public static final String PARTNER_FOLLOW_UP_PHASE = "partner_follow_up_phase";
        public static final String PARTNER_TESTING_REFERRAL_GIVEN = "partner_testing_referral_given";
        public static final String PARTNER_NEXT_FOLLOW_UP_PHASE = "partner_next_follow_up_phase";
        public static final String PARTNER_FACILITY_AGREEMENT = "partner_facility_agreement";
        public static final String PARTNER_NOT_FOUND_REASON = "partner_not_found_reason";
        public static final String PARTNER_NOT_FOUND_REASON_OTHER = "partner_not_found_reason_other";
        public static final String PARTNER_TRANSFERRED_FACILITY = "partner_transferred_facility";
        public static final String PARTNER_FOLLOW_UP_END = "partner_follow_up_end";
        public static final String MWENZI_STATUS = "mwenzi_status";
        public static final String MWENZI_TAREHE_YA_KUFUNGWA = "mwenzi_tarehe_ya_kufungwa";
        public static final String MWENZI_SABABU_YA_KUFUNGWA = "mwenzi_sababu_ya_kufungwa";
        public static final String MWENZI_COUNTER_AMEKATAA = "mwenzi_counter_amekataa";
        public static final String MWENZI_COUNTER_HAJAHUDHURIA = "mwenzi_counter_hajahudhuria";
        public static final String MWENZI_COUNTER_AMESAFIRI = "mwenzi_counter_amesafiri";
        public static final String MWENZI_COUNTER_NYINGINE = "mwenzi_counter_nyingine";
        public static final String MWENZI_COUNTER_HAJAPATIKANA = "mwenzi_counter_hajapatikana";
        public static final String PARTNER_EDUCATION_PROVIDED = "partner_education_provided";
        public static final String PARTNER_EDUCATION_TOPICS = "partner_education_topics";
        public static final String CHILD_EID_FOLLOW_UP_SCHEMA = "child_eid_follow_up_schema";
        public static final String MTOTO_WEANING_CARRIED = "mtoto_weaning_carried";
        public static final String CHILD_EID_INLINE_SUBMISSION_ID = "child_eid_inline_hei_submission_id";
        public static final String CHILD_EID_INLINE_REVISION = "child_eid_inline_hei_revision";
        public static final String CHILD_EID_PARENT_SUBMISSION_ID = "child_eid_parent_visit_submission_id";
        public static final String CHILD_EID_SAMPLE_SUBMISSION_ID = "child_eid_sample_submission_id";
        public static final String CHILD_EID_RESULT_ENTRY = "child_eid_result_entry";
        public static final String MTOTO_CONFIRMATORY_TEST_DONE = "mtoto_confirmatory_test_done";
        public static final String MTOTO_MISSED_TEST = "mtoto_missed_test";
        public static final String MTOTO_MISSED_DUE = "mtoto_missed_due";
        public static final String MTOTO_RUFAA_STATE = "mtoto_rufaa_state";
        public static final String MTOTO_RUFAA_STATE_BEFORE = "mtoto_rufaa_state_before";
        public static final String MTOTO_RETURN_FLOW = "mtoto_return_flow";
        public static final String MTOTO_SABABU_KUTOFIKA = "mtoto_sababu_kutofika";
        public static final String MTOTO_SABABU_KUTOFIKA_OTHER = "mtoto_sababu_kutofika_other";
        public static final String MTOTO_SABABU_KUTOPIMWA = "mtoto_sababu_kutopimwa";
        public static final String MTOTO_SABABU_KUTOPIMWA_OTHER = "mtoto_sababu_kutopimwa_other";
        public static final String MTOTO_PENDING_TEST = "mtoto_pending_test";
        public static final String MTOTO_PENDING_TEST_DATE = "mtoto_pending_test_date";
        public static final String MTOTO_RESULT_RECEIVED_DATE = "mtoto_result_received_date";
        public static final String MTOTO_RESULT_RECEIVED = "mtoto_result_received";
        public static final String MTOTO_CONFIRMATION_RECEIVED = "mtoto_confirmation_received";
        public static final String MTOTO_CONFIRMATORY_RESULT = "mtoto_confirmatory_result";
        public static final String MTOTO_RECEIVED_RESULT = "mtoto_received_result";
        public static final String MTOTO_RETURN_RESULT_NOTE = "mtoto_return_result_note";
        public static final String MTOTO_RUFAA_TEST = "mtoto_rufaa_test";
        public static final String MTOTO_RUFAA_DUE = "mtoto_rufaa_due";
        public static final String MTOTO_REFERRAL_AGREEMENT = "mtoto_referral_agreement";
        public static final String MTOTO_COUNTER_AMEKATAA = "mtoto_counter_amekataa";
        public static final String MTOTO_COUNTER_HAJAFIKA = "mtoto_counter_hajafika";
        public static final String MTOTO_EID_STATUS = "mtoto_eid_status";
        public static final String MTOTO_EID_TAREHE_YA_KUFUNGWA = "mtoto_eid_tarehe_ya_kufungwa";
        public static final String MTOTO_EID_SABABU_YA_KUFUNGWA = "mtoto_eid_sababu_ya_kufungwa";
        public static final String MTOTO_EXIT_SOURCE = "mtoto_exit_source";
        public static final String MTOTO_KITUO_KIPYA = "mtoto_kituo_kipya";
        public static final String MTOTO_TAREHE_ALIFARIKI = "mtoto_tarehe_alifariki";
        public static final String MTOTO_TAREHE_KUFIKA = "mtoto_tarehe_kufika";
        public static final String MTOTO_SUPPRESSED_TESTS = "mtoto_suppressed_tests";
        public static final String MTOTO_CLOSED_FOLLOWUP_NOTE = "mtoto_closed_followup_note";
        public static final String MTOTO_COUNTER_NYINGINE = "mtoto_counter_nyingine";
        public static final String MTOTO_STATUS = "mtoto_status";
        public static final String MTOTO_TAREHE_YA_KUFUNGWA = "mtoto_tarehe_ya_kufungwa";
        public static final String MTOTO_ENROLLMENT_ID = "mtoto_enrollment_id";
        public static final String MTOTO_MOTHER_ENROLLMENT_ID = "mtoto_mother_enrollment_id";
        public static final String MTOTO_ENTRY_SOURCE = "mtoto_entry_source";
        public static final String MTOTO_ENTRY_TEST = "mtoto_entry_test";
        public static final String MTOTO_ENTRY_RESULT = "mtoto_entry_result";
        public static final String MTOTO_ENTRY_TEST_DATE = "mtoto_entry_test_date";
        public static final String MTOTO_CAREGIVER_NAME = "mtoto_caregiver_name";
        public static final String MTOTO_CAREGIVER_RELATIONSHIP = "mtoto_caregiver_relationship";
        public static final String MTOTO_CAREGIVER_PHONE = "mtoto_caregiver_phone";
        public static final String MTOTO_IS_CLOSED = "mtoto_is_closed";
        public static final String MTOTO_VISIT_COUNT = "mtoto_visit_count";
        public static final String MOTHER_ENTITY_ID = "mother_entity_id";
        public static final String MTOTO_NOT_FOUND_REASON = "mtoto_not_found_reason";
        public static final String MTOTO_NEW_FACILITY = "mtoto_new_facility";
        public static final String MTOTO_NOT_FOUND_REASON_OTHER = "mtoto_not_found_reason_other";
        public static final String MTOTO_MOVED_AREA_FACILITY = "mtoto_moved_area_facility";
        public static final String MTOTO_ALIVE_NOTE = "mtoto_alive_note";
        public static final String CHILD_EID_FINAL_HIV_TEST_DONE = "child_eid_final_hiv_test_done";
        public static final String CHILD_EID_FINAL_HIV_RESULT = "child_eid_final_hiv_result";
        public static final String CHILD_EID_FINAL_HIV_TEST_DATE = "child_eid_final_hiv_test_date";
        public static final String PARTNER_HIV_TESTED = "partner_hiv_tested";
        public static final String PARTNER_HIV_RESULT = "partner_hiv_result";
        public static final String PARTNER_HIV_NOT_TESTED_REASON = "partner_hiv_not_tested_reason";
        public static final String PARTNER_HIV_NOT_TESTED_REASON_OTHER = "partner_hiv_not_tested_reason_other";
        public static final String PARTNER_SYPHILIS_TESTED = "partner_syphilis_tested";
        public static final String PARTNER_SYPHILIS_RESULT = "partner_syphilis_result";
        public static final String PARTNER_SYPHILIS_NOT_TESTED_REASON = "partner_syphilis_not_tested_reason";
        public static final String PARTNER_SYPHILIS_NOT_TESTED_REASON_OTHER = "partner_syphilis_not_tested_reason_other";
        public static final String PARTNER_HEPATITIS_B_TESTED = "partner_hepatitis_b_tested";
        public static final String PARTNER_HEPATITIS_B_RESULT = "partner_hepatitis_b_result";
        public static final String PARTNER_HEPATITIS_B_NOT_TESTED_REASON = "partner_hepatitis_b_not_tested_reason";
        public static final String PARTNER_HEPATITIS_B_NOT_TESTED_REASON_OTHER = "partner_hepatitis_b_not_tested_reason_other";
    }
}
