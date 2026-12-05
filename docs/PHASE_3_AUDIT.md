# Phase 3 technical audit

**Audit date:** 2026-12-05  
**Scope:** Existing repository state before Phase 3 source changes. The project is a Java 17 Maven application using Selenium 4.27, Apache POI 5.3, SLF4J, and JUnit 5. The working tree already contained uncommitted Phase 2 implementation changes; they were preserved.

## Evidence reviewed

- `README.md`, `docs/CRAFT_ARCHITECTURE.md`, `docs/IMPLEMENTATION_STATUS.md`, `docs/KNOWN_LIMITATIONS.md`, and the other existing Markdown files under `docs/`.
- Every Java source and test file under `src/main/java` and `src/test/java`.
- `pom.xml` and `Global Settings.properties`.
- `Run Manager.xlsx` (`Regen`, 21 visible headers) and `DataSheet/REGNALL.xlsx` (`General_Data`, `Business_Flow`, `Log`). Workbook values were inspected read-only.
- Existing unit, orchestration, and browser E2E tests. The prior test suite had 20 tests; its browser test covered three demo scenarios.

## Findings

### Execution and concurrency

1. `Allocator` resolved and executed selected cases serially. `NumberOfThreads` was parsed and validated but never used.
2. The engine's mutable step list and counters were invocation-local, which is safe for a single invocation but unsuitable for sharing among concurrent workers. Parallel work therefore needs worker-local results and a single aggregation/report stage.
3. Each selected data iteration created a driver, but the engine also called `quit()` in a `finally` after `CraftDriver.close()`, causing redundant cleanup. `CraftDriver` itself was not thread-local; this is fine when constructed per task, but no guard prevents accidental cross-task reuse.
4. Browser download output used one shared `Files/` directory. Concurrent downloads with the same filename could overwrite each other. Selenium driver path system properties are JVM-global; competing threads could race if configurations differ.
5. No executor lifecycle, cancellation, timeout, or worker exception aggregation existed.

### Retry and Run Manager semantics

1. `FailedCount` was configuration data only. There was no bounded retry mechanism or initial-versus-retry result history.
2. `RerunStatus`, `Executionloop`, and `iterationcheck` were parsed from the workbook but had no behavior. Available evidence does not define their semantics, so those columns must remain inert.
3. `OnError=NEXT_ITERATION` and `CONTINUE` affected keyword progression, but there was no per-case retry policy. Iteration selection supported the three documented names; range inclusivity remained an explicit local assumption.
4. `TestInstance` was preserved but not interpreted. This will remain so absent authoritative semantics.

### Data references and workbook logging

1. `DataReferenceResolver` was injectable and `PendingDataReferenceResolver` failed closed. No built-in provider resolved references from `Test Data/` or a shared data source.
2. Resolver behavior was tested with an ad hoc map lambda, but no reusable provider contract or documented syntax existed.
3. `CraftDataTable` loaded workbook snapshots read-only and `Log` access was read-only. Execution never wrote the `Log` sheet.
4. Multiple tests sharing a workbook would be unsafe to update in-place. Any write-back must use a serialized persistence service or isolated workbook copies with atomic replacement; worker code must not write the shared reference workbook.
5. The actual Log schema is exactly `TestCase_Name`, `Keyword`, `Description`; extra columns should not be introduced.

### Reporting and integrations

1. Reports were written to fixed filenames under the configured output folder, overwriting previous runs.
2. HTML reported summary and keyword statuses but omitted execution IDs, browser/mode metadata, retries, screenshot links, and full failure stack traces. Screenshot files were saved without report links.
3. Excel output had only `Summary` and `Details` sheets, with no scenario grouping or failure-specific worksheet.
4. HTML and Excel writing occurred synchronously after execution, but there was no unique run directory to isolate parallel or repeated runs.
5. ALM, Jenkins, and Jira configuration views existed without adapter interfaces. No external integration was claimed as implemented.

### Error handling and security

1. Keyword exceptions were caught and summarized, but full cause/context was not retained in reports. Browser startup errors were counted at test-case level without a keyword step record.
2. The engine caught `Throwable`, which also catches VM-level errors that should generally propagate. Error handling needs a consistent execution exception carrying test, keyword, and Run Manager row context while allowing fatal JVM errors to escape.
3. Duplicate driver cleanup could obscure the original exception if `quit()` threw. Cleanup errors must be attached/logged without masking the execution failure.
4. `Settings` masks known sensitive fields and validates conditional integrations. Reports currently omit test data, which is safer; future report enrichment must retain that property.
5. `Global Settings.properties` contains no active credentials. The workbook files were read-only and were not edited.

## Phase 3 implementation decisions

- Parallelism will use `NumberOfThreads` with one independent driver/context per iteration task. Worker results will be immutable and aggregated by the caller; no workers will write workbooks or reports.
- Retry will be a separate configured attempt policy with a finite limit and retained attempt history. The existing `RerunStatus`, `Executionloop`, and `iterationcheck` columns remain uninterpreted.
- Reference syntax will be documented as `#<key>` and resolved only when the entire trimmed cell value begins with the configured identifier. A provider chain will support in-memory/external test data without rewriting literals.
- DataSheet Log updates will be opt-in and serialized through one persistence boundary. The original workspace workbook will never be modified by tests; tests will use copied fixtures.
- Reports will use a unique execution directory, immutable run results, and escaped HTML. Full traces will be included with secrets scrubbed from messages and stack frames.
- Enterprise integration interfaces will be no-op when disabled. No live ALM/Jenkins/Jira adapter will be represented as complete without an endpoint implementation and verification.

## Audit conclusion

The existing Phase 2 architecture is a sound base for hardening and should be extended rather than replaced. Parallel execution, retry, provider-backed references, isolated Log persistence, run-unique reporting, and integration interfaces are the key gaps. The real enterprise application's behavior and original custom-column semantics remain unavailable and will not be fabricated.
