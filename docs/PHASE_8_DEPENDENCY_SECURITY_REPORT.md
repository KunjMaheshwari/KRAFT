# Phase 8 dependency security report

**Assessment status: INCOMPLETE — no full vulnerability result is available.** This document does not represent a clean OWASP scan.

## Environment and prior failure

Phase 7 invoked OWASP Dependency-Check 12.1.0 without an NVD API key. Its initial NVD synchronization advanced to 100,000 of approximately 438,800 records in more than eight minutes, then was stopped before analysis/report generation. The local cache is retained by the tool under Maven's OWASP dependency-check data directory; it is roughly 305 MB, so future runs can reuse cached data rather than deleting it and forcing a repeated full sync.

Phase 8 verified that no `NVD_API_KEY` or `OWASP_NVD_API_KEY` environment variable is configured. A direct `curl` request to `https://services.nvd.nist.gov/rest/json/cves/2.0` timed out after 10 seconds with no response. Maven Central successfully returned the scanner plugin metadata. Therefore the blocker is both missing NVD API credentials and restricted/unresponsive shell connectivity to NVD, not Maven dependency resolution. The actual scan was not run because without feed access it could not produce valid current results.

## Scanner configuration

`pom.xml` pins `org.owasp:dependency-check-maven:13.0.0` and configures:

- NVD key lookup by the environment-variable name `NVD_API_KEY` (the key itself is never stored in Maven arguments or source).
- 15-second connection and 120-second response timeouts; five API retry attempts.
- HTML and JSON output in `target/dependency-check/`.
- Test-scope dependency scanning enabled (`skipTestScope=false`).
- The standard persistent local cache is retained; do not purge it between normal builds.

OWASP documents that an initial NVD sync can take 20 minutes or more, a cached feed should be updated regularly, and API key/environment-variable support is available in the Maven plugin: [plugin usage](https://dependency-check.github.io/DependencyCheck/dependency-check-maven/index.html), [scan goal](https://dependency-check.github.io/DependencyCheck/dependency-check-maven/check-mojo.html), [configuration](https://dependency-check.github.io/DependencyCheck/dependency-check-maven/configuration.html).

## Reproducible completion procedure

1. Obtain an NVD API key through the authorized NIST account process; install it in the secret manager as `NVD_API_KEY`. Do not put it in a shell history, POM, properties file or report.
2. Run from the repository root in an environment that can reach `services.nvd.nist.gov`:

   ```sh
   export NVD_API_KEY='injected-by-secret-manager'
   mvn --batch-mode org.owasp:dependency-check-maven:13.0.0:check
   ```

   In Jenkins, bind the `NVD_API_KEY` secret-text credential and select the optional dependency scan stage. Do not enable Maven debug logging.
3. Allow the first feed import to finish; retain the shared OWASP data directory and refresh it on a regular cadence. Preserve both generated report files from `target/dependency-check/` as CI artifacts.
4. Review direct and transitive findings, CVSS severity, CISA KEV/exploit evidence, reachability and runtime exposure. Upgrade compatible dependencies and rerun the full unit, demo browser, Grid and report checks. Record each justified exception with an owner, expiry and compensating control.

## Findings already acted upon

These are targeted vendor advisories reviewed in Phase 7, not the result of a full dependency scan:

| Dependency | Prior version | Current version | Evidence/action |
|---|---:|---:|---|
| Apache POI | 5.3.0 | 5.5.1 | Upgraded after review of [CVE-2025-31672](https://nvd.nist.gov/vuln/detail/CVE-2025-31672), which affects older OOXML parsing versions. |
| Log4j API via bridge | 2.23.1 | 2.26.1 | Upgraded after review of [Apache Log4j's CVE-2026-49844 advisory](https://logging.apache.org/security.html#CVE-2026-49844). |
| Selenium | 4.27.0 aggregate | 4.54.0 direct modules | Narrowed modules to browser/WebDriver functionality in use; live Chrome/Firefox Grid tests passed in Phase 7. |

No transitive vulnerabilities, accepted exceptions, or severity totals can be stated until a complete scan finishes. `reports/phase8-dependency-scan-status.json` and `.html` record this incomplete status for machine/human consumption; they are explicitly status records, not OWASP scan output.
