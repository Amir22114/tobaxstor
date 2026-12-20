package com.example.tobax.ui.products.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tobax.domain.model.RemovalOutcome
import com.example.tobax.domain.repository.ProductRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ProductListViewModel @Inject constructor(
    private val productRepository: ProductRepository
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(ProductFilter.ALL)
    val snackbarMessage = MutableStateFlow<String?>(null)

    private val allProducts = query
        .map { it.trim() }
        .flatMapLatest { productRepository.observeProducts(it) }

    val state: StateFlow<ProductListUiState> = combine(
        query,
        allProducts,
        filter,
        productRepository.lowStockCount
    ) { q, products, currentFilter, lowCount ->
        val filteredList = when (currentFilter) {
            ProductFilter.ALL -> products
            ProductFilter.LOW_STOCK -> products.filter { it.isLowStock }
        }
        ProductListUiState(
            query = q,
            products = filteredList,
            filter = currentFilter,
            totalCount = products.size,
            lowStockCount = lowCount,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProductListUiState()
    )

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onFilterChange(newFilter: ProductFilter) {
        filter.value = newFilter
    }

    fun onDeleteProduct(id: String) {
        viewModelScope.launch {
            productRepository.removeProduct(id)
                .onSuccess { outcome ->
                    val msg = when (outcome) {
                        RemovalOutcome.Deleted -> "کالا حذف شد"
                        RemovalOutcome.Archived -> "این کالا سابقه‌ی فروش دارد؛ به‌جای حذف، آرشیو شد و در فروش دیده نمی‌شود"
                    }
                    snackbarMessage.value = msg
                }
                .onFailure { e ->
                    snackbarMessage.value = e.message ?: "خطا در حذف کالا"
                }
        }
    }

    fun onDismissSnackbar() {
        snackbarMessage.value = null
    }
}
