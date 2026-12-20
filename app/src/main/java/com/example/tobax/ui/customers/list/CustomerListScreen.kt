package com.example.tobax.ui.customers.list

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.core.util.RelativeDateUtils
import com.example.tobax.domain.model.CustomerSummary
import com.example.tobax.ui.components.TobaxListItem
import com.example.tobax.ui.components.TobaxSearchField
import com.example.tobax.ui.theme.Tobax
import kotlinx.coroutines.launch

@Composable
fun CustomerListScreen(
    onAddCustomer: () -> Unit,
    onOpenCustomer: (customerId: String) -> Unit,
    viewModel: CustomerListViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    CustomerListContent(
        state = state,
        onQueryChange = viewModel::onQueryChange,
        onAddCustomer = onAddCustomer,
        onOpenCustomer = onOpenCustomer
    )
}

@Composable
private fun CustomerListContent(
    state: CustomerListUiState,
    onQueryChange: (String) -> Unit,
    onAddCustomer: () -> Unit,
    onOpenCustomer: (String) -> Unit
) {
    val c = Tobax.colors
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val closeDrawer: () -> Unit = { scope.launch { drawerState.close() } }

    // صفحه پشت منوی شیشه‌ای تار می‌شود (اندروید ۱۲ به بالا)
    val blur by animateDpAsState(
        targetValue = if (drawerState.targetValue == DrawerValue.Open) 16.dp else 0.dp,
        label = "drawerBlur"
    )

    // در چیدمان راست‌به‌چپ، منو از سمت راست باز می‌شود
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            scrimColor = Color.Black.copy(alpha = 0.28f),
            drawerContent = {
                ModalDrawerSheet(
                    drawerContainerColor = Color.Transparent,
                    drawerTonalElevation = 0.dp,
                    modifier = Modifier.width(300.dp)
                ) {
                    GlassDrawer(
                        customerCount = state.customers.size,
                        hasQuery = state.query.isNotBlank(),
                        onAddCustomer = {
                            closeDrawer()
                            onAddCustomer()
                        },
                        onClearSearch = {
                            closeDrawer()
                            onQueryChange("")
                        }
                    )
                }
            }
        ) {
            // دکمه برگشت گوشی اول منو را می‌بندد
            BackHandler(enabled = drawerState.isOpen) { closeDrawer() }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .blur(blur)
                    .background(c.background)
                    .statusBarsPadding()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // اولین عنصر سمت راست و آخرین عنصر سمت چپ قرار می‌گیرد
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeaderButton(
                        icon = Icons.Outlined.Menu,
                        description = "منو",
                        tint = c.text,
                        onClick = { scope.launch { drawerState.open() } }
                    )
                    Text(
                        text = "مشتریان",
                        color = c.text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    HeaderButton(
                        icon = Icons.Outlined.PersonAdd,
                        description = "افزودن مشتری",
                        tint = c.primary,
                        onClick = onAddCustomer
                    )
                }

                TobaxSearchField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    placeholder = "جستجوی نام یا شماره موبایل"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        state.isLoading -> Unit
                        state.customers.isEmpty() -> {
                            Text(
                                text = if (state.query.isBlank()) {
                                    "هنوز مشتری‌ای ثبت نشده است."
                                } else {
                                    "مشتری‌ای با این مشخصات پیدا نشد."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.muted
                            )
                        }
                        else -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(items = state.customers, key = { it.customer.id }) { summary ->
                                    TobaxListItem(
                                        title = summary.customer.name,
                                        subtitle = subtitleOf(summary),
                                        onClick = { onOpenCustomer(summary.customer.id) },
                                        trailing = {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                                contentDescription = null,
                                                tint = c.muted
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ---------- سربرگ ---------- */

@Composable
private fun HeaderButton(
    icon: ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit
) {
    val c = Tobax.colors
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .size(48.dp)
            .shadow(4.dp, shape)
            .clip(shape)
            .background(c.surface)
            .border(1.dp, c.outline.copy(alpha = 0.6f), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(22.dp))
    }
}

/* ---------- منوی شیشه‌ای ---------- */

@Composable
private fun GlassDrawer(
    customerCount: Int,
    hasQuery: Boolean,
    onAddCustomer: () -> Unit,
    onClearSearch: () -> Unit
) {
    val c = Tobax.colors
    val dark = c.background.luminance() < 0.5f
    val shape = RoundedCornerShape(28.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(c.surface.copy(alpha = 0.90f), c.surface.copy(alpha = 0.68f))
                )
            )
            // هاله رنگی ملایم بالای پنل
            .background(
                Brush.verticalGradient(
                    0f to c.primary.copy(alpha = 0.18f),
                    0.4f to Color.Transparent
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (dark) 0.30f else 0.95f),
                        Color.White.copy(alpha = 0.06f),
                        c.primary.copy(alpha = 0.40f)
                    )
                ),
                shape
            )
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(c.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.Group,
                    contentDescription = null,
                    tint = c.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("مشتریان", color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    "${FormatUtils.toPersianDigits(customerCount.toString())} مشتری",
                    color = c.muted,
                    fontSize = 12.sp
                )
            }
        }

        HorizontalDivider(Modifier.padding(vertical = 14.dp), color = c.muted.copy(alpha = 0.18f))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DrawerRow(Icons.Outlined.PersonAdd, "افزودن مشتری", c.primary, onClick = onAddCustomer)
            if (hasQuery) {
                DrawerRow(Icons.Outlined.Close, "پاک کردن جستجو", c.text, onClick = onClearSearch)
            }
        }
    }
}

@Composable
private fun DrawerRow(
    icon: ImageVector,
    title: String,
    tint: Color,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    val c = Tobax.colors
    val shape = RoundedCornerShape(16.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) c.primary.copy(alpha = 0.14f) else Color.Transparent)
            .border(1.dp, if (selected) c.primary.copy(alpha = 0.30f) else Color.Transparent, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            title,
            color = tint,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
    }
}

private fun subtitleOf(summary: CustomerSummary): String {
    val lastPurchase = summary.lastPurchaseAtMillis
        ?.let { "آخرین خرید: ${RelativeDateUtils.dayLabel(it)}" }
        ?: "هنوز خریدی ثبت نشده"
    return summary.customer.phone?.let { "$it · $lastPurchase" } ?: lastPurchase
}