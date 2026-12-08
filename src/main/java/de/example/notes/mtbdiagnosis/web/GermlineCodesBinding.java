package de.example.notes.mtbdiagnosis.web;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.util.MultiValueMap;
import org.springframework.web.server.ResponseStatusException;

import dev.pcvolkmer.mv64e.model.Coding;

/**
 * Binds the form rows {@code diagnosis.germlineCodes[i].code|display|system|version} to
 * {@code MtbDiagnosis.germlineCodes}.
 *
 * <p>The MV64e model declares germline codes as a {@link Set}, and Spring's data binder cannot bind
 * indexed request parameters into a set. The controller therefore excludes {@code germlineCodes} from
 * data binding and uses this class. Rows keep the order of their index; rows with identical values
 * collapse into one (set semantics of the MV64e model).
 */
final class GermlineCodesBinding {

	static final String FIELD = "germlineCodes";

	/** The request parameter prefix of the rows: the diagnosis part of {@link PatientDiagnosisForm}. */
	static final String PARAMETER_PREFIX = "diagnosis." + FIELD;

	/** Upper bound for a row index, so a crafted request cannot make the form render huge row numbers. */
	static final int MAX_ROWS = 256;

	private static final Pattern PARAMETER = Pattern
		.compile("^" + Pattern.quote(PARAMETER_PREFIX) + "\\[(\\d{1,9})\\]\\.(code|display|system|version)$");

	private GermlineCodesBinding() {
	}

	/** The germline codes in the request, in row order; throws 400 for row indexes over {@link #MAX_ROWS}. */
	static Set<Coding> bind(MultiValueMap<String, String> parameters) {
		SortedMap<Integer, Coding> rows = new TreeMap<>();
		for (Map.Entry<String, List<String>> parameter : parameters.entrySet()) {
			Matcher matcher = PARAMETER.matcher(parameter.getKey());
			if (!matcher.matches()) {
				continue;
			}
			int index = Integer.parseInt(matcher.group(1));
			if (index >= MAX_ROWS) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Too many germline code rows");
			}
			Coding coding = rows.computeIfAbsent(index, i -> new Coding());
			String value = clean(parameter.getValue());
			switch (matcher.group(2)) {
				case "code" -> coding.setCode(value);
				case "display" -> coding.setDisplay(value);
				case "system" -> coding.setSystem(value);
				default -> coding.setVersion(value);
			}
		}
		return new LinkedHashSet<>(rows.values());
	}

	/** The rows as a list, for adding and removing by index. */
	static List<Coding> asList(Set<Coding> codes) {
		return codes == null ? new ArrayList<>() : new ArrayList<>(codes);
	}

	private static String clean(List<String> values) {
		if (values == null || values.isEmpty() || values.get(0) == null) {
			return null;
		}
		String trimmed = values.get(0).strip();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
