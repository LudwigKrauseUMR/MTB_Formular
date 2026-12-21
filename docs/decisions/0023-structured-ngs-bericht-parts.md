# 0023 NGS-Bericht: structured NGS_QC, TMB, HRD_Score, BRCAness, MSI, RNA_Seq and Ploidie

Status: accepted (2026-12-21, MTB-131). Replaces decision 0022 for these seven parts; 0022 stays valid for
NGS_Metadaten, Einfache_Variante, RNA_Fusion, DNA_Fusion and CNV, which are still simple texts.

## Context

MTB-131 asks for data types, forms, FHIR export and validation of these parts "according to the mtb-package
definitions", with value sets as dropdowns, "like in Allgemein". Definitions: MII MTB 2026.0.1 and HL7 Genomics Reporting
3.0.0. Prototypes of every resource were checked with the MII validator (localhost:8083) before the implementation.

## Decision

- **Tables:** the existing tables `mtb_ngs_qc`, `mtb_tmb`, `mtb_hrd_score`, `mtb_brcaness`, `mtb_msi`, `mtb_rna_seq` and
  `mtb_ploidie` (decision 0014) are used, with extra columns for what the FHIR profiles have beyond the logical model:
  read depth, coverage and description (QC), LOH/TAI/LST (HRD), method (MSI), interpretation (Ploidie), and a Bemerkung.
  Ploidie is a decimal number, as in the profile's Quantity (MII example: 2.4).
- **Forms:** `NgsPartType` describes the fields, with the same `PartField` rules as the other parts. Each stored
  NGS-Bericht shows all its parts on the NGS-Bericht page, each with its own Save. RNA_Seq can have several entries; the
  others one, as `mii-pr-mtb-ngs-bericht` allows.
- **Dropdowns:** interpretation H/I/L (`high-low-codes-vs`), MSI interpretation (`mii-vs-mtb-msi`), MSI method
  (`mii-vs-mtb-msi-method-type`). `high-low-codes-vs` is required by the MII profiles but missing from Genomics Reporting
  3.0.0; the codes are from its STU2 release on hl7.org. The Sequencing Read Type has no value set, so it only
  offers suggestions.
- **Export:** one Observation per part with its MII profile. The report's single `result` is the Observation
  "NGS-Ergebnisse", which lists them in `hasMember`.
- **Old texts:** at start-up, texts entered since MTB-129 move to the Bemerkung of the new entry (NGS-QC: Beschreibung).
  No number is read out of a text.

## Where the export differs from the MII package, and why

| Definition | Problem in MTB 2026.0.1 | What is exported |
|---|---|---|
| `mii-pr-mtb-ngs-bericht`, `result` slices | Every biomarker also matches `MolekularerBiomarker` and `Tumorzellgehalt`: "matches more than one slice" | `result` → "NGS-Ergebnisse" → `hasMember` |
| `mii-pr-mtb-rna-seq` | Its component slices are told apart by `code`, but no code is defined: every component is an error, even the gene alone | Its base profile, HL7 `variant`; the expression components are named by text |
| `mii-ex-mtb-genomic-study-analysis-qc` | Its context only allows it inside an extension, but `mii-pr-mtb-genomic-study-analysis` puts it on the Procedure | HL7 `genomic-study-analysis-metrics`; read type, read length and gap statistics are in its description text |

The NCIt codes that the package fixes for Ploidie, LOH, TAI and LST are exported as defined. Their code system is not on the
terminology server, so each gives the NCIt error already known from the Tumorausbreitung.

## Rejected alternatives

- Following the three definitions literally: about 50 validator errors per NGS-Bericht that hide real ones.
- Leaving out the NCIt codes: Ploidie would lose its profile, and HRD components need them (closed slicing).
- One form for the whole NGS-Bericht: not like Allgemein, and one wrong value would block saving everything.
- Own codes for the RNA-Seq components: nobody else would know them.

## Consequences

- When the MII module fixes a definition, only `NgsBerichtFhirMapper` changes; forms and tables already have the values.
- The columns `ngs_qc`, `tmb`, `hrd_score`, `brcaness`, `msi`, `rna_seq`, `ploidie` of `mtb_ngs_bericht` and
  `mtb_ploidie.kopienanzahl` are no longer used, but stay in existing databases.
