# 0028 Structured Einfache_Variante; RNA_Seq keeps the HL7 profile and refers to its variant

Status: accepted (2026-12-22, MTB-139). Extends decisions 0023 and 0025.

## Context

Issue #77: Einfache_Variante becomes a structured, repeatable part of the NGS-Bericht with all attributes of the logical
model and of the FHIR profile `mii-pr-mtb-einfache-variante` (MII MTB 2026.0.1); RNA_Seq is checked against the running
validator. The owner decided in the session that the validator may be called for the RNA_Seq check only (the issue has
no "FHIR-Export: yes" line).

## Decision

- The profile name of the issue is correct (`StructureDefinition-mii-pr-mtb-einfache-variante.json`, base
  `modul-molgen/variante`). Its MTB slices give the fields: chromosome-identifier (48000-4, required LOINC LL2938-0:
  dropdown), gene-studied (48018-6), representative-transcript-ref-seq (51958-7), dna-region (47999-8), exact-start-end
  (81254-5), representative-coding-hgvs (48004-6) and representative-protein-hgvs (48005-3) with
  `http://varnomen.hgvs.org`, ref-allele (69547-8), alt-allele (69551-0), sample-allelic-frequency (81258-6, %),
  allelic-read-depth (82121-5), variation-code (81252-9: dbSNP `http://www.ncbi.nlm.nih.gov/projects/SNP`, COSMIC).
  Code systems follow the package example `Observation-MII-EXA-MTB-Einfache-Variante`; method LA26398-0 "Sequencing".
- The model's Gen (Gen_Kodierung: HGNC_ID, Symbol, ENSEMBL_ID, Name_Gen) and Positionsbereich (Start, Ende) are stored in
  `mtb_gen_kodierung` and `mtb_positionsbereich`, one row each and only with values, and shown as boxes in each entry.
- The model's Interpretation (Zeichenkette) is `Observation.interpretation.text`; the profile binds
  `observation-interpretation` (high/low/positive…), which does not fit a clinical significance, so it has suggestions
  ("pathogen", "unklare Signifikanz (VUS)", …), no dropdown (approach of decision 0023).
- The transcript slice binds the "value set" `http://ensembl.org`, which is a code system URL, not a value set; we follow
  the package example (RefSeq) and code Ensembl transcripts with the Ensembl system.
- Entries with only a Bemerkung (e.g. the simple text of MTB-129, moved at start-up) are notes of "NGS-Ergebnisse", as
  for fusions and CNVs (0025). "NGS-Ergebnisse" is now also exported when it only has notes.
- RNA_Seq: `mii-pr-mtb-rna-seq` is still not usable. Validated on 2026-12-22, a minimal RNA-Seq resource with only gene
  and Ensembl ID gets 15 errors, two for each of the six slices without a code ("Slicing cannot be evaluated: Could not
  match discriminator (code)"). RNA_Seq keeps the HL7 `variant` profile. Its Varianten-ID refers to the Einfache_Variante
  of the same NGS-Bericht with that ID through `derivedFrom`; otherwise it stays an identifier only.
- Einfache_Variante is saved per entry (its own Save button, the form is saved as a whole).

## Rejected alternatives

- Parsing gene, HGVS or position from the old simple text: the issue forbids it; the text becomes the Bemerkung.
- A coded interpretation from `observation-interpretation`: its codes do not describe the significance of a variant.
- The MII RNA-Seq profile with text-coded components: every component fails the slicing.

## Consequences

- The NGS-Bericht form has no text field any more; `mtb_ngs_bericht.einfache_variante` is unused after the start-up move.
- The FHIR output of Einfache_Variante was not checked against the validator in this ticket (owner decision); the
  terminology server lacks HGNC, Ensembl, RefSeq and COSMIC (MTB-136), so those codings are expected to give errors.
