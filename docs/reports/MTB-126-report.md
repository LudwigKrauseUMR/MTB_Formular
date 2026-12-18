# MTB-126 — MTB-126 Tumorzellgehalt hint, diagnoses only within a Molekulares Tumorboard

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance d4477bb9e08a936aa487ebf3c3af474b3f430ad27f8c15842f6fef28427b4899 -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-126` |
| Issue | #51 |
| Specification digest | `5be10b2af54fc9deafbab88829c7abf21a2e4f4d14d3a367831285d537fa292e` (verified) |
| Base commit | `8f28a0851c7d48831fef4a1776686be8157b7044` |
| Candidate commit | `34cd11bd67f9beba82fb339aa08c36b2f208c362` |
| Candidate tree | `8e90c5d7b833a2a3edbc24aaf50351feb5d4ab40` |
| Validation | PASS at 2026-12-18T10:10:42.010Z |
<!-- /comforge:observed provenance -->

## Changed behavior

Specification (issue #51): "create hint in the webgui next to the entry field for tumorzellgehalt explaining the
unit of measuremtn with example, take out patient from diagnoses form, take out diagnoses from top banner links,
diagnose can only be created from within patietns MTB_EpisodeofCare, rename Episode in gui to Molekulares
Tumorboard, keep the dates of Molekulares Tumorbaord in navigation links on the left side".

What changed, requirement by requirement:

| Requirement | Behaviour now | Code | Tests |
|---|---|---|---|
| Tumorzellgehalt unit hint | Right below the field: "Einheit: Prozent (%), Anteil der Tumorzellen an allen Zellen der Probe, 0 bis 100. Beispiel: 70 % Tumorzellen → 70 eingeben (nicht 0.7); Dezimalpunkt: 35.5. FHIR: valueQuantity in UCUM "%" (Profil mii-pr-mtb-tumorzellgehalt)." Linked to the input with `aria-describedby`. | `PartField.help`/`withHelp`, `MiiMtbRelease.TUMORZELLGEHALT_HELP`, `episodes/parts.html` | `EpisodeControllerTest.tumorzellgehaltShowsItsUnitWithAnExample` |
| Patient out of the diagnosis form | No patient section, no "Patient" section link; one line names the patient (link). Nothing of `patient.*` is bound; create takes the episode's patient, update keeps the stored one. | `MtbDiagnosisController`, `mtb-diagnoses/form.html`, `navigation.html`, `FormSections` | `MtbDiagnosisControllerTest` (`diagnosisFormHasNoPatientField`, `newFormHasNoPatientInput`, `postedPatientIdIsIgnored`, `updateKeepsTheDiagnosisPatient`) |
| Diagnoses out of the top banner | Banner: Patients, New patient, Molekulare Tumorboards, Search. The list `/mtb-diagnoses` stays reachable by URL (no "New diagnosis" button there); deleting a diagnosis returns to its Molekulares Tumorboard. | `fragments.html`, `mtb-diagnoses/list.html`, `MtbDiagnosisController.delete` | `bannerHasNoDiagnosesLink`, `deleteRedirectsToTheMolekularesTumorboard` |
| Diagnosis only from within the patient's MTB_EpisodeOfCare | `/mtb-diagnoses/new` and `POST /mtb-diagnoses` need the episode: without it 400, unknown 404. Entry points: "+ New diagnosis" in the tree and on the Molekulares Tumorboard page. | `MtbDiagnosisController.episodePatientId` | `diagnosisWithoutMolekularesTumorboardIsRejected`, `MtbDiagnosisWebFlowTest` (creates patient and episode first) |
| Rename Episode → Molekulares Tumorboard | All visible texts, page titles, flash messages and search labels (plural "Molekulare Tumorboards"). URLs, classes and tables keep "episode". | templates, `EpisodeController`, `SearchService`, `EpisodeNotFoundException` | `PatientControllerTest`, `EpisodeControllerTest`, `SearchServiceTest` |
| Keep the dates in the left navigation | Each node reads "Molekulares Tumorboard 10.02.2026" (Anmeldedatum); without date "(ohne Datum) #pk". | `navigation.html`, `patients/detail.html` | `PatientControllerTest` (tree order and labels) |

Design (decision 0019): the diagnosis' patient follows from where it is created, so the MTB-125 patient dropdown
(decision 0018) is superseded. Rejected: renaming URLs/classes (breaks links, no visible gain); removing the
diagnosis list page (not asked for); redirecting a new diagnosis without episode silently (400 states the rule).
No new dependency.

Checked in the running app (Playwright, in-memory database): banner without "Diagnoses", the tree labels
"Molekulares Tumorboard 10.02.2026", the Probe form shows the hint below both Tumorzellgehalt fields, the diagnosis
form has no patient input.

Full `./mvnw -B test`: 206 tests, 0 failures. `comforge verify`: PASS.

FHIR export example (`docs/fhir-examples/MTB-126-fhir-export.xml`, validated on localhost:8083,
`MTB-126-fhir-validation.xml`): entered through the GUI the new way (patient → Molekulares Tumorboard → "New
diagnosis"), with every diagnosis field plus two Einwilligungen, ECOGs and Proben; 13 resources. Result: **1 error, 35
warnings, 6 information**, the same as MTB-125. The one error is the known NCIt code system URL on
`Condition.stage[4]`, not caused by this ticket; the warnings are best-practice (narrative, performer, effective[x],
multiple matching patient profiles). The export is unchanged by this ticket apart from generated ids.

## Validation

<!-- comforge:observed gates d4477bb9e08a936aa487ebf3c3af474b3f430ad27f8c15842f6fef28427b4899 -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed d4477bb9e08a936aa487ebf3c3af474b3f430ad27f8c15842f6fef28427b4899 -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed d4477bb9e08a936aa487ebf3c3af474b3f430ad27f8c15842f6fef28427b4899 -->
31 file(s) changed, +842 −208.

| Path | Change | + | − |
|---|---|---|---|
| `README.md` | modified | 11 | 5 |
| `docs/decisions/0018-patient-dropdown-and-exported-episode-parts.md` | modified | 2 | 1 |
| `docs/decisions/0019-diagnosis-within-molekulares-tumorboard.md` | added | 38 | 0 |
| `docs/fhir-examples/MTB-126-fhir-export.xml` | added | 551 | 0 |
| `docs/fhir-examples/MTB-126-fhir-validation.xml` | added | 1 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/EpisodePartType.java` | modified | 2 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/PartField.java` | modified | 12 | 7 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/mii/MiiMtbRelease.java` | modified | 9 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/EpisodeNotFoundException.java` | modified | 1 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MtbDiagnosisService.java` | modified | 0 | 6 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/SearchService.java` | modified | 2 | 2 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/EpisodeController.java` | modified | 2 | 2 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/FormSections.java` | modified | 1 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisController.java` | modified | 30 | 29 |
| `src/main/resources/templates/episodes/detail.html` | modified | 2 | 2 |
| `src/main/resources/templates/episodes/form.html` | modified | 5 | 5 |
| `src/main/resources/templates/episodes/list.html` | modified | 5 | 5 |
| `src/main/resources/templates/episodes/parts.html` | modified | 8 | 5 |
| `src/main/resources/templates/fragments.html` | modified | 1 | 2 |
| `src/main/resources/templates/mtb-diagnoses/form.html` | modified | 5 | 22 |
| `src/main/resources/templates/mtb-diagnoses/list.html` | modified | 0 | 1 |
| `src/main/resources/templates/navigation.html` | modified | 4 | 5 |
| `src/main/resources/templates/patients/detail.html` | modified | 9 | 9 |
| `src/main/resources/templates/patients/form.html` | modified | 2 | 2 |
| `src/main/resources/templates/patients/list.html` | modified | 2 | 2 |
| `src/main/resources/templates/search.html` | modified | 1 | 1 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/SearchServiceTest.java` | modified | 3 | 3 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/EpisodeControllerTest.java` | modified | 20 | 2 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisControllerTest.java` | modified | 80 | 65 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisWebFlowTest.java` | modified | 24 | 13 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/PatientControllerTest.java` | modified | 9 | 9 |
<!-- /comforge:observed changed -->

## Limitations

- The diagnosis list `/mtb-diagnoses` still exists (reachable by URL, no menu link); the spec only removed the banner
  link.
- A diagnosis cannot be moved to another patient any more (before MTB-126 the patient ID could be changed in the
  form); to correct a wrong patient, delete and re-enter it within the right Molekulares Tumorboard.
- `GET /mtb-diagnoses/new` without episode answers 400 with the standard error page (no dedicated page).
- Code, URLs and tables still say "episode"; only the GUI says "Molekulares Tumorboard".
- The Tumorzellgehalt unit follows the profile (percent), although the MII package's own example (0.028 %) and
  logical model ("Anzahl Tumorzellen") are ambiguous; see the MTB-125 discussion. Stored fractions are not converted.
- The known NCIt error on `Condition.stage` is still open.

Suggested next steps: ask the MII MTB maintainers about percent vs. fraction for Tumorzellgehalt; a move-diagnosis
action if needed; fix the NCIt code system URL.
