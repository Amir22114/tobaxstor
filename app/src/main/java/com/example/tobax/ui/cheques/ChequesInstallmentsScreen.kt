@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.tobax.ui.cheques

import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.tobax.core.util.DateUtils
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.domain.model.Cheque
import com.example.tobax.domain.model.ChequeStatus
import com.example.tobax.domain.model.ChequeType
import com.example.tobax.domain.model.InstallmentPlan
import com.example.tobax.domain.model.InstallmentType
import com.example.tobax.ui.theme.Tobax
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

// ───────────────────────── ثابت‌ها و ابزارهای کمکی ─────────────────────────

private enum class Section { OVERVIEW, RECEIVED, GIVEN, CALENDAR, INSTALLMENTS }

private val Amber = Color(0xFFD98E1F)
private val Blue = Color(0xFF2878C8)
private val GivenColor = Color(0xFF8B7CF6)

private val MonthNames = listOf(
    "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
)
private val WeekDays = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")
private val AllStatuses = listOf(
    ChequeStatus.PENDING,
    ChequeStatus.CLEARED,
    ChequeStatus.RETURNED,
    ChequeStatus.TRANSFERRED,
    ChequeStatus.CANCELLED
)

private fun Long.money(): String = FormatUtils.formatAmount(this) + " تومان"
private fun String.fa(): String = FormatUtils.toPersianDigits(this)
private fun Int.fa(): String = FormatUtils.toPersianDigits(this.toString())

/** نمایش کوتاه مبلغ برای نمودارها: میلیون، میلیارد و ... */
private fun compactMoney(v: Long): String {
    val a = abs(v).toDouble()
    fun f(x: Double): String =
        String.format(Locale.US, "%.1f", x).trimEnd('0').trimEnd('.')
    val body = when {
        a >= 1e9 -> f(a / 1e9) + " میلیارد"
        a >= 1e6 -> f(a / 1e6) + " میلیون"
        a >= 1e3 -> f(a / 1e3) + " هزار"
        else -> a.toLong().toString()
    }
    val text = body.fa().replace('.', '٫')
    return if (v < 0) "−$text" else text
}

@Composable
private fun statusColor(status: ChequeStatus): Color {
    val c = Tobax.colors
    return when (status) {
        ChequeStatus.CLEARED -> c.success
        ChequeStatus.RETURNED -> c.error
        ChequeStatus.TRANSFERRED -> Blue
        ChequeStatus.CANCELLED -> c.muted
        else -> Amber
    }
}

// ───────────────────────── تاریخ شمسی ─────────────────────────

private data class JDate(val y: Int, val m: Int, val d: Int)

private fun gregorianToJalali(gy: Int, gm: Int, gd: Int): JDate {
    val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
    val gy2 = if (gm > 2) gy + 1 else gy
    var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gdm[gm - 1]
    var jy = -1595 + (33 * (days / 12053))
    days %= 12053
    jy += 4 * (days / 1461)
    days %= 1461
    if (days > 365) {
        jy += (days - 1) / 365
        days = (days - 1) % 365
    }
    val jm: Int
    val jd: Int
    if (days < 186) {
        jm = 1 + days / 31
        jd = 1 + days % 31
    } else {
        jm = 7 + (days - 186) / 30
        jd = 1 + (days - 186) % 30
    }
    return JDate(jy, jm, jd)
}

private fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): Triple<Int, Int, Int> {
    val jy2 = jy + 1595
    var days = -355668 + (365 * jy2) + ((jy2 / 33) * 8) + (((jy2 % 33) + 3) / 4) + jd +
            (if (jm < 7) (jm - 1) * 31 else ((jm - 7) * 30) + 186)
    var gy = 400 * (days / 146097)
    days %= 146097
    if (days > 36524) {
        days--
        gy += 100 * (days / 36524)
        days %= 36524
        if (days >= 365) days++
    }
    gy += 4 * (days / 1461)
    days %= 1461
    if (days > 365) {
        gy += (days - 1) / 365
        days = (days - 1) % 365
    }
    var gd = days + 1
    val sal = intArrayOf(
        0, 31, if ((gy % 4 == 0 && gy % 100 != 0) || gy % 400 == 0) 29 else 28,
        31, 30, 31, 30, 31, 31, 30, 31, 30, 31
    )
    var gm = 0
    while (gm < 13 && gd > sal[gm]) {
        gd -= sal[gm]
        gm++
    }
    return Triple(gy, gm, gd)
}

private fun millisToJalali(ms: Long): JDate {
    val cal = Calendar.getInstance().apply { timeInMillis = ms }
    return gregorianToJalali(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
}

private fun jalaliToMillis(y: Int, m: Int, d: Int): Long {
    val (gy, gm, gd) = jalaliToGregorian(y, m, d)
    return Calendar.getInstance().apply {
        clear()
        set(gy, gm - 1, gd, 12, 0, 0)
    }.timeInMillis
}

private fun isJalaliLeap(y: Int): Boolean {
    val (gy, gm, gd) = jalaliToGregorian(y, 12, 30)
    return gregorianToJalali(gy, gm, gd) == JDate(y, 12, 30)
}

private fun monthLength(y: Int, m: Int): Int = when {
    m <= 6 -> 31
    m <= 11 -> 30
    else -> if (isJalaliLeap(y)) 30 else 29
}

/** شنبه = ۰ ... جمعه = ۶ */
private fun weekdayIndex(y: Int, m: Int, d: Int): Int {
    val cal = Calendar.getInstance().apply { timeInMillis = jalaliToMillis(y, m, d) }
    return cal.get(Calendar.DAY_OF_WEEK) % 7
}

private fun addMonths(date: JDate, k: Int): JDate {
    val total = date.y * 12 + (date.m - 1) + k
    val ny = total / 12
    val nm = total % 12 + 1
    return JDate(ny, nm, minOf(date.d, monthLength(ny, nm)))
}

private fun dayIndex(ms: Long): Long = (ms + TimeZone.getDefault().getOffset(ms)) / 86_400_000L

/** منفی یعنی گذشته */
private fun daysUntil(ms: Long): Long = dayIndex(ms) - dayIndex(System.currentTimeMillis())

private fun monthIndex(ms: Long): Int {
    val j = millisToJalali(ms)
    return j.y * 12 + (j.m - 1)
}

private fun currentMonthIndex(): Int = monthIndex(System.currentTimeMillis())

private fun dueText(days: Long): String = when {
    days < 0 -> "${(-days).toInt().fa()} روز گذشته"
    days == 0L -> "امروز"
    days == 1L -> "فردا"
    else -> "${days.toInt().fa()} روز مانده"
}

// ───────────────────────── صفحه‌ی اصلی ─────────────────────────

@Composable
fun ChequesInstallmentsScreen(
    onBack: () -> Unit,
    viewModel: ChequesInstallmentsViewModel = hiltViewModel()
) {
    val c = Tobax.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    var section by remember { mutableStateOf(Section.OVERVIEW) }
    var showChequeForm by remember { mutableStateOf(false) }
    var editingCheque by remember { mutableStateOf<Cheque?>(null) }
    var formDefaultType by remember { mutableStateOf(ChequeType.RECEIVED) }
    var showInstallmentForm by remember { mutableStateOf(false) }
    var installmentFormDefaultType by remember { mutableStateOf(InstallmentType.CUSTOMER) }
    var deletingCheque by remember { mutableStateOf<Cheque?>(null) }
    var deletingPlan by remember { mutableStateOf<InstallmentPlan?>(null) }
    var selectedPlanId by remember { mutableStateOf<Any?>(null) }

    val received by viewModel.receivedCheques.collectAsState()
    val given by viewModel.givenCheques.collectAsState()
    val plans by viewModel.installmentPlans.collectAsState()

    fun openChequeForm(cheque: Cheque?, type: ChequeType) {
        editingCheque = cheque
        formDefaultType = type
        showChequeForm = true
    }

    val onStatus: (Cheque, ChequeStatus) -> Unit = { cheque, status ->
        viewModel.updateChequeStatus(cheque.id, status)
        Toast.makeText(context, "وضعیت چک: ${status.label}", Toast.LENGTH_SHORT).show()
    }

    val pendingReceived = received.filter { it.status == ChequeStatus.PENDING }.sumOf { it.amount }
    val pendingGiven = given.filter { it.status == ChequeStatus.PENDING }.sumOf { it.amount }
    val unpaidInstallments = plans.sumOf { p -> p.items.count { !it.isPaid } }

    val headerTitle = when (section) {
        Section.OVERVIEW -> "نمای کلی چک و اقساط"
        Section.RECEIVED -> "چک‌های دریافتی"
        Section.GIVEN -> "چک‌های پرداختی"
        Section.CALENDAR -> "تقویم سررسیدها"
        Section.INSTALLMENTS -> "مدیریت اقساط"
    }
    val headerSubtitle = when (section) {
        Section.OVERVIEW -> "تحلیل نقدینگی و وضعیت چک‌ها"
        Section.RECEIVED -> "${received.size.fa()} چک ثبت شده"
        Section.GIVEN -> "${given.size.fa()} چک ثبت شده"
        Section.CALENDAR -> "سررسید چک‌ها به تفکیک روز"
        Section.INSTALLMENTS -> "${plans.size.fa()} طرح اقساطی"
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(
                    drawerContainerColor = c.surface,
                    modifier = Modifier.width(292.dp)
                ) {
                    ChequesDrawerContent(
                        section = section,
                        receivedCount = received.size,
                        givenCount = given.size,
                        planCount = plans.size,
                        pendingReceived = pendingReceived,
                        pendingGiven = pendingGiven,
                        onSelect = {
                            section = it
                            scope.launch { drawerState.close() }
                        },
                        onAddCheque = {
                            scope.launch { drawerState.close() }
                            openChequeForm(null, ChequeType.RECEIVED)
                        },
                        onAddCustomerInstallment = {
                            scope.launch { drawerState.close() }
                            installmentFormDefaultType = InstallmentType.CUSTOMER
                            showInstallmentForm = true
                        },
                        onAddStoreInstallment = {
                            scope.launch { drawerState.close() }
                            installmentFormDefaultType = InstallmentType.STORE
                            showInstallmentForm = true
                        },
                        onBack = {
                            scope.launch { drawerState.close() }
                            onBack()
                        },
                        onClose = { scope.launch { drawerState.close() } }
                    )
                }
            }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(c.background)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    ScreenHeader(
                        title = headerTitle,
                        subtitle = headerSubtitle,
                        onMenu = { scope.launch { drawerState.open() } },
                        onBack = onBack
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        when (section) {
                            Section.OVERVIEW -> OverviewSection(
                                received = received,
                                given = given,
                                plans = plans,
                                onOpen = { section = it }
                            )
                            Section.RECEIVED -> ChequeListSection(
                                isReceived = true,
                                cheques = received,
                                onEdit = { openChequeForm(it, ChequeType.RECEIVED) },
                                onDelete = { deletingCheque = it },
                                onStatus = onStatus
                            )
                            Section.GIVEN -> ChequeListSection(
                                isReceived = false,
                                cheques = given,
                                onEdit = { openChequeForm(it, ChequeType.GIVEN) },
                                onDelete = { deletingCheque = it },
                                onStatus = onStatus
                            )
                            Section.CALENDAR -> CalendarSection(
                                received = received,
                                given = given,
                                onEdit = { openChequeForm(it, it.type) },
                                onDelete = { deletingCheque = it },
                                onStatus = onStatus
                            )
                            Section.INSTALLMENTS -> InstallmentsSection(
                                plans = plans,
                                onOpen = { selectedPlanId = it.id },
                                onDelete = { deletingPlan = it }
                            )
                        }
                    }
                }
            }
        }

        if (showChequeForm) {
            ChequeFormDialog(
                initialCheque = editingCheque,
                defaultType = formDefaultType,
                onDismiss = { showChequeForm = false },
                onSave = { cheque ->
                    viewModel.saveCheque(cheque)
                    showChequeForm = false
                }
            )
        }

        if (showInstallmentForm) {
            InstallmentFormDialog(
                defaultType = installmentFormDefaultType,
                onDismiss = { showInstallmentForm = false },
                onSave = { title, totalAmount, count, startMillis, note, type ->
                    viewModel.saveInstallmentPlan(title, totalAmount, count, startMillis, note, type)
                    showInstallmentForm = false
                }
            )
        }

        deletingCheque?.let { cheque ->
            ConfirmDialog(
                title = "حذف چک",
                text = "چک شماره ${cheque.chequeNumber.fa()} به مبلغ ${cheque.amount.money()} برای همیشه حذف شود؟",
                confirmLabel = "حذف",
                onConfirm = {
                    viewModel.deleteCheque(cheque.id)
                    deletingCheque = null
                },
                onDismiss = { deletingCheque = null }
            )
        }

        deletingPlan?.let { plan ->
            ConfirmDialog(
                title = "حذف طرح اقساط",
                text = "طرح «${plan.title}» همراه با همه‌ی اقساطش حذف شود؟",
                confirmLabel = "حذف",
                onConfirm = {
                    viewModel.deleteInstallmentPlan(plan.id)
                    deletingPlan = null
                },
                onDismiss = { deletingPlan = null }
            )
        }

        // جزئیات از روی لیست زنده خوانده می‌شود تا تیک‌ها بلافاصله به‌روز شوند
        plans.firstOrNull { it.id == selectedPlanId }?.let { plan ->
            InstallmentDetailSheet(
                plan = plan,
                onDismiss = { selectedPlanId = null },
                onTogglePaid = { itemId, paid -> viewModel.updateInstallmentPaid(itemId, paid) },
                onAddInstallmentItem = { planId, amount, dueMillis ->
                    viewModel.addInstallmentItem(planId, amount, dueMillis)
                }
            )
        }
    }
}

// ───────────────────────── سربرگ و منوی کشویی ─────────────────────────

@Composable
private fun ScreenHeader(
    title: String,
    subtitle: String,
    onMenu: () -> Unit,
    onBack: () -> Unit
) {
    val c = Tobax.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HeaderButton(icon = Icons.Outlined.Menu, description = "منو", onClick = onMenu)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 17.sp),
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = c.muted
            )
        }
        HeaderButton(icon = Icons.Outlined.ArrowBack, description = "بازگشت", onClick = onBack)
    }
}

@Composable
private fun HeaderButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    val c = Tobax.colors
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(c.surface)
            .border(1.dp, c.outline, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = c.text, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun ChequesDrawerContent(
    section: Section,
    receivedCount: Int,
    givenCount: Int,
    planCount: Int,
    pendingReceived: Long,
    pendingGiven: Long,
    onSelect: (Section) -> Unit,
    onAddCheque: () -> Unit,
    onAddCustomerInstallment: () -> Unit,
    onAddStoreInstallment: () -> Unit,
    onBack: () -> Unit,
    onClose: () -> Unit
) {
    val c = Tobax.colors

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(listOf(c.primary.copy(alpha = 0.30f), c.primary.copy(alpha = 0.08f)))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Payments, null, tint = c.primary, modifier = Modifier.size(22.dp))
                }
                Column {
                    Text(
                        "چک و اقساط",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                        color = c.text
                    )
                    Text(
                        "مدیریت نقدینگی و سررسیدها",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = c.muted
                    )
                }
            }
            IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Outlined.Close, "بستن منو", tint = c.muted, modifier = Modifier.size(18.dp))
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            DrawerStat(
                title = "دریافتی در جریان",
                value = compactMoney(pendingReceived),
                color = c.success,
                modifier = Modifier.weight(1f)
            )
            DrawerStat(
                title = "پرداختی در جریان",
                value = compactMoney(pendingGiven),
                color = GivenColor,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = c.outline)
        Spacer(Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DrawerLabel("بخش‌ها")
            NavItem("نمای کلی و نمودارها", Icons.Outlined.Dashboard, section == Section.OVERVIEW, c.primary) {
                onSelect(Section.OVERVIEW)
            }
            NavItem(
                "چک‌های دریافتی", Icons.Outlined.CallReceived, section == Section.RECEIVED, c.success,
                badge = receivedCount.takeIf { it > 0 }?.fa()
            ) { onSelect(Section.RECEIVED) }
            NavItem(
                "چک‌های پرداختی", Icons.Outlined.CallMade, section == Section.GIVEN, GivenColor,
                badge = givenCount.takeIf { it > 0 }?.fa()
            ) { onSelect(Section.GIVEN) }
            NavItem("تقویم سررسیدها", Icons.Outlined.CalendarMonth, section == Section.CALENDAR, Amber) {
                onSelect(Section.CALENDAR)
            }
            NavItem(
                "اقساط", Icons.Outlined.Schedule, section == Section.INSTALLMENTS, Blue,
                badge = planCount.takeIf { it > 0 }?.fa()
            ) { onSelect(Section.INSTALLMENTS) }

            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = c.outline.copy(alpha = 0.6f))
            Spacer(Modifier.height(6.dp))

            DrawerLabel("ثبت سریع")
            NavItem("ثبت چک جدید", Icons.Outlined.Add, false, c.primary, highlighted = true) { onAddCheque() }
            NavItem("ثبت اقساط مشتری", Icons.Outlined.PersonAdd, false, Blue, highlighted = true) { onAddCustomerInstallment() }
            NavItem("ثبت اقساط فروشگاه", Icons.Outlined.Storefront, false, Amber, highlighted = true) { onAddStoreInstallment() }

            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = c.outline.copy(alpha = 0.6f))
            Spacer(Modifier.height(6.dp))

            NavItem("بازگشت به بخش بیشتر", Icons.Outlined.ArrowBack, false, c.muted) { onBack() }
        }

        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(c.background)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                "برای پاس، برگشت، انتقال یا باطل کردن چک، روی سه‌نقطه‌ی کنار هر چک بزنید.",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 17.sp),
                color = c.muted
            )
        }
    }
}

@Composable
private fun DrawerLabel(text: String) {
    val c = Tobax.colors
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
        color = c.muted,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
    )
}

@Composable
private fun DrawerStat(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val c = Tobax.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.08f))
            .border(1.dp, color.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(title, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = c.muted)
        Text(
            value,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
            color = color,
            maxLines = 1
        )
    }
}

@Composable
private fun NavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    badge: String? = null,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    val c = Tobax.colors
    val shape = RoundedCornerShape(12.dp)
    val container = when {
        selected -> accent.copy(alpha = 0.14f)
        highlighted -> c.primaryContainer.copy(alpha = 0.45f)
        else -> Color.Transparent
    }
    val content = if (selected || highlighted) accent else c.text
    val iconColor = if (selected || highlighted) accent else c.muted

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(shape)
            .background(container)
            .clickable(onClick = onClick)
            .padding(end = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(22.dp)
                .clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                .background(if (selected) accent else Color.Transparent)
        )
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(if (selected) accent.copy(alpha = 0.18f) else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = iconColor, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.sp,
                fontWeight = if (selected || highlighted) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = content,
            modifier = Modifier.weight(1f)
        )
        if (badge != null) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = accent,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

// ───────────────────────── نمای کلی و نمودارها ─────────────────────────

private data class Upcoming(
    val title: String,
    val sub: String,
    val amount: Long,
    val millis: Long,
    val color: Color,
    val target: Section
)

private data class Cashflow(
    val categories: List<String>,
    val received: List<Long>,
    val given: List<Long>,
    val cumulativeNet: List<Long>
)

private fun buildCashflow(received: List<Cheque>, given: List<Cheque>): Cashflow {
    val cur = currentMonthIndex()
    val rec = LongArray(6)
    val giv = LongArray(6)
    fun bucket(ms: Long) = (monthIndex(ms) - cur).coerceAtLeast(0)
    received.filter { it.status == ChequeStatus.PENDING }.forEach {
        val b = bucket(it.dueDateMillis)
        if (b < 6) rec[b] += it.amount
    }
    given.filter { it.status == ChequeStatus.PENDING }.forEach {
        val b = bucket(it.dueDateMillis)
        if (b < 6) giv[b] += it.amount
    }
    var running = 0L
    val net = (0 until 6).map { i ->
        running += rec[i] - giv[i]
        running
    }
    return Cashflow(
        categories = (0 until 6).map { MonthNames[(cur + it) % 12] },
        received = rec.toList(),
        given = giv.toList(),
        cumulativeNet = net
    )
}

@Composable
private fun OverviewSection(
    received: List<Cheque>,
    given: List<Cheque>,
    plans: List<InstallmentPlan>,
    onOpen: (Section) -> Unit
) {
    val c = Tobax.colors
    val recColor = c.success

    val pendingReceived = received.filter { it.status == ChequeStatus.PENDING }
    val pendingGiven = given.filter { it.status == ChequeStatus.PENDING }
    val overdue = (pendingReceived + pendingGiven).filter { daysUntil(it.dueDateMillis) < 0 }
    val unpaidItems = plans.flatMap { it.items }.filter { !it.isPaid }

    val cashflow = remember(received, given) { buildCashflow(received, given) }
    val upcoming = remember(received, given, plans, recColor) {
        buildList {
            received.filter { it.status == ChequeStatus.PENDING }.forEach {
                add(Upcoming(it.personName, "چک دریافتی • ${it.bankName}", it.amount, it.dueDateMillis, recColor, Section.RECEIVED))
            }
            given.filter { it.status == ChequeStatus.PENDING }.forEach {
                add(Upcoming(it.personName, "چک پرداختی • ${it.bankName}", it.amount, it.dueDateMillis, GivenColor, Section.GIVEN))
            }
            plans.forEach { plan ->
                plan.items.filter { !it.isPaid }.minByOrNull { it.dueDateMillis }?.let {
                    add(Upcoming(plan.title, "قسط شماره ${it.installmentNumber.fa()}", it.amount, it.dueDateMillis, Blue, Section.INSTALLMENTS))
                }
            }
        }.sortedBy { it.millis }.take(5)
    }

    var donutScope by remember { mutableStateOf(0) }
    val donutList = when (donutScope) {
        1 -> received
        2 -> given
        else -> received + given
    }
    val donutSlices = remember(donutList) {
        AllStatuses.map { s ->
            DonutSlice(s.label, donutList.filter { it.status == s }.sumOf { it.amount }, s)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // کارت اصلی: تراز خالص
        val net = pendingReceived.sumOf { it.amount } - pendingGiven.sumOf { it.amount }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.linearGradient(
                        listOf(c.primary.copy(alpha = 0.34f), c.primary.copy(alpha = 0.08f), c.surface)
                    )
                )
                .border(1.dp, c.primary.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("تراز خالص چک‌های در جریان", style = MaterialTheme.typography.bodySmall, color = c.muted)
            Text(
                text = net.money(),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 24.sp),
                color = if (net >= 0) c.success else c.error
            )
            Text(
                text = "دریافتی ${pendingReceived.sumOf { it.amount }.money()} • پرداختی ${pendingGiven.sumOf { it.amount }.money()}",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = c.muted
            )
        }

        val customerPlans = plans.filter { it.type == InstallmentType.CUSTOMER }
        val storePlans = plans.filter { it.type == InstallmentType.STORE }
        val allUnpaidOverdue = plans.flatMap { it.items }.filter { !it.isPaid && daysUntil(it.dueDateMillis) < 0 }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            StatTile(
                title = "چک دریافتی در جریان",
                value = pendingReceived.size.fa() + " فقره",
                icon = Icons.Outlined.CallReceived,
                color = c.success,
                modifier = Modifier.weight(1f),
                onClick = { onOpen(Section.RECEIVED) }
            )
            StatTile(
                title = "چک پرداختی در جریان",
                value = pendingGiven.size.fa() + " فقره",
                icon = Icons.Outlined.CallMade,
                color = GivenColor,
                modifier = Modifier.weight(1f),
                onClick = { onOpen(Section.GIVEN) }
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            StatTile(
                title = "اقساط مشتریان (پرداخت‌شده)",
                value = customerPlans.sumOf { p -> p.items.count { it.isPaid } }.fa() + " از " + customerPlans.flatMap { it.items }.size.fa(),
                icon = Icons.Outlined.Person,
                color = Blue,
                modifier = Modifier.weight(1f),
                onClick = { onOpen(Section.INSTALLMENTS) }
            )
            StatTile(
                title = "اقساط فروشگاه (پرداخت‌شده)",
                value = storePlans.sumOf { p -> p.items.count { it.isPaid } }.fa() + " از " + storePlans.flatMap { it.items }.size.fa(),
                icon = Icons.Outlined.Store,
                color = Amber,
                modifier = Modifier.weight(1f),
                onClick = { onOpen(Section.INSTALLMENTS) }
            )
        }
        if (allUnpaidOverdue.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatTile(
                    title = "اقساط معوقه",
                    value = allUnpaidOverdue.size.fa() + " قسط گذشته",
                    icon = Icons.Outlined.Warning,
                    color = c.error,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpen(Section.INSTALLMENTS) }
                )
                Spacer(Modifier.weight(1f))
            }
        }

        // نمودار دونات وضعیت چک‌ها
        SectionCard(title = "وضعیت چک‌ها", subtitle = "سهم هر وضعیت از مجموع مبلغ") {
            SegmentedChips(
                options = listOf("همه", "دریافتی", "پرداختی"),
                selected = donutScope,
                onSelect = { donutScope = it }
            )
            Spacer(Modifier.height(12.dp))
            val total = donutSlices.sumOf { it.value }
            if (total == 0L) {
                Text(
                    "هنوز چکی برای نمایش ثبت نشده است.",
                    color = c.muted,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    textAlign = TextAlign.Center
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    DonutChart(
                        slices = donutSlices,
                        centerTop = compactMoney(total),
                        centerBottom = "مجموع چک‌ها",
                        modifier = Modifier.size(164.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        donutSlices.forEach { s ->
                            val count = donutList.count { it.status == s.status }
                            val percent = (s.value.toDouble() / total * 100).toInt()
                            LegendRow(
                                color = statusColor(s.status),
                                label = s.label,
                                trailing = "${percent.fa()}٪ • ${count.fa()}"
                            )
                        }
                    }
                }
            }
        }

        // نمودار میله‌ای نقدینگی ۶ ماه آینده
        SectionCard(title = "پیش‌بینی نقدینگی ۶ ماه آینده", subtitle = "چک‌های در جریان به تفکیک ماه سررسید") {
            GroupedBarChart(
                categories = cashflow.categories,
                series = listOf(
                    BarSeries("دریافتی", recColor, cashflow.received),
                    BarSeries("پرداختی", GivenColor, cashflow.given)
                )
            )
        }

        // نمودار خطی تراز تجمعی
        SectionCard(title = "روند تراز تجمعی", subtitle = "دریافتی منهای پرداختی، به‌صورت انباشته") {
            CashflowLineChart(categories = cashflow.categories, values = cashflow.cumulativeNet)
        }

        // نزدیک‌ترین سررسیدها
        SectionCard(title = "نزدیک‌ترین سررسیدها", subtitle = "چک‌ها و اقساط پیش‌رو") {
            if (upcoming.isEmpty()) {
                Text(
                    "سررسید فعالی وجود ندارد.",
                    color = c.muted,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    textAlign = TextAlign.Center
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    upcoming.forEach { u ->
                        val days = daysUntil(u.millis)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(c.background)
                                .clickable { onOpen(u.target) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(u.color)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    u.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = c.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(u.sub, fontSize = 11.sp, color = c.muted, maxLines = 1)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(u.amount.money(), fontWeight = FontWeight.Bold, fontSize = 12.sp, color = u.color)
                                Text(
                                    "${DateUtils.formatJalali(u.millis).fa()} • ${dueText(days)}",
                                    fontSize = 10.sp,
                                    color = if (days < 0) c.error else c.muted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = Tobax.colors
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.surface)
            .border(1.dp, c.outline, shape)
            .padding(16.dp)
    ) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = c.text)
        if (subtitle != null) {
            Text(subtitle, fontSize = 11.sp, color = c.muted, modifier = Modifier.padding(top = 2.dp, bottom = 12.dp))
        } else {
            Spacer(Modifier.height(12.dp))
        }
        content()
    }
}

@Composable
private fun StatTile(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val c = Tobax.colors
    val shape = RoundedCornerShape(18.dp)
    val baseModifier = modifier
        .clip(shape)
        .background(c.surface)
        .border(1.dp, c.outline, shape)
    val finalModifier = if (onClick != null) baseModifier.clickable(onClick = onClick) else baseModifier
    Row(
        modifier = finalModifier.padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(color.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 10.sp, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = c.text, maxLines = 1)
        }
    }
}

@Composable
private fun SegmentedChips(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val c = Tobax.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(c.background)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { i, label ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (i == selected) c.primary.copy(alpha = 0.2f) else Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    fontSize = 12.sp,
                    fontWeight = if (i == selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (i == selected) c.primary else c.muted
                )
            }
        }
    }
}

@Composable
private fun LegendRow(color: Color, label: String, trailing: String) {
    val c = Tobax.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(label, fontSize = 12.sp, color = c.text, modifier = Modifier.weight(1f), maxLines = 1)
        Text(trailing, fontSize = 11.sp, color = c.muted)
    }
}

// ───────────────────────── نمودارها (Canvas) ─────────────────────────

private data class DonutSlice(val label: String, val value: Long, val status: ChequeStatus)
private data class BarSeries(val label: String, val color: Color, val values: List<Long>)

@Composable
private fun rememberReveal(key: Any?): State<Float> {
    val anim = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { anim.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    return anim.asState()
}

@Composable
private fun DonutChart(
    slices: List<DonutSlice>,
    centerTop: String,
    centerBottom: String,
    modifier: Modifier = Modifier
) {
    val c = Tobax.colors
    val progress = rememberReveal(slices)
    val total = slices.sumOf { it.value }.toFloat()
    val colors = slices.map { statusColor(it.status) }
    val track = c.outline.copy(alpha = 0.5f)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
            val stroke = 22.dp.toPx()
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(stroke / 2, stroke / 2)
            drawArc(
                color = track,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke)
            )
            if (total > 0f) {
                val nonZero = slices.count { it.value > 0 }
                val gap = if (nonZero > 1) 4f else 0f
                var start = -90f
                slices.forEachIndexed { i, s ->
                    if (s.value <= 0L) return@forEachIndexed
                    val full = s.value / total * 360f
                    val sweep = ((full - gap) * progress.value).coerceAtLeast(0f)
                    drawArc(
                        color = colors[i],
                        startAngle = start + gap / 2,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke)
                    )
                    start += full
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(centerTop, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = c.text)
            Text(centerBottom, fontSize = 10.sp, color = c.muted)
        }
    }
}

@Composable
private fun GroupedBarChart(
    categories: List<String>,
    series: List<BarSeries>,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 170.dp
) {
    val c = Tobax.colors
    val maxV = (series.maxOfOrNull { s -> s.values.maxOrNull() ?: 0L } ?: 0L).coerceAtLeast(1L)
    val progress = rememberReveal(series to categories).value
    val grid = c.outline

    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().height(chartHeight)) {
            Column(
                modifier = Modifier.width(48.dp).fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(compactMoney(maxV), fontSize = 9.sp, color = c.muted)
                Text(compactMoney(maxV / 2), fontSize = 9.sp, color = c.muted)
                Text("۰", fontSize = 9.sp, color = c.muted)
            }
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    for (i in 0..2) {
                        val y = size.height * i / 2f
                        drawLine(
                            color = grid,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxSize()) {
                    categories.indices.forEach { i ->
                        Row(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            series.forEach { s ->
                                val f = (s.values.getOrElse(i) { 0L }.toFloat() / maxV * progress).coerceIn(0f, 1f)
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 2.dp)
                                        .width(12.dp)
                                        .fillMaxHeight(),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight(f)
                                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(s.color, s.color.copy(alpha = 0.55f))
                                                )
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
            Spacer(Modifier.width(48.dp))
            categories.forEach {
                Text(
                    it,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontSize = 10.sp,
                    color = c.muted,
                    maxLines = 1
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            series.forEach { s ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(s.color))
                    Text(s.label, fontSize = 11.sp, color = c.muted)
                }
            }
        }
    }
}

@Composable
private fun CashflowLineChart(categories: List<String>, values: List<Long>, modifier: Modifier = Modifier) {
    val c = Tobax.colors
    val progress = rememberReveal(values)
    val lineColor = c.primary
    val errorColor = c.error
    val grid = c.outline
    val surface = c.surface

    val minV = minOf(0L, values.minOrNull() ?: 0L)
    val maxV = maxOf(0L, values.maxOrNull() ?: 0L)
    val range = (maxV - minV).coerceAtLeast(1L).toFloat()

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
            val n = values.size
            if (n == 0) return@Canvas
            val padV = 14.dp.toPx()
            val h = size.height - 2 * padV
            fun x(i: Int): Float = size.width - size.width * (i + 0.5f) / n
            fun y(v: Long): Float = padV + (maxV - v).toFloat() / range * h

            drawLine(
                color = grid,
                start = Offset(0f, y(0L)),
                end = Offset(size.width, y(0L)),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
            )

            fun buildPath(close: Boolean): Path = Path().apply {
                moveTo(x(0), y(values[0]))
                for (i in 1 until n) {
                    val cx = (x(i - 1) + x(i)) / 2f
                    cubicTo(cx, y(values[i - 1]), cx, y(values[i]), x(i), y(values[i]))
                }
                if (close) {
                    lineTo(x(n - 1), size.height)
                    lineTo(x(0), size.height)
                    close()
                }
            }

            // نمودار از سمت راست (ماه جاری) به چپ آشکار می‌شود
            clipRect(left = size.width * (1f - progress.value), top = 0f, right = size.width, bottom = size.height) {
                drawPath(
                    path = buildPath(close = true),
                    brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.30f), Color.Transparent))
                )
                drawPath(
                    path = buildPath(close = false),
                    color = lineColor,
                    style = Stroke(width = 3.dp.toPx())
                )
                values.forEachIndexed { i, v ->
                    val center = Offset(x(i), y(v))
                    drawCircle(color = surface, radius = 6.dp.toPx(), center = center)
                    drawCircle(
                        color = if (v >= 0) lineColor else errorColor,
                        radius = 4.dp.toPx(),
                        center = center
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
            categories.forEachIndexed { i, cat ->
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(cat, fontSize = 10.sp, color = c.muted, maxLines = 1)
                    val v = values.getOrElse(i) { 0L }
                    Text(
                        compactMoney(v),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (v < 0) c.error else c.text,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun RingProgress(
    progress: Float,
    color: Color,
    size: Dp,
    strokeWidth: Dp,
    label: String
) {
    val c = Tobax.colors
    val reveal = rememberReveal(progress)
    val track = c.outline.copy(alpha = 0.6f)
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize().padding(strokeWidth / 2)) {
            val stroke = strokeWidth.toPx()
            drawArc(
                color = track,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke)
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f) * reveal.value,
                useCenter = false,
                style = Stroke(width = stroke)
            )
        }
        Text(label, fontSize = if (size >= 90.dp) 16.sp else 11.sp, fontWeight = FontWeight.Bold, color = c.text)
    }
}

// ───────────────────────── لیست چک‌ها ─────────────────────────

@Composable
private fun ChequeListSection(
    isReceived: Boolean,
    cheques: List<Cheque>,
    onEdit: (Cheque) -> Unit,
    onDelete: (Cheque) -> Unit,
    onStatus: (Cheque, ChequeStatus) -> Unit
) {
    val c = Tobax.colors
    val accent = if (isReceived) c.success else GivenColor
    var filter by remember { mutableStateOf<ChequeStatus?>(null) }
    var query by remember { mutableStateOf("") }

    val filtered = remember(cheques, filter, query) {
        val q = query.trim()
        cheques.filter { ch ->
            (filter == null || ch.status == filter) &&
                    (q.isEmpty() || ch.personName.contains(q) || ch.bankName.contains(q) || ch.chequeNumber.contains(q))
        }.sortedBy { it.dueDateMillis }
    }

    val pending = cheques.filter { it.status == ChequeStatus.PENDING }
    val overdueCount = pending.count { daysUntil(it.dueDateMillis) < 0 }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatTile(
                    title = "مبلغ در جریان",
                    value = compactMoney(pending.sumOf { it.amount }),
                    icon = if (isReceived) Icons.Outlined.CallReceived else Icons.Outlined.CallMade,
                    color = accent,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    title = "سررسید گذشته",
                    value = overdueCount.fa() + " چک",
                    icon = Icons.Outlined.Warning,
                    color = if (overdueCount == 0) c.muted else c.error,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("جستجوی نام، بانک یا شماره چک") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    StatusChip(
                        label = "همه (${cheques.size.fa()})",
                        color = c.primary,
                        selected = filter == null,
                        onClick = { filter = null }
                    )
                }
                items(AllStatuses) { s ->
                    StatusChip(
                        label = "${s.label} (${cheques.count { it.status == s }.fa()})",
                        color = statusColor(s),
                        selected = filter == s,
                        onClick = { filter = if (filter == s) null else s }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Outlined.Payments,
                    title = if (cheques.isEmpty()) "هنوز چکی ثبت نشده است" else "چکی با این فیلتر پیدا نشد",
                    subtitle = if (cheques.isEmpty()) "با دکمه‌ی «ثبت چک» اولین چک را اضافه کنید." else "فیلتر یا عبارت جستجو را تغییر دهید."
                )
            }
        } else {
            items(filtered, key = { it.id }) { cheque ->
                ChequeCard(
                    cheque = cheque,
                    onEdit = { onEdit(cheque) },
                    onDelete = { onDelete(cheque) },
                    onStatus = { onStatus(cheque, it) }
                )
            }
        }
    }
}

@Composable
private fun StatusChip(label: String, color: Color, selected: Boolean, onClick: () -> Unit) {
    val c = Tobax.colors
    val shape = RoundedCornerShape(50)
    Text(
        text = label,
        fontSize = 12.sp,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) color else c.muted,
        modifier = Modifier
            .clip(shape)
            .background(if (selected) color.copy(alpha = 0.16f) else c.surface)
            .border(1.dp, if (selected) color.copy(alpha = 0.5f) else c.outline, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

@Composable
private fun EmptyState(icon: ImageVector, title: String, subtitle: String) {
    val c = Tobax.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(c.primary.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = c.primary, modifier = Modifier.size(30.dp))
        }
        Text(title, fontWeight = FontWeight.Bold, color = c.text, fontSize = 14.sp)
        Text(subtitle, color = c.muted, fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ChequeCard(
    cheque: Cheque,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onStatus: (ChequeStatus) -> Unit
) {
    val c = Tobax.colors
    val isReceived = cheque.type == ChequeType.RECEIVED
    val typeColor = if (isReceived) c.success else GivenColor
    val sc = statusColor(cheque.status)
    val pending = cheque.status == ChequeStatus.PENDING
    val days = daysUntil(cheque.dueDateMillis)
    val dueColor = when {
        !pending -> c.muted
        days < 0 -> c.error
        days <= 3 -> Amber
        else -> c.muted
    }
    var menu by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(18.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(shape)
            .background(c.surface)
            .border(1.dp, c.outline, shape)
    ) {
        Box(
            modifier = Modifier
                .width(5.dp)
                .fillMaxHeight()
                .background(sc)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(typeColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isReceived) Icons.Outlined.CallReceived else Icons.Outlined.CallMade,
                        null,
                        tint = typeColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        cheque.bankName + (if (cheque.branch.isNotBlank()) " - شعبه ${cheque.branch}" else ""),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = c.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text("چک شماره ${cheque.chequeNumber.fa()}", color = c.muted, fontSize = 12.sp)
                }
                Text(cheque.amount.money(), color = typeColor, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                Box {
                    IconButton(onClick = { menu = true }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Outlined.MoreVert, "عملیات", tint = c.muted)
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        MenuRow("ویرایش", Icons.Outlined.Edit, c.text) { menu = false; onEdit() }
                        if (cheque.status != ChequeStatus.PENDING) {
                            MenuRow("بازگشت به در جریان", Icons.Outlined.Undo, Amber) {
                                menu = false; onStatus(ChequeStatus.PENDING)
                            }
                        }
                        if (cheque.status != ChequeStatus.CLEARED) {
                            MenuRow("پاس شد (وصول)", Icons.Outlined.Check, c.success) {
                                menu = false; onStatus(ChequeStatus.CLEARED)
                            }
                        }
                        if (cheque.status != ChequeStatus.RETURNED) {
                            MenuRow("ثبت برگشت چک", Icons.Outlined.Close, c.error) {
                                menu = false; onStatus(ChequeStatus.RETURNED)
                            }
                        }
                        if (isReceived && cheque.status != ChequeStatus.TRANSFERRED) {
                            MenuRow("انتقال به دیگری", Icons.Outlined.SwapHoriz, Blue) {
                                menu = false; onStatus(ChequeStatus.TRANSFERRED)
                            }
                        }
                        if (cheque.status != ChequeStatus.CANCELLED) {
                            MenuRow("باطل کردن", Icons.Outlined.Block, c.muted) {
                                menu = false; onStatus(ChequeStatus.CANCELLED)
                            }
                        }
                        HorizontalDivider(color = c.outline)
                        MenuRow("حذف", Icons.Outlined.Delete, c.error) { menu = false; onDelete() }
                    }
                }
            }

            HorizontalDivider(color = c.outline.copy(alpha = 0.7f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.Person, null, tint = c.muted, modifier = Modifier.size(16.dp))
                    Text(cheque.personName, fontSize = 13.sp, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(
                    "سررسید: ${DateUtils.formatJalali(cheque.dueDateMillis).fa()}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.text
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = cheque.status.label,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(sc.copy(alpha = 0.15f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    color = sc,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                if (pending) {
                    Text(
                        text = dueText(days),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(dueColor.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        color = dueColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (cheque.note.isNotBlank()) {
                Text("یادداشت: ${cheque.note}", color = c.muted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun MenuRow(label: String, icon: ImageVector, tint: Color, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(label, color = tint) },
        onClick = onClick,
        leadingIcon = { Icon(icon, null, tint = tint) }
    )
}

// ───────────────────────── تقویم سررسیدها ─────────────────────────

@Composable
private fun CalendarSection(
    received: List<Cheque>,
    given: List<Cheque>,
    onEdit: (Cheque) -> Unit,
    onDelete: (Cheque) -> Unit,
    onStatus: (Cheque, ChequeStatus) -> Unit
) {
    val c = Tobax.colors
    val today = remember { millisToJalali(System.currentTimeMillis()) }
    var year by remember { mutableStateOf(today.y) }
    var month by remember { mutableStateOf(today.m) }
    var selectedDay by remember { mutableStateOf<Int?>(today.d) }

    val all = remember(received, given) { received + given }
    val byDay = remember(all, year, month) {
        all.filter {
            val j = millisToJalali(it.dueDateMillis)
            j.y == year && j.m == month
        }.groupBy { millisToJalali(it.dueDateMillis).d }
    }
    val dots = byDay.mapValues { (_, list) ->
        buildList {
            if (list.any { it.type == ChequeType.RECEIVED }) add(c.success)
            if (list.any { it.type == ChequeType.GIVEN }) add(GivenColor)
        }
    }

    val monthCheques = byDay.values.flatten().filter { it.status == ChequeStatus.PENDING }
    val monthReceived = monthCheques.filter { it.type == ChequeType.RECEIVED }.sumOf { it.amount }
    val monthGiven = monthCheques.filter { it.type == ChequeType.GIVEN }.sumOf { it.amount }
    val selectedList = selectedDay?.let { byDay[it] }.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            StatTile(
                title = "دریافتی این ماه",
                value = compactMoney(monthReceived),
                icon = Icons.Outlined.CallReceived,
                color = c.success,
                modifier = Modifier.weight(1f)
            )
            StatTile(
                title = "پرداختی این ماه",
                value = compactMoney(monthGiven),
                icon = Icons.Outlined.CallMade,
                color = GivenColor,
                modifier = Modifier.weight(1f)
            )
        }

        SectionCard(title = "تقویم شمسی") {
            CalendarHeader(
                title = "${MonthNames[month - 1]} ${year.fa()}",
                onPrev = {
                    if (month == 1) { month = 12; year -= 1 } else month -= 1
                    selectedDay = null
                },
                onNext = {
                    if (month == 12) { month = 1; year += 1 } else month += 1
                    selectedDay = null
                }
            )
            Spacer(Modifier.height(10.dp))
            MonthGrid(
                year = year,
                month = month,
                selectedDay = selectedDay,
                today = today,
                dots = dots,
                onSelect = { selectedDay = it }
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LegendDot(c.success, "دریافتی")
                LegendDot(GivenColor, "پرداختی")
            }
        }

        if (selectedDay != null) {
            SectionCard(
                title = "چک‌های ${selectedDay!!.fa()} ${MonthNames[month - 1]}",
                subtitle = if (selectedList.isEmpty()) null else "${selectedList.size.fa()} چک"
            ) {
                if (selectedList.isEmpty()) {
                    Text(
                        "در این روز سررسیدی وجود ندارد.",
                        color = c.muted,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        textAlign = TextAlign.Center
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        selectedList.forEach { ch ->
                            ChequeCard(
                                cheque = ch,
                                onEdit = { onEdit(ch) },
                                onDelete = { onDelete(ch) },
                                onStatus = { onStatus(ch, it) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    val c = Tobax.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, fontSize = 11.sp, color = c.muted)
    }
}

@Composable
private fun CalendarHeader(title: String, onPrev: () -> Unit, onNext: () -> Unit) {
    val c = Tobax.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onPrev) { Icon(Icons.Outlined.ChevronRight, "قبلی", tint = c.text) }
        Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = c.text)
        IconButton(onClick = onNext) { Icon(Icons.Outlined.ChevronLeft, "بعدی", tint = c.text) }
    }
}

@Composable
private fun MonthGrid(
    year: Int,
    month: Int,
    selectedDay: Int?,
    today: JDate,
    dots: Map<Int, List<Color>>,
    onSelect: (Int) -> Unit
) {
    val c = Tobax.colors
    val len = monthLength(year, month)
    val offset = weekdayIndex(year, month, 1)
    val rows = (offset + len + 6) / 7

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            WeekDays.forEach {
                Text(
                    it,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.muted
                )
            }
        }
        for (r in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val day = r * 7 + col - offset + 1
                    if (day in 1..len) {
                        DayCell(
                            modifier = Modifier.weight(1f),
                            day = day,
                            selected = selectedDay == day,
                            isToday = today.y == year && today.m == month && today.d == day,
                            isFriday = col == 6,
                            dots = dots[day].orEmpty(),
                            onClick = { onSelect(day) }
                        )
                    } else {
                        Spacer(Modifier.weight(1f).aspectRatio(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    modifier: Modifier,
    day: Int,
    selected: Boolean,
    isToday: Boolean,
    isFriday: Boolean,
    dots: List<Color>,
    onClick: () -> Unit
) {
    val c = Tobax.colors
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .clip(shape)
            .background(if (selected) c.primary else Color.Transparent)
            .then(if (isToday && !selected) Modifier.border(1.dp, c.primary, shape) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                day.fa(),
                fontSize = 13.sp,
                fontWeight = if (isToday || selected) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    selected -> Color.White
                    isFriday -> c.error
                    else -> c.text
                }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.height(6.dp)) {
                dots.forEach { Box(Modifier.size(5.dp).clip(CircleShape).background(if (selected) Color.White else it)) }
            }
        }
    }
}

// ───────────────────────── اقساط ─────────────────────────

@Composable
private fun InstallmentsSection(
    plans: List<InstallmentPlan>,
    onOpen: (InstallmentPlan) -> Unit,
    onDelete: (InstallmentPlan) -> Unit
) {
    val c = Tobax.colors
    var tab by remember { mutableIntStateOf(0) } // 0: Customer, 1: Store, 2: Transaction Log

    val customerPlans = plans.filter { it.type == InstallmentType.CUSTOMER }
    val storePlans = plans.filter { it.type == InstallmentType.STORE }
    val currentPlans = when (tab) {
        0 -> customerPlans
        1 -> storePlans
        else -> emptyList()
    }

    val allPaidItems = plans.flatMap { plan ->
        plan.items.filter { it.isPaid }.map { Triple(plan, it, it.paidDateMillis ?: it.dueDateMillis) }
    }.sortedByDescending { it.third }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SegmentedChips(
            options = listOf("اقساط مشتریان (${customerPlans.size.fa()})", "اقساط فروشگاه (${storePlans.size.fa()})", "لاگ تراکنش‌ها (${allPaidItems.size.fa()})"),
            selected = tab,
            onSelect = { tab = it }
        )

        if (tab == 2) {
            SectionCard(title = "تاریخچه تراکنش‌های اقساط", subtitle = "لیست پرداخت‌ها و دریافتی‌های اقساط") {
                if (allPaidItems.isEmpty()) {
                    Text(
                        "هیچ تراکنش پرداختی ثبت نشده است.",
                        color = c.muted,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        textAlign = TextAlign.Center
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        allPaidItems.forEach { (plan, item, millis) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(c.background)
                                    .border(1.dp, c.outline, RoundedCornerShape(12.dp))
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(plan.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c.text)
                                    Text("قسط شماره ${item.installmentNumber.fa()} • ${if (plan.type == InstallmentType.CUSTOMER) "مشتری" else "فروشگاه"}", fontSize = 11.sp, color = c.muted)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(item.amount.money(), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = c.success)
                                    Text(DateUtils.formatJalali(millis).fa(), fontSize = 11.sp, color = c.muted)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (currentPlans.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.Schedule,
                    title = if (tab == 0) "طرح اقساط مشتری ثبت نشده است" else "طرح اقساط فروشگاه ثبت نشده است",
                    subtitle = "از منوی سمت راست می‌توانید طرح اقساط جدید ثبت کنید."
                )
            } else {
                currentPlans.forEach { plan ->
                    InstallmentPlanCard(plan = plan, onClick = { onOpen(plan) }, onDelete = { onDelete(plan) })
                }
            }
        }
    }
}

@Composable
private fun InstallmentPlanCard(plan: InstallmentPlan, onClick: () -> Unit, onDelete: () -> Unit) {
    val c = Tobax.colors
    val shape = RoundedCornerShape(20.dp)
    val total = plan.items.size
    val paidCount = plan.items.count { it.isPaid }
    val progress = if (total == 0) 0f else paidCount.toFloat() / total
    val next = plan.items.filter { !it.isPaid }.minByOrNull { it.dueDateMillis }
    val days = next?.let { daysUntil(it.dueDateMillis) }
    val hasOverdue = plan.items.any { !it.isPaid && daysUntil(it.dueDateMillis) < 0 }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.surface)
            .border(1.dp, c.outline, shape)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        RingProgress(
            progress = progress,
            color = if (progress >= 1f) c.success else c.primary,
            size = 62.dp,
            strokeWidth = 7.dp,
            label = "${paidCount.fa()}/${total.fa()}"
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    plan.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, false)
                )
                if (hasOverdue) {
                    Text(
                        "اقساط معوقه",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.error,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(c.error.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Text("مبلغ کل: ${plan.totalAmount.money()}", fontSize = 12.sp, color = c.muted)
            if (next == null) {
                Text("تسویه کامل شد", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = c.success)
            } else {
                Text(
                    "قسط بعدی: ${DateUtils.formatJalali(next.dueDateMillis).fa()} • ${dueText(days ?: 0L)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if ((days ?: 0L) < 0) c.error else c.primary
                )
            }
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Outlined.Delete, "حذف", tint = c.error)
        }
    }
}

@Composable
private fun InstallmentDetailSheet(
    plan: InstallmentPlan,
    onDismiss: () -> Unit,
    onTogglePaid: (Long, Boolean) -> Unit,
    onAddInstallmentItem: (Long, Long, Long) -> Unit
) {
    val c = Tobax.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sorted = plan.items.sortedBy { it.dueDateMillis }
    val paidCount = sorted.count { it.isPaid }
    val remaining = sorted.filter { !it.isPaid }.sumOf { it.amount }

    var selectedItemIds by remember { mutableStateOf(setOf<Long>()) }
    var showAddItemDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(plan.title, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = c.text)
                TextButton(onClick = { showAddItemDialog = true }) {
                    Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("افزودن قسط", fontSize = 12.sp)
                }
            }
            Text(
                "${paidCount.fa()} از ${sorted.size.fa()} قسط پرداخت شده • باقی‌مانده ${remaining.money()}",
                fontSize = 12.sp,
                color = c.muted
            )
            LinearProgressIndicator(
                progress = { if (sorted.isEmpty()) 0f else paidCount.toFloat() / sorted.size },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                color = c.success,
                trackColor = c.outline
            )
            Spacer(Modifier.height(4.dp))

            sorted.forEach { item ->
                val isSelected = item.id in selectedItemIds
                val days = daysUntil(item.dueDateMillis)
                val tag = when {
                    item.isPaid -> "پرداخت شده"
                    days < 0 -> "عقب‌افتاده"
                    else -> dueText(days)
                }
                val tagColor = when {
                    item.isPaid -> c.success
                    days < 0 -> c.error
                    days <= 3 -> Amber
                    else -> c.muted
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) c.primary.copy(alpha = 0.08f) else c.background)
                        .border(1.dp, if (isSelected) c.primary else c.outline, RoundedCornerShape(14.dp))
                        .clickable {
                            if (!item.isPaid) {
                                selectedItemIds = if (isSelected) selectedItemIds - item.id else selectedItemIds + item.id
                            } else {
                                onTogglePaid(item.id, false)
                            }
                        }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(if (item.isPaid || isSelected) c.success else Color.Transparent)
                            .border(2.dp, if (item.isPaid || isSelected) c.success else c.outline, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (item.isPaid || isSelected) Icon(Icons.Outlined.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("قسط شماره ${item.installmentNumber.fa()}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c.text)
                        Text("سررسید: ${DateUtils.formatJalali(item.dueDateMillis).fa()}", fontSize = 12.sp, color = c.muted)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(item.amount.money(), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (item.isPaid) c.success else c.primary)
                        Text(
                            tag,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = tagColor,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(tagColor.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (selectedItemIds.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        selectedItemIds.forEach { id ->
                            onTogglePaid(id, true)
                        }
                        selectedItemIds = emptySet()
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.success)
                ) {
                    Icon(Icons.Outlined.CheckCircle, null)
                    Spacer(Modifier.width(8.dp))
                    Text("پرداخت ${selectedItemIds.size.fa()} قسط انتخاب‌شده", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }

    if (showAddItemDialog) {
        var amtStr by remember { mutableStateOf("") }
        var dueMillis by remember { mutableStateOf(System.currentTimeMillis() + 86400000L * 30) }
        var showDatePicker by remember { mutableStateOf(false) }

        if (showDatePicker) {
            JalaliDatePickerDialog(
                initialMillis = dueMillis,
                onDismiss = { showDatePicker = false },
                onConfirm = { dueMillis = it; showDatePicker = false }
            )
        }

        AlertDialog(
            onDismissRequest = { showAddItemDialog = false },
            containerColor = c.surface,
            title = { Text("افزودن قسط جدید به طرح", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FormField(amtStr, { amtStr = FormatUtils.digitsOnly(it, 15) }, "مبلغ قسط (تومان)", Modifier.fillMaxWidth(), number = true)
                    DateField(label = "تاریخ سررسید", millis = dueMillis, onClick = { showDatePicker = true })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amtStr.toLongOrNull()
                        if (amt != null && amt > 0) {
                            onAddInstallmentItem(plan.id, amt, dueMillis)
                            showAddItemDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary)
                ) { Text("افزودن") }
            },
            dismissButton = { TextButton(onClick = { showAddItemDialog = false }) { Text("انصراف") } }
        )
    }
}

// ───────────────────────── فرم‌ها و دیالوگ‌ها ─────────────────────────

@Composable
private fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = Tobax.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        shape = RoundedCornerShape(24.dp),
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel, color = c.error) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
private fun DateField(label: String, millis: Long, onClick: () -> Unit) {
    val c = Tobax.colors
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, c.outline, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(Icons.Outlined.CalendarMonth, null, tint = c.primary)
        Column(modifier = Modifier.weight(1f)) {
            Text(label, fontSize = 11.sp, color = c.muted)
            Text(DateUtils.formatJalali(millis).fa(), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c.text)
        }
    }
}

@Composable
private fun JalaliDatePickerDialog(
    initialMillis: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val c = Tobax.colors
    val today = remember { millisToJalali(System.currentTimeMillis()) }
    val initial = remember(initialMillis) { millisToJalali(initialMillis) }
    var year by remember { mutableStateOf(initial.y) }
    var month by remember { mutableStateOf(initial.m) }
    var day by remember { mutableStateOf(initial.d) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        shape = RoundedCornerShape(24.dp),
        title = { Text("انتخاب تاریخ", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CalendarHeader(
                    title = "سال ${year.fa()}",
                    onPrev = { year -= 1 },
                    onNext = { year += 1 }
                )
                CalendarHeader(
                    title = MonthNames[month - 1],
                    onPrev = { month = if (month == 1) 12 else month - 1 },
                    onNext = { month = if (month == 12) 1 else month + 1 }
                )
                MonthGrid(
                    year = year,
                    month = month,
                    selectedDay = minOf(day, monthLength(year, month)),
                    today = today,
                    dots = emptyMap(),
                    onSelect = { day = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(jalaliToMillis(year, month, minOf(day, monthLength(year, month)))) },
                colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = Color.White)
            ) { Text("تأیید") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = {
                    year = today.y; month = today.m; day = today.d
                }) { Text("امروز") }
                TextButton(onClick = onDismiss) { Text("انصراف") }
            }
        }
    )
}

@Composable
private fun FormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    number: Boolean = false,
    singleLine: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text),
        modifier = modifier
    )
}

@Composable
private fun ChequeFormDialog(
    initialCheque: Cheque?,
    defaultType: ChequeType,
    onDismiss: () -> Unit,
    onSave: (Cheque) -> Unit
) {
    val c = Tobax.colors
    val context = LocalContext.current

    var type by remember { mutableStateOf(initialCheque?.type ?: defaultType) }
    var amount by remember { mutableStateOf(initialCheque?.amount?.toString() ?: "") }
    var chequeNumber by remember { mutableStateOf(initialCheque?.chequeNumber ?: "") }
    var bankName by remember { mutableStateOf(initialCheque?.bankName ?: "") }
    var branch by remember { mutableStateOf(initialCheque?.branch ?: "") }
    var accountNumber by remember { mutableStateOf(initialCheque?.accountNumber ?: "") }
    var personName by remember { mutableStateOf(initialCheque?.personName ?: "") }
    var note by remember { mutableStateOf(initialCheque?.note ?: "") }
    var dueDateMillis by remember {
        mutableStateOf(initialCheque?.dueDateMillis ?: (System.currentTimeMillis() + 86_400_000L * 7))
    }
    var showPicker by remember { mutableStateOf(false) }

    if (showPicker) {
        JalaliDatePickerDialog(
            initialMillis = dueDateMillis,
            onDismiss = { showPicker = false },
            onConfirm = {
                dueDateMillis = it
                showPicker = false
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        shape = RoundedCornerShape(24.dp),
        title = { Text(if (initialCheque == null) "ثبت چک جدید" else "ویرایش چک", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TypeTile("دریافتی", Icons.Outlined.CallReceived, c.success, type == ChequeType.RECEIVED, Modifier.weight(1f)) {
                        type = ChequeType.RECEIVED
                    }
                    TypeTile("داده شده", Icons.Outlined.CallMade, GivenColor, type == ChequeType.GIVEN, Modifier.weight(1f)) {
                        type = ChequeType.GIVEN
                    }
                }

                FormField(
                    value = amount,
                    onValueChange = { amount = FormatUtils.digitsOnly(it, 15) },
                    label = "مبلغ (تومان)",
                    number = true,
                    modifier = Modifier.fillMaxWidth()
                )
                amount.toLongOrNull()?.takeIf { it > 0 }?.let {
                    Text(it.money(), fontSize = 12.sp, color = c.primary, fontWeight = FontWeight.Bold)
                }

                FormField(chequeNumber, { chequeNumber = it }, "شماره چک", Modifier.fillMaxWidth())
                FormField(bankName, { bankName = it }, "نام بانک", Modifier.fillMaxWidth())

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FormField(branch, { branch = it }, "شعبه", Modifier.weight(1f))
                    FormField(accountNumber, { accountNumber = it }, "شماره حساب", Modifier.weight(1f))
                }

                FormField(
                    personName,
                    { personName = it },
                    if (type == ChequeType.RECEIVED) "نام صادرکننده چک" else "نام دریافت‌کننده چک",
                    Modifier.fillMaxWidth()
                )

                DateField(label = "تاریخ سررسید", millis = dueDateMillis, onClick = { showPicker = true })

                FormField(note, { note = it }, "توضیحات / یادداشت", Modifier.fillMaxWidth(), singleLine = false)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amount.toLongOrNull()
                    if (amt == null || amt <= 0 || bankName.isBlank() || chequeNumber.isBlank() || personName.isBlank()) {
                        Toast.makeText(context, "لطفاً مبلغ، شماره چک، نام بانک و طرف حساب را وارد کنید", Toast.LENGTH_SHORT).show()
                    } else {
                        onSave(
                            Cheque(
                                id = initialCheque?.id ?: 0L,
                                type = type,
                                amount = amt,
                                chequeNumber = chequeNumber,
                                bankName = bankName,
                                branch = branch,
                                accountNumber = accountNumber,
                                issueDateMillis = initialCheque?.issueDateMillis ?: System.currentTimeMillis(),
                                dueDateMillis = dueDateMillis,
                                personName = personName,
                                status = initialCheque?.status ?: ChequeStatus.PENDING,
                                note = note
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = Color.White)
            ) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
private fun TypeTile(
    label: String,
    icon: ImageVector,
    color: Color,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val c = Tobax.colors
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(if (selected) color.copy(alpha = 0.15f) else Color.Transparent)
            .border(1.dp, if (selected) color else c.outline, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = if (selected) color else c.muted, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (selected) color else c.muted)
    }
}

@Composable
private fun InstallmentFormDialog(
    defaultType: InstallmentType,
    onDismiss: () -> Unit,
    onSave: (String, Long, Int, Long, String, InstallmentType) -> Unit
) {
    val c = Tobax.colors
    val context = LocalContext.current

    var title by remember { mutableStateOf("") }
    var totalAmount by remember { mutableStateOf("") }
    var countStr by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(defaultType) }
    var startMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var showPicker by remember { mutableStateOf(false) }

    if (showPicker) {
        JalaliDatePickerDialog(
            initialMillis = startMillis,
            onDismiss = { showPicker = false },
            onConfirm = {
                startMillis = it
                showPicker = false
            }
        )
    }

    val total = totalAmount.toLongOrNull()
    val count = countStr.toIntOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        shape = RoundedCornerShape(24.dp),
        title = { Text("ثبت طرح اقساط جدید", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == InstallmentType.CUSTOMER,
                        onClick = { type = InstallmentType.CUSTOMER },
                        label = { Text("اقساط مشتری") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = type == InstallmentType.STORE,
                        onClick = { type = InstallmentType.STORE },
                        label = { Text("اقساط فروشگاه") },
                        modifier = Modifier.weight(1f)
                    )
                }

                FormField(title, { title = it }, "نام مشتری / عنوان قسط", Modifier.fillMaxWidth())
                FormField(
                    totalAmount,
                    { totalAmount = FormatUtils.digitsOnly(it, 15) },
                    "مبلغ کل (تومان)",
                    Modifier.fillMaxWidth(),
                    number = true
                )
                FormField(
                    countStr,
                    { countStr = FormatUtils.digitsOnly(it, 3) },
                    "تعداد اقساط",
                    Modifier.fillMaxWidth(),
                    number = true
                )
                DateField(label = "تاریخ قسط اول", millis = startMillis, onClick = { showPicker = true })
                FormField(note, { note = it }, "توضیحات", Modifier.fillMaxWidth(), singleLine = false)

                if (total != null && total > 0 && count != null && count > 0) {
                    val last = addMonths(millisToJalali(startMillis), count - 1)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(c.primary.copy(alpha = 0.10f))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("پیش‌نمایش (تقریبی)", fontSize = 11.sp, color = c.muted)
                        Text("هر قسط حدود ${(total / count).money()}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = c.text)
                        Text(
                            "آخرین سررسید: ${last.d.fa()} ${MonthNames[last.m - 1]} ${last.y.fa()}",
                            fontSize = 12.sp,
                            color = c.primary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank() || total == null || total <= 0 || count == null || count <= 0) {
                        Toast.makeText(context, "لطفاً اطلاعات را به درستی وارد کنید", Toast.LENGTH_SHORT).show()
                    } else {
                        onSave(title, total, count, startMillis, note, type)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = Color.White)
            ) { Text("ثبت و تاریخ‌گذاری اقساط") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}