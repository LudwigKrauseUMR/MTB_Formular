# 0008 Own DTOs for MII KDS MTB data that MV64e lacks (Tumorausbreitung)

Status: accepted (2026-12-08)

## Context

MTB-110 asks for "Tumorausbreitung Erstdiagnose" and "Tumorausbreitung MTB" as part of the
diagnosis. The MV64e model (decision 0003) has no such field. The Medizininformatik-Initiative
publishes no DTOs for its Kerndatensatzmodul Molekulares Tumorboard: its GitHub organization holds
only the FHIR specification (FSH sources and generated profiles). The owner chose
release **v2026.0.1** of
https://github.com/medizininformatik-initiative/kerndatensatzmodul-molekulares-tumorboard.

At that release:
- Profile `mii-pr-mtb-tumorausbreitung` (Observation) has these elements:
  - `code` is SNOMED 371508000 "Tumor stage".
  - `effective[x]` (dateTime) is 1..1.
  - `value[x]` (CodeableConcept) is 1..1, bound required to ValueSet `mii-vs-mtb-tumorausbreitung`.
    The ValueSet holds four SNOMED codes: 58899004, 255127006, 128462008 and 261665006.
  - `category` tells the time point apart: 473302008 "Aware of diagnosis" for the first diagnosis,
    93771000119109 "Diagnosis deferred" for the MTB.
- Profile `mii-pr-mtb-diagnose-primaertumor` (Condition) links them through two stage slices, each
  0..1, with `stage.assessment` pointing to such an Observation:
  - `ErstdiagnoseZeitpunkt`: `stage.type` NCIT C19251 "Stage at Diagnosis".
  - `MolekularesTumorboardZeitpunkt`: `stage.type` SNOMED 93771000119109.
- The two values are identical in v2027.0.0-ballot.1, apart from the version strings.

## Decision

- Hand-written DTOs live in **`de.example.notes.mtbdiagnosis.dto.mii`**, separate from the vendored
  `dev.pcvolkmer.mv64e.model`. Their names start with `Mii` and carry German terms from the
  profiles. `package-info.java` and `MiiMtbRelease` record the source release and the canonical URLs.
- `MiiTumorausbreitung` holds the time point, the date and the value.
  `MiiDiagnoseTumorausbreitung` holds the two slots, at most one each, as the 0..1 stage slices allow.
  The time point and the value set are enums with the profile codes.
- The data is stored as two embedded column pairs on `mtb_diagnosis`: the date and the SNOMED code.
  Values are stored as SNOMED codes rather than enum names, so a later value set change can be mapped.
- The FHIR export adds:
  - one `Observation` per given time point, with a stable name-based UUID;
  - the matching `Condition.stage` slice, which references that Observation.

  No profile is claimed, as in decision 0007.
- Date and value are either both entered or both left empty, because the profile makes both 1..1.

## Rejected alternatives

- Putting the fields into an MV64e class or a subclass: the vendored library is read-only, and a
  subclass would blur which model a field belongs to.
- Generating Java from the StructureDefinitions (for example HAPI's tooling): too heavy for two
  elements, and the generated classes would be FHIR resources, not form DTOs.
- A separate table: the data is at most one value per time point per diagnosis.

## Consequences

- Further MII-only data goes into `dto.mii`, following this pattern.
- If the owner moves to another MII release, update `MiiMtbRelease`, compare the profiles and the
  value set, and migrate stored codes if the value set changes.
- The SNOMED codes for the category slices carry "TODO: SCT prüfen" in the MII sources, so they may
  change in later releases.
