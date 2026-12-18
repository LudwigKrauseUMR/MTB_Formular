# 0017 The patient form at the patient level, not in the diagnosis form

Status: accepted (2026-12-18, MTB-124). Changes decision 0006 (patient entered with the diagnosis). Partly superseded
by 0018 (MTB-125): the diagnosis form picks a stored patient; a new ID no longer creates a patient.

## Context

MTB-124: the patient forms are to move from the diagnosis form up to the top level of the web GUI (the patient,
decision 0016); one patient can have several diagnoses and episodes of care. Until now (decision 0006) the diagnosis
form carried the whole MV64e `Patient`, and saving any diagnosis rewrote the patient's data.

## Decision

- **Patient form:** `/patients/new` and `/patients/{pk}/edit` bind `web/PatientDataForm` (the MV64e `Patient`
  unchanged, inputs `patient.*` as before) with the three sections that were in the diagnosis form: patient data,
  health insurance, address and managing site. Same editors, normalization and jakarta.validation constraints
  (`PatientBinding`, `PatientFormSupport`, validation mapping). The ID is required and unique on create and fixed
  on edit. A duplicate ID on create is a field error (400); the service throws `PatientExistsException` (409).
- **Diagnosis form:** keeps only the patient ID (section "Patient", required, links to the patient form). Saving a
  diagnosis passes the stored patient to the service, so its data is never changed by a diagnosis; a new ID creates a
  patient with only that ID. Patient fields still posted to the diagnosis form are not bound (disallowed fields).
  Section saves `patient-insurance` and `patient-address` are gone.
- **Diagnosis detail:** shows the patient ID with a link to the patient's page instead of the patient's data.
- **Patient page:** lists all diagnoses of the patient (with their episode) next to its episodes; the tree has a
  "Patient data" node below the patient.
- **Service API unchanged:** `MtbDiagnosisService.create/update(Patient, …)` still save the patient they get (used by
  the sample data); the controller decides that this is the stored patient.

## Rejected alternatives

- **Patient data on both forms:** two places to edit the same data, and saving one diagnosis would overwrite edits.
- **A read-only patient select in the diagnosis form:** moving a diagnosis to another patient by ID stays possible,
  as before; a select would need the patient list on every diagnosis page.
- **Changing the service signatures to take only the patient ID:** touches the sample data and about 30 tests for no
  change in behaviour.

## Consequences

- Clients that post patient data with a diagnosis (none outside the tests) must use the patient form.
- Patients' IDs cannot be changed; a typo needs a new patient (and moving the diagnoses by ID).
