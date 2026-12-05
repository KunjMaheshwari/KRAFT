# Phase 6 implementation

## Delivered

- Added a separate Docker Compose Selenium Grid stack: pinned Hub, Chrome node, Firefox node, and optional Edge node; readiness health checks; managed downloads; session/request timeouts; configurable per-node session capacity; and browser-node scaling.
- Added [Grid setup instructions](SELENIUM_GRID_SETUP.md) with Docker prerequisites, start/stop/status/log commands, capacity controls, environment setup, troubleshooting, and the Grid integration test command.
- Added opt-in real `RemoteWebDriver` integration tests in the Maven `grid-integration` profile. They cover browser capability negotiation, session termination, screenshots, two simultaneous Chrome sessions, and retrieval of a real node download into the local test directory. Tests are not replaced by local mocks.
- Remote browser options no longer receive a client-local download path. Local download preferences remain local; remote downloads rely on Grid managed downloads and Selenium's transfer API.
- Added run-local `execution-metadata.properties` and `execution.log` alongside HTML/Excel reports, screenshots, downloads, and failure traces. Existing process-level `Files/craft.log` remains available for startup diagnostics.
- Removed raw throwable logging from Selenium attempt failure paths; reports retain the runner's redacted stack trace. Grid URLs containing inline credentials or query tokens are rejected before connection to avoid leaking them through transport exceptions.
- Added [browser compatibility matrix](BROWSER_COMPATIBILITY.md). Selenium Java remains 4.27 because current KRAFT paths use W3C WebDriver, not CDP; a matching Selenium 4.54 CDP v158 module is only needed for future DevTools features.
- Added an optional Jenkins stage for real Grid integration tests. The ordinary pipeline remains independent of a Grid service.

## External infrastructure boundary

Compose config validation is local. Real Grid startup and tests are only marked passed if images start healthy and the integration test profile succeeds. If the Docker daemon or Grid is unavailable, remote session, capacity, screenshot, and managed-download claims remain **NOT VERIFIED**. Jenkins execution and Jenkins linter verification require a Jenkins controller; static structure checks do not count as pipeline execution.

## Artifact and privacy boundary

All execution outputs are under the unique report directory. The per-run event log omits test data and failure message values; detailed error messages and stack traces remain in standard reports after the existing secret redaction. Screenshots are application images and can show app data; use screenshot settings and non-production accounts/data appropriate to the target application.
