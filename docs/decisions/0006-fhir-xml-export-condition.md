# 0006 FHIR XML export: one Condition per diagnosis, written with the JDK's XML API

Status: accepted (2026-12-08, MTB-107)

## Context

MTB-107 asks to export a single stored diagnosis as XML following the FHIR MII MTB definitions
(MII IG Kerndatensatz-Modul Molekulares Tumorboard, package 2027.0.0-ballot.1), using the profile
`StructureDefinition-mii-pr-mtb-diagnose-primaertumor` for the diagnosis data. That profile constrains
a FHIR R4 `Condition`. Several parts of the MV64e diagnosis are, in the MII model, not on the Condition:
the guideline treatment status is an extension of the `ClinicalImpression` (Behandlungsepisode);
grading, staging (TNM) and histology are separate `Observation`/`DiagnosticReport` resources linked via
`Condition.stage.assessment` and profiled in the MII oncology module, which is not in the provided package.

## Decision

- The export is one FHIR R4 `Condition` in XML (`GET /mtb-diagnoses/{pk}/fhir.xml`, download
  `Condition-<diagnosis id>.xml`, `application/fhir+xml`), claiming the profile with its version in
  `meta.profile`.
- Mapping: diagnosis ID → `id`; recorded on → `recordedDate` and the mandatory
  `condition-assertedDate` extension (Feststellungsdatum); ICD-10-GM code with version → `code.coding`
  slice `icd10-gm`; fixed `category` SNOMED 55342001; ICD-O-3 topography → `bodySite.coding` slice
  `icd-o-3` (system `http://terminology.hl7.org/CodeSystem/icd-o-3`, as the profile names it);
  patient → `subject` (`Patient/<id>`, or a logical identifier when the ID is not a valid FHIR id);
  notes → `note`; a short generated narrative (`text`, FHIR dom-6).
- Not exported: diagnosis type history, germline codes, grading, staging, histology references,
  guideline treatment status. They need further resources (a Bundle) and profiles outside the package.
- A diagnosis lacking the profile's required data (recorded-on date, ICD-10-GM code, ICD-10-GM year
  version) is not exported: the detail page lists what is missing and the endpoint answers 422.
- XML is written with the JDK (DOM + Transformer), element order following the FHIR R4 Condition
  definition. No new dependency.

## Rejected alternatives

- HAPI FHIR (structures-r4 + XML parser): the standard Java FHIR library and would also offer
  validation, but a large dependency tree for writing one resource; its compatibility with Spring Boot 4
  / Jackson 3 would need checking. Worth reconsidering when more resources or validation are exported.
- A transaction Bundle with Patient, Observations and ClinicalImpression: beyond MTB-107, which names
  the primary-tumour profile for the diagnosis; the referenced oncology profiles are not available here.
- Exporting incomplete diagnoses anyway: the file would not conform to the profile it claims.
- Filling a missing ICD-10-GM version from the recorded-on year: would invent data.

## Consequences

- Most diagnoses entered before need the ICD-10-GM version added (the form has a version input) before
  they can be exported.
- Conformance is checked by our tests structurally (XPath, element order); there is no FHIR validator in
  the build.
