package com.example.expensetracker.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Compact outlined input without the empty floating-label space. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompactTextField(value: String, onValueChange: (String) -> Unit, label: String,
    modifier: Modifier = Modifier, enabled: Boolean = true, singleLine: Boolean = true,
    minLines: Int = 1, maxLines: Int = if(singleLine) 1 else 4,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default, trailingIcon: @Composable (() -> Unit)? = null) {
    val interaction = remember { MutableInteractionSource() }
    BasicTextField(value = value, onValueChange = onValueChange, enabled = enabled,
        singleLine = singleLine, minLines = minLines, maxLines = maxLines, keyboardOptions = keyboardOptions,
        interactionSource = interaction, cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface, lineHeight = 20.sp),
        modifier = modifier.fillMaxWidth().heightIn(min = if(singleLine) 48.dp else 64.dp)
            .semantics { contentDescription = label },
        decorationBox = { input ->
            OutlinedTextFieldDefaults.DecorationBox(value = value, innerTextField = input, enabled = enabled,
                singleLine = singleLine, visualTransformation = VisualTransformation.None, interactionSource = interaction,
                placeholder = { Text(label, style = MaterialTheme.typography.bodyLarge) }, trailingIcon = trailingIcon,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp))
        })
}
