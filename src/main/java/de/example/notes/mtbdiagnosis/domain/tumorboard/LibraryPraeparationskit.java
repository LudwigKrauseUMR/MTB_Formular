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
 * Table {@code mtb_library_praeparationskit}: class {@code Library_Praeperationskit} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_library_praeparationskit")
public class LibraryPraeparationskit {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of NGS_Metadaten; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "ngs_metadaten_pk")
	private NgsMetadaten ngsMetadaten;

	/** Model: Hersteller: Zeichenkette. */
	@Column(name = "hersteller")
	private String hersteller;

	/** Model: Bezeichnung: Zeichenkette. */
	@Column(name = "bezeichnung")
	private String bezeichnung;

	public Long getPk() {
		return pk;
	}

	public NgsMetadaten getNgsMetadaten() {
		return ngsMetadaten;
	}

	public void setNgsMetadaten(NgsMetadaten ngsMetadaten) {
		this.ngsMetadaten = ngsMetadaten;
	}

	public String getHersteller() {
		return hersteller;
	}

	public void setHersteller(String hersteller) {
		this.hersteller = hersteller;
	}

	public String getBezeichnung() {
		return bezeichnung;
	}

	public void setBezeichnung(String bezeichnung) {
		this.bezeichnung = bezeichnung;
	}
}
