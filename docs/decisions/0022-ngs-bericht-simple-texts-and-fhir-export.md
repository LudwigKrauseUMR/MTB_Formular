# 0022 NGS-Bericht: direct parts as simple texts, exported as MII DiagnosticReport

Status: accepted (2026-12-21, MTB-129). Extends decision 0018 (exported episode parts) and 0021 (Tumorboard export).

## Context

MTB-129 asks for the data type NGS_Bericht of the MII MTB logical model (`MII_MTB_LM_wo_cardinalities.svg`), with its
direct dependencies (TMB and so on) filled "only with simple strings", plus FHIR export and validation. The table
`mtb_ngs_bericht` and one table per dependency exist since MTB-121 (decision 0014); the form had only the
Erstellungsdatum. Profiles: MII MTB 2026.0.1.

## Decision

- **Twelve text columns on `mtb_ngs_bericht`**, one per class directly below NGS_Bericht: NGS_QC, NGS_Metadaten, TMB,
  HRD_Score, BRCAness, MSI, Einfache_Variante, RNA_Seq, RNA_Fusion, DNA_Fusion, Ploidie, CNV (up to 4000 characters,
  optional). They are ordinary fields of the generic part form, so form, checks and search need no special code.
- **Export** (`NgsBerichtFhirMapper`, in the diagnosis and the Tumorboard Bundle):
  - NGS_Bericht → DiagnosticReport `mii-pr-mtb-ngs-bericht` (LOINC 51969-4, category GE, `issued` = Erstellungsdatum).
  - Ten results → one Observation each, text in `valueString`, referenced from `result`.
  - NGS_QC and NGS_Metadaten → notes of one Procedure `mii-pr-mtb-genomic-study`, referenced with the extension
    `mii-ex-mtb-ngs-bericht-genomic-study`.
- **An Observation claims its MII profile only where the profile allows a text value:** BRCAness, Einfache Variante,
  RNA-Seq, CNV. Not claimed: TMB and MSI (value must be a Quantity), HRD-Score (integer), RNA-/DNA-Fusion (10 and 6
  mandatory coded components), Ploidie (mandatory NCIt code whose system no terminology server has). These carry the
  same code as the profile where there is a resolvable one, otherwise `code.text`. `result` is openly sliced, so the
  report stays valid.

## Rejected alternatives

- Writing the text into the existing child tables (`mtb_tmb.interpretation`, ...): RNA_Seq, CNV, the fusions, Ploidie,
  QC and Metadaten have no general text column, and those tables are meant for structured values.
- Parsing numbers out of the texts for TMB, MSI and HRD: guesses clinical values from free text.
- Claiming all profiles: gives validation errors for every text.
- Linking the report to the episode's Proben: the form does not say which Probe was sequenced.

## Consequences

- When a part gets a structured form, its text column has to be migrated by hand; its Observation can then claim the
  MII profile.
- Several variants are entered in one text and become one Observation.
