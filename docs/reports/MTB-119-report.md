# MTB-119 — MTB-119 Sample data and MII validator button

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance 3efde862fa0b22f7b2b3f20a6c3ec49c4b8f7ec27a229e86cd7bb3959eaac141 -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-119` |
| Issue | #37 |
| Specification digest | `1ae69ebab7ce9225aee90047a6b316d364fc1bd7f0835f0aa7029544dff6eed8` (verified) |
| Base commit | `6175e98293bac0e7e8495be2c95a5e65fc21481b` |
| Candidate commit | `688a98cc79d699154b55e32e3f55cb3bdacb2f3b` |
| Candidate tree | `8b7342fba9636336a2b7adfe1be926d9b3e2c89d` |
| Validation | PASS at 2026-12-17T11:06:44.532Z |
<!-- /comforge:observed provenance -->

## Changed behavior

**Specification (issue #37):** "input a few realistic samples, save them in the database, create a button for
validation against fhir-validotro localhost:8083".

The owner clarified two points in the session, before the spec was published unchanged:
- Samples: stored at application start when missing ("seed on startup").
- Button: on the diagnosis detail page, with the result shown on a page.

What a user can do now:
- **Four realistic sample cases are there after start-up.** They are fictitious and their patient IDs start with `SAMPLE-`:
  | Patient | Diagnosis | Highlights |
  |---|---|---|
  | `SAMPLE-GBM-01` | Glioblastoma, frontal lobe (C71.1) | WHO grade 4 (MII WHO-Grad ZNS), Tumorausbreitung local at both time points |
  | `SAMPLE-NSCLC-01` | NSCLC adenocarcinoma, upper lobe (C34.1) | two stagings (cT2a N2 M0 → M1b), metastases at the MTB, two histology reports |
  | `SAMPLE-CRC-01` | Sigmoid colon carcinoma (C18.7) | pT3 N1b M1a, germline Z80.0, PKV, no MTB time point yet |
  | `SAMPLE-BC-01` | Breast carcinoma, upper outer quadrant (C50.4) | deceased patient, germline Z80.3, two stagings |

  A case is inserted only when its patient does not exist, so restarts, edits and the owner's own data are left
  alone; a deleted sample comes back at the next start. `mtb.sample-data.enabled=false` turns this off.
- **"Validate FHIR (MII)" on the detail page** sends the diagnosis' FHIR export to the MII FHIR validator
  (`mtb.fhir-validator.url`, default `http://localhost:8083/validateResource`) and opens a result page: valid or not,
  counts per severity, and a table of every issue (severity, location, message), most severe first, with
  "Validate again", "Export FHIR XML" and "Back to the diagnosis". If the validator is not running or gives no
  OperationOutcome, the page says so and answers **502**; an unknown diagnosis is **404**.

How it works (decision record `docs/decisions/0013-mii-validator-button-and-sample-data.md`):
- `service/FhirValidationService` posts `MtbFhirExportService.exportXml` as `application/fhir+xml` with Spring's
  `RestClient` (`service/FhirValidatorConfiguration`, JDK HTTP client, 5 s connect / 180 s read timeout) and parses
  the `OperationOutcome` with HAPI into `dto/FhirValidationResult`. **No new dependency** (spring-web and HAPI are
  already there; Spring Boot 4 has no RestClient auto-configuration on this classpath, so the bean is built here).
- `web/MtbDiagnosisController#validateFhir` (`GET /mtb-diagnoses/{pk}/validation`), template
  `mtb-diagnoses/validation.html`, button in `detail.html`, a few CSS rules.
- `service/SampleData` (`ApplicationRunner`) builds the cases from the MV64e and MII DTOs and stores them through
  `MtbDiagnosisService.create` (new `hasPatient`). The test configuration sets `mtb.sample-data.enabled=false`
  for all contexts alike, so the test databases still start empty and one cached context is reused.
- Rejected: `data.sql` (bypasses mappers and generated IDs), a "load samples" button (owner's choice),
  validating in-process with `hapi-fhir-validation` (large dependency, second terminology), `POST` for a
  read-only action.

Spec to code and tests:

| Requirement | Code | Test |
|---|---|---|
| Realistic samples saved in the database | `SampleData` | `SampleDataTest.storesEachSampleOnceWithItsPatient`, `missingSampleComesBack`, `everySampleExportsWithTheMiiPrimaryTumourProfile` |
| Not in test databases | `mtb.sample-data.enabled=false` (tests) | `SampleDataTest.startUpLoadingIsOffInTests` |
| Button | `detail.html` | `MtbDiagnosisControllerTest.detailPageOffersFhirValidation` |
| Validation against the validator | `FhirValidationService` | `FhirValidationServiceTest` (request, sorting, valid with warnings only, OperationOutcome on 400) |
| Result page / HTTP status | `validateFhir`, `validation.html` | `validationPageListsTheValidatorIssues`, `validationWithoutErrorsSaysValid`, `validatorNotReachableAnswers502WithExplanation`, `validationOfUnknownDiagnosisReturns404`; `FhirValidationServiceTest.validatorNotRunningIsReportedNotThrown`, `answerWithoutOperationOutcomeIsAProblem`, `unknownDiagnosisIsNotSent` |

**Run against the real validator** (`localhost:8083`; app on port 8091 with an in-memory database; the log showed
"Stored 4 sample case(s)"). Each sample through the button, and the page clicked in Chromium (Playwright):

| Sample | Result | Errors |
|---|---|---|
| GBM | 2 errors, 16 warnings | the two known validator-side errors (below) |
| NSCLC | 2 errors, 12 warnings | same; first run had a 3rd error, fixed (see below) |
| CRC | 2 errors, 8 warnings | same |
| BC | 2 errors, 12 warnings | same |

The first run found a real data error in the samples: ICD-O-3 C34.1 display "Oberlappen der Lunge" is not the
official one; the samples now use the official ICD-10-GM 2026 and ICD-O-3 displays, looked up in the validator's
terminology server.

**FHIR export example** (CLAUDE.md): full-data diagnosis entered through the form,
`docs/fhir-examples/MTB-119-fhir-export.xml`, result `docs/fhir-examples/MTB-119-fhir-validation.xml`: 2 errors,
16 warnings, 6 information, unchanged from MTB-118 (this ticket does not change the export).

## Validation

<!-- comforge:observed gates 3efde862fa0b22f7b2b3f20a6c3ec49c4b8f7ec27a229e86cd7bb3959eaac141 -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed 3efde862fa0b22f7b2b3f20a6c3ec49c4b8f7ec27a229e86cd7bb3959eaac141 -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed 3efde862fa0b22f7b2b3f20a6c3ec49c4b8f7ec27a229e86cd7bb3959eaac141 -->
18 file(s) changed, +1227 −1.

| Path | Change | + | − |
|---|---|---|---|
| `docs/decisions/0013-mii-validator-button-and-sample-data.md` | added | 44 | 0 |
| `docs/fhir-examples/MTB-119-fhir-export.xml` | added | 313 | 0 |
| `docs/fhir-examples/MTB-119-fhir-validation.xml` | added | 1 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/FhirValidationIssue.java` | added | 12 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/FhirValidationResult.java` | added | 32 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/FhirValidationService.java` | added | 127 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/FhirValidatorConfiguration.java` | added | 28 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MtbDiagnosisService.java` | modified | 6 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/SampleData.java` | added | 290 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisController.java` | modified | 24 | 1 |
| `src/main/resources/application.properties` | modified | 8 | 0 |
| `src/main/resources/static/css/app.css` | modified | 8 | 0 |
| `src/main/resources/templates/mtb-diagnoses/detail.html` | modified | 2 | 0 |
| `src/main/resources/templates/mtb-diagnoses/validation.html` | added | 48 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/FhirValidationServiceTest.java` | added | 130 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/SampleDataTest.java` | added | 83 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisControllerTest.java` | modified | 68 | 0 |
| `src/test/resources/application.properties` | modified | 3 | 0 |
<!-- /comforge:observed changed -->

## Limitations

- **Every export still shows the two validator-side errors of MTB-118:** the ICD-10-GM 2026 ValueSet check
  (stale terminology cache of the validator, evidence in the MTB-118 report) and the NCIt URL fixed by the MTB
  profile. So no diagnosis shows "Valid" today, although the export has no error of its own.
- The result page waits for the validator (seconds; up to the 180 s read timeout). There is no progress
  indicator.
- Samples are stored when the app starts with `mtb.sample-data.enabled=true` (the default), also in the owner's
  `./data` database. They are clearly fictitious (`SAMPLE-` IDs), but they do sit next to real entries.
- Sample cases do not cover WHO grade with an MTB date, or gender "other" (it would fail `mii-pat-1`, see MTB-118).

## Suggested next steps

- Clear the MII validator's terminology cache (owner), then the samples should validate without the ICD error.
- Optionally show the location relative to the resource (drop the `/*Condition/<id>*/` part) and allow
  filtering out information/warnings.
- Optionally a "Validate" link per row in the diagnosis list (not chosen for this ticket).

