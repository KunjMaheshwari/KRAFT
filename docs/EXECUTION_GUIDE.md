# Execution guide

## Standard execution

1. Configure `Global Settings.properties`; `RunConfiguration` must match a Run Manager worksheet.
2. Add a scenario workbook named `DataSheet/<TestScenario>.xlsx` with `General_Data`, `Business_Flow`, and optionally `Log` sheets.
3. Add rows to the configured Run Manager worksheet and set `Execute` to `Yes`.
4. Run `mvn clean compile exec:java` from the project root, or set `-Dcraft.home=/absolute/project/path`.
5. Review the unique `test-output/<ExecutionId>/craft-report.html`; enable `ExcelReport=True` for `craft-report.xlsx`. Screenshots and downloads are grouped inside that same execution directory.

No selected rows is a successful no-op. The checked-in reference rows stay disabled to prevent accidental access to production systems. Browser runs require an installed browser; Selenium Manager resolves a compatible driver unless a configured driver binary exists.

## Iterations and failures

`RUN_ALL_ITERATIONS` executes each matching General_Data row. `RUN_ONE_ITERATION_ONLY` uses the first row. `RUN_RANGE_OF_ITERATIONS` executes rows whose numeric iteration is at or below `EndIteration`. Keywords run in ascending numeric suffix order. Blank cells are skipped. `OnError=NEXT_ITERATION` records later keywords as skipped and moves to the next data row; `OnError=CONTINUE` continues later keywords for that row.

Set `ParallelExecution=True` and `NumberOfThreads` greater than one to execute independent iterations concurrently. Set `RetryAttempts` to the maximum number of additional full attempts (maximum 10). Every attempt starts a new browser session. Reports retain all attempts and show the final status.

Set `WriteDataSheetLog=True` to append keyword statuses to a copy of the scenario workbook in the execution report directory. The original workbook remains unchanged. `DataReferenceFile` selects a properties file for exact `#key` cell values.

## Local demo

`src/main/resources/demo/demo-app.html` is a deterministic fixture. The E2E test creates isolated Run Manager and DataSheet workbooks in JUnit's temporary directory and invokes the Allocator entry point. Fixture credentials are `demo` / `craft`. The checked-in enterprise workbooks are never edited.
