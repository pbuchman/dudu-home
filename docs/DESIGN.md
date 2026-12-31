# Dudu Home artwork

Use the [Material 3 guide](MATERIAL.md) for shared styles, layout, controls and
accessibility. The [gallery](UI_GALLERY.md) shows the current app and the older
illustrated menu. Keep the navy night palette, home-and-spark launcher mark,
sand gate, mint cleaning and sky mop. Place the four actions in a 2 × 2
grid beside three navigation shortcuts and the manual internet test on the radio.
The [two-zone composition](MATERIAL.md#two-zones-on-the-radio) uses joined
corners on adjacent items. Distinguish the two cleaning commands by their
silhouette and verb even when the colour is hard to see.

## Choose a picture

The seven [Android images](../app/src/main/res/drawable-nodpi) are generated
transparent PNGs with studio lighting and realistic materials. Their hardware and
places are fictional. Use the existing asset for the same task.

| Task | File | Subject | Long edge |
| --- | --- | --- | --- |
| Gate | `art_gate.png` | Metal sliding gate | 512 px |
| Full Cleaning | `art_cleaning.png` | White robot vacuum | 512 px |
| Full Mop | `art_mop.png` | Separate mop, blue pad and tank | 512 px |
| Where am I and generic pin | `art_navigation_pin.png` | Compass on a fictional paper map | 512 px |
| Home destination | `art_navigation_home.png` | Model house | 320 px |
| Sport destination | `art_navigation_squash.png` | Racket and ball | 320 px |
| Internet test | `art_speed.png` | Physical gauge | 320 px |

The [web compass](../routebook/ui/src/compass.png) uses the same subject at
320 px. Preserve both sizes when updating the shared mark. Keep functional
icons such as Back, Close, Settings, Retry and connection type as high-contrast
vectors. Keep labels in resources and expose each tile as a single named control.

## Review a replacement

Use a distinct silhouette at small size. An earlier design added a tiny drop
to the cleaning robot, making the two routines hard to distinguish. Keep separate
objects and visible labels. Use consistent framing and soft studio light, transparent
surroundings and no baked-in labels or brand marks. Never use a private location,
recording or customer screenshot as input. Historical generation prompts remain
in Git history.

Inspect the result in both zones at radio width and in the narrow stacked layout.
Check enlarged text, keyboard focus, touch targets and transparency against the
real tile colors. Run the [window checks](WINDOW_LAYOUT.md), review synthetic
captures and metadata, and update the [inventory](android-views.json) and
[gallery](UI_GALLERY.md) when a surface changes.
