# Private Routebook deployment

Runtime configuration and data stay outside Git. Linux Docker hosts use deploy/compose.yaml.
Backend listens on loopback 8791 (ingest) and 8794 (private reads), nginx on 8792 (private
UI/API/SSE), PostgreSQL on 8793. Check host inventory before assigning these ports.

## Updating an existing paired installation to 1.4

For the explicitly approved 1.4.0-rc3 parking-time rollout, the owner waived a new backup.
Skip step 2's source/configuration copies and database dump for that rollout. Record only
configuration digests/permissions, existing source/image identifiers and raw-archive count
and digest evidence in a private receipt. Preserve incoming measurements; the event-table
migration is additive. Retain old application images for rollback, never restore an older
database over newly received points. All other deployment/verification steps still apply.
Power interpretation profiles remain empty until separate hardware acceptance, so existing
configuration and pairing require no changes to use historical estimates.

Use the reviewed merged release revision. Do not run pairing/provisioning again and do not
change public ingest, tailnet routes, device identity, credentials or the raw archive.

1. Record current source-manifest and backend/web image IDs. Preserve the old images under
   rollback tags before building the replacement images. Check available memory: bounded
   maximum-size analytics requires at least 1.5 GiB available for the application.
2. Create an owner-only backup directory (0700) outside the runtime/source tree. Save the
   current source and configuration (files 0600), a custom-format PostgreSQL dump and a
   private receipt. Verify dump readability with pg_restore and record checksums. Retain
   archive identity/count evidence and configuration hashes for the post-update comparison.
3. Transfer reviewed source with sync-source.py, which preserves unrelated destination
   files. Verify its source-manifest checksums on the host. Run start-runtime.sh with the
   authorized deployment flag. Bootstrap adds only metadata/place tables; existing raw
   point schema and ingest protocol remain compatible.
4. Verify private HTTPS health, existing v1 history/latest and analytics/detail/place reads,
   browser navigation and map rendering. Compare preserved archive and configuration
   evidence. Do not create synthetic points or place labels in the production database.
5. If health or archive/configuration checks fail, restore the previous source and select
   the preserved backend/web images, then recreate only those services. The additive
   metadata tables can remain: the old application ignores them. Do not drop tables or
   restore the entire database over new incoming points as an automatic rollback.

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
   transferred scripts. In the transferred `routebook/` directory, pass the full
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

1. From routebook/, run `npm ci`, `npm run build`, `npm test` and deployment template tests.
2. Transfer reviewed source with `python3 deploy/sync-source.py --host YOUR_SSH_ALIAS`.
   Existing destination files are preserved; no runtime configuration or private evidence is sent.
3. On the host, run `python3 deploy/prepare-config.py` for an unpaired web-only instance.
   It preserves existing credentials and configuration; it does not start services.
4. Run `./deploy/start-runtime.sh --h3-authorized` only as an authorized deployment operation.
5. Expose nginx using a tailnet-only HTTPS origin. Keep UI, history, health and SSE private.
6. The existing owner of Cloudflare tunnel/DNS may add a dedicated public HTTPS ingest origin
   targeting loopback 8791. Preserve every unrelated route and deny public read access.
   `assert-cloudflare-plan.mjs PLAN.json POLICY.json` checks the dedicated delta against the
   existing owner's Terraform resource layout. Private POLICY.json contains host, healthHost
   and matrixHost. The example.com hosts in tests/templates are invented, never deployment defaults.
7. After installation, read the real radio installation UUID and run prepare-config.py with
   `--device-id UUID --ingest-origin https://YOUR_INGEST_HOST`. Import its private provisioning
   file using the Android helper. Preserve the existing database, token and device identity.
8. Verify authenticated real ingest, commit ACK, private history and live updates; never insert
   fictitious devices into the production archive for a smoke test.

Backend JSON, database password, Android token and browser map configuration are owner-only
files (0600, directory 0700). Never put an ingest token in UI configuration. Restrict the
MapTiler browser key to the actual UI origin and preserve provider attribution.

Existing deployment evidence stays private. Publishing this source does not deploy it,
change a tunnel, update credentials or certify an installed radio. Database restart tests
use only an explicitly dedicated synthetic database/container. No destructive migration or
automatic rollback system is included.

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
To disable reporting, remove the optional section and restart only the backend.
If rolling back to a build that predates the section, restore its matching
configuration and backend image together. Verify normal health before asking
the operator to revoke only the affected key. Never restore an old GPS database
to reverse an application configuration change.
