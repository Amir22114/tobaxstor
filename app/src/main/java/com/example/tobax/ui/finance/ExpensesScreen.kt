package com.example.tobax.ui.finance

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tobax.domain.repository.FinanceEntry
import com.example.tobax.domain.repository.FinanceRepository
import com.example.tobax.domain.repository.FinanceType
import com.example.tobax.util.Jalali
import com.example.tobax.util.fa
import com.example.tobax.util.money
import com.example.tobax.util.monthRange
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class EntryFilter(val label: String) {
    ALL("همه"),
    EXPENSE("هزینه‌ها"),
    INCOME("درآمدها")
}

data class EntryRow(
    val entry: FinanceEntry,
    val categoryName: String,
    val dateText: String
)

data class ExpensesUiState(
    val year: Int = 0,
    val month: Int = 1,
    val filter: EntryFilter = EntryFilter.ALL,
    val rows: List<EntryRow> = emptyList(),
    val expenseTotal: Long = 0,
    val incomeTotal: Long = 0,
    /** Store expenses of the month grouped by category (water, electricity, rent, ...) */
    val storeSlices: List<ChartSlice> = emptyList(),
    /** Misc expenses of the month grouped by the note (what the money was spent on) */
    val miscSlices: List<ChartSlice> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ExpensesViewModel @Inject constructor(
    private val repo: FinanceRepository
) : ViewModel() {

    private val today = Jalali.today()
    private val month = MutableStateFlow(today.y to today.m)
    private val filter = MutableStateFlow(EntryFilter.ALL)

    private val entries = month.flatMapLatest { (y, m) ->
        val r = monthRange(y, m)
        repo.observeEntries(r.from, r.to)
    }

    val state: StateFlow<ExpensesUiState> = combine(
        month, filter, repo.observeCategories(), entries
    ) { ym, f, cats, list ->
        val names = cats.associate { it.id to it.name }
        val shown = list.filter {
            when (f) {
                EntryFilter.ALL -> true
                EntryFilter.EXPENSE -> it.type == FinanceType.EXPENSE
                EntryFilter.INCOME -> it.type == FinanceType.INCOME
            }
        }
        val expenses = list.filter { it.type == FinanceType.EXPENSE }

        val storeSlices = expenses
            .filter {
                val n = names[it.categoryId].orEmpty()
                !isMiscCategory(n) && !isNonStoreCategory(n)
            }
            .groupBy { names[it.categoryId] ?: "نامشخص" }
            .map { (name, items) -> ChartSlice(name, items.sumOf { e -> e.amount }) }
            .sortedByDescending { it.amount }

        val miscSlices = expenses
            .filter { isMiscCategory(names[it.categoryId].orEmpty()) }
            .groupBy { it.note.trim().ifBlank { "بدون توضیح" } }
            .map { (note, items) -> ChartSlice(note, items.sumOf { e -> e.amount }) }
            .sortedByDescending { it.amount }

        ExpensesUiState(
            year = ym.first,
            month = ym.second,
            filter = f,
            rows = shown.map {
                EntryRow(it, names[it.categoryId] ?: "نامشخص", Jalali.format(Jalali.fromMillis(it.dateMillis)))
            },
            expenseTotal = expenses.sumOf { it.amount },
            incomeTotal = list.filter { it.type == FinanceType.INCOME }.sumOf { it.amount },
            storeSlices = storeSlices,
            miscSlices = miscSlices
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        ExpensesUiState(year = today.y, month = today.m)
    )

    fun shiftMonth(delta: Int) {
        month.update { (y, m) ->
            var ny = y
            var nm = m + delta
            if (nm > 12) { nm = 1; ny++ } else if (nm < 1) { nm = 12; ny-- }
            ny to nm
        }
    }

    fun setFilter(f: EntryFilter) { filter.value = f }
}

/**
 * Drawer: "categories" -> onCategories, "reports" -> onReports,
 * expense items (store_*, ads, tax, insurance, misc) -> onAdd,
 * staff items ("staff_add", "staff_salary", ...) -> onMenuAction(key).
 *
 * staff: employee count and this month's advances. Pass it from your staff module;
 * the default shows zeros.
 */
@Composable
fun ExpensesScreen(
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onCategories: () -> Unit,
    onReports: () -> Unit,
    onMenuAction: (String) -> Unit = {},
    staff: StaffSummary = StaffSummary(),
    vm: ExpensesViewModel = hiltViewModel()
) {
    val s by vm.state.collectAsState()
    val net = s.incomeTotal - s.expenseTotal

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val drawerOpen = drawerState.targetValue == DrawerValue.Open
    val blurRadius by animateDpAsState(if (drawerOpen) 14.dp else 0.dp, label = "blur")

    BackHandler(enabled = drawerState.isOpen) { scope.launch { drawerState.close() } }

    // RTL → the drawer opens from the right side
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            scrimColor = Color(0x66000000),
            drawerContent = {
                ModalDrawerSheet(
                    drawerShape = RectangleShape,
                    drawerContainerColor = Color.Transparent,
                    drawerTonalElevation = 0.dp
                ) {
                    FinanceDrawerContent { key ->
                        scope.launch { drawerState.close() }
                        when {
                            key == "categories" -> onCategories()
                            key == "reports" -> onReports()
                            // expense items (store_*, ads, tax, insurance, misc) open the entry form
                            key.startsWith("staff_") -> onMenuAction(key)
                            else -> onAdd()
                        }
                    }
                }
            }
        ) {
            // Content is blurred while the glass menu is open (blur works on Android 12+)
            Box(Modifier.blur(blurRadius)) {
                FinanceFrame(
                    title = "هزینه‌ها و درآمدها",
                    onBack = onBack,
                    onMenu = { scope.launch { drawerState.open() } }
                ) {
                    // The whole dashboard scrolls; action buttons stay fixed at the bottom
                    LazyColumn(
                        Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Month switcher
                        item {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .glass(RoundedCornerShape(16.dp)),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier
                                        .size(44.dp)
                                        .clickable { vm.shiftMonth(-1) },
                                    contentAlignment = Alignment.Center
                                ) { Icon(Icons.Default.KeyboardArrowRight, "ماه قبل", tint = FC.Text) }
                                Text(
                                    "${Jalali.monthName(s.month)} ${s.year.fa()}",
                                    Modifier.weight(1f),
                                    textAlign = TextAlign.Center,
                                    fontWeight = FontWeight.Bold
                                )
                                Box(
                                    Modifier
                                        .size(44.dp)
                                        .clickable { vm.shiftMonth(1) },
                                    contentAlignment = Alignment.Center
                                ) { Icon(Icons.Default.KeyboardArrowLeft, "ماه بعد", tint = FC.Text) }
                            }
                        }

                        // Hero summary
                        item {
                            Panel(Modifier.fillMaxWidth()) {
                                Text("موجودی خالص ماه", color = FC.Muted, fontSize = 13.sp)
                                Text(
                                    net.money(),
                                    color = if (net >= 0) FC.Green else FC.Red,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 28.sp,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                                )

                                val total = (s.expenseTotal + s.incomeTotal).coerceAtLeast(1L)
                                val frac = s.expenseTotal.toFloat() / total.toFloat()
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(CircleShape)
                                        .background(FC.Green.copy(alpha = 0.45f))
                                ) {
                                    Box(
                                        Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(frac)
                                            .clip(CircleShape)
                                            .background(FC.Red)
                                    )
                                }

                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(top = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    SummaryCell("هزینه", s.expenseTotal, FC.Red)
                                    SummaryCell("درآمد", s.incomeTotal, FC.Green)
                                }
                            }
                        }

                        // Staff overview
                        item {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatCard(
                                    "تعداد کارمندان",
                                    staff.employeeCount.fa(),
                                    FC.Teal,
                                    Modifier.weight(1f)
                                )
                                StatCard(
                                    "مساعده این ماه",
                                    staff.advanceCount.fa(),
                                    FC.Violet,
                                    Modifier.weight(1f)
                                )
                                StatCard(
                                    "جمع مساعده (تومان)",
                                    staff.advanceTotal.money(),
                                    FC.Red,
                                    Modifier.weight(1f)
                                )
                            }
                        }

                        // Store expenses chart
                        item {
                            DonutChartPanel("هزینه‌های فروشگاه", s.storeSlices)
                        }

                        // Misc expenses chart
                        item {
                            BarChartPanel(
                                title = "هزینه‌های متفرقه",
                                subtitle = "بیشترین مصارف این ماه بر اساس توضیحات ثبت",
                                slices = s.miscSlices
                            )
                        }

                        // Filter
                        item {
                            Segmented(
                                options = EntryFilter.values().map { it.label },
                                selectedIndex = s.filter.ordinal,
                                onSelect = { vm.setFilter(EntryFilter.values()[it]) }
                            )
                        }

                        if (s.rows.isEmpty()) {
                            item {
                                Text(
                                    "در این ماه موردی ثبت نشده است.",
                                    color = FC.Muted,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                        items(s.rows, key = { it.entry.id }) { row ->
                            EntryItem(row) { onEdit(row.entry.id) }
                        }
                    }

                }
            }
        }
    }
}

@Composable
private fun SummaryCell(label: String, amount: Long, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Column(Modifier.padding(start = 8.dp)) {
            Text(label, color = FC.Muted, fontSize = 12.sp)
            Text(amount.money(), color = color, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

@Composable
private fun EntryItem(row: EntryRow, onClick: () -> Unit) {
    val isExpense = row.entry.type == FinanceType.EXPENSE
    val color = if (isExpense) FC.Red else FC.Green
    Row(
        Modifier
            .fillMaxWidth()
            .glass()
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        InitialBadge(row.categoryName, color)
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        ) {
            Text(row.categoryName, fontWeight = FontWeight.Bold)
            val sub = buildString {
                append(row.dateText.fa())
                if (row.entry.note.isNotBlank()) append(" • ").append(row.entry.note)
            }
            Text(sub, color = FC.Muted, fontSize = 12.sp, maxLines = 1)
        }
        Text(
            (if (isExpense) "−" else "+") + row.entry.amount.money(),
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}