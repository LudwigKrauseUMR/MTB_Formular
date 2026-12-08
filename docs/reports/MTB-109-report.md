# MTB-109 — MTB-109 FHIR R4 objects for diagnosis and patient with XML export

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance 758e8ade595939c474f74c439ab52679a4b7466b09a7596d11cea8e5274acb64 -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-109` |
| Issue | #17 |
| Specification digest | `961f0caf739b5154da6993d2ccfefa1e0a3cada50bbd6557e5c6c70b75c2318f` (verified) |
| Base commit | `c3cfdbc05621945345478f0c25c973b152d27901` |
| Candidate commit | `0438519021b5f0eb8592e473ef7a133b0ebd962a` |
| Candidate tree | `3dc82fb3ab2296d7602987e13f5fb7216fbf3666` |
| Validation | PASS at 2026-12-08T15:59:40.999Z |
<!-- /comforge:observed provenance -->

## Changed behavior

**What was built.** The MV64e `Patient` and `MtbDiagnosis` (as stored in H2) are now turned into plain
FHIR R4 objects in code with HAPI FHIR: `org.hl7.fhir.r4.model.Patient` and
`org.hl7.fhir.r4.model.Condition`. The detail page has an **Export FHIR XML** button. It downloads
`MTB-diagnosis-<diagnosis id>.xml` (`GET /mtb-diagnoses/{pk}/fhir.xml`, `application/fhir+xml`,
attachment): a `Bundle` of type `collection` with the Patient and the Condition, serialized by HAPI's XML
parser. As the specification says, nothing is validated and no profile is claimed.

**Specification → implementation → tests:**

| Specification | Implementation | Tests |
|---|---|---|
| FHIR R4 objects in code (HAPI FHIR) | Dependency `ca.uhn.hapi.fhir:hapi-fhir-structures-r4` 8.6.0. `FhirConfiguration` provides one `FhirContext.forR4()` bean. `service/MtbFhirMapper` builds the HAPI model objects. | `MtbFhirMapperTest` (5 tests) |
| … for MTB_Diagnose | `toFhirCondition`: diagnosis UUID → `id` + identifier; fixed category SNOMED 55342001; ICD-10-GM code (system, version, code, display) → `code`; ICD-O-3 topography → `bodySite` (system `http://terminology.hl7.org/CodeSystem/icd-o-3`); patient → `subject`; recorded on → `recordedDate`; each staging entry → `stage` (TNM T/N/M and other classifications as `summary` codings, method in `type`); each grading → `stage` with type "Grading"; histology references → `evidence.detail` (DiagnosticReport identifier); notes → `note` | `fullDiagnosis`, `diagnosisWithOnlyAPatientHasNoEmptyElements` |
| … and Patient | `toFhirPatient`: patient ID → identifier (`urn:mtb-formular:patient-id`), resource id = name-based UUID of the patient ID; gender → `gender`; birth date → `birthDate`; date of death → `deceasedDateTime`, otherwise vital status → `deceasedBoolean`; municipality code → `address` with the AGS extension (`http://fhir.de/StructureDefinition/destatis/ags`); managing site → `managingOrganization` (identifier + display) | `fullPatient`, `dateOfDeathWinsOverVitalStatus`, `patientWithOnlyAnIdHasNoEmptyElements` |
| XML export function | `service/MtbFhirExportService` (Bundle with `urn:uuid` fullUrls, `Condition.subject` → patient fullUrl; `exportXml`), controller endpoint, button on the detail page | `MtbFhirExportServiceTest`: export from H2, the XML parsed back with HAPI, patient without stored data, unknown diagnosis. `MtbDiagnosisControllerTest`: `fhirExportDownloadsXmlFile`, `fhirExportOfUnknownDiagnosisReturns404`, `detailPageOffersFhirExport`. `MtbDiagnosisWebFlowTest.exportStoredDiagnosisAsFhirXml` (form → H2 → download) |
| no validation yet | No profile in `meta`; no validator dependency | (n/a) |

**Design decisions** (`docs/decisions/0007-hapi-fhir-r4-export.md`):
- **HAPI FHIR**, as the specification suggests. It replaces the hand-written XML of the reverted MTB-107
  and makes later JSON output or validation (`hapi-fhir-validation`) a small step. I did not add the
  Woodstox StAX implementation that HAPI recommends. With the JDK's StAX, empty elements are written
  as `<x></x>` instead of `<x/>`. The XML is equivalent.
- **A collection Bundle** keeps Patient and Condition together and the subject reference resolvable.
  A `transaction` Bundle was rejected because no server is targeted yet.
- **Stable patient resource id** (UUID v3 of the patient ID), so repeated exports of the same patient
  agree. The resource id equals the `urn:uuid` fullUrl.
- **Plain R4, MII-compatible systems where free**: ICD-10-GM, ICD-O-3 URL and the AGS extension follow
  the German base and MII profiles, but no profile is claimed because nothing is validated.
- Mapping in the service layer (`MtbFhirMapper`, `MtbFhirExportService`); the controller only streams
  the bytes. Architecture rules unchanged and passing.

**New dependency (pom.xml):** `ca.uhn.hapi.fhir:hapi-fhir-structures-r4:8.6.0`, the FHIR R4 model and
XML/JSON parser. It is the standard Java FHIR library and is named in the specification. HAPI's own
jars are about 17 MB. It also pulls in Guava, Saxon-HE, ICU4J, Apache Jena, commons-* and the
OpenTelemetry API.

## Validation

<!-- comforge:observed gates 758e8ade595939c474f74c439ab52679a4b7466b09a7596d11cea8e5274acb64 -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed 758e8ade595939c474f74c439ab52679a4b7466b09a7596d11cea8e5274acb64 -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed 758e8ade595939c474f74c439ab52679a4b7466b09a7596d11cea8e5274acb64 -->
13 file(s) changed, +644 −1.

| Path | Change | + | − |
|---|---|---|---|
| `README.md` | modified | 6 | 0 |
| `docs/decisions/0007-hapi-fhir-r4-export.md` | added | 43 | 0 |
| `pom.xml` | modified | 8 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/FhirConfiguration.java` | added | 16 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/FhirXmlExport.java` | added | 5 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MtbFhirExportService.java` | added | 58 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MtbFhirMapper.java` | added | 228 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisController.java` | modified | 25 | 1 |
| `src/main/resources/templates/mtb-diagnoses/detail.html` | modified | 1 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MtbFhirExportServiceTest.java` | added | 89 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MtbFhirMapperTest.java` | added | 103 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisControllerTest.java` | modified | 37 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisWebFlowTest.java` | modified | 25 | 0 |
<!-- /comforge:observed changed -->

## Limitations

- **Not validated** (by specification). Known gaps before validation can pass:
  - coding systems stored by the form as plain words (`UICC` for TNM, any free text such as `grading`)
    are passed through and are not URIs;
  - `Condition.stage.type` carries only text.
- **Not exported:** diagnosis type history (main/metachronous/secondary), germline codes, guideline
  treatment status, the patient's age (R4 `Patient` has no age element) and the health insurance (would
  be a `Coverage` resource, not asked for). The data stays in the database and the form.
- **Patient ID system:** there is no institutional identifier system, so the export uses
  `urn:mtb-formular:patient-id` and `urn:mtb-formular:diagnosis-id`. A real deployment should configure
  the site's system.
- **HAPI version not checked against the newest release.** 8.6.0 resolves and works. Checking Maven
  Central for a newer version was blocked in this session (no direct network access, and the versions
  plugin was refused).
- The JDK on the build machine crashed again during a local build (SIGSEGV in `javac`). A rerun on the
  same code passed, and `comforge verify` passed on the delivered commits.

## Suggested next steps

- Add validation: `hapi-fhir-validation` with the MII packages (needs the missing packages listed when
  `data/kds` was checked: oncology 2027.0.0-ballot.1, `de.basisprofil.r4`, HL7 core/terminology), or the
  HL7 validator CLI in CI.
- Map the remaining parts: health insurance as `Coverage`, guideline status on a `ClinicalImpression`
  (MII MTB Behandlungsepisode), and grading/staging as `Observation`s referenced from
  `Condition.stage.assessment`, as the MII MTB model has them.
- Replace free-text coding systems in the form with URIs (e.g. TNM).
- Optionally add Woodstox for compact XML, and a JSON export (`newJsonParser()`), which is a one-line change.
