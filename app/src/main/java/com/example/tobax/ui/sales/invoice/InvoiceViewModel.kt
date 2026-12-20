package com.example.tobax.ui.sales.invoice

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.data.local.db.dao.SaleDao
import com.example.tobax.data.local.db.dao.SaleReturnSummaryRow
import com.example.tobax.data.local.db.entity.SaleWithDetails
import com.example.tobax.domain.model.BusinessException
import com.example.tobax.ui.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class InvoiceItemUi(
    val name: String,
    val quantity: Int,
    val unitPrice: Long,
    /** چند عدد از این ردیف قبلاً مرجوع شده است */
    val returnedQuantity: Int
) {
    val lineTotal: Long get() = unitPrice * quantity
}

data class InvoicePaymentUi(
    val label: String,
    val amount: Long
)

/** حسابداری یک فاکتور؛ همه‌ی ارقام به تومان */
data class InvoiceAccounting(
    val total: Long = 0,
    /** جمع دریافتی از مشتری هنگام فروش */
    val paid: Long = 0,
    /** ارزش کالاهای مرجوع‌شده */
    val returnedAmount: Long = 0,
    /** بخشی از مرجوعی که از نسیه‌ی مشتری کم شده */
    val debtReduction: Long = 0,
    /** بخشی از مرجوعی که نقداً به مشتری برگشته */
    val cashRefund: Long = 0,
    /** بخشی از مرجوعی که در تعویض به‌عنوان اعتبار به فاکتور جدید رفته */
    val exchangeCredit: Long = 0,
    /** فروش خالص = جمع فاکتور منهای مرجوعی؛ برای فاکتور ابطال‌شده صفر است */
    val netSale: Long = 0,
    val remainingDebt: Long = 0
)

data class InvoiceDetailState(
    val isLoading: Boolean = true,
    val notFound: Boolean = false,
    val saleId: String = "",
    val number: Int = 0,
    val createdAt: Long = 0,
    val customer: String = "",
    val isCancelled: Boolean = false,
    val hasReturns: Boolean = false,
    /** همه‌ی کالاهای فاکتور مرجوع شده‌اند */
    val fullyReturned: Boolean = false,
    val items: List<InvoiceItemUi> = emptyList(),
    val payments: List<InvoicePaymentUi> = emptyList(),
    val accounting: InvoiceAccounting = InvoiceAccounting()
)

@HiltViewModel
class InvoiceDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val saleDao: SaleDao,
    private val exporter: InvoiceExporter
) : ViewModel() {

    private val saleId: String = savedStateHandle.get<String>(Routes.ARG_SALE_ID).orEmpty()

    val state: StateFlow<InvoiceDetailState> = combine(
        saleDao.observeSale(saleId),
        saleDao.observeReturnSummary(saleId)
    ) { sale, returns -> sale to returns }
        .map { (sale, returns) -> buildState(sale, returns) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = InvoiceDetailState()
        )

    private val _notice = MutableStateFlow<String?>(null)

    /** پیام نتیجه‌ی ابطال یا خطا؛ بعد از نمایش با dismissNotice پاک می‌شود */
    val notice: StateFlow<String?> = _notice

    fun dismissNotice() {
        _notice.value = null
    }

    // ───────────────────────── خروجی و اشتراک‌گذاری ─────────────────────────

    private val _exporting = MutableStateFlow<ExportKind?>(null)

    /** نوع خروجی‌ای که الان در حال ساخته شدن است؛ null یعنی هیچ‌کدام */
    val exporting: StateFlow<ExportKind?> = _exporting

    private val _exportEvents = Channel<InvoiceExportEvent>(Channel.BUFFERED)

    /** وقتی فایل آماده شد، صفحه با این رویداد برنامه‌ی ارسال یا نمایش را باز می‌کند */
    val exportEvents: Flow<InvoiceExportEvent> = _exportEvents.receiveAsFlow()

    fun export(kind: ExportKind) {
        if (_exporting.value != null) return
        val current = state.value
        if (current.isLoading || current.notFound) return

        viewModelScope.launch {
            _exporting.value = kind
            try {
                val (uri, mime) = withContext(Dispatchers.IO) {
                    if (kind == ExportKind.EXCEL) {
                        exporter.createXlsx(current) to InvoiceExporter.MIME_XLSX
                    } else {
                        exporter.createPdf(current) to InvoiceExporter.MIME_PDF
                    }
                }
                _exportEvents.send(
                    InvoiceExportEvent(
                        kind = kind,
                        uri = uri,
                        mimeType = mime,
                        caption = exporter.caption(current)
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _notice.value = "ساخت فایل فاکتور انجام نشد. دوباره تلاش کنید."
            } finally {
                _exporting.value = null
            }
        }
    }

    /** ابطال کامل فاکتور؛ فقط وقتی مرجوعی ندارد. موجودی به انبار برمی‌گردد. */
    fun cancelInvoice() {
        viewModelScope.launch {
            _notice.value = try {
                val refund = saleDao.cancelSale(saleId, System.currentTimeMillis())
                if (refund > 0) {
                    "فاکتور ابطال شد و موجودی کالاها به انبار برگشت. " +
                            "مبلغ ${FormatUtils.formatAmount(refund)} تومان که از مشتری گرفته‌اید باید به او برگردانده شود."
                } else {
                    "فاکتور ابطال شد و موجودی کالاها به انبار برگشت."
                }
            } catch (e: BusinessException) {
                e.message?.takeIf { it.isNotBlank() } ?: "ابطال فاکتور انجام نشد."
            }
        }
    }

    private suspend fun buildState(
        details: SaleWithDetails?,
        returns: SaleReturnSummaryRow?
    ): InvoiceDetailState {
        if (details == null) return InvoiceDetailState(isLoading = false, notFound = true)

        val sale = details.sale

        // تعداد مرجوعی هر کالا را به ترتیب ردیف‌ها پخش می‌کنیم؛ همان ترتیبی که SaleDao حساب می‌کند
        val leftToAllocate = saleDao.returnedQuantities(sale.id)
            .associate { it.productId to it.quantity }
            .toMutableMap()

        val items = details.items.map { line ->
            val left = leftToAllocate[line.productId] ?: 0
            val take = minOf(left, line.quantity)
            leftToAllocate[line.productId] = left - take
            InvoiceItemUi(
                name = line.productName,
                quantity = line.quantity,
                unitPrice = line.unitPrice,
                returnedQuantity = take
            )
        }

        val paid = details.payments.sumOf { it.amount }
        val returnedAmount = returns?.returnedAmount ?: 0L
        val debtReduction = returns?.debtReduction ?: 0L
        val cashRefund = returns?.cashRefund ?: 0L
        val exchangeCredit = (returnedAmount - debtReduction - cashRefund).coerceAtLeast(0L)

        val remainingDebt = if (sale.isCancelled) {
            0L
        } else {
            (sale.totalAmount - paid - debtReduction).coerceAtLeast(0L)
        }

        return InvoiceDetailState(
            isLoading = false,
            saleId = sale.id,
            number = sale.invoiceNumber,
            createdAt = sale.createdAt,
            customer = details.customer?.name ?: "مشتری عمومی",
            isCancelled = sale.isCancelled,
            hasReturns = returns != null,
            fullyReturned = items.isNotEmpty() && items.all { it.returnedQuantity >= it.quantity },
            items = items,
            payments = details.payments.map {
                InvoicePaymentUi(label = paymentLabel(it.method), amount = it.amount)
            },
            accounting = InvoiceAccounting(
                total = sale.totalAmount,
                paid = paid,
                returnedAmount = returnedAmount,
                debtReduction = debtReduction,
                cashRefund = cashRefund,
                exchangeCredit = exchangeCredit,
                netSale = if (sale.isCancelled) 0L else sale.totalAmount - returnedAmount,
                remainingDebt = remainingDebt
            )
        )
    }

    private fun paymentLabel(method: String): String = when (method) {
        "Cash" -> "نقد"
        "Card" -> "کارت"
        "Transfer" -> "انتقال"
        else -> method
    }
}