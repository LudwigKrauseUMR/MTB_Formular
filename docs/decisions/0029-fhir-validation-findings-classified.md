# 0029 Validator findings of the Tumorboard export are classified; the RNA-Seq gene holds all gene IDs

Status: accepted (2026-12-22, MTB-140). Extends decisions 0023, 0025 and 0028.

## Context

Issue #79 asks that the FHIR export of the Tumorboard (`GET /episodes/{pk}/fhir.xml`) with every part and every
NGS-Bericht part filled validates against MII MTB 2026.0.1 without errors that our code causes, and that every finding
is sorted into a) our mapping, b) the MII or HL7 definitions, c) the terminology server. The baseline (validator on
localhost:8083, 2026-12-22) had 111 errors and 193 warnings in 26 kinds.

## Decision

- **How a finding is classified:** a finding is b) or c) only when the package's own example of the same profile gets
  it too (validated with the same validator), or when the definition it names is missing or contradicts itself. Every
  other finding is a). The examples of Einfache-Variante, CNV, DNA/RNA-Fusion, TMB, HRD, BRCAness, MSI and Ploidie
  reproduce every error kind of the baseline.
- **c) terminology server:** `blaze-terminology` lacks HGNC (`http://www.genenames.org/geneId`), Ensembl, NCBI Gene,
  RefSeq, HGVS (`http://varnomen.hgvs.org`), dbSNP, COSMIC, Sequence Ontology, NCIt, the LOINC answer list LL1971-2 and
  the SNOMED version 20260301. The "not in value set" errors for `hgvs-vs` and LL1971-2 follow from this.
- **b) definitions:** `high-low-codes-vs` is bound (required) by the TMB, HRD, BRCAness and Ploidie profiles but is not
  in Genomics Reporting 3.0.0; `mii-vs-mtb-molekulare-biomarker` only includes the MII code system, while the profiles
  and examples use LOINC 94076-7, 107286-7, 81695-9 and NCIt C18303; the CNV profile prescribes codes of
  `http://bwhc.de/mtb/genetics-copy-number-variant`, a code system that is published nowhere; the transcript slice of
  Einfache_Variante binds `http://ensembl.org` (0028); interpretation of Einfache_Variante as text (0028); the TMB unit
  `1/1000000{Base}` is that of the example; narrative (dom-6), performer and effective are HL7 best-practice
  recommendations that the MII examples do not meet either, and the forms have no performer and no date of the observed
  state for those resources; two "multiple matching profiles" warnings come from target profiles that overlap (MII
  Patient and PatientPseudonymisiert; HL7, molgen and MTB genomic-study-analysis).
- **a) fixed:** the RNA-Seq gene (component 48018-6) had no code ("No code provided ... HGNC"), and the Ensembl and
  Entrez gene IDs were components coded 81252-9 "Discrete genetic variant". Now the gene component holds an HGNC coding
  when the field has an HGNC ID ("HGNC:3236 EGFR"), and Ensembl and NCBI Gene (`http://www.ncbi.nlm.nih.gov/gene`)
  codings, as the gene of Einfache_Variante does in the package example.
- **a) not fixed:** `Condition.category` SNOMED 55342001 is outside the extensible `condition-category` binding. The
  Condition comes from the Diagnose page (`MtbFhirMapper`), which issue #79 puts out of scope.
- No advisor rules and no dropped data: the remaining findings stay visible in the validation result.

## Rejected alternatives

- Setting `effective[x]` of NGS parts to the report date: the report date is when the report was written, not when the
  observed state held; HL7 Genomics Reporting uses `issued` for that.
- Leaving the gene codes out to avoid the terminology errors: that drops data and only hides a server gap.

## Consequences

- The fix adds class-c errors: the HGNC, Ensembl and NCBI Gene codes of RNA-Seq are now checked and unknown to the
  server (111 → 123 errors, all c). They go away with a terminology server that has these systems.
- A new validation compares against this classification; a finding of a new kind needs a package example check first.
