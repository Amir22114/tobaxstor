package com.example.tobax.domain.rules

/** قانون تقسیم مبلغ مرجوعی؛ کد خالص بدون وابستگی به Android (قابل تست). */
object ReturnPolicy {

    data class Split(
        /** مقداری که از نسیه‌ی فاکتور کم می‌شود */
        val debtReduction: Long,
        /** مقداری که باید به مشتری برگردد (نقد یا اعتبار تعویض) */
        val refundDue: Long
    )

    /** باقی‌مانده‌ی نسیه = جمع فاکتور − کسرهای قبلی بابت مرجوعی − پرداختی‌ها */
    fun remainingDebt(totalAmount: Long, debtReductions: Long, paidAmount: Long): Long =
        maxOf(0L, totalAmount - debtReductions - paidAmount)

    /** اول از نسیه کم می‌شود، هرچه ماند به مشتری برمی‌گردد. */
    fun split(returnAmount: Long, remainingDebt: Long): Split {
        val reduction = minOf(returnAmount, maxOf(remainingDebt, 0L))
        return Split(debtReduction = reduction, refundDue = returnAmount - reduction)
    }
}