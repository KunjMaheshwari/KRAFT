package craft.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.Properties;
import java.util.Set;
import java.util.function.UnaryOperator;

/**
 * Central configuration component loading {@code Global Settings.properties}.
 *
 * <p>Preserves exact property keys and capitalization observed in the CRAFT reference
 * configuration, supports environment-variable overrides for sensitive credentials,
 * enforces strict typed parsing, and validates mandatory settings prior to execution.
 */
public final class Settings {
    private static final Logger log = LoggerFactory.getLogger(Settings.class);

    public static final String DEFAULT_FILE_NAME = "Global Settings.properties";

    /**
     * Sensitive property keys mapped to ordered environment-variable override candidates.
     * Values for these keys are never written to logs or {@code toString()} representations.
     */
    private static final Map<String, List<String>> SENSITIVE_ENV_OVERRIDES;
    private static final Map<String, List<String>> ENV_OVERRIDES = Map.of(
            "Headless", List.of("CRAFT_HEADLESS"),
            "DefaultBrowser", List.of("CRAFT_DEFAULT_BROWSER"),
            "DefaultExecutionMode", List.of("CRAFT_DEFAULT_EXECUTION_MODE"),
            "GridExecution", List.of("CRAFT_GRID_EXECUTION"),
            "RemoteUrl", List.of("CRAFT_REMOTE_URL"),
            "ApplicationUrl", List.of("CRAFT_APPLICATION_URL"),
            "ExecutionEnvironment", List.of("CRAFT_EXECUTION_ENVIRONMENT"),
            "ArtifactRetentionDays", List.of("CRAFT_ARTIFACT_RETENTION_DAYS"));
    private static final Set<String> SENSITIVE_KEYS;

    static {
        Map<String, List<String>> overrides = new LinkedHashMap<>();
        overrides.put("Username", List.of("CRAFT_USERNAME"));
        overrides.put("Password", List.of("CRAFT_PASSWORD"));
        overrides.put("Domain", List.of("CRAFT_DOMAIN"));
        overrides.put("ALM_UserId", List.of("CRAFT_ALM_USER_ID", "ALM_USERID"));
        overrides.put("ALM_UserPassword", List.of("CRAFT_ALM_USER_PASSWORD", "ALM_USERPASSWORD"));
        SENSITIVE_ENV_OVERRIDES = Collections.unmodifiableMap(overrides);
        SENSITIVE_KEYS = Set.of("Username", "Password", "Domain", "ALM_UserId", "ALM_UserPassword");
    }

    private final Map<String, String> values;
    private final UnaryOperator<String> envLookup;
    private final Path sourceFile;
    private volatile boolean loggedValidation;

    private Settings(Map<String, String> values, UnaryOperator<String> envLookup, Path sourceFile) {
        this.values = Collections.unmodifiableMap(new LinkedHashMap<>(values));
        this.envLookup = Objects.requireNonNull(envLookup, "envLookup must not be null");
        this.sourceFile = sourceFile;
    }

    /**
     * Loads {@code Global Settings.properties} from the given project root directory.
     */
    public static Settings loadFromRoot(Path projectRoot) {
        Objects.requireNonNull(projectRoot, "projectRoot must not be null");
        return load(projectRoot.resolve(DEFAULT_FILE_NAME), System::getenv);
    }

    /**
     * Loads and validates {@code Global Settings.properties} from the given project root directory.
     */
    public static Settings loadAndValidateFromRoot(Path projectRoot) {
        Settings settings = loadFromRoot(projectRoot);
        settings.validate();
        return settings;
    }

    /**
     * Loads configuration properties from the specified file using {@link System#getenv(String)} for overrides.
     */
    public static Settings load(Path file) {
        return load(file, System::getenv);
    }

    /**
     * Loads configuration properties from the specified file with a custom environment lookup function.
     */
    public static Settings load(Path file, UnaryOperator<String> envLookup) {
        Objects.requireNonNull(file, "Configuration file path must not be null");
        Objects.requireNonNull(envLookup, "envLookup must not be null");
        Path normalized = file.toAbsolutePath().normalize();
        if (!Files.exists(normalized)) {
            throw new ConfigurationException("Configuration file not found: " + normalized);
        }
        if (!Files.isRegularFile(normalized)) {
            throw new ConfigurationException("Configuration path is not a regular file: " + normalized);
        }
        Properties raw = new Properties();
        try (InputStream in = Files.newInputStream(normalized)) {
            raw.load(in);
        } catch (IOException e) {
            throw new ConfigurationException("Failed to read configuration file '" + normalized + "': " + e.getMessage(), e);
        }
        Settings settings = fromProperties(raw, envLookup, normalized);
        log.info("Loaded {} properties from '{}'", raw.size(), normalized);
        return settings;
    }

    /**
     * Creates a {@link Settings} instance from in-memory {@link Properties} (useful for unit tests).
     */
    public static Settings fromProperties(Properties properties) {
        return fromProperties(properties, System::getenv, null);
    }

    /**
     * Creates a {@link Settings} instance from in-memory {@link Properties} and custom environment lookup.
     */
    public static Settings fromProperties(Properties properties, UnaryOperator<String> envLookup) {
        return fromProperties(properties, envLookup, null);
    }

    private static Settings fromProperties(Properties properties, UnaryOperator<String> envLookup, Path sourceFile) {
        Objects.requireNonNull(properties, "properties must not be null");
        Objects.requireNonNull(envLookup, "envLookup must not be null");
        Map<String, String> copied = new LinkedHashMap<>();
        for (String name : properties.stringPropertyNames()) {
            copied.put(name, properties.getProperty(name));
        }
        return new Settings(copied, envLookup, sourceFile);
    }

    public Optional<Path> sourceFile() {
        return Optional.ofNullable(sourceFile);
    }

    public static boolean isSensitiveKey(String key) {
        if (key == null) {
            return false;
        }
        if (SENSITIVE_KEYS.contains(key)) {
            return true;
        }
        String lower = key.toLowerCase(Locale.ROOT);
        return lower.contains("password") || lower.contains("secret") || lower.contains("token");
    }

    /**
     * Backward-compatible String accessor returning {@code fallback} when a key is absent or blank.
     */
    public String get(String key, String fallback) {
        return getString(key, fallback);
    }

    /**
     * Returns the trimmed property value (with environment override applied for sensitive keys),
     * or {@code defaultValue} when the property is absent or blank.
     */
    public String getString(String key, String defaultValue) {
        return getOptionalString(key).orElse(defaultValue);
    }

    /**
     * Returns the non-blank property value if configured (considering environment overrides for sensitive keys).
     */
    public Optional<String> getOptionalString(String key) {
        Objects.requireNonNull(key, "Property key must not be null");
        List<String> envCandidates = SENSITIVE_ENV_OVERRIDES.get(key);
        if (envCandidates == null) envCandidates = ENV_OVERRIDES.get(key);
        if (envCandidates != null) {
            for (String envVar : envCandidates) {
                String envVal = envLookup.apply(envVar);
                if (envVal != null && !envVal.trim().isEmpty()) {
                    log.debug("Resolved property '{}' from environment variable '{}'", key, envVar);
                    return Optional.of(envVal.trim());
                }
            }
        }
        String raw = values.get(key);
        if (raw == null) {
            return Optional.empty();
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? Optional.empty() : Optional.of(trimmed);
    }

    /**
     * Parses an integer property, returning {@code defaultValue} if missing or blank.
     *
     * @throws ConfigurationException if the configured value is non-blank and not a valid integer
     */
    public int getInt(String key, int defaultValue) {
        OptionalInt parsed = getOptionalInt(key);
        return parsed.isPresent() ? parsed.getAsInt() : defaultValue;
    }

    /**
     * Parses an optional integer property.
     *
     * @throws ConfigurationException if the configured value is non-blank and not a valid integer
     */
    public OptionalInt getOptionalInt(String key) {
        Optional<String> raw = getOptionalString(key);
        if (raw.isEmpty()) {
            return OptionalInt.empty();
        }
        try {
            return OptionalInt.of(Integer.parseInt(raw.get()));
        } catch (NumberFormatException e) {
            throw new ConfigurationException(
                    "Invalid integer value for property '" + key + "': '" + safeDisplay(key, raw.get()) + "'", e);
        }
    }

    /**
     * Parses a long property, returning {@code defaultValue} if missing or blank.
     *
     * @throws ConfigurationException if the configured value is non-blank and not a valid long
     */
    public long getLong(String key, long defaultValue) {
        OptionalLong parsed = getOptionalLong(key);
        return parsed.isPresent() ? parsed.getAsLong() : defaultValue;
    }

    /**
     * Parses an optional long property.
     *
     * @throws ConfigurationException if the configured value is non-blank and not a valid long
     */
    public OptionalLong getOptionalLong(String key) {
        Optional<String> raw = getOptionalString(key);
        if (raw.isEmpty()) {
            return OptionalLong.empty();
        }
        try {
            return OptionalLong.of(Long.parseLong(raw.get()));
        } catch (NumberFormatException e) {
            throw new ConfigurationException(
                    "Invalid long value for property '" + key + "': '" + safeDisplay(key, raw.get()) + "'", e);
        }
    }

    /**
     * Parses a boolean property ({@code True}/{@code False}, case-insensitive), returning {@code defaultValue}
     * when missing or blank.
     *
     * @throws ConfigurationException if the configured value is non-blank and neither {@code true} nor {@code false}
     */
    public boolean getBoolean(String key, boolean defaultValue) {
        return getOptionalBoolean(key).orElse(defaultValue);
    }

    /**
     * Parses an optional boolean property ({@code True}/{@code False}, case-insensitive).
     *
     * @throws ConfigurationException if the configured value is non-blank and neither {@code true} nor {@code false}
     */
    public Optional<Boolean> getOptionalBoolean(String key) {
        Optional<String> raw = getOptionalString(key);
        if (raw.isEmpty()) {
            return Optional.empty();
        }
        String normalized = raw.get().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "true" -> Optional.of(Boolean.TRUE);
            case "false" -> Optional.of(Boolean.FALSE);
            default -> throw new ConfigurationException(
                    "Invalid boolean value for property '" + key + "': '" + safeDisplay(key, raw.get())
                            + "'. Expected 'True' or 'False'.");
        };
    }

    /**
     * Validates mandatory framework settings and active conditional integrations before execution starts.
     * Optional integrations (Proxy, NTLM, ALM, Jenkins, Jira) are not rejected when disabled.
     *
     * @throws ConfigurationException containing all actionable validation failures
     */
    public void validate() {
        List<String> errors = new ArrayList<>();

        requireNonBlank("ProjectName", errors);
        requireNonBlank("DefaultDatasheet", errors);
        requireNonBlank("Approach", errors);
        requireNonBlank("DefaultBrowser", errors);
        requireNonBlank("DefaultExecutionMode", errors);
        requirePositiveInt("ObjectSyncTimeout", errors);
        requirePositiveInt("PageLoadTimeout", errors);
        requireNonBlank("RunConfiguration", errors);
        String onError=getString("OnError","NEXT_ITERATION").toUpperCase(Locale.ROOT);
        if(!Set.of("NEXT_ITERATION","CONTINUE").contains(onError))errors.add("Unsupported OnError policy '"+onError+"'. Supported policies: NEXT_ITERATION, CONTINUE");

        // Validate optional numeric/boolean settings only if they are present so typos fail early
        validateOptionalPositiveInt("NumberOfThreads", errors);
        validateOptionalPositiveInt("GridConnectTimeout", errors);
        validateOptionalPositiveInt("GridReadTimeout", errors);
        validateOptionalNonNegativeInt("FailedCount", errors);
        try {
            OptionalInt retries=getOptionalInt("RetryAttempts");
            if(retries.isPresent()&&retries.getAsInt()<0)errors.add("Property 'RetryAttempts' must be 0 or greater when specified (found "+retries.getAsInt()+")");
            if(retries.isPresent()&&retries.getAsInt()>10)errors.add("Property 'RetryAttempts' must be 10 or less to prevent unbounded reruns (found "+retries.getAsInt()+")");
        } catch(ConfigurationException e){errors.add(e.getMessage());}
        validateOptionalNonNegativeInt("LogLevel", errors);
        validateOptionalNonNegativeInt("ArtifactRetentionDays", errors);

        // Conditional Proxy validation (only when ProxyRequired=True)
        Optional<Boolean> proxyRequired = validateOptionalBoolean("ProxyRequired", errors);
        if (proxyRequired.orElse(false)) {
            requireNonBlank("ProxyHost", errors);
            OptionalInt port = validateOptionalPositiveInt("ProxyPort", errors);
            if (port.isEmpty() && getOptionalString("ProxyPort").isEmpty()) {
                errors.add("Property 'ProxyPort' is required when ProxyRequired=True");
            } else if (port.isPresent() && port.getAsInt() > 65535) {
                errors.add("Property 'ProxyPort' must be between 1 and 65535 when ProxyRequired=True (found " + port.getAsInt() + ")");
            }
        }

        // Conditional NTLM authentication validation (only when ProxyAuthenticationRequired=True)
        Optional<Boolean> proxyAuthRequired = validateOptionalBoolean("ProxyAuthenticationRequired", errors);
        if (proxyAuthRequired.orElse(false)) {
            if (getOptionalString("Username").isEmpty()) {
                errors.add("Property 'Username' (or env CRAFT_USERNAME) is required when ProxyAuthenticationRequired=True");
            }
            if (getOptionalString("Password").isEmpty()) {
                errors.add("Property 'Password' (or env CRAFT_PASSWORD) is required when ProxyAuthenticationRequired=True");
            }
        }

        // Conditional Grid validation (only when GridExecution=True)
        Optional<Boolean> gridExecution = validateOptionalBoolean("GridExecution", errors);
        if (gridExecution.orElse(false)) {
            requireNonBlank("RemoteUrl", errors);
        }

        // Conditional ALM validation (only when isUploadtoALM=True)
        Optional<Boolean> uploadToAlm = validateOptionalBoolean("isUploadtoALM", errors);
        if (uploadToAlm.orElse(false)) {
            requireNonBlank("ALM_Url", errors);
            requireNonBlank("ALM_Domain", errors);
            requireNonBlank("ALM_Project", errors);
            if (getOptionalString("ALM_UserId").isEmpty()) {
                errors.add("Property 'ALM_UserId' (or env CRAFT_ALM_USER_ID) is required when isUploadtoALM=True");
            }
            if (getOptionalString("ALM_UserPassword").isEmpty()) {
                errors.add("Property 'ALM_UserPassword' (or env CRAFT_ALM_USER_PASSWORD) is required when isUploadtoALM=True");
            }
        }

        // Validate remaining boolean flags if populated
        validateOptionalBoolean("JenkinsEmailTrigger", errors);
        validateOptionalBoolean("isUploadtoJIRA", errors);
        validateOptionalBoolean("Headless", errors);
        validateOptionalBoolean("IncognitoMode", errors);
        validateOptionalBoolean("BatchExecution", errors);
        validateOptionalBoolean("ParallelExecution", errors);
        validateOptionalBoolean("WriteDataSheetLog", errors);
        validateOptionalBoolean("DesktopScreenshot", errors);
        validateOptionalBoolean("MethodInclude", errors);
        validateOptionalBoolean("HtmlReport", errors);
        validateOptionalBoolean("ExcelReport", errors);
        validateOptionalBoolean("IncludeTestDataInReport", errors);
        validateOptionalBoolean("TakeScreenshotFailedStep", errors);
        validateOptionalBoolean("TakeScreenshotPassedStep", errors);
        validateOptionalBoolean("ConsolidateScreenshotsInWordDoc", errors);
        validateOptionalBoolean("ConsolidateScreenshotsInPDF", errors);

        if (!errors.isEmpty()) {
            log.error("Configuration validation failed with {} error(s): {}", errors.size(), errors);
            throw new ConfigurationException("Invalid Global Settings configuration", errors);
        }

        if (!loggedValidation) {
            loggedValidation = true;
            log.info("Validated configuration successfully: ProjectName='{}', Approach='{}', RunConfiguration='{}', DefaultDatasheet='{}'",
                    general().projectName(),
                    frameworkApproach().approach(),
                    allocator().runConfiguration(),
                    general().defaultDatasheet());
        }
    }

    private void requireNonBlank(String key, List<String> errors) {
        if (getOptionalString(key).isEmpty()) {
            errors.add("Mandatory property '" + key + "' is missing or blank");
        }
    }

    private void requirePositiveInt(String key, List<String> errors) {
        Optional<String> raw = getOptionalString(key);
        if (raw.isEmpty()) {
            errors.add("Mandatory numeric property '" + key + "' is missing or blank");
            return;
        }
        try {
            int parsed = Integer.parseInt(raw.get());
            if (parsed <= 0) {
                errors.add("Property '" + key + "' must be a positive integer greater than 0 (found " + parsed + ")");
            }
        } catch (NumberFormatException e) {
            errors.add("Property '" + key + "' must be a valid integer (found '" + safeDisplay(key, raw.get()) + "')");
        }
    }

    private OptionalInt validateOptionalPositiveInt(String key, List<String> errors) {
        try {
            OptionalInt val = getOptionalInt(key);
            if (val.isPresent() && val.getAsInt() <= 0) {
                errors.add("Property '" + key + "' must be greater than 0 when specified (found " + val.getAsInt() + ")");
            }
            return val;
        } catch (ConfigurationException e) {
            errors.add(e.getMessage());
            return OptionalInt.empty();
        }
    }

    private void validateOptionalNonNegativeInt(String key, List<String> errors) {
        try {
            OptionalInt val = getOptionalInt(key);
            if (val.isPresent() && val.getAsInt() < 0) {
                errors.add("Property '" + key + "' must be 0 or greater when specified (found " + val.getAsInt() + ")");
            }
        } catch (ConfigurationException e) {
            errors.add(e.getMessage());
        }
    }

    private Optional<Boolean> validateOptionalBoolean(String key, List<String> errors) {
        try {
            return getOptionalBoolean(key);
        } catch (ConfigurationException e) {
            errors.add(e.getMessage());
            return Optional.empty();
        }
    }

    private static String safeDisplay(String key, String value) {
        return isSensitiveKey(key) ? "[REDACTED]" : value;
    }

    // -------------------------------------------------------------------------
    // Categorized Configuration Views (Categories 1 - 12)
    // -------------------------------------------------------------------------

    public GeneralSettings general() {
        return new GeneralSettings(
                getString("ProjectName", ""),
                getString("DefaultDatasheet", "General_Data"),
                getString("DataReferenceIdentifier", "#"),
                getOptionalString("DateFormatString"),
                getOptionalString("ApplicationUrl"));
    }

    public FrameworkApproachSettings frameworkApproach() {
        return new FrameworkApproachSettings(getString("Approach", "KeywordDriven"));
    }

    public BrowserSettings browser() {
        return new BrowserSettings(
                getString("DefaultBrowser", "Chrome"),
                getOptionalString("InternetExplorerDriverPath"),
                getOptionalString("ChromeDriverPath"),
                getOptionalString("GeckoDriverPath"),
                getOptionalString("edgeDriverPath"),
                getOptionalString("PhantomJSPath"),
                getBoolean("Headless", false),
                getBoolean("IncognitoMode", false));
    }

    public ProxySettings proxy() {
        return new ProxySettings(
                getBoolean("ProxyRequired", false),
                getOptionalString("ProxyHost"),
                getOptionalInt("ProxyPort"));
    }

    public AuthenticationSettings authentication() {
        return new AuthenticationSettings(
                getBoolean("ProxyAuthenticationRequired", false),
                getOptionalString("Domain"),
                getOptionalString("Username"),
                getOptionalString("Password"));
    }

    public ExecutionSettings execution() {
        return new ExecutionSettings(
                getString("DefaultExecutionMode", "LOCAL"),
                getString("OnError", "NEXT_ITERATION"),
                getInt("ObjectSyncTimeout", 10),
                getInt("PageLoadTimeout", 60),
                getOptionalString("ExecutionEnvironment"),
                getOptionalString("ExecutionType"),
                getOptionalString("Executed_By"),
                getInt("FailedCount", 0),
                getBoolean("MethodInclude", false),
                getBoolean("DesktopScreenshot", false),
                getBoolean("BatchExecution", false));
    }

    public AllocatorSettings allocator() {
        return new AllocatorSettings(
                getString("RunConfiguration", "Regen"),
                getInt("NumberOfThreads", 1));
    }

    public RemoteGridSettings remoteGrid() {
        return new RemoteGridSettings(
                getBoolean("GridExecution", false),
                getOptionalString("RemoteUrl"),
                getString("DefaultPlatform", "WINDOWS"));
    }

    public ReportingSettings reporting() {
        return new ReportingSettings(
                getInt("LogLevel", 4),
                getString("TestNGReportPath", "test-output"),
                getBoolean("HtmlReport", true),
                getBoolean("ExcelReport", false),
                getBoolean("IncludeTestDataInReport", false),
                getBoolean("TakeScreenshotFailedStep", true),
                getBoolean("TakeScreenshotPassedStep", true),
                getBoolean("ConsolidateScreenshotsInWordDoc", false),
                getBoolean("ConsolidateScreenshotsInPDF", false),
                getString("ReportsTheme", "CUSTOM"));
    }

    public AlmSettings alm() {
        return new AlmSettings(
                getBoolean("isUploadtoALM", false),
                getOptionalString("ALM_Url"),
                getOptionalString("ALM_UserId"),
                getOptionalString("ALM_UserPassword"),
                getOptionalString("ALM_Domain"),
                getOptionalString("ALM_Project"),
                getOptionalString("ALM_TestSetPath"),
                getOptionalString("ALM_TestSetName"));
    }

    public JenkinsSettings jenkins() {
        return new JenkinsSettings(
                getBoolean("JenkinsEmailTrigger", false),
                getOptionalString("JenkinsSharepath"));
    }

    public JiraSettings jira() {
        return new JiraSettings(getBoolean("isUploadtoJIRA", false));
    }

    // -------------------------------------------------------------------------
    // Category Records
    // -------------------------------------------------------------------------

    public record GeneralSettings(
            String projectName,
            String defaultDatasheet,
            String dataReferenceIdentifier,
            Optional<String> dateFormatString,
            Optional<String> applicationUrl) {}

    public record FrameworkApproachSettings(String approach) {}

    public record BrowserSettings(
            String defaultBrowser,
            Optional<String> internetExplorerDriverPath,
            Optional<String> chromeDriverPath,
            Optional<String> geckoDriverPath,
            Optional<String> edgeDriverPath,
            Optional<String> phantomJsPath,
            boolean headless,
            boolean incognitoMode) {}

    public record ProxySettings(
            boolean proxyRequired,
            Optional<String> proxyHost,
            OptionalInt proxyPort) {}

    public record AuthenticationSettings(
            boolean proxyAuthenticationRequired,
            Optional<String> domain,
            Optional<String> username,
            Optional<String> password) {
        @Override
        public String toString() {
            return "AuthenticationSettings[proxyAuthenticationRequired=" + proxyAuthenticationRequired
                    + ", domain=" + (domain.isPresent() ? "[REDACTED]" : "Optional.empty")
                    + ", username=" + (username.isPresent() ? "[REDACTED]" : "Optional.empty")
                    + ", password=" + (password.isPresent() ? "[REDACTED]" : "Optional.empty") + "]";
        }
    }

    public record ExecutionSettings(
            String defaultExecutionMode,
            String onError,
            int objectSyncTimeout,
            int pageLoadTimeout,
            Optional<String> executionEnvironment,
            Optional<String> executionType,
            Optional<String> executedBy,
            int failedCount,
            boolean methodInclude,
            boolean desktopScreenshot,
            boolean batchExecution) {}

    public record AllocatorSettings(String runConfiguration, int numberOfThreads) {}

    public record RemoteGridSettings(
            boolean gridExecution,
            Optional<String> remoteUrl,
            String defaultPlatform) {}

    public record ReportingSettings(
            int logLevel,
            String testNgReportPath,
            boolean htmlReport,
            boolean excelReport,
            boolean includeTestDataInReport,
            boolean takeScreenshotFailedStep,
            boolean takeScreenshotPassedStep,
            boolean consolidateScreenshotsInWordDoc,
            boolean consolidateScreenshotsInPDF,
            String reportsTheme) {}

    public record AlmSettings(
            boolean uploadToAlm,
            Optional<String> almUrl,
            Optional<String> almUserId,
            Optional<String> almUserPassword,
            Optional<String> almDomain,
            Optional<String> almProject,
            Optional<String> almTestSetPath,
            Optional<String> almTestSetName) {
        @Override
        public String toString() {
            return "AlmSettings[uploadToAlm=" + uploadToAlm
                    + ", almUrl=" + almUrl
                    + ", almUserId=" + (almUserId.isPresent() ? "[REDACTED]" : "Optional.empty")
                    + ", almUserPassword=" + (almUserPassword.isPresent() ? "[REDACTED]" : "Optional.empty")
                    + ", almDomain=" + almDomain
                    + ", almProject=" + almProject
                    + ", almTestSetPath=" + almTestSetPath
                    + ", almTestSetName=" + almTestSetName + "]";
        }
    }

    public record JenkinsSettings(boolean jenkinsEmailTrigger, Optional<String> jenkinsSharepath) {}

    public record JiraSettings(boolean uploadToJira) {}

    @Override
    public String toString() {
        return "Settings[sourceFile=" + sourceFile + ", keyCount=" + values.size() + "]";
    }
}
