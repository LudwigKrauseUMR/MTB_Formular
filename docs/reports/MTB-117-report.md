# MTB-117 — MTB-117 Remove buttons keep the scroll position

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance c1ad050d93d05fa11694f80a1de61f78f3d42b738253bb984c3a2acf6f0f9d3b -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-117` |
| Issue | #33 |
| Specification digest | `768bdc9fff1c25eca969703d3643225076a2733ab4f15ac2f908d84f83e03fbb` (verified) |
| Base commit | `e00d363236a04ad4bc1e357a7cad2d4bf76cb6a1` |
| Candidate commit | `88c875aa8f2cb3c284d3c3c01c6c75c5c4ef438c` |
| Candidate tree | `c8254f42e66a5ac9ffda6ec22fc498a4918418b2` |
| Validation | PASS at 2026-12-10T09:01:39.527Z |
<!-- /comforge:observed provenance -->

## Changed behavior

**Specification (issue #33):** "also no jumping back up in the browser for remove buttons".

What a user can do now:
- **The page stays where it was after a remove button.** "Remove" (type entry, note), "Remove grading",
  "Remove staging" and the remove buttons of the nested rows (grading code, staging classification) and of
  the germline code and histology reference rows bring the form back at the height where the user clicked,
  without showing the top of the page first. The removed row is gone and the rows below move up.
- **Unchanged:** add buttons (MTB-115/116) and section saves (MTB-114) keep the position as before. The
  main save button ("Save patient and diagnosis") still shows the detail page from the top.

How it works:
- `src/main/resources/static/js/scroll-position.js`: `KEEP_POSITION` is now `['save:', 'add-', 'remove-']`.
  Every remove button submits `action=remove-<list>:i[:j]` (`FormRowActions`), so one prefix covers all of
  them. The restore itself is the MTB-116 mechanism (page hidden until the position is restored, no
  smooth-scroll animation); nothing else changes.
- Decision 0011 (Consequences) is updated instead of a new record: same pattern, one more prefix.
- Rejected alternative: listing the remove actions one by one. All of them start with `remove-` on the
  server (`FormRowActions`) and a test pins that for the buttons, so a new list is covered automatically.

Spec to code and tests:

| Requirement | Code | Test |
|---|---|---|
| Remove buttons keep the position | `KEEP_POSITION` contains `remove-` | `scrollScriptKeepsThePositionForAddButtons` (now expects the three prefixes) |
| All remove buttons are covered | the buttons submit `action=remove-...` | `everyRemoveButtonSubmitsARemoveAction` (every `link danger` button on the edit form) |
| The form after a remove restores the position | the re-rendered form loads the script | `formShownAfterRemoveLoadsTheScrollScript` (note removed, script loaded, nothing saved) |
| No jump in the browser | MTB-116 restore | Playwright check below |

**Playwright, run locally** (Chromium 159, headless, viewport 1280x800, app of this checkout on port 8091).
The check fills the new form with two rows in every list and one nested grading code and staging
classification, then clicks one remove button of each kind (nested rows first) and records `scrollY` on
every animation frame in which the new page is visible:

```
PASS remove-staging-other:0:0: scrollY at click 3270 -> 3270, positions shown: 3270..3270 (73 frames)
PASS remove-grading-code:0:0: scrollY at click 2076 -> 2076, positions shown: 2076..2076 (69 frames)
PASS remove-histology:0: scrollY at click 5112 -> 5112, positions shown: 5112..5112 (72 frames)
PASS remove-germline:0: scrollY at click 4764 -> 4764, positions shown: 4764..4764 (70 frames)
PASS remove-grading:0: scrollY at click 1966 -> 1966, positions shown: 1966..1966 (69 frames)
PASS remove-staging:0: scrollY at click 2066 -> 2066, positions shown: 2066..2066 (70 frames)
PASS remove-type:0: scrollY at click 1542 -> 1542, positions shown: 1542..1542 (70 frames)
PASS remove-note:0: scrollY at click 4402 -> 4198 (page end 4198), positions shown: 4198..4198 (71 frames)
PASS main save still shows the detail page from the top: scrollY at click 4198 -> 0
```

The MTB-116 check (add buttons on the new and edit form, section saves on the first and last section,
plain navigation shows the page) passes unchanged on this checkout. Before this ticket the same browser
check showed `remove-note:0: 2982 -> 0`, a jump to the top.

## Validation

<!-- comforge:observed gates c1ad050d93d05fa11694f80a1de61f78f3d42b738253bb984c3a2acf6f0f9d3b -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed c1ad050d93d05fa11694f80a1de61f78f3d42b738253bb984c3a2acf6f0f9d3b -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed c1ad050d93d05fa11694f80a1de61f78f3d42b738253bb984c3a2acf6f0f9d3b -->
3 file(s) changed, +41 −6.

| Path | Change | + | − |
|---|---|---|---|
| `docs/decisions/0011-section-save-stays-in-edit-form.md` | modified | 3 | 2 |
| `src/main/resources/static/js/scroll-position.js` | modified | 4 | 3 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisControllerTest.java` | modified | 34 | 1 |
<!-- /comforge:observed changed -->

## Limitations

- **At the end of the page the position cannot always be kept.** Removing a row makes the page shorter.
  When the user was scrolled to the very bottom, the browser stops at the new end of the page
  (`remove-note:0` above: 4402 -> 4198). The content above the removed row stays in place; nothing jumps
  to the top.
- **Checked in Chromium only**, as in MTB-116, and the Playwright check was run by hand; it is not part of
  the build.

## Suggested next steps

- Commit the Playwright checks of MTB-116 and MTB-117 as an optional end-to-end test (needs an owner
  decision on the dependency in `package.json` or `pom.xml`).
