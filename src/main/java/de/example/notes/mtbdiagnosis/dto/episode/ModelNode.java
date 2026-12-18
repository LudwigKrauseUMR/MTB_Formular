package de.example.notes.mtbdiagnosis.dto.episode;

import java.util.List;

/**
 * A class of the MII MTB logical model below a first-degree part, for the navigation tree (MTB-122). These classes
 * have no form yet; the tree shows them so the structure is visible.
 */
public record ModelNode(String name, List<ModelNode> children) {

	static ModelNode of(String name, ModelNode... children) {
		return new ModelNode(name, List.of(children));
	}
}
