# Phase 7 final acceptance report

**Date:** 2026-12-05  
**Decision:** **CONDITIONALLY ACCEPTED** for continued engineering and controlled non-production evaluation. **Not certified for production enterprise application automation.**

## 1. Executive summary

The KRAFT clean-room framework is a functioning Java 17-compatible, Maven-based Excel-driven automation system. Its tested execution chain resolves the supplied Run Manager and DataSheet contracts, dispatches executable demo flows, runs local Chrome and remote Chrome/Firefox sessions, manages screenshots/downloads, and writes run-scoped reports. Phase 7 corrected four runtime/security defects, removed duplicate Jenkins declarations, narrowed and upgraded dependencies, and added regression coverage.

Acceptance remains conditional because the supplied CRAFT artifacts are reconstructed, no original EDMCS/LabWare business-component or page sources were supplied, Jenkins was not available to run the pipeline, Edge images are not available for this ARM64 host, and a full dependency vulnerability scan could not complete its initial NVD sync. These gaps prevent a defensible production certification.

## 2. Final architecture

```text
Allocator → Settings → RunManagerExecutor → RunManagerReader
                                      └──→ CraftDataTable / data references
  → FrameworkExecutionEngine → AttemptRunner / worker pool / retries
  → SeleniumAttemptRunner → WebDriverFactory → CraftDriver
  → KeywordExecutor → craft.business.Main → craft.pages.DemoApplicationPage
  → HTML/Excel reports, run metadata/log, screenshots, downloads
  → optional IntegrationCoordinator and adapter interfaces
```

The [architecture acceptance audit](PHASE_7_ARCHITECTURE_ACCEPTANCE_AUDIT.md) documents the full folder and dependency map, responsibility boundaries, original-architecture fidelity, findings, and evidence.

## 3. Complete folder structure

```text
KRAFT/
├── Global Settings.properties
├── Run Manager.xlsx
├── DataSheet/REGNALL.xlsx
├── Business Component/README.md
├── Pages/README.md
├── Test Data/README.md
├── BrowserDrivers/README.md
├── Files/.gitkeep
├── src/main/java/craft/{Allocator,business,config,data,driver,execution,integration,pages}/
├── src/main/resources/{demo,simplelogger.properties}
├── src/test/java/craft/{business,config,data,driver,execution,integration}/
├── docker-compose.yml
├── Jenkinsfile
├── pom.xml
└── docs/ (architecture, operations, security, and Phase 1–7 records)
```

The checked-in Run Manager workbook has two rows and both are `Execute=No`. The scenario workbook has two sample rows and `General_Data`, `Business_Flow`, and `Log` sheets. The `Business Component/`, `Pages/`, `Test Data/`, and `BrowserDrivers/` compatibility directories contain no production implementation/data/binaries.

## 4. Component responsibility matrix

| Component | Responsibility | Acceptance status |
|---|---|---|
| `Allocator`, `Settings` | Entry point, typed configuration, validation and environment overrides | **VERIFIED** for current configuration contract |
| `RunManagerReader`, `RunManagerExecutor` | Dynamic row selection and scenario preparation | **VERIFIED** for supplied reconstructed workbook schema |
| `CraftDataTable`, resolvers | Workbook snapshot, exact identifiers, ordered keywords, iteration rows and external references | **VERIFIED** for tested schemas; original reference semantics pending |
| `FrameworkExecutionEngine` | Iteration selection, retry, parallel execution, cancellation, aggregation and reporting | **VERIFIED** for covered KRAFT policies |
| `SeleniumAttemptRunner`, `CraftDriver`, `WebDriverFactory` | Browser sessions, keyword steps, timeout, screenshot and downloads | **VERIFIED** for local Chrome and remote Chrome/Firefox flows tested here |
| `craft.business.Main`, `DemoApplicationPage` | Explicit keyword dispatcher and demo fixture page | **VERIFIED** for demo fixture only; production workflows absent |
| ALM/Jenkins/Jira integration interfaces | Enablement and adapter result isolation | **IMPLEMENTED**; no vendor publisher/client is implemented |
| Jenkins pipeline | Maven build, optional Grid test, test result and artifact publication | **IMPLEMENTED** and structurally checked; controller execution pending |
| Docker Compose Grid | Hub, two Chrome nodes, Firefox node; optional Edge profile | **VERIFIED** for Chrome/Firefox on ARM64; Edge blocked by image architecture |

## 5. Execution flow

`Allocator` reads `Global Settings.properties`, selects the configured Run Manager tab, and resolves `Execute=Yes` entries. Each entry opens `DataSheet/<TestScenario>.xlsx` or `.xls`, matches the exact TestCase/TC_ID, resolves its `General_Data` rows and ordered nonblank `Business_Flow` keywords, and hands immutable execution data to the engine. The engine applies KRAFT's configured iteration policy and retries, runs attempts serially or in a bounded worker pool, and aggregates results. Each Selenium attempt owns its driver and artifact directories. The engine writes HTML/optional Excel reports, metadata/logs, and optional DataSheet copies. The complete chain is exercised by temporary-workbook E2E tests; default `mvn exec:java` does not start a browser because the checked-in rows are disabled.

## 6. Test coverage summary

The automated suite covers settings and overrides, Run Manager selection/invalid workbooks, DataSheet parsing/references/iteration, successful and failed demo workflows, retries, thread isolation, interruption, workbook-copy isolation, report contents, secret redaction, browser startup failure, and Jenkinsfile structure. Real Grid tests cover Chrome and Firefox sessions, screenshots, session cleanup, two concurrent Chrome sessions, and managed download transfer. The final full-suite counts are in [PHASE_7_TEST_RESULTS.md](PHASE_7_TEST_RESULTS.md).

## 7. Build verification results

The requested Maven commands `mvn clean test`, `mvn clean compile`, `mvn package -DskipTests`, and `mvn exec:java` were run. Final counts and exits appear in the test-results file. The entry-point command completed with the disabled checked-in rows. Maven Dependency Plugin `dependency:analyze` completed with no undeclared dependencies; its remaining “unused” warnings are the runtime logging bridge/provider and JUnit service-loaded engine.

## 8. Browser compatibility matrix

| Browser/target | Result |
|---|---|
| Local Chrome 158.0.8127.108 | Real demo E2E passed; optional CDP discovery warning does not affect W3C WebDriver paths. |
| Grid Chrome 158.0 | Session, screenshot, lifecycle, concurrency and download tests passed. |
| Grid Firefox 160.0 | Session, screenshot and lifecycle tests passed. |
| Edge on this host | **BLOCKED**: optional image pull returned no `linux/arm64/v8` manifest. |

KRAFT uses W3C WebDriver, screenshots, and managed download APIs; it does not use CDP. The client intentionally excludes DevTools artifacts. See [browser compatibility](BROWSER_COMPATIBILITY.md).

## 9. Security assessment

- Blank sensitive properties are externalized to environment variables; known credentials and sensitive test data are redacted from configuration views and execution failure reports. The checked-in settings contain no nonblank password/user-ID properties, and no `.env` file is present.
- Scenario workbook resolution is confined to `DataSheet/`, including real-path checks for existing files. Remote URL user-info/query strings are rejected, and malformed URL errors do not echo the URL.
- HTML output is escaped, report workbook cells are written as strings, DataSheet copies use staging plus atomic move, and remote download names are constrained to safe basenames.
- Apache POI is upgraded to 5.5.1 after identifying CVE-2025-31672, fixed in 5.4.0 ([NVD advisory](https://nvd.nist.gov/vuln/detail/CVE-2025-31672)). Log4j bridge/API is upgraded to 2.26.1 after reviewing CVE-2026-49844's fixed versions ([Apache Log4j security advisory](https://logging.apache.org/security.html#CVE-2026-49844)). Selenium is upgraded to 4.54.0 and dependencies are limited to modules in use.
- The full OWASP Dependency-Check NVD sync did **not** complete: without an NVD API key it downloaded 100,000 of 438,800 records in over eight minutes. No clean scan result is claimed; transitive dependency clearance remains pending a complete scan.
- TLS configuration, application-specific screenshot data controls, untrusted workbook sandboxing, and live third-party connector security need deployment-specific decisions. Screenshots may include application data.

## 10. Infrastructure verification

`docker compose config --quiet` was validated. Selenium Grid 4.54.0-20261124 ran on Docker Desktop aarch64 with two Chrome nodes and one Firefox node; Grid tests passed. The optional Edge profile was attempted and could not pull on ARM64. The Grid services created for this review were removed afterward. Jenkins execution/linter validation and live ALM/Jira service tests were not available.

## 11. Known limitations

- Production workflows and locators for EDMCS/LabWare are absent; only the bundled demo application is executable.
- The reference workbooks and properties are reconstructed, not original enterprise artifacts.
- ALM/Jira/Jenkins service adapters are interface hooks without endpoints, auth contracts, or payload mappings.
- Proxy/NTLM browser wiring, mobile execution, and Word/PDF screenshot consolidation are not implemented.
- Edge Grid and full transitive dependency vulnerability status remain unverified/blocked as stated above.

## 12. Remaining original CRAFT source dependencies

Original `Allocator`, `CraftDataTable`, `CraftDriver`, `WebDriverFactory`, business components, page helpers/locators, unredacted original workbook binaries, and vendor integration contracts are absent. Exact behavior for `RerunStatus`, `Executionloop`, `iterationcheck`, `TestInstance`, `FailedCount`, and `MethodInclude` is not inferable from the available evidence. These values remain opaque or inert as documented; KRAFT retry/iteration choices are separate conventions.

## 13. Production deployment prerequisites

1. Supply and review original/non-sensitive reference workbooks and authoritative Java/keyword/locator contracts.
2. Implement and validate the required EDMCS/LabWare flows against approved non-production systems and accounts.
3. Run a complete dependency vulnerability scan with an NVD API key and establish recurring dependency updates.
4. Validate Jenkins on the intended controller and provision isolated agent workspaces, JDK 17+, Maven, local Chrome or Grid access, secure environment credentials, and artifact retention/access policies.
5. Deploy Grid with supported image architectures, TLS/auth/network controls, resource limits, and managed downloads; validate Edge on a supported host if required.
6. Define log retention, screenshot access, secret rotation, and target-application data handling for the production environment.

## 14. Final acceptance decision

**CONDITIONALLY ACCEPTED** for continued engineering and controlled non-production evaluation. The Java/Maven framework, workbook flow, local Chrome demo path, remote Chrome/Firefox Grid paths, parallel execution, artifact reporting, and implemented hardening passed the recorded checks. **Production acceptance is withheld** pending authoritative original CRAFT/application behavior, live enterprise workflow validation, Jenkins execution, complete transitive vulnerability scan, and supported Edge infrastructure if Edge is a requirement.
