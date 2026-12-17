# 0013 Validate from the app with the MII FHIR validator; sample cases at start-up

Status: accepted (2026-12-17, MTB-119)

## Context

MTB-119 asks for "a few realistic samples, save them in the database" and "a button for validation against
fhir-validator localhost:8083". The owner chose (in the session): samples are stored at application start when
missing; the button sits on the diagnosis detail page and shows the validator's result on a page. The validator is
the owner's instance of https://github.com/medizininformatik-initiative/mii-fhir-validator (decision 0012).

## Decision

- **Validation** (`service/FhirValidationService`): posts the existing export (`MtbFhirExportService.exportXml`) to
  `mtb.fhir-validator.url` (default `http://localhost:8083/validateResource`) as `application/fhir+xml`, reads the
  returned `OperationOutcome` with HAPI and hands the issues (most severe first) to the page as
  `dto/FhirValidationResult`. The app never starts the validator.
- **HTTP client:** Spring's `RestClient` on the JDK `HttpClient` (`service/FhirValidatorConfiguration`), configured
  with a 5 s connect and 180 s read timeout (`mtb.fhir-validator.*-timeout`). No new dependency: Spring Boot 4 has
  no RestClient auto-configuration on this classpath, so the bean is built here.
- **Web:** `GET /mtb-diagnoses/{pk}/validation` (button "Validate FHIR (MII)" on the detail page). A validation
  is safe and repeatable, hence GET. When the validator gives no result (not reachable, answer without
  `OperationOutcome`) the page explains it and the status is **502 Bad Gateway**; an unknown diagnosis is 404.
  Validation findings themselves are a normal result (200).
- **Samples** (`service/SampleData`, an `ApplicationRunner`): four fictitious cases (glioblastoma, NSCLC, sigmoid
  colon, breast) with patient IDs `SAMPLE-...`, stored through `MtbDiagnosisService.create` when no patient with that
  ID exists. `mtb.sample-data.enabled` (default true) switches it off; the test configuration sets it to false so
  that all test contexts stay identical and start empty.

## Rejected alternatives

- A SQL data script (`data.sql`): it would bypass the mappers and the generated diagnosis IDs and break with every
  schema change; inserting only missing cases is awkward in SQL.
- A "Load samples" button: the owner preferred samples to be there without a click.
- Validating inside the app with `hapi-fhir-validation` and the MII packages: a large new dependency and a second
  terminology setup; the specification names the running validator.
- `POST` for the validation: nothing changes on the server; `GET` keeps "Validate again" a plain link.

## Consequences

- The validation page is only as fast as the validator (first requests can take tens of seconds).
- A user who deletes a sample patient gets it back at the next start; switch the samples off with
  `mtb.sample-data.enabled=false`.
- Samples are fictitious; they must not be mistaken for real patients (IDs start with `SAMPLE-`).
