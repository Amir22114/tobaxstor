package com.example.tobax.ui.account.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.tobax.ui.theme.Tobax

@Composable
internal fun AccountErrorBanner(message: String, showsCachedData: Boolean) {
    val c = Tobax.colors

    Text(
        text = if (showsCachedData) "$message آخرین اطلاعات ذخیره‌شده نمایش داده می‌شود." else message,
        style = MaterialTheme.typography.bodySmall,
        color = c.error,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(c.errorContainer)
            .padding(12.dp)
    )
}