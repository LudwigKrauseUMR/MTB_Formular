# MTB-135 — MTB-135 Structured NGS_Metadaten with kits and sequencer, grouped NGS-Bericht parts

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance cf6c0d670ff5b96eb9f7c65ad90a1d5ba8c8ee86631a41c8ee65d9c8bbf24f95 -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-135` |
| Issue | #69 |
| Specification digest | `a3a5fe1b8bfa4a839d954268ee6762abf50c6f1f88cab5f06908a6d11f5ba2a6` (verified) |
| Base commit | `802096c92b3959a074a6899421329473ccfd466d` |
| Candidate commit | `e485774021cf5a60fa7ff154cfe64a4544e395c5` |
| Candidate tree | `2088c284246e546c00c7004859cf7e6e706a0079` |
| Validation | PASS at 2026-12-22T07:10:16.404Z |
<!-- /comforge:observed provenance -->

## Changed behavior

Specification (issue #69): fully create NGS_Metadaten, Sequenzierkit, Library_Praeperationskit and Sequenziergerät;
FHIR-Export: yes; move NGS_QC into the NGS_Metadaten group of the navigation; make the Komplexe Biomarker and
NGS-Metadaten grouping visible in the forms of the NGS-Bericht.

What a user can do now:

- **NGS-Metadaten form** per NGS-Bericht (one entry): Art der Sequenzierung as a dropdown of
  `mii-vs-mtb-genomic-analysis-method-type` (the six MII codes Targeted NGS, Genpanel, Fusions-Detektions-Panel, WGS,
  WES, RNA-Seq, and the HL7 code `ngs-mps`), Erstellungsdatum, Referenzgenom (text with GRCh38/GRCh37 suggestions),
  Fragmentierung, Pipeline, Bemerkung. Fields from the logical model (`MII_MTB_LM_wo_cardinalities.svg`); the tables
  existed since decision 0014, now used, plus the column `bemerkung`.
- **Sequenzierkit, Library-Präparationskit** (Hersteller, Bezeichnung) and **Sequenziergerät** (Modell, Hersteller), any
  number of each, with "+ Add" and "Remove". They belong to the NGS_Metadaten of the report, which are created with
  the first kit; emptying the NGS-Metadaten form keeps the kits.
- **Grouping on the page:** the NGS-Bericht page shows two boxes with their name, *NGS-Metadaten* (NGS-Metadaten,
  Sequenzierkit, Library-Präparationskit, Sequenziergerät, NGS-QC) and *Komplexe Biomarker* (TMB, HRD-Score, BRCAness,
  MSI), followed by RNA-Seq and Ploidie (boxes: blue left border, `.ngs-group` in `app.css`).
- **Navigation:** NGS_Metadaten is now an open group with a link to its box, containing Sequenzierkit,
  Library_Praeperationskit, Sequenziergeraet and NGS_QC (NGS_QC refers to NGS_Metadaten in the model);
  KomplexeBiomarker links to its box instead of TMB.
- **FHIR export:** one `mii-pr-mtb-genomic-study-analysis` per NGS-Bericht (before: one per NGS_QC) with the extensions
  method-type (MII or HL7 code system by code), genome-build (LOINC LA26806-2 / LA14029-5, other builds as text),
  `performedDateTime` = Erstellungsdatum, the NGS_QC metrics as before, and one `genomic-study-analysis-device`
  extension (device reference + function) per kit and sequencer. Each is a `Device` with profile
  `genomic-study-device`: manufacturer, deviceName (user-friendly-name), type from
  `mii-cs-mtb-genomicanalysis-devicefunction` (sequencing-kit, library-preparation-kit, sequencing-device).
  Fragmentierung, Pipeline and Bemerkung have no element in the profile and are notes of the analysis.
- **Old data:** the simple NGS-Metadaten text of MTB-129 is moved at start-up to the Bemerkung of the new form (same
  mechanism as MTB-131); the field disappeared from the NGS-Bericht main form. The sample patients have structured
  metadata, kits and sequencer (Illumina NovaSeq 6000 / NextSeq 550, TruSight Oncology 500, TruSight RNA Fusion).

Code: domain `NgsMetadaten` (lists, `bemerkung`, `artSequenzierungCode`), `NgsBericht.ngsMetadatenEintraege`;
`NgsPartType` (4 new types, nested enum `Group`, `isDevice`), `ModelNode.group(Group, …)`, `EpisodePartType`;
`NgsBerichtService.write` (kits under NGS_Metadaten); `NgsBerichtFhirMapper` (analysis, devices); `NgsBerichtPage`
(`Group` record) and `episodes/ngs-parts.html` (group boxes, fragment `sections`); `SampleEpisodes`; decision
`docs/decisions/0024-structured-ngs-metadaten.md`; `mii-mtb-tables.md`, README.

Design decisions (details in decision 0024): one NGS_Metadaten per report with kits as child rows (the profile allows
several devices; the model has them as classes); Referenzgenom as text with suggestions (Zeichenkette in the model;
LOINC list only extensible); one analysis per report carrying metadata and QC together instead of one per QC.
Rejected: kits as plain fields of the NGS-Metadaten form; Referenzgenom as dropdown; linking Probe (no link from
NGS-Bericht to Probe yet).

Tests during development (only affected classes): `NgsBerichtFhirMapperTest` 6, `MtbFhirExportServiceTest` 10,
`NgsBerichtServiceTest` 6, `EpisodeControllerTest` 35, `EpisodeServiceTest` 10, `SampleDataTest` 10, `SearchServiceTest`
4, `TumorboardSchemaTest` 3, all passed. New tests: `NgsBerichtServiceTest.kitsAndSequencerBelongToTheNgsMetadaten`
(created for kits, kept on emptying, removed at the end), `NgsBerichtFhirMapperTest.ngsMetadatenAreInTheAnalysisAndKitsAreDevices`
and `.otherMethodsAndGenomesKeepTheirCodeSystemOrText`, `EpisodeControllerTest.ngsBerichtPageShowsTheGroupsOfItsParts`
(boxes, their parts in order, navigation group with NGS_QC); the migration test now includes NGS-Metadaten. The full
suite ran inside `comforge verify` (PASS).

Browser check (Playwright, Chromium, app on port 8091 with an in-memory database): the NGS-Metadaten box shows the five
forms with the sample values; the navigation shows both groups; clicking Sequenziergeraet goes to `#sequenziergeraet`;
"+ Add Sequenziergerät" adds a second entry.

FHIR example: requested (`FHIR-Export: yes`). One patient FHIR-EXAMPLE-135 with every field filled and two entries in
each repeatable section, entered through HTTP form POSTs: `docs/fhir-examples/MTB-135-fhir-export.xml` (47 resources,
before 35: + 6 Devices, + 6 more NGS part resources) and `MTB-135-fhir-validation.xml`: **9 errors, 133 warnings, 74
information**. All 9 errors are the known NCIt code system that the terminology server does not have (as in MTB-133/134).
The new Devices and the analysis have no errors; their warnings are dom-6 (no narrative, +12, like all other resources)
and the existing "multiple matching profiles" for the analysis. The four sample tumor boards were exported and validated
too (`docs/fhir-examples/MTB-135-samples/`): BC 5, CRC 5, GBM 5, NSCLC 6 errors, all NCIt. The validator was run three
at a time; under that load the first NSCLC and CRC runs failed (HTTP 502, a regex timeout); repeated alone, they passed
without those errors, and the committed files are the repeated runs.

No new dependencies. Not changed: owner-controlled files.

Time for the whole ticket (from start, 06:41): research ~18 min, implementation ~13 min, tests ~5 min, example, browser
and validation ~7 min, verify ~5 min, report and delivery: see the final message.

## Validation

<!-- comforge:observed gates cf6c0d670ff5b96eb9f7c65ad90a1d5ba8c8ee86631a41c8ee65d9c8bbf24f95 -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed cf6c0d670ff5b96eb9f7c65ad90a1d5ba8c8ee86631a41c8ee65d9c8bbf24f95 -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed cf6c0d670ff5b96eb9f7c65ad90a1d5ba8c8ee86631a41c8ee65d9c8bbf24f95 -->
28 file(s) changed, +8513 −74.

| Path | Change | + | − |
|---|---|---|---|
| `README.md` | modified | 8 | 8 |
| `docs/data-model/mii-mtb-tables.md` | modified | 2 | 1 |
| `docs/decisions/0024-structured-ngs-metadaten.md` | added | 39 | 0 |
| `docs/fhir-examples/MTB-135-fhir-export.xml` | added | 2615 | 0 |
| `docs/fhir-examples/MTB-135-fhir-validation.xml` | added | 1 | 0 |
| `docs/fhir-examples/MTB-135-samples/SAMPLE-BC-01-tumorboard-fhir-export.xml` | added | 1170 | 0 |
| `docs/fhir-examples/MTB-135-samples/SAMPLE-BC-01-tumorboard-fhir-validation.xml` | added | 1 | 0 |
| `docs/fhir-examples/MTB-135-samples/SAMPLE-CRC-01-tumorboard-fhir-export.xml` | added | 1065 | 0 |
| `docs/fhir-examples/MTB-135-samples/SAMPLE-CRC-01-tumorboard-fhir-validation.xml` | added | 1 | 0 |
| `docs/fhir-examples/MTB-135-samples/SAMPLE-GBM-01-tumorboard-fhir-export.xml` | added | 1238 | 0 |
| `docs/fhir-examples/MTB-135-samples/SAMPLE-GBM-01-tumorboard-fhir-validation.xml` | added | 1 | 0 |
| `docs/fhir-examples/MTB-135-samples/SAMPLE-NSCLC-01-tumorboard-fhir-export.xml` | added | 1839 | 0 |
| `docs/fhir-examples/MTB-135-samples/SAMPLE-NSCLC-01-tumorboard-fhir-validation.xml` | added | 1 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/NgsBericht.java` | modified | 9 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/NgsMetadaten.java` | modified | 53 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/EpisodePartType.java` | modified | 7 | 7 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/ModelNode.java` | modified | 5 | 4 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/NgsPartType.java` | modified | 72 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/mii/MiiMtbRelease.java` | modified | 9 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/NgsBerichtFhirMapper.java` | modified | 115 | 19 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/NgsBerichtService.java` | modified | 50 | 2 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/SampleEpisodes.java` | modified | 30 | 5 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/NgsBerichtPage.java` | modified | 27 | 5 |
| `src/main/resources/static/css/app.css` | modified | 4 | 0 |
| `src/main/resources/templates/episodes/ngs-parts.html` | modified | 22 | 6 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/NgsBerichtFhirMapperTest.java` | modified | 59 | 11 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/NgsBerichtServiceTest.java` | modified | 40 | 2 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/EpisodeControllerTest.java` | modified | 30 | 3 |
<!-- /comforge:observed changed -->

## Limitations

- Probe of NGS_Metadaten (in the model) is not linked; the NGS-Bericht has no link to Probe yet.
- Art_Sequenzierung offers the six MII codes and the HL7 code `ngs-mps`; the other HL7 method types (non-NGS) are left
  out of the dropdown.
- Fragmentierung, Pipeline and Bemerkung are exported as notes, because the profile has no element for them.
- The resource ID of the analysis changed from one per NGS_QC (`ngs-qc:<pk>`) to one per report (`ngs-analysis:<pk>`).
- The NCIt errors remain (terminology server without NCIt; see MTB-128 onward). Resources have no narrative (dom-6).
- The old column `mtb_ngs_bericht.ngs_metadaten` stays (empty after migration); dropping it is left to a later ticket.

## Next steps

- Link Probe to NGS-Bericht / NGS_Metadaten (specimen extension of the analysis).
- Structure Einfache_Variante, RNA/DNA-Fusion and Copy_Number_Variante the same way.
- Load NCIt into the terminology server, then validate again.
