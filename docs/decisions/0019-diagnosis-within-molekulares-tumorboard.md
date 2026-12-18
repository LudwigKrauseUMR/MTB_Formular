# 0019 Diagnoses only within a Molekulares Tumorboard; "Molekulares Tumorboard" in the GUI

Status: accepted (2026-12-18, MTB-126). Supersedes the patient dropdown of decision 0018 (MTB-125) and the
"diagnosis form keeps the patient ID" part of decision 0017.

## Context

MTB-126 asks to: explain the unit of the Tumorzellgehalt next to its field with an example; take the patient out of
the diagnosis form; take "Diagnoses" out of the top banner; create diagnoses only from within the patient's
MTB_EpisodeOfCare; call the episode "Molekulares Tumorboard" in the GUI; keep the dates in the left navigation.

## Decision

- **Diagnosis creation:** `/mtb-diagnoses/new` and `POST /mtb-diagnoses` need the episode (`episode`,
  `episodePk`); without it 400, unknown episode 404. The patient of the new diagnosis is the episode's patient. An
  update keeps the diagnosis' stored patient. Nothing of `patient.*` is bound from the diagnosis form any more.
- **Diagnosis form:** no patient section and no "Patient" entry in the section navigation; a line names the patient
  (link to the patient page). The detail page still shows the patient.
- **Banner:** Patients, New patient, Molekulare Tumorboards, Search. The diagnosis list `/mtb-diagnoses` stays
  reachable by URL; deleting a diagnosis returns to its Molekulares Tumorboard.
- **Naming:** visible texts, titles, flash messages and search labels say "Molekulares Tumorboard" (plural
  "Molekulare Tumorboards"). URLs, classes and tables keep "episode" (`/episodes`, `EpisodeOfCare`,
  `mtb_episode_of_care`), so links and data stay valid. Tree and tables label each by its Anmeldedatum
  ("Molekulares Tumorboard 22.09.2026"; without date "(ohne Datum) #pk").
- **Tumorzellgehalt hint:** part fields can carry a hint (`PartField.help`), shown right after the field and linked
  by `aria-describedby`. Text: unit percent (UCUM "%" as fixed by `mii-pr-mtb-tumorzellgehalt`), 0–100, example
  "70 % → 70 (nicht 0.7)", decimal point "35.5".

## Rejected alternatives

- Renaming URLs and classes to "tumorboard": breaks bookmarks and stored links for no user-visible gain.
- Removing the `/mtb-diagnoses` list page: not asked for (only the banner link).
- Redirecting `/mtb-diagnoses/new` without episode to the patient list: a silent redirect hides the rule; 400 states it.

## Consequences

- Diagnoses cannot be created without a Molekulares Tumorboard; tests and scripts create an episode first.
- A diagnosis cannot be moved to another patient through its form (it never belongs to another patient's episode).
