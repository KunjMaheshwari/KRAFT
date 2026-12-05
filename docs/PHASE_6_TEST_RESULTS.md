# Phase 6 test results

Date: 2026-12-05

## Validation

| Check | Result | Evidence |
|---|---|---|
| `docker compose config --quiet` | Passed | Compose configuration validates. |
| `mvn clean test` | Passed | 37 tests: 34 passed, 3 opt-in Grid tests skipped, 0 failures, 0 errors. |
| Live Selenium Grid integration | Passed | `CRAFT_GRID_URL=http://localhost:4444/wd/hub CRAFT_GRID_BROWSERS=Chrome,Firefox mvn -Pgrid-integration -Dtest=RemoteGridIntegrationTest test`; 3 passed, 0 failures/errors/skips. |
| Real browser negotiation and screenshots | Passed | Chrome and Firefox sessions were created, negotiated, used for navigation and screenshots, then quit. |
| Concurrent Chrome capacity | Passed | Two independent Chrome sessions were active concurrently and then closed. |
| Managed download transfer | Passed | Chrome downloaded a test fixture through Grid managed downloads; Selenium transferred it to the local test artifact directory with matching bytes. |
| Jenkins execution | Not run | No Jenkins controller is configured in this environment. |
| Optional Edge node | Not run | Chrome and Firefox are the verified browser targets for this environment. |

## Fix found during live verification

The first managed-download check exposed incorrect use of Selenium's `HasDownloads.downloadFile` destination argument. Selenium extracts the downloaded archive into the supplied directory. The framework and integration test now pass that directory, validate the returned filename, and check that the expected regular file was extracted. The complete live Grid suite passed after the correction.

The ordinary local Chrome run prints Selenium 4.27's optional CDP version warning against host Chrome 158. KRAFT's exercised browser paths use W3C WebDriver, and both local execution and the real remote Grid suite passed. CDP-specific behavior is not claimed as verified.

## Cleanup

The task-created Selenium Compose services were stopped with `docker compose down` after validation. Downloaded image layers remain cached by Docker; unrelated existing containers were not changed.
