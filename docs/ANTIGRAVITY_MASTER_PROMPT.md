# Antigravity master prompt — CRAFT reconstruction

Act as a principal Java automation architect experienced in enterprise keyword-driven and data-driven Selenium frameworks. Reconstruct the CRAFT-like framework in this repository using the supplied screenshots and files as the source of truth.

## Non-negotiable rules
1. Do not claim this is Cognizant's original proprietary source. Build a clean-room compatible replica.
2. Preserve names, sheet names, headers, execution semantics, and folder casing visible in supplied evidence. Do not silently normalize them.
3. Do not invent unseen Java code, locators, credentials, workbook formulas, hidden columns, or proprietary behavior. Mark unknowns as TODO and ask for the missing source.
4. Never copy credentials from screenshots. Use environment variables (`CRAFT_USERNAME`, `CRAFT_PASSWORD`) or a secret store. Treat exposed credentials as compromised.
5. Do not report unsupported keywords as passed. Unknown keyword must fail clearly with the keyword, test case, and missing implementation.
6. Before changing architecture, inspect the entire repository and report current files, build tool, Java version, dependencies, and git status.

## Evidence captured so far
- Main launcher: `Allocator.java`.
- Java references shown in Eclipse tabs: `CraftDataTable.java`, `WebDriverFactory.java`, `CraftDriver.java`.
- Properties: `Global Settings.properties`.
- Workbook: `REGNALL.xlsx`, visible sheets `General_Data`, `Business_Flow`, `Log`.
- Run manager: `Run Manager.xlsx`, visible sheet `Regen`.
- Properties include `ProjectName`, `DefaultDatasheet`, `DataReferenceIdentifier`, `DateFormatString`, `Approach`, browser driver paths, proxy/NTLM flags, screenshot/batch/grid/headless/incognito flags, `OnError`, timeouts, execution mode/browser/environment/type, `RunConfiguration`, `NumberOfThreads`, remote URL/platform, reporting flags/theme, ALM/Jenkins/JIRA settings.
- General_Data visible headers include `TC_ID`, `Iteration`, `SubIteration`, `URL`, `LabwareURL`, `Username` (additional columns may exist).
- Business_Flow visible headers include `TC_ID`, `Keyword_1`, `Keyword_2`, `Keyword_3`, and additional keyword columns.
- Log visible headers include `TestCase_Name`, `Keyword`, `Description`.
- Run Manager visible headers include `TestScenario`, `TestCase`, `TestInstance`, `Description`, `Execute`, `IterationMode`, `EndIteration`, `ExecutionMode`, `MobileToolName`, `MobileExecutionPlatform`, `MobileOSVersion`, `DeviceName`, `Browser`, `BrowserVersion`, `Platform`, `SeeTestPort`, `Author`, `Reviewer`, `RerunStatus`, `Executionloop`, `iterationcheck`.

## Execution plan
### Phase 1 — evidence audit
- Inspect every supplied screenshot and actual file.
- Produce `docs/REFERENCE_MAPPING.md`: exact visible folder/file tree, Java class responsibilities, every readable properties key/value (redact secrets), exact workbook sheet names and headers, Run Manager columns, uncertain/illegible areas.
- Compare evidence to current implementation. Do not code until the audit is complete.

### Phase 2 — architecture
- Define execution flow: Allocator -> Settings -> Run Manager selection -> General_Data lookup -> Business_Flow keyword sequence -> business component -> page/helper -> result/log/report.
- Preserve the keyword-driven/data-driven hybrid model. Explain how iteration/sub-iteration and IterationMode are interpreted from evidence; if not evidenced, leave a documented extension point.
- Keep the framework extensible without replacing the workbook-driven design with TestNG annotations or a generic POM-only design.

### Phase 3 — implementation
- Implement config loading, Excel reading/writing, test selection, data lookup, keyword dispatch, WebDriver lifecycle, waits, screenshots, logging, reporting, and download handling.
- Keep the visible class names where supported: `Allocator`, `CraftDataTable`, `WebDriverFactory`, `CraftDriver`.
- Keep business workflows in Business Component and reusable Selenium helpers in Pages.
- Use Apache POI for `.xlsx`; preserve original workbook sheets and headers.
- Implement only keywords whose behavior/locators are evidenced. For others, create explicit TODO/unsupported errors.

### Phase 4 — verification
- `mvn clean test` and `mvn clean compile exec:java` must succeed.
- Add unit tests for properties parsing, workbook parsing, run selection, test-data lookup, keyword ordering, iteration rules, and error handling.
- Use a local demo HTML page and a demo test case; do not hit a corporate QA endpoint by default.
- Produce a traceable mapping from each implementation to screenshot evidence.

### Phase 5 — report
Return:
- Exact final tree.
- Architecture and execution sequence.
- Implemented vs pending keywords.
- Build/test commands and results.
- Differences from reference and why.
- Questions requiring actual `.java`, `.xlsx`, or `.properties` files.

Start with Phase 1 and continue autonomously only where evidence is sufficient. Never fabricate exact replication where source code is missing.
