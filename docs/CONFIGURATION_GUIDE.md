# Configuration guide

`Global Settings.properties` retains the existing property names. Required values include `ProjectName`, `DefaultDatasheet`, `Approach`, `DefaultBrowser`, `DefaultExecutionMode`, `ObjectSyncTimeout`, `PageLoadTimeout`, and `RunConfiguration`. Optional integrations are validated only when enabled.

Sensitive values can be overridden with `CRAFT_USERNAME`, `CRAFT_PASSWORD`, `CRAFT_DOMAIN`, `CRAFT_ALM_USER_ID`, and `CRAFT_ALM_USER_PASSWORD`. Secret values are masked in settings views and omitted from execution reports. Do not place real passwords in Excel.

Browser keys include `DefaultBrowser`, `ChromeDriverPath`, `GeckoDriverPath`, `edgeDriverPath`, `Headless`, `IncognitoMode`, `ObjectSyncTimeout`, `PageLoadTimeout`, `GridExecution`, and `RemoteUrl`. A Run Manager row can override browser, browser version, platform and execution mode. `GridConnectTimeout` (default 30 seconds) and `GridReadTimeout` (default 120 seconds) set Selenium Grid transport timeouts. Grid sessions request managed downloads; Grid nodes must be started with `--enable-managed-downloads true`. Retrieved files are stored in the attempt-specific report folder.

Optional hardening properties: `ParallelExecution=False` preserves sequential behavior; set it to `True` with `NumberOfThreads` greater than one to enable the fixed worker pool. `RetryAttempts=0` is the default additional full-test retry count (bounded at 10). `DataReferenceFile=Test Data/references.properties` chooses the external exact-key provider. `WriteDataSheetLog=False` preserves read-only workbook behavior; setting it true writes to per-run workbook copies.

Reporting keys include `TestNGReportPath` (used as the parent report output directory), `HtmlReport`, `ExcelReport`, `TakeScreenshotFailedStep`, `TakeScreenshotPassedStep`, and `ReportsTheme`. ALM/Jenkins/Jira settings are configuration only; no live publishing connector is included.

CI can override `Headless`, `DefaultBrowser`, `DefaultExecutionMode`, `GridExecution`, and `RemoteUrl` through `CRAFT_HEADLESS`, `CRAFT_DEFAULT_BROWSER`, `CRAFT_DEFAULT_EXECUTION_MODE`, `CRAFT_GRID_EXECUTION`, and `CRAFT_REMOTE_URL`. See [Jenkins setup](JENKINS_SETUP.md).
