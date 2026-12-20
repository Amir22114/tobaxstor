package com.example.tobax.data.local

import com.example.tobax.domain.model.AccountInfo
import com.example.tobax.domain.model.AccountSnapshot
import com.example.tobax.domain.model.ClockReading
import com.example.tobax.domain.model.SubUser
import com.example.tobax.domain.model.SubUserStatus
import com.example.tobax.domain.model.Subscription
import com.example.tobax.domain.model.SubscriptionStatus
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** تبدیل کش اشتراک به JSON و برعکس (بدون نیاز به کتابخانه‌ی اضافه). */
object AccountCacheJson {

    fun encode(snapshot: AccountSnapshot): String {
        val account = snapshot.account
        val subscription = account.subscription?.let {
            JSONObject()
                .put("planName", it.planName)
                .put("startAt", it.startAtMillis)
                .put("endAt", it.endAtMillis)
                .put("status", it.status.name)
        } ?: JSONObject.NULL

        val subUsers = JSONArray()
        account.subUsers.forEach {
            subUsers.put(
                JSONObject()
                    .put("id", it.id)
                    .put("name", it.name)
                    .put("phone", it.phone)
                    .put("role", it.roleTitle)
                    .put("status", it.status.name)
            )
        }

        return JSONObject()
            .put("userName", account.userName)
            .put("phone", account.phone)
            .put("serverTime", account.serverTimeMillis)
            .put("subscription", subscription)
            .put("subUsers", subUsers)
            .put("syncedElapsed", snapshot.syncedAt.elapsedMillis)
            .put("syncedWall", snapshot.syncedAt.wallMillis)
            .put("syncedBoot", snapshot.syncedAt.bootCount)
            .toString()
    }

    /** اگر داده خراب باشد null برمی‌گرداند و اپ دوباره از سرور می‌گیرد. */
    fun decode(raw: String): AccountSnapshot? = try {
        val json = JSONObject(raw)

        val subscription = json.optJSONObject("subscription")?.let {
            Subscription(
                planName = it.getString("planName"),
                startAtMillis = it.getLong("startAt"),
                endAtMillis = it.getLong("endAt"),
                status = enumOrDefault(it.getString("status"), SubscriptionStatus.Expired)
            )
        }

        val subUsers = mutableListOf<SubUser>()
        val array = json.getJSONArray("subUsers")
        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)
            subUsers += SubUser(
                id = item.getString("id"),
                name = item.getString("name"),
                phone = item.getString("phone"),
                roleTitle = item.getString("role"),
                status = enumOrDefault(item.getString("status"), SubUserStatus.Suspended)
            )
        }

        AccountSnapshot(
            account = AccountInfo(
                userName = json.getString("userName"),
                phone = json.getString("phone"),
                serverTimeMillis = json.getLong("serverTime"),
                subscription = subscription,
                subUsers = subUsers
            ),
            syncedAt = ClockReading(
                elapsedMillis = json.getLong("syncedElapsed"),
                wallMillis = json.getLong("syncedWall"),
                bootCount = json.getInt("syncedBoot")
            )
        )
    } catch (e: JSONException) {
        null
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default
}