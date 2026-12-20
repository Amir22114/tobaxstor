package com.example.tobax.data.remote

data class VerifyOtpResponse(
    val accessToken: String,
    val refreshToken: String,
    val userName: String
)

interface AuthApi {
    suspend fun requestOtp(name: String, phone: String)
    suspend fun resendOtp(phone: String)
    suspend fun verifyOtp(phone: String, code: String): VerifyOtpResponse
}