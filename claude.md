# Project: MTB_Formular (Spring Boot 3, Java 21, Maven)

- Build/test: `./mvnw test`. Always run tests before saying you're done.
- Run: `./mvnw spring-boot:run` (port 8080)
- Full check: `./mvnw verify` (compiles, tests, packages)
- Dependencies go in pom.xml; don't add any without saying why. Never use a system-wide `mvn`, only `./mvnw`.
- Layering: controller -> service -> repository. DTOs at the API boundary, no entities in controllers.
- Validate input with jakarta.validation; return proper HTTP status codes.
- Every endpoint gets a test (@WebMvcTest or @SpringBootTest + MockMvc).
- Commit after each working step with a clear message.

Before changing code, search prior decisions with npx comforge knowledge search "<topic>" --json
and cite only results marked committed. Use npx comforge <command> --json for the ticket
lifecycle. Never push or open pull requests by hand. Dry-run before --execute.
