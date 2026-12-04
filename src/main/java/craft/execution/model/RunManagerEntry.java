package craft.execution.model;

import java.util.Objects;
import java.util.Optional;

/**
 * Immutable, POI-independent domain model representing a row from {@code Run Manager.xlsx}
 * (worksheet {@code Regen}).
 *
 * <p>Preserves all 21 observed columns along with the 1-based Excel row number. Optional cells
 * that are blank in Excel remain {@link Optional#empty()} rather than being coerced into
 * unverified default values.
 */
public final class RunManagerEntry {
    private final int sourceRowNumber;
    private final String testScenario;
    private final String testCase;
    private final Optional<String> testInstance;
    private final Optional<String> description;
    private final boolean execute;
    private final String rawExecute;
    private final Optional<String> iterationMode;
    private final Optional<Integer> endIteration;
    private final Optional<String> executionMode;
    private final Optional<String> mobileToolName;
    private final Optional<String> mobileExecutionPlatform;
    private final Optional<String> mobileOSVersion;
    private final Optional<String> deviceName;
    private final Optional<String> browser;
    private final Optional<String> browserVersion;
    private final Optional<String> platform;
    private final Optional<Integer> seeTestPort;
    private final Optional<String> author;
    private final Optional<String> reviewer;
    private final Optional<Boolean> rerunStatus;
    private final Optional<String> executionloop;
    private final Optional<Integer> iterationcheck;

    private RunManagerEntry(Builder builder) {
        if (builder.sourceRowNumber < 1) {
            throw new IllegalArgumentException("sourceRowNumber must be >= 1 (found " + builder.sourceRowNumber + ")");
        }
        if (builder.testScenario == null || builder.testScenario.isBlank()) {
            throw new IllegalArgumentException("Row " + builder.sourceRowNumber + ": Mandatory field 'TestScenario' must not be blank");
        }
        if (builder.testCase == null || builder.testCase.isBlank()) {
            throw new IllegalArgumentException("Row " + builder.sourceRowNumber + ": Mandatory field 'TestCase' must not be blank");
        }
        if (builder.rawExecute == null || builder.rawExecute.isBlank()) {
            throw new IllegalArgumentException("Row " + builder.sourceRowNumber + ": Mandatory field 'Execute' must not be blank");
        }

        this.sourceRowNumber = builder.sourceRowNumber;
        this.testScenario = builder.testScenario;
        this.testCase = builder.testCase;
        this.testInstance = optionalNonBlank(builder.testInstance);
        this.description = optionalNonBlank(builder.description);
        this.execute = builder.execute;
        this.rawExecute = builder.rawExecute;
        this.iterationMode = optionalNonBlank(builder.iterationMode);
        this.endIteration = Objects.requireNonNull(builder.endIteration, "endIteration must not be null");
        this.executionMode = optionalNonBlank(builder.executionMode);
        this.mobileToolName = optionalNonBlank(builder.mobileToolName);
        this.mobileExecutionPlatform = optionalNonBlank(builder.mobileExecutionPlatform);
        this.mobileOSVersion = optionalNonBlank(builder.mobileOSVersion);
        this.deviceName = optionalNonBlank(builder.deviceName);
        this.browser = optionalNonBlank(builder.browser);
        this.browserVersion = optionalNonBlank(builder.browserVersion);
        this.platform = optionalNonBlank(builder.platform);
        this.seeTestPort = Objects.requireNonNull(builder.seeTestPort, "seeTestPort must not be null");
        this.author = optionalNonBlank(builder.author);
        this.reviewer = optionalNonBlank(builder.reviewer);
        this.rerunStatus = Objects.requireNonNull(builder.rerunStatus, "rerunStatus must not be null");
        this.executionloop = optionalNonBlank(builder.executionloop);
        this.iterationcheck = Objects.requireNonNull(builder.iterationcheck, "iterationcheck must not be null");
    }

    private static Optional<String> optionalNonBlank(String value) {
        return (value == null || value.isBlank()) ? Optional.empty() : Optional.of(value);
    }

    public static Builder builder() {
        return new Builder();
    }

    public int sourceRowNumber() {
        return sourceRowNumber;
    }

    public String testScenario() {
        return testScenario;
    }

    public String testCase() {
        return testCase;
    }

    public Optional<String> testInstance() {
        return testInstance;
    }

    public Optional<String> description() {
        return description;
    }

    /**
     * Returns {@code true} when {@code Execute} equals {@code Yes} (case-insensitive).
     */
    public boolean execute() {
        return execute;
    }

    /**
     * Alias for {@link #execute()} indicating whether this entry is selected for execution.
     */
    public boolean isSelected() {
        return execute;
    }

    public String rawExecute() {
        return rawExecute;
    }

    public Optional<String> iterationMode() {
        return iterationMode;
    }

    public Optional<Integer> endIteration() {
        return endIteration;
    }

    public Optional<String> executionMode() {
        return executionMode;
    }

    public Optional<String> mobileToolName() {
        return mobileToolName;
    }

    public Optional<String> mobileExecutionPlatform() {
        return mobileExecutionPlatform;
    }

    public Optional<String> mobileOSVersion() {
        return mobileOSVersion;
    }

    public Optional<String> deviceName() {
        return deviceName;
    }

    public Optional<String> browser() {
        return browser;
    }

    public Optional<String> browserVersion() {
        return browserVersion;
    }

    public Optional<String> platform() {
        return platform;
    }

    public Optional<Integer> seeTestPort() {
        return seeTestPort;
    }

    public Optional<String> author() {
        return author;
    }

    public Optional<String> reviewer() {
        return reviewer;
    }

    public Optional<Boolean> rerunStatus() {
        return rerunStatus;
    }

    public Optional<String> executionloop() {
        return executionloop;
    }

    public Optional<Integer> iterationcheck() {
        return iterationcheck;
    }

    @Override
    public String toString() {
        return "RunManagerEntry[row=" + sourceRowNumber
                + ", TestScenario='" + testScenario + "'"
                + ", TestCase='" + testCase + "'"
                + ", TestInstance=" + testInstance.orElse("")
                + ", Execute=" + rawExecute
                + ", IterationMode=" + iterationMode.orElse("")
                + ", ExecutionMode=" + executionMode.orElse("")
                + ", Browser=" + browser.orElse("")
                + ", Platform=" + platform.orElse("") + "]";
    }

    public static final class Builder {
        private int sourceRowNumber;
        private String testScenario;
        private String testCase;
        private String testInstance;
        private String description;
        private boolean execute;
        private String rawExecute;
        private String iterationMode;
        private Optional<Integer> endIteration = Optional.empty();
        private String executionMode;
        private String mobileToolName;
        private String mobileExecutionPlatform;
        private String mobileOSVersion;
        private String deviceName;
        private String browser;
        private String browserVersion;
        private String platform;
        private Optional<Integer> seeTestPort = Optional.empty();
        private String author;
        private String reviewer;
        private Optional<Boolean> rerunStatus = Optional.empty();
        private String executionloop;
        private Optional<Integer> iterationcheck = Optional.empty();

        private Builder() {}

        public Builder sourceRowNumber(int sourceRowNumber) {
            this.sourceRowNumber = sourceRowNumber;
            return this;
        }

        public Builder testScenario(String testScenario) {
            this.testScenario = testScenario;
            return this;
        }

        public Builder testCase(String testCase) {
            this.testCase = testCase;
            return this;
        }

        public Builder testInstance(String testInstance) {
            this.testInstance = testInstance;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder execute(boolean execute, String rawExecute) {
            this.execute = execute;
            this.rawExecute = rawExecute;
            return this;
        }

        public Builder iterationMode(String iterationMode) {
            this.iterationMode = iterationMode;
            return this;
        }

        public Builder endIteration(Optional<Integer> endIteration) {
            this.endIteration = Objects.requireNonNull(endIteration);
            return this;
        }

        public Builder executionMode(String executionMode) {
            this.executionMode = executionMode;
            return this;
        }

        public Builder mobileToolName(String mobileToolName) {
            this.mobileToolName = mobileToolName;
            return this;
        }

        public Builder mobileExecutionPlatform(String mobileExecutionPlatform) {
            this.mobileExecutionPlatform = mobileExecutionPlatform;
            return this;
        }

        public Builder mobileOSVersion(String mobileOSVersion) {
            this.mobileOSVersion = mobileOSVersion;
            return this;
        }

        public Builder deviceName(String deviceName) {
            this.deviceName = deviceName;
            return this;
        }

        public Builder browser(String browser) {
            this.browser = browser;
            return this;
        }

        public Builder browserVersion(String browserVersion) {
            this.browserVersion = browserVersion;
            return this;
        }

        public Builder platform(String platform) {
            this.platform = platform;
            return this;
        }

        public Builder seeTestPort(Optional<Integer> seeTestPort) {
            this.seeTestPort = Objects.requireNonNull(seeTestPort);
            return this;
        }

        public Builder author(String author) {
            this.author = author;
            return this;
        }

        public Builder reviewer(String reviewer) {
            this.reviewer = reviewer;
            return this;
        }

        public Builder rerunStatus(Optional<Boolean> rerunStatus) {
            this.rerunStatus = Objects.requireNonNull(rerunStatus);
            return this;
        }

        public Builder executionloop(String executionloop) {
            this.executionloop = executionloop;
            return this;
        }

        public Builder iterationcheck(Optional<Integer> iterationcheck) {
            this.iterationcheck = Objects.requireNonNull(iterationcheck);
            return this;
        }

        public RunManagerEntry build() {
            return new RunManagerEntry(this);
        }
    }
}
