package craft.data;

import craft.config.Settings;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Immutable test-data record read from {@code General_Data} (or the configured {@code DefaultDatasheet}).
 *
 * <p>Preserves exact cell text (including internal spaces in {@code TC_ID}), original 1-based Excel
 * row number, and all dynamic columns present in the worksheet. Sensitive values such as
 * {@code Username} and {@code Password} are redacted in {@link #toString()}.
 */
public final class GeneralDataRecord {
    private final int sourceRowNumber;
    private final String tcId;
    private final String rawIteration;
    private final OptionalInt iteration;
    private final String rawSubIteration;
    private final OptionalInt subIteration;
    private final Map<String, String> values;

    public GeneralDataRecord(
            int sourceRowNumber,
            String tcId,
            String rawIteration,
            OptionalInt iteration,
            String rawSubIteration,
            OptionalInt subIteration,
            Map<String, String> values) {
        if (sourceRowNumber < 1) {
            throw new IllegalArgumentException("sourceRowNumber must be >= 1 (found " + sourceRowNumber + ")");
        }
        this.sourceRowNumber = sourceRowNumber;
        this.tcId = Objects.requireNonNull(tcId, "tcId must not be null");
        this.rawIteration = rawIteration == null ? "" : rawIteration;
        this.iteration = Objects.requireNonNull(iteration, "iteration must not be null");
        this.rawSubIteration = rawSubIteration == null ? "" : rawSubIteration;
        this.subIteration = Objects.requireNonNull(subIteration, "subIteration must not be null");
        this.values = Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(values, "values must not be null")));
    }

    public int sourceRowNumber() {
        return sourceRowNumber;
    }

    public String tcId() {
        return tcId;
    }

    public String rawIteration() {
        return rawIteration;
    }

    public OptionalInt iteration() {
        return iteration;
    }

    public String rawSubIteration() {
        return rawSubIteration;
    }

    public OptionalInt subIteration() {
        return subIteration;
    }

    public Map<String, String> values() {
        return values;
    }

    public String getValue(String columnName) {
        Objects.requireNonNull(columnName, "columnName must not be null");
        return values.getOrDefault(columnName, "");
    }

    public Optional<String> getOptionalValue(String columnName) {
        Objects.requireNonNull(columnName, "columnName must not be null");
        String val = values.get(columnName);
        return (val == null || val.isBlank()) ? Optional.empty() : Optional.of(val);
    }

    public Optional<String> url() {
        return getOptionalValue("URL");
    }

    public Optional<String> labwareUrl() {
        return getOptionalValue("LabwareURL");
    }

    public Optional<String> username() {
        return getOptionalValue("Username");
    }

    public Optional<String> password() {
        return getOptionalValue("Password");
    }

    private static boolean isRedactedColumn(String column) {
        if (Settings.isSensitiveKey(column)) {
            return true;
        }
        String lower = column.toLowerCase(Locale.ROOT);
        return lower.contains("username") || lower.contains("userid");
    }

    @Override
    public String toString() {
        Map<String, String> safe = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : values.entrySet()) {
            String key = entry.getKey();
            String val = entry.getValue();
            if (isRedactedColumn(key) && val != null && !val.isBlank()) {
                safe.put(key, "[REDACTED]");
            } else {
                safe.put(key, val);
            }
        }
        return "GeneralDataRecord[row=" + sourceRowNumber
                + ", tcId='" + tcId + "'"
                + ", iteration=" + (iteration.isPresent() ? iteration.getAsInt() : "'" + rawIteration + "'")
                + ", subIteration=" + (subIteration.isPresent() ? subIteration.getAsInt() : "'" + rawSubIteration + "'")
                + ", values=" + safe + "]";
    }
}
