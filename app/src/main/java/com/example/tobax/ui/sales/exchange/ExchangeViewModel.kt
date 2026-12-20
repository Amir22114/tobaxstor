package com.example.tobax.ui.sales.exchange

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.domain.model.CartItem
import com.example.tobax.domain.model.ExchangeResult
import com.example.tobax.domain.model.PaymentMethod
import com.example.tobax.domain.model.Product
import com.example.tobax.domain.model.ReturnLineRequest
import com.example.tobax.domain.model.ReturnableLine
import com.example.tobax.domain.model.SaleBalance
import com.example.tobax.domain.model.SaleLine
import com.example.tobax.domain.model.SalePayment
import com.example.tobax.domain.repository.ProductRepository
import com.example.tobax.domain.repository.SaleAdjustmentRepository
import com.example.tobax.domain.rules.StockRules
import com.example.tobax.ui.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val QUICK_LIMIT = 6

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ExchangeViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val saleAdjustmentRepository: SaleAdjustmentRepository,
    private val productRepository: ProductRepository
) : ViewModel() {

    private val saleId: String = checkNotNull(savedStateHandle[Routes.ARG_SALE_ID])

    private val balance = MutableStateFlow<SaleBalance?>(null)
    private val returnableLines = MutableStateFlow<List<ReturnableLine>>(emptyList())
    private val query = MutableStateFlow("")
    private val returnedQuantities = MutableStateFlow<Map<String, Int>>(emptyMap())
    private val newCart = MutableStateFlow<List<CartItem>>(emptyList())
    private val selectedMethods = MutableStateFlow<Set<PaymentMethod>>(setOf(PaymentMethod.Cash))
    private val methodAmounts = MutableStateFlow<Map<PaymentMethod, String>>(emptyMap())
    private val isSubmitting = MutableStateFlow(false)
    private val result = MutableStateFlow<ExchangeResult?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)
    private val shortageMessage = MutableStateFlow<String?>(null)

    private val searchResults = query
        .map { it.trim() }
        .flatMapLatest { text ->
            if (text.isEmpty()) flowOf(emptyList()) else productRepository.observeProducts(text)
        }

    val state: StateFlow<ExchangeUiState> = combine(
        combine(
            balance,
            returnableLines,
            query,
            searchResults,
            productRepository.observeQuickProducts(QUICK_LIMIT)
        ) { bal, lines, q, search, quick ->
            ExchangeUiState(
                isLoading = false,
                balance = bal,
                returnableLines = lines,
                query = q,
                searchResults = search,
                quickProducts = quick
            )
        },
        combine(
            returnedQuantities,
            newCart,
            selectedMethods,
            methodAmounts,
            isSubmitting
        ) { ret, cart, sel, amounts, sub ->
            PartialState1(ret, cart, sel, amounts, sub)
        },
        combine(
            result,
            errorMessage,
            shortageMessage
        ) { res, err, short ->
            PartialState2(res, err, short)
        }
    ) { base, p1, p2 ->
        base.copy(
            returnedQuantities = p1.ret,
            newCart = p1.cart,
            selectedMethods = p1.sel,
            methodAmounts = p1.amounts,
            isSubmitting = p1.sub,
            result = p2.res,
            errorMessage = p2.err,
            shortageMessage = p2.short
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExchangeUiState()
    )

    init {
        viewModelScope.launch {
            balance.value = saleAdjustmentRepository.getBalance(saleId)
            returnableLines.value = saleAdjustmentRepository.getReturnableLines(saleId)
        }
    }

    fun onReturnedQtyChange(productId: String, qty: Int) {
        val line = returnableLines.value.firstOrNull { it.productId == productId } ?: return
        val clamped = qty.coerceIn(0, line.returnableQuantity)
        returnedQuantities.update { map ->
            if (clamped == 0) map - productId else map + (productId to clamped)
        }
    }

    fun onQueryChange(text: String) {
        query.value = text
    }

    fun onAddNewProduct(product: Product) {
        val current = newCart.value
        val existingQty = current.firstOrNull { it.product.id == product.id }?.quantity ?: 0
        val requestedQty = existingQty + 1
        val shortage = StockRules.shortageMessage(product.name, requestedQty, product.stockQuantity)
        if (shortage != null) {
            shortageMessage.value = shortage
            return
        }
        newCart.update { list ->
            if (list.any { it.product.id == product.id }) {
                list.map { if (it.product.id == product.id) it.copy(quantity = it.quantity + 1) else it }
            } else {
                listOf(CartItem(product, 1)) + list
            }
        }
        query.value = ""
    }

    fun onIncreaseNewProduct(item: CartItem) {
        val requestedQty = item.quantity + 1
        val shortage = StockRules.shortageMessage(item.product.name, requestedQty, item.product.stockQuantity)
        if (shortage != null) {
            shortageMessage.value = shortage
            return
        }
        newCart.update { list ->
            list.map { if (it.product.id == item.product.id) it.copy(quantity = requestedQty) else it }
        }
    }

    fun onDecreaseNewProduct(item: CartItem) {
        newCart.update { list ->
            if (item.quantity <= 1) {
                list.filterNot { it.product.id == item.product.id }
            } else {
                list.map { if (it.product.id == item.product.id) it.copy(quantity = item.quantity - 1) else it }
            }
        }
    }

    fun onTogglePaymentMethod(method: PaymentMethod) {
        selectedMethods.update { set ->
            if (method in set && set.size == 1) set else if (method in set) set - method else set + method
        }
    }

    fun onMethodAmountChange(method: PaymentMethod, value: String) {
        val digits = FormatUtils.digitsOnly(value, 12).trimStart('0')
        methodAmounts.update { it + (method to digits) }
    }

    fun onConfirmExchange() {
        val current = state.value
        if (!current.canSubmit) return

        val retRequests = current.returnedQuantities.mapNotNull { (productId, qty) ->
            if (qty > 0) ReturnLineRequest(productId, qty) else null
        }
        val newLines = current.newCart.map { item ->
            SaleLine(
                productId = item.product.id,
                productName = item.product.name,
                unitPrice = item.product.salePrice,
                purchasePrice = item.product.purchasePrice,
                quantity = item.quantity
            )
        }
        val extraPayments = current.selectedMethods.mapNotNull { method ->
            val amt = current.methodAmounts[method]?.toLongOrNull() ?: 0L
            if (amt > 0) SalePayment(method, amt) else null
        }

        viewModelScope.launch {
            isSubmitting.value = true
            errorMessage.value = null
            saleAdjustmentRepository.exchange(saleId, retRequests, newLines, extraPayments)
                .onSuccess { res ->
                    result.value = res
                }
                .onFailure { e ->
                    errorMessage.value = e.message ?: "خطا در ثبت تعویض"
                }
            isSubmitting.value = false
        }
    }

    fun onDismissError() {
        errorMessage.value = null
    }

    fun onDismissShortage() {
        shortageMessage.value = null
    }
}

private data class PartialState1(
    val ret: Map<String, Int>,
    val cart: List<CartItem>,
    val sel: Set<PaymentMethod>,
    val amounts: Map<PaymentMethod, String>,
    val sub: Boolean
)

private data class PartialState2(
    val res: ExchangeResult?,
    val err: String?,
    val short: String?
)
