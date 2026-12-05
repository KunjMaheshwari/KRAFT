# Implementation status

## Phase 8 deployment readiness

- Final decision: **NOT PRODUCTION READY**. KRAFT remains suitable for controlled non-production engineering on tested Chrome/Firefox demo paths; original CRAFT contracts/workflows, actual Jenkins execution and a complete vulnerability scan remain unavailable.
- Added secure NVD API-key environment binding, explicit network timeouts and HTML/JSON output configuration for OWASP Dependency-Check 13.0.0. The scan itself is incomplete: no NVD API key is configured and the NVD endpoint timed out. No clean result is claimed.
- Improved Jenkins lifecycle for checkout, JDK 17 validation, dependency resolution, compile/test/package/Allocator, optional Grid/security stages, JUnit/artifact publication, serialized builds and workspace cleanup. Jenkins was not available for execution or declarative lint validation.
- Added application URL/environment/retention environment overrides and safe cleanup of expired completed execution directories. Retention is opt-in with `CRAFT_ARTIFACT_RETENTION_DAYS`; active/incomplete and unrelated data are retained.
- Edge is outside the current supported deployment scope. Chrome/Firefox Grid evidence is from Phase 7; Phase 8 did not rerun Grid after operational configuration changes. The host lacks JDK 17, Jenkins and NVD network/key access.
- Detailed Phase 8 evidence: [pre-implementation audit](PHASE_8_PRE_IMPLEMENTATION_AUDIT.md), [implementation](PHASE_8_IMPLEMENTATION.md), [test results](PHASE_8_TEST_RESULTS.md), [dependency security](PHASE_8_DEPENDENCY_SECURITY_REPORT.md), [Jenkins validation](PHASE_8_JENKINS_VALIDATION.md), [browser matrix](PHASE_8_BROWSER_COMPATIBILITY_MATRIX.md), [configuration and secrets](PHASE_8_CONFIGURATION_AND_SECRETS.md), [deployment guide](PHASE_8_DEPLOYMENT_GUIDE.md), [CRAFT gaps](PHASE_8_CRAFT_COMPATIBILITY_GAPS.md), and [final readiness report](PHASE_8_FINAL_READINESS_REPORT.md).

## Phase 7 final acceptance

- Conditional acceptance for continued engineering and controlled non-production evaluation; not certified for production EDMCS/LabWare workflows because original Java sources, locators, data contracts, and live application validation are unavailable.
- Corrected Jenkins duplicate declarations, scenario workbook path traversal, unexpected failure secret leakage, and failed DataSheet log-copy cleanup, with regression tests.
- Updated Selenium/POI/Log4j/SLF4J dependencies; the specific POI and Log4j advisories found during review are patched. The full OWASP NVD sync did not complete, so transitive dependency clearance remains unverified.
- Final command, browser/Grid, dependency, artifact-integrity, and limitation evidence is in [PHASE_7_TEST_RESULTS.md](PHASE_7_TEST_RESULTS.md) and [PHASE_7_FINAL_ACCEPTANCE_REPORT.md](PHASE_7_FINAL_ACCEPTANCE_REPORT.md). Full architecture findings are in [PHASE_7_ARCHITECTURE_ACCEPTANCE_AUDIT.md](PHASE_7_ARCHITECTURE_ACCEPTANCE_AUDIT.md).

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
