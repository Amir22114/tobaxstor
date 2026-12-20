package com.example.tobax.ui.notification

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.tobax.core.notification.AppNotification
import com.example.tobax.core.notification.NotificationSection
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.ui.home.IconBox
import com.example.tobax.ui.home.TextMain
import com.example.tobax.ui.home.TextMuted

@Composable
fun NotificationPopup(
    notifications: List<AppNotification>,
    onDismiss: () -> Unit,
    onItemClick: (AppNotification) -> Unit = {},
    onSeeAll: (() -> Unit)? = null
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        // تیرگی پشت پنجره کم می‌شود تا محتوای تار شده دیده شود
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { window?.setDimAmount(0.25f) }

        val visible = remember { MutableTransitionState(false).apply { targetState = true } }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            // لمس بیرون از پنل، پاپ‌آپ را می‌بندد
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(start = 14.dp, end = 14.dp, top = 68.dp, bottom = 14.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                AnimatedVisibility(
                    visibleState = visible,
                    // باز شدن از سمت دکمه زنگ (بالا، چپ)
                    enter = fadeIn() + scaleIn(
                        initialScale = 0.85f,
                        transformOrigin = TransformOrigin(0.08f, 0f)
                    )
                ) {
                    GlassPanel(notifications, onDismiss, onItemClick, onSeeAll)
                }
            }
        }
    }
}

@Composable
private fun GlassPanel(
    notifications: List<AppNotification>,
    onDismiss: () -> Unit,
    onItemClick: (AppNotification) -> Unit,
    onSeeAll: (() -> Unit)?
) {
    val dark = isSystemInDarkTheme()
    val shape = RoundedCornerShape(28.dp)

    // اندروید ۱۲ به بالا تاری دارد؛ در نسخه‌های قدیمی‌تر پنل مات‌تر می‌شود تا متن خوانا بماند
    val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val base = if (dark) Color(0xFF17262D) else Color.White
    val topAlpha = if (canBlur) 0.82f else 0.97f
    val bottomAlpha = if (canBlur) 0.62f else 0.95f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(base.copy(alpha = topAlpha), base.copy(alpha = bottomAlpha))
                )
            )
            // لبه براق شیشه
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (dark) 0.35f else 0.95f),
                        Color.White.copy(alpha = 0.08f),
                        Color(0xFF2DC4B6).copy(alpha = 0.45f)
                    )
                ),
                shape
            )
            // لمس داخل پنل نباید آن را ببندد
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("اعلان‌ها", color = TextMain, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                if (notifications.isNotEmpty()) {
                    val count = FormatUtils.toPersianDigits(notifications.count { !it.isRead }.toString())
                    Text("$count اعلان خوانده‌نشده", color = TextMuted, fontSize = 11.sp)
                }
            }
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(TextMain.copy(alpha = 0.07f))
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Close, "بستن", tint = TextMain, modifier = Modifier.size(20.dp))
            }
        }

        HorizontalDivider(Modifier.padding(vertical = 12.dp), color = TextMuted.copy(alpha = 0.2f))

        if (notifications.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Outlined.NotificationsNone,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(40.dp)
                )
                Text("اعلان جدیدی ندارید", color = TextMuted, fontSize = 13.sp)
            }
        } else {
            LazyColumn(Modifier.heightIn(max = 360.dp)) {
                items(notifications, key = { it.id }) { item ->
                    NotificationRow(item) {
                        onDismiss()
                        onItemClick(item)
                    }
                }
            }
        }

        if (onSeeAll != null) {
            Text(
                "مشاهده همه اعلان‌ها",
                color = TextMain,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 8.dp)
                    .clip(CircleShape)
                    .clickable {
                        onDismiss()
                        onSeeAll()
                    }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

// آیکن و رنگ هر بخش
private fun styleOf(section: NotificationSection): Pair<ImageVector, Color> = when (section) {
    NotificationSection.INVENTORY -> Icons.Outlined.Inventory2 to Color(0xFFE09A2B)
    NotificationSection.CHEQUES -> Icons.Outlined.Event to Color(0xFFE06A4A)
    NotificationSection.INSTALLMENTS -> Icons.Outlined.DateRange to Color(0xFF8B6FE0)
    NotificationSection.PEOPLE -> Icons.Outlined.People to Color(0xFF3C8DE0)
    NotificationSection.SALES -> Icons.Outlined.ShoppingCart to Color(0xFF27AE6A)
    NotificationSection.SYSTEM -> Icons.Outlined.Info to Color(0xFF1FA99C)
}

@Composable
internal fun NotificationRow(item: AppNotification, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val (icon, tint) = styleOf(item.section)
    val strength = if (item.isRead) 0.35f else 1f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(shape)
            .background(tint.copy(alpha = 0.10f * strength))
            .border(1.dp, tint.copy(alpha = 0.28f * strength), shape)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBox(icon, tint, 40)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(item.title, color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(item.message, color = TextMuted, fontSize = 11.sp)
        }
        if (!item.isRead) {
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(8.dp).clip(CircleShape).background(tint))
        }
    }
}