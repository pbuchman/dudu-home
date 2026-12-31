# Build and test Dudu Home

Start at the repository root in a full Git checkout. Use invented data, a disposable
emulator and the checked-in fixtures. No account, phone, GPS recording, map pack, radio,
cloud pairing or deployment is needed. The [documentation map](README.md) links to the
user journeys and [package guide](PACKAGES.md). For the backend and web app use the
[Routebook setup](../routebook/README.md).

## First check with only JDK 17

```sh
java -version
javac -version
bash scripts/check-detector.sh
```

This compiles the production Java detectors and scheduler in `build/detector`. Expect
passing departure, return, motion, scheduling, gate-priority and continuation checks.
A failing assertion exits nonzero. These checks exercise admission rules without dialing,
sending a robot command or starting a media app.

## Android build

Use JDK 17, Python 3.11+ and the Android SDK. Set `JAVA_HOME` to that JDK. Set
`ANDROID_HOME` to the SDK root (on a typical Mac, `$HOME/Library/Android/sdk`).
If `ANDROID_SDK_ROOT` is set, point both variables at the same installation.
Use Android Studio's SDK Manager or the installed command-line tools. With
`sdkmanager` on PATH and the required licenses accepted, run the following.

```sh
sdkmanager 'platform-tools' 'platforms;android-36' 'build-tools;35.0.0'
./gradlew assembleDebug assembleDebugAndroidTest lintDebug checkMaterial
```

The first build downloads the pinned Gradle wrapper and Android plugin dependencies.
Expect `BUILD SUCCESSFUL`, a debug APK at `app/build/outputs/apk/debug/app-debug.apk` and
the instrumentation APK at `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk`.
These are local artifacts. A new developer's debug key is suitable for a new emulator.
It cannot replace the maintainer's signing identity. Keep both keys and APKs out of Git.
The [Gradle module](../app/build.gradle) defines the application ID, SDK levels and version.

## Host regression suite

Run these from the root with JDK 17 and Python. To include real parsing of synthetic
OpenStreetMap data, use a virtual environment and install `osmium==4.3.1` as in
[CI](../.github/workflows/check.yml). Without it, some map tests report skips.
The progress comparison reads commit `911d18b` from local Git history. A shallow clone
or a source ZIP can build the app but cannot run that comparison without this history.

```sh
python3 -m venv build/map-tools
. build/map-tools/bin/activate
python3 -m pip install osmium==4.3.1
bash scripts/check-trip.sh
bash scripts/check-diagnostics.sh
bash scripts/check-routebook.sh
bash scripts/check-detector.sh
python3 scripts/check-progress.py
python3 scripts/test-private-tools.py
python3 scripts/test-navigation.py
python3 scripts/test-public-tree.py
python3 scripts/test-fresh-installer.py
python3 scripts/test-radio-update.py
python3 scripts/test-update-cleanup.py
python3 scripts/check-public-tree.py --working-tree --all-history
```

The radio update tests use simulated discovery, devices and installation. Messages
about a verified physical radio or an installed APK come from these fixtures.
They provide no evidence of a connected device or an actual installation.

The diagnostics script includes the Python collector tests. The Routebook script checks
the radio's Java protocol against shared fixtures. Run the separate server, database and
browser checks in the component guide. Public scans cannot check private values or pixels.
Follow the [contribution checklist](../CONTRIBUTING.md) before publication.

The public-tree check reads binary objects with one `git cat-file --batch`
process. It checks each object ID, type, byte count and terminator, compares
the commit set with `git rev-list --all` and inspects every revision's paths.
A missing object or a changing commit set fails the check. Repair the local
checkout or finish the concurrent Git operation before repeating both scans.
The local [private configuration check](NAVIGATION.md#privacy-and-verification)
and manual pixel review still apply.

## Android emulator

Create a new phone AVD in Android Studio Device Manager with API 36, a host-compatible
system image and a working WebView. Use a portrait-native profile that can rotate to
landscape. Boot and unlock it. Do not sign in, provision any service or grant location.
The full suite grants overlay and notification access, clears Dudu Home data and
clears emulator logcat. These commands also change display, rotation and power settings.
Never run them on a physical device or a shared emulator.

```sh
export PATH="$ANDROID_HOME/platform-tools:$PATH"
adb devices | awk '$1 ~ /^emulator-[0-9]+$/ && $2 == "device" {print $1}'
```

Replace the example serial with the intended device from that list. Check the first
two results are both `1` before proceeding. **Always set the serial**. Otherwise the
full suite can select the first emulator or try to start an AVD named `medium_phone`.

```sh
export DUDU_EMULATOR_SERIAL=emulator-5554
adb -s "$DUDU_EMULATOR_SERIAL" shell getprop ro.kernel.qemu
adb -s "$DUDU_EMULATOR_SERIAL" shell getprop sys.boot_completed
```

The horizontal drag test needs room on the launcher. A stock phone AVD can return
to portrait there. Lock landscape and use the radio-size profile at default text scale.

```sh
adb -s "$DUDU_EMULATOR_SERIAL" shell wm fixed-to-user-rotation enabled
adb -s "$DUDU_EMULATOR_SERIAL" shell wm user-rotation lock 1
adb -s "$DUDU_EMULATOR_SERIAL" shell wm size 1200x2000
adb -s "$DUDU_EMULATOR_SERIAL" shell wm density 240
adb -s "$DUDU_EMULATOR_SERIAL" shell svc power stayon true
adb -s "$DUDU_EMULATOR_SERIAL" shell wm dismiss-keyguard
./scripts/run-emulator-check.sh
```

Expect a `PASS:` instrumentation result, captures in `build/ui-checks/`, then the
first-run gate number form with no call started. The runner also checks that the
synthetic menu survives a process restart. A mock HTTP connection exercises routine
cancellation and cleanup without contacting a robot. The emulator has no SYU service.

For an installer change, run the following after the full suite, while both APKs are
installed. The test substitutes the radio-specific idle source on the verified
emulator. It exercises the configuration CLI, package replacement, import and safety
state. It cannot certify the physical radio's idle probe.

```sh
python3 scripts/test-install-emulator.py "$DUDU_EMULATOR_SERIAL"
```

For compact street layout, run the focused test last or use another disposable AVD.
CI exercises this path on API 33. A pass reports `PASS: focused trip marquee`.

```sh
bash scripts/run-trip-overlay-check.sh "$DUDU_EMULATOR_SERIAL"
```

For UI work follow [Material 3 Expressive](MATERIAL.md) and [gallery reproduction](UI_GALLERY.md).
Run `python3 scripts/test-capture-profiles.py` to check the release folder
against the installed version and code. Use `--release` for 1.7.0 / 41.
Keep the historical 1.6.0 / 40 output separate. Run the five window profiles
on a disposable emulator and compare keyboard and cancellation behavior with
animations enabled and disabled. A static capture alone cannot verify timing.
For the internet test use the emulator's local HTTPS fixture. An explicit live
measurement uses real network data. Keep the [Cloudflare license](../app/src/main/assets/speed/LICENSE.cloudflare-speedtest)
and verify the distribution when replacing the bundled client.

## Diagnose the first failing step

| Symptom | Next check |
| --- | --- |
| SDK missing or compilation fails | Compare `./gradlew --version` with `javac -version`, then confirm Platform 36 and Build Tools 35.0.0 are in the same SDK used by the scripts. |
| Baseline source unavailable | Check `git show -s --oneline 911d18b` in the full public repository. Do not replace it with a newer baseline to make the comparison pass. |
| Instrumentation missing or stale | Rebuild both APKs, confirm the explicit emulator finished booting and use a clean AVD. Keep display-dependent suites sequential. |
| Missed departure on a radio | Preserve the failed state. Use [read-only capture](OPERATIONS.md#read-only-failure-capture-before-opening-or-updating-the-app) before opening the menu or updating. Follow [startup diagnosis](STARTUP_DIAGNOSTICS.md). |

A passing build or test suite does not establish hardware acceptance. Record which
revision, environment, skipped checks and observable outcomes support each claim in the
[verification ledger](VERIFICATION.md). See [release readiness](RELEASE_READINESS.md)
for independent source, server and radio checks.
