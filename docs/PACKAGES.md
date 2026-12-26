# Android architecture and installation identity

The [Android module](../app/build.gradle) uses Java 17 and framework Views/XML.
The namespace and application ID are both `com.pbuchman.duduhome`. The
[manifest](../app/src/main/AndroidManifest.xml) defines the exported menu,
the no-display wake entry point, receiver, listener and private activities and service.
Public Java methods are in-process interfaces. The old package requires an explicit
[migration](MIGRATION.md) with new Keystore encryption. Copying ciphertext cannot
move a key between application identities.

## Follow one fix through the app

1. A boot broadcast, package replacement or the configured ignition shortcut can
   request monitoring. `HomeWakeActivity` starts no action. The service observes
   boot and vendor counters independently of the shortcut. See [startup](STARTUP_DIAGNOSTICS.md).
2. `HomeMonitorService` owns the GPS subscription. `HomeDetector` evaluates local
   geometry and `MotionDetector` evaluates driving evidence. The gate area can
   block generic media even before a gate call is ready.
3. `AutomationRuntime` collects qualified work and drains `AutomationCoordinator`
   in priority order. A successful own automatic departure can queue cleaning and
   media. The [scheduler](AUTOMATION_SEQUENCE.md) keeps commands in RAM and
   protects sends with separate durable reservations. The UI can cancel an attempt.
   Reading progress cannot authorize a command.
4. The same fix also feeds independent [trip](WHERE_AM_I.md) and [Routebook](ROUTEBOOK.md)
   consumers. The former checkpoints session totals and resolves names. The latter
   keeps a durable upload queue even while the manual trip is paused. Neither may
   acquire the gate or routine execution lease.

## Find the owner of a change

Paths below are relative to the [Java source root](../app/src/main/java/com/pbuchman/duduhome).

| Package | Start here | Boundary |
| --- | --- | --- |
| `startup`, `location` | `HomeBootReceiver`, `HomeWakeActivity`, `DuduCycle`, `HomeMonitorService`, `DepartureCycle` | A screen change or GPS gap cannot create a new ignition cycle. |
| `automation` | `AutomationRuntime`, `HomeActions`, `ProgressBus`, `DailyCleaning`, `JourneySession` | The executor owns its lease through cleanup. Recreating the UI cannot release it. |
| `gate`, `gate.syu` | `GateCallCoordinator`, `GateNumberStore` | [Raw SYU IPC](TECHNICAL_NOTES.md) controls one paired-phone call. Only this attempt's own call may be cleaned up. |
| `roborock` | `RoutineExecution`, `RoborockClient`, `RoborockStore` | [Direct HTTPS](ROBOROCK.md) sends an existing routine. Cloud acceptance cannot confirm movement. |
| `config`, `navigation` | `PrivateImport`, `NavigationConfig`, `NavigationStore`, `MapsLauncher` | [Complete-file import](NAVIGATION.md) is inert. A manual selection hands off to Maps. |
| `trip` | `TripController`, `TripStore`, `PlaceResolver`, `OfflinePlaces`, `PhotonPlaces` | Distance and time use separate filters. Slow resolution cannot block counting. |
| `routebook` | `Routebook`, `Outbox`, `Uploader`, `PowerOutbox` | GPS and passive [radio observations](RADIO_POWER.md) use separate queues and protocols. |
| `speed` | `SpeedConnection`, `SpeedTestWebEngine` | A manual measurement uses the current default network and a bundled WebView engine. |
| `ui` | `MainActivity`, `NavigationPanel`, `TripActivity`, `SpeedTestActivity`, `AutomationBanner` | Use [shared styles and ownership rules](MATERIAL.md). Passive trip and speed screens yield to automation. |
| `diagnostics` | `Diagnostics`, `RollingJournal`, `QueueBlockers` | [Category-only events](DIAGNOSTIC_JOURNALS.md) stay separate from the private `trip.PlaceTrace` location journal. |

Run the [developer checks](LOCAL_DEVELOPMENT.md) with synthetic fixtures.
Use [operations](OPERATIONS.md) only for explicitly authorized device work.
