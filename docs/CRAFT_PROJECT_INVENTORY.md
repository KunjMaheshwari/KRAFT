# CRAFT Project Inventory & Repository Audit

## 1. Audit Context & Evidence Baseline

This inventory documents the exact state of `/Users/kunjmaheshwari/Desktop/KRAFT` during Phase 1 (Architecture Discovery & Reverse Engineering).

- **Repository Nature (`VERIFIED`)**: As explicitly stated in `README.md` and `docs/REFERENCE_NOTES.md`, the current workspace is a **reconstructed clean-room starter (`com.replica.craft:craft-framework-replica:1.0.0`)** built from prior screenshot evidence—**not** Cognizant's original proprietary source drop.
- **Raw Screenshot Availability (`VERIFIED`)**: No raw image files (`.png`, `.jpg`, `.jpeg`, `.pdf`) exist inside `/Users/kunjmaheshwari/Desktop/KRAFT`. Screenshot-derived evidence is preserved via `Global Settings.properties`, `DataSheet/REGNALL.xlsx`, `Run Manager.xlsx`, `README.md`, `docs/REFERENCE_NOTES.md`, and `docs/ANTIGRAVITY_MASTER_PROMPT.md`.
- **Version Control Status (`VERIFIED`)**: `.gitignore` is present, but `.git/` is not initialized (`fatal: not a git repository`).

### Evidence Classification Legend
- **VERIFIED**: Directly confirmed by inspecting files, source code, or Excel XML in the current workspace.
- **OBSERVED**: Documented as directly visible in the reference screenshots (`docs/REFERENCE_NOTES.md`, `docs/ANTIGRAVITY_MASTER_PROMPT.md`, and reconstructed workbook/property schemas).
- **INFERRED**: Plausible architectural conclusion grounded in Cognizant CRAFT design conventions and cross-file references, pending original source confirmation.
- **UNKNOWN**: Insufficient evidence in workspace or screenshot notes; original files required.

---

## 2. Complete Workspace Folder Tree (`VERIFIED`)

```text
KRAFT/
├── .gitignore                                         (80 bytes)
├── Global Settings.properties                         (1,763 bytes)
├── README.md                                          (2,715 bytes)
├── Run Manager.xlsx                                   (5,755 bytes)
├── pom.xml                                            (1,784 bytes)
├── BrowserDrivers/
│   └── README.md                                      (100 bytes)
├── Business Component/
│   └── README.md                                      (133 bytes)
├── DataSheet/
│   └── REGNALL.xlsx                                   (6,950 bytes)
├── Files/
│   └── .gitkeep                                       (0 bytes)
├── Pages/
│   └── README.md                                      (106 bytes)
├── Test Data/
│   └── README.md                                      (79 bytes)
├── docs/
│   ├── ANTIGRAVITY_MASTER_PROMPT.md                   (5,048 bytes)
│   ├── REFERENCE_NOTES.md                             (974 bytes)
│   ├── CRAFT_PROJECT_INVENTORY.md                     (Created in Phase 1 audit)
│   ├── GLOBAL_SETTINGS_ANALYSIS.md                    (Created in Phase 1 audit)
│   ├── DATASHEET_ANALYSIS.md                          (Created in Phase 1 audit)
│   ├── RUN_MANAGER_ANALYSIS.md                        (Created in Phase 1 audit)
│   ├── CRAFT_ARCHITECTURE.md                          (Created in Phase 1 audit)
│   └── MISSING_REFERENCE_MATERIAL.md                  (Created in Phase 1 audit)
├── src/
│   └── main/
│       └── java/
│           └── craft/
│               ├── Allocator.java                     (1,045 bytes)
│               ├── config/
│               │   └── Settings.java                  (1,048 bytes)
│               ├── data/
│               │   └── WorkbookRepository.java        (1,963 bytes)
│               ├── driver/
│               │   ├── CraftDriver.java               (431 bytes)
│               │   └── WebDriverFactory.java          (1,473 bytes)
│               └── execution/
│                   ├── KeywordExecutor.java           (1,872 bytes)
│                   └── RunManagerExecutor.java        (3,656 bytes)
└── target/
    ├── classes/
    │   └── craft/                                     (7 compiled .class files)
    └── test-classes/                                  (Empty)
```

---

## 3. Complete File & Folder Inventory

| File / Folder | Purpose | Current Status | Dependencies | Reference Available |
| :--- | :--- | :--- | :--- | :--- |
| `.gitignore` | Excludes build output (`target/`, `test-output/`), runtime artifacts (`Files/*`, `*.log`), and secrets (`.env`). | Present (`VERIFIED`); Git repo not initialized. | Git | Starter config (`VERIFIED`) |
| `pom.xml` | Maven build configuration (`Java 17`, Selenium `4.27.0`, Apache POI `5.3.0`, SLF4J `2.0.16`, JUnit `5.11.3`). | Starter replica (`VERIFIED`); original CRAFT `pom.xml` not present. | JDK 17+, Maven | Reconstructed; original `pom.xml` `UNKNOWN` |
| `README.md` | Explains starter scope, run instructions, workbook structure, and credential externalization. | Present (`VERIFIED`). | None | Starter documentation (`VERIFIED`) |
| `Global Settings.properties` | Master framework key-value configuration (general, browser, proxy, NTLM, execution, grid, reporting, ALM/Jenkins/Jira). | Reconstructed starter (`VERIFIED`, 80 lines, 54 unique keys + 1 duplicate `JenkinsSharepath`); secrets blanked. | Read by `craft.config.Settings` | Screenshot-derived (`OBSERVED`); raw file missing |
| `Run Manager.xlsx` | Master execution-control workbook (`Regen` sheet, 21 columns, 2 sample rows with `Execute=No`). | Reconstructed via `openpyxl` (`VERIFIED`). | Read by `WorkbookRepository` / `RunManagerExecutor` | Screenshot-derived (`OBSERVED`); raw `.xlsx` missing |
| `DataSheet/` | Directory holding scenario/module test-data and keyword-flow Excel workbooks. | Present (`VERIFIED`). | Apache POI | Folder name `OBSERVED` |
| `DataSheet/REGNALL.xlsx` | Scenario datasheet containing `General_Data`, `Business_Flow`, and `Log` sheets. | Reconstructed via `openpyxl` (`VERIFIED`). | Read by `WorkbookRepository` / `RunManagerExecutor` | Screenshot-derived (`OBSERVED`); raw `.xlsx` missing |
| `BrowserDrivers/` | Local directory for WebDriver binaries (`chromedriver`, `geckodriver`, `msedgedriver`, etc.). | Placeholder only (`BrowserDrivers/README.md`); no binaries present (`VERIFIED`). | Referenced in `Global Settings.properties` | Folder & property paths `OBSERVED` |
| `Business Component/` | Top-level CRAFT folder intended for business workflow classes (including `Main` / domain keyword methods). | Placeholder only (`Business Component/README.md`); **0 Java files** (`VERIFIED`). | Should depend on `CraftDriver`, `CraftDataTable`, `Pages` | Folder name `OBSERVED`; Java sources missing |
| `Pages/` | Top-level CRAFT folder intended for page objects / reusable Selenium UI helper classes. | Placeholder only (`Pages/README.md`); **0 Java files** (`VERIFIED`). | Should depend on `CraftDriver`, Selenium WebDriver | Folder name `OBSERVED`; Java sources missing |
| `Test Data/` | Directory for externalized supplementary test data payloads (CSV/JSON/XML/uploads). | Placeholder only (`Test Data/README.md`); empty (`VERIFIED`). | Consumed by business components (`INFERRED`) | Folder name `OBSERVED` |
| `Files/` | Runtime staging/output directory for browser downloads and execution-generated files (`Files/.gitkeep`). | Empty placeholder (`VERIFIED`). | Browser download prefs / file verification helpers (`INFERRED`) | Folder name `OBSERVED` |
| `docs/REFERENCE_NOTES.md` | Summarizes screenshot extraction notes and uncaptured reference elements. | Present (`VERIFIED`). | None | Screenshot audit summary |
| `docs/ANTIGRAVITY_MASTER_PROMPT.md` | Captures reconstruction constraints and screenshot evidence summary. | Present (`VERIFIED`). | None | Reconstruction specification |
| `src/main/java/craft/Allocator.java` | Main CLI entry point (`public static void main`) launching framework execution. | Minimal starter (`VERIFIED`, 28 lines); lacks batch/thread/rerun orchestration. | `Settings`, `WorkbookRepository`, `WebDriverFactory`, `RunManagerExecutor`, SLF4J | Class name `OBSERVED` in Eclipse tab; original code missing |
| `src/main/java/craft/config/Settings.java` | Typed wrapper around `java.util.Properties` for `Global Settings.properties`. | Minimal starter (`VERIFIED`, 27 lines). | `java.util.Properties` | Starter class (`VERIFIED`); original CRAFT uses `Settings.java` / `FrameworkParameters` (`INFERRED`) |
| `src/main/java/craft/data/WorkbookRepository.java` | Reads `.xlsx` sheets into `List<Map<String,String>>` via Apache POI `WorkbookFactory`. | Minimal read-only starter (`VERIFIED`, 40 lines); replaces `CraftDataTable` temporarily. | Apache POI (`poi-ooxml`) | Starter substitute; original uses `CraftDataTable.java` (`OBSERVED`) |
| `src/main/java/craft/driver/CraftDriver.java` | Wrapper around Selenium `WebDriver` (`AutoCloseable`). | Stub (`VERIFIED`, 11 lines); **currently unused** by `RunManagerExecutor` and `KeywordExecutor`. | `org.openqa.selenium.WebDriver` | Class name `OBSERVED` in Eclipse tab; original code missing |
| `src/main/java/craft/driver/WebDriverFactory.java` | Instantiates `ChromeDriver`, `FirefoxDriver`, or `EdgeDriver` with basic timeouts. | Partial starter (`VERIFIED`, 34 lines); ignores Grid, proxy, incognito, driver paths, and per-row Run Manager overrides. | `Settings`, Selenium WebDriver | Class name `OBSERVED` in Eclipse tab; original code missing |
| `src/main/java/craft/execution/RunManagerExecutor.java` | Reads `Run Manager.xlsx` and `REGNALL.xlsx`, filters `Execute=Yes`, and runs `Keyword_1..20`. | Partial starter (`VERIFIED`, 68 lines); hardcodes `REGNALL.xlsx`, ignores iterations, threads, `TestScenario`, per-row `Browser`/`ExecutionMode`, and reporting. | `Settings`, `WorkbookRepository`, `WebDriverFactory`, `KeywordExecutor`, SLF4J | Starter orchestration; original uses CRAFT `DriverScript` / `Allocator` (`INFERRED`) |
| `src/main/java/craft/execution/KeywordExecutor.java` | Dispatches keyword strings to Java logic. | Stub (`VERIFIED`, 37 lines); `switch` with 2 demo keywords (`invokeApplicationRegen`, `verifyHomePageInfo`), fails clearly on others. | `Settings`, `WebDriver`, SLF4J | Starter substitute for CRAFT reflection-based component invoker (`INFERRED`) |
| `target/` | Compiled Maven bytecode output (`target/classes/craft/...`). | Compiled (`VERIFIED`). | Maven compiler | Build output |

---

## 4. Reconstructed Original Folder Hierarchy vs. Current Starter Layout

### 4.1 Original Project Structure (`OBSERVED` & `INFERRED`)
Based on top-level workspace folders, `Global Settings.properties` paths, workbook references, and Eclipse tab names documented in `docs/ANTIGRAVITY_MASTER_PROMPT.md`:

```text
<Project_Root>/
├── Allocator.java (or under source folder mapped in Eclipse/Maven)   [OBSERVED class name; exact source root UNKNOWN]
├── Business Component/                                               [OBSERVED folder]
│   └── Main.java (and/or module workflow classes)                    [INFERRED / prompt-referenced]
├── Pages/                                                            [OBSERVED folder]
│   └── <Application Page & Selenium Helper Classes>.java             [INFERRED / prompt-referenced]
├── BrowserDrivers/                                                   [OBSERVED in DriverPath properties]
│   ├── chromedriver(.exe)
│   ├── geckodriver(.exe)
│   └── msedgedriver(.exe)
├── DataSheet/                                                        [OBSERVED folder]
│   └── REGNALL.xlsx (or .xls)                                        [OBSERVED workbook: General_Data, Business_Flow, Log]
├── Test Data/                                                        [OBSERVED folder]
├── Files/                                                            [OBSERVED folder for downloads/artifacts]
├── Results/ or test-output/                                          [OBSERVED via TestNGReportPath=test-output; CRAFT Results/ INFERRED]
├── Global Settings.properties                                        [OBSERVED file]
├── Run Manager.xlsx                                                  [OBSERVED file: Regen sheet]
└── pom.xml                                                           [OBSERVED build descriptor]
```

> **Architectural Note on Non-Standard Source Layout (`VERIFIED` / `INFERRED`)**:
> Classic Cognizant CRAFT projects created in Eclipse frequently use non-Maven root source folders (such as `Business Component`, `Pages`, `Allocator` or `supportlibraries` configured in Eclipse `.classpath` or Maven `build-helper-maven-plugin` / custom `<sourceDirectory>`), whereas the current starter keeps empty `Business Component/` and `Pages/` compatibility directories at root while placing `.java` files in `src/main/java/craft/...`. Even `Business Component/README.md` and `Pages/README.md` reference `src/main/java/craft/business` and `src/main/java/craft/pages`, neither of which has been created yet (`VERIFIED`).

---

## 5. Missing Files & Incomplete Components (`VERIFIED` Audit Gaps)

1. **`CraftDataTable.java` (`MISSING` — `OBSERVED` in Eclipse tabs)**:
   - Completely absent from `src/main/java/`. `WorkbookRepository.java` only reads flat string maps and cannot write to sheets, resolve `#` data references (`DataReferenceIdentifier=#`), or scope lookups by `(TC_ID, Iteration, SubIteration)`.
2. **Business Component Classes & `Main` Class (`MISSING`)**:
   - `Business Component/` contains only a 1-line `README.md`. `src/main/java/craft/business/` does not exist.
   - Five of the seven keywords in `REGNALL.xlsx` (`clickAbout`, `getVersion`, `closeVersionEDMCS`, `signoutClickUser`, `clickSignout`) have zero implementation, and the remaining two (`invokeApplicationRegen`, `verifyHomePageInfo`) are placeholder stubs inside `KeywordExecutor.java`.
3. **Pages / Selenium Helper Classes (`MISSING`)**:
   - `Pages/` contains only a 1-line `README.md`. `src/main/java/craft/pages/` does not exist. No `By` locators, page models, explicit wait wrappers, or modal/menu helpers exist.
4. **Original `Allocator.java` & Parallel/Batch Engine (`INCOMPLETE`)**:
   - Starter `Allocator.java` delegates to a single-threaded loop. `NumberOfThreads`, `BatchExecution`, `FailedCount`, `RerunStatus`, and `Executionloop` are completely unimplemented.
5. **`CraftDriver.java` & `WebDriverFactory.java` (`INCOMPLETE`)**:
   - `CraftDriver.java` is an unused 11-line wrapper. `WebDriverFactory.java` ignores `ChromeDriverPath`/`GeckoDriverPath`/`edgeDriverPath`, `GridExecution`/`RemoteUrl`, `IncognitoMode`, `Proxy*`, NTLM settings, and Run Manager per-row `Browser`/`BrowserVersion`/`Platform`/`ExecutionMode`.
6. **Reporting, Screenshot & ALM/Jenkins/Jira Modules (`MISSING`)**:
   - None of `HtmlReport`, `ExcelReport`, `TestNGReportPath`, `TakeScreenshotFailedStep`, `TakeScreenshotPassedStep`, `DesktopScreenshot`, `ConsolidateScreenshotsInWordDoc`, `ConsolidateScreenshotsInPDF`, `ReportsTheme`, `ALM_*`, `Jenkins*`, or `isUploadtoJIRA` are wired in Java code.
7. **Automated Unit Tests (`MISSING`)**:
   - `junit-jupiter` is declared in `pom.xml`, but `src/test/java` does not exist.

---

## 6. Dependency Overview (`VERIFIED` from `pom.xml`)

| GroupId | ArtifactId | Version | Scope | Role in Framework |
| :--- | :--- | :--- | :--- | :--- |
| `org.seleniumhq.selenium` | `selenium-java` | `4.27.0` | `compile` | Browser automation (`WebDriver`, `ChromeDriver`, `FirefoxDriver`, `EdgeDriver`, `RemoteWebDriver`). |
| `org.apache.poi` | `poi-ooxml` | `5.3.0` | `compile` | Reading/writing `.xlsx` workbooks (`Run Manager.xlsx`, `DataSheet/REGNALL.xlsx`). |
| `org.slf4j` | `slf4j-simple` | `2.0.16` | `compile` | Console execution logging. |
| `org.junit.jupiter` | `junit-jupiter` | `5.11.3` | `test` | Unit test runner (no tests authored yet). |

> **Original Dependency Uncertainties (`UNKNOWN`)**:
> Because the original `pom.xml` is not present, it is `UNKNOWN` whether the original project targeted Java 8/11 vs. Java 17, Selenium 3.x vs. 4.x (note legacy properties `PhantomJSPath`, `InternetExplorerDriverPath`, and `RemoteUrl=http://localhost:4444/wd/hub`, which strongly indicate a **Selenium 3.x / legacy Grid 3** origin — `INFERRED`), TestNG (`TestNGReportPath=test-output`), ExtentReports / custom CRAFT HTML/Excel reporters, Apache POI `poi` (for `.xls` HSSF support), Jacob/REST clients for HP ALM, or Atlassian Jira REST libraries.
