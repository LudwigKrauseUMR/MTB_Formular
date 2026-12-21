# MTB-130 — MTB-130 NGS-Bericht example entries, FHIR export and validation buttons

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance 953f762236d7660423792a991b00f874bafd1084dbef208fe6a3a8e6f4791db2 -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-130` |
| Issue | #59 |
| Specification digest | `ff50f60b11c46ab1ed27c649d011eb1a150608f2f8625d29cc0b8425862c102e` (verified) |
| Base commit | `3e5d6b725f3d2ab98b27eb47474090d4a598d9e3` |
| Candidate commit | `10da4e0595b68c4cf35c292d039746a685890df0` |
| Candidate tree | `469dca334725a5df1054862e297a87390d7a5422` |
| Validation | PASS at 2026-12-21T13:04:09.931Z |
<!-- /comforge:observed provenance -->

## Changed behavior

Specification (issue #59): simple string example entries for all examples of NGS-Bericht and its direct dependencies;
FHIR export and FHIR validation buttons on top of the NGS-Bericht page, like on the Allgemein page.

What a user can do now:

- **See complete examples.** All five NGS-Berichte of the four sample patients have a text in each of the twelve fields
  (before, only the glioblastoma sample did). The values are fictitious; where a panel cannot give a result, the text
  says so, for example "nicht bestimmt (RNA-Panel)". Code: `SampleEpisodes`. Test:
  `SampleDataTest.everySampleNgsBerichtHasAllTexts`.
- **Get them in an existing database too.** At start-up, sample NGS-Berichte stored by an earlier version get the missing
  texts. Only an NGS-Bericht that still is the example is filled: same Erstellungsdatum and no differing text. Edited
  ones and other patients are not touched. Code: `SampleData.completeNgsBerichte`. Test:
  `SampleDataTest.storedSampleNgsBerichteAreCompletedUnlessEdited`.
- **Export and validate from the NGS-Bericht page.** "Export FHIR XML" and "Validate FHIR (MII)" are at the top right, as
  on the Allgemein page. The validation result leads back to the NGS-Bericht. Code: `src/main/resources/templates/episodes/parts.html`,
  `EpisodeController.validateFhir` (parameter `back=ngs-bericht`; other unknown values answer 400). Test:
  `EpisodeControllerTest.ngsBerichtPageExportsAndValidatesFhir`.

Design choice: the buttons use the existing export of the whole Molekulares Tumorboard, which contains the NGS-Berichte
with the patient and diagnoses they belong to. Rejected: a second export with only the NGS-Bericht, because the
specification asks for the same as on Allgemein. The FHIR mapping (decision 0022) is unchanged. No new dependencies.

FHIR examples (`docs/fhir-examples/`), entered through the forms or from the sample data, validated on localhost:8083:

| Example | Resources | Errors | Warnings | Information |
|---|---|---|---|---|
| Full example, diagnosis export (`MTB-130-fhir-export.xml`) | 19 | 1 | 45 | 8 |
| Sample SAMPLE-GBM-01 Tumorboard (`MTB-130-samples/`) | 15 | 1 | 36 | 4 |
| Sample SAMPLE-NSCLC-01 Tumorboard | 16 | 1 | 35 | 7 |
| Sample SAMPLE-CRC-01 Tumorboard | 10 | 1 | 22 | 5 |
| Sample SAMPLE-BC-01 Tumorboard | 12 | 1 | 28 | 6 |

- Error in every run: the known NCIt code system URL on the Tumorausbreitung stage type is not on the terminology server.
- Warnings: the kinds known from MTB-129 (no narrative, Observations without performer or effective, SNOMED version not
  loaded, condition category value set, ambiguous Patient profile). SAMPLE-CRC-01 and SAMPLE-BC-01 have one more each than in
  MTB-129, with one more resource: the genomic-study Procedure for their new NGS-QC and NGS-Metadaten texts.

Browser check: no NGS field of the four samples is empty; download, validation and the link back work.

Checks: 231 tests pass (`./mvnw -B test`), `comforge verify` PASS.

## Validation

<!-- comforge:observed gates 953f762236d7660423792a991b00f874bafd1084dbef208fe6a3a8e6f4791db2 -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed 953f762236d7660423792a991b00f874bafd1084dbef208fe6a3a8e6f4791db2 -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed 953f762236d7660423792a991b00f874bafd1084dbef208fe6a3a8e6f4791db2 -->
17 file(s) changed, +3770 −11.

| Path | Change | + | − |
|---|---|---|---|
| `README.md` | modified | 3 | 0 |
| `docs/fhir-examples/MTB-130-fhir-export.xml` | added | 969 | 0 |
| `docs/fhir-examples/MTB-130-fhir-validation.xml` | added | 1 | 0 |
| `docs/fhir-examples/MTB-130-samples/SAMPLE-BC-01-tumorboard-fhir-export.xml` | added | 605 | 0 |
| `docs/fhir-examples/MTB-130-samples/SAMPLE-BC-01-tumorboard-fhir-validation.xml` | added | 1 | 0 |
| `docs/fhir-examples/MTB-130-samples/SAMPLE-CRC-01-tumorboard-fhir-export.xml` | added | 500 | 0 |
| `docs/fhir-examples/MTB-130-samples/SAMPLE-CRC-01-tumorboard-fhir-validation.xml` | added | 1 | 0 |
| `docs/fhir-examples/MTB-130-samples/SAMPLE-GBM-01-tumorboard-fhir-export.xml` | added | 665 | 0 |
| `docs/fhir-examples/MTB-130-samples/SAMPLE-GBM-01-tumorboard-fhir-validation.xml` | added | 1 | 0 |
| `docs/fhir-examples/MTB-130-samples/SAMPLE-NSCLC-01-tumorboard-fhir-export.xml` | added | 835 | 0 |
| `docs/fhir-examples/MTB-130-samples/SAMPLE-NSCLC-01-tumorboard-fhir-validation.xml` | added | 1 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/SampleData.java` | modified | 55 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/SampleEpisodes.java` | modified | 42 | 5 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/EpisodeController.java` | modified | 16 | 5 |
| `src/main/resources/templates/episodes/parts.html` | modified | 10 | 1 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/SampleDataTest.java` | modified | 45 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/EpisodeControllerTest.java` | modified | 20 | 0 |
<!-- /comforge:observed changed -->

## Limitations

- The buttons export what is saved; unsaved changes in the form are not included.
- The export covers the whole Molekulares Tumorboard, not a single NGS-Bericht.
- If someone only clears fields of a sample NGS-Bericht, the example texts come back at the next start, because it cannot be
  told apart from an older example. Changing any text prevents this.
- The known NCIt code-system error remains in every export; it comes from the MII profile.
- The results are still components of one Observation without an MII profile (decision 0022).

Next steps: one FHIR resource per direct part with its own MII profile, once the overlapping slices of
`mii-pr-mtb-ngs-bericht` are fixed or accepted as known errors.
