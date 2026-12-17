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
 * Table {@code mtb_ngs_qc}: class {@code NGS_QC} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_ngs_qc")
public class NgsQc {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of NGS_Bericht; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "ngs_bericht_pk")
	private NgsBericht ngsBericht;

	/** Model: Sequencing_Read_Type: Zeichenkette. */
	@Column(name = "sequencing_read_type")
	private String sequencingReadType;

	/** Model: Lueckenstatistik: Dezimalzahl. */
	@Column(name = "lueckenstatistik", precision = 19, scale = 6)
	private BigDecimal lueckenstatistik;

	/** Model: Read_Laenge: Zähler. */
	@Column(name = "read_laenge")
	private Long readLaenge;

	public Long getPk() {
		return pk;
	}

	public NgsBericht getNgsBericht() {
		return ngsBericht;
	}

	public void setNgsBericht(NgsBericht ngsBericht) {
		this.ngsBericht = ngsBericht;
	}

	public String getSequencingReadType() {
		return sequencingReadType;
	}

	public void setSequencingReadType(String sequencingReadType) {
		this.sequencingReadType = sequencingReadType;
	}

	public BigDecimal getLueckenstatistik() {
		return lueckenstatistik;
	}

	public void setLueckenstatistik(BigDecimal lueckenstatistik) {
		this.lueckenstatistik = lueckenstatistik;
	}

	public Long getReadLaenge() {
		return readLaenge;
	}

	public void setReadLaenge(Long readLaenge) {
		this.readLaenge = readLaenge;
	}
}
