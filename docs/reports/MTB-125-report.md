# MTB-125 — MTB-125 Patient dropdown; Einwilligung, ECOG and Probe pass MII FHIR validation

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance bc515a489d49e2b1fbb7b99f3be66e462d16c6838799e22077f93f8c71fde3ea -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-125` |
| Issue | #49 |
| Specification digest | `4991f8078d4c2587a97f3009f80277ae0846e129fa469bb45f64845f9d86a128` (verified) |
| Base commit | `d566e989d96c62ac4d27c7cfcee0138ab349ce88` |
| Candidate commit | `ae67af833cff18eeb59a0a74fd48cf4fb5f7c295` |
| Candidate tree | `0c06a6d26e6c77b678094f4371c83ef07ea9f104` |
| Validation | PASS at 2026-12-18T09:17:00.474Z |
<!-- /comforge:observed provenance -->

## Changed behavior

Specification (issue #49): "let patient ID only be picked from dropdown from existing patients, adjust
MTB_Einwilligung, ECOG and Probe so that it passes FHIR validation against local fhir-validator". Clarified by the
owner during the work: the dropdown is for the **diagnosis form**; the sample database is also to get Einwilligung,
ECOG and Probe examples; the FHIR exports are to be built from the MII packages in `data/mtb-packages`.

What a user can do now:

- **Diagnosis form:** the patient is a dropdown of the stored patients (preselected when coming from an episode or
  editing). An ID that is not stored is rejected with 400 ("Choose a stored patient"). Without stored patients the
  form links to `/patients/new`. A diagnosis no longer creates a patient (decision 0017 partly superseded by 0018).
- **Einwilligung:** "Einwilligung erteilt" is a required dropdown, SNOMED 373066001 Ja / 373067005 Nein, stored with
  system and display.
- **ECOG:** new required field "Allgemeiner Leistungszustand" (oBDS 0–4, U; new columns `leistungszustand_*` on
  `mtb_ecog`, added by `ddl-auto=update`) next to the date.
- **Probe:** Tumorzellgehalt method is a dropdown (histologisch, bioinformatisch), the value is in percent (0–100);
  each needs the other.
- **FHIR export:** the diagnosis Bundle (download and the "Validate FHIR (MII)" button) now contains the entries of the
  diagnosis' episode, built from the profiles in `data/mtb-packages` (MTB 2026.0.1, Onkologie 2026.0.3):
  Observation `mii-pr-mtb-consent-given` (LOINC 105511-0), Observation
  `mii-pr-onko-allgemeiner-leistungszustand-ecog` (SNOMED 423740007 + LOINC 89262-0, effective = Datum), Specimen
  `mii-pr-onko-specimen`, and Observation `mii-pr-mtb-tumorzellgehalt` (LOINC 93356-4, category laboratory,
  value in % UCUM, method, specimen reference). Resource ids are stable name-based UUIDs.
- **Sample data:** the four sample episodes have valid Einwilligung, ECOG (with scores, two where useful) and Probe
  entries (percent values, both methods). At start-up, sample patients' lists of these parts that contain an entry not
  passing the new checks (the MTB-122 examples: status "active", ECOG without score) are replaced; other patients'
  data is never touched.

Design (decision 0018):

- The generic part form stays generic: `PartField` gained options (`PartOption`, with code system), required,
  required-together and a number range; `PartValues.problem` checks one entry and is used both by the form
  (`EpisodeController`) and by the sample upgrade, so "valid" means the same everywhere.
- Rejected: `mii-pr-patho-specimen` for Probe (requires identifier and collection method the model does not have);
  a FHIR `Consent` resource (the MTB module models Einwilligung as the consent-given Observation); the
  `mii-pr-mtb-behandlungsepisode` ClinicalImpression (not asked for, needs an effective period).
- No new dependency.

Spec → code → tests:

| Part | Code | Tests |
|---|---|---|
| Patient dropdown | `MtbDiagnosisController`, `MtbDiagnosisService.patientIds`, `mtb-diagnoses/form.html` | `MtbDiagnosisControllerTest` (`unknownPatientIdIsRejected`, `patientIsPickedFromTheStoredPatients`, `withoutStoredPatientsTheFormLinksToThePatientForm`), `MtbDiagnosisWebFlowTest` |
| Part dropdowns and checks | `PartField`, `PartOption`, `EpisodePartType`, `PartValues`, `EpisodeController`, `episodes/parts.html`, `Ecog` | `EpisodeControllerTest` (`exportedPartsOfferDropdowns`, `exportedPartsRejectWhatTheirProfilesDoNotAllow`), `EpisodeServiceTest` (`codesFromAListAreStoredWithSystemAndDisplay`) |
| FHIR export | `EpisodePartsFhirMapper`, `MtbFhirExportService`, `MiiMtbRelease` | `MtbFhirExportServiceTest.exportsTheEpisodesConsentEcogAndProbe` |
| Sample data | `SampleEpisodes`, `SampleData.upgradeExportedExampleParts` | `SampleDataTest` (`sampleEpisodesHaveExportableConsentEcogAndProbe`, `outdatedSampleEntriesAreReplaced`) |

Full `./mvnw -B test`: 204 tests, 0 failures. `comforge verify`: PASS.

FHIR export example (`docs/fhir-examples/MTB-125-fhir-export.xml`, validated on localhost:8083,
`MTB-125-fhir-validation.xml`): one patient, one diagnosis with every field, plus two Einwilligungen (Nein, Ja),
two ECOGs (U, 0) and two Proben (bioinformatisch 70 %, histologisch 35.5 %), 13 resources. Result: **1 error, 35
warnings, 6 information**. The one error is the known one from before (NCIt code system URL on `Condition.stage[4]`,
not caused by this ticket). **The new resources have no errors.** Their warnings are best-practice only:
no narrative (dom-6), no performer, consent-given without effective[x]; plus "multiple matching profiles" for the
patient reference and "no valid display" information on the Tumorzellgehalt method code. The four sample exports
(started with sample data in an in-memory database) gave the same picture: only the known NCIt error.

## Validation

<!-- comforge:observed gates bc515a489d49e2b1fbb7b99f3be66e462d16c6838799e22077f93f8c71fde3ea -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed bc515a489d49e2b1fbb7b99f3be66e462d16c6838799e22077f93f8c71fde3ea -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed bc515a489d49e2b1fbb7b99f3be66e462d16c6838799e22077f93f8c71fde3ea -->
27 file(s) changed, +1342 −66.

| Path | Change | + | − |
|---|---|---|---|
| `README.md` | modified | 7 | 0 |
| `docs/decisions/0017-patient-form-at-patient-level.md` | modified | 2 | 1 |
| `docs/decisions/0018-patient-dropdown-and-exported-episode-parts.md` | added | 50 | 0 |
| `docs/fhir-examples/MTB-125-fhir-export.xml` | added | 551 | 0 |
| `docs/fhir-examples/MTB-125-fhir-validation.xml` | added | 1 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/Ecog.java` | modified | 24 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/EpisodePartType.java` | modified | 47 | 4 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/PartField.java` | modified | 56 | 13 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/PartOption.java` | added | 8 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/mii/MiiMtbRelease.java` | modified | 19 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/EpisodePartsFhirMapper.java` | added | 161 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/EpisodeService.java` | modified | 1 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MtbDiagnosisService.java` | modified | 8 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MtbFhirExportService.java` | modified | 18 | 2 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/PartValues.java` | modified | 68 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/SampleData.java` | modified | 34 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/SampleEpisodes.java` | modified | 18 | 14 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/EpisodeController.java` | modified | 7 | 10 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisController.java` | modified | 7 | 0 |
| `src/main/resources/templates/episodes/parts.html` | modified | 13 | 4 |
| `src/main/resources/templates/mtb-diagnoses/form.html` | modified | 7 | 2 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/EpisodeServiceTest.java` | modified | 27 | 3 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MtbFhirExportServiceTest.java` | modified | 65 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/SampleDataTest.java` | modified | 46 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/EpisodeControllerTest.java` | modified | 49 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisControllerTest.java` | modified | 38 | 9 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisWebFlowTest.java` | modified | 10 | 3 |
<!-- /comforge:observed changed -->

## Limitations

- **Existing data in the owner's database** that does not fit the new rules is not changed (only sample patients'
  lists are upgraded): Einwilligung codes outside the list and ECOG entries without a score are left out of the
  export; Tumorzellgehalt values stored as fractions (e.g. 0.7) are exported as 0.7 %. Saving such a part form shows
  the errors so they can be corrected.
- The diagnosis form no longer creates patients; tests and scripts that posted unknown IDs now create the patient
  first.
- Remaining warnings on the new resources (no narrative, no performer, no effective date for consent) are not
  required by the profiles and are left for a later ticket; the consent date could come from a new Einwilligung field.
- The known NCIt error on `Condition.stage` (MTB-118 onwards) is still open.
- The episode itself (`mii-pr-mtb-behandlungsepisode`, which references ECOG and Einwilligung) is not exported.

Suggested next steps: a Datum field for Einwilligung (effective[x]); a performer (Organization) for the Observations;
a one-off correction view for stored fractions; fix the NCIt code system URL.
