# MTB-105 — Use the MV64e DTOs from libs, remove our own DTOs

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Summary

Specification (issue #8, the text of issue #6): *"Use the lib dto from libs/mtb64e-dto-library,
remove the other dtos src/main/java/de/example/notes/mtbdiagnosis/dto"*.

The diagnosis form, the service and the mapper now work with the vendored MV64e DTO
`dev.pcvolkmer.mv64e.model.MtbDiagnosis` and its nested classes. All eight classes of
`de.example.notes.mtbdiagnosis.dto` are deleted, including the overview row `MtbDiagnosisSummary`.
The vendored classes in `libs/` are unchanged.

How the ticket came about, with the owner's consent at each step:

1. Issue #6 could not be adopted in place: `comforge spec adopt` posted its provenance comment, then
   GitHub answered "stale", and a rerun was refused ("operationId already used"). The text was
   published unchanged as issue #7 for MTB-104.
2. MTB-104 was implemented and passed the build, but its generated report failed the hygiene rule
   `doc-references`: the generated changed-files table lists the deleted `dto` files. The owner added
   `ignoreRegions` for that table to `comforge.hygiene.json` on `main`.
3. MTB-104 could not move to that new base (Comforge refuses base commits without its ticket trailer
   and has no rebase command), so the same text was published as issue #8 for MTB-105, started from
   the new `main`, and the MTB-104 commits were carried over with the trailer `Ticket: MTB-105`. The
   code is identical to what MTB-104 verified.

## Provenance

<!-- comforge:observed provenance f5575c23abe1ab1ba142ff93217d3b056c30ca9b7fbfa2da3c8e96bd74d5e134 -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-105` |
| Issue | #8 |
| Specification digest | `0cad5cb2713a65d0e7d043ed0819fa9c8103ef9d1aed39f9967ef5995a2b9905` (verified) |
| Base commit | `6f666c094d6664fb9d55ea708e36801b443c0128` |
| Candidate commit | `75aead9feb5df56cf9b6a1b0a7e7ad6523e92d00` |
| Candidate tree | `5956714ffe226c2236fa197655b0d124e540baef` |
| Validation | PASS at 2026-12-08T09:58:54.724Z |
<!-- /comforge:observed provenance -->

## Changed behavior

For a user the form looks and works as before; what changed is the object behind it.

- The form, detail page and overview are rendered from and bound to the MV64e DTO. Field names in
  the HTML follow the MV64e structure: `type.history[i].value.code`, `grading.history[i]...`,
  `staging.history[i].method.code`, `guidelineTreatmentStatus.code` (before: `typeHistory[i].value`,
  `gradingHistory[i]`, ...).
- Drop-downs submit MV64e codes (`main`, `pathologic`, `non-exhausted`) instead of Java enum names
  (`MAIN`, ...). An unknown code is answered with 400 and a field error.
- Germline codes are a set, as in the MV64e model: identical rows are merged into one; the form says
  so. A germline row index of 256 or more is answered with 400.
- Validation messages and HTTP status codes are unchanged (400 invalid, 409 duplicate ID, 404 unknown
  diagnosis). The validation rules now come from a jakarta.validation XML constraint mapping.
- The service API takes and returns the MV64e DTO; `findAll()` returns the DTOs keyed by the
  technical key used in URLs. Optional parts absent in the database (grading, staging, TNM, germline
  codes, histology, notes, guideline treatment status) come back as `null`, as in the MV64e model.
- No database change: the entities and their tables are untouched.

## Design decisions

Recorded in `docs/decisions/0004-mv64e-dtos-as-form-objects.md`. In short:

| Problem with the vendored DTOs | Solution (all in our code) |
|---|---|
| No validation annotations, classes read-only | Standard Jakarta XML constraint mapping `src/main/resources/META-INF/validation/mv64e-mtb-diagnosis.xml`, registered in `META-INF/validation.xml`; same constraints and messages as the former form DTOs |
| `java.util.Date` for calendar dates | `CustomDateEditor` (`yyyy-MM-dd`, strict) in the controller's `@InitBinder`; the mapper converts to `LocalDate` at midnight in the JVM default zone |
| Code values are nested `CodeEnum`s | Property editors that bind and print the MV64e code (`CodeEnum.fromValue` / `toString`) |
| `germlineCodes` is a `Set` (no indexed binding) | Excluded from data binding; `GermlineCodesBinding` reads `germlineCodes[i].*` in row order; `MtbDiagnosisFormValidator` validates each element under its row path |
| Optional parts are `null`; the form needs objects | `DiagnosisFormSupport.prepareForForm` creates them (with the default code systems); `normalize` sets an empty TNM and an unselected guideline status back to `null` before validation |
| Labels for the code values | Taken from the existing domain enums (`DiagnosisTypeCode`, ...) as code → label maps |

Rejected: keeping own form DTOs (what the ticket removes), changing or subclassing the vendored
classes (decision 0003), Hibernate Validator's programmatic constraint API (provider-specific), a
plain Spring `Validator` (CLAUDE.md requires jakarta.validation).

Knowledge used: decision 0003 ("application code uses these DTOs ...; binding, validation and
mapping adaptations live in our code") and decision 0002 ("forms work without JavaScript"), both
followed.

## Specification to code and tests

| Requirement | Code | Tests |
|---|---|---|
| Use the DTOs from `libs/mtb64e-dto-library` | `MtbDiagnosisController`, `MtbDiagnosisService`, `MtbDiagnosisMapper`, templates | `MtbDiagnosisControllerTest` (form binds to `MtbDiagnosis`, all endpoints), `MtbDiagnosisServiceTest` (round trip through H2), `MtbDiagnosisWebFlowTest` (form → H2 → pages) |
| Remove `src/main/java/de/example/notes/mtbdiagnosis/dto` | package deleted | compiles without it; `ArchitectureTest` passes |
| (kept) validation and status codes | XML constraint mapping, `MtbDiagnosisFormValidator` | `createWithMissingRequiredFieldsReturns400`, `tooLongValueReturns400`, `unknownCodeReturns400`, `incompleteTnmReturns400`, `futureRecordedOnReturns400`, `germlineCodeWithoutCodeReturns400WithRowPath`, `duplicateIdReturns409`, `unknownDiagnosisReturns404` |
| (kept) repeatable rows without JavaScript | `FormRowActions`, `GermlineCodesBinding` | `germlineRowActions`, `nestedRemoveActionRemovesRow`, `addStagingRowHasTnmInputsWithSystem`, `invalidRowActionReturns400` |

`./mvnw -B verify`: 45 tests, 0 failures (before: 34).

## Validation

<!-- comforge:observed gates f5575c23abe1ab1ba142ff93217d3b056c30ca9b7fbfa2da3c8e96bd74d5e134 -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed f5575c23abe1ab1ba142ff93217d3b056c30ca9b7fbfa2da3c8e96bd74d5e134 -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed f5575c23abe1ab1ba142ff93217d3b056c30ca9b7fbfa2da3c8e96bd74d5e134 -->
25 file(s) changed, +1254 −869.

| Path | Change | + | − |
|---|---|---|---|
| `README.md` | modified | 5 | 1 |
| `docs/decisions/0004-mv64e-dtos-as-form-objects.md` | added | 50 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/CodingForm.java` | deleted | 0 | 76 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/GradingEntryForm.java` | deleted | 0 | 39 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/MtbDiagnosisForm.java` | deleted | 0 | 172 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/MtbDiagnosisSummary.java` | deleted | 0 | 8 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/ReferenceForm.java` | deleted | 0 | 63 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/StagingEntryForm.java` | deleted | 0 | 60 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/TnmForm.java` | deleted | 0 | 42 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/TypeEntryForm.java` | deleted | 0 | 43 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MtbDiagnosisMapper.java` | modified | 146 | 79 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MtbDiagnosisService.java` | modified | 17 | 16 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/DiagnosisFormSupport.java` | added | 154 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/FormRowActions.java` | modified | 40 | 30 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/GermlineCodesBinding.java` | added | 77 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisController.java` | modified | 104 | 29 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisFormValidator.java` | modified | 44 | 14 |
| `src/main/resources/META-INF/validation.xml` | added | 12 | 0 |
| `src/main/resources/META-INF/validation/mv64e-mtb-diagnosis.xml` | added | 214 | 0 |
| `src/main/resources/templates/mtb-diagnoses/detail.html` | modified | 12 | 12 |
| `src/main/resources/templates/mtb-diagnoses/form.html` | modified | 31 | 30 |
| `src/main/resources/templates/mtb-diagnoses/list.html` | modified | 7 | 7 |
| `src/test/java/de/example/notes/mtbdiagnosis/TestData.java` | modified | 58 | 38 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MtbDiagnosisServiceTest.java` | modified | 62 | 52 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisControllerTest.java` | modified | 221 | 58 |
<!-- /comforge:observed changed -->

## Limitations

- **JVM crashes on this machine.** Four of the six `comforge verify` runs for MTB-104 and MTB-105
  failed because a JVM crashed with SIGSEGV: the forked test JVM or Maven itself, always in
  JIT-compiled JDK code (`HashMap.getNode`, `ReferencePipeline`, ...; Ubuntu OpenJDK 21.0.13.1).
  Each crash left an `hs_err_pid*.log` in the checkout, which made the run FAIL. Reruns of the same
  commit passed. Crashes on `main` before these tickets show the same pattern; it is an environment
  problem, not this change.
- **Time zone.** Dates are midnight in the JVM default time zone everywhere in the app. A future
  JSON export with Jackson must use the same zone; Jackson's default (UTC) would shift dates by a
  day in time zones east of UTC.
- **Germline set.** Two identical germline rows become one, and "add germline code" adds no second
  empty row while an empty row exists (an empty row equals another empty row). This follows from
  the MV64e `Set`.
- **TNM length.** As before this ticket, the T/N/M codings are not checked for length (they are not
  cascaded, because TNM is optional as a whole); an over-long T/N/M value fails at the database.
- **Not tested in a browser.** The pages were checked through MockMvc (rendered HTML), not by hand
  in a browser.

## Suggested next steps

- Fix or replace the JDK on the build machine (for example Temurin 21) so verification stops
  failing at random.
- A JSON export of a diagnosis in MV64e format, now that the service returns the MV64e DTO. Set the
  ObjectMapper's time zone (see Limitations).
- Owner decision: the domain enums (`DiagnosisTypeCode`, `StagingMethodCode`,
  `GuidelineTreatmentStatusCode`) still mirror the MV64e `CodeEnum`s for storage and labels; they
  could store the MV64e code string instead.
- Close issues #6 and #7 (superseded by #8). The MTB-104 initiative stays in Comforge's local state
  as started; its checkout `../MTB_Formular-agents/mtb-104` can be removed.
