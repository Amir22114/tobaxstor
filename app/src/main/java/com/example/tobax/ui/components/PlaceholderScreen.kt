package com.example.tobax.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.tobax.ui.components.TobaxTopBar
import com.example.tobax.ui.theme.Tobax

/** صفحه‌ی موقت برای بخش‌هایی که در مراحل بعد ساخته می‌شوند. */
@Composable
fun PlaceholderScreen(title: String) {
    val c = Tobax.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .statusBarsPadding()
            .padding(14.dp)
    ) {
        TobaxTopBar(title = title)
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "این بخش در مراحل بعد ساخته می‌شود.",
                style = MaterialTheme.typography.bodyMedium,
                color = c.muted
            )
        }
    }
}