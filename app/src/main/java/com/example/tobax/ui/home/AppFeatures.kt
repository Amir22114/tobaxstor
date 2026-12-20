package com.example.tobax.ui.home

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** همه امکاناتی که می‌توانند در «دسترسی سریع» قرار بگیرند */
enum class AppFeature(
    val title: String,
    val icon: ImageVector,
    val tint: Color,
    /** false یعنی صفحه این بخش هنوز ساخته نشده است */
    val available: Boolean = true
) {
    NEW_SALE("ثبت فروش", Icons.Outlined.ShoppingCart, Color(0xFF27AE6E)),
    INVOICES("فاکتورها", Icons.AutoMirrored.Outlined.ReceiptLong, Color(0xFF2878C8)),
    SCAN_PRODUCT("اسکن کالا", Icons.Outlined.QrCodeScanner, Color(0xFF3F8EE0)),
    ADD_PRODUCT("افزودن کالا", Icons.Outlined.Add, Color(0xFFD98E1F)),
    ADD_EXPENSE("هزینه‌ها و درآمدها", Icons.Outlined.AccountBalanceWallet, Color(0xFFE05555), available = true),
    PRODUCTS("کالاها", Icons.Outlined.Inventory2, Color(0xFF179E93)),
    PEOPLE("اشخاص", Icons.Outlined.People, Color(0xFF8B6FE8)),
    SUPPLIERS("تأمین‌کنندگان", Icons.Outlined.LocalShipping, Color(0xFF4C7BD9)),
    CHEQUES("چک و اقساط", Icons.Outlined.Event, Color(0xFFD9701F), available = true),
    REPORTS("گزارش‌ها", Icons.Outlined.BarChart, Color(0xFF2F9BB5), available = true)
}

/** ستاره‌دارهای کاربر را نگه می‌دارد */
object FavoriteFeatures {

    const val MAX = 4

    private const val PREFS = "favorite_features"
    private const val KEY = "items"

    private val defaults = emptyList<AppFeature>()

    private val _items = MutableStateFlow(defaults)
    val items = _items.asStateFlow()

    fun load(context: Context) {
        val saved = prefs(context).getString(KEY, null) ?: return
        _items.value = saved.split(",")
            .mapNotNull { name -> AppFeature.entries.firstOrNull { it.name == name } }
            .take(MAX)
    }

    /** اگر ۴ مورد پر باشد و کاربر مورد جدیدی بخواهد، false برمی‌گرداند */
    fun toggle(context: Context, feature: AppFeature): Boolean {
        val current = _items.value
        val updated = when {
            feature in current -> current - feature
            current.size < MAX -> current + feature
            else -> return false
        }
        _items.value = updated
        prefs(context).edit().putString(KEY, updated.joinToString(",") { it.name }).apply()
        return true
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}