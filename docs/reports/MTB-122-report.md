# MTB-122 — MTB-122 Episode of care as main input with navigation tree

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance a79f367c731356cda1744f63a1b7b0ca73b2e3ebfc7dd32f4a8bc9e2ffd62f6d -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-122` |
| Issue | #43 |
| Specification digest | `87731273a7dd0b20bccdafdfb859e7d48b7f5cadcffdd7e119decb1ef7e679ba` (verified) |
| Base commit | `1b152b010646d38335fface95fa0323e0ec55720` |
| Candidate commit | `a615b540a8459f396b9599e4fd982c6f214f6d1e` |
| Candidate tree | `09a3a762e2a34209d926633a5407583996691fa5` |
| Validation | PASS at 2026-12-17T16:04:36.456Z |
<!-- /comforge:observed provenance -->

## Changed behavior

The MII `MTB_EpisodeOfCare` is now the main input (issue #43). The start page `/` leads to `/episodes`, the list
of episodes of care. An episode has a patient (fixed once created) and an Anmeldedatum; `/episodes/{pk}` gives an
overview with the number of entries per part.

**Navigation tree.** On every episode, part and diagnosis page the left navigation is a collapsible tree
(`templates/navigation.html`, plain `<details>`, no JavaScript): episode → General, Einwilligung, Diagnose (each
diagnosis → the sections of its form: Patient data … Grading … Notes, plus "+ New diagnosis"), Vortherapie, ECOG,
Probe, Molekular-Pathologie-Befund, NGS-Bericht, MTB-Beschluss / Therapieplan, Follow-up. Nodes with a form are links
with their entry count; the deeper model classes (IHC_Befund → Protein_Befunde → IHC_Ergebnis → MSI_MMR_Ergebnis,
NGS_QC, Varianten, Therapieempfehlung, Response_Befund, …) are listed greyed out without a link: "down to the level
where the sub data type has a form". On the diagnosis form the section links stay on the page and "Save ↓" stays;
on the diagnosis detail page they lead to the sections of the edit form.

**Simple part forms.** Each first-degree part (Einwilligung, Vortherapie, ECOG, Probe, Molekular-Pathologie-Befund,
NGS-Bericht, MTB-Beschluss / Therapieplan, Follow-up) has a form at `/episodes/{pk}/parts/{part}` with one string
input per attribute of its MTB-121 table, several entries per part (add/remove, owner's choice), and Save. Values
are checked only so they can be stored: dates (ISO), decimals, whole numbers, length ≤ 255 (long texts 4000); errors
answer 400 with the message at the field. Codes are stored as the code only. No FHIR export or validation of these
parts (as specified).

**Diagnoses in episodes.** Every diagnosis belongs to an episode of its patient. "New diagnosis" from an episode
(`/mtb-diagnoses/new?episode={pk}`) prefills the patient and stores the diagnosis there. At start-up
`EpisodeLinking` links every diagnosis stored before to an episode of its patient (one per patient, owner's choice);
on a copy of the real database all 5 diagnoses were linked to 5 episodes (patient "44" and the four samples), with
no diagnosis or patient row lost. Changing a diagnosis' patient moves it to that patient's episode; when a patient's
last diagnosis is deleted, its empty episodes go too, while an episode with data keeps the patient.

**Example data.** The four sample cases (MTB-119) get an Anmeldedatum and realistic, fictitious entries for all
eight parts (`SampleEpisodes`), filled only into an empty episode, so edits are kept.

### Design decisions

Recorded in `docs/decisions/0015-episode-of-care-main-input.md`:

- One generic part form driven by metadata (`dto/episode/EpisodePartType`: slug, label, model class, fields, deeper
  classes) instead of eight form classes and templates; values mapped to the MTB-121 entities by property name
  (`EpisodeService`, `PartValues`). Rejected: per-part templates (eight copies without extra behaviour yet), typed
  inputs and code pickers (spec asks for simple string forms), a JavaScript tree component.
- Everything stays in the `mtbdiagnosis` feature: diagnoses link to episodes, so a separate `episode` feature would
  form a cycle (ArchitectureTest). Entities stay in `domain`; web sees only `dto/episode`.
- Follows decision 0014 (MII model tables; Follow-up belongs to the episode).

### Specification → code → tests

| Specification | Code | Tests |
|---|---|---|
| MTB_EpisodeOfCare as main input | `EpisodeController`, `EpisodeService`, `episodes/*.html`, `HomeController` | `EpisodeControllerTest` (list, new, create/400, detail, edit/400, 404), `EpisodeServiceTest.createsAnEpisodeAndItsPatient` |
| All other data is sub data of the episode | `EpisodeOfCare` part lists, `MtbDiagnosisService.create(..., episodePk)`, `EpisodeService.episodeFor`, `EpisodeLinking` | `EpisodeServiceTest` (requested episode, moving, deleting, linking), `MtbDiagnosisControllerTest.createPassesTheEpisodeToTheService` |
| Collapsible tree on the left down to the level with a form | `navigation.html`, `EpisodeNavigation`, `ModelNode`, `app.css` | `EpisodeControllerTest.detailShowsTheTreeWithEveryFirstDegreePart`, `MtbDiagnosisControllerTest.navigationLinksPointToSectionsOfTheSamePage`, `editFormTreeOpensTheCurrentDiagnosisWithSameAnchors` |
| First-degree sub data types: simple string forms, no FHIR validation | `EpisodePartType`, `PartField(Kind)`, `PartValues`, `episodes/parts.html` | `EpisodeControllerTest` (show, add/remove, save, 400 for bad values, unknown part/action), `EpisodeServiceTest.everyPartFieldIsAPropertyOfItsEntityAndSurvivesARoundTrip` |
| With example data | `SampleEpisodes`, `SampleData.loadMissingEpisodeData` | `SampleDataTest.sampleEpisodesGetExampleDataForEveryPartOnce`, `editedSampleEpisodeIsLeftAlone` |

Full suite: 173 tests, 0 failures (`./mvnw -B test`); `comforge verify` PASS.

### Checks in the running app

- App on port 8091 with a copy of the real database: start-up linked 5 diagnoses and filled 4 sample episodes; every
  link of the tree (26) answers 200 (Playwright); screenshots of the episode page with the opened tree, the
  Vortherapie form with two example entries, and the diagnosis edit form inside the tree looked as intended.

### FHIR export example

`docs/fhir-examples/MTB-122-fhir-export.xml` (one patient, one diagnosis, every field of the forms, repeatable
sections twice) validated against the local MII validator (localhost:8083):
`docs/fhir-examples/MTB-122-fhir-validation.xml`: 1 error, 15 warnings, 6 information, the same as MTB-121. The
export itself is unchanged by this ticket (episode and parts are not exported yet).

- Error: `Condition.stage[4].type` uses the NCIt URL `https://nih-ncpi.github.io/ncpi-fhir-ig/CodeSystem-ncit.html`,
  which the terminology server does not know (known since MTB-118, not caused by this ticket).
- Warnings: 4× dom-6 (no narrative), 3× SNOMED CT edition 20260301 unknown to the validator, 3× several matching
  MII profiles for one Observation, 3× observation without performer, 1× without effective[x], 1× Condition category
  not in the FHIR value set.

## Validation

<!-- comforge:observed gates a79f367c731356cda1744f63a1b7b0ca73b2e3ebfc7dd32f4a8bc9e2ffd62f6d -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed a79f367c731356cda1744f63a1b7b0ca73b2e3ebfc7dd32f4a8bc9e2ffd62f6d -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed a79f367c731356cda1744f63a1b7b0ca73b2e3ebfc7dd32f4a8bc9e2ffd62f6d -->
43 file(s) changed, +2510 −97.

| Path | Change | + | − |
|---|---|---|---|
| `README.md` | modified | 12 | 0 |
| `docs/decisions/0015-episode-of-care-main-input.md` | added | 49 | 0 |
| `docs/fhir-examples/MTB-122-fhir-export.xml` | added | 313 | 0 |
| `docs/fhir-examples/MTB-122-fhir-validation.xml` | added | 1 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/EpisodeOfCare.java` | modified | 78 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/EpisodeForm.java` | added | 46 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/EpisodeNavigation.java` | added | 27 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/EpisodePartRow.java` | added | 39 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/EpisodePartType.java` | added | 110 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/EpisodePartsForm.java` | added | 25 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/EpisodeSummary.java` | added | 7 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/ModelNode.java` | added | 14 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/PartField.java` | added | 40 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/PartFieldKind.java` | added | 30 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/episode/package-info.java` | added | 5 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/repository/EpisodeOfCareRepository.java` | added | 24 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/repository/MtbDiagnosisRepository.java` | modified | 8 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/EpisodeLinking.java` | added | 33 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/EpisodeNotFoundException.java` | added | 12 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/EpisodeService.java` | added | 278 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MtbDiagnosisService.java` | modified | 31 | 6 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/PartValues.java` | added | 55 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/SampleData.java` | modified | 42 | 6 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/SampleEpisodes.java` | added | 124 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/EpisodeController.java` | added | 204 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/HomeController.java` | modified | 2 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisController.java` | modified | 36 | 7 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/PatientDiagnosisForm.java` | modified | 11 | 0 |
| `src/main/resources/static/css/app.css` | modified | 17 | 0 |
| `src/main/resources/templates/episodes/detail.html` | added | 51 | 0 |
| `src/main/resources/templates/episodes/form.html` | added | 40 | 0 |
| `src/main/resources/templates/episodes/list.html` | added | 39 | 0 |
| `src/main/resources/templates/episodes/parts.html` | added | 49 | 0 |
| `src/main/resources/templates/fragments.html` | modified | 3 | 2 |
| `src/main/resources/templates/mtb-diagnoses/detail.html` | modified | 1 | 18 |
| `src/main/resources/templates/mtb-diagnoses/form.html` | modified | 3 | 23 |
| `src/main/resources/templates/navigation.html` | added | 102 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/EpisodeServiceTest.java` | added | 194 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MtbDiagnosisServiceTest.java` | modified | 5 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MtbFhirExportServiceTest.java` | modified | 5 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/SampleDataTest.java` | modified | 37 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/EpisodeControllerTest.java` | added | 228 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisControllerTest.java` | modified | 80 | 33 |
<!-- /comforge:observed changed -->

## Limitations

- The part forms accept any text for codes; no value sets, no code system/display, no FHIR export or validation of
  episodes and parts (as specified).
- Second-degree and deeper classes (IHC_Befund, NGS_QC, Varianten, Therapieempfehlung, Response_Befund, …) have no
  forms; they appear in the tree without a link.
- Episodes cannot be deleted, and the patient of an episode cannot be changed after creation.
- Diagnoses keep their own patient fields; the patient is not edited on the episode page.
- The FHIR validation error on the NCIt URL (Condition.stage) and the warnings listed above remain from earlier tickets.

## Suggested next steps

- Forms for the second-degree classes, one ticket per part, starting with Vortherapie (typed inputs, MII value sets,
  FHIR mapping and validation).
- Export the episode (EpisodeOfCare, Consent, Observations) in the FHIR bundle.
- Deleting an episode, with a confirmation of what goes with it.
- Fix the NCIt system URL in the staging export (MTB-118 follow-up).
