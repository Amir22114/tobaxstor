package com.example.tobax.domain.model

enum class SubscriptionStatus { Active, Expired, Cancelled }

data class Subscription(
    val planName: String,
    val startAtMillis: Long,
    val endAtMillis: Long,
    val status: SubscriptionStatus
)

enum class SubUserStatus { Active, Invited, Suspended }

data class SubUser(
    val id: String,
    val name: String,
    val phone: String,
    val roleTitle: String,
    val status: SubUserStatus
)

data class AccountInfo(
    val userName: String,
    val phone: String,
    /** زمان سرور در لحظه‌ی دریافت اطلاعات */
    val serverTimeMillis: Long,
    val subscription: Subscription?,
    val subUsers: List<SubUser>
)

/** خوانش ساعت دستگاه؛ برای تخمین زمان سرور بدون اتکا به ساعت قابل‌تغییر گوشی. */
data class ClockReading(
    val elapsedMillis: Long,
    val wallMillis: Long,
    val bootCount: Int
)

data class AccountSnapshot(
    val account: AccountInfo,
    val syncedAt: ClockReading
) {
    /**
     * اگر دستگاه بین sync و الان ریبوت نشده باشد، از ساعت داخلی (elapsedRealtime) استفاده می‌کنیم
     * که با تغییر ساعت گوشی دست‌کاری نمی‌شود. بعد از ریبوت، ناچار به ساعت دستگاه برمی‌گردیم.
     */
    fun millisSinceSync(now: ClockReading): Long =
        if (now.bootCount == syncedAt.bootCount && now.elapsedMillis >= syncedAt.elapsedMillis) {
            now.elapsedMillis - syncedAt.elapsedMillis
        } else {
            (now.wallMillis - syncedAt.wallMillis).coerceAtLeast(0L)
        }

    fun estimatedServerNow(now: ClockReading): Long =
        account.serverTimeMillis + millisSinceSync(now)
}