package de.example.notes.mtbdiagnosis.service;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.example.notes.mtbdiagnosis.domain.MtbDiagnosis;
import de.example.notes.mtbdiagnosis.dto.MtbDiagnosisForm;
import de.example.notes.mtbdiagnosis.dto.MtbDiagnosisSummary;
import de.example.notes.mtbdiagnosis.repository.MtbDiagnosisRepository;

@Service
@Transactional
public class MtbDiagnosisService {

	private final MtbDiagnosisRepository repository;

	private final MtbDiagnosisMapper mapper;

	public MtbDiagnosisService(MtbDiagnosisRepository repository, MtbDiagnosisMapper mapper) {
		this.repository = repository;
		this.mapper = mapper;
	}

	@Transactional(readOnly = true)
	public List<MtbDiagnosisSummary> findAll() {
		return repository.findAll(Sort.by(Sort.Direction.DESC, "recordedOn", "pk"))
			.stream()
			.map(mapper::toSummary)
			.toList();
	}

	@Transactional(readOnly = true)
	public MtbDiagnosisForm get(Long pk) {
		return mapper.toForm(load(pk));
	}

	/** Stores a new diagnosis and returns its technical key. */
	public Long create(MtbDiagnosisForm form) {
		String diagnosisId = form.getId().strip();
		if (repository.existsByDiagnosisId(diagnosisId)) {
			throw new DuplicateDiagnosisIdException(diagnosisId);
		}
		MtbDiagnosis entity = new MtbDiagnosis();
		mapper.copyToEntity(form, entity);
		return repository.save(entity).getPk();
	}

	public void update(Long pk, MtbDiagnosisForm form) {
		MtbDiagnosis entity = load(pk);
		String diagnosisId = form.getId().strip();
		if (repository.existsByDiagnosisIdAndPkNot(diagnosisId, pk)) {
			throw new DuplicateDiagnosisIdException(diagnosisId);
		}
		mapper.copyToEntity(form, entity);
	}

	public void delete(Long pk) {
		repository.delete(load(pk));
	}

	private MtbDiagnosis load(Long pk) {
		return repository.findById(pk).orElseThrow(() -> new MtbDiagnosisNotFoundException(pk));
	}
}
