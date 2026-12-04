package craft.execution;

import craft.execution.model.RunManagerEntry;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Reads {@code Run Manager.xlsx} (or {@code .xls}) worksheets into validated {@link RunManagerEntry}
 * instances using dynamic header discovery and 1-based Excel row traceability.
 *
 * <p>Implements only the verified selection rule ({@code Execute = Yes}, case-insensitive),
 * explicitly rejecting malformed {@code Execute} values and missing mandatory fields.
 */
public final class RunManagerReader {
    private static final Logger log = LoggerFactory.getLogger(RunManagerReader.class);

    public static final String DEFAULT_FILE_NAME = "Run Manager.xlsx";
    private static final List<String> MANDATORY_HEADERS = List.of("TestScenario", "TestCase", "Execute");

    /**
     * Resolves {@code Run Manager.xlsx} (or {@code Run Manager.xls} fallback) from {@code projectRoot}.
     */
    public static Path resolveRunManagerPath(Path projectRoot) {
        Objects.requireNonNull(projectRoot, "projectRoot must not be null");
        Path xlsx = projectRoot.resolve(DEFAULT_FILE_NAME).toAbsolutePath().normalize();
        if (Files.isRegularFile(xlsx)) {
            return xlsx;
        }
        Path xls = projectRoot.resolve("Run Manager.xls").toAbsolutePath().normalize();
        if (Files.isRegularFile(xls)) {
            return xls;
        }
        throw new RunManagerException("Run Manager workbook not found in '" + projectRoot.toAbsolutePath().normalize()
                + "' (checked 'Run Manager.xlsx' and 'Run Manager.xls')");
    }

    /**
     * Reads all non-blank entries from the specified Run Manager worksheet.
     */
    public List<RunManagerEntry> readAllEntries(Path workbookPath, String worksheetName) {
        Objects.requireNonNull(workbookPath, "workbookPath must not be null");
        Objects.requireNonNull(worksheetName, "worksheetName must not be null");
        if (worksheetName.isBlank()) {
            throw new RunManagerException("RunConfiguration worksheet name must not be blank");
        }

        Path normalized = workbookPath.toAbsolutePath().normalize();
        if (!Files.exists(normalized)) {
            throw new RunManagerException("Run Manager workbook not found: " + normalized);
        }
        if (!Files.isRegularFile(normalized)) {
            throw new RunManagerException("Run Manager path is not a regular file: " + normalized);
        }

        log.info("Opening Run Manager workbook '{}' (worksheet '{}')", normalized, worksheetName);
        try (InputStream in = Files.newInputStream(normalized);
             Workbook workbook = WorkbookFactory.create(in)) {

            Sheet sheet = workbook.getSheet(worksheetName);
            if (sheet == null) {
                List<String> available = new ArrayList<>();
                for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
                    available.add(workbook.getSheetAt(i).getSheetName());
                }
                throw new RunManagerException("Worksheet '" + worksheetName + "' not found in Run Manager '"
                        + normalized + "'. Available worksheets: " + available);
            }

            DataFormatter formatter = new DataFormatter();
            FormulaEvaluator evaluator = workbook.getCreationHelper().createFormulaEvaluator();
            Map<String, Integer> headerIndices = readHeaderIndices(normalized, worksheetName, sheet, formatter, evaluator);

            List<RunManagerEntry> entries = new ArrayList<>();
            int lastRowNum = sheet.getLastRowNum();
            for (int r = 1; r <= lastRowNum; r++) {
                Row row = sheet.getRow(r);
                if (row == null) {
                    continue;
                }
                Map<String, String> rowValues = extractRowValues(row, headerIndices, formatter, evaluator);
                if (isAllBlank(rowValues)) {
                    continue;
                }
                int excelRowNumber = r + 1;
                entries.add(toEntry(normalized, worksheetName, excelRowNumber, rowValues));
            }

            log.info("Read {} Run Manager row(s) from worksheet '{}' in '{}'",
                    entries.size(), worksheetName, normalized.getFileName());
            return Collections.unmodifiableList(entries);
        } catch (RunManagerException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            throw new RunManagerException(
                    "Failed to read Run Manager workbook '" + normalized + "': " + e.getMessage(), e);
        }
    }

    /**
     * Reads the specified Run Manager worksheet and returns only rows where {@code Execute = Yes}
     * (case-insensitive). Invalid {@code Execute} values in any row still fail fast.
     */
    public List<RunManagerEntry> readSelectedEntries(Path workbookPath, String worksheetName) {
        List<RunManagerEntry> all = readAllEntries(workbookPath, worksheetName);
        List<RunManagerEntry> selected = all.stream()
                .filter(RunManagerEntry::isSelected)
                .toList();
        log.info("Selected {} of {} Run Manager row(s) with Execute=Yes in worksheet '{}'",
                selected.size(), all.size(), worksheetName);
        return selected;
    }

    private Map<String, Integer> readHeaderIndices(
            Path workbookPath,
            String worksheetName,
            Sheet sheet,
            DataFormatter formatter,
            FormulaEvaluator evaluator) {
        Row headerRow = sheet.getRow(0);
        if (headerRow == null) {
            throw new RunManagerException("Worksheet '" + worksheetName + "' in '" + workbookPath
                    + "' is empty (missing header row 1)");
        }

        Map<String, Integer> headerMap = new LinkedHashMap<>();
        short lastCell = headerRow.getLastCellNum();
        for (int c = 0; c < lastCell; c++) {
            Cell cell = headerRow.getCell(c, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
            String name = cell == null ? "" : formatter.formatCellValue(cell, evaluator);
            if (name.isBlank()) {
                continue;
            }
            if (headerMap.containsKey(name)) {
                throw new RunManagerException("Duplicate header '" + name + "' in worksheet '"
                        + worksheetName + "' of '" + workbookPath + "'");
            }
            headerMap.put(name, c);
        }

        for (String mandatory : MANDATORY_HEADERS) {
            if (!headerMap.containsKey(mandatory)) {
                throw new RunManagerException("Mandatory column '" + mandatory + "' is missing in worksheet '"
                        + worksheetName + "' of '" + workbookPath + "'. Found headers: " + headerMap.keySet());
            }
        }

        log.debug("Discovered {} column header(s) in Run Manager worksheet '{}': {}",
                headerMap.size(), worksheetName, headerMap.keySet());
        return headerMap;
    }

    private Map<String, String> extractRowValues(
            Row row,
            Map<String, Integer> headerIndices,
            DataFormatter formatter,
            FormulaEvaluator evaluator) {
        Map<String, String> values = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> header : headerIndices.entrySet()) {
            Cell cell = row.getCell(header.getValue(), Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
            String formatted = cell == null ? "" : formatter.formatCellValue(cell, evaluator);
            values.put(header.getKey(), formatted);
        }
        return values;
    }

    private boolean isAllBlank(Map<String, String> rowValues) {
        for (String val : rowValues.values()) {
            if (val != null && !val.isBlank()) {
                return false;
            }
        }
        return true;
    }

    private RunManagerEntry toEntry(
            Path workbookPath,
            String worksheetName,
            int excelRowNumber,
            Map<String, String> values) {
        String scenario = requireField(workbookPath, worksheetName, excelRowNumber, "TestScenario", values);
        String testCase = requireField(workbookPath, worksheetName, excelRowNumber, "TestCase", values);
        String rawExecute = requireField(workbookPath, worksheetName, excelRowNumber, "Execute", values);
        boolean execute = parseExecuteFlag(workbookPath, worksheetName, excelRowNumber, rawExecute);

        Optional<Integer> endIteration = parseOptionalInteger(
                workbookPath, worksheetName, excelRowNumber, "EndIteration", values.get("EndIteration"));
        Optional<Integer> seeTestPort = parseOptionalInteger(
                workbookPath, worksheetName, excelRowNumber, "SeeTestPort", values.get("SeeTestPort"));
        Optional<Boolean> rerunStatus = parseOptionalBoolean(
                workbookPath, worksheetName, excelRowNumber, "RerunStatus", values.get("RerunStatus"));
        Optional<Integer> iterationCheck = parseOptionalInteger(
                workbookPath, worksheetName, excelRowNumber, "iterationcheck", values.get("iterationcheck"));

        return RunManagerEntry.builder()
                .sourceRowNumber(excelRowNumber)
                .testScenario(scenario)
                .testCase(testCase)
                .testInstance(values.get("TestInstance"))
                .description(values.get("Description"))
                .execute(execute, rawExecute)
                .iterationMode(values.get("IterationMode"))
                .endIteration(endIteration)
                .executionMode(values.get("ExecutionMode"))
                .mobileToolName(values.get("MobileToolName"))
                .mobileExecutionPlatform(values.get("MobileExecutionPlatform"))
                .mobileOSVersion(values.get("MobileOSVersion"))
                .deviceName(values.get("DeviceName"))
                .browser(values.get("Browser"))
                .browserVersion(values.get("BrowserVersion"))
                .platform(values.get("Platform"))
                .seeTestPort(seeTestPort)
                .author(values.get("Author"))
                .reviewer(values.get("Reviewer"))
                .rerunStatus(rerunStatus)
                .executionloop(values.get("Executionloop"))
                .iterationcheck(iterationCheck)
                .build();
    }

    private String requireField(
            Path workbookPath,
            String worksheetName,
            int excelRowNumber,
            String columnName,
            Map<String, String> values) {
        String value = values.get(columnName);
        if (value == null || value.isBlank()) {
            throw new RunManagerException("Missing mandatory field '" + columnName + "' at Excel row "
                    + excelRowNumber + " in worksheet '" + worksheetName + "' of '" + workbookPath + "'");
        }
        return value;
    }

    private boolean parseExecuteFlag(
            Path workbookPath,
            String worksheetName,
            int excelRowNumber,
            String rawExecute) {
        String normalized = rawExecute.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "yes" -> true;
            case "no" -> false;
            default -> throw new RunManagerException("Invalid Execute value '" + rawExecute + "' at Excel row "
                    + excelRowNumber + " in worksheet '" + worksheetName + "' of '" + workbookPath
                    + "'. Expected 'Yes' or 'No'.");
        };
    }

    private Optional<Integer> parseOptionalInteger(
            Path workbookPath,
            String worksheetName,
            int excelRowNumber,
            String columnName,
            String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(Integer.parseInt(raw.trim()));
        } catch (NumberFormatException e) {
            throw new RunManagerException("Invalid integer value '" + raw + "' for column '" + columnName
                    + "' at Excel row " + excelRowNumber + " in worksheet '" + worksheetName
                    + "' of '" + workbookPath + "'", e);
        }
    }

    private Optional<Boolean> parseOptionalBoolean(
            Path workbookPath,
            String worksheetName,
            int excelRowNumber,
            String columnName,
            String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "true" -> Optional.of(Boolean.TRUE);
            case "false" -> Optional.of(Boolean.FALSE);
            default -> throw new RunManagerException("Invalid boolean value '" + raw + "' for column '" + columnName
                    + "' at Excel row " + excelRowNumber + " in worksheet '" + worksheetName
                    + "' of '" + workbookPath + "'. Expected 'TRUE' or 'FALSE'.");
        };
    }
}
