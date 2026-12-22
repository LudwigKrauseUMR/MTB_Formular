# 0027 Every form of every sample has an entry; stored samples are completed part by part

Status: accepted (2026-12-22, MTB-138). Amends decisions 0026 and the MTB-130/MTB-131 completion of sample NGS-Berichte.

## Context

Issue #75: "for all example datasets provide believable example data and save them to the existing examples, i want all
forms filled with at least one entry". The sample diagnoses had empty sections (germline codes for GBM and NSCLC, other
classifications of the staging, the CRC Tumorausbreitung at the MTB, the CRC health insurance). Sample patients stored by
earlier versions still had old example remarks ("keine nachgewiesen", "nicht bestimmt (RNA-Panel)") and empty parts,
and some of their NGS-Berichte held values the user had typed in.

## Decision

- Every sample fills every form: patient, every diagnosis section and every tumor-board and NGS-Bericht part, with
  every field (enforced by `SampleDataTest.everySampleFillsEveryForm`). Two exceptions follow the tumor type: TNM
  staging is not used for the glioblastoma (no TNM for CNS tumors), and the WHO grade ZNS only applies to it. In the
  follow-up, either the systemic therapy or the reason for not carrying it out is filled, never both.
- New data: UICC stage as other classification of every staging entry (NSCLC IIIA/IVA, CRC IVA, BC IIB/IV), family
  history codes Z80.8 (GBM) and Z80.1 (NSCLC), CRC Tumorausbreitung "Metastasen" at the MTB on 16.03.2026, a private
  insurer for CRC (illustrative IK number), end and reason (progression) of the BC Paclitaxel therapy.
- Stored samples are completed at start-up, without losing values the user entered:
  - `completeSampleDiagnoses`: empty diagnosis sections get the example; sections with values stay.
  - `completeEpisodeParts`: an entry list that is empty or only holds example values gets the example entries.
  - `completeNgsBerichte`: decided part by part. A part without entries, with only a remark of an earlier example
    version (`SampleEpisodes.EARLIER_REMARKS`, taken from the git history) or only with example values gets the example;
    a part with other values stays. The stored entries keep their keys, so an NGS_Metadaten keeps its kits.

## Rejected alternatives

- Replacing whole stored samples with the current examples: would delete values the user typed in.
- Keeping the MTB-130 rule (an NGS-Bericht with one edited value is not completed at all): leaves old remarks and empty
  forms in the stored samples, which the issue asks to fill.
- TNM for the glioblastoma and a WHO grade ZNS for the other tumors: not believable, and they would be exported to FHIR.

## Consequences

- In an NGS-Bericht with an edited part, the other parts are completed now; the MTB-130 test was adjusted to that.
- A user value that happens to equal an earlier example remark (e.g. "keine nachgewiesen" as the only value) is
  replaced on sample patients. Only patients with the SAMPLE- prefix are touched.
