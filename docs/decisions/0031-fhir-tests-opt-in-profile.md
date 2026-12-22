# 0031 FHIR tests are opt-in: tag "fhir", excluded by default, profile fhir-tests

Status: accepted (2026-12-22, MTB-142).

## Context

Issue #83 asks that tests of FHIR mapping, export and validation do not run in any Maven run unless asked for,
including `./mvnw -B test` and the build of `comforge verify`, and that one profile runs them on request. Before, only
`EinfacheVarianteFhirMapperTest` and `RnaSeqFhirMapperTest` carried `@Tag("fhir")`, and the tag only took effect when a
command added `-DexcludedGroups=fhir`.

## Decision

- `pom.xml`: property `test.excludedGroups` (default `fhir`); `maven-surefire-plugin` (version from the Spring Boot
  parent) gets `<excludedGroups>${test.excludedGroups}</excludedGroups>`; profile `fhir-tests` sets the property empty.
  - `./mvnw test`: all tests except the `fhir` ones;
  - `./mvnw test -Pfhir-tests`: all tests;
  - `./mvnw test -Pfhir-tests -Dgroups=fhir`: only the `fhir` tests.
- `@Tag("fhir")` on a whole class when the class tests FHIR mapping, export or validation (all `*FhirMapperTest`,
  `MtbFhirExportServiceTest`, `FhirValidationServiceTest`). In the controller and integration tests, only the methods
  that call an export (`fhir.xml`) or validation endpoint, or the export service itself, are tagged. A method that only
  checks that a FHIR button or link is shown is not tagged. The list is in the MTB-142 report.
- A new test of FHIR mapping, export or validation gets `@Tag("fhir")`.

## Rejected alternatives

- Configuring `excludedGroups` directly from the user property (`-DexcludedGroups`): it has no default, so every
  command would have to name the exclusion; the issue asks for exclusion by default.
- A separate surefire execution or a failsafe run for FHIR tests: more configuration than one property and one
  profile, and `-Dgroups=fhir` already selects them.
- Tagging whole controller test classes: most of their methods test forms and navigation, which must keep running.

## Consequences

- `comforge verify` (`./mvnw -B verify`) no longer runs the FHIR tests. A change to FHIR code needs a run with
  `-Pfhir-tests` before delivery, or regressions in the export stay unnoticed until someone runs it.
- Because the configuration sets `excludedGroups`, `-DexcludedGroups=...` on the command line has no effect any more;
  use `-Dtest.excludedGroups=...` to change the exclusion for one run.
- `-Dtest=<FhirClass>` without `-Pfhir-tests` finds no test (the class is excluded); add the profile.
- CLAUDE.md (owner-controlled) still describes the old rule ("They always run in the full `./mvnw -B test` before
  verify", and `-DexcludedGroups=fhir` in the loop); it needs the owner's update.
