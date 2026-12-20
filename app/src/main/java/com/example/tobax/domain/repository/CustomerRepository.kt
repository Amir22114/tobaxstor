package com.example.tobax.domain.repository

import com.example.tobax.domain.model.Customer
import com.example.tobax.domain.model.CustomerDraft
import com.example.tobax.domain.model.CustomerInvoice
import com.example.tobax.domain.model.CustomerSummary
import com.example.tobax.domain.model.SaleLine
import kotlinx.coroutines.flow.Flow

interface CustomerRepository {
    fun observeCustomers(query: String): Flow<List<CustomerSummary>>

    fun observeCustomer(id: String): Flow<Customer?>

    fun observeInvoices(customerId: String): Flow<List<CustomerInvoice>>

    suspend fun getInvoiceLines(saleId: String): List<SaleLine>

    suspend fun addCustomer(draft: CustomerDraft): Result<Unit>
}
