# 0010 MII KDS value sets as the source of suggestion lists

Status: accepted (2026-12-09)

## Context

MTB-113: the pickers from MTB-112 (decision 0009) were empty, and the owner asked to use the value sets of
the MII KDS Molekulares Tumorboard 2026.0.1 package. That package has no TNM or grading value sets of its
own; it builds on the MII KDS Onkologie package (2026.0.3), which defines them.

## Decision

- The suggestion lists in `src/main/java/de/example/notes/mtbdiagnosis/web/ValueSuggestions.java` are copied
  from the MII value sets:
  - `tnm-t`, `tnm-n`, `tnm-m`: `mii-vs-onko-tnm-t-kategorie-werte`, `-n-kategorie-werte`,
    `-m-kategorie-werte` (system UICC TNM);
  - `grading`: `mii-vs-onko-grading` (codes `0`–`5`, `X`, `L`, `M`, `H`, `B`, `U`, `T`, German displays);
  - `tumorausbreitung`, `who-grad-zns`: unchanged, from the MTB package (enums in `dto.mii`).
- The lists are Java constants, not read from the package files at run time.
- `ValueSuggestionsTest` pins the codes to the value sets.

## Rejected alternatives

- Keeping the hand-written UICC lists (G1–G4 and the like): they lack codes the MII sets have (`Ta`,
  `Tis(DCIS)`, `T1mi`, `M1d`, `MX`, the grading codes `L`/`M`/`H`) and do not match the MII grading codes.
- Loading the FHIR package JSON at start-up: adds a package file to the application and a parser for a few
  short lists that change once a year.

## Consequences

- Suggested grading codes are `1`, `2`, … (MII), not `G1`, `G2`, …. Codes entered before stay as they are;
  the field is still free text.
- A new MII release needs a manual update of `ValueSuggestions` and its test.
