# Application gallery

[Documentation map](README.md) · [Routebook desktop and mobile](ROUTEBOOK_GALLERY.md) · [Reproduce the Android captures](#reproduce-the-android-captures)

## Current 1.7.0 gallery

The screens below come from Dudu Home code 41 running on a disposable Android 16
emulator with invented inputs. The app uses its normal Android Views. The tests
supply action states without calling a phone, sending a routine, opening Maps
or controlling a music player. [Radio acceptance](VERIFICATION.md) is separate.

### Choose an action or a destination

On the wide display, read the four actions in two rows on the left. The right
column ends with the internet test. The shortcuts above it show all three [navigation states](NAVIGATION.md). **Cel pokazowy**
would open Maps directly. **Sport** opens a chooser. **Miejsce 3** is empty.

![Home with four main actions, three navigation slots and the internet test](images/1.7.0/home-speed.png)

| Open Ustawienia to configure the app | Open Sport to see the three destinations |
| --- | --- |
| ![Settings offers phone, robot, location, media, destination import and map information](images/1.7.0/settings-menu.png) | ![Destination chooser with three fictional venues in saved order and a close button](images/1.7.0/navigation-chooser.png) |

### Read an action result

Saving the gate number starts a 60-second block. Expiry never starts a call.
If the phone is unavailable, the user can close the error or explicitly retry.
A routine request can reach the cloud even when the response is lost. Check the
Roborock app before another attempt. See the [action contract](FUNCTIONAL.md).

| Gate cooldown with 45 seconds left | Phone unavailable |
| --- | --- |
| ![Gate screen asking the user to wait before trying again](images/1.7.0/gate-cooldown.png) | ![Phone not connected error with Retry and Close](images/1.7.0/gate-error.png) |
| **Full Cleaning request accepted** | **Manual Full Mop outcome unknown** |
| ![Full Cleaning confirmation directs the user to Roborock to check progress](images/1.7.0/cleaning-accepted.png) | ![Full Mop warning that the command may have arrived despite a missing confirmation](images/1.7.0/routine-uncertain.png) |

### Cancel an attempt

**Anuluj tę próbę** acts on the [current attempt](PROGRESS_UI.md). The first
frame shows motion detection before a gate call. The second shows the media
group during a resume request. Cancellation cannot undo an external command
already sent. Each frame uses an independent example.

| Departure detection | Media resume |
| --- | --- |
| ![Inline banner checks three seconds of movement and offers cancellation](images/1.7.0/detection-departure.png) | ![Yanosik and Spotify banner shows resume in progress and a cancel button](images/1.7.0/spotify-resuming.png) |

### Read a street and check the connection

The map is drawn by the test APK. The location card keeps its first street row
fixed. Tapping the scrolling row opens [Gdzie jestem](WHERE_AM_I.md) with the
full name, session time and distance. The speed test uses real WebView requests
against a local HTTPS fixture. Its readings describe loopback performance only.

| Street fits in two rows | Full view after tapping the longer example |
| --- | --- |
| ![Two static street rows over an invented road diagram](images/1.7.0/street-two-line.png) | ![Passive trip view with the complete long street, distance, timer, pause and reset](images/1.7.0/street-full-after-tap.png) |
| **Long street, first frame** | **Same street, later frame** |
| ![First capture of the scrolling second street row](images/1.7.0/street-marquee-a.png) | ![Second row scrolled left while the first row stays fixed](images/1.7.0/street-marquee-b.png) |
| **Local measurement in progress** | **Local result** |
| ![Synthetic download measurement with an active Cancel button](images/1.7.0/speed-running.png) | ![Synthetic local download, upload and latency readings with repeat and return actions](images/1.7.0/speed-result.png) |

## Material 3 Expressive comparison

Both columns use the same synthetic scenarios. The radio is 2000 × 1200 at
240 dpi. Each home screen offers eight actions or shortcuts without scrolling.
On the right the four primary actions now fill two rows. A reserved region
keeps them still when the departure banner appears.

| 1.6.0 · code 40 | 1.7.0 · code 41 |
| --- | --- |
| ![Four actions above a strip of shortcuts](images/1.6.0/home-speed.png) | ![Four primary actions beside a list of shortcuts](images/1.7.0/home-speed.png) |
| ![Earlier settings list](images/1.6.0/settings-menu.png) | ![Six settings rows over the new two-zone menu](images/1.7.0/settings-menu.png) |
| ![Earlier keyboard selection inside a journey](images/1.6.0/routebook-replay.png) | ![Selected point shared by the adjacent map and speed chart](images/1.7.0/routebook-replay.png) |

See the [Routebook gallery](ROUTEBOOK_GALLERY.md) for the fixtures and
[verification ledger](VERIFICATION.md) for test scope. The older frames
come from the preserved [1.6.0 release record](images/1.6.0/manifest.json)
and [journey record](images/1.6.0/journeys.json).

## Reproduce the Android captures

Follow [Android setup](LOCAL_DEVELOPMENT.md#android-emulator) and put OpenSSL 3
on your PATH. Use a disposable, booted API 36 emulator with validated Wi-Fi,
no accounts, no private files and no location grant. Unlock it and keep the
display awake. Select the actual emulator serial below. **Both commands clear
the app and test package data and change display settings on the emulator.**
Run from the repository root.

```sh
export DUDU_EMULATOR_SERIAL=emulator-5554
python3 scripts/capture-readme.py "$DUDU_EMULATOR_SERIAL" --journeys
python3 scripts/capture-readme.py "$DUDU_EMULATOR_SERIAL" --release
```

Run `python3 scripts/test-capture-profiles.py` before recording a release.
The runner rejects mismatched codes or unknown versions. Both capture tools
check for system error windows before and after instrumentation. Discard
obscured output and repeat on a healthy emulator. Still review every frame. The 1.6.0 / 40
records remain available in [their original directory](images/1.6.0).

The [runner](../scripts/capture-readme.py) sets 2000 × 1200 px, 240 dpi,
pl-PL and standard text. It checks the emulator, installed APK hashes, dimensions
and capture sources. Expect eight verified captures followed by seven.

| Output under `build/ui-checks/` | What to inspect | Published record |
| --- | --- | --- |
| `gallery-journeys/` | Eight selected [action and navigation fixtures](../app/src/androidTest/java/com/pbuchman/duduhome/GalleryChecks.java). Only these frames from the wider suite belong in this guide. | [journeys.json](images/1.7.0/journeys.json) |
| `gallery-1.7.0/` | [Menu and street tap-through](../app/src/androidTest/java/com/pbuchman/duduhome/GalleryReleaseChecks.java) plus two [speed frames](../app/src/androidTest/java/com/pbuchman/duduhome/speedqa/SpeedIntegrationChecks.java). The temporary build trusts the loopback certificate. The runner restores the standard APKs. | [manifest.json](images/1.7.0/manifest.json) |

Check every PNG at full size for clipping, notifications, private text and
metadata. Both speed frames must say **Pomiar syntetyczny · serwer lokalny**.
Expect the clock, scrolling position and timing values to vary. Copy only
approved PNGs and their matching manifests into the versioned directory.
Rename the journeys output's `manifest.json` to `journeys.json` so it cannot
overwrite the release record. Review alt text and the rendered README and
gallery, then run the [publication checks](../CONTRIBUTING.md). Never copy an
APK, an entire build folder or unreviewed output.

## Material 3 comparison

The original menu comes from 1.5.1. The setup comparison uses e88712b and
code 40, with the same empty submission. Reproduce the 1.6.0 form on that revision using
`window-invalid.png` in the radio profile of the [window tests](MATERIAL.md#runnable-examples-and-checks).
Both web captures use the same synthetic diary, desktop viewport and dark
preference. The previous console stayed light. The map provider is deliberately
absent. See the [web matrix](../routebook/ui/MATERIAL.md#verification) and
[measurements](VERIFICATION.md).

| Before | After |
| --- | --- |
| ![Earlier four actions and shortcuts](images/1.5.1/home-speed.png) | ![Photographic actions and shortcuts](images/1.6.0/home-speed.png) |
| ![Original empty validation error](images/1.6.0/number-before.png) | ![Error below the outlined field](images/1.6.0/number-after.png) |
| ![Original synthetic diary](images/1.6.0/diary-before.png) | ![1.6.0 synthetic diary in dark mode](images/1.6.0/diary-after.png) |

## 1.5.1 gallery

Captured at 2000 × 1200, 240 dpi, pl-PL app locale and font scale 1.0. The menu, street card
and passive trip screen use the standard source build of **1.5.1 / code 38**. The three card
images use an invented street plan drawn by the test APK. The full screen followed a tap on
the scrolling row. The trip names and totals are synthetic renderer inputs.

![Dudu Home menu with the Test internetu shortcut](images/1.5.1/home-speed.png)

| Speed test in progress | Completed speed test |
| --- | --- |
| ![Running measurement labeled Pomiar syntetyczny · serwer lokalny](images/1.5.1/speed-running.png) | ![Result labeled Pomiar syntetyczny · serwer lokalny](images/1.5.1/speed-result.png) |

The speed screens show real WebView measurements against a controlled loopback HTTPS server.
The fixture app adds emulator-only trust for the temporary certificate. Instrumentation
replaces the provider label with **Pomiar syntetyczny · serwer lokalny** in both captures.
The values describe the fixture run. The [manifest](images/1.5.1/manifest.json) records the
installed standard and fixture APK hashes separately, along with the base commit, working-tree
status, build and capture source digest, emulator build fingerprint and PNG hashes.

| Two fitting street rows | Full passive view after tapping the scrolling street |
| --- | --- |
| ![Static two-line street above a synthetic map](images/1.5.1/street-two-line.png) | ![Full passive screen showing the complete long street](images/1.5.1/street-full-after-tap.png) |

| Same overflowing street, first frame | Same overflowing street, later frame |
| --- | --- |
| ![First marquee frame with fixed first row](images/1.5.1/street-marquee-a.png) | ![Later marquee frame with the second row further along](images/1.5.1/street-marquee-b.png) |

To reproduce this historical gallery, check out v1.5.1 first. Use a dedicated API 36 emulator.

```sh
python3 scripts/capture-readme.py emulator-5554 --release
```

The runner builds and installs the app and test APKs, clears their emulator data and applies
the capture settings. It requires the normal Android build environment, OpenSSL and an
emulator with validated Wi-Fi. GPS permission stays off. It compares screenshot pixels
across street frames, verifies the tap-through and checks each PNG's dimensions and each
installed APK hash. The output is in `build/ui-checks/gallery-1.5.1`. Review all pixels
before copying captures into `docs/images/1.5.1`.

## Historical street layout prepared for 1.3.0-rc2

These reviewed synthetic captures show the October 9 layout. A long street was readable
without tapping; extreme overflow exposes **Pełna nazwa**; the full passive screen retains
unlimited lines. They were captured during implementation before the version bump, using
`1.3.0-rc1` / code 21 with local changes over `c04a686`. The [capture manifest](images/cancellation/manifest.json)
records the exact APK hash and dirty-tree provenance. They are not captures of a code 22
rebuild and do not prove physical radio readability or touch behavior.

| Wrapped long street | Overflow with full-name action |
| --- | --- |
| ![Full invented long street in location card](images/cancellation/trip-overlay-long-name.png) | ![Invented extreme street name with visible expansion button](images/cancellation/trip-overlay-overflow.png) |

![Full passive street screen with invented long names](images/cancellation/trip-long-names.png)

**Anuluj tę próbę** is now available for detection, queued and running work, including a
notification fallback. The current control behavior is documented in [PROGRESS_UI.md](PROGRESS_UI.md)
and covered by synthetic instrumentation. The older automation screenshots below predate
that control and should not be interpreted as the current cancellation UI.

## Historical full-app gallery: 1.2.0-rc1

The remaining images are the earlier full-app baseline, including its old two-line street
overlay and observational automation banners. Captured at 2000 x 1200, density 240, Polish
locale and font scale 1.0. The [historical capture manifest](images/current/manifest.json) records
its exact APK hash, base commit and dirty-tree flag. The original PNGs and manifest remain historical. To generate the same broad set of fixture
screens with the current app, run `python3 scripts/capture-readme.py emulator-5554` without
`--release`. Its output in `build/ui-checks/gallery` reflects the current implementation.

### Historical home and navigation

#### Home complete

![Home complete](images/current/home-complete.png)

#### Navigation chooser

![Navigation chooser](images/current/navigation-chooser.png)

#### Navigation empty all

![Navigation empty all](images/current/navigation-empty-all.png)


### Historical gate

#### Gate executing

![Gate executing](images/current/gate-executing.png)

#### Gate success

![Gate success](images/current/gate-success.png)

#### Gate error

![Gate error](images/current/gate-error.png)

#### Gate cooldown

![Gate cooldown](images/current/gate-cooldown.png)

#### Gate setup empty

![Gate setup empty](images/current/gate-setup-empty.png)


### Historical cleaning and setup

#### Cleaning accepted

![Cleaning accepted](images/current/cleaning-accepted.png)

#### Mop accepted

![Mop accepted](images/current/mop-accepted.png)

#### Routine uncertain

![Routine uncertain](images/current/routine-uncertain.png)

#### Robot setup empty

![Robot setup empty](images/current/robot-setup-empty.png)

#### Settings menu

![Settings menu](images/current/settings-menu.png)

#### Media access

![Media access](images/current/media-access.png)


### Historical automation and media

#### Detection departure

![Detection departure](images/current/detection-departure.png)

#### Detection return

![Detection return](images/current/detection-return.png)

#### Detection cleaning

![Detection cleaning](images/current/detection-cleaning.png)

#### Detection yanosik

![Detection yanosik](images/current/detection-yanosik.png)

#### Yanosik requested

![Yanosik requested](images/current/yanosik-requested.png)

#### Yanosik already running

![Yanosik already running](images/current/yanosik-already-running.png)

#### Spotify resuming

![Spotify resuming](images/current/spotify-resuming.png)

#### Spotify playing

![Spotify playing](images/current/spotify-playing.png)


### Historical trip session

#### Trip off

![Trip off](images/current/trip-off.png)

#### Trip active

![Trip active](images/current/trip-active.png)

#### Trip paused

![Trip paused](images/current/trip-paused.png)

#### Trip finished

![Trip finished](images/current/trip-finished.png)

#### Trip no map

![Trip no map](images/current/trip-no-map.png)

#### Trip no gps

![Trip no gps](images/current/trip-no-gps.png)

#### Trip long names

![Trip long names](images/current/trip-long-names.png)


### Historical background and priority

#### Trip overlay

![Trip overlay](images/current/trip-overlay.png)

#### Trip notification

![Trip notification](images/current/trip-notification.png)

#### Trip automation priority

![Trip automation priority](images/current/trip-automation-priority.png)

The navigation hero includes a single destination, a multi-destination group and an empty slot. The chooser and all-empty screen cover their alternate states. Settings and setup images cover entry to private configuration; the automated installer test verifies encrypted import without publishing private configuration screens.
