package com.example.tobax.data.repository

import com.example.tobax.data.local.db.dao.CustomerDao
import com.example.tobax.data.local.db.dao.SaleDao
import com.example.tobax.data.local.db.entity.CustomerEntity
import com.example.tobax.data.local.db.entity.toDomain
import com.example.tobax.domain.model.Customer
import com.example.tobax.domain.model.CustomerDraft
import com.example.tobax.domain.model.CustomerInvoice
import com.example.tobax.domain.model.CustomerSummary
import com.example.tobax.domain.model.SaleLine
import com.example.tobax.domain.repository.CustomerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CustomerRepositoryImpl @Inject constructor(
    private val customerDao: CustomerDao,
    private val saleDao: SaleDao
) : CustomerRepository {

    override fun observeCustomers(query: String): Flow<List<CustomerSummary>> {
        return customerDao.observeCustomers(query).map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun observeCustomer(id: String): Flow<Customer?> {
        return customerDao.observeCustomer(id).map { it?.toDomain() }
    }

    override fun observeInvoices(customerId: String): Flow<List<CustomerInvoice>> {
        return saleDao.observeCustomerSales(customerId).map { list ->
            list.map { it.toDomain() }
        }
    }

    override suspend fun getInvoiceLines(saleId: String): List<SaleLine> {
        return saleDao.getItems(saleId).map { item ->
            SaleLine(
                productId = item.productId,
                productName = item.productName,
                unitPrice = item.unitPrice,
                purchasePrice = item.purchasePrice,
                quantity = item.quantity
            )
        }
    }

    override suspend fun addCustomer(draft: CustomerDraft): Result<Unit> {
        return runCatching {
            val now = System.currentTimeMillis()
            val entity = CustomerEntity(
                id = UUID.randomUUID().toString(),
                name = draft.name,
                phone = draft.phone,
                createdAt = now,
                updatedAt = now
            )
            customerDao.insert(entity)
        }
    }
}
