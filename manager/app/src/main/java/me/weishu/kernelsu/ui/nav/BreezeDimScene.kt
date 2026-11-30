package me.weishu.kernelsu.ui.nav

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope

// Strengths calibrated against Flutter's Cupertino page transition. That reference marks its own
// values "eyeballed" and they read as barely visible on a device, so these are nudged up; geometry,
// curves and proportions are kept.

/** How far the page underneath the top one is dimmed at full travel. Flutter: 0.094. */
internal const val PAGE_DIM_ALPHA = 0.12f

/** Peak alpha of the top page's leading-edge shadow. Flutter: 0.016. */
internal const val PAGE_SHADOW_ALPHA = 0.05f

/** How far that shadow bleeds onto the page underneath, as a fraction of the width. */
internal const val PAGE_SHADOW_WIDTH_FRACTION = 0.05f

/** Dims a covered page in proportion to how far the top page has slid over it. */
internal fun DrawScope.drawCoveredPageDim(
    scrimColor: Color,
    coveredFraction: Float,
) {
    val alpha = coveredFraction.coerceIn(0f, 1f) * PAGE_DIM_ALPHA
    if (alpha > 0f) {
        drawRect(
            color = scrimColor,
            alpha = alpha,
            topLeft = Offset.Zero,
            size = Size(size.width, size.height),
        )
    }
}

/**
 * Draws the leading-edge shadow at `x < 0` of an entering or exiting page so the gradient falls
 * onto the covered page underneath.
 */
internal fun DrawScope.drawPageLeadingShadow(
    scrimColor: Color,
    strength: Float,
) {
    val alpha = strength.coerceIn(0f, 1f) * PAGE_SHADOW_ALPHA
    if (alpha <= 0f) return
    val shadowWidth = size.width * PAGE_SHADOW_WIDTH_FRACTION
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, scrimColor.copy(alpha = alpha)),
            startX = -shadowWidth,
            endX = 0f,
        ),
        topLeft = Offset(-shadowWidth, 0f),
        size = Size(shadowWidth, size.height),
    )
}
