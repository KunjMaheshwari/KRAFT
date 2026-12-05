# Phase 5 enterprise integration audit

**Audit date:** 2026-12-05  
**Scope:** Existing KRAFT Phase 4 workspace before Phase 5 source changes. Reference workbooks and `Global Settings.properties` were inspected read-only.

## Evidence reviewed

- All production Java sources, tests, build configuration, `Business Component/`, `Pages/`, and `Test Data/` inventories.
- `docs/PHASE_3_AUDIT.md`, `docs/PHASE_4_PRODUCTION_READINESS_AUDIT.md`, `docs/PHASE_4_IMPLEMENTATION.md`, `docs/PHASE_4_TEST_RESULTS.md`, `docs/IMPLEMENTATION_STATUS.md`, plus integration, configuration, keyword, retry, architecture, and known-limitations documentation.
- `Global Settings.properties`, `Run Manager.xlsx` and `DataSheet/REGNALL.xlsx` read-only. Run Manager contains 21 visible columns and currently has `Execute=No` on both rows. The DataSheet contains `General_Data`, `Business_Flow`, and `Log`.
- Workspace-wide searches for `RerunStatus`, `Executionloop`, `iterationcheck`, `TestInstance`, `FailedCount`, Grid/download APIs, integration properties, and matching documentation. No original CRAFT Java source or independent vendor API contract was found.

## Gap classification

### 1. Implementable using existing evidence

- Preserve exact row identity in reports: execution ID, Run Manager source row, scenario, case, iteration/sub-iteration, attempts, timestamps, final status, browser/mode, and keyword sequence are available in current models. `TestInstance` is parsed but needs carrying through the audit record as opaque text, without assigning behavior.
- Verify and improve keyword extension diagnostics. `Main` has a controlled dispatcher and fails unknown names. Add tests at dispatch/data-reference boundaries; do not fabricate EDMCS/LabWare methods.
- Provide Jenkins CI configuration that uses Maven, environment-based settings, headless browser option, test result/report/artifact archival, and documented agent prerequisites.
- Grid session creation, browser/version/platform capabilities, per-attempt driver isolation, timeout setup, screenshots, and `quit()` are present in the current factory/runner. Add focused tests for configuration failures and URL/capability validation where possible.
- Integration enablement/failure isolation is implemented by `IntegrationCoordinator`; an HTTP transport can be shared if a concrete endpoint and payload contract are established.

### 2. Requires external credentials or infrastructure

- Selenium Grid session negotiation, parallel capacity, remote screenshot behavior, managed-download enablement, and retrieval of remote download artifacts require a reachable Grid with a compatible node and managed-download configuration. Current local tests cannot prove this.
- Live ALM, Jira, or Jenkins API publishing requires actual endpoint versions, project/test entity mapping, payload schemas, permissions, credentials, and non-production test tenants. Existing properties identify some server/credential concepts but do not define a safe result payload or authentication protocol.
- Integration HTTP retries and timeout policy can be implemented generically, but endpoint-specific retryability/idempotency and live response behavior remain unverified.

### 3. Requires original Cognizant CRAFT source material

- Exact semantics of `RerunStatus`, `Executionloop`, `iterationcheck`, `TestInstance`, and `FailedCount`, including interaction with `RetryAttempts` and `EndIteration`.
- Original reflection/keyword method mapping conventions and expected method signature/return semantics beyond the clean-room explicit dispatcher.
- Original ALM/Jenkins/Jira result schemas and connector behavior. Existing names and switches alone are insufficient evidence.

### 4. Requires real application locators or workflows

- EDMCS and LabWare business components, page objects, selectors, authentication flow, expected results, and application-specific screenshot/report behavior.
- The checked-in demo page supports only the `demo*` keywords and cannot establish real enterprise workflow correctness.

## Current implementation findings

- `WebDriverFactory` supports local Chrome/Firefox/Edge and remote `RemoteWebDriver`; Run Manager can override browser, version, platform, and execution mode. Remote URL comes from `RemoteUrl`; no separately configurable HTTP connect/read timeout was found. Selenium's managed downloads are not wired and local browser download preferences do not make files available on the client for Grid sessions.
- Browser attempts have unique artifact folders, create their own driver, capture screenshots via Selenium, and close through `CraftDriver`. Phase 4 adds active driver cancellation on engine shutdown. Grid-specific session lifecycle and remote screenshot/download behavior remain unverified.
- `AlmIntegration`, `JenkinsIntegration`, and `JiraIntegration` are named extension interfaces only. `IntegrationCoordinator` gates by existing switches and isolates adapter errors. No HTTP client, auth abstraction, payload mapping, or live adapter exists.
- Framework output is execution-ID scoped. Current report models include case/iteration/attempt/step and browser/mode; `TestInstance` and sub-iteration are not currently represented in iteration report rows. Run Manager row ID is present. Per-test data stays out of reports by default.
- `Main` is a controlled switch-based keyword registry. Unknown keywords fail explicitly. Page helpers are demo-specific. External `#key` references resolve via configured properties provider and unresolved values fail closed.
- `Global Settings.properties` and both workbooks are reference inputs; do not edit them absent an explicit requirement.

## Safe implementation priorities

1. Create a Jenkins pipeline and setup guide with no committed credentials, explicit agent prerequisites, test result and artifact archival, and a configurable headless mode.
2. Strengthen audit rows to carry opaque `TestInstance` and `SubIteration` metadata while retaining backward-compatible record constructors where practical; test parallel report isolation and unique IDs.
3. Add deterministic tests for remote URL/capability composition without contacting an external Grid, and test failed connection reporting where connection attempts can be safely bounded.
4. Verify Selenium 4.27's browser/CDP surface against installed Chrome 158. Add a DevTools artifact only if code uses CDP and the exact artifact/browser protocol is supported; do not silence a diagnostic by adding an incompatible module.
5. Add integration client implementations only when existing configuration establishes the target API and payload contract. Until then maintain explicit `NOT_CONFIGURED`/isolated-failure behavior and document required contracts rather than sending fabricated requests.

## Conclusion

KRAFT has an appropriate Excel-driven base and some Grid plumbing, but Phase 5 cannot honestly claim enterprise integration readiness yet. CI configuration, audit metadata, local protocol/configuration tests, and extension diagnostics are actionable. Live Grid/download validation, vendor adapters, original CRAFT behavior, and EDMCS/LabWare workflows remain gated on infrastructure, authoritative source contracts, or real application references.
