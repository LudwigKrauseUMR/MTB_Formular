# 0025 NGS-Bericht: structured StrukturelleVeraenderungen, one subtree per NGS-Bericht

Status: accepted (2026-12-22, MTB-136). Extends decisions 0023 and 0024.

## Context

MTB-136 asks to fully create the StrukturelleVeraenderungen of the NGS-Bericht (Ploidie, DNA_Fusion with
DNA_Fusion_Partner, RNA_Fusion with RNA_Fusion_Partner, Copy_Number_Variante) with forms, FHIR export and validation, as a
group in the navigation; to allow several NGS-Berichte per Molekulares Tumorboard with one NGS_Metadaten and one of each
complex biomarker per NGS-Bericht; and (added by the owner in the session) example inputs for all sample patients.
The tables exist since decision 0014; DNA-/RNA-Fusion and CNV were simple texts (MTB-129).

## Decision

- **Fusion partners inside the fusion entry.** The profiles `mii-pr-mtb-dna-fusion` and `mii-pr-mtb-rna-fusion` require
  exactly one 5' and one 3' partner (components `five-prime-*`, `three-prime-*`, 1..1). Each fusion entry has two boxes,
  "5'-Fusionspartner" and "3'-Fusionspartner"; the partner rows (`mtb_*_fusion_partner`, new column `seite`) are created
  when a value is entered and removed when emptied. The navigation shows DNA_Fusion_Partner and RNA_Fusion_Partner below
  their fusion, leading to the fusion's section.
- **CNV** has one Positionsbereich (start, end) and the Reported_Affected_Genes as comma-separated list
  (`Gen_Kodierung` rows, "HGNC:3236 EGFR" or a symbol) in its form.
- **Codes** come from the profiles and the package examples: chromosome LOINC LL2938-0 (LA21254-0 … LA21277-1), strand
  Sequence Ontology (SO:0002262 Watson, SO:0002263 Crick), CNV type `http://bwhc.de/mtb/genetics-copy-number-variant`
  (low-level-gain, high-level-gain, loss), copy-number-neutral LoH LOINC LA33-6/LA32-8, genes HGNC when an HGNC ID is
  given (else text), transcripts RefSeq/Ensembl by prefix, COSMIC IDs. Variant value "Present" (LA9633-4), as in the
  examples. Model fields without an element (Effect, 5'/3' domain, non-numeric CNA/CNB/focality) are notes.
- **Text only entries** ("keine nachgewiesen") are kept as Bemerkung of an entry and exported as a note of the
  NGS-Ergebnisse Observation, not as a variant Observation (which would claim a variant without its required parts).
- **Group** "Strukturelle Veränderungen" (Ploidie, DNA-Fusion, RNA-Fusion, Copy-Number-Variante) on the page and
  in the navigation, like NGS-Metadaten and Komplexe Biomarker.
- **Several NGS-Berichte**: they were already possible; with two or more, the navigation has one subtree per NGS-Bericht
  ("NGS-Bericht 2 vom 27.05.2026") whose links lead to that report's sections (`#ngs-<pk>-<slug>`). One NGS_Metadaten,
  TMB, HRD-Score, BRCAness and MSI per NGS-Bericht is enforced by the service (unchanged, now tested).

## Rejected alternatives

- Partners as separate sections with a selector of their fusion: allows fusions with no or several 5' partners, which the
  profiles reject, and needs a dynamic choice list.
- Exporting text-only entries as variant Observations: invalid against the profiles.

## Consequences

- Columns `mtb_ngs_bericht.rna_fusion`, `dna_fusion`, `cnv` are no longer used; their texts move at start-up to the
  Bemerkung of a new entry. New columns: `bemerkung` in `mtb_dna_fusion`, `mtb_rna_fusion`, `mtb_copy_number_variante`;
  `seite` in `mtb_dna_fusion_partner`, `mtb_rna_fusion_partner`.
