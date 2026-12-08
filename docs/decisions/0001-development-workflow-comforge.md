# 0001 Development workflow: owner specifies, agent delivers through Comforge

Status: accepted (2026-12-08)

## Context

MTB_Formular is built iteratively by a coding agent (Claude Code) on a VM. The owner wants to
decide what is built and what is merged, and leave the rest to the agent, with rules that are
checked rather than only written down.

## Decision

- Every change is a Comforge ticket `MTB-<number>` with a published specification (a GitHub issue).
- The owner writes the specification and accepts or declines the pull request.
- The agent adopts or publishes the specification, starts the ticket in an isolated checkout,
  implements, verifies, writes a report and delivers the pull request
  (`.claude/skills/mtb-iteration/SKILL.md`).
- `comforge verify` runs `./mvnw -B verify` (tests and architecture rules), the hygiene policy
  (`comforge.hygiene.json`) and the security policy (`comforge.security.json`).
- Authorization mode is `operator`: whoever runs Comforge with the token may write.

## Rejected alternatives

- Agent pushes branches and opens pull requests directly: no link to a specification, no
  verified head, no report.
- `owner-grant` authorization from the start: more setup (signing keys) than needed while the owner
  works interactively with the agent. Revisit if the agent runs unattended.

## Consequences

- Configuration, agent settings, architecture rules and vendored code change only on `main`, by the
  owner. A ticket that touches them fails verification.
- Each merged ticket adds a report under `docs/reports/`, searchable with `comforge knowledge search`.
