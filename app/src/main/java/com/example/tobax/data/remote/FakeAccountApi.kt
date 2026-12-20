package com.example.tobax.data.remote

import kotlinx.coroutines.delay
import javax.inject.Inject
import javax.inject.Singleton

/**
 * شبیه‌ساز سرور.
 * برای تست اشتراک منقضی، DAYS_LEFT را 0 یا منفی کن. برای تست «بدون زیرمجموعه»، لیست را خالی کن.
 */
@Singleton
class FakeAccountApi @Inject constructor() : AccountApi {

    override suspend fun getAccount(accessToken: String): AccountResponse {
        delay(700)
        val now = System.currentTimeMillis()
        return AccountResponse(
            serverTimeMillis = now,
            subscription = SubscriptionDto(
                planName = "اشتراک ۳ ماهه",
                startAtMillis = now - (TOTAL_DAYS - DAYS_LEFT) * DAY_MILLIS,
                endAtMillis = now + DAYS_LEFT * DAY_MILLIS,
                status = "active"
            ),
            subUsers = listOf(
                SubUserDto(
                    id = "u1",
                    name = "سارا محمدی",
                    phone = "09121112233",
                    roleTitle = "فروشنده",
                    status = "active"
                ),
                SubUserDto(
                    id = "u2",
                    name = "رضا کریمی",
                    phone = "09351234567",
                    roleTitle = "انباردار",
                    status = "invited"
                )
            )
        )
    }

    private companion object {
        const val DAY_MILLIS = 24L * 60 * 60 * 1000
        const val TOTAL_DAYS = 90L
        const val DAYS_LEFT = 47L
    }
}