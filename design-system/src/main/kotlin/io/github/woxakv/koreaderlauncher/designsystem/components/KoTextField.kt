package io.github.woxakv.koreaderlauncher.designsystem.components

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.VisualTransformation

/**
 * A single outlined text field: 8dp corners, a 1dp gray outline that becomes 2dp ink on
 * focus (the Accent never colours an outline). [supportingText] carries hints and error messages in
 * words, since an error is never shown by colour alone.
 */
@Composable
fun KoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    supportingText: String? = null,
    isError: Boolean = false,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    val scheme = MaterialTheme.colorScheme
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        singleLine = singleLine,
        isError = isError,
        shape = MaterialTheme.shapes.medium,
        textStyle = MaterialTheme.typography.bodyLarge,
        label = label?.let { { Text(it) } },
        placeholder = placeholder?.let { { Text(it) } },
        supportingText = supportingText?.let { { Text(it, style = MaterialTheme.typography.bodyMedium) } },
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = scheme.onSurface,
            unfocusedBorderColor = scheme.outline,
            errorBorderColor = scheme.onSurface,
            disabledBorderColor = scheme.outlineVariant,
            cursorColor = scheme.onSurface,
            errorCursorColor = scheme.onSurface,
            focusedTextColor = scheme.onSurface,
            unfocusedTextColor = scheme.onSurface,
            errorTextColor = scheme.onSurface,
            focusedLabelColor = scheme.onSurfaceVariant,
            unfocusedLabelColor = scheme.onSurfaceVariant,
            errorLabelColor = scheme.onSurfaceVariant,
            focusedSupportingTextColor = scheme.onSurfaceVariant,
            unfocusedSupportingTextColor = scheme.onSurfaceVariant,
            errorSupportingTextColor = scheme.onSurface,
            focusedPlaceholderColor = scheme.onSurfaceVariant,
            unfocusedPlaceholderColor = scheme.onSurfaceVariant,
        ),
    )
}
