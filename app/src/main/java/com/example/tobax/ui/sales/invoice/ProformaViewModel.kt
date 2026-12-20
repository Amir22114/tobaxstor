package com.example.tobax.ui.sales.invoice

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tobax.data.local.db.entity.ProformaWithItems
import com.example.tobax.data.proforma.ProformaRepository
import com.example.tobax.domain.model.PaymentMethod
import com.example.tobax.ui.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class ProformaItemUi(
    val name: String,
    val quantity: Int,
    val unitPrice: Long
) {
    val lineTotal: Long get() = unitPrice * quantity
}

data class ProformaDetailState(
    val isLoading: Boolean = true,
    val notFound: Boolean = false,
    val id: String = "",
    val number: Int = 0,
    val createdAt: Long = 0,
    val customer: String = "",
    val isConverted: Boolean = false,
    val convertedSaleId: String? = null,
    val items: List<ProformaItemUi> = emptyList(),
    val total: Long = 0
)

sealed interface ProformaEvent {
    /** پیش‌فاکتور به فاکتور تبدیل شد؛ صفحه‌ی فاکتور جدید باز می‌شود */
    data class Converted(val saleId: String) : ProformaEvent

    object Deleted : ProformaEvent
}

@HiltViewModel
class ProformaViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ProformaRepository,
    private val exporter: InvoiceExporter
) : ViewModel() {

    private val proformaId: String = savedStateHandle.get<String>(Routes.ARG_PROFORMA_ID).orEmpty()

    val state: StateFlow<ProformaDetailState> = repository.observe(proformaId)
        .map { buildState(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ProformaDetailState()
        )

    private val _working = MutableStateFlow(false)

    /** true یعنی تبدیل یا حذف در حال انجام است */
    val working: StateFlow<Boolean> = _working

    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice

    private val _events = Channel<ProformaEvent>(Channel.BUFFERED)
    val events: Flow<ProformaEvent> = _events.receiveAsFlow()

    private val _exporting = MutableStateFlow<ExportKind?>(null)
    val exporting: StateFlow<ExportKind?> = _exporting

    private val _exportEvents = Channel<InvoiceExportEvent>(Channel.BUFFERED)
    val exportEvents: Flow<InvoiceExportEvent> = _exportEvents.receiveAsFlow()

    fun dismissNotice() {
        _notice.value = null
    }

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
                _notice.value = "ساخت فایل پیش‌فاکتور انجام نشد. دوباره تلاش کنید."
            } finally {
                _exporting.value = null
            }
        }
    }

    /**
     * تبدیل به فاکتور اصلی؛ فروش ثبت می‌شود و موجودی کم می‌شود.
     * paidAmount کمتر از جمع، باقی‌مانده را نسیه می‌کند.
     */
    fun convert(method: PaymentMethod, paidAmount: Long) {
        if (_working.value) return
        viewModelScope.launch {
            _working.value = true
            try {
                val saleId = repository.convertToSale(proformaId, method, paidAmount)
                _events.send(ProformaEvent.Converted(saleId))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _notice.value = e.message?.takeIf { it.isNotBlank() }
                    ?: "تبدیل پیش‌فاکتور به فاکتور انجام نشد."
            } finally {
                _working.value = false
            }
        }
    }

    fun delete() {
        if (_working.value) return
        viewModelScope.launch {
            _working.value = true
            try {
                repository.delete(proformaId)
                _events.send(ProformaEvent.Deleted)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _notice.value = e.message?.takeIf { it.isNotBlank() } ?: "حذف پیش‌فاکتور انجام نشد."
            } finally {
                _working.value = false
            }
        }
    }

    private fun buildState(details: ProformaWithItems?): ProformaDetailState {
        if (details == null) return ProformaDetailState(isLoading = false, notFound = true)

        val items = details.items.sortedBy { it.id }.map {
            ProformaItemUi(name = it.productName, quantity = it.quantity, unitPrice = it.unitPrice)
        }
        return ProformaDetailState(
            isLoading = false,
            id = details.proforma.id,
            number = details.proforma.number,
            createdAt = details.proforma.createdAt,
            customer = details.proforma.customerName ?: "مشتری عمومی",
            isConverted = details.proforma.isConverted,
            convertedSaleId = details.proforma.convertedSaleId,
            items = items,
            total = items.sumOf { it.lineTotal }
        )
    }
}
