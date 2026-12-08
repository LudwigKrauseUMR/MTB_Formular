package de.example.notes.mtbdiagnosis.web;

import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.SmartValidator;

import dev.pcvolkmer.mv64e.model.Coding;
import dev.pcvolkmer.mv64e.model.MtbDiagnosis;

/**
 * Validates an MV64e {@link MtbDiagnosis} entered in the form: the jakarta.validation constraints
 * declared for the MV64e DTOs in {@code META-INF/validation/mv64e-mtb-diagnosis.xml}, plus the rules
 * that XML cannot express: per-row germline codes, and the patient ID as the only required field
 * (the XML cannot require it, because {@code Reference.id} is also the optional histology ID).
 *
 * <p>Call {@link DiagnosisFormSupport#normalize} first, so empty optional parts are {@code null}.
 */
@Component
public class MtbDiagnosisFormValidator {

	static final String PATIENT_ID = "patient.id";

	private final SmartValidator beanValidator;

	public MtbDiagnosisFormValidator(SmartValidator beanValidator) {
		this.beanValidator = beanValidator;
	}

	public void validate(MtbDiagnosis diagnosis, Errors errors) {
		beanValidator.validate(diagnosis, errors);
		validateGermlineCodes(diagnosis, errors);
		if (diagnosis.getPatient() == null || diagnosis.getPatient().getId() == null
				|| diagnosis.getPatient().getId().isBlank()) {
			errors.rejectValue(PATIENT_ID, "required", "Patient ID is required");
		}
	}

	/**
	 * Germline codes are a set, which jakarta.validation reports without a row index; validate each
	 * element under its row path ({@code germlineCodes[i]}) instead.
	 */
	private void validateGermlineCodes(MtbDiagnosis diagnosis, Errors errors) {
		if (diagnosis.getGermlineCodes() == null) {
			return;
		}
		int i = 0;
		for (Coding coding : diagnosis.getGermlineCodes()) {
			errors.pushNestedPath(GermlineCodesBinding.FIELD + "[" + i + "]");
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
