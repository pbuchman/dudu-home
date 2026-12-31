# App-owned windows and content sizing

## 1.7.0 layout and evidence

[Material 3 Expressive](MATERIAL.md#two-zones-on-the-radio) defines the 2 × 2
action grid and vertical destination list. The menu switches to a scrolling
column when the available width, row height or measured shortcut text no
longer fits. The photograph then moves beside its label. The setup column caps at 600 dp. Edge-to-edge
roots apply safe areas once. The inline banner reveals its cancel action when
it first becomes available. The [current tests](VERIFICATION.md) capture
27 states per profile. Earlier measurements below belong to their original builds.

## Inherited sizing


The current app-owned layout incorporates the code-31 content sizing and the code-38
passive street overlay. Code 31 widened floating and inline automation messages to give
longer Polish text room alongside cancellation. Code 38 adjusts the street card's typography,
background and overflow behavior.

| Surface | Source | Sizing and behavior |
| --- | --- | --- |
| Detection, queued/running media, cancellation and result overlay | `ProgressOverlay`, `ProgressPanel`, `automation_progress_floating.xml` | Up to 560 dp wide inside system-bar/cutout-safe bounds; actual measured height; 20/16 sp text; cancellation beside text when readable width permits, below otherwise. Only overflowing message content scrolls; cancel stays visible and at least 48 dp. |
| Inline progress in focused menu | `automation_progress.xml` | Full host width and 116 dp reserved height in the two-zone menu. Compact mode can expand. The 26/18 sp message scrolls independently of the 76 dp cancel target. |
| Passive street overlay | `TripPresentation`, `TripLocationCard` | Up to 286 dp wide and 112 dp minimum height when space allows. Background is 75% opaque; street text is 18.75 sp and locality 16 sp. First street row is static, and only an overflowing second row uses native marquee. Tap the address for the full view. The 48 dp X remains reachable within safe bounds. |
| Navigation group chooser | `NavigationPanel` | At most 840 dp, or available width minus 32 dp. Less decorative padding/art and 88 dp minimum rows; destination labels/addresses wrap inside a measured scroll area. Full group title can scroll beside a persistent 48 dp X. |
| Settings list | `MainActivity`, `ContentDialogs` | Native list alert up to 600 dp. Platform list scrolling, selection and dismissal remain. |
| Map attribution, location configuration status, media-access explanation/unavailable, empty navigation guidance | `MainActivity`/`NavigationPanel`, `ContentDialogs` | Native message alerts up to 520 dp, capped by actual available width minus 32 dp; native scrolling and buttons remain. |
| Manual trip Reset confirmation | `TripActivity`, `ContentDialogs` | Same bounded native message alert. Reset/Cancel callbacks are unchanged. |
| Menu, number/Roborock setup, action progress/success/error/cooldown | `activity_main.xml` | Full-screen, vertically scrollable content. Below 600 dp available height, smaller action art/indicator and gaps keep ordinary errors and controls together. Text/buttons retain their sizes; oversized content still scrolls. |
| Full passive trip screen | `activity_trip.xml` | Full-screen ScrollView with the complete naturally wrapping address. Address and totals sit side by side when space and type scale allow and stack otherwise. The screen yields to automation. |
| Internet test | `SpeedTestView` | Scrollable native layout with a centered content area up to 820 dp wide. Narrow windows stack the network label and metric rows. The test is foreground-only and closes when another action takes over. |
| Automation/trip notifications, Toast messages, Android permission/settings/document picker | Android/vendor UI | The app supplies content/actions or launches standard system UI. Their container dimensions are owned by Android/DUDU; this change cannot resize Dudu Auto's own windows. |

There are no app-owned PopupWindow instances. All seven native AlertDialog creation sites use
the bounded width helper. Window resizing rechecks native alert reading width; overlay position
and chooser list height remeasure content against available bounds.

## Reproduce the current window checks

Set up the [disposable emulator](LOCAL_DEVELOPMENT.md#android-emulator) and its explicit serial first.

```sh
./gradlew assembleDebug assembleDebugAndroidTest lintDebug
python3 scripts/capture-window-layout.py "$DUDU_EMULATOR_SERIAL"
```

The capture helper refuses physical devices, clears Dudu Home data on the chosen emulator,
changes the display and animation settings and installs the local app/test APKs. It grants no GPS access. The runner uses invented
configuration and renderer states; it does not invoke an action executor or media/Binder/HTTP
transport. It verifies no dial reservation and no action lease. Cancel and X retain distinct roles.
Captures and measurements stay under ignored `build/window-layouts`, including an APK digest.
The five profiles are:

| Profile | Pixels | Density | Font scale |
| --- | --- | --- | --- |
| radio | 2000 × 1200 | 240 dpi | 1.0 |
| radio-large-font | 2000 × 1200 | 240 dpi | 1.6 |
| landscape | 1280 × 720 | 240 dpi | 1.0 |
| compact | 800 × 480 | 160 dpi | 1.0 |
| compact-large-font | 800 × 480 | 160 dpi | 1.6 |

The current suite produces 27 frames per profile, 135 across five profiles. Inspect
captured pixels and accessibility trees for wrapping, clipping and reachable controls.

## Historical code 31 evidence

All five final coordinator-run profiles passed geometry and control checks, producing 105
synthetic captures (21 per profile) from the final local APK. The visible empty first-run capture
clears FLAG_SECURE only in its synthetic fixture. Compact action/error art and spacing are
reduced; ordinary error controls must be visible immediately at normal font, and reachable
by scrolling at enlarged font. The first error viewport and scrolled bottom are both captured.

The initial enlarged-font line-width check counted trailing break whitespace as visible glyphs;
the final harness checks Android's visible line extent (`Layout.getLineMax`) while retaining
complete text/no-ellipsis assertions and detailed width diagnostics. Coordinator visual review
is distinct from automated geometry checks.

Coordinator-run native drag, process restart/restore and resize checks passed, including
2000 × 1200 to 800 × 480. Full SafetyChecks also passes on the final APK at radio-size
normal font with denied GPS, including actual progress/cancellation/350 ms gesture windows
and synthetic transport safety tests. No real robot, media playback or DUDU IPC is exercised.
Physical radio display, touch/drag, vendor overlay policy and real journey/wake acceptance
remain separate and pending. Synthetic renderer success is not execution success.
