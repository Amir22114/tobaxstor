package com.example.tobax.ui.finance

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tobax.data.local.db.dao.SaleDao
import com.example.tobax.data.local.db.dao.SupplierDao
import com.example.tobax.domain.model.Cheque
import com.example.tobax.domain.model.ChequeStatus
import com.example.tobax.domain.model.ChequeType
import com.example.tobax.domain.model.InstallmentPlan
import com.example.tobax.domain.model.InstallmentType
import com.example.tobax.domain.repository.ChequeRepository
import com.example.tobax.domain.repository.FinanceRepository
import com.example.tobax.domain.repository.FinanceType
import com.example.tobax.domain.repository.InstallmentRepository
import com.example.tobax.util.DateRange
import com.example.tobax.util.Jalali
import com.example.tobax.util.RangePreset
import com.example.tobax.util.en
import com.example.tobax.util.fa
import com.example.tobax.util.money
import com.example.tobax.util.presetRange
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.util.Locale
import javax.inject.Inject

enum class ReportTab(val label: String) {
    SALES_PURCHASES("فروش و خرید"),
    CHEQUES_INSTALLMENTS("چک و اقساط"),
    EXPENSES("گزارش هزینه‌ها"),
    COMPARE("مقایسه جامع")
}

data class ReportFilter(
    val preset: RangePreset = RangePreset.MONTH,
    val tab: ReportTab = ReportTab.SALES_PURCHASES,
    val fromText: String = "",
    val toText: String = ""
)

data class CategoryShare(val name: String, val amount: Long, val fraction: Float)

data class SalesPurchasesReport(
    val salesTotal: Long = 0,
    val salesCount: Int = 0,
    val purchasesTotal: Long = 0,
    val purchasesCount: Int = 0,
    val supplierPaymentsTotal: Long = 0
)

data class ChequeSummary(
    val totalCount: Int = 0,
    val totalAmount: Long = 0,
    val pendingCount: Int = 0,
    val pendingAmount: Long = 0,
    val cashedCount: Int = 0,
    val cashedAmount: Long = 0,
    val rejectedCount: Int = 0,
    val rejectedAmount: Long = 0
)

data class InstallmentSummary(
    val totalPlans: Int = 0,
    val storePlansCount: Int = 0,
    val customerPlansCount: Int = 0,
    val totalAmount: Long = 0,
    val paidAmount: Long = 0,
    val remainingAmount: Long = 0,
    val paidItemsCount: Int = 0,
    val totalItemsCount: Int = 0
)

data class ChequesInstallmentsReport(
    val receivedCheques: ChequeSummary = ChequeSummary(),
    val givenCheques: ChequeSummary = ChequeSummary(),
    val installments: InstallmentSummary = InstallmentSummary()
)

data class ReportData(
    val valid: Boolean = true,
    val expenseTotal: Long = 0,
    val miscIncome: Long = 0,
    val shares: List<CategoryShare> = emptyList(),
    val salesPurchases: SalesPurchasesReport = SalesPurchasesReport(),
    val chequesInstallments: ChequesInstallmentsReport = ChequesInstallmentsReport()
) {
    val salesTotal: Long get() = salesPurchases.salesTotal
    val purchasesTotal: Long get() = salesPurchases.purchasesTotal
    val incomeTotal: Long get() = miscIncome + salesTotal
    val totalOutflow: Long get() = expenseTotal + purchasesTotal
    val net: Long get() = incomeTotal - totalOutflow
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FinanceReportsViewModel @Inject constructor(
    private val repo: FinanceRepository,
    private val saleDao: SaleDao,
    private val supplierDao: SupplierDao,
    private val chequeRepository: ChequeRepository,
    private val installmentRepository: InstallmentRepository
) : ViewModel() {

    private val _filter = MutableStateFlow(
        ReportFilter(
            fromText = Jalali.format(Jalali.today()),
            toText = Jalali.format(Jalali.today())
        )
    )
    val filter: StateFlow<ReportFilter> = _filter.asStateFlow()

    private fun resolve(f: ReportFilter): DateRange? {
        if (f.preset != RangePreset.CUSTOM) return presetRange(f.preset)
        val from = Jalali.parse(f.fromText) ?: return null
        val to = Jalali.parse(f.toText) ?: return null
        val r = DateRange(Jalali.startOf(from), Jalali.endOf(to))
        return if (r.from <= r.to) r else null
    }

    val data: StateFlow<ReportData> = _filter.flatMapLatest { f ->
        val r = resolve(f) ?: return@flatMapLatest flowOf(ReportData(valid = false))

        // combine فقط تا ۵ جریان را با نوع مشخص می‌پذیرد؛ برای همین
        // جریان‌های چک دریافتی، چک پرداختی و اقساط اول با هم ترکیب می‌شوند.
        val chequesAndPlans = combine(
            chequeRepository.observeCheques(ChequeType.RECEIVED),
            chequeRepository.observeCheques(ChequeType.GIVEN),
            installmentRepository.observePlans()
        ) { received, given, plans -> Triple(received, given, plans) }

        val salesPurchasesFlow = flow {
            val sTotal = saleDao.salesTotal(r.from, r.to)
            val sCount = saleDao.salesCount(r.from, r.to)
            val pTotal = supplierDao.purchasesTotal(r.from, r.to)
            val pCount = supplierDao.purchasesCount(r.from, r.to)
            val payTotal = supplierDao.supplierPaymentsTotal(r.from, r.to)
            emit(SalesPurchasesReport(sTotal, sCount, pTotal, pCount, payTotal))
        }

        combine(
            repo.observeEntries(r.from, r.to),
            repo.observeCategories(),
            chequesAndPlans,
            salesPurchasesFlow
        ) { entries, cats, chequesPlans, spReport ->
            val recCheques = chequesPlans.first
            val givCheques = chequesPlans.second
            val plans = chequesPlans.third

            val names = cats.associate { it.id to it.name }
            val expenses = entries.filter { it.type == FinanceType.EXPENSE }
            val totalExpenses = expenses.sumOf { it.amount }
            val shares = expenses.groupBy { it.categoryId }
                .map { (id, list) -> (names[id] ?: "نامشخص") to list.sumOf { it.amount } }
                .sortedByDescending { it.second }
                .map { (name, amt) ->
                    CategoryShare(name, amt, if (totalExpenses > 0) amt.toFloat() / totalExpenses else 0f)
                }

            val chInstReport = ChequesInstallmentsReport(
                receivedCheques = buildChequeSummary(recCheques),
                givenCheques = buildChequeSummary(givCheques),
                installments = buildInstallmentSummary(plans)
            )

            ReportData(
                valid = true,
                expenseTotal = totalExpenses,
                miscIncome = entries.filter { it.type == FinanceType.INCOME }.sumOf { it.amount },
                shares = shares,
                salesPurchases = spReport,
                chequesInstallments = chInstReport
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportData())

    fun setPreset(p: RangePreset) = _filter.update { it.copy(preset = p) }
    fun setTab(t: ReportTab) = _filter.update { it.copy(tab = t) }
    fun setFrom(text: String) = _filter.update { it.copy(fromText = text.en()) }
    fun setTo(text: String) = _filter.update { it.copy(toText = text.en()) }

    private fun buildChequeSummary(cheques: List<Cheque>): ChequeSummary {
        val pending = cheques.filter { it.status == ChequeStatus.PENDING }
        val cashed = cheques.filter { it.status == ChequeStatus.CLEARED }
        val rejected = cheques.filter { it.status == ChequeStatus.RETURNED }
        return ChequeSummary(
            totalCount = cheques.size,
            totalAmount = cheques.sumOf { it.amount },
            pendingCount = pending.size,
            pendingAmount = pending.sumOf { it.amount },
            cashedCount = cashed.size,
            cashedAmount = cashed.sumOf { it.amount },
            rejectedCount = rejected.size,
            rejectedAmount = rejected.sumOf { it.amount }
        )
    }

    private fun buildInstallmentSummary(plans: List<InstallmentPlan>): InstallmentSummary {
        val storePlans = plans.filter { it.type == InstallmentType.STORE }
        val customerPlans = plans.filter { it.type == InstallmentType.CUSTOMER }
        val totalAmount = plans.sumOf { it.totalAmount }
        val allItems = plans.flatMap { it.items }
        val paidItems = allItems.filter { it.isPaid }
        val paidAmount = paidItems.sumOf { it.amount }
        val remainingAmount = (totalAmount - paidAmount).coerceAtLeast(0L)
        return InstallmentSummary(
            totalPlans = plans.size,
            storePlansCount = storePlans.size,
            customerPlansCount = customerPlans.size,
            totalAmount = totalAmount,
            paidAmount = paidAmount,
            remainingAmount = remainingAmount,
            paidItemsCount = paidItems.size,
            totalItemsCount = allItems.size
        )
    }
}

@Composable
fun FinanceReportsScreen(
    onBack: () -> Unit,
    vm: FinanceReportsViewModel = hiltViewModel()
) {
    val f by vm.filter.collectAsState()
    val d by vm.data.collectAsState()

    FinanceFrame(title = "گزارش‌های جامع مالی", onBack = onBack) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReportTab.values().forEach { t -> Chip(t.label, f.tab == t) { vm.setTab(t) } }
        }
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RangePreset.values().forEach { p -> Chip(p.label, f.preset == p) { vm.setPreset(p) } }
        }
        if (f.preset == RangePreset.CUSTOM) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Field("از تاریخ", f.fromText.fa(), Modifier.weight(1f)) { vm.setFrom(it) }
                Field("تا تاریخ", f.toText.fa(), Modifier.weight(1f)) { vm.setTo(it) }
            }
        }

        if (!d.valid) {
            Text("بازهٔ تاریخ معتبر نیست.", color = FC.Red)
        } else {
            when (f.tab) {
                ReportTab.SALES_PURCHASES -> SalesPurchasesReportView(d, Modifier.weight(1f))
                ReportTab.CHEQUES_INSTALLMENTS -> ChequesInstallmentsReportView(d, Modifier.weight(1f))
                ReportTab.EXPENSES -> ExpenseReport(d, Modifier.weight(1f))
                ReportTab.COMPARE -> CompareReport(d, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SalesPurchasesReportView(d: ReportData, modifier: Modifier) {
    val sp = d.salesPurchases
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Panel(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("تراکنش‌های فروش", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("تعداد: ${sp.salesCount.fa()}", color = FC.Muted, fontSize = 13.sp)
            }
            Spacer(Modifier.height(6.dp))
            Text("جمع فروش در بازه", color = FC.Muted, fontSize = 12.sp)
            Text(sp.salesTotal.money(), color = FC.Green, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }

        Panel(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("خرید از تامین‌کنندگان", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("تعداد: ${sp.purchasesCount.fa()}", color = FC.Muted, fontSize = 13.sp)
            }
            Spacer(Modifier.height(6.dp))
            Text("جمع خرید در بازه", color = FC.Muted, fontSize = 12.sp)
            Text(sp.purchasesTotal.money(), color = FC.Teal, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            LineItem("مجموع پرداختی به تامین‌کنندگان", sp.supplierPaymentsTotal, FC.Ink)
        }

        Panel(Modifier.fillMaxWidth()) {
            Text("خلاصه نسبتی فروش به خرید", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(Modifier.height(8.dp))
            val max = maxOf(sp.salesTotal, sp.purchasesTotal, 1L).toFloat()
            Text("فروش", color = FC.Green, fontSize = 12.sp)
            Bar(sp.salesTotal / max, FC.Green)
            Text("خرید از تامین‌کنندگان", color = FC.Teal, fontSize = 12.sp)
            Bar(sp.purchasesTotal / max, FC.Teal)
        }
    }
}

@Composable
private fun ChequesInstallmentsReportView(d: ReportData, modifier: Modifier) {
    val ci = d.chequesInstallments
    val rec = ci.receivedCheques
    val giv = ci.givenCheques
    val inst = ci.installments

    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Panel(Modifier.fillMaxWidth()) {
            Text("چک‌های دریافتی از مشتریان", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(6.dp))
            LineItem("تعداد کل چک‌های دریافتی", rec.totalCount.toLong(), FC.Ink)
            LineItem("جمع مبلغ چک‌های دریافتی", rec.totalAmount, FC.Green, bold = true)
            Spacer(Modifier.height(6.dp))
            LineItem("در جریان (سررسید نشده)", rec.pendingAmount, FC.Muted)
            LineItem("پاس‌شده", rec.cashedAmount, FC.Green)
            LineItem("برگشتی", rec.rejectedAmount, FC.Red)
        }

        Panel(Modifier.fillMaxWidth()) {
            Text("چک‌های پرداختی به تامین‌کنندگان", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(6.dp))
            LineItem("تعداد کل چک‌های پرداختی", giv.totalCount.toLong(), FC.Ink)
            LineItem("جمع مبلغ چک‌های پرداختی", giv.totalAmount, FC.Red, bold = true)
            Spacer(Modifier.height(6.dp))
            LineItem("در جریان", giv.pendingAmount, FC.Muted)
            LineItem("پاس‌شده", giv.cashedAmount, FC.Teal)
            LineItem("برگشتی", giv.rejectedAmount, FC.Red)
        }

        Panel(Modifier.fillMaxWidth()) {
            Text("قراردادهای اقساطی", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(6.dp))
            LineItem("تعداد قراردادها", inst.totalPlans.toLong(), FC.Ink)
            LineItem("مجموع کل مبلغ اقساط", inst.totalAmount, FC.Ink, bold = true)
            LineItem("مبلغ پرداخت‌شده", inst.paidAmount, FC.Green)
            LineItem("مانده اقساط", inst.remainingAmount, FC.Red, bold = true)
            Spacer(Modifier.height(6.dp))
            val instFraction = if (inst.totalAmount > 0) inst.paidAmount.toFloat() / inst.totalAmount else 0f
            Bar(instFraction, FC.Green)
            Text(
                "${(instFraction * 100).toInt().fa()}٪ از کل اقساط تسویه شده است (${inst.paidItemsCount.fa()} از ${inst.totalItemsCount.fa()} قسط)",
                color = FC.Muted,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun ExpenseReport(d: ReportData, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Panel(Modifier.fillMaxWidth()) {
            Text("جمع هزینه در بازه", color = FC.Muted)
            Text(d.expenseTotal.money(), color = FC.Red, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (d.shares.isEmpty()) item { Text("هزینه‌ای در این بازه ثبت نشده است.", color = FC.Muted) }
            items(d.shares, key = { it.name }) { s ->
                Panel(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(s.name, fontWeight = FontWeight.Bold)
                        Text(s.amount.money())
                    }
                    Bar(s.fraction, FC.Teal)
                    Text(
                        "${"%.0f".format(Locale.US, s.fraction * 100).fa()}٪ از کل هزینه‌ها",
                        color = FC.Muted,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun CompareReport(d: ReportData, modifier: Modifier) {
    val max = maxOf(d.incomeTotal, d.totalOutflow, 1L).toFloat()
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Panel(Modifier.fillMaxWidth()) {
            Text("ورودی مالی (درآمدها)", color = FC.Green, fontWeight = FontWeight.Bold)
            Bar(d.incomeTotal / max, FC.Green)
            Text(d.incomeTotal.money(), color = FC.Green, fontWeight = FontWeight.Bold)
            Box(Modifier.height(10.dp))
            Text("خروجی مالی (خرید و هزینه‌ها)", color = FC.Red, fontWeight = FontWeight.Bold)
            Bar(d.totalOutflow / max, FC.Red)
            Text(d.totalOutflow.money(), color = FC.Red, fontWeight = FontWeight.Bold)
        }

        Panel(Modifier.fillMaxWidth()) {
            Text("ریز درآمدها و هزینه‌ها", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(Modifier.height(6.dp))
            LineItem("درآمد حاصل از فروش", d.salesTotal, FC.Ink)
            LineItem("درآمدهای متفرقه", d.miscIncome, FC.Ink)
            LineItem("خرید از تامین‌کنندگان", d.purchasesTotal, FC.Ink)
            LineItem("هزینه‌های جاری", d.expenseTotal, FC.Ink)
            LineItem(
                if (d.net >= 0) "تراز/سود خالص" else "زیان/کسری خالص",
                d.net,
                if (d.net >= 0) FC.Green else FC.Red,
                bold = true
            )
        }

        Panel(Modifier.fillMaxWidth()) {
            Text("خلاصه تعهدات درجریان", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(Modifier.height(6.dp))
            LineItem("چک‌های دریافتی درجریان", d.chequesInstallments.receivedCheques.pendingAmount, FC.Green)
            LineItem("چک‌های پرداختی درجریان", d.chequesInstallments.givenCheques.pendingAmount, FC.Red)
            LineItem("مانده اقساط پرداختی/دریافتی", d.chequesInstallments.installments.remainingAmount, FC.Muted)
        }
    }
}

@Composable
private fun LineItem(label: String, amount: Long, color: Color, bold: Boolean = false) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = if (bold) color else FC.Muted, fontWeight = if (bold) FontWeight.Bold else null, fontSize = 13.sp)
        Text(amount.money(), color = color, fontWeight = if (bold) FontWeight.Bold else null, fontSize = 13.sp)
    }
}

@Composable
private fun Bar(fraction: Float, color: Color) {
    Box(
        Modifier
            .padding(vertical = 6.dp)
            .fillMaxWidth()
            .height(10.dp)
            .clip(CircleShape)
            .background(FC.Line)
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0.02f, 1f))
                .fillMaxHeight()
                .clip(CircleShape)
                .background(color)
        )
    }
}