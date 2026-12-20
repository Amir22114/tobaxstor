package com.example.tobax.ui.account.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.tobax.domain.model.SubscriptionStatus
import com.example.tobax.ui.account.SubscriptionUi
import com.example.tobax.ui.components.ChipTone
import com.example.tobax.ui.components.TobaxCard
import com.example.tobax.ui.components.TobaxChip
import com.example.tobax.ui.components.TobaxProgressBar
import com.example.tobax.ui.theme.Tobax

@Composable
internal fun SubscriptionCard(subscription: SubscriptionUi?, isStale: Boolean) {
    val c = Tobax.colors

    TobaxCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "اشتراک من",
                style = MaterialTheme.typography.titleMedium,
                color = c.text
            )
            if (subscription != null) {
                TobaxChip(
                    text = subscriptionLabel(subscription.status),
                    tone = subscriptionTone(subscription.status)
                )
            }
        }

        if (subscription == null) {
            Text(
                text = "اشتراک فعالی ندارید.",
                style = MaterialTheme.typography.bodyMedium,
                color = c.muted
            )
        } else {
            val accent = if (subscription.status == SubscriptionStatus.Active) c.primary else c.error

            Text(
                text = subscription.planName,
                style = MaterialTheme.typography.bodyMedium,
                color = c.muted
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = subscription.remainingDays.toString(),
                    style = MaterialTheme.typography.headlineLarge,
                    color = accent
                )
                Text(
                    text = "روز باقی‌مانده",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.muted,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }
            TobaxProgressBar(progress = subscription.progress, color = accent)
            Text(
                text = "پایان اشتراک: ${subscription.endDateText}",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted
            )
            if (subscription.status == SubscriptionStatus.Expired) {
                Text(
                    text = "اشتراک شما تمام شده است. برای ادامه، اشتراک را تمدید کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.error
                )
            }
        }

        if (isStale) {
            TobaxChip(
                text = "برای اعتبارسنجی اشتراک به اینترنت وصل شوید",
                tone = ChipTone.Warning
            )
        }
    }
}

private fun subscriptionLabel(status: SubscriptionStatus) = when (status) {
    SubscriptionStatus.Active -> "فعال"
    SubscriptionStatus.Expired -> "منقضی"
    SubscriptionStatus.Cancelled -> "لغوشده"
}

private fun subscriptionTone(status: SubscriptionStatus) = when (status) {
    SubscriptionStatus.Active -> ChipTone.Success
    SubscriptionStatus.Expired -> ChipTone.Error
    SubscriptionStatus.Cancelled -> ChipTone.Warning
}