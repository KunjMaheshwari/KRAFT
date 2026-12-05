# Jenkins setup

`Jenkinsfile` runs the Maven test suite, packages the framework, invokes the configured Allocator entry point, publishes JUnit XML, and archives the jar, generated reports, and framework log.

## Agent prerequisites

- A Jenkins agent with a supported JDK (17+) and Maven available on `PATH`.
- Network access to Maven repositories on first dependency resolution.
- For the included browser end-to-end tests, install one selected browser on the agent and ensure Selenium Manager can resolve its driver. Headless mode is enabled for the pipeline by default.
- For Grid execution, configure a reachable Selenium Grid and set `CRAFT_REMOTE_URL` in the Jenkins job environment. Grid nodes must provide the requested browser/version/platform. Parallel capacity must be planned separately.
- The checked-in Run Manager has `Execute=No`; the standalone `mvn exec:java` stage therefore validates startup but does not launch a workflow. E2E tests create temporary Excel workbooks and do launch the demo browser flow.

## Parameters and configuration

The pipeline parameters select `Chrome`, `Firefox`, or `Edge`, plus `LOCAL` or `GRID`; selecting `GRID` enables Grid mode. `CRAFT_RUN_GRID_INTEGRATION` adds a real Grid stage and requires `CRAFT_GRID_URL` in the Jenkins job environment. KRAFT reads these environment overrides:

- `CRAFT_HEADLESS`
- `CRAFT_DEFAULT_BROWSER`
- `CRAFT_DEFAULT_EXECUTION_MODE`
- `CRAFT_GRID_EXECUTION`
- `CRAFT_REMOTE_URL`

Use Jenkins job/folder configuration or the Credentials Binding plugin to inject sensitive variables such as `CRAFT_USERNAME`, `CRAFT_PASSWORD`, `CRAFT_DOMAIN`, `CRAFT_ALM_USER_ID`, and `CRAFT_ALM_USER_PASSWORD`. Never put credential values in the Jenkinsfile, repository properties, command-line arguments, or build parameters that are not secret parameters. ALM/Jira publisher implementations are not included; secret bindings alone do not enable publishing.

## Reports and build status

A failing Maven test fails the pipeline. JUnit results are published in the post action even after failure. The pipeline archives `target/*.jar`, files under `test-output/`, and `Files/craft.log` when present. HTML and Excel report generation depends on the framework reporting settings. Each execution directory also contains `execution-metadata.properties` and `execution.log`; screenshots, retrieved remote downloads, and reports remain under the same per-run directory. The configured report directory should remain under the workspace if Jenkins is expected to archive it.

The pipeline uses standard Jenkins Declarative Pipeline syntax and a generic `agent any`; validate agent labels, browser availability, workspace cleanup, and Grid access in the target Jenkins installation before enabling production jobs.
