# Phase 4 test results

Date: 2026-12-05

## Requested Maven checks

| Command | Result | Notes |
| --- | --- | --- |
| `mvn clean test` | PASS | 30 tests, 0 failures, 0 errors, 0 skipped. Includes local Chrome E2E. |
| `mvn clean compile` | PASS | Java 17 compilation of all 34 production sources. |
| `mvn package -DskipTests` | PASS | Built `target/craft-framework-replica-1.0.0.jar`. |
| `mvn exec:java` | PASS | Checked-in Run Manager has no enabled rows; exits successfully without launching a browser. No Log4j2 fallback warning observed. |
| `git diff --check` | PASS | No whitespace errors after final edits. |

The local Chrome E2E tests passed. Selenium emitted a CDP warning because installed Chrome 158 does not match a CDP implementation bundled with Selenium 4.27.0; browser workflows passed, but CDP-specific features are not verified.

The test suite verifies that reference workbook content remains unchanged in read-only processing and that DataSheet Log persistence writes to run-owned copies. No external enterprise workflow or connector was available for verification.

## Verification categories

- **Implemented and verified:** workbook duplicate checks, bounded retries, isolated execution artifacts, browser E2E execution, reporting generation, reference workbook immutability, build/package/entry point, and absence of leftover WebDriver service processes after tests.
- **Implemented, not verified against a real enterprise application:** generic browser/session, screenshot, timeout, configuration, and report behavior. The demo application is local and synthetic.
- **Pending original source evidence:** semantics for `RerunStatus`, `Executionloop`, `iterationcheck`, `TestInstance`, and `FailedCount`; original Cognizant CRAFT implementation and EDMCS/LabWare workflows.
- **Known limits:** installed Chrome 158 produces Selenium 4.27 CDP mismatch warnings; enterprise Grid, live integrations, mobile automation, and production application selectors were unavailable. `RUN_RANGE_OF_ITERATIONS` retains a provisional inclusive upper bound.
