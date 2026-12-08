package de.example.notes.mtbdiagnosis.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Persistent patient. Field-for-field counterpart of the MV64e DTO
 * {@code dev.pcvolkmer.mv64e.model.Patient}. One row per patient ID; diagnoses refer to it by that ID
 * ({@code MtbDiagnosis.patient.id}).
 */
@Entity
@Table(name = "mtb_patient")
public class MtbPatient {

	@Id
	@GeneratedValue
	private Long pk;

	/** The DTO's {@code id}. */
	@Column(name = "patient_id", nullable = false, unique = true)
	private String patientId;

	@Enumerated(EnumType.STRING)
	@Column(name = "gender")
	private GenderCode gender;

	@Column(name = "birth_date")
	private LocalDate birthDate;

	@Column(name = "date_of_death")
	private LocalDate dateOfDeath;

	@Enumerated(EnumType.STRING)
	@Column(name = "vital_status")
	private VitalStatusCode vitalStatus;

	@Column(name = "age_value", precision = 6, scale = 2)
	private BigDecimal ageValue;

	@Enumerated(EnumType.STRING)
	@Column(name = "age_unit")
	private AgeUnitCode ageUnit;

	@Enumerated(EnumType.STRING)
	@Column(name = "health_insurance_type")
	private HealthInsuranceTypeCode healthInsuranceType;

	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "id", column = @Column(name = "health_insurance_id")),
			@AttributeOverride(name = "display", column = @Column(name = "health_insurance_display")),
			@AttributeOverride(name = "system", column = @Column(name = "health_insurance_system")),
			@AttributeOverride(name = "type", column = @Column(name = "health_insurance_ref_type")) })
	private ReferenceValue healthInsurance;

	@Column(name = "municipality_code")
	private String municipalityCode;

	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "managing_site_code")),
			@AttributeOverride(name = "display", column = @Column(name = "managing_site_display")),
			@AttributeOverride(name = "system", column = @Column(name = "managing_site_system")),
			@AttributeOverride(name = "version", column = @Column(name = "managing_site_version")) })
	private CodingValue managingSite;

	protected MtbPatient() {
	}

	public MtbPatient(String patientId) {
		this.patientId = patientId;
	}

	public Long getPk() {
		return pk;
	}

	public String getPatientId() {
		return patientId;
	}

	public GenderCode getGender() {
		return gender;
	}

	public void setGender(GenderCode gender) {
		this.gender = gender;
	}

	public LocalDate getBirthDate() {
		return birthDate;
	}

	public void setBirthDate(LocalDate birthDate) {
		this.birthDate = birthDate;
	}

	public LocalDate getDateOfDeath() {
		return dateOfDeath;
	}

	public void setDateOfDeath(LocalDate dateOfDeath) {
		this.dateOfDeath = dateOfDeath;
	}

	public VitalStatusCode getVitalStatus() {
		return vitalStatus;
	}

	public void setVitalStatus(VitalStatusCode vitalStatus) {
		this.vitalStatus = vitalStatus;
	}

	public BigDecimal getAgeValue() {
		return ageValue;
	}

	public void setAgeValue(BigDecimal ageValue) {
		this.ageValue = ageValue;
	}

	public AgeUnitCode getAgeUnit() {
		return ageUnit;
	}

	public void setAgeUnit(AgeUnitCode ageUnit) {
		this.ageUnit = ageUnit;
	}

	public HealthInsuranceTypeCode getHealthInsuranceType() {
		return healthInsuranceType;
	}

	public void setHealthInsuranceType(HealthInsuranceTypeCode healthInsuranceType) {
		this.healthInsuranceType = healthInsuranceType;
	}

	public ReferenceValue getHealthInsurance() {
		return healthInsurance;
	}

	public void setHealthInsurance(ReferenceValue healthInsurance) {
		this.healthInsurance = healthInsurance;
	}

	public String getMunicipalityCode() {
		return municipalityCode;
	}

	public void setMunicipalityCode(String municipalityCode) {
		this.municipalityCode = municipalityCode;
	}

	public CodingValue getManagingSite() {
		return managingSite;
	}

	public void setManagingSite(CodingValue managingSite) {
		this.managingSite = managingSite;
	}
}
