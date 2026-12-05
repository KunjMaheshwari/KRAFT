# Phase 5 test results

Date: 2026-12-05

## Requested verification

| Command | Result | Notes |
| --- | --- | --- |
| `mvn clean test` | PASS | 34 tests, 0 failures, 0 errors, 0 skipped. Includes local Chrome E2E. |
| `mvn clean compile` | PASS | Java 17 compilation of all 34 production sources. |
| `mvn package -DskipTests` | PASS | Built `target/craft-framework-replica-1.0.0.jar`. |
| `mvn exec:java` | PASS | Checked-in Run Manager has no enabled rows; entry point exits without launching a browser. |
| `git diff --check` | PASS | No whitespace errors after final edits. |

## Coverage and constraints

- Tests cover environment-based CI browser/Grid selection, bounded failure connecting to an unavailable Grid URL, existing integration coordinator success/failure isolation, parallel worker isolation, unique execution IDs, opaque TestInstance/sub-iteration report correlation, unknown keyword rejection, and exact-key reference resolution.
- Local Chrome E2E passed. Selenium logs a CDP mismatch for Chrome 158; KRAFT uses WebDriver and `TakesScreenshot`, not CDP calls. Selenium 4.27's published CDP bindings cover Chrome v131/v128/v127, so adding one would not support Chrome 158. No CDP module was added. Other browser versions, Firefox, and Edge were not available in the environment.
- No Grid server was available. Grid session success, parallel capacity, Grid screenshots, and managed-download transfer therefore remain infrastructure-dependent and are not claimed as verified. Managed downloads require Selenium Grid nodes started with `--enable-managed-downloads true`.
- A Docker CLI is installed, but the Docker daemon is not running, so a local Selenium Grid container could not be started.
- The Jenkinsfile was reviewed for Declarative Pipeline structure but could not be run through a Jenkins instance or Jenkinsfile linter in this environment.
- Integration adapters remain interface-only. Coordinator behavior is tested; no vendor HTTP requests are made because the repository lacks endpoint/payload/authentication contracts. No live ALM, Jenkins notification, or Jira API was tested.
- `Global Settings.properties`, `Run Manager.xlsx`, and `DataSheet/REGNALL.xlsx` were not modified. No WebDriver service process remained after local browser tests. Test-generated HTML/Excel workbooks are opened and asserted in the automated suite; the JAR packages successfully.

## Delivery classification

- **Fully implemented and locally verified:** CI pipeline file and setup guidance, environment overrides, Grid client timeouts/capability selection and failure handling, report metadata correlation, local browser execution, and existing integration coordinator isolation.
- **Implemented but requires external infrastructure:** Selenium Grid session lifecycle, parallel execution, remote screenshots, and remote managed-download transfer.
- **Not implemented pending external contracts:** Vendor ALM/Jira/Jenkins API publishers, authentication protocol, endpoint-specific retries, and payload mappings.
- **Pending original CRAFT source:** Semantics of `RerunStatus`, `Executionloop`, `iterationcheck`, `TestInstance` control behavior, and `FailedCount`.
- **Pending real application references:** EDMCS/LabWare locators, workflows, and expected results.
