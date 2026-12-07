package de.example.notes.mtbdiagnosis.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

/** One entry of {@code MtbDiagnosis.staging.history} ({@code TumorStaging}). */
@Entity
@Table(name = "mtb_diagnosis_staging")
public class StagingEntry {

	@Id
	@GeneratedValue
	private Long pk;

	@Column(name = "staging_date", nullable = false)
	private LocalDate date;

	@Enumerated(EnumType.STRING)
	@Column(name = "method", nullable = false)
	private StagingMethodCode method;

	/** TNM classification; all three null when not given. */
	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "tnm_t_code")),
			@AttributeOverride(name = "display", column = @Column(name = "tnm_t_display")),
			@AttributeOverride(name = "system", column = @Column(name = "tnm_t_system")),
			@AttributeOverride(name = "version", column = @Column(name = "tnm_t_version")) })
	private CodingValue tnmTumor;

	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "tnm_n_code")),
			@AttributeOverride(name = "display", column = @Column(name = "tnm_n_display")),
			@AttributeOverride(name = "system", column = @Column(name = "tnm_n_system")),
			@AttributeOverride(name = "version", column = @Column(name = "tnm_n_version")) })
	private CodingValue tnmNodes;

	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "tnm_m_code")),
			@AttributeOverride(name = "display", column = @Column(name = "tnm_m_display")),
			@AttributeOverride(name = "system", column = @Column(name = "tnm_m_system")),
			@AttributeOverride(name = "version", column = @Column(name = "tnm_m_version")) })
	private CodingValue tnmMetastasis;

	@ElementCollection
	@CollectionTable(name = "mtb_diagnosis_staging_other", joinColumns = @JoinColumn(name = "staging_pk"))
	@OrderColumn(name = "position")
	private List<CodingValue> otherClassifications = new ArrayList<>();

	protected StagingEntry() {
	}

	public StagingEntry(LocalDate date, StagingMethodCode method, CodingValue tnmTumor, CodingValue tnmNodes,
			CodingValue tnmMetastasis, List<CodingValue> otherClassifications) {
		this.date = date;
		this.method = method;
		this.tnmTumor = tnmTumor;
		this.tnmNodes = tnmNodes;
		this.tnmMetastasis = tnmMetastasis;
		this.otherClassifications = new ArrayList<>(otherClassifications);
	}

	public Long getPk() {
		return pk;
	}

	public LocalDate getDate() {
		return date;
	}

	public StagingMethodCode getMethod() {
		return method;
	}

	public CodingValue getTnmTumor() {
		return tnmTumor;
	}

	public CodingValue getTnmNodes() {
		return tnmNodes;
	}

	public CodingValue getTnmMetastasis() {
		return tnmMetastasis;
	}

	public List<CodingValue> getOtherClassifications() {
		return otherClassifications;
	}
}
