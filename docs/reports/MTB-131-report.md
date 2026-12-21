# MTB-131 — MTB-131 Structured NGS-Bericht parts: forms, value sets, FHIR export

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance 2330dd304bbb30de9d1cbe110d2267e7ab1e84ac0e5abb0bb5042d322b0a7608 -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-131` |
| Issue | #61 |
| Specification digest | `ea9abf5aa6964b176a8162b04b01774edf083168367e2e11d38d821683b33cc4` (verified) |
| Base commit | `0e48e47feec795e877b4a50ded4b6fb4620ca339` |
| Candidate commit | `981dd2d1ad225c8c762fa17599db2e3fb7c22154` |
| Candidate tree | `743991637fe52a3217d358ad8a6d4116485def7a` |
| Validation | PASS at 2026-12-21T14:03:54.031Z |
<!-- /comforge:observed provenance -->

## Changed behavior

Specification (issue #61): data types, input forms, FHIR export and validation according to the MTB package for NGS_QC,
TMB, HRD_Score, BRCAness, MSI, RNA_Seq and Ploidie, with value sets in dropdown menus, all like in Allgemein.

What a user can do now:

- **Enter structured values.** Below the form of the NGS-Berichte, every stored NGS-Bericht shows the forms of its seven
  parts, all open, each with its own Save. RNA-Seq can have several entries. Values that do not fit are refused with a
  message at the field. Code: `NgsPartType`, `NgsBerichtController`, `NgsBerichtPage`, `NgsBerichtService`,
  `src/main/resources/templates/episodes/ngs-parts.html`. Tests: `EpisodeControllerTest` (page, save, 400, 404, add and
  remove), `NgsBerichtServiceTest.everyFieldIsAPropertyOfItsEntityAndSurvivesARoundTrip`.
- **Choose from the value sets.** Dropdowns for the interpretation (high, intermediate, low; MSI: the five LOINC answers),
  the MSI method and Tissue Corrected Expression (yes/no). The package has no value set for the Sequencing Read Type;
  that field offers suggestions and accepts other text.
- **Export and validate.** Each part is exported as its own FHIR resource. The buttons on the NGS-Bericht page now cover
  the structured values. Code: `NgsBerichtFhirMapper`. Test: `NgsBerichtFhirMapperTest`.
- **Reach the parts directly.** The navigation tree links to them, and the search has every new field.
- **Keep earlier entries.** Texts entered since MTB-129 move at start-up to the Bemerkung of their part (NGS-QC:
  Beschreibung). Sample NGS-Berichte that were not edited also get structured example values. Tests:
  `NgsBerichtServiceTest.storedTextsAreMovedToTheirPartOnce`, `SampleDataTest.storedSampleNgsBerichteAreCompletedUnlessEdited`.

Design decisions and rejected alternatives: `docs/decisions/0023-structured-ngs-bericht-parts.md`. Three definitions of the
MII package 2026.0.1 cannot be followed literally without validator errors:

| Definition | Problem | What is exported |
|---|---|---|
| NGS-Bericht `result` slices | Every biomarker matches more than one slice | One Observation "NGS-Ergebnisse" that lists the parts |
| `mii-pr-mtb-rna-seq` | Every component is an error, because the slices have no fixed codes | The HL7 `variant` profile it is based on |
| `mii-ex-mtb-genomic-study-analysis-qc` | Not allowed at the place where the profile uses it | The HL7 metrics extension; read type, read length and gap statistics in its text |

TMB, HRD-Score, BRCAness, MSI and Ploidie use their own MII profiles. No new dependencies.

FHIR examples (`docs/fhir-examples/`), entered through the forms or from the sample data, validated on localhost:8083:

| Example | Resources | Errors | Warnings | Information |
|---|---|---|---|---|
| Full example, two NGS-Berichte (`MTB-131-fhir-export.xml`) | 35 | 9 | 121 | 46 |
| Sample SAMPLE-GBM-01 Tumorboard (`MTB-131-samples/`) | 22 | 5 | 70 | 15 |
| Sample SAMPLE-NSCLC-01 Tumorboard | 30 | 6 | 96 | 19 |
| Sample SAMPLE-CRC-01 Tumorboard | 17 | 5 | 56 | 15 |
| Sample SAMPLE-BC-01 Tumorboard | 19 | 5 | 62 | 16 |

- All 30 errors are the same known one: the NCIt code system URL used by the MII package is not on the terminology server.
  Before, it occurred once per export (Tumorausbreitung). Now it also occurs once per Ploidie and once each for LOH, TAI
  and LST, because the MII profiles fix NCIt codes there.
- Warnings in the full example: no narrative, no performer or effective date on Observations, LOINC and SNOMED version not
  loaded, a value set not found, molecular biomarker categories, gene without HGNC code, ambiguous profiles, UCUM
  annotation, condition category.

The exports were made before the last commit to the page (navigation, input ids), which does not touch the export.

Browser check: navigation link, dropdown, error message, saving and a second RNA-Seq entry work; no script errors.

Checks: 242 tests pass (`./mvnw -B test`), `comforge verify` PASS.

## Validation

<!-- comforge:observed gates 2330dd304bbb30de9d1cbe110d2267e7ab1e84ac0e5abb0bb5042d322b0a7608 -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed 2330dd304bbb30de9d1cbe110d2267e7ab1e84ac0e5abb0bb5042d322b0a7608 -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed 2330dd304bbb30de9d1cbe110d2267e7ab1e84ac0e5abb0bb5042d322b0a7608 -->
57 file(s) changed, +8798 −351.

| Path | Change | + | − |
|---|---|---|---|
| `README.md` | modified | 8 | 7 |
| `docs/data-model/mii-mtb-tables.md` | modified | 20 | 8 |
| `docs/decisions/0023-structured-ngs-bericht-parts.md` | added | 52 | 0 |
| `docs/fhir-examples/MTB-131-fhir-export.xml` | added | 2097 | 0 |
| `docs/fhir-examples/MTB-131-fhir-validation.xml` | added | 1 | 0 |
| `docs/fhir-examples/MTB-131-samples/SAMPLE-BC-01-tumorboard-fhir-export.xml` | added | 1028 | 0 |
| `docs/fhir-examples/MTB-131-samples/SAMPLE-BC-01-tumorboard-fhir-validation.xml` | added | 1 | 0 |
| `docs/fhir-examples/MTB-131-samples/SAMPLE-CRC-01-tumorboard-fhir-export.xml` | added | 923 | 0 |
| `docs/fhir-examples/MTB-131-samples/SAMPLE-CRC-01-tumorboard-fhir-validation.xml` | added | 1 | 0 |
| `docs/fhir-examples/MTB-131-samples/SAMPLE-GBM-01-tumorboard-fhir-export.xml` | added | 1096 | 0 |
| `docs/fhir-examples/MTB-131-samples/SAMPLE-GBM-01-tumorboard-fhir-validation.xml` | added | 1 | 0 |
| `docs/fhir-examples/MTB-131-samples/SAMPLE-NSCLC-01-tumorboard-fhir-export.xml` | added | 1555 | 0 |
| `docs/fhir-examples/MTB-131-samples/SAMPLE-NSCLC-01-tumorboard-fhir-validation.xml` | added | 1 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/Brcaness.java` | modified | 13 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/HrdScore.java` | modified | 49 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/Msi.java` | modified | 25 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/NgsBericht.java` | modified | 77 | 8 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/NgsQc.java` | modified | 37 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/Ploidie.java` | modified | 35 | 6 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/RnaSeq.java` | modified | 13 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/Tmb.java` | modified | 13 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/EpisodePartType.java` | modified | 9 | 21 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/ModelNode.java` | modified | 9 | 4 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/NgsBerichtParts.java` | added | 9 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/NgsPartType.java` | added | 150 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/PartDefinition.java` | added | 20 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/PartField.java` | modified | 25 | 7 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/PartFieldKind.java` | modified | 3 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/mii/MiiMtbRelease.java` | modified | 25 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/EpisodeService.java` | modified | 2 | 33 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/NgsBerichtFhirMapper.java` | modified | 251 | 49 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/NgsBerichtNotFoundException.java` | added | 13 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/NgsBerichtService.java` | added | 164 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/NgsBerichtTextMigration.java` | added | 33 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/PartRows.java` | added | 61 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/PartValues.java` | modified | 14 | 5 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/SampleData.java` | modified | 61 | 29 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/SampleEpisodes.java` | modified | 89 | 41 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/SearchService.java` | modified | 35 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/EpisodeController.java` | modified | 12 | 43 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/NgsBerichtController.java` | added | 92 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/NgsBerichtPage.java` | added | 80 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/PartForms.java` | added | 67 | 0 |
| `src/main/resources/static/css/app.css` | modified | 6 | 0 |
| `src/main/resources/templates/episodes/ngs-parts.html` | added | 49 | 0 |
| `src/main/resources/templates/episodes/parts.html` | modified | 30 | 17 |
| `src/main/resources/templates/navigation.html` | modified | 9 | 6 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/EpisodeServiceTest.java` | modified | 1 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MtbFhirExportServiceTest.java` | modified | 9 | 3 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/NgsBerichtFhirMapperTest.java` | modified | 99 | 30 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/NgsBerichtServiceTest.java` | added | 154 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/SampleDataTest.java` | modified | 33 | 14 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/SearchServiceTest.java` | modified | 18 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/EpisodeControllerTest.java` | modified | 105 | 10 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisControllerTest.java` | modified | 5 | 1 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/PatientControllerTest.java` | modified | 5 | 1 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/SearchControllerTest.java` | modified | 5 | 1 |
<!-- /comforge:observed changed -->

## Limitations

- The number of validator errors rises from 1 to 5 or more per export, all from the NCIt code system above. Loading it on
  the terminology server under the URL of the MII package should remove them; this was not tried.
- RNA-Seq does not carry the MII profile, and its components are named by text, without codes.
- Gene, Ensembl-ID, Entrez-ID and Transcript-ID are free text; they are not checked against HGNC or Ensembl.
- `high-low-codes-vs` is required by the MII profiles but missing from HL7 Genomics Reporting 3.0.0. The three codes come
  from its earlier STU2 release.
- The HRD-Score is not compared with the sum of LOH, TAI and LST.
- NGS-Berichte are not linked to a Probe.
- Numbers in earlier texts are not converted; they stay in the Bemerkung. The old columns stay in the database, unused.
- A new NGS-Bericht must be saved before its parts can be entered, and each part is saved on its own: unsaved changes in
  other forms on the page are lost.

Next steps: structured NGS-Metadaten, Einfache Variante, RNA-Fusion, DNA-Fusion and CNV; report the three definition
problems to the MII MTB module; link the NGS-Bericht to its Probe.
