# MTB-134 — MTB-134 Group TMB, HRD-Score, BRCAness and MSI under KomplexeBiomarker in the navigation

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance b5068cb750d92dbe6d21aa1ff575b4a4b45bd81f3e43fd52f37e842e54b64ac8 -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-134` |
| Issue | #67 |
| Specification digest | `8225ede92b7492fdb3af6a9e7f7be1fbbb2126b46ffd9d75f6236f084b8d9486` (verified) |
| Base commit | `9bdf33b0a2b4711800dde38cabb661906a6c25f6` |
| Candidate commit | `b6b92a65dabd436b1929999a50a8741f95e6c947` |
| Candidate tree | `f85d26e6c5a1ba2428d9fe36142797bd9e9393f2` |
| Validation | PASS at 2026-12-22T06:24:51.512Z |
<!-- /comforge:observed provenance -->

## Changed behavior

Specification (issue #67): in the navigation on the left, group TMB, HRD_Score, BRCAness and MSI under
"KomplexeBiomarker", like Allgemein in the Molekulares Tumorboard; run only the necessary tests during development.

What changed: below NGS-Bericht, the tree has the node **KomplexeBiomarker** with TMB, HRD_Score, BRCAness and MSI, in
the place where TMB was (after NGS_Metadaten). Like Allgemein, it is open and its name is a link: it leads to the first
part of the group (TMB) on the NGS-Bericht page. The other parts are unchanged. The name and grouping come from the MII
MTB logical model, where `KomplexeBiomarker` is a cluster around these classes (`MII_MTB_LM_wo_cardinalities.svg`).

Code: `ModelNode.group`, the order in `EpisodePartType.NGS_BERICHT`, the fragment `modelNodes` in `navigation.html` (a
group with forms is open and has a link; groups without form, like NGS_Metadaten, stay closed and plain).
Test: `EpisodeControllerTest.navigationGroupsTheComplexBiomarkers` (the four inside the group, in this order, once, in
the right place).

Rejected: a heading "KomplexeBiomarker" on the NGS-Bericht page itself; the specification only asks for the navigation.

Tests during development, as asked: only the three controller test classes whose pages show the tree
(`EpisodeControllerTest` 34, `MtbDiagnosisControllerTest` 83, `PatientControllerTest` 13, all passed). The full suite
ran once, inside `comforge verify` (PASS); the separate full run before it was left out.

Browser check (Playwright, Chromium): the tree shows KomplexeBiomarker open with the four parts; clicking it goes to
`#tmb`, the TMB form at the top of the window.

FHIR example (`docs/fhir-examples/MTB-134-fhir-export.xml`): 35 resources, 9 errors, 121 warnings, 46 information, as in
MTB-133. All errors are the known NCIt code system that is not on the terminology server. This ticket does not touch
the export. No new dependencies.

## Validation

<!-- comforge:observed gates b5068cb750d92dbe6d21aa1ff575b4a4b45bd81f3e43fd52f37e842e54b64ac8 -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed b5068cb750d92dbe6d21aa1ff575b4a4b45bd81f3e43fd52f37e842e54b64ac8 -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed b5068cb750d92dbe6d21aa1ff575b4a4b45bd81f3e43fd52f37e842e54b64ac8 -->
6 file(s) changed, +2132 −4.

| Path | Change | + | − |
|---|---|---|---|
| `docs/fhir-examples/MTB-134-fhir-export.xml` | added | 2097 | 0 |
| `docs/fhir-examples/MTB-134-fhir-validation.xml` | added | 1 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/EpisodePartType.java` | modified | 2 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/ModelNode.java` | modified | 8 | 0 |
| `src/main/resources/templates/navigation.html` | modified | 5 | 3 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/EpisodeControllerTest.java` | modified | 19 | 0 |
<!-- /comforge:observed changed -->

## Limitations

- The group is only in the navigation; on the NGS-Bericht page the four forms stay in their order without a common
  heading.
- The link of the group leads to the TMB of the first NGS-Bericht, like the other links of the tree.
- No separate full test run before `comforge verify`, as asked; `comforge verify` runs all tests.
