package de.example.notes.mtbdiagnosis.dto;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import de.example.notes.mtbdiagnosis.domain.DiagnosisTypeCode;
import jakarta.validation.constraints.NotNull;

/** Form counterpart of {@code MtbDiagnosisTypeHistoryInner}. */
public class TypeEntryForm {

	@NotNull(message = "Type is required")
	private DiagnosisTypeCode value;

	@NotNull(message = "Date is required")
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate date;

	public TypeEntryForm() {
	}

	public TypeEntryForm(DiagnosisTypeCode value, LocalDate date) {
		this.value = value;
		this.date = date;
	}

	public DiagnosisTypeCode getValue() {
		return value;
	}

	public void setValue(DiagnosisTypeCode value) {
		this.value = value;
	}

	public LocalDate getDate() {
		return date;
	}

	public void setDate(LocalDate date) {
		this.date = date;
	}
}
