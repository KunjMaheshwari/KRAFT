# `CraftDataTable` Architecture & Design Specification

## 1. Purpose & Evidence Classification

`craft.data.CraftDataTable` (`OBSERVED` class name from Eclipse editor tabs in Phase 1 reference notes) serves as the single Excel workbook data-access and reference-resolution engine for CRAFT scenario datasheets (`DataSheet/<TestScenario>.xlsx` or `.xls`).

---

## 2. Core Design Decisions

### 2.1 Safe Read-Only Workbook Lifecycle (`.xlsx` and `.xls`)
- Uses `Files.newInputStream(workbookPath)` wrapped in `try-with-resources` alongside Apache POI `WorkbookFactory.create(InputStream)`.
- **Why `InputStream` Instead of `File`?**: Passing `java.io.File` directly to `WorkbookFactory.create(File)` opens read-write package channels that can touch file metadata or alter `.xlsx` zip archives upon `close()`. Streaming via `Files.newInputStream` guarantees reference workbooks (`REGNALL.xlsx`, `Run Manager.xlsx`) remain **bit-for-bit untouched**.
- **Format Support (`VERIFIED`)**: `poi-ooxml:5.3.0` + transitive `poi:5.3.0` transparently parse both Office Open XML (`.xlsx` via `XSSFWorkbook`) and legacy BIFF8 (`.xls` via `HSSFWorkbook`), including cached/evaluated formulas via `FormulaEvaluator` + `DataFormatter`.
- Implements `AutoCloseable` for deterministic lifecycle management.

### 2.2 Dynamic Header Discovery & 1-Based Row Traceability
- Reads Row 1 (POI index `0`) dynamically to map header names to column indices—never assuming fixed column positions.
- Rejects duplicate non-blank column headers within the same worksheet via `DataTableException`.
- Records the **1-based Excel row number (`poiRowIndex + 1`)** on every `GeneralDataRecord` and `LogRecord`, skipping completely blank intermediate rows without shifting subsequent row numbers.
- Preserves exact cell strings and `TC_ID` values (including internal whitespace such as `TC001_Regen_ EDMCS_Login`).

### 2.3 `General_Data` Lookup & Proposed Composite Key
- Reads the sheet configured by `DefaultDatasheet` (default `"General_Data"`).
- Supports:
  - `getGeneralDataRecords()` — all records in the sheet.
  - `getGeneralDataRecords(String tcId)` — all records matching exact `TC_ID`.
  - `findGeneralDataRecord(String tcId, int iteration, int subIteration)` / `getGeneralDataRecord(...)` — **proposed composite lookup (`INFERRED`)** based on the observed `TC_ID`, `Iteration`, and `SubIteration` columns. Detects and rejects ambiguous duplicate `(TC_ID, Iteration, SubIteration)` rows via `DataTableException`.
- `GeneralDataRecord.toString()` automatically redacts `Username`, `Password`, and token/secret columns as `[REDACTED]`.

### 2.4 Dynamic `Business_Flow` Keyword Discovery
- Scans all headers of `Business_Flow` matching `^Keyword_(\d+)$`.
- Rejects malformed `Keyword_*` headers (e.g., `Keyword_ABC` or `Keyword_0`) immediately via `DataTableException`.
- Sorts discovered columns by **integer suffix** (`Comparator.comparingInt`), ensuring `Keyword_2` precedes `Keyword_10` and supporting arbitrary widths (`Keyword_1 .. Keyword_N` well beyond `Keyword_10`).
- Skips `null` or blank cells while preserving exact camelCase keyword spelling (`invokeApplicationRegen`, `closeVersionEDMCS`, etc.).

### 2.5 Extensible `DataReferenceIdentifier` (`#`) Resolution
- `Global Settings.properties` defines `DataReferenceIdentifier=#` (`OBSERVED`), but `DataSheet/REGNALL.xlsx` contains no `#`-prefixed cell values (`VERIFIED`), leaving the original reference syntax `UNKNOWN`.
- `DataReferenceResolver` decouples reference detection/lookup from workbook parsing:
  - `PendingDataReferenceResolver` (default) returns literal values unchanged and throws `UnresolvedDataReferenceException` if a `#`-prefixed cell is encountered, preventing silent fabrication.
  - Custom `DataReferenceResolver` implementations can be injected into `CraftDataTable` and `RunManagerExecutor` once original syntax (e.g., `Common_Testdata` sheet or external `Test Data/` lookup) is confirmed.

### 2.6 `Log` Worksheet Separation
- Exposes read-only `getLogRecords()` and `getLogRecords(String testCaseName)` over `TestCase_Name`, `Keyword`, and `Description`.
- Keeps write operations completely separate until original CRAFT runtime behavior for `Log` is verified.

---

## 3. Public API Summary (`craft.data.CraftDataTable`)

| Method | Return Type | Behavior |
| :--- | :--- | :--- |
| `resolveScenarioWorkbookPath(Path dir, String scenario)` | `Path` | Resolves `<scenario>.xlsx` or `<scenario>.xls` fallback; throws `DataTableException` if missing. |
| `getSheetNames()` / `hasSheet(String)` | `List<String>` / `boolean` | Lists discovered worksheet names or checks sheet presence. |
| `getHeaders(String sheetName)` | `List<String>` | Returns ordered header names; throws `DataTableException` if sheet missing. |
| `getRows(String sheetName)` | `List<Map<String,String>>` | Returns non-blank rows mapped by header name. |
| `getCellValue(String sheet, int excelRow, String col)` | `String` | Retrieves specific cell text by 1-based Excel row number and header. |
| `getGeneralDataRecords()` / `getGeneralDataRecords(String tcId)` | `List<GeneralDataRecord>` | Returns all or `TC_ID`-filtered `General_Data` records. |
| `findGeneralDataRecord(String tcId, int iter, int subIter)` | `Optional<GeneralDataRecord>` | Proposed composite lookup; throws `DataTableException` on duplicate collision. |
| `getGeneralDataRecord(String tcId, int iter, int subIter)` | `GeneralDataRecord` | Required composite lookup; throws `DataTableException` if absent. |
| `resolveDataReferences(GeneralDataRecord record)` | `GeneralDataRecord` | Resolves `#` tokens through injected `DataReferenceResolver`. |
| `getKeywordColumns()` | `List<String>` | Returns numerically sorted `Keyword_<N>` column names in `Business_Flow`. |
| `findKeywords(String tcId)` / `getKeywords(String tcId)` | `Optional<List<String>>` / `List<String>` | Returns ordered non-blank keywords for `TC_ID`; `getKeywords` throws if `TC_ID` absent. |
| `getLogRecords()` / `getLogRecords(String testCaseName)` | `List<LogRecord>` | Read-only access to the `Log` worksheet. |
