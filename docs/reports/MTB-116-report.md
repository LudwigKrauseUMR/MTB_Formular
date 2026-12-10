# MTB-116 — MTB-116 Add buttons still jump to the top

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance 2396276b9170ad1fe5cd12d22e6c2f45af262240e072476afa3bf1829d5adcba -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-116` |
| Issue | #31 |
| Specification digest | `408ef2587ae1f8d8436ad769e11f0854454c81fe32fc34cd61c0cada7f015219` (verified) |
| Base commit | `90ac6c20b5d2221ccfde4ea1ded61fd43a8f399c` |
| Candidate commit | `e54718cadb97866b48836bce1c3398fa70572586` |
| Candidate tree | `940671a420d3074d49dc9a6b40a24b97a338ad40` |
| Validation | PASS at 2026-12-10T07:46:53.854Z |
<!-- /comforge:observed provenance -->

## Changed behavior

**Specification (issue #31):** "The problem of MTB-115 (#29) remains: 'the add buttons make the browser jump
up to the top of the page, make it stay on hte same height, like with the save buttons before'. Fix it and
use Playwright to test it locally."

What a user can do now:
- **The page does not move after an add button.** After "+ Add type entry", "+ Add grading", "+ Add code",
  "+ Add staging", "+ Add classification", "+ Add germline code", "+ Add histology reference" or "+ Add
  note", the form comes back at exactly the height where the user clicked. The page is never shown at the
  top first.
- **The section save buttons (MTB-114) behave the same way**: no visible scroll after the save either.
- **Unchanged:** the remove buttons and the main save button still show the page from the top; the section
  navigation on the left still scrolls smoothly.

Why MTB-115 did not work in the browser:
- MTB-115 stored and restored the position correctly, but the restore was an **animation from the top**.
  `src/main/resources/static/css/app.css` sets `html { scroll-behavior: smooth; }` (MTB-108, for the section
  navigation), and that also applies to `window.scrollTo`. Playwright recorded the new page at `scrollY` 0
  until `load`, then climbing over about 0.7 s (24, 132, 207, 644, 1033, ... 1666) to the old position. To
  the user that is a jump to the top. The MockMvc tests and the Node stub check of MTB-115 could not see this.
- In addition, the browser paints the form while it is still being parsed, at the top, before a deferred
  script runs (two frames at `scrollY` 0 in Playwright even with the animation switched off).

How it works now (`src/main/resources/static/js/scroll-position.js`, `src/main/resources/templates/fragments.html`):
- The script is loaded in `<head>` **without `defer`**. When a position is remembered, it hides the page
  (`visibility: hidden` on `<html>`) and switches smooth scrolling off (`scroll-behavior: auto`).
- At `DOMContentLoaded` it scrolls to the position and shows the page. While the new page shows nothing,
  Chrome keeps showing the previous page, so the user sees no movement at all.
- After `load` it scrolls once more (so the `#section` fragment of a section save cannot override the
  position) and gives smooth scrolling back to the section navigation.
- A 1 s timeout shows the page in any case, so a failure can never leave the page hidden. Without a
  remembered position (every normal navigation) the script changes nothing.

Design decisions and rejected alternatives (decision 0011, Consequences, is updated):
- **Remove `scroll-behavior: smooth` from `app.css`:** rejected, the MTB-108 section navigation relies on it.
- **Only `scrollTo` without animation, still deferred:** tried first; Playwright still showed the top for
  two frames while the page was loading. Hiding until the restore removes that.
- **Add rows in the browser without a round trip:** rejected for the same reasons as in MTB-115 (server-built
  rows, form works without JavaScript).
- **Playwright as a committed test:** not done. It needs a browser download and a Node or Java Playwright
  dependency in `package.json` (owner-controlled) or `pom.xml`; the specification asks for a local test.

Spec to code and tests:

| Requirement | Code | Test |
|---|---|---|
| Add buttons keep the height, no jump to the top | `scroll-position.js` hides the page and restores without animation | Playwright check (below); `scrollScriptRestoresBeforeShowingThePageAndWithoutAnimation` |
| The restore runs before the page is shown | `fragments.html`: script in `<head>` without `defer` | `scrollScriptIsLoadedInHeadWithoutDefer` (new and edit form) |
| Earlier behavior kept | `KEEP_POSITION = ['save:', 'add-']` unchanged | MTB-114/115 tests unchanged and passing |

**Playwright, run locally** (Chromium 159, headless, viewport 1280x800, app of this checkout on port 8091).
The check scrolls to a button, clicks it, and records `scrollY` on every animation frame in which the new
page is visible. PASS means the new page showed only the position the old page had at the submit:

```
PASS new form add-type: scrollY 1588 -> 1588, positions shown after the click: 1588..1588 (74 frames)
PASS new form add-grading: scrollY 1766 -> 1766, positions shown after the click: 1766..1766 (75 frames)
PASS new form add-staging: scrollY 1945 -> 1945, positions shown after the click: 1945..1945 (68 frames)
PASS new form add-germline: scrollY 2898 -> 2898, positions shown after the click: 2898..2898 (75 frames)
PASS new form add-histology: scrollY 2953 -> 2953, positions shown after the click: 2953..2953 (72 frames)
PASS new form add-note: scrollY 2953 -> 2953, positions shown after the click: 2953..2953 (73 frames)
PASS new form add-grading-code:0: scrollY 1500 -> 1500, positions shown after the click: 1500..1500 (75 frames)
PASS edit form add-grading: scrollY 1696 -> 1696, positions shown after the click: 1696..1696 (70 frames)
PASS edit form add-note: scrollY 2882 -> 2882, positions shown after the click: 2882..2882 (73 frames)
PASS edit form section save (MTB-114), first section: scrollY 100 -> 100 (url .../edit#patient)
PASS edit form section save (MTB-114), last section: scrollY 2882 -> 2882 (url .../edit#notes)
PASS edit form remove-note:0 still goes up (unchanged): scrollY 2982 -> 0
PASS plain navigation to /mtb-diagnoses, /mtb-diagnoses/new, /mtb-diagnoses/1/edit: page visible, nothing remembered
```

The same check against the code of `main` before this ticket (MTB-115) failed for every add button, for
example `add-grading: positions shown after the click: 0..1766`: the final position was right, but the
page passed through the top.

## Validation

<!-- comforge:observed gates 2396276b9170ad1fe5cd12d22e6c2f45af262240e072476afa3bf1829d5adcba -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed 2396276b9170ad1fe5cd12d22e6c2f45af262240e072476afa3bf1829d5adcba -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed 2396276b9170ad1fe5cd12d22e6c2f45af262240e072476afa3bf1829d5adcba -->
4 file(s) changed, +62 −3.

| Path | Change | + | − |
|---|---|---|---|
| `docs/decisions/0011-section-save-stays-in-edit-form.md` | modified | 7 | 0 |
| `src/main/resources/static/js/scroll-position.js` | modified | 25 | 2 |
| `src/main/resources/templates/fragments.html` | modified | 2 | 1 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisControllerTest.java` | modified | 28 | 0 |
<!-- /comforge:observed changed -->

## Limitations

- **Checked in Chromium only.** Firefox and Safari were not run. The mechanism uses only standard APIs
  (`sessionStorage`, `visibility`, `scroll-behavior`); whether a browser keeps the old page painted while
  the new one is hidden differs: in a browser that does not, the user sees a blank moment (no content at
  the top) instead of the previous page.
- **The Playwright check is not part of the build.** It was run by hand against a local server; the script
  is not committed (see design decisions). The committed tests only pin the server side (script placement
  and the restore code).
- **The script is no longer deferred.** It is about 2 KB and loads in `<head>` on every page, which blocks
  parsing for that request; on a local server this is not measurable.
- **The remove buttons still jump to the top**, as before; the specification names only the add buttons.

## Suggested next steps

- Commit the Playwright check as an optional end-to-end test (needs an owner decision on the dependency:
  `package.json` or the Java Playwright library in `pom.xml`).
- Keep the position for the remove buttons too (one more prefix `remove-`), if wanted.
