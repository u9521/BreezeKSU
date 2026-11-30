package me.weishu.kernelsu.ui.component.breeze.menu

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.ExposedDropdownMenuBoxScope
import androidx.compose.material3.MenuDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import me.weishu.kernelsu.ui.util.PopupFeedBack

/**
 * Exposed-dropdown content hosted on the Breeze overlay rather than a platform Compose `Popup`.
 *
 * [exposedDropdownSize] keeps anchor-width and max-height sizing, while the shared overlay stack
 * keeps predictive-back dispatch on the host dialog window. [DropdownMenuGroup] applies `modifier`
 * to its inner `Column`, so the scroll goes there and the rounded `Surface` stays fixed.
 */
@Composable
fun ExposedDropdownMenuBoxScope.BreezeExposedDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (expanded) PopupFeedBack()

    BreezeDropdownMenuPopup(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier.exposedDropdownSize(),
    ) {
        DropdownMenuGroup(
            shapes = MenuDefaults.groupShape(index = 0, count = 1),
            modifier = Modifier.verticalScroll(rememberScrollState()),
        ) {
            content()
        }
    }
}
