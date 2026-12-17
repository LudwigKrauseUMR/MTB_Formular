package de.example.notes.mtbdiagnosis.domain.tumorboard;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Table {@code mtb_studien_einschluss_empfehlung}: class {@code Studien_Einschluss_Empfehlung} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_studien_einschluss_empfehlung")
public class StudienEinschlussEmpfehlung {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of Therapie_Empfehlung; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "therapie_empfehlung_pk")
	private TherapieEmpfehlung therapieEmpfehlung;

	/** Model: Stützende_Entität: Zeichenkette. */
	@Column(name = "stuetzende_entitaet")
	private String stuetzendeEntitaet;

	/** Model: NCT_Nummer: Zeichenkette. */
	@Column(name = "nct_nummer")
	private String nctNummer;

	/** Model: Eudra_CT_Cummer: Zeichenkette. */
	@Column(name = "eudra_ct_nummer")
	private String eudraCtNummer;

	/** Model: DRKS_Nummer: Zeichenkette. */
	@Column(name = "drks_nummer")
	private String drksNummer;

	public Long getPk() {
		return pk;
	}

	public TherapieEmpfehlung getTherapieEmpfehlung() {
		return therapieEmpfehlung;
	}

	public void setTherapieEmpfehlung(TherapieEmpfehlung therapieEmpfehlung) {
		this.therapieEmpfehlung = therapieEmpfehlung;
	}

	public String getStuetzendeEntitaet() {
		return stuetzendeEntitaet;
	}

	public void setStuetzendeEntitaet(String stuetzendeEntitaet) {
		this.stuetzendeEntitaet = stuetzendeEntitaet;
	}

	public String getNctNummer() {
		return nctNummer;
	}

	public void setNctNummer(String nctNummer) {
		this.nctNummer = nctNummer;
	}

	public String getEudraCtNummer() {
		return eudraCtNummer;
	}

	public void setEudraCtNummer(String eudraCtNummer) {
		this.eudraCtNummer = eudraCtNummer;
	}

	public String getDrksNummer() {
		return drksNummer;
	}

	public void setDrksNummer(String drksNummer) {
		this.drksNummer = drksNummer;
	}
}
