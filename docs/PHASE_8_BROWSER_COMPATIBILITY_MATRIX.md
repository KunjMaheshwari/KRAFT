# Phase 8 browser compatibility matrix

Supported deployment scope for this package is Chrome and Firefox. Edge is not required by the currently supplied deployment scope; optional Edge configuration is retained for future evaluation but is not a support claim.

| Browser/target | Implementation | Test evidence | Classification |
|---|---|---|---|
| Chrome, local | Selenium Chrome driver, W3C WebDriver; Selenium Manager/host installation | Local demo end-to-end suite passed; Phase 7 ran against Chrome 158 | **VERIFIED** for demo flows on the reviewed host |
| Firefox, local | Selenium Firefox driver | No local Firefox binary found/validated during Phase 8 | **IMPLEMENTED; NOT TESTED** |
| Chrome, Selenium Grid | Docker Compose Chrome node, managed downloads | Phase 7 live Grid integration passed 3/3 tests across Chrome/Firefox, including concurrent Chrome sessions, screenshots, download transfer and cleanup | **VERIFIED** on Grid 4.54.0, ARM64 host image |
| Firefox, Selenium Grid | Docker Compose Firefox node, managed downloads | Phase 7 live Grid integration passed session, screenshot and cleanup coverage | **VERIFIED** on Grid 4.54.0, ARM64 host image |
| Microsoft Edge, local | Driver factory and Selenium Edge module are present; local Edge binary not validated | No Edge local validation | **IMPLEMENTED; NOT TESTED** |
| Microsoft Edge, Grid | Optional Compose profile exists | Image pull failed on this ARM64 host: no `linux/arm64/v8` manifest | **REQUIRES SUPPORTED INFRASTRUCTURE; NOT VERIFIED** |
| Internet Explorer / Safari | No supported driver/test path in Phase 8 | None | **UNSUPPORTED** |

Grid validation was performed during Phase 7 and is inherited evidence; Phase 8 did not repeat it after the retention/configuration-only source changes. No Jenkins-managed browser execution has been tested. Browser support only applies to the bundled demo flows, not missing EDMCS/LabWare applications.
