# Phase 5 implementation

## Delivered and locally verifiable

- Added `Jenkinsfile` with Maven test, package, and Allocator stages; JUnit publishing; and artifact archival. Added [Jenkins setup instructions](JENKINS_SETUP.md) covering JDK/Maven/browser/Grid prerequisites, environment configuration, and secret injection.
- Added environment overrides for CI browser, headless mode, local/Grid mode, Grid enablement, and Grid URL. Existing sensitive environment overrides remain in place.
- Grid sessions now use Selenium's `RemoteWebDriver` builder with explicit connection/read timeouts (`GridConnectTimeout` default 30 seconds, `GridReadTimeout` default 120 seconds), browser version and platform capabilities, and explicit local-versus-remote resolution. Run Manager platform overrides take precedence over `DefaultPlatform`.
- Grid sessions request Selenium managed downloads using `se:downloadsEnabled`. When the node/Grid supports managed downloads, files are retrieved through Selenium `HasDownloads` into the attempt-specific report download folder. The client does not read paths on the remote node.
- Iteration reports now carry `TestInstance` and `SubIteration` as opaque values, and keyword rows include Run Manager row/test instance/iteration correlation. Existing record constructor compatibility is retained for callers using the prior iteration result signature.
- Added tests for CI environment overrides, Grid mode selection and bounded connection failure, audit metadata/report correlation, and unknown keyword failure.
- No reference workbook or `Global Settings.properties` changes were needed.

## Integration adapter boundary

The existing ALM/Jenkins/Jira classes remain extension interfaces with isolated coordinator behavior. No outbound vendor API client was added because the checked-in settings do not establish a Jira endpoint, a Jenkins webhook/job URL, an ALM API version/auth flow, or a result payload mapping. Sending a generic fabricated result payload would not be a production connector. Existing coordinator success/failure isolation tests remain in place. Live adapters require the endpoint and contract information listed in the audit.

## Grid infrastructure requirements

Selenium managed downloads require Grid nodes started with managed downloads enabled. Grid nodes must also offer matching browser/version/platform combinations. Local test coverage checks URL/configuration selection and connection failure; no Grid service was available for session, parallel capacity, screenshot, or managed-download end-to-end validation.

## CRAFT compatibility and keyword extension

Run Manager custom control fields remain opaque/inert where original CRAFT semantics are unavailable. `Main` remains an explicit Java dispatcher: an unregistered Excel keyword fails immediately with its name in the diagnostic; Java signatures are compile-time checked rather than reflectively inferred. Existing `#key` provider behavior remains fail-closed. No EDMCS/LabWare locator or workflow was added.

## Chrome 158 CDP warning

The codebase does not call Selenium CDP/DevTools APIs; it uses WebDriver commands and `TakesScreenshot`. Selenium 4.27 documents DevTools support for Chrome v131, v128, and v127, while the installed browser is Chrome 158. Therefore the warning concerns optional CDP protocol bindings and can safely remain for this code path; adding a v131 DevTools artifact would not make Chrome 158 compatible. WebDriver local Chrome tests pass, though other browser versions and browsers are not installed in this environment.
