# MTB-139 — MTB-139 Structured Einfache_Variante and complete RNA_Seq (NGS-Bericht)

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance 359e832ffd574c768a32b543847fd2cdf1b18b8862ee5f8046880475737a9fbc -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-139` |
| Issue | #77 |
| Specification digest | `1bc2214dffcaacca817a103bd3e56e10bdcfb894bd8b089621c3480ad0f37b60` (verified) |
| Base commit | `5b6dc9c235361525b1c3af8bb1a10bef39c096e9` |
| Candidate commit | `e18ad95be11d1e513a00036ed523c8cdda50d0c4` |
| Candidate tree | `1fa89492e15be396d45be905caccd061f7aa692a` |
| Validation | PASS at 2026-12-22T11:32:37.650Z |
<!-- /comforge:observed provenance -->

## Changed behavior

Specification: issue #77 ("Structured Einfache_Variante and complete RNA_Seq (NGS-Bericht)").

**Owner decision in the session.** The issue asks to check RNA_Seq "with the running validator" but has no
"FHIR-Export: yes" line, and CLAUDE.md forbids calling the validator without it. The owner decided: the validator only
for the RNA_Seq check, without the app on port 8091 and without files in `docs/fhir-examples/`. So the FHIR output of
Einfache_Variante was checked by tests and against the package definitions, not by the validator.

**Profile.** `mii-pr-mtb-einfache-variante` is the right name (base `modul-molgen/variante`). Its MTB slices are
exactly the components of the new form: chromosome-identifier, gene-studied, representative-transcript-ref-seq,
dna-region, exact-start-end, representative-coding-hgvs, representative-protein-hgvs, ref-allele, alt-allele,
sample-allelic-frequency, allelic-read-depth and variation-code. The code systems follow the package example
`Observation-MII-EXA-MTB-Einfache-Variante`. Decision 0028 lists codes and systems.

**Data.** `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/EinfacheVariante.java` gets the columns of
the profile that the model lacks: chromosom, dna_change, protein_change, transcript_id, ref_allele, alt_allele,
allelic_frequency, read_depth, dbsnp_id, cosmic_id, dna_region, varianten_id and bemerkung. The model's Interpretation
stays. Gen (Gen_Kodierung) and Positionsbereich use the existing tables, one row each and only with values.

**GUI.** `NgsPartType.EINFACHE_VARIANTE` is a repeatable part after Komplexe Biomarker, as in the model:
- The boxes "Gen (Gen_Kodierung)" and "Positionsbereich" sit inside each entry.
- Each entry has its own Save; the final Save shows only without entries.
- Chromosome is a dropdown (required binding LL2938-0). The other fields have examples (withHelp); DNA region and
  Interpretation have suggestions (decisions 0009/0010).
- The navigation shows Einfache_Variante → Gen_Kodierung, Positionsbereich.

Browser check (Playwright, app on port 8092 with an in-memory database): NSCLC report 1 shows two variants with both
boxes and two Save buttons. Saving variant 2 shows "Einfache Variante saved." and the button stays at the same place
(430 → 430 px).

**Old texts.** `NgsBerichtService.moveTextsToParts` moves `mtb_ngs_bericht.einfache_variante` into the Bemerkung of a
new entry, without parsing values out of it. The NGS-Bericht form no longer has the text field.

**FHIR.** There is one Observation per entry with the profile, listed in `hasMember` of "NGS-Ergebnisse":
- Code 69548-6, value LA9633-4, method LA26398-0.
- Varianten-ID as identifier, Interpretation as `interpretation.text`, Bemerkung as note.
- Entries with only a Bemerkung become notes of "NGS-Ergebnisse".

While testing, the export test showed a gap from MTB-136: "NGS-Ergebnisse" was only exported with components or
members, so a report whose results were only notes lost them. With the old text now being a note, this would have
dropped it from the export. "NGS-Ergebnisse" is now also exported with notes only.

**RNA_Seq.**
- Validator check on 2026-12-22: `mii-pr-mtb-rna-seq` is still not usable. A minimal RNA-Seq resource with only gene
  and Ensembl ID got 15 errors, two for each of the six slices without a code (transcript-id, transcripts-per-million,
  tissue-corrected-expression, raw-counts, library-size, cohort-ranking): "Slicing cannot be evaluated: Could not match
  discriminator (code)". One error each came from HGNC and Ensembl, which the terminology server lacks. With all values
  there were 51 errors. So RNA_Seq keeps the HL7 `variant` profile.
- All RNA_Seq attributes of the logical model already have fields, so nothing was missing there.
- New: an RNA_Seq entry whose Varianten-ID matches an Einfache_Variante of the same NGS-Bericht refers to it with
  `derivedFrom`; otherwise it keeps only its identifier.

**Comparison with the MV64e `Snv` DTO** (`libs/mtb64e-dto-library/src/main/java/dev/pcvolkmer/mv64e/model/Snv.java`,
unchanged):
- Same content: chromosome, gene, transcriptId, position (start/end), refAllele, altAllele, dnaChange, proteinChange,
  readDepth, allelicFrequency, id (our Varianten-ID).
- Only in MV64e:
  - exonId (ours is the free text DNA-Region of the profile).
  - localization (coding/regulatory/splicing region; not in the MII profile).
  - interpretation as a ClinVar coding (ours is the model's text Interpretation).
  - externalIds as a generic list (ours: dbSNP and COSMIC fields).
- Only here: Ensembl ID and Name_Gen of the gene (Gen_Kodierung), Bemerkung.
- Type differences: readDepth is Integer in MV64e and Long here; the transcript is a structured system+value in MV64e
  and text coded by prefix here.

**Samples.** Each sample NGS-Bericht has believable variants with every field: GBM TERT c.-124C>T, NSCLC EGFR
exon 19 deletion and TP53 p.(Arg273His), the RNA-panel report EGFR exon 19 deletion, CRC BRAF p.(Val600Glu), BC PIK3CA
p.(His1047Arg). The Bemerkung is the earlier simple text, so stored samples are completed by the MTB-138 upgrade. The
RNA-Seq entries of NSCLC (both reports) and CRC carry the variant's Varianten-ID, so the export links them; GBM and BC
show the case without a link. Coordinates (GRCh38), dbSNP and COSMIC IDs are believable but not checked one by one.

**Tests.**
- `src/test/java/de/example/notes/mtbdiagnosis/service/EinfacheVarianteFhirMapperTest.java` (`@Tag("fhir")`):
  - all fields and their components;
  - empty fields left out, a gene symbol alone as text, a text-only entry as a note;
  - RNA-Seq `derivedFrom` with and without a matching ID.
- `EpisodeControllerTest`: boxes, Save per entry and navigation subtree; saving and checks (frequency over 100,
  unknown chromosome, non-number end).
- `NgsBerichtServiceTest`: gene and position stored only with values; the text migration now also moves Einfache
  Variante (12 texts).
- `TumorboardSchemaTest`: the new columns.

Existing tests changed because the text field is gone:
- The NGS-Bericht form fields.
- The group cut in `ngsBerichtPageShowsTheGroupsOfItsParts`.
- `NgsBerichtFhirMapperTest` (text-only Einfache Variante is a note now, not a component).
- `MtbFhirExportServiceTest` (the second report gets a text-only entry instead of the text).
- `SampleDataTest`.

FHIR export example: not requested (the issue has no "FHIR-Export: yes" line); the validator was called only for the
RNA_Seq check (owner decision).

## Validation

<!-- comforge:observed gates 359e832ffd574c768a32b543847fd2cdf1b18b8862ee5f8046880475737a9fbc -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed 359e832ffd574c768a32b543847fd2cdf1b18b8862ee5f8046880475737a9fbc -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed 359e832ffd574c768a32b543847fd2cdf1b18b8862ee5f8046880475737a9fbc -->
20 file(s) changed, +889 −74.

| Path | Change | + | − |
|---|---|---|---|
| `README.md` | modified | 2 | 2 |
| `docs/data-model/mii-mtb-tables.md` | modified | 14 | 1 |
| `docs/decisions/0028-structured-einfache-variante.md` | added | 46 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/EinfacheVariante.java` | modified | 286 | 2 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/NgsBericht.java` | modified | 13 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/EpisodePartType.java` | modified | 5 | 4 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/ModelNode.java` | modified | 8 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/NgsPartType.java` | modified | 57 | 8 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/mii/MiiMtbRelease.java` | modified | 9 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/NgsBerichtFhirMapper.java` | modified | 107 | 19 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/NgsBerichtService.java` | modified | 8 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/SampleEpisodes.java` | modified | 59 | 13 |
| `src/main/resources/templates/episodes/ngs-parts.html` | modified | 8 | 1 |
| `src/test/java/de/example/notes/mtbdiagnosis/domain/tumorboard/TumorboardSchemaTest.java` | modified | 13 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/EinfacheVarianteFhirMapperTest.java` | added | 150 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MtbFhirExportServiceTest.java` | modified | 4 | 1 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/NgsBerichtFhirMapperTest.java` | modified | 4 | 6 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/NgsBerichtServiceTest.java` | modified | 39 | 5 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/SampleDataTest.java` | modified | 3 | 3 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/EpisodeControllerTest.java` | modified | 54 | 6 |
<!-- /comforge:observed changed -->

## Limitations

- The FHIR output of Einfache_Variante was not run through the validator (owner decision). The terminology server lacks
  HGNC, Ensembl, RefSeq and COSMIC (MTB-136), so those codings would give errors there.
- The transcript slice binds `http://ensembl.org`, a code system URL rather than a value set. The package example uses
  RefSeq anyway, and so do we.
- Interpretation is free text with suggestions, not a coded ClinVar significance as in MV64e.
- Stored samples keep their earlier RNA-Seq Varianten-IDs (e.g. RNA-NSCLC-0), because these differ from the new
  examples. So the RNA-Seq link only shows for newly loaded samples.
- One Gen and one Positionsbereich per Einfache_Variante in the form, although the tables allow more.

Next steps:
- Run the Einfache_Variante export through the validator in a ticket with "FHIR-Export: yes".
- A coded significance (ClinVar), if the MII adds a binding for it.
