package com.example.tobax.ui.account.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.tobax.domain.model.SubUser
import com.example.tobax.domain.model.SubUserStatus
import com.example.tobax.ui.components.ChipTone
import com.example.tobax.ui.components.TobaxCard
import com.example.tobax.ui.components.TobaxChip
import com.example.tobax.ui.components.TobaxListItem
import com.example.tobax.ui.theme.Tobax

@Composable
internal fun SubUsersSection(subUsers: List<SubUser>) {
    val c = Tobax.colors

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "اشتراک‌های زیرمجموعه",
                style = MaterialTheme.typography.titleMedium,
                color = c.text
            )
            TobaxChip(text = "${subUsers.size} نفر", tone = ChipTone.Neutral)
        }

        if (subUsers.isEmpty()) {
            TobaxCard {
                Text(
                    text = "هنوز کاربر زیرمجموعه‌ای اضافه نشده است.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted
                )
            }
        } else {
            subUsers.forEach { user ->
                TobaxListItem(
                    title = user.name,
                    subtitle = "${user.roleTitle} · ${user.phone}",
                    trailing = {
                        TobaxChip(
                            text = subUserLabel(user.status),
                            tone = subUserTone(user.status)
                        )
                    }
                )
            }
        }
    }
}

private fun subUserLabel(status: SubUserStatus) = when (status) {
    SubUserStatus.Active -> "فعال"
    SubUserStatus.Invited -> "دعوت‌شده"
    SubUserStatus.Suspended -> "مسدود"
}

private fun subUserTone(status: SubUserStatus) = when (status) {
    SubUserStatus.Active -> ChipTone.Success
    SubUserStatus.Invited -> ChipTone.Info
    SubUserStatus.Suspended -> ChipTone.Error
}