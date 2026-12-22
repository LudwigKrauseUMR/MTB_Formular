# MTB-137 — MTB-137 One kit and sequencer per NGS_Metadaten, sample data for all NGS-Bericht parts

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance 56902ea703cdce4a3911313284d220bf1b5063fdec262ca9ed0072181990067c -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-137` |
| Issue | #73 |
| Specification digest | `ffc5dda46a99813e07acf807621e47792295efc9f8ed96ef4e3f019d09169bde` (verified) |
| Base commit | `7fe5e2fd7ca7e55d906bd1b19dbc21d35dc9bfbb` |
| Candidate commit | `1176ba3e2c47d2346bdf8eeb927bf20cb4d37be6` |
| Candidate tree | `0105695f8ad8a585bd70bf874ad2d27de3f960f2` |
| Validation | PASS at 2026-12-22T09:53:31.127Z |
<!-- /comforge:observed provenance -->

## Changed behavior

Specification (issue #73): "only subdatatype each for NGS_Metadaten, also include example data for all fully created
datatypes that are available yet in NGSBericht", clarified by the owner: "only one subdatataype i emant".

**One Sequenzierkit, Library_Praeperationskit and Sequenziergeraet per NGS_Metadaten.** The three parts in
`src/main/java/de/example/notes/mtbdiagnosis/dto/episode/NgsPartType.java` are no longer multiple, matching the
logical model, which shows one of each. So the form shows exactly one entry each, with no "+ Add" or "Remove", like
NGS_QC. `NgsBerichtService.saveParts` already rejects a second entry of a single part with "An NGS-Bericht has at most
one …", so it now also rejects a second kit or sequencer. The FHIR export is unchanged (one Device per entry). Decision
0024 has an amendment, and decision 0026 records the change.

**Example data for every datatype of the NGS-Bericht.** Every sample NGS-Bericht (GBM, NSCLC report 1 and 2, CRC, BC)
now has one entry of every structured part with every field filled. Before this ticket, several entries held only
negative texts ("keine nachgewiesen", "nicht bestimmt (RNA-Panel)") or left fields empty. They now hold synthetic
findings that fit the patient:
- NSCLC: CD74::NRG1 as DNA and RNA fusion in both reports. Report 2 (RNA panel) also gets values for TMB, HRD score,
  BRCAness, MSI, Ploidie and an EGFR copy number variant. Report 1 gets an EGFR RNA-Seq entry.
- CRC: PTPRK::RSPO3 fusions; CNA/CNB for the 20q gain.
- BC: ESR1::CCDC170 fusions.
- GBM: a COSMIC fusion ID.
- All: the missing RNA-Seq transcript IDs and CNV remarks.

Coordinates, read counts and COSMIC IDs are illustrative, not real patient data.

**Tests.**
- `SampleDataTest.everySampleNgsBerichtHasExampleDataInEveryFieldOfEveryPart` checks every sample report, every part
  type and every field, and lists each gap. Before the sample change it reported 22 gaps; now it passes.
- `NgsBerichtServiceTest.ngsMetadatenAndEachComplexBiomarkerOccurOncePerBericht` now covers the kits and the
  sequencer. The kit test expects that a second kit is rejected.
- `EpisodeControllerTest.kitsAndSequencerAreOneEntryEach` checks the form: one input each, no "+ Add".
- `SearchServiceTest` expects 5 MSI hits instead of 4, because NSCLC report 2 now has an MSI value.

Rejected alternatives:
- Keeping several kits and limiting only the export to one: the owner wants one in the forms.
- Keeping the negative texts and filling only reports with findings: that would leave datatypes without example data.

FHIR export example: not requested (the issue has no "FHIR-Export: yes" line).

## Validation

<!-- comforge:observed gates 56902ea703cdce4a3911313284d220bf1b5063fdec262ca9ed0072181990067c -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed 56902ea703cdce4a3911313284d220bf1b5063fdec262ca9ed0072181990067c -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed 56902ea703cdce4a3911313284d220bf1b5063fdec262ca9ed0072181990067c -->
9 file(s) changed, +169 −34.

| Path | Change | + | − |
|---|---|---|---|
| `README.md` | modified | 1 | 1 |
| `docs/decisions/0024-structured-ngs-metadaten.md` | modified | 6 | 0 |
| `docs/decisions/0026-one-kit-and-sequencer-and-complete-ngs-samples.md` | added | 30 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/NgsPartType.java` | modified | 4 | 4 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/SampleEpisodes.java` | modified | 72 | 22 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/NgsBerichtServiceTest.java` | modified | 12 | 5 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/SampleDataTest.java` | modified | 28 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/SearchServiceTest.java` | modified | 2 | 2 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/EpisodeControllerTest.java` | modified | 14 | 0 |
<!-- /comforge:observed changed -->

## Limitations

- The owner's clarification "only one subdatataype i emant" was sent in the session and is included in issue #73.
- An NGS_Metadaten that a user saved with several kits or sequencers (possible since MTB-135) shows all of them, but
  saving that form fails until only one is left, and the single form has no "Remove". No such data exists in the
  samples. If any exists in `./data`, the extra rows have to be removed by hand.
- Sample NGS-Berichte stored by an earlier version with the negative texts are not updated: their values differ from
  the new examples, so `completeNgsBerichte` treats them as edited. To load the new examples, delete the sample patient,
  and it is created again at the next start.
- The example findings are synthetic and only plausible; COSMIC fusion IDs and positions were not checked against the
  databases.
- Einfache_Variante is still a single text field (unchanged).

Next steps:
- If old databases have several kits per NGS_Metadaten: a one-off migration that keeps the first one.
- Structure Einfache_Variante.
