# Browser compatibility matrix

This matrix separates protocol/API compatibility from tests actually executed in this workspace. A current Selenium Grid image containing a browser does not make that browser locally tested.

| Client / browser | W3C WebDriver status | CDP status | Local test | Docker Grid test |
| --- | --- | --- | --- | --- |
| Selenium Java 4.27 / Chrome 158 | Local WebDriver E2E passed; the version-mismatch message is from Selenium's optional CDP discovery | Not supported by the 4.27 bundled bindings; no CDP calls exist in KRAFT | **Verified** with installed Chrome 158.0.8127.108 | Pending final Phase 6 test run |
| Selenium Java 4.27 / Firefox | W3C WebDriver path implemented | CDP is not used | Not installed on the host | Pending final Phase 6 test run |
| Selenium Java 4.27 / Edge | W3C WebDriver path implemented | CDP is not used | Not installed on the host | Optional `edge` Compose profile; pending final Phase 6 test run |
| Selenium Java 4.54 / Chrome 158 | Selenium 4.54 release aligns with current Chrome 158 generation | Java artifact `selenium-devtools-v158` is available in Selenium 4.54 | Not installed/tested as the KRAFT Java client | Compose server/node image 4.54.0-20261124; Java client remains 4.27 |

## Upgrade decision

KRAFT uses W3C WebDriver operations, Selenium's screenshot interface, and `HasDownloads`; it has no CDP/DevTools calls. Chrome 158 works in local E2E with Selenium Java 4.27, so a Java-client upgrade is not required for the current feature set. The CDP warning is relevant only if a future keyword adds DevTools-specific behavior. Selenium 4.27 advertises Chrome CDP v131/v128/v127; Selenium 4.54 includes v158 bindings. Do not add a v158 artifact at version 4.27 or mix DevTools module versions. If CDP becomes a requirement, upgrade `selenium-java` and all Selenium modules together to a release whose matching DevTools module supports the target browser, then rerun the complete suite.

Selenium Java 4.27 was retained to avoid an unneeded API/dependency change while the actual capability tested is W3C WebDriver. Docker Grid 4.54 speaks the W3C WebDriver protocol; a real Grid test is required to prove the client/server combination before claiming remote compatibility.

## Source notes

- Selenium 4.27 release announcement documents CDP v131/v128/v127: https://www.selenium.dev/blog/2024/selenium-4-27-released/
- Selenium 4.54 release announcement lists Docker browser images around Chrome 158, Edge 158, and Firefox 160: https://www.selenium.dev/blog/2026/selenium-4-54-released/
- Selenium 4.54 DevTools v158 Java artifact: https://central.sonatype.com/artifact/org.seleniumhq.selenium/selenium-devtools-v158
- The docker-selenium upstream publishes browser image releases and architecture support: https://github.com/SeleniumHQ/docker-selenium/releases
