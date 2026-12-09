package de.example.notes.mtbdiagnosis.service;

import org.springframework.stereotype.Component;

import de.example.notes.mtbdiagnosis.domain.MtbDiagnosis;
import de.example.notes.mtbdiagnosis.domain.TumorausbreitungValue;
import de.example.notes.mtbdiagnosis.dto.mii.MiiDiagnoseTumorausbreitung;
import de.example.notes.mtbdiagnosis.dto.mii.MiiTumorausbreitung;
import de.example.notes.mtbdiagnosis.dto.mii.MiiTumorausbreitungWert;
import de.example.notes.mtbdiagnosis.dto.mii.MiiTumorausbreitungZeitpunkt;

/** Maps the MII Tumorausbreitung DTOs to and from their columns on the {@link MtbDiagnosis} entity. */
@Component
public class MiiTumorausbreitungMapper {

	public void copyToEntity(MiiDiagnoseTumorausbreitung dto, MtbDiagnosis target) {
		target.setTumorausbreitungErstdiagnose(toValue(dto == null ? null : dto.getErstdiagnose()));
		target.setTumorausbreitungMtb(toValue(dto == null ? null : dto.getMolekularesTumorboard()));
	}

	public MiiDiagnoseTumorausbreitung toDto(MtbDiagnosis entity) {
		return new MiiDiagnoseTumorausbreitung(
				toDto(MiiTumorausbreitungZeitpunkt.ERSTDIAGNOSE, entity.getTumorausbreitungErstdiagnose()),
				toDto(MiiTumorausbreitungZeitpunkt.MOLEKULARES_TUMORBOARD, entity.getTumorausbreitungMtb()));
	}

	private static TumorausbreitungValue toValue(MiiTumorausbreitung dto) {
		if (dto == null || dto.isEmpty()) {
			return null;
		}
		return new TumorausbreitungValue(dto.getDatum(), dto.getWert() == null ? null : dto.getWert().getSnomedCode());
	}

	private static MiiTumorausbreitung toDto(MiiTumorausbreitungZeitpunkt zeitpunkt, TumorausbreitungValue value) {
		if (value == null) {
			return new MiiTumorausbreitung(zeitpunkt);
		}
		return new MiiTumorausbreitung(zeitpunkt, value.getDatum(),
				value.getWertSnomed() == null ? null : MiiTumorausbreitungWert.fromSnomedCode(value.getWertSnomed()));
	}
}
