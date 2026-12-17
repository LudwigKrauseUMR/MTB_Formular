package de.example.notes.mtbdiagnosis.domain.tumorboard;

import java.math.BigDecimal;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import de.example.notes.mtbdiagnosis.domain.CodingValue;

/**
 * Table {@code mtb_probe}: class {@code Probe} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_probe")
public class Probe {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of MTB_EpisodeOfCare; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "episode_of_care_pk")
	private EpisodeOfCare episodeOfCare;

	/** Model: Tumorzellgehalt_Methode: Kode. */
	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "tumorzellgehalt_methode_code")),
			@AttributeOverride(name = "display", column = @Column(name = "tumorzellgehalt_methode_display")),
			@AttributeOverride(name = "system", column = @Column(name = "tumorzellgehalt_methode_system")),
			@AttributeOverride(name = "version", column = @Column(name = "tumorzellgehalt_methode_version")) })
	private CodingValue tumorzellgehaltMethode;

	/** Model: Tumorzellgehalt_Wert: Dezimalzahl. */
	@Column(name = "tumorzellgehalt_wert", precision = 19, scale = 6)
	private BigDecimal tumorzellgehaltWert;

	public Long getPk() {
		return pk;
	}

	public EpisodeOfCare getEpisodeOfCare() {
		return episodeOfCare;
	}

	public void setEpisodeOfCare(EpisodeOfCare episodeOfCare) {
		this.episodeOfCare = episodeOfCare;
	}

	public CodingValue getTumorzellgehaltMethode() {
		return tumorzellgehaltMethode;
	}

	public void setTumorzellgehaltMethode(CodingValue tumorzellgehaltMethode) {
		this.tumorzellgehaltMethode = tumorzellgehaltMethode;
	}

	public BigDecimal getTumorzellgehaltWert() {
		return tumorzellgehaltWert;
	}

	public void setTumorzellgehaltWert(BigDecimal tumorzellgehaltWert) {
		this.tumorzellgehaltWert = tumorzellgehaltWert;
	}
}
