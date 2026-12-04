package craft.data;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable row model for the {@code Log} worksheet in a CRAFT scenario datasheet.
 *
 * <p>Observed columns: {@code TestCase_Name}, {@code Keyword}, {@code Description}.
 * Phase 2 exposes read-only access; runtime write behavior remains separated pending confirmation
 * of original CRAFT {@code Log} sheet semantics.
 */
public record LogRecord(
        int sourceRowNumber,
        String testCaseName,
        String keyword,
        String description,
        Map<String, String> values) {

    public LogRecord {
        if (sourceRowNumber < 1) {
            throw new IllegalArgumentException("sourceRowNumber must be >= 1 (found " + sourceRowNumber + ")");
        }
        Objects.requireNonNull(testCaseName, "testCaseName must not be null");
        Objects.requireNonNull(keyword, "keyword must not be null");
        Objects.requireNonNull(description, "description must not be null");
        values = Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(values, "values must not be null")));
    }
}
