# Upstream sync — 2026-11-30 (baseline advance)

**Mode:** big sync (baseline advance), human-triggered. The trigger's precondition "upstream delta does not touch a pruned area" was known to be violated and explicitly accepted by the user.

| | |
| :--- | :--- |
| Previous baseline | `c680b548` (v3.3.1-42, PRUNING.md `upstream_base` before this run) |
| New baseline | `6e2a78db` (v3.3.1-64) |
| Upstream range | `c680b548..6e2a78db` — 22 commits, **no `uapi/` change** |
| Branch | `dev` (rebased in place; `main` untouched, nothing pushed) |
| Backup | branch `backup/dev-before-rebase-upstream` = `39d11aef` (pre-rebase dev) |
| Command | `git rebase --onto 6e2a78db c680b548 dev` |
| `git describe` @ new base | `v3.3.1-64-g6e2a78db` |

The five fork commits were replayed onto the new tip. After the replay `dev` carries the same five titles (new SHAs):
`314cf676` kernel: remove module preinit · `a00ffa27` ksud: remove preinit, per-app SELinux rules and Magica · `d87fe790` website: publish the docs site on GitHub Pages · `53ce0973` manager: rebuild on Breeze, prune three features and port the WebUI host · `a6143271` docs: record the fork ledger and the spec gates.

## rerere

No resolution was auto-reused. `rerere.enabled=true` is on, and 7 pre-existing records exist from earlier sessions, but none matched this run's conflict preimages (the one old record that names a similar path is a `doc/HANDOFF.md` baseline conflict from the 2026-10-31 sync). Every conflict here recorded a fresh preimage/resolution:

`userspace/ksud/src/profile.rs`, `website/docs/.vitepress/locales/index.ts`, `manager/.../data/ksu/KsuCli.kt`, `manager/.../ui/MainActivity.kt`, `manager/.../screen/flash/FlashEntry.kt`, `manager/.../screen/flash/FlashUiState.kt`, `manager/.../res/values-es/strings.xml`.

Each was resolved by hand and reviewed (below); none was accepted blind.

## Triage of the 22 upstream commits

| Class | Commits | Route |
| :--- | :--- | :--- |
| Security fix (must port) | `dbb73665` profile-name path traversal; `a23184a0` KsuCli variables escaping to root shell | folded into the ksud / manager fork commits (no-op shape kept; quoting re-applied) |
| Crash / correctness (must port) | `f5643b0a`, `098be426` clippy; `cfc60f8d` module_id validation; `eeb3bbf8` don't reinflate bundled binaries; `2a8722f4` init mount ns on late-load; `2e661cdd` external URL launch failure; `f4603d14` flashing screen | applied in the base; the parts that landed in pruned/relocated files were re-expressed by hand |
| Kernel compat (kernel-compat lane) | `dd1a0c0d`, `02ffbd44`, `64833c00`, `f49be695`, `2a60b289`, `5984b158`, `9041b540`, `339c2ac7`, `6e2a78db` | inherited text on the rebase (no fork overlap) |
| Refactor / style | `339c2ac7` (format of #4000) | inherited text |
| Translations / docs / CI | `ff70c90d` es, `318d202d` pt-BR, `b318656a` es/hi/bn site, `7e52d278` ads.txt | dropped / not carried (see below) |

## Conflicts and decisions (per file)

- **`userspace/ksud/src/profile.rs`** — upstream `dbb73665`/`f5643b0a` added `profile_path()` validation and `&str` signatures; the fork had made `set_sepolicy`/`get_sepolicy` no-ops and dropped `PROFILE_SELINUX_DIR`. Kept the no-op shape (with `&str` to match the auto-merged `cli.rs`) and wired `profile_path` onto the still-real template paths (`set/get/delete_template`), which is where path traversal was actually reachable. Security fix preserved; `PROFILE_SELINUX_DIR` not restored.
- **`website/docs/.vitepress/locales/index.ts`** (modify) — kept the fork's en+zh_CN-only index. The new `es_ES`/`hi_IN`/`bn_BD` locales and their whole doc trees from `b318656a` were deleted, honouring "English and Simplified Chinese only". After resolution the whole `website/` subtree is byte-identical to the pre-rebase fork tree.
- **`website/docs/public/ads.txt`** (modify/delete) — kept deleted (fork dropped AdSense).
- **`manager/.../data/ksu/KsuCli.kt`** (rename `ui/util/KsuCli.kt`→`data/ksu/`) — took the fork's moved file and hand-ported the applicable halves of `a23184a0`: added `String.shellQuote()`, `MODULE_ID_REGEX` validation in `runModuleAction`, and shell-quoted `module action` and the profile get/set/delete-template arguments. The pruned functions `removeAsRoot`, `runOneshotScript`, `isSepolicyValid`/`get/setSepolicy` stay deleted, so their quoting was not re-added.
- **`manager/.../ui/MainActivity.kt`** — kept the fork's ~60-line Breeze host. Upstream's `2e661cdd` body was not merged; its behaviour (toast when a link has no handler) was re-expressed in the composition root `ui/BreezeApp.kt` as a wrapping `LocalUriHandler` that catches `IllegalArgumentException` and shows `R.string.external_link_open_failed`.
- **`manager/.../screen/flash/FlashEntry.kt`** (rename `FlashScreen.kt`→`) — kept the Breeze entry and merged `f4603d14`'s logic: `actionInProgress` state, set on reboot, plus `onClose`.
- **`manager/.../screen/flash/FlashUiState.kt`** — added `actionInProgress` and `onClose` alongside the fork's `message` field.
- **`manager/.../screen/flash/FlashBreeze.kt`** (fork-only, no conflict) — the `f4603d14` UI was re-expressed here: FAB shows on `FlashingStatus.SUCCESS`, offers reboot vs close, and shows a `LoadingIndicator` while `actionInProgress`.
- **`manager/.../screen/flash/FlashMaterial.kt` / `FlashMiuix.kt`** (modify/delete) — stayed deleted; their Material/Miuix FAB changes were not re-added.
- **`manager/.../res/values-es/strings.xml`** — "take either side to compile": took the upstream (`--ours`) side. All non-English/Chinese translations are slated for removal in the next stage, so no effort spent.
- **`manager/.../screen/module/ModuleEntry.kt`** (rename of `ModuleScreen.kt`) — auto-merged; confirmed `f4603d14`'s `resort = !hasLoaded || isNeedRefresh` landed.

## Not ported / dropped (with reason)

- **`b318656a`** es/hi/bn site translations (locale configs + doc trees) — dropped; the site keeps only English and Simplified Chinese.
- **`7e52d278`** `ads.txt` — stays deleted (fork carries no AdSense).
- **`ff70c90d` (es) / `318d202d` (pt-BR) Manager strings** — not carried; values-es took the compiling side, and every non-en/zh translation is removed next stage anyway.
- **`f4603d14`** Material/Miuix UI halves — not re-added (those renderers are pruned). Kernel/ksud changes with no fork overlap (incl. all selinux/LSM commits) were received as-is.
- No Breeze page had a natural home for the Material/Miuix-specific flash layout differences; only the state/logic layer and the Breeze FAB were expressed.

## Gates

- **G1 pruning integrity — green.** Every `removed_paths` entry is absent; `PROFILE_SELINUX_DIR`, `Natives.Profile.rules`, `TemplateInfo.rules` have no live references; spot-checked seams (`KSU_PACKAGE_NAME` in `kernel/Kbuild`, `BreezeApp` reached from `MainActivity`, `UiSettings`) resolve.
- **G2 UAPI agreement — green.** `KERNEL_SU_UAPI_VERSION = 6` in `uapi/supercall.h`, re-exported by `ksucalls.rs` (`ksu_uapi::KERNEL_SU_UAPI_VERSION`) and by the Manager (`ksu.cc` returns `KERNEL_SU_UAPI_VERSION`), all equal to `uapi_anchor: 6`. `KSU_FEATURE_MAX = 7` unchanged, id 5 still reserved/unused.
- **G3 ksud Android compile — NOT RUN (environment).** `cargo-ndk` and `cross` are both absent, and the configured NDK root `/opt/android-sdk/ndk/29.0.14206865` does not exist, so `cargo check --target aarch64-linux-android` aborts in `build.rs` bindgen with `uapi/supercall.h:4:10: fatal error: 'linux/ioctl.h' file not found`. This is a missing-toolchain failure, not a code failure; the Rust edits (`profile.rs`, `cli.rs`) parse clean under `rustfmt --check`. **Exposed:** the Android-target type-check of the ksud changes is unverified until a machine with the NDK runs `cargo ndk -t arm64-v8a check`.
- **G4 Manager compile — NOT RUN (environment).** WSL has no Android SDK (only `platform-tools`), no Gradle distribution cached, `~/.gradle` is not creatable in this sandbox, and `manager/local.properties` points at the Windows SDK. `./gradlew :app:assembleDebug` fails before configuration with `Could not create parent directory for lock file /home/multiply/.gradle/...`. Per `doc/HANDOFF.md` the Manager must be built through the Windows wrapper / Android Studio. **Substitute evidence:** the IDE analyzer reports **0 errors** on every changed Kotlin file — `BreezeApp.kt`, `MainActivity.kt`, `FlashEntry.kt`, `FlashUiState.kt`, `FlashBreeze.kt`, `data/ksu/KsuCli.kt`.
- **Spec gates — green.** The repository's ten documentation and scaffold gates all pass (`verify-all`).

## Needs a human

- Run `cargo ndk -t arm64-v8a check` and `./gradlew :app:assembleDebug` on a machine with the Android NDK/SDK (or Android Studio) — both are unavailable in this sandbox and are the only unverified gates.
