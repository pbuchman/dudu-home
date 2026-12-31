# Material 3 Expressive in Dudu Home

Start with [the product contract](FUNCTIONAL.md) and [brand assets](DESIGN.md).
Android uses framework Views/XML on API 26+, Java 17 and a fixed automotive night
scheme. The private React console has [its own adapter](../routebook/ui/MATERIAL.md).
The invisible speed probe WebView is a measurement engine with no user interface.

## Acceptance plan

Use the [pre-Expressive tree](https://github.com/pbuchman/dudu-home/commit/1b22120ba3a7f5fdcf58b561d56c62a1eddc3003) as baseline.
No usage telemetry exists. Reproduce the first-run gate
setup, invalid submit twice, correction, Save, menu, Settings, edit and Cancel.
This covers the highest-consequence setup without dialing. Preserve one Save,
two activations to reopen the form, one to return, four primary actions and four
shortcuts above the fold at 2000 × 1200 px, 240 dpi and standard type. Preserve
three readings on the speed result and all 12 destinations via scrolling. Keep
48 dp minimum active targets, 76 dp for full cancellation and 56 dp for session
commands. Use 4.5:1 for text, 3:1 for boundaries and focus. Keep the two existing
row sizes on the address card. Compare the same synthetic windows on API 36 at
radio size, 800 × 480 dp and enlarged text. Keep the platform dark theme in
both system modes to avoid changing driving luminance. No dynamic wallpaper tint.

Use the same title, supporting copy, outlined field, inline validation, filled
submit and return action on both secret forms. Keep secure-window flags and
the input owner's keyboard, save and recovery semantics. Preserve the existing
sand, mint and sky task associations, the navy gradient and the home symbol.
Use a higher tonal surface for sheets and dialogs. Reserve error colors for
failure, keep action artwork separate from proof of success.

## Find the owner

Use [android-views.json](android-views.json) for native entries including background
windows and external boundaries. Each row has an entry, source, template, identifying
bindings, recovery and a test. Resolve source relative to the
[Java package](../app/src/main/java/com/pbuchman/duduhome) and test relative to
[androidTest](../app/src/androidTest/java/com/pbuchman/duduhome). A test reference
names its class and an identifying assertion or capture. The system owns notification
chrome, permissions, document picker and external apps. Preserve their labels, intents,
cancel behavior and return. Do not skin them. The wake activity has no UI.
For React, MapLibre and the chart use [the web guide](../routebook/ui/MATERIAL.md)
and [web inventory](../routebook/ui/inventory.json).

Start a change by saving the current synthetic journey and its tree. Follow the
existing owner to edit a view. Keep IDs, callbacks, action order, keyboard behavior
and state restoration. To add a task, use the first matching pattern below and
register its actual entry in the inventory. Extend the smallest shared owner if
a required state is missing. Update the example, inventory, decision and negative
test together. Remove an old exception with its last use. Never modify production
logic to make a demonstration reachable.

## Select the native pattern

| Task | Owner and ordered slots | Behavior |
| --- | --- | --- |
| External settings, disclosure or destructive choice | ContentDialogs with DuduDialog. Title, list or message, dismiss then affirmative. | Platform scrolling, Back and outside dismiss. Use the existing negative action for cancellation. Only positive Reset can clear a nonempty trip. Width caps 600 dp for a list, 520 for prose. |
| Secret entry | FormPanel in activity_main. FormTitle labels SecureField. Order title, FormCopy guidance, field, inline live error, FormSave and FormReturn. Roborock reuses its guidance for rejection. | One scrolling column capped at 600 dp. Set FLAG_SECURE before entry. No autofill, saved draft, secret telemetry or launch on save. Preserve failed input. Clear drafts on return. |
| Home command | MainActivity with MaterialUi.header, MenuViewport, ActionTile, TileIllustration, TileTitle. Follow with shortcuts and automation status. | Gate and cleaning first, Mop and location second. Each action is one named, focusable button with decorative art. Preserve busy guards and cooldown. In compact mode stack all eight controls with inline photos. |
| Destination or tool | NavigationPanel.addTile then addTileContent. Picture, name, supporting line and optional indicator. | Preserve slots before Test internetu. Empty explains setup, one launches directly, multiple open the scrollable SelectorLayout. Restore focus after close. No automatic external fallback. |
| Action progress or result | MainActivity call_status_content. Task art, progress or outcome, title, detail, cancel or error actions. | Only show live actions. Disable cancellation during cleanup. Never infer physical success. Respect existing manual dismissal, automatic error and success timeouts in FUNCTIONAL. |
| Background progress | AutomationBanner with ProgressPanel. Inline message then cancellation, or floating icon, scrollable message, compact cancellation. | Reveal the inline cancel control once when available. Floating panels retain touch bounds, drag and priority. The passively displayed address yields to automation. |
| Passive trip | TripActivity header, overlay toggle, location, distance and duration, status, primary then reset. TripLocationCard uses locality, two street rows and close. | Back leaves the counter running. The card preserves independent close, tap and hold. Use MaterialUi.preciseType for the card to avoid rounding fractional text to whole pixels. |
| Network measurement | SpeedTestView with header, transport, progress, three readings or error, contextual actions. | Cancel while active, retry only on explicit request. Preserve offline, unknown and failed states. Reading layout responds to scaled width. No UI in the hidden WebView. |

## Two zones on the radio

[MenuViewport](../app/src/main/java/com/pbuchman/duduhome/ui/MenuViewport.java)
measures after insets and page padding. At 960 dp of usable width times the
font scale (at least one), try a 3:2 split across a 24 dp gap. The left side
needs two 208 dp rows scaled with type and a 12 dp gap. The right side needs
four rows tall enough for the tallest measured shortcut at its actual width.
If either test fails, use one scrolling column. Keep focus on the same objects.
Down from the last destination reaches the manual speed test.

The [menu resources](../app/src/main/res/values/menu.xml) reserve 116 dp
for status or automation below the two zones. Long progress text scrolls
within that area. Keep cancellation in reach without moving an action under
the driver's finger. Compact mode lets the strip grow. To change a Settings
entry, keep its label and handler together under the same command identity.
Verify all six outcomes as well as Back.

Show the result immediately. Use a single 160 ms decelerating confirmation
on the success symbol while system animators are enabled. Reusing the view
must leave no scale or opacity from a previous run. Timing, cleanup, dispatch
and cancellation belong to the action owners. Reproduce with animators on
and off because the [capture runner](../scripts/capture-window-layout.py)
disables them.

## Shared decisions

Use [styles](../app/src/main/res/values/styles.xml), [colors](../app/src/main/res/values/colors.xml)
and [dimensions](../app/src/main/res/values/dimens.xml) under Theme.DuduGate.
[MaterialUi](../app/src/main/java/com/pbuchman/duduhome/ui/MaterialUi.java)
applies the same command roles to dynamic controls, handles two-action rows and
headers and applies edge-to-edge insets once per activity root. Use the platform
sans family, default font metrics and user scaling. Type.Display is 40 sp,
Headline 32, Title 26, Section 22, Action 18, Body 17 and Support 16. Use
Type.Reading and ReadingCompact for tabular metrics. Keep distance, clock and
street roles specific to their measured content.

* Use md_on_surface and md_on_variant over the navy surfaces, md_on_primary
  over mint, md_error for error text. Keep the existing tile_ink on sand, mint
  and sky. Glass belongs only on compact panels. Verify contrast over white.
* FormSave or DuduButton.Filled is the main command. DuduButton is secondary.
  DuduButton.Text returns or dismisses. Use DuduButton.Cancel for full-size
  cancellation. Keep disabled selectors, focus rings and native ripple feedback.
  Never hide focus on a control. No continuous decorative animation.
* Use space_related, row, panel, section and page at 8, 12, 16, 24 and 32 dp.
  Field and panel radii are 16 dp, sheet corners 36 dp. Use 8 dp inside a group
  and up to 56 dp on its outer corners. Keep command pills separate from the
  joined shortcut rows. See [art direction](DESIGN.md).

## Runnable examples and checks

The [number form](../app/src/main/res/layout/activity_main.xml) is the native
example. To change its help copy edit gate_number_description in
[strings.xml](../app/src/main/res/values/strings.xml). Keep the live validation
slot separate. Verify empty, repeated invalid submit, valid save, Settings,
edit, Cancel and unchanged storage with
[WindowLayoutChecks](../app/src/androidTest/java/com/pbuchman/duduhome/ui/WindowLayoutChecks.java).
For a new standalone dashboard use the [isolated React exercise](../routebook/ui/MATERIAL.md#new-dashboard-and-isolated-exercise).

From the repository root with Java 17 and Android SDK 36, select a disposable
API 36 emulator. These commands clear emulator app data and change display settings.
Use a fresh device with no private files and no location grant.

```sh
export DUDU_EMULATOR_SERIAL=emulator-5554
./gradlew assembleDebug assembleDebugAndroidTest lintDebug checkMaterial
python3 scripts/check-material.py --self-test
./scripts/run-emulator-check.sh
bash scripts/run-trip-overlay-check.sh "$DUDU_EMULATOR_SERIAL"
python3 scripts/capture-window-layout.py "$DUDU_EMULATOR_SERIAL"
python3 scripts/capture-readme.py "$DUDU_EMULATOR_SERIAL" --release
```

The [native guard](../scripts/check-material.py) checks source and the Gradle
merged manifest, control inventory, state colors, contrast, roles, bindings,
geometry and mutations. Static checks do not prove runtime reachability.
Inspect PNGs and app accessibility trees in build/window-layouts. Compare the
same profiles for wrapping, clipping, focus and control reach. Inspect the
[gallery](UI_GALLERY.md) separately, including the loopback measurement.
Run the web commands in the linked guide. Keep screenshots synthetic and check
pixels and metadata before publication. Record untested hardware separately.
