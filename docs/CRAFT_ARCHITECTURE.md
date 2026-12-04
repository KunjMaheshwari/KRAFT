# CRAFT Framework Technical Architecture

## 1. Architectural Overview

**CRAFT (Cognizant Reusable Automation Framework for Test)**—specifically the **Regen** enterprise customization analyzed in this repository—is a **Hybrid (Keyword-Driven + Data-Driven) Excel-Orchestrated Test Automation Framework** built on Java, Selenium WebDriver, and Apache POI.

### Core Architectural Tenets (`OBSERVED` & `INFERRED`)
1. **Zero Hardcoded Test Scripts in TestNG/JUnit Annotations**: Test suite selection, browser/platform targeting, iteration bounds, test input data, and business workflow step ordering are all externalized into Excel workbooks (`Run Manager.xlsx` and `DataSheet/<TestScenario>.xlsx`).
2. **Strict Layered Separation of Concerns**:
   - **Orchestration & Execution Layer**: `Allocator`, Run Manager reader, and Keyword/Iteration Driver engine.
   - **Data Access Layer**: `CraftDataTable` providing `(TC_ID, Iteration, SubIteration)` scoped read/write access and `#` reference resolution over Apache POI.
   - **Driver & Infrastructure Layer**: `WebDriverFactory` and `CraftDriver` managing local/Grid/proxy/browser lifecycles and synchronization settings from `Global Settings.properties`.
   - **Business Component Layer (`Business Component/`)**: Reusable domain/application workflow methods (e.g., `invokeApplicationRegen`, `clickAbout`, `getVersion`, `closeVersionEDMCS`, `signoutClickUser`, `clickSignout`) invoked dynamically by keyword name.
   - **Page / UI Helper Layer (`Pages/`)**: Encapsulated element locators (`By`), explicit waits, and granular Selenium interactions isolated from business workflow sequences.
   - **Reporting & ALM/CI Integration Layer**: Step-level HTML/Excel reporting, automated pass/fail screenshots (Word/PDF consolidation), and optional post-run publishing to HP ALM, Jenkins shares, and Jira.

---

## 2. Java Component Responsibility & Dependency Map

### 2.1 Comparison: Original CRAFT Reference vs. Current Starter Replica

| Component | Original CRAFT Role (`OBSERVED` / `INFERRED`) | Current Workspace Status (`VERIFIED`) | Required Source to Confirm Exact API |
| :--- | :--- | :--- | :--- |
| **`Allocator.java`** (`OBSERVED` in Eclipse tab) | Main entry point (`main`). Loads `Global Settings.properties`, reads `Run Manager.xlsx` (`RunConfiguration` tab), builds runnable test instances, manages `ExecutorService` thread pool (`NumberOfThreads`), handles `BatchExecution` & `FailedCount`/`RerunStatus` retries, and triggers summary reports + ALM/Jira uploads. | `src/main/java/craft/Allocator.java` (28 lines): Loads `Settings`, creates `WorkbookRepository` & `WebDriverFactory`, calls `RunManagerExecutor.execute()` synchronously on 1 thread. | Original `Allocator.java` (and `DriverScript.java` / `ParallelRunner.java` if split). |
| **`Settings.java`** (`VERIFIED` in starter; CRAFT standard `Settings`) | Singleton/loader parsing `Global Settings.properties` and exposing configuration properties across engine, driver factory, and reporters. | `src/main/java/craft/config/Settings.java` (27 lines): Basic `Properties` reader (`get`, `getInt`, `getBoolean`). | Original `Settings.java` / `FrameworkParameters.java`. |
| **`CraftDataTable.java`** (`OBSERVED` in Eclipse tab) | Stateful Apache POI wrapper scoped to current `(TestCase, Iteration, SubIteration)`. Implements `getData(sheet, field)`, `putData(sheet, field, value)`, `#` indirect reference lookup (`DataReferenceIdentifier`), and `Log` sheet interaction. | **MISSING** in workspace. Temporarily substituted by stateless read-only `craft.data.WorkbookRepository` (40 lines), which overwrites multi-iteration rows when indexed by `TC_ID`. | Original `CraftDataTable.java`. |
| **`WebDriverFactory.java`** (`OBSERVED` in Eclipse tab) | Creates configured `WebDriver` / `RemoteWebDriver` instances honoring per-row `Run Manager` settings (`Browser`, `BrowserVersion`, `Platform`, `ExecutionMode`) and `Global Settings.properties` (`*DriverPath`, `Headless`, `IncognitoMode`, `Proxy*`, NTLM, `RemoteUrl`, timeouts, `Files/` download directory). | `src/main/java/craft/driver/WebDriverFactory.java` (34 lines): Supports local Chrome/Firefox/Edge using only `DefaultBrowser`, `Headless`, `ObjectSyncTimeout`, and `PageLoadTimeout`. | Original `WebDriverFactory.java`. |
| **`CraftDriver.java`** (`OBSERVED` in Eclipse tab) | Framework wrapper around Selenium `WebDriver` passed into Business Components and Pages. Exposes `WebDriver` operations, wait utilities (`ObjectSyncTimeout`), and step-reporting/screenshot hooks. | `src/main/java/craft/driver/CraftDriver.java` (11 lines): Minimal `AutoCloseable` holder; **not currently instantiated or used anywhere** in starter execution flow. | Original `CraftDriver.java`. |
| **Execution / Keyword Engine** (`RunManagerExecutor`, `KeywordExecutor` in starter; `DriverScript` in CRAFT) | Iterates selected test instances, resolves `IterationMode` / `EndIteration`, reads `Business_Flow` (`Keyword_1..N`), resolves keywords via Reflection against Business Component classes, handles `OnError` policy (`NEXT_ITERATION`, etc.), and ensures driver cleanup. | `RunManagerExecutor.java` (68 lines) + `KeywordExecutor.java` (37 lines): Single-iteration sequential loop with hardcoded 2-case `switch`; throws `UnsupportedOperationException` on remaining 5 visible keywords. | Original `DriverScript.java` / `Allocator.java`. |
| **Business Component (`Main` & Workflow Classes)** (`OBSERVED` folder `Business Component/`) | Houses reusable domain methods matching `Business_Flow` keyword names (`invokeApplicationRegen`, `verifyHomePageInfo`, `clickAbout`, `getVersion`, `closeVersionEDMCS`, `signoutClickUser`, `clickSignout`). Orchestrates `Pages` calls and `CraftDataTable` reads/assertions. | **MISSING** (`Business Component/` contains only `README.md`; `src/main/java/craft/business` does not exist). | Original `Business Component/*.java` (including `Main.java` / EDMCS component classes). |
| **Pages / Helper Classes** (`OBSERVED` folder `Pages/`) | Encapsulates page-specific UI locators (`By`), reusable element interactions, modal handling, and synchronization helpers (e.g., EDMCS Login Page, Home Page, About Dialog, User Menu). | **MISSING** (`Pages/` contains only `README.md`; `src/main/java/craft/pages` does not exist). | Original `Pages/*.java`. |
| **Reporting & Integrations** (`INFERRED` from `Global Settings.properties`) | Generates themed HTML (`ReportsTheme=CUSTOM`), Excel, TestNG (`test-output`), and Word/PDF consolidated screenshot reports; optionally uploads results to HP ALM, Jenkins share, and Jira. | **MISSING** (SLF4J console logging only). | Original reporting package (`com.cognizant.framework.Report` or custom Regen reporter). |

### 2.2 Answering Core Java Architecture Questions

| Responsibility | Responsible Component | Evidence Classification |
| :--- | :--- | :--- |
| **Initializes the framework** | `Allocator.java` (loads `Global Settings.properties` via `Settings`) | `VERIFIED` (starter) & `OBSERVED` (reference) |
| **Reads Excel data** | `CraftDataTable.java` in original CRAFT (`OBSERVED`); `WorkbookRepository.java` in starter (`VERIFIED`) | `OBSERVED` / `VERIFIED` |
| **Initializes the browser** | `WebDriverFactory.java` | `VERIFIED` (starter) & `OBSERVED` (reference) |
| **Manages the active WebDriver** | `CraftDriver.java` (intended wrapper, `OBSERVED`); currently held directly by `RunManagerExecutor` in starter (`VERIFIED`) | `OBSERVED` / `VERIFIED` |
| **Resolves keywords** | `DriverScript` / Reflection dispatcher in original CRAFT (`INFERRED`); `KeywordExecutor.java` in starter (`VERIFIED`) | `INFERRED` / `VERIFIED` |
| **Invokes business methods** | Keyword Dispatcher -> `Business Component` (`Main` / domain workflow classes) | `INFERRED` (architecture) |
| **Performs page-level Selenium operations** | `Pages` helper classes utilizing `CraftDriver` / `WebDriver` | `INFERRED` (architecture) |

### 2.3 Component Dependency Diagram (Reconstructed Target CRAFT Architecture)

```mermaid
flowchart TD
    Alloc["Allocator.java<br/>(Entry Point & Batch/Thread Controller)"]
    Cfg["Settings.java<br/>(Global Settings.properties)"]
    RM[("Run Manager.xlsx<br/>Sheet: Regen")]
    Exec["DriverScript / RunManagerExecutor<br/>(Iteration & Keyword Orchestrator)"]
    DT["CraftDataTable.java<br/>(Scoped Excel Reader/Writer & '#' Resolver)"]
    DS[("DataSheet/&lt;TestScenario&gt;.xlsx<br/>General_Data | Business_Flow | Log")]
    WDF["WebDriverFactory.java<br/>(Browser, Grid, Proxy, Driver Binary Init)"]
    CD["CraftDriver.java<br/>(Managed WebDriver + Sync + Step Hooks)"]
    BC["Business Component / Main & Domain Classes<br/>(Keyword Methods: invokeApplicationRegen, clickAbout...)"]
    PG["Pages / Helper Classes<br/>(Page Locators, Explicit Waits, UI Actions)"]
    SWD["Selenium WebDriver<br/>(Chrome / Firefox / Edge / RemoteWebDriver)"]
    RPT["Reporting & Integrations<br/>(HTML, Excel, Screenshots, Word/PDF, ALM, Jira)"]

    Alloc --> Cfg
    Alloc --> RM
    Alloc --> Exec
    Exec --> DT
    DT <--> DS
    Exec --> WDF
    WDF --> Cfg
    WDF --> SWD
    Exec --> CD
    CD --> SWD
    Exec -->|"Reflective / Mapped Keyword Call"| BC
    BC --> DT
    BC --> CD
    BC --> PG
    PG --> CD
    Exec --> RPT
    BC --> RPT
    CD --> RPT
```

---

## 3. End-to-End Execution Flow Reconstruction & Verification

### 3.1 Technical Execution-Flow Diagram

```mermaid
flowchart TD
    A["1. Allocator.java (main)"] -->| VERIFIED / OBSERVED | B["2. Global Settings.properties<br/>(Load RunConfiguration=Regen, Timeouts, Browser, Flags)"]
    B -->| VERIFIED / OBSERVED | C["3. Run Manager.xlsx (Sheet: Regen)<br/>(Scan rows where Execute == Yes)"]
    C -->| VERIFIED / INFERRED | D["4. Selected Test Instances<br/>(Capture TestScenario, TestCase, TestInstance,<br/>IterationMode, EndIteration, ExecutionMode, Browser, Platform)"]
    D -->| INFERRED: &lt;TestScenario&gt;.xlsx<br/>VERIFIED: REGNALL.xlsx | E["5. DataSheet / General_Data<br/>(Resolve Iterations &amp; Test Data for TC_ID,<br/>Iteration, SubIteration + '#' References)"]
    E -->| VERIFIED | F["6. DataSheet / Business_Flow<br/>(Fetch ordered Keyword_1 .. Keyword_N for TC_ID;<br/>skip blank cells left-to-right)"]
    F -->| INFERRED: Reflection/Registry<br/>VERIFIED: Starter Switch | G["7. Keyword Resolution<br/>(Map keyword string + optional SubIteration)"]
    G -->| INFERRED | H["8. Business Component (Main / Module Classes)<br/>(Execute domain workflow method using CraftDataTable + CraftDriver)"]
    H -->| INFERRED | I["9. Pages / Helper Classes<br/>(Locate elements, synchronize via ObjectSyncTimeout, interact)"]
    I -->| VERIFIED / OBSERVED | J["10. Selenium WebDriver<br/>(Drive local browser or Grid RemoteWebDriver)"]
    J -->| VERIFIED / OBSERVED | K["11. Application Execution<br/>(EDMCS / LabWare Web UI &amp; Files/ Downloads)"]
    K -->| OBSERVED Settings /<br/>INFERRED Implementation | L["12. Logging &amp; Reporting<br/>(Step Pass/Fail Screenshots, HTML/Excel/TestNG Reports,<br/>DataSheet Log tab, Word/PDF Consolidation, ALM/Jenkins/Jira)"]
    L -->|"OnError=NEXT_ITERATION<br/>Loop Next Iteration / Test Instance"| E
```

### 3.2 Step-by-Step Hypothesis Verification Matrix

| Flow Transition | Verification Status | Audit Findings |
| :--- | :--- | :--- |
| `Allocator.java` -> `Global Settings.properties` | `VERIFIED` & `OBSERVED` | Confirmed in `Allocator.java` line 20 and standard CRAFT bootstrap. |
| `Global Settings.properties` -> `Run Manager.xlsx` | `VERIFIED` & `OBSERVED` | `RunConfiguration=Regen` selects worksheet `Regen` in `Run Manager.xlsx`. |
| `Run Manager.xlsx` -> Selected Test Cases | `VERIFIED` & `OBSERVED` | Filtered via `Execute=Yes`; `TestScenario=REGNALL` links to `DataSheet/REGNALL.xlsx`. |
| Selected Test Cases -> `DataSheet / General_Data` | `VERIFIED` (join) / `INFERRED` (iterations) | `TestCase` joins `General_Data.TC_ID`. Multi-iteration scoping via `(TC_ID, Iteration, SubIteration)` and `IterationMode` is `INFERRED` (not yet implemented in starter). |
| `General_Data` -> `DataSheet / Business_Flow` | `VERIFIED` | Actually resolved in parallel per test case: `Business_Flow` defines *which* keywords run (`Keyword_1..N`), while `General_Data` supplies *data parameters* during each keyword's execution inside an iteration loop. |
| `Business_Flow` -> Keyword Resolution -> `Business Component` | `INFERRED` | Strongly supported by camelCase keyword names (`invokeApplicationRegen`, `clickAbout`, `closeVersionEDMCS`) and `Business Component/` directory, but original `Business Component` Java files are missing. |
| `Business Component` -> `Pages / Helper Classes` -> `Selenium WebDriver` | `INFERRED` | Supported by `Pages/` directory and `CraftDriver.java` / `WebDriverFactory.java` Eclipse tab references; page classes are currently missing. |
| Execution -> Logging and Reporting | `OBSERVED` (config) / `INFERRED` (engine) | Extensive reporting keys in `Global Settings.properties` + `Log` sheet in `REGNALL.xlsx` confirm rich reporting; Java reporter implementation is currently missing. |

---

## 4. Keyword-Driven & Data-Driven Hybrid Design

1. **Keyword-Driven Design (`VERIFIED` + `INFERRED`)**:
   - Keywords in `Business_Flow` (`invokeApplicationRegen`, `verifyHomePageInfo`, `clickAbout`, `getVersion`, `closeVersionEDMCS`, `signoutClickUser`, `clickSignout`) represent **reusable business-level operations**, NOT low-level Selenium actions (`click`, `sendKeys`, `xpath`).
   - A single keyword (e.g., `invokeApplicationRegen` or `signoutClickUser`) may read multiple fields from `General_Data`, interact with multiple locators across `Pages`, wait for page transitions, and log multiple verification steps.
   - Unsupported/unimplemented keywords MUST fail explicitly (`UnsupportedOperationException` / step `FAIL`) and never silently pass.

2. **Data-Driven Design (`VERIFIED` + `INFERRED`)**:
   - Decouples workflow structure (`Business_Flow`) from test inputs (`General_Data` and `Test Data/`).
   - Supports two-level looping (`Iteration` and `SubIteration`) controlled by `Run Manager.xlsx` (`IterationMode`, `EndIteration`).
   - Supports indirect shared-data tokens via `DataReferenceIdentifier=#`.
   - Protects credentials by resolving empty/externalized `Username` and `Password` fields from environment variables or a secret store rather than storing plaintext passwords in `.xlsx` or `.properties`.

---

## 5. Configuration & Reporting Architecture

### 5.1 Configuration Precedence (`INFERRED` from Dual Configuration Sources)
When both `Run Manager.xlsx` and `Global Settings.properties` specify execution attributes, standard CRAFT applies row-over-global precedence:
1. **System Properties / Environment Variables** (highest priority: `craft.home`, `CRAFT_USERNAME`, `CRAFT_PASSWORD`, CI overrides).
2. **`Run Manager.xlsx` Row Overrides** (`ExecutionMode`, `Browser`, `BrowserVersion`, `Platform`, mobile capabilities).
3. **`Global Settings.properties` Defaults** (`DefaultExecutionMode`, `DefaultBrowser`, `DefaultPlatform`, timeouts, proxy, reporting flags).

### 5.2 Reporting & Artifact Outputs (`OBSERVED` from Properties & `.gitignore`)
- **HTML & Excel Reports**: Controlled by `HtmlReport=True`, `ExcelReport=False`, `ReportsTheme=CUSTOM`, `IncludeTestDataInReport=False`, and `LogLevel=4`.
- **TestNG-Compatible Output**: Written to `TestNGReportPath=test-output` (also listed in `.gitignore`).
- **Step Screenshots**: Controlled by `TakeScreenshotFailedStep=True`, `TakeScreenshotPassedStep=True`, and `DesktopScreenshot=False`, with optional bundling via `ConsolidateScreenshotsInWordDoc=False` and `ConsolidateScreenshotsInPDF=False`.
- **Downloaded & Generated Runtime Files**: Stored in `Files/` (excluded via `Files/*` in `.gitignore`).
- **Enterprise ALM / CI Hooks**: Controlled by `isUploadtoALM=False`, `JenkinsEmailTrigger=False`, `JenkinsSharepath`, and `isUploadtoJIRA=False`.
