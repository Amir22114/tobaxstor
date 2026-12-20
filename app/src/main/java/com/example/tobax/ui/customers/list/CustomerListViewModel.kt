package com.example.tobax.ui.customers.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tobax.core.util.FormatUtils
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
class CustomerListViewModel @Inject constructor(
    customerRepository: CustomerRepository
) : ViewModel() {

    private val query = MutableStateFlow("")

    // ارقام فارسی هم در جستجوی شماره پذیرفته می‌شوند
    private val results = query
        .map { FormatUtils.normalizeDigits(it).trim() }
        .flatMapLatest { customerRepository.observeCustomers(it) }

    val state: StateFlow<CustomerListUiState> = combine(query, results) { q, customers ->
        CustomerListUiState(query = q, customers = customers, isLoading = false)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CustomerListUiState()
    )

    fun onQueryChange(value: String) {
        query.value = value
    }
}