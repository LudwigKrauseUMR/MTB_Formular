package de.example.notes.mtbdiagnosis.domain.tumorboard;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Table {@code mtb_ploidie}: class {@code Ploidie} of the MII MTB logical model (MTB-121). All columns are
 * optional. MTB-131: entered in the NGS-Bericht form and exported to FHIR.
 */
@Entity
@Table(name = "mtb_ploidie")
public class Ploidie {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of NGS_Bericht; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "ngs_bericht_pk")
	private NgsBericht ngsBericht;

	/**
	 * Model: Kopienanzahl: Zähler; a decimal number since MTB-131, as in the MII profile (Quantity, e.g. 2.4). The
	 * column {@code kopienanzahl} (BIGINT) of earlier versions was never written.
	 */
	@Column(name = "kopienanzahl_wert", precision = 19, scale = 6)
	private BigDecimal kopienanzahl;

	/** MTB-131: code of the value set high-low-codes-vs. */
	@Column(name = "interpretation")
	private String interpretation;

	/** MTB-131: free text, exported as note. */
	@Column(name = "bemerkung", length = 4000)
	private String bemerkung;

	public Long getPk() {
		return pk;
	}

	public NgsBericht getNgsBericht() {
		return ngsBericht;
	}

	public void setNgsBericht(NgsBericht ngsBericht) {
		this.ngsBericht = ngsBericht;
	}

	public BigDecimal getKopienanzahl() {
		return kopienanzahl;
	}

	public void setKopienanzahl(BigDecimal kopienanzahl) {
		this.kopienanzahl = kopienanzahl;
	}

	public String getInterpretation() {
		return interpretation;
	}

	public void setInterpretation(String interpretation) {
		this.interpretation = interpretation;
	}

	public String getBemerkung() {
		return bemerkung;
	}

	public void setBemerkung(String bemerkung) {
		this.bemerkung = bemerkung;
	}
}
