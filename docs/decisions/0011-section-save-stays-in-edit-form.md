# 0011 Save per form section: save the whole form, stay in the edit form at that section

Status: accepted (2026-12-09)

## Context

MTB-114: every input section of the diagnosis form (for example "Grading history" and "Staging
history") gets its own save button. After a click the user stays in edit mode, and the browser stays at
the same scroll position instead of jumping to the top.

## Decision

- The form stays one HTML form bound to `PatientDiagnosisForm`. A section's button submits
  `action=save:<section-id>`, saves **the whole form** (with the same validation as the main save button)
  and redirects to `/mtb-diagnoses/{pk}/edit#<section-id>`. The main button (`action=save`) still shows
  the detail page.
- `web/FormSections` lists the section ids. An id that is not on the list gets 400, so the redirect
  target is always a section of the form. A test checks that the rendered `<section class="card" id>`
  elements and the list match, and that every section has its button.
- After a section save, the flash attribute `savedSection` shows "Saved." next to that section's button.
- `static/js/scroll-position.js` (plain JavaScript, no library) keeps the exact position:
  - before the form is sent by a section button, it stores `window.scrollY` in `sessionStorage`;
  - the next page restores the position after `load`, which also covers the form shown again with
    validation errors (400, no redirect).

  Without JavaScript the `#<section-id>` fragment still brings the section into view.

## Rejected alternatives

- Saving only the fields of one section: the diagnosis is validated and stored as one MV64e DTO, and a
  partial save would bypass the cross-field validation (patient ID, Tumorausbreitung date and value).
- Saving over `fetch`/AJAX without reloading: needs a second JSON endpoint and client-side rendering of
  validation errors, which the server-rendered form already does.
- Only the URL fragment, without JavaScript: the page jumps to the top of the section, not to where the
  user was, which is a visible jump in long sections.

## Consequences

- A new form section needs an id in `FormSections.IDS` and the `sectionSave` fragment; the test fails
  otherwise.
- MTB-115: the add buttons (`add-<list>[:i]`) keep the scroll position the same way: the script's
  `KEEP_POSITION` list holds the action prefixes `save:` and `add-`. The remove buttons still show the
  form from the top.
