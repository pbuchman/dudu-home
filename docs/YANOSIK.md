# Yanosik startup and Spotify handoff

The [scheduler](AUTOMATION_SEQUENCE.md) can queue media after a successful own
automatic departure call, including at a standstill, or after qualified driving.
The second path needs no home configuration. The gate area, manual UI, Maps,
queue deadlines and current journey cycle still apply. A sent Yanosik launch
allows ten seconds before Spotify. A skipped Yanosik does not block Spotify.
Neither path requests HOME or restores a previous application.

## Decide whether to launch

Grant notification access from **Ustawienia > Yanosik i Spotify: dostęp**.
Android grants broad access. [YanosikPresence](../app/src/main/java/com/pbuchman/duduhome/automation/YanosikPresence.java)
reads a fresh active snapshot, filters to the exact package and checks
`FLAG_FOREGROUND_SERVICE`. It never uses notification contents or actions.
The listener itself cannot start monitoring or dispatch work. The same grant
supports [local Spotify control](AUTOMATION_SEQUENCE.md#spotify-transport).

| Observed state | Behavior |
| --- | --- |
| `WORK_DETECTED` | Skip the launch. The service notification alone cannot prove working warnings. |
| `NO_WORK_SIGNAL` | Resolve the launcher for `pl.neptis.yanosik.mobi.android`. Request one launch if available and admitted. |
| `UNKNOWN` | Skip with brief feedback. Access may be absent, disconnected, lost mid-read or the snapshot unavailable. |

[YanosikLauncher](../app/src/main/java/com/pbuchman/duduhome/automation/YanosikLauncher.java)
checks presence and resolves the launcher **before** claiming permission to send.
The coordinator binds the reservation to the boot and vendor cycle. An uncancelled
terminal result can consume the opportunity even if no launch occurs. A missing
app, launch exception or silent Android background denial does not trigger a retry.
A new grant, a traffic stop or process restart cannot renew a consumed attempt.

Yanosik and Spotify share [one cancellable group](AUTOMATION_SEQUENCE.md#user-cancellation).
Cancelling before a target sends preserves that target's reservation opportunity.
Cancelling after launching Yanosik prevents a pending Spotify request but leaves
Yanosik open. The cancelled occurrence stays suppressed in RAM. Its
[diagnostic history](DIAGNOSTIC_JOURNALS.md) can survive restart independently.

## Diagnose an apparent missed launch

1. Preserve [startup evidence](STARTUP_DIAGNOSTICS.md) before opening the app.
   A vendor force-stop can leave no monitor. Verify the ignition shortcut, service,
   GPS delivery and observed boot/wake counter separately.
2. Check motion evidence, gate precondition, cancellation baseline, manual Maps,
   queue expiry and each target's reservation. Inspect the listener state and
   whether a launch was requested, skipped or denied.
3. Separately check the actual foreground app, Yanosik warnings and audible
   Spotify. A launch request cannot prove visibility or audio. Do not retry
   real calls or reset preferences to test media.

The optional `PACKAGE_USAGE_STATS` special access only supplies a diagnostic
category and age band for a recent foreground app. [RecentForegroundApp](../app/src/main/java/com/pbuchman/duduhome/automation/RecentForegroundApp.java)
checks up to 256 events in a 30-second window. Missing access, ambiguous data,
a locked device or a noninteractive screen can leave the result unknown.
It never decides whether to launch an app.

## Why these checks exist

The September 2026 radio investigation found that launching behind the current
task could still bring the dashboard forward. Later releases briefly requested
the desktop. The Spotify handoff replaced that approach in 0.5.6. A separate
first-wake problem on code 11 was caused by a missing cold-start baseline.
The [cycle reader](STARTUP_DIAGNOSTICS.md) distinguishes a complete empty
observation from a failed read.

The [verification ledger](VERIFICATION.md) records real Yanosik service skips,
warnings, a code 13 local Spotify session and owner-confirmed audio on code 34.
They do not certify every future firmware or pair of wake cycles. See
[remaining hardware checks](RELEASE_READINESS.md) and the
[Android listener lifecycle](https://developer.android.com/reference/android/service/notification/NotificationListenerService).
