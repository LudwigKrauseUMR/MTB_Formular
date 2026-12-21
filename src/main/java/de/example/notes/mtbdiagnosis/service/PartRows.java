package de.example.notes.mtbdiagnosis.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import org.springframework.beans.BeanWrapper;
import org.springframework.beans.PropertyAccessorFactory;

import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartRow;
import de.example.notes.mtbdiagnosis.dto.episode.PartField;

/** Converts between stored part entities and the rows of their forms (MTB-122; shared since MTB-131). */
final class PartRows {

	private PartRows() {
	}

	/** The values of {@code entities} as form strings, one row per entity. */
	static List<EpisodePartRow> read(List<?> entities, List<PartField> fields) {
		List<EpisodePartRow> rows = new ArrayList<>();
		for (Object entity : entities) {
			BeanWrapper bean = PropertyAccessorFactory.forBeanPropertyAccess(entity);
			Map<String, String> values = new LinkedHashMap<>();
			for (PartField field : fields) {
				values.put(field.key(), PartValues.format(bean.getPropertyValue(field.key())));
			}
			rows.add(new EpisodePartRow((Long) bean.getPropertyValue("pk"), values));
		}
		return rows;
	}

	/**
	 * Replaces {@code stored} with {@code rows}: a row with the key of a stored entity updates it, a row without key
	 * adds one from {@code factory} whose {@code ownerProperty} is {@code owner}, and entities not in {@code rows} are
	 * removed. The values must be valid for their field; unknown keys are ignored.
	 */
	static void write(List<Object> stored, List<EpisodePartRow> rows, List<PartField> fields, Supplier<Object> factory,
			String ownerProperty, Object owner) {
		Map<Long, Object> byPk = new LinkedHashMap<>();
		stored.forEach(entity -> byPk
			.put((Long) PropertyAccessorFactory.forBeanPropertyAccess(entity).getPropertyValue("pk"), entity));
		List<Object> kept = new ArrayList<>();
		for (EpisodePartRow row : rows) {
			Object entity = row.getPk() == null ? null : byPk.get(row.getPk());
			if (entity == null) {
				entity = factory.get();
				PropertyAccessorFactory.forBeanPropertyAccess(entity).setPropertyValue(ownerProperty, owner);
			}
			BeanWrapper bean = PropertyAccessorFactory.forBeanPropertyAccess(entity);
			for (PartField field : fields) {
				bean.setPropertyValue(field.key(), PartValues.parse(field, row.getValues().get(field.key())));
			}
			kept.add(entity);
		}
		stored.clear();
		stored.addAll(kept);
	}
}
