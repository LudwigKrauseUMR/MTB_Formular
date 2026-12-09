package de.example.notes.mtbdiagnosis.service;

import org.springframework.stereotype.Component;

import de.example.notes.mtbdiagnosis.domain.MtbDiagnosis;
import de.example.notes.mtbdiagnosis.dto.mii.MiiWhoGradTumorZns;

/** Maps the MII WHO grade ZNS DTO to and from its column on the {@link MtbDiagnosis} entity. */
@Component
public class MiiWhoGradZnsMapper {

	public void copyToEntity(MiiWhoGradTumorZns dto, MtbDiagnosis target) {
		target.setWhoGradZnsSnomed(dto == null || dto.isEmpty() ? null : dto.getGrad());
	}

	public MiiWhoGradTumorZns toDto(MtbDiagnosis entity) {
		return new MiiWhoGradTumorZns(entity.getWhoGradZnsSnomed());
	}
}
