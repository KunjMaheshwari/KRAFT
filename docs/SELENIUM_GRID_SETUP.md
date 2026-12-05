# Local Selenium Grid setup

## Prerequisites

- Docker Engine/Desktop with the daemon running and Docker Compose v2 (`docker compose`). The Compose file does not change Docker daemon settings or other user projects.
- Enough disk for Selenium browser images and memory/shared memory for the selected parallel capacity. Browser images are large; the first `up` downloads them.
- Host port 4444 free by default. Set `SELENIUM_GRID_PORT` to change the published host port.
- Network access to the official Selenium image registry on first pull.

The current Compose image default is pinned to Selenium Grid `4.54.0-20261124`; override `SELENIUM_GRID_TAG` to pin a different published docker-selenium release. Grid server and Java client versions are independently selected. The framework's Java client remains Selenium 4.27 because it uses W3C WebDriver commands, not Grid-private APIs or CDP.

## Start and inspect

From the repository root:

```sh
docker compose config
docker compose pull
docker compose up -d --scale chrome-node=2
```

This starts the hub, two Chrome node containers, and one Firefox node. Each node defaults to one active session. The two Chrome nodes permit the parallel Grid integration test to create two independent Chrome sessions.

Check readiness and registered slots:

```sh
curl -fsS http://localhost:${SELENIUM_GRID_PORT:-4444}/status
docker compose ps
docker compose logs --tail=100 selenium-hub chrome-node firefox-node
```

Open the Grid UI at `http://localhost:${SELENIUM_GRID_PORT:-4444}/`.

To include Edge where the host architecture and official image support it:

```sh
docker compose --profile edge up -d --scale chrome-node=2
```

Edge runs only with the `edge` profile. Official browser image availability depends on the upstream release and host architecture; if image resolution fails, leave Edge disabled and record it as unavailable.

## Configure KRAFT and run real Grid tests

KRAFT reads `CRAFT_REMOTE_URL` as an environment override. Run the opt-in integration suite against the local Grid:

```sh
CRAFT_GRID_URL="http://localhost:${SELENIUM_GRID_PORT:-4444}/wd/hub" \
CRAFT_GRID_BROWSERS="Chrome,Firefox" \
mvn -Pgrid-integration test
```

To include Edge, start the edge profile and set `CRAFT_GRID_BROWSERS="Chrome,Firefox,Edge"`. The tests create real `RemoteWebDriver` sessions, assert negotiated browser capabilities, request screenshots, terminate sessions, create two simultaneous Chrome sessions, and transfer a downloaded file from a node to the local test artifact directory through Selenium's managed-download API. No mock substitutes for a Grid session.

For Linux Docker Engine, each browser node maps `host.docker.internal` to the host gateway so the download integration test's temporary HTTP server is reachable. On Docker Desktop the same host alias is supported. External Grid deployments must set `CRAFT_GRID_TEST_DOWNLOAD_URL` to a download URL reachable from a browser node if they want the download test; do not expose a temporary test server beyond a trusted network.

To use Grid for normal framework execution, set `CRAFT_GRID_EXECUTION=true`, `CRAFT_DEFAULT_EXECUTION_MODE=GRID`, and `CRAFT_REMOTE_URL=http://localhost:${SELENIUM_GRID_PORT:-4444}/wd/hub`. Run Manager row execution-mode overrides remain authoritative.

## Capacity and timeout controls

Compose environment variables:

- `CHROME_NODE_MAX_SESSIONS`, `FIREFOX_NODE_MAX_SESSIONS`, `EDGE_NODE_MAX_SESSIONS`: sessions per node, default 1.
- `CHROME_NODE_OVERRIDE_MAX_SESSIONS`, `FIREFOX_NODE_OVERRIDE_MAX_SESSIONS`, `EDGE_NODE_OVERRIDE_MAX_SESSIONS`: defaults false. Set true only after measuring node CPU/memory; upstream Selenium recommends not exceeding available processors.
- `GRID_NODE_SESSION_TIMEOUT`: stale session timeout in seconds, default 180.
- `GRID_SESSION_REQUEST_TIMEOUT`: time a new session waits in Grid's queue, default 45 seconds.
- `GRID_SESSION_RETRY_INTERVAL`: queue retry interval, default 2 seconds.
- `SELENIUM_NODE_SHM_SIZE`: shared memory per node, default 2 GB.
- `SELENIUM_GRID_PORT`, `SELENIUM_GRID_TAG`: published port and pinned docker-selenium image release.

Scale nodes with `docker compose up -d --scale chrome-node=3`. Compose scaling is per browser service; do not set `container_name` on scaled services.

## Stop and troubleshoot

```sh
docker compose logs --follow
docker compose ps
docker compose down
```

`down` removes the Grid containers and network; it does not remove pulled images. No test artifacts are stored only on the Grid node: KRAFT retrieves managed downloads into its local execution report directory before closing the session. Screenshot/report/log artifacts remain in the KRAFT workspace under `TestNGReportPath`.

If sessions remain queued, inspect Grid `/status`, node health, `docker compose logs`, node capacity, browser stereotypes, and host memory/shared memory. If downloads fail, confirm every relevant node has `SE_NODE_ENABLE_MANAGED_DOWNLOADS=true` and the session requested `se:downloadsEnabled=true`. If the daemon is unavailable, start Docker Desktop/Engine and rerun `docker info` before starting the stack.
