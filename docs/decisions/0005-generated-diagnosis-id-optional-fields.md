# 0005 Generated diagnosis ID; only the patient ID is required

Status: accepted (2026-12-08, MTB-106)

## Context

MTB-106 asks for: no mandatory fields except the patient ID, an automatically generated unique
diagnosis ID, no display and system inputs, and read-only information about the code system where
one is defined ("recommended system: ICD10 ...").

## Decision

- **Diagnosis ID**: `MtbDiagnosisService.create` sets a random UUID (`UUID.randomUUID()`); the form
  shows it read-only, the controller does not bind `id`, and `update` never changes it. The unique
  constraint on `diagnosis_id` stays; the duplicate-ID check and its 409 response are gone, because a
  user can no longer choose an ID.
- **Required fields**: the XML constraint mapping keeps only size and date limits.
  `MtbDiagnosisFormValidator` requires the patient ID (the XML cannot: `Reference.id` is also the
  optional histology ID). `DiagnosisFormSupport.normalize` turns empty codings and unselected codes
  into `null` and drops rows where nothing was entered, so no empty rows are stored.
- **Display and system**: not inputs. They travel in hidden inputs, so the prefilled systems
  (`DiagnosisFormSupport`: ICD-10-GM, ICD-O-3-T, UICC) are stored with the code and values stored
  earlier survive an edit. The defined systems are shown as "Recommended system: <name> (<URI>)".
- **Database**: the entity columns that held required values are nullable now, except
  `diagnosis_id` and `patient_id`. `ddl-auto=update` cannot drop a NOT NULL constraint, so
  `db/relax-optional-columns.sql` does it on every start (`spring.sql.init`, deferred until after
  Hibernate). It is idempotent.

## Rejected alternatives

- Sequential IDs (e.g. `D-<pk>`): they reveal how many diagnoses exist and depend on the database key;
  a UUID is unique without a lookup and stays unique across databases.
- Dropping display and system entirely (no hidden inputs): editing a diagnosis would silently delete
  values stored before MTB-106, and the defined systems would have to be re-derived on every save.
- Setting the defined system only on the server at save time: would overwrite a different system
  stored earlier; the hidden input keeps what is there and prefills only new codings.
- A migration tool (Flyway/Liquibase): a new dependency and a baseline for an existing schema, for
  eight `ALTER COLUMN` statements. Worth it once the schema changes more often.
- Requiring the patient ID with a validation group in the XML mapping: groups would have to be passed
  through Spring's validation of the whole form; the existing validator is simpler.

## Consequences

- Stored diagnoses may lack every value except the IDs; the views and the mapper treat each value as
  optional.
- Diagnoses created before MTB-106 keep their user-chosen IDs.
- Hidden display and system values come from the browser, so they are as trustworthy as any other
  input (length-checked, not verified against the code system).
