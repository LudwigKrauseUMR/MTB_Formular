package de.example.notes.mtbdiagnosis.domain.tumorboard;

import java.time.LocalDate;

import jakarta.persistence.Column;
import de.example.notes.mtbdiagnosis.domain.CodingValue;
import jakarta.persistence.Embedded;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Table {@code mtb_ecog}: class {@code ECOG} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_ecog")
public class Ecog {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of MTB_EpisodeOfCare; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "episode_of_care_pk")
	private EpisodeOfCare episodeOfCare;

	/** Model: Datum: Datum. */
	@Column(name = "datum")
	private LocalDate datum;

	/**
	 * MTB-125: Model: AllgemeinerLeistungszustand: Kode (oBDS ECOG 0-4, U; CodeSystem
	 * mii-cs-onko-allgemeiner-leistungszustand-ecog).
	 */
	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "leistungszustand_code")),
			@AttributeOverride(name = "display", column = @Column(name = "leistungszustand_display")),
			@AttributeOverride(name = "system", column = @Column(name = "leistungszustand_system")),
			@AttributeOverride(name = "version", column = @Column(name = "leistungszustand_version")) })
	private CodingValue allgemeinerLeistungszustand;

	public Long getPk() {
		return pk;
	}

	public EpisodeOfCare getEpisodeOfCare() {
		return episodeOfCare;
	}

	public void setEpisodeOfCare(EpisodeOfCare episodeOfCare) {
		this.episodeOfCare = episodeOfCare;
	}

	public LocalDate getDatum() {
		return datum;
	}

	public void setDatum(LocalDate datum) {
		this.datum = datum;
	}

	public CodingValue getAllgemeinerLeistungszustand() {
		return allgemeinerLeistungszustand;
	}

	public void setAllgemeinerLeistungszustand(CodingValue allgemeinerLeistungszustand) {
		this.allgemeinerLeistungszustand = allgemeinerLeistungszustand;
	}
}
