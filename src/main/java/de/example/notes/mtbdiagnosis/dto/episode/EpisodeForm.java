package de.example.notes.mtbdiagnosis.dto.episode;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * The episode's own fields (MTB-122): the patient it belongs to and {@code Anmeldedatum}. The patient ID is set when
 * the episode is created and cannot be changed afterwards.
 */
public class EpisodeForm {

	@NotBlank(message = "Patient ID is required.")
	@Size(max = 255)
	private String patientId;

	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate anmeldedatum;

	public EpisodeForm() {
	}

	public EpisodeForm(String patientId, LocalDate anmeldedatum) {
		this.patientId = patientId;
		this.anmeldedatum = anmeldedatum;
	}

	public String getPatientId() {
		return patientId;
	}

	public void setPatientId(String patientId) {
		this.patientId = patientId;
	}

	public LocalDate getAnmeldedatum() {
		return anmeldedatum;
	}

	public void setAnmeldedatum(LocalDate anmeldedatum) {
		this.anmeldedatum = anmeldedatum;
	}
}
