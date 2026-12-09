# MTB-112 — MTB-112 Value set pickers with free-text input

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance cc4bdc39806018d818ff768f526ad276f1f6c41df7140aaa7a0bb39ca6455656 -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-112` |
| Issue | #23 |
| Specification digest | `647dbe011ff001121b28f0046a965adea6011c3f9ed19824204f9f2b7f6eba0f` (verified) |
| Base commit | `b154e6f83231665926df52d1b96f3c75e844aeb8` |
| Candidate commit | `f1f7528c61da3d578f65cb6946215a316d8f103d` |
| Candidate tree | `00868ca84dbab798288508452f1bef53e2ea1001` |
| Validation | PASS at 2026-12-09T09:06:12.227Z |
<!-- /comforge:observed provenance -->

## Changed behavior

**What was built.** Form fields with a known value set now offer it twice:
- The browser's own input suggestions appear while typing (`<datalist>`).
- A **"Pick…"** dropdown next to the field copies the chosen value into it.

The field stays plain text: any value can be typed or edited after picking, and it is accepted and stored
as entered.

**Scope** (the owner's answer before the issue was published, recorded in issue #23):

| Field | Suggestions |
|---|---|
| TNM T / N / M code (each staging entry) | UICC TNM 8th edition categories (TX, T0, Tis, T1…T4b; NX, N0…N3c; M0, M1, M1a–c) |
| Grading code (each grading entry) | UICC general grading GX, G1–G4 with their meaning |
| Tumorausbreitung Erstdiagnose / MTB | MII value set `mii-vs-mtb-tumorausbreitung` (4 SNOMED CT codes) |
| WHO grade ZNS | MII value set `mii-vs-mtb-who-grad-tumor-zns` (4 SNOMED CT codes) |

Coding fields without a known list (ICD-10-GM code, ICD-O-3 topography, managing site, germline codes,
other classifications) stay plain text without a picker: no list of their values is available in the
DTOs or the project. As the owner decided, the MV64e fixed code lists (gender, vital status, age unit,
insurance type, guideline status, diagnosis type, staging method) stay dropdowns. The read-only MV64e
DTOs can hold only list values there.

**Specification → implementation → tests:**

| Specification | Implementation | Tests |
|---|---|---|
| Possible values picked from a dropdown and inserted into the text field next to it | `picker` fragment in `src/main/resources/templates/fragments.html` (a `<select class="value-picker">`) and `src/main/resources/static/js/value-picker.js`: choosing an option copies its value into the field of the same `.picker-field`, then resets the picker | `MtbDiagnosisControllerTest.codingFieldsOfferValueSetPickersAndSuggestions`, `MtbDiagnosisWebFlowTest.valuePickerScriptIsServed` |
| Input suggestions | `datalists` fragment (one `<datalist id="vs-<name>">` per list) and `list="vs-<name>"` on the fields | same, plus `formOffersBothTumorausbreitungen`, `formOffersWhoGradZns` |
| For the available value sets | `src/main/java/de/example/notes/mtbdiagnosis/web/ValueSuggestions.java` (lists by name, the MII ones from the `dto.mii` enums); the `coding` fragment takes a 4th parameter `valueSet` | `codeFieldsWithoutValueSetHaveNoPicker` |
| Not enforced, freely editable | Fields stay `<input type="text">`. `MiiTumorausbreitung.wert` and `MiiWhoGradTumorZns.grad` changed from enum to `String` (SNOMED CT code, at most 100 characters); `getWertAusValueSet()` and `getGradAusValueSet()` give the value set entry when the code is in it | `tnmCodeOutsideTheSuggestionsIsAccepted`, `whoGradZnsOutsideTheValueSetIsAcceptedAsEntered`, `tooLongWhoGradZnsIsRejected`, `MtbDiagnosisServiceTest.storesCodesOutsideTheValueSetsAsEntered` |

**Storage and export.** The database columns already held the SNOMED code as text, so stored data and
the schema are unchanged. The FHIR export writes the code as entered. It sets the coding's `display` only
when the code is in the value set. The detail page shows the value set text when the code is known, and
the code itself otherwise.

**Design decisions** (`docs/decisions/0009-value-suggestions-free-text.md`):
- `<datalist>` plus a plain `<select>` and about 15 lines of JavaScript. No frontend library, and
  suggestions still work without JavaScript.
- An "other" text field next to the enums was rejected: it gives two inputs for one value.

No new dependency.

## Validation

<!-- comforge:observed gates cc4bdc39806018d818ff768f526ad276f1f6c41df7140aaa7a0bb39ca6455656 -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed cc4bdc39806018d818ff768f526ad276f1f6c41df7140aaa7a0bb39ca6455656 -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed cc4bdc39806018d818ff768f526ad276f1f6c41df7140aaa7a0bb39ca6455656 -->
21 file(s) changed, +366 −79.

| Path | Change | + | − |
|---|---|---|---|
| `README.md` | modified | 11 | 0 |
| `docs/decisions/0009-value-suggestions-free-text.md` | added | 46 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/mii/MiiTumorausbreitung.java` | modified | 19 | 5 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/mii/MiiTumorausbreitungWert.java` | modified | 10 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/mii/MiiWhoGradTumorZns.java` | modified | 20 | 5 |
| `src/main/java/de/example/notes/mtbdiagnosis/dto/mii/MiiWhoGradZnsWert.java` | modified | 10 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MiiTumorausbreitungFhirMapper.java` | modified | 2 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MiiTumorausbreitungMapper.java` | modified | 2 | 4 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MiiWhoGradZnsFhirMapper.java` | modified | 2 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MiiWhoGradZnsMapper.java` | modified | 2 | 4 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisController.java` | modified | 1 | 4 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/ValueSuggestions.java` | added | 65 | 0 |
| `src/main/resources/static/css/app.css` | modified | 5 | 0 |
| `src/main/resources/static/js/value-picker.js` | added | 13 | 0 |
| `src/main/resources/templates/fragments.html` | modified | 27 | 6 |
| `src/main/resources/templates/mtb-diagnoses/detail.html` | modified | 5 | 3 |
| `src/main/resources/templates/mtb-diagnoses/form.html` | modified | 29 | 24 |
| `src/test/java/de/example/notes/mtbdiagnosis/dto/mii/MiiTumorausbreitungTest.java` | modified | 1 | 1 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MtbDiagnosisServiceTest.java` | modified | 17 | 3 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisControllerTest.java` | modified | 69 | 15 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisWebFlowTest.java` | modified | 10 | 3 |
<!-- /comforge:observed changed -->

## Limitations

- **TNM and grading lists are general UICC lists, not from the DTOs.** The MV64e DTOs have no value
  sets for these codes. The lists are a help only; tumor-specific categories (e.g. pT, ypT, "T1mi")
  can be typed.
- **MII values outside the value set are now accepted** and exported as entered. A later validation
  against the MII profiles (required binding) would report them.
- **System and display stay hidden** in the coding fields (MTB-106). Picking a value fills in only the
  code; the TNM system "UICC" is still not a URI (see MTB-109).
- The picker's JavaScript (inserting the value) is not covered by an automated browser test. The tests
  check the rendered markup and that the script is served. I did not try it in a real browser in this
  session.
- The build machine's JDK kept crashing; crashed runs were repeated. The delivered commit passed
  `./mvnw -B test` (106 tests) and `comforge verify`.

## Suggested next steps

- A browser test (e.g. HtmlUnit or Playwright) for the picker behavior.
- Suggestion lists for ICD-10-GM and ICD-O-3 from the BfArM catalog files, if the owner provides them
  (too large to write by hand).
