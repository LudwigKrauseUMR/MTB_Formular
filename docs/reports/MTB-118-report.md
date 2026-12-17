# MTB-118 — MTB-118 FHIR XML passes the MII FHIR validator

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance e3d5fe96922d9586a7be61c97f934cae2630c6c1e0b8deaf048dd9d6e06c8619 -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-118` |
| Issue | #35 |
| Specification digest | `da9327ed396be06c98a8a7de6be93e7d082ffc818e867e57e8be9721a68da563` (verified) |
| Base commit | `afc0a181f45c1f37f3bab0825217c08d75c321da` |
| Candidate commit | `7d0b4ca84f18f08317839171b7145c612b8099a2` |
| Candidate tree | `dca65ae51a2e67c2b60694ef79a4f746b045c101` |
| Validation | PASS at 2026-12-17T10:18:11.799Z |
<!-- /comforge:observed provenance -->

## Changed behavior

**Specification (issue #35):** "adjust fhir xml output to be verified against instance of
https://github.com/medizininformatik-initiative/mii-fhir-validator running on http://localhost:8083".

The owner chose (in the session) to **claim the MII profiles** rather than only fix FHIR core errors, so that the
validator checks the MII rules, and loaded the MII terminology into the validator's terminology server.

What a user gets now from "FHIR XML" (`GET /mtb-diagnoses/{pk}/fhir.xml`):
- **MII profiles claimed** (`meta.profile`), as loaded by the validator (KDS Base 2026.0.1, MTB 2026.0.1):
  - Patient: MII Person `Patient`, always. The patient ID is typed `MR` (slice `pid`).
  - Condition: `mii-pr-mtb-diagnose-primaertumor`, when the diagnosis has an ICD-10-GM code **with version**
    and `recordedOn` (both required by the profile, optional in the form). `recordedOn` now also fills the
    extension `Feststellungsdatum` (`condition-assertedDate`). Otherwise no profile is claimed and the
    Condition stays valid R4.
  - Observations: `mii-pr-mtb-tumorausbreitung` and `mii-pr-mtb-who-grad-tumor-zns`.
- **Mapping corrections the validator reported:**
  - AGS (Gemeindeschlüssel) on `Address.city` instead of `Address` (German base profile).
  - TNM codes use `https://www.uicc.org/resources/tnm` (the form stores `UICC`); grading codes without a system
    use the MII Onkologie grading CodeSystem. The form's version of these codes is the classification edition
    (TNM 8): it is no longer written to `Coding.version` (the validator rejects unknown CodeSystem versions) but
    to the stage summary text, e.g. `Staging (pathologic) 2026-03-03: T2 N1 M0 (version 8)`.
  - All histology references in one `Condition.evidence` (0..1 in the profile).
  - The Condition id and `urn:uuid` fullUrl are always a lowercase UUID; older diagnosis IDs such as "234" (the
    owner's sample export failed with "UUIDs must be valid and lowercase (234)") get a stable name-based UUID.
    The diagnosis ID remains the identifier and the download file name.

Design: decision record `docs/decisions/0012-mii-profiles-in-fhir-export.md` (supersedes "no profile claimed" of
0007/0008). Rejected: core-only fixes (MII rules unchecked), always claiming the primary tumour profile
(incomplete diagnoses would fail), MII TNM Observations (new resources, beyond the specification), changing the
NCIt system URL (fixed by the MTB profile).

Spec to code and tests:

| Requirement | Code | Test |
|---|---|---|
| Patient conforms to MII Person | `MtbFhirMapper.toFhirPatient` | `MtbFhirMapperTest.fullPatient` (profile, `MR`, AGS on city) |
| Condition conforms to the primary tumour profile when it can | `MtbFhirMapper.conformsToDiagnosePrimaertumor`, `toFhirCondition` | `fullDiagnosis`, `primaryTumourProfileOnlyWithIcdVersionAndDate` |
| TNM / grading code systems | `tnmCoding`, `withoutVersionIn`, `versions` | `fullDiagnosis`, `gradingWithoutSystemUsesMiiGradingAndKeepsItsVersionInTheText` |
| evidence 0..1 | `toFhirCondition` | `allHistologyReportsShareOneEvidence` |
| Valid `urn:uuid` fullUrl | `MtbFhirMapper.conditionResourceId`, `MtbFhirExportService.toBundle` | `conditionResourceIdIsAlwaysALowercaseUuid` |
| Observations claim their profiles | `MiiTumorausbreitungFhirMapper`, `MiiWhoGradZnsFhirMapper` | `observationFollowsTheTumorausbreitungProfile`, `observationFollowsTheWhoGradProfile` |
| Whole bundle | `MtbFhirExportService` | `MtbFhirExportServiceTest.claimsMiiProfilesForPatientAndPrimaryTumour` |
| Passes the MII validator | all of the above | run against `localhost:8083`, below |

**FHIR export example and validation** (CLAUDE.md, every iteration): one patient and diagnosis with every form
field filled and every repeatable section used twice (entered through the forms with Playwright, app on port
8091 with an in-memory database), exported and posted to the validator:
`docs/fhir-examples/MTB-118-fhir-export.xml`, result `docs/fhir-examples/MTB-118-fhir-validation.xml`.

| Round | Errors | Note |
|---|---|---|
| before (main) | 10 | no profiles claimed: AGS position, UICC system, terminology |
| after | **2** | both from the validator's terminology, see Limitations |

The remaining 16 warnings: SNOMED `55342001` is not in the R4 condition-category value set (best practice only),
"multiple matching profiles" (Patient matches both MII Person profiles the Observations allow), WHO grade without
`effective[x]` (the form has no date for it), and `dom-6` (no narrative). A minimal diagnosis (patient ID only)
validates with 0 errors.

## Validation

<!-- comforge:observed gates e3d5fe96922d9586a7be61c97f934cae2630c6c1e0b8deaf048dd9d6e06c8619 -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed e3d5fe96922d9586a7be61c97f934cae2630c6c1e0b8deaf048dd9d6e06c8619 -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed e3d5fe96922d9586a7be61c97f934cae2630c6c1e0b8deaf048dd9d6e06c8619 -->
12 file(s) changed, +564 −31.

| Path | Change | + | − |
|---|---|---|---|
| `docs/decisions/0012-mii-profiles-in-fhir-export.md` | added | 51 | 0 |
| `docs/fhir-examples/MTB-118-fhir-export.xml` | added | 313 | 0 |
| `docs/fhir-examples/MTB-118-fhir-validation.xml` | added | 1 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MiiTumorausbreitungFhirMapper.java` | modified | 3 | 2 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MiiWhoGradZnsFhirMapper.java` | modified | 3 | 2 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MtbFhirExportService.java` | modified | 5 | 3 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MtbFhirMapper.java` | modified | 104 | 19 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisController.java` | modified | 1 | 1 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MiiTumorausbreitungFhirMapperTest.java` | modified | 3 | 1 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MiiWhoGradZnsFhirMapperTest.java` | modified | 2 | 1 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MtbFhirExportServiceTest.java` | modified | 13 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MtbFhirMapperTest.java` | modified | 65 | 2 |
<!-- /comforge:observed changed -->

## Limitations

- **Two errors remain in the committed example, both from the validator's terminology, not the export:**
  - `ICD-10-GM|2026` "could not be found" in the ValueSet check of `mii-vs-diagnose-icd10gm`. The validator cached
    this answer before the MII terminology was loaded, and the cache survived its restart. Evidence: Blaze itself
    validates `C71.0`/`C71.1` 2026 as correct; `C71.0` (requested before the upload) still fails while `C34.1`
    (never requested) passes, and the same example with version 2025 passes the ValueSet check. The example
    keeps 2026, the realistic version. The example uses C71.1 instead of C71.0 for the same reason.
  - NCIt `https://nih-ncpi.github.io/ncpi-fhir-ig/CodeSystem-ncit.html` (stage type of `ErstdiagnoseZeitpunkt`)
    is not part of the MII terminology; the MTB profile fixes this URL, so the export cannot change it.
- **ICD-O-3 version:** the validator knows ICD-O-3 as `2003`, `2014`, `2019`. A topography version "3.2" typed into
  the form (free text) fails; the example uses `2019`.
- **Gender "other"** breaks `mii-pat-1` (needs `gender-amtlich-de`, which the form does not collect).
- TNM and grading stay text-typed `Condition.stage` entries (validator: "does not match any known slice",
  information only); they are not MII TNM Observations.

## Suggested next steps

- Owner: clear the MII validator's terminology cache (or its volume) so that ICD-10-GM 2026 is looked up again.
- Report the NCIt system URL of `mii-pr-mtb-diagnose-primaertumor` (slice `ErstdiagnoseZeitpunkt`) to the MII MTB
  module, or load a matching CodeSystem into the validator.
- Form: suggest ICD-O-3 versions (2019) and collect `gender-amtlich-de` for gender "other".
- Optionally map TNM to MII TNM Observations (`mii-pr-onko-tnm-klassifikation`).

