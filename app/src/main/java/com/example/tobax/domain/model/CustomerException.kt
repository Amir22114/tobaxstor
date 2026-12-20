package com.example.tobax.domain.model

sealed class CustomerException(message: String) : Exception(message) {
    class DuplicatePhone : CustomerException("این شماره قبلاً برای مشتری دیگری ثبت شده است.")
    class Storage : CustomerException("ذخیره‌ی مشتری انجام نشد. دوباره تلاش کنید.")
}