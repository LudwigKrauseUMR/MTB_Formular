package de.example.notes.mtbdiagnosis.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

import org.springframework.stereotype.Component;

import de.example.notes.mtbdiagnosis.domain.AgeUnitCode;
import de.example.notes.mtbdiagnosis.domain.CodedValue;
import de.example.notes.mtbdiagnosis.domain.CodingValue;
import de.example.notes.mtbdiagnosis.domain.GenderCode;
import de.example.notes.mtbdiagnosis.domain.HealthInsuranceTypeCode;
import de.example.notes.mtbdiagnosis.domain.MtbPatient;
import de.example.notes.mtbdiagnosis.domain.ReferenceValue;
import de.example.notes.mtbdiagnosis.domain.VitalStatusCode;
import dev.pcvolkmer.mv64e.model.Age;
import dev.pcvolkmer.mv64e.model.Coding;
import dev.pcvolkmer.mv64e.model.GenderCoding;
import dev.pcvolkmer.mv64e.model.HealthInsuranceTypeCoding;
import dev.pcvolkmer.mv64e.model.Patient;
import dev.pcvolkmer.mv64e.model.PatientAddress;
import dev.pcvolkmer.mv64e.model.PatientHealthInsurance;
import dev.pcvolkmer.mv64e.model.Reference;
import dev.pcvolkmer.mv64e.model.VitalStatusCoding;

/**
 * Maps between the MV64e DTO {@link Patient} and the entity {@link MtbPatient}. Dates use the JVM
 * default time zone, as in {@link MtbDiagnosisMapper} (decision 0004).
 */
@Component
public class MtbPatientMapper {

	private static final ZoneId ZONE = ZoneId.systemDefault();

	/** Copies all DTO values except the patient ID (the entity's natural key) onto {@code target}. */
	public void copyToEntity(Patient dto, MtbPatient target) {
		target.setGender(dto.getGender() == null || dto.getGender().getCode() == null ? null
				: fromCode(GenderCode.class, dto.getGender().getCode().getValue()));
		target.setBirthDate(toLocalDate(dto.getBirthDate()));
		target.setDateOfDeath(toLocalDate(dto.getDateOfDeath()));
		target.setVitalStatus(dto.getVitalStatus() == null || dto.getVitalStatus().getCode() == null ? null
				: fromCode(VitalStatusCode.class, dto.getVitalStatus().getCode().getValue()));
		Age age = dto.getAge();
		target.setAgeValue(age == null ? null : age.getValue());
		target.setAgeUnit(age == null || age.getUnit() == null ? null
				: fromCode(AgeUnitCode.class, age.getUnit().getValue()));
		PatientHealthInsurance insurance = dto.getHealthInsurance();
		target.setHealthInsuranceType(insurance == null || insurance.getType() == null
				|| insurance.getType().getCode() == null ? null
						: fromCode(HealthInsuranceTypeCode.class, insurance.getType().getCode().getValue()));
		Reference ref = insurance == null ? null : insurance.getReference();
		target.setHealthInsurance(ref == null ? null
				: new ReferenceValue(clean(ref.getId()), clean(ref.getDisplay()), clean(ref.getSystem()),
						clean(ref.getType())));
		target.setMunicipalityCode(dto.getAddress() == null ? null : clean(dto.getAddress().getMunicipalityCode()));
		Coding site = dto.getManagingSite();
		target.setManagingSite(site == null ? null
				: new CodingValue(clean(site.getCode()), clean(site.getDisplay()), clean(site.getSystem()),
						clean(site.getVersion())));
	}

	/** The entity as MV64e DTO; parts that are not set are {@code null}. */
	public Patient toDto(MtbPatient entity) {
		Patient dto = new Patient();
		dto.setId(entity.getPatientId());
		if (entity.getGender() != null) {
			dto.setGender(new GenderCoding().code(GenderCoding.CodeEnum.fromValue(entity.getGender().getCode())));
		}
		dto.setBirthDate(toDate(entity.getBirthDate()));
		dto.setDateOfDeath(toDate(entity.getDateOfDeath()));
		if (entity.getVitalStatus() != null) {
			dto.setVitalStatus(new VitalStatusCoding()
				.code(VitalStatusCoding.CodeEnum.fromValue(entity.getVitalStatus().getCode())));
		}
		if (entity.getAgeValue() != null || entity.getAgeUnit() != null) {
			dto.setAge(new Age().value(plain(entity.getAgeValue()))
				.unit(entity.getAgeUnit() == null ? null : Age.UnitEnum.fromValue(entity.getAgeUnit().getCode())));
		}
		ReferenceValue ref = entity.getHealthInsurance();
		if (entity.getHealthInsuranceType() != null || ref != null) {
			dto.setHealthInsurance(new PatientHealthInsurance()
				.type(entity.getHealthInsuranceType() == null ? null
						: new HealthInsuranceTypeCoding().code(
								HealthInsuranceTypeCoding.CodeEnum.fromValue(entity.getHealthInsuranceType().getCode())))
				.reference(ref == null ? null
						: new Reference().id(ref.getId()).display(ref.getDisplay()).system(ref.getSystem())
							.type(ref.getType())));
		}
		if (entity.getMunicipalityCode() != null) {
			dto.setAddress(new PatientAddress().municipalityCode(entity.getMunicipalityCode()));
		}
		CodingValue site = entity.getManagingSite();
		if (site != null) {
			dto.setManagingSite(new Coding().code(site.getCode()).display(site.getDisplay()).system(site.getSystem())
				.version(site.getVersion()));
		}
		return dto;
	}

	/** The stored age without the trailing zeros of the column scale (65.00 → 65, 60.50 → 60.5). */
	private static BigDecimal plain(BigDecimal value) {
		if (value == null) {
			return null;
		}
		BigDecimal stripped = value.stripTrailingZeros();
		return stripped.scale() < 0 ? stripped.setScale(0) : stripped;
	}

	private static LocalDate toLocalDate(Date date) {
		return date == null ? null : date.toInstant().atZone(ZONE).toLocalDate();
	}

	private static Date toDate(LocalDate date) {
		return date == null ? null : Date.from(date.atStartOfDay(ZONE).toInstant());
	}

	private static <E extends Enum<E> & CodedValue> E fromCode(Class<E> type, String code) {
		for (E value : type.getEnumConstants()) {
			if (value.getCode().equals(code)) {
				return value;
			}
		}
		throw new IllegalArgumentException("Unknown " + type.getSimpleName() + " code '" + code + "'");
	}

	private static String clean(String s) {
		if (s == null) {
			return null;
		}
		String trimmed = s.strip();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
