# Phase 2 Implementation — Configuration, Run Manager & DataSheet Foundation

## 1. Phase 2 Scope & Architectural Philosophy

Phase 2 establishes the clean-room foundational orchestration and Excel data-resolution layer of **CRAFT (Cognizant Reusable Automation Framework for Test)** without starting browser sessions, dispatching application keywords, or inventing unverified iteration/retry/parallel behavior.

### Implemented Pipeline (`VERIFIED` in Codebase)

```text
Allocator.main()
   │
   ▼
Settings (loads & validates Global Settings.properties + env overrides)
   │
   ▼
RunManagerExecutor
   ├──► RunManagerReader (reads Run Manager.xlsx :: sheet [RunConfiguration="Regen"])
   │       └──► List<RunManagerEntry> (filters Execute = Yes, preserves 1-based Excel row numbers)
   │
   └──► CraftDataTable (opens DataSheet/<TestScenario>.xlsx or .xls read-only)
           ├──► General_Data Records (scoped by TC_ID + DataReferenceResolver hook)
           ├──► Business_Flow Keywords (dynamic Keyword_1 .. Keyword_N sorted numerically)
           └──► Log Records (read-only access to TestCase_Name, Keyword, Description)
```

---

## 2. Classes Created & Modified

### 2.1 Classes Created (`10` Main Classes + `4` Test Classes)

| Class | Package | Responsibility |
| :--- | :--- | :--- |
| `ConfigurationException` | `craft.config` | Reports missing/unreadable `.properties` files, invalid typed values, and aggregated mandatory/conditional validation errors. |
| `CraftDataTable` | `craft.data` | Central Apache POI reader/resolver for `.xlsx` and `.xls` scenario workbooks (`General_Data`, `Business_Flow`, `Log`). |
| `DataTableException` | `craft.data` | Domain exception for missing workbooks/sheets/headers/test cases and malformed datasheet structures. |
| `DataReferenceResolver` | `craft.data` | Functional strategy interface for resolving `DataReferenceIdentifier` (`#`) tokens without hardcoding unverified syntax. |
| `PendingDataReferenceResolver` | `craft.data` | Default fail-explicit resolver passing literals untouched and throwing `UnresolvedDataReferenceException` on `#` references until original syntax is confirmed. |
| `UnresolvedDataReferenceException` | `craft.data` | Specific `DataTableException` subclass identifying unresolved `#` reference tokens and their workbook/sheet/column context. |
| `GeneralDataRecord` | `craft.data` | Immutable POI-independent record for `General_Data` rows with 1-based Excel row number, exact `TC_ID`, `Iteration`, `SubIteration`, dynamic values map, and credential redaction in `toString()`. |
| `LogRecord` | `craft.data` | Immutable POI-independent record for `Log` sheet rows (`TestCase_Name`, `Keyword`, `Description`). |
| `RunManagerEntry` | `craft.execution.model` | Immutable POI-independent domain model representing all 21 visible `Run Manager.xlsx` columns (`A`–`U`) plus 1-based Excel row number. |
| `ResolvedTestCaseData` | `craft.execution.model` | Immutable Phase 2 orchestration output linking a selected `RunManagerEntry` to its `GeneralDataRecord` list, ordered `Business_Flow` keywords, and `LogRecord` list. |
| `RunManagerException` | `craft.execution` | Domain exception citing workbook, worksheet, 1-based Excel row number, and offending column/value for Run Manager errors. |
| `RunManagerReader` | `craft.execution` | Dynamic-header Apache POI reader converting `Run Manager.xlsx` rows into validated `RunManagerEntry` instances and filtering `Execute = Yes`. |
| `SettingsTest`, `CraftDataTableTest`, `RunManagerReaderTest`, `OrchestrationIntegrationTest` | `craft.*` (test) | 19 automated JUnit 5 tests covering configuration, Excel parsing, Run Manager selection, and end-to-end orchestration. |

### 2.2 Classes Modified (`4` Main Classes)

| Class | Summary of Modifications |
| :--- | :--- |
| `craft.config.Settings` | Expanded into a full configuration manager with `String`/`Integer`/`Long`/`Boolean` typed accessors, 12 categorized record views, environment-variable credential overrides, credential redaction, and mandatory/conditional `validate()`. |
| `craft.data.WorkbookRepository` | Converted into a `@Deprecated` 15-line compatibility adapter delegating to `CraftDataTable` so zero duplicate Apache POI parsing code exists. |
| `craft.execution.RunManagerExecutor` | Re-architected around constructor-injected `Settings`, `RunManagerReader`, and `CraftDataTable` (`DataReferenceResolver`), resolving `DataSheet/<TestScenario>.xlsx` (`.xls` fallback) without launching browsers or running keywords. |
| `craft.Allocator` | Updated `main()` to load & validate `Settings` and invoke Phase 2 `RunManagerExecutor` orchestration cleanly. |

### 2.3 Classes Intentionally Left Untouched in Phase 2 (`VERIFIED`)
- `craft.driver.CraftDriver`
- `craft.driver.WebDriverFactory`
- `craft.execution.KeywordExecutor`
- Root files & workbooks: `Global Settings.properties`, `Run Manager.xlsx`, `DataSheet/REGNALL.xlsx`, `pom.xml`, and all original compatibility folders (`BrowserDrivers/`, `Business Component/`, `DataSheet/`, `Files/`, `Pages/`, `Test Data/`).

---

## 3. Configuration Behavior (`craft.config.Settings`)

1. **Key & Case Preservation (`VERIFIED`)**: All 58 property entries in `Global Settings.properties` (including lowercase `edgeDriverPath`, `Executed_By`, `isUploadtoALM`, `isUploadtoJIRA`) are accessed by their exact original names.
2. **Typed Accessors**:
   - `getString(key, default)` / `getOptionalString(key)` / `get(key, fallback)`
   - `getInt(key, default)` / `getOptionalInt(key)` (throws `ConfigurationException` on malformed integer)
   - `getLong(key, default)` / `getOptionalLong(key)` (throws `ConfigurationException` on malformed long)
   - `getBoolean(key, default)` / `getOptionalBoolean(key)` (parses `True`/`False` case-insensitively; throws `ConfigurationException` on invalid tokens such as `Yes` or `1`)
3. **12 Categorized Views**:
   - `general()`, `frameworkApproach()`, `browser()`, `proxy()`, `authentication()`, `execution()`, `allocator()`, `remoteGrid()`, `reporting()`, `alm()`, `jenkins()`, `jira()`.
4. **Security & Environment Overrides**:
   - `Username` ← `CRAFT_USERNAME`
   - `Password` ← `CRAFT_PASSWORD`
   - `Domain` ← `CRAFT_DOMAIN`
   - `ALM_UserId` ← `CRAFT_ALM_USER_ID` / `ALM_USERID`
   - `ALM_UserPassword` ← `CRAFT_ALM_USER_PASSWORD` / `ALM_USERPASSWORD`
   - Passwords and user IDs are redacted (`[REDACTED]`) in `AuthenticationSettings.toString()`, `AlmSettings.toString()`, error messages, and logs.
5. **Pre-Execution Validation (`validate()`)**:
   - Enforces mandatory settings: `ProjectName`, `DefaultDatasheet`, `Approach`, `DefaultBrowser`, `DefaultExecutionMode`, `ObjectSyncTimeout` (> 0), `PageLoadTimeout` (> 0), and `RunConfiguration`.
   - Enforces conditional settings (`ProxyHost`/`ProxyPort`, NTLM `Username`/`Password`, `RemoteUrl`, `ALM_*`) **only** when their corresponding master flag (`ProxyRequired`, `ProxyAuthenticationRequired`, `GridExecution`, `isUploadtoALM`) is `True`.

---

## 4. Discrepancies Reconciled Against Starter Implementation

1. **Hardcoded `REGNALL.xlsx` Removed**: Starter `WorkbookRepository` hardcoded `DataSheet/REGNALL.xlsx`. Phase 2 resolves `DataSheet/<TestScenario>.xlsx` (with `.xls` fallback) dynamically from `RunManagerEntry.testScenario()`.
2. **Identifier Normalization Prevented**: Starter trimmed every cell indiscriminately; `CraftDataTable` preserves exact cell formatting and internal whitespace (such as `TC001_Regen_ EDMCS_Login`).
3. **Multi-Iteration Overwrite Eliminated**: Starter `RunManagerExecutor` indexed `General_Data` into a `Map<String, Map<String,String>>` by `TC_ID`, silently overwriting multi-iteration rows. `CraftDataTable` preserves all matching `GeneralDataRecord` rows and provides composite `(TC_ID, Iteration, SubIteration)` lookup.
4. **Hardcoded `Keyword_1..20` Loop Replaced**: `CraftDataTable` dynamically discovers any number of `Keyword_<N>` headers in `Business_Flow` and sorts numerically by `<N>`.

---

## 5. Known Limitations & Remaining Assumptions Requiring Original Sources

- **Browser Execution & Keyword Dispatch Deferred**: Per Phase 2 boundaries, `Allocator` and `RunManagerExecutor` perform selection and data resolution only.
- **Iteration & Retry Rules Deferred (`INFERRED` / `UNKNOWN`)**: `IterationMode` (`RUN_ALL_ITERATIONS`), `EndIteration`, `FailedCount`, `RerunStatus`, `Executionloop`, and `iterationcheck` are captured losslessly on `RunManagerEntry` without speculative runtime looping or workbook mutation.
- **`DataReferenceIdentifier` (`#`) Target Schema (`UNKNOWN`)**: Because visible cells in `REGNALL.xlsx` contain no `#` tokens, `PendingDataReferenceResolver` fails explicitly on `#`-prefixed values until original `Common_Testdata` / `CraftDataTable.java` syntax is confirmed.
- **`Log` Sheet Runtime Role (`INFERRED` / `UNKNOWN`)**: Read-only support is implemented; write-back is intentionally withheld until original behavior is confirmed.
