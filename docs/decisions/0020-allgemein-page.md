# 0020 Allgemein: one scrollable page for the Tumorboard's general parts

Status: accepted (2026-12-18, MTB-127). Extends decision 0015 (episode of care as main input, one simple form per
part).

## Context

MTB-127: in the left navigation, Einwilligung, Vortherapie, Probe, ECOG and Diagnose are to move under
"Allgemein", and all contents of these data types are to be open and scrollable. The owner chose "one scrollable
page": clicking Allgemein opens one page with the Tumorboard's own fields and all entries of the five, expanded, one
below the other; the entries under Allgemein jump to their section on that page.

## Decision

- **Page** `/episodes/{pk}/allgemein`: section "Molekulares Tumorboard" (Anmeldedatum), then in the model's order
  Einwilligung, Diagnose, Vortherapie, ECOG, Probe (the order of the navigation since MTB-122). Section ids are the
  part slugs, `tumorboard` and `diagnose`.
- **Parts** are editable on the page with the same form as on their own page (fragment `episodes/parts ::
  partForm`), one form per part, each with its own Save. The form posts to the part's URL with `back=allgemein`;
  add, remove and validation errors show the Allgemein page again with the posted rows (other parts as stored); a
  save redirects to `/episodes/{pk}/allgemein#<slug>`. `back` is accepted only for the four Allgemein parts (400
  otherwise).
- **Diagnoses** are shown read-only with their whole content (fragment `mtb-diagnoses/detail :: content`, section
  ids prefixed `diagnosis-<pk>-`) and an Edit link to the diagnosis form; the diagnosis form is too large to repeat
  per diagnosis on one page.
- **Navigation**: "Allgemein" (the former "General") is a node with the five entries, open for the Tumorboard shown;
  each links to its section on the Allgemein page. Diagnose keeps its diagnoses with their form sections below it.
  The other parts (Molekular-Pathologie-Befund, NGS-Bericht, MTB-Beschluss, Follow-up) are unchanged.
- The part pages `/episodes/{pk}/parts/{slug}` and `/episodes/{pk}/edit` stay (direct links, other parts).

## Rejected alternatives

- Navigation only (expanded tree, separate pages): not what the owner chose.
- One form for all parts with a single Save: one invalid entry would block saving the others; errors would be far
  from where the user is.
- Editable diagnosis forms on the page: the diagnosis form has 11 sections with row actions; repeating it per
  diagnosis would make the page very long and the row actions ambiguous.

## Consequences

- Saving one part on the Allgemein page discards unsaved changes in the other parts' forms (each form is separate).
- The page grows with the number of entries; the navigation (sticky, own scrollbar) jumps within it.
