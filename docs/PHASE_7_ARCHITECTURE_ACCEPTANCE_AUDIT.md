# Phase 7 architecture acceptance audit

**Audit date:** 2026-12-05  
**Scope:** Independent review of the current Java/Maven KRAFT clean-room replica, supplied workbooks and properties, browser/Grid code, tests, Jenkins/Compose configuration, and Phase 1–6 records. Prior workspace changes were preserved. The original Cognizant CRAFT Java sources and original production workbooks were not present.

## Executive finding

The repository is a functioning, testable Excel-driven Selenium framework with a real local Chrome E2E path and a real Chrome/Firefox Selenium Grid path. It is **not a behaviorally complete or independently certifiable production CRAFT implementation**: the business-component and `Pages/` reference directories contain README placeholders, the available workbooks/settings are reconstructed artifacts, several legacy settings have no runtime behavior, external ALM/Jira publishers are interface points only, and Jenkins has not been run by a controller. The acceptance decision is therefore conditional; see [the final acceptance report](PHASE_7_FINAL_ACCEPTANCE_REPORT.md).

## Inventory and folder map

```text
KRAFT/
├── Allocator.java entry point: src/main/java/craft/Allocator.java
├── Global Settings.properties       reconstructed settings; credentials blank
├── Run Manager.xlsx                 reconstructed workbook; Regen rows disabled
├── DataSheet/REGNALL.xlsx           reconstructed General_Data/Business_Flow/Log
├── Business Component/README.md     no Java business-component sources
├── Pages/README.md                  no original page/helper sources
├── Test Data/README.md              no external reference data file checked in
├── BrowserDrivers/README.md         no driver binaries checked in
├── Files/.gitkeep                   runtime logs/artifacts are ignored
├── docker-compose.yml               Selenium Grid services
├── Jenkinsfile                      Declarative CI pipeline
├── pom.xml                          Java 17 Maven build and Grid integration profile
├── src/main/java/craft/             config, data, driver, execution, integration,
│                                    business and demo page packages
├── src/main/resources/demo/         local fixture HTML only
├── src/test/java/craft/             unit, orchestration, local browser and Grid tests
└── docs/                            architecture, setup, audit and phase records
```

## Dependency and execution-flow map

```text
craft.Allocator
  ├─ Settings.loadAndValidateFromRoot(root)
  ├─ RunManagerExecutor.resolveSelectedTestCases()
  │    ├─ RunManagerReader: configured worksheet, Execute=Yes rows
  │    ├─ CraftDataTable: DataSheet/<TestScenario>.xls[x]
  │    │    ├─ General_Data: exact TC_ID rows and reference resolution
  │    │    ├─ Business_Flow: exact TC_ID and numeric Keyword_N ordering
  │    │    └─ Log: optional read-only records
  │    └─ immutable ResolvedTestCaseData
  └─ FrameworkExecutionEngine
       ├─ IterationMode selection and bounded RetryAttempts
       ├─ serial work or bounded worker pool
       ├─ SeleniumAttemptRunner per work item
       │    ├─ WebDriverFactory → local WebDriver or RemoteWebDriver
       │    ├─ CraftDriver → KeywordExecutor
       │    │    └─ craft.business.Main → craft.pages.DemoApplicationPage
       │    └─ screenshots and local/managed-download artifacts
       ├─ optional DataSheetLogWriter to a run-owned copy
       ├─ HTML/Excel reports and execution metadata/log
       └─ IntegrationCoordinator → optional adapter interfaces
```

The chain is executable: integration tests enable rows in temporary copies of the supplied workbooks; the E2E test exercises three demo workflows through `Allocator.run` and a local Chrome browser. The checked-in `Run Manager.xlsx` has `Execute=No` rows, so `mvn exec:java` resolves no selected browser workflow in the default workspace.

## Component responsibility and boundary matrix

| Area | Current implementation | Acceptance boundary |
|---|---|---|
| Entry/configuration | `Allocator`, typed `Settings`, environment overrides and validation | Verified for checked-in configuration and tests; settings are reconstructed, not original vendor artifacts. |
| Run selection/data | `RunManagerReader`, `RunManagerExecutor`, `CraftDataTable`, data-reference providers | Executable and tested against current workbook schema; proprietary cursor/write semantics are not established. |
| Business dispatch | `KeywordExecutor` delegates to explicit `craft.business.Main` switch | Demo-only keywords are implemented. Legacy EDMCS/LabWare keywords in the workbook are not implemented and fail explicitly. |
| Pages | `craft.pages.DemoApplicationPage` | Demo fixture only; root `Pages/` has no Java helper sources or production locators. |
| Browser | `CraftDriver`, `WebDriverFactory`, `SeleniumAttemptRunner` | Local Chrome and remote Grid paths exercised; browser-specific production application flows remain absent. |
| Execution/reporting | `FrameworkExecutionEngine`, `AttemptRunner`, HTML/Excel, metadata and per-run artifacts | Iteration/retry/parallel/report tests exist; proprietary reporting parity is unknown. |
| Integrations | ALM/Jenkins/Jira interfaces plus enablement coordinator | Coordinator isolation is implemented; vendor clients, payloads and live publishing are not implemented. |
| CI/infrastructure | Jenkins Declarative pipeline and Docker Compose Grid | Compose and live Grid tested; Jenkins controller/linter not available; Edge image unavailable on ARM64. |

## CRAFT architecture fidelity and unsupported semantics

| Reference concept | Evidence-based implementation | Classification |
|---|---|---|
| `Allocator.java` entry point | `craft.Allocator` performs settings, selection, execution and summary generation. | Implemented; API behavior differs from unknown original source. |
| Business Component / Pages | Java packages exist for demo dispatcher/page; compatibility directories are placeholders. | Partially implemented; production workflows blocked on source/locator material. |
| DataSheet / Test Data | Excel sheets read by Apache POI; `#` references resolve through configurable properties provider. | Implemented for observed schema; external file absent and original syntax is unknown. |
| Run Manager / Global Settings | Dynamic header/config readers preserve current names and values. | Verified against reconstructed artifacts only. |
| Files / POM | Reports and browser artifacts run under configured report path; Maven dependency/build config is explicit. | Implemented and locally exercised. |

`IterationMode` has an explicit local policy: all rows, first row, or rows whose numeric iteration is at most `EndIteration`. The range is inclusive and no start bound is inferred. This is a documented engineering convention, not verified original CRAFT behavior. `RerunStatus`, `Executionloop`, `iterationcheck`, `TestInstance` control behavior, `FailedCount`, and `MethodInclude` are retained as observed configuration/row data where applicable and have no inferred side effects. `RetryAttempts` is a separate bounded KRAFT setting. `DataReferenceIdentifier=#` is supported through an injected resolver, but no original shared-data schema was supplied.

## Defect log and corrections made

| Finding | Root cause / impact | Correction and evidence |
|---|---|---|
| Duplicate Jenkins Grid parameter and stage | Repeated declarations made the CI flow ambiguous and could trigger Declarative Pipeline validation errors. | Removed duplicates; added a structural regression test asserting one parameter and one stage, plus JUnit and artifact publication declarations. Jenkins execution remains unverified. |
| Scenario workbook path escape | A `TestScenario` containing an absolute path or `..` could resolve outside `DataSheet/` and cause the framework to read an unintended workbook. | Normalize and confine all resolved paths to the configured `DataSheet` directory; add traversal and absolute-path rejection tests. |
| Unexpected attempt exceptions could expose test secrets | Exceptions thrown outside the Selenium runner path were copied directly into report messages and stack traces. | Central engine failure handling now redacts sensitive data fields and configured credentials before writing report rows; regression test checks HTML and Excel artifacts. |
| Failed DataSheet log copy could leave a partial output | The writer copied directly to the destination before validating and rewriting the workbook. | Stage the copy in a temporary file, atomically move it after successful write, and clean the staging file in `finally`; regression test checks failed-write cleanup. |
| Invalid RemoteUrl parse error could echo the URL | The original URL exception was included as the message/cause and could contain embedded credentials. | Error omits the URL and parse exception; query-token rejection regression test checks the token is not echoed. |
| Empty iteration selection left an empty run directory | Report directories were created before selected data rows were validated. | Moved directory creation after iteration selection and added a test asserting invalid empty data fails without leaving an output directory. |
| Outdated spreadsheet dependency included a known OOXML parsing vulnerability | POI 5.3.0 is in the affected range for CVE-2025-31672, which concerns duplicate ZIP entry names while parsing OOXML workbooks. | Upgraded POI to 5.5.1; the advisory identifies 5.4.0 as the fixed release. Re-ran the Excel, orchestration, reporting, and full test suites. |
| Outdated logging dependencies included a newer Log4j API issue | The existing Log4j bridge pinned API 2.23.1; the Log4j advisory for CVE-2026-49844 identifies 2.25.5 and 2.26.1 as fixed. | Upgraded `log4j-to-slf4j` to 2.26.1 and SLF4J API/provider to 2.0.20. |
| Selenium aggregate pulled unused drivers and DevTools modules | `selenium-java` included IE, Safari and multiple CDP version modules that KRAFT does not use. | Replaced it with direct WebDriver, Chrome, Firefox, Edge and support modules; upgraded Selenium to 4.54.0 and reran local and live Grid tests. |

## Execution, data, reporting and resource audit

- Run Manager selection is case-insensitive `Execute=Yes`; invalid values and missing required fields fail fast with row context. Scenario and test-case matching are exact; scenario paths are now directory-confined.
- General data remains immutable and iteration/sub-iteration fields are preserved. Business_Flow keywords are numerically ordered and blank cells skipped. `Business_Flow` duplicate IDs, duplicate headers and duplicate numeric keyword suffixes fail explicitly. Empty business flows fail for selected rows.
- Invalid numeric iteration fields, corrupt/duplicate-header Run Manager books, empty selected test data, and failure to persist an empty run directory have regression tests. Existing tests also cover missing workbook/sheet/reference and concurrent report/workbook isolation.
- Each data iteration gets an isolated attempt and WebDriver. Parallel work uses a bounded executor, immutable resolved inputs, worker-local result values, and one aggregation/report stage. DataSheet write-back creates a copy; source files are read-only during normal execution.
- Retry replays a whole iteration up to `RetryAttempts`; failed attempts remain in the report. Browser sessions are attempt-scoped and closed; engine cancellation calls `cancelActive()` on interruption/shutdown.
- HTML fields are HTML-escaped; Excel outputs use explicit string cells. Reports contain execution/case/instance/iteration/attempt/step/status/timestamp/browser/mode/worker/failure/screenshot information. `execution-metadata.properties` and `execution.log` add run-level traceability. Skipped counts represent skipped keyword steps, not disabled Run Manager rows.
- `WorkbookRepository` is a deprecated, unused compatibility adapter; `CraftDataTable` and `RunManagerReader` are the active readers. It was retained to avoid breaking callers. `KeywordExecutionException` remains in active use.
- The process log remains a shared `Files/craft.log`; per-execution reports and browser artifacts use a unique run directory. Jenkins archives the process log from its own job workspace, so concurrent jobs should use isolated workspaces.

## Security and operational review

- Checked-in sensitive settings are blank; password and user ID values can be injected via environment variables and `toString()` views redact them. `.env`, `target/`, `test-output/`, and runtime logs are ignored by Git. Test fixtures intentionally contain dummy values.
- Dependency advisories were checked against primary/vendor material: [CVE-2025-31672](https://nvd.nist.gov/vuln/detail/CVE-2025-31672) fixed in Apache POI 5.4.0, and [CVE-2026-49844](https://logging.apache.org/security.html#CVE-2026-49844) fixed in Log4j 2.26.1. The project now pins later/fixed versions. The broad automated NVD database scan was started but could not finish its initial feed sync without an NVD API key, so it is not evidence that every transitive dependency is clean.
- Grid URLs with inline user-info or query strings are rejected. Malformed URL errors do not include the URL. Remote downloads validate returned basenames and are copied to attempt-specific directories.
- Workbook values are emitted into HTML through escaping; Excel report values are written as strings rather than formulas. Screenshots may contain target-application data and require environment-specific retention/access policy.
- No TLS trust customization or HTTP authentication implementation is included. Grid URL TLS/security must be supplied by deployment. Proxy and NTLM settings are parsed/validated but are not applied to browsers. ALM/Jira credentials are config-only until actual connectors exist.
- Maven Dependency Plugin `dependency:analyze` reports no undeclared dependencies. It flags only the Log4j-to-SLF4J bridge, SLF4J Simple provider, and JUnit engine as “unused”; these are intentionally present for runtime logging/provider discovery. The OWASP Dependency-Check full NVD scan was interrupted at 100,000/438,800 records after more than eight minutes, and produced no valid vulnerability report. No vendor-specific static-analysis rule set was present.

## Current static and infrastructure limits

- Root `Business Component/`, `Pages/`, `Test Data/`, and `BrowserDrivers/` contain README placeholders, not production Java, external data, or driver binaries.
- `Global Settings.properties`, `Run Manager.xlsx`, and `DataSheet/REGNALL.xlsx` are screenshot-derived/reconstructed inputs. Current byte hashes were recorded before acceptance commands; their unchanged status is rechecked in final results.
- Selenium 4.54 emits a CDP compatibility warning for Chrome 158 because DevTools modules are deliberately excluded. Current code uses W3C WebDriver and screenshots, not CDP; local and remote tests exercise these paths successfully. CDP-specific functionality is not supported/verified.
- Docker Grid images provide Chrome 158 and Firefox 160 on ARM64. The optional Edge image has no `linux/arm64/v8` manifest, so Edge Grid cannot run on this host.
- Jenkins controller/pipeline linter and ALM/Jira services are unavailable. No real production application account, locators or workflows were supplied.
