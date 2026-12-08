package de.example.notes.mtbdiagnosis.web;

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
 * Adapts the MV64e DTO {@link Patient} for the form, like {@link DiagnosisFormSupport} does for the
 * diagnosis: {@link #prepareForForm} creates every nested object the form shows, {@link #normalize}
 * sets the parts the user left empty back to {@code null}. Every field except the patient ID is optional.
 */
final class PatientFormSupport {

	private PatientFormSupport() {
	}

	static Patient prepareForForm(Patient p) {
		if (p.getGender() == null) {
			p.setGender(new GenderCoding());
		}
		if (p.getVitalStatus() == null) {
			p.setVitalStatus(new VitalStatusCoding());
		}
		if (p.getAge() == null) {
			p.setAge(new Age());
		}
		if (p.getHealthInsurance() == null) {
			p.setHealthInsurance(new PatientHealthInsurance());
		}
		if (p.getHealthInsurance().getType() == null) {
			p.getHealthInsurance().setType(new HealthInsuranceTypeCoding());
		}
		if (p.getHealthInsurance().getReference() == null) {
			p.getHealthInsurance().setReference(new Reference());
		}
		if (p.getAddress() == null) {
			p.setAddress(new PatientAddress());
		}
		if (p.getManagingSite() == null) {
			p.setManagingSite(new Coding());
		}
		return p;
	}

	static Patient normalize(Patient p) {
		if (p.getGender() != null && p.getGender().getCode() == null) {
			p.setGender(null);
		}
		if (p.getVitalStatus() != null && p.getVitalStatus().getCode() == null) {
			p.setVitalStatus(null);
		}
		if (p.getAge() != null && p.getAge().getValue() == null && p.getAge().getUnit() == null) {
			p.setAge(null);
		}
		PatientHealthInsurance insurance = p.getHealthInsurance();
		if (insurance != null) {
			if (insurance.getType() != null && insurance.getType().getCode() == null) {
				insurance.setType(null);
			}
			Reference ref = insurance.getReference();
			if (ref != null && isEmpty(ref.getId())) {
				insurance.setReference(null);
			}
			if (insurance.getType() == null && insurance.getReference() == null) {
				p.setHealthInsurance(null);
			}
		}
		if (p.getAddress() != null && isEmpty(p.getAddress().getMunicipalityCode())) {
			p.setAddress(null);
		}
		Coding site = p.getManagingSite();
		if (site != null && isEmpty(site.getCode()) && isEmpty(site.getVersion())) {
			p.setManagingSite(null);
		}
		return p;
	}

	private static boolean isEmpty(String s) {
		return s == null || s.isBlank();
	}
}
