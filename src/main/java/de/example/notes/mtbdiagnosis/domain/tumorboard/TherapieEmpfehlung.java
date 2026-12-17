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
 * Table {@code mtb_therapie_empfehlung}: class {@code Therapie_Empfehlung} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_therapie_empfehlung")
public class TherapieEmpfehlung {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of MTB_Beschluss_Therapieplan; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "beschluss_therapieplan_pk")
	private BeschlussTherapieplan beschlussTherapieplan;

	/** Model: Stützende_Molekulare_Alterationen: Zeichenkette. */
	@Column(name = "stuetzende_molekulare_alterationen", length = 4000)
	private String stuetzendeMolekulareAlterationen;

	/** Model: Stützende_Entität: Zeichenkette. */
	@Column(name = "stuetzende_entitaet")
	private String stuetzendeEntitaet;

	/** Model: Wirkstoffe: Zeichenkette. */
	@Column(name = "wirkstoffe")
	private String wirkstoffe;

	/** Model: Priorität: Kode. */
	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "prioritaet_code")),
			@AttributeOverride(name = "display", column = @Column(name = "prioritaet_display")),
			@AttributeOverride(name = "system", column = @Column(name = "prioritaet_system")),
			@AttributeOverride(name = "version", column = @Column(name = "prioritaet_version")) })
	private CodingValue prioritaet;

	public Long getPk() {
		return pk;
	}

	public BeschlussTherapieplan getBeschlussTherapieplan() {
		return beschlussTherapieplan;
	}

	public void setBeschlussTherapieplan(BeschlussTherapieplan beschlussTherapieplan) {
		this.beschlussTherapieplan = beschlussTherapieplan;
	}

	public String getStuetzendeMolekulareAlterationen() {
		return stuetzendeMolekulareAlterationen;
	}

	public void setStuetzendeMolekulareAlterationen(String stuetzendeMolekulareAlterationen) {
		this.stuetzendeMolekulareAlterationen = stuetzendeMolekulareAlterationen;
	}

	public String getStuetzendeEntitaet() {
		return stuetzendeEntitaet;
	}

	public void setStuetzendeEntitaet(String stuetzendeEntitaet) {
		this.stuetzendeEntitaet = stuetzendeEntitaet;
	}

	public String getWirkstoffe() {
		return wirkstoffe;
	}

	public void setWirkstoffe(String wirkstoffe) {
		this.wirkstoffe = wirkstoffe;
	}

	public CodingValue getPrioritaet() {
		return prioritaet;
	}

	public void setPrioritaet(CodingValue prioritaet) {
		this.prioritaet = prioritaet;
	}
}
