# Missing Reference Materials & Evidence Gaps

To progress from a clean-room structural replica to a behaviorally faithful reconstruction of the original Regen **CRAFT** implementation without guessing or fabricating business logic, the following reference materials are missing from `/Users/kunjmaheshwari/Desktop/KRAFT` and are prioritized below by architectural impact.

---

## Priority 1 — Critical Core Java Framework & Business Logic Sources

| # | Missing Artifact | Current Workspace State | Why It Is Required (What It Unlocks) |
| :--- | :--- | :--- | :--- |
| **1** | **Business Component Source Files (`Business Component/*.java`, including `Main.java` and EDMCS/LabWare workflow classes)** | Folder contains only `README.md` (`0` `.java` files). | Reveals exact package declarations, whether `Main.java` acts as a central keyword facade or keywords are distributed across component classes, and exact functional steps/assertions for `invokeApplicationRegen`, `verifyHomePageInfo`, `clickAbout`, `getVersion`, `closeVersionEDMCS`, `signoutClickUser`, and `clickSignout`. |
| **2** | **Pages / Helper Source Files (`Pages/*.java` and UI Object Repositories)** | Folder contains only `README.md` (`0` `.java` files). | Supplies the actual DOM locators (`By.id`, `By.xpath`, `By.cssSelector`), iframe/shadow-DOM switches, explicit wait conditions, and reusable Selenium helper signatures for Oracle EDMCS and LabWare pages. Without these, keywords beyond basic URL navigation cannot interact with the real application UI. |
| **3** | **Original `Allocator.java` (and `DriverScript.java` / `ParallelRunner.java` if separate)** | Minimal 28-line starter in `src/main/java/craft/Allocator.java`. | Confirms exact package hierarchy, how `NumberOfThreads` parallelizes runs, how `BatchExecution` behaves, how `FailedCount` interacts with `RerunStatus`, `Executionloop`, and `iterationcheck`, and how keywords in `Business_Flow` are reflectively resolved and invoked. |
| **4** | **Original `CraftDataTable.java`** | Completely absent (starter uses 40-line `WorkbookRepository.java`). | Confirms exact API signatures (`getData`, `putData`, `getCommonData`), how `(TC_ID, Iteration, SubIteration)` cursor state is maintained, how `DataReferenceIdentifier=#` resolves external/common data, and whether `CraftDataTable` reads from or writes to the `Log` sheet in `REGNALL.xlsx`. |
| **5** | **Original `CraftDriver.java`** | 11-line unused stub in `src/main/java/craft/driver/CraftDriver.java`. | Confirms exact wrapper methods exposed to `Business Component` and `Pages` (e.g., `getWebDriver()`, custom wait helpers, `Report` reference, screenshot triggers). |
| **6** | **Original `WebDriverFactory.java`** | 34-line basic starter in `src/main/java/craft/driver/WebDriverFactory.java`. | Confirms exact browser capability setup: local binary resolution (`ChromeDriverPath`, `GeckoDriverPath`, `edgeDriverPath`), `Files/` browser download directory configuration, `IncognitoMode`, `ProxyRequired`/`ProxyHost`/`ProxyPort`, NTLM handling, and `RemoteWebDriver` Grid initialization (`RemoteUrl`). |

---

## Priority 2 — Original Workbooks, Configuration & Build Files

| # | Missing Artifact | Current Workspace State | Why It Is Required (What It Unlocks) |
| :--- | :--- | :--- | :--- |
| **7** | **Original `DataSheet/REGNALL.xlsx` (or `REGNALL.xls`)** *(with real credentials scrubbed)* | Reconstructed via `openpyxl` with 3 sheets and visible columns only. | Reveals any columns past `Username`/`Password` in `General_Data` (e.g., expected version values, roles, LabWare data), full `Keyword_1..N` width and additional test cases (`TC003+`) in `Business_Flow`, full contents/formulas of `Log`, and any additional tabs (such as `Common_Testdata`). |
| **8** | **Original `Run Manager.xlsx`** | Reconstructed via `openpyxl` (`Regen` tab, columns `A`–`U`). | Confirms whether `StartIteration` was hidden between `IterationMode` (`F`) and `EndIteration` (`G`), whether columns exist beyond `U` (`iterationcheck`), whether dropdown data validations exist for `IterationMode`/`ExecutionMode`/`Browser`, and whether other suite sheets exist alongside `Regen`. |
| **9** | **Original `Global Settings.properties`** *(with passwords/tokens redacted)* | Reconstructed 80-line file with blanks and duplicate `JenkinsSharepath` on lines 78–79. | Clarifies partially legible paths/URLs noted in `docs/REFERENCE_NOTES.md`, resolves what line 79 (`JenkinsSharepath` duplicate) originally was, confirms `ALM_TestSetPath`/`ALM_TestSetName` structure, and checks if additional `JIRA_*` properties existed below line 80. |
| **10** | **Original `pom.xml` & IDE `.classpath` (if Eclipse-based)** | Reconstructed starter `pom.xml` (Java 17, Selenium 4.27, POI 5.3). | Confirms original Java target version, Selenium 3 vs. 4 version, TestNG presence, exact source folder mappings (`Business Component/` and `Pages/` as Maven `<resources>`/`build-helper` source roots vs. `src/main/java`), and reporting/ALM/Jira library dependencies. |

---

## Priority 3 — Supporting Reference Artifacts

| # | Missing Artifact | Current Workspace State | Why It Is Required (What It Unlocks) |
| :--- | :--- | :--- | :--- |
| **11** | **Raw Reference Screenshots (`.png` / `.jpg`)** | Not present in `/Users/kunjmaheshwari/Desktop/KRAFT` (only summarized in `docs/`). | Allows direct visual re-verification of Eclipse package explorer hierarchy, open editor tab package imports, exact Excel column letters, and scrolled `Global Settings.properties` lines. |
| **12** | **Existing Keyword-to-Method Mapping / Component Inventory** | Only 7 keyword names known from `REGNALL.xlsx` (`Business_Flow`). | Maps every business keyword to its owning class in `Business Component` and clarifies parameter/return conventions. |
| **13** | **Reporting Templates & Custom Theme Assets (`ReportsTheme=CUSTOM`)** | Absent. | Provides CSS/HTML templates if exact visual parity with Cognizant CRAFT's custom HTML report output is desired. |
| **14** | **Sample Non-Sensitive `Test Data/` & `Files/` Payloads** | Empty placeholder folders. | Clarifies file formats (CSV, XML, JSON, Excel, PDF) uploaded from `Test Data/` or validated inside `Files/`. |

---

## Safe Clean-Room Fallback Strategy (When Proprietary Sources Remain Unavailable)

If some or all original Cognizant/Regen `.java` sources cannot be shared:
1. Keep **strict fidelity** to all `OBSERVED` and `VERIFIED` workbook names, worksheet tabs, exact column headers (including internal spaces like `TC001_Regen_ EDMCS_Login` and casing like `edgeDriverPath` and `iterationcheck`), and property keys.
2. Implement well-documented, modular clean-room equivalents for `CraftDataTable`, `CraftDriver`, `WebDriverFactory`, `Allocator` (with multi-threading & `IterationMode` support), reflection-based `Business Component` dispatch, `Pages` base helpers, and HTML/Excel/screenshot reporting.
3. Keep unsupported or locator-missing application keywords failing fast with clear diagnostic messages rather than fabricating locators or reporting false passes.
