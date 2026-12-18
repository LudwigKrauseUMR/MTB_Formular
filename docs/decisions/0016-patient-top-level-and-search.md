# 0016 Patient as top level of the GUI; search over all fields

Status: accepted (2026-12-18, MTB-123)

## Context

MTB-123: although the episode of care is the topmost data type (decision 0015), the patient is to be the top level
of the GUI, and one patient can have more than one episode of care. A search is to find any value over all data
(patient: ID, sex, date of birth; diagnosis: code, stage, …; every available data field), the field being picked
from a dropdown.

## Decision

- **Patient pages:** `/patients` (start page) lists patients with sex, date of birth and the number of episodes and
  diagnoses. `/patients/new` stores a patient with only its ID (the other patient data stays in the diagnosis form,
  decision 0006). `/patients/{pk}` shows the patient's data and its episodes; `/episodes/new?patient={pk}` adds a
  further episode with the patient fixed. The data model is unchanged: episodes already had a patient (MTB-121).
- **Navigation tree:** the root is the patient (`PatientNavigation`) with all its episodes, each with its MTB-122
  subtree; only the episode shown is open. Episodes are labelled by Anmeldedatum (`#key` without one).
- **Search** (`/search?field=&q=`, `SearchService`): a catalogue of every stored field (patient 10, episode 1,
  diagnosis 22, and every field of the eight first-degree parts taken from `EpisodePartType`), shown as a dropdown
  with groups; empty field = all fields. Matching ignores case and finds the text inside a value; dates match as
  `dd.MM.yyyy` and `yyyy-MM-dd`; coded values (sex, vital status, …) match by code or label at word start, so "male"
  does not find "Female". A field without text lists all its values. Hits show patient, where the value is (linked
  page), field and value; at most 500.
- **In-memory search:** the data is loaded per patient and compared in Java. One catalogue serves both the dropdown
  and the matching, and part fields come from the same metadata as their forms, so a new field is searchable at once.

## Rejected alternatives

- **One SQL/JPQL query per field:** about 80 queries to write and keep in step with the forms; formatted dates and
  code labels would need extra columns or functions.
- **A search index (Lucene/Hibernate Search):** a new dependency for a small database.
- **Exact-match search:** users search parts of codes and names (e.g. "C71").

## Consequences

- Search time grows with the number of patients; fine for this application's size, a query-based search is the next
  step if it grows large.
- Diagnoses whose patient has no patient row are not searched (since MTB-108/MTB-122 every diagnosis has one).
- Patient data is still entered in the diagnosis form; the patient page shows it read-only.
