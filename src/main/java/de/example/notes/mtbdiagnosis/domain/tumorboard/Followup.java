package de.example.notes.mtbdiagnosis.domain.tumorboard;

import java.time.LocalDate;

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
 * Table {@code mtb_followup}: class {@code MTB_Followup} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_followup")
public class Followup {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of MTB_EpisodeOfCare; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "episode_of_care_pk")
	private EpisodeOfCare episodeOfCare;

	/** Model: Erfassungsdatum: Datum. */
	@Column(name = "erfassungsdatum")
	private LocalDate erfassungsdatum;

	/** Model: Follow_up_Status: Kode. */
	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "follow_up_status_code")),
			@AttributeOverride(name = "display", column = @Column(name = "follow_up_status_display")),
			@AttributeOverride(name = "system", column = @Column(name = "follow_up_status_system")),
			@AttributeOverride(name = "version", column = @Column(name = "follow_up_status_version")) })
	private CodingValue followUpStatus;

	/** Model: Grund_Nicht_Umsetzung: Kode. */
	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "grund_nicht_umsetzung_code")),
			@AttributeOverride(name = "display", column = @Column(name = "grund_nicht_umsetzung_display")),
			@AttributeOverride(name = "system", column = @Column(name = "grund_nicht_umsetzung_system")),
			@AttributeOverride(name = "version", column = @Column(name = "grund_nicht_umsetzung_version")) })
	private CodingValue grundNichtUmsetzung;

	/** Model: Systemische_Therapie: Kode. */
	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "systemische_therapie_code")),
			@AttributeOverride(name = "display", column = @Column(name = "systemische_therapie_display")),
			@AttributeOverride(name = "system", column = @Column(name = "systemische_therapie_system")),
			@AttributeOverride(name = "version", column = @Column(name = "systemische_therapie_version")) })
	private CodingValue systemischeTherapie;

	public Long getPk() {
		return pk;
	}

	public EpisodeOfCare getEpisodeOfCare() {
		return episodeOfCare;
	}

	public void setEpisodeOfCare(EpisodeOfCare episodeOfCare) {
		this.episodeOfCare = episodeOfCare;
	}

	public LocalDate getErfassungsdatum() {
		return erfassungsdatum;
	}

	public void setErfassungsdatum(LocalDate erfassungsdatum) {
		this.erfassungsdatum = erfassungsdatum;
	}

	public CodingValue getFollowUpStatus() {
		return followUpStatus;
	}

	public void setFollowUpStatus(CodingValue followUpStatus) {
		this.followUpStatus = followUpStatus;
	}

	public CodingValue getGrundNichtUmsetzung() {
		return grundNichtUmsetzung;
	}

	public void setGrundNichtUmsetzung(CodingValue grundNichtUmsetzung) {
		this.grundNichtUmsetzung = grundNichtUmsetzung;
	}

	public CodingValue getSystemischeTherapie() {
		return systemischeTherapie;
	}

	public void setSystemischeTherapie(CodingValue systemischeTherapie) {
		this.systemischeTherapie = systemischeTherapie;
	}
}
