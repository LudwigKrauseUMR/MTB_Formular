package de.example.notes.mtbdiagnosis.domain.tumorboard;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Table {@code mtb_ihc_befund}: class {@code IHC_Befund} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_ihc_befund")
public class IhcBefund {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of Molekular_Pathologie_Befund; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "molekular_pathologie_befund_pk")
	private MolekularPathologieBefund molekularPathologieBefund;

	/** Model: Erstellungsdatum: Datum. */
	@Column(name = "erstellungsdatum")
	private LocalDate erstellungsdatum;

	/** Model: Block_Material_Nr: Zeichenkette. */
	@Column(name = "block_material_nr")
	private String blockMaterialNr;

	/** Model: Klon: Zeichenkette. */
	@Column(name = "klon")
	private String klon;

	public Long getPk() {
		return pk;
	}

	public MolekularPathologieBefund getMolekularPathologieBefund() {
		return molekularPathologieBefund;
	}

	public void setMolekularPathologieBefund(MolekularPathologieBefund molekularPathologieBefund) {
		this.molekularPathologieBefund = molekularPathologieBefund;
	}

	public LocalDate getErstellungsdatum() {
		return erstellungsdatum;
	}

	public void setErstellungsdatum(LocalDate erstellungsdatum) {
		this.erstellungsdatum = erstellungsdatum;
	}

	public String getBlockMaterialNr() {
		return blockMaterialNr;
	}

	public void setBlockMaterialNr(String blockMaterialNr) {
		this.blockMaterialNr = blockMaterialNr;
	}

	public String getKlon() {
		return klon;
	}

	public void setKlon(String klon) {
		this.klon = klon;
	}
}
