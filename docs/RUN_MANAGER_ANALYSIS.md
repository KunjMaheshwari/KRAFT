# Deep Analysis of `Run Manager.xlsx`

## 1. Workbook Overview & Provenance

- **File Path (`VERIFIED`)**: `/Users/kunjmaheshwari/Desktop/KRAFT/Run Manager.xlsx` (5,755 bytes).
- **Workbook Provenance (`VERIFIED` / `OBSERVED`)**: Generated via `openpyxl` (`2026-12-04T06:28:30Z`) from screenshot evidence (`docs/REFERENCE_NOTES.md`). No hidden worksheets, formulas, or dropdown data-validation rules exist in the reconstructed binary.
- **Visible Worksheet (`VERIFIED` & `OBSERVED`)**:
  - `Regen` (`xl/worksheets/sheet1.xml`) — Selected dynamically via `RunConfiguration=Regen` in `Global Settings.properties`.
  - *(Note: Standard CRAFT `Run Manager.xlsx` workbooks frequently include additional suite tabs such as `Smoke` or `Regression`; whether additional tabs existed in the original workbook outside the screenshot is `UNKNOWN`.)*

---

## 2. Complete Column-by-Column Analysis (`Regen` Sheet, Columns `A`–`U`)

All 21 visible columns (`A1:U1`) and observed values from Rows 2–3 in `Run Manager.xlsx`:

| Col | Column Header | Observed Example(s) | Possible Architectural Responsibility | Confidence |
| :--- | :--- | :--- | :--- | :--- |
| `A` | `TestScenario` | `REGNALL` | Identifies the scenario module / datasheet workbook stem (`DataSheet/<TestScenario>.xlsx` -> `DataSheet/REGNALL.xlsx`). Enables grouping test cases into modular workbooks. | `OBSERVED` (value) / `INFERRED` (dynamic workbook resolution; starter hardcodes `REGNALL.xlsx`) |
| `B` | `TestCase` | `TC001_Regen_ EDMCS_Login`, `TC002_Regen_ EDMCS_Versioncheck` | Primary foreign key matching `TC_ID` in `General_Data` and `Business_Flow` (and `TestCase_Name` in `Log`). Preserves internal space after `Regen_`. | `VERIFIED` (across workbooks & starter code) |
| `C` | `TestInstance` | `1` | Distinguishes multiple configured runs of the same `TestCase` (e.g., Instance `1` on Chrome, Instance `2` on Edge) in execution reports and ALM test sets. | `OBSERVED` (value) / `INFERRED` (CRAFT `TestParameters` semantics) |
| `D` | `Description` | `Demo login scenario - configure a local test page first` *(reconstructed note)* | Human-readable test summary displayed in HTML/Excel execution summary reports. *(Original screenshot description strings should be verified against raw `.xlsx`.)* | `VERIFIED` (in replica) / `INFERRED` (report display) |
| `E` | `Execute` | `No` | Execution selection gate (`Yes` / `No`, case-insensitive in starter). Rows with `No` are skipped by `Allocator` / `RunManagerExecutor`. | `VERIFIED` (in file & `RunManagerExecutor.java`) |
| `F` | `IterationMode` | `RUN_ALL_ITERATIONS` | Governs how `General_Data` iterations execute for this test instance (standard CRAFT enum: `RUN_ALL_ITERATIONS`, `RUN_ONE_ITERATION_ONLY`, `RUN_RANGE_OF_ITERATIONS`). | `OBSERVED` (value) / `INFERRED` (CRAFT `IterationOptions` enum) |
| `G` | `EndIteration` | `1` | Upper bound iteration number when running bounded iterations. *(Note: Standard CRAFT usually pairs `StartIteration` with `EndIteration`; whether `StartIteration` was hidden in Excel between `F` and `G` in the screenshot is `UNKNOWN` and must be checked against the original `.xlsx`!)* | `OBSERVED` (header/value) / `INFERRED` (iteration bound) |
| `H` | `ExecutionMode` | `LOCAL` | Per-test execution target (`LOCAL`, `REMOTE`/`GRID`, `MOBILE`, `SEETEST`, etc.), overriding `DefaultExecutionMode` in `Global Settings.properties`. | `OBSERVED` (value) / `INFERRED` (override precedence) |
| `I` | `MobileToolName` | *(blank)* | Mobile execution engine (`APPIUM`, `SEETEST`, `PERFECTO`, etc.) when `ExecutionMode` targets mobile devices. | `OBSERVED` (header) / `INFERRED` (CRAFT mobile extension) |
| `J` | `MobileExecutionPlatform` | *(blank)* | Target mobile platform (`ANDROID`, `IOS`, `WEB_ANDROID`, `WEB_IOS`). | `OBSERVED` (header) / `INFERRED` (CRAFT mobile extension) |
| `K` | `MobileOSVersion` | *(blank)* | Target mobile OS version capability (`platformVersion`). | `OBSERVED` (header) / `INFERRED` |
| `L` | `DeviceName` | *(blank)* | Mobile device name or UDID capability (`deviceName` / `udid`). | `OBSERVED` (header) / `INFERRED` |
| `M` | `Browser` | `CHROME` | Target web browser (`CHROME`, `FIREFOX`, `EDGE`, `IE`) for this test instance; should take precedence over `DefaultBrowser` when non-blank. | `OBSERVED` (value) / `INFERRED` (per-row override; starter ignores this column) |
| `N` | `BrowserVersion` | *(blank)* | Requested browser version capability (`browserVersion`) for Selenium Grid / remote cloud execution. | `OBSERVED` (header) / `INFERRED` |
| `O` | `Platform` | `WINDOWS` | Target operating system capability (`WINDOWS`, `LINUX`, `MAC`) for Selenium Grid node selection; overrides `DefaultPlatform`. | `OBSERVED` (value) / `INFERRED` |
| `P` | `SeeTestPort` | *(blank)* | Local/remote TCP port for Experitest SeeTest integration when `MobileToolName=SEETEST`. | `OBSERVED` (header) / `INFERRED` |
| `Q` | `Author` | `Automation Team` | Governance/traceability metadata identifying test author in custom Regen reports. | `OBSERVED` (header/value) / `INFERRED` |
| `R` | `Reviewer` | *(blank)* | Governance/traceability metadata identifying peer reviewer. | `OBSERVED` (header) / `INFERRED` |
| `S` | `RerunStatus` | `FALSE` | Regen-custom flag tracking whether a failed test case is queued for or has undergone automated retry execution (paired with `FailedCount` in `Global Settings.properties`). | `OBSERVED` (header/value) / `INFERRED` (exact read/write mutation `UNKNOWN`) |
| `T` | `Executionloop` | *(blank)* | Regen-custom column likely specifying how many times a test row or batch cycle should loop continuously (e.g., longevity/soak runs). | `OBSERVED` (header) / `UNKNOWN` (exact runtime logic requires `Allocator.java`) |
| `U` | `iterationcheck` | `0` | Regen-custom lowercase column likely storing runtime completed-iteration state or validation status written back to Excel or read by custom retry logic. | `OBSERVED` (header/value `0`) / `UNKNOWN` (exact logic requires Java source) |

---

## 3. End-to-End Selection & Relational Join Chain

### 3.1 Relational Schema Across Workbooks (`VERIFIED` & `INFERRED`)

```text
Global Settings.properties
   └── RunConfiguration = "Regen"              [VERIFIED]
           │
           ▼
Run Manager.xlsx :: Sheet ["Regen"]
   ├── Filter: Execute == "Yes"                [VERIFIED]
   ├── TestScenario = "REGNALL" ───────────────► Resolves DataSheet/REGNALL.xlsx  [INFERRED; hardcoded in starter]
   ├── TestCase = "TC001_Regen_ EDMCS_Login"
   ├── IterationMode = "RUN_ALL_ITERATIONS"
   └── EndIteration = "1"
           │
           ├──────────────────────────────────────────────────────────┐
           ▼                                                          ▼
DataSheet/REGNALL.xlsx :: Sheet ["General_Data"]           DataSheet/REGNALL.xlsx :: Sheet ["Business_Flow"]
   ├── Join: TC_ID == TestCase                 [VERIFIED]     ├── Join: TC_ID == TestCase                 [VERIFIED]
   ├── Scope: Iteration (1..N), SubIteration   [INFERRED]     └── Ordered Steps: Keyword_1 .. Keyword_N   [VERIFIED]
   └── Columns: URL, LabwareURL, Username...
```

---

## 4. Detailed Investigation of the 7 Core Execution-Control Rules

### 1. How `Execute` Controls Test Selection
- **Observed / Verified**: `Execute` contains `"No"` in displayed rows (`OBSERVED`). Starter `RunManagerExecutor` checks `"YES".equalsIgnoreCase(run.getOrDefault("Execute", "No"))` (`VERIFIED`).
- **Architectural Rule (`INFERRED`)**: Only rows marked `Yes` (case-insensitive) are queued into `TestParameters` objects and submitted to `Allocator`'s execution pool. Defaulting sample workbooks to `No` prevents accidental execution against live QA endpoints.

### 2. How `TestCase` Identifies a Test Case
- **Verified**: `TestCase` (`B` column) holds the exact string identifier (`TC001_Regen_ EDMCS_Login`, `TC002_Regen_ EDMCS_Versioncheck`) used as the lookup key against `General_Data.TC_ID`, `Business_Flow.TC_ID`, and `Log.TestCase_Name` (`VERIFIED`).
- **Hypothesis on Modular Mode (`INFERRED`)**: If `Approach` in `Global Settings.properties` were changed from `KeywordDriven` to `Modular`, CRAFT traditionally maps `TestScenario` + `TestCase` to a Java TestScript class; in `KeywordDriven` mode (`VERIFIED` in `Global Settings.properties`), `TestCase` strictly keys into Excel sheets.

### 3. How `TestInstance` Relates to Execution Instances
- **Observed**: Value is `1` (`OBSERVED`).
- **Architectural Hypothesis (`INFERRED`)**: In CRAFT, the composite run identity is `(TestScenario, TestCase, TestInstance)` (often formatted as `TC001_Instance1` in report filenames). This allows running the exact same `TestCase` concurrently across multiple rows in `Run Manager.xlsx` (e.g., `TestInstance=1` with `Browser=CHROME` and `TestInstance=2` with `Browser=EDGE`) without report file collisions.

### 4. How `IterationMode` Controls Iteration Execution
- **Observed**: `RUN_ALL_ITERATIONS` (`OBSERVED`), paired with `EndIteration=1` (`OBSERVED`).
- **Architectural Hypothesis (`INFERRED`)**:
  - `RUN_ALL_ITERATIONS`: Scans `General_Data` for all distinct `Iteration` numbers matching `TC_ID` (from `1` to max `Iteration` present for that `TC_ID`) and executes the full `Business_Flow` keyword row once per `Iteration`.
  - `RUN_ONE_ITERATION_ONLY`: Executes only `Iteration=1` (or `StartIteration` if present).
  - `RUN_RANGE_OF_ITERATIONS`: Executes from `StartIteration` (default `1` if column omitted/hidden) through `EndIteration`.
  - *Note*: Starter `RunManagerExecutor.java` currently ignores `IterationMode` and `EndIteration` completely (`VERIFIED`).

### 5. How `ExecutionMode` Selects Local or Remote Execution
- **Observed**: `LOCAL` in `Run Manager.xlsx` (`OBSERVED`); `DefaultExecutionMode=LOCAL` and `GridExecution=False` in `Global Settings.properties` (`OBSERVED`).
- **Architectural Hypothesis (`INFERRED`)**:
  - Effective execution mode resolves from `Run Manager.xlsx` `ExecutionMode` if populated, falling back to `DefaultExecutionMode` in `Global Settings.properties` (or forced to remote when `GridExecution=True`).
  - `LOCAL` instantiates local browser drivers (`ChromeDriver`, `FirefoxDriver`, `EdgeDriver`).
  - `REMOTE` / `GRID` instantiates `RemoteWebDriver(new URL(RemoteUrl), capabilities)`.
  - Mobile modes (`MOBILE` / `SEETEST` / `APPIUM`) delegate to mobile driver factories using columns `I`–`L` and `P`.

### 6. How `Browser` and `Platform` Influence WebDriver Initialization
- **Observed**: `Browser=CHROME` (`M2:M3`) and `Platform=WINDOWS` (`O2:O3`) in `Run Manager.xlsx` (`OBSERVED`); `DefaultBrowser=Chrome` and `DefaultPlatform=WINDOWS` in `Global Settings.properties` (`OBSERVED`).
- **Architectural Hypothesis (`INFERRED`)**:
  - `WebDriverFactory` should accept per-test `TestParameters` (`Browser`, `BrowserVersion`, `Platform`, `ExecutionMode`) from the active `Run Manager.xlsx` row, falling back to `DefaultBrowser` and `DefaultPlatform` in `Global Settings.properties` only when the Excel cell is blank.
  - *Current Starter Gap (`VERIFIED`)*: Starter `WebDriverFactory.create()` takes zero parameters and reads only `DefaultBrowser` from `Global Settings.properties`, ignoring `Run Manager.xlsx` `Browser` and `Platform`.

### 7. How `RerunStatus` (and `Executionloop` / `iterationcheck`) May Be Used
- **Observed**: `RerunStatus=FALSE`, `Executionloop=` (blank), `iterationcheck=0` (`OBSERVED`); `FailedCount=0` in `Global Settings.properties` (`OBSERVED`).
- **Architectural Hypothesis (`INFERRED` / `UNKNOWN`)**:
  - Columns `Q`–`U` (`Author`, `Reviewer`, `RerunStatus`, `Executionloop`, `iterationcheck`) are **custom Regen extensions** added onto standard Cognizant CRAFT's 16-column Run Manager schema (`A`–`P`).
  - When a test fails and `FailedCount > 0`, `Allocator` likely updates or checks `RerunStatus` (`TRUE`/`FALSE`) to re-queue failed tests without re-running passed tests.
  - Because custom workbook write-back can corrupt open `.xlsx` streams if implemented incorrectly, exact mutation rules for `RerunStatus`, `Executionloop`, and `iterationcheck` remain `UNKNOWN` until the original `Allocator.java` source is inspected.

---

## 5. Unknown Fields & Potential Hidden Columns

1. **Missing `StartIteration` Check (`UNKNOWN`)**: Standard CRAFT places `StartIteration` immediately before `EndIteration` (between `IterationMode` and `EndIteration`). In Excel screenshots, column `G` could have been hidden or deleted by the Regen team. Original `Run Manager.xlsx` is required to confirm column letters.
2. **Columns Beyond `U` (`iterationcheck`) (`UNKNOWN`)**: Horizontal scrolling in Excel screenshots may conceal columns `V+`.
3. **Additional Tabs Beyond `Regen` (`UNKNOWN`)**: Original workbook may contain `Smoke`, `Sanity`, or template sheets.
4. **Custom Columns `Executionloop` and `iterationcheck` (`UNKNOWN`)**: Exact data types, trigger conditions, and whether Java reads or writes these cells require `Allocator.java` source verification.
