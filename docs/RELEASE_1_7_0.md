# Dudu Home 1.7.0

Android package `com.pbuchman.duduhome`, versionCode 41. This MIT source
release includes the Android panel and the private Routebook console.
APKs, signing files, local maps, configuration and GPS archives stay private.

## Material 3 Expressive

- [Radio](MATERIAL.md). On a wide display four primary actions sit beside
  three destinations and the internet test. The reserved progress area
  keeps the controls in place when cancellation appears. A single column
  keeps the commands reachable in smaller windows. Setup, results, trip
  and speed measurement share the dark palette and quiet feedback.
- [Routebook](../routebook/ui/MATERIAL.md). Compare journeys in a table,
  jump to the selected measurements and return to the same row. The map
  and speed chart share the recorded cursor. The history view still covers
  a day or range. Place edits keep their original revision during a refresh.
  A conflict requires an explicit decision before a write.
- [Before and after](UI_GALLERY.md#material-3-expressive-comparison).
  The examples use synthetic data. The [ledger](VERIFICATION.md) records
  the test environment and remaining hardware checks.

## Independent delivery checks

The call guards, manual-only Mop, cancellation boundaries, action timers,
collector and wire contract remain in effect. Preserve installed behavior
when considering any later [device update](OPERATIONS.md). Version numbers
alone cannot confirm equivalence with a private build. Installation, driving,
wake behavior, physical calls and robot actions remain unverified for code 41.

Only the Routebook web application needs a rollout on an existing compatible
installation. Follow the [paired web update](../routebook/docs/HOME_DEV.md).
Keep the existing backend, database, pairing and configuration. Verify the
served assets and data independently of source publication. No migration of
stored observations or new radio pairing is required.
