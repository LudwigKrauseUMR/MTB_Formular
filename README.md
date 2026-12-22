



# Third-Party Software

This project includes code from the following projects:

| Component          | Source                                                                                                | License    | Location                |
|--------------------|-------------------------------------------------------------------------------------------------------|------------|-------------------------|
| mtb64e-dto-library | https://github.com/pcvolkmer/mv64e-mtb-model/tree/main/java/src/main/java/dev/pcvolkmer/mv64e/model   | MIT        | libs/mtb64e-dto-library |

# MTB diagnosis form

A server-rendered (Spring MVC + Thymeleaf) web form to enter the fields of the MV64e DTOs
`Patient` and `MtbDiagnosis` (`libs/mtb64e-dto-library/src/main/java/dev/pcvolkmer/mv64e/model/`) and store them in H2.

The form and the detail page are one long page each: the patient on top, the diagnosis below. A
navigation on the left (sticky; above the form on narrow screens) links to the start of every section,
so there is no need to scroll through the whole page.

Run with `./mvnw spring-boot:run`, then open <http://localhost:8080/> (redirects to `/mtb-diagnoses`).
Test with `./mvnw test`: tests tagged `fhir` (FHIR mapping, export, validation) are left out unless the profile
`fhir-tests` is active: `./mvnw test -Pfhir-tests` runs all tests, `./mvnw test -Pfhir-tests -Dgroups=fhir` only the
FHIR tests (MTB-142, `docs/decisions/0031-fhir-tests-opt-in-profile.md`).

| URL                               | Method | Purpose                                    |
|-----------------------------------|--------|--------------------------------------------|
| `/patients`                       | GET    | Patients (start page, MTB-123)             |
| `/patients/new`, `/patients`      | GET, POST | New patient with its data (MTB-124)     |
| `/patients/{pk}/edit`, `/patients/{pk}` | GET, POST | Edit the patient's data (MTB-124) |
| `/patients/{pk}`                  | GET    | Patient data and its episodes of care      |
| `/episodes/new?patient={pk}`      | GET    | Further episode of a patient               |
| `/search?field={key}&q={text}`    | GET    | Search over all stored fields (MTB-123)    |
| `/episodes`                       | GET    | Molekulare Tumorboards = episodes of care (MTB-122, MTB-126) |
| `/episodes/new`, `/episodes`      | GET, POST | New episode                             |
| `/episodes/{pk}`                  | GET    | Redirects to its Allgemein page (MTB-128; no contents overview) |
| `/episodes/{pk}/edit`, `/episodes/{pk}` | GET, POST | Edit the episode (Anmeldedatum)   |
| `/episodes/{pk}/allgemein`        | GET    | Allgemein: Tumorboard fields, Einwilligung, Diagnosen, Vortherapie, ECOG, Probe on one page (MTB-127); diagnoses editable (MTB-128) |
| `/episodes/{pk}/fhir.xml`         | GET    | Download the Tumorboard's contents under Allgemein as FHIR R4 XML (MTB-128) |
| `/episodes/{pk}/validation`       | GET    | That export checked by the MII FHIR validator (MTB-128; 502 if not reachable) |
| `/episodes/{pk}/parts/{part}`     | GET, POST | Simple form of a first-degree part (`action=save`, `add`, `remove:i`) |
| `/mtb-diagnoses/new?episode={pk}` | GET    | New diagnosis within a Molekulares Tumorboard (the only way; without `episode`: 400) |
| `/mtb-diagnoses`                  | GET    | Overview of all diagnoses (no menu link since MTB-126) |
| `/mtb-diagnoses`                  | POST   | Create (`action=save`, needs `episodePk`) or add/remove a row |
| `/mtb-diagnoses/{pk}`             | GET    | Read-only detail page                      |
| `/mtb-diagnoses/{pk}/edit`        | GET    | Prefilled form                             |
| `/mtb-diagnoses/{pk}`             | POST   | Update (`action=save`) or add/remove a row |
| `/mtb-diagnoses/{pk}/delete`      | POST   | Delete                                     |
| `/mtb-diagnoses/{pk}/fhir.xml`    | GET    | Download diagnosis + patient as FHIR R4 XML |

Status codes: a successful save redirects (302), validation errors re-render the form with 400,
an unknown diagnosis gives 404.

FHIR export (MTB-109): "Export FHIR XML" on the detail page downloads `MTB-diagnosis-<diagnosis id>.xml`
(`application/fhir+xml`): a FHIR R4 `Bundle` of type `collection` with a `Patient` and a `Condition`,
built with HAPI FHIR (`MtbFhirMapper`, `MtbFhirExportService`). Plain R4 resources, no profile claimed,
not validated yet (see `docs/decisions/0007-hapi-fhir-r4-export.md`).

Local MII FHIR validator (MTB-120): what was changed in the local MII FHIR validator (localhost:8083) and how to
repeat it, including a script that rebuilds the locally patched MTB package, is in `fhir-validator/README.md`.

MII MTB data model (MTB-121): the database has one table per class of the MII MTB logical model
(`MII_MTB_LM_wo_cardinalities.svg`, 45 tables such as `mtb_episode_of_care`, `mtb_ngs_bericht`,
`mtb_beschluss_therapieplan`). They are empty and not used by the forms yet; existing data is kept. Tables,
columns and links: `docs/data-model/mii-mtb-tables.md`, rules: `docs/decisions/0014-tables-for-mii-mtb-logical-model.md`.

Episode of care (MTB-122): the start page `/episodes` lists MTB episodes of care (MII `MTB_EpisodeOfCare`), the
main input. The left navigation is a collapsible tree: the episode, its diagnoses (with the sections of the diagnosis
form) and the first-degree parts (Einwilligung, Vortherapie, ECOG, Probe, Molekular-Pathologie-Befund, NGS-Bericht,
MTB-Beschluss, Follow-up) with simple string forms; deeper model classes are listed without form. Every node of the tree
is collapsed when a page loads and opens one level at a time (MTB-141, `docs/decisions/0030-navigation-collapsed-one-level-at-a-time.md`). Diagnoses stored
before are linked to an episode of their patient at start-up. See `docs/decisions/0015-episode-of-care-main-input.md`.

Patients and search (MTB-123): the start page `/patients` lists patients, the top level of the GUI; a patient can
have several episodes of care, and the navigation tree starts at the patient. `/search` finds a value in any stored
field, picked from a dropdown (or all fields). See `docs/decisions/0016-patient-top-level-and-search.md`.

Patient form (MTB-124): the patient's data (MV64e `Patient`) is entered at the patient level (`/patients/new`,
`/patients/{pk}/edit`); the diagnosis form keeps only the patient ID. The patient page lists all diagnoses and episodes
of the patient. See `docs/decisions/0017-patient-form-at-patient-level.md`.

Patient dropdown and exported episode parts (MTB-125): in the diagnosis form the patient is picked from the stored
patients (new patients are entered under Patients). Einwilligung (SNOMED yes/no), ECOG (with the score 0–4, U) and
Probe (Tumorzellgehalt method and percent) have dropdowns and required fields, and are part of the FHIR export of the
episode's diagnoses with the MII profiles `mii-pr-mtb-consent-given`, `mii-pr-onko-allgemeiner-leistungszustand-ecog`,
`mii-pr-onko-specimen` and `mii-pr-mtb-tumorzellgehalt`. See
`docs/decisions/0018-patient-dropdown-and-exported-episode-parts.md`.

Molekulares Tumorboard (MTB-126): the GUI calls the episode of care (MII `MTB_EpisodeOfCare`) "Molekulares
Tumorboard"; the navigation on the left names each by its Anmeldedatum ("Molekulares Tumorboard 22.09.2026"). A
diagnosis is created only from within a Molekulares Tumorboard ("+ New diagnosis" in the tree or on its page) and
belongs to its patient: the diagnosis form has no patient field any more (this replaces the MTB-125 patient
dropdown). The top banner has no "Diagnoses" link. The Tumorzellgehalt field explains its unit: percent (0–100),
e.g. 70 for 70 % (not 0.7). See `docs/decisions/0019-diagnosis-within-molekulares-tumorboard.md`.

Allgemein (MTB-127): in the navigation, Einwilligung, Diagnose, Vortherapie, ECOG and Probe are under "Allgemein"
of each Molekulares Tumorboard. "Allgemein" (`/episodes/{pk}/allgemein`) is one scrollable page with all their
contents open, one below the other: the Tumorboard's own fields, the entries of Einwilligung, Vortherapie, ECOG and
Probe (editable, each with its own Save; actions return to the section), and every diagnosis read-only with an Edit
link. The entries under Allgemein jump to their section. See
`docs/decisions/0020-allgemein-page.md`.

Allgemein, MTB-128: every diagnosis is open for editing on the Allgemein page (its full form; Save, section saves and
add/remove return to it there). Clicking the Molekulares Tumorboard in the navigation opens Allgemein; the contents
overview is gone. "Export FHIR XML" and "Validate FHIR (MII)" on the Allgemein page export or validate the
Tumorboard's contents under Allgemein that have a FHIR mapping: patient, diagnoses (with Tumorausbreitung and WHO
grade), Einwilligung, ECOG and Probe. Vortherapie has no FHIR mapping yet. See
`docs/decisions/0021-allgemein-editable-diagnoses-and-tumorboard-export.md`.

NGS-Bericht (MTB-129, MTB-131, MTB-135): below the form of the NGS-Berichte, every stored one has its own forms, grouped
like the MII MTB model: **NGS-Metadaten** (Art der Sequenzierung, Erstellungsdatum, Referenzgenom, Fragmentierung, Pipeline,
with one Sequenzierkit, Library-Präparationskit and Sequenziergerät each (MTB-137) and NGS-QC) and **Komplexe Biomarker** (TMB, HRD-Score,
BRCAness, MSI), RNA-Seq, and **Strukturelle Veränderungen** (MTB-136: Ploidie, DNA-Fusion and RNA-Fusion with their 5' and 3'
partner, Copy-Number-Variante with position range and affected genes). Value sets are dropdowns; the navigation has the
same groups, and with several NGS-Berichte one subtree per report (MTB-141: without sub-levels below the fusions and Einfache Variante). **Einfache Variante** (MTB-139) has its own entries with Gen and Positionsbereich boxes and a Save per entry; an RNA-Seq entry with the same Varianten-ID refers to it in the FHIR export. NGS-Berichte are in the FHIR export and validation of the diagnosis
and the Molekulares Tumorboard (kits and sequencer as Device), with the "Export FHIR XML" and "Validate FHIR (MII)" buttons
on the page. Texts entered before become the Bemerkung of their part. See decisions 0022, 0023 and 0024 in
`docs/decisions/` (MTB-136: 0025, MTB-139: 0028, MTB-140: 0029).

Tumorausbreitung (MTB-110): the diagnosis form has a "Tumorausbreitung" section for the time points
"Erstdiagnose" and "MTB" (date + SNOMED value). It follows the MII Kerndatensatzmodul Molekulares
Tumorboard **2026.0.1** (profile `mii-pr-mtb-tumorausbreitung`). These DTOs are our own, in
`src/main/java/de/example/notes/mtbdiagnosis/dto/mii/`, not part of the MV64e library. The FHIR export
adds one `Observation` per time point, referenced from `Condition.stage`
(see `docs/decisions/0008-own-mii-dtos-tumorausbreitung.md`).

WHO grade ZNS (MTB-111): a "WHO grade ZNS" section (WHO grade I–IV of a central nervous system tumor,
SNOMED CT) follows the same pattern. It uses profile `mii-pr-mtb-who-grad-tumor-zns` of release 2026.0.1,
our own DTOs in `dto/mii/`, and a column on `mtb_diagnosis`. The FHIR export adds an `Observation`,
referenced from the `Condition.stage` slice `WHOGradZNS`.

Value suggestions (MTB-112): fields with a known value set offer it in two ways.
- The browser's input suggestions (`<datalist>`).
- A "Pick…" dropdown next to the field, which copies the chosen value into it (`static/js/value-picker.js`).

The field stays free text and any value is accepted. The lists are:
- the UICC TNM T/N/M categories and grading G for the code fields;
- the MII value sets for Tumorausbreitung and WHO grade ZNS, which are stored as entered (SNOMED CT code).

The MV64e fixed code lists (gender, vital status, staging method and others) stay dropdowns.
See `docs/decisions/0009-value-suggestions-free-text.md`.

Patient (MTB-108): ID, gender, birth date, vital status, date of death, age and unit, health
insurance type and ID (IK number), municipality code, managing site. A patient is stored once per
patient ID (table `mtb_patient`) and shared by all diagnoses with that patient ID; saving a diagnosis
saves its patient, and a patient no diagnosis refers to any more is deleted (see
`docs/decisions/0006-patient-with-diagnosis-form.md`).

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
The form is bound to `PatientDiagnosisForm` (web layer), which holds the MV64e DTOs `Patient` and
`MtbDiagnosis` themselves (inputs `patient.*` and `diagnosis.*`); their
jakarta.validation constraints are declared in
`src/main/resources/META-INF/validation/mv64e-mtb-diagnosis.xml`, because the vendored classes in
`libs/` stay unchanged (see `docs/decisions/0004-mv64e-dtos-as-form-objects.md`). Entities never
reach the controller.

Data is kept in the file database `./data/mtb-formular.mv.db` (ignored by git); the H2 console is at
`/h2-console` (JDBC URL `jdbc:h2:file:./data/mtb-formular`, user `sa`, empty password). Tests use an
in-memory database. On every start `src/main/resources/db/relax-optional-columns.sql` removes NOT NULL
constraints that databases created before MTB-106 still have (Hibernate's `ddl-auto=update` does not).
