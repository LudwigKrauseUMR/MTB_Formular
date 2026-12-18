# MTB-123 — MTB-123 Patient as top level in the GUI and search over all fields

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance 1c14e4c7a2706a8e127edf7e84535bf596c0ee896803b58333a94f29e158131f -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-123` |
| Issue | #45 |
| Specification digest | `d81aa558f4941035a7bc61d0a29773d8fa590b7cbdfc0be2213ebc665968e975` (verified) |
| Base commit | `9a1ae3d23c47483a547f3feb29ce8c0f18ba12c6` |
| Candidate commit | `bc7288638ec0b871e85719dfcdc49619a1920d35` |
| Candidate tree | `8b4252251d9ffe75f012606e204e12e6b4eb678c` |
| Validation | PASS at 2026-12-18T07:13:53.401Z |
<!-- /comforge:observed provenance -->

## Changed behavior

Issue #45: the patient is the top level of the GUI, a patient can have several episodes of care, and a search
finds any stored value, the field picked from a dropdown.

**Patients.** `/` now opens `/patients`, the patient list (patient ID, sex, date of birth, number of episodes and
diagnoses). "New patient" stores a patient with its ID. A patient's page `/patients/{pk}` shows its data (read-only,
entered in the diagnosis form as before) and its episodes of care; "New episode" (`/episodes/new?patient={pk}`)
adds a further episode with the patient fixed. The episode page links back to its patient.

**Navigation tree.** Its root is now the patient, with all its episodes (labelled by Anmeldedatum), each with the
MTB-122 subtree (General, Einwilligung, Diagnose with form sections, Vortherapie … Follow-up, deeper model classes
without form) and "+ New episode". Only the episode shown is open; on the patient page all are closed.

**Search** (`/search`, header link). A dropdown with groups lists every stored field: Patient (ID, sex, date of
birth, date of death, vital status, age, health insurance type and ID, municipality code, managing site), Episode
(Anmeldedatum), Diagnosis (ID, recorded on, ICD-10 code and version, topography, type and date, grading date and
code, staging date, method, TNM T/N/M, other classification, guideline treatment status, Tumorausbreitung
Erstdiagnose and MTB, WHO grade ZNS, germline code, histology, notes) and every field of the eight episode parts:
53 fields, or "All fields". A value is found when it contains the text, ignoring case; dates match as `22.09.2026` and
`2026-09-22`; coded values match by code or label at word start ("male" does not find "Female"). A field without text
lists all its values. Hits show the patient, where the value is (linked: patient, episode, part form or diagnosis),
the field and the value; at most 500 are shown.

### Design decisions

Recorded in `docs/decisions/0016-patient-top-level-and-search.md`; follows 0006 (patient data in the diagnosis form)
and 0015 (episode input, generic part metadata).

- No data model change: episodes already belong to a patient (MTB-121), so several episodes per patient only needed
  pages and the tree.
- One field catalogue (`SearchService`) feeds both the dropdown and the matching; part fields come from
  `EpisodePartType`, so fields added to a part form become searchable without further code.
- Search in memory over the loaded entities. Rejected: ~80 hand-written queries (formatted dates and code labels are
  not in the columns), and a search index library (new dependency for a small database).
- No new dependencies.

### Specification → code → tests

| Specification | Code | Tests |
|---|---|---|
| Patient as top level of the GUI | `PatientController`, `PatientService`, `patients/*.html`, `HomeController`, header | `PatientControllerTest` (list, empty, page, new/400/duplicate, 404), `MtbDiagnosisControllerTest.rootRedirectsToThePatientList` |
| One patient, several episodes | `/episodes/new?patient=`, `EpisodeController.newForm`, patient page | `PatientControllerTest.newEpisodeForThePatientFixesItsId`, `PatientServiceTest.patientWithTwoEpisodesAndItsNavigation` |
| Tree starting at the patient | `navigation.html` (`tree`, `episodeNode`), `PatientNavigation`, `EpisodeService.patientNavigation` | `PatientControllerTest.patientPageShows…`, `episodePageOpensOnlyItsEpisodeBelowThePatient`, `EpisodeControllerTest`, `MtbDiagnosisControllerTest` tree tests |
| Search any value over all data, every field | `SearchService`, `SearchController`, `search.html` | `SearchServiceTest.everyFieldOfAFullyFilledPatientIsFoundAndOffered` (every field of the dropdown finds its value), `findsSampleValuesInTheirField`, `allFieldsDatesInBothFormsAndCodedValuesByWordStart`, `patientWithSeveralEpisodesIsSearchedInEach` |
| Field picked from a dropdown | `search.html` (`<select>` with `<optgroup>`s) | `SearchControllerTest` (groups, selection kept, hits with links, nothing found, truncated, 400 for unknown field / too long text) |

All web tests share one configuration (same controllers and mocks), so Spring keeps one cached context. Full suite:
192 tests, 0 failures (`./mvnw -B test`); `comforge verify` PASS.

### Checks in the running app

On a copy of the real database (port 8091, Playwright): the start page is the patient list; a second episode was
added to SAMPLE-GBM-01 through "New episode"; its patient page and tree show both episodes; the search
"Wirkstoffe" + "temo" found Temozolomid in "Episode 22.09.2026 › Vortherapie 1"; "All fields" + "1968" found the
date of birth; the dropdown has 54 options; all 35 links on the visited pages answer 200.

### FHIR export example

`docs/fhir-examples/MTB-123-fhir-export.xml` (every form field filled, repeatable sections twice) validated against
the local MII validator: `docs/fhir-examples/MTB-123-fhir-validation.xml` with 1 error, 15 warnings, 6 information,
the same as MTB-121 and MTB-122; the export is not changed by this ticket.

- Error: NCIt system URL on `Condition.stage[4].type` unknown to the terminology server (since MTB-118).
- Warnings: 4× dom-6 (no narrative), 3× SNOMED CT edition 20260301 unknown, 3× several matching MII profiles for an
  Observation, 3× observation without performer, 1× without effective[x], 1× Condition category not in the FHIR
  value set.

## Validation

<!-- comforge:observed gates 1c14e4c7a2706a8e127edf7e84535bf596c0ee896803b58333a94f29e158131f -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed 1c14e4c7a2706a8e127edf7e84535bf596c0ee896803b58333a94f29e158131f -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed 1c14e4c7a2706a8e127edf7e84535bf596c0ee896803b58333a94f29e158131f -->
42 file(s) changed, +1917 −66.

| Path | Change | + | − |
|---|---|---|---|
| `README.md` | modified | 10 | 1 |
| `docs/decisions/0016-patient-top-level-and-search.md` | added | 41 | 0 |
| `docs/fhir-examples/MTB-123-fhir-export.xml` | added | 313 | 0 |
| `docs/fhir-examples/MTB-123-fhir-validation.xml` | added | 1 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/patient/PatientForm.java` | added | 27 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/patient/PatientNavigation.java` | added | 12 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/patient/PatientSummary.java` | added | 8 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/patient/PatientView.java` | added | 12 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/patient/package-info.java` | added | 2 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/search/SearchField.java` | added | 8 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/search/SearchHit.java` | added | 8 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/search/SearchResult.java` | added | 7 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/search/package-info.java` | added | 2 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/repository/MtbDiagnosisRepository.java` | modified | 3 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/repository/MtbPatientRepository.java` | modified | 4 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/EpisodeService.java` | modified | 30 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/PatientNotFoundException.java` | added | 15 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/PatientService.java` | added | 98 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/SearchService.java` | added | 325 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/EpisodeController.java` | modified | 17 | 4 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/HomeController.java` | modified | 2 | 2 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisController.java` | modified | 7 | 2 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/PatientController.java` | added | 84 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/SearchController.java` | added | 59 | 0 |
| `src/main/resources/static/css/app.css` | modified | 6 | 0 |
| `src/main/resources/templates/episodes/detail.html` | modified | 3 | 2 |
| `src/main/resources/templates/episodes/form.html` | modified | 6 | 5 |
| `src/main/resources/templates/episodes/parts.html` | modified | 1 | 1 |
| `src/main/resources/templates/fragments.html` | modified | 4 | 2 |
| `src/main/resources/templates/mtb-diagnoses/detail.html` | modified | 1 | 1 |
| `src/main/resources/templates/mtb-diagnoses/form.html` | modified | 1 | 1 |
| `src/main/resources/templates/navigation.html` | modified | 62 | 39 |
| `src/main/resources/templates/patients/detail.html` | added | 53 | 0 |
| `src/main/resources/templates/patients/form.html` | added | 30 | 0 |
| `src/main/resources/templates/patients/list.html` | added | 42 | 0 |
| `src/main/resources/templates/search.html` | added | 54 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/PatientServiceTest.java` | added | 84 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/SearchServiceTest.java` | added | 148 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/EpisodeControllerTest.java` | modified | 10 | 1 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisControllerTest.java` | modified | 13 | 4 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/PatientControllerTest.java` | added | 181 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/SearchControllerTest.java` | added | 123 | 0 |
<!-- /comforge:observed changed -->

## Limitations

- The search loads all patients' data per request; fine for this database, slow for many thousands of patients.
- Matching is "contains" (coded values: word start); no wildcards, no combining several fields, no ranges for dates
  or numbers.
- At most 500 hits are shown.
- Diagnoses whose patient has no patient row would not be searched (none exist since MTB-108/MTB-122 linking).
- Patient data is still edited only in the diagnosis form; patients and episodes cannot be deleted from their pages.
- The FHIR validation error (NCIt URL) and warnings listed above remain from earlier tickets.

## Suggested next steps

- Edit patient data on the patient page (sharing the MV64e patient form with the diagnosis form).
- Search with several conditions (field AND field) and date ranges, if the database grows a query-based search.
- Deleting patients and episodes with a confirmation.
- Fix the NCIt system URL in the staging export (MTB-118 follow-up).
