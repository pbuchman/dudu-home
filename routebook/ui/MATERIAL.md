# Routebook • Material 3 Expressive

[Product contract and local launch](README.md) · [Verification](../../docs/VERIFICATION.md) · [Delivery](../docs/HOME_DEV.md).

## Audit and pilot gates

One Vite document and React tree. Native HTML dates and validation, SVG speed chart, MapLibre worker and WebGL canvas. No sign-in page, independent router, modal dialog or permanent user settings. The unpaired and failed configuration pages render before App. Keep the provider's controls and attribution. Do not change API/SSE, radio, permissions, clock, metadata identity or ingestion. No location or account data in test evidence.

Frequency unknown. Pilot the consequential path from day through Analizy, select a second journey, edit a place, cancel, open and dismiss removal, submit an invalidated draft, recover by refresh and return. Test actual successful create, rename and removal with synthetic responses too. Keep one activation from day to diary, a second to open an existing place editor and one submit. Retain all seven period measures and one observed day stop above the fold at 1586 × 992. Require 44 CSS px square minimum for app controls, readable text at 4.5:1 and focus at 3:1, no serious or critical axe results, no page overflow at 320 × 640 with 200% root text, in both schemes. Retain the compact map-first order. Tables may scroll locally. Charts and provider controls keep their native geometry.

Fixed Routebook teal, amber stops, purple historical cursor, system UI type and Polish copy. Scheme follows the system. Keep separate command and selected roles, a tonal surface for metrics and a quiet raised group for related observations. The only persisted edit changes place metadata. Cancel and Escape must dismiss the active edit or confirmation without a write. Keep the original API handlers and explicit retry decisions.

On the earlier 1.6.0 migration run, Chrome 159 displayed the same ten synthetic states in each scheme at each viewport. The contract day was 2026-10-05. The diary used two synthetic journeys and synthetic metadata responses. The original 40-state run flagged contrast in 32 states and missing main landmarks in eight. Its smallest target was 28 CSS px. The pilot removed the contrast failures but exposed small startup controls and a scrollable region without keyboard focus. The shared recovery page and focusable map status resolved those findings. The final run had no axe violations, a 44 CSS px minimum and no document overflow. Both versions kept the same three activations, all seven desktop period measures and one observed day stop. The first journey row also fit completely after migration. Screenshots, accessibility trees and measurement files stay outside Git.

## New dashboard and isolated exercise

Start with [tests/example.tsx](tests/example.tsx), compiled by the same build. For an **isolated view** replace only this file, preserving the default export, and use [tests/example.html](tests/example.html) and its existing mount. Do not mount it in App, change the checker or add a route. From `routebook/ui` after `npm ci` in `routebook` run `npm run build --workspaces=false`, then `npm run dev --workspaces=false` and open `http://127.0.0.1:5178/tests/example.html`. Use `-- --port 5181` for a separate local instance.

For standalone aggregate views use only `Dashboard` from [src/material.tsx](src/material.tsx). Pass title verbatim, ordered `periods` as [stable ID, label] tuples, `selected`, `onSelect` and `metrics` in brief order. Use local React state initialized to the first ID unless specified. No extra shell, class, caption, heading, description, icon, formatter, suffix, buttons or labels. A rename changes only the label. Append a measure to the existing array after its last peer, as shown here for Próbki.

```diff
  metrics={[
    { label: "Postoje", value: period === "week" ? 9 : 15 },
    { label: "Jakość", complete: period === "week" },
+   { label: "Próbki", value: period === "week" ? 21 : 84 },
  ]}
```

A plain metric uses `{ label, value }` (numbers stay numbers). **Recording quality** always uses `{ label, complete: boolean | null }`, never a custom text value. True renders the green “Kompletny zapis” badge, false renders the amber “Niepełny zapis” badge, null renders “Niedostępne” as text. Use stable IDs to derive all measures. Do not persist transient choices. Check Tab, Space and reloading the document.

For a real deletion warning edit `PlaceRemoval` in [src/material.tsx](src/material.tsx), used by the places section of Analytics. If a necessary control is missing, define its intent and accessible behavior, extend the smallest shared owner, add a runnable example, guide rule and focused test, then resume feature work.

## Find the owner

[inventory.json](inventory.json) is the authoritative web list. Rows are source stem under `src`, shared component (with named Panel slot if needed), journey with recovery, browser suite stem under `tests` and test name fragment. [The checker](tests/check-material.mjs) discovers production JSX and verifies actual imports and calls with the Babel parser. The root TypeScript build checks props. Keep in mind that these checks do not prove reachability or visual hierarchy. The rendering tests and review below are required too.

* Add a production view at its real entry, with a matching row and focused synthetic test. Preserve selected IDs across asynchronous reads. A new component in an existing file still needs a row for every new task. Check the unpaired state, full and empty data, slow or failed responses, keyboard, long content, back/return behavior and narrow layout. No CSS outside shared owners.
* To edit an existing view, follow the inventory to the caller, capture that journey first, keep its existing root and append new peers in reading order. To remove an action, check pending operations, error recovery and keyboard return first. Retire only styles with no consumers.
* For shared changes inspect all uses of the named intent or slot in `src`. Keep the implementation, example, rule, negative check and rendering tests together. Never hand-edit the bundle.

## Select the first matching pattern

Components below are named imports from [src/material.tsx](src/material.tsx). Text, data, selection and side effects belong to the controller. No arbitrary style or class props.

| Task | Ordered slots, small viewport, entry and exit |
| --- | --- |
| Startup recovery | `Recovery` takes `waiting` and `message`. Routebook, status, explanation and one reload. No API before a valid config. |
| Main mode | App header and `Segments` named Widok. Day, live, range and diary. Selection uses pressed buttons, with a visible boundary. Date or range controls precede manual refresh. Wrap at 50rem. These modes have no browser-history entries. |
| Day/live/range | `Archive` receives `summary` (Summary → `History`) and map children (position, warning, progress, MapView → `MapFrame`, legend). The map moves above the summary in compact mode. `TimeMetric` labels the duration. `Disclosure` hides correction details and daily rows. `MonthBar` takes a ratio, never a CSS width. Switch mode to leave. |
| Period totals | `Dashboard` as in the example. For a full diary also use description, scope (date then refresh), caption and children in place of metrics. `Panel` slots in order are period, journeys, detail, visits, comparisons and places. Keep seven period measures visible at desktop size and the corrected time separate. Metric grids adapt at 78, 50 and 23rem. |
| Trip inspection | Render one `JourneyRow` per stable ID and a single pressed choice in the table. Use labeled rows on compact screens. Place the selected journey below the table. Map and chart share a row on wide screens. Provide explicit jumps between selection and measurements. See [journey inspection](#journey-inspection). |
| Edit one named place | `Editor` contains labeled `Field` children in name, latitude, longitude and radius order. Inline validation, Cancel and Save. Submit once via the existing form handler. Fields stack as space runs out. |
| Remove a place | `PlaceRemoval` stays in the identified row after Edit. “Usuń” includes the name for assistive technology. Confirmation identifies the name and preserved GPS data. Focus “Zachowaj” first, then “Potwierdź usunięcie”. Escape or keep dismisses without writing. |

`Action` intent order follows the task. Save and apply are submit buttons. Retry and play are filled buttons, refresh and utility are tonal, open and edit are outlined, cancel is text, remove is error text and confirmRemoval uses the filled error pair. Every non-submit defaults to button. While any metadata write is pending, disable the four draft fields and every way to open or change a draft, including the visit, cursor and places list. `Field` and `Choice` retain native type, min/max, labels, keyboard picker and validation. `Feedback` is info, polite status or alert for a failure. `Disclosure` uses native details, with Escape returning to its summary. The only supported kinds are correction, periods, departures, days and demo.

## Journey inspection

The main **Widok** group changes modes. The period group operates within
**Analizy**. Scope keyboard and browser checks to the owning group because
both offer a **Dzień** button. Keep date, period and selection in their
controllers. [Analytics](src/Analytics.tsx) keeps the table mounted across
a same-period refresh so the focused row stays in place. Drop stale detail
immediately and suspend writes until the current summary is available.
Check the request, journey ID and revision. A late reply for the first
selection in a 2 → 1 → 2 sequence must never replace the last one.

In the selected row, **Pokaż pomiary** moves focus to the detail heading.
**Wróć do podróży** restores it to the selected journey control. Only an
explicit jump moves the reader between them. The 64rem layout switches
between a table and labeled rows. At the 50rem breakpoint the map and speed
chart stack. Keep the map first in the compact day archive.

[MapView](src/MapView.tsx) refits the historical route when its container
changes size. Map clicks seek in space, chart clicks seek in time and the
slider uses the observation order. Left/Right and Home/End also select a
sample. A manual selection stops playback. A gap stays disconnected on both
views. Hatch all unresolved intervals, including connected ones. Use the
outline stroke at 3:1 or better on the composite band and leave room for
the focus ring between the plot and both scales. Keep the text value usable
without WebGL. Use the same sample for the cursor and the place editor.

When refreshed data retires the focused measurement control, return focus
to the detail heading. Leave focus elsewhere alone.
Retain the revision that opened each draft or removal confirmation.
During a read, let the user leave the form or cancel removal. A newer
revision requires comparing server data with the draft before opting to
keep it and explicitly saving. Reopen a stale removal before deleting.

## State and recovery

| Event | Interface contract |
| --- | --- |
| Initial read or refresh | Keep mode and selected date. Pending, no observations, unavailable and zero time differ. Day/range refresh keeps usable map data. Diary reload resets replay and reconciles selected ID. Never reuse stale detail. |
| Offline, missing map or future clock | Preserve the summary. Show reconnection state or provider retry only where supported. ClockStatus uses [clockLabel](src/model.ts). Empty or unknown → Brak pozycji, stale → Ostatnio widziany (both outlined), fresh → Na żywo (teal), future_clock → Ostrzeżenie zegara (amber and explicit warning). No icon conveys status alone. |
| Partial range | Map progress names failed days. Cancel stops geometry loads, not the range total. Invalid range retains both drafts. |
| Correction | [InCarTime](src/InCarTime.tsx) prioritizes unavailable raw fallback, missing breakdown, provisional estimate, GPS estimate, confirmed power and no excluded tail, in that order. Keep explicit text, no quality badge for a time estimate. |
| Save or remove | Use the actual ID, existing revision protocol and existing network callbacks. No automatic replay. On conflict retain the draft and refresh before an explicit retry. Cancel returns to the available trigger without writing. A successful response refreshes the diary. Leaving analytics discards transient state and aborts in-flight requests. Treat an interrupted write as uncertain until refreshed. |
| Browser Back | Platform navigation away from the single document. Do not synthesize history. Inline confirmation and editor support Escape while focused. |

## Shared values and exceptions

[src/theme.css](src/theme.css) owns the exact light and dark pairs, text, spacing, shape and motion values. [src/style.css](src/style.css) is the only composition stylesheet. Use on-surface on surface and container layers, on-primary on primary, on-primary-container on selection, paired on-error for destructive confirmation and on-error-container for failures. Use success and caution pairs for recording quality. The site uses the existing local Inter/system stack. Title, heading, metric, row, body, label, support and badge use scalable rem with the weights and line heights in the theme. Use tighter tracking for brand, headings and metrics. Spacing steps are 4, 8, 12, 16, 24 and 32 CSS px. Use 6 px at the joins, 12 px fields, 18 px inner groups and 24 px panels. A selected control can round to 40 px. Commands retain full pills.

Keep the selected check separate from the 3 px keyboard focus ring. Reserve
space for the check in both states. The 280 ms shape and colour change and
a short spring on the check respond to selection. Other feedback takes
120 ms. Both durations become zero with reduced motion. Update pressed
state and data immediately. Never animate between GPS observations on
selection. Test both motion settings separately from the still gallery.

[icons.tsx](src/icons.tsx) owns original monochrome control symbols and the photographic [compass](src/compass.png) shared with the Android artwork. The 320px alpha asset was generated for this product. Its paper map is invented. Keep this decorative image unnamed. The adjacent heading or status carries the meaning. The chart in Analytics owns measured path geometry and the interactive slider. MapView reads fixed map roles for the light provider style at load. Keep the provider worker, attribution, controls and approved links. Remove those exceptions only with a replacement for the respective artwork, chart or provider, and update the browser checks. MapLibre and table content can pan inside their own bounds. The measured target gate covers app controls, separate from the provider's controls and links.

## Verification

Use the [supported Node version](../README.md#run-the-synthetic-console) and
the checked-in workspace lock. Run these commands from `routebook`.

```sh
npm ci
npm run build
npm test
npx playwright install chromium
export ROUTEBOOK_FIXTURES_PATH="$PWD/contract/fixtures.json"
export ROUTEBOOK_UI_EVIDENCE_DIR="$(mktemp -d)"
npm run test:browser --workspace ui
ROUTEBOOK_UI_EVIDENCE_DIR="$ROUTEBOOK_UI_EVIDENCE_DIR/example" npm run example --workspace ui
```

With Google Chrome installed set `ROUTEBOOK_CHROME=1` for both browser commands. Keep port 5178 free and unset `ROUTEBOOK_RUNTIME_CONFIG` and `ROUTEBOOK_TEST_URL`. The runner refuses either variable, starts a new server and rejects a busy port. Import `test`, `expect` and `Page` from [synthetic-browser.ts](tests/synthetic-browser.ts). Use the provided page, with `test.use` for context options. Before navigation its fallback routes supply the repository demo and block unmocked API requests and non-local resources. Register explicit local fixtures with `page.route` before navigation for a particular API scenario. Never use live records for UI tests. To test the compiled app after the build, run `ROUTEBOOK_TEST_BUILD=1 npm run test:browser --workspace ui -- --grep 'actual MapLibre|repeated submit'` with a separate evidence directory. This uses a fresh loopback preview of dist and mock API responses. Production Vite excludes the fixture loader, scenario controls and test-only mount. A synthetic config in production is a startup error. The source guard runs under `npm test` and checks built assets if present. Run `npm run check:material --workspace ui` for the focused check.

For a new contributor drill give the two authors the same frozen copy, only the product request and their isolated directory. Run the unchanged app checks first. Save the first edits and run each isolated example before revealing the new requirement. Compare both stages via `diff -qr` on separate example output directories. Each contains screenshot and accessibility tree pairs for initial, keyboard switch and pointer return in two schemes and two sizes. The runner also checks document reload. Inspect any difference in text, status, focus or layout before accepting. A different local state variable is harmless if the same IDs persist within each edit.

The browser matrix writes synthetic images, accessibility snapshots and axe metrics outside Git. Long pages use additional `-part2.png` strips after 7500 CSS px to avoid compositor wraparound. Review both schemes, light and dark 1586 × 992 and 320 × 640 at 200% root text, long inputs and failed writes before acceptance. Keep actual web fonts, browser version, CI revision and privacy review with the release record. Never treat these results as a real MapTiler, hardware keyboard, live archive or screen reader test.
