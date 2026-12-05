package craft.data;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Central Excel data-access and resolution component corresponding to CRAFT's {@code CraftDataTable.java}.
 *
 * <p>Capabilities:
 * <ul>
 *   <li>Reads both {@code .xlsx} and {@code .xls} workbooks safely via read-only streams without
 *       modifying source files on disk.</li>
 *   <li>Dynamically discovers worksheets, column headers, and 1-based Excel row numbers.</li>
 *   <li>Reads {@code General_Data} (or configured {@code DefaultDatasheet}) preserving exact
 *       {@code TC_ID} and cell values, with proposed composite lookup by
 *       {@code (TC_ID, Iteration, SubIteration)}.</li>
 *   <li>Dynamically discovers {@code Keyword_N} columns in {@code Business_Flow}, sorting by integer
 *       suffix rather than lexicographical order and skipping blank cells.</li>
 *   <li>Delegates {@code DataReferenceIdentifier} ({@code #}) tokens through an extensible
 *       {@link DataReferenceResolver}.</li>
 *   <li>Provides read-only access to the {@code Log} worksheet ({@code TestCase_Name},
 *       {@code Keyword}, {@code Description}).</li>
 * </ul>
 */
public final class CraftDataTable implements AutoCloseable {
    private static final Logger log = LoggerFactory.getLogger(CraftDataTable.class);

    public static final String DEFAULT_GENERAL_DATA_SHEET = "General_Data";
    public static final String BUSINESS_FLOW_SHEET = "Business_Flow";
    public static final String LOG_SHEET = "Log";
    public static final String DEFAULT_REFERENCE_IDENTIFIER = "#";

    private static final String KEYWORD_PREFIX = "Keyword_";
    private static final Pattern KEYWORD_COLUMN_PATTERN = Pattern.compile("^Keyword_(\\d+)$");

    private final Path workbookPath;
    private final String defaultDatasheetName;
    private final String dataReferenceIdentifier;
    private final DataReferenceResolver referenceResolver;
    private final Map<String, SheetTable> sheets;
    private boolean closed;

    public CraftDataTable(Path workbookPath) {
        this(workbookPath, DEFAULT_GENERAL_DATA_SHEET, DEFAULT_REFERENCE_IDENTIFIER, new PendingDataReferenceResolver());
    }

    public CraftDataTable(
            Path workbookPath,
            String defaultDatasheetName,
            String dataReferenceIdentifier,
            DataReferenceResolver referenceResolver) {
        Objects.requireNonNull(workbookPath, "workbookPath must not be null");
        Objects.requireNonNull(defaultDatasheetName, "defaultDatasheetName must not be null");
        Objects.requireNonNull(dataReferenceIdentifier, "dataReferenceIdentifier must not be null");
        Objects.requireNonNull(referenceResolver, "referenceResolver must not be null");

        if (defaultDatasheetName.isBlank()) {
            throw new IllegalArgumentException("defaultDatasheetName must not be blank");
        }

        this.workbookPath = workbookPath.toAbsolutePath().normalize();
        this.defaultDatasheetName = defaultDatasheetName;
        this.dataReferenceIdentifier = dataReferenceIdentifier;
        this.referenceResolver = referenceResolver;
        this.sheets = loadWorkbookSnapshot(this.workbookPath);
    }

    /**
     * Resolves a scenario datasheet workbook inside {@code dataSheetDirectory} by checking
     * {@code <scenarioName>.xlsx} first and falling back to {@code <scenarioName>.xls}.
     */
    public static Path resolveScenarioWorkbookPath(Path dataSheetDirectory, String scenarioName) {
        Objects.requireNonNull(dataSheetDirectory, "dataSheetDirectory must not be null");
        if (scenarioName == null || scenarioName.isBlank()) {
            throw new DataTableException("TestScenario name must not be blank when resolving DataSheet workbook");
        }
        Path directory = dataSheetDirectory.toAbsolutePath().normalize();
        if (scenarioName.endsWith(".xlsx") || scenarioName.endsWith(".xls")) {
            Path direct = directory.resolve(scenarioName).normalize();
            requireInsideDataSheetDirectory(directory, direct, scenarioName);
            if (Files.isRegularFile(direct)) {
                return direct;
            }
            throw new DataTableException("Scenario workbook not found: " + direct);
        }
        Path xlsx = directory.resolve(scenarioName + ".xlsx").normalize();
        requireInsideDataSheetDirectory(directory, xlsx, scenarioName);
        if (Files.isRegularFile(xlsx)) {
            return xlsx;
        }
        Path xls = directory.resolve(scenarioName + ".xls").normalize();
        requireInsideDataSheetDirectory(directory, xls, scenarioName);
        if (Files.isRegularFile(xls)) {
            return xls;
        }
        throw new DataTableException("Scenario workbook not found for scenario '" + scenarioName
                + "' (checked '" + xlsx + "' and '" + xls + "')");
    }

    private static void requireInsideDataSheetDirectory(Path directory, Path candidate, String scenarioName) {
        if (!candidate.startsWith(directory) || candidate.equals(directory)) {
            throw new DataTableException("TestScenario '" + scenarioName + "' must resolve to a workbook inside the DataSheet directory");
        }
        if (Files.exists(candidate)) {
            try {
                if (!candidate.toRealPath().startsWith(directory.toRealPath())) {
                    throw new DataTableException("TestScenario '" + scenarioName + "' must resolve to a workbook inside the DataSheet directory");
                }
            } catch (IOException e) {
                throw new DataTableException("Cannot safely resolve scenario workbook for TestScenario '" + scenarioName + "'",e);
            }
        }
    }

    private static Map<String, SheetTable> loadWorkbookSnapshot(Path path) {
        if (!Files.exists(path)) {
            throw new DataTableException("Workbook file not found: " + path);
        }
        if (!Files.isRegularFile(path)) {
            throw new DataTableException("Workbook path is not a regular file: " + path);
        }
        log.info("Opening workbook '{}'", path);
        try (InputStream in = Files.newInputStream(path);
             Workbook workbook = WorkbookFactory.create(in)) {

            DataFormatter formatter = new DataFormatter();
            FormulaEvaluator evaluator = workbook.getCreationHelper().createFormulaEvaluator();
            Map<String, SheetTable> loaded = new LinkedHashMap<>();

            int numberOfSheets = workbook.getNumberOfSheets();
            for (int i = 0; i < numberOfSheets; i++) {
                Sheet sheet = workbook.getSheetAt(i);
                String sheetName = sheet.getSheetName();
                SheetTable parsed = parseSheet(path, sheet, formatter, evaluator);
                loaded.put(sheetName, parsed);
                log.debug("Discovered worksheet '{}' in '{}' with {} header(s) and {} data row(s)",
                        sheetName, path.getFileName(), parsed.headers().size(), parsed.rows().size());
            }
            log.info("Loaded workbook '{}' with {} worksheet(s): {}", path.getFileName(), loaded.size(), loaded.keySet());
            return Collections.unmodifiableMap(loaded);
        } catch (DataTableException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            throw new DataTableException("Failed to read workbook '" + path + "': " + e.getMessage(), e);
        }
    }

    private static SheetTable parseSheet(
            Path path,
            Sheet sheet,
            DataFormatter formatter,
            FormulaEvaluator evaluator) {
        String sheetName = sheet.getSheetName();
        Row headerRow = sheet.getRow(0);
        if (headerRow == null) {
            return new SheetTable(sheetName, List.of(), List.of());
        }

        List<HeaderColumn> headerColumns = new ArrayList<>();
        Set<String> seenHeaders = new LinkedHashSet<>();
        short lastHeaderCell = headerRow.getLastCellNum();
        for (int c = 0; c < lastHeaderCell; c++) {
            Cell cell = headerRow.getCell(c, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
            String headerText = formatCell(cell, formatter, evaluator);
            if (headerText.isBlank()) {
                continue;
            }
            if (!seenHeaders.add(headerText)) {
                throw new DataTableException("Duplicate column header '" + headerText + "' in worksheet '"
                        + sheetName + "' of workbook '" + path + "'");
            }
            headerColumns.add(new HeaderColumn(c, headerText));
        }

        List<String> headers = headerColumns.stream().map(HeaderColumn::name).toList();
        List<IndexedRow> rows = new ArrayList<>();
        int lastRowNum = sheet.getLastRowNum();
        for (int r = 1; r <= lastRowNum; r++) {
            Row row = sheet.getRow(r);
            if (row == null) {
                continue;
            }
            Map<String, String> values = new LinkedHashMap<>();
            boolean allBlank = true;
            for (HeaderColumn column : headerColumns) {
                Cell cell = row.getCell(column.columnIndex(), Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
                String cellValue = formatCell(cell, formatter, evaluator);
                if (!cellValue.isBlank()) {
                    allBlank = false;
                }
                values.put(column.name(), cellValue);
            }
            if (!allBlank) {
                // POI row index is 0-based; Excel row numbers displayed to users are 1-based.
                rows.add(new IndexedRow(r + 1, Collections.unmodifiableMap(values)));
            }
        }
        return new SheetTable(sheetName, headers, Collections.unmodifiableList(rows));
    }

    private static String formatCell(Cell cell, DataFormatter formatter, FormulaEvaluator evaluator) {
        if (cell == null) {
            return "";
        }
        return formatter.formatCellValue(cell, evaluator);
    }

    public Path getWorkbookPath() {
        return workbookPath;
    }

    public String getDefaultDatasheetName() {
        return defaultDatasheetName;
    }

    public String getDataReferenceIdentifier() {
        return dataReferenceIdentifier;
    }

    public List<String> getSheetNames() {
        ensureOpen();
        return List.copyOf(sheets.keySet());
    }

    public boolean hasSheet(String sheetName) {
        ensureOpen();
        Objects.requireNonNull(sheetName, "sheetName must not be null");
        return sheets.containsKey(sheetName);
    }

    public List<String> getHeaders(String sheetName) {
        return requireSheet(sheetName).headers();
    }

    public List<Map<String, String>> getRows(String sheetName) {
        return requireSheet(sheetName).rows().stream()
                .map(IndexedRow::values)
                .toList();
    }

    /**
     * Retrieves the cell value at the specified 1-based Excel row number and column header name.
     */
    public String getCellValue(String sheetName, int excelRowNumber, String columnName) {
        Objects.requireNonNull(columnName, "columnName must not be null");
        SheetTable table = requireSheet(sheetName);
        if (!table.headers().contains(columnName)) {
            throw new DataTableException("Column '" + columnName + "' does not exist in worksheet '"
                    + sheetName + "' of workbook '" + workbookPath + "'");
        }
        for (IndexedRow row : table.rows()) {
            if (row.excelRowNumber() == excelRowNumber) {
                return row.values().getOrDefault(columnName, "");
            }
        }
        throw new DataTableException("Excel row " + excelRowNumber + " not found (or blank) in worksheet '"
                + sheetName + "' of workbook '" + workbookPath + "'");
    }

    // -------------------------------------------------------------------------
    // General_Data Operations
    // -------------------------------------------------------------------------

    public List<GeneralDataRecord> getGeneralDataRecords() {
        return getGeneralDataRecordsFromSheet(defaultDatasheetName);
    }

    public List<GeneralDataRecord> getGeneralDataRecordsFromSheet(String sheetName) {
        SheetTable table = requireSheet(sheetName);
        requireColumn(table, "TC_ID");
        List<GeneralDataRecord> records = new ArrayList<>();
        for (IndexedRow row : table.rows()) {
            records.add(toGeneralDataRecord(table.name(), row));
        }
        return Collections.unmodifiableList(records);
    }

    /**
     * Returns all {@code General_Data} rows matching the exact {@code tcId}.
     */
    public List<GeneralDataRecord> getGeneralDataRecords(String tcId) {
        return getGeneralDataRecords(defaultDatasheetName, tcId);
    }

    /**
     * Returns all rows in {@code sheetName} matching the exact {@code tcId}.
     */
    public List<GeneralDataRecord> getGeneralDataRecords(String sheetName, String tcId) {
        Objects.requireNonNull(tcId, "tcId must not be null");
        List<GeneralDataRecord> matches = getGeneralDataRecordsFromSheet(sheetName).stream()
                .filter(record -> record.tcId().equals(tcId))
                .toList();
        log.debug("Found {} '{}' record(s) for TC_ID='{}' in '{}'",
                matches.size(), sheetName, tcId, workbookPath.getFileName());
        return matches;
    }

    /**
     * Proposed composite lookup ({@code INFERRED} from observed {@code TC_ID}, {@code Iteration},
     * and {@code SubIteration} columns in {@code General_Data}).
     *
     * <p>Note: Exact original CRAFT fallback/matching behavior is not claimed as verified until
     * original {@code CraftDataTable.java} source is inspected.
     */
    public Optional<GeneralDataRecord> findGeneralDataRecord(String tcId, int iteration, int subIteration) {
        return findGeneralDataRecord(defaultDatasheetName, tcId, iteration, subIteration);
    }

    public Optional<GeneralDataRecord> findGeneralDataRecord(
            String sheetName,
            String tcId,
            int iteration,
            int subIteration) {
        Objects.requireNonNull(tcId, "tcId must not be null");
        List<GeneralDataRecord> matches = getGeneralDataRecords(sheetName, tcId).stream()
                .filter(r -> r.iteration().isPresent() && r.iteration().getAsInt() == iteration)
                .filter(r -> r.subIteration().isPresent() && r.subIteration().getAsInt() == subIteration)
                .toList();
        if (matches.size() > 1) {
            throw new DataTableException("Ambiguous General_Data lookup in worksheet '" + sheetName
                    + "' of '" + workbookPath + "': found " + matches.size()
                    + " rows matching TC_ID='" + tcId + "', Iteration=" + iteration + ", SubIteration=" + subIteration);
        }
        return matches.stream().findFirst();
    }

    /**
     * Retrieves a required {@code General_Data} record by {@code (TC_ID, Iteration, SubIteration)}.
     *
     * @throws DataTableException if no matching record exists or if duplicate records match
     */
    public GeneralDataRecord getGeneralDataRecord(String tcId, int iteration, int subIteration) {
        return findGeneralDataRecord(tcId, iteration, subIteration)
                .orElseThrow(() -> new DataTableException(
                        "No General_Data record found in worksheet '" + defaultDatasheetName
                                + "' of '" + workbookPath + "' for TC_ID='" + tcId
                                + "', Iteration=" + iteration + ", SubIteration=" + subIteration));
    }

    /**
     * Applies the configured {@link DataReferenceResolver} across all values in {@code record}.
     *
     * @throws UnresolvedDataReferenceException if any cell starts with {@code DataReferenceIdentifier}
     *         and cannot be resolved
     */
    public GeneralDataRecord resolveDataReferences(GeneralDataRecord record) {
        return resolveDataReferences(defaultDatasheetName, record);
    }

    public GeneralDataRecord resolveDataReferences(String sheetName, GeneralDataRecord record) {
        Objects.requireNonNull(sheetName, "sheetName must not be null");
        Objects.requireNonNull(record, "record must not be null");
        ensureOpen();

        Map<String, String> resolvedValues = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : record.values().entrySet()) {
            String column = entry.getKey();
            String rawValue = entry.getValue();
            DataReferenceResolver.DataReferenceContext context = new DataReferenceResolver.DataReferenceContext(
                    workbookPath,
                    sheetName,
                    record.tcId(),
                    column,
                    dataReferenceIdentifier);
            resolvedValues.put(column, referenceResolver.resolve(rawValue, context));
        }

        return new GeneralDataRecord(
                record.sourceRowNumber(),
                record.tcId(),
                record.rawIteration(),
                record.iteration(),
                record.rawSubIteration(),
                record.subIteration(),
                resolvedValues);
    }

    private GeneralDataRecord toGeneralDataRecord(String sheetName, IndexedRow row) {
        String tcId = row.values().getOrDefault("TC_ID", "");
        if (tcId.isBlank()) {
            throw new DataTableException("Blank 'TC_ID' in worksheet '" + sheetName
                    + "' at Excel row " + row.excelRowNumber() + " in '" + workbookPath + "'");
        }
        String rawIteration = row.values().getOrDefault("Iteration", "");
        OptionalInt iteration = parseOptionalIntCell(sheetName, row.excelRowNumber(), "Iteration", rawIteration);

        String rawSubIteration = row.values().getOrDefault("SubIteration", "");
        OptionalInt subIteration = parseOptionalIntCell(sheetName, row.excelRowNumber(), "SubIteration", rawSubIteration);

        return new GeneralDataRecord(
                row.excelRowNumber(),
                tcId,
                rawIteration,
                iteration,
                rawSubIteration,
                subIteration,
                row.values());
    }

    private OptionalInt parseOptionalIntCell(String sheetName, int excelRow, String column, String raw) {
        if (raw == null || raw.isBlank()) {
            return OptionalInt.empty();
        }
        try {
            return OptionalInt.of(Integer.parseInt(raw.trim()));
        } catch (NumberFormatException e) {
            throw new DataTableException("Invalid integer in worksheet '" + sheetName + "' at Excel row "
                    + excelRow + ", column '" + column + "': '" + raw + "'", e);
        }
    }

    // -------------------------------------------------------------------------
    // Business_Flow Operations
    // -------------------------------------------------------------------------

    /**
     * Dynamically discovers all {@code Keyword_<N>} headers in {@code Business_Flow} and returns
     * them sorted strictly by their numeric suffix ({@code Keyword_1, Keyword_2, ..., Keyword_10, Keyword_11, ...}).
     */
    public List<String> getKeywordColumns() {
        SheetTable table = requireSheet(BUSINESS_FLOW_SHEET);
        requireColumn(table, "TC_ID");
        return discoverSortedKeywordColumns(table).stream()
                .map(KeywordColumn::headerName)
                .toList();
    }

    /**
     * Returns the ordered non-blank keyword sequence for {@code tcId} if the test case exists in {@code Business_Flow}.
     */
    public Optional<List<String>> findKeywords(String tcId) {
        Objects.requireNonNull(tcId, "tcId must not be null");
        SheetTable table = requireSheet(BUSINESS_FLOW_SHEET);
        requireColumn(table, "TC_ID");
        List<KeywordColumn> keywordColumns = discoverSortedKeywordColumns(table);

        List<IndexedRow> matchingRows = table.rows().stream()
                .filter(row -> tcId.equals(row.values().getOrDefault("TC_ID", "")))
                .toList();
        if (matchingRows.isEmpty()) {
            return Optional.empty();
        }
        if (matchingRows.size() > 1) {
            throw new DataTableException("Duplicate TC_ID '" + tcId + "' in worksheet '" + BUSINESS_FLOW_SHEET
                    + "' of workbook '" + workbookPath + "' at Excel rows "
                    + matchingRows.stream().map(r -> Integer.toString(r.excelRowNumber())).collect(java.util.stream.Collectors.joining(", ")));
        }

        List<String> keywords = new ArrayList<>();
        for (IndexedRow row : matchingRows) {
            for (KeywordColumn col : keywordColumns) {
                String cellValue = row.values().getOrDefault(col.headerName(), "");
                if (cellValue != null && !cellValue.isBlank()) {
                    keywords.add(cellValue);
                }
            }
        }
        log.info("Retrieved {} Business_Flow keyword(s) for TC_ID='{}' from '{}': {}",
                keywords.size(), tcId, workbookPath.getFileName(), keywords);
        return Optional.of(Collections.unmodifiableList(keywords));
    }

    /**
     * Returns the ordered non-blank keyword sequence for {@code tcId} from {@code Business_Flow}.
     *
     * @throws DataTableException if {@code tcId} does not exist in {@code Business_Flow}
     */
    public List<String> getKeywords(String tcId) {
        return findKeywords(tcId)
                .orElseThrow(() -> new DataTableException(
                        "Test case '" + tcId + "' not found in worksheet '" + BUSINESS_FLOW_SHEET
                                + "' of workbook '" + workbookPath + "'"));
    }

    private List<KeywordColumn> discoverSortedKeywordColumns(SheetTable table) {
        List<KeywordColumn> discovered = new ArrayList<>();
        for (String header : table.headers()) {
            if (!header.startsWith(KEYWORD_PREFIX)) {
                continue;
            }
            Matcher matcher = KEYWORD_COLUMN_PATTERN.matcher(header);
            if (!matcher.matches()) {
                throw new DataTableException("Malformed keyword column header '" + header + "' in worksheet '"
                        + table.name() + "' of workbook '" + workbookPath
                        + "'. Expected format 'Keyword_<positive integer>'.");
            }
            int index;
            try { index = Integer.parseInt(matcher.group(1)); }
            catch (NumberFormatException e) { throw new DataTableException("Keyword column index overflows integer in worksheet '" + table.name() + "' of workbook '" + workbookPath + "' (header '" + header + "')", e); }
            if (index < 1) {
                throw new DataTableException("Keyword column index must be >= 1 in worksheet '"
                        + table.name() + "' (found '" + header + "')");
            }
            if (discovered.stream().anyMatch(column -> column.sequenceNumber() == index))
                throw new DataTableException("Duplicate Keyword_N suffix " + index + " in worksheet '" + table.name() + "' of workbook '" + workbookPath + "' (header '" + header + "')");
            discovered.add(new KeywordColumn(index, header));
        }
        if (discovered.isEmpty()) {
            throw new DataTableException("No 'Keyword_<N>' columns found in worksheet '"
                    + table.name() + "' of workbook '" + workbookPath + "'");
        }
        discovered.sort(Comparator.comparingInt(KeywordColumn::sequenceNumber));
        return discovered;
    }

    // -------------------------------------------------------------------------
    // Log Worksheet Operations (Read-Only)
    // -------------------------------------------------------------------------

    /**
     * Reads all rows from the {@code Log} worksheet.
     */
    public List<LogRecord> getLogRecords() {
        SheetTable table = requireSheet(LOG_SHEET);
        requireColumn(table, "TestCase_Name");
        requireColumn(table, "Keyword");
        requireColumn(table, "Description");

        List<LogRecord> records = new ArrayList<>();
        for (IndexedRow row : table.rows()) {
            records.add(new LogRecord(
                    row.excelRowNumber(),
                    row.values().getOrDefault("TestCase_Name", ""),
                    row.values().getOrDefault("Keyword", ""),
                    row.values().getOrDefault("Description", ""),
                    row.values()));
        }
        return Collections.unmodifiableList(records);
    }

    /**
     * Reads {@code Log} worksheet rows filtered by exact {@code TestCase_Name}.
     */
    public List<LogRecord> getLogRecords(String testCaseName) {
        Objects.requireNonNull(testCaseName, "testCaseName must not be null");
        return getLogRecords().stream()
                .filter(record -> testCaseName.equals(record.testCaseName()))
                .toList();
    }

    // -------------------------------------------------------------------------
    // Internal Helpers & Lifecycle
    // -------------------------------------------------------------------------

    private SheetTable requireSheet(String sheetName) {
        ensureOpen();
        Objects.requireNonNull(sheetName, "sheetName must not be null");
        SheetTable table = sheets.get(sheetName);
        if (table == null) {
            throw new DataTableException("Worksheet '" + sheetName + "' not found in workbook '"
                    + workbookPath + "'. Available worksheets: " + sheets.keySet());
        }
        return table;
    }

    private void requireColumn(SheetTable table, String requiredHeader) {
        if (!table.headers().contains(requiredHeader)) {
            throw new DataTableException("Mandatory header '" + requiredHeader + "' not found in worksheet '"
                    + table.name() + "' of workbook '" + workbookPath + "'. Available headers: " + table.headers());
        }
    }

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("CraftDataTable for '" + workbookPath + "' has already been closed");
        }
    }

    @Override
    public void close() {
        closed = true;
    }

    private record HeaderColumn(int columnIndex, String name) {}

    private record KeywordColumn(int sequenceNumber, String headerName) {}

    private record IndexedRow(int excelRowNumber, Map<String, String> values) {}

    private record SheetTable(String name, List<String> headers, List<IndexedRow> rows) {}
}
