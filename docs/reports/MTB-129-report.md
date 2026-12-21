# MTB-129 — MTB-129 NGS-Bericht with simple strings and FHIR export

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance 9dd0118bcdda7fafcff1ee62041459474d12c0e5952ea7e7edf6e90972104891 -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-129` |
| Issue | #57 |
| Specification digest | `b48d09f73dee40536af093642810c5b0dd61545c7c7b1d9121c6279c4646eba8` (verified) |
| Base commit | `662f2e14ed3514dd166804e809aa5f81fe17342c` |
| Candidate commit | `af3bc3d96cf420c4292df385b8a34626a4f217ce` |
| Candidate tree | `0632f6fb9518d1f1e28b42650ae7083a9786816a` |
| Validation | PASS at 2026-12-21T12:18:28.410Z |
<!-- /comforge:observed provenance -->

## Changed behavior

Specification (issue #57): add the NGS_Bericht data type after the UML diagram and the MTB packages, fill the direct
dependencies (TMB and so on) only with simple strings, create FHIR export and FHIR validation.

What a user can do now:

- **Enter an NGS-Bericht.** The form has, next to the Erstellungsdatum, one optional text field (up to 4000 characters)
  for each class directly below `NGS_Bericht` in `MII_MTB_LM_wo_cardinalities.svg`: NGS-QC, NGS-Metadaten, TMB,
  HRD-Score, BRCAness, MSI, Einfache Variante, RNA-Seq, RNA-Fusion, DNA-Fusion, Ploidie, CNV. The values are also found
  by the search. Code: `NgsBericht` (twelve new columns), `EpisodePartType.NGS_BERICHT`. Tests:
  `EpisodeControllerTest.ngsBerichtHasATextFieldForEveryDirectPart`,
  `EpisodeServiceTest.everyPartFieldIsAPropertyOfItsEntityAndSurvivesARoundTrip`.
- **Export it.** The diagnosis and the Tumorboard export hold one DiagnosticReport `mii-pr-mtb-ngs-bericht` per
  NGS-Bericht, one Observation "NGS-Ergebnisse" with a component per filled result text, and one Procedure
  `mii-pr-mtb-genomic-study` with NGS-QC and NGS-Metadaten as notes. Code: `NgsBerichtFhirMapper`. Tests:
  `NgsBerichtFhirMapperTest`, `MtbFhirExportServiceTest.exportsTheEpisodesNgsBerichte`.
- **Validate it.** The existing "Validate FHIR (MII)" buttons cover the NGS-Bericht, because they check that export.

The new sample cases have NGS texts. Test change: `SampleDataTest` expected every exported resource to claim a profile;
it now collects the claimed profiles and also expects the NGS-Bericht one.

Design decision (decision 0022): the first version exported one Observation per part. The validator rejected it with 44
"Element matches more than one slice" errors, because the slice `Tumorzellgehalt` of `mii-pr-mtb-ngs-bericht` 2026.0.1
accepts any Observation. One Observation with components keeps the MII report profile and has no such error. Rejected:
writing the texts to the child tables, parsing numbers out of free text, dropping the report profile.

FHIR examples (`docs/fhir-examples/`), entered through the forms or from the sample data, validated on localhost:8083:

| Example | Resources | Errors | Warnings | Information |
|---|---|---|---|---|
| Full example, diagnosis export (`MTB-129-fhir-export.xml`) | 19 | 1 | 45 | 8 |
| Sample SAMPLE-GBM-01 Tumorboard (`MTB-129-samples/`) | 15 | 1 | 36 | 4 |
| Sample SAMPLE-NSCLC-01 Tumorboard | 16 | 1 | 35 | 5 |
| Sample SAMPLE-CRC-01 Tumorboard | 9 | 1 | 21 | 4 |
| Sample SAMPLE-BC-01 Tumorboard | 11 | 1 | 27 | 5 |

- Error in every run: the known NCIt code system URL on the Tumorausbreitung stage type is not on the terminology server.
- Warnings: no narrative (dom-6), Observations without performer or effective, SNOMED version not loaded, condition
  category value set, ambiguous Patient profile. All are kinds known from earlier tickets.
- The first run of SAMPLE-GBM-01 had two more errors: "Regex evaluation timed out" on an Observation status and, with it, a
  missing profile match for the WHO grade. Two repeats of the unchanged file had neither; the last one is committed. The
  installed HL7 validator 6.9.11 gives each regex 500 ms of clock time on a new thread.

Browser check: the form of SAMPLE-GBM-01 shows all fields with their values; its validation page shows the result above.

Checks: 228 tests pass (`./mvnw -B test`), `comforge verify` PASS.

## Validation

<!-- comforge:observed gates 9dd0118bcdda7fafcff1ee62041459474d12c0e5952ea7e7edf6e90972104891 -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed 9dd0118bcdda7fafcff1ee62041459474d12c0e5952ea7e7edf6e90972104891 -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed 9dd0118bcdda7fafcff1ee62041459474d12c0e5952ea7e7edf6e90972104891 -->
26 file(s) changed, +3787 −17.

| Path | Change | + | − |
|---|---|---|---|
| `README.md` | modified | 5 | 0 |
| `docs/data-model/mii-mtb-tables.md` | modified | 12 | 0 |
| `docs/decisions/0022-ngs-bericht-simple-texts-and-fhir-export.md` | added | 43 | 0 |
| `docs/fhir-examples/MTB-129-fhir-export.xml` | added | 969 | 0 |
| `docs/fhir-examples/MTB-129-fhir-validation.xml` | added | 1 | 0 |
| `docs/fhir-examples/MTB-129-samples/SAMPLE-BC-01-tumorboard-fhir-export.xml` | added | 501 | 0 |
| `docs/fhir-examples/MTB-129-samples/SAMPLE-BC-01-tumorboard-fhir-validation.xml` | added | 1 | 0 |
| `docs/fhir-examples/MTB-129-samples/SAMPLE-CRC-01-tumorboard-fhir-export.xml` | added | 396 | 0 |
| `docs/fhir-examples/MTB-129-samples/SAMPLE-CRC-01-tumorboard-fhir-validation.xml` | added | 1 | 0 |
| `docs/fhir-examples/MTB-129-samples/SAMPLE-GBM-01-tumorboard-fhir-export.xml` | added | 665 | 0 |
| `docs/fhir-examples/MTB-129-samples/SAMPLE-GBM-01-tumorboard-fhir-validation.xml` | added | 1 | 0 |
| `docs/fhir-examples/MTB-129-samples/SAMPLE-NSCLC-01-tumorboard-fhir-export.xml` | added | 667 | 0 |
| `docs/fhir-examples/MTB-129-samples/SAMPLE-NSCLC-01-tumorboard-fhir-validation.xml` | added | 1 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/NgsBericht.java` | modified | 146 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/EpisodePartType.java` | modified | 19 | 2 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/mii/MiiMtbRelease.java` | modified | 14 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/EpisodePartsFhirMapper.java` | modified | 12 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MtbFhirExportService.java` | modified | 3 | 2 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/NgsBerichtFhirMapper.java` | added | 151 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/SampleEpisodes.java` | modified | 30 | 6 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/EpisodeController.java` | modified | 3 | 2 |
| `src/main/resources/templates/episodes/allgemein.html` | modified | 1 | 1 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MtbFhirExportServiceTest.java` | modified | 24 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/NgsBerichtFhirMapperTest.java` | added | 96 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/SampleDataTest.java` | modified | 4 | 2 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/EpisodeControllerTest.java` | modified | 21 | 0 |
<!-- /comforge:observed changed -->

## Limitations

- The parts are free text. The Observation therefore claims no MII profile, and several variants in one text are one
  component. The classes' own tables (such as `mtb_tmb`) stay empty.
- The report does not refer to a Probe, because the form does not ask which one was sequenced.
- Sample patients stored before this ticket keep their NGS-Berichte without texts; only newly created samples have them.
- The known NCIt code-system error remains in every export; it comes from the MII profile.
- With structured parts, one Observation per part is needed again. That does not validate until the overlapping slice
  `Tumorzellgehalt` is fixed in the MII MTB module.

Next steps: report the slice and the NCIt URL to the MII MTB module; structured forms part by part, for example TMB, MSI
and HRD-Score first; choose the Probe of an NGS-Bericht.
