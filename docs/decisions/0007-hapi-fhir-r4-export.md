# 0007 FHIR R4 resources with HAPI FHIR; export as collection Bundle

Status: accepted (2026-12-08, MTB-109)

## Context

MTB-109 asks for "normal FHIR R4 objects in code (e.g. with HAPI FHIR) for MTB_Diagnose and Patient"
and an XML export, explicitly without validation. An earlier attempt (MTB-107) wrote a single profiled
`Condition` as XML with the JDK's DOM API; it was reverted on `main`.

## Decision

- **Library:** HAPI FHIR `ca.uhn.hapi.fhir:hapi-fhir-structures-r4` 8.6.0 (brings `hapi-fhir-base` and
  the HL7 `org.hl7.fhir.r4` model). One `FhirContext.forR4()` bean (`FhirConfiguration`), because it is
  expensive to create and thread-safe.
- **Mapping** (`service/MtbFhirMapper`): MV64e `Patient` → `org.hl7.fhir.r4.model.Patient`, MV64e
  `MtbDiagnosis` → `Condition`. Plain R4 core: no `meta.profile`, no validation. System URLs follow the
  German base profiles / MII where that costs nothing (ICD-10-GM, ICD-O-3, AGS address extension).
- **Export** (`service/MtbFhirExportService`, `GET /mtb-diagnoses/{pk}/fhir.xml`): a `Bundle` of type
  `collection` with the Patient and the Condition, `urn:uuid` fullUrls, `Condition.subject` pointing to the
  patient's fullUrl. The patient's resource id is a name-based UUID of the patient ID (stable across
  exports); the patient ID itself is an identifier (`urn:mtb-formular:patient-id`). The Condition's id is
  the diagnosis UUID.
- XML serialization by HAPI's XML parser with the JDK's StAX implementation (no Woodstox).

## Rejected alternatives

- Writing XML by hand (as in the reverted MTB-107): no FHIR object model, which MTB-109 asks for, and every
  later resource or format (JSON) would need its own writer.
- Separate files or endpoints for Patient and Condition: the Condition references the Patient; one Bundle
  keeps the reference resolvable.
- `transaction` Bundle: implies a server to post to; nothing in MTB-109 targets a server.
- Claiming the MII profiles now: without validation the claim could not be checked (MTB-107 showed that
  the profiles require data the form leaves optional).

## Consequences

- Validation (HL7 validator / HAPI `hapi-fhir-validation` with the MII packages) can be added on top of
  these objects later; the mapping will need adjustments then (e.g. non-URI coding systems such as
  `UICC`, required profile elements).
- HAPI's own jars are about 17 MB; transitively it also brings Guava, Saxon-HE, ICU4J, Apache Jena,
  commons-* and OpenTelemetry API, so the application archive grows considerably. Creating the
  `FhirContext` takes a few seconds (once, at start-up).
