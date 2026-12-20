package com.example.tobax.domain.model

sealed class SaleException(message: String) : Exception(message) {
    class EmptyCart : SaleException("سبد خرید خالی است.")
    class PaymentMismatch : SaleException("مجموع پرداخت‌ها با جمع کل برابر نیست.")
    class Storage : SaleException("ثبت فروش انجام نشد. دوباره تلاش کنید.")
}