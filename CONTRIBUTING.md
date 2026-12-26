# Contributing to Dudu Home

Start with the [quick start](README.md), [project rules](AGENTS.md) and
[task map](docs/README.md). Work on a branch from current main in a full Git
checkout. Keep unrelated work out of the branch. Never copy history from the
private predecessor.

## Make one change

1. Reproduce the current behavior with invented data. Identify the owning
   contract and all matching rows in the [impact matrix](docs/IMPACT.md).
   For example, a chooser change touches navigation and Android UI. Changing
   a shared GPS payload requires checking both sender and receiver.
2. Run the relevant [Android](docs/LOCAL_DEVELOPMENT.md) and
   [Routebook](routebook/README.md) tests. For a first exercise, try the
   [native form](docs/MATERIAL.md#runnable-examples-and-checks) or the
   [isolated web example](routebook/ui/MATERIAL.md#new-dashboard-and-isolated-exercise).
   Keep exercises outside production. Compare the same state before and after.
3. The lead contributor updates the owning guide, examples, inventories and
   affected [Android](docs/UI_GALLERY.md) or [web frames](docs/ROUTEBOOK_GALLERY.md)
   in the same PR. Link to the contract instead of repeating it. For a lasting
   choice add a [decision](docs/DECISIONS.md) and mark any superseded entry.
   Preserve test limitations. Record observed results separately from proposals.
4. Before each commit and push inspect the index, changed paths and images.
   Run the following checks from the root. The maintainer must also run the
   [private denylist check](docs/NAVIGATION.md#privacy-and-verification)
   outside CI before publication. Review ambiguous matches and image pixels
   manually. Never send private inputs or real logs to reviewers or CI.

```sh
git diff --cached --check
git diff --cached --stat
python3 scripts/check-docs.py
python3 scripts/test-docs.py
python3 scripts/check-public-tree.py --working-tree --all-history
```

## Submit and review

Use the [PR template](.github/pull_request_template.md). For each area give
the changed path and what changed or explain concretely why the existing text
still applies. Use the [exact bullet format](docs/IMPACT.md#write-the-pr-description).
After committing, with a current local target ref and a saved copy of the PR
body, run

```sh
python3 scripts/check-docs.py --base origin/main --pr-body /tmp/dudu-pr.md
```

Check the complete diff from the merge base. Open rendered Markdown at desktop
and narrow widths. Follow links, check the examples and inspect actual frames
for readable text, truthful labels and privacy. Review the behavior against
code and tests. The offline check can catch omissions but cannot assess meaning.

After **each review fix or base change**, repeat the affected tasks, refresh
the description and inspect the final revision. Editing the PR description
reruns the documentation workflow. Wait for all required reviews and successful
checks on that revision. Verify merged main and its own checks. Publication
covers MIT source only. Follow the [release boundaries](docs/INTEGRATED_RELEASE.md)
for any separately authorized deployment or device work.
