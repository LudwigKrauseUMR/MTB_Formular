# MTB-142 — MTB-142 FHIR tests excluded by default, run on request

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance a805ac015e9107e186a13f7198995efbeb688752d50ac380634e880e51e722da -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-142` |
| Issue | #83 |
| Specification digest | `8a9da75e558302742914235a1419ff1a53612ac9d93d203305a3a1154d9dc8d8` (verified) |
| Base commit | `29deca50502d9c6de19bdadc3dc7021331d6655e` |
| Candidate commit | `322146e985a8c4ca14f5b4df40bc7e0ecb98f246` |
| Candidate tree | `42630f8c4563cee80196cae9a3ac69f6090b161b` |
| Validation | PASS at 2026-12-22T13:45:05.830Z |
<!-- /comforge:observed provenance -->

## Changed behavior

Specification: issue #83 (published unchanged from the owner's text). It contains `FHIR-Tests: yes`, not
`FHIR-Export: yes`. Before publishing, I pointed out to the owner that the goal contradicts CLAUDE.md as of `16121e2`
("They always run in the full `./mvnw -B test` before verify"). The owner confirmed in the session to implement it.

**What was built.** Tests tagged `fhir` no longer run in any Maven run unless asked for, including `./mvnw -B test` and
the build of `comforge verify`. They run on request with one profile:
- `pom.xml`: property `test.excludedGroups` with default `fhir`. `maven-surefire-plugin` (version from the Spring Boot
  parent, no new dependency) uses it as `excludedGroups`. Profile `fhir-tests` sets it to empty.
- `@Tag("fhir")` added. No other change to any test: the diff of `src/test` has 0 removed lines, only 21 tags and
  10 imports.

**Tagged classes (whole class):**
- `FhirValidationServiceTest`, `MiiTumorausbreitungFhirMapperTest`, `MiiWhoGradZnsFhirMapperTest`,
  `MtbFhirExportServiceTest`, `MtbFhirMapperTest` and `NgsBerichtFhirMapperTest` are newly tagged;
- `EinfacheVarianteFhirMapperTest` and `RnaSeqFhirMapperTest` keep their existing tags.

**Tagged methods (the rest of the class stays untagged):**
- `EpisodeControllerTest`:
  - `ngsBerichtPageExportsAndValidatesFhir` (calls `/episodes/5/validation`);
  - `tumorboardFhirExportDownloadsXmlFile`;
  - `tumorboardValidationListsTheValidatorIssues`;
  - `tumorboardValidationWithoutValidatorAnswers502`.
- `MtbDiagnosisControllerTest`: `fhirExportDownloadsXmlFile`, `fhirExportOfUnknownDiagnosisReturns404`,
  `validationPageListsTheValidatorIssues`, `validationWithoutErrorsSaysValid`,
  `validatorNotReachableAnswers502WithExplanation`, `validationOfUnknownDiagnosisReturns404`.
- `MtbDiagnosisWebFlowTest`: `exportStoredDiagnosisAsFhirXml`, `tumorausbreitungIsStoredShownAndExported`,
  `whoGradZnsIsStoredShownAndExported`. These two also check storing and showing, but they download and check
  `fhir.xml`.
- `PatientControllerTest`, `SearchControllerTest`: nothing to tag. They only declare `MtbFhirExportService` and
  `FhirValidationService` as `@MockitoBean`, to keep the `@WebMvcTest` context identical to the other controller
  tests. No method calls an export or validation endpoint.
- Not tagged, because they only check that a FHIR button or link is shown: `EpisodeControllerTest.allgemeinShowsAllContentsOnOnePage`,
  `MtbDiagnosisControllerTest.detailPageOffersFhirExport` and `detailPageOffersFhirValidation`.
  `MtbDiagnosisWebFlowTest.diagnosisWithOnlyPatientIdCanBeSavedShownAndEdited` only posts a FHIR code system URL as a
  form value.

**Other tests that need the FHIR mapping (spec item 2, last point):** `SampleDataTest.everySampleExportsWithTheMiiPrimaryTumourProfile`
and `SampleDataTest.sampleEpisodesHaveExportableConsentEcogAndProbe`. Both call `MtbFhirExportService.toBundle`. I
found them by searching every other test class for the FHIR mapper, export or validation services, HAPI (`ca.uhn`,
`org.hl7`), `fhir.xml` and `validateResource`. No other class matched.

**Check (spec item 3).** All three runs were done on commit `aaa1fda`, with the commands exactly as in the issue:

| Run | Command | Tests | Failures/Errors | Time |
|---|---|---|---|---|
| 1 | `./mvnw -B test` | **212** | 0 / 0 | 5:02 min |
| 2 | `./mvnw -B test -Pfhir-tests` | **271** | 0 / 0 | 5:30 min |
| 3 | `./mvnw test -Pfhir-tests -Dgroups=fhir` | **59** | 0 / 0 | 2:30 min |

- **The sum:** 212 + 59 = 271, the same as run 2 and as the total of MTB-141, so no test is lost.
- **Run 3:** contains exactly the 8 tagged classes (44 tests) and the 15 tagged methods (4 + 6 + 3 + 2).
- **Run 1:** contains none of the tagged classes.

**Design decisions** (decision `docs/decisions/0031-fhir-tests-opt-in-profile.md`):
- **One property and one profile:** these give the exclusion a default and let the profile switch it off.
- **Rejected:** the `-DexcludedGroups` user property alone (no default), a separate surefire/failsafe execution
  (more configuration), and tagging whole controller classes (most of their tests are not FHIR).
- **Command-line behaviour, checked with `-Dtest=MtbFhirMapperTest`:**
  - without the profile, 0 tests run;
  - `-DexcludedGroups=` is ignored now, so 0 tests run;
  - `-Dtest.excludedGroups=` runs all 9.

  The loop command of CLAUDE.md (`-DexcludedGroups=fhir`) still behaves as before, because `fhir` is now the default.

**FHIR tests.** The issue has `FHIR-Tests: yes`: the FHIR tests ran in runs 2 and 3, all passed (59 tests). The
`comforge verify` build (`./mvnw -B verify`, PASS) runs without them, as the issue asks.

## Validation

<!-- comforge:observed gates a805ac015e9107e186a13f7198995efbeb688752d50ac380634e880e51e722da -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed a805ac015e9107e186a13f7198995efbeb688752d50ac380634e880e51e722da -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed a805ac015e9107e186a13f7198995efbeb688752d50ac380634e880e51e722da -->
13 file(s) changed, +95 −0.

| Path | Change | + | − |
|---|---|---|---|
| `README.md` | modified | 3 | 0 |
| `docs/decisions/0031-fhir-tests-opt-in-profile.md` | added | 41 | 0 |
| `pom.xml` | modified | 20 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/FhirValidationServiceTest.java` | modified | 2 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MiiTumorausbreitungFhirMapperTest.java` | modified | 2 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MiiWhoGradZnsFhirMapperTest.java` | modified | 2 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MtbFhirExportServiceTest.java` | modified | 2 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MtbFhirMapperTest.java` | modified | 2 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/NgsBerichtFhirMapperTest.java` | modified | 2 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/SampleDataTest.java` | modified | 3 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/EpisodeControllerTest.java` | modified | 5 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisControllerTest.java` | modified | 7 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisWebFlowTest.java` | modified | 4 | 0 |
<!-- /comforge:observed changed -->

## Limitations

- **CLAUDE.md is out of date.** It is owner-controlled and still says that FHIR tests "always run in the full
  `./mvnw -B test` before verify". It also lists "Full check (before comforge verify): `./mvnw -B test`" as if that
  included them. After this change, neither the full test run nor `comforge verify` runs the FHIR tests. The section
  that the earlier commit `bcab5ad` had added and `16121e2` removed described the new behaviour.
- **FHIR regressions can be missed.** A ticket that changes FHIR mapping, export or validation code and does not run
  `-Pfhir-tests` passes `comforge verify` even if the export breaks.
- **Some form tests run only with the profile now.** `MtbDiagnosisWebFlowTest.tumorausbreitungIsStoredShownAndExported`
  and `whoGradZnsIsStoredShownAndExported` also test storing and showing. Because they download `fhir.xml`, they are
  tagged, so that part of them runs only with the profile too.
- **Command-line changes:** `-Dtest=<FhirTestClass>` finds no test without `-Pfhir-tests`, and `-DexcludedGroups=...`
  on the command line has no effect; use `-Dtest.excludedGroups=...` instead.

Next steps:
- Owner: update the testing lines of CLAUDE.md, for example to restore the earlier "FHIR tests: only when the issue
  asks for them" section, and say when agents run `-Pfhir-tests`.
- Optionally let `comforge verify` (owner-controlled configuration) or CI run `-Pfhir-tests -Dgroups=fhir` as a separate
  gate for tickets that touch FHIR code.

FHIR export example: not requested.
