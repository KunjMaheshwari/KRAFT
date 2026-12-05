# Reporting architecture

Every engine invocation creates a UTC timestamp plus random-suffix execution ID and a dedicated directory under `TestNGReportPath`. Repeated executions therefore do not overwrite one another. Workers return immutable step and attempt records; one coordinator writes HTML and optional Excel after execution has completed.

The HTML report includes run summary and IDs, scenario/test-case rows, Run Manager row numbers, opaque TestInstance and sub-iteration, iteration, final status, attempt count, browser/mode/worker, per-keyword status and timestamps correlated to Run Manager row, TestInstance, iteration, and sub-iteration, durations, screenshot links, retry attempts, failure messages, and escaped full stack traces. Test data is excluded. Sensitive values in test data and configured credentials are redacted from failure text and traces.

The Excel workbook contains `Summary`, `Scenarios`, `Keywords`, and `Failures`. Screenshots and per-test downloads are stored under the run directory. When `WriteDataSheetLog=True`, the engine creates a scenario workbook copy under `datasheets/` and appends only the original `TestCase_Name`, `Keyword`, `Description` columns to its Log sheet. The source DataSheet is read-only.

Screenshot capture honors `TakeScreenshotFailedStep` and `TakeScreenshotPassedStep`. `HtmlReport` and `ExcelReport` control their respective outputs. `ReportsTheme` is retained in configuration; this implementation currently uses its standard compact report styling.
