package com.example.tobax.data.repository

import com.example.tobax.data.local.db.dao.SaleDao
import com.example.tobax.domain.repository.SalesIncomeProvider
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SalesIncomeProviderImpl @Inject constructor(
    private val saleDao: SaleDao
) : SalesIncomeProvider {
    override suspend fun totalSales(from: Long, to: Long): Long {
        return saleDao.salesTotal(from, to)
    }
}
