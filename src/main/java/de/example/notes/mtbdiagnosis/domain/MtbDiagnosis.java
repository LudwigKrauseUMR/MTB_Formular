package de.example.notes.mtbdiagnosis.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import de.example.notes.mtbdiagnosis.domain.tumorboard.EpisodeOfCare;

/**
 * Persistent MTB diagnosis. Field-for-field counterpart of the MV64e DTO
 * {@code dev.pcvolkmer.mv64e.model.MtbDiagnosis} (libs/mtb64e-dto-library/dto/MtbDiagnosis.java).
 */
@Entity
@Table(name = "mtb_diagnosis")
public class MtbDiagnosis {

	/** Technical primary key; the DTO's {@code id} is stored in {@link #diagnosisId}. */
	@Id
	@GeneratedValue
	private Long pk;

	/** The DTO's {@code id}: generated when the diagnosis is created (MTB-106), never changed. */
	@Column(name = "diagnosis_id", nullable = false, unique = true)
	private String diagnosisId;

	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "id", column = @Column(name = "patient_id", nullable = false)),
			@AttributeOverride(name = "display", column = @Column(name = "patient_display")),
			@AttributeOverride(name = "system", column = @Column(name = "patient_system")),
			@AttributeOverride(name = "type", column = @Column(name = "patient_type")) })
	private ReferenceValue patient;

	@Column(name = "recorded_on")
	private LocalDate recordedOn;

	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "icd10_code")),
			@AttributeOverride(name = "display", column = @Column(name = "icd10_display")),
			@AttributeOverride(name = "system", column = @Column(name = "icd10_system")),
			@AttributeOverride(name = "version", column = @Column(name = "icd10_version")) })
	private CodingValue code;

	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "topography_code")),
			@AttributeOverride(name = "display", column = @Column(name = "topography_display")),
			@AttributeOverride(name = "system", column = @Column(name = "topography_system")),
			@AttributeOverride(name = "version", column = @Column(name = "topography_version")) })
	private CodingValue topography;

	@ElementCollection
	@CollectionTable(name = "mtb_diagnosis_type", joinColumns = @JoinColumn(name = "diagnosis_pk"))
	@OrderColumn(name = "position")
	private List<DiagnosisTypeEntry> typeHistory = new ArrayList<>();

	@ElementCollection
	@CollectionTable(name = "mtb_diagnosis_germline_code", joinColumns = @JoinColumn(name = "diagnosis_pk"))
	@OrderColumn(name = "position")
	private List<CodingValue> germlineCodes = new ArrayList<>();

	@OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
	@JoinColumn(name = "diagnosis_pk")
	@OrderColumn(name = "position")
	private List<GradingEntry> gradingHistory = new ArrayList<>();

	@OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
	@JoinColumn(name = "diagnosis_pk")
	@OrderColumn(name = "position")
	private List<StagingEntry> stagingHistory = new ArrayList<>();

	@ElementCollection
	@CollectionTable(name = "mtb_diagnosis_histology", joinColumns = @JoinColumn(name = "diagnosis_pk"))
	@OrderColumn(name = "position")
	private List<ReferenceValue> histology = new ArrayList<>();

	@Enumerated(EnumType.STRING)
	@Column(name = "guideline_treatment_status")
	private GuidelineTreatmentStatusCode guidelineTreatmentStatus;

	/** MII Tumorausbreitung Erstdiagnose (MTB-110); null when not given. */
	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "datum", column = @Column(name = "tumorausbreitung_ed_datum")),
			@AttributeOverride(name = "wertSnomed", column = @Column(name = "tumorausbreitung_ed_wert")) })
	private TumorausbreitungValue tumorausbreitungErstdiagnose;

	/** MII Tumorausbreitung MTB (MTB-110); null when not given. */
	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "datum", column = @Column(name = "tumorausbreitung_mtb_datum")),
			@AttributeOverride(name = "wertSnomed", column = @Column(name = "tumorausbreitung_mtb_wert")) })
	private TumorausbreitungValue tumorausbreitungMtb;

	/**
	 * MII WHO grade ZNS (MTB-111): SNOMED CT code from ValueSet {@code mii-vs-mtb-who-grad-tumor-zns};
	 * null when not given.
	 */
	@Column(name = "who_grad_zns_snomed")
	private String whoGradZnsSnomed;

	/**
	 * MTB-121: the MTB episode of care (MII MTB logical model, {@code MTB_EpisodeOfCare o-- Diagnose}) this
	 * diagnosis belongs to; null when not linked, which is the case for every diagnosis so far.
	 */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "episode_of_care_pk")
	private EpisodeOfCare episodeOfCare;

	@ElementCollection
	@CollectionTable(name = "mtb_diagnosis_note", joinColumns = @JoinColumn(name = "diagnosis_pk"))
	@OrderColumn(name = "position")
	@Column(name = "note", length = 4000)
	private List<String> notes = new ArrayList<>();

	public Long getPk() {
		return pk;
	}

	public String getDiagnosisId() {
		return diagnosisId;
	}

	public void setDiagnosisId(String diagnosisId) {
		this.diagnosisId = diagnosisId;
	}

	public ReferenceValue getPatient() {
		return patient;
	}

	public void setPatient(ReferenceValue patient) {
		this.patient = patient;
	}

	public LocalDate getRecordedOn() {
		return recordedOn;
	}

	public void setRecordedOn(LocalDate recordedOn) {
		this.recordedOn = recordedOn;
	}

	public CodingValue getCode() {
		return code;
	}

	public void setCode(CodingValue code) {
		this.code = code;
	}

	public CodingValue getTopography() {
		return topography;
	}

	public void setTopography(CodingValue topography) {
		this.topography = topography;
	}

	public List<DiagnosisTypeEntry> getTypeHistory() {
		return typeHistory;
	}

	public List<CodingValue> getGermlineCodes() {
		return germlineCodes;
	}

	public List<GradingEntry> getGradingHistory() {
		return gradingHistory;
	}

	public List<StagingEntry> getStagingHistory() {
		return stagingHistory;
	}

	public List<ReferenceValue> getHistology() {
		return histology;
	}

	public GuidelineTreatmentStatusCode getGuidelineTreatmentStatus() {
		return guidelineTreatmentStatus;
	}

	public void setGuidelineTreatmentStatus(GuidelineTreatmentStatusCode guidelineTreatmentStatus) {
		this.guidelineTreatmentStatus = guidelineTreatmentStatus;
	}

	public List<String> getNotes() {
		return notes;
	}

	public TumorausbreitungValue getTumorausbreitungErstdiagnose() {
		return tumorausbreitungErstdiagnose;
	}

	public void setTumorausbreitungErstdiagnose(TumorausbreitungValue tumorausbreitungErstdiagnose) {
		this.tumorausbreitungErstdiagnose = tumorausbreitungErstdiagnose;
	}

	public String getWhoGradZnsSnomed() {
		return whoGradZnsSnomed;
	}

	public void setWhoGradZnsSnomed(String whoGradZnsSnomed) {
		this.whoGradZnsSnomed = whoGradZnsSnomed;
	}

	public EpisodeOfCare getEpisodeOfCare() {
		return episodeOfCare;
	}

	public void setEpisodeOfCare(EpisodeOfCare episodeOfCare) {
		this.episodeOfCare = episodeOfCare;
	}

	public TumorausbreitungValue getTumorausbreitungMtb() {
		return tumorausbreitungMtb;
	}

	public void setTumorausbreitungMtb(TumorausbreitungValue tumorausbreitungMtb) {
		this.tumorausbreitungMtb = tumorausbreitungMtb;
	}
}
