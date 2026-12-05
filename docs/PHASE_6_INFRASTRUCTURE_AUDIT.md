# Phase 6 infrastructure audit

**Audit date:** 2026-12-05  
**Baseline:** Repository state before Phase 6 changes. Prior Phase 4/5 working-tree changes are included and will be preserved.

## Evidence reviewed

- Phase 1–5 documentation present in `docs/` (Phase 2 implementation/results; Phase 3 audit/results; Phase 4 audit/implementation/results; Phase 5 audit/implementation/results) and `docs/IMPLEMENTATION_STATUS.md`.
- Maven dependencies, `Jenkinsfile`, `Settings`, `WebDriverFactory`, `CraftDriver`, `SeleniumAttemptRunner`, `FrameworkExecutionEngine`, reporting, and existing Grid/configuration/local browser tests.
- Root, hidden, and nested file inventory for `docker-compose.yml`, Compose variants, and Dockerfiles. No existing Docker configuration was found.
- Environment check: Docker CLI exists, but `docker info` fails because the Docker socket `/Users/kunjmaheshwari/.docker/run/docker.sock` is unavailable. No Docker Grid can be started or tested in this session. The prior phase recorded local Chrome 158; Firefox/Edge were not available.

## Findings

### Selenium and browsers

- `pom.xml` pins Selenium Java 4.27.0. Local Chrome WebDriver execution passed in Phase 4/5 tests with Chrome 158, but logs contain a CDP version warning. KRAFT uses WebDriver and `TakesScreenshot`; no source calls CDP APIs. Selenium 4.27 release notes list CDP bindings for Chrome v131/v128/v127, so the warning is expected for optional CDP support and an arbitrary DevTools artifact should not be added.
- Current source environment supports only the installed Chrome E2E path. Firefox and Edge local/remote combinations are not verified here.

### Grid and remote artifacts

- `WebDriverFactory` creates `RemoteWebDriver` sessions with browser, browserVersion, platformName, `ClientConfig` connection/read timeouts, and Selenium managed-download capability. `SeleniumAttemptRunner` requests remote download copies through `HasDownloads` before closing the session.
- Screenshots use Selenium `TakesScreenshot`; sessions are attempt-scoped and closed by `CraftDriver`. Phase 4 added active-session cancellation during executor shutdown.
- Grid behavior has only been checked with settings and an unavailable-URL failure. There are no real remote session, capacity, startup timeout, screenshot, or remote download tests. Remote managed downloads require compatible Grid nodes configured with managed downloads.

### CI and Maven

- `Jenkinsfile` runs `mvn clean test`, packages, invokes `mvn exec:java`, and publishes JUnit plus a limited artifact glob. It has not been run by Jenkins or checked by the Jenkins Pipeline linter. It archives `test-output/**/*` and the shared `Files/craft.log`; failure-path archival and generated artifact presence have not been demonstrated in Jenkins.
- Maven compiles against Java 17. The current test suite contains local Chrome E2E and test-only Grid connection failure coverage, but no Grid integration profile or runtime-gated test suite.

### Artifact isolation and sensitive information

- Reports, screenshots, downloads, and copied DataSheets are under a unique execution directory. Per-attempt screenshots/downloads are isolated by Run Manager row and data row.
- SLF4J Simple writes process-wide to `Files/craft.log`, not to the unique execution directory. Concurrent engine invocations can therefore share logs, and a Jenkins archive of this file may combine builds if the workspace is reused.
- Textual report messages/traces redact known credentials and secret data columns. Arbitrary application screenshots can still display user or application data; the existing screenshot controls remain the user's choice and require application-specific review.
- Execution-level report metadata does not yet include a standalone machine-readable manifest or per-run framework event log.

## Classification

### Implementable locally

- Docker Compose source and Grid setup/troubleshooting documentation without editing existing Docker configuration (none found).
- A Maven profile/test tag for opt-in real Grid tests, plus explicit environment URL and capability assertions.
- Run-scoped log/metadata artifacts and Jenkins archival globs for reports, screenshots, downloads, and logs.
- Local tests for artifact path isolation, configuration failure messages, and generated report validity.

### Requires the Docker daemon / Grid infrastructure

- Actual Chrome/Firefox sessions, independent parallel sessions, capacity behavior, session termination, remote screenshots, startup timeouts, and managed download transfer.
- Node/browser version matrix for each browser. Grid image availability and host platform/architecture also constrain what can run.

### Requires Jenkins infrastructure

- Pipeline execution, Jenkins JUnit publication UI, archive persistence, credentials injection, and stage/build failure behavior.
- Jenkins Pipeline linter validation, unless a supported linter can run locally.

### Requires external source/application evidence

- Original CRAFT custom-column semantics and real EDMCS/LabWare selectors/workflows remain unchanged and out of this infrastructure phase.

## Safe implementation priorities

1. Add a standalone Compose topology that does not overwrite Docker daemon or user configuration, with environment-driven Grid URL/node capacity/timeouts and managed downloads.
2. Add opt-in real Grid tests that are skipped unless `CRAFT_GRID_URL` is explicitly configured. Never substitute local drivers or mocks for Grid results.
3. Standardize run-local artifact log/metadata and widen Jenkins artifact patterns; keep the existing global log for process diagnostics.
4. Record exact compatibility and validation status. Do not upgrade Selenium without a compatibility-tested release and no API regressions.

## Audit conclusion

The repository is locally buildable and runs against the installed Chrome browser. It is not yet proven against a real Grid or Jenkins. Docker Compose, opt-in remote tests, and run-local execution audit artifacts are actionable; actual remote capability claims must remain pending until the daemon/Grid is available.
