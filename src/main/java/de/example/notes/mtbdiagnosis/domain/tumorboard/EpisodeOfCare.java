package de.example.notes.mtbdiagnosis.domain.tumorboard;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import de.example.notes.mtbdiagnosis.domain.MtbPatient;

/**
 * Table {@code mtb_episode_of_care}: class {@code MTB_EpisodeOfCare} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_episode_of_care")
public class EpisodeOfCare {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of the patient (mtb_patient); null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "patient_pk")
	private MtbPatient patient;

	/** Model: Anmeldedatum: Datum. */
	@Column(name = "anmeldedatum")
	private LocalDate anmeldedatum;

	public Long getPk() {
		return pk;
	}

	public MtbPatient getPatient() {
		return patient;
	}

	public void setPatient(MtbPatient patient) {
		this.patient = patient;
	}

	public LocalDate getAnmeldedatum() {
		return anmeldedatum;
	}

	public void setAnmeldedatum(LocalDate anmeldedatum) {
		this.anmeldedatum = anmeldedatum;
	}
}
