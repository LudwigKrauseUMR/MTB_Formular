# MTB-140 — MTB-140 FHIR export of MTB_EpisodeOfCare and NGS_Bericht: validated and corrected

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance 8b49d595ebf9f457863917bef304ddab85513ba76e65e45ea25d621797e1b572 -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-140` |
| Issue | #79 |
| Specification digest | `8dc2f1e5cf6ac84fa0b407120c27e7c4ec6e69eff52033eb0d0923c941380536` (verified) |
| Base commit | `10988d752b06630fa25f0056feb82778c37857ce` |
| Candidate commit | `4c3821e7f9e3f4b2d187b44f2be3d5558fcf6560` |
| Candidate tree | `525a902ec6266df06b5b216307ac0db9ba558025` |
| Validation | PASS at 2026-12-22T12:14:57.877Z |
<!-- /comforge:observed provenance -->

## Changed behavior

Specification: issue #79. The issue contains `FHIR-Export: yes`, so the export example and validation steps of
CLAUDE.md ran: app of the checkout on port 8091 with `jdbc:h2:mem:fhir-example`, validator on localhost:8083.

**1. Baseline (before any change).**
- All FHIR-related tests passed unchanged: 165 tests in EinfacheVarianteFhirMapperTest, FhirValidationServiceTest,
  MiiTumorausbreitungFhirMapperTest, MiiWhoGradZnsFhirMapperTest, MtbFhirExportServiceTest, MtbFhirMapperTest,
  NgsBerichtFhirMapperTest, EpisodeControllerTest and MtbDiagnosisControllerTest.
- One patient with one Tumorboard was entered by plain HTTP form POSTs (the script of MTB-136, extended):
  - every field of every Tumorboard part, two entries per part;
  - two NGS-Berichte with every NGS part;
  - two entries for each repeatable NGS part, including Einfache_Variante with Gen and Positionsbereich;
  - the MTB diagnosis with every section.
  The values belong together: a glioblastoma case with TERT c.-124C>T, TP53 p.(Arg273His), EGFR amplification,
  CDKN2A/B deletion and FGFR3-TACC3.
- `docs/fhir-examples/MTB-140-baseline-export.xml` and `docs/fhir-examples/MTB-140-baseline-validation.xml`: 111 errors,
  193 warnings, 92 information, in 26 kinds.

**2. Sorting.** A finding counts as b) or c) only if the package's own example of the same profile, validated by the
same validator, gets it too, or if the definition it names is missing or contradicts itself. The examples of
Einfache-Variante, Copy-Number-Variant, DNA-Fusion, RNA-Fusion, Mutationslast, HRD-Score, BRCAness, MSI and Ploidie
reproduce every error kind of the baseline. That leaves two findings from our own code (class a):
- the RNA-Seq gene had no code;
- `Condition.category` of the diagnosis.

**Fix (class a).**
- The RNA-Seq gene (component LOINC 48018-6) went out as text only ("No code provided ... HGNC", 4×).
- Ensembl and Entrez gene IDs were extra components coded 81252-9 "Discrete genetic variant", which is the code of a
  variant, not of a gene. The validator did not flag this, but it is a wrong code.
- Now the gene component holds:
  - an HGNC coding when the field has an HGNC ID (`HGNC:3236 EGFR`, as the fusion partner fields already allow);
  - the Ensembl coding (`http://www.ensembl.org`);
  - the NCBI Gene coding (`http://www.ncbi.nlm.nih.gov/gene`, new constant `MiiMtbRelease.NCBI_GENE`).
  This matches the gene of the package example of Einfache_Variante. A symbol alone stays text, and no value is dropped.
- Code: `src/main/java/de/example/notes/mtbdiagnosis/service/NgsBerichtFhirMapper.java` (`rnaSeqGene`).
- No form field, column or data type change. Only the help text of the RNA-Seq gene field now shows the HGNC example
  (`NgsPartType.RNA_SEQ`).
- Test: `src/test/java/de/example/notes/mtbdiagnosis/service/RnaSeqFhirMapperTest.java` (`@Tag("fhir")`, 2 tests).
  Without the fix it fails (1 failure, 1 error); with it, it passes. `NgsBerichtFhirMapperTest` now expects the RNA-Seq
  components without the two 81252-9 entries.

**3. Result.**
- All FHIR-related tests again: 167 passed (the same classes plus RnaSeqFhirMapperTest).
- The example was entered again (RNA-Seq gene now `HGNC:3236 EGFR`, `HGNC:11998 TP53`), then exported and validated:
  `docs/fhir-examples/MTB-140-fhir-export.xml` and `docs/fhir-examples/MTB-140-fhir-validation.xml`.
  123 errors, 193 warnings, 88 information.
- The "No code" warning is gone. In exchange, the newly coded gene IDs are checked against the terminology server,
  which does not know HGNC, Ensembl or NCBI Gene: +12 errors and +4 HGNC value-set warnings, all class c.
- **No error from our code remains.** Every remaining error is class b or c.
- Decision record: `docs/decisions/0029-fhir-validation-findings-classified.md` (sorting rule, the b/c list, the fix,
  rejected alternatives). Decision 0023 stays as it is.
- No advisor rules were added, and no data was dropped.

**Every baseline finding** (counts are issues in the bundle; "After" = `MTB-140-fhir-validation.xml`):

| # | Severity | Finding | Baseline | After | Class | Cause | Done | Gone |
|---|---|---|---|---|---|---|---|---|
| 1 | error | The code system `http://www.genenames.org/geneId` was not found. | 26 | 30 | c | HGNC not on the terminology server | documented (0029) | no, more (fix) |
| 2 | error | None of the codings provided are in the value set 'LOINC Answer Codes for LL1971-2' (http://loi… | 16 | 16 | c | LOINC answer list not on the server | documented (0029) | no |
| 3 | error | The code system `https://www.ncbi.nlm.nih.gov/refseq/` was not found. | 12 | 12 | c | RefSeq not on the server | documented (0029) | no |
| 4 | error | The code system `https://nih-ncpi.github.io/ncpi-fhir-ig/CodeSystem-ncit.html` was not found. | 9 | 9 | c | NCIt not on the server | documented (0029) | no |
| 5 | error | None of the codings provided are in the value set 'Human Genome Variation Society (HGVS) Nomenc… | 8 | 8 | c | follows from HGVS missing on the server | documented (0029) | no |
| 6 | error | The code system `http://bwhc.de/mtb/genetics-copy-number-variant` was not found. | 8 | 8 | b | `mii-pr-mtb-copy-number-variant` prescribes codes of `http://bwhc.de/mtb/genetics-copy-number-variant`, published nowhere | documented (0029) | no |
| 7 | error | The code system `http://varnomen.hgvs.org` was not found. | 8 | 8 | c | HGVS not on the server | documented (0029) | no |
| 8 | error | The code system `http://www.sequenceontology.org` was not found. | 8 | 8 | c | Sequence Ontology not on the server | documented (0029) | no |
| 9 | error | The code system `https://cancer.sanger.ac.uk/cosmic` was not found. | 8 | 8 | c | COSMIC not on the server | documented (0029) | no |
| 10 | error | The code system `http://www.ensembl.org` was not found. | 4 | 8 | c | Ensembl not on the server | documented (0029) | no, more (fix) |
| 11 | error | The code system `http://www.ncbi.nlm.nih.gov/projects/SNP` was not found. | 4 | 4 | c | dbSNP not on the server | documented (0029) | no |
| 12 | error | The code system `http://www.ncbi.nlm.nih.gov/gene` was not found. | 0 | 4 | c | NCBI Gene not on the server | documented (0029) | new (fix) |
| 13 | warning | Constraint failed: dom-6: 'A resource should have narrative for robust management' (defined in … | 56 | 56 | b | HL7 best practice (narrative) | documented (0029) | no |
| 14 | warning | Best Practice Recommendation: In general, all observations should have a performer | 41 | 41 | b | HL7 best practice; the forms have no performer | documented (0029) | no |
| 15 | warning | Best Practice Recommendation: In general, all observations should have an effective[x] () | 37 | 37 | b | HL7 best practice; no date of the observed state in the forms | documented (0029) | no |
| 16 | warning | None of the codings provided are in the value set 'HUGO Gene Nomenclature Committee Gene Names … | 10 | 14 | c | HGNC codes cannot be checked on the server | documented (0029) | no, more (fix) |
| 17 | warning | A definition for the code system `http://loinc.org` could not be found, so the code cannot be v… | 8 | 8 | c | LOINC definition not on the server | documented (0029) | no |
| 18 | warning | None of the codings provided are in the value set 'MII VS Molekulare Biomarker' (https://www.me… | 8 | 8 | b | `mii-vs-mtb-molekulare-biomarker` includes only the MII code system, the profiles use LOINC/NCIt | documented (0029) | no |
| 19 | warning | ValueSet 'http://hl7.org/fhir/uv/genomics-reporting/ValueSet/high-low-codes-vs' not found | 8 | 8 | b | bound (required) by TMB/HRD/BRCAness/Ploidie, missing in Genomics Reporting 3.0.0 | documented (0029) | no |
| 20 | warning | Found multiple matching profiles for … among choices: https://www.medizininformatik-initiative.… | 5 | 5 | b | target profiles Patient and PatientPseudonymisiert overlap | documented (0029) | no |
| 21 | warning | No code provided, and a code should be provided from the value set 'HUGO Gene Nomenclature Comm… | 4 | 0 | a | RNA-Seq gene had no code | fixed: gene component with HGNC, Ensembl, NCBI Gene | yes |
| 22 | warning | No code provided, and a code should be provided from the value set 'Observation Interpretation … | 4 | 4 | b | Interpretation of Einfache_Variante is text (decision 0028) | documented (0029) | no |
| 23 | warning | ValueSet 'http://ensembl.org' not found | 4 | 4 | b | transcript slice binds a code system URL (decision 0028) | documented (0029) | no |
| 24 | warning | A definition for the code system `http://snomed.info/sct\|http://snomed.info/sct/90000000000020… | 3 | 3 | c | SNOMED version 20260301 not on the server | documented (0029) | no |
| 25 | warning | Found multiple matching profiles for … among choices: http://hl7.org/fhir/uv/genomics-reporting… | 2 | 2 | b | HL7, molgen and MTB genomic-study-analysis overlap | documented (0029) | no |
| 26 | warning | UCUM Codes that contain human readable annotations like {Base} can be misleading (e.g. they are… | 2 | 2 | b | unit `1/1000000{Base}` of the package example | documented (0029) | no |
| 27 | warning | None of the codings provided are in the value set 'Condition Category Codes' (http://hl7.org/fh… | 1 | 1 | a | Condition.category SNOMED 55342001 (Diagnose page) | not fixed: Diagnose page, out of scope | no |

FHIR export example: requested (`FHIR-Export: yes`) and done, validated with the validator on localhost:8083.

## Validation

<!-- comforge:observed gates 8b49d595ebf9f457863917bef304ddab85513ba76e65e45ea25d621797e1b572 -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed 8b49d595ebf9f457863917bef304ddab85513ba76e65e45ea25d621797e1b572 -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed 8b49d595ebf9f457863917bef304ddab85513ba76e65e45ea25d621797e1b572 -->
11 file(s) changed, +11333 −9.

| Path | Change | + | − |
|---|---|---|---|
| `README.md` | modified | 1 | 1 |
| `docs/decisions/0029-fhir-validation-findings-classified.md` | added | 48 | 0 |
| `docs/fhir-examples/MTB-140-baseline-export.xml` | added | 5617 | 0 |
| `docs/fhir-examples/MTB-140-baseline-validation.xml` | added | 1 | 0 |
| `docs/fhir-examples/MTB-140-fhir-export.xml` | added | 5573 | 0 |
| `docs/fhir-examples/MTB-140-fhir-validation.xml` | added | 1 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/NgsPartType.java` | modified | 1 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/mii/MiiMtbRelease.java` | modified | 3 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/NgsBerichtFhirMapper.java` | modified | 24 | 5 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/NgsBerichtFhirMapperTest.java` | modified | 2 | 2 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/RnaSeqFhirMapperTest.java` | added | 62 | 0 |
<!-- /comforge:observed changed -->

## Limitations

Remaining b) findings, with the definition that causes them:
- `mii-pr-mtb-copy-number-variant`: component codes from `http://bwhc.de/mtb/genetics-copy-number-variant`, a code
  system that is published nowhere (8 errors).
- `mii-pr-mtb-mutationslast`, `-hrd-score`, `-brcaness`, `-ploidie`: `Observation.interpretation` bound (required) to
  `http://hl7.org/fhir/uv/genomics-reporting/ValueSet/high-low-codes-vs`, which Genomics Reporting 3.0.0 lacks.
- `mii-vs-mtb-molekulare-biomarker` includes only `mii-cs-mtb-molekulare-biomarker`, while the profiles and their
  examples use LOINC 94076-7, 107286-7, 81695-9 and NCIt C18303.
- `mii-pr-mtb-einfache-variante`:
  - the transcript slice binds `http://ensembl.org`, which is not a value set;
  - Interpretation is text, because `observation-interpretation` doesn't fit (decision 0028).
- TMB unit `1/1000000{Base}` as in `Observation-MII-EXA-MTB-Mutationslast-1`.
- Overlapping target profiles: MII Patient / PatientPseudonymisiert, and HL7 / molgen / MTB genomic-study-analysis.
- HL7 best practice: narrative (dom-6), performer, effective[x]. The MII examples do not meet them either, and the
  forms have no performer and no date of the observed state for Einwilligung, Probe and the NGS parts.

Remaining c) findings: `blaze-terminology` lacks the following, and the `hgvs-vs` and LL1971-2 "not in value set" errors
follow from it:
- HGNC, Ensembl, NCBI Gene, RefSeq, HGVS, dbSNP, COSMIC;
- Sequence Ontology, NCIt;
- the LOINC answer list LL1971-2 and SNOMED version 20260301.

Not fixed although class a): `Condition.category` SNOMED 55342001 is outside the extensible `condition-category`
binding (1 warning). The Condition comes from the Diagnose page (`MtbFhirMapper`), which issue #79 puts out of scope.

Next steps:
- Decide on `Condition.category` in a Diagnose ticket (e.g. `encounter-diagnosis` next to the SNOMED code).
- Load HGNC, Ensembl, NCBI Gene, RefSeq, HGVS, dbSNP, COSMIC, SO and NCIt into the terminology server (or validate
  against one that has them); most remaining errors would then go away.
- Report the definition gaps (bwhc code system, `high-low-codes-vs`, biomarker value set, `http://ensembl.org`
  binding) to the MII MTB module.
