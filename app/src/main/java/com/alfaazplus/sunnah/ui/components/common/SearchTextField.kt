package com.alfaazplus.sunnah.ui.components.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alfaazplus.sunnah.R
import com.alfaazplus.sunnah.ui.theme.LocalMarkazColors
import com.alfaazplus.sunnah.ui.theme.MarkazMetrics
import com.alfaazplus.sunnah.ui.theme.MarkazShapes

@Composable
fun SearchTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = stringResource(R.string.search_hint),
    enabled: Boolean = true,
    singleLine: Boolean = true,
    shape: Shape = MarkazShapes.small,
    minHeight: Dp = MarkazMetrics.inputHeight,
    leadingIcon: @Composable (() -> Unit)? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    onClearClick: (() -> Unit)? = null,
    isError: Boolean = false,
    errorMessage: String? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val colors = LocalMarkazColors.current
    val borderColor = when {
        isError -> colorScheme.error
        isFocused -> colorScheme.primary
        else -> colorScheme.outlineVariant
    }

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = singleLine,
        interactionSource = interactionSource,
        textStyle = typography.bodyMedium.copy(
            color = colorScheme.onSurface,
            lineHeight = 20.sp,
        ),
        cursorBrush = SolidColor(colorScheme.primary),
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = ImeAction.Search,
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight),
        decorationBox = { innerTextField ->
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .border(width = 1.dp, color = borderColor, shape = shape)
                        .background(
                            when {
                                !enabled -> colors.disabledBg
                                isError -> colors.dangerSoft
                                else -> colorScheme.surface
                            }
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (leadingIcon != null) {
                        leadingIcon()
                        Spacer(Modifier.width(8.dp))
                    }

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = typography.bodyMedium.copy(
                                    color = colorScheme.onSurfaceVariant,
                                    lineHeight = 20.sp,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        innerTextField()
                    }

                    if (value.isNotEmpty()) {
                        Spacer(Modifier.width(8.dp))

                        IconButton(
                            onClick = { onClearClick?.invoke() ?: onValueChange("") },
                            modifier = Modifier.size(20.dp),
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_x),
                                contentDescription = stringResource(R.string.clear),
                                tint = colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (isError && errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.error,
                        modifier = Modifier.padding(start = 12.dp, top = 4.dp),
                    )
                }
            }
        },
    )
}
