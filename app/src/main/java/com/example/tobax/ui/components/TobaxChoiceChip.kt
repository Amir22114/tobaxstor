package com.example.tobax.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tobax.ui.theme.Tobax

/** چیپ قابل‌لمس (حداقل ارتفاع ۴۰dp)؛ حالت انتخاب‌شده با tone مشخص می‌شود. */
@Composable
fun TobaxChoiceChip(
    text: String,
    tone: ChipTone,
    onClick: (() -> Unit)?,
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

    Box(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(20.dp))
            .then(
                if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick)
                else Modifier
            )
            .background(background)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            ),
            color = foreground
        )
    }
}