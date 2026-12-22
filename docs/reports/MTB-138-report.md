# MTB-138 — MTB-138 Believable example data in every form of every sample

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance 4069c514ac025a1ec8493ae1bf1ca3656c3b03848d19320be9cf05d509e47dbe -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-138` |
| Issue | #75 |
| Specification digest | `9d1f2869d32f03395e7c40c739a6140b97d126b797ccc8b4c868ec79afcf51a7` (verified) |
| Base commit | `914ca4e84478b2b900a0344908c52877142d1f0a` |
| Candidate commit | `48553d53ce7139384cd069b37aba5584fb7d7b28` |
| Candidate tree | `fc6b41e47744b33c9be095eaa84a6a975ff00531` |
| Validation | PASS at 2026-12-22T10:44:14.442Z |
<!-- /comforge:observed provenance -->

## Changed behavior

Specification (issue #75): "for all example datasets provide believable example data and save them to the existing
examples, i want all forms filled with at least one entry".

**Every form of every sample is filled.** `src/main/java/de/example/notes/mtbdiagnosis/service/SampleData.java` and
`src/main/java/de/example/notes/mtbdiagnosis/service/SampleEpisodes.java` add the missing data:
- UICC stage as other classification of every staging entry: NSCLC IIIA and IVA, CRC IVA, BC IIB and IV.
- Family history codes: Z80.8 (GBM), Z80.1 (NSCLC).
- CRC: Tumorausbreitung "Metastasen" at the MTB (16.03.2026), private insurer with an illustrative IK number.
- BC: Paclitaxel ends on 16.02.2026 because of progression (the staging shows metastases from 02/2026).
- GBM follow-up: the placeholder therapy "none" next to the reason "no-indication" was removed.

The NGS-Berichte were already complete (MTB-137). Two forms follow the tumor type: TNM staging is not used for the
glioblastoma (there is no TNM for CNS tumors), and the WHO grade ZNS applies only to it. In the follow-up, either the
therapy carried out or the reason for not carrying it out is filled.

**Stored samples get the examples ("save them to the existing examples").** Startup now also runs:
- `completeSampleDiagnoses`: empty diagnosis sections get the example; sections with values stay.
- `completeEpisodeParts`: tumor-board entry lists that are empty, or only hold example values, get the example
  entries (keeping their keys).
- `completeNgsBerichte` decides part by part instead of per report. A part is replaced when it is empty, only holds a
  remark of an earlier example version (`SampleEpisodes.EARLIER_REMARKS`, collected from the git history of the sample
  file, including the texts moved into remarks by MTB-131/MTB-136), or only holds example values. Parts with other
  values stay. Replaced entries keep their keys.

**Checked on a copy of the owner's database.** I copied the owner's `./data` database into the scratchpad and started
this version against the copy on port 8091. The owner's database and app were not touched. Results:
- 4 diagnoses, 1 entry list and 5 NGS-Berichte got example values.
- The values the owner had typed into the CRC and BC reports stayed (DNA-Fusion "sadga", TMB 2.8223, kits).
- The old remarks and empty kits were replaced.

The first version of the part-by-part rule deleted the BC kits: replacing the NGS-Metadaten entry without its key
removed its kits. The fix keeps the keys, and a test covers it.

**Tests** (`src/test/java/de/example/notes/mtbdiagnosis/service/SampleDataTest.java`):
- `everySampleFillsEveryForm`: every section, part and field of every sample, with the exceptions above.
- `storedSamplesGetTheExamplesOfEmptySections`: empty sections and lists are filled; own values (note, follow-up
  status) stay; a second run changes nothing.
- `earlierExampleRemarksAreReplacedByTheCurrentExample`: an old CNV remark becomes the two example CNVs, an empty kit is
  filled, and an own sequencer stays while the NGS-Metadaten is completed.
- `storedSampleNgsBerichteAreCompletedUnlessEdited` (MTB-130): now expects the edited report to be completed part by
  part. Its own TMB stays; its empty MSI and its own fields get the example.

Decision 0027 records this, including the rejected alternatives: replacing whole samples (loses user values), keeping
the per-report rule (leaves old remarks), and TNM or WHO-ZNS values where they don't apply.

FHIR export example: not requested (the issue has no "FHIR-Export: yes" line).

## Validation

<!-- comforge:observed gates 4069c514ac025a1ec8493ae1bf1ca3656c3b03848d19320be9cf05d509e47dbe -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed 4069c514ac025a1ec8493ae1bf1ca3656c3b03848d19320be9cf05d509e47dbe -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed 4069c514ac025a1ec8493ae1bf1ca3656c3b03848d19320be9cf05d509e47dbe -->
4 file(s) changed, +398 −32.

| Path | Change | + | − |
|---|---|---|---|
| `docs/decisions/0027-every-sample-form-filled-and-stored-samples-completed.md` | added | 40 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/SampleData.java` | modified | 202 | 26 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/SampleEpisodes.java` | modified | 23 | 2 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/SampleDataTest.java` | modified | 133 | 4 |
<!-- /comforge:observed changed -->

## Limitations

- No TNM staging for the glioblastoma, and no WHO grade ZNS for the non-CNS tumors, because the data would not be
  believable and would be exported.
- On sample patients, a value that equals an earlier example remark (e.g. "keine nachgewiesen" as the only value) is
  replaced. Only SAMPLE- patients are touched.
- Stored entries with the owner's own values stay as they are, for example the test values in the CRC and BC reports
  of the owner's database. Those forms are filled, but not with believable data. Deleting the sample patient brings
  back the full example.
- The GBM follow-up stored before keeps its placeholder "none" (it holds a value that is not in the current example).
- The IK number and the coordinates are illustrative.

Next steps:
- If the owner wants their own test values in the samples replaced too: a "reset sample patient" action.
