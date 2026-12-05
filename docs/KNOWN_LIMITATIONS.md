# Known limitations

- The supplied artifacts do not include verified enterprise selectors or Java workflows; original EDMCS/LabWare keywords remain unsupported.
- `#key` references support exact-cell lookups only, with a Java properties provider by default. Inline interpolation, recursive references, databases, and secret-store providers require a custom provider.
- `RerunStatus`, `Executionloop`, `iterationcheck`, `TestInstance`, and `FailedCount` do not control behavior because their semantics are undocumented. Use the new `RetryAttempts` property for bounded retries.
- `RUN_RANGE_OF_ITERATIONS` applies an inclusive upper bound from `EndIteration` as an explicit local convention.
- `WriteDataSheetLog=True` creates one copy per work item in the unique run directory; it does not write back to the original DataSheet.
- Parallel execution is opt-in; orchestration is barrier-tested and all three browser demo cases run concurrently with distinct Selenium sessions. Grid capacity and application-side collisions must be planned by the operator.
- Local browser downloads are isolated per attempt. Remote Grid download retrieval has not been implemented.
- ALM, Jenkins, and Jira interfaces are extension points only. No live publisher is included; enabled but unregistered connectors report `NOT_CONFIGURED`.
- Mobile execution, proxy authentication, TestNG listener output, and Word/PDF screenshot consolidation are not implemented.
- `ReportsTheme` is retained but the report currently uses a fixed compact style. `TestNGReportPath` is the parent output directory; no TestNG-specific report is generated.
