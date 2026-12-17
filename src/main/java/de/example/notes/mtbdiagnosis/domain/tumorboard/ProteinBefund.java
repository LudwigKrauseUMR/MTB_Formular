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
 * Table {@code mtb_protein_befund}: class {@code Protein_Befunde} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_protein_befund")
public class ProteinBefund {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of IHC_Befund; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "ihc_befund_pk")
	private IhcBefund ihcBefund;

	/** Model: Protein: Kode. */
	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "protein_code")),
			@AttributeOverride(name = "display", column = @Column(name = "protein_display")),
			@AttributeOverride(name = "system", column = @Column(name = "protein_system")),
			@AttributeOverride(name = "version", column = @Column(name = "protein_version")) })
	private CodingValue protein;

	public Long getPk() {
		return pk;
	}

	public IhcBefund getIhcBefund() {
		return ihcBefund;
	}

	public void setIhcBefund(IhcBefund ihcBefund) {
		this.ihcBefund = ihcBefund;
	}

	public CodingValue getProtein() {
		return protein;
	}

	public void setProtein(CodingValue protein) {
		this.protein = protein;
	}
}
