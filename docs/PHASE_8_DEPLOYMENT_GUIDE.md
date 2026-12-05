# Phase 8 deployment guide

This guide covers the clean-room demo framework. It does not make original CRAFT or EDMCS/LabWare workflows available.

## 1. Prerequisites

- JDK 17 (required runtime/toolchain) and Maven 3.8.1 or newer.
- Git and a checkout containing `Global Settings.properties`, `Run Manager.xlsx`, `DataSheet/REGNALL.xlsx`, `pom.xml` and the compatibility folders.
- Chrome for the verified local browser path. Firefox and Chrome can run through Selenium Grid. Browser driver resolution is handled by Selenium Manager for local use unless explicit driver paths are configured.
- Docker Engine/Desktop for the supplied Grid Compose topology.
- Jenkins Pipeline agent with JDK 17, Maven, Git and Workspace Cleanup/JUnit/Credentials Binding plugins for CI.

The Phase 8 host had Maven 3.9.12 and Java 23, not JDK 17. It compiled with `--release 17`; a JDK 17 runtime/clean-machine installation was not tested.

## 2. Initial setup

1. Clone the repository and verify the three supplied reference files are present at their checked-in paths.
2. Do not edit the reconstructed workbooks to enable tests. Automated E2E tests create temporary workbook copies.
3. Review `Global Settings.properties`; keep credentials blank and supply sensitive values through a secret manager.
4. Configure environment overrides for the target environment as documented in `PHASE_8_CONFIGURATION_AND_SECRETS.md`.

## 3. Local configuration and execution

```sh
java -version
mvn --version
mvn clean test
mvn clean compile
mvn package -DskipTests
mvn exec:java
```

`mvn exec:java` invokes `craft.Allocator`. The checked-in Run Manager rows are disabled, so it validates configuration and exits without opening a browser. To run an authorized scenario, enable it only in a controlled copy of the Run Manager and its DataSheet, then run from the project root. The demo E2E suite exercises isolated temporary workbook copies and a real local Chrome browser.

## 4. Remote Selenium Grid

Start Grid with Docker running:

```sh
docker compose up -d --scale chrome-node=2
docker compose ps
```

Set `CRAFT_GRID_URL` to the Grid endpoint for the opt-in integration suite (or `CRAFT_REMOTE_URL` for the framework configuration), then run:

```sh
CRAFT_GRID_URL='http://localhost:4444/wd/hub' \
CRAFT_GRID_BROWSERS='Chrome,Firefox' \
mvn -Pgrid-integration -Dtest=RemoteGridIntegrationTest test
```

On shared networks use the deployment's authenticated/TLS-protected endpoint. Do not expose an unauthenticated Grid outside a trusted network. Stop only this repository's stack with `docker compose down` after review. Edge requires a supported host/image and has not been verified.

## 5. Jenkins

Create a Pipeline-from-SCM job using this repository's `Jenkinsfile`; install the plugins and define `CRAFT_GRID_URL` and `NVD_API_KEY` secret-text credentials when using those optional stages. The pipeline requires Java 17 and a configured browser or Grid. See `PHASE_8_JENKINS_VALIDATION.md`; actual controller validation remains outstanding.

## 6. Dependency scan

Inject `NVD_API_KEY` securely and run:

```sh
mvn --batch-mode org.owasp:dependency-check-maven:13.0.0:check
```

The reports are expected in `target/dependency-check/`. The current status is incomplete because NVD credentials/connectivity were unavailable; see the security report before making a deployment decision.

## 7. Reports and artifact retention

Each completed run writes to `<TestNGReportPath>/<execution-id>/`, including HTML and optional Excel reports, screenshots, downloads, metadata and execution log. The shared application log remains `Files/craft.log`. Jenkins archives artifacts before cleaning the job workspace and retains 20 builds by default.

Local completed-run retention is opt-in: set `CRAFT_ARTIFACT_RETENTION_DAYS=30` (or the organization's approved period). At the start of an execution, KRAFT deletes only older direct child execution directories with valid completion metadata. Active/incomplete directories and unrelated files are not removed. `0` (default) disables cleanup. Protect screenshots/downloads as potentially sensitive data.

## 8. Troubleshooting

- **Configuration error:** run from the repository root or set `-Dcraft.home=/absolute/project/root`; check mandatory settings and the selected Run Manager tab.
- **No browser opens:** checked-in rows have `Execute=No`; the default `mvn exec:java` therefore does not run a scenario.
- **Local browser startup fails:** install a supported Chrome browser, verify Selenium Manager network/cache access, and inspect `Files/craft.log`.
- **Grid unavailable:** verify `docker compose ps`, the Hub `/status`, endpoint reachability, and Grid node capacity; use a URL without user-info or query tokens.
- **NVD scan fails:** inject `NVD_API_KEY`, verify NVD network access and allow the initial feed import to complete. Preserve the shared scanner cache between runs.
- **Artifacts missing in Jenkins:** check archive patterns and job permissions; the pipeline archives before `cleanWs()`.
- **JDK mismatch:** configure the Jenkins agent and developer shell to use JDK 17; the pipeline intentionally fails for other major versions.

This guide was exercised for the current Maven commands and live Chrome/Firefox Grid in the preceding Phase 7 run. A clean-machine install, JDK 17 runtime, Jenkins controller and NVD scan were not exercised in Phase 8.
