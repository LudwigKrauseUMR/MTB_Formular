package de.example.notes.mtbdiagnosis.service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.example.notes.mtbdiagnosis.domain.tumorboard.Brcaness;
import de.example.notes.mtbdiagnosis.domain.tumorboard.EpisodeOfCare;
import de.example.notes.mtbdiagnosis.domain.tumorboard.HrdScore;
import de.example.notes.mtbdiagnosis.domain.tumorboard.Msi;
import de.example.notes.mtbdiagnosis.domain.tumorboard.NgsBericht;
import de.example.notes.mtbdiagnosis.domain.tumorboard.NgsMetadaten;
import de.example.notes.mtbdiagnosis.domain.tumorboard.Sequenzierkit;
import de.example.notes.mtbdiagnosis.domain.tumorboard.LibraryPraeparationskit;
import de.example.notes.mtbdiagnosis.domain.tumorboard.Sequenziergeraet;
import de.example.notes.mtbdiagnosis.domain.tumorboard.DnaFusion;
import de.example.notes.mtbdiagnosis.domain.tumorboard.RnaFusion;
import de.example.notes.mtbdiagnosis.domain.tumorboard.CopyNumberVariante;
import de.example.notes.mtbdiagnosis.domain.tumorboard.EinfacheVariante;
import de.example.notes.mtbdiagnosis.domain.tumorboard.NgsQc;
import de.example.notes.mtbdiagnosis.domain.tumorboard.Ploidie;
import de.example.notes.mtbdiagnosis.domain.tumorboard.RnaSeq;
import de.example.notes.mtbdiagnosis.domain.tumorboard.Tmb;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartRow;
import de.example.notes.mtbdiagnosis.dto.episode.NgsBerichtParts;
import de.example.notes.mtbdiagnosis.dto.episode.NgsPartType;
import de.example.notes.mtbdiagnosis.repository.EpisodeOfCareRepository;

/**
 * MTB-131: the structured parts of the NGS-Berichte of an episode of care ({@link NgsPartType}), each in its own table
 * and edited in its own form.
 */
@Service
@Transactional
public class NgsBerichtService {

	private final EpisodeOfCareRepository episodes;

	public NgsBerichtService(EpisodeOfCareRepository episodes) {
		this.episodes = episodes;
	}

	/** The stored NGS-Berichte of episode {@code episodePk} with their structured parts, in the order of the page. */
	@Transactional(readOnly = true)
	public List<NgsBerichtParts> getAll(Long episodePk) {
		return load(episodePk).getNgsBerichte().stream().map(bericht -> {
			Map<NgsPartType, List<EpisodePartRow>> parts = new EnumMap<>(NgsPartType.class);
			for (NgsPartType type : NgsPartType.values()) {
				parts.put(type, PartRows.read(parts(bericht, type), type.getFields()));
			}
			return new NgsBerichtParts(bericht.getPk(), bericht.getErstellungsdatum(), parts);
		}).toList();
	}

	/**
	 * Replaces the entries of one part of an NGS-Bericht with {@code rows}; rows without any value are not stored. The
	 * values must be valid for their field ({@link PartValues#problem}).
	 */
	public void saveParts(Long episodePk, Long berichtPk, NgsPartType type, List<EpisodePartRow> rows) {
		NgsBericht bericht = load(episodePk).getNgsBerichte()
			.stream()
			.filter(b -> b.getPk().equals(berichtPk))
			.findFirst()
			.orElseThrow(() -> new NgsBerichtNotFoundException(episodePk, berichtPk));
		List<EpisodePartRow> filled = rows.stream().filter(NgsBerichtService::hasValue).toList();
		if (!type.isMultiple() && filled.size() > 1) {
			throw new IllegalArgumentException("An NGS-Bericht has at most one " + type.getLabel());
		}
		write(bericht, type, filled);
		episodes.flush();
	}

	/**
	 * Moves the simple texts of NGS-Berichte stored before MTB-131 (columns {@code mtb_ngs_bericht.tmb} and so on; MTB-135
	 * also {@code ngs_metadaten}; MTB-136 {@code dna_fusion}, {@code rna_fusion}, {@code cnv}; MTB-139
	 * {@code einfache_variante}) to a
	 * new entry of their part, as Bemerkung (NGS-QC: Beschreibung), so nothing entered is lost; numbers are not guessed
	 * from the text. A text whose part already has an entry stays where it is. Returns how many texts were moved.
	 */
	public int moveTextsToParts() {
		int moved = 0;
		for (EpisodeOfCare episode : episodes.findAll()) {
			for (NgsBericht bericht : episode.getNgsBerichte()) {
				for (NgsPartType type : NgsPartType.values()) {
					String text = text(type).apply(bericht);
					if (text == null || !parts(bericht, type).isEmpty()) {
						continue;
					}
					if (!text.isBlank()) {
						write(bericht, type, List.of(new EpisodePartRow(null, Map.of(remark(type), text))));
						moved++;
					}
					clearText(type).accept(bericht, null);
				}
			}
		}
		episodes.flush();
		return moved;
	}

	/** Replaces the entries of one part with {@code rows}. */
	static void write(NgsBericht bericht, NgsPartType type, List<EpisodePartRow> rows) {
		NgsMetadaten metadaten = metadaten(bericht);
		if (type.isDevice()) {
			// MTB-135: kits and the sequencer belong to the NGS_Metadaten, which are created when needed.
			if (metadaten == null) {
				if (rows.isEmpty()) {
					return;
				}
				metadaten = new NgsMetadaten();
				metadaten.setNgsBericht(bericht);
				bericht.getNgsMetadatenEintraege().add(metadaten);
			}
			PartRows.write(parts(bericht, type), rows, type.getFields(), factory(type), "ngsMetadaten", metadaten);
			return;
		}
		List<EpisodePartRow> kept = rows;
		if (type == NgsPartType.NGS_METADATEN && rows.isEmpty() && metadaten != null && hasDevices(metadaten)) {
			// Emptying the NGS_Metadaten form keeps its kits and sequencer: only its own fields are cleared.
			kept = List.of(new EpisodePartRow(metadaten.getPk(), Map.of()));
		}
		PartRows.write(parts(bericht, type), kept, type.getFields(), factory(type), "ngsBericht", bericht);
		// MTB-136: partners and position ranges are stored only with values.
		bericht.getDnaFusions().forEach(DnaFusion::removeEmptyPartners);
		bericht.getRnaFusions().forEach(RnaFusion::removeEmptyPartners);
		bericht.getCopyNumberVarianten().forEach(CopyNumberVariante::removeEmptyPositionsbereiche);
		bericht.getEinfacheVarianten().forEach(EinfacheVariante::removeEmptyGeneAndPosition);
	}

	/** The NGS_Metadaten of a report (at most one), or null. */
	static NgsMetadaten metadaten(NgsBericht bericht) {
		return bericht.getNgsMetadatenEintraege().isEmpty() ? null : bericht.getNgsMetadatenEintraege().get(0);
	}

	private static boolean hasDevices(NgsMetadaten metadaten) {
		return !metadaten.getSequenzierkits().isEmpty() || !metadaten.getLibraryPraeparationskits().isEmpty()
				|| !metadaten.getSequenziergeraete().isEmpty();
	}

	/** The free text field of a part. */
	static String remark(NgsPartType type) {
		return type == NgsPartType.NGS_QC ? "beschreibung" : "bemerkung";
	}

	static boolean hasValue(EpisodePartRow row) {
		return row.getValues().values().stream().anyMatch(value -> value != null && !value.isBlank());
	}

	@SuppressWarnings("unchecked")
	static List<Object> parts(NgsBericht bericht, NgsPartType type) {
		List<?> parts = switch (type) {
			case DNA_FUSION -> bericht.getDnaFusions();
			case RNA_FUSION -> bericht.getRnaFusions();
			case COPY_NUMBER_VARIANTE -> bericht.getCopyNumberVarianten();
			case EINFACHE_VARIANTE -> bericht.getEinfacheVarianten();
			case NGS_METADATEN -> bericht.getNgsMetadatenEintraege();
			case SEQUENZIERKIT -> metadaten(bericht) == null ? List.of() : metadaten(bericht).getSequenzierkits();
			case LIBRARY_PRAEPARATIONSKIT -> metadaten(bericht) == null ? List.of()
					: metadaten(bericht).getLibraryPraeparationskits();
			case SEQUENZIERGERAET -> metadaten(bericht) == null ? List.of() : metadaten(bericht).getSequenziergeraete();
			case NGS_QC -> bericht.getNgsQcs();
			case TMB -> bericht.getTmbs();
			case HRD_SCORE -> bericht.getHrdScores();
			case BRCANESS -> bericht.getBrcanessEintraege();
			case MSI -> bericht.getMsis();
			case RNA_SEQ -> bericht.getRnaSeqs();
			case PLOIDIE -> bericht.getPloidien();
		};
		return (List<Object>) parts;
	}

	private static Supplier<Object> factory(NgsPartType type) {
		return switch (type) {
			case DNA_FUSION -> DnaFusion::new;
			case RNA_FUSION -> RnaFusion::new;
			case COPY_NUMBER_VARIANTE -> CopyNumberVariante::new;
			case EINFACHE_VARIANTE -> EinfacheVariante::new;
			case NGS_METADATEN -> NgsMetadaten::new;
			case SEQUENZIERKIT -> Sequenzierkit::new;
			case LIBRARY_PRAEPARATIONSKIT -> LibraryPraeparationskit::new;
			case SEQUENZIERGERAET -> Sequenziergeraet::new;
			case NGS_QC -> NgsQc::new;
			case TMB -> Tmb::new;
			case HRD_SCORE -> HrdScore::new;
			case BRCANESS -> Brcaness::new;
			case MSI -> Msi::new;
			case RNA_SEQ -> RnaSeq::new;
			case PLOIDIE -> Ploidie::new;
		};
	}

	private static Function<NgsBericht, String> text(NgsPartType type) {
		return switch (type) {
			case DNA_FUSION -> NgsBericht::getDnaFusion;
			case RNA_FUSION -> NgsBericht::getRnaFusion;
			case COPY_NUMBER_VARIANTE -> NgsBericht::getCnv;
			case EINFACHE_VARIANTE -> NgsBericht::getEinfacheVariante;
			case NGS_METADATEN -> NgsBericht::getNgsMetadaten;
			case SEQUENZIERKIT, LIBRARY_PRAEPARATIONSKIT, SEQUENZIERGERAET -> bericht -> null;
			case NGS_QC -> NgsBericht::getNgsQc;
			case TMB -> NgsBericht::getTmb;
			case HRD_SCORE -> NgsBericht::getHrdScore;
			case BRCANESS -> NgsBericht::getBrcaness;
			case MSI -> NgsBericht::getMsi;
			case RNA_SEQ -> NgsBericht::getRnaSeq;
			case PLOIDIE -> NgsBericht::getPloidie;
		};
	}

	private static BiConsumer<NgsBericht, String> clearText(NgsPartType type) {
		return switch (type) {
			case DNA_FUSION -> NgsBericht::setDnaFusion;
			case RNA_FUSION -> NgsBericht::setRnaFusion;
			case COPY_NUMBER_VARIANTE -> NgsBericht::setCnv;
			case EINFACHE_VARIANTE -> NgsBericht::setEinfacheVariante;
			case NGS_METADATEN -> NgsBericht::setNgsMetadaten;
			case SEQUENZIERKIT, LIBRARY_PRAEPARATIONSKIT, SEQUENZIERGERAET -> (bericht, text) -> {
			};
			case NGS_QC -> NgsBericht::setNgsQc;
			case TMB -> NgsBericht::setTmb;
			case HRD_SCORE -> NgsBericht::setHrdScore;
			case BRCANESS -> NgsBericht::setBrcaness;
			case MSI -> NgsBericht::setMsi;
			case RNA_SEQ -> NgsBericht::setRnaSeq;
			case PLOIDIE -> NgsBericht::setPloidie;
		};
	}

	private EpisodeOfCare load(Long pk) {
		return episodes.findById(pk).orElseThrow(() -> new EpisodeNotFoundException(pk));
	}
}
