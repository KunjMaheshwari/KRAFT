# Deep Analysis of the DataSheet Workbook (`DataSheet/REGNALL.xlsx`)

## 1. Workbook Overview & Provenance

- **File Path (`VERIFIED`)**: `/Users/kunjmaheshwari/Desktop/KRAFT/DataSheet/REGNALL.xlsx` (6,950 bytes).
- **Workbook Provenance (`VERIFIED` / `OBSERVED`)**: Inspecting `docProps/core.xml` inside `REGNALL.xlsx` confirms the workspace file was generated via `openpyxl` (`2026-12-04T06:28:29Z`) as a clean-room reconstruction of the screenshot evidence. No Excel formulas (`<f>`), macros (`vbaProject.bin`), hidden sheets, or data-validation rules exist in the reconstructed `.xlsx` binary.
- **Workbook Naming Convention (`VERIFIED` / `INFERRED`)**:
  - The filename stem `REGNALL` matches the `TestScenario` column value (`REGNALL`) in `Run Manager.xlsx` (`Regen` sheet, cells `A2` and `A3`).
  - In CRAFT architecture, `DataSheet/<TestScenario>.xlsx` allows modular partitioning of test suites into separate scenario workbooks (`INFERRED` from CRAFT design + `TestScenario=REGNALL` match; note that starter `WorkbookRepository.java` currently hardcodes `DataSheet/REGNALL.xlsx` instead of resolving `<TestScenario>.xlsx` dynamically).
- **Worksheets Present (`VERIFIED` & `OBSERVED`)**:
  1. `General_Data` (`xl/worksheets/sheet1.xml`)
  2. `Business_Flow` (`xl/worksheets/sheet2.xml`)
  3. `Log` (`xl/worksheets/sheet3.xml`)

---

## 2. Worksheet 1: `General_Data`

### 2.1 Exact Headers & Cell Contents (`VERIFIED` in `REGNALL.xlsx`)

| Row | `A` (`TC_ID`) | `B` (`Iteration`) | `C` (`SubIteration`) | `D` (`URL`) | `E` (`LabwareURL`) | `F` (`Username`) | `G` (`Password`) |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **1 (Header)** | `TC_ID` | `Iteration` | `SubIteration` | `URL` | `LabwareURL` | `Username` | `Password` |
| **2** | `TC001_Regen_ EDMCS_Login` | `1` | `1` | `https://example.invalid` | *(empty)* | *(empty / REDACTED)* | *(empty / REDACTED)* |
| **3** | `TC002_Regen_ EDMCS_Versioncheck` | `1` | `1` | *(empty)* | *(empty)* | *(empty / REDACTED)* | *(empty / REDACTED)* |

> **Header Evidence Boundary (`OBSERVED` vs. `VERIFIED`)**:
> - `TC_ID`, `Iteration`, `SubIteration`, `URL`, `LabwareURL`, and `Username` (`A1:F1`) are explicitly documented as visible in the reference screenshots (`OBSERVED`).
> - `Password` (`G1`) is included in the workspace `REGNALL.xlsx` (`VERIFIED`), with credential values intentionally blanked/redacted per security rules.
> - **Additional Unseen Columns (`UNKNOWN`)**: Because Excel screenshots clip columns beyond the right viewport edge, additional application-specific columns (e.g., expected version string for `getVersion`, environment parameters, LabWare credentials, or test input fields in `H1+`) may exist in the original `REGNALL.xlsx`. Original workbook binary is required to confirm columns beyond `F`/`G`.

### 2.2 Structural & Data-Driven Mechanics

1. **Test-Case Identification (`VERIFIED`)**:
   - Column `TC_ID` uniquely links test-data rows in `General_Data` to `Run Manager.xlsx` (`TestCase` column) and `Business_Flow` (`TC_ID` column).
   - **Critical Naming Detail (`VERIFIED`)**: Both `TC001_Regen_ EDMCS_Login` and `TC002_Regen_ EDMCS_Versioncheck` contain a **literal space immediately after `Regen_`** across `Run Manager.xlsx`, `General_Data`, `Business_Flow`, and `Log`. Trimming leading/trailing whitespace preserves this internal space; normalizing internal spaces would break exact key matching.
2. **Iteration Representation (`OBSERVED` / `INFERRED`)**:
   - Column `Iteration` (`1`, `2`, ...) represents top-level data-driven repetitions of the entire test case business flow.
   - Controlled in tandem with `Run Manager.xlsx` columns `IterationMode` (`RUN_ALL_ITERATIONS`) and `EndIteration` (`1`) (`INFERRED` from CRAFT architecture; currently unimplemented in starter `RunManagerExecutor.java`, which overwrites duplicate `TC_ID` keys via `HashMap.put`).
3. **Sub-Iteration Representation (`OBSERVED` / `INFERRED`)**:
   - Column `SubIteration` (`1`, `2`, ...) supports nested/step-level data variations within a single `Iteration` (for instance, looping a specific keyword or sub-workflow over multiple line items while staying in `Iteration=1`).
   - Exact composite lookup key in original `CraftDataTable.java` is `(TC_ID, Iteration, SubIteration)` (`INFERRED` — standard Cognizant CRAFT `CraftDataTable` contract; requires `CraftDataTable.java` to make `VERIFIED`).
4. **Multi-Application URL Association (`OBSERVED` / `INFERRED`)**:
   - Presence of both `URL` (Oracle EDMCS — Enterprise Data Management Cloud Service, inferred from `EDMCS` in `TC_ID` and `closeVersionEDMCS` keyword) and `LabwareURL` (LabWare LIMS) demonstrates that a single end-to-end Regen scenario can span multiple enterprise web applications within one test script (`OBSERVED` headers; `INFERRED` cross-app workflow).
5. **Runtime Test Data Retrieval & Reference Resolution (`INFERRED`)**:
   - In CRAFT, business components call `dataTable.getData("General_Data", "<ColumnName>")` (and `putData` for runtime output storage).
   - Because `Global Settings.properties` defines `DataReferenceIdentifier=#`, any cell value starting with `#` (e.g., `#AdminUser`) instructs `CraftDataTable` to dereference that token against a common/shared data table (`Common_Testdata` or `Test Data/` external source) (`INFERRED` — requires `CraftDataTable.java` and `Test Data/` contents to verify).

---

## 3. Worksheet 2: `Business_Flow`

### 3.1 Exact Headers & Cell Contents (`VERIFIED` in `REGNALL.xlsx`)

| Row | `TC_ID` | `Keyword_1` | `Keyword_2` | `Keyword_3` | `Keyword_4` | `Keyword_5` | `Keyword_6` | `Keyword_7` | `Keyword_8`..`Keyword_10` |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **1** | `TC_ID` | `Keyword_1` | `Keyword_2` | `Keyword_3` | `Keyword_4` | `Keyword_5` | `Keyword_6` | `Keyword_7` | `Keyword_8`, `Keyword_9`, `Keyword_10` |
| **2** | `TC001_Regen_ EDMCS_Login` | `invokeApplicationRegen` | `verifyHomePageInfo` | *(blank)* | *(blank)* | *(blank)* | *(blank)* | *(blank)* | *(blank)* |
| **3** | `TC002_Regen_ EDMCS_Versioncheck` | `invokeApplicationRegen` | `verifyHomePageInfo` | `clickAbout` | `getVersion` | `closeVersionEDMCS` | `signoutClickUser` | `clickSignout` | *(blank)* |

### 3.2 Behavioral Analysis of `Business_Flow`

| Architectural Question | Finding | Classification | Supporting Evidence |
| :--- | :--- | :--- | :--- |
| **How does a test case map to its keyword sequence?** | `Run Manager.xlsx` `TestCase` matches `Business_Flow.TC_ID` (`A` column). | `VERIFIED` | Exact string match on `TC001_Regen_ EDMCS_Login` and `TC002_Regen_ EDMCS_Versioncheck` across sheets. |
| **Do keywords execute from left to right?** | **Yes** (`Keyword_1` -> `Keyword_2` -> ... -> `Keyword_N`). | `VERIFIED` | `TC002` sequence (`invokeApplicationRegen` -> `verifyHomePageInfo` -> `clickAbout` -> `getVersion` -> `closeVersionEDMCS` -> `signoutClickUser` -> `clickSignout`) forms a strict causal UI lifecycle that cannot execute in any other order. |
| **Are blank cells skipped?** | **Yes.** Trailing (and intermediate) empty `Keyword_i` cells are ignored without error. | `VERIFIED` | `TC001` leaves `Keyword_3..10` blank; `TC002` leaves `Keyword_8..10` blank; `RunManagerExecutor` skips null/blank cells. (Whether original CRAFT stops at first blank vs. continues past intermediate blanks is `INFERRED` as skip-blank until `Allocator`/driver source is inspected.) |
| **Can one test case contain multiple execution steps?** | **Yes.** Multiple business/UI workflow keywords are chained horizontally across `Keyword_1..Keyword_N`. | `VERIFIED` | `TC001` has 2 steps; `TC002` has 7 steps. Upper column limit beyond `Keyword_10` in original workbook is `UNKNOWN` (starter checks up to `Keyword_20`; standard CRAFT scans dynamically across all `Keyword_*` header columns). |
| **Can multiple rows belong to one test case?** | Starter `RunManagerExecutor.group()` supports multiple rows per `TC_ID`, **but** `REGNALL.xlsx` only shows 1 row per `TC_ID`. | `UNKNOWN` / `INFERRED` | In standard CRAFT, `Business_Flow` has 1 row per `TC_ID` and iterates that row per `Iteration`. Multi-row `TC_ID` support is a safe defensive extension unless original workbook shows otherwise. |
| **Do keywords map to methods in `Business Component`?** | Keywords are camelCase Java method identifiers (`invokeApplicationRegen`, `clickAbout`, `closeVersionEDMCS`) designed to resolve to reusable methods in `Business Component` classes (not raw Selenium `WebDriver` API calls). | `INFERRED` (Strong) | Method-style camelCase naming + CRAFT hybrid architecture + `Business Component` folder presence. Exact class-to-method resolution mechanism (reflection across component classes vs. `Main` class facade) requires `Business Component` & `Allocator` Java source to verify. |
| **Does `Keyword,SubIteration` comma syntax exist?** | Standard CRAFT supports `<Keyword>,<SubIterationNo>` (e.g., `createOrder,2`) inside `Keyword_i` cells, **but** none of the visible cells in `REGNALL.xlsx` use comma suffixes. | `UNKNOWN` | Not observed in visible `REGNALL.xlsx` rows; requires original Java parser source to confirm if supported. |

---

## 4. Worksheet 3: `Log`

### 4.1 Exact Headers & Cell Contents (`VERIFIED` in `REGNALL.xlsx`)

| Row | `A` (`TestCase_Name`) | `B` (`Keyword`) | `C` (`Description`) |
| :--- | :--- | :--- | :--- |
| **1 (Header)** | `TestCase_Name` | `Keyword` | `Description` |
| **2** | `TC001_Regen_ EDMCS_Login` | `invokeApplicationRegen` | `Launch browser and navigate to configured application URL` |
| **3** | `TC001_Regen_ EDMCS_Login` | `verifyHomePageInfo` | `Basic title availability check` |

*(Note: Notice that `Log` uses the header `TestCase_Name` in cell `A1`, whereas `General_Data` and `Business_Flow` use `TC_ID`! Preserve `TestCase_Name` verbatim.)*

### 4.2 Architectural Role of the `Log` Sheet (`OBSERVED` Structure, `INFERRED` Semantics)

Crucially, the `Log` worksheet contains **no runtime status (`PASS`/`FAIL`), no timestamps, no iteration numbers, no error messages, and no screenshot paths** (`VERIFIED`). Therefore, we **do not** assume it is the primary pass/fail execution report (which `Global Settings.properties` delegates to `HtmlReport=True`, `ExcelReport=False`, and `TestNGReportPath=test-output`).

Two plausible architectural roles exist in this Regen CRAFT customization:

1. **Hypothesis A — Static Keyword Step-Description Metadata Sheet (Read-Only at Runtime) (`INFERRED`)**:
   - Provides human-readable business descriptions for `(TestCase_Name, Keyword)` pairs so the HTML/Excel reporter or console logger can print meaningful functional step descriptions alongside each executed keyword.
2. **Hypothesis B — Custom Execution Trace / Audit Log Appended by `CraftDataTable` (`INFERRED`)**:
   - Note in `docs/REFERENCE_NOTES.md`: *"The Log sheet appears to use one row per executed keyword with a description."* Notice `TC001` has 2 rows in `Log` while `TC002` (which has unimplemented/pending keywords in the starter, or was not executed in the screenshot session) has 0 rows in `Log`. Business component methods may invoke a helper that writes `(TestCase_Name, Keyword, Description)` rows into `Log` during execution, OR rows were authored only for `TC001` in the starter replica.

> **Verification Requirement**: Inspecting `CraftDataTable.java` and `Business Component` source files is required to confirm whether `Log` is **read from**, **written to**, or **both** during test execution.

---

## 5. Unknown Workbook Behaviors Requiring Original `.xlsx` Binary

1. Additional columns to the right of `Username`/`Password` in `General_Data` (e.g., expected EDMCS version string, user roles, LabWare parameters).
2. Maximum `Keyword_N` column count in `Business_Flow` and whether additional test cases (`TC003+`) exist below Row 3.
3. Whether additional worksheets exist in the original `REGNALL.xlsx` (e.g., `Common_Testdata` or application-specific data sheets beyond `DefaultDatasheet=General_Data`).
4. Presence of Excel cell comments, named ranges, data validations (dropdown lists), or formulas.
5. Exact read vs. write lifecycle of the `Log` sheet.
