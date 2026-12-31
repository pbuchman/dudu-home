# Documentation impact

The lead contributor owns the documentation, examples and screenshots in the same PR.
Start from the [task map](README.md) and follow the [contribution guide](../CONTRIBUTING.md).
Repeat the check after review fixes and changes to the target branch. A change to more
than one area needs a separate answer for **each** area, including overlaps in a single file.

## Find the affected areas

From the repository root with Python 3.9+ and Git, use a local ref for the current PR
target. Fetch its latest history first if necessary. The checker itself works offline.

```sh
python3 scripts/check-docs.py
python3 scripts/test-docs.py
python3 scripts/check-docs.py --base origin/main
python3 scripts/check-docs.py --base origin/main --pr-body /tmp/dudu-pr.md
```

The first command checks the current files, including unignored new files. Link
each new guide from the map or another reachable page. The front page and both
galleries must retain a local image with alt text.
The third also lists the required area IDs for **committed** changes from the merge
base to HEAD, including both sides of renames. Save the PR description outside the
repository for the last command. In CI the documentation job reads the PR event as
data and uses its base and head commits, including when someone edits the description.
A push without a PR checks the files and checker tests.

## Review matrix

This table is also the checker's input. Column two contains repository-relative,
case-sensitive shell patterns in backticks. A star can span directories. All matching
rows apply. Unmatched paths require a `maintenance` answer. Add a row for a new domain.
Examples and checks here are starting points. Follow the linked guide for the full
procedure and review both sides of any shared interface.

| Area | Changed paths | Review and examples | Evidence to check |
| --- | --- | --- | --- |
| `automation` | `app/src/*/automation/*` `app/src/*/gate/*` `app/src/*/location/*` `app/src/*/startup/*` `app/src/*/roborock/*` `app/src/*/config/*` `scripts/check-detector.sh` `scripts/check-progress.py` `scripts/bootstrap-roborock.py` `scripts/Departure*` `scripts/Gate*` `scripts/Detector*` `scripts/Coordinator*` `scripts/Motion*` `scripts/GpsStartup*` `scripts/Progress*` `config.example.json` | [Scenarios](FUNCTIONAL.md), [queue](AUTOMATION_SEQUENCE.md), [Binder](TECHNICAL_NOTES.md), [routines](ROBOROCK.md), [synthetic setup](../config.example.json) | Run `bash scripts/check-detector.sh`, `python3 scripts/check-progress.py` and emulator checks. Review progress and cancellation frames for changed states. |
| `navigation` | `app/src/*/navigation/*` `app/src/*/Navigation*` `app/src/*/Maps*` `navigation.example.json` `scripts/*navigation*` | [Slot/import rules](NAVIGATION.md), [sample](../navigation.example.json) | Run `python3 scripts/test-navigation.py` and emulator checks. Inspect the chooser with invented destinations. |
| `trip` | `app/src/*/trip/*` `app/src/*/Trip*` `scripts/*place-index*` `scripts/*road*heading*` `scripts/check-trip.sh` `scripts/Trip*` `scripts/Road*` `scripts/Street*` | [Location and map packs](WHERE_AM_I.md), [street cases](STREET_PANEL_ACCEPTANCE.md) | Run `bash scripts/check-trip.sh`. Compare card, overflow and tap-through [frames](UI_GALLERY.md) on an emulator. |
| `android-ui` | `app/src/*/ui/*` `app/src/main/res/*` `app/src/*/speed*` `app/src/*/Gallery*` `scripts/*speed*` `scripts/capture-*` `scripts/capture_guard.py` `scripts/test-capture-profiles.py` `scripts/check-material.py` `docs/android-views.json` | [Material roles and form example](MATERIAL.md), [inventory](android-views.json), [layouts](WINDOW_LAYOUT.md) | Run `./gradlew checkMaterial` and emulator checks. Reproduce affected menu, form, overlay or local speed [captures](UI_GALLERY.md). |
| `operations` | `app/src/*/diagnostics/*` `scripts/*diagnostic*` `scripts/Diagnostic*` `scripts/*install*` `scripts/*radio*` `scripts/*update*` `scripts/*device*` `scripts/*migration*` `scripts/test-private-tools.py` | [Installation and recovery](OPERATIONS.md), [migration](MIGRATION.md), [journals](DIAGNOSTIC_JOURNALS.md), [fresh install fixture](../scripts/test-fixtures/fresh-install/tool.py) | Run `python3 scripts/test-radio-update.py`, `python3 scripts/test-fresh-installer.py` and `bash scripts/check-diagnostics.sh`. Keep actual device evidence private. |
| `protocol` | `app/src/*/routebook/*` `routebook/contract/*` `routebook/scripts/check-contract.mjs` `scripts/*routebook*` `scripts/Routebook*` `scripts/Power*` `scripts/RadioPower*` `app/src/*/RadioPower*` `routebook/tests/integration/*` | [Collector](ROUTEBOOK.md), [contract](../routebook/contract/CONTRACT.md), [fixtures](../routebook/contract/fixtures.json), [power](RADIO_POWER.md) | Run `bash scripts/check-routebook.sh` and Routebook `npm run check:contract`. Verify old senders and offline recovery. |
| `backend` | `routebook/backend/*` `routebook/tests/analytics/*` `routebook/tests/parking/*` `routebook/scripts/evaluate-*` `routebook/contract/analytics*` | [Server](../routebook/README.md), [analytics](../routebook/contract/ANALYTICS.md), [example](../routebook/contract/analytics-example.ts), [time](PARKING_TIME.md) | Run Routebook `npm run build`, `npm test` and PostGIS integration checks. Review diary and summaries for visible changes. |
| `web` | `routebook/ui/*` | [Console](../routebook/ui/README.md), [Material guide](../routebook/ui/MATERIAL.md), [example](../routebook/ui/tests/example.tsx) | Run Routebook `npm run build:ui`, `npm run test:ui` and `npm run test:browser --workspace ui`. Compare desktop and narrow [captures](ROUTEBOOK_GALLERY.md). |
| `deployment` | `routebook/deploy/*` `routebook/docs/*` | [Rollout and recovery](../routebook/docs/HOME_DEV.md), [routing example](../routebook/deploy/templates/cloudflare-route.example.json) | From Routebook run `python3 deploy/test-templates.py` and `node --test deploy/plan.test.mjs`. Verify isolation. Publishing source grants no deployment access. |
| `gallery` | `docs/images/*` `docs/*GALLERY.md` `scripts/capture-*` `scripts/capture_guard.py` `scripts/test-capture-profiles.py` `routebook/ui/tests/gallery.*` | [Android provenance](UI_GALLERY.md), [web provenance](ROUTEBOOK_GALLERY.md), [front page](../README.md) | Render both pages, inspect pixels, size, alt text and metadata. Use synthetic data only. |
| `docs` | `*.md` `scripts/*docs.py` | [Map](README.md), [decisions](DECISIONS.md), [PR template](../.github/pull_request_template.md) | Follow the affected instructions in a clean checkout. Run both documentation checks above. |
| `maintenance` | `.github/*` `gradle*` `*.gradle` `app/src/*/AndroidManifest.xml` `app/src/androidTest/*` `scripts/*public-tree*` `scripts/run-*` `routebook/package*.json` `routebook/tsconfig.json` `routebook/.gitignore` | [Local setup](LOCAL_DEVELOPMENT.md), [verification](VERIFICATION.md), [product CI](../.github/workflows/check.yml), [documentation CI](../.github/workflows/documentation.yml) | Reproduce changed CI commands, check privacy and distinguish synthetic checks from device acceptance. |

## Write the PR description

Use a level-two heading and one unwrapped bullet per area. Give the repository-relative
path of a changed document, example or screenshot and describe what changed, or give
the specific reason the current description remains accurate. Each explanation needs
at least 24 characters and four distinct words. For example, a change to
the console and its guide could read as follows.

```markdown
## Documentation impact
- web: changed routebook/ui/README.md - Explained which actions remain available when the map cannot load.
- docs: changed routebook/ui/README.md - Added the offline recovery example alongside the console setup steps.
```

An example of a scoped reason is `- web: unchanged because the fixture now uses a fixed clock and renders the same labels, controls and diary values.`

The checker handles ATX headings, local Markdown links and images, and HTML anchors
and images. Keep links simple and outside code fences. Review the rendered pages
for meaning and accessibility. Automation cannot establish that an explanation is
true, that private details are absent from pixels or that hardware checks passed.
