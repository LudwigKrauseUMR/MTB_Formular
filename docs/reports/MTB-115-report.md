# MTB-115 — MTB-115 Add buttons keep the scroll position

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance 3ad5b28eeafcc00287b22c4d304148f5062e308d678e4d72eb503379443b0347 -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-115` |
| Issue | #29 |
| Specification digest | `849c6b9d716fa3abdc663aeb0c9871607071fa8cd215da4e8d0de6f96b117331` (verified) |
| Base commit | `de7c5d01ecc454f68663676a847a504ae1bcb70b` |
| Candidate commit | `3dcf75a2c8abdcbb371300e99633ca17b2e75108` |
| Candidate tree | `f63692a8f41244dc1885a18a0ca428af2756ba13` |
| Validation | PASS at 2026-12-09T15:02:34.092Z |
<!-- /comforge:observed provenance -->

## Changed behavior

**Specification (issue #29):** "the add buttons make the browser jump up to the top of the page, make it
stay on hte same height, like with the save buttons before".

What a user can do now:
- **Add buttons keep the page where it was.** After a click on any add button, the form comes back at
  the same scroll position instead of the top. That covers "+ Add type entry", "+ Add grading",
  "+ Add code", "+ Add staging", "+ Add classification", "+ Add germline code", "+ Add histology
  reference" and "+ Add note". The new row appears where the user was working.
- **Unchanged:** the section save buttons (MTB-114) behave as before. The remove buttons and the main
  save button still show the page from the top.

How it works and why:
- **The MTB-114 mechanism is reused.** `src/main/resources/static/js/scroll-position.js` already stored
  the scroll position for section saves and restored it on the next page. It now does the same for every
  button whose action starts with `add-`; `KEEP_POSITION = ['save:', 'add-']` holds the prefixes. An add
  button posts the form and gets the form back (200, same URL, no redirect), so the restore on `load`
  covers it without any server change.
- **Decision 0011 is updated** (`docs/decisions/0011-section-save-stays-in-edit-form.md`, Consequences)
  instead of a new record: it is the same pattern, extended by one prefix.
- **Rejected alternatives:**
  - a URL fragment per add button: the form comes back from a POST without a redirect, so there is no
    URL to put a fragment on;
  - adding rows in the browser without a round trip: the server builds the rows (`FormRowActions`), with
    their indexes and prefilled code systems, and the form works without JavaScript; client-side
    templates would duplicate that.

Spec to code and tests:

| Requirement | Code | Test |
|---|---|---|
| Add buttons keep the scroll position | `scroll-position.js`: `KEEP_POSITION` contains `add-` | `scrollScriptKeepsThePositionForAddButtons` (the script served at `/js/scroll-position.js` has the prefix) |
| All add buttons are covered | the buttons submit `action=add-<list>[:i]` | `everyAddButtonSubmitsAnAddAction`: on the new and edit forms, every "+ Add" button's action starts with `add-` |
| The page after an add restores the position | the re-rendered form loads the script | `formShownAfterAddLoadsTheScrollScript` (new staging row present, script loaded, nothing saved) |

The script's logic was also run once in Node with stubbed browser objects (not a committed test). The
position was kept for `add-grading`, `add-grading-code:0` and `save:staging`, and not for
`remove-grading:0` and `save`, and a stored position was used only once.

## Validation

<!-- comforge:observed gates 3ad5b28eeafcc00287b22c4d304148f5062e308d678e4d72eb503379443b0347 -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed 3ad5b28eeafcc00287b22c4d304148f5062e308d678e4d72eb503379443b0347 -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed 3ad5b28eeafcc00287b22c4d304148f5062e308d678e4d72eb503379443b0347 -->
3 file(s) changed, +55 −5.

| Path | Change | + | − |
|---|---|---|---|
| `docs/decisions/0011-section-save-stays-in-edit-form.md` | modified | 3 | 2 |
| `src/main/resources/static/js/scroll-position.js` | modified | 13 | 3 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisControllerTest.java` | modified | 39 | 0 |
<!-- /comforge:observed changed -->

## Limitations

- **Not tested in a real browser.** This machine has no browser. The script's logic was checked in Node
  with stubs, and the server side with MockMvc. Check by hand: scroll down to Staging history, click
  "+ Add staging"; the page should stay at the same height with the new row below.
- **The remove buttons still jump to the top.** The specification names only the add buttons.
- **The page height grows by the new row.** The position is kept as a pixel offset from the top, so the
  content above the clicked button stays put and the new row appears below it. A row added above the
  current view would shift what is visible; all add buttons add at the end of their list, below or at
  the button.

## Suggested next steps

- Apply the same to the remove buttons (one more prefix, `remove-`), if the owner wants it.
