# MTB-110 — MTB-110 Tumorausbreitung Erstdiagnose and MTB

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance eff4429e0d114b4fc2efda18de5951de1e0b5321f3c4eed3b0bcad0141207926 -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-110` |
| Issue | #19 |
| Specification digest | `7f92c5e7e3c8ce8525ca3980f35d72a64076a2420b1ea8a32d3afa3d14066bbf` (verified) |
| Base commit | `1e50f891807a8aaa961066cb49ff74690cb3cd05` |
| Candidate commit | `2a7cf20f78dc8f9253f6c720fd46158728dd84cd` |
| Candidate tree | `9d7e14b18a21f38dae052fea3b388f150ceb4fb9` |
| Validation | PASS at 2026-12-08T17:22:50.844Z |
<!-- /comforge:observed provenance -->

## Changed behavior

**What was built.** A diagnosis now carries two MII values, "Tumorausbreitung Erstdiagnose" and
"Tumorausbreitung MTB". Each value has a date and one of four SNOMED codes: no evidence of tumor,
local tumor spread, metastases, unknown. Both are entered in a new **Tumorausbreitung** section of the
form, which also has its own link in the left navigation. They are stored in H2, shown on the detail
page and exported to FHIR XML.

**Where the definitions come from.** The MII GitHub organization (github.com/medizininformatik-initiative)
publishes no DTOs for this module: no Java, JSON Schema or OpenAPI. Its only relevant repository,
`kerndatensatzmodul-molekulares-tumorboard`, holds FSH sources and generated FHIR profiles. The DTOs are
therefore written from these definitions at the owner's chosen release **v2026.0.1**:
- `StructureDefinition-mii-pr-mtb-tumorausbreitung.json`
- `ValueSet-mii-vs-mtb-tumorausbreitung.json`
- `StructureDefinition-mii-pr-mtb-diagnose-primaertumor.json` (stage slices)

The FHIR definitions the earlier tickets used, under `/home/onkostar_user/MTB_Formular/data`, are no
longer on this machine, so the files were read from GitHub at tag v2026.0.1. For these artifacts,
v2027.0.0-ballot.1 differs only in version strings and metadata.

**Specification → implementation → tests:**

| Specification | Implementation | Tests |
|---|---|---|
| DTOs for Tumorausbreitung Erstdiagnose and MTB, from MII definitions, release 2026.0.1 | `src/main/java/de/example/notes/mtbdiagnosis/dto/mii/`: `MiiTumorausbreitung` (date = `effective[x]`, value = `value[x]`, time point), `MiiDiagnoseTumorausbreitung` (one slot per time point, 0..1 like the stage slices), `MiiTumorausbreitungWert` (ValueSet `mii-vs-mtb-tumorausbreitung`), `MiiTumorausbreitungZeitpunkt` (category and stage.type codes), `MiiMtbRelease` (release and canonical URLs) | `MiiTumorausbreitungTest` (4 tests) |
| Belong to MTB_Diagnose | Held next to the MV64e `MtbDiagnosis` in the form (`PatientDiagnosisForm.tumorausbreitung`) and stored on the same `mtb_diagnosis` row | see below |
| Clearly not the pcvolkmer DTO library | Own package `dto.mii` with `Mii` prefix; `package-info.java` states that it is not part of `dev.pcvolkmer.mv64e.model` and names the sources; decision 0008 | `ArchitectureTest` (dto used only by web/service) |
| Database | `TumorausbreitungValue` (`@Embeddable`: date + SNOMED code), columns `tumorausbreitung_ed_datum/_wert`, `tumorausbreitung_mtb_datum/_wert`; `MiiTumorausbreitungMapper`; `MtbDiagnosisService.create/update` take the DTO, `getTumorausbreitung(pk)` reads it | `MtbDiagnosisServiceTest.storesAndReplacesTumorausbreitung` |
| Web GUI | Section `#tumorausbreitung` in `form.html` (date + select with SNOMED code per time point) and `detail.html`, nav links in both; validation: date not in the future, date and value both or neither (the profile makes both 1..1), HTTP 400 otherwise | `MtbDiagnosisControllerTest`: `formOffersBothTumorausbreitungen`, `createPassesTumorausbreitungToService`, `tumorausbreitungWithValueButNoDateIsRejected`, `tumorausbreitungInTheFutureIsRejected`, `detailAndEditShowStoredTumorausbreitung`; `MtbDiagnosisWebFlowTest.tumorausbreitungIsStoredShownAndExported` (form → H2 → detail → XML) |
| FHIR XML export | `MiiTumorausbreitungFhirMapper`: one `Observation` per given time point (status final; category 473302008 or 93771000119109; code SNOMED 371508000; subject = patient; effectiveDateTime; valueCodeableConcept SNOMED) and a `Condition.stage` entry with the slice's `type` (NCIT C19251 "Stage at Diagnosis" or SNOMED 93771000119109) and `assessment` → Observation. `MtbFhirExportService` appends the Observations to the Bundle | `MiiTumorausbreitungFhirMapperTest` (3 tests), `MtbFhirExportServiceTest.exportsTumorausbreitungAsObservationsReferencedFromConditionStage` |

**Design decisions** (`docs/decisions/0008-own-mii-dtos-tumorausbreitung.md`):
- **Own DTOs, separate package.** The MV64e library is read-only and has no such field, and a subclass
  would mix the two models. Generating classes from the StructureDefinitions was rejected: it is
  too heavy for two elements and would give FHIR resources, not form objects.
- **SNOMED codes in the database**, not enum names, so a value set change can be migrated.
- **Two embedded column pairs** on `mtb_diagnosis` instead of a new table: the data is at most one
  value per time point per diagnosis.
- **Stable Observation ids**: a name-based UUID of diagnosis ID and time point. No `meta.profile` is
  claimed, as decided for the unvalidated export in decision 0007.
- No new dependency.

## Validation

<!-- comforge:observed gates eff4429e0d114b4fc2efda18de5951de1e0b5321f3c4eed3b0bcad0141207926 -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed eff4429e0d114b4fc2efda18de5951de1e0b5321f3c4eed3b0bcad0141207926 -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed eff4429e0d114b4fc2efda18de5951de1e0b5321f3c4eed3b0bcad0141207926 -->
24 file(s) changed, +925 −38.

| Path | Change | + | − |
|---|---|---|---|
| `README.md` | modified | 7 | 0 |
| `docs/decisions/0008-own-mii-dtos-tumorausbreitung.md` | added | 59 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/MtbDiagnosis.java` | modified | 30 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/TumorausbreitungValue.java` | added | 38 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/mii/MiiDiagnoseTumorausbreitung.java` | added | 40 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/mii/MiiMtbRelease.java` | added | 27 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/mii/MiiTumorausbreitung.java` | added | 70 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/mii/MiiTumorausbreitungWert.java` | added | 48 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/mii/MiiTumorausbreitungZeitpunkt.java` | added | 65 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/mii/package-info.java` | added | 20 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MiiTumorausbreitungFhirMapper.java` | added | 70 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MiiTumorausbreitungMapper.java` | added | 41 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MtbDiagnosisService.java` | modified | 21 | 4 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MtbFhirExportService.java` | modified | 22 | 2 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisController.java` | modified | 8 | 4 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/PatientDiagnosisForm.java` | modified | 17 | 2 |
| `src/main/resources/templates/mtb-diagnoses/detail.html` | modified | 14 | 0 |
| `src/main/resources/templates/mtb-diagnoses/form.html` | modified | 26 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/dto/mii/MiiTumorausbreitungTest.java` | added | 45 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MiiTumorausbreitungFhirMapperTest.java` | added | 64 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MtbDiagnosisServiceTest.java` | modified | 31 | 7 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MtbFhirExportServiceTest.java` | modified | 33 | 2 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisControllerTest.java` | modified | 95 | 17 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisWebFlowTest.java` | modified | 34 | 0 |
<!-- /comforge:observed changed -->

## Limitations

- **Not validated** (as in MTB-109). Known gaps against the MII profiles:
  - `Observation.subject` points to a plain Patient, not to an MII Person profile.
  - `encounter` is not exported.
  - The other stage slices of `mii-pr-mtb-diagnose-primaertumor` (WHO grade ZNS, OncoTree) and the
    parent oncology profile's requirements are not covered.
- **Release check:** the definitions were read from GitHub at tag v2026.0.1 (raw files), not from a
  local package. The local FHIR definition folder used by earlier tickets
  (`/home/onkostar_user/MTB_Formular/data`) no longer exists.
- The MII sources mark both category codes (473302008, 93771000119109) "TODO: SCT prüfen". They may
  change in a later release.
- **Schema change:** four new nullable columns on `mtb_diagnosis`. Hibernate's schema handling adds them,
  and existing rows read as "not given".
- **The build machine's JDK kept crashing** (SIGSEGV in javac, zipfs and ArchUnit), leaving
  `hs_err_pid*.log` and `replay_pid*.log`. In one case a step was committed after a crashed test run;
  the rerun passed, and the delivered commits passed `./mvnw -B test` (88 tests) and `comforge verify`.

## Suggested next steps

- Export the Tumorausbreitung Observations with `encounter` and against MII Person profiles once
  validation is added (MTB-109 next steps).
- Add the remaining MII-only stage slices (WHO grade ZNS, OncoTree) with the same `dto.mii` pattern.
- Add a guard (for example a test) that the `dto.mii` package stays free of `dev.pcvolkmer` types. That
  needs an owner change, or a separate test next to `ArchitectureTest`.
