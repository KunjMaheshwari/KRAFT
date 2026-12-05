# Phase 8 test results

**Date:** 2026-12-05. Commands below were run after the Phase 8 source changes.

## Required Maven and repository checks

| Command | Result | Evidence |
|---|---|---|
| `mvn clean test` | **PASS** | 49 tests, 0 failures, 0 errors, 3 opt-in Grid tests skipped; build success on JDK 23 with Java 17 release target. |
| `mvn clean compile` | **PASS** | 35 production files compiled; build success. |
| `mvn package -DskipTests` | **PASS** | Created `target/craft-framework-replica-1.0.0.jar`; build success. |
| `mvn exec:java` | **PASS** | Allocator completed with checked-in `Execute=No` rows and no browser run. |
| `git diff --check` | **PASS** | No whitespace errors in tracked changes. |
| `mvn dependency-check:help -Ddetail=false` | **PASS** | Pinned OWASP plugin 13.0.0 resolves from Maven Central; plugin availability only, not a vulnerability scan. |
| Jenkins Declarative Pipeline execution | **BLOCKED / NOT RUN** | No controller URL, executable, CLI or Jenkins service was available. |
| OWASP Dependency-Check | **INCOMPLETE / NOT RUN** | Missing NVD key and NVD endpoint timeout; see security report and status files. |

## Browser and infrastructure

The Phase 8 live Grid rerun passed 3/3 RemoteWebDriver tests against Selenium Grid 4.54.0. The tests cover browser session creation/cleanup, screenshots, two concurrent Chrome sessions and managed download transfer. `docker compose down` removed the Grid containers after the run. The optional Edge image is unavailable on ARM64; Edge is outside the supported deployment scope. No Jenkins-managed browser execution is claimed.

The host has Maven 3.9.12 and JDK 23; only JDK 23 and JDK 24 were installed. The project compiles using Maven compiler release 17, but runtime on actual JDK 17 was not tested. No clean-machine installation was tested.

## Regression coverage added

- Environment overrides cover application URL, execution environment and artifact-retention period.
- Artifact-retention tests prove expired completed KRAFT runs can be removed while recent, incomplete/active, legacy and unrelated paths survive; zero disables retention.
- Jenkinsfile structure checks cover explicit checkout, toolchain/dependency/build/test/package/entry-point stages, credential bindings, reporting, archive and cleanup declarations. They do not execute Jenkins or validate the Declarative Pipeline DSL.

Existing tests exercise local Chrome demo success/failure, browser startup/configuration failures, missing/corrupt workbooks and sheets, invalid references/data, retry exhaustion, parallel worker isolation and interruption/cancellation, report generation, secret masking, DataSheet-copy failure cleanup and remote Grid success/download transfer. Grid disconnection/node outage, shutdown failure, insufficient disk, Jenkins agent outage and Edge have not been fault-injected against real infrastructure.

## Dependency and scan evidence

Maven Central connectivity and the pinned OWASP Dependency-Check Maven plugin 13.0.0 were verified. The full scan could not run because no NVD key is available and the NVD API request timed out. The HTML and JSON files under `reports/` are incomplete execution-status records, not scan results. Transitive vulnerability status remains unknown.

## Reference input integrity

The workbook and baseline settings SHA-256 values match the Phase 7 recorded values:

| File | SHA-256 |
|---|---|
| `Global Settings.properties` | `6ec46bfe6cb1da76bbcc22d603db0b764a6a4633da0a52895844ad620c85c1d4` |
| `Run Manager.xlsx` | `4066075336b5243c625fe6bd90c46251adace9eaadc6d877f3085af36ba45f76` |
| `DataSheet/REGNALL.xlsx` | `cc10675add8d113934ef089611b70843a103f6f51e0afdffcf8d7a6ec98e8280` |

Phase 8 did not modify those files.
