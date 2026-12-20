# Automation progress: UI and background contract

## Location overlay coexistence

The Gdzie jestem overlay belongs to the existing monitor but has a separate presentation
controller. Any visible automation progress, protected MainActivity screen, pending home action
or execution hides it. The measurement session continues. Its bounded window wraps long street names and receives
taps without focus; the automation banner receives cancellation touches within its own bounds. Tapping the location
notification during a protected action defers opening until the menu is safe. See [trip UI](WHERE_AM_I.md).


Local presentation candidate `1.4.0-rc4-local-layout`, versionCode 31; frozen integration baseline is code 30; the original progress baseline was `911d18b`. Java 17, native Views/XML,
no added runtime libraries, map editor, exporter, menu redesign or executor architecture.
Physical acceptance is separate from the local checks described here.

## Presentation

The floating banner starts top-centred and uses up to 560 dp width, bounded by the available
screen minus 16 dp margins. Its height follows the measured message instead of a fixed minimum.
The 20 sp title and 16 sp detail share a wide body; the short **Anuluj** control is beside it
when enough readable width remains. Narrow windows and enlarged fonts move the control below.
The message scrolls only when it exceeds available height; cancellation retains a fully visible
minimum 48 dp touch target. No message text is ellipsized.

Hold a non-button area for 350 ms to move its floating instance horizontally; the bounded
position is saved separately from the location card. Inline menu presentation does not drag.
WindowManager placement explicitly excludes system bars and display cutouts; the native window
receives the measured bounded height. No layout-no-limits flag is used. Sand identifies gate
events, mint cleaning, blue navigation. Icon and text accompany colour.
There is no separate drag handle. Holding gives visual feedback. The gesture never transfers
to a button underneath it on release. No percentages, sound, flashing, focus or screen wake.
Cancellation immediately disables after a tap. An open, focused menu uses up to 720 dp of its
actual host width, title 22 sp, detail 18 sp and the existing 76 dp cancellation target. The same
responsive text/control arrangement avoids a separate full-width button row when space permits.
Only one host owns presentation; both variants use the same cancellation contract.

[Window inventory and reproduction](WINDOW_LAYOUT.md) cover native dialogs, the navigation
chooser, passive street card and full-screen surfaces. System notifications and Toast geometry
remain owned by Android or the vendor launcher.

| Detection | Title | Detail | Evidence |
|---|---|---|---|
| Departure | Wyjazd z domu | Potwierdzam ruch | Qualified continuous movement in any direction / 3 s requirement |
| Return before turn | Powrót do domu | Sprawdzam trasę powrotu | Supported road approach, reducing distance to junction |
| Return after turn | Powrót do domu | Potwierdzam dojazd do bramy | Junction sequence plus inward movement, then inbound checkpoint |
| Cleaning | Pełne sprzątanie | Oczekiwanie na wykonanie | Independent continuation after successful automatic departure; no detection countdown |
| Media startup | Rozpoczęcie jazdy | Potwierdzam jazdę | Minimum of qualified duration and displacement requirements |

Return fills 0-30% as junction distance reduces from the existing 300 m approach boundary to
35 m. The inward stage fills 30-95% from junction-to-checkpoint distance down to the existing
35 m trigger radius, clamped to that range. These are geometric stages, not time remaining,
probability or intent. Only the unchanged return event produces 100% and immediate dispatch.
A traffic stop holds observed fill; departing the route cancels. Late GPS starts at the actual
stage rather than replaying a fictitious approach. Cleaning still uses the half-fill sequence.
Departure starts with a good fix in its qualified parking opportunity and fills from three
seconds of continuous movement in any direction; it has no direction/displacement gate or
initial five-second stop. Bad fixes, a stop or a gap over two seconds reset the candidate.
They preserve this cycle's established parking baseline, so fresh movement can restart
within 85 m without returning inside 45 m. A first good cycle fix outside parking and
pre-send cancellation still require their qualified new baseline.
Generic navigation detection uses the existing 10 s requirement. RC5 automatic departure
continuation enters the ordinary cancellable WAITING group after gate-call success, without
another motion countdown. Gate cleanup/result UI still wins; cancellation also suppresses
continuation before queue creation. All fill values
come from the detector. Time passing in UI cannot increase them. Radio start alone gives no
prediction. Manual buttons bypass detection; Mop stays manual only.

No animation delays dispatch. Full fill means recognized event, not successful execution.
Gate/cleaning use the existing full screen after bounded priority scheduling: success 5 s,
manual errors until retry/close; automatic cleaning errors/skips/unknown results last 2.5 s
and still await transport cleanup. WAITING has no progress fill.
Yanosik request results last 2 s and do not claim a running service or warning display.
Fresh notification presence prevents reopening a working Yanosik; unknown status skips it.
Spotify follows after the launch allowance, with startup/resume messages and a 2 s result.
Only local PLAYING produces playback success. No additional HOME request is made in 0.5.6.
See AUTOMATION_SEQUENCE for queue deadlines, reservations and presentation priority.

## Communication and ownership

`GPS evaluation -> DetectionProgress -> ProgressBus/ProgressModel -> one banner host`

`existing event -> HomeActions -> existing executor -> correlated action outcome`

- Immutable DetectionProgress: kind, detector-local run ID, phase, fill, monotonic validity
  and cancellation category, plus Stage NONE/APPROACHING_JUNCTION/APPROACHING_GATE. Stage survives
  model delivery and cancellation; the renderer selects copy without doing GPS maths.
  Its tracker is a side channel inside the same accept evaluation.
  Reading observations cannot affect returned events or detection thresholds. The explicit
  cancellation control delegates a captured process-bound token to ProgressBus; it never
  dispatches an action or directly resets a quota.
- ProgressModel.State adds a process-local attempt/presentation ID, generation and display
  expiry. Candidate/action maps are separate; completed attempt history is bounded to 16.
- ProgressBus serializes delivery on the main thread, posting worker outcomes there. Old
  generations, older evidence IDs/timestamps, backwards action states and repeated terminal
  results are ignored. Observer failure cannot prevent action handling.
- Phases distinguish CANDIDATE, CONFIRMED, CANCELLED, REQUESTED, ACCEPTED, STARTED, CANCELLING, SKIPPED,
  SUCCEEDED, ERROR and UNKNOWN. Executor success means its existing protocol result, never
  physical gate/robot observation. UNKNOWN preserves transport/lifecycle uncertainty.
- Reading, subscribing, recreating a menu or redelivering a snapshot never sends a command.
  Neither progress nor actions are restored from the journal after process restart.

HomeActions creates an attempt before checking existing guards. Pending reservations remain
in RAM; actual external execution commits its durable reservation immediately before sending.
Automatic cleaning uses SEND_ONLY: all unsent skips/failures/expiry leave quota available.
Other action kinds retain their existing conservative reservation policy. DISPATCH remains intent, not proof of execution. Valid token
delivery or a ready visible Activity acknowledges the request. Gate startup/HTTP worker
publishes STARTED. Completion reports independently of a closed view. View closure never
releases the shared Binder/HTTP lease early or reopens a screen on a late outcome.

An undelivered Activity token expires after the existing 5 s window, emits correlated
SKIPPED/UI_UNAVAILABLE and cannot execute when delivered late. No automatic retry. Diagnostic
IDs are counters, never authorizing tokens. Combined baseline categories stay combined in UI;
daily-limit-or-storage and busy-or-maintenance cannot be presented as a more specific certainty.

## Cancellation and concurrency

The explicit cancellation control (**Anuluj** on the floating card) is available during detection, queue wait and execution,
in the banner or existing action screen. Yanosik and Spotify are one cancellation group.
An immutable token includes process session and attempt ID; stale or terminal tokens are inert.
Repeated taps cannot schedule another cancellation. **Przerywam…** remains visible during
transport cleanup; only the executor holding that process-local `ActionLease` releases
shared exclusion when its own cleanup finishes. Repeated or late cleanup cannot release a
newer attempt. No timeout or disappearing Activity substitutes for cleanup. If overlays are
unavailable, a silent ongoing notification supplies the same immutable explicit service action.
For Cleaning and Mop, cancellation invalidates ordinary result callbacks, but the same
attached execution and attempt may still complete cancellation after cleanup. The terminal
message is shown once; afterward the open menu returns, or an automation-only screen closes.

Before external sending, user cancellation drops the pending steps without consuming limits.
RC4 keeps private diagnostic evidence of that attempt; cancellation blocks only the current
occurrence in RAM and diagnostic rows never restore it after restart.
After sending, show **Polecenie już wysłane. Zatrzymano dalsze kroki** and preserve reservations;
no robot stop command or closing of an already launched media app is implied. Gate cancellation
may only clean up its own call and retains the durable 60-second call block.

New driving evidence requires ten continuous seconds of qualified standstill below 0.5 m/s
(accuracy <=15 m, age <=3 s), then the unchanged fresh 10-second/15-metre movement test.
Cancelled home departure requires a fresh five-second standstill within the 45-metre parking
area; return requires five seconds outside the 300-metre junction approach before a new return.
Bad GPS breaks these intervals. Cancelling a gate attempt does not release the media gate-area
precondition. Restart does not restore queued work and requires a fresh baseline.

The initial RC3 departure opportunity is distinct from cancellation rearming. A new boot or
confirmed increasing vendor wake permits fresh good GPS at parking without a prior stop;
first observation is conservative and app restart/update/menu/GPS gap cannot reset a used
opportunity. A first good fix outside parking closes this startup opportunity. Genuine return
plus qualified five-second parking standstill can rearm departure. Manual Maps changes only
the media baseline, not this independent departure state. See FUNCTIONAL.md for exact limits.


Evidence loss reports the available reason: stop, unreliable GPS, changed conditions, new
cycle, changed configuration or service stop. Cancellation lasts 2 s; a new valid candidate
may replace it sooner. Evidence reset creates a new run, never resumes the old one.
Missing UI updates expire presentation only, not detector evidence. A fresh snapshot may
restore presentation if the detector itself did not reset. The 250 ms presentation tick
only removes stale/expired UI; it never advances fill or sends actions.

Priority: gate, cleaning, navigation. Equal priority retains the current candidate; active
evidence replaces a terminal message at equal priority. Hidden candidates continue being
evaluated. Existing execution/result/error/configuration views and locks suppress the banner.
It does not masquerade as an Activity or change allowsExternalLaunch().

ProgressOverlay uses the existing grant and TYPE_APPLICATION_OVERLAY with FLAG_NOT_FOCUSABLE
and FLAG_NOT_TOUCH_MODAL. It receives touches inside its bounded rectangle and passes outside
touches through; it has no transparent full-screen input surface. Alpha is capped at the system maximum obscuring opacity for
[touch pass-through](https://developer.android.com/reference/android/view/WindowManager.LayoutParams#FLAG_NOT_TOUCHABLE).
It never opens MainActivity for progress. Existing action delivery remains subject to
[background-launch restrictions](https://developer.android.com/guide/components/activities/background-starts).
Overlay creation failure is isolated, with at most one retry per 5 s, never an action retry.
Android or the foreground app can hide overlays on protected screens (including some system
settings). An attached window is not proof of visible pixels; never bypass that protection.

## Wake and diagnostics

The existing asynchronous DuduCycle read and initial cycleReady action gate remain. First,
repeated, rolled-back or unavailable cycles and ordinary UI visibility never rearm navigation.
Missing properties preserve cold-boot behavior. JourneySession's read-only availability
only filters presentation. A verified new cycle clears detector evidence and advances the
presentation generation. GPS disable/watchdog, configuration changes and teardown also
invalidate presentation. Late cycle results after teardown are ignored. Force-stop may skip
teardown; Android removes that process's window. This does not replace the ignition-task fix.

RC4 retains up to eight private journal files of 1 MiB for at most seven days. Added safe
categories: PROGRESS_kind_phase_reason with ID, PROGRESS_RESET_reason with GENERATION,
ACTION_REQUESTED_kind and ACTION_kind_phase_reason with ID, ACTION_UI_EXPIRED and
PROGRESS_OVERLAY_UNAVAILABLE. Record state transitions, not each fill change. No positions,
streets, phone fragments, credentials or server payloads enter this generic journal. UI never
parses logs. A separate bounded private location trace records raw and displayed place evidence;
it is not uploaded automatically. See DIAGNOSTIC_JOURNALS.md for durability and failure limits.

## Verification and remaining acceptance

- `python3 scripts/check-progress.py`: pure state checks and comparison against pre-UI source
  for 20,000 home and 20,000 motion samples. Requires Git history with 911d18b. Optional private
  TSV arguments compare recorded routes without printing coordinates or paths.
- `bash scripts/check-detector.sh`: retained departure/alternate parking, north/east return,
  through-road/reversal negatives, bad fixes, sustained motion and action-count checks.
- `scripts/run-emulator-check.sh`: retained gate/Roborock/navigation safety, host switching,
  overlay flags, cancellation, stale generation, observer isolation, 5 s nondelivery without
  dial, late cycle callback after stop and diagnostic rotation/input filtering.
- Synthetic screenshots are generated in ignored build/ui-checks. Reviewed copies belong in
  docs/images. The action screenshot is a renderer preview, without a call or HTTP request.

Historical hardware update at this milestone: 0.5.4/code 11 was the last verified installation. Existing-Yanosik skip,
automatic desktop return after 10 s and actual warning overlays passed. Version 0.5.5 adds
typed cycle observations: baseline establishment never resets UI; only a verified increase
resets old progress. Its installation/first-wake test remains pending, as do early/inward
return presentation and remaining outbound/cleaning acceptance checks.
Verify real warning-overlay behavior, menu restoration and no duplicate
banner/actions. Do not repeat calibration without a specific evidence gap. Local success
does not establish physical acceptance or manufacturer wake recovery.
