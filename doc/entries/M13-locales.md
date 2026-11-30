---
status: prune
mechanism: block delete
residue-rev: 1
---

# M13 — Manager locales

Trims the Manager's packaged translations to English (`values/`) and Simplified Chinese
(`values-zh-rCN/`); the other 45 language-limited `values-*` trees are deleted. Maps to upstream
`M13` "packaging assets — Manifest / AIDL / protobuf / strings×46 / gradle".

## Why

The fork ships one UI and one docs site, and both settled on English plus Simplified Chinese: the
2026-11-30 sync dropped the site's es/hi/bn translations for exactly this reason. The Manager kept
all 46 locales anyway, which buys nothing the fork wants — it only adds APK weight, forces every
translation update to be re-synced, and leaves dead keys behind for features the fork already
pruned. The clearest symptom was the AAPT build log: 234 "removing resource … without required
default value" warnings, all for translations of removed features (module repo, one-shot scripts,
sulog, the old UI-mode/jailbreak settings) that had no default string left to fall back on.

## Surface

```
kernel/           — none
userspace/ksud/   — none
manager/          — deleted the 45 language-limited resource dirs under
                    app/src/main/res/, each a single strings.xml:
                    values-{ar,az,bg,bn,bn-rBD,bs,da,de,es,et,fa,fil,fr,gl,hi,hr,hu,in,it,iw,
                            ja,km,kn,ko,lt,lv,mr,ms,my,nl,pl,pt,pt-rBR,ro,ru,sl,sr,te,th,
                            tl,tr,uk,vi,zh-rHK,zh-rTW}
                    kept values/ (default, English), values-zh-rCN/ (Simplified Chinese), and
                    the non-language qualifier values-night/
uapi/             — none
build / CI        — none: androidResources.generateLocaleConfig = true derives the locale config
                    from the surviving resource dirs, so no localeFilters / resourceConfigurations,
                    res/xml/locales_config.xml or crowdin.yml existed to edit
```

## Residue

| Surface | Verdict | Evidence |
| :--- | :--- | :--- |
| 1 ABI command numbers | not applicable | no ioctl or supercall touched |
| 2 Feature ids | not applicable | no feature registration changed |
| 3 Strings | **hit** | only `values/` and `values-zh-rCN/` remain. `values-zh-rCN/` had **0** keys with no default, so nothing was deleted from it; the 234 warnings came from the deleted locales (78 distinct orphan keys across them). No key was removed from the default `values/` |
| 4 Manifest / gradle | **hit** | `generateLocaleConfig = true` regenerates `locales_config` from the resource dirs; no manifest locale entry, and no localeFilters/resourceConfigurations setting to change |
| 5 Breeze pages | not applicable | no screen rendered a locale |
| 6 supercall wrappers | not applicable | no JNI/kernel surface |
| 7 ksud CLI | not applicable | no subcommand |
| 8 Module parameters | not applicable | none |
| 9 Build workflows | not applicable | no CI step enumerated locales; the AGP resource task produces the config |
| 10 Seams | not applicable | no upstream file modified; only whole directories removed |

## Verified

```
the spec gates (verify-all)                          → 10 gates pass
gradlew.bat :app:clean :app:assembleDebug (Windows)  → BUILD SUCCESSFUL
  "without required default value" warnings          → 234 before, 0 after
values-zh-rCN orphan keys (no default counterpart)   → 0
```

## Sync risk

Upstream keeps adding and updating `values-*` translations, so a future sync will see commits that
touch paths now in `removed_paths`. Those must be skipped (a human decision), never restored. New
Manager strings belong only in `values/` and `values-zh-rCN/`; the manager architecture page already
states this, so a missing zh-rCN key is a bug, not a reason to bring a locale back.

## Rollback

Revert this commit; the 45 directories return from the parent commit or from upstream. The locale
config regenerates on the next build, so nothing else needs restoring.
