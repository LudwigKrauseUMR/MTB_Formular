



# Third-Party Software

This project includes code from the following projects:

| Component          | Source                                                                                                | License    | Location                |
|--------------------|-------------------------------------------------------------------------------------------------------|------------|-------------------------|
| mtb64e-dto-library | https://github.com/pcvolkmer/mv64e-mtb-model/tree/main/java/src/main/java/dev/pcvolkmer/mv64e/model   | MIT        | libs/mtb64e-dto-library |

# MTB diagnosis form

A server-rendered (Spring MVC + Thymeleaf) web form to enter the fields of the MV64e DTO
`MtbDiagnosis` (`libs/mtb64e-dto-library/src/main/java/dev/pcvolkmer/mv64e/model/MtbDiagnosis.java`) and store them in H2.

Run with `./mvnw spring-boot:run`, then open <http://localhost:8080/> (redirects to `/mtb-diagnoses`).

| URL                               | Method | Purpose                                    |
|-----------------------------------|--------|--------------------------------------------|
| `/mtb-diagnoses`                  | GET    | Overview of all diagnoses                  |
| `/mtb-diagnoses/new`              | GET    | Empty form                                 |
| `/mtb-diagnoses`                  | POST   | Create (`action=save`) or add/remove a row |
| `/mtb-diagnoses/{pk}`             | GET    | Read-only detail page                      |
| `/mtb-diagnoses/{pk}/edit`        | GET    | Prefilled form                             |
| `/mtb-diagnoses/{pk}`             | POST   | Update (`action=save`) or add/remove a row |
| `/mtb-diagnoses/{pk}/delete`      | POST   | Delete                                     |

Status codes: a successful save redirects (302), validation errors re-render the form with 400,
a diagnosis ID that is already taken gives 409, an unknown diagnosis 404.

Field mapping: the wrapper objects `type`, `grading` and `staging` of the DTO are shown as their
`history` lists; every `Coding` has code/display/system/version, every `Reference` id/display/system/type.
Repeatable rows (type history, grading and its codes, staging and its other classifications,
germline codes, histology references, notes) are added and removed by submit buttons handled on the
server, so the form works without JavaScript. A TNM classification is optional, but if any of T/N/M is
entered all three are required.

Layers (`de.example.notes.mtbdiagnosis`): `web` (controller, form validator) → `service`
(transactions, DTO ↔ entity mapping) → `repository` (Spring Data JPA) → `domain` (JPA entities).
The form is bound directly to the MV64e DTO `dev.pcvolkmer.mv64e.model.MtbDiagnosis`; its
jakarta.validation constraints are declared in
`src/main/resources/META-INF/validation/mv64e-mtb-diagnosis.xml`, because the vendored classes in
`libs/` stay unchanged (see `docs/decisions/0004-mv64e-dtos-as-form-objects.md`). Entities never
reach the controller.

Data is kept in the file database `./data/mtb-formular.mv.db` (ignored by git); the H2 console is at
`/h2-console` (JDBC URL `jdbc:h2:file:./data/mtb-formular`, user `sa`, empty password). Tests use an
in-memory database.
