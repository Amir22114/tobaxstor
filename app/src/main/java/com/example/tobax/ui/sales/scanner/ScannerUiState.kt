package com.example.tobax.ui.sales.scanner

import com.example.tobax.domain.model.Product

sealed interface ScanResult {
    data class Added(val product: Product, val quantity: Int) : ScanResult
    data class NotFound(val barcode: String) : ScanResult
    data class Shortage(val message: String) : ScanResult
}

enum class CameraPermissionStatus {
    /** هنوز بررسی نشده */
    Unknown,
    Granted,
    Denied,
    /** سیستم دیگر درخواست نمی‌دهد؛ فقط از تنظیمات قابل فعال شدن است */
    PermanentlyDenied
}

/** فرم ثبت سریع کالای جدید که بعد از اسکن یک بارکد ناشناخته باز می‌شود */
data class NewProductForm(
    val barcode: String,
    val name: String = "",
    val salePrice: String = "",
    val stock: String = "",
    val unit: String = "عدد",
    val isSaving: Boolean = false,
    val error: String? = null
)

data class ScannerUiState(
    val permission: CameraPermissionStatus = CameraPermissionStatus.Unknown,
    val isCameraFailed: Boolean = false,
    /** true تا وقتی دکمه‌ی «نگه دارید» پایین است */
    val isScanning: Boolean = false,
    val lastScan: ScanResult? = null,
    /** تعداد اقلام (ردیف‌های) سبد خرید */
    val itemCount: Int = 0,
    /** اگر null نباشد، پاپ‌آپ ثبت کالا باز است */
    val newProduct: NewProductForm? = null
) {
    val isCameraActive: Boolean
        get() = permission == CameraPermissionStatus.Granted && !isCameraFailed

    /** اسکن فقط وقتی مجاز است که دوربین کار می‌کند و پاپ‌آپ ثبت کالا بسته است */
    val canScan: Boolean
        get() = isCameraActive && newProduct == null
}
