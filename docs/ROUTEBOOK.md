# Routebook on Android

The [private archive](../routebook/README.md) records GPS whenever the location
monitor is collecting, independently of the manual trip state and home geometry.
It can persist points without a server configuration. It never leases an action,
places a call or starts cleaning. Pairing enables upload, including older pending
points. Review the intended destination and pending history before enabling it.

## Follow a fix

1. [HomeMonitorService](../app/src/main/java/com/pbuchman/duduhome/location/HomeMonitorService.java)
   uses its existing GPS subscription. After the automation and trip opportunity,
   `finally` passes the fix to [Routebook](../app/src/main/java/com/pbuchman/duduhome/routebook/Routebook.java),
   including on early returns. The usual permission and maintenance guards apply.
2. The collector copies primitive values and queues work on a serial disk worker.
   The 256-entry work queue is transient. Overflow loses work and breaks continuity.
   [CollectorFilter](../app/src/main/java/com/pbuchman/duduhome/routebook/CollectorFilter.java)
   rejects mock, stale or invalid fixes and separates discontinuous segments.
   See the [sampling and retry contract](../routebook/contract/CONTRACT.md#android-collection-and-latest-first-scheduling).
3. [Outbox](../app/src/main/java/com/pbuchman/duduhome/routebook/Outbox.java)
   persists a random installation identity in private `routebook.sqlite` before
   the first point. Event and segment IDs travel with the immutable payload.
   Transactions use synchronous FULL. Pending and terminal rejections do not expire.
   There is no destructive fallback for storage or schema failure.
4. [Uploader](../app/src/main/java/com/pbuchman/duduhome/routebook/Uploader.java)
   starts each pass with the newest point and checks for newer points before
   each batch of up to 200 oldest pending points. It yields after ten requests.
   The HTTPS worker and disk worker are separate. A failed or invalid reply retains
   the same IDs. Only after a complete [validated ACK](../routebook/contract/CONTRACT.md#batch-ack-and-failure)
   does SQLite delete accepted or duplicate rows and quarantine rejected rows.
5. [Passive power observations](RADIO_POWER.md) use the same device binding and
   HTTPS endpoint with a separate database, uploader and v2 envelopes. The
   [backend](../routebook/contract/ANALYTICS.md) derives journeys from archived
   measurements. [Parking corrections](PARKING_TIME.md) can change estimates
   after late uploads without rewriting raw records or changing GPS sampling.

## Diagnose missing history

Start with the [private diagnostic exporter](DIAGNOSTIC_JOURNALS.md). Compare
the same process and time window. A service dump is current state. Its raw
identity line is private and omitted from safe exports. A count of -1 means
unavailable. The exported categories are rate-limited.

| Observation | Next check |
| --- | --- |
| No callbacks | Check monitor startup, location permission, provider and wake evidence before opening the app. A GPS gap alone cannot identify the cause. |
| Callbacks but no commits | Inspect filter reasons, dropped work, storage health and segment breaks. Never clear app data to free the queue. |
| Commits but pending grows | Check `upload` and `power_upload` separately. `DISABLED` can mean missing configuration. `CONFIG_BLOCKED` means validation or import failed. Check identity and staging privately. |
| `UPLOAD_NETWORK_RETRY`, `UPLOAD_RETRY` or `UPLOAD_BLOCKED_HTTP` | Check connectivity, status and backoff. Check the existing token binding privately for 401/403. Keep queued rows and the same installation identity. |
| `UPLOAD_INVALID_ACK` or terminal rejects | Compare the deployed [wire contract](../routebook/contract/CONTRACT.md) against the client version. HTTP 200 alone does not confirm each point. Preserve rejected rows. |
| ACKs but stale display | Distinguish GPS from power-only ACKs. Compare measurement time, selected Warsaw date, private API and SSE revisions using [server diagnostics](../routebook/docs/HOME_DEV.md#monitoring-and-diagnosis). |

## Private provisioning

Only for an authorized new binding or repair. An ordinary update preserves the
existing device, queue and credentials. Clearing app data loses pending history
and identity. Check the installed version and signing certificate using the
[operations guide](OPERATIONS.md) before any update.

1. With monitoring already authorized, identify the installation UUID from
   the private `routebook_identity` line in the service dump. Keep raw output
   in a new protected file outside Git. Do not copy it into chat or tickets.
2. Follow [initial server setup](../routebook/docs/HOME_DEV.md#initial-installation).
   The operator prepares a dedicated binding and an owner-only
   `android-provisioning.json`. Use a protected transfer. Never reuse another
   application's credentials. Check the server is ready for that device.
3. Stage that complete file from the repository root using the approved ADB
   target. Use an owner-only directory (0700) and file (0600) outside Git.

```sh
python3 scripts/provision-routebook.py stage \
  --file "$PRIVATE_DIR/android-provisioning.json" --serial "$RADIO_SERIAL"
```

[The helper](../scripts/provision-routebook.py) validates the file and stages
bytes over stdin by atomic rename to private `no_backup/routebook-import.json`.
It never restarts the monitor or requests actions. For a manually managed backend,
its `prepare` subcommand can create a **new** file using an existing binding and
hidden token input. Never pass a token as a command argument.

On the next safe new monitor instance, [PrivateConfig](../app/src/main/java/com/pbuchman/duduhome/routebook/PrivateConfig.java)
checks identity, HTTPS endpoint, token and limits, commits the configuration
through AtomicFile and removes staging. Never interrupt an active call or action
to force this transition. Invalid staging blocks upload while collection
continues. Confirm import, queue progress and private history independently.

The exact keys are `version` (1), `device_id`, `endpoint` (HTTPS on port 443,
path `/v1/ingest`, no credentials, query or fragment), `token`, `enabled`
(boolean), `sample_ms` (5000), `max_age_ms` (5000), `gap_ms` (30000) and
`accuracy_m` (50). Numbers in parentheses for sampling are provisioning
defaults. Disabling upload keeps local collection active.

## Reproduce verification

From the repository root with JDK 17 run `bash scripts/check-routebook.sh`.
It checks Java filtering, scheduling and v1/v2 protocols against synthetic
fixtures. For the Android build see [local development](LOCAL_DEVELOPMENT.md).
For the full local path through TLS, PostGIS and the browser follow
[emulator integration](../routebook/README.md#real-local-androidbackendui-acceptance).

The separate [SQLite instrumentation](../app/src/androidTest/java/com/pbuchman/duduhome/routebook/RoutebookInstrumentation.java)
checks restart persistence, power outbox behavior, partial replies and actual
service callbacks without a live endpoint. Select it with
`./gradlew assembleDebugAndroidTest -ProutebookRunner=com.pbuchman.duduhome.routebook.RoutebookInstrumentation`.
Use a disposable emulator only. Run its `checks` phase, then `seed` and
`resume` across a target process stop. `networkDown` and `networkRestored`
cover recovery. `integration` exercises the service and requires fine location,
background location on API 29+ and notifications on API 33+ on that disposable
emulator. The `staged` phase imports and deletes its own synthetic configuration.
Never run it with existing provisioning. Rebuild
the standard instrumentation without the property before other Android tests.

None of these checks certifies radio GNSS, power loss, actual background TLS
delivery after wake, physical signal mapping or OTA compatibility. See
[acceptance evidence](VERIFICATION.md) and [combined delivery](INTEGRATED_RELEASE.md).
