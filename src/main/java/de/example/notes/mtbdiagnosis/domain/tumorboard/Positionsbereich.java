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
 * Table {@code mtb_positionsbereich}: class {@code Positionsbereich} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_positionsbereich")
public class Positionsbereich {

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

	/** Model: Start: Zähler. */
	@Column(name = "start")
	private Long start;

	/** Model: Ende: Zähler. */
	@Column(name = "ende")
	private Long ende;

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

	public Long getStart() {
		return start;
	}

	public void setStart(Long start) {
		this.start = start;
	}

	public Long getEnde() {
		return ende;
	}

	public void setEnde(Long ende) {
		this.ende = ende;
	}
}
