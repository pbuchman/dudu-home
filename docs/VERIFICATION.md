# Verification ledger

Each entry records the build and scope tested at that time. Read older results as
historical observations, including any instructions for backups, map transfer, release
holds, checkpoint cleaning or desktop return. Use [release readiness](RELEASE_READINESS.md)
for open hardware checks, [local development](LOCAL_DEVELOPMENT.md) for reproduction
and [operations](OPERATIONS.md) for the current update procedure.
A past installation is never proof of what is currently installed.

## Material 3 Expressive / 1.7.0, code 41

The comparison starts at 1b22120, code 40. Both versions use synthetic
inputs. The [gallery](UI_GALLERY.md#material-3-expressive-comparison)
keeps the original source records. Use [the native matrix](WINDOW_LAYOUT.md)
and [the console procedure](../routebook/ui/MATERIAL.md) to repeat the checks.

| Scenario | 1.6.0 | 1.7.0 |
| --- | --- | --- |
| Wide menu | Four main actions above four shortcuts | Two rows of actions beside four shortcuts |
| Gate save, reopen via Settings, cancel | 1, 2, 1 activations | 1, 2, 1 activations |
| Day to diary, edit an existing place, submit | 1, 1, 1 activations | 1, 1, 1 activations |
| Visible desktop period measures and day stops | 7 and 1 | 7 and 1 |
| Chrome synthetic matrix | 40 states | 40 states |
| Minimum app target and document overflow | 44 CSS px and 0 | 44 CSS px and 0 |
| axe violations | 0 | 0 |

On the API 36 emulator, each build produced 27 synthetic window states on
each of five display and font profiles. The code 41 checks also covered the
76 dp inline cancel target, both animation settings, cancellation and repeated
action guards and a first launch without dialing. Some local compact captures
show the emulator launcher's tutorial behind the floating window. The panel
and its controls remain visible. The release gallery uses separate captures.
Its action fixture checks full icon opacity before taking the result frames.

Chrome used both system schemes at 1586 × 992 and 320 × 640 with 200%
text on the smaller viewport. The extra trip from a selected row to the
measurements and back is optional. It preserves keyboard focus on long
lists. The conflict test keeps the original revision through an update
from another session. Saving a stale draft requires an explicit comparison
and a separate write. A pending removal can be cancelled without a write.

In a separate recorded Chrome run with 24 synthetic journeys, selecting
the second row by keyboard exposed one selection and an enabled measurements
button by the first sampled frame. That frame arrived at 83 ms with standard
motion and 31 ms with reduced motion. The bounds of the row did not change
across 47 and 49 frames respectively. Only the standard run animated the
selection mark. These observations describe a single local run, not a timing
guarantee. The browser suite compares each cell to its column header.

Two independent implementations of the isolated contributor example
produced matching accessibility trees in all 12 states on each of two
rounds. The first round had a small antialiasing difference in one PNG.
After changing the period and adding a metric, all 12 image pairs were
identical. Both implementations passed keyboard, pointer and reload checks.

Keep results for a physical installation, vendor firmware, road use,
wake, live calls and robot actions separate. None is claimed for code 41.
Source CI and deployment checks are tied to the exact revision in the
release record. See [release readiness](RELEASE_READINESS.md).

## Material 3 / 1.6.0, code 40

The baseline is e88712b, with additional emulator-only instrumentation for matching
captures. Both platforms used invented fixtures. The [gallery](UI_GALLERY.md)
documents separate standard and loopback builds.

| Measurement | Before | After |
| --- | --- | --- |
| Radio home at 2000 × 1200, 240 dpi | 4 actions and 4 shortcuts | 4 actions and 4 shortcuts |
| Gate Save button | 220 × 52 dp | 552 × 56 dp |
| Gate Save, reopen via Settings, Cancel | 1, 2, 1 activations | 1, 2, 1 activations |
| Internet result and long chooser | 3 readings, 12 destinations | 3 readings, 12 destinations |
| Routebook day to diary, existing place edit, submit | 1, 1, 1 activations | 1, 1, 1 activations |
| Desktop diary measures and day stop visible | 7 and 1 | 7 and 1 |
| Smallest app control across 40 browser states | 28 CSS px | 44 CSS px |
| States with serious axe findings | 32 of 40 | 0 of 40 |

The Android pilot exercised invalid input twice, real save and return. The first
compact run exposed partially hidden inline cancellation after a scrolled
chooser. The shared banner now reveals the newly available action. The final
instrumentation opens the actual Settings list, verifies secure windows before
allowing synthetic empty previews, edits and cancels, checks unchanged storage
and opens the actual location and attribution explanations. Some other states
use presentation fixtures, including an action error, media explanation, reset
confirmation and offline readings. These do not contact a vendor.

The final matrix uses 27 frames and app-owned accessibility trees per profile.
At 800 × 480 with 160% type, inline photos now leave each action label on
one line. The narrow layout scrolls to the remaining rows. At radio size
and normal type both full rows stay visible.

The native inventory checks 27 surfaces and boundaries, four layouts and 18
source owners. Gradle validates the merged manifest. Negative checks cover
input privacy, interaction wiring, target sizes, state selectors and contrast
including the translucent card over white. The standard emulator suite and
compact marquee check passed on API 36. A rounding regression in fractional
street type was caught by the existing 18.75 sp assertion. Reading the exact
dimension from the style preserves both rows at user font scale.

The web pilot exercised the diary, selection, cancel, removal dismissal,
conflict, refresh and return. Early checks found a keyboard-inaccessible
scrollable map message and undersized startup controls. The final comparison
used Chrome 159 on macOS, 1586 × 992 and 320 × 640 with 200% root text,
light and dark, ten states each. The 21-journey guard, 29 UI unit tests and
42 browser tests passed. Focused repeats covered the final evidence capture
and two production bundle checks used synthetic APIs. Provider controls and
chart geometry are outside the app button minimum.

Two independent readers received separate copies without conversation history.
Each built an isolated trip archive with two periods and a count, then renamed
the second period and added recording quality. The same Dashboard, IDs and
quality role produced identical code and 12 matching PNG and accessibility
tree pairs per stage, including the final shared components. The runner checks
initial state, Tab and Space, return and reload in two schemes and two sizes.
Both identified PlaceRemoval as the warning owner. Keep the runner named
run-example.mjs so the module resolver selects example.tsx for the view.

The tests do not establish TalkBack performance, physical radio installation,
actual map service availability, live calls, robot state, driving, firmware
or wake behavior. Retain the earlier hardware evidence with its own build.

## Navigation import and saved screen state (source maintenance)

NavigationImportChecks uses the actual MainActivity admission predicate, a controlled read
queue and a fresh NavigationStore read. On `18c1275`, saving panel state, then completing
and handling the read before destruction, wrote the new list and still showed one lost-import
notice on restoration. The same-instance path wrote before resume, and a delayed older result
could overwrite a newer selection.

The fixed standard suite exercises seven cases: completion between save and destruction
retains the old list and reports one interruption; same-instance resume commits once with one
success; completion before save restores without an interruption; a retry survives a detached
old result; an older result cannot overwrite a newer selection; cancellation is silent; and
invalid input reports one failure without altering storage. Repeated resumes do not duplicate
feedback. The check asserts that the Bundle carries no URI or contents and that no external
navigation is attempted. These are panel lifecycle events on an offline API 36 emulator, not
forced process death or physical-radio acceptance.

## Roborock cancellation presentation (source maintenance)

In the standard SafetyChecks suite, the same offline API 36 instrumentation exercises
real MainActivity controls and an in-memory HTTPS connection. At baseline `3ee4cb9`,
the worker released the lease but manual Cleaning and Mop kept showing the cancelling
screen, with no menu or Back exit after four seconds. The background automatic screen
also remained visible. Only the destroyed-Activity case passed at baseline (1/7).

After the fix all seven cases pass at 1280 × 720, 160 dpi: manual Cleaning and Mop keep
the lease while cleanup is blocked, then show one terminal update, return to the menu
and allow system Back. Automatic cancellation before/after admission verifies zero/one
POST and unused/retained Warsaw quota respectively. Automation-only screens close and
an already open menu returns. A cancelled attempt whose worker has already cleaned up,
duplicate/stale callbacks and actual Activity destruction do not affect a newer attempt
or release the lease early. No robot, physical radio or firmware is part of these checks.

## Shared action ownership checks (source maintenance)

Synthetic executor ordering covers repeated/stale cleanup, alternate manual/automatic
admission and an Activity destroyed while the transport is still held. Only its owning
`ActionLease` can release it. Existing Binder, cooldown and cleanup checks remain in place
without simulating SYU or making a physical call. No new firmware acceptance is implied.

## Routine execution boundary checks (source maintenance)

The synthetic HTTPS transport checks an unsent rollover/expiry, an admitted unknown result,
manual and automatic presentation, timeout, cancellation, a detached screen and the order
of presentation versus real worker cleanup. One recorded outcome does not change when an
admission signal changes before the main thread presents it. No test sends a robot command.
Existing day-marker, travel and gate safety fixtures remain separate.

## Passive UI recreation checks (source maintenance)

The offline emulator checks cover interrupted import, stale document results, one passive
open after Activity recreation, forms and pause, normal Back and a new process. A dedicated
compact-window check covers the actual import picker entry and the passive trip exit at
800 × 480 with 2.0 font scale. The broad window suite passed both 1.0/1.6 cases and the
standard-width 2.0 case. On both the prior source and the lifecycle change, the old media
access dialog clips its Close control at 800 × 480 with 2.0 scale; the focused check does
not replace that result or change that unrelated dialog. No physical radio is involved.

## Departure queue contract checks (source maintenance)

Host fixtures check the inclusive queue-expiry boundary, including the last millisecond
before it, with monotonic time independent of the Warsaw day. Emulator fixtures distinguish
Activity delivery, send admission, terminal result, transport cleanup and presentation.
They exercise manual menu/Maps priority, cancellation and separate cleaning/media
reservation policies without contacting a robot or vendor Binder. These are source regression
checks; they do not add radio, natural-departure or firmware evidence to code 38.

## Stable 1.5.1 / code 38

- The owner reported that the installed 1.5.1-rc2/code37 preview works on DUDU7.
  Code38 changes the street card. Its physical installation and road observation are separate.
- The emulator rendered both privately supplied street examples as two complete stationary
  rows. At normal and enlarged font sizes the synthetic long name moved left only in its
  second row, reached the last word, looped, and kept moving across 500 ms location renders.
  A different street with the same long remainder restarted from the beginning. The threshold
  test compared an exact pixel fit with a viewport one pixel narrower. A single injected tap
  opened the passive trip screen. Move, hide and restore persisted across process restarts.
- Android 13 upgraded the signed code37 APK to the signed code38 APK in place. The gate
  settings, journey safety state, navigation configuration, Routebook database, trip totals
  and overlay position/visibility were byte-identical after installation. The queued GPS
  record remained pending. The real Cloudflare smoke test completed on Android 13 and 16.
- Debug app and instrumentation builds and lint passed (0 errors, 32 warnings). The full
  safety runners passed on Android 13 and 16 after updating two test-only stream collectors
  for Android 13. The API 36 speed suite passed 151 controlled assertions and 17 live
  assertions. Its diagnostic polling retries transient file-read failures during owner-only
  journal permission updates. Host tests for the detector, diagnostics, map index, installer and
  Routebook contract passed, as did the 36 Routebook browser tests.
- Seven reviewed [gallery captures](UI_GALLERY.md#151-gallery) record code38 in the
  Polish locale. The standard APK and the separate emulator HTTPS fixture have individual
  digests in the [capture manifest](images/1.5.1/manifest.json). The release page links
  the GitHub Actions runs for the pull request, merged revision and tag.


## Manual internet speed test, local 1.5.1-rc2 / code 37

The private candidate was installed over code 36 on an Android 13 emulator.
The gate preferences, journey session, all three synthetic destinations and the
Routebook outbox survived the update. A previously pending GPS row remained
pending. The final APK uses the same signing certificate as code 36 and completed
live Cloudflare measurements on Android 13 and API 36. Switching the Android 13
emulator to its cellular transport also produced a completed measurement.
These results describe the host-backed emulator networks.

The fourth tile was exercised at 1280 by 720 with 160 dpi and on a 480 dp
display with 1.6 font scale. The regression suite covered the gate/Binder
guards, navigation, cleaning and media scheduling. In the focused emulator
checks the first moving fix outside the gate area eventually launched a stand-in
media activity during a live fixture transfer. The parking scenario delivered
the gate dispatch to MainActivity and stopped the transfer before the missing
vendor service was reported. Phone dialing and media playback on the DUDU7
require the physical radio. Private evidence includes the test APK hashes,
screenshots, speed-test attempt IDs, normalized stage transitions and termination reasons.

## First movement after wake, local 1.5.1-rc1 / code 36

- A service-level replay used one-second synthetic fixes, a verified higher DUDU counter and
  a delayed first callback outside the gate area. A callback-free watchdog period, the first
  usable fix, sustained motion and one enqueue per target were visible in the time-window
  export. The gate received zero requests. A second replay started near parking, completed
  one simulated gate call and exercised a network failure in the cleaning transport. The
  runtime opened Yanosik after cleanup and requested Spotify ten seconds later.
- Checks cover equal and overlapping accuracy radii, stale and mock fixes, same-cycle
  restart, manual Maps, duplicate gate success, all four notification/usage access
  combinations and correlation across delayed callbacks. Separate cases reproduce an
  in-flight cycle change, a 120-second expiry after a gate-area change and two Spotify
  requests when a late counter opens a second logical cycle.
- Android instrumentation held the Routebook worker past the GPS age limit and inspected its
  real SQLite files. A failed insert did not produce a first-commit marker. Both GPS and power
  retained their records after a transport error and process restart. Valid synthetic ACKs
  removed both pending rows and updated the diagnostic counts. The private journal and export
  use the existing collector protocol.
- The Android build, lint and full safety suite passed on an API 36 emulator at 1280 by
  720 and 160 dpi. An in-place update from code 35 retained the Routebook database identity,
  journey preferences and location access. With network access disabled, a real emulator
  reboot followed by synthetic GPS yielded one enqueue per target and a working local export.
  Granting notification and usage access subsequently produced a bound listener, zero Spotify
  sessions and the launcher category. The emulator had neither target application installed.
- Routebook's shared fixtures, production build, all 93 backend tests against a disposable
  PostGIS database and 29 UI unit tests passed. The Android HTTPS integration also passed
  32 checks against local Fastify, PostGIS and Chromium, including lost ACK, process restart,
  partial rejection and recovery from an invalid ACK. It committed 244 unique test points.
- Two natural departures on the physical DUDU7 are pending. Compare the driver observation
  with a local export for a first good fix already in motion and for a start near parking
  followed by an automatic call. [Collection instructions](DIAGNOSTIC_JOURNALS.md).

## Stable 1.5.0 / code 35 - owner acceptance on 2026-10-27

- The owner explicitly confirmed both acceptance scenarios on the installed RC1/code34:
  successful automatic departure gate call → observed robot start → Yanosik → audible
  Spotify; and a later same-day departure showing the quota skip without another cleaning.
  These are owner-confirmed physical observations, not newly captured raw test logs.
- Code34 installation and its exact release artifact were verified during the operational
  update. The existing map, configuration/navigation and safety/session state were preserved,
  and monitoring was verified healthy. No map rebuild, new routine or backend change is implied.
- Stable code35 changes version metadata and documentation only; RC application behavior is
  unchanged. Its separate radio installation has not been performed. The owner acceptance
  above belongs to code34 and must not be relabelled as a code35 device test.
- On the stable metadata revision, `assembleDebug`, `assembleDebugAndroidTest` and
  `lintDebug` passed with JDK17 and SDK36. Built APK metadata independently reports
  `com.pbuchman.duduhome`, code35 and version1.5.0. Version/doc-link/whitespace checks passed;
  no application, installer or backend behavior source differs from the RC baseline.
  Final review, privacy and PR/main/tag CI remain separate coordinator gates.
- Firmware process/dump formatting, a maintenance observer process and accessibility-probe
  availability required private operator handling during the RC update. No generic installer
  fix is included here. Historical unobserved cancellation, multi-phone, firmware/OTA, repeated
  wake and location-accuracy scenarios remain limitations.

## Unified departure candidate 1.5.0-rc1 / code 34, 2026-10-27

This records RC preparation. Later installation and owner acceptance above supersede its
then-pending hardware status; the original build/emulator evidence remains attributed to RC1.

- Public RC5 plus reviewed code33 street/schema3/panel/layout/diagnostic source and scoped
  updater source are integrated in one branch. No predecessor history or runtime data copied.
- Android debug/instrumentation builds and lint passed. Pure detector/queue/continuation,
  progress (20,000 home and 20,000 motion samples), trip/timer/street/heading/diagnostics and
  Routebook protocol checks passed. Native fake Roborock transport checks cover no-write
  denial, midnight, failed persistence and retained admitted-send quota without a real robot.
- Installer host tests: 26 passed; bounded cleanup: 6; private tools: 9; navigation: 6;
  privacy-scanner regression: 1; fresh installer: 5. These are synthetic ADB/input tests,
  not a radio installation. Map/parser and short-heading suites each passed all 7 tests
  using pinned pyosmium 4.3.1; no owner map was built or changed.
- Local Routebook build and contract passed. Backend: 53 passed, 7 database-dependent skipped;
  UI: 29 passed; parking: 6 passed, 2 database-dependent skipped. Deployment templates: 5;
  deployment plan: 12. CI separately runs PostGIS/nginx/browser checks. No backend deployed.
- Local APK is code34/1.5.0-rc1; signature verifies and matches the prior local code33 APK.
  This does not verify the installed radio signature. Source-only publication excludes APK,
  map, private configuration, robot credentials, navigation values and signing material.
- Working-tree/history scanner with all private denylists passed; generic icon/schema words
  and ordinary prose were manually reviewed. No new image or runtime capture is published.
- Physical ADB discovery, including cached authorized endpoint and mDNS, found no available
  radio. Installed version/signature, installation and real departure/robot/audio/same-day
  repeat acceptance remain pending. Do not call this physical confirmation of the fix.
- Five emulator layout profiles passed: radio, radio large font, landscape, compact and
  compact large font; 21 captures each (105 total), with actual pixel/density/font checks.
  The capture runner pins rotation while taking overlays because the phone launcher can
  otherwise switch back to portrait after the tested Activity closes.
- Installer prerequisites use an isolated radio-size display and restore previous settings;
  the compact large-font layout left by a preceding run is unsuitable for the full-suite
  drag fixture. The emulator-only update test substitutes the unavailable vendor idle probe
  only after verifying its serial/hardware and absence of the vendor call service. Production
  idle verification remains fail-closed.
- Full emulator SafetyChecks passed, including runtime-to-Activity cleaning feedback and
  subsequent media dispatch, native fake Roborock send admission and quota preservation.
  A new UI polling fixture was corrected to stop treating a finishing Activity as an active
  presentation owner; elapsed feedback and exact-once dispatch assertions remain.
- The final emulator installer run passed: actual Package Manager signer mismatch rejection,
  in-place install/import/retry under the persistent update block, encrypted synthetic
  credentials, and preserved safety/session/trip/quota state across restart. Display settings
  were restored. No actual radio idle/transport or Roborock cloud behavior was tested.
- PR/main/tag CI gates are recorded by GitHub Actions and the release page. Stable 1.5.0
  remains held on hardware acceptance and a separate final versionCode/CI.

## Departure continuation 1.4.0-rc5 / code 32, 2026-10-27

- Scoped source baseline is public RC3. Separate local street/layout changes are excluded.
- Local Routebook build passed; backend tests: 53 passed, 7 database-dependent skipped;
  UI tests: 29 passed. Independent parking checks: 6 passed, 2 database-dependent skipped.
  Contract, deployment templates (5) and deployment-plan checks (12) passed. No service deployed.
- Pure Routebook protocol/shared-fixture and trip/timer checks passed. Installer, navigation,
  private-tooling, public-scanner and diagnostics checks passed. Two optional OSM tests skipped
  without pyosmium; CI supplies that dependency.
- Working-tree/history privacy checks with private configuration, robot credentials and full
  navigation denylist passed. Reported generic schema/icon vocabulary and prose were reviewed;
  no private values were added. No images or runtime artifacts are publication inputs.
- Android debug/instrumentation build and lint passed. Pure detector/queue/progress tests
  passed, including stationary departure without an initial media standstill, cancellation
  baseline, duplicate callbacks/GPS, origin/cycle/generation binding, grace and expiry.
- Full emulator SafetyChecks and first-launch/no-dial passed on Android 36. New production
  runtime/service-adapter checks exercise manual/return/failed/unsent calls, pre-enqueue and
  between-step cancellation, fresh GPS, manual Maps, unavailable/working Yanosik and expiry.
  An initial run exposed leaked synthetic gate-attempt state; fixture cleanup was corrected
  and the full rerun passed. No physical executors were used.
- Local APK signature verification passed and matches the existing local code-31 artifact.
  This is not verification against the installed radio. Final PR/main/tag CI gates are
  recorded by GitHub Actions and the release page, separately from the checks above.
- Physical ADB was unavailable. Installed version/signature, installation, uninterrupted
  departure, audible Spotify playback and no repeats after a traffic stop remain unverified.
  The code-level diagnosis is consistent with the report, not a captured radio incident.

## Installer accessibility compatibility - October 19

- Twenty-six synthetic host update tests pass, including existing no-backup/input/signature/
  import safety checks plus fresh/stale/disconnected/incomplete/truncated probe handling,
  exact node-count checks, redacted text handling, explicit process/busy evidence and restart
  refusal. Full-wrapper checks refuse changed/missing/corrupt maps and nonempty SQLite sidecars
  before APK/configuration mutation; cleanup preserves sidecars appearing after preflight.
  No physical ADB/device command was executed by this implementation workstream.
- Radio UI reads use the existing connected Wispr ProbeReceiver; no UIAutomator fallback.
  Passive trip smoke verifies visible resource/control structure only. Start/Pauza/Reset/time
  text remains unverified because the adapter deliberately redacts non-Wispr text.
- Changed/missing/corrupt maps fail before overwrite/sidecar cleanup. Source inspection shows
  maintenance is action admission protection, not universal TripController/OfflinePlaces
  exclusion. An enforced transfer-time gate and physical acceptance remain outstanding.
  Equal-hash no-transfer behavior is retained with explicit process-absence checks.
- The October18 direct-transfer/partial-retry results below describe earlier tooling and
  do not establish current safe map-replacement support.

## Single-file map/update tooling - October 18

- Host update tests:15, bounded legacy artifact cleanup:6, private configuration tools:9 pass.
  Map format/parser:7 and source-heading:7 pass with actual osmium4.3.1, including toy PBFs.
  They cover identical-hash zero transfer/unchanged mtime, changed/missing/corrupt remote maps,
  bad local database/policy/schema/signing input, partial transfer and explicit retry, symlink
  refusal, SQLite sidecar handling, blocked imports and failure after release without call interruption.
- Coordinator's emulator update/import test passes with a generated alternate signer rejected
  by Android, followed by correct-signer retry. It preserves byte-identical dial cooldown,
  daily quota, journey/departure state and paused trip data, encrypted credentials and navigation,
  retains the independent outer block after consumed import and creates no backup directory.
- Coordinator's actual Android ADB map smoke passes fresh/changed transfer, two identical-hash
  skips, injected partial write with retained block and explicit retry to the expected SHA.
  Host and emulator retain exactly one `places.sqlite`, including after opening the passive
  trip screen; stale SQLite journal/WAL/SHM files are handled under quiescence.
- Android build/test-APK/lint, baseline emulator no-dial/SafetyChecks, pure trip/detector/progress,
  navigation/privacy tooling and unchanged Routebook build/unit suites passed in coordinator checks.
  Routebook database-dependent tests retain their existing seven skips.
- No physical radio installation, real call/robot action, owner archive cleanup, driving/wake
  acceptance or publication was performed. Older backup/manifest/atomic-map evidence below
  describes historical tooling and does not prescribe the current update path.

## Local window layout candidate / code 31, 2026-10-18

- Based on frozen code-30 source `95d7721` in an isolated local worktree. Android
  `assembleDebug`, `assembleDebugAndroidTest` and `lintDebug` pass. The existing pure
  progress/cancellation/equivalence checks pass over 40,000 synthetic home/motion samples.
  Trip/time, diagnostic power/profile, retained-street (28) and heading host checks pass.
  Map fixture suites pass with four optional parser cases skipped in this environment; all
  six navigation-tool checks and the working-tree privacy scan pass. Lint has no errors
  and retains 32 warnings, including layout-efficiency and existing copy/resource warnings.
- The focused emulator-only window harness covers first-run, menu, both setup forms,
  error presentation, native settings/media/reset alerts, twelve long navigation choices,
  inline progress, seven floating progress states, overlong message scrolling and the
  preserved passive street card. Its checks require full text, visible 48 dp controls,
  bounded dimensions, no dial reservation and no action executor.
- All five final coordinator-run display/font profiles passed 21 captures each (105 total),
  including 2000 × 1200 at 240 dpi, 1280 × 720 at 240 dpi and 800 × 480 at 160 dpi,
  with normal/enlarged fonts. The empty first-run fixture is visibly capturable without
  weakening production protection. Compact error controls fit at normal font and remain
  reachable by scrolling at enlarged font. Native drag, persisted position and hide/restore
  across process restart and 2000 × 1200 → 800 × 480 resize passed separately.
- Full emulator SafetyChecks passes on the final candidate APK with normal 2000 × 1200,
  240 dpi, font 1.0 and GPS permissions denied. It covers real progress window/menu
  rendering, cancellation/stale tokens, native 350 ms hold/drag, notifications and wrapped
  street UI, alongside fake Roborock/media/Maps transports and missing-SYU gate safety.
  No physical device, real robot, media playback or DUDU IPC was exercised.
- Capture details are tracked in WINDOW_LAYOUT.md. Physical radio display/touch, movement
  and vendor-overlay acceptance remain pending. No physical action, installation or
  publication was performed by the presentation implementation worker.

## Local source-heading candidate / code 29, 2026-10-16

- Built from the frozen local code-28 source in an isolated private non-Git source copy.
  `assembleDebug`, `assembleDebugAndroidTest` and `lintDebug` pass. Pure trip/time/power,
  29 street-stability/resolver checks and the finite-support/policy/direction checks pass.
- Seven heading tests include independent invented geometry and actual toy-PBF parsing
  through both builder passes. Five existing format/locality-parser tests and eleven
  map-update tests pass with the computer osmium environment. A synthetic million-node
  incidence benchmark measures bounded memory/disk mechanics, not national-build duration.
- Android SQLite fixtures compile for schema 2/3, straight/reverse/unnamed turns,
  stationary/no-bearing/no-speed/poor GPS, invalid support/policy, parallel ambiguity,
  locality retention and query overflow. They were not run on an emulator or radio in
  this candidate session. Existing online/generation tests remain unchanged.
- Exact new national-pack replay, independently labelled held-out evidence and physical
  radio presentation/latency acceptance remain pending. No installation, publication,
  physical action or claim of national correctness follows from this candidate.

## Local street integration / code 28, 2026-10-16

- Built from merged code 27 (`44f9f1f`) plus the existing local code-24 street contract.
  Manual controller integration retains the session timer, input epochs, atomic checkpoints,
  passive diagnostic power observer and independent v1 GPS/v2 power queues. No gate,
  cleaning, media, road geometry or street-confirmation threshold changes are included.
- `assembleDebug assembleDebugAndroidTest lintDebug` passed. A fresh-worktree SDK-path
  failure was resolved by supplying the installed SDK through ANDROID_HOME; no source or
  dependency change was needed. The APK uses code 28 / 1.4.0-rc3-local-street2 and the
  existing local signing certificate. Exact source/APK hashes remain in the private receipt.
- Trip distance/session-time, radio profile/debounce and all 29 street-stability checks
  passed. The synthetic map suite passed three cases and skipped two optional parser cases
  without pyosmium. The separate Routebook protocol suite passed all 84 GPS assertions and
  the shared v2 request/ACK/validation checks.
- Detector/departure/motion/priority/progress checks passed. Installer (10), private tools
  (8), navigation (6), public-tree regression (1), fresh installer (5) and diagnostics (4)
  tests passed. The source diff passes whitespace validation.
- Routebook build and unit suites passed unchanged: backend 53 passed, 7 database/runtime
  cases skipped without their integration environment; UI 29 passed. No backend/browser
  runtime acceptance or Home Dev deployment was performed for this Android-only merge.
- The existing emulator session regression was adapted for the new resolver type and
  generation, and the complete test APK compiled. Instrumentation, first-launch/no-dial,
  radio update, real GNSS, street presentation and power/sleep acceptance were not executed
  by this integration worker. Those remain separate coordinator/runtime checks.

## Integrated 1.4.0-rc3 / code 27, 2026-10-16

- Corrected in-car time uses full-resolution GPS coverage while preserving the original
  recorded time, raw points and observed stops. Conservative historical estimates and
  provisional tails are labelled separately from physically confirmed power exclusions.
  Both shipped power-profile registries remain untrusted by default.
- Android debug/instrumentation builds and lint passed. Full emulator SafetyChecks,
  session UI inspection and first-launch/no-dial passed. Separate Routebook instrumentation
  passed 68 queue/storage/upload assertions, seed (2), force-stop/resume (4) and attached
  service integration (10). The service test first refused missing emulator permissions;
  after the documented grants it passed without weakening the production guard.
- Pure timer/profile checks, all 84 existing GPS protocol assertions and the new shared v2
  request/ACK fixture passed. Checks cover OFF debounce/expiry, motion contradiction,
  generation boundaries, independent GPS/power failures and rollback-compatible storage.
  Actual Android HTTPS-to-PostGIS-to-browser acceptance passed all 32 existing v1 checks
  with an unchanged application APK. This does not establish physical vendor IPC behavior.
- Backend/PostGIS finished with 92 passes and one optional nginx subtest skipped. Real
  nginx isolation was covered separately by all eleven PostGIS/nginx/Chromium acceptance
  tests, including a real browser correction and late-GPS reversal through native SSE.
  All fifteen independent parking/quality checks passed. Runtime coverage includes additive migration over GPS data,
  durable/idempotent v2 ACKs, authentication/body/rate limits, power-only SSE revision,
  cross-view parity, trusted ON veto, clock-only maturity and actual RC2 backend rollback
  on the upgraded database with preserved v2 observations. Six offline quality-study
  tests confirm that synthetic or incompletely labelled evidence cannot pass the target.
- All 29 UI unit tests and 36 browser tests passed, including desktop/mobile presentation,
  late corrections and server-relative refresh when the browser clock is one hour ahead
  or jumps backwards. The first broad browser invocation lacked its fixture environment;
  the correctly configured complete rerun passed. The existing analytics immutability
  test now fixes its store clock, retaining exact response assertions despite the new
  calculation timestamp.
- Independent performance checks returned the 366-day, 543,245-point range in 4.94 seconds
  and a dense 17,280-point day in 345 ms. A separate correction-specific 20,001-point range
  took 161 ms. These are synthetic local timings, not a Home Dev service guarantee.
- Deployment template/plan checks, installer, detector, progress, diagnostics and private
  source/history scans passed. Two optional local OSM cases were skipped without pyosmium;
  CI installs the pinned dependency. Generic privacy-vocabulary hits were reviewed.
- The owner explicitly approved this rollout without a new backup. Deployment must retain
  raw points/configuration, verify the pre-existing archive prefix and use additive metadata.
  Source-only publication still requires green PR, merged-main and tag checks; exact links,
  merged APK provenance and Home Dev receipts are recorded after those gates complete.
  Radio installation, firmware-bound power interpretation and the independent first-100
  detection study remain pending. No 95-percent field result is claimed.

## Integrated 1.4.0-rc2 / code 26, 2026-10-15

- Recorded time is derived from the raw GPS archive, including stationary recording and
  parking between journeys. Day/range/analytics values use the same interval-union rules.
  Android manual session controls remain independent of Routebook collection and upload.
- Android debug/instrumentation builds and lint passed. Focused session checks cover old
  state migration, receive/awake clocks, stationary fixes, gaps, persistence, failed writes
  and reset races with queued fixes and resolver results. Full emulator SafetyChecks and
  first-launch/no-dial passed on the final code-26 APK; the session screen was inspected.
- Initial emulator runs exposed asynchronous notification and Activity/service test
  synchronization assumptions. Tests now await actual state with bounded diagnostics and
  retain the original assertions. Those diagnostics identified a SystemUI ANR stealing
  focus; the full suite passed after a cold start of the dedicated emulator. Production
  automation timing and safety rules were not relaxed.
- Backend/PostGIS finished with 71 passes and one optional Docker/nginx skip. Coverage
  includes interval overlap, duplicate timestamps,
  exactly 30 seconds versus 30.001 seconds, long stationary recording, both Warsaw DST
  changes, midnight, late uploads and repeatable-read consistency. Real nginx isolation
  and browser acceptance passed separately. All nine shared ingest fixtures and 84
  Java protocol assertions remain unchanged and pass.
- All 25 UI unit tests and 28 Chromium tests passed. Real PostGIS/nginx/Chromium acceptance
  passed 10/10 without skips, including 1,940 seconds of continuous recording displayed as
  32 min 20 s while journey elapsed time is only 2 min 20 s. Desktop/mobile screenshots,
  absent/null/zero states, loading/errors, late-data refresh and stale-response rejection
  were verified. Expected analytics busy responses recovered through bounded retries.
- A 366-day, 543,245-point HTTP range returned in 5.33 seconds in the final full independent
  suite; a dense 17,280-point day took 150 ms. The initial heavily loaded run exceeded the
  unchanged 20-second test budget, so its timing was not treated as a passing result.
- Actual Android-to-HTTPS-to-PostGIS-to-browser acceptance passed all 32 checks with an
  unchanged application APK. Existing queue recovery, commit-visible ACKs, old-client
  payloads, backfill and private/public separation remain covered. Deployment template,
  installer, detector/progress and source/history privacy checks also passed.
- The privacy scanner's exact browser-module exception now includes TypeScript test files;
  regression tests still reject standalone private labels and historical leaks. Private
  configuration denylist and manual generic-vocabulary review passed before publication.
- PR, merged-main and tag checks remain separate release gates; their final links and the
  merged APK provenance belong on the release page and private receipt. Home Dev deployment
  requires a verified backup and archive/configuration preservation checks. APK installation,
  real GNSS, driving, touch and vendor sleep/wake on the physical radio remain separate.

## Integrated 1.4.0-rc1 / code 25, 2026-10-15

- Home Dev owns detailed analytics; Android production changes are confined to location
  card UI/preferences/resources and version metadata. GPS collection, v1 payloads,
  durable queue, gate/robot/media execution and canonical map derivation are unchanged.
- Versioned Android debug/instrumentation builds and lint passed. Full SafetyChecks and
  first-launch/no-dial passed on a dedicated Android emulator. Focused panel tests passed
  through force-stop/restart, hidden/visible restoration, automation suppression, bounds
  and four viewports; synthetic captures were visually inspected. No physical radio was used.
- Routebook build and all nine shared contract fixtures passed. All 56 backend cases were
  exercised, including the separately enabled nginx proxy case, on real disposable PostGIS.
  Coverage includes upgrade from v1-only schema, metadata durability/conflicts, immutable
  raw points, backfill revisions, worker limits/responsiveness/shutdown and process/DB restart.
- All 20 UI unit and 20 browser tests passed. Independent acceptance passed 10/10 without
  skips against compiled API, real PostGIS and nginx, with desktop/mobile Chromium. It
  covers stop/gap boundaries, quality-qualified speed, DST/midnight, comparison direction,
  metadata CRUD, stale-detail rejection, SSE refresh and shared chart/map/replay cursor.
  Concurrent analytics reads exercise the explicit busy response and bounded GET retries.
- The existing Android-to-HTTPS-to-PostGIS-to-browser acceptance passed all 32 checks:
  commit-visible ACKs, lost ACK/restart, immutable retry IDs, bounded backfill, partial and
  invalid ACK recovery, public/private isolation and real SSE refresh. The app APK hash
  remained unchanged. Map styles in automated tests are synthetic; provider acceptance
  and actual radio delivery are separate from those results.
- Pure Routebook checks passed 84 assertions. Trip, detector/progress, radio-update (8),
  private-tools (8), navigation (6), public-tree (1), fresh-installer (5), diagnostics (4),
  deployment templates (5) and deployment-plan (12) checks passed. Two optional local OSM
  parser cases were skipped without pyosmium; CI installs its pinned dependency.
- Public-tree/private-denylist and final PR/main/tag gates are required before publication.
  Exact CI links, merged revision and post-backup Home Dev deployment outcome belong on
  the release page and private artifact receipt, avoiding claims based on a pre-merge build.
- The signed APK remains private. Radio installation, real touch, GNSS, driving and vendor
  sleep/wake acceptance remain with the separate radio-update thread. This release does
  not incorporate the separate uncommitted code-24 street-stability candidate.

## Historical local movable trip panel, 2026-10-15

- Isolated change based on `a872ecb`; the separate uncommitted street-stability candidate
  was preserved. This is not a new release or a radio installation.
- `assembleDebug`, `assembleDebugAndroidTest` and `lintDebug` passed. Production edits are
  confined to trip presentation/preferences/resources; GPS, Routebook and action execution
  are unchanged. Analytics extensions were assessed as proposals, not implemented.
- The complete emulator SafetyChecks and first-launch/no-dial script passed again on the
  final APK at 2000 x 1200. The script was pinned to the dedicated emulator and its display
  rotation; existing emulators and physical devices were not selected for these checks.
- Focused emulator checks passed: initial top-right placement, interior left/down dragging,
  edge clamping, no Activity launch after dragging, dismissal, explicit restoration,
  automation suppression, long-name reflow and unchanged active state/generation/nonzero total.
- Seed, immediate force-stop, restore, immediate force-stop and visible phases passed with
  distinct process IDs. Saved position and visibility survived. Synthetic captures were
  visually inspected at 2000 x 1200, 480 x 1024, 720 x 1280 and 1024 x 480, density 240.
  The short landscape viewport scrolls the address while both header controls remain visible.
- The tests exposed and verified fixes for header baseline clipping, inherited close-button
  padding and asynchronous preference loss at process exit. Final interaction writes commit
  before acknowledging success; injected failed commits retain the prior UI choice and report
  failure. No per-move disk writes were added.
- Pure trip, detector/progress and Routebook checks (84 assertions) passed. Radio-update (8)
  and public-tree tests passed. Two optional OSM parser cases were skipped without pyosmium.
- Routebook build, 19 backend tests, 13 UI tests and 9 shared contract fixtures passed;
  two PostgreSQL/PostGIS process/integration cases were skipped without a dedicated test DB.
- Real DUDU touch, GNSS, sleep/wake and installation are unverified for this local change.
  All new test locations and state are synthetic. Captures/APKs remain local build artifacts.

## RC3 local validation: 1.3.0-rc3 / code 23, 2026-10-13

- Scope: early three-second any-direction departure, independent persisted cycle opportunity,
  schema-2 locality evidence/quality and private rejection diagnostics. Exact contracts are
  in FUNCTIONAL.md, WHERE_AM_I.md and RELEASE_1_3_0_RC3.md.
- `assembleDebug`, `assembleDebugAndroidTest` and `lintDebug` passed for code 23.
- Detector/progress checks passed for a gate close to parking, GPS accuracy 15 m, reversing,
  already-moving initial fixes, gap/quality recovery, boot/wake/restart protection and
  failed-persistence closure. Cleaning/return/exit behavior stayed identical over 20,000
  synthetic samples; the retained motion baseline also matched over 20,000 samples.
- Trip pure checks and five synthetic OSM parser tests passed with osmium installed.
  Radio-update (8), diagnostics (4), private-tools (8), navigation (6), public-tree (1)
  and fresh-installer (5) tests passed.
- Routebook Java checks passed with 84 assertions. `npm ci`, build, nine contract checks,
  19 backend tests and 13 UI tests passed. Two local PostGIS cases were skipped; the green
  initial PR/branch Routebook CI below ran actual PostGIS and browser checks separately.
- Full emulator SafetyChecks, including DepartureCycleChecks, JournalChecks and LocalityChecks,
  passed; first-launch no-dial and the overlay visual check passed. Synthetic same-signature
  backup/update/import and quota preservation passed. The final incremental SafetyChecks
  run after failed-write latch hardening also passed the full gate/robot/navigation/progress/
  cancellation/trip suites.
- The extended installer harness passed exact consumed `departure_cycle` state preservation
  across backed-up update/import and process restart, alongside existing quota/navigation/
  signature checks.
- Working tree and complete history passed the private config/Roborock/navigation denylist
  scan, with manual review of generic existing vocabulary. Public screenshots remain the
  historical gallery, not new physical-radio captures.
- Read-only diagnostic collection on the emulator passed: 803 journal records and three
  correlated attempts. The monitor was unavailable in this synthetic stopped state, so this
  does not verify a live monitor dump or hardware collection.
- National schema-2 pack completed from source timestamp 2026-09-27T20:23:36Z:
  3,469,164,544 bytes, 30,345,794 roads, 109,263 settlement points, 8,622,804 addresses and
  26,879 areas, including 26,791 administrative-locality areas. The historical schema-1
  pack had 219 areas. Actual source data, database, SHA-256 and manifest stay outside Git.
- Full `radio_update.map_manifest` validation and `install_map` staged transfer/hash/atomic
  rename passed on a dedicated Android 36 emulator; installation took 35 seconds.
  NationalMapChecks covered 64/64 sampled roads: 59 street matches, zero wrong streets,
  resolver p95 43 ms and maximum 91 ms. All 32 sampled administrative-level-8 interior
  points matched with zero ambiguity. No actual names/coordinates were printed. These
  samples do not certify nationwide accuracy, radio performance or actual driving.
- Local APK signing certificate matches the known key. The final merged-source APK/hash
  manifest will be prepared privately after merge; emulator map installation is not radio
  installation.
- Initial source commit `0e43336` passed both PR and branch CI (`check` and Routebook,
  including PostGIS/browser): [PR #10 checks](https://github.com/pbuchman/dudu-home/pull/10/checks).
  Final PR, merged-main and prerelease-tag gates are enforced separately; final results
  belong on the release page. This entry does not claim main/tag checks are completed.
- Code/data diagnosis identified directional/minimum-displacement gate suppression and
  missing administrative locality polygons. Current physical-radio cause is unconfirmed.
  ADB hardware access is unavailable; no new installation or current installed version is
  confirmed. Historical radio evidence below is not RC3 acceptance.
- Pending hardware: good GPS at parking before departure, forward/reversing movement,
  stop/poor-fix/gap controls, restart/update/menu deduplication, genuine return and qualified
  rearm, two real vendor wake cycles, locality/street city/village comparison and diagnostic
  event → dispatch → snapshot → own dial → outgoing → idle correlation. Preserve cleaning
  daily quota, gate-before-media priority and pre-send cancellation behavior.
- Publication remains source-only. Private map/config/APK/diagnostic artifacts are not assets;
  existing gallery captures retain their historical provenance.

## Versioned 1.3.0-rc2 / code 22, 2026-10-09

- The versioned debug app and instrumentation APK built successfully; lint passed.
- Full emulator safety/UI/cancellation and first-run no-dial checks passed again after the
  version bump. The unchanged implementation's detector/progress/trip evidence follows below.
- Routebook pure policy/protocol checks passed with 84 assertions. Private-tool, navigation,
  public-tree, fresh-installer and radio-updater tests also passed.
- Staged tree and complete history passed the private configuration/Roborock/navigation
  denylist scan. Schema icon vocabulary and ordinary prose matches were manually reviewed;
  three new synthetic screenshots were visually checked before publication.
- Local versioned APK SHA-256:
  `5ce3ebe37a45ddc2be80cd9cd0072a1ddac870e19ee9fad4d0c90951a268e0a8`.
  It remains private. Published street screenshots retain their earlier code 21 provenance.
- PR and merged-main Actions are publication gates; the release page records their results.
  No physical radio installation, actual journey or backend deployment was performed.

## Local cancellation and street layout, 2026-10-09

- Isolated checkout based on `c04a686`; no publication, release or physical radio update.
- `assembleDebug`, `assembleDebugAndroidTest` and `lintDebug` passed.
- Detector and progress checks passed, including independent cancellation/rearming,
  stop/restart baselines, preserved gate priority and equivalence of 20,000 home plus
  20,000 motion samples outside the new cancellation path. No private replay files were used.
- Full emulator safety/UI and first-run no-dial suite passed on a 2000 x 1200 landscape
  display. Cancellation checks cover process/session tokens, repeated and stale clicks,
  discarded pre-send diagnostics including late callbacks, deferred reservations,
  partial media completion, wake-cycle ownership, cleanup and notification actions.
- Street layout checks exercise 390/260 dp cards and font scales 1.0/1.4. Synthetic gallery
  checks verify the entire overflow button fits its attached window, including its 76 dp
  touch height. The measured-height regression was found during screenshot review and fixed.
- Trip checks passed; the optional pyosmium parser case was skipped because the local
  dependency is unavailable. Routebook backend and physical GPS were not retested by this change.
- Build logs and synthetic screenshots are local artifacts under `build/cancel-*` and
  `build/ui-checks`. APK SHA-256:
  `ba3328b41115f203b341ff6f32f78e97453ad5bd3c6496a7704ae91f44ee2cf8`.
- Real DUDU overlay/touch behavior, own-call cancellation, robot transport cancellation,
  Yanosik/Spotify and qualified rearming during an actual journey remain hardware checks.
  Emulator success does not establish physical gate opening, robot movement or playback.

## Combined 1.3.0-rc1 / code 21, 2026-10-06

- Consolidated Android and Routebook source after main PR #7. Existing application safety
  behavior is retained; version code advances beyond the detached code 20 experiment.
- Debug APK, instrumentation build and lint passed. Existing detector, trip, progress,
  private-tool, navigation, radio-updater and installer unit checks passed. The optional
  pyosmium parser case remains skipped in the local Python environment; CI installs it.
- Full Android emulator safety/UI and first-run no-dial checks passed on isolated userdata.
- Routebook Android storage/upload checks: 44 assertions; seed/restart: 5; actual monitor
  callback integration: 10, including manual trip OFF/PAUSED and busy automation.
- Routebook pure Java checks: 84 assertions. Backend: 37 tests passed with actual synthetic
  PostGIS, including compiled process/database restart. UI: 13 unit and 13 browser tests.
  All nine shared contract cases passed. Browser tests now pin their historical fixture
  date and explicitly enable synthetic development mode, independent of the real date.
- Actual Android HTTPS -> Fastify -> PostGIS -> production UI/SSE acceptance: 32 checks.
  Verified lost ACK/restart, stable retry IDs, latest before 200-point backfill, partial
  rejection, invalid ACK recovery, 244 unique committed points and private/public separation.
  TLS uses an ephemeral test CA trusted only by instrumentation; APK hash stayed unchanged.
  MapTiler style/logo are substituted in these tests, so they do not prove provider access.
- Disposable Docker PostGIS/Fastify/Nginx isolation probes passed. Five deployment-template
  and 12 Cloudflare-plan tests passed. Actual deployment hosts are explicit private inputs.
- Privacy checks distinguish npm semantic versions from four-octet private addresses and
  exact browser dependency tokens from short labels; regression checks preserve rejection
  of real address/standalone-label leaks. Private values and APKs are not publication inputs.
- No physical radio installation, real GNSS, wake, final TLS ingest or steering-wheel
  dictation was accepted by these local checks. Follow INTEGRATED_RELEASE.md.


## Main release rebuild, 2026-10-06

- Verified fetched main merge `39874ef` contains PR #7; application tree is identical to
  `04ef6e3`. No Routebook code is present in this main release.
- Fresh isolated worktree: assembleDebug, assembleDebugAndroidTest and lintDebug passed.
- Trip/distance, map format validation, radio updater, detector/motion/priority, synthetic
  equivalence, progress, private tools, navigation, privacy tests and fresh installer passed.
  The optional pyosmium parser test was skipped because the current Python lacks osmium;
  existing full-index SHA-256 was independently verified against its manifest.
- Emulator safety/UI and first-run no-dial checks passed using isolated userdata. An initial
  run correctly rejected code 19 over an existing emulator code 20; original test data was
  retained. Physical radio tests were not run.
- Real emulator update/import CLI passed: mismatched phone refused, signature-checked
  backup/update, encrypted import, complete navigation and daily quota preserved on restart.
- Private rebuilt APK SHA-256:
  `ee7800dbac9327b4f85eeaf67fd20b0640e4909cd3ca71bc922f78edd2c3792a`.
  Version remains 1.2.0-rc1/code 19. Local debug signing verified; compare with the radio
  before update. This rebuild hash replaces neither older artifact evidence nor installed hashes.
- README, release readiness and local handoff corrected to reflect merged source versus
  previous radio-verified 1.1.0. No remote documentation update or stable release claim.
- See RELEASE_MAIN_20261006.md for the cumulative feature boundary and radio sequence.


## 1.2.0-rc1 / code 19: location and trip candidate (September 28)

- Debug app, instrumentation APK and lint passed. Full emulator SafetyChecks, trip lifecycle, delayed notification navigation, background overlay and first-run/no-dial checks passed. The real installer CLI test passed signature-checked update, encrypted import, complete navigation and durable quota preservation.
- Pure distance checks cover a known 1 km route, turns, stationary drift, jumps, inaccurate/stale/out-of-order fixes, pauses and gaps. SQLite fixtures cover road geometry, settlement uncertainty and missing coverage. Photon fake transport covers parsing, timeout, persisted quota/backoff and HTTP 429; it performs no live service calls. A separate single HTTPS probe at public central-Warsaw coordinates returned a structured Photon street/city response; no private position was sent.
- Existing detector/progress, private-tool, navigation, public-tree and fresh-installer checks passed. Eight private route replays retained identical events, timing and flags (22,644 home and 20,000 motion samples). Replay equivalence and isolated passive-trip UI checks do not substitute for an observed drive with the feature active.
- Built the complete Poland index from the OSM snapshot dated 2026-09-27T20:23:36Z: 3,277,447,168 bytes, 30,345,794 road segments, 109,263 settlement points, 8,622,804 addresses and 219 settlement areas. Input, database and manifest remain outside Git and APK.
- Android emulator opened the complete index offline, without prewarmed visited-location cache: 64/64 sampled roads covered, 59 correct street names, five conservative unresolved matches and zero wrong street names. Resolver latency p95 77 ms, maximum 168 ms on this emulator. These samples are a regression benchmark, not a nationwide accuracy guarantee or DUDU7 performance measurement.
- At 800 × 600 physical pixels and font scale 1.6, the trip screen remains scrollable and its start control accessible; the normal capture configuration was restored afterward.
- [32 emulator captures](UI_GALLERY.md) use synthetic data and were visually reviewed. Their manifest records capture provenance separately from the final application artifact. UI fixtures demonstrate rendered states, not actual gate/robot actions.
- Application commit `8d226ed8a66876609dbb85fbc12108a45866fcad` passed both GitHub Actions checks: [PR and push checks](https://github.com/pbuchman/dudu-home/pull/7/checks). CI builds the instrumentation APK; actual instrumentation execution was local on the emulator.
- The unattended installer ran after CI with both existing ADB servers, cached private connection settings and mDNS, using its 90-second discovery budget. It returned `BLOCKED: Radio unavailable or ADB unauthorized on the local network`. No physical-radio update, map transfer or configuration mutation started. Shared Wi-Fi and authorized ADB connectivity could not be confirmed.
- Prepared private APK: **1.2.0-rc1 / code 19**, application commit above, SHA-256 `84503588c112cd0163b57e00aed2a2c3cd1a85d143f02e56654db12bc180b407`. This is the prepared artifact hash, not an installed-radio hash. The later evidence-only documentation commit does not change the APK.
- Radio configuration preservation and post-install smoke are unverified for this candidate because installation never started. The existing emulator update/import result remains separate evidence. Driving, physical overlay interaction, radio GPS quality and actual sleep/wake remain unverified.

## 1.1.0: third destination and stable acceptance (September 27)

The owner confirmed the existing functionality and explicitly authorized stable 1.1 after
verification of a third navigation destination. This is owner acceptance, not a claim that
every historical unobserved hardware scenario below has been repeated.

- Code 18 / 1.1.0: debug APK, instrumentation APK and lint passed. Full emulator safety suite
  and first-run/no-dial check passed. Group coverage includes 0/1/2/3/12, exact third-row intent,
  list order, Polish count, duplicate taps, cancellation and existing failure protections.
- Six Python navigation, eight private-tool, five fresh-installer and privacy-scanner tests
  passed. The real emulator installer passed phone mismatch refusal, signature/backup/update,
  atomic private import and quota preservation across restart; no real call or robot action.
- Private configuration extends one existing group by appending a third destination. Other
  slots, earlier group members and address modes are unchanged. The actual place was matched
  in Maps and the operator's website; none of that identifying data is in the public tree.
- DUDU7: matching signature, private APK/data backup and installed artifact SHA-256 verified.
  Private import matched the complete 1/3/1 file. Gate settings, daily quota and journey session
  remained identical at import; staging and maintenance were removed.
- Physical UI: `3 miejsca`, all three ordered names/addresses and generic pins displayed.
  Selecting the third row opened Maps driving guidance. Route overview and destination summary
  confirmed the expected endpoint, Maps place name and street address. This confirms launch,
  display and resolved destination, not arrival at the place or audible voice instructions.
- Working tree/history scan with all private configuration sections passed; generic schema
  vocabulary and ordinary-prose matches were manually reviewed. APK ZIP contents contained no
  configured destination values. Updated public chooser image is a synthetic emulator capture,
  visually reviewed; actual radio screenshots, Maps links and raw logs remain private.
- Historical ignition/wake, overlap, audio and physical-effect scenarios retain their recorded
  status below. The owner's release decision does not retroactively turn them into passed tests.


## 1.0.0-rc4: destination groups (September 27)

Implementation adds a native destination chooser and compatible private schema 2.

- `assembleDebug`, `assembleDebugAndroidTest`, `lintDebug`: passed for code 17.
- Full emulator suite and first-run/no-dial script: passed, including group counts 0/1/2/12,
  malformed input, singleton direct launch, correct row intents, duplicate clicks, cancellation,
  restored selector state, Activity launch exclusion, missing Maps and failed durable reservation.
- Real installer CLI on the emulator: passed signature-checked backup/update, schema 2 import,
  separate private sections, address mode and empty slots, quota preservation across restart;
  mismatched phone rejected. No real robot or vendor call was made.
- Python navigation (5), privacy (1), private tools (8) and fresh installer (5) tests passed.
  Detector, movement, gate-priority, queue, progress and synthetic equivalence checks passed.
- Local scan with private denylist inputs: no rejected values in working tree/history. Generic
  schema vocabulary and one ordinary prose word were manually reviewed. New public screenshot
  is an emulator capture with invented names and ocean coordinates; pixels reviewed.
- DUDU7 update: passed with private APK/data backup, matching signing certificate, installed
  code 17 / rc4 and SHA-256 equal to the tested APK from application commit `d5fe970`.
  Private schema 2 import matched the expected 1/2/1 slot counts; staging/maintenance removed.
  Gate settings, daily quota and journey-session preferences were unchanged at import.
- Physical UI: menu, both modal names/addresses and close control passed. Polish plural
  rules were verified on the radio after a backed-up follow-up update and emulator regression. Existing Maps guidance
  was restored full screen without submitting a new destination. Actual launches of the new
  destinations on the radio were deferred to preserve that active route; emulator intent tests
  are not a substitute for this acceptance check. Raw evidence remains private.
- Both GitHub Actions checks passed on the initial application commit `ea24772`. Later evidence-only commits
  do not change the installed APK. Historical journey/wake and rc3 gate-area physical acceptance
  remain unverified; this is not final 1.0 acceptance.

## Gate-area media precondition - 1.0.0-rc3, 2026-09-26

Started from current merged main including the rc2 address-navigation and release-readiness
changes. Older dirty worktrees were preserved. The new barrier covers potential gate activity
before a ready gate job exists; it does not change the call detector or prove the cause of
every reported missing call. There was no authorized physical radio attached for this change.

Pure checks pass for generic movement already qualified inside the departure envelope while
no gate event exists, alternate parking, consumed flags from an earlier trip, return approach,
GPS uncertainty, successful-call-only release, re-entry and stale callbacks after reset.
Eight private recordings plus synthetic differential input retained identical home events,
timing and flags: 22,644 home samples and 20,000 motion samples. No locations or recordings
were added to the public tree. Hardware call safety is preserved, not newly certified.

Final debug/instrumentation builds and lint passed. The full emulator suite passed, including
the new production-adapter checks: no media reservation before gate resolution, executor cleanup
before release, stale completion rejection and fresh area evidence for delayed media launches.
Existing Maps, call protection, media, wake, progress and first-run/no-dial checks also passed.
Seven private-tool, five fresh-installer, four navigation and one privacy-scanner Python tests
passed. Working-tree/history checks include private home, robot and navigation data; no public
images were changed. The existing ordinary-prose short-label match was reviewed separately.

Remaining radio checks: backed-up update, departure from both parking
positions, success/error/skipped-call behavior, outside-home startup, gate/cleaning contention,
manual Maps/menu protection and real wake cycles. No final release or public APK.

## Merged-main release preparation - 2026-09-26

PR #3 was merged at `694adb5`; PRs #1 and #2 were already merged. A fresh checkout passed
debug/instrumentation builds, lint, detector/coordinator/progress checks, all Python checks,
the full emulator suite and the complete emulator installer/update/import test. Eight private
recordings were replayed alongside synthetic input: 22,644 home and 20,000 motion samples
retained identical events, timing and flags. Merged-main CI passed. The rebuilt APK is
byte-identical to installed code 15, so another radio update was unnecessary.

On that installed candidate, a full radio reboot increased the Android boot count. Before
any manual menu launch, WAKE_ENTRY/MONITOR_CREATE, BOOT_RECEIVED, fresh GPS and a confirmed
VENDOR_BASELINE_ZERO were captured. Continued GPS summaries arrived. No real vendor sleep
occurred in this session; reboot success does not close first/subsequent ignition acceptance.

The actual manual gate tile completed one dial/outgoing/five-second wait/hangup/success
sequence and returned to the menu. One manual Full Cleaning tile request returned ACCEPTED,
showed its result and restored the menu. Its daily automatic quota was byte-for-byte unchanged.
No robot stop/pause/dock command or second routine was issued. These results prove the device
integrations; physical gate movement and robot movement were not independently observed.

Private snapshots and rollback artifacts remain outside Git. The final 1.0 hardware gaps
and release contents are consolidated in [RELEASE_READINESS.md](RELEASE_READINESS.md).

## 1.0.0-rc2 address-target correction - 2026-09-26

A coordinate-selected destination resolved to an unwanted business listing on the radio.
An explicit full-address probe selected the intended building and existing saved label.
Added per-destination `navigate_by: address`; default coordinate behavior is unchanged.
No public Maps listing or account label was edited.

Debug/test APK builds, lint, four Python navigation tests, seven private-tool tests, five
fresh-installer tests, privacy-scanner regression and the full emulator safety/UI suite passed.
Synthetic instrumentation verifies URI encoding, required address/mode validation, private
round trips and unchanged coordinate intents for default/explicit coordinate mode and other
slots. Working-tree/history private-denylist and decompressed APK/DEX checks passed.

The guarded, signature-checked update installed code 15 (`1.0.0-rc2`) with a private APK/data
rollback backup. Installed APK bytes and backup checksums were verified. The imported file
matches the private source: only the first slot's target mode changed; the other two slots,
gate number, geometry, enabled automation and daily quota were retained. Staging was removed.

Tapping the actual corrected tile opened Maps directly with the intended saved label and
full address instead of the business name. Because the vehicle was already near the target,
the observed screen was the navigation arrival view; this was not a new full-route road test.
Test guidance was closed and the menu restored. Screenshots and destination values remain
private. Historical wake/journey acceptance remains open; this is still a release candidate.

## 1.0.0-rc1 physical navigation acceptance - 2026-09-26

Updated the physical DUDU7 from code 13 to code 14 using the guarded installer. The
installed signature matched, and the previous APK/data were backed up privately before
the in-place update. The installed APK is byte-identical to the locally verified candidate
built from `e434ae9`; versionName is `1.0.0-rc1`. No uninstall, data clearing or radio reboot.

After opening the menu, the one-time import completed and removed staging/maintenance files.
The installed three-slot navigation document matches the private source semantically.
The gate number, geometry, enabled automation and daily cleaning quota were retained;
encrypted routine configuration remains present and the monitor service is registered.

All six tiles fit on the physical display. The third destination uses an address and a
generic pin. Each navigation tile was tapped separately in Dudu Home: Google Maps opened
directly into active driving guidance with a route, ETA, exit control and turn instructions,
without another Start tap. Route summaries were visually checked after exiting guidance.
Maps may display its own nearby place/business or saved label for a coordinate; this is
separate from the private label shown by Dudu Home. System activity output confirms Maps
foreground, but redacts the URI payload, so exact-coordinate intent assertions remain
covered by the existing instrumentation tests rather than claimed from device logs.

Test guidance was stopped and the Dudu Home menu restored. No gate or cleaning tile was
tapped. This session verifies installation and manual navigation; it does not close the
historical repeated-wake, journey or gate/cleaning contention checks. The version remains
a release candidate. Actual destinations, screenshots, logs and rollback files stay outside
Git; public evidence contains no private location values.

## 1.0.0-rc1 navigation candidate - 2026-09-24

Local checks passed: debug and instrumentation APK build, lint, detector/progress checks,
Python private-tool/fresh-installer/navigation validation, and the privacy scanner regression.
The full emulator suite passed strict JSON/UTF-8 validation, stable slot order, empty cards,
exact explicit driving intents, missing Maps, launch/storage failures, persistent media
priority, delayed wake baseline handling, and selected-file import/cancel/error paths.
The complete emulator update test passed signature comparison, private backup, one-time
navigation import, separated credential/geometry storage and daily quota preservation after
restart. It uses synthetic input and never performs a physical call or robot command.

The menu was inspected at 2000 x 1200 with empty and synthetic configured destinations.
All six touch targets fit without scrolling at normal text size. A long generic label wraps
onto two lines. The same layout remains readable with the font scale set to 1.3. Screenshots
in this section are emulator evidence, not radio acceptance.

Private-denylist scans of the working tree and all history passed, with one manually reviewed
historical ordinary-noun match in the illustration description. No private destination was
present there. Both APKs were scanned after ZIP decompression and through DEX string tables:
no actual configured labels, address words, coordinates or credentials were found. Public
art and screenshots were visually inspected; text metadata is absent from the new assets.

At this September 24 checkpoint, code 14 installation and actual Google Maps guidance were
pending because the radio was unavailable through ADB. The September 26 entry above records
their subsequent completion. Recorded code 13 results remain below; repeated wake, journey
and other outstanding historical acceptance checks still block a final 1.0 release claim.

## 0.5.6 implementation and current installation status - 2026-09-24

Final local acceptance passed: assembleDebug, assembleDebugAndroidTest, lintDebug, detector
and coordinator checks, progress differential checks (20,000 home and 20,000 movement samples,
zero private replay files in this run), seven private-tool tests, five fresh-installer tests,
and full emulator instrumentation plus the first-run form/no-dial check. A new integration
fixture initially left an orphan WAITING snapshot by clearing its queue directly; replacing
that shortcut with runtime cleanup restored the downstream banner-expiry check. The complete
emulator run was repeated successfully. CI builds are separate from this actual local run.
The initial remote CI failed before compilation because setup-android's default requested the
retired SDK package `tools`. The workflow now explicitly requests `platform-tools`; all privacy,
test, build and lint steps remain enabled.

Correction to the historical entry below: installation of 0.5.5/code 12 was confirmed on
September 14. Full first-wake acceptance was not completed. Version 0.5.6/code 13 was
installed on September 24 using the signature-preserving update, private APK/data backup,
and one-time configuration import. APK and configuration checks passed without data clearing.

Before that update, logs from the current departure showed an automatic gate-call success
followed by Yanosik. Automatic cleaning was skipped after an earlier same-day request had
already returned ACCEPTED. This is evidence of the daily limit, not physical robot movement.

After a full reboot, without manually opening Dudu Home, monitoring started automatically.
Fresh movement caused one Yanosik launch and Spotify approximately ten seconds later.
The initially unavailable vendor read was followed by a persisted zero baseline without
another attempt. Spotify exposed a local native session and reported PLAYING after resume.
Private screenshots showed Spotify and Yanosik warnings together; a later screenshot showed
navigation in front with Spotify still playing. No claim is made about who changed foreground.
Monitoring remained active with fresh GPS for at least fifteen minutes after reboot.

Local instrumentation exercises fake media transport and timers, including existing playback,
single resume, buffering, missing/late/remote/ambiguous sessions, permission loss, timeouts,
manual pause and late callbacks. No real music, gate call or robot action is performed.
Scheduling tests cover four-task priority, gate interruption of the Yanosik allowance, queue
expiry, day rollover, UI exclusion and generations. The monitor integration checks verify
cleaning quota reservation while the shared executor is occupied, duplicate suppression and
no queue replay or quota restoration in a replacement runtime.

Remaining physical checks: audible radio playback, gate/cleaning contention on the new version,
manual-menu protection, real first and subsequent sleep/wake, and a short stop without duplicate
startup. Full reboot does not replace actual ignition sleep. Local checks and CI cannot certify
these outstanding checks. Public screenshots remain unchanged; new radio evidence stays private.

## 0.5.5 local first-wake regression - 2026-09-13

Build and Android test APK passed. Emulator instrumentation passed parser framing, invalid
and oversized outputs, failed/timed-out/interrupted synthetic processes, cold-zero-to-first-
wake rearming, duplicate/rollback/migration cases, and in-memory edits followed by commit
failure across session instances. Isolated monitor callbacks passed initial unavailable
fallback, late zero preserving movement, verified wake cancelling pending HOME and clearing
evidence without changing route flags, plus stopped-instance rejection without modifying
the new session, progress or pending HOME. Existing safety/UI/presence checks also passed.
No real executor or GPS injection was used in these tests.

Detector and progress checks passed on 20,000 home and 20,000 motion synthetic samples;
no private recordings were replayed in this run. Seven private-tool and five fresh-installer
tests passed. Existing public UI images were not replaced with private radio screenshots.
The pre-change work is preserved separately in dbf806c and an owner-only snapshot.

At that September 13 checkpoint radio became unreachable, including a reconnect attempt.
The later September 14 installation of code 12 supersedes that installation status, not the
outstanding full first-wake test. Required hardware sequence is documented in STARTUP_DIAGNOSTICS
and OPERATIONS. Local tests and CI do not establish manufacturer wake acceptance.

## Code 11 real reboot and sleep observations - 2026-09-13

The signature-preserving update/import to 0.5.4 passed, including installed APK hash and
private configuration comparison. After full reboot, monitoring and fresh GPS recovered
without opening the menu. Sustained motion launched Yanosik once, then requested HOME after
10 seconds. Private screenshots verified the desktop with actual Yanosik hazard overlays.
Build/lint and full emulator checks passed for code 11.

A simultaneous shell HOME/wake stress probe passed once and deferred its second wake
Activity. This was not the original recent-task-trimmed failure and is not a passed wake
test. Monitoring was explicitly restored; that restoration is not automatic acceptance.

Subsequent real vendor sleep terminated both apps. Wake restored monitoring and fresh GPS,
but the first numeric cycle only established a baseline while the previous navigation
attempt stayed consumed. Cold boot had left vendor properties empty and no saved wake_id.
The second numeric cycle rearmed correctly. A later short ignition interruption did not
advance the counter or interrupt GPS; subsequent movement launched Yanosik once and actual
desktop warnings were verified again. First-wake baseline repair remains required.
Raw captures and screenshots remain in owner-only archives outside Git.

## Live intermittent-start diagnosis and code 10 update - 2026-09-13

Before any app launch/update, twelve private evidence files were captured and SHA-256
verified. Code 8 had a process but no location service. Two recent vendor launches of
HomeWakeActivity ended in recent-task-trimmed before onCreate/WAKE_ENTRY. The journal stopped
at an earlier vendor force-stop; the saved cycle was behind the actual counter. The last
Yanosik launch in that failed journey was attributed to the vendor launcher, matching the
owner's manual-start report. Short/medium stops are affected too, not just overnight parking.

The code 10 update preserved signature/data and imported the complete private bundle.
Installed APK hash, configured phone, geometry and enabled automation matched local inputs.
The notification listener was system-bound. On real motion, an already-running Yanosik was
detected and skipped without launch/HOME. Fresh GPS deliveries continued.

After one full radio reboot, the vendor wake entry reached onCreate, started monitoring and
delivered fresh GPS before BOOT_COMPLETED, without manual app startup. About eleven seconds
of motion produced one Yanosik launch; its foreground service ran. The 5 s HOME request was
delivered, but Yanosik opened its dashboard roughly 0.9 s later and subsequently its map.
Background presentation therefore FAILED this run. Code 11 extends the same one-shot grace
to 10 s; it does not add repeated hiding. Acceptance of that change is separate.

Local build/lint, detector/progress checks and the full emulator suite passed for code 10,
including wake manifest flags, isolated task cleanup and no entry-driven journey reset.
Actual short/medium ignition cycles still require verification, not simulated property writes.

## 0.5.2 local checks - 2026-09-13, not installed

Build, Android test APK and lint passed. The full emulator safety suite passed, including
system notification-listener grant, bind, revoke and reconnect. A fresh snapshot without
access returns unknown; an empty connected snapshot allows the existing launch path.
Synthetic notification fixtures distinguish the exact Yanosik foreground-service flag from
ordinary/ongoing notices and other packages. Existing-service and unknown-status paths do
not launch an Activity or request HOME and do not retry after a later status change.
These checks do not establish the notification behavior of the installed Yanosik on DUDU7.

Detector tests passed, including earlier return presentation, one run through the junction,
stationary frozen fill, cancellation when continuing elsewhere and fresh evidence after GPS
loss. Equivalence checks retained events, times and flags for 22,644 home samples (including
all eight private recordings) and 20,000 motion samples. Seven private-tool tests and five
fresh-installer tests passed. No live gate call or cloud routine was performed.

The two new public return screenshots were captured on the synthetic landscape emulator
and visually reviewed. The early and inbound messages, matching real supplied fill and
overlay layout passed instrumentation checks. No radio connection, installation or ignition
test was performed for this version. The overnight startup failure reported on this date
remains unresolved; these presence/presentation changes are not a claimed wake repair.

## 0.5.1 update and local checks - 2026-09-12

Build/lint and the emulator safety suite passed, including delayed HOME ordering, single
delivery, missing/denied launch, cancellation and HOME failure without retry. Pure detector,
motion and 40,000-sample progress equivalence checks passed. No GPS thresholds changed.
The guarded installer backed up the current APK/data, compared the radio phone and signature,
then updated to code 8 without clearing data. One-time import completed; installed APK hash,
private geometry, enabled automation and phone matched the local sources. GPS subscription
and vendor cycle read resumed. A full radio reboot then automatically restarted monitoring
and fresh GPS without opening the menu. At the captured stationary state, no navigation
attempt had fired. The real-motion desktop-return result is not yet claimed here.
Backup manifest hashes and all eight regular tar payloads were independently verified.
All eight private recordings retained identical events, times and flags on replay.
No public APK or private radio screenshots.

## Combined real journey results - 2026-09-12 evening

After debugging authorization, the journal confirmed NoDisplay wake entry and monitoring
after full reboot, then a second wake entry after a real ignition off/on. Fresh GPS arrived
without manually opening Dudu Home. One sustained-motion candidate confirmed after about
eleven seconds, displayed the real banner and requested Yanosik once. Its foreground service
ran, but DashboardPackActivity and subsequently the map came forward. This fails the desired
background presentation despite an earlier successful behind-task test.

The return sequence then produced one accepted/started gate attempt, own dial, outgoing,
five-second delay, hangup and idle success. The owner independently confirmed physical gate
opening. This is one successful return, not acceptance of every route or negative control.
The owner approved a simpler follow-up: normal Yanosik launch, then one desktop request after
five seconds. Source 0.5.1 implements it; installation/hardware acceptance must be recorded
separately. Raw journal, system logs and location-bearing screenshots remain private.

Still pending: repeated wake, outbound/cleaning and daily deduplication, plus the new Yanosik
desktop/service/overlay sequence without manually pressing HOME. Do not reset real quotas
or fake motion to turn these into apparent passes.

## Combined 0.5 radio installation and ignition setup - 2026-09-12 evening

Before manually opening the app, the radio had 0.4.1/code 6 and an already-running monitor.
The journal contained an earlier successful gate call and navigation launch request, but
Yanosik's full map was foreground. The observed state does not establish how those apps were
opened or prove automatic background acceptance. Raw evidence was archived privately first.

Rebuilt/linted 0.5/code 7 and repeated both private source/history denylist checks. The guarded
installer compared the configured phone and signing certificate, archived the previous APK
and app data, and installed without uninstalling or clearing data. Backup manifest hashes
and all eight regular tar payloads were independently verified. Import completed; maintenance
and pending staging were absent, encrypted routine configuration remained present, and fresh
good GPS deliveries continued. No test call or cloud routine was deliberately dispatched.

Saved a DUDU shortcut named `Dudu`, explicitly targeting HomeWakeActivity, then a zero-delay
Vehicle Ignition -> Open the App task targeting that shortcut. Persisted list entries were
visually verified and captured privately. The six-character draft name was not accepted by
the device; the shorter name worked. This is configuration evidence, not ignition execution.

A full radio reboot was requested after returning to the launcher. Before acceptance capture,
no manual app launch or HOME navigation was issued afterward. Renewed debugging authorization
initially blocked inspection; the subsequent results are recorded above.

## Progress UI 0.5.0-local - local checks, 2026-09-12

Built from verified origin/main `911d18b` in a separate worktree/branch. Application ID and
debug-signing scheme unchanged, versionCode 7. The last verified installed radio version
remains 0.4.1/code 6. No radio was attached for this implementation; no installation, real
call, cloud routine, ignition or road-test acceptance is claimed here.

Pure checks compare every sample's events and persistent flags to the pre-UI Java source:
20,000 synthetic home samples, 20,000 motion samples and 2,644 samples across all eight
private replays. No event, timing or flag divergence. The reference remains three departures,
three returns including east, and two genuine negatives. Existing detector/motion checks
retain through-road and home-road reversal controls, alternate parking and action counts.

New pure tests cover detector-derived fill, no clock-driven increase, freshness expiry,
cancellation, generations, priorities, consumed evidence, duplicate/backwards outcomes,
terminal immutability, empty fresh-process state and bounded attempt history.

Emulator instrumentation passes existing gate/Roborock/navigation checks plus one inline host,
overlay handoff, no focus/touch/screen-wake flags, capped opacity, unchanged action eligibility,
observer-failure isolation, cancellation, stale generation rejection and timed disappearance.
A context that deliberately does not deliver the Activity verifies the real five-second
token expiry, correlated refusal, rejection of late delivery and no dial reservation.
A late cycle callback on a stopped monitor leaves state unchanged. Read-only session checks
do not grant attempts. The existing two-file diagnostic rotation and input filter also pass.

Screenshots use synthetic observations on a landscape emulator; the execution screenshot is
a renderer preview without Bluetooth or HTTP. Android Settings can suppress overlays even
while the window remains attached, so the public overlay capture uses the normal launcher.
Pixel inspection is required in addition to attachment/flag assertions.

Build/lint, pure checks, seven private-tool and five fresh-installer test methods passed.
Private-value scans of working files and reachable history passed, supplemented with number
suffixes, rounded coordinates, commit metadata and unpacked APK checks. The signing certificate
matches the preceding local 0.4.1 APK. Public captures contain no text/EXIF metadata and were
visually reviewed. Current files contain no em dash; historical typography was not rewritten.

Still required: final backed-up 0.5 installation, parked overlay/touch-through check without
executors, then real automatic presentation after the separate DUDU ignition task is saved
and verified. No need to repeat all eight calibration drives unless a specific gap is found.

## Startup diagnosis and 0.4.1 installation - 2026-09-12

Confirmed vendor force-stop at sleep, stopped package after wake and missing DUDU task;
details in [startup diagnostics](STARTUP_DIAGNOSTICS.md). A real off/on cycle incremented
the vendor sleep counter without changing Android boot count. This is signal evidence,
not yet app-side wake recovery acceptance. Corrected the eastern return approach and added
bounded private category diagnostics plus a conservative cycle adapter.

Build, lint, pure detector/motion tests and emulator safety/navigation checks passed. A
complete readable private app archive was verified and its configured phone matched the
private installation bundle. An initial update attempt stopped on lost connectivity before
backup/install. After reconnecting, the guarded installer successfully backed up APK/data,
checked the signature and installed versionCode 6 / 0.4.1-local. Opening the menu consumed
the complete private import. The journal confirmed monitoring, fresh GPS fixes and a valid
vendor cycle read from the app's own process. No test call or robot routine was requested.

DUDU shortcut/task configuration is not saved yet. Access to the radio ended before this
integration and its physical wake test; the owner confirmed later access is required.
Next: configure the exact NoDisplay shortcut, verify recovery without opening the menu,
then observe real motion, Yanosik's background service/overlay and the previous screen.
This installation does not establish wake acceptance or successful automatic home journeys.

All eight private calibration recordings were replayed against the updated production
detector. Seven retain exactly their previous event sequence and timing. The former eastern
entry control now emits one return event: inspection confirms an eastern approach, then the
junction, then the inbound checkpoint. This is the owner's newly required return case, not
a remaining negative control. Two genuine negative controls still emit no events. Raw traces
and replay outputs remain private; this is recorded-input verification, not a new road test.

## Yanosik cold-boot/background acceptance - 2026-09-09

Corrected the installed Yanosik package identity and verified normal launch on the radio.
Normal launching left the map in front, so the final variant uses Android behind-task launch.
After its backed-up installation and completed import, a full radio reboot started the monitor
without manual app opening. Real vehicle motion triggered Yanosik; its foreground service and
small warning overlay were visible while the radio launcher remained on screen. No manual
HOME command or app opening followed this reboot. The owner confirmed real movement as a
passenger. The ten-second threshold is enforced by the tested detector, not a separately
timed roadside measurement. The session reservation remained consumed after stopping.

Installed APK bytes matched the local build. Build/lint, emulator safety/navigation checks,
synthetic motion checks, seven private-tool tests and five fresh-installer tests passed.
Private screenshots and APK analysis stay outside Git. Manufacturer sleep/wake, next-ignition
rearming and automatic home journeys remain unverified; this is not full product acceptance.

## Radio migration - 2026-09-09

After the owner confirmed a parked installation session, versionCode 5 / 0.4.0-local
was installed under the new application ID. The migration tool verified the matching
certificate and phone, archived the predecessor APK/data with checksums, and disabled
the predecessor without uninstalling it. Import verification passed: private storage,
phone, non-regressed daily quota, exact installed APK and predecessor exclusion.
The three menu tiles were present, HomeMonitorService was foreground, and the inspected
recent logs contained no new-package fatal crash or dial/Cleaning/Mop execution markers.
No physical action was deliberately triggered. This verifies installation/import/menu/service,
not fresh GPS delivery, journeys, Yanosik presentation or ignition/wake. Those checks remain
pending; the legacy package must not be finalized/removed yet. Current launcher resolution
for the configured Yanosik package returned no activity and needs investigation.

The subsequent label-only update passed build/lint and the backed-up installation/import
procedure. Radio UI inspection confirmed “Pełne sprzątanie” and “Mopowanie”; the README
menu screenshot was replaced with a visually reviewed actual radio capture. No call or
robot command was needed for these presentation checks. Private-value source/history scan passed.

## Historical local 0.4 checks before radio installation

Functional package refactor passed build/lint, existing Android safety/Roborock tests,
detector checks and Python installer checks. The real migration CLI passed on an emulator:
allowlisted state copying, disabled predecessor, interrupted staging/resume, encrypted
private import, preserved daily quota, refusal to reset a live target and guarded removal.
All emulator configuration is synthetic. No robot request or call is part of these tests.

Motion checks cover ten-second evidence, minimum displacement, stop/gap/jump/bad fixes and
deferred/cancelled action. Android checks cover session persistence, boot change, duplicate
verified-cycle IDs, missing app and failed launch without retry. UI checks cover setup,
error and the five-second result taking priority over navigation.

The actual Yanosik package is present in earlier radio location-service captures. Current
launcher resolution/background presentation and manufacturer wake were not checked: radio
read-only connection unavailable. `verifiedWake` is a tested seam without a production
adapter, NOT completed ignition support. See YANOSIK.md. Published/radio version 0.3 below
remains unchanged; this stage is not ready for full ignition/wake acceptance.

## Manual Mop and visual refresh - local versionCode 4

Separate from the earlier versionCode 3 radio session below. Full Mop has its own optional
private identifier and manual tile. Synthetic Android checks cover exact endpoint selection,
no Cleaning fallback, invalid/duplicate ID rejection, encrypted persistence/import, automatic
Mop refusal, unchanged daily quota and five-second result presentation. Seven private-tool
test methods cover installer/bootstrap validation. New illustrations are original generated
assets, not photographs or maps of the owner's home. Menu reviewed on a landscape emulator.

Build, lint, Android safety checks, detector checks and the real update/import installer on
the emulator passed. The installer preserved the synthetic Mop ID and daily quota. Public
menu/result screenshots use synthetic data; the result screenshot is not cloud acceptance.

The actual Full Mop identifier was retrieved using the computer bootstrap after email login,
alongside the unchanged Full Cleaning identifier on the same device. The full bundle was
saved outside Git with owner-only access and the previous bundle preserved.
Radio acceptance update: installed versionCode 4 as a same-signature update, with checksum-backed
previous APK/data and complete private phone/GPS/Roborock import. A single owner-authorized tap
on Full Mop produced exactly one new `MOP result ACCEPTED` log and returned to the menu.
No stop or second routine request was sent. This proves cloud acceptance, not physical robot movement.
The owner then requested removal of the header and tile subtitles. The presentation-only patch
was rebuilt/linted and installed with the same backup/import procedure; no repeated Mop test.
README's new image is a real radio capture. Journey/ignition checks below remain pending.
Yanosik remains queued.

## Historical implementation - 2026-09-08

Scope: local `0.2.0-local` / versionCode 3 on `codex/home-automation`.
This ledger separates executable evidence from pending physical acceptance.

Publication audit repeated on 2026-09-08: tracked/working files and all reachable history
passed the private-value scan, including an additional check of commit metadata, phone suffix,
rounded coordinates and the device connection address. Both documentation images were visually
reviewed and contained no text/EXIF metadata chunks. Local documentation links resolved.
Build/lint, Android test compilation, six private-tool tests, five fresh-installer test methods
and synthetic detector checks passed again. No new emulator instrumentation or radio action was
performed during this source-publication audit; earlier runtime evidence remains below.

| Check | Evidence / outcome |
|---|---|
| Build, lint, instrumentation compilation | `assembleDebug assembleDebugAndroidTest lintDebug` passed with JDK 17 / SDK 36; no external Android dependencies |
| Gate setup and cooldown | Emulator: validation, save without dial, menu, persistent setup/dial blocks, rollback and expiry |
| Gate UI | Emulator: missing SYU error, explicit close to menu, automatic error with previous menu preserved; not a successful Bluetooth call |
| Roborock signing | Fixed synthetic Hawk vector independently calculated in Python matches Java |
| Roborock transport | In-memory HTTPS connection: one empty POST, expected path/header, no redirects, timeout settings, bounded body, cleanup, no retry after IOException |
| Result interpretation | Boolean success, HTTP 401, known auth error, generic 403, redirect, 429/5xx and malformed JSON covered |
| Credentials | Reject unsafe host/port/path/header fields/noninteger ID; Keystore encrypted round-trip and rejection/replacement persistence |
| Daily quota | Same day/earlier day rejected, next day allowed, credential save does not reset; shared lease rejects concurrent work |
| Cleaning UI | Missing/rejected credentials form, save with no request, manual result to menu, success delay, automatic result closes Activity; result renderer tested without cloud |
| Import | Invalid geometry rejected before phone mutation; one-time encrypted import, staging deletion, repeat launch inert |
| Installer helper tests | Six Python tests: schema, optional fields, geometry, endpoint/credentials, private path, minimal bootstrap extraction |
| Real installer on emulator | Mismatched phone rejected; cert-checked APK/data backup and update; encrypted staging consumed; daily state survives update/process restart; synthetic values only |
| Detector | Synthetic departure/return/controls, alternate parking, restart deduplication, stale/poor/mock fixes passed |
| Eight private replays | Repeated against actual Java detector: 3 departures + checkpoints/exits, 2 returns, 3 controls with no events |
| Real private config | `configure-device.py --dry-run` with both private files passed; does not validate server authorization or current radio number |
| UI visual review | Landscape emulator menu inspected, both tiles/settings visible; only a sanitized menu screenshot is public |
| Privacy | Working tree/index/history scanned against private phone/GPS/terms and Roborock fields; inspect again before each commit/push |
| APK privacy/signing | Uncompressed APK entries checked against private values; none found. Certificate matched the installed radio APK before the update |
| Radio deployment | DUDU7 Android 13 updated from versionCode 1 to 3 with matching certificate and checksum-backed APK/data archive; phone/GPS/Roborock imported |

The emulator transport tests use a test-only in-memory `HttpsURLConnection`, not a fake DUDU
service and not the real Roborock API. UI renderer tests are not a full cloud end-to-end check.
Timeout settings/IO failure are covered; real TLS/cloud acceptance is now recorded below,
while adverse vendor network behavior remains untested. The bootstrap extraction helper is tested locally; a fresh email
login through the newly published helper was not requested/performed because a private bundle exists.

Earlier local location-monitor experiments on Android 16 showed background dispatch and
BOOT_COMPLETED recovery with synthetic fixes. That is historical emulator evidence, not proof
of the current combined build on DUDU Android 13. Full calibration replay does not exercise services.

## Fresh-install safety regression - 2026-09-08

The review reproduced a fail-open bug in the old `pm path | grep` condition: an ADB query
failure could fall through to `install -r`. Fixed by checking command status separately,
validating the full package-list response (including retained data), requiring one explicit
target and removing replacement mode from the fresh installer.

`python3 scripts/test-fresh-installer.py` passed five test methods / thirteen scenarios:
ADB errors with/without output, empty/malformed output, stderr diagnostics, existing package,
missing/empty/ambiguous target, confirmed absence, failed build, failed install and a package
appearing after preflight. Tests execute the complete shell script using offline ADB/Gradle
fixtures. They verify call order, no install after a failed check/build, no `-r`, retry or launch,
and no success message after a failed install. Six private-tool tests and shell syntax checks
also passed again. This patch changes tooling/docs only, not the APK or radio acceptance status.

## Physical acceptance still required at that milestone

- [x] Radio identity and current phone checked; matching signing certificate; checksum-backed update without uninstall/data clearing.
- [x] All phone/GPS/Roborock data installed and staging removed; correct grants and fresh GPS deliveries, including after hiding UI; import/menu start caused no action.
- [x] Manual gate on radio: one own dial/outgoing/hangup/idle success; return to menu.
- [x] Manual Full Cleaning on radio: one tile invocation, native HTTPS result `ACCEPTED`, return to menu; **no stop command**. Manual action did not consume daily quota.
- [ ] Physical robot/routine confirmation in phone app; accepted response alone does not prove robot movement.
- [ ] Radio number-form save/restart cooldown and existing-call refusal in the combined build (local tests and historical executor evidence are separate).
- [ ] Departure: early gate action, later outward checkpoint cleaning, expected automatic screen/hide behavior.
- [ ] Return: gate only, correct approach, adjacent parking accepted.
- [ ] Second same-day outward checkpoint: no second automatic cleaning; manual tile independent.
- [ ] Radio restart, both ignition sequences and vendor wake task: monitoring returns, quota persists, no startup action/replayed call.
- [x] Sanitized record of completed physical results; owner authorized development-source publication after privacy/documentation audit.
- [ ] Final acceptance/release tag after the outstanding physical checks. Source availability does not imply full hardware verification.

## Radio session - 2026-09-08

Installed the unchanged `0.2.0-local` APK (SHA-256
`886e11dba7075290049cf9cca45fa4fb62d4016c976ad2a7ead147e586c17e7c`).
The owner explicitly requested remote installation and both manual tile tests during the trip,
without driver interaction. This was not a parked ignition/journey acceptance session.
No radio reboot, uninstall or data clearing was performed. Automation was disabled for the
two controlled manual tests, then explicitly enabled with the existing private geometry.

Gate log: STARTING → BINDING → CHECKING_PHONE → READY → DIAL_REQUESTED → OUTGOING →
WAITING_BEFORE_HANGUP → HANGING_UP → SUCCESS. No coordinator error; subsequent UI dump
confirmed the menu. Full Cleaning produced `ACCEPTED`, then the menu, without a second
invocation or stop. No claim of physical gate opening or robot movement follows from these logs.

After enabling automation, foreground location service and fine/background/notification/overlay
grants were verified. Android recorded 124 GPS deliveries to the app by the final check;
the service remained active after UI dismissal. No action event or crash appeared in that
background observation. This does not validate future route events or vendor wake behavior.
No app-specific wake target was found in the three standard Android settings namespaces;
vendor-managed wake configuration remains unverified, not proven absent.

Raw logs, UI XML, location diagnostics, backup checksums and session summary remain outside Git
in the owner's private archive; see the private handoff for their exact paths.

## Baseline evidence

Original physical DUDU7 gate tests on DUDUOS 3.7 build 260210 confirmed the single-phone Toolkit
path and idle → dial → outgoing → five seconds → hangup → idle, plus disconnected-phone refusal.
See [TECHNICAL_NOTES.md](TECHNICAL_NOTES.md). Publication/branding and the later extension do not
re-certify those results. Fallback Module, multi-device callback formats and firmware updates
remain explicitly unverified. Prior computer-side Roborock routine experiments do not meet
the requirement to test both actions after this app is installed on the radio.
