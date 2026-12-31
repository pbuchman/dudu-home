# Documentation map

[Project and quick start](../README.md) · [Contributing](../CONTRIBUTING.md) · [Change impact](IMPACT.md) · [Decisions](DECISIONS.md)

Start with the task you want to perform. The linked contracts describe the public
source. The [verification ledger](VERIFICATION.md) records observations by build.
A release note describes its own revision only.

## Run or change the software

| Task | Start here | Check your result |
| --- | --- | --- |
| Run a first example | [Synthetic web demo](../README.md#try-routebook) or [Android setup](LOCAL_DEVELOPMENT.md) | [Web frames](ROUTEBOOK_GALLERY.md) or [emulator frames](UI_GALLERY.md) |
| Trace a button or a location event | [Functional contract](FUNCTIONAL.md) and [package owners](PACKAGES.md) | [Queue, media and priority](AUTOMATION_SEQUENCE.md), [progress and cancellation](PROGRESS_UI.md) |
| Change a call or routine | [SYU protocol and limitations](TECHNICAL_NOTES.md), [Roborock credentials and HTTPS](ROBOROCK.md) | [Test matrix](IMPACT.md) and [hardware gaps](VERIFICATION.md) |
| Configure a Maps group | [Complete-file import](NAVIGATION.md) and [empty example](../navigation.example.json) | Verify order and intent with invented destinations. Check actual guidance privately. |
| Change location handling | [Trip, offline map and Photon](WHERE_AM_I.md), [passive power evidence](RADIO_POWER.md) | [Street acceptance](STREET_PANEL_ACCEPTANCE.md), [window sizes](WINDOW_LAYOUT.md) |
| Edit a screen | [Native patterns](MATERIAL.md), [web patterns](../routebook/ui/MATERIAL.md), [artwork](DESIGN.md) | [Native inventory](android-views.json), [web inventory](../routebook/ui/inventory.json) and both galleries |
| Change a GPS message | [Collector](ROUTEBOOK.md), [wire contract](../routebook/contract/CONTRACT.md) and [fixtures](../routebook/contract/fixtures.json) | [Shared checks and PostGIS](../routebook/README.md) |
| Explain a discrepancy in time or distance | [Analytics contract](../routebook/contract/ANALYTICS.md), [parking correction](PARKING_TIME.md) | [Evaluation fixtures](../routebook/tests/parking/README.md), [web UI states](../routebook/ui/README.md) |

## Follow one location update

```text
Android GPS → HomeMonitorService
              ├─ home and motion detectors → guarded queue → action executors
              ├─ TripController → manual totals and address card
              └─ Routebook → private SQLite outbox → HTTPS → PostGIS → web console

Passive radio observations → separate power outbox → optional v2 ingestion
```

[HomeMonitorService](../app/src/main/java/com/pbuchman/duduhome/location/HomeMonitorService.java)
offers the fix to trip and archive processing in nested cleanup blocks even when
automation returns early. The trip and archive have independent state. Pausing
the local timer cannot stop archive collection. The server cannot command the gate
or robot. A single head unit can therefore show a shorter session than the GPS
archive. For a discrepancy, compare session boundaries, original observation
intervals and excluded parking tails separately. Preserve late arrivals.

## Diagnose, update or recover

| Situation | What to do first |
| --- | --- |
| Nothing happened after a wake | Preserve [startup evidence](STARTUP_DIAGNOSTICS.md) before opening the app. Distinguish monitor startup, GPS quality, reservation and execution in the [private journals](DIAGNOSTIC_JOURNALS.md). Check [Yanosik presence](YANOSIK.md) separately. |
| A routine timed out | Treat delivery as uncertain. Follow [routine recovery](ROBOROCK.md). Do not replay a request to test connectivity. |
| Radio configuration or version changed | Identify the installed package and capability set. Follow [operations](OPERATIONS.md) for existing installs and [migration](MIGRATION.md) only for the old ID. The [configuration skeleton](../config.example.json) contains empty fields. |
| Web map empty or server unhealthy | Check the selected day, provider state and [read API](../routebook/ui/README.md), then [service health and recovery](../routebook/docs/HOME_DEV.md). Verify the web and backend revisions separately. Preserve archive and pairing. |
| Prepare a release | [Combined source](INTEGRATED_RELEASE.md), [readiness](RELEASE_READINESS.md), [open work](ROADMAP.md), [acceptance plan](PLAN.md) and [evidence](VERIFICATION.md). Source, deployment, installation and a natural drive are distinct checks. |

## Look up a past change

Use the [decision register](DECISIONS.md) for rationale and the [changelog](../CHANGELOG.md)
for chronology. Historical notes include the [combined baseline](RELEASE_MAIN_20261006.md),
[attempt cancellation](RELEASE_1_3_0_RC2.md), [departure](RELEASE_1_3_0_RC3.md),
[analytics](RELEASE_1_4_0_RC1.md), [timers](RELEASE_1_4_0_RC2.md),
[parking](RELEASE_1_4_0_RC3.md), [street candidate](RELEASE_1_4_0_RC4.md),
[media](RELEASE_1_4_0_RC5.md), [departure candidate](RELEASE_1_5_0_RC1.md),
[1.5.0](RELEASE_1_5_0.md), [1.5.1](RELEASE_1_5_1.md), [1.6.0](RELEASE_1_6_0.md) and [1.7.0](RELEASE_1_7_0.md).
