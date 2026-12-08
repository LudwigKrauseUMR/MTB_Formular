# MTB-108 — MTB-108 Patient inputs above diagnosis, side navigation

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance 5414eb44aed0b6fb77d4fa02ce3416a67ed95c9b4a25de665068e4d88b955e04 -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-108` |
| Issue | #15 |
| Specification digest | `70e8655e50fba8e076b773ad098f3ead23301e8793ca5af3de3aea37a6cdcff4` (verified) |
| Base commit | `0ef43b89c8fb88a445e5de440a27b269e11b974f` |
| Candidate commit | `f2881c8d149fdefa08a96c10abe6b80940b4f99f` |
| Candidate tree | `08475b693395851862c5d6729a748206e7048aaf` |
| Validation | PASS at 2026-12-08T15:06:37.366Z |
<!-- /comforge:observed provenance -->

## Changed behavior

**What was built.** The diagnosis form now has inputs for the MV64e `Patient` DTO
(`libs/mtb64e-dto-library/src/main/java/dev/pcvolkmer/mv64e/model/Patient.java`). They are saved in the database together with the
diagnosis. The form (`/mtb-diagnoses/new`, `/mtb-diagnoses/{pk}/edit`) and the detail page
(`/mtb-diagnoses/{pk}`) are each one long page: **Patient** first, **Diagnosis** below. A navigation
column on the left links to the start of every section, so you can jump instead of scrolling.

**Specification → implementation:**

| Specification | Implementation | Tests |
|---|---|---|
| WebGUI inputs for Patient of the DTO library | Inputs for every Patient field: ID, gender, birth date, vital status, date of death, age + unit, health insurance type + ID (IK), municipality code, managing site (code + version). Bound to the vendored DTO itself through `web/PatientDiagnosisForm` (`patient.*` / `diagnosis.*`). `libs/` is unchanged. | `MtbDiagnosisControllerTest.newFormShowsPatientAboveDiagnosis`, `createSavesPatientFields`, `invalidPatientValuesReturn400`, `nonNumericAgeReturns400` |
| saved in database | New entity `MtbPatient` (table `mtb_patient`, unique `patient_id`), `MtbPatientRepository`, `MtbPatientMapper`. `MtbDiagnosisService.create/update(patient, diagnosis)` saves both in one transaction, and the diagnosis' patient reference gets the patient's ID. | `MtbDiagnosisServiceTest.createStoresPatientAndLinksDiagnosis`, `patientIsSharedByDiagnosesAndUpdatedBySave`, `changingThePatientIdMovesTheDiagnosisAndRemovesTheUnusedPatient`, `patientWithoutStoredDataHasOnlyItsId`; `MtbDiagnosisWebFlowTest.enterPatientWithDiagnosisAndSeeItAgain` (form → H2 → detail and edit page) |
| patient on top, diagnosis below | `form.html` and `detail.html`: a "Patient" part (patient data, health insurance, address & managing site), then a "Diagnosis" part (general, code, topography, type history, grading, staging, germline, histology, notes). The diagnosis' own patient ID input is gone: there is one patient ID, on top. | `newFormShowsPatientAboveDiagnosis` (section and input order) |
| links on the left as hooks to the beginning of the input fields | Sticky `<nav class="toc">` with anchor links (`#patient`, `#patient-insurance`, …, `#notes`, `#save`) to `id`s on the section cards. CSS only, no JavaScript. Below 900 px the navigation sits above the content. | `navigationLinksPointToSectionsOfTheSamePage` (for new form, edit form and detail page: every link has its target on the same page, in page order) |
| keep it in one long website | No new pages or tabs. Form and detail stay single pages; row add/remove still re-renders the same page. | (all form tests) |

**Design decisions** (`docs/decisions/0006-patient-with-diagnosis-form.md`):
- *A wrapper form object instead of a second model attribute.* `PatientDiagnosisForm` holds both MV64e
  DTOs. The rejected alternative was a second, unprefixed model attribute. Both DTOs have an `id`, and
  each binder would have to silently ignore the other's fields. The cost of the wrapper is a `diagnosis.`
  prefix on every diagnosis input; the tests were migrated accordingly.
- *One patient row per patient ID, shared by diagnoses, referenced by value.* Rejected: storing patient
  data per diagnosis, where the same data is kept several times and can diverge. Also rejected: a
  `@ManyToOne` foreign key, which would need a migration of existing diagnoses that have no patient row.
  Old diagnoses keep working: their form shows just the patient ID until the next save creates the row.
- *Orphan cleanup.* When a diagnosis is deleted or moved to another patient ID, the patient row is
  deleted once no diagnosis refers to it. Patients have no page of their own, so an unused row could
  never be seen or edited.
- *Validation* stays jakarta.validation in the XML mapping (decision 0004). Birth date and date of
  death must not be in the future. Age must be ≥ 0, with at most 4 integer and 2 fraction digits (the
  column is `DECIMAL(6,2)`). Lengths are limited to 255. Only the patient ID is required (MTB-106).
- Coded values (gender, vital status, age unit, insurance type) are domain enums mirroring the MV64e
  code enums, as for the diagnosis codes, with labels in the form.
- No new dependencies.

**Other changes:** `GermlineCodesBinding` now reads `diagnosis.germlineCodes[i].*`. The validator checks
the whole form (`@Valid` cascades into both DTOs). Ages read back from the database lose the column's
trailing zeros (`65.00` → `65`, without exponent notation such as `6E+1`).

## Validation

<!-- comforge:observed gates 5414eb44aed0b6fb77d4fa02ce3416a67ed95c9b4a25de665068e4d88b955e04 -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed 5414eb44aed0b6fb77d4fa02ce3416a67ed95c9b4a25de665068e4d88b955e04 -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed 5414eb44aed0b6fb77d4fa02ce3416a67ed95c9b4a25de665068e4d88b955e04 -->
24 file(s) changed, +1467 −218.

| Path | Change | + | − |
|---|---|---|---|
| `README.md` | modified | 14 | 3 |
| `docs/decisions/0006-patient-with-diagnosis-form.md` | added | 48 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/AgeUnitCode.java` | added | 25 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/GenderCode.java` | added | 27 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/HealthInsuranceTypeCode.java` | added | 33 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/MtbPatient.java` | added | 172 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/VitalStatusCode.java` | added | 25 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/repository/MtbDiagnosisRepository.java` | modified | 3 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/repository/MtbPatientRepository.java` | added | 12 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MtbDiagnosisService.java` | modified | 72 | 9 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MtbPatientMapper.java` | added | 135 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/GermlineCodesBinding.java` | modified | 5 | 2 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisController.java` | modified | 63 | 22 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisFormValidator.java` | modified | 14 | 12 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/PatientDiagnosisForm.java` | added | 44 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/PatientFormSupport.java` | added | 87 | 0 |
| `src/main/resources/META-INF/validation/mv64e-mtb-diagnosis.xml` | modified | 61 | 0 |
| `src/main/resources/static/css/app.css` | modified | 33 | 0 |
| `src/main/resources/templates/mtb-diagnoses/detail.html` | modified | 56 | 13 |
| `src/main/resources/templates/mtb-diagnoses/form.html` | modified | 158 | 57 |
| `src/test/java/de/example/notes/mtbdiagnosis/TestData.java` | modified | 27 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MtbDiagnosisServiceTest.java` | modified | 70 | 9 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisControllerTest.java` | modified | 254 | 87 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisWebFlowTest.java` | modified | 29 | 4 |
<!-- /comforge:observed changed -->

## Limitations

- **Not viewed in a browser.** Layout and sticky navigation are checked by the tests only at the HTML
  level (links, targets, order); nobody has looked at the CSS rendering yet.
- After an add/remove-row button the page is rendered again from the top, not at the section that was
  changed. The navigation helps, but the page does not jump back by itself.
- Patient data edited from one diagnosis changes it for all diagnoses with the same patient ID. That
  is intended (decision 0006), but the form does not say so.
- There is no consistency check between fields: date of death before birth date, a vital status
  "alive" with a date of death, or an age that contradicts the birth date are all accepted. The
  specification did not ask for one.
- The diagnosis request parameters were renamed (`diagnosis.` prefix). Anything that posts to the
  form from outside must follow.
- `Patient.healthInsurance.reference`: only the ID (IK number) is an input; display, system and type are
  kept if stored but not entered (as with other references since MTB-106).
- The build machine's JDK crashed during verification (SIGSEGV in JIT-compiled code, random frames:
  `IdentityHashMap.hash`, then Maven's dependency resolver). A rerun on the same commit passed. One
  crash log had been committed by accident and was removed from the commit before delivery.

## Suggested next steps

- Look at the page in a browser and adjust the navigation width or breakpoint if needed.
- Have row add/remove return to its section, e.g. `formaction` with the section anchor
  (`…#grading`). This is a small change.
- Decide whether patient data needs consistency checks (death vs. birth date, vital status), and
  whether the form should say that patient data is shared between diagnoses.
- Replace or update the JDK on the build machine (see also the MTB-105 report); verification fails at random.
