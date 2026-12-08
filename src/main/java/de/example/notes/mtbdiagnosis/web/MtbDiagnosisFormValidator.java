package de.example.notes.mtbdiagnosis.web;

import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.SmartValidator;

import dev.pcvolkmer.mv64e.model.Coding;
import dev.pcvolkmer.mv64e.model.MtbDiagnosis;

/**
 * Validates the {@link PatientDiagnosisForm}: the jakarta.validation constraints declared for the MV64e
 * DTOs in {@code META-INF/validation/mv64e-mtb-diagnosis.xml}, plus the rules that XML cannot express:
 * per-row germline codes, and the patient ID as the only required field.
 *
 * <p>Call {@link DiagnosisFormSupport#normalize} and {@link PatientFormSupport#normalize} first, so
 * empty optional parts are {@code null}.
 */
@Component
public class MtbDiagnosisFormValidator {

	static final String PATIENT_ID = "patient.id";

	static final String DIAGNOSIS = "diagnosis";

	private final SmartValidator beanValidator;

	public MtbDiagnosisFormValidator(SmartValidator beanValidator) {
		this.beanValidator = beanValidator;
	}

	public void validate(PatientDiagnosisForm form, Errors errors) {
		beanValidator.validate(form, errors);
		validateGermlineCodes(form.getDiagnosis(), errors);
		String patientId = form.getPatient() == null ? null : form.getPatient().getId();
		if (patientId == null || patientId.isBlank()) {
			errors.rejectValue(PATIENT_ID, "required", "Patient ID is required");
		}
	}

	/**
	 * Germline codes are a set, which jakarta.validation reports without a row index; validate each
	 * element under its row path ({@code diagnosis.germlineCodes[i]}) instead.
	 */
	private void validateGermlineCodes(MtbDiagnosis diagnosis, Errors errors) {
		if (diagnosis.getGermlineCodes() == null) {
			return;
		}
		int i = 0;
		for (Coding coding : diagnosis.getGermlineCodes()) {
			errors.pushNestedPath(DIAGNOSIS + "." + GermlineCodesBinding.FIELD + "[" + i + "]");
			try {
				beanValidator.validate(coding, errors);
			}
			finally {
				errors.popNestedPath();
			}
			i++;
		}
	}
}
