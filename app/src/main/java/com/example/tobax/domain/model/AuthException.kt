package com.example.tobax.domain.model

sealed class AuthException(message: String) : Exception(message) {
    class InvalidOtp : AuthException("کد واردشده درست نیست.")
    class Network : AuthException("ارتباط با سرور برقرار نشد. اینترنت خود را بررسی کنید.")
    class Unauthorized : AuthException("نشست شما منقضی شده است. دوباره وارد شوید.")
}