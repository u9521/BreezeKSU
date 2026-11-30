# Sync ledger

One line per ported feature. This is what stops a later big sync from porting the same thing twice.

## Why it exists

A feature sync lands upstream code as a fork commit with a hand-edited diff. Months later, a big sync rebases onto a newer upstream tip — and that tip already contains the feature. `git rebase` discards a plain cherry-pick by patch-id, but a hand-merged port has different text, so it is not recognised, and the tree ends up with two implementations of one feature. Both usually compile; the bug only shows when they disagree.

The ledger is the record that closes that gap: before replaying, remove every upstream SHA set listed here from the replay list.

## Template sync point

The template `breezexample` is at `047be68`. Its history was rewritten, so the previous sync point `cbd6c66` is no longer on any branch and survives only as a dangling object; `git -C ../breezexample diff cbd6c66 047be68` still works for auditing what moved.

## Format

```
<upstream SHA set> | <fork commit subject> | <feature>
```

- **Upstream SHA set** — every commit whose behaviour the port carries, comma-separated. A feature often spans several commits.
- **Fork commit subject** — the subject of the commit on `dev` that landed it, not its SHA. A squash onto `main`, or any rebase, rewrites every SHA; the subject survives both, and `git log --grep` finds it. A SHA here would go stale exactly when the ledger is needed.
- **Feature** — a short name a human can match against a commit subject.

## Entries

| Upstream SHAs | Fork commit | Feature |
| :--- | :--- | :--- |
| `8b88319,a45fd1a,3b0f3e3,8ac9a44` (repository `breezexample`, not `tiann/KernelSU`) | `manager: follow the template's overlay backdrop rework` | overlay backdrop: implementation slot + shaped progress |
| `ae526bf,c7bfed8,cbd6c66` (repository `breezexample`) | `manager: follow the template's split scene rework` | split scene: pane markers, one strip under a moving cursor, ratio source |
| `730f6446` (`tiann/KernelSU`) | `manager: rebuild on Breeze, prune three features and port the WebUI host` | x-zip MIME types, re-expressed in `BreezeIntentRouter` because upstream's dispatcher is a pruned path |
| `dbb73665,f5643b0a` (`tiann/KernelSU`) | `ksud: remove preinit, per-app SELinux rules and Magica` | profile-name path traversal guard + clippy: kept the no-op `set/get_sepolicy` shape, wired `profile_path` validation onto the live template paths |
| `a23184a0` (`tiann/KernelSU`) | `manager: rebuild on Breeze, prune three features and port the WebUI host` | KsuCli shell-quotes the module id and profile get/set/delete arguments |
| `f4603d14` (`tiann/KernelSU`) | `manager: rebuild on Breeze, prune three features and port the WebUI host` | flash screen action-in-progress and close-on-success, re-expressed in the Breeze flash page |
| `2e661cdd` (`tiann/KernelSU`) | `manager: rebuild on Breeze, prune three features and port the WebUI host` | external-URL launch failure toast, re-expressed as a safe `LocalUriHandler` in the composition root |
| `bb9f0c6` (`breezexample`) | `manager: extract the tab bar into TabBreeze` | tab bar: `TabBreeze` leaf, simplified `ExpressiveTabRow` |
| `94cbc4b` (`breezexample`) | `manager: give every tab the strip scene and merge the pane roles` | strip scene: every tab owned by the scene, `PaneRoles` host/detail sets, `MainHost`, tab-switch jump |
| `c8d4b13,276fc87` (`breezexample`) | `manager: align the overlay dialog API with Material 3` | overlay: `Unspecified` backdrop sentinel, `BreezeDialogState`, M3 sheet/dialog parameters |
| `28acdfc,047be68` (`breezexample`) | `manager: update AGP, Compose BOM, Material 3 and Gradle` | dependency and Gradle wrapper bump |
| `047be68` (`breezexample`) | `manager: follow the template's markdown comment cleanups` | markdown renderer comment cleanups |
| `28314d77,2ee76aaa,ed5bd751` (`tiann/KernelSU`, `wuiref` branch) | `manager: harden WebUI shell lifecycle and file chooser from wuiref` | shell lifecycle + file-chooser concurrency hardening: `registerShell` locked and refused after dispose, `beginFileChooser` refuses a second chooser with `null` |

## Maintaining it

- `breeze-upstream-sync` step 5 appends a row; a port that lands without a row is an incomplete port.
- A big sync reads the whole table before replaying and drops the listed commits from the work queue.
- Never delete a row when a feature is later pruned: the pruning table records the removal, and the ledger records that the code came from upstream.
