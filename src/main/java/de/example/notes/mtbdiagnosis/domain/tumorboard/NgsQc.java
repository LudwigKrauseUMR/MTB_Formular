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
 * optional. MTB-131: entered in the NGS-Bericht form and exported to FHIR.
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

	/** MTB-131: read-depth of the MII extension mii-ex-mtb-genomic-study-analysis-qc. */
	@Column(name = "lese_tiefe", precision = 19, scale = 6)
	private BigDecimal leseTiefe;

	/** MTB-131: sequencing-coverage of the MII extension. */
	@Column(name = "abdeckung", precision = 19, scale = 6)
	private BigDecimal abdeckung;

	/** MTB-131: metrics-description of the MII extension. */
	@Column(name = "beschreibung", length = 4000)
	private String beschreibung;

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

	public BigDecimal getLeseTiefe() {
		return leseTiefe;
	}

	public void setLeseTiefe(BigDecimal leseTiefe) {
		this.leseTiefe = leseTiefe;
	}

	public BigDecimal getAbdeckung() {
		return abdeckung;
	}

	public void setAbdeckung(BigDecimal abdeckung) {
		this.abdeckung = abdeckung;
	}

	public String getBeschreibung() {
		return beschreibung;
	}

	public void setBeschreibung(String beschreibung) {
		this.beschreibung = beschreibung;
	}
}
