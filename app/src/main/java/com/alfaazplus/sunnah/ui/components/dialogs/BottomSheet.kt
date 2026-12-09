package com.alfaazplus.sunnah.ui.components.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.alfaazplus.sunnah.ui.theme.LocalMarkazColors
import com.alfaazplus.sunnah.ui.theme.MarkazRadius

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomSheet(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    icon: Int? = null,
    title: String? = null,
    titleStyle: TextStyle? = null,
    headerArrangement: Arrangement.Horizontal = Arrangement.Center,
    dragHandle: @Composable (() -> Unit)? = { BottomSheetDefaults.DragHandle() },
    dismissOnBackPress: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(true)
    val colors = LocalMarkazColors.current
    if (!isOpen) return

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colorScheme.surface,
        contentColor = colorScheme.onSurface,
        shape = RoundedCornerShape(
            topStart = MarkazRadius.lg,
            topEnd = MarkazRadius.lg,
        ),
        scrimColor = colorScheme.scrim.copy(alpha = 0.5f),
        dragHandle = dragHandle,
        properties = ModalBottomSheetProperties(
            shouldDismissOnBackPress = dismissOnBackPress,
        ),
    ) {
        if (icon != null || title != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp, start = 16.dp, end = 16.dp),
                horizontalArrangement = headerArrangement,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (icon != null) {
                    Icon(
                        painter = painterResource(id = icon),
                        contentDescription = title,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                }
                if (title != null) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.merge(titleStyle),
                    )
                }
            }
        }
        content()
    }
}
