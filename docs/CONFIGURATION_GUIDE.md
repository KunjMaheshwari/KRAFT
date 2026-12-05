# Configuration guide

`Global Settings.properties` retains the existing property names. Required values include `ProjectName`, `DefaultDatasheet`, `Approach`, `DefaultBrowser`, `DefaultExecutionMode`, `ObjectSyncTimeout`, `PageLoadTimeout`, and `RunConfiguration`. Optional integrations are validated only when enabled.

Sensitive values can be overridden with `CRAFT_USERNAME`, `CRAFT_PASSWORD`, `CRAFT_DOMAIN`, `CRAFT_ALM_USER_ID`, and `CRAFT_ALM_USER_PASSWORD`. Secret values are masked in settings views and omitted from execution reports. Do not place real passwords in Excel.

Browser keys include `DefaultBrowser`, `ChromeDriverPath`, `GeckoDriverPath`, `edgeDriverPath`, `Headless`, `IncognitoMode`, `ObjectSyncTimeout`, `PageLoadTimeout`, `GridExecution`, and `RemoteUrl`. A Run Manager row can override browser, browser version, platform and execution mode. Downloads for engine-managed executions go to an attempt-specific folder under that run's report directory.

Optional hardening properties: `ParallelExecution=False` preserves sequential behavior; set it to `True` with `NumberOfThreads` greater than one to enable the fixed worker pool. `RetryAttempts=0` is the default additional full-test retry count (bounded at 10). `DataReferenceFile=Test Data/references.properties` chooses the external exact-key provider. `WriteDataSheetLog=False` preserves read-only workbook behavior; setting it true writes to per-run workbook copies.

Reporting keys include `TestNGReportPath` (used as the parent report output directory), `HtmlReport`, `ExcelReport`, `TakeScreenshotFailedStep`, `TakeScreenshotPassedStep`, and `ReportsTheme`. ALM/Jenkins/Jira settings are configuration only; no live publishing connector is included.
