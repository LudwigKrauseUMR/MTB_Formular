package de.example.notes.mtbdiagnosis.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartRow;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartType;

/**
 * MTB-122: example episode data for the sample cases of {@link SampleData} (fictitious): Anmeldedatum and entries for
 * every first-degree part, entered as the strings of the simple forms. Codes are plain codes (MV64e style), not
 * checked against MII value sets yet. MTB-125: Einwilligung (SNOMED yes/no), ECOG (with its score) and Probe
 * (Tumorzellgehalt in %, method code) are valid for their FHIR profiles. MTB-129/MTB-130: NGS-Bericht with a simple text
 * for each of its direct parts.
 */
final class SampleEpisodes {

	record SampleEpisode(LocalDate anmeldedatum, Map<EpisodePartType, List<EpisodePartRow>> parts) {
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
					"ngsQc", "Paired-end, Read-Länge 150 bp",
					"ngsMetadaten", "Panel-Sequenzierung, Referenzgenom GRCh38",
					"tmb", "3.2 Mut/Mb, niedrig",
					"hrdScore", "12, niedrig",
					"brcaness", "nicht nachgewiesen",
					"msi", "MSS",
					"einfacheVariante", "TERT c.-124C>T",
					"rnaSeq", "EGFR überexprimiert",
					"rnaFusion", "keine nachgewiesen",
					"dnaFusion", "keine nachgewiesen",
					"ploidie", "2.1",
					"cnv", "EGFR-Amplifikation; CDKN2A/B-Deletion")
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
					"ngsQc", "Paired-end, Read-Länge 150 bp, mittlere Abdeckung 850x",
					"ngsMetadaten", "Panel-Sequenzierung (DNA), Referenzgenom GRCh38",
					"tmb", "5.1 Mut/Mb, niedrig",
					"hrdScore", "9, niedrig",
					"brcaness", "nicht nachgewiesen",
					"msi", "MSS",
					"einfacheVariante", "EGFR Exon-19-Deletion p.E746_A750del",
					"rnaSeq", "nicht bestimmt (DNA-Panel)",
					"rnaFusion", "nicht bestimmt (DNA-Panel)",
					"dnaFusion", "keine nachgewiesen",
					"ploidie", "2.3",
					"cnv", "EGFR-Amplifikation")
			.add(EpisodePartType.NGS_BERICHT, "erstellungsdatum", "2026-05-27",
					"ngsQc", "Paired-end, Read-Länge 100 bp, 25 Mio. Reads",
					"ngsMetadaten", "RNA-Panel",
					"tmb", "nicht bestimmt (RNA-Panel)",
					"hrdScore", "nicht bestimmt (RNA-Panel)",
					"brcaness", "nicht bestimmt (RNA-Panel)",
					"msi", "nicht bestimmt (RNA-Panel)",
					"einfacheVariante", "EGFR Exon-19-Deletion auf RNA-Ebene bestätigt",
					"rnaSeq", "EGFR überexprimiert",
					"rnaFusion", "keine ALK-, ROS1- oder RET-Fusion nachgewiesen",
					"dnaFusion", "nicht bestimmt (RNA-Panel)",
					"ploidie", "nicht bestimmt (RNA-Panel)",
					"cnv", "nicht bestimmt (RNA-Panel)")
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
					"ngsQc", "Paired-end, Read-Länge 150 bp, mittlere Abdeckung 720x",
					"ngsMetadaten", "Panel-Sequenzierung (DNA und RNA), Referenzgenom GRCh38",
					"tmb", "4.4 Mut/Mb, niedrig",
					"hrdScore", "7, niedrig",
					"brcaness", "nicht nachgewiesen",
					"msi", "MSS",
					"einfacheVariante", "BRAF p.V600E",
					"rnaSeq", "keine auffällige Überexpression",
					"rnaFusion", "keine nachgewiesen",
					"dnaFusion", "keine nachgewiesen",
					"ploidie", "2.0",
					"cnv", "keine relevante Kopienzahlveränderung")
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
					"ngsQc", "Paired-end, Read-Länge 150 bp, mittlere Abdeckung 780x",
					"ngsMetadaten", "Panel-Sequenzierung (DNA und RNA), Referenzgenom GRCh38",
					"tmb", "2.8 Mut/Mb, niedrig",
					"hrdScore", "18, niedrig",
					"brcaness", "nicht nachgewiesen",
					"msi", "MSS",
					"einfacheVariante", "PIK3CA p.H1047R",
					"rnaSeq", "ESR1 überexprimiert",
					"rnaFusion", "keine nachgewiesen",
					"dnaFusion", "keine nachgewiesen",
					"ploidie", "2.6",
					"cnv", "CCND1-Amplifikation")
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

		Builder(LocalDate anmeldedatum) {
			this.anmeldedatum = anmeldedatum;
		}

		/** One entry: alternating field keys and values. */
		Builder add(EpisodePartType type, String... keysAndValues) {
			Map<String, String> values = new LinkedHashMap<>();
			for (int i = 0; i < keysAndValues.length; i += 2) {
				values.put(keysAndValues[i], keysAndValues[i + 1]);
			}
			parts.computeIfAbsent(type, t -> new ArrayList<>()).add(new EpisodePartRow(null, values));
			return this;
		}

		SampleEpisode build() {
			return new SampleEpisode(anmeldedatum, parts);
		}
	}
}
