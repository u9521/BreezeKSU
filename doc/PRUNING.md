# PRUNING.md — the fork's pruning index

> This file records only what the fork decided relative to upstream; it never accepts an upstream value.
> What upstream contains is in [FUNCTION_MAP.md](FUNCTION_MAP.md), which upstream evolution may rewrite.
> Why the two documents are separate: [decisions/README.md](decisions/README.md) §11.

This file is the **index and the anchor**. The detail for each decision lives in one file under [entries/](entries/), because a single table cannot hold what a pruning actually needs — which files moved, what each residue surface answered, how it was proven.

## Anchor block

Machine-checked by the `breeze-sync-gates` skill. Keep the keys; edit the values. Every entry must be reflected here: a path missing from `removed_paths` is a path the next sync will restore.

```yaml
uapi_anchor: 6                    # the KERNEL_SU_UAPI_VERSION this fork aligns with
upstream_base: 6e2a78db          # upstream baseline (v3.3.1-64); a value, not a branch tip
upstream_base_advanced: 2026-11-30   # last baseline advance; see "two words" below
residue_rev: 1                    # which revision of the residue surfaces the entries were written against
removed_paths:                    # whole directories/files deleted; a matching upstream change is an error
  - kernel/preinit/
  - manager/app/src/main/java/me/weishu/kernelsu/core/
  - manager/app/src/main/proto/
  - manager/app/src/main/java/me/weishu/kernelsu/magica/
  - userspace/ksud/src/magica.rs
  - manager/app/src/main/java/me/weishu/kernelsu/ui/component/miuix/
  - manager/app/src/main/java/me/weishu/kernelsu/ui/navigation3/
  - manager/app/src/main/java/me/weishu/kernelsu/ui/theme/MiuixTheme.kt
  - manager/app/src/main/java/me/weishu/kernelsu/breezeui/
  - manager/app/src/main/java/me/weishu/kernelsu/data/registry/
  - manager/app/src/main/java/me/weishu/kernelsu/data/script/
  - manager/app/src/main/java/me/weishu/kernelsu/ui/screen/modulerepo/
  - manager/app/src/main/assets/webview/colors_dark.css
  - manager/app/src/main/assets/webview/colors_light.css
  - manager/app/src/main/assets/webview/font.css
  - manager/app/src/main/assets/webview/markdown.css
  - manager/app/src/main/assets/webview/markdown.js
  - manager/app/src/main/assets/webview/suggested_changes.css
  - manager/app/src/main/assets/webview/syntax_dark.css
  - manager/app/src/main/assets/webview/syntax_light.css
  - manager/app/src/main/assets/webview/template.html
  - manager/app/src/main/assets/webview/template_dark.html
  - manager/app/src/main/java/me/weishu/kernelsu/ui/component/markdown/GithubMarkdown.kt
  - manager/app/src/main/java/me/weishu/kernelsu/ui/UiMode.kt
  - manager/app/src/main/java/me/weishu/kernelsu/ui/theme/Theme.kt
  - manager/app/src/main/java/me/weishu/kernelsu/ui/viewmodel/MainActivityViewModel.kt
  - manager/app/src/main/java/me/weishu/kernelsu/ui/viewmodel/MainActivityUiState.kt
  - manager/app/src/main/res/values-ar/
  - manager/app/src/main/res/values-az/
  - manager/app/src/main/res/values-bg/
  - manager/app/src/main/res/values-bn/
  - manager/app/src/main/res/values-bn-rBD/
  - manager/app/src/main/res/values-bs/
  - manager/app/src/main/res/values-da/
  - manager/app/src/main/res/values-de/
  - manager/app/src/main/res/values-es/
  - manager/app/src/main/res/values-et/
  - manager/app/src/main/res/values-fa/
  - manager/app/src/main/res/values-fil/
  - manager/app/src/main/res/values-fr/
  - manager/app/src/main/res/values-gl/
  - manager/app/src/main/res/values-hi/
  - manager/app/src/main/res/values-hr/
  - manager/app/src/main/res/values-hu/
  - manager/app/src/main/res/values-in/
  - manager/app/src/main/res/values-it/
  - manager/app/src/main/res/values-iw/
  - manager/app/src/main/res/values-ja/
  - manager/app/src/main/res/values-km/
  - manager/app/src/main/res/values-kn/
  - manager/app/src/main/res/values-ko/
  - manager/app/src/main/res/values-lt/
  - manager/app/src/main/res/values-lv/
  - manager/app/src/main/res/values-mr/
  - manager/app/src/main/res/values-ms/
  - manager/app/src/main/res/values-my/
  - manager/app/src/main/res/values-nl/
  - manager/app/src/main/res/values-pl/
  - manager/app/src/main/res/values-pt/
  - manager/app/src/main/res/values-pt-rBR/
  - manager/app/src/main/res/values-ro/
  - manager/app/src/main/res/values-ru/
  - manager/app/src/main/res/values-sl/
  - manager/app/src/main/res/values-sr/
  - manager/app/src/main/res/values-te/
  - manager/app/src/main/res/values-th/
  - manager/app/src/main/res/values-tl/
  - manager/app/src/main/res/values-tr/
  - manager/app/src/main/res/values-uk/
  - manager/app/src/main/res/values-vi/
  - manager/app/src/main/res/values-zh-rHK/
  - manager/app/src/main/res/values-zh-rTW/
removed_symbols:                  # deleted symbols (ABI numbers reserved, never reused)
  - profile.rs::set_sepolicy      # body only; the no-op keeps the name so the CLI still parses
  - profile.rs::get_sepolicy
  - defs.rs::PROFILE_SELINUX_DIR
  - Natives.kt::Profile.rules
  - TemplateInfo.kt::rules
protected_constants:              # keep the fork value during sync; never accept upstream's
  - kernel/Kbuild::KSU_PACKAGE_NAME
  - kernel/Kbuild::KSU_EXPECTED_SIZE
  - kernel/Kbuild::KSU_EXPECTED_HASH
  - manager/app/build.gradle.kts::defaultManagerPackageName
  - manager/app/build.gradle.kts::defaultManagerName
```

## Residue surfaces

The checklist every pruning must answer, one verdict per surface. This list is the **single authority** — skills point at it rather than restating it, so a mechanism change is edited here once.

Bump `residue_rev` in the anchor block whenever a surface is added, removed or redefined, and update the G1 sweep commands in the `breeze-sync-gates` skill in the same change.

| # | Surface | What to check |
| :--- | :--- | :--- |
| 1 | ABI command numbers | ioctl / supercall numbers stay reserved; unregister the handler, never recycle the number |
| 2 | Feature ids | same rule; check `KSU_FEATURE_MAX` and the deliberately unused id |
| 3 | Strings | both `values/` and `values-zh-rCN/` |
| 4 | Manifest components / gradle deps | a component outliving its class stops the app building |
| 5 | Breeze pages | `ui/screen/<feature>/` — the `*ViewModel`/`*UiState` → `*Entry.kt` → `*Breeze.kt` triple, gated by `verify-arch-layers` |
| 6 | supercall wrappers | `ksucalls.rs` and the JNI bridge mirror the kernel side |
| 7 | ksud CLI | the subcommand that now has no handler |
| 8 | module parameters | bootconfig keys read at load time — stop writing them before deleting the read |
| 9 | Build workflows | embedded assets and their CI steps |
| 10 | Seams | does anything in [seams.md](seams.md) depend on a symbol being removed? |

### When this list changes

Three triggers, any one obliging a revision:

1. A pruning finds a reference surface the list did not cover.
2. **G1 misses something** — upstream brought a feature back and the sweep did not catch it. This is the only evidence that can falsify the list, so it is the strongest trigger.
3. Upstream replaces a mechanism the list names (a numbering scheme retired, a registry moved).

A revision updates the surface table, the `residue_rev` value, and the G1 commands together. Entries written before the revision keep their `residue-rev` and are read against it; they are never rewritten, because an entry records what was true when the work was done.

## Entries

One file per decision, named `<ID>-<slug>.md` where `<ID>` is the FUNCTION_MAP identifier (`M5`, `U4.2`) or `F<n>` for a fork-owned feature with no upstream counterpart.

Each entry carries six sections — `Why`, `Surface`, `Residue`, `Verified`, `Sync risk`, `Rollback` — plus front-matter with `status`, `mechanism` and `residue-rev`. The template is [entries/TEMPLATE.md](entries/TEMPLATE.md).

| ID | Status | Mechanism | Entry | Why |
| :--- | :--- | :--- | :--- | :--- |
| F1 | done | block delete | [F1-single-ui.md](entries/F1-single-ui.md) | upstream's Material and Miuix UIs removed; Breeze is the only renderer, and icons come from the fork's own Material Symbols pack |
| F2 | done | swap | [F2-compose-markdown.md](entries/F2-compose-markdown.md) | upstream's WebView markdown renderer replaced by a Compose one; the bundled HTML/CSS/JS assets and the `commonmark` pre-parser go with it |
| F3 | done | swap | [F3-reactive-data-layer.md](entries/F3-reactive-data-layer.md) | `data/` made pure Kotlin and given the non-UI half of `ui/`; settings became one observable `UiSettings` flow instead of per-screen preference reads |
| F4 | done | swap | [F4-composition-root.md](entries/F4-composition-root.md) | `ui/BreezeApp.kt` became the composition root and `ui/BreezeShell.kt` the skin shell; `ui/nav/` and `ui/animation/` were purified and `UiMode` was deleted |
| F5 | done | swap | [F5-layered-screen-funnel.md](entries/F5-layered-screen-funnel.md) | the component library split into `common/` and `breeze/`, every page became a `*ViewModel`/`*UiState` → `*Entry` → `*Breeze` funnel behind `BreezeScaffold`, and `ui/viewmodel/` was dissolved into the pages it served |
| U5.2 | done | block delete | [U5.2-magica.md](entries/U5.2-magica.md) | Magica removed: an isolated zygote service rewrote `ro.debuggable`/`ro.adb.secure`, restarted adbd and reached back over TCP to run `ksud late-load`, which needed an `adb_client` git dependency for one caller. `late-load`, `KSU_FEATURE_ADB_ROOT` and `libadbroot.so` all stay; `--magica`/`--post-magica` still parse and are ignored |
| U4.3 | done | block delete | [U4.3-boot-download.md](entries/U4.3-boot-download.md) | the "download a file and patch" install option removed with the four `core/` classes behind it, plus the protobuf toolchain they alone needed: a 454-line AOSP `update_metadata.proto`, the Gradle protobuf plugin and a `protoc` download on every build. Local image selection, direct install and `ksud boot-patch` are untouched |
| U6.6 | done | surgery | [U6.6-profile-selinux-rules.md](entries/U6.6-profile-selinux-rules.md) | the per-app SELinux rules channel removed: a text box in the Manager wrote statements to `/data/adb/ksu/profile/selinux/`, ksud applied them at boot, and the kernel never had a field for them. The domain switch stays, and so do module `sepolicy.rule` and `ksud sepolicy` |
| K9 | done | block delete | [K9-preinit.md](entries/K9-preinit.md) | upstream's preinit runner removed: a 987-line static ELF embedded in the kernel module, able to `insmod` and `exec` before SELinux exists, and branched on in every `execve`. The kernel half is deleted outright; the ksud half keeps every signature as a no-op so call sites and the CLI subcommand do not move |
| P1 | done | surgery | [P1-webui-mvvm.md](entries/P1-webui-mvvm.md) | the WebUI host rebuilt as a state machine: one mutable class holding the WebView, the shell, the file-chooser callback and the active dialog became a ViewModel plus an activity-scoped runtime plus a `webview/` package. Ported from the sibling fork's `wuiref` branch, with its two-renderer halves dropped and the IME handled without host padding |
| M13 | done | block delete | [M13-locales.md](entries/M13-locales.md) | the Manager's translations trimmed to English (`values/`) and Simplified Chinese (`values-zh-rCN/`): 45 language-limited `values-*` trees deleted, matching the site already being English + Simplified Chinese. No default string removed; `generateLocaleConfig` derives the locale list from the surviving dirs |

## Two words: baseline advance vs re-freeze

The two actions differ in cost by an order of magnitude, and both have been called "freeze" historically. Keep them apart.

| | **baseline advance** | **re-freeze** |
| :--- | :--- | :--- |
| What | move `upstream_base` to a newer upstream commit, replay fork commits on the new base | take a fresh upstream snapshot as the new base, **replay the Breeze UI, the branding, and every pruning** |
| How | rebase the fork commits onto the new tip | swap trees, replay, tag the old tree `freeze/<old base sha>` |
| Precondition | upstream delta is small, does not touch pruned areas, fork commit count is low | any of the four triggers in [decisions/README.md](decisions/README.md) §6 |
| Cost | minutes | a full pruning pass |
| Anchor change | `upstream_base` only | `upstream_base` plus a tag plus archiving the old tree |

**Re-freeze triggers** ([decisions/README.md](decisions/README.md) §6, any one suffices): UAPI behind by ≥2, more than 20 conflicting files in one sync, KMI generation break, toolchain generation break. When none fires, calling a baseline advance a re-freeze is overreaction.

Most recent: **2026-11-30 baseline advance** `c680b548` → `6e2a78db` (v3.3.1-42 → v3.3.1-64): 22 upstream commits, none touching `uapi/`. Most landed clean; four overlapped a pruning or a fork relocation and were resolved by hand. `dbb73665` (profile-name path traversal) and its clippy follow-up `f5643b0a` kept the fork's no-op `set/get_sepolicy` shape and wired the new `profile_path` validation onto the still-real template paths. `a23184a0` (KsuCli quoting), `f4603d14` (flash screen) and `2e661cdd` (external URL) were re-expressed against the fork's `data/ksu/KsuCli.kt`, the Breeze flash page and the composition root. The es/hi/bn translations (`b318656a`) and `ads.txt` (`7e52d278`) were dropped, keeping the site to English and Simplified Chinese. No tag, no pruning redone. Report: [sync/2026-11-30](sync/2026-11-30/report.md).

Previous: **2026-11-09 baseline advance** `28db74f6` → `c680b548` (v3.3.1-36 → v3.3.1-42): 6 upstream commits. Four landed clean; two needed hand work, because each one's subject intersected a pruning. `c680b548` edits the exact `kernel/Kbuild` block the fork had deleted for preinit, and the rebase kept upstream's side, putting the runner build rules back over a `kernel/preinit/` that does not exist. `730f6446` widens the zip MIME check in `ui/navigation3/IntentDispatcher.kt`, a `removed_paths` entry; its manifest half arrived with the rebase, the accepting half had nowhere to land. Both fixed in place. No tag, no pruning redone. Report: [sync/2026-11-09](sync/2026-11-09/report.md).

Previous: **2026-11-02 baseline advance** `b1fce49e` → `28db74f6` (v3.3.1-34 → v3.3.1-36): 2 upstream commits, both inside `kernel/`, neither touching a `removed_paths` entry or a `protected_constants` value. No tag, no pruning redone. Report: [sync/2026-11-02](sync/2026-11-02/report.md).

Previous: **2026-10-31 baseline advance** `75e179d3` → `b1fce49e`, in two steps on the same day (`75e179d3` → `51c21786` → `b1fce49e`): 9 upstream commits total, two of them inside `removed_paths`; the first step replayed six fork commits with two hand resolutions and one new commit on top, the second replayed the fork's batch commit onto the two kernel commits that landed after it. No tag, no pruning redone. Report: [sync/2026-10-31](sync/2026-10-31/report.md).

Earlier: **2026-10-27 baseline advance** `6d31a6137` → `75e179d3` (3 upstream commits, no overlap with the fork; all five fork commits `range-diff` as `=`). No tag, no pruning redone. Report: [sync/2026-10-27](sync/2026-10-27/report.md).

## Rules that bind a sync

1. If an incoming upstream diff touches a path in `removed_paths`, **stop and report**: a human decides.
2. If an upstream change hits a `protected_constants` entry, keep the fork value and record it in the sync report.
3. A pruned feature's **Breeze page** belongs in its entry's residue table and is deleted in the same change.
4. A sync session **reads and verifies** this table and its entries; it never edits a decision.
5. Sync completion includes "FUNCTION_MAP.md and PRUNING.md both updated".

## Rules that bind a prune or an addition

1. Every entry answers **all ten surfaces**, even when the answer is "not applicable".
2. An entry is written **before** the work starts as a plan, and completed once the work is verified. It is never deleted: upstream can bring a feature back, and the entry is what the next sync reads.
3. Completing an entry means three writes in one change: the entry file, the index row above, and the anchor block (`removed_paths` / `removed_symbols` for prunes).
4. If an upstream file was modified, the same change adds or updates its row in [seams.md](seams.md).
