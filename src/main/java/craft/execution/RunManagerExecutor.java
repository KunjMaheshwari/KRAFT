package craft.execution;

import craft.config.Settings;
import craft.data.CraftDataTable;
import craft.data.DataReferenceResolver;
import craft.data.CompositeDataReferenceResolver;
import craft.data.PropertiesDataReferenceProvider;
import craft.data.DataTableException;
import craft.data.GeneralDataRecord;
import craft.data.LogRecord;
import craft.execution.model.ResolvedTestCaseData;
import craft.execution.model.RunManagerEntry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Orchestrates Phase 2 test-case selection and Excel data resolution without starting browsers
 * or dispatching application keywords.
 *
 * <p>Pipeline:
 * {@code Settings -> RunManagerReader -> RunManagerEntry -> CraftDataTable -> General_Data -> Business_Flow}.
 */
public final class RunManagerExecutor {
    private static final Logger log = LoggerFactory.getLogger(RunManagerExecutor.class);

    private final Path projectRoot;
    private final Settings settings;
    private final RunManagerReader runManagerReader;
    private final DataReferenceResolver dataReferenceResolver;

    public RunManagerExecutor(Path projectRoot, Settings settings) {
        this(projectRoot, settings, new RunManagerReader(), defaultResolver(projectRoot, settings));
    }

    private static DataReferenceResolver defaultResolver(Path root, Settings settings) {
        Path configured = settings.getOptionalString("DataReferenceFile")
                .map(Path::of).orElse(Path.of("Test Data", "references.properties"));
        if (!configured.isAbsolute()) configured = root.toAbsolutePath().normalize().resolve(configured);
        return new CompositeDataReferenceResolver(List.of(new PropertiesDataReferenceProvider(configured)));
    }

    public RunManagerExecutor(
            Path projectRoot,
            Settings settings,
            RunManagerReader runManagerReader,
            DataReferenceResolver dataReferenceResolver) {
        this.projectRoot = Objects.requireNonNull(projectRoot, "projectRoot must not be null").toAbsolutePath().normalize();
        this.settings = Objects.requireNonNull(settings, "settings must not be null");
        this.runManagerReader = Objects.requireNonNull(runManagerReader, "runManagerReader must not be null");
        this.dataReferenceResolver = Objects.requireNonNull(dataReferenceResolver, "dataReferenceResolver must not be null");
    }

    /**
     * Resolves selected Run Manager entries and scenario data. Browser execution is owned by {@link FrameworkExecutionEngine}.
     */
    public List<ResolvedTestCaseData> execute() {
        List<ResolvedTestCaseData> resolved = resolveSelectedTestCases();
        if (resolved.isEmpty()) {
            log.info("No test cases selected for execution (Execute=Yes) in RunConfiguration '{}'.",
                    settings.allocator().runConfiguration());
        } else {
            log.info("Resolved {} selected test case(s) for RunConfiguration '{}'. Allocator can now execute the resolved workflows.",
                    resolved.size(), settings.allocator().runConfiguration());
        }
        return resolved;
    }

    /**
     * Resolves all {@code Execute=Yes} rows in the configured Run Manager worksheet into
     * {@link ResolvedTestCaseData} objects containing matched {@code General_Data} records and
     * ordered {@code Business_Flow} keywords.
     */
    public List<ResolvedTestCaseData> resolveSelectedTestCases() {
        settings.validate();

        Path runManagerPath = RunManagerReader.resolveRunManagerPath(projectRoot);
        String runConfigSheet = settings.allocator().runConfiguration();
        List<RunManagerEntry> selectedEntries = runManagerReader.readSelectedEntries(runManagerPath, runConfigSheet);

        if (selectedEntries.isEmpty()) {
            return List.of();
        }

        Path dataSheetDirectory = projectRoot.resolve("DataSheet");
        String defaultDatasheet = settings.general().defaultDatasheet();
        String referenceIdentifier = settings.general().dataReferenceIdentifier();

        Map<Path, CraftDataTable> openedTables = new LinkedHashMap<>();
        try {
            List<ResolvedTestCaseData> results = new ArrayList<>();
            for (RunManagerEntry entry : selectedEntries) {
                Path scenarioWorkbook = CraftDataTable.resolveScenarioWorkbookPath(
                        dataSheetDirectory, entry.testScenario());
                CraftDataTable dataTable = openedTables.computeIfAbsent(
                        scenarioWorkbook,
                        path -> new CraftDataTable(path, defaultDatasheet, referenceIdentifier, dataReferenceResolver));

                List<GeneralDataRecord> rawGeneralRecords = dataTable.getGeneralDataRecords(entry.testCase());
                List<GeneralDataRecord> resolvedGeneralRecords = rawGeneralRecords.stream()
                        .map(dataTable::resolveDataReferences)
                        .toList();

                List<String> keywords = dataTable.getKeywords(entry.testCase());
                if (keywords.isEmpty()) {
                    throw new DataTableException("No executable keywords found in worksheet '"
                            + CraftDataTable.BUSINESS_FLOW_SHEET + "' for selected TestCase '"
                            + entry.testCase() + "' (Run Manager Excel row " + entry.sourceRowNumber() + ")");
                }

                List<LogRecord> logRecords = dataTable.hasSheet(CraftDataTable.LOG_SHEET)
                        ? dataTable.getLogRecords(entry.testCase())
                        : List.of();

                log.info("Prepared Run Manager row {} [Scenario='{}', TestCase='{}', Instance='{}']: "
                                + "{} '{}' record(s), {} Business_Flow keyword(s) {}",
                        entry.sourceRowNumber(),
                        entry.testScenario(),
                        entry.testCase(),
                        entry.testInstance().orElse(""),
                        resolvedGeneralRecords.size(),
                        defaultDatasheet,
                        keywords.size(),
                        keywords);

                results.add(new ResolvedTestCaseData(
                        entry,
                        scenarioWorkbook,
                        resolvedGeneralRecords,
                        keywords,
                        logRecords));
            }
            return Collections.unmodifiableList(results);
        } finally {
            for (CraftDataTable table : openedTables.values()) {
                table.close();
            }
        }
    }
}
