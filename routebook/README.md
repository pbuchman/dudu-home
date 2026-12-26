# Routebook

Routebook archives Dudu Home's GPS observations. The private React console shows
daily routes, gaps, observed stops, journey replay and comparisons between named
places. The radio can collect offline. Gate calls, cleaning and media do not
depend on the server.

[Project map](../docs/README.md) · [Android collector](../docs/ROUTEBOOK.md) ·
[Web UI](ui/README.md) · [Desktop and mobile gallery](../docs/ROUTEBOOK_GALLERY.md) ·
[Private deployment and recovery](docs/HOME_DEV.md)

## Run the synthetic console

Start in `routebook/` with npm and a current Node 22.x (at least 22.12) or 24.x.
The [workspace](package.json) declares Node 22 or later. The [locked](package-lock.json)
Vite and Vitest versions have stricter requirements. Use the shared lockfile.
No database, Android device, map key or runtime credentials are needed.

```sh
unset ROUTEBOOK_RUNTIME_CONFIG ROUTEBOOK_TEST_URL ROUTEBOOK_FIXTURES ROUTEBOOK_FIXTURES_PATH
npm ci
npm run check:contract
ROUTEBOOK_DEMO=1 ROUTEBOOK_FIXTURES_PATH="$PWD/contract/fixtures.json" npm run dev:ui
```

The contract check reports nine unique synthetic cases and their file digest.
Open <http://127.0.0.1:5178/>. **Dane syntetyczne** identifies the demo.
**Dzień** opens on 5 October 2026 with 0,11 km and a three-minute stop.
The missing map provider message is expected. Under **Scenariusze demonstracyjne**
choose **Luka GPS**. A gap replaces the observed stop. Only day, live and range
are interactive with these fixtures. Use [browser tests](ui/MATERIAL.md#verification)
to exercise **Analizy** with invented responses. Stop Vite with Ctrl+C before
any browser test. The tests require exclusive access to that port.

If the waiting screen appears, check the demo variable and restart Vite.
An unavailable fixture usually means the path was computed outside `routebook/`.
A configured runtime file takes priority over demo mode in [Vite](ui/vite.config.ts).
Never point the demo or tests at a deployed instance.

## Build and test

Run commands in this guide from `routebook/`. Use a clean shell without inherited
runtime or test database settings. The first three commands after installation
need no database. Java checks require JDK 17. Deployment tests need Python 3 and
the Docker Compose CLI. See the [CI workflow](../.github/workflows/check.yml)
for hosted PostGIS, Chromium and nginx coverage.

```sh
npm run build
npm test
node --test tests/parking/*.test.mjs
bash ../scripts/check-routebook.sh
python3 deploy/test-templates.py
node --test deploy/plan.test.mjs
```

Build writes `backend/dist/` and `ui/dist/`. Run `npm run test:backend` or
`npm run test:ui` for focused checks. PostgreSQL cases skip without an explicit
test URL. The [parking tests](tests/parking/README.md) explain extra acceptance
gates and the independent field study. See the [UI guide](ui/README.md) for
Polish labels, the [isolated dashboard exercise](ui/MATERIAL.md#new-dashboard-and-isolated-exercise)
for layout changes and the [gallery](../docs/ROUTEBOOK_GALLERY.md) to refresh screenshots.

## Follow one observation

| Boundary | Code and contract | What to verify |
| --- | --- | --- |
| Radio to server | [Collector and independent queues](../docs/ROUTEBOOK.md), [wire formats](contract/CONTRACT.md), [GPS fixtures](contract/fixtures.json), [radio events](contract/radio-observations-examples.json) | Retry lost acknowledgements with the same IDs. GPS v1 and passive radio observations v2 share a device and URL. |
| Server to database | [Fastify listeners](backend/src/server.ts), [validation](backend/src/validation.ts), [store](backend/src/store.ts) | Authenticate before parsing. Commit before acknowledging or notifying. An unchanged retry leaves the revision alone. |
| Archive to summary | [Daily routes](backend/src/derive.ts), [recorded time](backend/src/recorded-time.ts), [correction](backend/src/in-car-time.ts) | Check [time examples](contract/recorded-time-examples.json) and [parking rules](../docs/PARKING_TIME.md). A gap cannot prove a stop. |
| Archive to diary | [Analytics API](contract/ANALYTICS.md), [types](contract/analytics.d.ts), [example](contract/analytics-example.ts), [worker](backend/src/analytics-worker.ts) | Late uploads can replace journeys. Keep names attached to places and check both data and metadata revisions. |
| Browser | [Live reads](ui/src/use-routebook.ts), [range loader](ui/src/range-loader.ts), [analytics](ui/src/Analytics.tsx) | Reconnect and refetch after a gap. Sampling for display must leave the summary intact. |

A wire change needs compatible readers for the existing radio and its queued
payloads. Update the contract and synthetic examples first, then test Android,
backend and browser together. The fixture count check alone does not run the
protocol. The Java script and npm tests exercise actual behavior.

## Synthetic verification

Use an isolated local Docker host and an unused loopback port. This trust-auth
database is disposable. Never aim these tests at a shared cluster. The backend
checks a database-name prefix, which cannot identify a safe host. The analytics
migration test creates and drops its own temporary database.

```sh
docker run -d --platform linux/amd64 --name routebook-backend-synthetic-local \
  -e POSTGRES_HOST_AUTH_METHOD=trust -e POSTGRES_DB=routebook_synthetic \
  -p 127.0.0.1:55439:5432 postgis/postgis:17-3.5
docker exec routebook-backend-synthetic-local pg_isready -h 127.0.0.1 -U postgres
```

Wait until the readiness command reports that the database accepts connections.
Run the following checks after the build above. The optional restart variable
deliberately interrupts that dedicated container. Omit it for a process and
connection-pool restart only.

```sh
export ROUTEBOOK_TEST_DB_URL=postgresql://postgres@127.0.0.1:55439/routebook_synthetic
ROUTEBOOK_TEST_RESTART_CONTAINER=routebook-backend-synthetic-local npm test
node --test tests/parking/*.test.mjs
unset ROUTEBOOK_TEST_DB_URL
```

Stop the disposable container after all suites, including any emulator test,
with `docker stop routebook-backend-synthetic-local`. Use `docker start` with
that same name and check readiness to reuse it.

## Real local Android/backend/UI acceptance

The [optional runner](tests/integration/run.py) expects macOS with the SDK
under `~/Library/Android/sdk`, OpenSSL, a disposable running Android emulator,
the database above on port 55439 and free loopback ports 18443, 18580 and
18791 through 18794. It installs test APKs and stops the emulator app during
the restart scenario. Use a throwaway AVD without private data.

```sh
(cd .. && ./gradlew assembleDebug)
npm run build
npx playwright install chromium
npm run test:integration -- --serial emulator-5554
```

The harness uses a temporary test CA, Android HTTPS transport, actual PostGIS,
Fastify and server-sent events (SSE). A test-only endpoint port override and
local MapLibre style keep this independent of production. The [verifier](tests/integration/verify.mjs)
checks 244 unique Android points after retries, then exercises live updates.
Look for the final unchanged APK digest and keep evidence outside publication.
This test cannot certify the public TLS origin, MapTiler, radio GNSS or vendor wake.

## Private runtime configuration

Only perform this section for an authorized **standalone backend**. For a managed
installation use the [operator guide](docs/HOME_DEV.md), which prepares its own
configuration. Never mix the synthetic container with deployed data.

Use a protected directory outside Git (0700) containing a regular backend JSON
file (0600). Pass its absolute path through `ROUTEBOOK_CONFIG`. Start unpaired.
The following example illustrates [the schema](backend/src/config.ts).
The database URL is a placeholder for a dedicated PostgreSQL/PostGIS role and
database. Supply credentials only through private provisioning.

```json
{
  "database_url": "postgresql://ROUTEBOOK_ROLE:PRIVATE_PASSWORD@127.0.0.1:5432/routebook",
  "public": { "host": "127.0.0.1", "port": 8791 },
  "private": { "host": "127.0.0.1", "port": 8794 },
  "devices": [],
  "derivation": {},
  "rate_limit_per_minute": 120
}
```

Each binding pairs a unique `device_id` with a unique `token` of 32 to 256
base64url characters without padding. Generate at least 32 random bytes for
a dedicated credential. No device means all ingest attempts return 401.
`derivation` overrides [positive map thresholds](backend/src/types.ts).
Leave `power_profiles` absent until [physical validation](../docs/RADIO_POWER.md).
The only other optional top-level key is `error_reporting`, described below.

With the example path replaced by the protected file's path, bootstrap the
dedicated database before first use and after adding a device.

```sh
export ROUTEBOOK_CONFIG="$HOME/.config/routebook/backend.json"
npm run bootstrap --workspace backend
npm run start:backend
```

The role must be able to create the tables, indexes and triggers. The database
owner may preinstall PostGIS. Bootstrap serializes [GPS](backend/sql/schema-v1.sql),
device registration, [metadata](backend/sql/schema-analytics-v1.sql) and
[observations](backend/sql/schema-observations-v2.sql) in one transaction.
Ship **all three** SQL files, the compiled worker and server, and runtime dependencies.
The CLI checks `fsync` and `full_page_writes`. Writes use synchronous commit.
On startup expect `Routebook listeners started`. Keep one backend process for
both listeners because SSE delivery is in-process. SIGINT or SIGTERM closes
streams, listeners and the pool.

Both ports bind to loopback. Terminate TLS at authorized ingress. Only
`POST /v1/ingest` belongs on the public origin. Keep the UI, read API, place
writes, SSE and health on the same private origin. Preserve Host including
port and turn off proxy buffering for live updates. No browser ingest token.
See [monitoring and diagnosis](docs/HOME_DEV.md#monitoring-and-diagnosis).

## Backend error reporting

Reporting is off unless the backend's protected runtime JSON includes an
`error_reporting` object with exactly these five fields:

| Field | Contract |
| --- | --- |
| `origin` | Independently approved HTTPS ingest origin, with no trailing slash |
| `project_id` | Positive numeric ID of the dedicated backend project |
| `environment` | `dev`, `staging` or `prod`, matching the SentryBox key binding |
| `release` | Lowercase full 40-character commit SHA of the backend build |
| `dsn` | Dedicated backend ingest DSN bound to that origin and project |

Keep the whole configuration outside Git in the existing protected file. A partial
or inconsistent opt-in is rejected at startup. The Node client sends a static
ingest or private API failure category only when the existing HTTP error handler
maps an unexpected exception to 503. Expected HTTP errors, readiness and startup
failures, errors after an SSE response is taken over, and all Android and browser
activity are excluded. The event does not contain original exception text, stacks,
request data, device IDs, GPS points, places or database values. Every HTTPS
attempt is best effort, bounded, and never replayed; it does not change the
Routebook response or add forwarding.

Local tests use invented input and a disposable TLS receiver to validate the
generated Envelope and transport. To qualify a real integration, use an isolated
Routebook and SentryBox, trigger a synthetic backend failure in the test fixture,
and match its exact event ID in the private occurrence view and redacted download.
No production crash route, hardware test or production GPS upload is part of this
check. See [private rollout and rollback](docs/HOME_DEV.md#optional-backend-error-reporting).

## Read cost and derivation

Latest and SSE snapshots use the indexed maximum measurement and event ID.
Device writes take a row lock. Conservative invalidation can include neighbouring
days and long source segments after backfill. Each day or range read uses a
repeatable-read snapshot. Geometry extends contiguous runs across boundaries in
batches of 256 to keep stop anchors and IDs. Recorded time uses its own timestamp
context. Corrections can read complete relevant segments and following samples.
The range API returns summaries, with a separate day request for geometry.

A 366-day range and a long continuous run can both be expensive. For analytics,
budget at least 1.5 GiB of available RAM. The [worker limits](contract/ANALYTICS.md)
bound the diary input, not total process RSS or the correction context.
Measure memory and latency with representative synthetic archives before changing
these limits. Do not truncate results silently.
