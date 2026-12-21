package de.example.notes.mtbdiagnosis.service;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.Observation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Transactional;

import ca.uhn.fhir.context.FhirContext;
import de.example.notes.mtbdiagnosis.dto.mii.MiiDiagnoseTumorausbreitung;
import de.example.notes.mtbdiagnosis.repository.MtbDiagnosisRepository;
import de.example.notes.mtbdiagnosis.domain.tumorboard.EpisodeOfCare;
import de.example.notes.mtbdiagnosis.repository.EpisodeOfCareRepository;
import de.example.notes.mtbdiagnosis.dto.mii.MiiTumorausbreitung;
import de.example.notes.mtbdiagnosis.dto.mii.MiiWhoGradTumorZns;
import dev.pcvolkmer.mv64e.model.MtbDiagnosis;
import dev.pcvolkmer.mv64e.model.Patient;

/**
 * Exports one stored diagnosis with its patient as FHIR R4 XML: a {@code Bundle} of type
 * {@code collection} with the {@code Patient} and the {@code Condition} (MTB-109), followed by one
 * {@code Observation} per MII Tumorausbreitung (MTB-110) and one for the MII WHO grade ZNS (MTB-111), each
 * referenced from {@code Condition.stage}. The resources claim the MII profiles checked by the MII FHIR
 * validator (MTB-118); see the mappers for when a profile is claimed.
 */
@Service
@Transactional(readOnly = true)
public class MtbFhirExportService {

	private final MtbDiagnosisService diagnoses;

	private final MtbFhirMapper mapper;

	private final MiiTumorausbreitungFhirMapper tumorausbreitungMapper;

	private final MiiWhoGradZnsFhirMapper whoGradZnsMapper;

	private final FhirContext fhirContext;

	private final MtbDiagnosisRepository repository;

	private final EpisodePartsFhirMapper partsMapper;

	private final EpisodeOfCareRepository episodes;

	public MtbFhirExportService(MtbDiagnosisService diagnoses, MtbFhirMapper mapper,
			MiiTumorausbreitungFhirMapper tumorausbreitungMapper, MiiWhoGradZnsFhirMapper whoGradZnsMapper,
			FhirContext fhirContext, MtbDiagnosisRepository repository, EpisodePartsFhirMapper partsMapper,
			EpisodeOfCareRepository episodes) {
		this.repository = repository;
		this.episodes = episodes;
		this.partsMapper = partsMapper;
		this.diagnoses = diagnoses;
		this.mapper = mapper;
		this.tumorausbreitungMapper = tumorausbreitungMapper;
		this.whoGradZnsMapper = whoGradZnsMapper;
		this.fhirContext = fhirContext;
	}

	/**
	 * The diagnosis {@code pk} and its patient as FHIR resources in a collection Bundle; MTB-125: with the Einwilligung,
	 * ECOG, Probe and NGS-Bericht (MTB-129) entries of the diagnosis' episode of care.
	 */
	@Transactional(readOnly = true)
	public Bundle toBundle(Long pk) {
		MtbDiagnosis diagnosis = diagnoses.get(pk);
		String patientId = diagnosis.getPatient() == null ? null : diagnosis.getPatient().getId();
		Bundle bundle = newBundle();
		String patientUrl = addPatient(bundle, patientId);
		addDiagnosis(bundle, pk, diagnosis, patientUrl);

		repository.findById(pk)
			.map(entity -> entity.getEpisodeOfCare())
			.ifPresent(episode -> partsMapper.entries(episode, patientUrl).forEach(bundle::addEntry));
		return bundle;
	}

	/**
	 * MTB-128: the whole Molekulares Tumorboard (episode of care) {@code episodePk} as a collection Bundle: its patient,
	 * every diagnosis (oldest first) with its Tumorausbreitung and WHO grade, and the Einwilligung, ECOG, Probe
	 * and NGS-Bericht (MTB-129)
	 * entries, with the same resources and ids as the diagnosis export. Vortherapie and the other parts have no FHIR
	 * mapping yet. Throws {@link EpisodeNotFoundException} for an unknown episode.
	 */
	@Transactional(readOnly = true)
	public Bundle toEpisodeBundle(Long episodePk) {
		EpisodeOfCare episode = episodes.findById(episodePk).orElseThrow(() -> new EpisodeNotFoundException(episodePk));
		Bundle bundle = newBundle();
		String patientUrl = addPatient(bundle, episode.getPatient() == null ? null : episode.getPatient().getPatientId());
		for (de.example.notes.mtbdiagnosis.domain.MtbDiagnosis entity : repository
			.findByEpisodeOfCare_PkOrderByPkAsc(episodePk)) {
			addDiagnosis(bundle, entity.getPk(), diagnoses.get(entity.getPk()), patientUrl);
		}
		partsMapper.entries(episode, patientUrl).forEach(bundle::addEntry);
		return bundle;
	}

	/** MTB-128: the Molekulares Tumorboard {@code episodePk} as FHIR XML, file name {@code MTB-tumorboard-<pk>.xml}. */
	public FhirXmlExport exportEpisodeXml(Long episodePk) {
		String xml = fhirContext.newXmlParser().setPrettyPrint(true).encodeResourceToString(toEpisodeBundle(episodePk));
		return new FhirXmlExport("MTB-tumorboard-" + episodePk + ".xml", xml.getBytes(StandardCharsets.UTF_8));
	}

	private static Bundle newBundle() {
		Bundle bundle = new Bundle().setType(Bundle.BundleType.COLLECTION);
		bundle.setTimestamp(new Date());
		return bundle;
	}

	/** Adds the patient with this ID (stored data, or only the ID); returns its urn:uuid reference. */
	private String addPatient(Bundle bundle, String patientId) {
		Patient patient = diagnoses.getPatient(patientId);
		String patientUrl = "urn:uuid:" + mapper.patientResourceId(patient.getId());
		bundle.addEntry().setFullUrl(patientUrl).setResource(mapper.toFhirPatient(patient));
		return patientUrl;
	}

	/** Adds diagnosis {@code pk} as Condition with its Tumorausbreitung and WHO grade Observations. */
	private void addDiagnosis(Bundle bundle, Long pk, MtbDiagnosis diagnosis, String patientUrl) {
		Condition condition = mapper.toFhirCondition(diagnosis, patientUrl);
		bundle.addEntry().setFullUrl("urn:uuid:" + condition.getIdElement().getIdPart()).setResource(condition);

		MiiDiagnoseTumorausbreitung tumorausbreitung = diagnoses.getTumorausbreitung(pk);
		for (MiiTumorausbreitung t : new MiiTumorausbreitung[] { tumorausbreitung.getErstdiagnose(),
				tumorausbreitung.getMolekularesTumorboard() }) {
			if (t.isEmpty()) {
				continue;
			}
			String id = tumorausbreitungMapper.observationId(diagnosis.getId(), t.getZeitpunkt());
			Observation observation = tumorausbreitungMapper.toObservation(t, id, patientUrl);
			tumorausbreitungMapper.addStage(condition, t.getZeitpunkt(), "urn:uuid:" + id);
			bundle.addEntry().setFullUrl("urn:uuid:" + id).setResource(observation);
		}

		MiiWhoGradTumorZns whoGradZns = diagnoses.getWhoGradZns(pk);
		if (!whoGradZns.isEmpty()) {
			String id = whoGradZnsMapper.observationId(diagnosis.getId());
			whoGradZnsMapper.addStage(condition, "urn:uuid:" + id);
			bundle.addEntry()
				.setFullUrl("urn:uuid:" + id)
				.setResource(whoGradZnsMapper.toObservation(whoGradZns, id, patientUrl));
		}
	}

	public FhirXmlExport exportXml(Long pk) {
		Bundle bundle = toBundle(pk);
		String xml = fhirContext.newXmlParser().setPrettyPrint(true).encodeResourceToString(bundle);
		// The diagnosis ID (the Condition's identifier), not its resource id, which may be derived from it.
		String id = ((Condition) bundle.getEntry().get(1).getResource()).getIdentifierFirstRep().getValue();
		String name = "MTB-diagnosis-" + (id == null ? pk.toString() : id);
		return new FhirXmlExport(name + ".xml", xml.getBytes(StandardCharsets.UTF_8));
	}
}
