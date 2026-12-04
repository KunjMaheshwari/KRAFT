# Deep Analysis of `Global Settings.properties`

## 1. Overview & Evidence Scope

- **Workspace File Inspected (`VERIFIED`)**: `/Users/kunjmaheshwari/Desktop/KRAFT/Global Settings.properties` (80 lines, 1,763 bytes).
- **Source Provenance (`OBSERVED` / `VERIFIED`)**: Per line 1 (`# CRAFT replica - values reconstructed from screenshots; credentials intentionally externalized`) and `docs/REFERENCE_NOTES.md`, this file was reconstructed from screenshots of the original CRAFT `Global Settings.properties`. Raw screenshot images and the original `.properties` file are not present in the workspace.
- **Property Count (`VERIFIED`)**: 55 property assignment lines comprising **54 unique keys** and **1 duplicate key** (`JenkinsSharepath` appears on both line 78 and line 79).
- **Key Casing & Anomalies Preserved (`VERIFIED`)**:
  - `edgeDriverPath` uses leading lowercase `e`, whereas `ChromeDriverPath`, `GeckoDriverPath`, `InternetExplorerDriverPath`, and `PhantomJSPath` use PascalCase.
  - `Executed_By` uses an underscore, whereas most keys use PascalCase without underscores.
  - `ALM_*` keys use an `ALM_` prefix; boolean upload flags `isUploadtoALM` and `isUploadtoJIRA` use camelCase with inconsistent `to` capitalization.
  - In the raw file, lines 69–80 (`ALM_*`, `Jenkins*`, `isUploadtoJIRA`) sit beneath the `# User-defined Settings` comment header (line 67). Below, they are categorized into the 13 logical architectural domains while noting their file placement.

---

## 2. Categorized Property Reference

### Category 1: General Settings

| Property | Observed Value | Purpose | Related Framework Component | Confidence |
| :--- | :--- | :--- | :--- | :--- |
| `ProjectName` | `Regen` | Identifies the automation project/application under test in report headers, logs, and result directories. | Reporting Engine, `Allocator`, `Settings` | `VERIFIED` (in file) / `OBSERVED` |
| `DefaultDatasheet` | `General_Data` | Names the primary test-data worksheet inside scenario workbooks (`REGNALL.xlsx`). Currently read by `RunManagerExecutor`. | `CraftDataTable` (`WorkbookRepository`), `RunManagerExecutor` | `VERIFIED` (in file & code) / `OBSERVED` |
| `DataReferenceIdentifier` | `#` | Prefix token (`#Key`) indicating a cell value in `General_Data` is an indirect reference to shared/common test data rather than a literal value. | `CraftDataTable` (not yet implemented in starter) | `OBSERVED` (key/value) / `INFERRED` (CRAFT behavior) |
| `DateFormatString` | `MMM-dd-yyyy hh:mm:ss a z` | Timestamp format pattern (`SimpleDateFormat` / `DateTimeFormatter`) used in execution logs, report summaries, and timestamped result folders. | Reporting Engine, Logger | `OBSERVED` (key/value) / `INFERRED` (usage) |

### Category 2: Framework Approach

| Property | Observed Value | Purpose | Related Framework Component | Confidence |
| :--- | :--- | :--- | :--- | :--- |
| `Approach` | `KeywordDriven` | Selects CRAFT's execution paradigm (`KeywordDriven` vs. `Modular` / `BDD`), instructing the driver script to read keyword sequences from `Business_Flow`. | `Allocator`, DriverScript / `RunManagerExecutor` | `OBSERVED` (key/value) / `INFERRED` (branching logic) |

### Category 3: Browser Settings

| Property | Observed Value | Purpose | Related Framework Component | Confidence |
| :--- | :--- | :--- | :--- | :--- |
| `InternetExplorerDriverPath` | `UNREADABLE — SOURCE FILE REQUIRED` *(blank in replica)* | Filesystem path to `IEDriverServer.exe` for legacy Internet Explorer execution. | `WebDriverFactory` | `OBSERVED` (key) / `UNKNOWN` (original path) |
| `ChromeDriverPath` | `BrowserDrivers/chromedriver` *(verify exact OS extension/path against original)* | Filesystem path to ChromeDriver executable (`webdriver.chrome.driver`). Starter uses Selenium Manager instead. | `WebDriverFactory` | `VERIFIED` (in replica) / `INFERRED` (partial path reconstruction noted in `REFERENCE_NOTES.md`) |
| `GeckoDriverPath` | `BrowserDrivers/geckodriver` *(verify against original)* | Filesystem path to Mozilla GeckoDriver executable (`webdriver.gecko.driver`). | `WebDriverFactory` | `VERIFIED` (in replica) / `INFERRED` (partial path note) |
| `edgeDriverPath` | `BrowserDrivers/msedgedriver` *(verify against original; preserve lowercase `e`)* | Filesystem path to Microsoft Edge WebDriver executable (`webdriver.edge.driver`). | `WebDriverFactory` | `VERIFIED` (in replica) / `INFERRED` (partial path note) |
| `PhantomJSPath` | `UNREADABLE — SOURCE FILE REQUIRED` *(blank in replica)* | Filesystem path to legacy headless PhantomJS binary (strong indicator of Selenium 3.x CRAFT heritage). | `WebDriverFactory` | `OBSERVED` (key) / `UNKNOWN` (original path) |

### Category 4: Proxy Settings

| Property | Observed Value | Purpose | Related Framework Component | Confidence |
| :--- | :--- | :--- | :--- | :--- |
| `ProxyRequired` | `False` | Master toggle enabling HTTP/HTTPS proxy routing in WebDriver `Proxy` capabilities. | `WebDriverFactory` | `OBSERVED` |
| `ProxyHost` | `UNREADABLE — SOURCE FILE REQUIRED` *(blank in replica; likely empty when `ProxyRequired=False`)* | Hostname or IP address of corporate proxy server. | `WebDriverFactory` | `OBSERVED` (key) / `UNKNOWN` (if blank vs. redacted) |
| `ProxyPort` | `UNREADABLE — SOURCE FILE REQUIRED` *(blank in replica; likely empty when `ProxyRequired=False`)* | Port number of corporate proxy server. | `WebDriverFactory` | `OBSERVED` (key) / `UNKNOWN` (if blank vs. redacted) |

### Category 5: NTLM Authentication

| Property | Observed Value | Purpose | Related Framework Component | Confidence |
| :--- | :--- | :--- | :--- | :--- |
| `ProxyAuthenticationRequired` | `False` | Toggles NTLM / authenticated proxy credential injection. | `WebDriverFactory` / Network Auth Handler | `OBSERVED` |
| `Domain` | `REDACTED` *(blank in replica)* | Windows Active Directory / NTLM domain for proxy or intranet authentication. | `WebDriverFactory` / Auth Handler | `OBSERVED` (key; value externalized) |
| `Username` | `REDACTED` *(blank in replica)* | NTLM / proxy authentication username. **Security-sensitive.** | `WebDriverFactory` / Auth Handler | `OBSERVED` (key; value redacted) |
| `Password` | `REDACTED` *(blank in replica)* | NTLM / proxy authentication password. **Security-sensitive.** | `WebDriverFactory` / Auth Handler | `OBSERVED` (key; value redacted) |

### Category 6: Execution Settings

*(Includes unheaded execution toggles on lines 29–35 and `# General Execution Settings` on lines 37–45 of `Global Settings.properties`.)*

| Property | Observed Value | Purpose | Related Framework Component | Confidence |
| :--- | :--- | :--- | :--- | :--- |
| `FailedCount` | `0` | Retry counter / maximum automatic re-execution count for failed test cases (likely paired with `RerunStatus` in `Run Manager.xlsx`). | `Allocator` / Retry Listener | `OBSERVED` (value) / `INFERRED` (retry semantics) |
| `MethodInclude` | `False` | Custom CRAFT/Regen toggle likely controlling whether granular Java method names are logged/included in step reports or selective method filtering is active. | Reporting Engine / Keyword Dispatcher | `OBSERVED` (value) / `UNKNOWN` (exact behavior without source) |
| `DesktopScreenshot` | `False` | Switches screenshot capture from `TakesScreenshot` (browser viewport) to `java.awt.Robot` full OS desktop capture (useful for native dialogs/downloads). | Screenshot Utility / `CraftDriver` | `OBSERVED` (value) / `INFERRED` (CRAFT standard) |
| `BatchExecution` | `False` | Controls unattended batch-mode execution behavior (e.g., suppressing interactive prompts/auto-opening HTML reports at run completion). | `Allocator` / Report Launcher | `OBSERVED` (value) / `INFERRED` (behavior) |
| `GridExecution` | `False` | Enables Selenium Grid (`RemoteWebDriver`) execution globally when `True`. | `WebDriverFactory` | `OBSERVED` |
| `Headless` | `False` | Launches supported browsers in headless mode (`--headless=new`). Currently read by `WebDriverFactory` for Chrome. | `WebDriverFactory` | `VERIFIED` (in file & code) / `OBSERVED` |
| `IncognitoMode` | `False` | Launches browser in private/incognito session (`--incognito` / `-private`). Not yet wired in starter `WebDriverFactory`. | `WebDriverFactory` | `OBSERVED` |
| `OnError` | `NEXT_ITERATION` | Failure recovery policy when a step/exception occurs (`NEXT_ITERATION`, `NEXT_TESTCASE`, `STOP`). Starter `RunManagerExecutor` continues next test case if `NEXT_ITERATION`. | `RunManagerExecutor` / DriverScript | `VERIFIED` (in file & partial code) / `OBSERVED` |
| `ObjectSyncTimeout` | `10` | Element synchronization / implicit or explicit wait timeout in seconds. Wired to `implicitlyWait` in starter `WebDriverFactory`. | `WebDriverFactory`, `CraftDriver`, `Pages` | `VERIFIED` (in file & code) / `OBSERVED` |
| `PageLoadTimeout` | `60` | Maximum browser page-load wait duration in seconds. Wired to `pageLoadTimeout` in starter `WebDriverFactory`. | `WebDriverFactory` | `VERIFIED` (in file & code) / `OBSERVED` |
| `DefaultExecutionMode` | `LOCAL` | Fallback execution mode (`LOCAL`, `REMOTE`, `GRID`, `MOBILE`) when not overridden in `Run Manager.xlsx`. | `Allocator`, `WebDriverFactory` | `OBSERVED` |
| `DefaultBrowser` | `Chrome` | Fallback target browser when not overridden per test instance in `Run Manager.xlsx`. Wired in starter `WebDriverFactory`. | `WebDriverFactory` | `VERIFIED` (in file & code) / `OBSERVED` |
| `ExecutionEnvironment` | `QA` | Target environment label (`DEV`, `QA`, `UAT`, `PROD`) recorded in reports and optionally used for environment URL switching. | Reporting Engine, `Settings` | `OBSERVED` |
| `ExecutionType` | `Regression` | Suite classification metadata (`Smoke`, `Sanity`, `Regression`) displayed in execution summary reports. | Reporting Engine | `OBSERVED` |
| `Executed_By` | `Automation Team` | Operator/team identifier printed in report headers. | Reporting Engine | `OBSERVED` |

### Category 7: Allocator Settings

| Property | Observed Value | Purpose | Related Framework Component | Confidence |
| :--- | :--- | :--- | :--- | :--- |
| `RunConfiguration` | `Regen` | Selects the active worksheet tab name inside `Run Manager.xlsx` (`Regen`). Wired in starter `RunManagerExecutor`. | `Allocator`, `RunManagerExecutor` | `VERIFIED` (matches `Run Manager.xlsx` tab `Regen`) |
| `NumberOfThreads` | `1` | Parallel thread pool size (`ExecutorService` fixed thread pool in CRAFT `Allocator`) for concurrent test instance execution. | `Allocator` | `OBSERVED` (value) / `INFERRED` (thread pool implementation) |

### Category 8: Remote Execution and Grid Settings

| Property | Observed Value | Purpose | Related Framework Component | Confidence |
| :--- | :--- | :--- | :--- | :--- |
| `RemoteUrl` | `http://localhost:4444/wd/hub` *(verify against original; URLs noted as partially legible in `REFERENCE_NOTES.md`)* | Selenium Grid Hub endpoint URL passed to `RemoteWebDriver` (note `/wd/hub` path typical of Selenium Grid 3 / Grid 4 legacy mode). | `WebDriverFactory` | `OBSERVED` (key) / `INFERRED` (exact URL host/port) |
| `DefaultPlatform` | `WINDOWS` | Fallback OS `Platform` capability (`WINDOWS`, `LINUX`, `MAC`) for remote WebDriver sessions. | `WebDriverFactory` | `OBSERVED` |

### Category 9: Reporting Settings

| Property | Observed Value | Purpose | Related Framework Component | Confidence |
| :--- | :--- | :--- | :--- | :--- |
| `LogLevel` | `4` | Numeric verbosity threshold (`0`–`5` in CRAFT `Status` enum: e.g., `FAIL`, `WARNING`, `PASS`, `SCREENSHOT`, `DONE`, `DEBUG`). | Reporting Engine / `Report` class | `OBSERVED` (value) / `INFERRED` (CRAFT `LogLevel` scale) |
| `TestNGReportPath` | `test-output` | Output directory path for TestNG-compatible XML/HTML execution reports. | Reporting Engine / TestNG integration | `OBSERVED` |
| `HtmlReport` | `True` | Enables generation of CRAFT standalone HTML execution summary and test-case step reports. | `HtmlReport` / Reporting Engine | `OBSERVED` |
| `ExcelReport` | `False` | Enables generation of Excel (`.xlsx`/`.xls`) execution summary and step logs. | `ExcelReport` / Reporting Engine | `OBSERVED` |
| `IncludeTestDataInReport` | `False` | Controls whether sensitive/verbose input test data values are echoed in step report columns. | Reporting Engine | `OBSERVED` |
| `TakeScreenshotFailedStep` | `True` | Automatically captures and links a browser screenshot whenever a step reports `FAIL`. | Reporting Engine / `CraftDriver` | `OBSERVED` |
| `TakeScreenshotPassedStep` | `True` | Automatically captures and links a browser screenshot whenever a step reports `PASS` / verification success. | Reporting Engine / `CraftDriver` | `OBSERVED` |
| `ConsolidateScreenshotsInWordDoc` | `False` | Compiles step screenshots from a test run into a single `.docx` evidence document (via Apache POI XWPF). | Evidence Consolidator / Reporting Engine | `OBSERVED` (value) / `INFERRED` (POI XWPF mechanism) |
| `ConsolidateScreenshotsInPDF` | `False` | Compiles step screenshots from a test run into a single `.pdf` evidence document. | Evidence Consolidator / Reporting Engine | `OBSERVED` |
| `ReportsTheme` | `CUSTOM` | Selects visual CSS color theme for CRAFT HTML reports (`CLASSIC`, `MYSTIC`, `AUTUMN`, `OLIVE`, `REBEL`, `CUSTOM`, etc.). | `ReportThemeFactory` / HTML Reporter | `OBSERVED` (value) / `INFERRED` (CRAFT theme system) |

### Category 10: User-defined Settings

| Property | Observed Value | Purpose | Related Framework Component | Confidence |
| :--- | :--- | :--- | :--- | :--- |
| `ApplicationUrl` | `UNREADABLE — SOURCE FILE REQUIRED` *(set to `https://example.invalid` safe placeholder in replica)* | Base URL of the target application under test when not supplied by `General_Data.URL`. | Business Component (`invokeApplicationRegen`), `Settings` | `OBSERVED` (key) / `UNKNOWN` (original corporate URL) |

### Category 11: ALM Integration

*(Located under `# User-defined Settings` in `Global Settings.properties`, lines 69–76.)*

| Property | Observed Value | Purpose | Related Framework Component | Confidence |
| :--- | :--- | :--- | :--- | :--- |
| `ALM_Url` | `UNREADABLE — SOURCE FILE REQUIRED` *(blank in replica)* | Micro Focus / HP ALM (Quality Center) server endpoint (`http://<host>/qcbin`). | ALM Integration Client | `OBSERVED` (key) / `UNKNOWN` (original URL) |
| `ALM_UserId` | `REDACTED` *(blank in replica)* | Service/user account ID for authenticating to ALM REST/OTA API. **Security-sensitive.** | ALM Integration Client | `OBSERVED` (key; value redacted) |
| `ALM_UserPassword` | `REDACTED` *(blank in replica)* | Password/secret for `ALM_UserId`. **Security-sensitive.** | ALM Integration Client | `OBSERVED` (key; value redacted) |
| `ALM_Domain` | `AUTOMATION` | Target ALM Domain name containing the project workspace. | ALM Integration Client | `OBSERVED` |
| `ALM_Project` | `Automation_DEV_Workspace` | Target ALM Project name where test sets and run results reside. | ALM Integration Client | `OBSERVED` |
| `ALM_TestSetPath` | `UNREADABLE — SOURCE FILE REQUIRED` *(blank in replica)* | Folder hierarchy path in ALM Test Lab (e.g., `Root\Regression\...`). | ALM Integration Client | `OBSERVED` (key) / `UNKNOWN` (original value) |
| `ALM_TestSetName` | `UNREADABLE — SOURCE FILE REQUIRED` *(blank in replica)* | Specific ALM Test Set name to update with Pass/Fail status and attachments. | ALM Integration Client | `OBSERVED` (key) / `UNKNOWN` (original value) |
| `isUploadtoALM` | `False` | Master flag controlling post-execution result upload to ALM. | `Allocator` / Result Publisher | `OBSERVED` |

### Category 12: Jenkins Integration

*(Located on lines 77–79 of `Global Settings.properties`.)*

| Property | Observed Value | Purpose | Related Framework Component | Confidence |
| :--- | :--- | :--- | :--- | :--- |
| `JenkinsEmailTrigger` | `False` | Controls whether CI email notification summary artifacts/triggers are generated after execution. | CI / Post-Execution Hook | `OBSERVED` (value) / `INFERRED` (purpose) |
| `JenkinsSharepath` | `UNREADABLE — SOURCE FILE REQUIRED` *(blank in replica; **duplicated on lines 78 & 79**)* | Shared network UNC/mount path where execution reports are copied for Jenkins access. **Anomaly**: Duplicate key on lines 78–79 suggests either a typo during reconstruction or a second unreadable `Jenkins*` property in the screenshot (e.g., `JenkinsReportPath` or `JenkinsUrl`). | CI / Post-Execution Hook | `OBSERVED` (key) / `UNKNOWN` (line 79 original key & value) |

### Category 13: Jira Integration

*(Located on line 80 of `Global Settings.properties`.)*

| Property | Observed Value | Purpose | Related Framework Component | Confidence |
| :--- | :--- | :--- | :--- | :--- |
| `isUploadtoJIRA` | `False` | Master flag controlling post-execution test result / defect upload to Atlassian Jira (e.g., Zephyr/Xray/Jira REST). Note: Additional `JIRA_*` properties (URL, project key, token) may exist below line 80 if truncated by screenshot viewport. | `Allocator` / Jira Result Publisher | `OBSERVED` (line 80) / `UNKNOWN` (if lines >80 existed) |

---

## 3. Security & Externalization Requirements

The following properties MUST NEVER contain hardcoded secrets in `Global Settings.properties`, Excel sheets, documentation, or Java source code, and must be resolved at runtime via environment variables (e.g., `CRAFT_USERNAME`, `CRAFT_PASSWORD`, `CRAFT_NTLM_PASSWORD`, `CRAFT_ALM_PASSWORD`) or a secret manager:

1. `Username` (NTLM / Proxy) — `REDACTED`
2. `Password` (NTLM / Proxy) — `REDACTED`
3. `Domain` (if internal AD domain policy treats as sensitive) — `REDACTED`
4. `ALM_UserId` — `REDACTED`
5. `ALM_UserPassword` — `REDACTED`
6. Any Jira API tokens/passwords if uncovered in the full original file — `REDACTED`
7. `General_Data` `Username` & `Password` columns in `DataSheet/REGNALL.xlsx` — `REDACTED`
