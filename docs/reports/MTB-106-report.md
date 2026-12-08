# MTB-106 — MTB-106 Only patient ID required, generated diagnosis ID, no display/system inputs

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance 2de3e94af047fb05f3daed7b4ce871cd5af4f9d74ebf5e340172fffc0fd55130 -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-106` |
| Issue | #10 |
| Specification digest | `b791db21419057a3c01d36d08a4c849b50dc790e33d46cecc7c64bff9a467520` (verified) |
| Base commit | `6b00e7bab08db15dabcf48ae6444c8dec0fbeeac` |
| Candidate commit | `cc2f7833f4bdca6c51659349666081d7def10b8e` |
| Candidate tree | `3d7ff7f4a07d686c5fddae0c3383f796b4326148` |
| Validation | PASS at 2026-12-08T10:47:00.039Z |
<!-- /comforge:observed provenance -->

## Changed behavior

Specification (issue #10, unchanged owner text): *no mandatory fields, except patient id, diagnosis
id must be generated automatically some unique id, remove all display and system form fields,
provide the read only information if there is a system defined like "recommended system: ICD10..."*

What a user can do now:

- **Save a diagnosis with only a patient ID.** No other field is required: recorded on, diagnosis
  code, topography and the diagnosis type history can be left empty, and so can every value in a
  type, grading or staging row (date, type, method, codes, T/N/M). A missing patient ID re-renders
  the form with 400 and "Patient ID is required". Length limits and "recorded on not in the future"
  still apply, because they don't make a field mandatory. Rows where nothing was entered are dropped
  on save instead of being stored empty.
- **No diagnosis ID to type.** On create the service assigns a random UUID. The form shows
  "generated when saved" for a new diagnosis and the ID read-only when editing. A submitted `id`
  parameter is ignored (not bound), and an update never changes the ID. A user can't choose an ID
  any more, so the duplicate-ID error (409) is gone.
- **No display or system inputs.** A coding is entered as code and version, a reference (patient,
  histology) as ID and type. Where the code system is defined, the form shows it read-only:
  "Recommended system: ICD-10-GM (http://fhir.de/CodeSystem/bfarm/icd-10-gm)" for the diagnosis
  code, "ICD-O-3-T (urn:oid:2.16.840.1.113883.6.43.1)" for the topography and "UICC TNM (UICC)" for
  T, N and M. That system is stored with the code automatically. Display and system values stored
  before are kept when a diagnosis is edited (hidden inputs).
- The detail page shows missing values as "–", "no date" or "method not specified" instead of failing.

### How it is built

| Spec item | Code | Tests |
|---|---|---|
| Only patient ID required | `META-INF/validation/mv64e-mtb-diagnosis.xml` (only size/date constraints left, TNM parts now cascaded for size), `MtbDiagnosisFormValidator` (patient ID; TNM all-or-nothing rule removed), `DiagnosisFormSupport.normalize` (blank to null, empty rows dropped), entities nullable, `MtbDiagnosisMapper` null-safe, `db/relax-optional-columns.sql` | `onlyPatientIdIsRequired`, `missingPatientIdReturns400`, `rowsWithSomeValuesMissingAreSaved`, `showAndEditRenderDiagnosisWithMissingValues`, `diagnosisWithOnlyPatientIdIsStored`, `rowsWithMissingValuesAreStored`, `diagnosisWithOnlyPatientIdCanBeSavedShownAndEdited` (full stack through H2) |
| Generated unique diagnosis ID | `MtbDiagnosisService.create` (UUID), controller `setDisallowedFields("id", ...)`, mapper no longer copies the ID, read-only `<output>` in `form.html` | `everyDiagnosisGetsItsOwnGeneratedId`, `submittedDiagnosisIdIsIgnored`, `updateReplacesValuesAndLists` (ID unchanged), `editFormIsPrefilled`, web-flow test |
| No display/system inputs, read-only recommended system | `fragments.html` (`coding(path, systemHint, removeAction)`, `reference(path, required, removeAction)`), `DiagnosisFormSupport.SYSTEM_HINTS`, model attribute `systemHints` | `newFormRendersWithDefaults`, `addStagingRowHasTnmInputsWithSystem`, `editFormIsPrefilled` (stored display kept) |

### Design decisions

Recorded in `docs/decisions/0005-generated-diagnosis-id-optional-fields.md`. In short:

- **UUID rather than a sequential ID**: unique without a database lookup, and it reveals nothing about
  how many diagnoses exist.
- **Hidden inputs for display and system** rather than dropping them: otherwise editing an older
  diagnosis would silently delete its stored display and system values. This keeps decision 0004's
  approach of binding the form directly to the MV64e DTO.
- **Patient ID checked in the form validator** rather than in the XML mapping: `Reference.id` is
  also the histology ID, which stays optional.
- **An idempotent SQL script** rather than Flyway or Liquibase: `ddl-auto=update` can't drop NOT NULL
  constraints from existing H2 files, and eight `ALTER COLUMN` statements don't justify a new
  dependency. No dependencies were added (`pom.xml` is unchanged). I checked the script by hand
  against an H2 schema with the old NOT NULL columns: run twice, NULL inserts afterwards succeed.

Earlier decisions followed: 0003 (MV64e DTOs unchanged in `libs/`) and 0004 (DTOs as form objects,
constraints in XML, adaptations in the web layer).

## Validation

<!-- comforge:observed gates 2de3e94af047fb05f3daed7b4ce871cd5af4f9d74ebf5e340172fffc0fd55130 -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed 2de3e94af047fb05f3daed7b4ce871cd5af4f9d74ebf5e340172fffc0fd55130 -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed 2de3e94af047fb05f3daed7b4ce871cd5af4f9d74ebf5e340172fffc0fd55130 -->
24 file(s) changed, +510 −328.

| Path | Change | + | − |
|---|---|---|---|
| `README.md` | modified | 13 | 5 |
| `docs/decisions/0005-generated-diagnosis-id-optional-fields.md` | added | 48 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/DiagnosisTypeEntry.java` | modified | 2 | 2 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/GradingEntry.java` | modified | 1 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/MtbDiagnosis.java` | modified | 4 | 3 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/StagingEntry.java` | modified | 2 | 2 |
| `src/main/java/de/example/notes/mtbdiagnosis/repository/MtbDiagnosisRepository.java` | modified | 0 | 4 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/DuplicateDiagnosisIdException.java` | deleted | 0 | 8 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MtbDiagnosisMapper.java` | modified | 18 | 9 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MtbDiagnosisService.java` | modified | 8 | 11 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/DiagnosisFormSupport.java` | modified | 82 | 8 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisController.java` | modified | 11 | 26 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisFormValidator.java` | modified | 7 | 29 |
| `src/main/resources/META-INF/validation/mv64e-mtb-diagnosis.xml` | modified | 15 | 81 |
| `src/main/resources/application.properties` | modified | 5 | 0 |
| `src/main/resources/db/relax-optional-columns.sql` | added | 12 | 0 |
| `src/main/resources/static/css/app.css` | modified | 4 | 0 |
| `src/main/resources/templates/fragments.html` | modified | 15 | 19 |
| `src/main/resources/templates/mtb-diagnoses/detail.html` | modified | 11 | 9 |
| `src/main/resources/templates/mtb-diagnoses/form.html` | modified | 29 | 31 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MtbDiagnosisServiceTest.java` | modified | 55 | 12 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisControllerTest.java` | modified | 125 | 67 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisWebFlowTest.java` | modified | 38 | 1 |
| `src/test/resources/application.properties` | modified | 5 | 0 |
<!-- /comforge:observed changed -->

## Limitations

- **Interpretation of "no mandatory fields"**: rows where nothing was entered are dropped on save.
  I counted that as part of making the fields optional (otherwise empty rows would be stored). A
  row with at least one value is kept, even if it is incomplete, e.g. a staging entry with only a
  date or a TNM with only T. The old rule that a TNM needs all of T, N and M is gone, because it
  made fields mandatory.
- **The reference type input stays** (patient, histology), as does the coding version. The
  specification named only display and system.
- **Hidden display and system values come from the browser.** They are length-checked but not
  verified against the code system. A crafted request can store a different system than the
  recommended one.
- **IDs of existing diagnoses**: diagnoses created before MTB-106 keep their user-chosen IDs, and
  only new diagnoses get UUIDs.
- **The schema script runs on every start** (`spring.sql.init.mode=always`). It only affects the
  eight listed columns and is harmless when they are already nullable. It does assume the tables
  exist, which Hibernate guarantees because initialization is deferred until after it.
- **Build environment**: during development the forked test JVM crashed twice with SIGSEGV/SIGABRT
  inside JIT-compiled JDK code (`sun.util.locale.LanguageTag`, OpenJDK 21.0.13.1). The next run
  passed all 49 tests unchanged, and `comforge verify` passed. The cause looks like the JVM or the VM
  host, not this change, but it can make a verify run fail by chance.

## Suggested next steps

- Decide whether the MV64e export (when it comes) needs more fields than the patient ID. MV64e
  consumers may expect a diagnosis code, so an export check separate from the entry form may be
  useful.
- If more schema changes come, replace `relax-optional-columns.sql` with Flyway and a baseline.
- Look into the JVM crashes on the build VM (try another JDK build, or run without C1 tiered
  compilation, to see whether they persist).
