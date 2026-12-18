# 0021 Allgemein: editable diagnoses, no contents overview, FHIR export of the Tumorboard

Status: accepted (2026-12-18, MTB-128). Amends decision 0020 (diagnoses on the Allgemein page were read-only).

## Context

MTB-128: diagnoses are also to be open for editing on the Allgemein page; clicking the Molekulares Tumorboard in the
navigation is not to show the contents overview any more; the Allgemein page gets FHIR export and validation
buttons covering its contents (Diagnose, Einwilligung, Vortherapie, ECOG, Probe) "for the content so far available".
The owner added during the ticket: export what is below Allgemein in the navigation, not the whole possible data
content of the Tumorboard.

## Decision

- **Diagnoses editable on Allgemein.** The diagnosis form is a fragment `mtb-diagnoses/form :: diagnosisForm(formName,
  pk, idPrefix, back)`, used by the diagnosis' own page and, once per diagnosis, by the Allgemein page (model
  attribute `diagnosisForm_<pk>`, section ids `diagnosis-<pk>-<section>`, `back=allgemein`). The form posts to
  `/mtb-diagnoses/{pk}` as before. With `back=allgemein`, row actions and validation errors show the Allgemein page
  again with the posted diagnosis (everything else as stored); Save and section saves redirect to
  `/episodes/{ep}/allgemein#diagnosis-<pk>-<section>` with the "Saved." mark only in that diagnosis. The diagnosis
  form's editors (dates, MV64e codes) are shared (`MtbDiagnosisController.registerEditors`) so the page prints values
  as the form does. The page model is assembled in one place, `AllgemeinPage`, used by both controllers.
- **No contents overview.** `GET /episodes/{pk}` redirects to `/episodes/{pk}/allgemein` (404 for an unknown one);
  the tree's Tumorboard link points there; `episodes/detail.html` is removed. Creating or editing a Tumorboard
  returns to Allgemein.
- **Tumorboard FHIR export and validation.** `GET /episodes/{pk}/fhir.xml` (`MTB-tumorboard-<pk>.xml`) and
  `GET /episodes/{pk}/validation` (502 when the validator is not reachable). The collection Bundle holds the patient
  once, every diagnosis of the Tumorboard (Condition with Tumorausbreitung and WHO grade Observations) and the
  Einwilligung, ECOG and Probe entries once — the same resources and ids as the diagnosis export. The validation page
  is shared with the diagnosis validation.
- **Vortherapie is not exported**: it has no FHIR mapping yet; the Allgemein page says so.

## Rejected alternatives

- A separate edit page per diagnosis reached from Allgemein (as in MTB-127): the spec asks for the diagnoses to be
  open for editing on the page.
- Exporting all parts of the Tumorboard (Befunde, NGS, Beschluss, Follow-up): outside what the owner asked for and
  they have no FHIR mapping.
- Keeping the overview page at `/episodes/{pk}` and only changing the link: the overview would remain reachable from
  the list pages; a redirect keeps existing links working.

## Consequences

- With several diagnoses the Allgemein page gets long; every diagnosis has its own Save.
- Unsaved changes in one form are lost when another form on the page is saved (each form is posted on its own).
