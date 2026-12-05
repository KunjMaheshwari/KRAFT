# Testing strategy

Run `mvn clean test` for JUnit 5 unit and integration coverage, `mvn clean compile` for compilation, and `mvn package` for packaging. `DemoEndToEndTest` creates isolated `.xlsx` inputs, selects three scenarios from Run Manager, resolves their data and keywords, and executes them concurrently in separate local Chrome sessions against the bundled HTML fixture through `Allocator.run`. `ExecutionHardeningTest` uses controlled attempt runners to verify barrier concurrency, bounded retries, pool shutdown, unique reports, and per-run DataSheet Log copies.

The three flows cover successful login/logout, invalid-login validation, and a multi-keyword navigation/form workflow. The E2E test requires a local Chrome installation. Reference workbooks/configuration are only read; the test does not edit them. Browser setup failure is reported as a test failure rather than counted as a pass.
