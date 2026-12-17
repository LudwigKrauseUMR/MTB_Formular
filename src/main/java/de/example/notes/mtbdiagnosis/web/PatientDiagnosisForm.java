package de.example.notes.mtbdiagnosis.web;

import de.example.notes.mtbdiagnosis.dto.mii.MiiDiagnoseTumorausbreitung;
import de.example.notes.mtbdiagnosis.dto.mii.MiiWhoGradTumorZns;
import dev.pcvolkmer.mv64e.model.MtbDiagnosis;
import dev.pcvolkmer.mv64e.model.Patient;
import jakarta.validation.Valid;

/**
 * The object behind the diagnosis form (MTB-108): the patient on top, the diagnosis below. Both parts
 * are the MV64e DTOs themselves; form inputs are named {@code patient.*} and {@code diagnosis.*}.
 * Validation cascades into both (constraints in {@code META-INF/validation/mv64e-mtb-diagnosis.xml}).
 * Since MTB-110 the form also holds the diagnosis' Tumorausbreitungen ({@code tumorausbreitung.*}),
 * and since MTB-111 its WHO grade ZNS ({@code whoGradZns.*}): MII DTOs of our own ({@code dto.mii}), not MV64e.
 */
public class PatientDiagnosisForm {

	@Valid
	private Patient patient;

	@Valid
	private MtbDiagnosis diagnosis;

	@Valid
	private MiiDiagnoseTumorausbreitung tumorausbreitung;

	@Valid
	private MiiWhoGradTumorZns whoGradZns;

	/** MTB-122: the episode of care the diagnosis is entered for (hidden field); null for the patient's first. */
	private Long episodePk;

	public PatientDiagnosisForm() {
		this(new Patient(), new MtbDiagnosis(), new MiiDiagnoseTumorausbreitung(), new MiiWhoGradTumorZns());
	}

	public PatientDiagnosisForm(Patient patient, MtbDiagnosis diagnosis, MiiDiagnoseTumorausbreitung tumorausbreitung,
			MiiWhoGradTumorZns whoGradZns) {
		this.patient = patient;
		this.diagnosis = diagnosis;
		this.tumorausbreitung = tumorausbreitung;
		this.whoGradZns = whoGradZns;
	}

	public Long getEpisodePk() {
		return episodePk;
	}

	public void setEpisodePk(Long episodePk) {
		this.episodePk = episodePk;
	}

	public Patient getPatient() {
		return patient;
	}

	public void setPatient(Patient patient) {
		this.patient = patient;
	}

	public MtbDiagnosis getDiagnosis() {
		return diagnosis;
	}

	public void setDiagnosis(MtbDiagnosis diagnosis) {
		this.diagnosis = diagnosis;
	}

	public MiiDiagnoseTumorausbreitung getTumorausbreitung() {
		return tumorausbreitung;
	}

	public void setTumorausbreitung(MiiDiagnoseTumorausbreitung tumorausbreitung) {
		this.tumorausbreitung = tumorausbreitung;
	}

	public MiiWhoGradTumorZns getWhoGradZns() {
		return whoGradZns;
	}

	public void setWhoGradZns(MiiWhoGradTumorZns whoGradZns) {
		this.whoGradZns = whoGradZns;
	}
}
