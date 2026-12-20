package com.example.tobax.domain.repository

import com.example.tobax.domain.model.Sale
import com.example.tobax.domain.model.SaleDraft

interface SaleRepository {
    /** فروش را ثبت و موجودی کالاها را کم می‌کند؛ شناسه‌ی فروش را برمی‌گرداند. */
    suspend fun createSale(draft: SaleDraft): Result<String>

    suspend fun getSale(id: String): Sale?
}