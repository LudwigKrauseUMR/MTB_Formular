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
 * Table {@code mtb_antrag_kostenuebernahme}: class {@code MTB_Antrag_Kostenuebernahme} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_antrag_kostenuebernahme")
public class AntragKostenuebernahme {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of MTB_Followup; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "followup_pk")
	private Followup followup;

	/** Model: Ausstellungsdatum: Datum. */
	@Column(name = "ausstellungsdatum")
	private LocalDate ausstellungsdatum;

	/** Model: Therapieempfehlung: Zeichenkette. */
	@Column(name = "therapieempfehlung")
	private String therapieempfehlung;

	/** Model: Antragsstadium: Kode. */
	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "antragsstadium_code")),
			@AttributeOverride(name = "display", column = @Column(name = "antragsstadium_display")),
			@AttributeOverride(name = "system", column = @Column(name = "antragsstadium_system")),
			@AttributeOverride(name = "version", column = @Column(name = "antragsstadium_version")) })
	private CodingValue antragsstadium;

	/** Model: Antragstellung_ZPM_Geschaeftstelle: Zeichenkette. */
	@Column(name = "antragstellung_zpm_geschaeftsstelle")
	private String antragstellungZpmGeschaeftsstelle;

	public Long getPk() {
		return pk;
	}

	public Followup getFollowup() {
		return followup;
	}

	public void setFollowup(Followup followup) {
		this.followup = followup;
	}

	public LocalDate getAusstellungsdatum() {
		return ausstellungsdatum;
	}

	public void setAusstellungsdatum(LocalDate ausstellungsdatum) {
		this.ausstellungsdatum = ausstellungsdatum;
	}

	public String getTherapieempfehlung() {
		return therapieempfehlung;
	}

	public void setTherapieempfehlung(String therapieempfehlung) {
		this.therapieempfehlung = therapieempfehlung;
	}

	public CodingValue getAntragsstadium() {
		return antragsstadium;
	}

	public void setAntragsstadium(CodingValue antragsstadium) {
		this.antragsstadium = antragsstadium;
	}

	public String getAntragstellungZpmGeschaeftsstelle() {
		return antragstellungZpmGeschaeftsstelle;
	}

	public void setAntragstellungZpmGeschaeftsstelle(String antragstellungZpmGeschaeftsstelle) {
		this.antragstellungZpmGeschaeftsstelle = antragstellungZpmGeschaeftsstelle;
	}
}
