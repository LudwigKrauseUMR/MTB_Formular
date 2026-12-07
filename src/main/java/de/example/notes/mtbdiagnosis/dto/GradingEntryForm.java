package de.example.notes.mtbdiagnosis.dto;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

/** Form counterpart of {@code TumorGrading}. */
public class GradingEntryForm {

	@NotNull(message = "Date is required")
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate date;

	@NotEmpty(message = "At least one grading code is required")
	@Valid
	private List<CodingForm> codes = new ArrayList<>();

	public LocalDate getDate() {
		return date;
	}

	public void setDate(LocalDate date) {
		this.date = date;
	}

	public List<CodingForm> getCodes() {
		return codes;
	}

	public void setCodes(List<CodingForm> codes) {
		this.codes = codes;
	}
}
