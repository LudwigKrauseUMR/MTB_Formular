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
  - The ten results (TMB ... CNV) → one Observation "NGS-Ergebnisse" in `result` with one component per filled text:
    `valueString`, coded as in the part's MII profile (Ploidie: `code.text` only, its NCIt system is on no terminology
    server).
  - NGS_QC and NGS_Metadaten → notes of one Procedure `mii-pr-mtb-genomic-study`, referenced with the extension
    `mii-ex-mtb-ngs-bericht-genomic-study`.
- **Why one Observation:** `result` of `mii-pr-mtb-ngs-bericht` 2026.0.1 is sliced by profile, and its slice
  `Tumorzellgehalt` (max 1) targets the base type `Observation`, which every Observation matches. The validator reported
  44 "Element matches more than one slice" errors for the full example with one Observation per part, none with one
  Observation with components. It claims no MII profile, because the parts' profiles need structured values (Quantity
  for TMB and MSI, integer for HRD-Score, mandatory coded components for the fusions).

## Rejected alternatives

- Writing the text into the existing child tables (`mtb_tmb.interpretation`, ...): RNA_Seq, CNV, the fusions, Ploidie,
  QC and Metadaten have no general text column, and those tables are meant for structured values.
- Parsing numbers out of the texts for TMB, MSI and HRD: guesses clinical values from free text.
- One Observation per part (first version, also with the profiles that allow a text): see above.
- Not claiming `mii-pr-mtb-ngs-bericht`: no slice errors, but the report would not be an MII NGS-Bericht.
- Linking the report to the episode's Proben: the form does not say which Probe was sequenced.

## Consequences

- When a part gets a structured form, its text column has to be migrated by hand, and its result becomes an
  Observation with its MII profile. The overlapping slice has to be fixed in the MII MTB module before that validates.
- Several variants are entered in one text and become one component.
