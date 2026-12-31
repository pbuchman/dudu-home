# Three private Google Maps navigation slots

Dudu Home supports up to twelve destinations per navigation slot. Slot order is
always 1, 2, 3. The shortcuts run down the right side above the internet test
or follow the four main actions in a narrow [window](WINDOW_LAYOUT.md).
An empty slot explains how to set it up. One destination opens Maps directly.
Two or more open a chooser in file order. Closing it returns focus to the shortcut.
The modal dims and blocks the underlying app; X, Back and outside touch cancel without navigating.
Long lists scroll with a fixed header/close control. Destination rows show a name, optional
address and generic pin. Only choosing a row requests Maps. All three navigation slots support
groups; gate and cleaning action tiles are unrelated.

See the [current emulator gallery](UI_GALLERY.md) for the menu and chooser.
The [original selector](images/navigation-groups.png), [single destinations](images/navigation-populated.png)
and [empty slots](images/navigation-empty.png) show the historical layout with invented data.

## File configuration

Copy [navigation.example.json](../navigation.example.json) to an owner-only directory outside
Git. Fill only that private copy. No source edits, APK rebuild, API key or Google account
credentials are needed. An omitted slot is empty; legacy `destination: null` and schema 2
`destinations: []` also mean empty. Import replaces all three slots.

This is a deliberately synthetic schema example, not a usable driving destination:

```json
{
  "schema_version": 2,
  "slots": [
    {
      "slot": 2,
      "label": "Fixture group",
      "icon": "squash",
      "destinations": [
        {"label": "Fixture A", "icon": "pin", "address": "Synthetic address A", "latitude": 0.001, "longitude": 0.001},
        {"label": "Fixture B", "icon": "pin", "address": "Synthetic address B", "latitude": 0.002, "longitude": 0.002},
        {"label": "Fixture C", "icon": "pin", "address": "Synthetic address C", "latitude": 0.003, "longitude": 0.003}
      ]
    }
  ]
}
```

**Import replaces all three slots; it is not a patch.** The example above clears slots 1 and 3.
Preserve their private entries when updating only another slot. Never import synthetic examples
onto the owner's radio. A missing slot or `destinations: []` means empty.

| Field | Requirement |
|---|---|
| `schema_version` | Integer `2`; legacy `1` is also accepted |
| `slots` | At most three distinct integer slot IDs, 1 to 3 |
| Slot `label`, `icon` | Required for a nonempty group; title/icon of tile and modal |
| `destinations` | Array of 0 to 12 destination objects, displayed in file order |
| Destination `label` | 1 to 64 characters |
| Any `icon` | `home`, `squash` or `pin`; bundled generic art |
| Destination `address` | Optional, 1 to 160 characters when supplied |
| Destination `navigate_by` | Optional `coordinates` (default) or `address`; address mode needs a full unambiguous `address` |
| Destination `latitude`, `longitude` | Required finite JSON numbers in WGS84 degrees, within ±90 and ±180 |

Group labels have the same 64-character bound. On an empty slot, group metadata may be omitted;
if supplied it is validated, then omitted from canonical storage. Destination icon remains part
of the compatible destination format; selector rows always use the generic pin.

Legacy schema 1 has `destination: null` or one destination object instead of the group fields.
It is read as zero/one target without changing its coordinates or `navigate_by` mode. Schema 1
continues to serialize as schema 1. New groups use schema 2; mixed `destination`/`destinations`
fields are rejected. Install code 17 or newer **before** importing schema 2; earlier builds reject it.
The installer refuses incompatible APK/config combinations before maintenance or app replacement.

The file must be valid UTF-8 and at most 16 KiB. Duplicate fields/slots, unknown fields,
unsupported icons, string-valued coordinates, control/format characters and trailing content
are rejected. Labels and addresses must not have leading or trailing whitespace. The full
installer envelope (including the other configuration sections) also has a 16 KiB limit;
validation rejects an oversized combined import before changing the device.

Address text is descriptive by default: navigation uses coordinates. `navigate_by: address`
sends its encoded full address instead; coordinates remain required for reference but are not
sent in that mode. Existing address-mode targets keep their behavior. No automatic fallback.

## Adding a third destination to an existing group

The application is not limited to two places. Append a third destination object to the
existing slot's `destinations` array in the **complete private configuration**. Do not add
a fourth slot, replace the earlier entries, or change source code. The list order is the
menu order, so appending preserves the first two choices. Keep the slot's label/icon and
other slots unchanged, including each destination's `navigate_by` mode.

After validation and reimport, the same tile displays `3 miejsca` and its modal contains
three rows. Select the third row and verify the actual Maps endpoint and guidance screen,
not just the menu label or a successful intent. Check that the first two entries still have
their original targets. Changing the private JSON does not require rebuilding an APK on
code 17 or later, but editing the computer-side file alone does not update the radio.

Keep a private before/after copy and record which source file is now canonical in the private
handoff. Never reuse an older two-entry file on a later install. Put only synthetic examples
like Fixture A/B/C in public documentation and tests, even when a club's address is public:
its association with the owner's configured destinations is private.

## Agent configuration runbook

1. Read this document and OPERATIONS.md. Resolve the owner's existing private source locally.
   `PRIVATE_DIR` must be outside every repository with mode 0700; files use 0600. Do not put
   private values in source, Gradle properties, environment diagnostics, test fixtures or CI.
2. Copy the public example only to that private directory, or edit a private copy of the current
   complete file. Preserve all existing slots and per-destination modes. Verify new places in
   Maps; do not infer the navigation target from a tile label or a nearby business name.
3. Validate without displaying the document. From the repository root:

   ```sh
   PYTHONPATH=scripts python3 - "$PRIVATE_DIR/navigation.json" <<'PY'
   import sys
   from pathlib import Path
   from navigation_config import read_navigation
   read_navigation(Path(sys.argv[1]))
   print("Navigation syntax valid; no device changes.")
   PY
   ```

4. Check compatibility **before** changing the installed list. If an APK update is
   needed, the [normal updater](OPERATIONS.md) requires the full navigation file
   matching the radio. Finish the update with that file first. On a compatible APK
   use the document picker or configuration-only import with the revised full file.
   If the current configuration cannot be matched, stop and resolve the difference.
5. Verify zero/one/many behavior, order and each actual Maps target privately on the device.
   A successful intent is not proof of active route guidance. Keep screenshots and raw logs local.
6. Before publication, scan against the complete private file (including group labels and every
   destination), then manually review text, images and metadata. Public docs, examples, tests,
   issue/PR text and screenshots must be synthetic. Never upload the private input to CI.
7. Failed normal updates remain blocked for explicit retry. Never uninstall, downgrade or clear
   app data to bypass a compatibility/signature failure. No automatic rollback is performed.

## Import on the radio

Choose **Ustawienia > Wczytaj miejsca z pliku**, then select the JSON using Android's
document picker. Dudu Home reads only that selected document, validates it off the UI thread
and saves an atomic private copy in `no_backup/navigation.json`. It does not retain a document
permission or watch the original file. Editing the source file requires importing again.
Cancel, invalid input or a failed write leaves the previous destinations intact. If Android
saves the screen state before the import has been committed, a completed read waits in memory.
When the same screen resumes, it can commit that result once. If Android destroys the screen
instead, the pending result is discarded, the previous destinations remain, and the restored
screen shows one interruption notice so the user can choose the file again. A successful
write before the snapshot does not report interruption. Screen state holds only an import
flag, never the document URI or contents. A late result from a closed screen or an older
selection cannot replace a newer choice.
Import never starts navigation, calls the gate, cleans, resets the daily quota or rearms
media automation.

An installation may also supply `--navigation "$PRIVATE_DIR/navigation.json"` to
`scripts/configure-device.py`; see [OPERATIONS.md](OPERATIONS.md). Omitting the option preserves
the existing navigation file. Supplying three empty slots clears only navigation destinations.
The installer stages the validated object alongside the other private configuration sections;
the one-time importer separates them and removes staging. Never copy the file to the public tree.

## Launch and interaction with automation

A singleton tap or a selected modal row sends one `ACTION_VIEW` intent, explicitly addressed to the installed Google
Maps package, with `google.navigation:q=LAT,LON&mode=d`, or an encoded full address when that
destination explicitly selects address mode. This requests driving navigation from the current
position. Google Maps resolves the address; the app does not geocode the private tile label.
It follows the [Android Google Maps navigation intent contract](https://developer.android.com/guide/components/google-maps-intents#launch_turn-by-turn_navigation).
Maps controls route availability, GPS/permission prompts, first-run dialogs and actual guidance;
an accepted intent alone is not proof of active guidance. Missing Maps or a launch failure
produces a fixed message, without a fallback or automatic retry.

The tile label is local to Dudu Home. Google Maps names the coordinate using its own place
data or saved labels, so a nearby business name can appear in the route summary instead of
the tile label. Address mode can select the building/address rather than a nearby business
associated with the coordinate. Google Maps still controls the displayed name and resolved
endpoint; verify both on the radio. An ambiguous address may select the first match. There is
no automatic fallback to coordinates and no guaranteed custom-name override.

The open selector participates in the existing manual-UI busy guard. Automated presentation
cannot take over it; closing notifies the scheduler. No gate/cleaning safety or quota is changed.
Selection rechecks action readiness and rejects repeat clicks. Rotation recreates only the
selected slot index and reloads private data; it never launches automatically. Names and
addresses are not written into Activity saved-state bundles. Import/settings cannot open over
the selector. Cancellation leaves media opportunities untouched.

Before launching, Dudu Home durably consumes pending Yanosik/Spotify startup opportunities.
Queued media work and a pending Spotify resume are cancelled; an already-playing session is
not stopped. Gate admission is unchanged. The manual navigation flag also defers queued
automatic cleaning until its normal deadline. An unsent expiry leaves the day available.
Manual routines remain independent. The choice survives
process restart. A fresh vendor observation first establishes a baseline so that a delayed
read from the current wake cannot undo the choice. A later increasing wake counter or full
system boot can rearm media. If the radio sleeps before that baseline is observed, media may
conservatively stay suppressed through the next wake. No timer or menu return rearms it.
If the durable reservation fails, Maps is not launched and a storage error is shown.

This describes public source. A separately installed local variant may start media
and return to an existing Maps route. Verify actual behavior before replacement.
A higher version code alone cannot establish compatibility.

## Privacy and verification

Actual labels, addresses, coordinates, Maps links, private screenshots and configuration stay
outside Git, test fixtures and the APK. The app never writes them to its diagnostics. The
private navigation file is not encrypted; it is protected by the Android application sandbox
and excluded from backup. Debug/root access is privileged. Android or Google Maps may include
intent coordinates in their own logs; raw device logs and screenshots must remain private.
Opening navigation necessarily sends its destination to Google Maps.

Before publication, inspect the staged tree, public images and metadata, and run:

```sh
python3 scripts/check-public-tree.py --working-tree --all-history \
  --private-config "$PRIVATE_DIR/config.json" \
  --private-roborock "$PRIVATE_DIR/roborock/routine-credentials.json" \
  --private-navigation "$PRIVATE_DIR/navigation.json"
```

The scanner checks slot labels and every target in both schemas, private values, address words, escaped text and rounded coordinates. Short
labels can match ordinary prose; labels equal to schema vocabulary are reported for manual review, and compressed image bytes are not text; manually review any
ambiguous match and every image. Pattern checks do not certify pixel content. Never publish
private fixture data merely to test the privacy scanner. All navigation tests use synthetic
points near zero. Local build, lint, parser tests, emulator document handling and the full
installer are separate from real Maps guidance acceptance on DUDU7; see [VERIFICATION.md](VERIFICATION.md).
