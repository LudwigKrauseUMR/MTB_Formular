package de.example.notes.mtbdiagnosis.domain.tumorboard;

import java.util.List;
import java.util.ArrayList;
import java.math.BigDecimal;

import jakarta.persistence.OrderBy;
import jakarta.persistence.OneToMany;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Table {@code mtb_copy_number_variante}: class {@code Copy_Number_Variante} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_copy_number_variante")
public class CopyNumberVariante {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of NGS_Bericht; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "ngs_bericht_pk")
	private NgsBericht ngsBericht;

	/** Model: Copy_Number_Neutral_LoH: Zeichenkette. */
	@Column(name = "copy_number_neutral_loh")
	private String copyNumberNeutralLoh;

	/** Model: Type: Zeichenkette. */
	@Column(name = "type")
	private String type;

	/** Model: Reported_Focality: Zeichenkette. */
	@Column(name = "reported_focality")
	private String reportedFocality;

	/** Model: CNB: Zeichenkette. */
	@Column(name = "cnb")
	private String cnb;

	/** Model: CNA: Zeichenkette. */
	@Column(name = "cna")
	private String cna;

	/** Model: Relative_CN: Dezimalzahl. */
	@Column(name = "relative_cn", precision = 19, scale = 6)
	private BigDecimal relativeCn;

	/** Model: Total_CN: Zähler. */
	@Column(name = "total_cn")
	private Long totalCn;

	/** Model: Chromosom: Zeichenkette. */
	@Column(name = "chromosom")
	private String chromosom;

	/** Model: Varianten_ID: Zeichenkette. */
	@Column(name = "varianten_id")
	private String variantenId;

	/** MTB-136: free text, e.g. "keine nachgewiesen"; holds the simple text entered before MTB-136. */
	@Column(name = "bemerkung", length = 4000)
	private String bemerkung;

	/** MTB-136: Positionsbereich of the model; the form has one. */
	@OneToMany(mappedBy = "copyNumberVariante", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<Positionsbereich> positionsbereiche = new ArrayList<>();

	/** MTB-136: Reported_Affected_Genes of the model (Gen_Kodierung). */
	@OneToMany(mappedBy = "copyNumberVariante", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<GenKodierung> betroffeneGenKodierungen = new ArrayList<>();

	public Long getPk() {
		return pk;
	}

	public NgsBericht getNgsBericht() {
		return ngsBericht;
	}

	public void setNgsBericht(NgsBericht ngsBericht) {
		this.ngsBericht = ngsBericht;
	}

	public String getCopyNumberNeutralLoh() {
		return copyNumberNeutralLoh;
	}

	public void setCopyNumberNeutralLoh(String copyNumberNeutralLoh) {
		this.copyNumberNeutralLoh = copyNumberNeutralLoh;
	}

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}

	public String getReportedFocality() {
		return reportedFocality;
	}

	public void setReportedFocality(String reportedFocality) {
		this.reportedFocality = reportedFocality;
	}

	public String getCnb() {
		return cnb;
	}

	public void setCnb(String cnb) {
		this.cnb = cnb;
	}

	public String getCna() {
		return cna;
	}

	public void setCna(String cna) {
		this.cna = cna;
	}

	public BigDecimal getRelativeCn() {
		return relativeCn;
	}

	public void setRelativeCn(BigDecimal relativeCn) {
		this.relativeCn = relativeCn;
	}

	public Long getTotalCn() {
		return totalCn;
	}

	public void setTotalCn(Long totalCn) {
		this.totalCn = totalCn;
	}

	public String getChromosom() {
		return chromosom;
	}

	public void setChromosom(String chromosom) {
		this.chromosom = chromosom;
	}

	public String getVariantenId() {
		return variantenId;
	}

	public void setVariantenId(String variantenId) {
		this.variantenId = variantenId;
	}

	public String getBemerkung() {
		return bemerkung;
	}

	public void setBemerkung(String bemerkung) {
		this.bemerkung = bemerkung;
	}

	public List<Positionsbereich> getPositionsbereiche() {
		return positionsbereiche;
	}

	public List<GenKodierung> getBetroffeneGenKodierungen() {
		return betroffeneGenKodierungen;
	}

	private Positionsbereich bereich(Object value) {
		if (positionsbereiche.isEmpty() && value != null) {
			Positionsbereich bereich = new Positionsbereich();
			bereich.setCopyNumberVariante(this);
			positionsbereiche.add(bereich);
		}
		return positionsbereiche.isEmpty() ? null : positionsbereiche.get(0);
	}

	/** MTB-136: start of the Positionsbereich, for the form. */
	public Long getPositionStart() {
		return positionsbereiche.isEmpty() ? null : positionsbereiche.get(0).getStart();
	}

	public void setPositionStart(Long start) {
		Positionsbereich bereich = bereich(start);
		if (bereich != null) {
			bereich.setStart(start);
		}
	}

	/** MTB-136: end of the Positionsbereich, for the form. */
	public Long getPositionEnde() {
		return positionsbereiche.isEmpty() ? null : positionsbereiche.get(0).getEnde();
	}

	public void setPositionEnde(Long ende) {
		Positionsbereich bereich = bereich(ende);
		if (bereich != null) {
			bereich.setEnde(ende);
		}
	}

	/** MTB-136: drops an empty Positionsbereich, after the form was saved. */
	public void removeEmptyPositionsbereiche() {
		positionsbereiche.removeIf(bereich -> bereich.getStart() == null && bereich.getEnde() == null);
	}

	/**
	 * MTB-136: the affected genes for the form, separated by commas; each is an HGNC ID with symbol ("HGNC:3236 EGFR"),
	 * an HGNC ID or a symbol.
	 */
	public String getBetroffeneGene() {
		if (betroffeneGenKodierungen.isEmpty()) {
			return null;
		}
		return String.join(", ", betroffeneGenKodierungen.stream()
			.map(gen -> String.join(" ", java.util.stream.Stream.of(gen.getHgncId(), gen.getSymbol())
				.filter(text -> text != null && !text.isBlank())
				.toList()))
			.toList());
	}

	public void setBetroffeneGene(String text) {
		betroffeneGenKodierungen.clear();
		if (text == null) {
			return;
		}
		for (String token : text.split("[,;]")) {
			String gene = token.strip();
			if (gene.isEmpty()) {
				continue;
			}
			GenKodierung kodierung = new GenKodierung();
			kodierung.setCopyNumberVariante(this);
			if (gene.toUpperCase(java.util.Locale.ROOT).startsWith("HGNC:")) {
				String[] parts = gene.split("\\s+", 2);
				kodierung.setHgncId(parts[0].toUpperCase(java.util.Locale.ROOT));
				kodierung.setSymbol(parts.length > 1 ? parts[1].strip() : null);
			}
			else {
				kodierung.setSymbol(gene);
			}
			betroffeneGenKodierungen.add(kodierung);
		}
	}
}
