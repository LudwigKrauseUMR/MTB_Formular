# 0003 MV64e DTOs are vendored, compiled, and read-only

Status: accepted (2026-12-08)

## Context

The data model follows the MV64e model by Paul-Christian Volkmer
(https://github.com/pcvolkmer/mv64e-mtb-model, MIT). The first iteration could not use those
classes: they sat outside Maven's source folders and were never compiled, so the agent built its
own copies.

## Decision

- The DTOs are copied unchanged into `libs/mtb64e-dto-library/src/main/java/` in their original
  package `dev.pcvolkmer.mv64e.model`, with LICENSE and provenance in
  `libs/mtb64e-dto-library/README.MD`.
- Maven compiles them as a second source root (build-helper-maven-plugin). They need Jackson 2
  (`com.fasterxml.jackson.core:jackson-databind`), which Spring Boot 4 manages.
- Application code uses these DTOs instead of writing its own copies. Binding, validation and
  mapping adaptations live in our code, never in `libs/`.
- `comforge.security.json` blocks changes to `libs/**` in tickets; `ArchitectureTest` checks that the
  DTOs do not depend on application code.

## Rejected alternatives

- Maven dependency on a published artifact: none is published for this version.
- git subtree: the upstream repository holds more than the Java model.
- Editing the DTOs in place: an upstream update would overwrite the changes.

## Consequences

- Upgrading the model = copying a new upstream version over `libs/.../model/` on `main` and
  updating the provenance in `libs/mtb64e-dto-library/README.MD`.
