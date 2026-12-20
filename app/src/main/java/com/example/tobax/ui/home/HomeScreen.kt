package com.example.tobax.ui.home

import android.content.res.Configuration
import android.icu.text.SimpleDateFormat
import android.icu.util.ULocale
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.Wallet
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tobax.core.notification.AppNotification
import com.example.tobax.core.notification.NotificationSection
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.data.repository.DailyProfit
import com.example.tobax.ui.notification.NotificationPopup
import com.example.tobax.ui.notification.NotificationViewModel
import java.util.Calendar
import java.util.Date
import kotlin.math.abs

// رنگ‌های طرح: با تم گوشی (روشن یا تیره) تغییر می‌کنند
@Composable
@ReadOnlyComposable
private fun themed(light: Long, dark: Long): Color =
    Color(if (isSystemInDarkTheme()) dark else light)

internal val HomeBackground: Color
    @Composable @ReadOnlyComposable get() = themed(0xFFF4F7F8, 0xFF0E1A20)
internal val CardColor: Color
    @Composable @ReadOnlyComposable get() = themed(0xFFFFFFFF, 0xFF17262D)
internal val CardBorder: Color
    @Composable @ReadOnlyComposable get() = themed(0xFFDCE6E9, 0xFF2A4047)
internal val TextMain: Color
    @Composable @ReadOnlyComposable get() = themed(0xFF13252B, 0xFFE8F1F2)
internal val TextMuted: Color
    @Composable @ReadOnlyComposable get() = themed(0xFF5C737A, 0xFF8FA5AB)
private val Teal: Color
    @Composable @ReadOnlyComposable get() = themed(0xFF0E8F84, 0xFF2DC4B6)
private val TealLight: Color
    @Composable @ReadOnlyComposable get() = themed(0xFF4FBFC4, 0xFF86CFD2)
private val Green: Color
    @Composable @ReadOnlyComposable get() = themed(0xFF1E9E5E, 0xFF35C47C)
private val Blue: Color
    @Composable @ReadOnlyComposable get() = themed(0xFF2B77D0, 0xFF5AA2F0)
private val Red: Color
    @Composable @ReadOnlyComposable get() = themed(0xFFD64545, 0xFFF06A6A)
private val Orange: Color
    @Composable @ReadOnlyComposable get() = themed(0xFFB97309, 0xFFF0A93B)

private val CardShape = RoundedCornerShape(20.dp)

/** یک ردیف از لیست «نیازمند پیگیری» */
data class FollowUpItem(
    val title: String,
    val subtitle: String,
    val trailing: String,
    val isCheque: Boolean
)

@Composable
fun HomeScreen(
    onNewSale: () -> Unit,
    onFeatureClick: (AppFeature) -> Unit = {},
    onAllFeatures: () -> Unit = {},
    onSearch: () -> Unit = {},
    onNotifications: (() -> Unit)? = null, // صفحه «همه اعلان‌ها»؛ اگر ندهید دکمه‌اش نمایش داده نمی‌شود
    onOpenCheques: () -> Unit = {}, // مسیر صفحه چک و اقساط
    viewModel: HomeViewModel = hiltViewModel(),
    notificationViewModel: NotificationViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val profits by viewModel.profits.collectAsStateWithLifecycle()
    val summary = state.summary

    val context = LocalContext.current
    val favorites by FavoriteFeatures.items.collectAsState()
    LaunchedEffect(Unit) { FavoriteFeatures.load(context) }

    val openFeature: (AppFeature) -> Unit = { feature ->
        if (feature == AppFeature.NEW_SALE) onNewSale() else onFeatureClick(feature)
    }

    val notifications by notificationViewModel.notifications.collectAsStateWithLifecycle()

    // اتصال بخش انبار به مرکز اعلان‌ها
    val lowStock = summary?.lowStockCount
    LaunchedEffect(lowStock) {
        if (lowStock == null) return@LaunchedEffect // داده هنوز بارگذاری نشده
        val count = FormatUtils.toPersianDigits(lowStock.toString())
        notificationViewModel.set(
            NotificationSection.INVENTORY,
            if (lowStock > 0) listOf(
                AppNotification(
                    section = NotificationSection.INVENTORY,
                    key = "low_stock",
                    title = "موجودی $count کالا رو به اتمام است",
                    message = "برای دیدن کالاها لمس کنید."
                )
            ) else emptyList()
        )
    }

    val openNotification: (AppNotification) -> Unit = { item ->
        when (item.section) {
            NotificationSection.INVENTORY -> openFeature(AppFeature.PRODUCTS)
            NotificationSection.PEOPLE -> openFeature(AppFeature.PEOPLE)
            NotificationSection.SALES -> openFeature(AppFeature.REPORTS)
            NotificationSection.CHEQUES,
            NotificationSection.INSTALLMENTS -> onOpenCheques()
            NotificationSection.SYSTEM -> Unit
        }
    }

    HomeContent(
        notifications = notifications,
        onNotificationClick = openNotification,
        onNotificationsClosed = notificationViewModel::markAllRead,
        shopName = state.shopName,
        todaySales = summary?.todaySales,
        changePercent = summary?.changePercent?.toInt(),
        profitHistory = profits,
        cashBalance = null, // بعد از اضافه شدن به DashboardSummary وصل شود
        receivable = summary?.receivable,
        payable = summary?.payable,
        weekSales = summary?.weekSales.orEmpty(),
        lowStockCount = summary?.lowStockCount ?: 0,
        followUps = emptyList(), // چک‌ها و کالاهای کم‌موجودی
        favorites = favorites,
        onFeatureClick = openFeature,
        onSearch = onSearch,
        onSeeAllNotifications = onNotifications,
        onReportDetails = { openFeature(AppFeature.REPORTS) },
        onAllFeatures = onAllFeatures,
        onAllFollowUps = { openFeature(AppFeature.PRODUCTS) },
        onOpenBalances = { openFeature(AppFeature.PEOPLE) }
    )
}

@Composable
private fun HomeContent(
    notifications: List<AppNotification>,
    onNotificationClick: (AppNotification) -> Unit = {},
    onNotificationsClosed: () -> Unit = {},
    shopName: String,
    todaySales: Long?,
    changePercent: Int?,
    profitHistory: List<DailyProfit>,
    cashBalance: Long?,
    receivable: Long?,
    payable: Long?,
    weekSales: List<Long>,
    lowStockCount: Int,
    followUps: List<FollowUpItem>,
    favorites: List<AppFeature>,
    onFeatureClick: (AppFeature) -> Unit = {},
    onSearch: () -> Unit = {},
    onSeeAllNotifications: (() -> Unit)? = null,
    onReportDetails: () -> Unit = {},
    onAllFeatures: () -> Unit = {},
    onAllFollowUps: () -> Unit = {},
    onOpenBalances: () -> Unit = {}
) {
    var showNotifications by rememberSaveable { mutableStateOf(false) }
    var showProfitHistory by rememberSaveable { mutableStateOf(false) }
    val netProfit = profitHistory.firstOrNull()?.netProfit // اولین مورد همیشه امروز است

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                // تار شدن صفحه پشت پاپ‌آپ (اندروید ۱۲ به بالا)
                .blur(if (showNotifications) 18.dp else 0.dp)
                .background(HomeBackground)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Header(shopName, notifications.count { !it.isRead }, onSearch) { showNotifications = true }

            SalesHeroCard(todaySales, changePercent)

            SectionTitle("وضعیت مالی", "جزئیات گزارش ←", onReportDetails)

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KpiCard(
                    label = if (netProfit != null && netProfit < 0) "زیان امروز" else "سود خالص امروز",
                    amount = netProfit?.let { abs(it) },
                    tag = "تاریخچه ←",
                    icon = Icons.Outlined.Wallet,
                    tint = if (netProfit != null && netProfit < 0) Red else Green,
                    modifier = Modifier.weight(1f),
                    onClick = { showProfitHistory = true }
                )
                KpiCard(
                    label = "موجودی صندوق",
                    amount = cashBalance,
                    tag = "نقد و بانک",
                    icon = Icons.Outlined.PieChart,
                    tint = Blue,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KpiCard(
                    label = "طلب از مشتریان",
                    amount = receivable,
                    tag = "دریافتنی",
                    icon = Icons.Outlined.Share,
                    tint = Green,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenBalances
                )
                KpiCard(
                    label = "بدهی به دیگران",
                    amount = payable,
                    tag = "پرداختنی",
                    icon = Icons.Outlined.Description,
                    tint = Red,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenBalances
                )
            }

            SectionTitle("دسترسی سریع", "همه امکانات ←", onAllFeatures)

            if (favorites.isEmpty()) {
                HomeCard {
                    Text(
                        "از «همه امکانات» تا ۴ مورد را ستاره‌دار کنید.",
                        color = TextMuted,
                        fontSize = 13.sp
                    )
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    favorites.forEach { feature ->
                        QuickAction(
                            feature.title,
                            feature.icon,
                            feature.tint,
                            { onFeatureClick(feature) },
                            Modifier.weight(1f)
                        )
                    }
                    // جای خالی‌ها، تا اندازه کارت‌ها ثابت بماند
                    repeat(FavoriteFeatures.MAX - favorites.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            WeeklyChartCard(weekSales)

            SectionTitle("نیازمند پیگیری", "مشاهده همه ←", onAllFollowUps)

            if (lowStockCount > 0) {
                LowStockCard(lowStockCount, onAllFollowUps)
            }

            if (followUps.isNotEmpty()) {
                FollowUpList(followUps)
            }

            if (lowStockCount == 0 && followUps.isEmpty()) {
                HomeCard {
                    Text("فعلاً موردی برای پیگیری نیست.", color = TextMuted, fontSize = 13.sp)
                }
            }

            // فضای انتهایی تا آخرین کارت پشت نوار پایین نماند
            Spacer(
                Modifier
                    .navigationBarsPadding()
                    .height(96.dp)
            )
        }

        if (showProfitHistory) {
            ProfitHistoryDialog(profitHistory) { showProfitHistory = false }
        }

        if (showNotifications) {
            NotificationPopup(
                notifications = notifications,
                onDismiss = {
                    showNotifications = false
                    onNotificationsClosed()
                },
                onItemClick = onNotificationClick,
                onSeeAll = onSeeAllNotifications
            )
        }
    }
}

@Composable
private fun Header(
    shopName: String,
    notificationCount: Int,
    onSearch: () -> Unit,
    onNotifications: () -> Unit
) {
    val today = remember {
        SimpleDateFormat("EEEE d MMMM", ULocale("fa_IR@calendar=persian")).format(Date())
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBox(Icons.Outlined.ShowChart, Teal, 50)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("سلام، روزتون بخیر", color = TextMain, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("$shopName · $today", color = TextMuted, fontSize = 12.sp, maxLines = 1)
        }
        HeaderButton(Icons.Outlined.Search, "جستجو", onSearch)
        Spacer(Modifier.width(8.dp))
        Box {
            HeaderButton(Icons.Outlined.Notifications, "اعلان‌ها", onNotifications)
            // نشان تعداد اعلان‌ها
            if (notificationCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-4).dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFD64545)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (notificationCount > 9) "۹+"
                        else FormatUtils.toPersianDigits(notificationCount.toString()),
                        color = Color.White,
                        fontSize = 10.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(shape)
            .background(CardColor)
            .border(1.dp, CardBorder, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, description, tint = TextMain)
    }
}

@Composable
private fun SalesHeroCard(todaySales: Long?, changePercent: Int?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(Brush.horizontalGradient(listOf(Color(0xFF15706A), Color(0xFF0F3D42))))
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("فروش کل امروز", color = Color.White, fontSize = 14.sp)
            Pill("امروز", Color.White)
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(money(todaySales), color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(6.dp))
            Text("تومان", color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp))
        }
        if (changePercent != null) {
            Spacer(Modifier.height(8.dp))
            val arrow = if (changePercent >= 0) "↑" else "↓"
            val digits = FormatUtils.toPersianDigits(abs(changePercent).toString())
            Pill("$arrow $digits٪ نسبت به دیروز", Color.White)
        }
    }
}

@Composable
private fun SectionTitle(title: String, action: String, onAction: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = TextMain, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Text(
            text = action,
            color = Teal,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.clickable(onClick = onAction)
        )
    }
}

@Composable
private fun HomeCard(
    modifier: Modifier = Modifier.fillMaxWidth(),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .clip(CardShape)
            .background(CardColor)
            .border(1.dp, CardBorder, CardShape)
            .padding(14.dp),
        content = content
    )
}

@Composable
private fun KpiCard(
    label: String,
    amount: Long?,
    tag: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    HomeCard(
        if (onClick != null) modifier.clip(CardShape).clickable(onClick = onClick) else modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconBox(icon, tint, 38)
            Text(tag, color = TextMuted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(10.dp))
        Text(label, color = TextMuted, fontSize = 13.sp, maxLines = 1)
        Text(money(amount), color = TextMain, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text("تومان", color = TextMuted, fontSize = 11.sp)
    }
}

@Composable
private fun QuickAction(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(CardColor)
            .border(1.dp, CardBorder, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconBox(icon, tint, 46)
        Spacer(Modifier.height(6.dp))
        Text(label, color = TextMain, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun WeeklyChartCard(values: List<Long>) {
    // آخرین مقدار لیست، امروز در نظر گرفته شده است
    val dayLabels = remember(values.size) {
        val letters = mapOf(
            Calendar.SATURDAY to "ش",
            Calendar.SUNDAY to "ی",
            Calendar.MONDAY to "د",
            Calendar.TUESDAY to "س",
            Calendar.WEDNESDAY to "چ",
            Calendar.THURSDAY to "پ",
            Calendar.FRIDAY to "ج"
        )
        List(values.size) { index ->
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.DAY_OF_YEAR, index - values.lastIndex)
            letters.getValue(calendar.get(Calendar.DAY_OF_WEEK))
        }
    }
    val max = (values.maxOrNull() ?: 0L).coerceAtLeast(1L)

    HomeCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("روند فروش هفتگی", color = TextMain, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text("۷ روز اخیر", color = TextMuted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(money(values.sum()), color = TextMain, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(4.dp))
            Text("تومان فروش", color = TextMuted, fontSize = 11.sp, modifier = Modifier.padding(bottom = 3.dp))
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(90.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            values.forEach { value ->
                val isBest = value == max
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight((value.toFloat() / max).coerceIn(0.05f, 1f))
                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                        .background(
                            Brush.verticalGradient(
                                if (isBest) listOf(Color(0xFFF3C877), Color(0xFFD99433))
                                else listOf(TealLight, Teal)
                            )
                        )
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            dayLabels.forEach { label ->
                Text(
                    text = label,
                    color = TextMuted,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun LowStockCard(count: Int, onClick: () -> Unit) {
    val persianCount = FormatUtils.toPersianDigits(count.toString())
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(CardColor)
            .border(1.dp, CardBorder, CardShape)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBox(Icons.Outlined.Inventory2, Orange, 40)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "موجودی $persianCount کالا رو به اتمام است",
                color = TextMain,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text("برای جلوگیری از توقف فروش، موجودی را بررسی کنید.", color = TextMuted, fontSize = 11.sp)
        }
        Spacer(Modifier.width(8.dp))
        Pill("$persianCount کالا", Orange)
    }
}

@Composable
private fun FollowUpList(items: List<FollowUpItem>) {
    HomeCard {
        items.forEachIndexed { index, item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconBox(
                    icon = if (item.isCheque) Icons.Outlined.Event else Icons.Outlined.Inventory2,
                    tint = if (item.isCheque) Orange else Red,
                    sizeDp = 40
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.title, color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(item.subtitle, color = TextMuted, fontSize = 11.sp)
                }
                Text(item.trailing, color = Orange, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            if (index < items.lastIndex) {
                HorizontalDivider(color = CardBorder)
            }
        }
    }
}

@Composable
internal fun IconBox(icon: ImageVector, tint: Color, sizeDp: Int) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(tint.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size((sizeDp / 2 + 2).dp))
    }
}

@Composable
private fun Pill(text: String, color: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 12.dp, vertical = 5.dp)
    )
}

private fun money(value: Long?): String =
    if (value == null) "—" else FormatUtils.formatAmount(value)

@Preview(name = "Light", widthDp = 390, heightDp = 1100)
@Preview(name = "Dark", widthDp = 390, heightDp = 1100, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HomePreview() {
    HomeContent(
        notifications = listOf(
            AppNotification(NotificationSection.INVENTORY, "low_stock", "موجودی ۵ کالا رو به اتمام است", "برای دیدن کالاها لمس کنید.")
        ),
        shopName = "فروشگاه نمونه",
        todaySales = 8_750_000L,
        changePercent = 8,
        profitHistory = listOf(DailyProfit(0L, sales = 8_750_000L, cost = 6_270_000L)),
        cashBalance = 28_400_000L,
        receivable = 12_500_000L,
        payable = 3_200_000L,
        weekSales = listOf(5_100_000L, 6_200_000L, 4_900_000L, 7_400_000L, 5_800_000L, 8_700_000L, 8_750_000L),
        lowStockCount = 5,
        favorites = AppFeature.entries.take(FavoriteFeatures.MAX),
        followUps = listOf(
            FollowUpItem("چک آقای رضایی", "سررسید فردا · بانک ملی", "۴٬۰۰۰٬۰۰۰", true),
            FollowUpItem("نوشابه ۱٫۵ لیتری", "موجودی فعلی: ۳ عدد", "کم‌موجود", false)
        )
    )
}