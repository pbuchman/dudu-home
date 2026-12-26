# Private Routebook deployment

For authorized operations on Linux Docker hosts only. Publishing or merging
source never deploys Routebook. For local work use the [synthetic console](../README.md)
and [disposable database](../README.md#synthetic-verification).

[Compose](../deploy/compose.yaml) exposes only loopback services. The public TLS
origin may forward only the ingest listener (8791). Private HTTPS reaches
[nginx](../deploy/templates/nginx.conf) on 8792 for the UI, API and SSE. It
rejects ingest and forwards reads and place writes to the private backend
on 8794. PostgreSQL uses 8793. Check host port availability. Do not expose
the database, private backend or UI via the public tunnel or Tailscale Funnel.

## Updating a paired installation

Use the reviewed merged release revision. Do not run pairing/provisioning again and do not
change public ingest, tailnet routes, device identity, credentials or the raw archive.

1. Record current source-manifest and backend/web image IDs. Preserve the old images under
   rollback tags before building the replacement images. Check available memory: bounded
   maximum-size analytics requires at least 1.5 GiB available for the application.
2. Create an owner-only backup directory (0700) outside the runtime/source tree. Save the
   current source and configuration (files 0600), a custom-format PostgreSQL dump and a
   private receipt. Verify dump readability with pg_restore and record checksums. Retain
   archive identity/count evidence and configuration hashes for the post-update comparison.
3. From a clean export of the verified commit, run the source transfer commands
   in step 2 of the web-only procedure below. Verify the manifest digest and every
   transferred file on the host. The sync preserves unrelated destination files.
   Inspect extra build inputs before proceeding. The full build does not perform
   the web-only manifest check. Run `./deploy/start-runtime.sh --h3-authorized`
   in the authorized Linux source directory. This builds both images, starts
   the database, runs [bootstrap](../README.md#private-runtime-configuration)
   and starts backend and web. Preserve existing points, observations and metadata.
4. Verify private HTTPS health, existing v1 history/latest and analytics/detail/place reads,
   browser navigation and map rendering. Compare preserved archive and configuration
   evidence. Do not create synthetic points or place labels in the production database.
5. If health or archive/configuration checks fail, restore the previous source and select
   the preserved backend/web images with their compatible configuration. Recreate
   only the affected services and verify the prior image IDs and health again.
   Leave additive tables in place. Never drop tables or overwrite new observations
   with an older dump. If archive integrity is uncertain, preserve the current
   state and validate any proposed restore in isolation before a separate recovery
   decision.

Keep the backup, source/image receipt, APK and live screenshots private. Physical Android
installation is a separate operation; the existing radio continues to use v1 ingestion.

## Updating just the web application on a paired installation

Use this path when the running backend already implements the reviewed contract.
Check the backend image revision against its actual source, including its package,
SQL and API types. A synchronized directory can predate an independent backend
release. Preserve the running backend, its error reporting revision, the database
and all four private configuration files. If these conditions fail, stop the UI
update and review the full deployment path. Never silently change to a full deployment.

1. Follow steps 1 and 2 above, including the backup, and record all three running
   container IDs, start times and image IDs. Keep both rollback tags. Confirm private
   HTTPS works and the initial backend and DB are healthy. Check for extra files in
   the source directories, including obsolete assets that sync preserves.
2. From a clean export of the exact reviewed and CI-verified merged SHA, in
   `routebook/`, compute the manifest digest before copying the source.

   ```sh
   python3 deploy/test-templates.py
   python3 deploy/sync-source.py --manifest-only
   python3 deploy/sync-source.py --host YOUR_SSH_ALIAS
   ```

3. On the host, compare the transferred `deploy/source-manifest.json` SHA-256
   with the local digest and verify each file against it before executing any
   transferred scripts. The manifest includes the component README and this
   runbook. Documentation edits can change the digest without changing a running
   image. In the transferred `routebook/` directory, pass the full
   lowercase commit SHA and the local lowercase manifest digest.

   ```sh
   ./deploy/start-runtime.sh --h3-authorized --web-only "$SHA" "$MANIFEST_SHA256"
   ```

   The build repeats the manifest check, rejects extra build inputs and tags
   only the web image. Compose replaces only web with `--no-deps`. The launcher
   checks its image ID and labels `org.opencontainers.image.revision` and
   `routebook.source-manifest-sha256` before probing health. The build stage
   still type-checks shared inputs. No database bootstrap or backend restart runs.
4. Perform step 4 above. Independently compare private HTTPS index and referenced
   bundle bytes against the running web image. Verify the image labels, unchanged
   backend and DB IDs and start times, prior archive rows (allow new arrivals) and
   configuration digests. Record only sanitized results outside Git. To recover
   from a failed web replacement, restore the previous source and web tag from the
   matching receipt and run `./deploy/compose.sh up -d --no-deps web`. Check the
   original web image ID and health. Never restore an older database or re-pair the radio.

## Initial installation

1. Run the [component checks](../README.md#build-and-test) locally. On the
   target verify that this is a new installation. For existing data or devices
   use the paired update path instead.
2. Transfer the reviewed clean source as above, verifying manifest and contents.
   [Source sync](../deploy/sync-source.py) ships selected sources and templates,
   excluding private configuration. Run the remaining host commands from the
   transferred `routebook/` directory.
3. Run `python3 deploy/prepare-config.py` for an unpaired instance. It prepares
   protected backend and UI configuration and a database password, without
   starting services. [Compose](../deploy/compose.sh) defaults to
   `~/.config/routebook` for configuration and `~/.local/share/routebook` for data.
   Preserve both directories across upgrades.
4. Run `./deploy/start-runtime.sh --h3-authorized` only as an authorized
   deployment. Verify private health and the waiting screen. Until paired,
   the UI skips device requests and the public listener refuses ingest.
5. Expose nginx using a tailnet-only HTTPS origin. Keep UI, history, health and SSE private.
6. The existing owner of Cloudflare tunnel/DNS may add a dedicated public HTTPS ingest origin
   targeting loopback 8791. Preserve every unrelated route and deny public read access.
   `assert-cloudflare-plan.mjs PLAN.json POLICY.json` checks the dedicated delta against the
   existing owner's Terraform resource layout. Private POLICY.json contains host, healthHost
   and matrixHost. The example.com hosts in tests/templates are invented, never deployment defaults.
7. Bind only after separate authorization. Preserve configuration and archive
   evidence first. Use the actual persisted radio UUID with [prepare-config.py](../deploy/prepare-config.py)
   and its `--device-id` and `--ingest-origin` options. Supply the approved HTTPS
   origin without a path. The helper adds the binding and writes the private
   Android file. It neither registers the device in PostgreSQL nor reloads
   services. A mismatched binding needs separate investigation.
8. Bootstrap the new device on the matching backend and recreate the application
   containers with the updated files. A restart alone may retain old file
   mounts after atomic replacement. Keep the existing database running.

   ```sh
   ./deploy/compose.sh run --rm --no-deps backend node backend/dist/main.js --bootstrap
   ./deploy/compose.sh up -d --no-deps --force-recreate backend web
   ```

9. Verify the private UI and device reads. Then follow [Android staging](../../docs/ROUTEBOOK.md#private-provisioning)
   using the protected file. Observe normal authenticated ingestion, commit ACK,
   private history and live updates. Never insert synthetic devices or points
   into a production archive.

Backend JSON, database password, Android token and browser map configuration are owner-only
files (0600, directory 0700). Never put an ingest token in UI configuration. Restrict the
MapTiler browser key to the actual UI origin and preserve provider attribution.

Existing deployment evidence stays private. Publishing this source does not deploy it,
change a tunnel, update credentials or certify an installed radio. Database restart tests
use only an explicitly dedicated synthetic database/container. No destructive migration or
automatic rollback system is included.

## Monitoring and diagnosis

Run on the authorized host in the transferred source directory. These read-only
checks report service states and HTTP status without dumping payloads.

```sh
./deploy/compose.sh ps --format '{{.Service}} {{.State}} {{.Health}}'
curl --silent --show-error --fail --max-time 5 --output /dev/null \
  --write-out '%{http_code}\n' http://127.0.0.1:8792/health
```

Expect three running services, a healthy database and HTTP 200. This tests the
local proxy and a database query. Independently check private HTTPS, asset
availability, isolation and actual ingest progress. The launcher checks local
health only. [verify-restart.py](../deploy/verify-restart.py) **restarts all
services** and is restricted to unpaired acceptance. Never use it as monitoring.

| Symptom | Check before taking action |
| --- | --- |
| Health fails | Check database health, storage space, durable WAL settings, protected file permissions, bootstrap status and application compatibility. Do not reinitialize data. |
| Health passes but UI waits | Check whether the operator intentionally left the instance unpaired. Verify matching device registration, private runtime file and container mounts. Do not invent a UUID. |
| Day loads but live is stale | Check the private SSE snapshot and heartbeat, proxy buffering, single backend process, measurement clock and [radio queues](../../docs/ROUTEBOOK.md#diagnose-missing-history). A power event can advance revision without moving the latest GPS point. |
| Summary loads without tiles | Check private map configuration, approved origin, provider access and browser WebGL. Do not send the ingest credential to the browser. |
| Analytics busy or limited | A 429 permits a delayed read. For 422 check dates and reduce the requested period. For 503 check database and worker health. Never replay a place write automatically. |

For a planned isolation check use [test-isolation.py](../deploy/test-isolation.py)
only after independently verifying both destination origins. It reads the
protected backend file and can send authenticated negative probes. Keep all
output private because paths can contain device IDs. Do not include raw
logs, headers, configuration, locations or deployment identifiers in reports.

## Optional backend error reporting

Source publication does not provision SentryBox or deploy Routebook. Qualify an
exact build in isolation before enabling the [five reporting fields](../README.md#backend-error-reporting)
in the existing mode-0600 backend configuration. Use the SentryBox operator's
existing-instance onboarding procedure and a separate backend-only key per
environment. Do not reuse a device token, another application's key or a private
operator hostname. Do not add a browser origin, forwarding or a webhook.
Any ingest-boundary changes require separate authorization.

Record the existing compatible backend image and configuration before changing
either. Do not re-pair the radio or change the UI, data, or routes to enable
reporting. Verify private health and existing read behavior without requesting or
printing a real event, payload or location, and do not induce production faults.
To disable reporting, remove the optional section and recreate only the backend with the updated file.
If rolling back to a build that predates the section, restore its matching
configuration and backend image together. Verify normal health before asking
the operator to revoke only the affected key. Never restore an old GPS database
to reverse an application configuration change.
