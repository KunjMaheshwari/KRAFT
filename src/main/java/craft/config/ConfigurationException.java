package craft.config;

import java.util.List;

/**
 * Signals missing, malformed, or invalid framework configuration in {@code Global Settings.properties}.
 */
public final class ConfigurationException extends RuntimeException {
    private final List<String> validationErrors;

    public ConfigurationException(String message) {
        super(message);
        this.validationErrors = List.of(message);
    }

    public ConfigurationException(String message, Throwable cause) {
        super(message, cause);
        this.validationErrors = List.of(message);
    }

    public ConfigurationException(String summary, List<String> validationErrors) {
        super(summary + ": " + String.join("; ", validationErrors));
        this.validationErrors = List.copyOf(validationErrors);
    }

    public List<String> validationErrors() {
        return validationErrors;
    }
}
