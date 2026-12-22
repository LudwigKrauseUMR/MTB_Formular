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
  `KEEP_POSITION` list holds the action prefixes `save:` and `add-`. MTB-117 adds `remove-`: the remove
  buttons (`remove-<list>:i[:j]`) keep the position too. Only the main save button (`save`) shows a page
  from the top.
- MTB-116: in the browser the restore was an animation from the top of the page down to the position,
  because `app.css` sets `scroll-behavior: smooth` for the section navigation (MTB-108), and the form was
  shown at the top while it was still loading. `scroll-position.js` is therefore loaded in `<head>` without
  `defer`; when a position is remembered it hides the page, restores the position at `DOMContentLoaded`
  with smooth scrolling switched off, shows the page, and restores once more after `load` (fragment). A
  1 s timeout shows the page in any case. Smooth scrolling stays for the section navigation. This is
  checked in a real browser with Playwright, locally; the Maven build does not run a browser.
- MTB-132: every save button keeps the position when the next page shows its form again (Allgemein, NGS-Bericht and the
  other part pages, and any form shown again with errors). The script remembers where the clicked button was in the window
  and scrolls the new page so that the same button, found by its form's `action`, is there again. `window.scrollY` alone is
  not exact, because messages above the button change the height of the page. The "saved" message is then shown in the
  corner of the window, where it is visible and moves nothing. When the next page does not have the form (for example the
  details after "Save diagnosis"), it starts at the top as before.
- MTB-133: after MTB-132 was merged, a browser kept using the old `scroll-position.js` from its cache. The app sent it
  without `Cache-Control`, so the browser guessed how long its copy stays fresh (about a tenth of its age). Saving
  therefore still jumped to the box. Scripts and stylesheets are now linked with a hash of their content
  (`spring.web.resources.chain.strategy.content`, e.g. `/js/scroll-position-<hash>.js`) and sent with
  `Cache-Control: no-cache`, so a changed file is used at once. Rejected: a version number in the templates, which someone
  would have to raise by hand on every change.
