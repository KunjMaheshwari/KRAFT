# Implementation status

## Implemented

- Typed, validated settings; sensitive environment overrides; bounded optional `RetryAttempts` and opt-in `ParallelExecution`.
- Dynamic Run Manager selection, scenario workbook resolution, iteration data loading, and ordered `Keyword_N` execution.
- Per-iteration concurrent workers with isolated WebDriver sessions, immutable inputs, screenshot/download directories, result aggregation and graceful pool shutdown.
- Bounded full-iteration retry with initial/retry attempt history; `RerunStatus`, `Executionloop`, and `iterationcheck` remain inert.
- Exact-cell `#key` resolution through pluggable providers; default external source is `Test Data/references.properties` and can be selected by `DataReferenceFile`.
- Optional DataSheet Log persistence to an execution-owned workbook copy; source workbooks remain read-only.
- Unique run directories; HTML and Excel summary/scenario/keyword/failure reports; screenshot links; escaped full traces with sensitive-value redaction.
- ALM/Jenkins/Jira interface points with enablement checks and isolated adapter failures. No live connector is included because vendor endpoints, authentication contracts, and payload mappings are absent.
- Phase 5: Jenkins Declarative Pipeline, setup guide, CI environment overrides, remote Grid HTTP timeouts, Selenium managed-download retrieval, and opaque TestInstance/sub-iteration audit metadata.
- Phase 6: pinned Docker Compose Grid topology (Chrome/Firefox and optional Edge), opt-in real RemoteWebDriver tests, run-local execution metadata/log, and per-run artifact directory standardization. Grid session/download claims depend on Phase 6 test results.
- Three Chrome-based demo scenarios still run from isolated Excel inputs through Allocator.
- Phase 4 hardening: duplicate Business_Flow IDs and numeric Keyword_N suffixes fail with workbook context; ranged iteration selection rejects blank Iteration values; browser timeout setup quits the started session on failure; parallel shutdown requests active-session cancellation.
- HTML and Excel summaries include total test cases, retried iterations, skipped keyword-step labels, and configured execution environment. Log4j2 API traffic is bridged to SLF4J Simple and written to `Files/craft.log`.

## Deliberately pending

- Original EDMCS/LabWare locators and workflows.
- Proprietary behavior for Run Manager `RerunStatus`, `Executionloop`, `iterationcheck`, and `TestInstance`.
- Live external integration adapters and service validation.
- Mobile execution, proxy-authenticated browser setup, and Word/PDF screenshot consolidation.

See [PHASE_6_INFRASTRUCTURE_AUDIT.md](PHASE_6_INFRASTRUCTURE_AUDIT.md), [PHASE_6_IMPLEMENTATION.md](PHASE_6_IMPLEMENTATION.md), [PHASE_6_TEST_RESULTS.md](PHASE_6_TEST_RESULTS.md), [SELENIUM_GRID_SETUP.md](SELENIUM_GRID_SETUP.md), and [BROWSER_COMPATIBILITY.md](BROWSER_COMPATIBILITY.md), plus [PHASE_5_ENTERPRISE_INTEGRATION_AUDIT.md](PHASE_5_ENTERPRISE_INTEGRATION_AUDIT.md), [PHASE_5_IMPLEMENTATION.md](PHASE_5_IMPLEMENTATION.md), [PHASE_5_TEST_RESULTS.md](PHASE_5_TEST_RESULTS.md), [JENKINS_SETUP.md](JENKINS_SETUP.md), [PHASE_4_PRODUCTION_READINESS_AUDIT.md](PHASE_4_PRODUCTION_READINESS_AUDIT.md), [PHASE_4_IMPLEMENTATION.md](PHASE_4_IMPLEMENTATION.md), [PHASE_4_TEST_RESULTS.md](PHASE_4_TEST_RESULTS.md), [PHASE_3_AUDIT.md](PHASE_3_AUDIT.md), and [KNOWN_LIMITATIONS.md](KNOWN_LIMITATIONS.md).
