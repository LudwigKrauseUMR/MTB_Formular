# 0006 Patient entered with the diagnosis, stored once per patient ID

Status: accepted (2026-12-08, MTB-108); the patient form part is superseded by 0017 (MTB-124): the patient is entered
in its own form at the patient level, the diagnosis form keeps only the patient ID.

(Number 0006 was also used by the FHIR export record of MTB-107, which was reverted on `main`.)

## Context

MTB-108 asks for inputs for the MV64e `Patient` DTO (libs/), stored in the database, shown on top of the
page with the diagnosis below, in one long page with links on the left to the start of the sections.
Until then the form was bound directly to the MV64e `MtbDiagnosis` (decision 0004), and the patient was
only the diagnosis' `Reference` (ID and type).

## Decision

- **Form object:** `web/PatientDiagnosisForm` holds the two MV64e DTOs unchanged (`patient`,
  `diagnosis`, both `@Valid`). Inputs are `patient.*` and `diagnosis.*`; the vendored classes stay
  untouched (decision 0003). Patient constraints are added to the existing XML mapping
  (dates not in the future, age ≥ 0 with at most 4+2 digits, length limits); the patient ID stays the only
  required field (MTB-106), checked in `MtbDiagnosisFormValidator`.
- **One patient ID input:** the diagnosis' patient reference is no longer an input. On save the service
  sets `diagnosis.patient.id` to the patient's ID (type `Patient` when none is stored); stored display,
  system and type of the reference are kept in hidden inputs.
- **Storage:** new entity `MtbPatient` (table `mtb_patient`, unique `patient_id`), mapped by
  `MtbPatientMapper`. A diagnosis refers to it by value (`patient_id`), not by a foreign key. Saving a
  diagnosis creates or updates the patient with that ID; when no diagnosis refers to a patient any more
  (diagnosis deleted, or its patient ID changed) the patient row is deleted.
- **Coded values** (gender, vital status, age unit, health insurance type) are stored as domain enums that
  mirror the MV64e code enums, like the diagnosis codes; the form shows labels, binds MV64e codes.
- **Navigation:** plain anchor links in a sticky `<nav>` (CSS only, no JavaScript), on the form and the
  detail page. Below 900 px width the navigation is shown above the content.

## Rejected alternatives

- A second, unprefixed model attribute for the patient next to the diagnosis: both binders would read
  the same request parameters (`id` exists in both DTOs) and rely on silently ignoring each other's fields.
- Storing the patient per diagnosis (embedded columns): the same patient's data would be entered and kept
  several times and could disagree between diagnoses.
- A JPA relation (`@ManyToOne`) from diagnosis to patient: needs a migration of existing rows, which
  have only a patient ID and no patient row; the value reference works for old and new rows alike.
- Separate patient pages (list/edit): the specification wants one long page with patient and diagnosis.

## Consequences

- Editing patient data from one diagnosis changes it for all diagnoses with the same patient ID.
- Diagnoses stored before MTB-108 have no patient row; their form shows only the patient ID until saved.
- Request parameter names of the diagnosis changed (`diagnosis.` prefix); anything posting to the form
  from outside must follow.
