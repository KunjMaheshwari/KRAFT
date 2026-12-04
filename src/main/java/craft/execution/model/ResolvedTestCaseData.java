package craft.execution.model;

import craft.data.GeneralDataRecord;
import craft.data.LogRecord;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/**
 * Immutable data-resolution result produced by Phase 2 orchestration for a selected
 * {@link RunManagerEntry}, connecting Run Manager selection to {@code General_Data} records
 * and ordered {@code Business_Flow} keywords.
 */
public record ResolvedTestCaseData(
        RunManagerEntry runManagerEntry,
        Path dataSheetPath,
        List<GeneralDataRecord> generalDataRecords,
        List<String> businessFlowKeywords,
        List<LogRecord> logRecords) {

    public ResolvedTestCaseData {
        Objects.requireNonNull(runManagerEntry, "runManagerEntry must not be null");
        Objects.requireNonNull(dataSheetPath, "dataSheetPath must not be null");
        generalDataRecords = List.copyOf(Objects.requireNonNull(generalDataRecords, "generalDataRecords must not be null"));
        businessFlowKeywords = List.copyOf(Objects.requireNonNull(businessFlowKeywords, "businessFlowKeywords must not be null"));
        logRecords = List.copyOf(Objects.requireNonNull(logRecords, "logRecords must not be null"));
    }
}
