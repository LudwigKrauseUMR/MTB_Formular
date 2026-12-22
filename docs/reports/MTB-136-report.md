# MTB-136 — MTB-136 Structured StrukturelleVeraenderungen, one navigation subtree per NGS-Bericht

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance 0674067a3f490096b4b03ccc6ef073f543fbafe101396838ca57b76b49c292bd -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-136` |
| Issue | #71 |
| Specification digest | `1ba8d7cca0ca0e92e72435864fe7a43566ee4e93a37966e2d0cc0f3b00e60997` (verified) |
| Base commit | `dd13e1b689625b161fdbcf0e714774f00c097fe2` |
| Candidate commit | `d8ec8e516a7854a3911829c7dfe312096f490b44` |
| Candidate tree | `626aa4ddab2c74ceb3fd3c6946b8418f687294ca` |
| Validation | PASS at 2026-12-22T08:23:58.640Z |
<!-- /comforge:observed provenance -->

## Changed behavior

Specification (issue #71): more than one NGS-Bericht per Molekulares Tumorboard, but only one Komplexe Biomarker and
NGS-Metadaten per NGS-Bericht; implement StrukturelleVeraenderungen fully with GUI, FHIR export and validation
(Ploidie, DNA_Fusion, DNA_Fusion_Partner, RNA_Fusion, RNA_Fusion_Partner, Copy_Number_Variante) and put them in a
StrukturelleVeraenderungen group of the navigation; `FHIR-Export: yes`. **Added by the owner during the session, after the
issue was published:** "also add example NGS-Bericht inputs for all examples" (not in the issue text; see below).

What a user can do now:

- **DNA-Fusion** (any number per report): reads, 5'/3' domain, Varianten-ID, Bemerkung, and in two boxes the
  **5'- and 3'-Fusionspartner (DNA_Fusion_Partner)** with chromosome (dropdown 1–22, X, Y), position and gene.
- **RNA-Fusion** (any number): reads, COSMIC-ID, effect, 5'/3'-Fusionspartner, Varianten-ID, Bemerkung, and the
  **5'- and 3'-Fusionspartner (RNA_Fusion_Partner)** with gene, transcript ID, exon ID, transcript position and strand
  (dropdown Watson/Crick).
- **Copy-Number-Variante** (any number): chromosome, Positionsbereich (start, end), affected genes (comma-separated,
  "HGNC:3236 EGFR" or a symbol), type (low-level gain, high-level gain, loss), total/relative copy number, CNA, CNB,
  focality, copy-number-neutral LoH (ja/nein), Varianten-ID, Bemerkung.
- **Group "Strukturelle Veränderungen"** on the NGS-Bericht page (Ploidie, DNA-Fusion, RNA-Fusion, CNV) and in the
  navigation (StrukturelleVeraenderungen → Ploidie, DNA_Fusion → DNA_Fusion_Partner, RNA_Fusion → RNA_Fusion_Partner,
  Copy_Number_Variante). Partner entries lead to their fusion's section.
- **Several NGS-Berichte:** were already possible (the NSCLC sample has two); now the navigation shows, when there are two
  or more, one subtree per report ("NGS-Bericht 2 vom 27.05.2026") whose links lead to that report's forms. One
  NGS-Metadaten, TMB, HRD-Score, BRCAness and MSI per report is enforced by the service (a second entry is rejected) and
  now covered by a test; kits, sequencer, fusions, CNV and RNA-Seq stay repeatable.
- **FHIR export:** `mii-pr-mtb-dna-fusion`, `mii-pr-mtb-rna-fusion` and `mii-pr-mtb-copy-number-variant` Observations
  (LOINC 69548-6, value Present LA9633-4 as in the package examples) with the profile components: `five-prime-*` /
  `three-prime-*` (MII code system mii-cs-mtb-molekulare-biomarker), reads 82121-5, COSMIC 81252-9, chromosome 48000-4
  (LOINC LL2938-0), range 81254-5, genes 48018-6 (HGNC when an HGNC ID is given), copy number 82155-3, relative CN, CNA,
  CNB, focality, bwHC type, LoH. Effect, domains and non-numeric CNA/CNB/focality are notes. Entries with only a text
  ("keine nachgewiesen") are a note of the NGS-Ergebnisse Observation, not a variant.
- **Old data:** the simple texts RNA-Fusion, DNA-Fusion and CNV of the NGS-Bericht form move at start-up to the Bemerkung
  of a new entry (as in MTB-131/135); only Einfache Variante stays a text.
- **Samples (owner's addition):** every sample tumor board has structural-change inputs: GBM FGFR3::TACC3 as DNA and RNA
  fusion with both partners, EGFR amplification and CDKN2A/B deletion; NSCLC EGFR amplification; CRC 20q low-level gain;
  BC CCND1 amplification; negative findings ("keine nachgewiesen", "nicht bestimmt") as Bemerkung entries.

Code: domain (`NgsBericht` lists; `DnaFusion`/`RnaFusion` partner lists, `partner5…`/`partner3…` form properties,
`bemerkung`; partners `seite`; `CopyNumberVariante` range and genes), `NgsPartType` (3 types, group
`STRUKTURELLE_VERAENDERUNGEN`, `fieldGroups()`), `ModelNode`, `EpisodePartType`, `EpisodeNavigation.NgsBerichtLink`,
`EpisodeService.navigation`, `NgsBerichtService`, `NgsBerichtFhirMapper`, `MiiMtbRelease`, `ngs-parts.html` (partner
fieldsets), `navigation.html` (per-report subtrees, `modelNodes(nodes, page, prefix)`), `app.css`, `SampleEpisodes`;
decision `docs/decisions/0025-structured-strukturelle-veraenderungen.md`, `mii-mtb-tables.md`, README.

Design decisions (details in 0025): partners inside each fusion entry, because the profiles want exactly one 5' and one
3' partner (rejected: separate partner sections with a fusion selector, which allows invalid counts); one range and a
gene list per CNV in its form; codes from the profiles and package examples; text-only entries as notes.

Tests during development (only affected classes, one Maven run with two test JVMs): `EpisodeControllerTest` 37,
`MtbDiagnosisControllerTest` 83, `PatientControllerTest` 13 (navigation template changed), `NgsBerichtServiceTest` 8,
`NgsBerichtFhirMapperTest` 7, `MtbFhirExportServiceTest` 10, `SampleDataTest` 10, `SearchServiceTest` 4,
`EpisodeServiceTest` 10, `TumorboardSchemaTest` 3. One new test failed first on my own expectation (escaped apostrophe,
dropdowns of an empty section); fixed and re-run alone: passed. New tests: `fusionPartnersAndCnvRangesAreStoredWithTheirValues`,
`ngsMetadatenAndEachComplexBiomarkerOccurOncePerBericht`, `structuralChangesFollowTheirProfiles`,
`structuralChangesAreAGroupAndFusionsShowTheirPartners`, `navigationHasEachNgsBerichtWhenThereAreSeveral`; migration test
extended to the three texts. Full suite inside `comforge verify`: PASS.

Browser check (Playwright, Chromium, app on 8091 with in-memory database): the GBM page shows the group with the
partner boxes and sample values; the NSCLC navigation shows two report subtrees; links of report 1, report 2 and the
group link of report 2 bring their target to the top of the window (16 px after the smooth scroll). Long names in the
deeper tree wrapped instead of being cut (CSS added).

FHIR example (requested): patient FHIR-EXAMPLE-136, every field filled, two entries in each repeatable section (both
partners of each fusion), entered by HTTP form POSTs: `docs/fhir-examples/MTB-136-fhir-export.xml`, 59 resources (35
before MTB-135, 47 with MTB-135). Validation `MTB-136-fhir-validation.xml`: **71 errors, 175 warnings, 90 information**.
Errors by cause: 9 NCIt (known); 22 HGNC, 8 RefSeq, 8 Sequence Ontology, 8 bwHC CNV type, 4 COSMIC: "code system not
found" on the validator's terminology server; 12 "LA9633-4 not in LL1971-2" (the required value set of the variant
value). **The official MII package examples `Observation-MII-EXA-MTB-RNA-Fusion-1`, `-DNA-Fusion-1` and
`-Copy-Number-Variant-1` give exactly these errors on the same validator** (bwHC; HGNC, RefSeq, SO, COSMIC and LL1971-2),
so they come from the terminology server and the package, not from this mapping; no other error. The four sample
tumor boards (`docs/fhir-examples/MTB-136-samples/`): BC 9, CRC 9, GBM 24, NSCLC 10 errors, all of these kinds. The
first full fill was stopped by my own 2-minute limit (about 100 requests of ~1 s each) and repeated on a fresh app.

No new dependencies. Owner-controlled files unchanged.

## Validation

<!-- comforge:observed gates 0674067a3f490096b4b03ccc6ef073f543fbafe101396838ca57b76b49c292bd -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed 0674067a3f490096b4b03ccc6ef073f543fbafe101396838ca57b76b49c292bd -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed 0674067a3f490096b4b03ccc6ef073f543fbafe101396838ca57b76b49c292bd -->
36 file(s) changed, +12643 −65.

| Path | Change | + | − |
|---|---|---|---|
| `README.md` | modified | 4 | 3 |
| `docs/data-model/mii-mtb-tables.md` | modified | 8 | 3 |
| `docs/decisions/0025-structured-strukturelle-veraenderungen.md` | added | 45 | 0 |
| `docs/fhir-examples/MTB-136-fhir-export.xml` | added | 4911 | 0 |
| `docs/fhir-examples/MTB-136-fhir-validation.xml` | added | 1 | 0 |
| `docs/fhir-examples/MTB-136-samples/SAMPLE-BC-01-tumorboard-fhir-export.xml` | added | 1334 | 0 |
| `docs/fhir-examples/MTB-136-samples/SAMPLE-BC-01-tumorboard-fhir-validation.xml` | added | 1 | 0 |
| `docs/fhir-examples/MTB-136-samples/SAMPLE-CRC-01-tumorboard-fhir-export.xml` | added | 1195 | 0 |
| `docs/fhir-examples/MTB-136-samples/SAMPLE-CRC-01-tumorboard-fhir-validation.xml` | added | 1 | 0 |
| `docs/fhir-examples/MTB-136-samples/SAMPLE-GBM-01-tumorboard-fhir-export.xml` | added | 1980 | 0 |
| `docs/fhir-examples/MTB-136-samples/SAMPLE-GBM-01-tumorboard-fhir-validation.xml` | added | 1 | 0 |
| `docs/fhir-examples/MTB-136-samples/SAMPLE-NSCLC-01-tumorboard-fhir-export.xml` | added | 1979 | 0 |
| `docs/fhir-examples/MTB-136-samples/SAMPLE-NSCLC-01-tumorboard-fhir-validation.xml` | added | 1 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/CopyNumberVariante.java` | modified | 112 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/DnaFusion.java` | modified | 126 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/DnaFusionPartner.java` | modified | 17 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/NgsBericht.java` | modified | 27 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/RnaFusion.java` | modified | 179 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/RnaFusionPartner.java` | modified | 17 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/EpisodeNavigation.java` | modified | 11 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/EpisodePartType.java` | modified | 5 | 6 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/ModelNode.java` | modified | 10 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/NgsPartType.java` | modified | 110 | 3 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/mii/MiiMtbRelease.java` | modified | 19 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/EpisodeService.java` | modified | 8 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/NgsBerichtFhirMapper.java` | modified | 239 | 3 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/NgsBerichtService.java` | modified | 20 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/SampleEpisodes.java` | modified | 46 | 20 |
| `src/main/resources/static/css/app.css` | modified | 6 | 0 |
| `src/main/resources/templates/episodes/ngs-parts.html` | modified | 14 | 4 |
| `src/main/resources/templates/navigation.html` | modified | 20 | 5 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MtbFhirExportServiceTest.java` | modified | 1 | 1 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/NgsBerichtFhirMapperTest.java` | modified | 67 | 4 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/NgsBerichtServiceTest.java` | modified | 75 | 6 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/SampleDataTest.java` | modified | 2 | 2 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/EpisodeControllerTest.java` | modified | 51 | 2 |
<!-- /comforge:observed changed -->

## Limitations

- The issue text (#71) does not contain the owner's addition "also add example NGS-Bericht inputs for all examples";
  it was given in the session and is implemented; changing the issue is left to the owner.
- Validation errors from the terminology server (no HGNC, RefSeq, Sequence Ontology, COSMIC, bwHC CNV, NCIt code
  systems; LA9633-4 not accepted for LL1971-2) remain; the official package examples have the same errors.
- A gene is coded only when given as HGNC ID; a symbol alone is exported as text. Chromosome and position of a fusion
  partner are taken as entered (no check against the reference genome).
- Effect, 5'/3' domain and non-numeric CNA/CNB/focality have no element and are notes. CNV has one Positionsbereich.
- Einfache_Variante (with Gen_Kodierung and Positionsbereich) is still a simple text.
- Columns `mtb_ngs_bericht.rna_fusion`, `dna_fusion`, `cnv` stay (empty after migration).

## Next steps

- Structure Einfache_Variante the same way (mii-pr-mtb-einfache-variante).
- Load HGNC, Sequence Ontology, RefSeq, COSMIC and the bwHC code system into the terminology server; clarify LL1971-2
  with the MII (the package examples fail it too).
- Optionally look up HGNC IDs for gene symbols.
