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
 * Table {@code mtb_msi}: class {@code MSI} of the MII MTB logical model (MTB-121). All columns are
 * optional. MTB-131: entered in the NGS-Bericht form and exported to FHIR.
 */
@Entity
@Table(name = "mtb_msi")
public class Msi {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of NGS_Bericht; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "ngs_bericht_pk")
	private NgsBericht ngsBericht;

	/** Model: Wert: Dezimalzahl. */
	@Column(name = "wert", precision = 19, scale = 6)
	private BigDecimal wert;

	/** Model: Interpretation: Zeichenkette. */
	@Column(name = "interpretation", length = 4000)
	private String interpretation;

	/** MTB-131: code of the MII value set mii-vs-mtb-msi-method-type. */
	@Column(name = "methode")
	private String methode;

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

	public BigDecimal getWert() {
		return wert;
	}

	public void setWert(BigDecimal wert) {
		this.wert = wert;
	}

	public String getInterpretation() {
		return interpretation;
	}

	public void setInterpretation(String interpretation) {
		this.interpretation = interpretation;
	}

	public String getMethode() {
		return methode;
	}

	public void setMethode(String methode) {
		this.methode = methode;
	}

	public String getBemerkung() {
		return bemerkung;
	}

	public void setBemerkung(String bemerkung) {
		this.bemerkung = bemerkung;
	}
}
