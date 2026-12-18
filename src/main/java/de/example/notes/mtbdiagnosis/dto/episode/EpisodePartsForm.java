package de.example.notes.mtbdiagnosis.dto.episode;

import java.util.ArrayList;
import java.util.List;

/** All entries of one part type of one episode, as edited in its simple form (MTB-122). */
public class EpisodePartsForm {

	private List<EpisodePartRow> rows = new ArrayList<>();

	public EpisodePartsForm() {
	}

	public EpisodePartsForm(List<EpisodePartRow> rows) {
		this.rows = new ArrayList<>(rows);
	}

	public List<EpisodePartRow> getRows() {
		return rows;
	}

	public void setRows(List<EpisodePartRow> rows) {
		this.rows = rows;
	}
}
