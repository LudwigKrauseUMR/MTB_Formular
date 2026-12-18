# 0018 Patient picked from stored patients; Einwilligung, ECOG and Probe exported with MII profiles

Status: accepted (2026-12-18, MTB-125); the patient dropdown is superseded by 0019 (MTB-126): the diagnosis form has no
patient field, a diagnosis takes the patient of its Molekulares Tumorboard. Changes decision 0017 (a new patient ID in the diagnosis form created a
patient) and decision 0015 (the part forms were text only and not exported).

## Context

MTB-125: the patient ID of a diagnosis is to be picked from a dropdown of existing patients, and the episode parts
MTB_Einwilligung, ECOG and Probe are to pass FHIR validation against the local MII validator (localhost:8083). The
profiles come from the MII packages in `data/mtb-packages` (MTB 2026.0.1, Onkologie 2026.0.3). Until now these parts
were simple text forms (MTB-122), not exported; ECOG had only a date.

## Decision

- **Patient dropdown (diagnosis form only):** `patient.id` is a `<select>` of the stored patient IDs. An ID that is
  not stored is a field error (400). Patients are created only in the patient form (decision 0017). The episode form
  is unchanged.
- **Part fields** (`PartField`) can carry dropdown options with their code system (`PartOption`), be required,
  required together with another field, or limited to a number range. Coded values from a list are stored with
  system and display. The generic part form and its validation (`PartValues.problem`) handle all parts the same way.
- **Profiles and mapping** (`EpisodePartsFhirMapper`; resources join the diagnosis Bundle of the diagnosis' episode,
  so the export and the "Validate FHIR (MII)" button cover them):
  - Einwilligung → Observation `mii-pr-mtb-consent-given`: LOINC 105511-0, value SNOMED 373066001 Yes /
    373067005 No (required).
  - ECOG → Observation `mii-pr-onko-allgemeiner-leistungszustand-ecog`: SNOMED 423740007 + LOINC 89262-0, value
    from `mii-cs-onko-allgemeiner-leistungszustand-ecog` (0–4, U; new column `leistungszustand_*`, required),
    effective = Datum.
  - Probe → Specimen `mii-pr-onko-specimen` (subject); with Tumorzellgehalt, an Observation
    `mii-pr-mtb-tumorzellgehalt`: category laboratory, LOINC 93356-4, value in % (UCUM), method `histologic` /
    `bioinformatic`, specimen reference. Method and value are required together; the value is 0–100.
- **Sample data:** the sample episodes get valid entries (consent given, ECOG scores, Tumorzellgehalt in percent,
  two Proben/ECOGs where useful). At start-up, sample patients' Einwilligung/ECOG/Probe lists with an entry that does
  not pass the checks (the MTB-122 examples) are replaced; other patients are never touched.

## Rejected alternatives

- `mii-pr-patho-specimen` for Probe: requires identifier and collection method on the biobank base, which the model
  does not have.
- Consent as a FHIR `Consent` resource (MII Consent module): the MTB module models Einwilligung as the consent-given
  Observation.
- A free text field with a "create patient" side effect in the diagnosis form (decision 0017): contradicts the spec.
- The ClinicalImpression `mii-pr-mtb-behandlungsepisode`: not asked for; it needs an effective period the episode does
  not have.

## Consequences

- Existing non-sample Einwilligung entries with codes outside the list, ECOG entries without score, and
  Tumorzellgehalt values stored as fractions (0.7) stay as they are; such Einwilligung/ECOG entries are left out of the
  export, and a fraction is exported as that percent. They show an error when the form is saved next.
- Best-practice warnings remain (no performer, no narrative, consent without effective date).
