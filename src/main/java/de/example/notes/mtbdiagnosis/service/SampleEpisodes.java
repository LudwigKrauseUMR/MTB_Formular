package de.example.notes.mtbdiagnosis.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartRow;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartType;
import de.example.notes.mtbdiagnosis.dto.episode.NgsPartType;

/**
 * MTB-122: example episode data for the sample cases of {@link SampleData} (fictitious): Anmeldedatum and entries for
 * every first-degree part, entered as the strings of the simple forms. Codes are plain codes (MV64e style), not
 * checked against MII value sets yet. MTB-125: Einwilligung (SNOMED yes/no), ECOG (with its score) and Probe
 * (Tumorzellgehalt in %, method code) are valid for their FHIR profiles. MTB-131: NGS-Bericht with
 * structured parts, whose Bemerkung is the simple text of the earlier versions, so {@link SampleData} recognises them.
 */
final class SampleEpisodes {

	/** {@code ngsParts}: the structured parts of the NGS-Berichte (MTB-131), in the order of the NGS_BERICHT rows. */
	record SampleEpisode(LocalDate anmeldedatum, Map<EpisodePartType, List<EpisodePartRow>> parts,
			List<Map<NgsPartType, List<EpisodePartRow>>> ngsParts) {
	}

	private SampleEpisodes() {
	}

	/** Example episode data by sample patient ID. */
	static Map<String, SampleEpisode> byPatientId() {
		Map<String, SampleEpisode> episodes = new LinkedHashMap<>();
		episodes.put("SAMPLE-GBM-01", new Builder(LocalDate.of(2026, 9, 22))
			.add(EpisodePartType.EINWILLIGUNG, "status", "373066001")
			.add(EpisodePartType.VORTHERAPIE, "zulassungsstatus", "approved", "therapielinie", "1", "startdatum",
					"2025-12-08", "enddatum", "2026-05-25", "wirkstoffe", "Temozolomid",
					"systemischeTherapieEndeGrund", "regular-completion", "typKategorie", "Radiochemotherapie (Stupp)")
			.add(EpisodePartType.VORTHERAPIE, "zulassungsstatus", "approved", "therapielinie", "2", "startdatum",
					"2026-06-15", "enddatum", "2026-09-01", "wirkstoffe", "Lomustin", "systemischeTherapieEndeGrund",
					"progression", "typKategorie", "Chemotherapie")
			.add(EpisodePartType.ECOG, "datum", "2026-09-22", "allgemeinerLeistungszustand", "1")
			.add(EpisodePartType.ECOG, "datum", "2026-10-08", "allgemeinerLeistungszustand", "2")
			.add(EpisodePartType.PROBE, "tumorzellgehaltMethode", "histologic", "tumorzellgehaltWert", "70")
			.add(EpisodePartType.PROBE, "tumorzellgehaltMethode", "bioinformatic", "tumorzellgehaltWert", "65")
			.add(EpisodePartType.MOLEKULAR_PATHOLOGIE_BEFUND, "artDiagnostik", "IHC")
			.add(EpisodePartType.MOLEKULAR_PATHOLOGIE_BEFUND, "artDiagnostik", "MGMT-Methylierung")
			.add(EpisodePartType.NGS_BERICHT, "erstellungsdatum", "2026-09-30",
					"einfacheVariante", "TERT c.-124C>T")
			.ngs(NgsPartType.DNA_FUSION, "numberReportedReads", "85", "domain5", "FGFR3 Tyrosinkinase-Domäne",
					"domain3", "TACC3 Coiled-Coil-Domäne", "variantenId", "GBM-SV-1", "partner5Chromosom", "LA21257-3",
					"partner5Position", "1808661", "partner5Gen", "HGNC:3690 FGFR3", "partner3Chromosom", "LA21257-3",
					"partner3Position", "1739324", "partner3Gen", "HGNC:11524 TACC3",
					"bemerkung", "In-frame-Fusion, therapeutisch relevant (FGFR-Inhibitor)")
			.ngs(NgsPartType.RNA_FUSION, "numberReportedReads", "412", "effect", "in-frame", "fusionPartner5", "FGFR3",
					"fusionPartner3", "TACC3", "variantenId", "GBM-SV-2", "partner5Gen", "HGNC:3690 FGFR3",
					"partner5TranscriptId", "NM_000142.5", "partner5ExonId", "Exon 17", "partner5TranscriptPosition", "1808661",
					"partner5Strand", "SO:0002262", "partner3Gen", "HGNC:11524 TACC3", "partner3TranscriptId", "NM_006342.3",
					"partner3ExonId", "Exon 11", "partner3TranscriptPosition", "1739324", "partner3Strand", "SO:0002262",
					"bemerkung", "RNA-Bestätigung der DNA-Fusion")
			.ngs(NgsPartType.COPY_NUMBER_VARIANTE, "chromosom", "LA21260-7", "positionStart", "55019017",
					"positionEnde", "55211628", "betroffeneGene", "HGNC:3236 EGFR", "type", "high-level-gain", "totalCn", "24",
					"relativeCn", "11.4", "cna", "22", "cnb", "2", "reportedFocality", "100", "copyNumberNeutralLoh", "LA32-8",
					"variantenId", "GBM-CNV-1")
			.ngs(NgsPartType.COPY_NUMBER_VARIANTE, "chromosom", "LA21262-3", "positionStart", "21967752",
					"positionEnde", "22009313", "betroffeneGene", "HGNC:1787 CDKN2A, HGNC:1788 CDKN2B", "type", "loss",
					"totalCn", "0", "relativeCn", "0", "cna", "0", "cnb", "0", "reportedFocality", "100",
					"copyNumberNeutralLoh", "LA32-8", "variantenId", "GBM-CNV-2", "bemerkung", "Homozygote Deletion")
			.ngs(NgsPartType.NGS_METADATEN, "artSequenzierungCode", "gene-panel", "erstellungsdatum", "2026-09-28",
					"referenzgenom", "GRCh38", "fragmentierung", "enzymatisch", "pipeline", "nf-core/sarek 3.4",
					"bemerkung", "Panel-Sequenzierung, Referenzgenom GRCh38")
			.ngs(NgsPartType.SEQUENZIERKIT, "hersteller", "Illumina", "bezeichnung", "NovaSeq 6000 S2 Reagent Kit v1.5")
			.ngs(NgsPartType.LIBRARY_PRAEPARATIONSKIT, "hersteller", "Illumina", "bezeichnung", "TruSight Oncology 500")
			.ngs(NgsPartType.SEQUENZIERGERAET, "modell", "NovaSeq 6000", "hersteller", "Illumina")
			.ngs(NgsPartType.NGS_QC, "sequencingReadType", "Paired-end", "readLaenge", "150",
					"lueckenstatistik", "0.8", "leseTiefe", "900", "abdeckung", "98.5",
					"beschreibung", "Paired-end, Read-Länge 150 bp")
			.ngs(NgsPartType.TMB, "wert", "3.2", "interpretation", "L", "bemerkung", "3.2 Mut/Mb, niedrig")
			.ngs(NgsPartType.HRD_SCORE, "wert", "12", "interpretation", "L", "loh", "5", "tai", "3", "lst", "4",
					"bemerkung", "12, niedrig")
			.ngs(NgsPartType.BRCANESS, "wert", "0.05", "interpretation", "L", "bemerkung", "nicht nachgewiesen")
			.ngs(NgsPartType.MSI, "wert", "1.2", "interpretation", "LA14122-8", "methode", "bioinformatic",
					"bemerkung", "MSS")
			.ngs(NgsPartType.RNA_SEQ, "gen", "EGFR", "ensemblId", "ENSG00000146648", "entrezId", "1956",
					"transcriptId", "ENST00000275493", "variantenId", "RNA-GBM-1", "transcriptsPerMillion", "412.7",
					"tissueCorrectedExpression", "true", "rawCounts", "18450", "librarySize", "32000000",
					"cohortRanking", "2", "bemerkung", "EGFR überexprimiert")
			.ngs(NgsPartType.PLOIDIE, "kopienanzahl", "2.1", "interpretation", "L", "bemerkung", "2.1")
			.add(EpisodePartType.BESCHLUSS_THERAPIEPLAN, "erstellungsdatum", "2026-10-08", "protokollauszug",
					"Rezidiv eines IDH-Wildtyp-Glioblastoms; keine zielgerichtete Option, Studieneinschluss prüfen.",
					"statusBegruendung", "Keine Therapieempfehlung mit ausreichender Evidenz.")
			.add(EpisodePartType.FOLLOWUP, "erfassungsdatum", "2026-12-10", "followUpStatus", "no-therapy",
					"grundNichtUmsetzung", "no-indication", "systemischeTherapie", "none")
			.build());
		episodes.put("SAMPLE-NSCLC-01", new Builder(LocalDate.of(2026, 5, 4))
			.add(EpisodePartType.EINWILLIGUNG, "status", "373066001")
			.add(EpisodePartType.VORTHERAPIE, "zulassungsstatus", "approved", "therapielinie", "1", "startdatum",
					"2025-07-14", "enddatum", "2026-03-30", "wirkstoffe", "Carboplatin, Pemetrexed, Pembrolizumab",
					"systemischeTherapieEndeGrund", "progression", "typKategorie", "Chemoimmuntherapie")
			.add(EpisodePartType.ECOG, "datum", "2026-05-04", "allgemeinerLeistungszustand", "1")
			.add(EpisodePartType.PROBE, "tumorzellgehaltMethode", "histologic", "tumorzellgehaltWert", "45")
			.add(EpisodePartType.PROBE, "tumorzellgehaltMethode", "bioinformatic", "tumorzellgehaltWert", "38")
			.add(EpisodePartType.MOLEKULAR_PATHOLOGIE_BEFUND, "artDiagnostik", "IHC")
			.add(EpisodePartType.NGS_BERICHT, "erstellungsdatum", "2026-05-20",
					"einfacheVariante", "EGFR Exon-19-Deletion p.E746_A750del")
			.ngs(NgsPartType.DNA_FUSION, "bemerkung", "keine nachgewiesen")
			.ngs(NgsPartType.RNA_FUSION, "bemerkung", "nicht bestimmt (DNA-Panel)")
			.ngs(NgsPartType.COPY_NUMBER_VARIANTE, "chromosom", "LA21260-7", "positionStart", "55019017",
					"positionEnde", "55211628", "betroffeneGene", "HGNC:3236 EGFR", "type", "high-level-gain", "totalCn", "8",
					"relativeCn", "3.5", "cna", "7", "cnb", "1", "reportedFocality", "100", "copyNumberNeutralLoh", "LA32-8",
					"variantenId", "NSCLC-CNV-1")
			.ngs(NgsPartType.NGS_METADATEN, "artSequenzierungCode", "gene-panel", "erstellungsdatum", "2026-05-18",
					"referenzgenom", "GRCh38", "fragmentierung", "enzymatisch", "pipeline", "nf-core/sarek 3.4",
					"bemerkung", "Panel-Sequenzierung (DNA), Referenzgenom GRCh38")
			.ngs(NgsPartType.SEQUENZIERKIT, "hersteller", "Illumina", "bezeichnung", "NovaSeq 6000 SP Reagent Kit v1.5")
			.ngs(NgsPartType.LIBRARY_PRAEPARATIONSKIT, "hersteller", "Illumina", "bezeichnung", "TruSight Oncology 500")
			.ngs(NgsPartType.SEQUENZIERGERAET, "modell", "NovaSeq 6000", "hersteller", "Illumina")
			.ngs(NgsPartType.NGS_QC, "sequencingReadType", "Paired-end", "readLaenge", "150",
					"lueckenstatistik", "0.8", "leseTiefe", "850", "abdeckung", "99.1",
					"beschreibung", "Paired-end, Read-Länge 150 bp, mittlere Abdeckung 850x")
			.ngs(NgsPartType.TMB, "wert", "5.1", "interpretation", "L", "bemerkung", "5.1 Mut/Mb, niedrig")
			.ngs(NgsPartType.HRD_SCORE, "wert", "9", "interpretation", "L", "loh", "4", "tai", "2", "lst", "3",
					"bemerkung", "9, niedrig")
			.ngs(NgsPartType.BRCANESS, "wert", "0.04", "interpretation", "L", "bemerkung", "nicht nachgewiesen")
			.ngs(NgsPartType.MSI, "wert", "0.9", "interpretation", "LA14122-8", "methode", "bioinformatic",
					"bemerkung", "MSS")
			.ngs(NgsPartType.RNA_SEQ, "bemerkung", "nicht bestimmt (DNA-Panel)")
			.ngs(NgsPartType.PLOIDIE, "kopienanzahl", "2.3", "interpretation", "I", "bemerkung", "2.3")
			.add(EpisodePartType.NGS_BERICHT, "erstellungsdatum", "2026-05-27",
					"einfacheVariante", "EGFR Exon-19-Deletion auf RNA-Ebene bestätigt")
			.ngs(NgsPartType.DNA_FUSION, "bemerkung", "nicht bestimmt (RNA-Panel)")
			.ngs(NgsPartType.RNA_FUSION, "bemerkung", "keine ALK-, ROS1- oder RET-Fusion nachgewiesen")
			.ngs(NgsPartType.COPY_NUMBER_VARIANTE, "bemerkung", "nicht bestimmt (RNA-Panel)")
			.ngs(NgsPartType.NGS_METADATEN, "artSequenzierungCode", "fusion-detection-panel", "erstellungsdatum", "2026-05-25",
					"referenzgenom", "GRCh38", "fragmentierung", "enzymatisch", "pipeline", "Archer Analysis 7.1",
					"bemerkung", "RNA-Panel")
			.ngs(NgsPartType.SEQUENZIERKIT, "hersteller", "Illumina", "bezeichnung", "NextSeq 500/550 Mid Output Kit v2.5")
			.ngs(NgsPartType.LIBRARY_PRAEPARATIONSKIT, "hersteller", "Illumina", "bezeichnung", "TruSight RNA Fusion Panel")
			.ngs(NgsPartType.SEQUENZIERGERAET, "modell", "NextSeq 550", "hersteller", "Illumina")
			.ngs(NgsPartType.NGS_QC, "sequencingReadType", "Paired-end", "readLaenge", "100",
					"lueckenstatistik", "0.8", "leseTiefe", "120", "abdeckung", "96.4",
					"beschreibung", "Paired-end, Read-Länge 100 bp, 25 Mio. Reads")
			.ngs(NgsPartType.TMB, "bemerkung", "nicht bestimmt (RNA-Panel)")
			.ngs(NgsPartType.HRD_SCORE, "bemerkung", "nicht bestimmt (RNA-Panel)")
			.ngs(NgsPartType.BRCANESS, "bemerkung", "nicht bestimmt (RNA-Panel)")
			.ngs(NgsPartType.MSI, "bemerkung", "nicht bestimmt (RNA-Panel)")
			.ngs(NgsPartType.RNA_SEQ, "gen", "EGFR", "ensemblId", "ENSG00000146648", "entrezId", "1956",
					"transcriptId", "ENST00000275493", "variantenId", "RNA-NSCLC-1",
					"transcriptsPerMillion", "268.3", "tissueCorrectedExpression", "true", "rawCounts", "9720",
					"librarySize", "25000000", "cohortRanking", "8", "bemerkung", "EGFR überexprimiert")
			.ngs(NgsPartType.PLOIDIE, "bemerkung", "nicht bestimmt (RNA-Panel)")
			.add(EpisodePartType.BESCHLUSS_THERAPIEPLAN, "erstellungsdatum", "2026-06-03", "protokollauszug",
					"EGFR Exon-19-Deletion nachgewiesen; Empfehlung Osimertinib.", "statusBegruendung",
					"Therapieempfehlung ausgesprochen.")
			.add(EpisodePartType.FOLLOWUP, "erfassungsdatum", "2026-09-15", "followUpStatus", "therapy-started",
					"systemischeTherapie", "osimertinib")
			.build());
		episodes.put("SAMPLE-CRC-01", new Builder(LocalDate.of(2026, 3, 16))
			.add(EpisodePartType.EINWILLIGUNG, "status", "373066001")
			.add(EpisodePartType.VORTHERAPIE, "zulassungsstatus", "approved", "therapielinie", "1", "startdatum",
					"2025-10-06", "enddatum", "2026-02-23", "wirkstoffe", "FOLFOX, Bevacizumab",
					"systemischeTherapieEndeGrund", "progression", "typKategorie", "Chemotherapie + Antikörper")
			.add(EpisodePartType.ECOG, "datum", "2026-03-16", "allgemeinerLeistungszustand", "0")
			.add(EpisodePartType.PROBE, "tumorzellgehaltMethode", "histologic", "tumorzellgehaltWert", "60")
			.add(EpisodePartType.MOLEKULAR_PATHOLOGIE_BEFUND, "artDiagnostik", "IHC")
			.add(EpisodePartType.NGS_BERICHT, "erstellungsdatum", "2026-04-01",
					"einfacheVariante", "BRAF p.V600E")
			.ngs(NgsPartType.DNA_FUSION, "bemerkung", "keine nachgewiesen")
			.ngs(NgsPartType.RNA_FUSION, "bemerkung", "keine nachgewiesen")
			.ngs(NgsPartType.COPY_NUMBER_VARIANTE, "chromosom", "LA21273-0", "positionStart", "31000000",
					"positionEnde", "64444167", "betroffeneGene", "HGNC:11393 AURKA", "type", "low-level-gain", "totalCn", "3",
					"relativeCn", "1.5", "reportedFocality", "Arm-Level (20q)", "copyNumberNeutralLoh", "LA32-8",
					"variantenId", "CRC-CNV-1",
					"bemerkung", "keine relevante Kopienzahlveränderung (20q-Zugewinn, nicht therapierelevant)")
			.ngs(NgsPartType.NGS_METADATEN, "artSequenzierungCode", "tngs", "erstellungsdatum", "2026-03-30",
					"referenzgenom", "GRCh38", "fragmentierung", "Ultraschall", "pipeline", "nf-core/sarek 3.4",
					"bemerkung", "Panel-Sequenzierung (DNA und RNA), Referenzgenom GRCh38")
			.ngs(NgsPartType.SEQUENZIERKIT, "hersteller", "Illumina", "bezeichnung", "NovaSeq 6000 S1 Reagent Kit v1.5")
			.ngs(NgsPartType.LIBRARY_PRAEPARATIONSKIT, "hersteller", "Illumina", "bezeichnung", "TruSight Oncology 500")
			.ngs(NgsPartType.SEQUENZIERGERAET, "modell", "NovaSeq 6000", "hersteller", "Illumina")
			.ngs(NgsPartType.NGS_QC, "sequencingReadType", "Paired-end", "readLaenge", "150",
					"lueckenstatistik", "0.8", "leseTiefe", "720", "abdeckung", "97.8",
					"beschreibung", "Paired-end, Read-Länge 150 bp, mittlere Abdeckung 720x")
			.ngs(NgsPartType.TMB, "wert", "4.4", "interpretation", "L", "bemerkung", "4.4 Mut/Mb, niedrig")
			.ngs(NgsPartType.HRD_SCORE, "wert", "7", "interpretation", "L", "loh", "3", "tai", "2", "lst", "2",
					"bemerkung", "7, niedrig")
			.ngs(NgsPartType.BRCANESS, "wert", "0.03", "interpretation", "L", "bemerkung", "nicht nachgewiesen")
			.ngs(NgsPartType.MSI, "wert", "1.5", "interpretation", "LA14122-8", "methode", "bioinformatic",
					"bemerkung", "MSS")
			.ngs(NgsPartType.RNA_SEQ, "gen", "BRAF", "ensemblId", "ENSG00000157764", "entrezId", "673",
					"variantenId", "RNA-CRC-1", "transcriptsPerMillion", "14.6",
					"tissueCorrectedExpression", "false", "rawCounts", "1310", "librarySize", "28000000",
					"cohortRanking", "54", "bemerkung", "keine auffällige Überexpression")
			.ngs(NgsPartType.PLOIDIE, "kopienanzahl", "2", "interpretation", "L", "bemerkung", "2.0")
			.add(EpisodePartType.BESCHLUSS_THERAPIEPLAN, "erstellungsdatum", "2026-04-09", "protokollauszug",
					"BRAF V600E, MSS; Empfehlung Encorafenib + Cetuximab.", "statusBegruendung",
					"Therapieempfehlung ausgesprochen.")
			.add(EpisodePartType.FOLLOWUP, "erfassungsdatum", "2026-07-20", "followUpStatus", "therapy-started",
					"systemischeTherapie", "encorafenib-cetuximab")
			.build());
		episodes.put("SAMPLE-BC-01", new Builder(LocalDate.of(2025, 11, 10))
			.add(EpisodePartType.EINWILLIGUNG, "status", "373066001")
			.add(EpisodePartType.VORTHERAPIE, "zulassungsstatus", "approved", "therapielinie", "1", "startdatum",
					"2024-03-04", "enddatum", "2025-09-29", "wirkstoffe", "Letrozol, Palbociclib",
					"systemischeTherapieEndeGrund", "progression", "typKategorie", "Endokrine Therapie + CDK4/6")
			.add(EpisodePartType.VORTHERAPIE, "zulassungsstatus", "approved", "therapielinie", "2", "startdatum",
					"2025-10-06", "wirkstoffe", "Paclitaxel", "typKategorie", "Chemotherapie")
			.add(EpisodePartType.ECOG, "datum", "2025-11-10", "allgemeinerLeistungszustand", "1")
			.add(EpisodePartType.ECOG, "datum", "2026-03-30", "allgemeinerLeistungszustand", "3")
			.add(EpisodePartType.PROBE, "tumorzellgehaltMethode", "histologic", "tumorzellgehaltWert", "80")
			.add(EpisodePartType.MOLEKULAR_PATHOLOGIE_BEFUND, "artDiagnostik", "IHC")
			.add(EpisodePartType.NGS_BERICHT, "erstellungsdatum", "2025-11-28",
					"einfacheVariante", "PIK3CA p.H1047R")
			.ngs(NgsPartType.DNA_FUSION, "bemerkung", "keine nachgewiesen")
			.ngs(NgsPartType.RNA_FUSION, "bemerkung", "keine nachgewiesen")
			.ngs(NgsPartType.COPY_NUMBER_VARIANTE, "chromosom", "LA21264-9", "positionStart", "69641156",
					"positionEnde", "69654474", "betroffeneGene", "HGNC:1582 CCND1", "type", "high-level-gain", "totalCn", "12",
					"relativeCn", "4.6", "cna", "11", "cnb", "1", "reportedFocality", "100", "copyNumberNeutralLoh", "LA32-8",
					"variantenId", "BC-CNV-1")
			.ngs(NgsPartType.NGS_METADATEN, "artSequenzierungCode", "tngs", "erstellungsdatum", "2025-11-26",
					"referenzgenom", "GRCh38", "fragmentierung", "Ultraschall", "pipeline", "nf-core/sarek 3.4",
					"bemerkung", "Panel-Sequenzierung (DNA und RNA), Referenzgenom GRCh38")
			.ngs(NgsPartType.SEQUENZIERKIT, "hersteller", "Illumina", "bezeichnung", "NovaSeq 6000 S1 Reagent Kit v1.5")
			.ngs(NgsPartType.LIBRARY_PRAEPARATIONSKIT, "hersteller", "Illumina", "bezeichnung", "TruSight Oncology 500")
			.ngs(NgsPartType.SEQUENZIERGERAET, "modell", "NovaSeq 6000", "hersteller", "Illumina")
			.ngs(NgsPartType.NGS_QC, "sequencingReadType", "Paired-end", "readLaenge", "150",
					"lueckenstatistik", "0.8", "leseTiefe", "780", "abdeckung", "98.2",
					"beschreibung", "Paired-end, Read-Länge 150 bp, mittlere Abdeckung 780x")
			.ngs(NgsPartType.TMB, "wert", "2.8", "interpretation", "L", "bemerkung", "2.8 Mut/Mb, niedrig")
			.ngs(NgsPartType.HRD_SCORE, "wert", "18", "interpretation", "L", "loh", "7", "tai", "5", "lst", "6",
					"bemerkung", "18, niedrig")
			.ngs(NgsPartType.BRCANESS, "wert", "0.11", "interpretation", "L", "bemerkung", "nicht nachgewiesen")
			.ngs(NgsPartType.MSI, "wert", "1.1", "interpretation", "LA14122-8", "methode", "bioinformatic",
					"bemerkung", "MSS")
			.ngs(NgsPartType.RNA_SEQ, "gen", "ESR1", "ensemblId", "ENSG00000091831", "entrezId", "2099",
					"variantenId", "RNA-BC-1", "transcriptsPerMillion", "187.9", "tissueCorrectedExpression", "true",
					"rawCounts", "11240", "librarySize", "30000000", "cohortRanking", "6",
					"bemerkung", "ESR1 überexprimiert")
			.ngs(NgsPartType.PLOIDIE, "kopienanzahl", "2.6", "interpretation", "I", "bemerkung", "2.6")
			.add(EpisodePartType.BESCHLUSS_THERAPIEPLAN, "erstellungsdatum", "2025-12-04", "protokollauszug",
					"PIK3CA H1047R; Empfehlung Alpelisib + Fulvestrant.", "statusBegruendung",
					"Therapieempfehlung ausgesprochen.")
			.add(EpisodePartType.FOLLOWUP, "erfassungsdatum", "2026-04-02", "followUpStatus", "patient-deceased",
					"grundNichtUmsetzung", "patient-death")
			.build());
		return episodes;
	}

	private static final class Builder {

		private final LocalDate anmeldedatum;

		private final Map<EpisodePartType, List<EpisodePartRow>> parts = new EnumMap<>(EpisodePartType.class);

		private final List<Map<NgsPartType, List<EpisodePartRow>>> ngsParts = new ArrayList<>();

		Builder(LocalDate anmeldedatum) {
			this.anmeldedatum = anmeldedatum;
		}

		/** One entry: alternating field keys and values. */
		Builder add(EpisodePartType type, String... keysAndValues) {
			parts.computeIfAbsent(type, t -> new ArrayList<>()).add(row(keysAndValues));
			if (type == EpisodePartType.NGS_BERICHT) {
				ngsParts.add(new EnumMap<>(NgsPartType.class));
			}
			return this;
		}

		/** One entry of a structured part of the NGS-Bericht added last. */
		Builder ngs(NgsPartType type, String... keysAndValues) {
			ngsParts.get(ngsParts.size() - 1).computeIfAbsent(type, t -> new ArrayList<>()).add(row(keysAndValues));
			return this;
		}

		private static EpisodePartRow row(String... keysAndValues) {
			Map<String, String> values = new LinkedHashMap<>();
			for (int i = 0; i < keysAndValues.length; i += 2) {
				values.put(keysAndValues[i], keysAndValues[i + 1]);
			}
			return new EpisodePartRow(null, values);
		}

		SampleEpisode build() {
			return new SampleEpisode(anmeldedatum, parts, ngsParts);
		}
	}
}
