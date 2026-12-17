# 0015 The episode of care is the main input; navigation tree; simple part forms

Status: accepted (2026-12-17, MTB-122)

## Context

MTB-122: `MTB_EpisodeOfCare` (MII MTB logical model, decision 0014) becomes the main data type; all other data is
its sub data. The left navigation shows, for every sub data type and its sub data types, a collapsible tree down to
the level that has a form (as the diagnosis form's sections "General", "Grading"). Only the episode itself is
implemented fully; first-degree sub data types get simple string forms, without FHIR validation, with example
data. The owner decided (session, 2026-12-17): several entries per part with add/remove; diagnoses stored without
episode are linked automatically, one episode per patient.

## Decision

- **Pages:** `/episodes` (list, start page), `/episodes/new`, `/episodes/{pk}` (overview), `/episodes/{pk}/edit`
  (patient ID, fixed after creation, and Anmeldedatum), `/episodes/{pk}/parts/{slug}` (simple form per part).
  Diagnoses keep their pages; `/mtb-diagnoses/new?episode={pk}` enters a diagnosis for an episode.
- **Navigation tree** (`templates/navigation.html`, `<details>`, no JavaScript): episode → General, Einwilligung,
  Diagnose (each diagnosis → the sections of its form), Vortherapie, ECOG, Probe, Molekular-Pathologie-Befund,
  NGS-Bericht, MTB-Beschluss / Therapieplan, Follow-up (model order; Follow-up belongs to the episode, decision 0014).
  Nodes with a form are links with their entry count; the model's deeper classes (IHC_Befund, NGS_QC, …) are listed
  greyed out without link, so the structure is visible but no empty forms exist.
- **Simple part forms:** one generic form for all eight first-degree parts, driven by `dto/episode/EpisodePartType`
  (slug, label, model class, fields, deeper classes). Every field is entered as a string; `PartFieldKind`
  (text, date, decimal, whole number, code) decides what is accepted and how it is stored (`service/PartValues`);
  codes are stored as the code only (system/display empty). Entries are kept by key: edited in place, added, removed.
- **Episode membership:** every diagnosis belongs to an episode of its patient (`EpisodeService.episodeFor`): the
  requested one if it is the patient's, else its current one, else the patient's first, else a new one. At start-up
  `EpisodeLinking` links diagnoses stored before; nothing else of them changes. When a patient's last diagnosis goes,
  its empty episodes go with it and then the patient (old rule kept); episodes with data keep their patient.
- **Example data:** `SampleEpisodes` gives every sample case an Anmeldedatum and entries for all eight parts; filled
  only into an empty episode, so edits are kept.
- **Code layout:** everything stays in the `mtbdiagnosis` feature (diagnoses link to episodes; a separate feature
  would form a cycle, ArchitectureTest).

## Rejected alternatives

- **A form per part type (eight templates and form classes):** same fields as the model with no extra behaviour
  yet; the generic form keeps one place to change.
- **Typed inputs (code pickers, number fields) now:** the specification asks for simple string forms.
- **JavaScript tree component:** `<details>` works without scripts and is keyboard accessible.
- **Leaving old diagnoses unlinked:** owner chose automatic linking.

## Consequences

- Second-degree classes need forms of their own later; the tree then links them.
- The FHIR export still covers patient and diagnosis only; episode and parts are not exported or validated.
- Deleting episodes is not offered yet.
