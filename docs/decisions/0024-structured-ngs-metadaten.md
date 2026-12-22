# 0024 NGS-Bericht: structured NGS_Metadaten with kits and sequencer, grouped parts

Status: accepted (2026-12-22, MTB-135). Extends decision 0023; replaces decision 0022 for NGS_Metadaten.

## Context

MTB-135 asks to fully create NGS_Metadaten, Sequenzierkit, Library_Praeperationskit and Sequenziergeraet with FHIR export,
to put NGS_QC under NGS_Metadaten in the navigation, and to show the NGS-Metadaten and Komplexe Biomarker groups in the
forms. The tables existed since decision 0014; NGS_Metadaten was one simple text (MTB-129).

## Decision

- **Model:** NGS_Metadaten has Art_Sequenzierung, Erstellungsdatum, Referenzgenom, Fragmentierung, Pipeline and a
  Bemerkung, as in the logical model (`MII_MTB_LM_wo_cardinalities.svg`). One NGS_Metadaten per NGS-Bericht; any number of
  kits and sequencers below it. They are created with the first kit when the NGS_Metadaten form is still empty; emptying
  that form keeps its kits.
- **Forms:** Art_Sequenzierung is a dropdown of `mii-vs-mtb-genomic-analysis-method-type`: the six MII codes and the HL7
  code `ngs-mps`, the only other one for NGS. Referenzgenom stays text (Zeichenkette in the model) with GRCh38/GRCh37 as
  suggestions.
- **Groups:** on the NGS-Bericht page, NGS-Metadaten (with Sequenzierkit, Library-Präparationskit, Sequenziergerät and
  NGS-QC, which refers to NGS_Metadaten in the model) and Komplexe Biomarker (TMB, HRD-Score, BRCAness, MSI, the cluster of
  the model) are boxes with their name; the navigation has the same groups.
- **FHIR:** one `mii-pr-mtb-genomic-study-analysis` per NGS-Bericht with method-type, genome-build (LOINC LA26806-2 GRCh38 /
  LA14029-5 GRCh37, other builds as text), performed date, the QC metrics, and one `genomic-study-analysis-device`
  extension per kit or sequencer, which is a `Device` with profile `genomic-study-device` (manufacturer, name, type from
  `mii-cs-mtb-genomicanalysis-devicefunction`). Fragmentierung, Pipeline and Bemerkung have no element and are notes.
- **Old text:** at start-up, the simple text NGS-Metadaten moves to the Bemerkung of the new form, as in decision 0023.

## Rejected alternatives

- One kit and one sequencer per report as fields of the NGS_Metadaten form: the profile allows any number of devices,
  and the model has them as classes.
- Referenzgenom as dropdown: the model says Zeichenkette, and the LOINC list LL1040-6 is only extensible.
- Probe of NGS_Metadaten: not part of this ticket (no link from NGS-Bericht to Probe yet).

## Consequences

- The column `mtb_ngs_bericht.ngs_metadaten` is no longer used; `mtb_ngs_metadaten` has the new column `bemerkung`.
- Resource IDs of the analysis change from `ngs-qc:<pk>` to `ngs-analysis:<report pk>`.

## Amendment (MTB-137)

The owner decided: only one Sequenzierkit, one Library_Praeperationskit and one Sequenziergeraet per NGS_Metadaten
(as the logical model shows them). The forms show one entry each, without "+ Add"; a second entry is rejected. See
decision 0026.
