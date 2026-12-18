package de.example.notes.mtbdiagnosis.service;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import org.springframework.beans.BeanWrapper;
import org.springframework.beans.PropertyAccessorFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.example.notes.mtbdiagnosis.domain.MtbDiagnosis;
import de.example.notes.mtbdiagnosis.domain.MtbPatient;
import de.example.notes.mtbdiagnosis.domain.tumorboard.BeschlussTherapieplan;
import de.example.notes.mtbdiagnosis.domain.tumorboard.Ecog;
import de.example.notes.mtbdiagnosis.domain.tumorboard.Einwilligung;
import de.example.notes.mtbdiagnosis.domain.tumorboard.EpisodeOfCare;
import de.example.notes.mtbdiagnosis.domain.tumorboard.Followup;
import de.example.notes.mtbdiagnosis.domain.tumorboard.MolekularPathologieBefund;
import de.example.notes.mtbdiagnosis.domain.tumorboard.NgsBericht;
import de.example.notes.mtbdiagnosis.domain.tumorboard.Probe;
import de.example.notes.mtbdiagnosis.domain.tumorboard.Vortherapie;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodeForm;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodeNavigation;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartRow;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartType;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodeSummary;
import de.example.notes.mtbdiagnosis.dto.episode.PartField;
import de.example.notes.mtbdiagnosis.dto.patient.PatientNavigation;
import de.example.notes.mtbdiagnosis.repository.EpisodeOfCareRepository;
import de.example.notes.mtbdiagnosis.repository.MtbDiagnosisRepository;
import de.example.notes.mtbdiagnosis.repository.MtbPatientRepository;

/**
 * MTB-122: the MTB episode of care ({@code MTB_EpisodeOfCare}) is the main input; diagnoses and the first-degree parts
 * belong to it. The parts are edited in simple forms: every field is a string, converted by {@link PartValues}.
 *
 * <p>Every diagnosis belongs to an episode of its patient: {@link #episodeFor} picks it when a diagnosis is saved,
 * and {@link #linkDiagnosesWithoutEpisode} links diagnoses stored before MTB-122 at start-up.
 */
@Service
@Transactional
public class EpisodeService {

	private final EpisodeOfCareRepository episodes;

	private final MtbDiagnosisRepository diagnoses;

	private final MtbPatientRepository patients;

	public EpisodeService(EpisodeOfCareRepository episodes, MtbDiagnosisRepository diagnoses,
			MtbPatientRepository patients) {
		this.episodes = episodes;
		this.diagnoses = diagnoses;
		this.patients = patients;
	}

	/** All episodes, newest first. */
	@Transactional(readOnly = true)
	public List<EpisodeSummary> findAll() {
		return episodes.findAllByOrderByPkDesc().stream().map(episode -> {
			int partCount = 0;
			for (EpisodePartType type : EpisodePartType.values()) {
				partCount += parts(episode, type).size();
			}
			return new EpisodeSummary(episode.getPk(), patientId(episode), episode.getAnmeldedatum(),
					diagnoses.findByEpisodeOfCare_PkOrderByPkAsc(episode.getPk()).size(), partCount);
		}).toList();
	}

	@Transactional(readOnly = true)
	public EpisodeForm get(Long pk) {
		EpisodeOfCare episode = load(pk);
		return new EpisodeForm(patientId(episode), episode.getAnmeldedatum());
	}

	/** Stores a new episode for the patient with {@code form.patientId} (created with only its ID when missing). */
	public Long create(EpisodeForm form) {
		String patientId = form.getPatientId().strip();
		MtbPatient patient = patients.findByPatientId(patientId)
			.orElseGet(() -> patients.save(new MtbPatient(patientId)));
		EpisodeOfCare episode = new EpisodeOfCare();
		episode.setPatient(patient);
		episode.setAnmeldedatum(form.getAnmeldedatum());
		return episodes.save(episode).getPk();
	}

	/** Changes the episode's own fields; the patient stays (diagnoses and parts belong to it). */
	public void update(Long pk, EpisodeForm form) {
		load(pk).setAnmeldedatum(form.getAnmeldedatum());
	}

	@Transactional(readOnly = true)
	public EpisodeNavigation navigation(Long pk) {
		EpisodeOfCare episode = load(pk);
		Map<EpisodePartType, Integer> counts = new EnumMap<>(EpisodePartType.class);
		for (EpisodePartType type : EpisodePartType.values()) {
			counts.put(type, parts(episode, type).size());
		}
		List<EpisodeNavigation.DiagnosisLink> links = diagnoses.findByEpisodeOfCare_PkOrderByPkAsc(pk)
			.stream()
			.map(diagnosis -> new EpisodeNavigation.DiagnosisLink(diagnosis.getPk(), label(diagnosis)))
			.toList();
		return new EpisodeNavigation(pk, patientId(episode), episode.getAnmeldedatum(), links, counts);
	}

	/**
	 * MTB-123: the root of the navigation tree, the patient with all its episodes (each with its own subtree); null
	 * when {@code patientId} is null.
	 */
	@Transactional(readOnly = true)
	public PatientNavigation patientNavigation(String patientId) {
		if (patientId == null) {
			return null;
		}
		MtbPatient patient = patients.findByPatientId(patientId).orElse(null);
		if (patient == null) {
			return null;
		}
		List<EpisodeNavigation> list = episodes.findByPatient_PatientIdOrderByPkAsc(patientId)
			.stream()
			.map(episode -> navigation(episode.getPk()))
			.toList();
		return new PatientNavigation(patient.getPk(), patientId, list);
	}

	/** MTB-123: the navigation root of the patient with key {@code patientPk}. */
	@Transactional(readOnly = true)
	public PatientNavigation patientNavigation(Long patientPk) {
		return patientNavigation(patients.findById(patientPk)
			.orElseThrow(() -> new PatientNotFoundException(patientPk))
			.getPatientId());
	}

	/** The navigation of the episode diagnosis {@code diagnosisPk} belongs to; null when it has none. */
	@Transactional(readOnly = true)
	public EpisodeNavigation navigationForDiagnosis(Long diagnosisPk) {
		EpisodeOfCare episode = diagnoses.findById(diagnosisPk)
			.orElseThrow(() -> new MtbDiagnosisNotFoundException(diagnosisPk))
			.getEpisodeOfCare();
		return episode == null ? null : navigation(episode.getPk());
	}

	/** The stored entries of one part type, as form strings. */
	@Transactional(readOnly = true)
	public List<EpisodePartRow> getParts(Long pk, EpisodePartType type) {
		List<EpisodePartRow> rows = new ArrayList<>();
		for (Object part : parts(load(pk), type)) {
			BeanWrapper bean = PropertyAccessorFactory.forBeanPropertyAccess(part);
			Map<String, String> values = new LinkedHashMap<>();
			for (PartField field : type.getFields()) {
				values.put(field.key(), PartValues.format(bean.getPropertyValue(field.key())));
			}
			rows.add(new EpisodePartRow((Long) bean.getPropertyValue("pk"), values));
		}
		return rows;
	}

	/**
	 * Replaces the entries of one part type with {@code rows}: a row with the key of a stored entry updates it, a row
	 * without key adds an entry, and stored entries not in {@code rows} are deleted. The values must be valid for
	 * their field ({@link PartValues#isValid}); unknown keys are ignored.
	 */
	public void saveParts(Long pk, EpisodePartType type, List<EpisodePartRow> rows) {
		EpisodeOfCare episode = load(pk);
		List<Object> stored = parts(episode, type);
		Map<Long, Object> byPk = new LinkedHashMap<>();
		stored.forEach(part -> byPk.put((Long) PropertyAccessorFactory.forBeanPropertyAccess(part).getPropertyValue("pk"), part));
		List<Object> kept = new ArrayList<>();
		for (EpisodePartRow row : rows) {
			Object part = row.getPk() == null ? null : byPk.get(row.getPk());
			if (part == null) {
				part = factory(type).get();
				PropertyAccessorFactory.forBeanPropertyAccess(part).setPropertyValue("episodeOfCare", episode);
			}
			BeanWrapper bean = PropertyAccessorFactory.forBeanPropertyAccess(part);
			for (PartField field : type.getFields()) {
				bean.setPropertyValue(field.key(), PartValues.parse(field.kind(), row.getValues().get(field.key())));
			}
			kept.add(part);
		}
		stored.clear();
		stored.addAll(kept);
		episodes.flush();
	}

	/**
	 * The episode a diagnosis of {@code patient} belongs to: {@code requestedPk} when that episode is the patient's,
	 * else {@code current} when it is the patient's, else the patient's first episode, else a new one.
	 */
	EpisodeOfCare episodeFor(String patientId, Long requestedPk, EpisodeOfCare current) {
		if (requestedPk != null) {
			EpisodeOfCare requested = episodes.findById(requestedPk).orElse(null);
			if (requested != null && patientId.equals(patientId(requested))) {
				return requested;
			}
		}
		if (current != null && patientId.equals(patientId(current))) {
			return current;
		}
		return episodes.findFirstByPatient_PatientIdOrderByPkAsc(patientId).orElseGet(() -> {
			EpisodeOfCare episode = new EpisodeOfCare();
			episode.setPatient(patients.findByPatientId(patientId)
				.orElseGet(() -> patients.save(new MtbPatient(patientId))));
			return episodes.save(episode);
		});
	}

	/** The key of the patient's first episode, creating an empty one when the patient has none. */
	Long episodeOfPatient(String patientId) {
		return episodeFor(patientId, null, null).getPk();
	}

	/** Whether the episode has neither an Anmeldedatum nor any part entry. */
	@Transactional(readOnly = true)
	boolean isEmpty(Long pk) {
		EpisodeOfCare episode = load(pk);
		if (episode.getAnmeldedatum() != null) {
			return false;
		}
		for (EpisodePartType type : EpisodePartType.values()) {
			if (!parts(episode, type).isEmpty()) {
				return false;
			}
		}
		return true;
	}

	/**
	 * Deletes the patient's episodes that have no diagnosis, no Anmeldedatum and no part entry (e.g. created only to
	 * hold a diagnosis that was deleted since).
	 */
	void deleteEmptyEpisodes(String patientId) {
		episodes.findByPatient_PatientIdOrderByPkAsc(patientId)
			.stream()
			.filter(episode -> diagnoses.findByEpisodeOfCare_PkOrderByPkAsc(episode.getPk()).isEmpty())
			.filter(episode -> isEmpty(episode.getPk()))
			.forEach(episodes::delete);
		episodes.flush();
	}

	/** Whether an episode belongs to the patient with this ID (such a patient is kept). */
	boolean hasEpisode(String patientId) {
		return episodes.existsByPatient_PatientId(patientId);
	}

	/**
	 * Links every diagnosis without episode (stored before MTB-122) to an episode of its patient, creating one episode
	 * per patient when needed; returns how many diagnoses were linked. Nothing else of the diagnoses changes.
	 */
	public int linkDiagnosesWithoutEpisode() {
		List<MtbDiagnosis> unlinked = diagnoses.findByEpisodeOfCareIsNull();
		for (MtbDiagnosis diagnosis : unlinked) {
			if (diagnosis.getPatient() != null && diagnosis.getPatient().getId() != null) {
				diagnosis.setEpisodeOfCare(episodeFor(diagnosis.getPatient().getId(), null, null));
			}
		}
		diagnoses.flush();
		return (int) unlinked.stream().filter(diagnosis -> diagnosis.getEpisodeOfCare() != null).count();
	}

	@SuppressWarnings("unchecked")
	static List<Object> parts(EpisodeOfCare episode, EpisodePartType type) {
		List<?> parts = switch (type) {
			case EINWILLIGUNG -> episode.getEinwilligungen();
			case VORTHERAPIE -> episode.getVortherapien();
			case ECOG -> episode.getEcogs();
			case PROBE -> episode.getProben();
			case MOLEKULAR_PATHOLOGIE_BEFUND -> episode.getMolekularPathologieBefunde();
			case NGS_BERICHT -> episode.getNgsBerichte();
			case BESCHLUSS_THERAPIEPLAN -> episode.getBeschluesse();
			case FOLLOWUP -> episode.getFollowups();
		};
		return (List<Object>) parts;
	}

	private static Supplier<Object> factory(EpisodePartType type) {
		return switch (type) {
			case EINWILLIGUNG -> Einwilligung::new;
			case VORTHERAPIE -> Vortherapie::new;
			case ECOG -> Ecog::new;
			case PROBE -> Probe::new;
			case MOLEKULAR_PATHOLOGIE_BEFUND -> MolekularPathologieBefund::new;
			case NGS_BERICHT -> NgsBericht::new;
			case BESCHLUSS_THERAPIEPLAN -> BeschlussTherapieplan::new;
			case FOLLOWUP -> Followup::new;
		};
	}

	private static String label(MtbDiagnosis diagnosis) {
		if (diagnosis.getCode() != null && diagnosis.getCode().getCode() != null) {
			return diagnosis.getCode().getCode();
		}
		return "Diagnosis " + diagnosis.getPk();
	}

	private static String patientId(EpisodeOfCare episode) {
		return episode.getPatient() == null ? null : episode.getPatient().getPatientId();
	}

	private EpisodeOfCare load(Long pk) {
		return episodes.findById(pk).orElseThrow(() -> new EpisodeNotFoundException(pk));
	}
}
