package de.example.notes.mtbdiagnosis.service;

import java.util.LinkedHashMap;
import java.util.Map;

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

	public MtbDiagnosisService(MtbDiagnosisRepository repository, MtbDiagnosisMapper mapper) {
		this.repository = repository;
		this.mapper = mapper;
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

	/** Stores a new diagnosis and returns its technical key. */
	public Long create(dev.pcvolkmer.mv64e.model.MtbDiagnosis diagnosis) {
		String diagnosisId = diagnosis.getId().strip();
		if (repository.existsByDiagnosisId(diagnosisId)) {
			throw new DuplicateDiagnosisIdException(diagnosisId);
		}
		MtbDiagnosis entity = new MtbDiagnosis();
		mapper.copyToEntity(diagnosis, entity);
		return repository.save(entity).getPk();
	}

	public void update(Long pk, dev.pcvolkmer.mv64e.model.MtbDiagnosis diagnosis) {
		MtbDiagnosis entity = load(pk);
		String diagnosisId = diagnosis.getId().strip();
		if (repository.existsByDiagnosisIdAndPkNot(diagnosisId, pk)) {
			throw new DuplicateDiagnosisIdException(diagnosisId);
		}
		mapper.copyToEntity(diagnosis, entity);
	}

	public void delete(Long pk) {
		repository.delete(load(pk));
	}

	private MtbDiagnosis load(Long pk) {
		return repository.findById(pk).orElseThrow(() -> new MtbDiagnosisNotFoundException(pk));
	}
}
