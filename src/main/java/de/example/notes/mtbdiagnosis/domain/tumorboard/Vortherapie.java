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
 * Table {@code mtb_vortherapie}: class {@code Vortherapie} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_vortherapie")
public class Vortherapie {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of MTB_EpisodeOfCare; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "episode_of_care_pk")
	private EpisodeOfCare episodeOfCare;

	/** Model: Zulassungsstatus: Kode. */
	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "zulassungsstatus_code")),
			@AttributeOverride(name = "display", column = @Column(name = "zulassungsstatus_display")),
			@AttributeOverride(name = "system", column = @Column(name = "zulassungsstatus_system")),
			@AttributeOverride(name = "version", column = @Column(name = "zulassungsstatus_version")) })
	private CodingValue zulassungsstatus;

	/** Model: Therapielinie: Zähler. */
	@Column(name = "therapielinie")
	private Long therapielinie;

	/** Model: Startdatum: Datum. */
	@Column(name = "startdatum")
	private LocalDate startdatum;

	/** Model: Enddatum: Datum. */
	@Column(name = "enddatum")
	private LocalDate enddatum;

	/** Model: Wirkstoffe: Zeichenkette. */
	@Column(name = "wirkstoffe")
	private String wirkstoffe;

	/** Model: Systematische_Therapie_Ende_Grund: Kode. */
	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "systemische_therapie_ende_grund_code")),
			@AttributeOverride(name = "display", column = @Column(name = "systemische_therapie_ende_grund_display")),
			@AttributeOverride(name = "system", column = @Column(name = "systemische_therapie_ende_grund_system")),
			@AttributeOverride(name = "version", column = @Column(name = "systemische_therapie_ende_grund_version")) })
	private CodingValue systemischeTherapieEndeGrund;

	/** Model: Typ_Kategorie: Zeichenkette. */
	@Column(name = "typ_kategorie")
	private String typKategorie;

	public Long getPk() {
		return pk;
	}

	public EpisodeOfCare getEpisodeOfCare() {
		return episodeOfCare;
	}

	public void setEpisodeOfCare(EpisodeOfCare episodeOfCare) {
		this.episodeOfCare = episodeOfCare;
	}

	public CodingValue getZulassungsstatus() {
		return zulassungsstatus;
	}

	public void setZulassungsstatus(CodingValue zulassungsstatus) {
		this.zulassungsstatus = zulassungsstatus;
	}

	public Long getTherapielinie() {
		return therapielinie;
	}

	public void setTherapielinie(Long therapielinie) {
		this.therapielinie = therapielinie;
	}

	public LocalDate getStartdatum() {
		return startdatum;
	}

	public void setStartdatum(LocalDate startdatum) {
		this.startdatum = startdatum;
	}

	public LocalDate getEnddatum() {
		return enddatum;
	}

	public void setEnddatum(LocalDate enddatum) {
		this.enddatum = enddatum;
	}

	public String getWirkstoffe() {
		return wirkstoffe;
	}

	public void setWirkstoffe(String wirkstoffe) {
		this.wirkstoffe = wirkstoffe;
	}

	public CodingValue getSystemischeTherapieEndeGrund() {
		return systemischeTherapieEndeGrund;
	}

	public void setSystemischeTherapieEndeGrund(CodingValue systemischeTherapieEndeGrund) {
		this.systemischeTherapieEndeGrund = systemischeTherapieEndeGrund;
	}

	public String getTypKategorie() {
		return typKategorie;
	}

	public void setTypKategorie(String typKategorie) {
		this.typKategorie = typKategorie;
	}
}
