package com.example.tobax.data.remote

data class SubscriptionDto(
    val planName: String,
    val startAtMillis: Long,
    val endAtMillis: Long,
    val status: String
)

data class SubUserDto(
    val id: String,
    val name: String,
    val phone: String,
    val roleTitle: String,
    val status: String
)

data class AccountResponse(
    val serverTimeMillis: Long,
    val subscription: SubscriptionDto?,
    val subUsers: List<SubUserDto>
)

interface AccountApi {
    suspend fun getAccount(accessToken: String): AccountResponse
}