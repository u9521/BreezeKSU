# Overlay layers and their animation

Covers: manager/app/src/main/java/me/weishu/kernelsu/ui/component/breeze/overlay/

The window and the two backdrop seams are in [overlay](overlay.md).

## One window, stacked layers

`BreezeOverlayHost` owns the single overlay window; each `BreezeOverlay` registers a `BreezeOverlayEntry` in `BreezeOverlayHostState.entries`. A `BreezeDropdownMenuPopup` joins it too, with a transparent scrim, not a platform `Popup`.

- **Stack order is opening order (`entry.sequence`), not composition order**, so the newest modal draws on top regardless of call site.
- **Every layer paints its own backdrop; the stack is flat.** One keyed `forEachIndexed` loop, never recursion: nesting shifts a layer's position when the stack resizes, discarding its state and replaying its blur. A covered layer stays blurred.
- **Only layers below a sampling one are sampled**, via `hazeSource(zIndex = 2f + index)` above the page (`0f`) and search bar (`1f`), up to the last `samplesHost` backdrop.

## Modals stay composed until exit finishes

Both components animate their own exit. `BreezeAlertDialog` keeps its `BreezeDialogState` mounted while `isVisible` holds, driving the backdrop from `OverlayProgress.External { state.visibilityProgress }` — a continuous `0f..1f` axis that resumes an interrupted enter/exit from the current frame, unlike an `AnimatedVisibility`/`MutableTransitionState` snap — and unmounts only once it settles at `0f`. `BreezeOverlaySheet` is composed under `if (open)` and slides out on `sheetState.hide()`; callers keep it mounted while closing.

Sheets seeding `remember` from parameters (`MultiSelectBottomSheet`) stay under `if (show)`, trading the exit slide for fresh state; the caller hides `sheetState` before dropping them.

## Backdrop vs. card animation

`BreezeOverlay` drives scrim alpha and blur radius from its one 0..1 value. `Fade` starts its `Animatable` at `0f` rather than `animateFloatAsState`, so the initial enter runs instead of snapping to `1f`. Within a blurred stack `OverlayLayer` resolves `scope.scrimAlpha` once — `scrimAlphaBlurred` for the base plus `scrimAlphaStacked` (`0.12f`) per layer above — so a stack reads as pushed back.

`BreezeAlertDialog` slides 20dp and fades on the millis and easing its backdrop uses, so the two cannot drift; `BreezeOverlaySheet` delegates to M3's `BottomSheet`.

## Bottom sheets (`BreezeOverlaySheet`)

`BreezeOverlaySheet` hosts M3's `BottomSheet` inside `BreezeOverlay`, `TopCenter`-aligned so its anchors come from the full-screen overlay's constraints:

- **Height is content, never a parameter.** Give the body a scrollable `weight(1f)` child; below half a screen the partial and expanded anchors coincide.
- **The parameter shape mirrors `ModalBottomSheet`** (`sheetState`, `sheetMaxWidth`, `sheetGesturesEnabled`, `properties`, `tonalElevation = 0.dp`), `properties.shouldDismissOnClickOutside`/`shouldDismissOnBackPress` gate the dismiss gestures, and `backdrop` (default `Unspecified`) is the one addition.
- **Caller-owned `SheetState`** from `rememberBottomSheetState`; never a second one.
- **Deferred `show()`** waits for `hasExpandedState && sheetHeight > 0` plus a frame, so it cannot promote the partial anchor at height 0.
- **Layer-owned predictive back:** `backHandlerEnabled = false`; `OverlayLayer` runs `OverlayBackController` only for `isTopmost`. The sheet reads `LocalOverlayBackState`, scales the card about its bottom-edge anchor (`TransformOrigin(0.5f, windowHeight / height)`), and drops `gesturesEnabled` while `backState.isGesturing`.

### Predictive back falls to the next anchor

`onBack` (via `BreezeOverlay`) checks the anchor: an expanded sheet over a partial stop calls `releaseToIdle()` and `sheetState.partialExpand()`, so the backdrop springs back to half-open instead of dismissing; otherwise it hides and dismisses.

### The backdrop follows the finger

`SheetFraction` turns `SheetState.requireOffset()` into the 0..1 the backdrop reads, so blur and scrim track the drag; `show()`, `hide()` and anchor settling move that same offset. Travel runs through `OverlayEnterEasing`.

**Dismissal shares the timeline.** A scrim tap, back press or drag calls `sheetState.hide()` then `onDismissRequest`; the caller drops it once hidden, so the fade and slide finish first.

### The sheet consumes its own drag offset

`consumeWindowInsets(SheetWindowInsets(sheetState))` reads the sheet's top offset (0 until anchors) and consumes exactly the status-bar strip it covers: a partial sheet shows no gap, an expanded one paints under the bar. `contentWindowInsets` (default `modalWindowInsets`) pads handle and content together.

`equals` compares **values** — one that never holds means "changed every frame" — only the top edge is read.
