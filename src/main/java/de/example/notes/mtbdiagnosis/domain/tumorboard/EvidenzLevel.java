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
 * Table {@code mtb_evidenz_level}: class {@code Evidenz_Level} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_evidenz_level")
public class EvidenzLevel {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of Therapie_Empfehlung; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "therapie_empfehlung_pk")
	private TherapieEmpfehlung therapieEmpfehlung;

	/** Model: Graduierung: Kode. */
	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "graduierung_code")),
			@AttributeOverride(name = "display", column = @Column(name = "graduierung_display")),
			@AttributeOverride(name = "system", column = @Column(name = "graduierung_system")),
			@AttributeOverride(name = "version", column = @Column(name = "graduierung_version")) })
	private CodingValue graduierung;

	/** Model: Zusatz: Zeichenkette. */
	@Column(name = "zusatz")
	private String zusatz;

	public Long getPk() {
		return pk;
	}

	public TherapieEmpfehlung getTherapieEmpfehlung() {
		return therapieEmpfehlung;
	}

	public void setTherapieEmpfehlung(TherapieEmpfehlung therapieEmpfehlung) {
		this.therapieEmpfehlung = therapieEmpfehlung;
	}

	public CodingValue getGraduierung() {
		return graduierung;
	}

	public void setGraduierung(CodingValue graduierung) {
		this.graduierung = graduierung;
	}

	public String getZusatz() {
		return zusatz;
	}

	public void setZusatz(String zusatz) {
		this.zusatz = zusatz;
	}
}
