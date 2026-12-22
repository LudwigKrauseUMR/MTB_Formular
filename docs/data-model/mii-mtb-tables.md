# Tables of the MII MTB logical model (MTB-121)

Source: `MII_MTB_LM_wo_cardinalities.svg` in the repository root (PlantUML; the source is embedded in the file).
Every class of the model has one table (entities in
`src/main/java/de/example/notes/mtbdiagnosis/domain/tumorboard/`), except `Diagnose`, which is the existing
table `mtb_diagnosis` (its model attributes Leitlinienbehandlung_Status, WHO_Grad_ZNS and Tumorausbreitung ED/MTB
are already columns there). See `docs/decisions/0014-tables-for-mii-mtb-logical-model.md` for the rules.

## Links (aggregations `o--` of the model)

The part's table holds a nullable column `<owner>_pk` pointing to the owner's table.

| Owner | Parts |
|---|---|
| `mtb_patient` | `mtb_episode_of_care` (not in the model: an episode belongs to a patient) |
| `mtb_episode_of_care` | `mtb_einwilligung`, `mtb_diagnosis` (new column), `mtb_vortherapie`, `mtb_ecog`, `mtb_probe`, `mtb_molekular_pathologie_befund`, `mtb_ngs_bericht`, `mtb_beschluss_therapieplan`, `mtb_followup` (no owner in the model, see decision 0014) |
| `mtb_molekular_pathologie_befund` | `mtb_ihc_befund`, `mtb_ish_befund` |
| `mtb_ihc_befund` → `mtb_protein_befund` → `mtb_ihc_ergebnis` → `mtb_msi_mmr_ergebnis` | |
| `mtb_ish_befund` | `mtb_ish_ergebnis` |
| `mtb_ngs_bericht` | `mtb_ngs_qc`, `mtb_ngs_metadaten`, `mtb_tmb`, `mtb_hrd_score`, `mtb_brcaness`, `mtb_msi`, `mtb_einfache_variante`, `mtb_rna_seq`, `mtb_rna_fusion`, `mtb_dna_fusion`, `mtb_ploidie`, `mtb_copy_number_variante` |
| `mtb_ngs_metadaten` | `mtb_sequenzierkit`, `mtb_library_praeparationskit`, `mtb_sequenziergeraet`; reference `probe_pk` → `mtb_probe` (attribute NGS_Metadaten.Probe) |
| `mtb_einfache_variante`, `mtb_copy_number_variante` | `mtb_gen_kodierung`, `mtb_positionsbereich` (one nullable column per owner) |
| `mtb_rna_fusion` / `mtb_dna_fusion` | `mtb_rna_fusion_partner` / `mtb_dna_fusion_partner` |
| `mtb_beschluss_therapieplan` | `mtb_therapie_empfehlung`, `mtb_rebiopsie_auftrag`, `mtb_humangenetische_beratung_auftrag`, `mtb_histologie_reevaluation_auftrag` |
| `mtb_therapie_empfehlung` | `mtb_evidenz_level` (→ `mtb_publikation`), `mtb_studien_einschluss_empfehlung` |
| `mtb_followup` | `mtb_systemische_therapie` (→ `mtb_response_befund`), `mtb_antrag_kostenuebernahme`, `mtb_antwort_kostenuebernahme` |

## Columns

Every table also has `pk` (BIGINT, generated). A model attribute of type Kode is stored in four columns
`<name>_code`, `<name>_display`, `<name>_system`, `<name>_version`, like the existing codes (e.g. `icd10_*`).

| Table | Column | Model class | Model attribute | Model type | SQL type |
|---|---|---|---|---|---|
| `mtb_episode_of_care` | `anmeldedatum` | MTB_EpisodeOfCare | Anmeldedatum | Datum | DATE |
| `mtb_episode_of_care` | `patient_pk` | MTB_EpisodeOfCare | (aggregation) |  | BIGINT FK |
| `mtb_einwilligung` | `status_{code,display,system,version}` | MTB_Einwilligung | Status | Kode | 4 × VARCHAR(255) |
| `mtb_einwilligung` | `episode_of_care_pk` | MTB_Einwilligung | (aggregation) |  | BIGINT FK |
| `mtb_vortherapie` | `zulassungsstatus_{code,display,system,version}` | Vortherapie | Zulassungsstatus | Kode | 4 × VARCHAR(255) |
| `mtb_vortherapie` | `therapielinie` | Vortherapie | Therapielinie | Zähler | BIGINT |
| `mtb_vortherapie` | `startdatum` | Vortherapie | Startdatum | Datum | DATE |
| `mtb_vortherapie` | `enddatum` | Vortherapie | Enddatum | Datum | DATE |
| `mtb_vortherapie` | `wirkstoffe` | Vortherapie | Wirkstoffe | Zeichenkette | VARCHAR(255) |
| `mtb_vortherapie` | `systemische_therapie_ende_grund_{code,display,system,version}` | Vortherapie | Systematische_Therapie_Ende_Grund | Kode | 4 × VARCHAR(255) |
| `mtb_vortherapie` | `typ_kategorie` | Vortherapie | Typ_Kategorie | Zeichenkette | VARCHAR(255) |
| `mtb_vortherapie` | `episode_of_care_pk` | Vortherapie | (aggregation) |  | BIGINT FK |
| `mtb_ecog` | `datum` | ECOG | Datum | Datum | DATE |
| `mtb_ecog` | `episode_of_care_pk` | ECOG | (aggregation) |  | BIGINT FK |
| `mtb_probe` | `tumorzellgehalt_methode_{code,display,system,version}` | Probe | Tumorzellgehalt_Methode | Kode | 4 × VARCHAR(255) |
| `mtb_probe` | `tumorzellgehalt_wert` | Probe | Tumorzellgehalt_Wert | Dezimalzahl | NUMERIC(19,6) |
| `mtb_probe` | `episode_of_care_pk` | Probe | (aggregation) |  | BIGINT FK |
| `mtb_molekular_pathologie_befund` | `art_diagnostik_{code,display,system,version}` | Molekular_Pathologie_Befund | Art_Diagnostik | Kode | 4 × VARCHAR(255) |
| `mtb_molekular_pathologie_befund` | `episode_of_care_pk` | Molekular_Pathologie_Befund | (aggregation) |  | BIGINT FK |
| `mtb_ihc_befund` | `erstellungsdatum` | IHC_Befund | Erstellungsdatum | Datum | DATE |
| `mtb_ihc_befund` | `block_material_nr` | IHC_Befund | Block_Material_Nr | Zeichenkette | VARCHAR(255) |
| `mtb_ihc_befund` | `klon` | IHC_Befund | Klon | Zeichenkette | VARCHAR(255) |
| `mtb_ihc_befund` | `molekular_pathologie_befund_pk` | IHC_Befund | (aggregation) |  | BIGINT FK |
| `mtb_protein_befund` | `protein_{code,display,system,version}` | Protein_Befunde | Protein | Kode | 4 × VARCHAR(255) |
| `mtb_protein_befund` | `ihc_befund_pk` | Protein_Befunde | (aggregation) |  | BIGINT FK |
| `mtb_ihc_ergebnis` | `ergebnis_{code,display,system,version}` | IHC_Ergebnis | Ergebnis | Kode | 4 × VARCHAR(255) |
| `mtb_ihc_ergebnis` | `prozent` | IHC_Ergebnis | Prozent | Dezimalzahl | NUMERIC(19,6) |
| `mtb_ihc_ergebnis` | `score_{code,display,system,version}` | IHC_Ergebnis | Score | Kode | 4 × VARCHAR(255) |
| `mtb_ihc_ergebnis` | `tps_score` | IHC_Ergebnis | TPS_Score | Dezimalzahl | NUMERIC(19,6) |
| `mtb_ihc_ergebnis` | `cps_score` | IHC_Ergebnis | CPS_Score | Dezimalzahl | NUMERIC(19,6) |
| `mtb_ihc_ergebnis` | `ic_score` | IHC_Ergebnis | IC_Score | Dezimalzahl | NUMERIC(19,6) |
| `mtb_ihc_ergebnis` | `tc_score` | IHC_Ergebnis | TC_Score | Dezimalzahl | NUMERIC(19,6) |
| `mtb_ihc_ergebnis` | `interpretation` | IHC_Ergebnis | Interpretation | Zeichenkette | VARCHAR(4000) |
| `mtb_ihc_ergebnis` | `protein_befund_pk` | IHC_Ergebnis | (aggregation) |  | BIGINT FK |
| `mtb_msi_mmr_ergebnis` | `wert_{code,display,system,version}` | MSI_MMR_Ergebnis | Wert | Kode | 4 × VARCHAR(255) |
| `mtb_msi_mmr_ergebnis` | `interpretation` | MSI_MMR_Ergebnis | Interpretation | Zeichenkette | VARCHAR(4000) |
| `mtb_msi_mmr_ergebnis` | `ihc_ergebnis_pk` | MSI_MMR_Ergebnis | (aggregation) |  | BIGINT FK |
| `mtb_ish_befund` | `erstellungsdatum` | ISH_Befund | Erstellungsdatum | Datum | DATE |
| `mtb_ish_befund` | `block_material_nr` | ISH_Befund | Block_Material_Nr | Zeichenkette | VARCHAR(255) |
| `mtb_ish_befund` | `gen_sonde` | ISH_Befund | Gen_Sonde | Zeichenkette | VARCHAR(255) |
| `mtb_ish_befund` | `wert` | ISH_Befund | Wert | Dezimalzahl | NUMERIC(19,6) |
| `mtb_ish_befund` | `molekular_pathologie_befund_pk` | ISH_Befund | (aggregation) |  | BIGINT FK |
| `mtb_ish_ergebnis` | `wert_{code,display,system,version}` | ISH_Ergebnis | Wert | Kode | 4 × VARCHAR(255) |
| `mtb_ish_ergebnis` | `interpretation` | ISH_Ergebnis | Interpration | Zeichenkette | VARCHAR(4000) |
| `mtb_ish_ergebnis` | `ish_befund_pk` | ISH_Ergebnis | (aggregation) |  | BIGINT FK |
| `mtb_ngs_bericht` | `erstellungsdatum` | NGS_Bericht | Erstellungsdatum | Datum | DATE |
| `mtb_ngs_bericht` | `ngs_qc` | NGS_Bericht | NGS_QC | simple text (MTB-129), unused since MTB-131 | VARCHAR(4000) |
| `mtb_ngs_bericht` | `ngs_metadaten` | NGS_Bericht | NGS_Metadaten | simple text (MTB-129), unused since MTB-135 | VARCHAR(4000) |
| `mtb_ngs_bericht` | `tmb` | NGS_Bericht | TMB | simple text (MTB-129), unused since MTB-131 | VARCHAR(4000) |
| `mtb_ngs_bericht` | `hrd_score` | NGS_Bericht | HRD_Score | simple text (MTB-129), unused since MTB-131 | VARCHAR(4000) |
| `mtb_ngs_bericht` | `brcaness` | NGS_Bericht | BRCAness | simple text (MTB-129), unused since MTB-131 | VARCHAR(4000) |
| `mtb_ngs_bericht` | `msi` | NGS_Bericht | MSI | simple text (MTB-129), unused since MTB-131 | VARCHAR(4000) |
| `mtb_ngs_bericht` | `einfache_variante` | NGS_Bericht | Einfache_Variante | simple text for the class (MTB-129); unused since MTB-139, moved to `mtb_einfache_variante.bemerkung` | VARCHAR(4000) |
| `mtb_ngs_bericht` | `rna_seq` | NGS_Bericht | RNA_Seq | simple text (MTB-129), unused since MTB-131 | VARCHAR(4000) |
| `mtb_ngs_bericht` | `rna_fusion` | NGS_Bericht | RNA_Fusion | simple text for the class (MTB-129), unused since MTB-136 | VARCHAR(4000) |
| `mtb_ngs_bericht` | `dna_fusion` | NGS_Bericht | DNA_Fusion | simple text for the class (MTB-129), unused since MTB-136 | VARCHAR(4000) |
| `mtb_ngs_bericht` | `ploidie` | NGS_Bericht | Ploidie | simple text (MTB-129), unused since MTB-131 | VARCHAR(4000) |
| `mtb_ngs_bericht` | `cnv` | NGS_Bericht | CNV | simple text for the class (MTB-129), unused since MTB-136 | VARCHAR(4000) |
| `mtb_ngs_bericht` | `episode_of_care_pk` | NGS_Bericht | (aggregation) |  | BIGINT FK |
| `mtb_ngs_qc` | `sequencing_read_type` | NGS_QC | Sequencing_Read_Type | Zeichenkette | VARCHAR(255) |
| `mtb_ngs_qc` | `lueckenstatistik` | NGS_QC | Lueckenstatistik | Dezimalzahl | NUMERIC(19,6) |
| `mtb_ngs_qc` | `read_laenge` | NGS_QC | Read_Laenge | Zähler | BIGINT |
| `mtb_ngs_qc` | `lese_tiefe` | NGS_QC | (MII profile: read-depth) | Dezimalzahl (MTB-131) | NUMERIC(19,6) |
| `mtb_ngs_qc` | `abdeckung` | NGS_QC | (MII profile: sequencing-coverage) | Dezimalzahl, % (MTB-131) | NUMERIC(19,6) |
| `mtb_ngs_qc` | `beschreibung` | NGS_QC | (MII profile: metrics-description) | Zeichenkette (MTB-131) | VARCHAR(4000) |
| `mtb_ngs_qc` | `ngs_bericht_pk` | NGS_QC | (aggregation) |  | BIGINT FK |
| `mtb_ngs_metadaten` | `fragmentierung` | NGS_Metadaten | Fragmentierung | Zeichenkette | VARCHAR(255) |
| `mtb_ngs_metadaten` | `art_sequenzierung_{code,display,system,version}` | NGS_Metadaten | Art_Sequenzierung | Kode | 4 × VARCHAR(255) |
| `mtb_ngs_metadaten` | `erstellungsdatum` | NGS_Metadaten | Erstellungsdatum | Datum | DATE |
| `mtb_ngs_metadaten` | `referenzgenom` | NGS_Metadaten | Referenzgenom | Zeichenkette | VARCHAR(255) |
| `mtb_ngs_metadaten` | `pipeline` | NGS_Metadaten | Pipeline | Zeichenkette | VARCHAR(255) |
| `mtb_ngs_metadaten` | `bemerkung` | NGS_Metadaten | (FHIR note) | Zeichenkette (MTB-135) | VARCHAR(4000) |
| `mtb_ngs_metadaten` | `ngs_bericht_pk` | NGS_Metadaten | (aggregation) |  | BIGINT FK |
| `mtb_ngs_metadaten` | `probe_pk` | NGS_Metadaten | Probe (reference) |  | BIGINT FK |
| `mtb_sequenzierkit` | `hersteller` | Sequenzierkit | Hersteller | Zeichenkette | VARCHAR(255) |
| `mtb_sequenzierkit` | `bezeichnung` | Sequenzierkit | Bezeichnung | Zeichenkette | VARCHAR(255) |
| `mtb_sequenzierkit` | `ngs_metadaten_pk` | Sequenzierkit | (aggregation) |  | BIGINT FK |
| `mtb_library_praeparationskit` | `hersteller` | Library_Praeperationskit | Hersteller | Zeichenkette | VARCHAR(255) |
| `mtb_library_praeparationskit` | `bezeichnung` | Library_Praeperationskit | Bezeichnung | Zeichenkette | VARCHAR(255) |
| `mtb_library_praeparationskit` | `ngs_metadaten_pk` | Library_Praeperationskit | (aggregation) |  | BIGINT FK |
| `mtb_sequenziergeraet` | `modell` | Sequenziergeraet | Modell | Zeichenkette | VARCHAR(255) |
| `mtb_sequenziergeraet` | `hersteller` | Sequenziergeraet | Hersteller | Zeichenkette | VARCHAR(255) |
| `mtb_sequenziergeraet` | `ngs_metadaten_pk` | Sequenziergeraet | (aggregation) |  | BIGINT FK |
| `mtb_tmb` | `wert` | TMB | Wert | Dezimalzahl | NUMERIC(19,6) |
| `mtb_tmb` | `interpretation` | TMB | Interpretation | Zeichenkette | VARCHAR(4000) |
| `mtb_tmb` | `bemerkung` | TMB | (FHIR note) | Zeichenkette (MTB-131) | VARCHAR(4000) |
| `mtb_tmb` | `ngs_bericht_pk` | TMB | (aggregation) |  | BIGINT FK |
| `mtb_hrd_score` | `wert` | HRD_Score | Wert | Dezimalzahl | NUMERIC(19,6) |
| `mtb_hrd_score` | `interpretation` | HRD_Score | Interpretation | Zeichenkette | VARCHAR(4000) |
| `mtb_hrd_score` | `loh`, `tai`, `lst` | HRD_Score | (MII profile: components) | Zähler (MTB-131) | 3 × BIGINT |
| `mtb_hrd_score` | `bemerkung` | HRD_Score | (FHIR note) | Zeichenkette (MTB-131) | VARCHAR(4000) |
| `mtb_hrd_score` | `ngs_bericht_pk` | HRD_Score | (aggregation) |  | BIGINT FK |
| `mtb_brcaness` | `wert` | BRCAness | Wert | Dezimalzahl | NUMERIC(19,6) |
| `mtb_brcaness` | `interpretation` | BRCAness | Interpretation | Zeichenkette | VARCHAR(4000) |
| `mtb_brcaness` | `bemerkung` | BRCAness | (FHIR note) | Zeichenkette (MTB-131) | VARCHAR(4000) |
| `mtb_brcaness` | `ngs_bericht_pk` | BRCAness | (aggregation) |  | BIGINT FK |
| `mtb_msi` | `wert` | MSI | Wert | Dezimalzahl | NUMERIC(19,6) |
| `mtb_msi` | `interpretation` | MSI | Interpretation | Zeichenkette | VARCHAR(4000) |
| `mtb_msi` | `methode` | MSI | (MII profile: method) | Kode (MTB-131) | VARCHAR(255) |
| `mtb_msi` | `bemerkung` | MSI | (FHIR note) | Zeichenkette (MTB-131) | VARCHAR(4000) |
| `mtb_msi` | `ngs_bericht_pk` | MSI | (aggregation) |  | BIGINT FK |
| `mtb_einfache_variante` | `interpretation` | Einfache_Variante | Interpretation | Zeichenkette | VARCHAR(4000) |
| `mtb_einfache_variante` | `ngs_bericht_pk` | Einfache_Variante | (aggregation) |  | BIGINT FK |
| `mtb_einfache_variante` | `chromosom` | Einfache_Variante | (MTB-139, profile mii-pr-mtb-einfache-variante) | chromosome-identifier (LOINC LL2938-0) | VARCHAR(255) |
| `mtb_einfache_variante` | `dna_change` | Einfache_Variante | (MTB-139, profile mii-pr-mtb-einfache-variante) | representative-coding-hgvs (HGVS c.) | VARCHAR(255) |
| `mtb_einfache_variante` | `protein_change` | Einfache_Variante | (MTB-139, profile mii-pr-mtb-einfache-variante) | representative-protein-hgvs (HGVS p.) | VARCHAR(255) |
| `mtb_einfache_variante` | `transcript_id` | Einfache_Variante | (MTB-139, profile mii-pr-mtb-einfache-variante) | representative-transcript-ref-seq | VARCHAR(255) |
| `mtb_einfache_variante` | `ref_allele` | Einfache_Variante | (MTB-139, profile mii-pr-mtb-einfache-variante) | ref-allele | VARCHAR(255) |
| `mtb_einfache_variante` | `alt_allele` | Einfache_Variante | (MTB-139, profile mii-pr-mtb-einfache-variante) | alt-allele | VARCHAR(255) |
| `mtb_einfache_variante` | `allelic_frequency` | Einfache_Variante | (MTB-139, profile mii-pr-mtb-einfache-variante) | sample-allelic-frequency (%) | DECIMAL(19,6) |
| `mtb_einfache_variante` | `read_depth` | Einfache_Variante | (MTB-139, profile mii-pr-mtb-einfache-variante) | allelic-read-depth | BIGINT |
| `mtb_einfache_variante` | `dbsnp_id` | Einfache_Variante | (MTB-139, profile mii-pr-mtb-einfache-variante) | variation-code (dbSNP) | VARCHAR(255) |
| `mtb_einfache_variante` | `cosmic_id` | Einfache_Variante | (MTB-139, profile mii-pr-mtb-einfache-variante) | variation-code (COSMIC) | VARCHAR(255) |
| `mtb_einfache_variante` | `dna_region` | Einfache_Variante | (MTB-139, profile mii-pr-mtb-einfache-variante) | dna-region | VARCHAR(255) |
| `mtb_einfache_variante` | `varianten_id` | Einfache_Variante | (MTB-139, profile mii-pr-mtb-einfache-variante) | Observation.identifier; RNA_Seq link | VARCHAR(255) |
| `mtb_einfache_variante` | `bemerkung` | Einfache_Variante | (MTB-139, profile mii-pr-mtb-einfache-variante) | Observation.note | VARCHAR(4000) |
| `mtb_gen_kodierung` | `ensembl_id` | Gen_Kodierung | ENSEMBL_ID | Zeichenkette | VARCHAR(255) |
| `mtb_gen_kodierung` | `hgnc_id` | Gen_Kodierung | HGNC_ID | Zeichenkette | VARCHAR(255) |
| `mtb_gen_kodierung` | `symbol` | Gen_Kodierung | Symbol | Zeichenkette | VARCHAR(255) |
| `mtb_gen_kodierung` | `name_gen` | Gen_Kodierung | Name_Gen | Zeichenkette | VARCHAR(255) |
| `mtb_gen_kodierung` | `einfache_variante_pk` | Gen_Kodierung | (aggregation) |  | BIGINT FK |
| `mtb_gen_kodierung` | `copy_number_variante_pk` | Gen_Kodierung | (aggregation) |  | BIGINT FK |
| `mtb_positionsbereich` | `start` | Positionsbereich | Start | Zähler | BIGINT |
| `mtb_positionsbereich` | `ende` | Positionsbereich | Ende | Zähler | BIGINT |
| `mtb_positionsbereich` | `einfache_variante_pk` | Positionsbereich | (aggregation) |  | BIGINT FK |
| `mtb_positionsbereich` | `copy_number_variante_pk` | Positionsbereich | (aggregation) |  | BIGINT FK |
| `mtb_rna_seq` | `transcripts_per_million` | RNA_Seq | Transcripts_Per_Million | Dezimalzahl | NUMERIC(19,6) |
| `mtb_rna_seq` | `cohort_ranking` | RNA_Seq | Cohort_Ranking | Zähler | BIGINT |
| `mtb_rna_seq` | `library_size` | RNA_Seq | Library_size | Zähler | BIGINT |
| `mtb_rna_seq` | `raw_counts` | RNA_Seq | Raw_counts | Zähler | BIGINT |
| `mtb_rna_seq` | `tissue_corrected_expression` | RNA_Seq | Tissue_Corrected_Expression | Bool | BOOLEAN |
| `mtb_rna_seq` | `transcript_id` | RNA_Seq | Transcript_ID | Zeichenkette | VARCHAR(255) |
| `mtb_rna_seq` | `gen` | RNA_Seq | Gen | Zeichenkette | VARCHAR(255) |
| `mtb_rna_seq` | `ensembl_id` | RNA_Seq | Ensemble_ID | Zeichenkette | VARCHAR(255) |
| `mtb_rna_seq` | `entrez_id` | RNA_Seq | Entrez_ID | Zeichenkette | VARCHAR(255) |
| `mtb_rna_seq` | `varianten_id` | RNA_Seq | Varianten_ID | Zeichenkette | VARCHAR(255) |
| `mtb_rna_seq` | `bemerkung` | RNA_Seq | (FHIR note) | Zeichenkette (MTB-131) | VARCHAR(4000) |
| `mtb_rna_seq` | `ngs_bericht_pk` | RNA_Seq | (aggregation) |  | BIGINT FK |
| `mtb_rna_fusion` | `number_reported_reads` | RNA_Fusion | Number_Reported_Reads | Zähler | BIGINT |
| `mtb_rna_fusion` | `cosmic_id` | RNA_Fusion | COSMIC_ID | Zeichenkette | VARCHAR(255) |
| `mtb_rna_fusion` | `effect` | RNA_Fusion | Effect | Zeichenkette | VARCHAR(255) |
| `mtb_rna_fusion` | `fusion_partner_3` | RNA_Fusion | 3'FusionPartner | Zeichenkette | VARCHAR(255) |
| `mtb_rna_fusion` | `fusion_partner_5` | RNA_Fusion | 5'FusionPartner | Zeichenkette | VARCHAR(255) |
| `mtb_rna_fusion` | `varianten_id` | RNA_Fusion | Varianten_ID | Zeichenkette | VARCHAR(255) |
| `mtb_rna_fusion` | `ngs_bericht_pk` | RNA_Fusion | (aggregation) |  | BIGINT FK |
| `mtb_rna_fusion` | `bemerkung` | RNA_Fusion | (FHIR note) | Zeichenkette (MTB-136) | VARCHAR(4000) |
| `mtb_rna_fusion_partner` | `strand_{code,display,system,version}` | RNA_Fusion_Partner | RNA_Fusion_Partner_Strand | Kode | 4 × VARCHAR(255) |
| `mtb_rna_fusion_partner` | `transcript_position` | RNA_Fusion_Partner | RNA_Fusion_Partner_Transcript_Position | Zähler | BIGINT |
| `mtb_rna_fusion_partner` | `exon_id` | RNA_Fusion_Partner | RNA_Fusion_Partner_Exon_ID | Zeichenkette | VARCHAR(255) |
| `mtb_rna_fusion_partner` | `transcript_id` | RNA_Fusion_Partner | RNA_Fusion_Partner_Transcript_ID | Zeichenkette | VARCHAR(255) |
| `mtb_rna_fusion_partner` | `gen` | RNA_Fusion_Partner | RNA_Fusion_Partner_Gen | Zeichenkette | VARCHAR(255) |
| `mtb_rna_fusion_partner` | `rna_fusion_pk` | RNA_Fusion_Partner | (aggregation) |  | BIGINT FK |
| `mtb_rna_fusion_partner` | `seite` | RNA_Fusion_Partner | five-prime-* / three-prime-* | "5" or "3" (MTB-136) | VARCHAR(1) |
| `mtb_dna_fusion` | `number_reported_reads` | DNA_Fusion | Number_reported_reads | Zähler | BIGINT |
| `mtb_dna_fusion` | `domain_3` | DNA_Fusion | 3'Domain | Zeichenkette | VARCHAR(255) |
| `mtb_dna_fusion` | `domain_5` | DNA_Fusion | 5'Domain | Zeichenkette | VARCHAR(255) |
| `mtb_dna_fusion` | `varianten_id` | DNA_Fusion | Varianten_ID | Zeichenkette | VARCHAR(255) |
| `mtb_dna_fusion` | `ngs_bericht_pk` | DNA_Fusion | (aggregation) |  | BIGINT FK |
| `mtb_dna_fusion` | `bemerkung` | DNA_Fusion | (FHIR note) | Zeichenkette (MTB-136) | VARCHAR(4000) |
| `mtb_dna_fusion_partner` | `chromosom` | DNA_Fusion_Partner | Fusion_Partner_Chromosom | Zeichenkette | VARCHAR(255) |
| `mtb_dna_fusion_partner` | `position` | DNA_Fusion_Partner | Fusion_Partner_Position | Zähler | BIGINT |
| `mtb_dna_fusion_partner` | `gen` | DNA_Fusion_Partner | Fusion_Partner_Gen | Zähler | VARCHAR(255) |
| `mtb_dna_fusion_partner` | `dna_fusion_pk` | DNA_Fusion_Partner | (aggregation) |  | BIGINT FK |
| `mtb_dna_fusion_partner` | `seite` | DNA_Fusion_Partner | five-prime-* / three-prime-* | "5" or "3" (MTB-136) | VARCHAR(1) |
| `mtb_ploidie` | `kopienanzahl_wert` | Ploidie | Kopienanzahl | Zähler, as Dezimalzahl (MTB-131) | NUMERIC(19,6) |
| `mtb_ploidie` | `interpretation` | Ploidie | (MII profile: interpretation) | Kode (MTB-131) | VARCHAR(255) |
| `mtb_ploidie` | `bemerkung` | Ploidie | (FHIR note) | Zeichenkette (MTB-131) | VARCHAR(4000) |
| `mtb_ploidie` | `ngs_bericht_pk` | Ploidie | (aggregation) |  | BIGINT FK |
| `mtb_copy_number_variante` | `copy_number_neutral_loh` | Copy_Number_Variante | Copy_Number_Neutral_LoH | Zeichenkette | VARCHAR(255) |
| `mtb_copy_number_variante` | `type` | Copy_Number_Variante | Type | Zeichenkette | VARCHAR(255) |
| `mtb_copy_number_variante` | `reported_focality` | Copy_Number_Variante | Reported_Focality | Zeichenkette | VARCHAR(255) |
| `mtb_copy_number_variante` | `cnb` | Copy_Number_Variante | CNB | Zeichenkette | VARCHAR(255) |
| `mtb_copy_number_variante` | `cna` | Copy_Number_Variante | CNA | Zeichenkette | VARCHAR(255) |
| `mtb_copy_number_variante` | `relative_cn` | Copy_Number_Variante | Relative_CN | Dezimalzahl | NUMERIC(19,6) |
| `mtb_copy_number_variante` | `total_cn` | Copy_Number_Variante | Total_CN | Zähler | BIGINT |
| `mtb_copy_number_variante` | `chromosom` | Copy_Number_Variante | Chromosom | Zeichenkette | VARCHAR(255) |
| `mtb_copy_number_variante` | `varianten_id` | Copy_Number_Variante | Varianten_ID | Zeichenkette | VARCHAR(255) |
| `mtb_copy_number_variante` | `ngs_bericht_pk` | Copy_Number_Variante | (aggregation) |  | BIGINT FK |
| `mtb_copy_number_variante` | `bemerkung` | Copy_Number_Variante | (FHIR note) | Zeichenkette (MTB-136) | VARCHAR(4000) |
| `mtb_beschluss_therapieplan` | `erstellungsdatum` | MTB_Beschluss_Therapieplan | Erstellungsdatum | Datum | DATE |
| `mtb_beschluss_therapieplan` | `protokollauszug` | MTB_Beschluss_Therapieplan | Protokollauszug | Zeichenkette | VARCHAR(4000) |
| `mtb_beschluss_therapieplan` | `status_begruendung` | MTB_Beschluss_Therapieplan | Status_Begründung | Zeichenkette | VARCHAR(4000) |
| `mtb_beschluss_therapieplan` | `episode_of_care_pk` | MTB_Beschluss_Therapieplan | (aggregation) |  | BIGINT FK |
| `mtb_therapie_empfehlung` | `stuetzende_molekulare_alterationen` | Therapie_Empfehlung | Stützende_Molekulare_Alterationen | Zeichenkette | VARCHAR(4000) |
| `mtb_therapie_empfehlung` | `stuetzende_entitaet` | Therapie_Empfehlung | Stützende_Entität | Zeichenkette | VARCHAR(255) |
| `mtb_therapie_empfehlung` | `wirkstoffe` | Therapie_Empfehlung | Wirkstoffe | Zeichenkette | VARCHAR(255) |
| `mtb_therapie_empfehlung` | `prioritaet_{code,display,system,version}` | Therapie_Empfehlung | Priorität | Kode | 4 × VARCHAR(255) |
| `mtb_therapie_empfehlung` | `beschluss_therapieplan_pk` | Therapie_Empfehlung | (aggregation) |  | BIGINT FK |
| `mtb_evidenz_level` | `graduierung_{code,display,system,version}` | Evidenz_Level | Graduierung | Kode | 4 × VARCHAR(255) |
| `mtb_evidenz_level` | `zusatz` | Evidenz_Level | Zusatz | Zeichenkette | VARCHAR(255) |
| `mtb_evidenz_level` | `therapie_empfehlung_pk` | Evidenz_Level | (aggregation) |  | BIGINT FK |
| `mtb_publikation` | `digital_object_identifier` | Publikation | Digital_class_Identifier | Zeichenkette | VARCHAR(255) |
| `mtb_publikation` | `pub_med_identifier` | Publikation | Pub_Med_Identifier | Zeichenkette | VARCHAR(255) |
| `mtb_publikation` | `evidenz_level_pk` | Publikation | (aggregation) |  | BIGINT FK |
| `mtb_studien_einschluss_empfehlung` | `stuetzende_entitaet` | Studien_Einschluss_Empfehlung | Stützende_Entität | Zeichenkette | VARCHAR(255) |
| `mtb_studien_einschluss_empfehlung` | `nct_nummer` | Studien_Einschluss_Empfehlung | NCT_Nummer | Zeichenkette | VARCHAR(255) |
| `mtb_studien_einschluss_empfehlung` | `eudra_ct_nummer` | Studien_Einschluss_Empfehlung | Eudra_CT_Cummer | Zeichenkette | VARCHAR(255) |
| `mtb_studien_einschluss_empfehlung` | `drks_nummer` | Studien_Einschluss_Empfehlung | DRKS_Nummer | Zeichenkette | VARCHAR(255) |
| `mtb_studien_einschluss_empfehlung` | `therapie_empfehlung_pk` | Studien_Einschluss_Empfehlung | (aggregation) |  | BIGINT FK |
| `mtb_rebiopsie_auftrag` | `begruendung` | Rebiopsie_Auftrag | Begründung | Zeichenkette | VARCHAR(4000) |
| `mtb_rebiopsie_auftrag` | `beschluss_therapieplan_pk` | Rebiopsie_Auftrag | (aggregation) |  | BIGINT FK |
| `mtb_humangenetische_beratung_auftrag` | `begruendung` | Humagenetische_Beratung_Auftrag | Begründung | Zeichenkette | VARCHAR(4000) |
| `mtb_humangenetische_beratung_auftrag` | `beschluss_therapieplan_pk` | Humagenetische_Beratung_Auftrag | (aggregation) |  | BIGINT FK |
| `mtb_histologie_reevaluation_auftrag` | `begruendung` | Histologie_Reevaluation_Auftrag | Begründung | Zeichenkette | VARCHAR(4000) |
| `mtb_histologie_reevaluation_auftrag` | `beschluss_therapieplan_pk` | Histologie_Reevaluation_Auftrag | (aggregation) |  | BIGINT FK |
| `mtb_followup` | `erfassungsdatum` | MTB_Followup | Erfassungsdatum | Datum | DATE |
| `mtb_followup` | `follow_up_status_{code,display,system,version}` | MTB_Followup | Follow_up_Status | Kode | 4 × VARCHAR(255) |
| `mtb_followup` | `grund_nicht_umsetzung_{code,display,system,version}` | MTB_Followup | Grund_Nicht_Umsetzung | Kode | 4 × VARCHAR(255) |
| `mtb_followup` | `systemische_therapie_{code,display,system,version}` | MTB_Followup | Systemische_Therapie | Kode | 4 × VARCHAR(255) |
| `mtb_followup` | `episode_of_care_pk` | MTB_Followup | (aggregation) |  | BIGINT FK |
| `mtb_systemische_therapie` | `therapie_startdatum` | MTB_Systemische_Therapie | Therapie_Startdatum | Datum | DATE |
| `mtb_systemische_therapie` | `therapie_enddatum` | MTB_Systemische_Therapie | Therapie_Enddatum | Datum | DATE |
| `mtb_systemische_therapie` | `systemische_therapie_ende_grund_{code,display,system,version}` | MTB_Systemische_Therapie | Systemische_Therapie_Ende_Grund | Kode | 4 × VARCHAR(255) |
| `mtb_systemische_therapie` | `therapie_empfehlung` | MTB_Systemische_Therapie | Therapie_Empfehlung | Zeichenkette | VARCHAR(255) |
| `mtb_systemische_therapie` | `bemerkungen` | MTB_Systemische_Therapie | Bemerkungen | Zeichenkette | VARCHAR(4000) |
| `mtb_systemische_therapie` | `status_{code,display,system,version}` | MTB_Systemische_Therapie | Status | Kode | 4 × VARCHAR(255) |
| `mtb_systemische_therapie` | `wirkstoffe` | MTB_Systemische_Therapie | Wirkstoffe | Zeichenkette | VARCHAR(255) |
| `mtb_systemische_therapie` | `dosisdichte_{code,display,system,version}` | MTB_Systemische_Therapie | Dosisdichte | Kode | 4 × VARCHAR(255) |
| `mtb_systemische_therapie` | `followup_pk` | MTB_Systemische_Therapie | (aggregation) |  | BIGINT FK |
| `mtb_response_befund` | `response_beurteilung_{code,display,system,version}` | Response_Befund | Response_Beurteilung | Kode | 4 × VARCHAR(255) |
| `mtb_response_befund` | `beurteilungsmethode_{code,display,system,version}` | Response_Befund | Beurteilungsmethode | Kode | 4 × VARCHAR(255) |
| `mtb_response_befund` | `zeitpunkt` | Response_Befund | Zeitpunkt | Datum | DATE |
| `mtb_response_befund` | `systemische_therapie_pk` | Response_Befund | (aggregation) |  | BIGINT FK |
| `mtb_antrag_kostenuebernahme` | `ausstellungsdatum` | MTB_Antrag_Kostenuebernahme | Ausstellungsdatum | Datum | DATE |
| `mtb_antrag_kostenuebernahme` | `therapieempfehlung` | MTB_Antrag_Kostenuebernahme | Therapieempfehlung | Zeichenkette | VARCHAR(255) |
| `mtb_antrag_kostenuebernahme` | `antragsstadium_{code,display,system,version}` | MTB_Antrag_Kostenuebernahme | Antragsstadium | Kode | 4 × VARCHAR(255) |
| `mtb_antrag_kostenuebernahme` | `antragstellung_zpm_geschaeftsstelle` | MTB_Antrag_Kostenuebernahme | Antragstellung_ZPM_Geschaeftstelle | Zeichenkette | VARCHAR(255) |
| `mtb_antrag_kostenuebernahme` | `followup_pk` | MTB_Antrag_Kostenuebernahme | (aggregation) |  | BIGINT FK |
| `mtb_antwort_kostenuebernahme` | `datum` | MTB_Antwort_Kostenuebernahme | Datum | Datum | DATE |
| `mtb_antwort_kostenuebernahme` | `antrag` | MTB_Antwort_Kostenuebernahme | Antrag | Zeichenkette | VARCHAR(255) |
| `mtb_antwort_kostenuebernahme` | `status_{code,display,system,version}` | MTB_Antwort_Kostenuebernahme | Status | Kode | 4 × VARCHAR(255) |
| `mtb_antwort_kostenuebernahme` | `grund_{code,display,system,version}` | MTB_Antwort_Kostenuebernahme | Grund | Kode | 4 × VARCHAR(255) |
| `mtb_antwort_kostenuebernahme` | `followup_pk` | MTB_Antwort_Kostenuebernahme | (aggregation) |  | BIGINT FK |
