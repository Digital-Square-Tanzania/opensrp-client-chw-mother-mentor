# Changelog

Notable changes to the Mother Mentor Android library are recorded here.
Versions below are Maven snapshot coordinates; `VERSION_CODE` is the library's
Android version code.

## Unreleased

The Mother Mentor re-test batch uses `1.0.5-SNAPSHOT` (code 86).
[UCSW-434](https://multica.ai/ucs-workspace/issues/UCSW-434)

### Changed

- Remove the redundant HEI format note when the mother's CTC number is known.
  [CHW #1285](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1285)
- Show blue ART linkage advice after a positive child confirmation in Mama
  Kadi and Mtoto EID, including standalone results.
  [CHW #1289](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1289)
- Use child-specific breastfeeding wording in English and Kiswahili.
  [CHW #1290](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1290)

- Show a blue follow-up prompt directly below a pending child HIV test or
  confirmation result in Mama Kadi and Mtoto EID, in English and Kiswahili.
  Define Mama Kadi's birth and routine screening prompts as native blue tick
  notes in both localized form assets.
  [CHW #1288](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1288)

### Fixed

- Save and show a standalone confirmed Positive Child EID result with its
  own recorded date, alongside the earlier Pending History entry.
  [CHW #1289](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1289)

- Restore the ART visibility rules after native Save so reopening the Child
  EID HEI section shows only the applicable question and advice. Preserve the
  selected ART and confirmation answers. [CHW #1287](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1287)

- Show the blue ART advice prompt after a positive Mama Kadi child test and an
  ART No answer at birth, six weeks, nine months, three months after weaning,
  and 18 months. Use the caregiver wording in English and Kiswahili.
  [CHW #1286](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1286)
- Show the same blue ART advice prompt in Mtoto EID when the child has a
  positive screening result and the caregiver answers ART No.
  [CHW #1287](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1287)

## 1.0.1-SNAPSHOT — 2026-12-05

Release the verified Mother Mentor UAT fixes with version code 82. Earlier
candidate coordinates below document the builds used during verification.

### Added

- Require and retain the date of death in Mama Kadi, Mama IIT, Mtoto EID and
  Mwenzi visits. Validate the date against birth, enrolment, and the visit day.
  [CHW #1278](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1278)
- Choose the optional HEI format from the required maternal CTC answer in
  direct Mtoto EID enrollment.
  [CHW #1277](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1277)
- Record the ART answer per child after a first positive HIV screening and
  follow up a No answer on later visits until Yes.
  [CHW #1280](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1280)

### Changed

- Read accepted standalone Negative Child EID screening results from saved
  enrollment episodes for History. Set the recovery coordinate to
  `1.0.0-UCSW-429-BETA16-SNAPSHOT` (code 81).
  [CHW #1281](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1281)
- Keep older unscoped household strikes outside the active episode when their
  recorded visit day predates enrollment.
  [UCSW-429](https://multica.ai/ucs-workspace/issues/UCSW-429) · [CHW #1279](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1279)
- Set the recovery coordinate to `1.0.0-UCSW-429-BETA14-SNAPSHOT` (code 80).
- Close qualifying uninterrupted strike runs after three calendar months.
  [CHW #1279](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1279)
- Remove facility receipt date entry and late-result reminders while keeping
  pending results actionable and preserving stored dates.
  [CHW #1281](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1281)
- Set the batch coordinate to `1.0.0-UCSW-423-UAT-SNAPSHOT` (version code 79).
  [UCSW-423](https://multica.ai/ucs-workspace/issues/UCSW-423)

## 1.0.0-SNAPSHOT — 2026-12-04

### Changed

- Release the merged Mother Mentor workflow and All Clients corrections as
  `1.0.0-SNAPSHOT` (version code 78) for CHW Core integration.

## 0.1.77-UCSW-414-TODO-BATCH-SNAPSHOT — 2026-12-04

### Fixed

- Exclude a closed Partner from Mama Kinara All Clients classification when a finalized closure arrives before the enrollment summary update. [CHW #1276](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1276)

## 0.1.76-UCSW-414-TODO-BATCH-SNAPSHOT — 2026-12-04

### Changed

- Resolve the current Mother Mentor enrollment for All Clients by client ID, including when the client has another module's enrollment. [CHW #1276](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1276)

## 0.1.75-UCSW-414-TODO-BATCH-SNAPSHOT — 2026-12-04

### Changed

- Show “Aina za vyakula au vinywaji vingine anavyopewa mtoto” in the Kiswahili Mama Kadi child visit form and Visit History. [CHW #1269](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1269)

## 0.1.74-UCSW-414-TODO-BATCH-SNAPSHOT — 2026-12-03

### Added

- Record breast milk only or other feeds for each breastfeeding child under six
  months at a Mama Kadi visit. Show the saved answers in visit history.
  [CHW #1269](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1269)

### Fixed

- Decline repeat Mama Kinara and Mama IIT enrollments while the matching episode is open. Keep prior closed-episode history when a new enrollment is recorded. [CHW #1270](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1270)
- Rebuild Mama Kinara episodes from both enrollment encounter spellings. Keep visits saved with a legacy episode ID within the matching enrollment dates so earlier visits stay in History and the new episode starts with its own state. [CHW #1270](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1270)
- Preserve this boundary when an undated legacy episode has a retained baseline and its original enrollment event is missing. [CHW #1270](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1270)
- Use the wizard submission time to order same-day episodes so that an earlier confirmed Mama IIT closure cannot close a new PMTCT card. [CHW #1270](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1270)
- Preserve the offset in saved Mama IIT follow-ups and recover the original occurrence time when a legacy visit was shifted during replay. [CHW #1270](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1270)
- Save the moved area separately from the transfer facility in Mama IIT, Mtoto EID and Mwenzi follow-up, including the Mwenzi arrival form. Preserve existing facility observations in history. [CHW #1273](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1273)

## 0.1.69-UCSW-149-HEI-BREASTFEEDING-SNAPSHOT — 2026-11-25

### Fixed

- Use the same breastfeeding questions and answers on both Mtoto EID enrolment routes. [CHW #1252](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1252)

## 0.1.68-UCSW-147-CONFIRMATION-RESULT-SNAPSHOT — 2026-11-25

### Fixed

- Resolve the documented confirmation sample date from the saved attendance
  event and use it when recording the result. [CHW #1248](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1248)

## 0.1.67-UCSW-148-CHILD-SEX-CAPTIONS-SNAPSHOT — 2026-11-25

### Fixed

- Use the approved child-sex captions in Mama Kadi and direct HEI enrolment
  and follow-up while preserving saved values. [CHW #1247](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1247)

## 0.1.66-UCSW-146-POST-WEANING-CUTOFF-SNAPSHOT — 2026-11-25

### Fixed

- Show one post-weaning test label in both languages and schedule it three
  calendar months after weaning when the child stopped breastfeeding after
  nine months of age and the calculated due date falls before the 18-month
  birthday. [CHW #1246](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1246)

## 0.1.65-UCSW-140-MTOTO-EID-DUE-TEST-SNAPSHOT — 2026-11-25

### Fixed

- Keep the Mtoto EID due-test display blank when breastfeeding has stopped and
  the weaning date is missing. Show the calculated result as soon as a date is
  entered or carried forward. [CHW #1245](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1245)

## 0.1.64-UCSW-139-MWENZI-EXIT-ALIGNMENT-SNAPSHOT — 2026-11-25

### Fixed

- Record found and not-found outcomes on open post-acceptance Mwenzi visits. Apply existing confirmations and household death projection. Use the Travel or Other closure when its streak reaches three, with lost to follow-up for mixed not-found exits. [CHW #1242](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1242)

## 0.1.62-UCSW-142-WEANING-DATE-RECONCILED-SNAPSHOT — 2026-11-25

### Fixed

- Carry the recorded Mtoto EID weaning date into later HEI forms and use it
  to calculate the due test. Preserve the original visit date when correcting
  the recording visit. [CHW #1241](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1241)

## 0.1.61-UCSW-151-MWENZI-DEATH-SNAPSHOT — 2026-11-25

### Fixed

- Recognize finalized Mwenzi tracing deaths in the current and legacy workflow
  schemas so the app can record the death on the linked household member.
  [CHW #1238](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1238)

## 0.1.57-UCSW-131-THIRD-EVENT-SAVE-CONFIRMATION-SNAPSHOT — 2026-11-24

### Fixed

- Expose the current Kaya and Mwenzi closure projections to the Save screen, and finalize confirmed third-event Kaya closures on Save. Classify the consecutive-event exits in all four follow-up workflows. [CHW #1240](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1240)

## 0.1.56-UCSW-130-HIDE-DEVELOPER-NOTES-SNAPSHOT — 2026-11-24

### Fixed

- Remove developer guidance and visible strike counts from Mother Mentor follow-up forms and statuses. Keep follow-up outcomes and HEI test scheduling. [CHW #1239](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1239)

## 0.1.55-UCSW-129-HOUSEHOLD-DEATH-STATUS-SNAPSHOT — 2026-11-24

### Fixed

- Finalize saved death visits and identify the affected person in maternal, Mama IIT, partner, and Mtoto EID follow-ups. [CHW #1238](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1238)

## 0.1.54-UCSW-127-19-MONTH-CUTOFF-SNAPSHOT — 2026-11-24

### Fixed

- Provide a shared inclusive 19-month cutoff for Mama Kinara enrollment and Mtoto EID linking, with English and Kiswahili save feedback. [CHW #1236](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1236)

## 0.1.53-UCSW-92-ENTRY-INTEGRATION-SNAPSHOT — 2026-11-22

### Fixed

- Handle an unavailable enrollment database at Mother Mentor service visit entry and preserve saved visit context when editing. Keep the first-visit delivery assessment for both feeding choices (UCSW-91 and UCSW-92).

## 0.1.51-UCSW-92-LOCAL-SNAPSHOT — 2026-11-22

### Fixed

- Show the first-visit delivery assessment and save the baby count for clients enrolled as Not pregnant and Breastfeeding. Retain the breastfeeding enrollment status and use the count to reopen the matching child sections (UCSW-92).

## 0.1.50-SNAPSHOT — 2026-11-22

### Fixed

- Show Delivered and the enrollment delivery date on the first New or Return (Found) visit after Not pregnant enrollment. Save the editable baby count and use it to open the corresponding child sections (UCSW-92).

## 0.1.49-SNAPSHOT — 2026-11-22

### Added

- Ask about each awaited HEI test result during Mama Kadi follow-up. Save the result and receipt date against the original sample and keep asking on later visits while the result is still pending. [CHW #1209](https://github.com/Digital-Square-Tanzania/opensrp-client-chw/issues/1209)

## 0.1.31-SNAPSHOT — 2026-11-18

### Added

- Record Child EID results from the profile and link them to the original sample and follow-up visit (CHW #1196).
- Enroll eligible children directly in Child EID follow-up and record caregiver and test history (CHW #1199).

### Changed

- Ask separately about confirmatory testing and its result, with distinct closure outcomes (CHW #1197).
- Offer Never breastfed where the child's feeding history allows it (CHW #1198).
- Capture when results are received and flag overdue Child EID results (CHW #1194, #1195).

### Fixed

- Show one last-test question in direct Child EID enrollment, keep untouched HEI numbers blank, and offer the number during a later visit when the child is found alive (CHW #1199).

## 0.1.30-SNAPSHOT — 2026-11-11

### Fixed

- Keep closed Mama Kinara clients visible in the main register through the day they exit (Mother Mentor #81).

## 0.1.29-SNAPSHOT — 2026-11-11

### Fixed

- Keep previously recorded delivery and breastfeeding dates visible in the native Mama Kinara follow-up form when the mother is found (CHW #1177).
- Finalize terminal visits on save and list Kaya closures so their same-day undo is accessible (CHW #1179).

## 0.1.28-SNAPSHOT — 2026-11-11

### Fixed

- Save Mama Kinara visit attendance once (CHW #1176).
- Carry forward the recorded pregnancy outcome, breastfeeding status, and dates on follow-up visits (CHW #1177).
- Close Kaya when the last active enrolled mother or child exits and allow undo on the same day (CHW #1179).

## 0.1.27-SNAPSHOT — 2026-11-11

### Changed

- Remove the separate age, referral status, and last test lines from the Child EID profile (CHW #1183).

## 0.1.26-SNAPSHOT — 2026-11-11

### Changed

- Use day-month-year dates in Mother Mentor screens (CHW #1175).
- Use Dhumuni la Hudhurio for the Swahili Kaya visit purpose (CHW #1178).

### Fixed

- Remove the explanatory notes under the Mama Kinara delivery date (CHW #1174).
- Remove the transfer closure note from the Mama IIT tracing form (CHW #1181).

## 0.1.25-SNAPSHOT — 2026-11-08

### Fixed

- Use the exact 18-month anniversary for Kaya enrollment eligibility when
  the enrolled mother is not pregnant (CHW #1129).
- Show completed live deliveries with the saved breastfeeding status in the
  Mama Kinara register and its breastfeeding filter (CHW #1137).

### Changed

- Increment the library to `0.1.25-SNAPSHOT` / Android code 26.

## 0.1.24-SNAPSHOT — 2026-11-08

### Added

- Resume Child EID follow-up at attendance, result receipt, or confirmation.
  Store dated results in shared HEI history and show the same flow in English
  and Swahili (CHW #1155).
- Finalize Child EID exits and three-strike counters per enrollment. Keep history,
  preserve the linked Mama and household outcomes, and allow later missed tests
  to trigger a new episode after three strikes (CHW #1156).

### Changed

- Increment the library to `0.1.24-SNAPSHOT` / Android code 25.

## 0.1.23-SNAPSHOT — 2026-11-06

### Fixed

- Include the cursor ID in Child EID register results so opening the follow-up
  register and enrolling a Mama IIT client no longer crashes (#62).

### Changed

- Increment the library to `0.1.23-SNAPSHOT` / Android code 24.

## 0.1.22-SNAPSHOT — 2026-11-06

### Added

- Add the standalone Mama IIT register and bilingual tracing checklist, including
  missed appointment details and active and closed case history (CHW #1160).
- Record first contact agreements and subsequent facility returns separately, and
  replay saved visits and synchronized corrections (CHW #1161).
- Apply the nine Mama IIT exit rules, including linked Mama Kinara card closure
  where applicable, while preserving earlier enrollment history (CHW #1162).

### Changed

- Increment the library to `0.1.22-SNAPSHOT` / Android code 23.

## 0.1.21-SNAPSHOT — 2026-11-06

### Added

- Add one bilingual Child EID HEI action for shared breastfeeding, calendar-based
  sampling eligibility and first-referral agreement/refusal (#1147). Keep pending
  result review separate from taking a new sample and retain existing return questions.
- Replay first-referral stage, due date and refusal counts from canonical visits in
  the current enrollment, preserving unknown legacy projections and edit history.
- Validate manual/daily Child EID completion with the registered child and clinical
  history before the visit; share valid child breastfeeding updates with Mama visits.

### Changed

- Replace new Child EID tracing visits with nested found/alive and not-found reason
  branches in English and Swahili, including birth/service-date validation and
  inactive-answer clearing (CHW #1146).
- Keep Comments available throughout and reveal one HEI section only after a saved,
  valid found-and-alive status; preserve schema1/2 draft forms and requirements.

- Increment the library to `0.1.21-SNAPSHOT` / Android code 22.

## 0.1.20-SNAPSHOT — 2026-11-05

### Added

- Plan automatic Child EID enrollment only after a finalized Mama visit records an
  eligible missed test more than 14 days after its due date, linking one existing
  registered child by its explicit mother relationship and matching birth date (#1145).
- Keep clinical test history across child tracing episodes while isolating current
  mother closure evidence; expose library-owned register/card queries and an explicit
  database-66 metadata migration without resetting existing referral progress.
- Preserve the source event timestamp and service day in idempotent enrollment
  events, and retry their stored payload when projection processing is interrupted.
- Add bilingual Child EID list rows and profile details for missed tests, referral
  state, full HEI identity, age and closed-history access (#1145).

### Changed

- Increment the library to `0.1.20-SNAPSHOT` / Android code 21.

## 0.1.19-SNAPSHOT — 2026-11-05

### Changed

- Use one routine Mother visit schema for entry, editing, history, and completion.
- Capture pregnancy outcomes, child assessments and HEI results, and card closure
  from the same workflow while preserving enrollment and service-date evidence.
- Increment the library to `0.1.19-SNAPSHOT` / Android code 20.

### Changed

- Rephrase partner facility attendance labels in English and Swahili, including
  history labels, and remove first-visit qualifiers from the attendance questions.
  Retain the Swahili attendance form title, "Mahudhurio kituoni" (CHW #1128).

## 0.1.17-SNAPSHOT — 2026-11-05

### Changed

- Offer three household visit purposes, require an explanation for Other, and
  display legacy choices without rewriting recorded answers (CHW #1131).
- Increment the library to `0.1.17-SNAPSHOT` / Android code 18.

## 0.1.16-SNAPSHOT — 2026-11-05

### Changed

- Capture household counselling participants by role and calculate the total (CHW #1133).
- Keep the original counselling form for existing drafts and retain aggregate history.
- Use Mwenzi in Mother Mentor Swahili labels, including historical answers.
- Increment the library to `0.1.16-SNAPSHOT` / Android code 17.

## 0.1.15-SNAPSHOT — 2026-11-04

### Changed

- Require an actively enrolled, eligible Mama Kinara mother before household enrollment, using the same PMTCT window as mother enrollment (CHW #1129).
- Increment the library to `0.1.15-SNAPSHOT` / Android code 16 for the shared eligibility API.

## 0.1.14-SNAPSHOT — 2026-11-04

### Added

- Add the mother visit pregnancy outcome branches in English and Swahili, including
  strict delivery/loss dates, immutable enrollment context, and branch clearing.
- Rebuild current delivery date, child DOB and pregnancy status from finalized
  visit evidence through an explicit database-63 migration API; retain raw history.
- Refresh routine mother evidence on source replay and rebuild delivery projections
  after finalized insert, completion, correction, deletion and enrollment processing.
- Add the mother's child-status, breastfeeding and serial HEI-test questions to
  the existing routine-visit action in English and Swahili (#1142).
- Calculate calendar-based due stages, retain pending/unconfirmed results, and
  rebuild the current enrollment's child state from finalized visit history.
- Read dated results from an unambiguously linked existing Child EID client;
  automatic enrollment and grace-period classification remain outside this change.
- Expose explicit database-64/fresh-schema migration and native wizard adapters
  for the host app. This change depends on Mother visit Parts 1 and 2.
- Close household follow-up after confirmed relocation or consecutive unsuccessful
  visits, rebuilding the current enrollment's counters from finalized visit evidence.
- Provide localized closure confirmation, reasons, dates and active/closed register
  queries while retaining earlier visit history and resetting a new enrollment.
- Retain explicit Mother/child death closures projected by the Mother workflow
  without manufacturing household visits or overwriting its own visit counters.
- Close partner follow-up on success, death, relocation or the agreed consecutive-visit
  thresholds, preserving history and storing the closure reason, date and counters.
- Confirm death and relocation closures before submission in English and Swahili
  (CHW #1127).
- Prepare library `0.1.14-SNAPSHOT` / Android code 15 for the new closure contract.
- Close the current mother enrollment after a validated exit, rebuilding its reason,
  service date and consecutive Not found/Other counter from finalized visit history.
- Provide English and Swahili confirmation and closed-card messages, a Closed
  register filter and history-safe identity lookup, retaining earlier visits.
- Show child age in the mother register metadata when a valid child date of birth
  is available, and normalize legacy pregnancy-status display aliases.

### Fixed

- Allow a partner who did not attend the facility to complete follow-up with only
  the attendance answer and optional comments. Ask education after confirmed
  attendance, and require a valid date before advancing to tests. Preserve original
  education observations when editing a historical non-attendance visit that
  remains non-attendance (CHW #1126).

### Changed

- Capture household follow-up status and missing-household reasons; show service actions only for new or found visits and keep comments optional. (CHW #1130).
- Place optional partner tracing comments last in the English and Swahili
  follow-up status forms, after the selected agreement or missing-person reason.
  Keep the separate comments action for facility-attendance visits (CHW #1125).
- Reorganize mother service visit entry in English and Swahili: show attendance
  and optional comments first, then show services for a new or found client.
- Capture the four nested reasons when a returning mother is not found and clear
  inapplicable answers.
- Ask new-client ART initiation in group linkage while preserving the original
  field codes, previous-initiation rule, and read-only returning attendance.
- Provide enrollment-scoped, deduplicated mother visit context and clinical-day
  history for subsequent mother workflow sections.

## 0.1.13-SNAPSHOT — 2026-10-30

### Changed

- Increment the library version name from `0.1.12-SNAPSHOT` to `0.1.13-SNAPSHOT`
  and Android version code from 13 to 14.
- Own the Mother Mentor register, follow-up and linkage layouts, icons, colors,
  menu identifiers, and English/Swahili workflow strings in the library.
- Use the existing library household enrollment forms and consent relevance rule
  without app-level duplicates. Form fields and effective resource values are
  unchanged.

## 0.1.12-SNAPSHOT — 2026-10-29

### Changed

- Increment the library version name from `0.1.11-SNAPSHOT` to `0.1.12-SNAPSHOT`
  and Android version code from 12 to 13.

### Fixed

- Ask whether Child EID enrollment test results have returned before collecting
  positive or negative results in English and Swahili (CHW issue #1116).

## 0.1.11-SNAPSHOT — 2026-10-28

### Changed

- Increment the library version name from `0.1.10-SNAPSHOT` to `0.1.11-SNAPSHOT`
  and Android version code from 11 to 12.

### Fixed

- Restrict Child EID test choices to eligible ages and recorded weaning dates,
  retain catch-up tests, offer Not applicable before any test is due, and prevent
  saved drafts from restoring future stages (CHW issue #1111).

- Recognize finalized deceased outcomes for mothers, IIT clients, partners and
  Child EID clients, retain death status across later imports, and close only the
  deceased client’s enrollments through the normal death-event workflow.
- Separate partner tracing from the later facility-attendance visit, capture HIV,
  syphilis and hepatitis B testing outcomes or non-testing reasons, and retain
  optional comments in English and Swahili (CHW issue #1107).
- End completed partner follow-up after the local service day while retaining
  history and allowing later linkage; permanently exclude deceased partners.
- Capture identified partner education and final 18-month Child EID HIV results
  for the monthly report's previously unavailable data sources.

- Display Mother Mentor session details in the selected app language, including
  Swahili titles, field labels and coded options (CHW issue #1114).

- Capture Child EID birth order from 1 to 20 and generate HEI identifiers in the
  format `RR-CC-FFFF-XXXXXX-C01`, using the linked mother's CTC ID and a two-digit
  birth-order suffix (CHW issue #1109).
- Correct the Swahili partner HIV-disclosure question to use "anajua" instead of
  "amejua" (CHW issue #1108).
- Prevent mobilization referrals from exceeding the total number of people
  reached and educated in English and Swahili forms (CHW issue #1115).

## 0.1.10-SNAPSHOT — 2026-10-26

### Changed

- Increment the library version name from `0.1.9-SNAPSHOT` to `0.1.10-SNAPSHOT`
  and Android version code from 10 to 11.

### Fixed

- Show infant ages in completed months and newborn ages in days in English and
  Swahili. Omit the profile age when the date of birth is missing, invalid, or in
  the future (CHW issue #1095).
- Prevent duplicate completed Child EID follow-ups on the same local calendar
  day, using the recorded service date. Exclude drafts and incomplete visits,
  and allow another follow-up on the next day (CHW issue #1096).
- Detect completed household service and partner follow-up visits by the local
  service day, excluding pending or incomplete records (CHW issues #1089, #1090).
- Allow optional comments in Mother Mentor and household service visits
  (CHW issues #1091, #1092).
- Generate Child EID follow-up numbers from the linked mother’s CTC identifier
  and preserve that maternal context when selecting a child (CHW issue #1094).

## 0.1.9-SNAPSHOT — 2026-10-24

### Changed

- Increment the library version name from `0.1.8-SNAPSHOT` to `0.1.9-SNAPSHOT`
  and Android version code from 9 to 10.

### Fixed

- Keep saved or cancelled enrollment forms closed when switching between English
  and Swahili or restoring the register activity. Preserve enrollment details and
  allow new enrollment requests to open normally.

## 0.1.8-SNAPSHOT — 2026-10-24

### Changed

- Increment the library version name from `0.1.7-SNAPSHOT` to `0.1.8-SNAPSHOT`
  and Android version code from 8 to 9 for the merged group-history and Repeat
  attendance fixes.

### Added

- Prepopulate each group-linkage answer as already in the group when an earlier
  Mother Mentor service visit records psychosocial or IGA group linkage. Preserve
  saved visit answers and exclude the current or later visits when editing.

### Fixed

- Make repeat attendance read-only in subsequent Mother Mentor service visits,
  including when reopening a saved repeat visit, in English and Swahili.

## 0.1.7-SNAPSHOT — 2026-10-23

### Changed

- Increment the library version code from 7 to 8 and version name from
  `0.1.6-SNAPSHOT` to `0.1.7-SNAPSHOT` for the merged Mother Mentor fixes.

### Fixed

- Keep the profile pencil available for referrals even without a phone number.
  Open the call/referral menu, disable calling when no number is recorded, and
  reuse the menu with current member details across refreshes (CHW issue #1052).
- Translate the six Mother Mentor service-visit action headings into Swahili
  while retaining the English labels. Keep attendance-based action visibility
  working with localized headings (CHW issue #1048).

## 0.1.6-SNAPSHOT — 2026-10-23

### Added

- Add a primary-client register DAO for current pregnancy/breastfeeding status,
  completed Mother Mentor service-visit totals, name/CTC search, category filters,
  and deterministic pagination. Latest valid clinical service status falls back
  to enrollment when unavailable; drafts and other service types are excluded.
- Add 22dp Mama Kinara bottom-navigation icons matching the supplied mock for clients,
  households, follow-up, and community activities.

### Changed

- Increment the library version code to 7 and version name to `0.1.6-SNAPSHOT`.

### Fixed
- Keep the linked mother's name and CTC number read-only in partner details and
  the mother's name read-only in Child EID details in English and Swahili. These
  display-only fields no longer require manual entry when legacy data is missing.

- Display the recorded enrollment CTC ID in the client profile in English and
  Swahili, and hide the CTC row when no number is recorded.

- Remove “Lost to follow-up” / “Amepotea” from the attendance form's follow-up
  status choices in English and Swahili.

- Separate pregnancy and breastfeeding questions during Mother Mentor enrollment
  in English and Swahili. Ask breastfeeding status only for mothers who are not
  pregnant, while retaining the existing stored status codes for service visits.

- Allow partner enrollment to continue without a CTC number when the partner is
  enrolled in CTC services, while retaining format validation for entered numbers
  in English and Swahili.

- Rename the community activity form to “Community activities” in English and
  “Shughuli za Kijamii” in Swahili.

- Remove the redundant relationship-to-mother questions from partner enrollment
  in English and Swahili, retaining mother linkage and the HIV questions.
- Show the last HIV result only when prior testing is reported in both languages.


## 0.1.5-SNAPSHOT — 2026-10-20

### Fixed

- Use “mwenza” in Swahili partner enrollment, facility attendance, expected visit
  date, and household counselling labels.

### Changed

- Increment `VERSION_NAME` from `0.1.4-SNAPSHOT` to `0.1.5-SNAPSHOT` and
  `VERSION_CODE` from 5 to 6, and update the README dependency coordinate.

## 0.1.4-SNAPSHOT — 2026-10-20

### Added

- Automatically populate service-visit attendance as New or Repeat using the
  client's saved Mother Mentor service history, including visits awaiting local
  processing. Preserve attendance answers when reopening or editing a visit.
- Ask about new PMTCT ART initiation only when initiation was not already recorded
  at enrollment or a previous service visit. Keep the prior-initiation snapshot
  when editing and align English/Swahili form relevance and visit completion.

### Fixed

- Replace incorrect TB/leprosy references in Swahili Mother Mentor labels with
  Mama Kinara terminology, while retaining the tuberculosis education topic.
- Align Swahili visit, service history, caregiver, contact, and session labels
  with their English counterparts and add the five missing service translations.
- Correct English follow-up, navigation, contraindication, positive-result, and
  household counselling labels, and avoid repeating the call action in Swahili.

### Changed

- Increment `VERSION_NAME` from `0.1.3-SNAPSHOT` to `0.1.4-SNAPSHOT` and
  `VERSION_CODE` from 4 to 5.
- Update the README dependency coordinate to the new library version.

## 0.1.3-SNAPSHOT — 2026-10-19

### Changed

- Increment `VERSION_CODE` from 3 to 4 for the coordinated Mother Mentor, CHW Core,
  and CHW app release.
- Document the library changes included in the reporting workflows PR and update
  the README dependency coordinate.

### Removed

- Remove the unused `MotherMentorTbInvestigationActionHelper`,
  `MotherMentorPhysicalExamActionHelper`, `MotherMentorHtsActionHelper`, and
  `MotherMentorMedicalHistoryActionHelper`.
- Remove the TB-dependent sample-collection helper and its legacy action wiring.
- Remove the English and Swahili TB-investigation and sample-collection forms,
  their rules, and the orphaned physical-exam, HTS, and medical-history rules.
  Remove the associated form constants and action labels. Active Mother Mentor
  service, household, partner, Child EID, and IIT actions are unchanged.

### Integration

- CHW Core `2.2.0-MOTHER-MENTOR-ALPHA-3-MOH-SNAPSHOT` consumes this version.
- The companion CHW app uses the Swahili Child EID label
  “Mtoto wa ufwatitiaji wa ukusanyaji wa DBS”. These display strings live in the
  app; the library's EID field keys, event types, and clinical test stages remain
  unchanged.

## 0.1.2-SNAPSHOT — 2026-10-19

### Added

- Separate action helper classes for service visits, household visits, Mother IIT,
  partner follow-up, and Child EID follow-up, with focused regression coverage.
- Library visit interactors for each workflow, a shared follow-up type, household
  profile lookup, and Child EID enrollment lookup for test-stage recommendations.

### Changed

- Move visit action assembly and completion rules from the CHW app into the
  library. Keep action-specific behavior in individual helpers and share form
  lifecycle utilities through `BaseMotherMentorActionHelper`.
- Centralize database field names in `DBConstants` and provide additive reporting
  schema upgrades for the consuming application's versioned migration.
- Correct English and Swahili form text and capitalization, restore enrollment
  form loading, and normalize stored answers.
- Clear hidden follow-up answers and helper completion state together.

### Removed

- Remove the unused Mother Mentor contact registration button.
- Remove the reasons-for-not-attending action from partner and Child EID
  follow-up. Retain the historical form assets and fields; Mother IIT still uses
  its interruption-reason action.

## 0.1.1-SNAPSHOT

### Added

- Reporting fields for ART initiation, IIT tracing and return to care, partner and
  Child EID facility attendance, education, counselling, mobilization, and referrals.
- Partner and Child EID identity details and explicit mother linkage in the
  enrollment forms, preserving clinical questions and event identifiers.
- Completion rules for applicable visit sections, with compatibility for older
  saved visits, and additive mobilization reporting columns.

### Changed

- Centralize Mother Mentor English and Swahili forms and their rules in the library.
- Align the build with JDK 17, update the Android build tooling, retain the R8
  compatibility override, and repair release AAR and Maven Local publication.

### Integration

- The CHW app owns the monthly report, app navigation, and client eligibility checks
  (male partners aged 15 years or older and children younger than 18 months).
- The app must consume the updated library through CHW Core before removing its
  duplicate form assets. Existing records do not receive fabricated values for
  newly captured fields.
