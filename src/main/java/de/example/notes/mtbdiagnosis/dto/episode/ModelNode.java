package de.example.notes.mtbdiagnosis.dto.episode;

import java.util.List;

/**
 * A class of the MII MTB logical model below a first-degree part, for the navigation tree (MTB-122). The tree
 * shows them so the structure is visible. MTB-131: {@code anchor} is the class' section on the page of its part, null
 * for a class without form.
 */
public record ModelNode(String name, String anchor, List<ModelNode> children) {

	static ModelNode of(String name, ModelNode... children) {
		return new ModelNode(name, null, List.of(children));
	}

	static ModelNode of(NgsPartType type) {
		return new ModelNode(type.getModelClass(), type.getSlug(), List.of());
	}
}
