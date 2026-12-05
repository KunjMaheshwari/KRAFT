# Browser compatibility matrix

The Java client uses Selenium 4.54.0, with only the modules required by supported W3C WebDriver paths. The Docker Grid services also use Selenium 4.54.0 images. The `selenium-java` aggregate and DevTools modules are not on the classpath.

| Browser | Local host test | Remote Grid test | Observed version | Status |
|---|---|---|---|---|
| Chrome | Local Chrome E2E passed | Session, screenshot, close, two concurrent sessions and managed download passed | Host/Grid Chrome 158.0.8127.108 / 158.0 | **VERIFIED** for tested flows |
| Firefox | No host binary installed | Session, screenshot and close passed | Grid Firefox 160.0 | **VERIFIED** for tested remote flows |
| Edge | No host binary installed | Optional image could not be pulled on this ARM64 host: no `linux/arm64/v8` manifest | Not available | **BLOCKED** on this host architecture |

## CDP warning

The local Chrome E2E emits `Unable to find CDP implementation matching 158`. This is Selenium's optional DevTools discovery; the KRAFT browser path calls W3C WebDriver APIs and Selenium's screenshot API, not CDP. The local E2E and remote Chrome Grid tests pass, so this warning does not affect the tested feature set. DevTools behavior is not supported or verified, and no DevTools dependency has been added. If a future business component needs CDP, add a matching module in lockstep with the Selenium client and test it against the target browser.

## Verification details

- Selenium Java 4.54.0 was released on 2026-11-23; its release generation matches the Grid images used here. [Selenium 4.54 release](https://www.selenium.dev/blog/2026/selenium-4-54-released/)
- The verified Grid image tag is `4.54.0-20261124`; Grid status reported Chrome 158.0 and Firefox 160.0 on Linux aarch64 nodes.
- The Java client deliberately excludes Selenium DevTools modules. Selenium's matching v158 artifact exists, but it is unnecessary for current W3C-only functionality.
- Edge startup was attempted using the optional Compose profile and failed at image pull because no ARM64 image manifest is published for that tag. Edge is not marked tested.
