package com.example.tobax.ui.sales.pos.components

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.ui.components.TobaxTextField

@Composable
internal fun QuantityDialog(
    productName: String,
    initialQuantity: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(initialQuantity.toString()) }
    val confirm = { onConfirm(text.toIntOrNull() ?: 0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = productName, style = MaterialTheme.typography.titleMedium) },
        text = {
            TobaxTextField(
                value = text,
                onValueChange = { text = FormatUtils.digitsOnly(it, 4) },
                label = "تعداد (۰ یعنی حذف از سبد)",
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { confirm() })
            )
        },
        confirmButton = { TextButton(onClick = confirm) { Text("تأیید") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}