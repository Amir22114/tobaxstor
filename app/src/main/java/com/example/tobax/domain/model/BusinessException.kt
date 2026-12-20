package com.example.tobax.domain.model

/** خطاهای قوانین بیزینسی؛ message همیشه فارسی و آماده‌ی نمایش در اعلان است. */
sealed class BusinessException(message: String) : Exception(message) {

    class InsufficientStock(val shortages: List<StockShortage>) :
        BusinessException(stockMessage(shortages))

    class InvalidInput(val reason: String) : BusinessException(reason)

    class NotFound(val what: String) : BusinessException("$what پیدا نشد")

    class CustomerHasDebt(val debt: Long) :
        BusinessException("این مشتری بدهی تسویه‌نشده دارد و حذف نمی‌شود")

    class ReturnExceedsSold(val productName: String, val maxReturnable: Int) :
        BusinessException("تعداد مرجوعی «$productName» بیشتر از مقدار قابل برگشت است (حداکثر: $maxReturnable)")

    class SaleCancelled : BusinessException("این فاکتور ابطال شده است")

    class SaleHasReturns : BusinessException("این فاکتور مرجوعی دارد و قابل ابطال نیست")

    class DuplicatePhone : BusinessException("این شماره تلفن قبلاً ثبت شده است")

    class Storage : BusinessException("خطا در ذخیره‌سازی اطلاعات")
}

private fun stockMessage(shortages: List<StockShortage>): String =
    "موجودی کافی نیست:\n" + shortages.joinToString("\n") {
        "«${it.productName}» (درخواست: ${it.requested}، موجودی: ${it.available})"
    }
