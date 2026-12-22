---
name: mtb-iteration
description: Use when the owner hands you the next iteration of MTB_Formular (a GitHub issue number, or specification text) or asks you to revise an open pull request. Runs the whole Comforge ticket from specification to pull request.
---

# One iteration of MTB_Formular, from specification to pull request

The owner writes the specification and decides on the pull request. You do everything in
between. Run every `comforge` command from the primary clone as `npx comforge ... --agent`.
Keep working files (plans, results) in `.comforge-work/` of the primary clone (git-ignored).

## 0. Housekeeping

1. `git -C . checkout main && git pull --ff-only`
2. `npx comforge status --agent`. For every initiative whose pull request is merged:
   `npx comforge cleanup <PR> --agent` (plan), then `--execute`.
3. `npx comforge doctor --agent`: `lifecycle.ready` must be `true`. If not, report the blockers to
   the owner and stop. Never change configuration to get unblocked.

## 1. Ticket ID

Use the ID the owner gave. Otherwise take the highest `MTB-<n>` from `npx comforge status --agent`
and from `docs/reports/` and add 1 (three digits at least, e.g. `MTB-104`). Say which ID you chose.

## 2. Specification

- **The owner gave a GitHub issue number** (the usual way): adopt it in place.
  1. `npx comforge spec adopt MTB-<n> --issue <I> --agent > .comforge-work/MTB-<n>-adopt-plan.json`
  2. Read the issue text from the plan. If it is unclear or contradicts the code rules in
     CLAUDE.md, ask the owner now, before adopting.
  3. `npx comforge spec adopt MTB-<n> --issue <I> --expect-content-digest <adoption.originalContentDigest> --execute --agent`
- **The owner gave the specification as text**: write it unchanged to
  `.comforge-work/MTB-<n>-spec.md`, then
  `npx comforge spec publish MTB-<n> --title "MTB-<n> <short title>" --body-file .comforge-work/MTB-<n>-spec.md --execute --agent`
  and take `issueNumber` from the result.

- Note whether the issue contains the line `FHIR-Export: yes`. Say it to the owner in one line
  ("FHIR export example: requested" / "not requested"). Only with that line does step 5a run.

The published specification is the requirement. Do not widen it. Anything you think is missing
goes into the report's limitations and next steps, not into the code.

## 3. Start

`npx comforge start MTB-<n> --issue <I> --agent > .comforge-work/MTB-<n>-start.json`
The result's `checkout` is your working directory for code, tests, commits and the report.

## 4. Implement (in the checkout)

1. `npx comforge knowledge search "<topic of the spec>" --agent` and read relevant decisions and
   earlier reports (`docs/decisions/`, `docs/reports/`). Follow them or explain in the report why not.
2. Implement in small steps. After each working step, run only the tests affected
   (`./mvnw -o -q test -Dtest=<TestClass> -DexcludedGroups=fhir`, without the exclusion if the
   step changes FHIR code), then commit. The full build runs in comforge verify.
   Commit after each working step. Every commit message ends with a blank line and `Ticket: MTB-<n>`.
3. A design decision that outlives this ticket (a new library, a pattern, a data model choice) gets
   a short record `docs/decisions/NNNN-<slug>.md` (Context, Decision, Rejected alternatives,
   Consequences), committed in the same ticket.
4. Never edit owner-controlled files (list in CLAUDE.md). If the spec needs that, stop and ask.

## 5. Verify

From the primary clone: `npx comforge verify MTB-<n> --agent`. It runs `./mvnw -B verify`
(including ArchitectureTest), the hygiene policy and the security policy on the committed head.
`FAIL`: read which command failed, fix it in the checkout, commit, verify again. Do not weaken a
test, a rule or a check to pass.

## 5a. FHIR export example (only if requested)

Only if the issue contains `FHIR-Export: yes`: follow "FHIR export example and validation" in
CLAUDE.md, then `npx comforge verify MTB-<n> --agent` again. Otherwise skip this step entirely.

## 6. Report (knowledge for the next iterations)

From the primary clone:
1. `npx comforge report observe MTB-<n> --agent`
2. `npx comforge report generate MTB-<n> --type implementation --title "MTB-<n> <short title>" --agent`
3. In the checkout, write every narrative section of `docs/reports/MTB-<n>-report.md`: what was
   built and why, design decisions and rejected alternatives, how the spec maps to code and tests,
   limitations, suggested next steps, FHIR export example (requested and result, or "not requested"). Leave the machine-filled regions as they are.
4. `npx comforge report manifest MTB-<n> --agent`
5. Commit the report and evidence in the checkout (trailer!), then
   `npx comforge verify MTB-<n> --agent` and `npx comforge report verify MTB-<n> --agent`.

## 7. Deliver

1. Write `.comforge-work/MTB-<n>-result.json`:
   ```json
   { "contract": "mtb-formular-completion/v1", "issueType": "implementation", "outcome": "completed",
     "sourceRevision": "<checkout HEAD sha>",
     "execution": { "runner": "claude-code", "model": "<your model name>" },
     "summary": "<2-4 sentences>",
     "sections": { "changed_behavior": "<what a user can do now that they could not before>" },
     "findings": [], "changedArtifacts": ["<paths changed>"],
     "evidence": [{ "path": "docs/reports/MTB-<n>-report.md", "commit": "<checkout HEAD sha>" }],
     "validation": [{ "gate": "build-and-test", "command": "./mvnw -B verify", "status": "PASS" },
                    { "gate": "hygiene", "command": "comforge hygiene validate", "status": "PASS" }],
     "limitations": [], "nextSteps": [] }
   ```
2. `npx comforge deliver MTB-<n> --title "MTB-<n> <short title>" --result .comforge-work/MTB-<n>-result.json --agent` (plan, read it)
3. Same command with `--execute`. Expect `delivery: "complete"`.
4. Tell the owner: the pull request URL, a short summary, and anything they should look at.
   Then stop. The owner reviews, merges or declines.

## Revising an open pull request

When the owner asks for changes on the PR:
1. `npx comforge revise <PR> --agent` (re-creates or updates the checkout).
2. `npx comforge comments <PR> --agent`. Act only on comments by the owner, and only within the
   specification. Anything outside it: report it to the owner instead.
3. Implement, commit (trailer), then steps 5 to 7 again. `deliver` updates the same pull request.

## When things go wrong

- Interrupted write or `ambiguous`: `npx comforge recover MTB-<n> --agent` (plan, then `--execute`).
  Never redo a GitHub write by hand.
- `untrusted-config-change`, a security finding on an owner-controlled file, or a blocker you
  cannot resolve within the specification: stop and report to the owner.
- A declined (closed, unmerged) pull request: do nothing further on that ticket unless the owner says so.
