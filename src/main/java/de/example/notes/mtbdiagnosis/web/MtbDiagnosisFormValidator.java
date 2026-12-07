package de.example.notes.mtbdiagnosis.web;

import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.SmartValidator;

import de.example.notes.mtbdiagnosis.dto.CodingForm;
import de.example.notes.mtbdiagnosis.dto.MtbDiagnosisForm;
import de.example.notes.mtbdiagnosis.dto.StagingEntryForm;
import de.example.notes.mtbdiagnosis.dto.TnmForm;

/**
 * Validates an {@link MtbDiagnosisForm}: the jakarta.validation constraints on the DTO plus rules that
 * span several fields.
 */
@Component
public class MtbDiagnosisFormValidator {

	private final SmartValidator beanValidator;

	public MtbDiagnosisFormValidator(SmartValidator beanValidator) {
		this.beanValidator = beanValidator;
	}

	public void validate(MtbDiagnosisForm form, Errors errors) {
		beanValidator.validate(form, errors);
		List<StagingEntryForm> staging = form.getStagingHistory();
		for (int i = 0; i < staging.size(); i++) {
			validateTnm(staging.get(i).getTnmClassification(), "stagingHistory[" + i + "].tnmClassification", errors);
		}
	}

	/** TNM is optional, but when any part is given, T, N and M all need a code. */
	private void validateTnm(TnmForm tnm, String path, Errors errors) {
		if (tnm == null || tnm.isBlank()) {
			return;
		}
		requireCode(tnm.getTumor(), path + ".tumor.code", "T", errors);
		requireCode(tnm.getNodes(), path + ".nodes.code", "N", errors);
		requireCode(tnm.getMetastasis(), path + ".metastasis.code", "M", errors);
	}

	private void requireCode(CodingForm coding, String field, String part, Errors errors) {
		if (coding == null || coding.getCode() == null || coding.getCode().isBlank()) {
			errors.rejectValue(field, "tnm.incomplete", part + " is required when a TNM classification is entered");
		}
	}
}
