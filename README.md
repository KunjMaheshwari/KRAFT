# CRAFT framework replica

This repository is a clean-room, Excel-driven Java/Selenium framework inspired by the supplied CRAFT evidence. It is not Cognizant proprietary source. Original EDMCS/LabWare implementations and selectors were not supplied, so those workflows remain explicit integration points.

## Architecture

`Allocator` loads `Global Settings.properties`, reads the configured Run Manager worksheet, selects `Execute=Yes` rows, opens each `DataSheet/<TestScenario>.xlsx`, resolves iteration-scoped `General_Data`, reads ordered `Business_Flow` keywords and sends them through `FrameworkExecutionEngine` -> `KeywordExecutor` -> `Business Component/Main` -> `Pages` -> `CraftDriver` -> Selenium. Results are written to HTML and optionally Excel under the configured report directory. Reference workbook sheets and configuration keys are preserved.

## Run

Requires JDK 17+, Maven, Chrome/Firefox/Edge for local browser runs (Selenium Manager can resolve drivers).

```sh
mvn clean test
mvn package
mvn exec:java
```

The checked-in Run Manager rows remain `Execute=No`, so `mvn exec:java` validates and exits without opening a browser. The JUnit end-to-end suite creates isolated temporary Run Manager/DataSheet workbooks and runs three scenarios through the Allocator pipeline and a real local Chrome session. See [docs/EXECUTION_GUIDE.md](docs/EXECUTION_GUIDE.md).

## Workbook contracts

The Run Manager sheet selected by `RunConfiguration` uses the observed headers, including `TestScenario`, `TestCase`, `Execute`, iteration, mode, browser, platform, rerun and custom fields. Scenario workbooks contain `General_Data` (`TC_ID`, `Iteration`, `SubIteration`, data columns), `Business_Flow` (`TC_ID`, `Keyword_1...Keyword_N`), and `Log` (`TestCase_Name`, `Keyword`, `Description`). Keyword columns are discovered by numeric suffix and executed left to right. External `#` references require a configured resolver; the default fails closed.

## Security

Do not store production credentials in Excel or properties. `CRAFT_USERNAME`, `CRAFT_PASSWORD`, `CRAFT_DOMAIN`, `CRAFT_ALM_USER_ID`, and `CRAFT_ALM_USER_PASSWORD` override their corresponding sensitive settings. Logs redact sensitive values. The demo uses only fixture credentials (`demo` / `craft`).

## Current limits

Parallel runs are opt-in with `ParallelExecution=True` and `NumberOfThreads`; `RetryAttempts` sets bounded full-test retries. `DataReferenceFile` selects a properties provider (default `Test Data/references.properties`) for exact-cell `#key` values. `WriteDataSheetLog=True` writes a run-owned copy of each scenario workbook with execution rows appended to its original Log schema. Each run writes screenshots, downloads and reports to a unique directory under `TestNGReportPath`; application logs go to `Files/craft.log`. See [docs/IMPLEMENTATION_STATUS.md](docs/IMPLEMENTATION_STATUS.md), [docs/PHASE_4_PRODUCTION_READINESS_AUDIT.md](docs/PHASE_4_PRODUCTION_READINESS_AUDIT.md), [docs/PHASE_4_IMPLEMENTATION.md](docs/PHASE_4_IMPLEMENTATION.md), [docs/PHASE_4_TEST_RESULTS.md](docs/PHASE_4_TEST_RESULTS.md), [docs/PARALLEL_EXECUTION.md](docs/PARALLEL_EXECUTION.md), and [docs/KNOWN_LIMITATIONS.md](docs/KNOWN_LIMITATIONS.md).

## CI and remote execution

The repository includes a Jenkins pipeline in [Jenkinsfile](Jenkinsfile) and setup guidance in [docs/JENKINS_SETUP.md](docs/JENKINS_SETUP.md). CI overrides are available through `CRAFT_HEADLESS`, `CRAFT_DEFAULT_BROWSER`, `CRAFT_DEFAULT_EXECUTION_MODE`, `CRAFT_GRID_EXECUTION`, and `CRAFT_REMOTE_URL`. Selenium Grid downloads use managed downloads and require Grid nodes configured with `--enable-managed-downloads true`. Live ALM/Jenkins/Jira API publishers remain unconfigured until their vendor endpoint and payload contracts are supplied. See the [Phase 5 audit](docs/PHASE_5_ENTERPRISE_INTEGRATION_AUDIT.md), [implementation](docs/PHASE_5_IMPLEMENTATION.md), and [test results](docs/PHASE_5_TEST_RESULTS.md).

## Docker Grid

The repository includes a separate Selenium Grid Compose stack. With Docker Engine/Desktop running, start it using `docker compose up -d --scale chrome-node=2`; the default topology includes Chrome and Firefox, with Edge available through the `edge` profile. See [Grid setup](docs/SELENIUM_GRID_SETUP.md), the [Phase 6 audit](docs/PHASE_6_INFRASTRUCTURE_AUDIT.md), [implementation](docs/PHASE_6_IMPLEMENTATION.md), [test results](docs/PHASE_6_TEST_RESULTS.md), and [browser compatibility matrix](docs/BROWSER_COMPATIBILITY.md). Real Grid tests require `CRAFT_GRID_URL` and `mvn -Pgrid-integration test`; a normal local test run does not claim Grid validation.
