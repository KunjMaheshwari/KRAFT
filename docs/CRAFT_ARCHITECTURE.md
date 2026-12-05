# CRAFT framework architecture

This is a clean-room framework reconstruction. Workbook names, headers and visible keywords are preserved from the supplied project artifacts. The original proprietary Java implementation and enterprise page locators are unavailable.

## Execution path

```mermaid
flowchart TD
  A[Allocator] --> B[Settings]
  A --> C[Run Manager reader]
  C -->|Execute = Yes| D[Scenario DataSheet]
  D --> E[General_Data iteration records]
  D --> F[Ordered Business_Flow keywords]
  E --> G[FrameworkExecutionEngine]
  F --> G
  G --> H[KeywordExecutor]
  H --> I[Business Component / Main]
  I --> J[Pages helpers]
  J --> K[CraftDriver / Selenium]
  K --> L[Application]
  G --> M[HTML, Excel and screenshot artifacts]
```

`RunManagerReader` uses dynamic header indices and reports source Excel row numbers. `CraftDataTable` loads workbook snapshots, dynamically discovers `Keyword_N`, matches `TC_ID`, `Iteration` and `SubIteration`, and delegates `#` resolution to a provider-backed resolver. `RunManagerExecutor` resolves each selected row's scenario workbook and data. The execution engine flattens selected iterations, optionally submits them to a fixed thread pool, retries failed full iterations up to the configured limit, aggregates immutable results, and writes each run to a unique report directory. Each attempt gets its own browser, screenshot and download directories. Optional DataSheet Log writes target an execution-owned workbook copy.

## Layer responsibilities

- `Allocator`: configuration/bootstrap and execution lifecycle.
- `Settings`: typed property access, validation, optional integration checks and secret environment overrides.
- `RunManagerReader` / `RunManagerExecutor`: Excel selection and data resolution.
- `CraftDataTable`: workbook reading and keyword ordering.
- `FrameworkExecutionEngine`: iteration selection, optional parallelism, retry lifecycle, result aggregation and reporting.
- `KeywordExecutor`: controlled, explicit keyword dispatch.
- `Business Component/Main`: business workflows.
- `Pages`: Selenium locators, explicit waits and UI actions.
- `CraftDriver` / `WebDriverFactory`: managed Selenium session setup and teardown.
- `IntegrationCoordinator`: configuration-gated ALM/Jenkins/Jira adapter extension points; no live connectors are supplied.

## Evidence and assumptions

The checked-in workbook confirms `RUN_ALL_ITERATIONS`, `Execute=Yes/No`, and iteration/sub-iteration fields. `RUN_ONE_ITERATION_ONLY` selects the first matching data row. `RUN_RANGE_OF_ITERATIONS` filters rows through `EndIteration` as a documented engineering convention; the source does not establish whether the bound is inclusive in the original framework. Blank `TestInstance` does not override the workbook's `Iteration` data. `RerunStatus`, `Executionloop`, and `iterationcheck` are parsed but have no inferred side effects. Parallel execution is opt-in and persists reports/log workbooks only after isolating each task's files.

Original keywords such as `clickAbout` and `signoutClickUser` are not faked against the demo page. The demo uses separate `demo*` keywords. Implement enterprise workflows and page locators only after the application behavior is supplied.
