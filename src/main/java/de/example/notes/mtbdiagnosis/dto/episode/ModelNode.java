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

	/**
	 * MTB-134: a group of parts with forms, like KomplexeBiomarker (a cluster of the MII MTB logical model). MTB-135: it
	 * leads to the box of the group on the page.
	 */
	static ModelNode group(NgsPartType.Group group, NgsPartType... types) {
		return new ModelNode(group.getModelClass(), group.getSlug(),
				java.util.Arrays.stream(types).map(ModelNode::of).toList());
	}

	/** MTB-136: a group whose members may have children of their own (DNA_Fusion with DNA_Fusion_Partner). */
	static ModelNode group(NgsPartType.Group group, ModelNode... children) {
		return new ModelNode(group.getModelClass(), group.getSlug(), List.of(children));
	}

	/** MTB-136: a part whose model child is edited in the part's own form, so it leads to the same section. */
	static ModelNode withChild(NgsPartType type, String child) {
		return withChildren(type, child);
	}

	/** MTB-139: a part with several model children edited in its form (Einfache_Variante: Gen_Kodierung, Positionsbereich). */
	static ModelNode withChildren(NgsPartType type, String... children) {
		return new ModelNode(type.getModelClass(), type.getSlug(), java.util.Arrays.stream(children)
			.map(child -> new ModelNode(child, type.getSlug(), List.of()))
			.toList());
	}
}
