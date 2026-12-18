# MTB-124 — MTB-124 Patient forms at the top level of the web GUI

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance 23234d990fedeff1998b36b41c5b7dc0d8c46f04b64adb073da0e51c7adabb43 -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-124` |
| Issue | #47 |
| Specification digest | `04721a1f09cbb190a90027f384c3133e792667217eb744214aa1274ee6128c30` (verified) |
| Base commit | `389272f9802be494c8f44b37dbded83cae01ed28` |
| Candidate commit | `c3b46f6fec0f1bec5e17744d3d5f5bc897edc17a` |
| Candidate tree | `b765c2e9df754bedbba4855f9cedba7ab19ab003` |
| Validation | PASS at 2026-12-18T08:13:08.088Z |
<!-- /comforge:observed provenance -->

## Changed behavior

Issue #47: the patient forms move from the diagnosis form up to the top level of the web GUI, the patient; one
patient can have several diagnoses and episodes of care.

- **Patient form at the patient level.** "New patient" (`/patients/new`) and "Edit patient" (`/patients/{pk}/edit`,
  button on the patient page, "Patient data" node in the tree) hold every field of the MV64e `Patient` in the three
  sections that were in the diagnosis form: patient data (ID, sex, birth date, vital status, date of death, age and
  unit), health insurance (type, IK number), address and managing site. Same checks as before (dates not in the
  future, age not negative, length limits); invalid input answers 400 with the message at the field. The ID is
  required and must be new on create; it cannot be changed on edit.
- **Diagnosis form without patient data.** Its "Patient" section has only the patient ID (required) and a link to the
  patient form. Saving a diagnosis never changes the patient's data any more; a new ID creates a patient with only
  that ID, as before. The diagnosis page shows the patient ID linked to the patient's page instead of the data.
- **Several diagnoses per patient visible.** The patient page lists all diagnoses of the patient, each with the
  episode it belongs to, next to the list of episodes.

### Design decisions

Recorded in `docs/decisions/0017-patient-form-at-patient-level.md` (decision 0006 marked as superseded in its
patient form part). Follows 0003 (MV64e DTOs unchanged: the patient form binds `Patient` as is) and 0016 (patient as
top level).

- The diagnosis controller passes the stored patient to the unchanged service API, so the sample data and the
  service tests stay as they are. Rejected: changing the service to take only an ID (many callers, no behaviour gain).
- Patient fields posted to the diagnosis form are not bound (disallowed fields), so old clients cannot overwrite
  patient data and no type errors arise.
- Patient binding (editors, choices, labels) moved into `web/PatientBinding`, used by the patient form; the diagnosis
  controller keeps only its own editors.
- Duplicate patient IDs: field error in the form; the service guards with `PatientExistsException` (409), no generic
  exception (CLAUDE.md).

### Specification → code → tests

| Specification | Code | Tests |
|---|---|---|
| Patient forms at the top level | `PatientController` (new/create/edit/update), `PatientDataForm`, `PatientBinding`, `patients/form.html`, `PatientService.create/update/getData`, tree node "Patient data" | `PatientControllerTest` (every field offered, create with all data, empty optional fields, 400 for missing/duplicate/too long ID, bad date, future date, negative age, edit keeps ID, invalid edit 400), `MtbDiagnosisWebFlowTest.enterPatientThenSeveralDiagnosesAndSeeItAgain`, `PatientServiceTest` |
| Taken out of the diagnosis form | `mtb-diagnoses/form.html`, `detail.html`, `MtbDiagnosisController` (patient ID only, stored patient saved), `FormSections` | `MtbDiagnosisControllerTest.newFormHasOnlyThePatientIdAboveTheDiagnosis`, `createKeepsTheStoredPatientDataAndIgnoresPostedPatientFields`, `newPatientIdCreatesAPatientWithOnlyItsId`, `editFormAndDetailShowOnlyThePatientIdWithLinksToThePatient`, `updateMovesTheDiagnosisToTheEnteredPatientIdWithItsStoredData` |
| Several diagnoses and episodes per patient | `PatientService.diagnoses`, `PatientDiagnosis`, `patients/detail.html` | `PatientControllerTest.patientPageListsSeveralDiagnosesWithTheirEpisodes`, web flow test (two diagnoses) |

Full suite: 196 tests, 0 failures (`./mvnw -B test`); `comforge verify` PASS.

### Checks in the running app

App on port 8091 (in-memory database): the example patient was entered through the new patient form (every field),
then the diagnosis through the diagnosis form with only the patient ID. Screenshots of the patient form (tree node
"Patient data" current, ID read-only) and the diagnosis form (Patient section with ID and "edit patient" link only)
looked as intended.

### FHIR export example

The example script now enters the patient in the patient form first. `docs/fhir-examples/MTB-124-fhir-export.xml`
is identical to MTB-123's apart from the generated diagnosis ID, so the patient data entered at the patient level
reaches the export unchanged. Validated against the local MII validator:
`docs/fhir-examples/MTB-124-fhir-validation.xml` with 1 error, 15 warnings, 6 information, as before.

- Error: NCIt system URL on `Condition.stage[4].type` unknown to the terminology server (since MTB-118).
- Warnings: 4× dom-6 (no narrative), 3× SNOMED CT edition 20260301 unknown, 3× several matching MII profiles for an
  Observation, 3× observation without performer, 1× without effective[x], 1× Condition category not in the FHIR
  value set.

## Validation

<!-- comforge:observed gates 23234d990fedeff1998b36b41c5b7dc0d8c46f04b64adb073da0e51c7adabb43 -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed 23234d990fedeff1998b36b41c5b7dc0d8c46f04b64adb073da0e51c7adabb43 -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed 23234d990fedeff1998b36b41c5b7dc0d8c46f04b64adb073da0e51c7adabb43 -->
23 file(s) changed, +929 −306.

| Path | Change | + | − |
|---|---|---|---|
| `README.md` | modified | 6 | 1 |
| `docs/decisions/0006-patient-with-diagnosis-form.md` | modified | 2 | 1 |
| `docs/decisions/0017-patient-form-at-patient-level.md` | added | 39 | 0 |
| `docs/fhir-examples/MTB-124-fhir-export.xml` | added | 313 | 0 |
| `docs/fhir-examples/MTB-124-fhir-validation.xml` | added | 1 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/patient/PatientDiagnosis.java` | added | 10 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/patient/PatientForm.java` | deleted | 0 | 27 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/PatientExistsException.java` | added | 15 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/PatientService.java` | modified | 41 | 7 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/FormSections.java` | modified | 1 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisController.java` | modified | 29 | 64 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/PatientBinding.java` | added | 79 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/PatientController.java` | modified | 68 | 14 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/PatientDataForm.java` | added | 30 | 0 |
| `src/main/resources/templates/mtb-diagnoses/detail.html` | modified | 6 | 21 |
| `src/main/resources/templates/mtb-diagnoses/form.html` | modified | 6 | 69 |
| `src/main/resources/templates/navigation.html` | modified | 3 | 6 |
| `src/main/resources/templates/patients/detail.html` | modified | 22 | 1 |
| `src/main/resources/templates/patients/form.html` | modified | 83 | 12 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/PatientServiceTest.java` | modified | 2 | 2 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisControllerTest.java` | modified | 35 | 54 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisWebFlowTest.java` | modified | 34 | 14 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/PatientControllerTest.java` | modified | 104 | 12 |
<!-- /comforge:observed changed -->

## Limitations

- A patient's ID cannot be changed after creation; a mistyped ID needs a new patient.
- A diagnosis can still be moved to another patient by entering another ID in the diagnosis form; a patient that does
  not exist is then created with only its ID.
- The health insurance IK number is entered but not part of the FHIR export (unchanged, as before).
- Patients cannot be deleted from their page.
- The FHIR validation error (NCIt URL) and warnings listed above remain from earlier tickets.

## Suggested next steps

- Choose the patient of a new diagnosis only through its episode (no free ID input), once all diagnoses are entered
  from episodes.
- Deleting patients (with their episodes and diagnoses) with a confirmation.
- Export the IK number as `Patient.identifier` or coverage, if the MII profiles ask for it.
- Fix the NCIt system URL in the staging export (MTB-118 follow-up).
