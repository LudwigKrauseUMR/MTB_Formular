# MTB-120 — MTB-120 Document the local MII FHIR validator changes

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance b7abd0dce36270ade9b5d3739ce138ea790955171ba8e5f66ec038c5470d00cc -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-120` |
| Issue | #39 |
| Specification digest | `3caa43941ba7c6f8a725af35e163e62b21de5372f212ea14c9bfc7b96575085c` (verified) |
| Base commit | `6b1acee7d42b22ce9cd2acbae9634d5e872f0a5f` |
| Candidate commit | `601cbe3afe7590ac96550b8e8d20d242f6e90b77` |
| Candidate tree | `a5ebeb6b7a2a57a1f329c8316adb1f5f6d3510ed` |
| Validation | PASS at 2026-12-17T13:34:37.041Z |
<!-- /comforge:observed provenance -->

## Changed behavior

New folder `fhir-validator/` records how the local MII FHIR validator (localhost:8083, Blaze on 8082) was set up
for this app and makes the setup repeatable:

- `fhir-validator/README.md`: the terminology check, the cause of the ICD-10-GM 2026 error, the fix, step-by-step
  commands (including what `docker run --rm -v <volume>:/p alpine rm -rf ...` does), how to undo it, the remaining
  NCIt error and when to drop the patch.
- `fhir-validator/patch-mtb-package.sh`: downloads `kerndatensatz.mtb#2026.0.1`, checks its SHA-256, changes the
  two dependency lines (`base` 2026.0.0 → 2026.0.1, `patho` 2026.0.0 → 2026.0.2; stops if they differ), writes a
  deterministic `.tgz` (SHA-256 `340e911a…68a6`, identical on repeated runs) and with `--install <checkout>`
  copies it into the validator's `igs/`, backs up `.env` and points `IG_PARAMS` at it. Idempotent: a second
  `--install` leaves `IG_PARAMS` as it is.
- Root `README.md` points to the folder.

No application code changed.

### Why the patch

The ValueSet `mii-vs-diagnose-icd10gm` in `kerndatensatz.base#2026.0.0` includes ICD-10-GM 2009-2025 only;
`base#2026.0.1` adds 2026. The validator's `IG_PARAMS` already listed `base#2026.0.1`, but `mtb#2026.0.1` depends
on `base#2026.0.0` and `patho#2026.0.0` (itself pinning `base#2026.0.0`), so the old ValueSet was loaded too and
every ICD-10-GM 2026 code failed. Clearing the validator's terminology cache did not help (owner, 2026-12-17).

### Design decisions and rejected alternatives

- **Script instead of the `.tgz`:** the patched package is 1.27 MB, above the hygiene limit of 1 MB, and a
  binary in the repo hides what was changed. The script rebuilds it byte for byte from the official package.
- **`patho` raised to 2026.0.2:** otherwise `patho#2026.0.0` pulls `base#2026.0.0` back in; 2026.0.2 depends on
  `base` 2026.0.x and is the version the validator image ships.
- **Rejected: switching the app's data to ICD-10-GM 2025** (wrong for 2026 diagnoses), **only deleting
  `base#2026.0.0` from the package cache** (re-downloaded or re-seeded at the next start), **a plain restart**
  (does not re-read `.env`).

### Specification to result

| Specification | Result |
|---|---|
| folder "fhir-validator" in the project | `fhir-validator/` |
| document the changes made | `fhir-validator/README.md` sections 1-5 |
| so it is repeatable | `fhir-validator/patch-mtb-package.sh` (tested twice for identical output, `--install` tested twice on a copy of the original `.env`: result equals the live `IG_PARAMS` line) |

### FHIR export example

`docs/fhir-examples/MTB-120-fhir-export.xml` (full data range, ICD-10-GM 2026 `C71.1`) was validated after the
owner had recreated the validator with the patched package: `docs/fhir-examples/MTB-120-fhir-validation.xml`,
**1 error, 15 warnings, 6 information**. The ICD-10-GM 2026 ValueSet error of MTB-118/119 is gone.

- Error: `Condition.stage[4].type.coding[0]`: code system `https://nih-ncpi.github.io/ncpi-fhir-ig/CodeSystem-ncit.html`
  not found (fixed by the MII MTB profile; see limitations).
- Warnings: SNOMED CT `category` system version `.../version/20260301` unknown to the terminology server (3),
  `condition-category` binding (1), `dom-6` narrative (4), observations without performer (3) or effective[x] (1),
  multiple matching Patient profiles for `subject` (3).
- Information: AGS code system unknown, address and `stage[0..3]` match no named slice.

## Validation

<!-- comforge:observed gates b7abd0dce36270ade9b5d3739ce138ea790955171ba8e5f66ec038c5470d00cc -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed b7abd0dce36270ade9b5d3739ce138ea790955171ba8e5f66ec038c5470d00cc -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed b7abd0dce36270ade9b5d3739ce138ea790955171ba8e5f66ec038c5470d00cc -->
5 file(s) changed, +551 −0.

| Path | Change | + | − |
|---|---|---|---|
| `README.md` | modified | 3 | 0 |
| `docs/fhir-examples/MTB-120-fhir-export.xml` | added | 313 | 0 |
| `docs/fhir-examples/MTB-120-fhir-validation.xml` | added | 1 | 0 |
| `fhir-validator/README.md` | added | 143 | 0 |
| `fhir-validator/patch-mtb-package.sh` | added | 91 | 0 |
<!-- /comforge:observed changed -->

## Limitations

- The patch is local: this validator now differs from the official MII setup in two dependency lines of the
  MTB package. Results can differ from other MII validators.
- The NCIt stage-type error stays; it can only be fixed in the MII MTB module.
- The script needs network access to packages.simplifier.net, `curl`, `python3`, GNU `tar` and `gzip`. Recreating
  the container and the optional cache cleanup need Docker access, which the agent does not have; those steps
  were run by the owner.
- Blaze terminology loading (section 1) is described, not scripted: the owner did it following the validator's
  own README.

## Suggested next steps

- Ask the MII MTB module to depend on `base` 2026.0.1 (or later) and to use the official NCIt URL
  (`http://ncicb.nci.nih.gov/xml/owl/EVS/Thesaurus.owl`); then drop the patch (README section 5).
- Check the SNOMED CT version warning on `category` (a terminology server question, not the export).
