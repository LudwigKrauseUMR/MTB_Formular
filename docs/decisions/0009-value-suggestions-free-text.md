# 0009 Value sets as suggestions, not constraints, for free-text fields

Status: accepted (2026-12-09)

## Context

MTB-112: where values of a value set are known, the user should be able to pick one and have it inserted
into a text field, and still be able to type any other value. The owner decided the scope:
- **In scope:**
  - the coding text fields;
  - the MII fields Tumorausbreitung and WHO grade ZNS, which become free text.
- **Out of scope:** the MV64e enum fields (gender, vital status, age unit, insurance type, guideline status,
  diagnosis type, staging method). The read-only MV64e DTOs can hold only list values there, so these
  fields stay dropdowns.

## Decision

- `web/ValueSuggestions` holds the lists by name:
  - `tnm-t`, `tnm-n`, `tnm-m` (UICC TNM 8th edition categories);
  - `grading` (UICC general grading GX, G1–G4);
  - `tumorausbreitung` and `who-grad-zns` (the MII value sets, from the enums in `dto.mii`).
- Each list is rendered once per form as `<datalist id="vs-<name>">`. A field uses it in two ways:
  - `list="vs-<name>"` gives the browser's own input suggestions;
  - a `<select class="value-picker">` next to the field copies the chosen value into it, using about
    15 lines of plain JavaScript in `static/js/value-picker.js`.

  Without JavaScript the datalist suggestions still work.
- The `coding` fragment takes a fourth parameter `valueSet` (null: no suggestions).
- `MiiTumorausbreitung.wert` and `MiiWhoGradTumorZns.grad` are now `String` (a SNOMED CT code, at most
  100 characters), stored and exported as entered. `getWertAusValueSet()` and `getGradAusValueSet()` give
  the value set entry when the code is in it. The FHIR display is set only then.

## Rejected alternatives

- A combobox library (Select2, Tom Select and the like): a new frontend dependency for what
  `<datalist>` and a select already do.
- Keeping enums and adding an "other" text field: two inputs for one value, and harder to bind and
  validate.
- Free text for the MV64e enum fields: the read-only DTOs can hold only list values, so it would need
  extra columns (owner decision).

## Consequences

- Stored MII codes may lie outside the value sets. Readers must not assume they are in the enums.
- New suggestion lists are added in `ValueSuggestions` and passed to the `coding` fragment or the
  `picker` fragment.
