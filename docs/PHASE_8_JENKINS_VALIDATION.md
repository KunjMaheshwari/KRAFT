# Phase 8 Jenkins validation

## Result

**Jenkins execution: BLOCKED / NOT VERIFIED.** No `JENKINS_URL` was configured, no Jenkins executable/CLI was available on PATH, and no controller was made available. The revised Jenkinsfile has source-level structural regression coverage only. It has not been run by Jenkins or accepted by the Jenkins Declarative Pipeline linter.

## Pipeline lifecycle implemented

1. Clean the job workspace, then explicitly `checkout scm`.
2. Require Java 17 and print Maven toolchain information.
3. Resolve Maven dependencies, compile, run the unit and local/demo integration suite, package the JAR and invoke `craft.Allocator` via `mvn exec:java`.
4. When selected, bind `CRAFT_GRID_URL` as a Jenkins secret-text credential for Grid-backed execution and the real Grid integration suite.
5. When selected, bind `NVD_API_KEY` as a Jenkins secret-text credential for OWASP Dependency-Check.
6. Archive JARs, dependency reports, Surefire XML, `test-output/**/*` (HTML/Excel reports, screenshots and downloads) and `Files/craft.log`, including when an earlier stage fails; then publish test results and clean the workspace.
7. Serialize runs, clean before checkout, and retain up to 20 builds/artifact sets through the Jenkins build-discarder policy.

The pipeline uses the actual Excel-driven entry point and does not bypass `Allocator`. Maven failures propagate as failed stages. Its default browser choices are limited to Chrome and Firefox, the currently exercised deployment scope.

## Reproducible Jenkins setup and validation

1. Install Jenkins Pipeline, Git, JUnit, Workspace Cleanup and Credentials Binding plugins. Provision an agent with JDK 17, Maven 3.8.1+, Git, and Chrome or Firefox; use a supported Grid endpoint for remote execution.
2. Create a Pipeline job from SCM and point it to this repository's `Jenkinsfile`. The agent needs an isolated workspace and permission to archive the generated artifacts.
3. Add secret-text credentials with IDs `CRAFT_GRID_URL` (Grid URL, when Grid is selected) and `NVD_API_KEY` (when the dependency scan is selected). Do not store secrets as build parameters or echo them.
4. Run the default local Chrome build. Confirm checkout, Java 17, Maven resolution, compile, all unit/demo tests, package, `Allocator`, JUnit publication, artifact archive and workspace cleanup.
5. Run Firefox locally if installed; then run Grid mode and enable the live Grid integration parameter. Confirm remote session creation/closure, concurrent sessions, screenshot and download artifacts.
6. Enable the dependency scan in an agent with NVD access. Confirm both Dependency-Check reports are archived and review any build failure/findings.
7. Validate failure propagation by using a temporary branch with a deliberately failing test, then confirm a failed build, published JUnit XML, archived artifacts and workspace cleanup. Revert the temporary branch afterward.
8. Run the job twice and concurrently from separate jobs/branches to verify repeatability, clean workspaces, no stale report publication, and build retention. The pipeline serializes runs within one job.
9. Capture the Jenkins build URL, stage log, test-result counts, artifact listing, failure-run evidence and cleanup result in the deployment record.

Until those steps run on an actual controller, only the file structure and Maven/JUnit source-level checks are verified. `JenkinsfileStructureTest` is not a substitute for Jenkins execution.
