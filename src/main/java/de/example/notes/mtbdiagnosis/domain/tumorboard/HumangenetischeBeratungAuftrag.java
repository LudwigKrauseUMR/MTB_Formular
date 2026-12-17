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
 * Table {@code mtb_humangenetische_beratung_auftrag}: class {@code Humagenetische_Beratung_Auftrag} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_humangenetische_beratung_auftrag")
public class HumangenetischeBeratungAuftrag {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of MTB_Beschluss_Therapieplan; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "beschluss_therapieplan_pk")
	private BeschlussTherapieplan beschlussTherapieplan;

	/** Model: Begründung: Zeichenkette. */
	@Column(name = "begruendung", length = 4000)
	private String begruendung;

	public Long getPk() {
		return pk;
	}

	public BeschlussTherapieplan getBeschlussTherapieplan() {
		return beschlussTherapieplan;
	}

	public void setBeschlussTherapieplan(BeschlussTherapieplan beschlussTherapieplan) {
		this.beschlussTherapieplan = beschlussTherapieplan;
	}

	public String getBegruendung() {
		return begruendung;
	}

	public void setBegruendung(String begruendung) {
		this.begruendung = begruendung;
	}
}
