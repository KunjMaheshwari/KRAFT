# Phase 8 implementation

## Changes

- Added a pinned OWASP Dependency-Check Maven plugin configuration (13.0.0) that reads `NVD_API_KEY` by environment-variable name, has explicit connect/read/retry limits, emits HTML and JSON under `target/dependency-check/`, and scans test-scope dependencies as well as runtime dependencies. A full scan was not possible in this environment; see the security report.
- Reworked the Jenkins pipeline for explicit cleanup and checkout, Java 17 validation, Maven dependency resolution, compile, unit/demo integration tests, optional live Grid and dependency scans, packaging, the `Allocator` entry point, report/test-result archival, and workspace cleanup. Added serialized builds and a 20-build artifact retention default. Grid/NVD access is supplied through Jenkins secret-text credentials; no values are in source.
- Added environment overrides `CRAFT_APPLICATION_URL`, `CRAFT_EXECUTION_ENVIRONMENT` and `CRAFT_ARTIFACT_RETENTION_DAYS`, preserving `Global Settings.properties` as the base configuration. Negative retention values fail configuration validation.
- Added `ArtifactRetentionCleaner`: it is disabled by default (`0` days), and when configured it deletes only direct child directories matching KRAFT execution IDs whose valid `execution-metadata.properties` marks a completion older than the retention cutoff. Directories without completion metadata, malformed metadata, unrelated files, active runs and reference workbooks remain untouched.
- Added regression tests for environment-specific configuration and artifact cleanup boundaries. Expanded Jenkinsfile structural checks for lifecycle, credential binding, archival and cleanup.
- Added Phase 8 audit, security, Jenkins, browser, config, deployment, compatibility, test and final-readiness documents. Existing Excel-driven execution, Selenium architecture, reference workbooks and test cases remain intact.

## External validation not available

- NVD API credentials are not configured and direct access to the NVD API timed out from this host. Maven Central connectivity was verified. A genuine OWASP report cannot be produced here.
- No Jenkins controller, URL, CLI or executable was available. The Jenkinsfile was not executed or validated with Jenkins' declarative linter.
- JDK 17 is required by the pipeline but is not installed on this host. Local Maven commands use JDK 23 while compiling with `--release 17`.
- Chrome and Firefox Grid are supported and were previously exercised on this Docker ARM64 host. Edge remains outside the validated support scope.
