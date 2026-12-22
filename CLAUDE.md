# Project: MTB_Formular (Spring Boot 4.2, Java 21, Maven, Thymeleaf, H2)

Web forms to enter MV64e MTB data and store it in H2. Owner: LudwigKrauseUMR.

## How work happens here

All code changes go through Comforge tickets (`MTB-<number>`). The owner writes the specification
and accepts or declines the pull request. You do everything in between, using the
`mtb-iteration` skill (`.claude/skills/mtb-iteration/SKILL.md`): adopt or publish the spec, start
the ticket, implement, verify, write the report, deliver the pull request.

Standing authorization from the owner: for a ticket the owner asked you to implement in this
session, you may run the `--execute` step of `comforge spec adopt`, `comforge spec publish`,
`comforge deliver` and `comforge cleanup` without asking again. You never merge, approve, close
issues, or push to `main`. Everything else that writes to GitHub: ask first.

Run every `comforge` command from the primary clone (this directory) as
`npx comforge <command> --agent`. Code, commits and reports go in the ticket's checkout
(`../MTB_Formular-agents/mtb-<number>`), never in the primary clone.

## Code rules (enforced by src/test/java/de/example/notes/ArchitectureTest.java)

- Per feature package `de.example.notes.<feature>`: `web` (controllers, validators) → `service`
  (transactions, mapping) → `repository` (Spring Data) → `domain` (JPA entities). `dto` holds
  form/view objects, used only by `web` and `service`.
- Entities (`@Entity`, `@Embeddable`) never reach `web` or `dto`.
- Constructor injection only; no `System.out`, no `java.util.logging`, no generic exceptions.
- The MV64e DTOs (`dev.pcvolkmer.mv64e.model`, in `libs/`) are vendored and read-only. Use them,
  never edit them. Put adaptations (binding, validation, mapping) in our own code.
- Validate input with jakarta.validation; return proper HTTP status codes.
- Every endpoint gets a test (`@WebMvcTest` or `@SpringBootTest` + MockMvc).
- Prefer @WebMvcTest and @DataJpaTest to @SpringBootTest.
- Keep test configurations identical, so Spring can reuse one cached context instead of starting a new one per class.
- Avoid @DirtiesContext
- Dependencies: only through pom.xml, and say why in the report. Only `./mvnw`, never `mvn`.

## Testing while coding
- After a change, run only the affected tests:
  `./mvnw -o -q test -Dtest='<ChangedClass>*Test' -Dsurefire.failIfNoSpecifiedTests=false`
- Add `ArchitectureTest` to -Dtest when you add, move or rename classes.
- Re-run only what failed: `./mvnw -o -q test -Dtest='<FailingTest>#<method>'`
- Do not run the full test suite yourself. `comforge verify` runs it.

## FHIR tests: only when the issue asks for them

Tests tagged `@Tag("fhir")` are excluded from every Maven run by default (`pom.xml`, property
`test.excludedGroups`), including the one in `comforge verify`. Run them only if the ticket's issue
contains the line `FHIR-Tests: yes` or `FHIR-Export: yes`. Then add `-Pfhir-tests`:
`./mvnw -o -q test -Pfhir-tests -Dtest='<ChangedClass>*Test' -Dsurefire.failIfNoSpecifiedTests=false`,
and once before the report all of them: `./mvnw -o -q test -Pfhir-tests -Dgroups=fhir`.
Without that line, do not run them, not even when the change touches FHIR code; say in the
report "FHIR tests: not requested". A new FHIR test gets `@Tag("fhir")`.

## Owner-controlled files (a ticket that changes them fails `comforge verify`)

`comforge.*.json`, `CLAUDE.md`, `.claude/**`, `.mcp.json`, `package.json`, `package-lock.json`,
`.github/**`, `libs/**`, `src/test/java/de/example/notes/ArchitectureTest.java`.
If the specification cannot be done without changing one of them, stop and tell the owner.

## Commands

- Build and test: `./mvnw -B test` (what `comforge verify` runs; FHIR tests excluded)
- Run: `./mvnw spring-boot:run` (port 8080, H2 console at /h2-console)
- Knowledge: `npx comforge knowledge search "<topic>" --agent` before design decisions; cite only
  results marked committed.
- Quick compile: `./mvnw -o -q compile`
- One test class: `./mvnw -o -q test -Dtest=MtbDiagnosisControllerTest`

## FHIR export example and validation: only when the issue asks for it

This step runs only if the ticket's issue contains this exact line:

    FHIR-Export: yes

Read it from the adopted issue text (mtb-iteration step 2). If the line is missing, or says
anything else, skip all of the following and write "FHIR export example: not requested" in the
report. Do not run it because the change touches FHIR code, because an earlier ticket did it, or
because it seems useful. Do not start the app on port 8091, do not call the validator, do not
create files in `docs/fhir-examples/`.

When it is requested, do it in the ticket's checkout, after the implementation and before the
report (mtb-iteration step 6):

1. Start the checkout's app with its own throwaway database, never `./data`:
   `./mvnw -o -q spring-boot:run -Dspring-boot.run.arguments="--server.port=8091 --spring.datasource.url=jdbc:h2:mem:fhir-example"`
   (in the background; stop it afterwards by its process id).
2. Enter one patient with one diagnosis in which every field the forms offer is filled, every
   repeatable section has at least two entries, and every section (including the MII parts) is
   used: through the forms (Playwright) or plain HTTP form POSTs.
3. Download `GET /mtb-diagnoses/{pk}/fhir.xml` and save it as
   `docs/fhir-examples/MTB-<number>-fhir-export.xml`.
4. Check whether the FHIR validator is reachable on `http://localhost:8083` (do not start it). If
   it is, validate the export and save the returned OperationOutcome next to it:
   ```
   ./scripts/localcurl.sh -X POST http://localhost:8083/validateResource \
     -H "Content-Type: application/fhir+xml" -H "Accept: application/fhir+xml" \
     --data-binary @docs/fhir-examples/MTB-<number>-fhir-export.xml \
     -o docs/fhir-examples/MTB-<number>-fhir-validation.xml
   ```
   If it is not reachable, say so in the report ("not validated: validator not running").
5. Commit both files (trailer). In the report, list the errors and warnings of the
   OperationOutcome; errors caused by this ticket's change are fixed before delivery, others go
   into limitations and next steps. Do not widen the specification to fix them.

## Commits

Every commit message ends with a blank line and `Ticket: MTB-<number>`.
