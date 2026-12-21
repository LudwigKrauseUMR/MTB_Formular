# MTB-132 — MTB-132 Page stays in the same position when saving

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance b65c31fdd1dd22b975b35e07676154f756532aaa775e14725182a61f5c74ac9e -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-132` |
| Issue | #63 |
| Specification digest | `bad7dfca4f0738ed5636f7f5a057652dd91cfd1646293541a034943ccc2efe10` (verified) |
| Base commit | `f042935d071ebca3f536310caedeabeb794a80aa` |
| Candidate commit | `cfcc8418ca9233a98f266574924fde0beee11e4c` |
| Candidate tree | `a6cd036585e5d109f9a393804d5ab248ccf0d8b5` |
| Validation | PASS at 2026-12-21T14:43:22.340Z |
<!-- /comforge:observed provenance -->

## Changed behavior

Specification (issue #63): the page stays in exactly the same position when a save button is clicked; it must not align to
the box that was saved.

Cause: `scroll-position.js` only kept the position for the section buttons of the diagnosis form (`save:<section>`). The
plain Save buttons on the Allgemein, NGS-Bericht and other part pages fell back to the `#section` in the address, which
scrolls that section to the top of the window.

What changed:

- **Every save button keeps the position** when the next page shows its form again, also when the form comes back with
  errors. The clicked button stays at the same place in the window. Code: `src/main/resources/static/js/scroll-position.js`.
- **The "saved" message is in the bottom right corner of the window** after such a save. At the top of the page it would
  push the content down, and it would be out of sight on a scrolled page. Code: `src/main/resources/static/css/app.css`.
- **Unchanged:** "Save diagnosis" on the diagnosis page still opens the details from the top, because that is another page.

Rejected: restoring only the old scroll value, because messages above the button change the height of the page, so the
boxes would still move; saving without reloading the page, for the reasons in decision 0011, which this ticket extends.

Browser check (Playwright with Chromium, window 1300 x 800), position of the clicked button before and after:

| Page | Cases | Largest shift |
|---|---|---|
| NGS-Bericht | TMB, MSI and HRD-Score at different heights, MSI with an invalid value, the main form | 0.3 px |
| Allgemein | Tumorboard, Einwilligung, Vortherapie, ECOG, Probe, diagnosis section, whole diagnosis | 0 px |
| Follow-up page | Save | 0 px |
| Diagnosis edit page | Section save | 0 px |

The message was visible in the window in every case that shows one. No script errors.

Tests: `MtbDiagnosisControllerTest.scrollScriptKeepsTheClickedSaveButtonInPlace`,
`EpisodeControllerTest.everyFormOnThePagesWithSeveralFormsHasItsOwnAction` (the script finds a form by its action).
All 244 tests pass (`./mvnw -B test`), `comforge verify` PASS. No new dependencies.

FHIR example (`docs/fhir-examples/MTB-132-fhir-export.xml`): 35 resources, 9 errors, 121 warnings, 46 information, the same
numbers as in MTB-131. All errors are the known NCIt code system that is not on the terminology server. This ticket does
not touch the export.

## Validation

<!-- comforge:observed gates b65c31fdd1dd22b975b35e07676154f756532aaa775e14725182a61f5c74ac9e -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed b65c31fdd1dd22b975b35e07676154f756532aaa775e14725182a61f5c74ac9e -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed b65c31fdd1dd22b975b35e07676154f756532aaa775e14725182a61f5c74ac9e -->
7 file(s) changed, +2202 −7.

| Path | Change | + | − |
|---|---|---|---|
| `docs/decisions/0011-section-save-stays-in-edit-form.md` | modified | 6 | 0 |
| `docs/fhir-examples/MTB-132-fhir-export.xml` | added | 2097 | 0 |
| `docs/fhir-examples/MTB-132-fhir-validation.xml` | added | 1 | 0 |
| `src/main/resources/static/css/app.css` | modified | 3 | 0 |
| `src/main/resources/static/js/scroll-position.js` | modified | 68 | 7 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/EpisodeControllerTest.java` | modified | 14 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisControllerTest.java` | modified | 13 | 0 |
<!-- /comforge:observed changed -->

## Limitations

- If the page becomes so short after saving that the browser cannot scroll that far, it stops at the end of the page.
- After Enter in a field, the start of the form is kept in place instead of the visible Save button.
- Without JavaScript, the page still goes to the saved section.
- The Maven build does not run a browser, so the scrolling itself is only checked by hand with Playwright.
- "+ Add" and "Remove" on the Allgemein, NGS-Bericht and other part pages still go to the section or the top of the page.
  The specification only names the save buttons.

Next steps: keep the position for "+ Add" and "Remove" on those pages too.
