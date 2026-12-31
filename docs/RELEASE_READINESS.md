# Release readiness

The current source version is [1.7.0, code 41](RELEASE_1_7_0.md). Check the
[version fields](../app/build.gradle) and [release history](https://github.com/pbuchman/dudu-home/releases)
before preparing another release. A merged documentation PR alone requires no
version change, release, server deployment or device installation.

## Independent checks

| Stage | Evidence to record |
| --- | --- |
| Source PR | Review the actual final diff, user journeys, compatibility, [local tests](LOCAL_DEVELOPMENT.md) and [documentation impact](IMPACT.md). Inspect the staged tree, private denylist results and screenshot pixels. Verify CI on the final PR revision. |
| Main | Confirm the merge SHA and run results on that exact revision. Build any authorized local APK from the reviewed combined source. Keep its version, signature and digest private. |
| Authorized release | Confirm scope and any version-specific hardware prerequisites. Verify the tag points to the reviewed revision and tag CI passes before publishing the release page. List outstanding checks. Publish source only, with no APK, map, secrets, private configuration, evidence archives or signing material. |
| Authorized Routebook rollout | Follow the [Home Dev runbook](../routebook/docs/HOME_DEV.md). Verify what actually changed and check archive, pairing, collector and service health independently. |
| Authorized radio update | Compare the installed functionality with the candidate first. Verify signing identity, idle state, configuration, map and safety state via [operations](OPERATIONS.md). Record the resulting device version separately. |

Do not infer feature equivalence from version codes. A private installation may differ
in what happens after choosing Maps. Public source [suppresses pending media](NAVIGATION.md#launch-and-interaction-with-automation).
If the installed behavior differs, preserve it and resolve the discrepancy before updating.

## Physical evidence still needed

For the public code 41 build the [synthetic comparison](UI_GALLERY.md) documents UI
changes. It does not establish installation, physical readability, touch, GNSS,
vendor firmware or hardware behavior. Track each relevant case separately.

- Observe the first usable GPS fix on a natural departure, including when already
  moving, and verify gate-area priority, a return and a later departure. Check
  actual locality/street selection, drag, hide and restore on the radio.
- Compare cold boot, two successive real vendor sleep/wake cycles and a short stop
  without a counter increase. Preserve evidence before manually opening the app.
  Check Yanosik warnings, audible Spotify and manual menu/Maps priority.
- Verify cancellation during detection, queueing and execution, including notification
  fallback, cleanup and fresh rearming. Keep busy-call protection, multiple phones,
  firmware compatibility and actual gate/robot effects distinct from UI results.
- Keep radio power interpretation diagnostic until audited on the precise firmware.
  The [parking quality target](PARKING_TIME.md) still requires independent labels.

Follow the [acceptance plan](PLAN.md) and [verification ledger](VERIFICATION.md).
The owner confirmed the full departure and later same-day quota skip on installed
code 34 on 2026-10-27. [Stable 1.5.0](RELEASE_1_5_0.md) used that evidence.
It does not establish a separate code 35 installation or acceptance on later builds.
Earlier reports remain attributed to their original versions.
