package com.alfaazplus.sunnah.ui.components.common

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.alfaazplus.sunnah.ui.theme.LocalMarkazColors

@Composable
fun TextInput(
    modifier: Modifier = Modifier,
    value: String,
    onValueChange: (String) -> Unit,
    label: String? = null,
    placeholder: String? = null,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    bgColor: Color = MaterialTheme.colorScheme.surface,
    enabled: Boolean = true,
    isError: Boolean = false,
    errorMessage: String? = null,
    singleLine: Boolean = minLines == 1 && maxLines == 1,
) {
    val colors = LocalMarkazColors.current
    OutlinedTextField(
        modifier = modifier.fillMaxWidth(),
        value = value,
        onValueChange = onValueChange,
        maxLines = maxLines,
        minLines = minLines,
        singleLine = singleLine,
        isError = isError,
        label = if (label != null) {
            { Text(text = label) }
        } else null,
        placeholder = if (placeholder != null) {
            { Text(text = placeholder) }
        } else null,
        supportingText = if (isError && errorMessage != null) {
            {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            }
        } else null,
        shape = MaterialTheme.shapes.small,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = bgColor,
            unfocusedContainerColor = bgColor,
            disabledContainerColor = colors.disabledBg,
            errorContainerColor = colors.dangerSoft,
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            disabledTextColor = colors.disabledInk,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledLabelColor = colors.disabledInk,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            disabledBorderColor = colors.line,
            errorBorderColor = colors.danger,
            errorLabelColor = colors.danger,
            errorSupportingTextColor = colors.danger,
            cursorColor = MaterialTheme.colorScheme.primary,
        ),
        enabled = enabled,
    )
}
