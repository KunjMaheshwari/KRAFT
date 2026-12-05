# Phase 8 final readiness report

**Decision: NOT PRODUCTION READY.** KRAFT is technically ready for controlled non-production engineering use on its tested Chrome/Firefox paths. It is not production ready for enterprise automation or a faithful reproduction of Cognizant CRAFT.

## Phase 7 blockers and Phase 8 response

- **Original CRAFT contracts and workflows:** remain blocked on proprietary source, authoritative workbook contracts, EDMCS/LabWare code/locators and approved test environments. No behavior was invented.
- **Actual Jenkins pipeline:** pipeline was expanded, but no Jenkins controller/CLI/linter was available; execution remains unverified.
- **OWASP scan:** secure plugin configuration and reproducible procedure were added, but no key is configured and NVD API access timed out. No vulnerability scan result is claimed.
- **Edge:** outside the supported Chrome/Firefox deployment scope. Edge Grid cannot run on this ARM64 host; configuration is not treated as verification.
- **Operational readiness:** configured environment overrides and completed-run retention were added; final runtime, test, package, Grid and host evidence is in `PHASE_8_TEST_RESULTS.md`.

## Capability assessment

| Area | Classification | Evidence and remaining gap |
|---|---|---|
| Architecture | **VERIFIED** | Excel-driven Allocator/config/data/engine/report flow remains in place; demo flows pass. Original source parity is unverified. |
| Execution correctness | **VERIFIED** for tested KRAFT/demo semantics | Unit/orchestration/retry/parallel/report regressions; production business methods absent. |
| Data integrity | **VERIFIED** for tested paths | Workbook reads are non-mutating, scenario paths confined, DataSheet persistence uses isolated atomic copies, retention protects incomplete/unrelated directories. Original workbook contracts remain unknown. |
| Browser reliability | **VERIFIED** for local Chrome demo and remote Chrome/Firefox Grid scenarios | No local Firefox, Jenkins browser or Edge validation. |
| Security | **PARTIALLY IMPLEMENTED** | Secret override/redaction and safe artifact controls exist. No full vulnerability analysis, production TLS/auth policy or app data classification evidence. |
| Dependency vulnerabilities | **BLOCKED** | OWASP scan incomplete due absent key and unreachable NVD endpoint from host; targeted POI/Log4j upgrades are not full dependency clearance. |
| CI/CD | **IMPLEMENTED, NOT VERIFIED** | Jenkinsfile lifecycle and credential handling strengthened; requires actual Jenkins controller/agent run and failure-path evidence. |
| Artifact management | **PARTIALLY IMPLEMENTED** | Per-execution IDs, reports/screenshots/downloads, Jenkins archive/cleanup and opt-in completed-run retention exist. Local retention is disabled unless configured; shared process log remains. |
| Operational recovery | **PARTIALLY IMPLEMENTED** | Startup errors, retries, cancellation, cleanup/report failures covered in tests; Grid outage/node failure/disk exhaustion/agent outage and some shutdown failures lack live fault injection. |
| Deployment reproducibility | **PARTIALLY IMPLEMENTED** | Setup, environment and Jenkins procedures documented and commands used on this host; JDK17 and clean-machine install not run here. |
| Documentation | **VERIFIED** | Phase 8 deployment, config, browser, security, Jenkins and CRAFT gap documentation added. |
| Original CRAFT compatibility | **BLOCKED** | No original Cognizant source or production app artifacts. KRAFT remains a clean-room replica. |

## Defects corrected

Phase 8 adds guarded cleanup of only expired, completed execution directories, environment-specific application URL/environment settings, safe artifact-retention validation, and a Jenkins pipeline with explicit workspace/checkout/toolchain/dependency/build/test/package/Allocator/reporting lifecycle.

## Deployment prerequisites and remaining gates

1. Obtain and review the authoritative original CRAFT sources/contracts and approved EDMCS/LabWare workflows, workbooks, locators, accounts and expected outcomes.
2. Execute the Jenkinsfile on the target Jenkins controller/agent, including a deliberate failing test, artifact/result publication, cleanup, repeat execution and retention evidence.
3. Complete OWASP Dependency-Check on a host with NVD connectivity and a secret-manager-provided `NVD_API_KEY`; review and remediate findings or record approved exceptions.
4. Provision JDK 17 and validate the deployment on the intended OS/browser/Grid architecture. Add Edge only if the formal browser scope requires it.
5. Set environment-specific URLs, secret injection, TLS/network controls, screenshot/log access, approved retention periods, disk monitoring and operational ownership.
6. Fault-inject Grid outage, node loss, browser shutdown failure, download failure, disk exhaustion and agent loss in the deployment environment.

Phase 8 improves deployment mechanics and evidence quality, but external-source, security-analysis, CI and production workflow gates prevent production approval. See the audit, implementation, dependency security report, Jenkins validation, browser matrix, configuration guide, deployment guide, CRAFT compatibility gaps and test results for details.
