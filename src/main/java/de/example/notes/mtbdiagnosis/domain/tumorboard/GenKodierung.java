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
 * Table {@code mtb_gen_kodierung}: class {@code Gen_Kodierung} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_gen_kodierung")
public class GenKodierung {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of Einfache_Variante; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "einfache_variante_pk")
	private EinfacheVariante einfacheVariante;

	/** Part of Copy_Number_Variante; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "copy_number_variante_pk")
	private CopyNumberVariante copyNumberVariante;

	/** Model: ENSEMBL_ID: Zeichenkette. */
	@Column(name = "ensembl_id")
	private String ensemblId;

	/** Model: HGNC_ID: Zeichenkette. */
	@Column(name = "hgnc_id")
	private String hgncId;

	/** Model: Symbol: Zeichenkette. */
	@Column(name = "symbol")
	private String symbol;

	/** Model: Name_Gen: Zeichenkette. */
	@Column(name = "name_gen")
	private String nameGen;

	public Long getPk() {
		return pk;
	}

	public EinfacheVariante getEinfacheVariante() {
		return einfacheVariante;
	}

	public void setEinfacheVariante(EinfacheVariante einfacheVariante) {
		this.einfacheVariante = einfacheVariante;
	}

	public CopyNumberVariante getCopyNumberVariante() {
		return copyNumberVariante;
	}

	public void setCopyNumberVariante(CopyNumberVariante copyNumberVariante) {
		this.copyNumberVariante = copyNumberVariante;
	}

	public String getEnsemblId() {
		return ensemblId;
	}

	public void setEnsemblId(String ensemblId) {
		this.ensemblId = ensemblId;
	}

	public String getHgncId() {
		return hgncId;
	}

	public void setHgncId(String hgncId) {
		this.hgncId = hgncId;
	}

	public String getSymbol() {
		return symbol;
	}

	public void setSymbol(String symbol) {
		this.symbol = symbol;
	}

	public String getNameGen() {
		return nameGen;
	}

	public void setNameGen(String nameGen) {
		this.nameGen = nameGen;
	}
}
