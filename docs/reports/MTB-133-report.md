# MTB-133 — MTB-133 Scroll position still jumps when saving NGS-Bericht parts

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance d28f000fe2ff364bac072df40b41744b102e605ea3f863b8d151f09f264cc5ae -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-133` |
| Issue | #65 |
| Specification digest | `7e7e170da513242e67c0d659611498d4aa0059b91384df61e6aa797ed1bcf789` (verified) |
| Base commit | `d661807c665df05610eda47d7a78aeaebdeaea77` |
| Candidate commit | `85af014ad8f33d3b2fbcba4e1d9cae91a4cf163c` |
| Candidate tree | `8054f794f8402fea8678d7e5529eeb55ac4f82b1` |
| Validation | PASS at 2026-12-22T05:53:00.988Z |
<!-- /comforge:observed provenance -->

## Changed behavior

Specification (issue #65): the browser's scroll position still jumps up when clicking Save in the parts below the
NGS-Bericht, like BRCAness; it must stay in exactly the same position.

**Cause.** The code of MTB-132 was correct, but the browser did not run it. The app sent `/js/scroll-position.js`
without `Cache-Control`. A browser then guesses how long its copy stays fresh, about a tenth of the file's age, so a
copy from before MTB-132 could be used for more than a day. The old script does nothing for these Save buttons, and the
page follows the `#ngs-…-brcaness` of the address. Reproduced with Playwright (Chromium 1255, window 1300 x 850) by
serving yesterday's script, on a patient with two NGS-Berichte:

| Script the browser runs | BRCAness, NGS-Bericht 1 | BRCAness, NGS-Bericht 2 | MSI, NGS-Bericht 1 | MSI, NGS-Bericht 2 |
|---|---|---|---|---|
| Old copy from the cache (before this ticket) | button 400 → 161 px, page first at the top | 400 → 162 | 600 → 195 | 600 → 196 |
| Current script | 400 → 400 | 400 → 400 | 600 → 600 | 600 → 600 |
| Old copy in the cache, with this ticket | 400 → 400 | 400 → 400 | 600 → 600 | 600 → 600 |

The full Chromium and the headless shell gave the same results with the current script.

**Fix.** Scripts and stylesheets are linked with a hash of their content, for example
`/js/scroll-position-e10146d91b02c1be8c2954c93fdd61ed.js` (Spring's resource chain,
`spring.web.resources.chain.strategy.content`). A changed file gets a new address, so no browser can use an old copy.
All files are also sent with `Cache-Control: no-cache`: the browser asks the app each time and gets "304 not modified"
when nothing changed. That covers files that are not linked through Thymeleaf. Code: `src/main/resources/application.properties`.
The test settings (`src/test/resources/application.properties`, which replace the app's settings in tests) have the same
lines, so the tests see the same links as the browser.

Rejected: a version number in the templates, which someone would have to raise by hand on every change; changing
`scroll-position.js` again, which would not help while the old copy is in use.

Tests: `MtbDiagnosisWebFlowTest.scriptsAndStylesheetsAreLinkedByTheirContentSoNoOldCopyIsUsed` (hashed links, headers, ETag);
the existing page tests now expect the hashed names. Decision 0011 has a paragraph for MTB-133. No new dependencies.

FHIR example (`docs/fhir-examples/MTB-133-fhir-export.xml`): 35 resources, 9 errors, 121 warnings, 46 information, as in
MTB-132. All errors are the known NCIt code system that is not on the terminology server. This ticket does not touch
the export.

Checks: 245 tests pass (`./mvnw -B test`), `comforge verify` PASS.

## Validation

<!-- comforge:observed gates d28f000fe2ff364bac072df40b41744b102e605ea3f863b8d151f09f264cc5ae -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed d28f000fe2ff364bac072df40b41744b102e605ea3f863b8d151f09f264cc5ae -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed d28f000fe2ff364bac072df40b41744b102e605ea3f863b8d151f09f264cc5ae -->
8 file(s) changed, +2144 −6.

| Path | Change | + | − |
|---|---|---|---|
| `docs/decisions/0011-section-save-stays-in-edit-form.md` | modified | 6 | 0 |
| `docs/fhir-examples/MTB-133-fhir-export.xml` | added | 2097 | 0 |
| `docs/fhir-examples/MTB-133-fhir-validation.xml` | added | 1 | 0 |
| `src/main/resources/application.properties` | modified | 6 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/EpisodeControllerTest.java` | modified | 1 | 1 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisControllerTest.java` | modified | 5 | 5 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisWebFlowTest.java` | modified | 23 | 0 |
| `src/test/resources/application.properties` | modified | 5 | 0 |
<!-- /comforge:observed changed -->

## Limitations

- Browsers that already hold an old copy of a page's HTML (not only of the script) show it until it is reloaded. Pages
  are generated on every request, so this only applies to a tab that stays open; reloading it once is enough.
- The scrolling itself is checked in a real browser by hand (Playwright); the Maven build only checks the links and
  headers.
- Every file is checked with the app on each page load. On this local app that costs about a millisecond per file; on a
  slow network, a long cache time for the hashed addresses would be faster.

Next steps: none needed for the scrolling. "+ Add" and "Remove" on the part pages still move the page (see MTB-132).
