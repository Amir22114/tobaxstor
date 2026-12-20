package com.example.tobax.domain.rules

import com.example.tobax.domain.model.ProductUpdate

object ProductRules {

    /** null یعنی ورودی معتبر است؛ در غیر این صورت پیام خطای فارسی. */
    fun validate(update: ProductUpdate): String? = when {
        update.name.isBlank() -> "نام کالا نباید خالی باشد"
        update.purchasePrice < 0 || update.salePrice < 0 -> "قیمت نمی‌تواند منفی باشد"
        update.stockQuantity < 0 -> "موجودی نمی‌تواند منفی باشد"
        update.lowStockThreshold < 0 -> "حد هشدار موجودی نمی‌تواند منفی باشد"
        else -> null
    }
}

object StockRules {

    /**
     * برای سبد خرید: اگر تعداد درخواستی از موجودی بیشتر شود پیام اعلان را برمی‌گرداند، وگرنه null.
     * requested = تعداد کل این کالا در سبد بعد از افزودن.
     */
    fun shortageMessage(productName: String, requested: Int, available: Int): String? =
        if (requested > available) {
            "موجودی «$productName» کافی نیست (موجودی فعلی: $available)"
        } else {
            null
        }
}
