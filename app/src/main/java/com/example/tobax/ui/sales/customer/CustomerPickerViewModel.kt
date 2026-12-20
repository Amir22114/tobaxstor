package com.example.tobax.ui.sales.customer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.domain.model.Customer
import com.example.tobax.domain.repository.CartRepository
import com.example.tobax.domain.repository.CustomerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CustomerPickerViewModel @Inject constructor(
    customerRepository: CustomerRepository,
    private val cartRepository: CartRepository
) : ViewModel() {

    private val query = MutableStateFlow("")

    private val results = query
        .map { FormatUtils.normalizeDigits(it).trim() }
        .flatMapLatest { customerRepository.observeCustomers(it) }

    val state: StateFlow<CustomerPickerUiState> = combine(
        query,
        results,
        cartRepository.customer
    ) { q, customers, selected ->
        CustomerPickerUiState(
            query = q,
            customers = customers,
            selectedCustomerId = selected?.id,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CustomerPickerUiState()
    )

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onCustomerSelected(customer: Customer) = cartRepository.setCustomer(customer)

    fun onGeneralCustomerSelected() = cartRepository.setCustomer(null)
}