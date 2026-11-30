# Manager navigation and split scenes

Covers: manager/app/src/main/java/me/weishu/kernelsu/ui/nav/, manager/app/src/main/java/me/weishu/kernelsu/ui/animation/, manager/app/src/main/java/me/weishu/kernelsu/ui/util/SplitRatioSource.kt, manager/app/src/main/java/me/weishu/kernelsu/ui/util/SplitPaneLocals.kt, manager/app/src/main/java/me/weishu/kernelsu/ui/util/PaneSlot.kt, manager/app/src/main/java/me/weishu/kernelsu/ui/component/breeze/button/PaneBackButton.kt, manager/app/src/main/java/me/weishu/kernelsu/ui/component/breeze/button/SplitScreenRatioButton.kt

## The host drives one continuous depth axis

`BreezeNavHost` hosts Navigation3 `Scene`s on one float axis, `animatedTop`: a scene at `index` sits at depth `animatedTop - index`. `NavDepthDriver.kt` supplies the gesture: `PredictiveBackController` tracks the predictive-back axis with odd/even generation leases and an atomic grab anchor, and `animateDepthSettle` keeps the 500 ms `IosPageEasing` for a stationary step but springs an interrupted one. Complete-only back (key/three-button) skips `onBackStarted`, cancelling residual animation in the even generation before `onBack()`. A popped scene is demoted to `isRemoving` and stays composed until it exits. Only the interactive top is `RESUMED`, the rest `STARTED`; anything unsettled consumes touches. `LocalNavSceneActive` marks the active top scene; `LocalNavBackCallback` supplies back because `SceneStrategyScope(onBack)` is library-internal, so a buried nested scene never intercepts back.

## The back stack is the layout

`ui/nav/` is layer 4: it imports layers 1–3 and never `ui/screen`, `ui/webui` or the composition root. `BreezeIntentRouter` reports a zip via `onRequestInstallModule` and a WebUI link via `onOpenWebUI`; the root owns it. A new tab edits `BreezeRoute.TabRoute` alone; order, label and icon derive from the enum.

`push` appends, including a key whose class already sits on top: two profiles are two pages. `pushOrReplaceSameClass` swaps the top entry for a detail a page presents as "the open item", so the stack keeps its size. Pushing a `TabRoute` resets the stack to it.

## Panes pair by marker, not by type

`nav/PaneGroup.kt` carries one interface, `PaneRoles`: `hostGroups` names subjects a route can sit left of, `detailGroups` those it can sit right of. Adjacent entries pair when the older one's `hostGroups` intersect the newer one's `detailGroups` and their `contentKey` differ. `AppProfile` holds both — hosts `App`, details `SuperUser` — chaining all four profile pages into one run. `PaneGroup.MainHost` is a scene identity, not a subject, so every tab listing it owns the strip.

The markers ride as `NavEntry` metadata (`NavKey.paneMarkers()`, from the root's `entryProvider`) because nav3 keeps an entry's key private; the route rides under `PANE_ROUTE_KEY` so a tab switch shows despite one shared content key.

## One strip, three channels

`BreezeListDetailScene` lays the trailing run along a horizontal strip under a moving cursor: page `i` sits at offset `i - cursor`, offset 0 is the start column and 1 the end, and only `[-1, 2]` shows a pixel. Pushing is `cursor + 1`; nothing leaves the composition, so drilling deeper runs no transition.

Three `Animatable`s drive it: `cursor` (start-column page), `seam` (how far the columns open — full width until a second page exists) and `cover` (a replaced end page sliding in from the right). A tab switch bumps `snapVersion`, snapping all three in one frame. `PredictiveBackController` snaps `cursor` (three or more pages) or `seam` (two) to the finger and calls `onBack()` before release; an identity change aborts a gesture still scrubbing the strip.

Each `contentKey` composes **exactly once** — `SaveableStateHolder` throws on a duplicate — and `previousEntries` is the stack minus its top, how nav3 derives the back step.

## Position is the only thing a page may ask

`LocalPaneSlot` publishes `Start` or `End`; `null` means full screen. It flips once as the cursor crosses halfway, so a travelling page keeps its chrome. `PaneBackButton` renders only outside `End`, where the pushed entry covers it.

## The ratio belongs to the caller

`SplitRatioSource.ratioFor(startKey, endKey)` returns a `MutableFloatState`; `BreezeApp` provides one source above `BreezeNavHost`, and the scene reads it per pair **inside** `content`, never into its identity — otherwise the host rebuilds the scene instead of resizing the columns. One shared state means one width; one per pair keeps each own. `SplitScreenRatioButton` writes to `LocalSplitRatio`, rendering only in `End`.
