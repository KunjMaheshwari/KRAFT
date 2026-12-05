# Phase 7 test results

**Review date:** 2026-12-05

## Required build commands

Final results for the exact requested commands were collected against the Phase 7 source tree.

| Command | Result | Evidence |
|---|---|---|
| `mvn clean test` | **PASS** | 46 tests, 0 failures, 0 errors, 3 opt-in Grid tests skipped; build success. |
| `mvn clean compile` | **PASS** | 34 production Java files compiled; build success. |
| `mvn package -DskipTests` | **PASS** | Created `target/craft-framework-replica-1.0.0.jar`; build success. |
| `mvn exec:java` | **PASS** | Entry point completed with checked-in `Execute=No` rows; build success. |
| `git diff --check` | **PASS** | No whitespace errors. |

## Browser and infrastructure

| Check | Result |
|---|---|
| Selenium Grid Chrome and Firefox | **PASS** | 3 real integration tests, 0 failures/errors/skips on Grid 4.54.0. |
| Docker Compose configuration | **PASS** | `docker compose config --quiet` completed successfully. |
| Grid cleanup | **PASS** | Review containers removed; `docker compose ps` empty; no driver processes remain. |
| Optional Edge image | Blocked on this ARM64 host: image has no `linux/arm64/v8` manifest. |
| Jenkins controller/linter | Not run; no controller is available. `JenkinsfileStructureTest` checks unique Grid parameter/stage and test/artifact publication structure. |
| Dependency analysis | **PASS** | `mvn dependency:analyze` found no undeclared dependencies; it reports the logging bridge/provider and service-loaded JUnit engine as unused by static bytecode analysis. |
| OWASP Dependency-Check | Incomplete. Without an NVD API key, initial sync downloaded 100,000 of 438,800 records in over eight minutes and was stopped. No clean vulnerability result is claimed. |

## Regression coverage

The suite covers configuration and workbook validation, workbook path confinement, scenario and iteration parsing, retries and parallel cancellation, report generation and secret redaction, safe DataSheet copy persistence, remote URL credential rejection, demo browser flows, and Jenkinsfile structure. The separately run Grid suite exercises remote Chrome/Firefox sessions, screenshots, concurrent Chrome sessions, managed download transfer, and cleanup.

## Input integrity

SHA-256 values before and after the acceptance work are unchanged:

| Input | SHA-256 |
|---|---|
| `Run Manager.xlsx` | `4066075336b5243c625fe6bd90c46251adace9eaadc6d877f3085af36ba45f76` |
| `DataSheet/REGNALL.xlsx` | `cc10675add8d113934ef089611b70843a103f6f51e0afdffcf8d7a6ec98e8280` |
| `Global Settings.properties` | `6ec46bfe6cb1da76bbcc22d603db0b764a6a4633da0a52895844ad620c85c1d4` |

## Acceptance interpretation

Local and remote demo automation evidence supports conditional acceptance for engineering and controlled non-production evaluation. Production acceptance remains withheld pending authoritative original CRAFT contracts and enterprise workflow validation, Jenkins execution, a completed transitive dependency scan, and supported Edge infrastructure if required.
