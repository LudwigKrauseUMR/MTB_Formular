# MTB-127 — MTB-127 Allgemein: one scrollable page for Einwilligung, Vortherapie, Probe, ECOG and Diagnose

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance 736bb3ac77378a76b2473d2de2b86f1edeac52f191e6ee139ba47931a7151f99 -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-127` |
| Issue | #53 |
| Specification digest | `10fccf20da6106c8225d7f4aba62e1ae1a6e464d5ec9a10c671c7e84d2ad22df` (verified) |
| Base commit | `65e125199785f0c1cb3d2b7d5358c7571333f29e` |
| Candidate commit | `5a972211615f311cdd69fe1808d2b5b80ebe16a6` |
| Candidate tree | `a3888320a698030e7da48af5a5f91c6f5fbcbd4f` |
| Validation | PASS at 2026-12-18T10:59:44.148Z |
<!-- /comforge:observed provenance -->

## Changed behavior

Specification (issue #53): "in webGUI navigation left side move Einwilligung, Vortherapie, probe, ECOG and Diagnose
under Allgemein, make it so that all the contents of these mentioned data types are openeed and scrollable". The
owner chose, when asked, "one scrollable page": clicking Allgemein opens one page with the Tumorboard's own fields
plus all entries of the five, expanded, one below the other; the five navigation entries jump to their section.

What a user can do now:

- **Navigation:** each Molekulares Tumorboard has "Allgemein" (the former "General") as a node with Einwilligung,
  Diagnose, Vortherapie, ECOG and Probe below it, each with its count. They link to `/episodes/{pk}/allgemein#<slug>`.
  Diagnose keeps its diagnoses and their form sections below it. The other parts are unchanged. On a part's own page
  its Allgemein entry is highlighted.
- **Allgemein page** `/episodes/{pk}/allgemein`: Molekulares Tumorboard (Anmeldedatum, Save), Einwilligung, Diagnose
  (each diagnosis' whole content read-only: diagnosis, type history, grading, staging, Tumorausbreitung, WHO grade,
  germline codes, histology, notes; Edit link; "+ New diagnosis"), Vortherapie, ECOG, Probe: all open, one below the
  other, in the model's order. The four parts are editable with their usual form (dropdowns, Tumorzellgehalt hint).
- **Return to the section:** Save, "+ Add" and "Remove" on the page come back to the Allgemein page at that part's
  section; errors are shown there (400). Saving the Tumorboard's fields returns to `#tumorboard`.
- The Molekulares Tumorboard overview links its Diagnose, Einwilligung, Vortherapie, ECOG and Probe rows to the
  Allgemein sections.

Design (decision 0020): one form per part (not one form for all, so one invalid entry does not block the others);
diagnoses read-only on the page (the diagnosis form with 11 sections and row actions is too large to repeat);
diagnosis content and part form became Thymeleaf fragments shared with their own pages, so the pages cannot drift
apart. The navigation panel already scrolls on its own (sticky, own scrollbar). No new dependency.

Spec → code → tests:

| Part | Code | Tests |
|---|---|---|
| Five entries under Allgemein | `navigation.html` (`allgemeinLink`), `EpisodePartType.ALLGEMEIN` | `EpisodeControllerTest.detailShowsTheTreeWithEveryFirstDegreePart`, `PatientControllerTest`, `MtbDiagnosisControllerTest` |
| One page, all open | `EpisodeController.allgemein`, `episodes/allgemein.html`, fragments in `mtb-diagnoses/detail.html` and `episodes/parts.html` | `allgemeinShowsAllContentsOnOnePage`, `allgemeinOfUnknownEpisodeIs404` |
| Editing on the page | `EpisodeController.saveParts`/`update` with `back=allgemein` | `partSavedOnTheAllgemeinPageReturnsThere`, `addAndErrorsOnTheAllgemeinPageStayThere`, `unknownReturnPageIs400`, `tumorboardFieldsSavedOnTheAllgemeinPageReturnThere` |

Checked in the running app with the sample data (Playwright): the six sections in order, the navigation entries under
Allgemein, a jump to Probe, adding and saving an ECOG entry on the page (back at `#ecog`, "ECOG saved."), and the
diagnosis content with its sections.

Full `./mvnw -B test`: 212 tests, 0 failures. `comforge verify`: PASS.

FHIR export example (`docs/fhir-examples/MTB-127-fhir-export.xml`, validated on localhost:8083,
`MTB-127-fhir-validation.xml`): 13 resources; 1 error, 35 warnings, 6 information, the same as MTB-126 (this ticket
does not change the export). The one error is the known NCIt code system URL on `Condition.stage[4]`.

## Validation

<!-- comforge:observed gates 736bb3ac77378a76b2473d2de2b86f1edeac52f191e6ee139ba47931a7151f99 -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed 736bb3ac77378a76b2473d2de2b86f1edeac52f191e6ee139ba47931a7151f99 -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed 736bb3ac77378a76b2473d2de2b86f1edeac52f191e6ee139ba47931a7151f99 -->
15 file(s) changed, +952 −56.

| Path | Change | + | − |
|---|---|---|---|
| `README.md` | modified | 8 | 0 |
| `docs/decisions/0020-allgemein-page.md` | added | 42 | 0 |
| `docs/fhir-examples/MTB-127-fhir-export.xml` | added | 551 | 0 |
| `docs/fhir-examples/MTB-127-fhir-validation.xml` | added | 1 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/EpisodePartType.java` | modified | 11 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/EpisodeController.java` | modified | 106 | 11 |
| `src/main/resources/static/css/app.css` | modified | 5 | 0 |
| `src/main/resources/templates/episodes/allgemein.html` | added | 57 | 0 |
| `src/main/resources/templates/episodes/detail.html` | modified | 3 | 2 |
| `src/main/resources/templates/episodes/parts.html` | modified | 17 | 8 |
| `src/main/resources/templates/mtb-diagnoses/detail.html` | modified | 20 | 12 |
| `src/main/resources/templates/navigation.html` | modified | 35 | 18 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/EpisodeControllerTest.java` | modified | 94 | 3 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisControllerTest.java` | modified | 1 | 1 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/PatientControllerTest.java` | modified | 1 | 1 |
<!-- /comforge:observed changed -->

## Limitations

- Each part on the Allgemein page is its own form: saving one discards unsaved changes in the others.
- Diagnoses are read-only on the page; editing opens the diagnosis form.
- The order on the page follows the model and the navigation (Einwilligung, Diagnose, Vortherapie, ECOG, Probe), not
  the order in the issue text.
- The part pages `/episodes/{pk}/parts/{slug}` and `/episodes/{pk}/edit` still exist (no navigation link for the
  Allgemein parts and the edit page).
- The known NCIt error on `Condition.stage` is still open.

Suggested next steps: a warning before leaving the page with unsaved changes; the same one-page view for the
remaining parts if wanted.
