package com.example.tobax.ui.sales.pos.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.domain.model.CartItem
import com.example.tobax.ui.theme.Tobax

@Composable
internal fun CartLine(
    item: CartItem,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit,
    onQuantityClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = Tobax.colors
    val shape = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(c.surface, shape)
            .border(1.dp, c.outline, shape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.product.name,
                style = MaterialTheme.typography.labelLarge,
                color = c.text,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = FormatUtils.formatAmount(item.lineTotal),
                style = MaterialTheme.typography.labelLarge,
                color = c.primary
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${FormatUtils.formatAmount(item.product.salePrice)} تومان",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted
            )
            QuantityStepper(
                quantity = item.quantity,
                onIncrease = onIncrease,
                onDecrease = onDecrease,
                onQuantityClick = onQuantityClick
            )
        }
    }
}

@Composable
private fun QuantityStepper(
    quantity: Int,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit,
    onQuantityClick: () -> Unit
) {
    val c = Tobax.colors

    Row(verticalAlignment = Alignment.CenterVertically) {
        StepperButton(onClick = onDecrease) {
            // با تعداد ۱، دکمه‌ی کم کردن، کالا را از سبد حذف می‌کند
            Icon(
                imageVector = if (quantity <= 1) Icons.Outlined.Delete else Icons.Outlined.Remove,
                contentDescription = if (quantity <= 1) "حذف" else "کم کردن",
                tint = if (quantity <= 1) c.error else c.text,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = quantity.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = c.text,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .widthIn(min = 40.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onQuantityClick)
                .padding(vertical = 6.dp)
        )
        StepperButton(onClick = onIncrease) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = "اضافه کردن",
                tint = c.text,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun StepperButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(40.dp)
            .background(Tobax.colors.surfaceVariant, CircleShape)
    ) {
        content()
    }
}