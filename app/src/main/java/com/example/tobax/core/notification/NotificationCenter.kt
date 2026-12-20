package com.example.tobax.core.notification

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update

/** بخش‌هایی که می‌توانند اعلان بفرستند؛ برای بخش جدید همین‌جا یک مورد اضافه کنید */
enum class NotificationSection { INVENTORY, CHEQUES, INSTALLMENTS, PEOPLE, SALES, SYSTEM }

data class AppNotification(
    val section: NotificationSection,
    val key: String, // شناسه یکتا داخل همان بخش، مثلاً id چک
    val title: String,
    val message: String,
    val isRead: Boolean = false
) {
    val id: String get() = "${section.name}:$key"

    // اگر متن اعلان عوض شود، دوباره «خوانده‌نشده» حساب می‌شود
    internal val signature: String get() = "$id|$title|$message"
}

/** مرکز اعلان‌های برنامه؛ یک نمونه از آن در کل برنامه مشترک است */
@Singleton
class NotificationCenter @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences("notifications", Context.MODE_PRIVATE)
    private val items = MutableStateFlow<Map<String, AppNotification>>(emptyMap())
    private val readSignatures = MutableStateFlow(
        prefs.getStringSet(KEY_READ, emptySet()).orEmpty().toSet()
    )

    val notifications: Flow<List<AppNotification>> =
        combine(items, readSignatures) { map, read ->
            map.values
                .map { it.copy(isRead = it.signature in read) }
                .sortedBy { it.isRead } // خوانده‌نشده‌ها بالاتر
        }

    /** همه اعلان‌های یک بخش را جایگزین می‌کند؛ لیست خالی یعنی پاک شدن */
    fun set(section: NotificationSection, list: List<AppNotification>) {
        items.update { old ->
            old.filterValues { it.section != section } +
                    list.map { it.copy(section = section) }.associateBy { it.id }
        }
    }

    /** اضافه کردن یا به‌روز کردن یک اعلان تکی */
    fun post(notification: AppNotification) {
        items.update { it + (notification.id to notification) }
    }

    fun remove(section: NotificationSection, key: String) {
        items.update { it - "${section.name}:$key" }
    }

    fun markAllRead() {
        val updated = readSignatures.value + items.value.values.map { it.signature }
        readSignatures.value = updated
        prefs.edit().putStringSet(KEY_READ, updated).apply()
    }

    private companion object {
        const val KEY_READ = "read"
    }
}