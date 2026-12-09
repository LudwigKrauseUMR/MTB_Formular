# MTB-111 — MTB-111 WHO grade ZNS

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance 4be010b67abbbe0bcdd126eacd9a8717d06a950e6ee0285c2226db2cce571bec -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-111` |
| Issue | #21 |
| Specification digest | `92430aebce44257217e696d8387e902dde41bb9c00bc6a854fd50695ea4a48b1` (verified) |
| Base commit | `6e0f6e65ff440bcae97d6b838947203f569ba591` |
| Candidate commit | `c256246a1808a414784bb6a794d425b510da4f0d` |
| Candidate tree | `c15fa7ebc73880e975c60f31318a5ce48306acbe` |
| Validation | PASS at 2026-12-09T07:24:40.476Z |
<!-- /comforge:observed provenance -->

## Changed behavior

**What was built.** A diagnosis can now carry a **WHO grade ZNS**: the WHO grade I–IV of a central nervous
system tumor, coded in SNOMED CT. It is selected in a new form section that has its own link in the left
navigation. It is stored in H2, shown on the detail page and exported to FHIR XML.

**Where the definitions come from.** As in MTB-110, the MII publishes no DTOs for this module. Its GitHub
repository `kerndatensatzmodul-molekulares-tumorboard` holds FHIR profiles only. In `information-model/` and
`input/fsh/logical-model/` there is no DTO, JSON Schema or OpenAPI file. The DTOs are written from these files
at release **v2026.0.1**, the release used in MTB-110:
- `StructureDefinition-mii-pr-mtb-who-grad-tumor-zns.json` (Observation):
  - `code` is SNOMED 396921005;
  - `value[x]` is 1..1, closed slicing, one SNOMED coding, bound required to the value set below.
- `ValueSet-mii-vs-mtb-who-grad-tumor-zns.json`: SNOMED 396922003, 396923008, 396924002, 396925001
  (grade I to IV).
- `StructureDefinition-mii-pr-mtb-diagnose-primaertumor.json`, stage slice `WHOGradZNS` (0..1):
  `type` is SNOMED 396920006, and `assessment` points to the Observation above.

**Specification → implementation → tests:**

| Specification | Implementation | Tests |
|---|---|---|
| DTOs for WHO_Grading_ZNS from MII definitions, release 2026.0.1 | `src/main/java/de/example/notes/mtbdiagnosis/dto/mii/MiiWhoGradTumorZns.java` (the Observation's `value[x]`), `MiiWhoGradZnsWert.java` (the value set with SNOMED code and display), new constants in `MiiMtbRelease.java`, sources listed in `package-info.java` | `MiiWhoGradTumorZnsTest` (2 tests) |
| Belongs to MTB_Diagnose | Held next to the MV64e `MtbDiagnosis` in `PatientDiagnosisForm.whoGradZns`; stored on the same `mtb_diagnosis` row | see below |
| Clearly not the pcvolkmer library | Same package `dto.mii` as MTB-110, `Mii` prefix, decision 0008 | `ArchitectureTest` |
| Database | Column `who_grad_zns_snomed` (SNOMED code) on `mtb_diagnosis`; `MiiWhoGradZnsMapper`; `MtbDiagnosisService.create/update` take the DTO, `getWhoGradZns(pk)` reads it | `MtbDiagnosisServiceTest.storesAndClearsWhoGradZns` |
| Web GUI | Section `#who-grad-zns` in `form.html` (select with the four grades) and `detail.html`, nav links in both. A value outside the value set gives HTTP 400 | `MtbDiagnosisControllerTest`: `formOffersWhoGradZns`, `createPassesWhoGradZnsToService`, `unknownWhoGradZnsIsRejected`, `detailAndEditShowStoredWhoGradZns`; `MtbDiagnosisWebFlowTest.whoGradZnsIsStoredShownAndExported` (form → H2 → detail → XML) |
| FHIR XML export | `MiiWhoGradZnsFhirMapper`: an `Observation` (status final; code SNOMED 396921005; subject = patient; valueCodeableConcept with the grade) and a `Condition.stage` entry (type SNOMED 396920006, assessment → Observation). `MtbFhirExportService` adds it when a grade is given | `MiiWhoGradZnsFhirMapperTest` (3 tests), `MtbFhirExportServiceTest.exportsWhoGradZnsAsObservationReferencedFromConditionStage` |

**Design decisions.** Decision 0008 is followed, so no new record was written:
- own DTOs in `dto.mii`;
- SNOMED codes stored in the database;
- a stable name-based Observation id;
- no profile claimed.

The profile has no date element (`effective[x]` is not constrained), so none was added.

No new dependency.

## Validation

<!-- comforge:observed gates 4be010b67abbbe0bcdd126eacd9a8717d06a950e6ee0285c2226db2cce571bec -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed 4be010b67abbbe0bcdd126eacd9a8717d06a950e6ee0285c2226db2cce571bec -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed 4be010b67abbbe0bcdd126eacd9a8717d06a950e6ee0285c2226db2cce571bec -->
20 file(s) changed, +492 −47.

| Path | Change | + | − |
|---|---|---|---|
| `README.md` | modified | 5 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/MtbDiagnosis.java` | modified | 15 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/mii/MiiMtbRelease.java` | modified | 14 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/mii/MiiWhoGradTumorZns.java` | added | 33 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/mii/MiiWhoGradZnsWert.java` | added | 49 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/mii/package-info.java` | modified | 3 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MiiWhoGradZnsFhirMapper.java` | added | 53 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MiiWhoGradZnsMapper.java` | added | 21 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MtbDiagnosisService.java` | modified | 17 | 4 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MtbFhirExportService.java` | modified | 17 | 2 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisController.java` | modified | 11 | 4 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/PatientDiagnosisForm.java` | modified | 17 | 3 |
| `src/main/resources/templates/mtb-diagnoses/detail.html` | modified | 8 | 0 |
| `src/main/resources/templates/mtb-diagnoses/form.html` | modified | 16 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/dto/mii/MiiWhoGradTumorZnsTest.java` | added | 23 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MiiWhoGradZnsFhirMapperTest.java` | added | 48 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MtbDiagnosisServiceTest.java` | modified | 24 | 9 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MtbFhirExportServiceTest.java` | modified | 25 | 3 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisControllerTest.java` | modified | 68 | 21 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisWebFlowTest.java` | modified | 25 | 0 |
<!-- /comforge:observed changed -->

## Limitations

- **Not validated** (as in MTB-109/110). The Observation references a plain Patient, not an MII Person
  profile, and has no `encounter`.
- The grade can be entered for any diagnosis. Nothing checks that the diagnosis is a central nervous
  system tumor, because the profiles do not say so.
- The definitions were read from GitHub at tag v2026.0.1 (raw files), as in MTB-110.
- **Schema change:** one new nullable column on `mtb_diagnosis`. Existing rows read as "not given".
- `MtbDiagnosisService.create/update` now take one more parameter per MII part (four in total).
- The build machine's JDK kept crashing (SIGSEGV/SIGILL). Crashed runs were repeated. The delivered
  commit passed `./mvnw -B test` (100 tests) and `comforge verify`.

## Suggested next steps

- Bundle the MII parts in one form/service object before the next one is added (OncoTree, the last
  MII-only stage slice), so the method signatures stop growing.
- Validate the export with the MII packages, adding `encounter` and the Person profile reference.
