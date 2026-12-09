# MTB-114 — MTB-114 Save button per form section, stay in edit mode at scroll position

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance f57b6d8e6a45c14c09d49d3b447d3d13beb9bdee05d1ac46a30157898f71e7af -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-114` |
| Issue | #27 |
| Specification digest | `4d55634ca128b9c7fc63cbea13f440a359d37b5a2bc0f7e8c7fca65543ff4f6e` (verified) |
| Base commit | `cb4ffa651cede5b9b320b70b8a4e1d758985d48a` |
| Candidate commit | `9fefba524ab26de42ceadb748f9bfb15b6706298` |
| Candidate tree | `2045cca11763159510fc5cd1ff959d96d1e0ea63` |
| Validation | PASS at 2026-12-09T14:37:12.990Z |
<!-- /comforge:observed provenance -->

## Changed behavior

**Specification (issue #27):** "add save button to every datafield with input, so one on 'Grading
history' one on 'Staging history', and when clicked keep it in editing mode and make the browser stay at
the same position scrolled down, not jump up to the top".

What a user can do now:
- **A Save button in every input section.** Each card of the diagnosis form has its own **Save** button
  at its end: the 3 patient sections, General, Diagnosis code, Topography, Type history, **Grading
  history**, **Staging history**, Tumorausbreitung, WHO grade ZNS, Germline codes, Histology and Notes
  (14 in all). "Every datafield with input" is read as every section that has inputs, with Grading and
  Staging history as the examples named.
- **The user stays in edit mode.** After a section's Save the app redirects to the edit form
  (`/mtb-diagnoses/{pk}/edit#<section>`), not to the detail page. "Saved." appears next to the button
  that was clicked. On a new diagnosis, the first section save creates it and continues in its edit form.
- **The scroll position is kept.** `scroll-position.js` stores the scroll position when a section's Save
  is clicked and restores it on the next page. That page is the edit form after the save, or the form
  again when validation fails. Without JavaScript the `#<section>` fragment still scrolls to the section.
- **Unchanged:** the main button "Save patient and diagnosis" and Enter in a field still save and show
  the detail page.

How it works and why (decision record `docs/decisions/0011-section-save-stays-in-edit-form.md`):
- **A section button saves the whole form.** It submits `action=save:<section-id>`, which is saved like
  `action=save`, with the same validation. A save of only one section's fields was rejected: the
  diagnosis is one MV64e DTO, validated across sections (patient ID, Tumorausbreitung date and value),
  and a partial save would bypass that.
- **Section ids are whitelisted.** `FormSections.IDS` lists the section ids. Any other id gets 400
  before anything is saved, so the redirect target can't be chosen by the request.
- **Rejected alternatives:** saving over AJAX (needs a second JSON endpoint and client-side error
  rendering), and a URL fragment alone (it jumps to the section's top, not to where the user was).

Spec to code and tests (`MtbDiagnosisControllerTest`):

| Requirement | Code | Test |
|---|---|---|
| Save button per section with inputs | `sectionSave` fragment in `fragments.html`, used in all 14 cards of `form.html`; `FormSections.IDS` | `everyFormSectionHasItsOwnSaveButton`: on the new and edit forms the rendered cards equal `FormSections.IDS`, and each holds its own `save:<id>` button |
| Stays in edit mode | `MtbDiagnosisController.afterSave` | `sectionSaveOfNewDiagnosisStaysInEditFormAtThatSection` (redirects to `/42/edit#grading`), `sectionSaveOfStoredDiagnosisStaysInEditFormAtThatSection` (`/3/edit#staging`) |
| Shows that it was saved | flash `savedSection` | `editFormShowsSavedNextToTheSectionThatWasSaved` |
| Same scroll position | `static/js/scroll-position.js`; `#<section>` fragment | the page loads the script (`everyFormSectionHasItsOwnSaveButton`); the scroll position itself was not checked in a browser (see Limitations) |
| Invalid input | unchanged validation | `invalidSectionSaveShowsFormAgainWithoutSaving` (400, form again, nothing saved) |
| No foreign redirect | `FormSections.savedSection` | `sectionSaveForUnknownSectionReturns400` |

## Validation

<!-- comforge:observed gates f57b6d8e6a45c14c09d49d3b447d3d13beb9bdee05d1ac46a30157898f71e7af -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed f57b6d8e6a45c14c09d49d3b447d3d13beb9bdee05d1ac46a30157898f71e7af -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed f57b6d8e6a45c14c09d49d3b447d3d13beb9bdee05d1ac46a30157898f71e7af -->
9 file(s) changed, +259 −9.

| Path | Change | + | − |
|---|---|---|---|
| `docs/decisions/0011-section-save-stays-in-edit-form.md` | added | 42 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/FormRowActions.java` | modified | 0 | 2 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/FormSections.java` | added | 52 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisController.java` | modified | 21 | 7 |
| `src/main/resources/static/css/app.css` | modified | 4 | 0 |
| `src/main/resources/static/js/scroll-position.js` | added | 31 | 0 |
| `src/main/resources/templates/fragments.html` | modified | 8 | 0 |
| `src/main/resources/templates/mtb-diagnoses/form.html` | modified | 14 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisControllerTest.java` | modified | 87 | 0 |
<!-- /comforge:observed changed -->

## Limitations

- **The scroll restore was not tested in a browser.** This machine has no browser; MockMvc tests cover
  the server side only. Before merging, check by hand in a browser:
  - scroll into Staging history, change a value, click its Save: the page should come back at the same
    position, with "Saved." next to that button;
  - do the same with an invalid value (for example a recorded-on date in the future): the form comes back
    with the error, at the same position.
- **A section's Save saves everything.** It saves the whole form, not only its own section. Unsaved
  changes in other sections are saved too (and an error there blocks the save).
- **The row buttons still jump to the top.** "+ Add …" and "Remove" re-render the form from the top.
  The specification covers only the save buttons.
- **No "Saved." message on the bottom button's page.** The flash message "Diagnosis saved."/"updated."
  is not shown on the edit form; only the per-section "Saved." is.

## Suggested next steps

- Keep the scroll position for the row buttons (add and remove) too, with the same script, if the owner
  wants that.
- If needed, "Saved." could fade out after a few seconds, or unsaved changes could be marked.
