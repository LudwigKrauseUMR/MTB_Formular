# MTB-121 — MTB-121 Database tables for the whole Molekulares Tumorboard model

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance 6e4d38c2232aa3120dd34ee33090b2d690a3394934886d66ee278d49452d5e78 -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-121` |
| Issue | #41 |
| Specification digest | `468fec64989716a222b8bec691cd8f59325220f90999bde2f5913d43f988eefe` (verified) |
| Base commit | `7b78b7cc8094a1bbad9f16674389ca5c85d996e9` |
| Candidate commit | `520a7c0d7ee9cb0fd106aaf455d29bdf117890e9` |
| Candidate tree | `4fd8d8400f96bc08c854a194354c02bbdc7cf916` |
| Validation | PASS at 2026-12-17T14:44:57.629Z |
<!-- /comforge:observed provenance -->

## Changed behavior

The database now has a table for every class of the MII MTB logical model (`MII_MTB_LM_wo_cardinalities.svg`):
45 new tables, from `mtb_episode_of_care` over the molecular pathology, NGS report, MTB decision and follow-up
parts down to `mtb_antwort_kostenuebernahme`. `Diagnose` is the existing `mtb_diagnosis`, which gains a nullable
`episode_of_care_pk`. All new columns are empty and optional; the forms, the FHIR export and the sample cases are
unchanged. Tables, columns and links: `docs/data-model/mii-mtb-tables.md`; rules: decision 0014.

### How it was built

- The model's PlantUML source is embedded in the SVG; decoding it gave the exact attributes and the aggregations
  (`o--`). The 45 entities in `domain/tumorboard/` were generated from that list (same shape for every class:
  `pk`, nullable `@ManyToOne` link to the owner, one field per attribute, getters and setters).
- Hibernate (`ddl-auto=update`, as so far) creates the tables and the new column on the next start.

### Design decisions and rejected alternatives

See `docs/decisions/0014-tables-for-mii-mtb-logical-model.md`: aggregation = nullable link from the part to the
owner (fits any cardinality); codes as code/display/system/version columns like the existing ones; links not
drawn in the model (episode → patient, follow-up → episode, NGS_Metadaten → Probe); typo corrections in column
names; `Fusion_Partner_Gen` stored as text. Rejected: SQL migration script, owner-side keys, join tables, a
separate feature package (cycle with `MtbDiagnosis`).

### Specification to result

| Specification | Result | Check |
|---|---|---|
| tables for the whole Molekulares Tumorboard as in the diagram | 45 entities/tables + `mtb_diagnosis` | `TumorboardSchemaTest.everyModelClassHasAnEmptyTable` |
| expand existing tables | `mtb_diagnosis.episode_of_care_pk` | `TumorboardSchemaTest.everyNewColumnIsOptional`, `aggregationsAreStoredAsLinksToTheOwner` |
| keep examples in | no data change on upgrade | copy of the real `data/mtb-formular.mv.db` started with this version: 10 → 55 tables; all 10 existing tables row-for-row identical before and after (mtb_diagnosis on its original columns; `episode_of_care_pk` null in all 5 rows); the 4 sample cases still listed. `SampleDataTest` unchanged and passing |
| new fields left empty | nothing writes them | all 45 tables empty after start; every new column nullable |

Full test suite: 146 tests, 0 failures.

### FHIR export example

`docs/fhir-examples/MTB-121-fhir-export.xml`, validated against the local MII validator:
`docs/fhir-examples/MTB-121-fhir-validation.xml`, **1 error, 15 warnings, 6 information**, the same as MTB-120 (this
ticket does not change the export). Error: NCIt code system URL fixed by the MII MTB profile on `Condition.stage`
(not fixable here). Warnings: SNOMED CT version of `category`, `condition-category` binding, `dom-6` narrative,
observations without performer/effective[x], multiple matching Patient profiles.

## Validation

<!-- comforge:observed gates 6e4d38c2232aa3120dd34ee33090b2d690a3394934886d66ee278d49452d5e78 -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed 6e4d38c2232aa3120dd34ee33090b2d690a3394934886d66ee278d49452d5e78 -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed 6e4d38c2232aa3120dd34ee33090b2d690a3394934886d66ee278d49452d5e78 -->
52 file(s) changed, +4558 −0.

| Path | Change | + | − |
|---|---|---|---|
| `README.md` | modified | 5 | 0 |
| `docs/data-model/mii-mtb-tables.md` | added | 224 | 0 |
| `docs/decisions/0014-tables-for-mii-mtb-logical-model.md` | added | 56 | 0 |
| `docs/fhir-examples/MTB-121-fhir-export.xml` | added | 313 | 0 |
| `docs/fhir-examples/MTB-121-fhir-validation.xml` | added | 1 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/MtbDiagnosis.java` | modified | 20 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/AntragKostenuebernahme.java` | added | 100 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/AntwortKostenuebernahme.java` | added | 105 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/BeschlussTherapieplan.java` | added | 78 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/Brcaness.java` | added | 66 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/CopyNumberVariante.java` | added | 150 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/DnaFusion.java` | added | 88 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/DnaFusionPartner.java` | added | 76 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/Ecog.java` | added | 54 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/EinfacheVariante.java` | added | 52 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/Einwilligung.java` | added | 62 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/EpisodeOfCare.java` | added | 56 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/EvidenzLevel.java` | added | 74 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/Followup.java` | added | 110 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/GenKodierung.java` | added | 101 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/HistologieReevaluationAuftrag.java` | added | 52 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/HrdScore.java` | added | 66 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/HumangenetischeBeratungAuftrag.java` | added | 52 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/IhcBefund.java` | added | 78 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/IhcErgebnis.java` | added | 153 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/IshBefund.java` | added | 91 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/IshErgebnis.java` | added | 74 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/LibraryPraeparationskit.java` | added | 64 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/MolekularPathologieBefund.java` | added | 62 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/Msi.java` | added | 66 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/MsiMmrErgebnis.java` | added | 74 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/NgsBericht.java` | added | 54 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/NgsMetadaten.java` | added | 125 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/NgsQc.java` | added | 78 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/Ploidie.java` | added | 52 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/Positionsbereich.java` | added | 77 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/Probe.java` | added | 76 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/ProteinBefund.java` | added | 62 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/Publikation.java` | added | 64 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/RebiopsieAuftrag.java` | added | 52 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/ResponseBefund.java` | added | 93 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/RnaFusion.java` | added | 112 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/RnaFusionPartner.java` | added | 110 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/RnaSeq.java` | added | 162 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/Sequenziergeraet.java` | added | 64 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/Sequenzierkit.java` | added | 64 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/StudienEinschlussEmpfehlung.java` | added | 88 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/SystemischeTherapie.java` | added | 158 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/TherapieEmpfehlung.java` | added | 98 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/Tmb.java` | added | 66 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/Vortherapie.java` | added | 141 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/domain/tumorboard/TumorboardSchemaTest.java` | added | 139 | 0 |
<!-- /comforge:observed changed -->

## Limitations

- Tables only: no forms, DTOs, FHIR mapping or validation for the new classes; nothing reads or writes them yet.
- The model has no cardinalities: every part can occur any number of times per owner. If cardinalities follow,
  single-valued parts could move into their owner's table.
- Interpretations of the model (decision 0014): episode → patient and follow-up → episode links are not drawn in
  the model; typos corrected in column names; `Fusion_Partner_Gen` text instead of Zähler; `ECOG` has only `Datum`
  in the model, so there is no ECOG value column.
- `MII_MTB_LM_wo_cardinalities.svg` lives in the repository root (owner upload), not under `docs/`.

## Suggested next steps

- Forms and detail pages for the new classes, starting with the episode of care, Vortherapie and ECOG.
- Map them to the MII MTB profiles in the FHIR export and validate them.
- Ask MII for the ECOG value attribute and the cardinalities.
