# CRAFT Framework Replica — starter

This is a **reconstructed starter**, not Cognizant's proprietary source code. The screenshots support the configuration keys and workbook sheet/column patterns documented below; original Java implementations, selectors, hidden workbook columns, formulas, and complete execution semantics were not supplied.

## Structure

- `src/main/java/craft/Allocator.java` — main entry point.
- `craft/config` — reads `Global Settings.properties`.
- `craft/data` — Apache POI workbook reader.
- `craft/driver` — `WebDriverFactory` and `CraftDriver`.
- `craft/execution` — Run Manager selection and keyword dispatch.
- `Business Component/`, `Pages/` — compatibility folders for the requested visible project layout; Java source packages are kept under Maven's standard source tree.
- `DataSheet/REGNALL.xlsx` — recreated workbook with `General_Data`, `Business_Flow`, and `Log`.
- `Run Manager.xlsx` — recreated run-selection workbook.
- `Test Data/`, `Files/`, `BrowserDrivers/` — external data, downloads, and optional local drivers.

## Run

Requires JDK 17+ and Maven. Install a compatible Chrome browser. Selenium Manager can resolve the browser driver automatically; local driver paths are retained as settings for future compatibility.

1. Edit `Global Settings.properties` and set `ApplicationUrl`.
2. Put test data in `DataSheet/REGNALL.xlsx`.
3. Set `Execute` to `Yes` for the desired test in `Run Manager.xlsx`.
4. Run `mvn clean compile exec:java`.

The sample workbook defaults to `Execute=No` to avoid accidentally launching tests against a real environment. Only `invokeApplicationRegen` and a basic title check are implemented. Other visible keywords deliberately fail as unsupported until their actual page locators and behavior are supplied. This prevents false-positive test results.

## Screenshot-derived workbook shape

`REGNALL.xlsx` includes:
- `General_Data`: `TC_ID`, `Iteration`, `SubIteration`, `URL`, `LabwareURL`, `Username`, `Password`.
- `Business_Flow`: `TC_ID`, `Keyword_1` ... `Keyword_10` (extensible).
- `Log`: `TestCase_Name`, `Keyword`, `Description`.

`Run Manager.xlsx` includes the visible fields such as `TestScenario`, `TestCase`, `TestInstance`, `Description`, `Execute`, `IterationMode`, `EndIteration`, `ExecutionMode`, browser/platform/device fields, author/reviewer, rerun and iteration controls. The original workbook's full column set and validation rules should be confirmed against the actual workbook.

## Security

Never commit real credentials. The screenshot exposed credential-like values; rotate them and use environment variables or a secrets manager. This replica intentionally leaves credential cells blank.
