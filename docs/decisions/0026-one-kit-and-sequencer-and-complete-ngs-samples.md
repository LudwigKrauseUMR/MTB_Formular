# 0026 One kit and sequencer per NGS_Metadaten; complete example data in every sample NGS-Bericht

Status: accepted (2026-12-22, MTB-137). Amends decision 0024.

## Context

Issue #73: "only subdatatype each for NGS_Metadaten" (clarified by the owner: "only one subdatataype i emant"), and
example data for all fully created datatypes of the NGS-Bericht.

## Decision

- Sequenzierkit, Library_Praeperationskit and Sequenziergeraet are single parts of NGS_Metadaten, like NGS_QC: one form
  each, no "+ Add"/"Remove"; the service rejects a second entry (as for TMB). The FHIR export is unchanged (one Device
  per entry).
- Every sample NGS-Bericht has one entry of every structured part with every field filled, enforced by
  `SampleDataTest.everySampleNgsBerichtHasExampleDataInEveryFieldOfEveryPart`. Text-only entries ("keine nachgewiesen",
  "nicht bestimmt") became synthetic findings that fit the patient (NSCLC CD74::NRG1, CRC PTPRK::RSPO3, BC
  ESR1::CCDC170; values for the RNA-panel report). Coordinates and COSMIC IDs are illustrative.

## Rejected alternatives

- Keeping several kits with a limit of one only in the export: the owner wants one in the forms.
- Keeping negative statements and filling only reports with findings: would leave datatypes without example data.

## Consequences

- An NGS_Metadaten stored with several kits or sequencers (possible since MTB-135) is shown with all of them but cannot
  be saved until only one is left (the single form has no Remove; clearing the extra rows in the database is needed).
- Sample NGS-Berichte stored earlier with the negative texts are not completed (their values differ from the new
  examples); deleting a sample patient lets it be loaded again with the new data.
