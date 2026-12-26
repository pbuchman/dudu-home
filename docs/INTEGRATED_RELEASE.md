# Combined source delivery

Android, the Routebook backend, web UI, deployment tools and synthetic
contracts share one repository. A merged commit identifies a tested source
tree. Record the actual versions of the radio, backend and console separately.
The console can advance without an Android or backend update.

## Choose a delivery path

| Goal | Procedure | Evidence to keep |
| --- | --- | --- |
| Merge a change | Follow [contributor checks](../CONTRIBUTING.md) and [documentation impact](IMPACT.md). For protocol changes use [the integration suites](../routebook/README.md#synthetic-verification) with both old and new queued payloads. | Reviewed head revision, PR checks and the merged revision's own checks. |
| Publish a version | Follow [release readiness](RELEASE_READINESS.md). Review tag checks separately when a tag is authorized. Publish source only under MIT. | Release tag, exact commit and CI results. APK, certificate evidence, maps and installation receipts stay private. |
| Replace only the console | Check compatibility with the actual running backend before using the [web-only procedure](../routebook/docs/HOME_DEV.md#updating-just-the-web-application-on-a-paired-installation). | Web image and bundle match, unchanged backend and database, preserved binding and archive. |
| Change backend or schema | Follow the [paired installation runbook](../routebook/docs/HOME_DEV.md#updating-a-paired-installation). Validate migrations and keep the prior compatible application images. | Verified backup, pre-existing records preserved, private health and read checks, isolated public listener. |
| Update an installed radio | Follow the [guarded updater](OPERATIONS.md). Keep the existing identity, maps, queues and safety state. See [migration](MIGRATION.md) only for the old package. | Private build and installed hashes, signature, idle and preservation checks. Keep hardware observations separate. |
| Bind a new radio | Follow [initial installation](../routebook/docs/HOME_DEV.md#initial-installation) and [private provisioning](ROUTEBOOK.md#private-provisioning) only with explicit authorization. | Existing history intact, correct device and commit acknowledgements, new points visible privately. |

Publishing code does not authorize deployment, device installation, pairing,
credential rotation or external routing changes. The [build workflow](../.github/workflows/check.yml)
tests against synthetic services. It does not publish an APK or update a running
installation.

## Accept the integration

- Confirm the actual installed versions before comparing evidence. During an
  authorized passenger test, distinguish GPS callback, local commit, server
  acknowledgement and display. A healthy server cannot prove live GPS reception.
- For an authorized offline test preserve the maintenance connection. Verify
  that pending counts rise, the newest fix arrives first on reconnection,
  older points drain without duplication and gaps remain visible. Inspect
  [queue diagnostics](ROUTEBOOK.md#diagnose-missing-history) privately.
- Verify that pausing the [manual trip](WHERE_AM_I.md) does not stop the archive.
  Record observed driving, sleep and wake evidence in [verification](VERIFICATION.md).
  Never trigger a call or robot routine as incidental smoke testing.
- Dictation and steering-wheel integration belong to separate software. The
  installer's read-only probe does not establish support for dictation.

For historical releases use the [changelog](../CHANGELOG.md) and versioned
notes such as [1.6.0](RELEASE_1_6_0.md). Older installation candidates and
one-time exceptions in Git history are not update instructions.
