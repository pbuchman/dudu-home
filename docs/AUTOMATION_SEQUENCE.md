# Ordered automation and local Spotify playback

## First movement after a verified wake (1.5.1)

An increase from a previously persisted Android boot count or DUDU wake counter arms generic
media at the first usable fix. Each sample needs a reported speed of at least 1 m/s, accuracy
at most 15 m, age at most 3 s and a gap of at most 3 s. Movement needs at least 10 seconds
and 15 m displacement. Until the detector observes a full stop, displacement must also be
strictly greater than the sum of the first and last position accuracies.

Initial installation, unknown cycle, same-cycle service recovery and user cancellation require
10 seconds of observed standstill below 0.5 m/s before this movement countdown. Screen or
network state alone cannot grant a cycle. The gate still requires a parking opportunity
within 45 m. A first fix outside the gate area can qualify generic media on its own.
The local journal correlates the GPS decision and each queued or suppressed target.
[Read the first-departure trace](DIAGNOSTIC_JOURNALS.md).

## Full departure continuation (1.5.0)

A successful own automatic DEPARTURE_STARTED call queues independent Full Cleaning,
then Yanosik and Spotify, including while stationary without an earlier stop or checkpoint.
The captured attempt, runtime generation and driving cycle must still match. Duplicated,
manual, return, failed, cancelled and stale gate results cannot create a continuation.
OUTBOUND_CHECKPOINT remains passive route evidence and has no command authority or cleaning countdown.

Cleaning has a separate attempt and cancellation scope. Cancelling media does not cancel
cleaning; cancelling cleaning permits remaining media after transport cleanup. No robot stop
command is introduced. The gate retains its cleanup and five-second success display;
Spotify waits ten seconds after a Yanosik launch request. Existing manual UI priority remains.
RAM tasks expire after 120 seconds and are never replayed after restart/configuration/cycle reset.
Each deadline starts at enqueue; cleaning expiry never revives media whose own deadline expired.

Automatic cleaning skips/errors/uncertain results display for 2.5 seconds and never open a
persistent error or credentials form. Both that presentation and transport cleanup must end
before media. Accepted cleaning says only "Zlecono sprzątanie"; it is not robot completion.
Used quota says "Dzisiejsza próba sprzątania została już wykorzystana".
Manual cleaning and manual-only Mop retain their existing behavior.

ProgressBus uses SEND_ONLY reservation policy for automatic cleaning; other actions retain
the existing policy. DailyCleaning commits synchronously at claimSend immediately before
HTTP admission. Unsent cancellation, expiry, missing configuration or failure does not consume
the day and does not retry this occurrence. A later real automatic departure may try.
After admission, retain the reservation even for server error, timeout or uncertainty.
Failed persistence prevents sending. Check Europe/Warsaw date again at admission, including
a UI dispatch before midnight. Preserve historical last_attempt_day conservatively.

## Passive trip screen

Gdzie jestem does not register as protected manual MainActivity UI and never acquires the
shared action lease. Home-action processing still precedes trip delivery on each GPS fix.
The media gate's early return cannot drop a trip sample. Gate preconditions, cleaning quota,
media reservations, manual Maps suppression and protected configuration/error screens remain
unchanged. The trip overlay disappears for automation; the counter does not stop.


## Gate-area precondition (1.0.0-rc3)

Before the generic driving countdown, evaluate the current GPS fix with the existing home
detector. Its separate `GateArea` observation has no authority to dial or change consumed flags.
The departure area reuses the detector's 85-metre envelope around the configured parking point,
including the fix's accuracy margin. It covers alternate parking and manoeuvring before a
directional candidate. The return precondition reuses the approach/junction route evidence,
including traffic stops, without requiring a visible progress candidate or ready call event.
Movement away from the junction on the external road does not hold media as a return.

In either area, `GatePrecondition` blocks media detection, reservations and pending launches
until the gate executor reports a successful call. A request, consumed route flag, skipped call,
timeout or dismissed error is not success. Executor cleanup and the result/error/menu screen
keep their existing independent locks. A manual successful gate call can satisfy the same
area, but cannot let media cover its menu. Outside the applicable area, fresh GPS allows the
usual ten-second/fifteen-metre motion test without waiting for home actions.

No timer bypasses an applicable gate area. Bad/missing GPS means UNKNOWN, not outside; it
clears generic movement and hides that countdown. A successful call in the same area survives
a temporary GPS gap, but media still waits for a fresh valid fix. Leaving and re-entering an
area requires a new decision. Wake/configuration reset and service replacement discard the
process-local completion, and old executor callbacks cannot satisfy the new generation.
No/disabled home configuration preserves independent driving startup and manual actions.

The barrier does not invent a call when the existing detector cannot arm: RC3 departure
requires a qualified parking opportunity and three seconds of movement in any direction.
Cancellation rearming retains its separate stationary baseline. If no call succeeds,
media remains deferred while the area applies. Investigate missing calls independently;
do not weaken Bluetooth/cooldown rules or reset consumed events to force a result.

Safe diagnostics add `MEDIA_GATE_AREA_UNKNOWN/NONE/DEPARTURE/RETURN` on transitions and
`MEDIA_GATE_CALL_COMPLETED` when a current-area call releases the barrier. No positions,
phone data enter these generic events. RC4's separate private location trace does not drive
the queue. The queued-action deadlines below remain unchanged;
media is not queued/reserved merely because motion occurred inside the blocked area.

## Automatic departure continuation (1.4.0-rc5)

A successful automatic DEPARTURE_STARTED call queues the shared Yanosik/Spotify group
without requiring the generic detector's startup standstill or ten-second/fifteen-metre
motion test. The car may remain stationary. Manual and return calls do not create this
continuation. Their existing gate-area success semantics are unchanged.

The captured attempt, runtime generation and journey cycle must still be valid. Repeated
callbacks cannot re-create a group, including after cancellation or queue expiry. Cancellation
at detection time also suppresses continuation; only the existing qualified standstill and
fresh motion can rearm media. A gate success never resets that suppression.

Queue admission does not launch an app. Actual dispatch retains fresh location/area evidence,
transport cleanup, five-second result UI, manual menu/Maps exclusion and cleaning priority.
After a Yanosik launch request, Spotify retains its ten-second grace. Both jobs use existing
120-second waiting deadlines and separate durable send reservations. A GPS gap defers work;
it never becomes outside-area evidence. Reset/maintenance/restart discard RAM work without replay.

This specific trigger supersedes the requirement below that all media starts with generic
motion. All other movement, cancellation-rearm, executor and Spotify transport rules remain.

## Scheduling contract

`AutomationCoordinator` has explicit numeric priorities: GATE 0, CLEANING 1, YANOSIK 2,
SPOTIFY 3. Qualified events compete after the gate-area precondition; driving elsewhere never
waits for home events.
`AutomationRuntime` batches offers from one GPS callback before draining on the main thread.
The queue is process-local, deduplicates pending attempt IDs, and never replays commands after restart.
Detectors and UI snapshots cannot directly launch media or bypass the existing executors.

Gate events expire 5 seconds after recognition. Cleaning and media expire after 120 seconds
of waiting. Expiry skips the attempt without retry. The separate 5-second Activity-delivery
token starts only when a home action is selected for a new Activity. The queue deadline is
not a new allowance to send: accepting the token into Activity only delivers the request.
`claimSend` separately checks current admission and commits its required reservation before
external sending. For automatic cleaning the original 120-second and Warsaw-day limits still
apply at that boundary. Pending tokens are cancelled by their owner, so an obsolete runtime
cannot cancel a newer request. Generation changes discard queued media
and callbacks on verified wake, configuration changes, maintenance and monitor destruction.

An active phone/HTTP transport is never interrupted for priority. Executor exclusion lasts
until transport cleanup; an accepted or failed result does not itself finish transport.
Screen exclusion is separate: it lasts through five-second success, 2.5-second automatic
cleaning skip/error feedback, or until a user dismisses an applicable error/configuration view.
Gate can use an open menu and return to it. Automatic cleaning waits for manual menu and Maps
priority to clear within its own deadline; manual routine tiles keep their existing behavior.
Media waits for menu, cleanup and feedback, and a manual Maps choice removes pending media
rather than merely delaying it. Neither a banner nor media startup owns the gate/cleaning
executor lock. Higher-priority work can run during the
ten-second Yanosik grace, with no repeated Yanosik launch afterward.

Pending cleaning is reserved in RAM while queued, including behind a busy gate. Durable
reservation is committed immediately before external sending. Explicit user cancellation
before sending drops that RAM reservation; unsent failure, missing configuration and expiry
leave the day available for a later departure. Already sent/uncertain commands stay consumed. Crossing the calendar-day
boundary expires pending cleaning. Manual cleaning is independent and Mop remains manual only.
No route thresholds, Bluetooth safety checks, cooldown or Roborock protocol are changed.

## One motion event, separate durable reservations

Qualified motion remains ten seconds and at least fifteen metres, with the existing GPS
quality checks. `JourneySession.consumed` still means Yanosik; `spotify_consumed` independently
guards Spotify. Pending media lives in RAM. Its default `TERMINAL_OR_SEND` policy
reserves at send admission or, conservatively, at an uncancelled terminal result (such as
expiry) before sending. Explicit user cancellation before sending does not reserve that
target. Automatic cleaning is different: under `SEND_ONLY`, an unsent terminal result
never reserves its day. Both media targets rearm atomically on a new boot or verified
increasing wake counter. Baseline-zero, conservative legacy migration and failed-write locking
are preserved. Missing Spotify state on update permits one attempt only after fresh motion.
Notification grants, process restarts and manual music pauses never create another sent attempt.
A same-cycle process restart requires fresh standstill before recognizing unsent driving work.

Yanosik uses its existing notification-presence guard. Working, missing or unknown Yanosik
does not block Spotify. A sent launch request starts a ten-second allowance, not a readiness
claim. `YanosikLauncher` no longer schedules HOME; Spotify becomes the foreground application.

## User cancellation

Capture `AttemptToken(session, id)` at presentation time and use idempotent
`ProgressBus.cancelAttempt(token)`. Stale/terminal tokens return false. One cancellation removes
only that occurrence's timers, pending queue tasks and unsent callbacks. Yanosik and Spotify
share a group, so cancelling after Yanosik launch also removes pending Spotify. Already opened
apps remain open. No global reset or gate-area bypass is performed.

Pre-send cancellation consumes no durable reservation. RC4 keeps bounded private diagnostic
evidence independently of the process-local cancelled occurrence. Sending and cancellation
have a serialized admission boundary; if cancellation
wins, no external command is allowed. Once sending starts, retain durable protection even for
an uncertain result. Binder/HTTP cleanup holds the shared lease; no stop/pause/dock is sent.

Driving rearm requires a ten-second fresh, accurate standstill below 0.5 m/s, then a new complete
motion test. Cancelled departure requires five seconds stationary within 45 m of parking;
cleaning has no detection baseline and only follows a new successful automatic departure;
return requires five seconds outside the 300-metre junction approach, then a new return.
Accuracy <=15 m and fix age <=3 s qualify the driving standstill; invalid GPS breaks dwell.
Restart never replays queue entries or restores cancellation state from diagnostic history. Existing sent markers
and conservative update compatibility remain. See [PROGRESS_UI.md](PROGRESS_UI.md).

## Spotify transport

`SpotifyController` uses the normal launcher intent and MediaSessionManager under the existing
notification-listener component. No new permission, OAuth, SDK, Web API, global media key,
notification action or Accessibility integration is introduced.

Only package `com.spotify.music` is considered. Require exactly one stable session token and
`PLAYBACK_TYPE_LOCAL`. Remote, ambiguous, changed or inaccessible sessions end without a play
command. Already-playing local playback succeeds without a command. PAUSED or STOPPED with
ACTION_PLAY permits exactly one `TransportControls.play()`, reserved before IPC. Buffering
waits; it neither succeeds nor sends another play. No metadata, accounts or track titles are read.

Wait up to 15 seconds for a session, then up to 10 seconds for readiness/playback; sending play
starts a bounded 10-second confirmation window. Callback-based timers never block the main thread.
Higher-priority action or manual UI prevents a pending play; existing media timeouts remain
bounded and may report timeout while blocked. No retry or re-opening Spotify follows a timeout.
Only observed local PLAYING reports success. Listener/timer cleanup occurs on every terminal path.

Android's local-session flag is the available transport signal, not a guarantee about every
Spotify Connect implementation. Actual sound on the radio must be checked separately.

References: [MediaSessionManager](https://developer.android.com/reference/android/media/session/MediaSessionManager),
[TransportControls.play](https://developer.android.com/reference/android/media/session/MediaController.TransportControls#play()).

## UI, privacy and acceptance

One shared motion banner is followed by task-specific messages. WAITING has no fill animation.
Spotify reports startup, resume request and, only after PLAYING, playback. Its result lasts
two seconds without closing Spotify. Existing menu, errors and home result views retain priority.
Reading/replaying snapshots is never a command.

Existing bounded Diagnostics records safe task categories, attempt IDs, queue entry/start/expiry
and results. Never record session tokens, track metadata, notification contents, account data,
coordinates, phone numbers or HTTP payloads.

Local tests cover queue ordering, expiry, generation reset, presentation exclusion, independent
durable reservations and fake media transports. Emulator success cannot prove that the installed
Spotify publishes a session after cold launch. First hardware check: full restart, no manual
Spotify launch, qualified motion, then verify session availability and local sound. If absent,
stop at that documented limitation rather than adding an unapproved SDK or UI workaround.

Then test working-Yanosik skip, gate/cleaning contention, manual-menu protection, real sleep/wake
and short stops without repeating sent operations; after explicit cancellation verify the new
qualified standstill-and-motion sequence. Use current guarded signature/import procedures, never clear
radio data. Confirm audible radio output and Yanosik warnings, not just process presence.
