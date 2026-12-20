package com.example.tobax.domain.repository

import com.example.tobax.domain.model.ExchangeResult
import com.example.tobax.domain.model.ReturnLineRequest
import com.example.tobax.domain.model.ReturnResult
import com.example.tobax.domain.model.ReturnableLine
import com.example.tobax.domain.model.SaleBalance
import com.example.tobax.domain.model.SaleLine
import com.example.tobax.domain.model.SalePayment

/** مرجوعی، تعویض و ابطال فاکتورهای ثبت‌شده. */
interface SaleAdjustmentRepository {

    suspend fun getBalance(saleId: String): SaleBalance?

    suspend fun getReturnableLines(saleId: String): List<ReturnableLine>

    /** مرجوعی کامل یا جزئی. اول از نسیه‌ی فاکتور کم می‌شود، باقی‌مانده نقداً برمی‌گردد. */
    suspend fun returnItems(saleId: String, lines: List<ReturnLineRequest>): Result<ReturnResult>

    /**
     * تعویض = مرجوعی + فاکتور جدید (برای همان مشتری) در یک تراکنش.
     * newPayments فقط پرداخت‌های اضافه‌ی مشتری است؛ اعتبار مرجوعی خودکار اضافه می‌شود.
     */
    suspend fun exchange(
        saleId: String,
        returned: List<ReturnLineRequest>,
        newLines: List<SaleLine>,
        newPayments: List<SalePayment>
    ): Result<ExchangeResult>

    /** ابطال فاکتور بدون مرجوعی. مبلغی که باید به مشتری برگردد را برمی‌گرداند. */
    suspend fun cancelSale(saleId: String): Result<Long>
}
