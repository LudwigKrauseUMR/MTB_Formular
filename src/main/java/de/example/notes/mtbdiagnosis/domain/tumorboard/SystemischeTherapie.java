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
 * Table {@code mtb_systemische_therapie}: class {@code MTB_Systemische_Therapie} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_systemische_therapie")
public class SystemischeTherapie {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of MTB_Followup; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "followup_pk")
	private Followup followup;

	/** Model: Therapie_Startdatum: Datum. */
	@Column(name = "therapie_startdatum")
	private LocalDate therapieStartdatum;

	/** Model: Therapie_Enddatum: Datum. */
	@Column(name = "therapie_enddatum")
	private LocalDate therapieEnddatum;

	/** Model: Systemische_Therapie_Ende_Grund: Kode. */
	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "systemische_therapie_ende_grund_code")),
			@AttributeOverride(name = "display", column = @Column(name = "systemische_therapie_ende_grund_display")),
			@AttributeOverride(name = "system", column = @Column(name = "systemische_therapie_ende_grund_system")),
			@AttributeOverride(name = "version", column = @Column(name = "systemische_therapie_ende_grund_version")) })
	private CodingValue systemischeTherapieEndeGrund;

	/** Model: Therapie_Empfehlung: Zeichenkette. */
	@Column(name = "therapie_empfehlung")
	private String therapieEmpfehlung;

	/** Model: Bemerkungen: Zeichenkette. */
	@Column(name = "bemerkungen", length = 4000)
	private String bemerkungen;

	/** Model: Status: Kode. */
	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "status_code")),
			@AttributeOverride(name = "display", column = @Column(name = "status_display")),
			@AttributeOverride(name = "system", column = @Column(name = "status_system")),
			@AttributeOverride(name = "version", column = @Column(name = "status_version")) })
	private CodingValue status;

	/** Model: Wirkstoffe: Zeichenkette. */
	@Column(name = "wirkstoffe")
	private String wirkstoffe;

	/** Model: Dosisdichte: Kode. */
	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "dosisdichte_code")),
			@AttributeOverride(name = "display", column = @Column(name = "dosisdichte_display")),
			@AttributeOverride(name = "system", column = @Column(name = "dosisdichte_system")),
			@AttributeOverride(name = "version", column = @Column(name = "dosisdichte_version")) })
	private CodingValue dosisdichte;

	public Long getPk() {
		return pk;
	}

	public Followup getFollowup() {
		return followup;
	}

	public void setFollowup(Followup followup) {
		this.followup = followup;
	}

	public LocalDate getTherapieStartdatum() {
		return therapieStartdatum;
	}

	public void setTherapieStartdatum(LocalDate therapieStartdatum) {
		this.therapieStartdatum = therapieStartdatum;
	}

	public LocalDate getTherapieEnddatum() {
		return therapieEnddatum;
	}

	public void setTherapieEnddatum(LocalDate therapieEnddatum) {
		this.therapieEnddatum = therapieEnddatum;
	}

	public CodingValue getSystemischeTherapieEndeGrund() {
		return systemischeTherapieEndeGrund;
	}

	public void setSystemischeTherapieEndeGrund(CodingValue systemischeTherapieEndeGrund) {
		this.systemischeTherapieEndeGrund = systemischeTherapieEndeGrund;
	}

	public String getTherapieEmpfehlung() {
		return therapieEmpfehlung;
	}

	public void setTherapieEmpfehlung(String therapieEmpfehlung) {
		this.therapieEmpfehlung = therapieEmpfehlung;
	}

	public String getBemerkungen() {
		return bemerkungen;
	}

	public void setBemerkungen(String bemerkungen) {
		this.bemerkungen = bemerkungen;
	}

	public CodingValue getStatus() {
		return status;
	}

	public void setStatus(CodingValue status) {
		this.status = status;
	}

	public String getWirkstoffe() {
		return wirkstoffe;
	}

	public void setWirkstoffe(String wirkstoffe) {
		this.wirkstoffe = wirkstoffe;
	}

	public CodingValue getDosisdichte() {
		return dosisdichte;
	}

	public void setDosisdichte(CodingValue dosisdichte) {
		this.dosisdichte = dosisdichte;
	}
}
