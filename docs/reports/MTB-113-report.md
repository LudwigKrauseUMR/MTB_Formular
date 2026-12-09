# MTB-113 — MTB-113 Fill value pickers with the MII value sets

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance d7e01a696bccf4369a801520b8a9f1d5c7a335bbe73d7fab9f068b76d782d588 -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-113` |
| Issue | #25 |
| Specification digest | `268f6e7eb9b310278f2788cbf4850eb7f9948cd24b22c00a630c434465eda32a` (verified) |
| Base commit | `6c1a9b0cc56eb541d470abb06154542136ac618c` |
| Candidate commit | `0f8f8931e112a7340e5547f98034700392c0ff60` |
| Candidate tree | `cb737bb2aa6b75099e01f7242e5e9b144fa9020f` |
| Validation | PASS at 2026-12-09T12:56:51.566Z |
<!-- /comforge:observed provenance -->

## Changed behavior

**What was wrong.** Every "Pick…" dropdown from MTB-112 showed only its placeholder. The picker fragment in
`src/main/resources/templates/fragments.html` read its options from `${suggestions[valueSet]}`. In SpEL an
unquoted name inside `[...]` on a map is a literal key, so the lookup asked for the key `"valueSet"` and got
nothing. The `<datalist>` suggestions iterate the map directly and were not affected, which is why the
MTB-112 tests (they checked the datalist options) did not catch it.

**What was built.**
- The picker now uses `${suggestions.get(valueSet)}` and lists every value of its value set
  (TNM T/N/M, grading, Tumorausbreitung, WHO grade ZNS).
- The TNM and grading lists are now the MII value sets instead of hand-written UICC lists. The MII KDS
  Molekulares Tumorboard 2026.0.1 package named in the issue has no TNM or grading value sets; it builds on
  the MII KDS Onkologie package 2026.0.3, which defines them (read from the local copy in
  `~/MTB_Formular/data/mtb-packages/_full`, which was only read, not changed):
  - T: `mii-vs-onko-tnm-t-kategorie-werte` (42 codes, now including `Ta`, `Tis(DCIS)`, `T1mi`, `T1c3`, `T4e`, …);
  - N: `mii-vs-onko-tnm-n-kategorie-werte` (adds `N1mi`);
  - M: `mii-vs-onko-tnm-m-kategorie-werte` (adds `M1d`, `MX`);
  - Grading: `mii-vs-onko-grading` (`0`–`5`, `X`, `L`, `M`, `H`, `B`, `U`, `T` with the German displays).
- Tumorausbreitung and WHO grade ZNS already came from the MTB package value sets and are unchanged.

**Design decisions.** Recorded in `docs/decisions/0010-mii-value-sets-for-suggestions.md`: the lists stay
Java constants copied from the value sets. Loading the FHIR package JSON at start-up was rejected (a new
resource and parser for a handful of lists that change once a year). Keeping the UICC lists was rejected
because they miss MII codes and use `G1`… where MII uses `1`….

**Specification to code and tests.**

| Requirement | Code | Tests |
|---|---|---|
| Pickers list the values of their value set | `src/main/resources/templates/fragments.html` (`picker` fragment) | `MtbDiagnosisControllerTest.everyPickerListsAllSuggestionsOfItsValueSet` (fails on the old template), `codingFieldsOfferValueSetPickersAndSuggestions` |
| Use the MII value sets | `src/main/java/de/example/notes/mtbdiagnosis/web/ValueSuggestions.java` | `ValueSuggestionsTest` (codes pinned to the MII sets, no duplicates) |

## Validation

<!-- comforge:observed gates d7e01a696bccf4369a801520b8a9f1d5c7a335bbe73d7fab9f068b76d782d588 -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed d7e01a696bccf4369a801520b8a9f1d5c7a335bbe73d7fab9f068b76d782d588 -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed d7e01a696bccf4369a801520b8a9f1d5c7a335bbe73d7fab9f068b76d782d588 -->
5 file(s) changed, +114 −13.

| Path | Change | + | − |
|---|---|---|---|
| `docs/decisions/0010-mii-value-sets-for-suggestions.md` | added | 33 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/ValueSuggestions.java` | modified | 22 | 11 |
| `src/main/resources/templates/fragments.html` | modified | 1 | 1 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisControllerTest.java` | modified | 21 | 1 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/ValueSuggestionsTest.java` | added | 37 | 0 |
<!-- /comforge:observed changed -->

## Limitations

- **Grading codes change from `G1`… to `1`…** in the suggestions, following `mii-vs-onko-grading`. Codes
  stored earlier (e.g. `G3`) stay as they are; the field is still free text, and the grading coding still
  has no system set. Please check that this matches how grading is meant to be coded.
- The lists are copies: a new MII release needs a manual update of `ValueSuggestions` and `ValueSuggestionsTest`.
- The TNM code system is still the text "UICC", not the URI `https://www.uicc.org/resources/tnm` used by the
  MII value sets (see MTB-109); not changed here because the issue did not ask for it.
- The browser behavior of the picker (JavaScript copying the value) was not exercised in a real browser;
  the tests check the rendered HTML.

## Suggested next steps

- Set the grading coding system to `https://www.medizininformatik-initiative.de/fhir/ext/modul-onko/CodeSystem/mii-cs-onko-grading`
  and the TNM system to the UICC URI, so stored codes and FHIR export match the value sets.
- Consider other MII value sets from the MTB package for further fields (e.g. guideline treatment status,
  evidence grade) when those fields become free text or get pickers.
