# MTB-107 — MTB-107 FHIR MII MTB XML export of a single entry

The tables between `comforge:observed` markers are generated from the recorded
observations of the candidate commit. Do not edit them: change the code, verify again and
regenerate. Everything else is the author's narrative and is not verified by any tool.

## Provenance

<!-- comforge:observed provenance aee2046db993fbb79c5715408bdfb34c499aad1c234c620aed53e6ccec67eaff -->
| | |
|---|---|
| Repository | `LudwigKrauseUMR/MTB_Formular` |
| Ticket | `MTB-107` |
| Issue | #12 |
| Specification digest | `a0e1bd0547ebf0e6ea3f31d6d82b878b26632b4ceb706aaba8bae72626ca855c` (verified) |
| Base commit | `1cdf3e2b51be0726e664b09c49030b8d8baaf047` |
| Candidate commit | `286409e927f23ee022b8c1b1e46eb833b7149523` |
| Candidate tree | `91d2ae1528b9f4a3622d8d272e17759a7c33d684` |
| Validation | PASS at 2026-12-08T13:14:14.415Z |
<!-- /comforge:observed provenance -->

## Changed behavior

**What was built.** A stored diagnosis can now be downloaded as a FHIR XML file. The detail page
(`/mtb-diagnoses/{pk}`) has an **Export FHIR XML** button. It calls `GET /mtb-diagnoses/{pk}/fhir.xml`,
which answers with one FHIR R4 `Condition` as `Condition-<diagnosis id>.xml`
(`Content-Type: application/fhir+xml;charset=UTF-8`, `Content-Disposition: attachment`). The resource
claims, and is built to conform to, the profile the specification names:
`https://www.medizininformatik-initiative.de/fhir/ext/modul-mtb/StructureDefinition/mii-pr-mtb-diagnose-primaertumor|2027.0.0-ballot.1`
(read from `/home/onkostar_user/MTB_Formular/data/package/StructureDefinition-mii-pr-mtb-diagnose-primaertumor.json`,
snapshot included). The output was compared with the IG example `Condition-mii-exa-mtb-kim-diagnose.json`.

The profile requires data that the form leaves optional (MTB-106 made everything except the patient ID
optional). A diagnosis without a recorded-on date, without an ICD-10-GM code, or without the
ICD-10-GM year version (`code.coding:icd10-gm.version` is 1..1, a four-digit year) is not exported:
the detail page shows "FHIR XML export needs: …" instead of the button, and the endpoint answers
**422** with a plain-text list. An unknown diagnosis gives 404.

**Mapping (MV64e diagnosis → Condition), in FHIR element order:**

| MV64e / form | FHIR element | Profile element |
|---|---|---|
| diagnosis ID (UUID) | `id` | |
| (fixed) | `meta.profile` | profile URL with version |
| code, version, patient, date | `text` (generated narrative) | FHIR dom-6 |
| recorded on | `extension[condition-assertedDate].valueDateTime` | `extension:Feststellungsdatum` (1..1) |
| (fixed) SNOMED 55342001 "Neoplastic disease" | `category` | `category:onkologie` (1..1) |
| diagnosis code + version + display | `code.coding` (system `http://fhir.de/CodeSystem/bfarm/icd-10-gm`) | `code.coding:icd10-gm` |
| topography (ICD-O-3-T) | `bodySite.coding` (system `http://terminology.hl7.org/CodeSystem/icd-o-3`) | `bodySite.coding:icd-o-3` |
| patient ID, display | `subject.reference` = `Patient/<id>` (or `subject.identifier` when the ID is not a valid FHIR id) | `subject` (1..1) |
| recorded on | `recordedDate` | `recordedDate` (1..1) |
| notes | `note.text` | `note` |

The form stores ICD-O-3 as `urn:oid:2.16.840.1.113883.6.43.1`. The profile's slice discriminates on
`http://terminology.hl7.org/CodeSystem/icd-o-3`, so the exporter writes that URL. Dates are written
as FHIR `date` values (`yyyy-MM-dd`) in the JVM default time zone, the same zone used everywhere
else (decision 0004).

**Design decisions** (recorded in `docs/decisions/0006-fhir-xml-export-condition.md`):
- The export is one `Condition`, not a Bundle. The specification names the primary-tumour profile for
  the diagnosis data. In the MII model the remaining MV64e parts live in other resources (see Limitations).
- XML is written with the JDK (DOM + Transformer, secure processing on), so there is **no new
  dependency**. HAPI FHIR was rejected for now: it is a large dependency tree to write one resource,
  and its compatibility with Spring Boot 4 is unchecked. It is the natural choice once validation or
  more resources are needed.
- An incomplete diagnosis is refused rather than exported, because a file that claims a profile it
  violates is worse than no file. A missing ICD-10-GM version is not guessed from the date.

**Code:**
- `service/MtbDiagnosisFhirExporter`: the mapping (`toXml`), the check for missing data
  (`missingFields`) and the file name.
- `service/MtbDiagnosisService.exportFhirXml` / `missingForFhirExport`, `FhirXmlExport` (record),
  `MtbDiagnosisNotExportableException`.
- `web/MtbDiagnosisController`: the `GET /{pk}/fhir.xml` endpoint and a 422 handler. The detail page
  gets `fhirExportMissing`.
- `templates/mtb-diagnoses/detail.html`: the button, or the missing-data hint. README gets the
  endpoint and a short section.

**Specification → tests:**
- Exporting a single database entry: `MtbDiagnosisWebFlowTest.exportStoredDiagnosisAsFhirXml`. It
  goes through the form, H2 and the download. It gets 422 without a version, then saves a version
  and downloads the file.
- FHIR MII MTB XML (primary-tumour profile): `MtbDiagnosisFhirExporterTest`. Its tests are
  `fullDiagnosisBecomesProfiledCondition` (every mapped element via XPath),
  `elementsFollowFhirConditionOrder`, `optionalPartsAreLeftOut`,
  `patientIdThatIsNoFhirIdBecomesIdentifier`, `specialCharactersAreEscaped`,
  `missingRequiredDataIsReported` and `fileNameUsesDiagnosisId`.
- Into an XML file (download, status codes): `MtbDiagnosisControllerTest` covers
  `fhirExportDownloadsXmlFile`, `fhirExportOfIncompleteDiagnosisReturns422`,
  `fhirExportOfUnknownDiagnosisReturns404`, `showOffersFhirExportWhenComplete` and
  `showExplainsWhyFhirExportIsUnavailable`.

## Validation

<!-- comforge:observed gates aee2046db993fbb79c5715408bdfb34c499aad1c234c620aed53e6ccec67eaff -->
| Gate | Status | Detail |
|---|---|---|
| `build-and-test` | **PASS** |  |
| `hygiene` | **PASS** |  |
| `security` | **PASS** |  |
<!-- /comforge:observed gates -->

## Not run, skipped, failed or unavailable

<!-- comforge:observed not-passed aee2046db993fbb79c5715408bdfb34c499aad1c234c620aed53e6ccec67eaff -->
Every recorded gate passed. Gates that were never recorded are not listed anywhere: a gate absent from the table above was not observed.
<!-- /comforge:observed not-passed -->

## Changed files

<!-- comforge:observed changed aee2046db993fbb79c5715408bdfb34c499aad1c234c620aed53e6ccec67eaff -->
11 file(s) changed, +671 −2.

| Path | Change | + | − |
|---|---|---|---|
| `README.md` | modified | 8 | 0 |
| `docs/decisions/0006-fhir-xml-export-condition.md` | added | 48 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/FhirXmlExport.java` | added | 5 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MtbDiagnosisFhirExporter.java` | added | 258 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MtbDiagnosisNotExportableException.java` | added | 18 | 0 |
| `src/main/java/de/example/notes/mtbdiagnosis/service/MtbDiagnosisService.java` | modified | 21 | 1 |
| `src/main/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisController.java` | modified | 33 | 1 |
| `src/main/resources/templates/mtb-diagnoses/detail.html` | modified | 6 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/service/MtbDiagnosisFhirExporterTest.java` | added | 186 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisControllerTest.java` | modified | 57 | 0 |
| `src/test/java/de/example/notes/mtbdiagnosis/web/MtbDiagnosisWebFlowTest.java` | modified | 31 | 0 |
<!-- /comforge:observed changed -->

## Limitations

- **Only the Condition is exported.** These MV64e fields are not in the file, because the MII MTB
  model keeps them outside the Condition:
  - guideline treatment status: an extension of the `ClinicalImpression` Behandlungsepisode
    (`mii-ex-mtb-leitlinienbehandlung-status`, context ClinicalImpression);
  - grading, staging/TNM and histology: separate resources referenced via `Condition.stage.assessment`,
    profiled in the MII oncology module, which is not part of the provided package;
  - diagnosis type history and germline codes: no element for them on this profile.
  - The profile's `stage` slices (WHO grade ZNS, OncoTree, stage at diagnosis, MTB date) and the
    must-support elements `clinicalStatus` / `verificationStatus` stay empty because the form has no
    data for them.
- **No FHIR validator in the build.** Conformance is checked structurally by tests (XPath, element
  order, required slices). The output was not run through the HL7 validator or the package's
  schematron (`xml/*.sch` needs an XSLT 2 processor), and it was not checked against the FHIR XSD,
  which is not in the provided folder.
- The ICD-10-GM code is written with the ICD-10-GM system. A stored diagnosis code with a different
  system is refused, not converted. Membership in the oncology value set
  (`onko-icd-meldepflicht`, a warning-level invariant) is not checked.
- `recordedOn` is used both for `recordedDate` and for the Feststellungsdatum (`assertedDate`). The
  form has only this one date.
- The XML declaration and the root element are on the same line (a quirk of the JDK's serializer). It
  is valid XML.
- Diagnoses entered before this ticket usually have no ICD-10-GM version. They need an edit before
  they can be exported.

## Suggested next steps

- Run the output through the HL7 FHIR validator with the MII MTB package (CI step or a test with HAPI's
  validator) to confirm profile conformance beyond the structural tests.
- Decide whether the export should become a transaction Bundle with Patient, the Behandlungsepisode
  (guideline status), and Observations for grading/staging. This needs the MII oncology package.
- Consider making the ICD-10-GM version prefilled (e.g. current year) or required in the form, so
  more entries are exportable.
- Optional: inputs for `clinicalStatus`, `verificationStatus` and Diagnosesicherung (oBDS), which the
  profile marks must-support.
