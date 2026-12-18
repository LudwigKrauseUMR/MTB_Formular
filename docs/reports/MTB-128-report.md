# MTB-128 — MTB-128 Editable diagnoses and FHIR export on the Allgemein page

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance 65c243e13159ffc8067039efd03a9834b3ae2d30a02e3e4d54fe4c32c264d109 -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-128` |
| Issue | #55 |
| Specification digest | `5f8fe5a9beeb4c3e70aa0885af65c83c60949065b5a5c6f0b18a01a46861059a` (verified) |
| Base commit | `3f20d9c6868a6a51a0ef7a7513df42c51f0dd803` |
| Candidate commit | `90b761b931bc6fe0c9fac8025624a0873e1fd0dc` |
| Candidate tree | `fd5d430077bc4502cc592ff87ae53cd8a8e1722a` |
| Validation | PASS at 2026-12-18T13:23:16.052Z |
<!-- /comforge:observed provenance -->

## Changed behavior

Specification (issue #55): keep diagnoses open for editing, no contents overview when clicking the Molekulares
Tumorboard in the navigation, FHIR export and validation buttons on the Allgemein page covering Diagnose,
Einwilligung, Vortherapie, ECOG and Probe "for the content so far available". During the ticket the owner added:
export only what is below Allgemein in the navigation, not the whole possible data content, and include example
runs against the local FHIR validator (localhost:8083).

What a user can do now:

- **Edit diagnoses on the Allgemein page.** Every diagnosis of the Tumorboard is shown with its full form (the same
  fragment as the diagnosis page, `mtb-diagnoses/form :: diagnosisForm`, section ids `diagnosis-<pk>-<section>`).
  Save, section saves ("Saved." only in that diagnosis) and add/remove rows return to the Allgemein page at that
  diagnosis; validation errors show the page again with 400 and the posted values. `back` other than `allgemein`
  gives 400. Code: `AllgemeinPage` (new, the page model for both controllers), `MtbDiagnosisController.update`,
  `episodes/allgemein.html`. Tests: `MtbDiagnosisControllerTest` (`savingOnTheAllgemeinPage…`, `sectionSave…`,
  `rowActionAndErrors…`, `savedMark…`, `unknownReturnPage…`), `EpisodeControllerTest.allgemeinShowsAllContentsOnOnePage`.
- **No contents overview.** The Tumorboard link in the navigation opens Allgemein; `GET /episodes/{pk}` redirects
  there (404 if unknown); `episodes/detail.html` is removed; creating or editing a Tumorboard returns to Allgemein.
  Tests: `EpisodeControllerTest.episodeOpensOnItsAllgemeinPage`, `treeShowsEveryFirstDegreePart`.
- **Export and validate the Tumorboard.** "Export FHIR XML" (`GET /episodes/{pk}/fhir.xml`,
  `MTB-tumorboard-<pk>.xml`) and "Validate FHIR (MII)" (`GET /episodes/{pk}/validation`, 502 if the validator is not
  reachable) on the Allgemein page. The Bundle holds the patient once, every diagnosis (Condition, Tumorausbreitung
  and WHO grade Observations) and the Einwilligung, ECOG and Probe entries, with the same ids as the diagnosis
  export (`MtbFhirExportService.toEpisodeBundle`, `FhirValidationService.validateEpisode`). The validation page is
  shared with the diagnosis validation. Each diagnosis keeps its own export/validate buttons. Tests:
  `MtbFhirExportServiceTest.exportsTheWholeTumorboard`, `FhirValidationServiceTest.validatesTheTumorboardExport`,
  `EpisodeControllerTest.tumorboardFhirExport…`, `tumorboardValidation…`.

Design decisions (decision 0021): one helper `AllgemeinPage` assembles the page for both controllers, so forms posted
from it can be shown again with their errors; the diagnosis form's editors are shared
(`MtbDiagnosisController.registerEditors`) because without them the Allgemein page printed dates as
`Tue Jun 17 …`, which a date input shows empty and a save would have cleared (found in the browser check, fixed,
then confirmed: saving a diagnosis unchanged from Allgemein leaves its export identical). Rejected: an edit link per
diagnosis (MTB-127 state, not what the spec asks), exporting all Tumorboard parts (outside the owner's addition).

Checks: 224 tests pass (`./mvnw -B test`), `comforge verify` PASS. Browser check (Playwright, sample data):
Tumorboard link and `/episodes/1` open Allgemein; add-grading, section save and Save on the embedded diagnosis stay
on Allgemein ("Diagnosis updated."); export 12 entries; validation page shows the validator result.

FHIR examples, all validated on localhost:8083 (files in `docs/fhir-examples/`):

| Example | Resources | Errors | Warnings | Information |
|---|---|---|---|---|
| Full example, diagnosis export (`MTB-128-fhir-export.xml`) | 13 | 1 | 35 | 6 |
| Full example, Tumorboard export with a second diagnosis (`MTB-128-tumorboard-fhir-export.xml`) | 14 | 1 | 38 | 6 |
| Sample SAMPLE-GBM-01 Tumorboard (`MTB-128-samples/`) | 12 | 1 | 31 | 3 |
| Sample SAMPLE-NSCLC-01 Tumorboard | 10 | 1 | 25 | 5 |
| Sample SAMPLE-CRC-01 Tumorboard | 7 | 1 | 17 | 4 |
| Sample SAMPLE-BC-01 Tumorboard | 9 | 1 | 23 | 5 |

The one error in every run is the known one from earlier tickets: the NCIt code system URL
`https://nih-ncpi.github.io/ncpi-fhir-ig/CodeSystem-ncit.html` on the Tumorausbreitung stage type of the Condition is
not known to the terminology server. Warnings are the known kinds (dom-6 narrative, no performer/effective, SNOMED
version not loaded, condition category value set, Patient vs. PatientPseudonymisiert ambiguity). This ticket adds no
new errors.

## Validation

<!-- comforge:observed gates 65c243e13159ffc8067039efd03a9834b3ae2d30a02e3e4d54fe4c32c264d109 -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed 65c243e13159ffc8067039efd03a9834b3ae2d30a02e3e4d54fe4c32c264d109 -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed 65c243e13159ffc8067039efd03a9834b3ae2d30a02e3e4d54fe4c32c264d109 -->
31 file(s) changed, +3424 −205.

| Path | Change | + | − |
|---|---|---|---|
| `README.md` | modified | 11 | 2 |
| `docs/decisions/0021-allgemein-editable-diagnoses-and-tumorboard-export.md` | added | 45 | 0 |
| `docs/fhir-examples/MTB-128-fhir-export.xml` | added | 551 | 0 |
| `docs/fhir-examples/MTB-128-fhir-validation.xml` | added | 1 | 0 |
| `docs/fhir-examples/MTB-128-samples/SAMPLE-BC-01-tumorboard-fhir-export.xml` | added | 408 | 0 |
| `docs/fhir-examples/MTB-128-samples/SAMPLE-BC-01-tumorboard-fhir-validation.xml` | added | 1 | 0 |
| `docs/fhir-examples/MTB-128-samples/SAMPLE-CRC-01-tumorboard-fhir-export.xml` | added | 303 | 0 |
| `docs/fhir-examples/MTB-128-samples/SAMPLE-CRC-01-tumorboard-fhir-validation.xml` | added | 1 | 0 |
| `docs/fhir-examples/MTB-128-samples/SAMPLE-GBM-01-tumorboard-fhir-export.xml` | added | 468 | 0 |
| `docs/fhir-examples/MTB-128-samples/SAMPLE-GBM-01-tumorboard-fhir-validation.xml` | added | 1 | 0 |
| `docs/fhir-examples/MTB-128-samples/SAMPLE-NSCLC-01-tumorboard-fhir-export.xml` | added | 441 | 0 |
| `docs/fhir-examples/MTB-128-samples/SAMPLE-NSCLC-01-tumorboard-fhir-validation.xml` | added | 1 | 0 |
| `docs/fhir-examples/MTB-128-tumorboard-fhir-export.xml` | added | 583 | 0 |
| `docs/fhir-examples/MTB-128-tumorboard-fhir-validation.xml` | added | 1 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/FhirValidationService.java` | modified | 12 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MtbFhirExportService.java` | modified | 53 | 8 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/AllgemeinPage.java` | added | 116 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/DiagnosisFormSupport.java` | modified | 15 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/EpisodeController.java` | modified | 83 | 83 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisController.java` | modified | 50 | 12 |
| `src/main/resources/templates/episodes/allgemein.html` | modified | 24 | 6 |
| `src/main/resources/templates/episodes/detail.html` | deleted | 0 | 53 |
| `src/main/resources/templates/mtb-diagnoses/form.html` | modified | 32 | 21 |
| `src/main/resources/templates/mtb-diagnoses/validation.html` | modified | 7 | 6 |
| `src/main/resources/templates/navigation.html` | modified | 3 | 2 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/FhirValidationServiceTest.java` | modified | 16 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MtbFhirExportServiceTest.java` | modified | 45 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/EpisodeControllerTest.java` | modified | 64 | 7 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisControllerTest.java` | modified | 80 | 1 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisWebFlowTest.java` | modified | 3 | 1 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/PatientControllerTest.java` | modified | 5 | 2 |
<!-- /comforge:observed changed -->

## Limitations

- Vortherapie is not in the Tumorboard export: it has no FHIR mapping yet (the Allgemein page says so). A mapping
  is a separate ticket.
- The known NCIt code-system error (Condition stage type) remains in every export; fixing it is outside this spec.
- Each form on the Allgemein page is posted on its own: unsaved changes in one form are lost when another is saved.
  With many diagnoses the page gets long.
- The Molekulares Tumorboard itself (episode of care) is not exported as a FHIR resource; the Bundle only collects
  the contents under Allgemein.

Next steps: FHIR mapping for Vortherapie; correct NCIt system URL for the stage type; optionally warn about unsaved
changes before leaving a form on the Allgemein page.
