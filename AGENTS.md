# Dudu Home contributor instructions

Read README.md, docs/TECHNICAL_NOTES.md and docs/DECISIONS.md completely before edits.

## Documentation in every PR

Read [the task map](docs/README.md) and [contributor workflow](CONTRIBUTING.md).
The lead agent owns documentation through the last review fix in the same PR.
Map every changed path to all applicable [impact rows](docs/IMPACT.md). Check
code, tests and a reproducible scenario against the owning contract. Update
examples, screenshots, decisions and inventories that the change affects.
Report unresolved differences between intent, source, deployment and device
evidence. Historical approvals and installation records apply only to their
original task. Follow current authorization for any external operation.

Run `python3 scripts/check-docs.py` and `python3 scripts/test-docs.py`.
After committing, run the merge-base check against the current target with
the actual PR body as described in the matrix. Fill in Documentation impact
for each area, with a specific change or a concrete reason. Repeat after
review fixes and base changes. Inspect the final diff, rendered pages and
synthetic screenshots, then verify CI for that revision.

## Safety and publication

The owner authorized public source publication only to pbuchman/dudu-home, under MIT.
Never copy history from the private predecessor. Never publish APKs, credentials, private
configuration, actual phone numbers (including suffixes), real street names or coordinates,
raw recordings, private screenshots, signing keys or device-specific connection addresses.
Before every commit/push, inspect the staged tree and run the public-tree privacy check.
Private local denylist verification must also be performed by the maintainer before publication.
Do not copy the predecessor's calibration module into this repository.

Preserve Java 17, platform Android Views/XML and local signing key. The owner approved
the new application ID com.pbuchman.duduhome with explicit migration from the old package.
The owner authorized radio installation and source publication on 2026-09-09 after verification.
Do not publish private configuration or APKs; outstanding wake checks must stay explicit.
No AndroidX, dependency injection framework, analytics or fake DUDU backend. Routebook is the explicitly authorized GPS archive
backend in routebook/; it never intermediates gate or Roborock actions.
The owner explicitly authorized direct native HTTPS to Roborock for Full Cleaning and manual-only
Full Mop. No location hook may dispatch Mop. Missing Mop configuration must never fall back to
Full Cleaning. Success screens last five seconds. Manual errors remain user-dismissed.
No Python runtime on Android, MQTT, status polling, stop/pause/dock, Google Home or
Home Assistant dependency. Computer-only Python bootstrap is read-only after email login.
Use the raw SYU Binder implementation. No ACTION_CALL, Accessibility, UI dialing or radio SIM.
Register callbacks before dial; dial only on fresh idle. Never hang up a pre-existing call.
One dial per attempt, no protocol fallback after dial, persistent 60-second reservation before
transact, singleTask plus process lock. Success requires own dial, outgoing and later idle.
No assertion of ringback, controller reception or physical gate opening.
Do not launch the baseline app during installation: launching with a saved number places a call.

Verify with ./gradlew assembleDebug lintDebug and scripts/run-emulator-check.sh.
Hardware verification is separate from emulator checks. Do not claim unavailable radio tests.
Keep the source-only baseline tag and RC history. Follow [release readiness](docs/RELEASE_READINESS.md)
for independent source, CI, deployment and physical acceptance checks. Attribute
hardware evidence to the tested build and observer. Never promote pending
journey, ignition or cancellation scenarios to completed tests.
Preserve unrelated dirty files and the private predecessor without deleting or rewriting history.

Current functional contract: docs/FUNCTIONAL.md. Architecture/auth: docs/ROBOROCK.md.
Design/assets: docs/DESIGN.md. Yanosik progress/blocker: docs/YANOSIK.md.
Migration and feature boundaries: docs/MIGRATION.md and docs/PACKAGES.md.
Do not wire an unverified screen/GPS-gap signal to ignition rearming or claim wake support.
Installation/recovery: docs/OPERATIONS.md. Evidence and outstanding radio checks:
docs/VERIFICATION.md and docs/LOCAL_DEVELOPMENT.md. Keep these current with every material change.
Automatic cleaning follows only successful own automatic departure, before Yanosik/Spotify.
Use a separate SEND_ONLY reservation at claimSend; unsent skips/failures/expiry never consume
its Europe/Warsaw day. Sent/uncertain requests retain quota; preserve legacy last_attempt_day.
Cleaning and media cancellation are independent. No checkpoint command, automatic Mop or retry.
Automatic cleaning errors/skips last 2.5 seconds and wait for cleanup; manual UI is unchanged.
Keep RAM-only 120-second queues and generation/cycle guards. RC5 documentation remains history.
Maintain guarded idle/signature/in-place update checks, data/maps and durable safety state.
Normal updates create no backups, perform no downgrade/data clear/automatic rollback.
Keep the [1.5 owner confirmation](docs/RELEASE_1_5_0.md) scoped to installed
code 34. Separate code 35 installation and later builds require their own evidence.
Never print headers, account payloads, routine IDs, connection addresses or raw firmware logs.
Do not bypass a browser security refusal to store secrets. Google Password Manager backup is
not completed; the local owner-only credential bundle is the working source of configuration.

## Configuring navigation without disclosing places

Follow docs/NAVIGATION.md and docs/OPERATIONS.md. Resolve PRIVATE_DIR locally outside Git
(0700; JSON files 0600). Configure only its full navigation.json; preserve unrelated slots.
Schema 2 uses group label/icon and 0..12 destinations per slot. Zero is empty, one launches
Maps directly, multiple opens a chooser. Schema 1 remains compatible; preserve navigate_by.
Validate privately, install code 17+ before importing schema 2, then import and verify on the
radio. Import replaces all slots and never executes an action. Use the guarded in-place installer without new backups.
Never embed actual labels, address fragments, coordinates or Maps links in public tests,
docs, PR text, screenshots, CI inputs or APKs. All examples/test data must be invented.
Run the scanner locally against the entire private navigation file, including all group
members; manually review pixels and ambiguous generic-word matches. See NAVIGATION.md for
exact validation/import commands and rollback order. A private mockup is not a public image.
For an explicitly authorized automatic installation, proceed when verified ADB is available
without asking about driving/parking. Check for active calls/actions before stopping the app;
wait for cleanup instead of interrupting a call. Never substitute data clearing for recovery.

For a third or later member, append to the existing slot's destinations array, retaining the
first members, slot metadata, other slots and navigate_by modes. Do not change the 3-slot
limit or hard-code a particular group in Java. Current capacity is 12 places per slot.
Validate and reimport the full file; verify the count, order, third-row selection and actual
Maps destination/guidance privately. Update the private handoff's canonical source pointer
so a later installation cannot restore a stale shorter list. Public release notes describe
capabilities and sanitized evidence only, never the configured places or their Maps links.

## Where am I

Read docs/WHERE_AM_I.md for the independent trip contract. Preserve all action safety and
priority. The trip screen is passive; its overlay yields while counting continues. Never add
Google geocoding, a second GPS provider or an action lease to this feature. Actual maps and
APK/private installation receipts remain outside Git. Build local OSM packs on the computer;
validate before use. Normal updates refuse changed or missing maps. Review every current-gallery screenshot for private
pixels. Capture runner/instrumentation must refuse physical devices and never dispatch actions.
Unattended updates require verified existing ADB and completed idle preflight, not user prompts.
Keep missing device access and unobserved driving/wake tests explicit in the verification ledger.

## Combined Routebook source

The owner authorized consolidating Android, Routebook backend/UI and deployment source on
GitHub and main on 2026-10-06. No private state, deployment identifiers, APKs or GPS archives
are publication inputs. Keep contract/fixtures reproducible in routebook/contract and keep
all runtime credentials outside Git. One main commit identifies the combined test build.
Run scripts/check-routebook.sh plus routebook npm build/test and existing Android checks.
Do not replace the deployed server or pair a radio merely by publishing code.

Codex: On the first request of a new chat, use `set_thread_title` to set a concise Polish title.
Format: `[DUDU] Kontekst • Temat` (max 65 characters). Preserve manually assigned titles.

## Material 3

For UI work start with [docs/MATERIAL.md](docs/MATERIAL.md). For Routebook use
[routebook/ui/MATERIAL.md](routebook/ui/MATERIAL.md) and its runnable isolated
example. For Android check [docs/android-views.json](docs/android-views.json).
Register real surfaces and journeys in the relevant inventory. Keep exercises
outside production. Change a shared rule, example, guidance and test together.

Keep cancellation in a stable region and exercise the real settings rows.
For Routebook, preserve row focus and place revisions across live updates.
Check normal and reduced motion separately from the static capture matrix.
Use the paired version and code in the [gallery runner](scripts/capture-readme.py)
and run `python3 scripts/test-capture-profiles.py` before updating a gallery.
