# Manager modal overlays

Covers: manager/app/src/main/java/me/weishu/kernelsu/ui/component/breeze/overlay/, manager/app/src/main/java/me/weishu/kernelsu/ui/util/HazeExt.kt

How layers stack and how their cards and scrims animate is in [overlay-stack](overlay-stack.md).

## A modal overlay owns a full-screen window

`BreezeOverlay` is the only window modals are built in; these keep it full-screen:

- **Content root is `fillMaxSize()`**: a `WRAP_CONTENT` root makes `DialogLayout.internalOnMeasure` escalate it, so any height change is a `WindowManager` relayout.
- **`dismissOnClickOutside` stays off**: every touch over a full-screen window is inside the child's rect, so outside taps use the Compose scrim (`scrimAlpha = 0f` disables dimming).
- **Never animate height from the window, and call `setWindowAnimations(0)`**: fixed-window changes are free, content-sized ones cost an IPC per frame, and the theme would scale the backdrop.
- **Keep the scrim composed for the layer's whole life** — it carries the outside-tap handler and accessibility barrier.
- **Dimming falls back for a non-sampling backdrop**: `samplesHost = true` uses `scrimAlphaBlurred` (`0f`), otherwise `scrimAlpha` (`0.6` dialogs, `0.32` sheets).

A transparent layer such as `BreezeDropdownMenuPopup` passes `surfaceColor = Unspecified`, joining the shared stack without flipping system-bar icons.

## Predictive back is a controller, not a `BackHandler`

Only the topmost layer handles back, through `OverlayBackController`, not a `BackHandler`. `BreezeOverlay(onBack = …)` overrides dismissal (defaulting to `onDismissRequest`); `OverlayLayer` enables it only for `isTopmost && onBack != null`, so back pops top-down by stack order. The controller follows the predictive-back axis with odd/even leases, snapping `progress` to the finger and springing back on cancel; a committed drag plays its exit then calls `onBack()`. Complete-only back (key/three-button) skips `onBackStarted`, cancelling residual animation in the even generation before `onBack()`. Content reads `LocalOverlayBackState`'s `progress` and `swipeEdge` in `graphicsLayer`, invalidating draw only.

## Where progress comes from (`OverlayProgress`)

Blur radius, scrim opacity and the stacked dim all read one 0..1 value. `Fade(visible, …)` animates a private `Animatable` and is the default; `External { value() }` forwards a caller value once per frame, how `BreezeOverlaySheet` ties the backdrop to its drag. An `External` source must be safe before it has a position and stay in `0f..1f`. The easing pair and 220/150 ms live in `OverlayProgress.kt`, shared with `BreezeAlertDialog`'s card.

## What is painted behind the card (`OverlayBackdrop`)

One slot, not flags: `Backdrop(scope, content)` receives progress, `hazeState`, the resolved scrim alpha, `isTopmost` and the outside-tap callback. `Blur` is host blur with a dialog's scrim, `sheetBlur()` a sheet's, `Scrim` an opaque scrim that records nothing.

**`samplesHost` is both the declaration and the switch**, so a backdrop that never samples the host records nothing. `OverlayLayer` resolves the stacked dim into `scope.scrimAlpha`, so a backdrop honours it, not recomputes it.

**Both components default `backdrop` to `OverlayBackdrop.Unspecified`, following the host.** A resolved default outranks it: "blur off" would mean "dialog sharp, sheet blurred".

## Backdrop blur is self-contained

`BreezeOverlayHost` registers the page below with `hazeSource(state.hazeState, zIndex = 0f)` **only while some visible layer's backdrop samples it**, so a closed overlay or a stack of sharp layers costs no offscreen capture. It also paints `background(colorScheme.background)`, or unpainted regions stay sharp.

**The host decides blur, not `LocalEnableBlur`.** Overlay components never read that setting: `BreezeOverlayHost(backdrop = …)` is the stack-wide default (`BreezeShell` maps `settings.enableBlur` onto `Blur` or `Scrim`), and a layer's own `backdrop` overrides it; `LocalEnableBlur` gates only bars and buttons. Each entry's `backdrop` is snapshot-backed, so a live switch invalidates the capture mid-composition.

A surface below the overlay window, such as the expanded `SearchAppBarBreeze`, calls `Modifier.overlayBackdrop(zIndex = 1f)` so an overlay opened from it blurs the bar, not the page.

## Haze 2.x

Blur goes through `hazeBlur(input = HazeInput.Sources(state), style = …)`; the 1.x `hazeEffect`/`hazeChild` pair is gone. `HazeBlurStyle { }` takes a **non-`@Composable`** lambda, so read theme colours before entering (`topBarHazeStyle` does). `OverlayBlur` keeps Haze's input scale and noise beside the radius for one grain.
