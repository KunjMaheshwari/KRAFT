# Phase 4 production-readiness audit

**Audit date:** 2026-12-05  
**Scope:** Current Phase 3 implementation before Phase 4 source changes. The checked-in workbooks/configuration were inspected read-only. The repository is Java 17/Maven with Selenium 4.27, Apache POI 5.3, SLF4J Simple 2.0.16, and JUnit 5.

## Evidence reviewed

- Read `docs/PHASE_3_AUDIT.md`, `docs/IMPLEMENTATION_STATUS.md`, `docs/KNOWN_LIMITATIONS.md`, `docs/CRAFT_ARCHITECTURE.md`, and `README.md`.
- Inspected all production Java packages and test inventories, with focused review of `Allocator`, settings, workbook readers, execution engine, Selenium runner/factory, reporting, integration interfaces, and data reference/log writers.
- Inspected `pom.xml`, `Global Settings.properties`, Run Manager `Regen` headers/rows, and `REGNALL.xlsx` sheet/header structure.
- Current Run Manager has the visible 21 columns, with `Execute=No` on its two rows. Datasheet sheets are `General_Data`, `Business_Flow`, and `Log`; the Log schema is `TestCase_Name`, `Keyword`, `Description`.
- Prior Phase 3 verification recorded 29 passing tests, including concurrent browser demo runs. Phase 4 verification will rerun the suite after fixes.

## Findings and priorities

### P0: Lifecycle and error boundaries

1. `WebDriverFactory.create` creates a browser before applying timeouts. If timeout configuration throws, the new session is not quit by the factory.
2. The parallel engine interrupts the pool on shutdown timeout, but has no active-session registry/cancellation hook. A WebDriver command that ignores interruption can outlive `execute()` and leave a browser process alive.
3. Worker results are normally isolated, but unexpected task failures are synthesized outside the worker and bypass configured retry/history handling.
4. `CraftDriver.close` is idempotent, but shutdown exceptions are only represented as an infrastructure step; no active task-level cleanup contract exists.

### P1: Workbook and execution semantics

1. `Business_Flow` currently accepts multiple rows for one `TC_ID` and concatenates all keyword cells. The observed layout is one row per case; duplicate rows can silently duplicate a workflow. This should fail with both Excel row numbers.
2. Dynamic `Keyword_N` validation does not reject duplicate numeric sequence numbers such as `Keyword_1` and `Keyword_01`, and integer overflow is not wrapped in a workbook-context error.
3. `RUN_RANGE_OF_ITERATIONS` applies an upper bound and has no source-backed start bound. Phase 4 preserves that existing inclusive upper-bound interpretation and now rejects blank `Iteration` values for this mode. This interpretation remains provisional pending original CRAFT documentation.
4. `TestInstance`, `RerunStatus`, `Executionloop`, `iterationcheck`, and `FailedCount` have no source-backed semantics. `RetryAttempts` is a separate bounded policy; no automatic behavior will be attached to these workbook fields.
5. `EndIteration`, `SeeTestPort`, and custom integer fields are syntactically parsed, but range/value constraints are limited. Validation should add only constraints that do not invent custom-column meanings.
6. Run Manager/datasheet input is formatted through POI `DataFormatter` and formula evaluation, which handles displayed dates and formulas, but formula evaluation errors and malformed business-flow rows need row/column diagnostics.
7. DataSheet Log persistence uses per-run copies and preserves the original workbook. The writer does not reject duplicate Log headers and its error path needs to remain visible in both test-case and keyword-level report totals.

### P1: Reporting and logging

1. HTML/Excel have run IDs, times, per-case/per-keyword results, traces, screenshots, browser/mode, and attempts. They do not expose explicit `Total test cases` or `Retried` counts; HTML and Excel should share these values and include the global execution environment.
2. `Skipped` currently counts skipped keyword steps, not skipped cases; this needs a clear label and a separate case count if a future selection path can skip whole cases.
3. SLF4J Simple handles application logs, but transitive Log4j2 API usage emits a missing-implementation fallback warning. Logs currently go to the console only, not a predictable file.
4. The fallback warning and test fixtures show errors in test output by design; logs must not include secret values or make those expected test errors look like production failures.

### P2: Remaining boundaries

1. No real EDMCS/LabWare locators or original CRAFT source were supplied; enterprise workflows and custom Run Manager semantics remain pending.
2. ALM/Jenkins/Jira are extension interfaces only. Mobile execution, proxy authentication, and Grid download retrieval remain out of scope without endpoints/credentials or design evidence.
3. `ReportsTheme` is accepted but not used to select styles; the report uses one fixed style.

## Safe Phase 4 decisions

- Keep custom Run Manager columns inert. Retain `RetryAttempts` as the sole explicit bounded retry control.
- Preserve the implementation's existing inclusive `EndIteration` upper-bound convention, do not invent a start field, and reject blank iteration values for that mode. Record the convention as provisional pending source evidence.
- Add local driver cleanup if timeout setup fails, and expose an attempt-runner cancellation contract so executor shutdown can request driver closure. Preserve the original worker exception and attach cleanup failures as suppressed/context details.
- Reject duplicate `Business_Flow` case rows and duplicate keyword numeric suffixes with workbook/sheet/Excel-row diagnostics.
- Add explicit summary fields to generated execution reports. Keep skipped keyword steps separate from final case results and include retry count/environment in both report formats.
- Route Log4j2 API messages through the existing SLF4J binding and configure a predictable `Files/craft.log` sink; avoid adding a second logging backend.
- Do not edit original reference workbooks or `Global Settings.properties`; all tests continue to use temporary copies.

## Audit conclusion

The architecture remains appropriate for the available evidence. The next safe improvements are driver cleanup on setup failure, executor cancellation, stricter workbook row/keyword validation, precise iteration checks, explicit retry/skip summary fields, and deterministic logging configuration. Original CRAFT-specific rerun fields and enterprise application workflows remain unresolved pending source evidence.
