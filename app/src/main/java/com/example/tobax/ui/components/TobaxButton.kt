package com.example.tobax.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.tobax.ui.theme.Tobax

enum class TobaxButtonStyle { Primary, Outline, Danger }

@Composable
fun TobaxButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: TobaxButtonStyle = TobaxButtonStyle.Primary,
    enabled: Boolean = true,
    loading: Boolean = false
) {
    val c = Tobax.colors
    val containerColor = when (style) {
        TobaxButtonStyle.Primary -> c.primaryButton
        else -> c.surfaceVariant
    }
    val contentColor = when (style) {
        TobaxButtonStyle.Primary -> c.onPrimaryButton
        TobaxButtonStyle.Outline -> c.primary
        TobaxButtonStyle.Danger -> c.error
    }
    val border = when (style) {
        TobaxButtonStyle.Primary -> null
        TobaxButtonStyle.Outline -> BorderStroke(1.5.dp, c.primary)
        TobaxButtonStyle.Danger -> BorderStroke(1.5.dp, c.error)
    }

    Button(
        onClick = { if (!loading) onClick() },
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = c.outline,
            disabledContentColor = c.muted
        ),
        border = border
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                strokeWidth = 2.5.dp,
                color = contentColor
            )
        } else {
            Text(text = text, style = MaterialTheme.typography.labelLarge)
        }
    }
}