package de.example.notes.mtbdiagnosis.domain;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

/** One entry of {@code MtbDiagnosis.type.history} ({@code MtbDiagnosisTypeHistoryInner}). */
@Embeddable
public class DiagnosisTypeEntry {

	@Enumerated(EnumType.STRING)
	@Column(name = "type_value", nullable = false)
	private DiagnosisTypeCode value;

	@Column(name = "type_date", nullable = false)
	private LocalDate date;

	protected DiagnosisTypeEntry() {
	}

	public DiagnosisTypeEntry(DiagnosisTypeCode value, LocalDate date) {
		this.value = value;
		this.date = date;
	}

	public DiagnosisTypeCode getValue() {
		return value;
	}

	public LocalDate getDate() {
		return date;
	}
}
