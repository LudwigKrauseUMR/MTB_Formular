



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
| `/mtb-diagnoses/{pk}/fhir.xml`    | GET    | Download as FHIR XML (Condition)           |

Status codes: a successful save redirects (302), validation errors re-render the form with 400,
an unknown diagnosis gives 404.

FHIR XML export: the detail page offers "Export FHIR XML", which downloads the diagnosis as one FHIR R4
`Condition` (`Condition-<diagnosis id>.xml`, `application/fhir+xml`) conforming to the MII MTB profile
`mii-pr-mtb-diagnose-primaertumor` (package 2027.0.0-ballot.1). The profile requires a recorded-on date
and an ICD-10-GM code with its year version; when one is missing the detail page says what, and the
download answers 422. Only the parts of the diagnosis that the profile carries on the Condition are
exported (see `docs/decisions/0006-fhir-xml-export-condition.md`).

Required input: only the patient ID. Everything else may be left empty; the only other checks are
length limits and "recorded on" not in the future. Rows where nothing was entered are dropped on save.
The diagnosis ID is generated when a diagnosis is created (a random UUID), shown read-only, and never
changes (see `docs/decisions/0005-generated-diagnosis-id-optional-fields.md`).

Field mapping: the wrapper objects `type`, `grading` and `staging` of the DTO are shown as their
`history` lists. A `Coding` is entered as code and version, a `Reference` as ID and type; display and
system are not inputs. Where the code system is defined (diagnosis code ICD-10-GM, topography
ICD-O-3-T, TNM UICC) it is filled in automatically and shown read-only as "Recommended system";
stored display and system values are kept unchanged when a diagnosis is edited.
Repeatable rows (type history, grading and its codes, staging and its other classifications,
germline codes, histology references, notes) are added and removed by submit buttons handled on the
server, so the form works without JavaScript. Every part of a TNM classification is optional.

Layers (`de.example.notes.mtbdiagnosis`): `web` (controller, form validator) → `service`
(transactions, DTO ↔ entity mapping) → `repository` (Spring Data JPA) → `domain` (JPA entities).
The form is bound directly to the MV64e DTO `dev.pcvolkmer.mv64e.model.MtbDiagnosis`; its
jakarta.validation constraints are declared in
`src/main/resources/META-INF/validation/mv64e-mtb-diagnosis.xml`, because the vendored classes in
`libs/` stay unchanged (see `docs/decisions/0004-mv64e-dtos-as-form-objects.md`). Entities never
reach the controller.

Data is kept in the file database `./data/mtb-formular.mv.db` (ignored by git); the H2 console is at
`/h2-console` (JDBC URL `jdbc:h2:file:./data/mtb-formular`, user `sa`, empty password). Tests use an
in-memory database. On every start `src/main/resources/db/relax-optional-columns.sql` removes NOT NULL
constraints that databases created before MTB-106 still have (Hibernate's `ddl-auto=update` does not).
