package de.example.notes.mtbdiagnosis.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

/** One entry of {@code MtbDiagnosis.grading.history} ({@code TumorGrading}). */
@Entity
@Table(name = "mtb_diagnosis_grading")
public class GradingEntry {

	@Id
	@GeneratedValue
	private Long pk;

	@Column(name = "grading_date", nullable = false)
	private LocalDate date;

	@ElementCollection
	@CollectionTable(name = "mtb_diagnosis_grading_code", joinColumns = @JoinColumn(name = "grading_pk"))
	@OrderColumn(name = "position")
	private List<CodingValue> codes = new ArrayList<>();

	protected GradingEntry() {
	}

	public GradingEntry(LocalDate date, List<CodingValue> codes) {
		this.date = date;
		this.codes = new ArrayList<>(codes);
	}

	public Long getPk() {
		return pk;
	}

	public LocalDate getDate() {
		return date;
	}

	public List<CodingValue> getCodes() {
		return codes;
	}
}
