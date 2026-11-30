package me.weishu.kernelsu.ui.component.breeze.bar

import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/** Composable slots for a single tab in [ExpressiveTabRow]. */
data class TabSpec(
    val text: @Composable () -> Unit,
    val icon: (@Composable () -> Unit)? = null,
)

/**
 * [PrimaryTabRow] with a top-rounded press overlay (replacing [Tab]'s circular ripple) and a
 * stretchy content-width underline whose leading edge advances first, trailing edge contracts,
 * and leading edge recoils on close.
 */
@Composable
fun ExpressiveTabRow(
    selectedTabIndex: Int,
    tabs: List<TabSpec>,
    onTabClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    contentColor: Color = MaterialTheme.colorScheme.primary,
    divider: @Composable () -> Unit = @Composable { HorizontalDivider() },
) {
    val safeIndex = selectedTabIndex.coerceIn(0, (tabs.size - 1).coerceAtLeast(0))
    PrimaryTabRow(
        selectedTabIndex = safeIndex,
        modifier = modifier,
        containerColor = containerColor,
        contentColor = contentColor,
        divider = divider,
    ) {
        tabs.forEachIndexed { index, tab ->
            val selected = safeIndex == index
            TabBreeze(
                selected = selected,
                onClick = { onTabClick(index) },
                text = tab.text,
                icon = tab.icon,
            )
        }
    }
}
