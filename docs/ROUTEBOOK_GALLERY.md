# Routebook on desktop and mobile

[Run the console](../routebook/ui/README.md) · [Android gallery](UI_GALLERY.md) · [Documentation map](README.md)

These are four Chrome captures of the 1.7.0 React interface. The day and diary use
**different synthetic scenarios**. The diary uses the normal API view, so its header
says *Prywatne archiwum* even though the test supplies every response locally.

## First run without a map key

The [demo fixture](../routebook/contract/fixtures.json) opens on 5 October 2026.
Check for **Dane syntetyczne**, eight observations, 0.11 km and a three-minute stop.
The fixture has no time correction and the demo has no map provider. Both missing
states are expected. Open **Scenariusze demonstracyjne** to switch datasets.

![Desktop day summary with eight observations, a three-minute stop and an unavailable map](images/1.7.0/routebook-day.png)

## Inspect a gap in a journey

The [analytics fixture](../routebook/ui/tests/analytics-fixture.ts) supplies six
points. Open **Analizy**, choose the journey in the table and use **Pokaż
pomiary**. On a wide screen the speed chart sits beside the map. In narrow
windows it follows the map. Focus the speed chart and press Right once. The historical
marker, chart cursor and slider now select the second point at 10:00:10. The
minute between the two runs stays unknown, shown as a break on the map and a
hatched interval on the chart. Hatching indicates an unresolved interval.
It can also appear on a connected route with insufficient evidence of movement.
Use **Wróć do podróży** to focus the selected row. The provider background is deliberately blank.
MapLibre draws the actual route overlay and controls.

![Desktop journey panel showing two separate route segments, a purple marker and a one-minute gap on the speed chart](images/1.7.0/routebook-replay.png)

## Review a place on a narrow screen

The diary starts with the selected period. Scroll to **Twoje miejsca**, tap
**Usuń** for *Miejsce Beta*, then **Zachowaj** to keep it. The test checks
that no write was sent. The confirmation explains that removing a name would
preserve the underlying GPS observations.

| Diary in dark mode | Place confirmation before cancellation |
| --- | --- |
| ![Mobile diary showing the day, week and month selector and one incomplete journey](images/1.7.0/routebook-diary-mobile.png) | ![Mobile places panel asking whether to remove Miejsce Beta, with keep and confirm buttons](images/1.7.0/routebook-places-mobile.png) |

If another session changes the place while editing, compare the latest name
with the saved draft. **Zachowaj mój szkic** keeps the draft for a separate
save. A stale deletion needs a fresh review. Cancelling leaves the archive intact.

## Reproduce the four frames

Use the [supported Node version](../routebook/README.md#run-the-synthetic-console)
and Google Chrome. Start at the repository root
with port 5178 free. The [capture test](../routebook/ui/tests/gallery.browser.test.ts)
launches Vite on loopback. Its [isolated page](../routebook/ui/tests/synthetic-browser.ts)
blocks unhandled external and API requests. The [diary harness](../routebook/ui/tests/analytics-harness.ts)
supplies simulated API, event stream, style and logo responses. No radio, private
configuration, database or live tiles are needed.

```sh
cd routebook
unset ROUTEBOOK_RUNTIME_CONFIG ROUTEBOOK_TEST_URL ROUTEBOOK_TEST_BUILD
npm ci
export ROUTEBOOK_UI_EVIDENCE_DIR="$(mktemp -d)"
ROUTEBOOK_CHROME=1 ROUTEBOOK_FIXTURES_PATH="$PWD/contract/fixtures.json" \
  npm run test:browser --workspace ui -- gallery.browser.test.ts
ls -lh "$ROUTEBOOK_UI_EVIDENCE_DIR"/routebook-*.png
```

Check for two passing tests and four PNGs. The reference run used Chrome 159
in Polish with the Warsaw timezone, light 1360 × 930 and dark touch 390 × 800.
Day captures the full document, replay and confirmation capture their panels,
and the mobile diary captures one viewport. Font and control rendering may vary.

Inspect each image at full size for readable controls, clipping, the cursor
position, invented names and absence of private data. Check dimensions, file
size and metadata. Replace only the four reviewed images in the versioned
gallery, update captions and alt text, then inspect the rendered Markdown.
Keep all other browser output outside Git. These tests cover browser rendering
and interactions only. Real provider behavior, a live archive and physical
touchscreens require separate evidence.
