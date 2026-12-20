package com.example.tobax.ui.sales.invoice

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.data.local.db.dao.SaleDao
import com.example.tobax.data.local.db.entity.SaleWithDetails
import com.example.tobax.data.proforma.ProformaRepository
import com.example.tobax.ui.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class InvoicesViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val saleDao: SaleDao,
    proformaRepository: ProformaRepository
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query

    // اگر با آرگومان tab=proformas باز شده باشد، تب پیش‌فاکتورها اول نمایش داده می‌شود
    private val _tab = MutableStateFlow(
        if (savedStateHandle.get<String>(Routes.ARG_TAB) == Routes.TAB_PROFORMAS) {
            InvoicesTab.Proformas
        } else {
            InvoicesTab.Invoices
        }
    )
    val tab: StateFlow<InvoicesTab> = _tab

    val state: StateFlow<InvoicesUiState> = combine(
        saleDao.observeAllSales(),
        saleDao.observeReturnSummaries(),
        _query
    ) { sales: List<SaleWithDetails>, returnSummaries, query ->
        val returnedSaleIds = returnSummaries.map { it.saleId }.toSet()
        val summaries = sales.map { saleWithDetails ->
            val customerName = saleWithDetails.customer?.name ?: "مشتری عمومی"
            InvoiceSummaryUi(
                id = saleWithDetails.sale.id,
                invoiceNumber = saleWithDetails.sale.invoiceNumber,
                createdAt = saleWithDetails.sale.createdAt,
                totalAmount = saleWithDetails.sale.totalAmount,
                customerName = customerName,
                isCancelled = saleWithDetails.sale.isCancelled,
                hasReturns = returnedSaleIds.contains(saleWithDetails.sale.id)
            )
        }
        val filtered = if (query.isBlank()) {
            summaries
        } else {
            val q = query.trim()
            val normalizedQuery = FormatUtils.normalizeDigits(q)
            summaries.filter { item ->
                item.invoiceNumber.toString().contains(normalizedQuery) ||
                        item.customerName.contains(q, ignoreCase = true)
            }
        }
        InvoicesUiState(
            isLoading = false,
            query = query,
            invoices = filtered
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = InvoicesUiState()
    )

    val proformas: StateFlow<ProformasUiState> = combine(
        proformaRepository.observeAll(),
        _query
    ) { list, query ->
        val summaries = list.map { details ->
            ProformaSummaryUi(
                id = details.proforma.id,
                number = details.proforma.number,
                createdAt = details.proforma.createdAt,
                totalAmount = details.proforma.totalAmount,
                customerName = details.proforma.customerName ?: "مشتری عمومی",
                isConverted = details.proforma.isConverted
            )
        }
        val filtered = if (query.isBlank()) {
            summaries
        } else {
            val q = query.trim()
            val normalizedQuery = FormatUtils.normalizeDigits(q)
            summaries.filter { item ->
                item.number.toString().contains(normalizedQuery) ||
                        item.customerName.contains(q, ignoreCase = true)
            }
        }
        ProformasUiState(
            isLoading = false,
            query = query,
            proformas = filtered
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProformasUiState()
    )

    fun onQueryChange(newQuery: String) {
        _query.value = newQuery
    }

    fun onTabChange(tab: InvoicesTab) {
        _tab.value = tab
    }
}