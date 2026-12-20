package com.example.tobax.domain.model

sealed class ProductException(message: String) : Exception(message) {
    class DuplicateBarcode : ProductException("این بارکد قبلاً برای کالای دیگری ثبت شده است.")
    class Storage : ProductException("ذخیره‌ی کالا انجام نشد. دوباره تلاش کنید.")
}