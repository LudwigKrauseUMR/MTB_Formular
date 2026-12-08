# 0004 The MV64e DTOs are the form objects; their constraints live in XML

Status: accepted (2026-12-08, MTB-105)

## Context

MTB-105 asks to use the vendored MV64e DTOs (`libs/mtb64e-dto-library`) instead of our own copies in
`de.example.notes.mtbdiagnosis.dto`. The vendored classes are read-only (decision 0003) and differ
from what a Spring MVC form needs:

- no jakarta.validation annotations;
- calendar dates as `java.util.Date`, code values as nested enums (`CodeEnum`) with an MV64e code
  such as `non-exhausted`;
- germline codes as a `Set`, which Spring's data binder cannot bind from indexed parameters;
- optional parts (grading, staging, TNM, guideline treatment status) are `null` when absent.

## Decision

- Controllers bind the form to `dev.pcvolkmer.mv64e.model.MtbDiagnosis`; the service takes and
  returns it, and `MtbDiagnosisMapper` maps it to and from the JPA entity. The `dto` package is gone.
- Validation stays jakarta.validation: the constraints of the former form DTOs are declared for the
  MV64e classes in the standard XML constraint mapping
  `src/main/resources/META-INF/validation/mv64e-mtb-diagnosis.xml`, registered in
  `src/main/resources/META-INF/validation.xml`. `MtbDiagnosisFormValidator` adds what XML cannot
  express: germline codes per row (a `Set` has no index in violation paths) and the all-or-nothing
  TNM rule.
- Binding adaptations live in the web layer: property editors for `yyyy-MM-dd` dates and the MV64e
  code enums (registered in the controller's `@InitBinder`), `GermlineCodesBinding` for the germline
  set, and `DiagnosisFormSupport`, which creates the nested objects the form shows and sets empty
  optional parts back to `null` before validation.
- Dates are midnight in the JVM default time zone, in the form, the mapper and the templates alike.
- The overview page receives the DTOs keyed by their technical key; there is no summary DTO.

## Rejected alternatives

- Keeping our own form DTOs and mapping them to the MV64e DTOs: what MTB-105 asks to remove.
- Annotating or subclassing the MV64e classes: changes `libs/` (decision 0003), or duplicates the
  model again in subclasses.
- Hibernate Validator's programmatic constraint API: works, but is provider-specific and hides the
  rules in Java configuration; the XML mapping is part of the Jakarta Validation standard.
- Validating in a hand-written Spring `Validator` only: leaves jakarta.validation, which CLAUDE.md
  requires for input validation.

## Consequences

- The validation rules for the form are in the XML mapping; a new MV64e field that needs a
  constraint gets it there. A misspelled field name fails at startup (all tests fail), not silently.
- Identical germline codes collapse into one (set semantics of the MV64e model); the form says so.
- A future JSON export with Jackson must use the JVM default time zone for `Date` values, otherwise
  dates can shift by a day (Jackson writes `Date` in UTC by default).
