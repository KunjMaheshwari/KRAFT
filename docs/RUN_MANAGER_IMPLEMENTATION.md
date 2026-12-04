# Run Manager Data Model & Reader Implementation

## 1. Overview

The Run Manager subsystem reads suite execution metadata from `Run Manager.xlsx` (worksheet selected via `RunConfiguration` in `Global Settings.properties`, observed as `Regen`) and maps each row into a strongly typed, Apache POI-independent domain object (`RunManagerEntry`).

---

## 2. `RunManagerEntry` Domain Model (`craft.execution.model.RunManagerEntry`)

- **POI Independence (`VERIFIED`)**: Zero dependencies on `org.apache.poi.*`; constructed via `RunManagerEntry.builder()`.
- **No Misleading Defaults (`VERIFIED`)**: Blank optional cells in Excel remain `Optional.empty()`. Fallback precedence against `Global Settings.properties` (`DefaultBrowser`, `DefaultExecutionMode`, `DefaultPlatform`) is deferred to the execution/driver layer rather than mutating raw Run Manager records.
- **1-Based Excel Row Number (`sourceRowNumber`)**: Preserves the exact row number visible in Excel (`2`, `3`, ...), even when blank spacer rows exist in the worksheet.

### Field Mapping (`Regen` Worksheet Columns `A`–`U`)

| Excel Column | Accessor on `RunManagerEntry` | Java Type | Validation Rule |
| :--- | :--- | :--- | :--- |
| *(Row Index)* | `sourceRowNumber()` | `int` | Mandatory (`>= 1`; data rows start at `2`). |
| `TestScenario` | `testScenario()` | `String` | **Mandatory** non-blank. |
| `TestCase` | `testCase()` | `String` | **Mandatory** non-blank; exact string preserved (`TC001_Regen_ EDMCS_Login`). |
| `TestInstance` | `testInstance()` | `Optional<String>` | Optional; preserves `"1"` or named instance identifiers. |
| `Description` | `description()` | `Optional<String>` | Optional test summary. |
| `Execute` | `execute()` / `isSelected()` / `rawExecute()` | `boolean` / `String` | **Mandatory**; strictly accepts `Yes` (`true`) or `No` (`false`) case-insensitively. |
| `IterationMode` | `iterationMode()` | `Optional<String>` | Optional string (`RUN_ALL_ITERATIONS`); iteration semantics deferred. |
| `EndIteration` | `endIteration()` | `Optional<Integer>` | Optional integer; invalid numeric text throws `RunManagerException`. |
| `ExecutionMode` | `executionMode()` | `Optional<String>` | Optional (`LOCAL`, `REMOTE`, etc.). |
| `MobileToolName` | `mobileToolName()` | `Optional<String>` | Optional mobile tool identifier. |
| `MobileExecutionPlatform` | `mobileExecutionPlatform()` | `Optional<String>` | Optional mobile OS platform. |
| `MobileOSVersion` | `mobileOSVersion()` | `Optional<String>` | Optional mobile OS version. |
| `DeviceName` | `deviceName()` | `Optional<String>` | Optional mobile device name/UDID. |
| `Browser` | `browser()` | `Optional<String>` | Optional target browser (`CHROME`, etc.). |
| `BrowserVersion` | `browserVersion()` | `Optional<String>` | Optional browser version capability. |
| `Platform` | `platform()` | `Optional<String>` | Optional OS platform (`WINDOWS`, etc.). |
| `SeeTestPort` | `seeTestPort()` | `Optional<Integer>` | Optional integer port; invalid numeric text throws `RunManagerException`. |
| `Author` | `author()` | `Optional<String>` | Optional Regen governance metadata. |
| `Reviewer` | `reviewer()` | `Optional<String>` | Optional Regen governance metadata. |
| `RerunStatus` | `rerunStatus()` | `Optional<Boolean>` | Optional boolean (`TRUE`/`FALSE`); invalid boolean text throws `RunManagerException`. |
| `Executionloop` | `executionloop()` | `Optional<String>` | Optional Regen custom field (kept as `Optional<String>` while schema is `UNKNOWN`). |
| `iterationcheck` | `iterationcheck()` | `Optional<Integer>` | Optional integer (`0` observed); invalid numeric text throws `RunManagerException`. |

---

## 3. `RunManagerReader` Behavior (`craft.execution.RunManagerReader`)

1. **Workbook Resolution**: `resolveRunManagerPath(Path projectRoot)` checks `Run Manager.xlsx` first and falls back to `Run Manager.xls`, throwing `RunManagerException` if neither exists.
2. **Dynamic Header Mapping**: Reads Row 1 headers dynamically, rejects duplicate header names, and verifies mandatory columns (`TestScenario`, `TestCase`, `Execute`) exist regardless of column order.
3. **Selection Rule (`VERIFIED` / `OBSERVED`)**:
   - `readAllEntries(Path workbookPath, String worksheetName)` returns all non-blank rows as validated `RunManagerEntry` instances.
   - `readSelectedEntries(Path workbookPath, String worksheetName)` returns entries where `Execute = Yes` (case-insensitive) while still validating every row in the sheet so typos like `Execute = True` or `Execute = Y` fail fast with the exact Excel row number rather than being silently skipped.
4. **Deferred Semantics**: Per Phase 2 rules, retry (`RerunStatus` / `FailedCount`), iteration ranges (`IterationMode` / `EndIteration`), batch loops (`Executionloop` / `BatchExecution`), and multi-threading (`NumberOfThreads`) are intentionally not executed in this phase.
