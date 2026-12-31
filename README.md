# Dudu Home

Dudu Home runs on a DUDU7 head unit. It can call a gate through a paired phone,
start a saved Roborock routine, launch navigation and keep a trip counter.
**Routebook** is the companion GPS archive. Its private web console shows
recorded journeys, stops and gaps in coverage.

[Run the demo](#try-routebook) · [Build for Android](#build-for-android) · [Documentation map](docs/README.md) · [Contributing](CONTRIBUTING.md)

![Dudu Home on an emulator with four main actions, three invented navigation slots and the internet test](docs/images/1.7.0/home-speed.png)

On a wide radio the four actions stay on the left. Three destination shortcuts
and the internet test share a column on the right. During a departure the
cancellation command appears below them. [Compare both versions](docs/UI_GALLERY.md#material-3-expressive-comparison).

## Try Routebook

Use a fresh checkout, Node.js 22.12+ on the 22 line or Node.js 24, npm and
a free port 5178. From the repository root, start the web app with the shared
synthetic fixtures. This path needs no radio, database, map key or account.

```sh
cd routebook
unset ROUTEBOOK_RUNTIME_CONFIG
npm ci
ROUTEBOOK_DEMO=1 ROUTEBOOK_FIXTURES_PATH="$PWD/contract/fixtures.json" npm run dev:ui
```

Open [the local console](http://127.0.0.1:5178/). Look for **Dane syntetyczne**
and **Dzień** on 5 October 2026. After loading, expect eight observations,
**0,11 km** and one three-minute stop. **Mapa niedostępna** is expected without
a provider. Open **Scenariusze demonstracyjne** to try a GPS gap. Stop Vite
with Ctrl+C.

![Routebook demo showing eight observations, one three-minute stop and a summary without a map](docs/images/1.7.0/routebook-day.png)

The demo exercises the basic archive. The [desktop and mobile gallery](docs/ROUTEBOOK_GALLERY.md)
uses separate synthetic API responses for journey replay and named places.
See [Routebook setup](routebook/README.md) for PostGIS tests and the backend.

With a connected archive, open **Analizy**. Compare journeys in the table
and choose **Pokaż pomiary**. The map, speed chart and slider follow the same
recorded point. **Wróć do podróży** returns to the selected row.
[See the synthetic example](docs/ROUTEBOOK_GALLERY.md#inspect-a-gap-in-a-journey).

## Build for Android

Use JDK 17, Python 3.11+, Android SDK Platform 36 and Build Tools 35.0.0. Set
`ANDROID_HOME` to the SDK. From the repository root run

```sh
bash scripts/check-routebook.sh
./gradlew assembleDebug assembleDebugAndroidTest lintDebug checkMaterial
```

The first command checks the Java collector against the shared fixtures,
including the v2 acknowledgement. The build produces
`app/build/outputs/apk/debug/app-debug.apk` locally. Follow the
[disposable emulator instructions](docs/LOCAL_DEVELOPMENT.md#android-emulator)
for setup, safety checks and the [Android gallery](docs/UI_GALLERY.md).
Keep test devices separate from real installations.

## What happens on a drive

- **Leaving home.** Qualified movement from a configured parking area can
  request a gate call. The app registers SYU callbacks and checks for a fresh
  idle phone before dialing once. Success requires its own dial, an outgoing
  state and a later idle state. It cannot confirm ringback or gate opening.
- **After that call succeeds.** Automatic departure can continue with Full
  Cleaning, Yanosik and local Spotify playback, even while the car waits.
  Admission to send consumes the automatic cleaning allowance for the Warsaw
  day. A timeout after admission still counts. A return call cannot start
  cleaning. [Trigger and cancellation rules](docs/AUTOMATION_SEQUENCE.md)
- **Manual choices.** Full Mop always requires a tap and its own saved routine.
  A cloud acknowledgement says the request was accepted. The robot may still
  be stationary. A [Maps choice](docs/NAVIGATION.md) suppresses pending media
  startup in this source version. Importing destinations never launches Maps.
- **During the trip.** [Gdzie jestem](docs/WHERE_AM_I.md) counts a manual
  session and shows the street. Hiding the card leaves the session running.
  The independent [Routebook collector](docs/ROUTEBOOK.md) retains pending
  observations when offline. Gaps are unknown time. The manual internet test
  uses the current connection and consumes data.

| Choose a destination | Inspect the full street |
| --- | --- |
| ![Scroll through invented places in one navigation slot](docs/images/1.7.0/navigation-chooser.png) | ![Passive trip screen opened by tapping a long street on the emulator](docs/images/1.7.0/street-full-after-tap.png) |

## Before installing or publishing

The [1.7.0 source release](docs/RELEASE_1_7_0.md) uses Java 17 and Android
framework Views (API 26+). Verify the [device evidence](docs/VERIFICATION.md)
for the exact build and firmware. A newer version number alone cannot establish
compatibility with local changes. Use the [guarded update procedure](docs/OPERATIONS.md)
or the separate [legacy package migration](docs/MIGRATION.md). **Launching
the legacy baseline with a saved number can place a call.**

Publish source only. Keep real destinations, phone numbers, records, credentials,
keys, APKs and map packs private. A merge runs [build and privacy tests](.github/workflows/check.yml)
and [documentation checks](.github/workflows/documentation.yml). It does not
install on a radio, pair a collector or deploy a service.

## License

[MIT](LICENSE): use, modify and redistribute, including commercially, with the license notice.
The independent [FytBt project](https://github.com/PimpinPumpkin/FytBt) corroborates the Binder
approach on related FYT hardware. Roborock request signing was ported from the
[python-roborock implementation](https://github.com/Python-roborock/python-roborock).
Map data is © OpenStreetMap contributors under [ODbL 1.0](https://www.openstreetmap.org/copyright),
independently of the application license. Local map packs are not public repository assets.
Dudu Home is not an official DUDU or Roborock product.
