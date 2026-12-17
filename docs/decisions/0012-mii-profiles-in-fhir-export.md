# 0012 The FHIR export claims MII profiles and is checked with the MII FHIR validator

Status: accepted (2026-12-17, MTB-118). Supersedes the "no profile claimed" parts of decisions 0007 and 0008.

## Context

MTB-118 asks that the FHIR XML export pass an instance of the
[MII FHIR validator](https://github.com/medizininformatik-initiative/mii-fhir-validator) running on
`http://localhost:8083`. That validator loads, among others, `de.basisprofil.r4#1.5.4`, MII KDS Base 2026.0.1,
Onkologie 2026.0.3 and MTB 2026.0.1 (the release decision 0008 follows). Without `meta.profile` it checks only
FHIR core rules. The owner chose to claim the MII profiles (rather than only fixing core errors), so that the
MII rules are checked too.

## Decision

- **Profiles claimed:**
  - Patient: MII Person `Patient` (always). The patient ID is the slice `pid` (identifier type `MR`).
  - Condition: `mii-pr-mtb-diagnose-primaertumor`, only when the diagnosis has what the profile requires and
    the form leaves optional: an ICD-10-GM code **with version** and `recordedOn`. `recordedOn` fills both
    `recordedDate` and the extension `Feststellungsdatum` (`condition-assertedDate`), because MV64e `recordedOn` is
    the date the diagnosis was made. Without these the Condition claims nothing and stays valid R4.
  - Observations: `mii-pr-mtb-tumorausbreitung` and `mii-pr-mtb-who-grad-tumor-zns` (always; their data is complete
    by construction).
- **Mapping adjustments the validator asked for:**
  - The AGS extension sits on `Address.city` (German base profile), not on `Address`.
  - TNM codings use `https://www.uicc.org/resources/tnm` (the form stores `UICC`); grading codings without a system
    use `mii-cs-onko-grading`. The form's version of these codes is the edition of the classification (TNM 8), not
    a CodeSystem version: it is left out of `Coding.version` and written into the stage summary text
    (`... (version 8)`), because the validator rejects unknown CodeSystem versions.
  - All histology references go into one `Condition.evidence` (0..1 in the profile).
  - The Condition's resource id and `urn:uuid` fullUrl are always a lowercase UUID; diagnosis IDs that are no UUID
    (older data such as "234") get a stable name-based UUID. The diagnosis ID stays the identifier and the file name.
- TNM and grading remain `Condition.stage` entries with a text type (the stage slicing is open); they are not
  turned into MII TNM Observations.

## Rejected alternatives

- Fixing only the core errors without claiming profiles: the MII rules (required elements, slices, value sets)
  would stay unchecked, which is what an MII validator is for.
- Claiming the primary tumour profile always: diagnoses without ICD-10-GM version or date would then fail it.
- MII TNM Observations (`mii-pr-onko-tnm-klassifikation` with T/N/M members): a new set of resources the
  specification does not ask for.
- Changing the NCIt system URL of the `ErstdiagnoseZeitpunkt` stage type: the MTB profile fixes it as a pattern.

## Consequences

- Terminology checks depend on the validator's terminology server. ICD-10-GM, ICD-O-3 and the NCIt URL above are
  only found there after the MII terminology has been loaded (`scripts/terminology/` of the validator).
- A patient with gender `other` breaks `mii-pat-1` (it requires the extension `gender-amtlich-de`, whose value the
  form does not collect).
- Moving to other MII releases: compare the profiles with the validator's packages again.
