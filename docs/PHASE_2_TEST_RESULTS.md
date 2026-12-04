# Phase 2 Build, Automated Test & Integrity Verification Results

## 1. Build & Execution Summary

| Command | Exit Code | Result | Details |
| :--- | :--- | :--- | :--- |
| `mvn clean compile` | `0` | **BUILD SUCCESS** | Compiled 19 main Java source files (`--release 17`) cleanly with zero warnings/errors. |
| `mvn test` | `0` | **BUILD SUCCESS** | Executed **19 JUnit 5 tests** across 4 test suites: **19 passed, 0 failed, 0 errors, 0 skipped**. |
| `mvn exec:java` | `0` | **BUILD SUCCESS** | Executed `craft.Allocator.main()`, validated `Global Settings.properties`, read `Run Manager.xlsx` (`Regen`), reported 0 selected rows (`Execute=No`), and exited cleanly without starting any browser. |

---

## 2. JUnit 5 Test Suite Breakdown (`19` Tests Total)

### 2.1 `craft.config.SettingsTest` (`7` Tests — Passed)
1. `loadsAndValidatesWorkspaceGlobalSettings` — Loads root `Global Settings.properties`, validates mandatory fields, and verifies all 12 categorized configuration views including exact key casing (`edgeDriverPath`, `Executed_By`, `isUploadtoALM`, `isUploadtoJIRA`).
2. `throwsMeaningfulErrorWhenPropertiesFileMissing` — Verifies `ConfigurationException` message and missing path when file does not exist.
3. `handlesMissingOptionalPropertiesGracefully` — Verifies fallback defaults and `Optional.empty()` accessors for `String`, `Integer`, `Long`, and `Boolean` when optional integrations are disabled.
4. `rejectsInvalidIntegerAndLongValues` — Verifies `ConfigurationException` on malformed integer and long property strings.
5. `parsesValidBooleansAndRejectsInvalidBooleanStrings` — Verifies case-insensitive `True`/`False` parsing and rejection of invalid boolean tokens (e.g., `Yes`).
6. `supportsEnvironmentVariableOverridesAndRedactsSecrets` — Verifies `CRAFT_USERNAME`, `CRAFT_PASSWORD`, `CRAFT_DOMAIN`, `CRAFT_ALM_USER_ID`, and `CRAFT_ALM_USER_PASSWORD` override file properties and confirms `[REDACTED]` masking in `toString()`.
7. `validatesMandatoryPropertiesAndConditionalIntegrations` — Verifies aggregated validation failures for blank mandatory fields, non-positive timeouts, and enabled `ProxyRequired=True` / `isUploadtoALM=True` missing sub-properties.

### 2.2 `craft.data.CraftDataTableTest` (`5` Tests — Passed)
1. `readsReferenceRegnallWorkbookWithoutModifyingFile` — Verifies worksheet discovery (`General_Data`, `Business_Flow`, `Log`), exact `TC_ID` whitespace preservation (`TC001_Regen_ EDMCS_Login`), 2-keyword and 7-keyword sequence extraction, `Log` sheet reading, and **byte-for-byte identity** of `REGNALL.xlsx` before and after reading.
2. `discoversAndSortsDynamicKeywordColumnsBeyondTenEvenWhenShuffled` — Verifies shuffled headers (`Keyword_12`, `Keyword_2`, `Keyword_10`, `Keyword_1`, `Keyword_3`) sort numerically (`1, 2, 3, 10, 12`) rather than lexicographically and skip blank cells.
3. `supportsIterationAndSubIterationCompositeLookupAndLegacyXls` — Verifies legacy `.xls` (`HSSFWorkbook`) loading, `.xls` scenario path fallback, composite `(TC_ID, Iteration, SubIteration)` lookup across multiple iterations/sub-iterations, missing-iteration error handling, and credential redaction in `GeneralDataRecord.toString()`.
4. `handlesMissingWorkbookWorksheetAndTestCaseExplicitly` — Verifies `DataTableException` for missing workbooks, missing worksheets, and missing `TC_ID` rows in `Business_Flow`.
5. `enforcesExplicitDataReferenceResolutionBehavior` — Verifies `PendingDataReferenceResolver` throws `UnresolvedDataReferenceException` on `#CommonEnvUrl` while custom `DataReferenceResolver` implementations resolve tokens cleanly.

### 2.3 `craft.execution.RunManagerReaderTest` (`4` Tests — Passed)
1. `readsReferenceRunManagerWithoutModifyingFile` — Verifies all 21 columns of `Run Manager.xlsx` (`Regen`), `Execute=No` exclusion, blank optional fields remaining `Optional.empty()`, and **byte-for-byte file preservation**.
2. `selectsExecuteYesExcludesNoAndPreservesSourceExcelRowNumbers` — Verifies dynamic shuffled header mapping, `Execute=Yes`/`YES` inclusion, `Execute=No` exclusion, and preservation of 1-based Excel row numbers (`2`, `3`, `5`) across blank spacer rows.
3. `rejectsInvalidExecuteValueWithExcelRowNumber` — Verifies `Execute=True` throws `RunManagerException` citing `Excel row 2`.
4. `rejectsMissingMandatoryFieldsAndMissingWorksheet` — Verifies `RunManagerException` when `TestCase` is blank or requested worksheet tab does not exist.

### 2.4 `craft.execution.OrchestrationIntegrationTest` (`3` Tests — Passed)
1. `executesCleanlyAgainstDefaultWorkspaceWhenAllRowsAreExecuteNo` — Verifies full pipeline against unmodified workspace returns empty selection without launching WebDriver.
2. `connectsSettingsRunManagerAndCraftDataTableEndToEnd` — Uses `@TempDir` copy with `Execute=Yes` enabled on both rows to verify end-to-end resolution of `RunManagerEntry` -> `GeneralDataRecord` -> ordered `Business_Flow` keywords -> `LogRecord` entries.
3. `failsActionablyWhenSelectedTestCaseMissingFromBusinessFlow` — Verifies fail-fast `DataTableException` when a selected Run Manager `TestCase` is absent from `Business_Flow`.

---

## 3. Reference Artifact Integrity Check (`SHA-256` Verified Unchanged)

| File | SHA-256 Checksum (Before & After Phase 2) | Status |
| :--- | :--- | :--- |
| `Global Settings.properties` | `6ec46bfe6cb1da76bbcc22d603db0b764a6a4633da0a52895844ad620c85c1d4` | **UNCHANGED (`VERIFIED`)** |
| `Run Manager.xlsx` | `4066075336b5243c625fe6bd90c46251adace9eaadc6d877f3085af36ba45f76` | **UNCHANGED (`VERIFIED`)** |
| `DataSheet/REGNALL.xlsx` | `cc10675add8d113934ef089611b70843a103f6f51e0afdffcf8d7a6ec98e8280` | **UNCHANGED (`VERIFIED`)** |
| `pom.xml` | `9a6e2e486450a3cb1d711848851c6db6187e4c3cae7d67786957228a2d212def` | **UNCHANGED (`VERIFIED`)** |
