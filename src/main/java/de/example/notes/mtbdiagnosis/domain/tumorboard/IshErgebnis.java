package de.example.notes.mtbdiagnosis.domain.tumorboard;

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
 * Table {@code mtb_ish_ergebnis}: class {@code ISH_Ergebnis} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_ish_ergebnis")
public class IshErgebnis {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of ISH_Befund; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "ish_befund_pk")
	private IshBefund ishBefund;

	/** Model: Wert: Kode. */
	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "wert_code")),
			@AttributeOverride(name = "display", column = @Column(name = "wert_display")),
			@AttributeOverride(name = "system", column = @Column(name = "wert_system")),
			@AttributeOverride(name = "version", column = @Column(name = "wert_version")) })
	private CodingValue wert;

	/** Model: Interpration: Zeichenkette. */
	@Column(name = "interpretation", length = 4000)
	private String interpretation;

	public Long getPk() {
		return pk;
	}

	public IshBefund getIshBefund() {
		return ishBefund;
	}

	public void setIshBefund(IshBefund ishBefund) {
		this.ishBefund = ishBefund;
	}

	public CodingValue getWert() {
		return wert;
	}

	public void setWert(CodingValue wert) {
		this.wert = wert;
	}

	public String getInterpretation() {
		return interpretation;
	}

	public void setInterpretation(String interpretation) {
		this.interpretation = interpretation;
	}
}
