package de.example.notes.mtbdiagnosis.domain;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * Persistent form of one MII Tumorausbreitung (profile {@code mii-pr-mtb-tumorausbreitung}, MII KDS MTB
 * 2026.0.1): date and SNOMED CT code of the value. The time point (Erstdiagnose or MTB) is given by the
 * attribute of {@link MtbDiagnosis} that holds it.
 */
@Embeddable
public class TumorausbreitungValue {

	@Column(name = "datum")
	private LocalDate datum;

	/** SNOMED CT code from ValueSet {@code mii-vs-mtb-tumorausbreitung}. */
	@Column(name = "wert_snomed")
	private String wertSnomed;

	protected TumorausbreitungValue() {
	}

	public TumorausbreitungValue(LocalDate datum, String wertSnomed) {
		this.datum = datum;
		this.wertSnomed = wertSnomed;
	}

	public LocalDate getDatum() {
		return datum;
	}

	public String getWertSnomed() {
		return wertSnomed;
	}
}
