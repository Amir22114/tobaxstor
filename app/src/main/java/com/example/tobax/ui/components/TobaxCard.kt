package com.example.tobax.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.tobax.ui.theme.Tobax

@Composable
fun TobaxCard(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    containerColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = Tobax.colors
    val shape = RoundedCornerShape(20.dp)
    val background = containerColor ?: if (selected) c.primaryContainer else c.surface

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(2.dp, shape)
            .background(background, shape)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) c.primary else c.outline,
                shape = shape
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = content
    )
}