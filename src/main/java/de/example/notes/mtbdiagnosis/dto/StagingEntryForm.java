package de.example.notes.mtbdiagnosis.dto;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;

import de.example.notes.mtbdiagnosis.domain.StagingMethodCode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/** Form counterpart of {@code TumorStaging}. */
public class StagingEntryForm {

	@NotNull(message = "Date is required")
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate date;

	@NotNull(message = "Method is required")
	private StagingMethodCode method;

	/** Not cascaded with {@code @Valid}: TNM is optional, see {@link TnmForm}. */
	private TnmForm tnmClassification = new TnmForm();

	@Valid
	private List<CodingForm> otherClassifications = new ArrayList<>();

	public LocalDate getDate() {
		return date;
	}

	public void setDate(LocalDate date) {
		this.date = date;
	}

	public StagingMethodCode getMethod() {
		return method;
	}

	public void setMethod(StagingMethodCode method) {
		this.method = method;
	}

	public TnmForm getTnmClassification() {
		return tnmClassification;
	}

	public void setTnmClassification(TnmForm tnmClassification) {
		this.tnmClassification = tnmClassification;
	}

	public List<CodingForm> getOtherClassifications() {
		return otherClassifications;
	}

	public void setOtherClassifications(List<CodingForm> otherClassifications) {
		this.otherClassifications = otherClassifications;
	}
}
