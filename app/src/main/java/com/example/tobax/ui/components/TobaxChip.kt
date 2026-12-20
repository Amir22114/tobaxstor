package com.example.tobax.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.tobax.ui.theme.Tobax

enum class ChipTone { Success, Error, Warning, Info, Neutral }

@Composable
fun TobaxChip(
    text: String,
    tone: ChipTone,
    modifier: Modifier = Modifier
) {
    val c = Tobax.colors
    val (background, foreground) = when (tone) {
        ChipTone.Success -> c.successContainer to c.success
        ChipTone.Error -> c.errorContainer to c.error
        ChipTone.Warning -> c.warningContainer to c.warning
        ChipTone.Info -> c.infoContainer to c.info
        ChipTone.Neutral -> c.surfaceVariant to c.muted
    }

    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
        color = foreground,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .padding(horizontal = 10.dp, vertical = 3.dp)
    )
}