package com.example.tobax.ui.sales.pos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tobax.data.proforma.ProformaRepository
import com.example.tobax.domain.model.CartItem
import com.example.tobax.domain.model.Product
import com.example.tobax.domain.repository.CartRepository
import com.example.tobax.domain.repository.ProductRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val QUICK_PRODUCTS_LIMIT = 8

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PosViewModel @Inject constructor(
    productRepository: ProductRepository,
    private val cartRepository: CartRepository,
    private val proformaRepository: ProformaRepository
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val shortageMessage = MutableStateFlow<String?>(null)

    private val searchResults = query
        .map { it.trim() }
        .flatMapLatest { text ->
            if (text.isEmpty()) flowOf(emptyList()) else productRepository.observeProducts(text)
        }

    val state: StateFlow<PosUiState> = combine(
        combine(
            query,
            searchResults,
            productRepository.observeQuickProducts(QUICK_PRODUCTS_LIMIT),
            cartRepository.items,
            cartRepository.customer
        ) { q, results, quick, cart, customer ->
            PosUiState(
                query = q,
                searchResults = results,
                quickProducts = quick,
                cart = cart,
                customer = customer
            )
        },
        shortageMessage
    ) { baseState, msg ->
        baseState.copy(shortageMessage = msg)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PosUiState()
    )

    private val _proformaError = MutableStateFlow<String?>(null)

    /** پیام خطای ساخت پیش‌فاکتور؛ بعد از نمایش با onDismissProformaError پاک می‌شود */
    val proformaError: StateFlow<String?> = _proformaError

    private var isCreatingProforma = false

    fun onQueryChange(value: String) {
        query.value = value
    }

    /** انتخاب کالا از نتایج جستجو؛ بعد از افزودن، جستجو پاک می‌شود. */
    fun onSearchResultSelected(product: Product) {
        val error = cartRepository.add(product)
        if (error != null) {
            shortageMessage.value = error
        } else {
            query.value = ""
        }
    }

    fun onQuickProductClick(product: Product) {
        val error = cartRepository.add(product)
        if (error != null) shortageMessage.value = error
    }

    fun onIncrease(item: CartItem) {
        val error = cartRepository.setQuantity(item.product.id, item.quantity + 1)
        if (error != null) shortageMessage.value = error
    }

    fun onDecrease(item: CartItem) {
        cartRepository.setQuantity(item.product.id, item.quantity - 1)
    }

    /** quantity برابر ۰ یعنی حذف از سبد */
    fun onQuantityChange(item: CartItem, quantity: Int) {
        val error = cartRepository.setQuantity(item.product.id, quantity)
        if (error != null) shortageMessage.value = error
    }

    fun onDismissShortageMessage() {
        shortageMessage.value = null
    }

    /**
     * ساخت پیش‌فاکتور از سبد فعلی. موجودی انبار کم نمی‌شود.
     * بعد از ساخت، سبد خالی می‌شود و onCreated صدا زده می‌شود.
     */
    fun onCreateProforma(onCreated: () -> Unit) {
        val current = state.value
        if (current.cart.isEmpty() || isCreatingProforma) return

        isCreatingProforma = true
        viewModelScope.launch {
            try {
                proformaRepository.createFromCart(
                    cart = current.cart,
                    customerId = current.customer?.id,
                    customerName = current.customer?.name
                )
                // سبد را خالی می‌کنیم تا پیش‌فاکتور دوباره ساخته نشود
                current.cart.forEach { cartRepository.setQuantity(it.product.id, 0) }
                onCreated()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _proformaError.value = e.message?.takeIf { it.isNotBlank() }
                    ?: "ساخت پیش‌فاکتور انجام نشد."
            } finally {
                isCreatingProforma = false
            }
        }
    }

    fun onDismissProformaError() {
        _proformaError.value = null
    }
}