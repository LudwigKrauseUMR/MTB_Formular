package de.example.notes.mtbdiagnosis.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.example.notes.mtbdiagnosis.domain.MtbDiagnosis;
import de.example.notes.mtbdiagnosis.repository.MtbDiagnosisRepository;

/** Stores and reads diagnoses; callers work with the MV64e DTO {@link dev.pcvolkmer.mv64e.model.MtbDiagnosis}. */
@Service
@Transactional
public class MtbDiagnosisService {

	private final MtbDiagnosisRepository repository;

	private final MtbDiagnosisMapper mapper;

	private final MtbDiagnosisFhirExporter fhirExporter;

	public MtbDiagnosisService(MtbDiagnosisRepository repository, MtbDiagnosisMapper mapper,
			MtbDiagnosisFhirExporter fhirExporter) {
		this.repository = repository;
		this.mapper = mapper;
		this.fhirExporter = fhirExporter;
	}

	/** All diagnoses, newest first, keyed by their technical key (used in URLs). */
	@Transactional(readOnly = true)
	public Map<Long, dev.pcvolkmer.mv64e.model.MtbDiagnosis> findAll() {
		Map<Long, dev.pcvolkmer.mv64e.model.MtbDiagnosis> result = new LinkedHashMap<>();
		repository.findAll(Sort.by(Sort.Direction.DESC, "recordedOn", "pk"))
			.forEach(entity -> result.put(entity.getPk(), mapper.toDto(entity)));
		return result;
	}

	@Transactional(readOnly = true)
	public dev.pcvolkmer.mv64e.model.MtbDiagnosis get(Long pk) {
		return mapper.toDto(load(pk));
	}

	/**
	 * Stores a new diagnosis and returns its technical key. The diagnosis ID is generated here (a random
	 * UUID); an ID in {@code diagnosis} is ignored.
	 */
	public Long create(dev.pcvolkmer.mv64e.model.MtbDiagnosis diagnosis) {
		MtbDiagnosis entity = new MtbDiagnosis();
		entity.setDiagnosisId(UUID.randomUUID().toString());
		mapper.copyToEntity(diagnosis, entity);
		return repository.save(entity).getPk();
	}

	/** Replaces the values of a stored diagnosis; its diagnosis ID never changes. */
	public void update(Long pk, dev.pcvolkmer.mv64e.model.MtbDiagnosis diagnosis) {
		mapper.copyToEntity(diagnosis, load(pk));
	}

	/**
	 * The stored diagnosis as FHIR XML {@code Condition} (MII MTB profile Diagnose Primärtumor).
	 * @throws MtbDiagnosisNotExportableException when data the profile requires is missing
	 */
	@Transactional(readOnly = true)
	public FhirXmlExport exportFhirXml(Long pk) {
		dev.pcvolkmer.mv64e.model.MtbDiagnosis diagnosis = get(pk);
		return new FhirXmlExport(fhirExporter.fileName(diagnosis), fhirExporter.toXml(diagnosis));
	}

	/** What a diagnosis lacks for the FHIR XML export; empty when it can be exported. */
	public List<String> missingForFhirExport(dev.pcvolkmer.mv64e.model.MtbDiagnosis diagnosis) {
		return fhirExporter.missingFields(diagnosis);
	}

	public void delete(Long pk) {
		repository.delete(load(pk));
	}

	private MtbDiagnosis load(Long pk) {
		return repository.findById(pk).orElseThrow(() -> new MtbDiagnosisNotFoundException(pk));
	}
}
