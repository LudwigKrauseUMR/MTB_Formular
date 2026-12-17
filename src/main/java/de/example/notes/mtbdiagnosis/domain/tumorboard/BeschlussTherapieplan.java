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

/**
 * Table {@code mtb_beschluss_therapieplan}: class {@code MTB_Beschluss_Therapieplan} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_beschluss_therapieplan")
public class BeschlussTherapieplan {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of MTB_EpisodeOfCare; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "episode_of_care_pk")
	private EpisodeOfCare episodeOfCare;

	/** Model: Erstellungsdatum: Datum. */
	@Column(name = "erstellungsdatum")
	private LocalDate erstellungsdatum;

	/** Model: Protokollauszug: Zeichenkette. */
	@Column(name = "protokollauszug", length = 4000)
	private String protokollauszug;

	/** Model: Status_Begründung: Zeichenkette. */
	@Column(name = "status_begruendung", length = 4000)
	private String statusBegruendung;

	public Long getPk() {
		return pk;
	}

	public EpisodeOfCare getEpisodeOfCare() {
		return episodeOfCare;
	}

	public void setEpisodeOfCare(EpisodeOfCare episodeOfCare) {
		this.episodeOfCare = episodeOfCare;
	}

	public LocalDate getErstellungsdatum() {
		return erstellungsdatum;
	}

	public void setErstellungsdatum(LocalDate erstellungsdatum) {
		this.erstellungsdatum = erstellungsdatum;
	}

	public String getProtokollauszug() {
		return protokollauszug;
	}

	public void setProtokollauszug(String protokollauszug) {
		this.protokollauszug = protokollauszug;
	}

	public String getStatusBegruendung() {
		return statusBegruendung;
	}

	public void setStatusBegruendung(String statusBegruendung) {
		this.statusBegruendung = statusBegruendung;
	}
}
