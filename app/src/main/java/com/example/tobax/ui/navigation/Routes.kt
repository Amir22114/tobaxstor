package com.example.tobax.ui.navigation

import android.net.Uri

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"

    const val ARG_PHONE = "phone"
    const val OTP = "otp/{$ARG_PHONE}"
    fun otp(phone: String) = "otp/$phone"

    // تب‌های اصلی
    const val HOME = "home"
    const val PRODUCTS = "products"
    const val SALES = "sales"
    const val CUSTOMERS = "customers"
    const val MORE = "more"

    const val ARG_PRODUCT_ID = "productId"
    const val ARG_BARCODE = "barcode"
    const val PRODUCT_FORM = "products/form?$ARG_PRODUCT_ID={$ARG_PRODUCT_ID}&$ARG_BARCODE={$ARG_BARCODE}"
    fun productForm(productId: String? = null, barcode: String? = null): String {
        val params = mutableListOf<String>()
        if (!productId.isNullOrBlank()) params.add("$ARG_PRODUCT_ID=${Uri.encode(productId)}")
        if (!barcode.isNullOrBlank()) params.add("$ARG_BARCODE=${Uri.encode(barcode)}")
        return if (params.isEmpty()) "products/form" else "products/form?${params.joinToString("&")}"
    }

    const val CUSTOMER_FORM = "customers/new"
    const val ARG_CUSTOMER_ID = "customerId"
    const val CUSTOMER_DETAIL = "customers/detail/{$ARG_CUSTOMER_ID}"
    fun customerDetail(customerId: String) = "customers/detail/$customerId"

    const val SCANNER = "sales/scanner"
    const val CUSTOMER_PICKER = "sales/customer"
    const val PAYMENT = "sales/payment"
    const val ARG_SALE_ID = "saleId"

    // لیست فاکتورها و پیش‌فاکتورها؛ آرگومان tab اختیاری است (proformas یعنی تب پیش‌فاکتورها باز شود)
    const val ARG_TAB = "tab"
    const val TAB_PROFORMAS = "proformas"
    const val INVOICES = "sales/invoices?$ARG_TAB={$ARG_TAB}"
    fun invoices(tab: String? = null) =
        if (tab.isNullOrBlank()) "sales/invoices" else "sales/invoices?$ARG_TAB=${Uri.encode(tab)}"

    // جزئیات پیش‌فاکتور
    const val ARG_PROFORMA_ID = "proformaId"
    const val PROFORMA = "sales/proforma/{$ARG_PROFORMA_ID}"
    fun proforma(proformaId: String) = "sales/proforma/$proformaId"

    const val INVOICE = "sales/invoice/{$ARG_SALE_ID}"
    fun invoice(saleId: String) = "sales/invoice/$saleId"

    const val INVOICE_RETURN = "sales/return/{$ARG_SALE_ID}"
    fun invoiceReturn(saleId: String) = "sales/return/$saleId"

    const val INVOICE_EXCHANGE = "sales/exchange/{$ARG_SALE_ID}"
    fun invoiceExchange(saleId: String) = "sales/exchange/$saleId"

    // هزینه‌ها و درآمدها
    const val EXPENSES = "finance/expenses"
    const val ARG_ENTRY_ID = "entryId"
    const val EXPENSE_FORM = "finance/form/{$ARG_ENTRY_ID}"
    fun expenseForm(entryId: Long = 0L) = "finance/form/$entryId"
    const val EXPENSE_CATEGORIES = "finance/categories"
    const val FINANCE_REPORTS = "finance/reports"

    // تأمین‌کنندگان و خرید؛ supplierId اختیاری است (از لیست تأمین‌کنندگان پر می‌شود)
    const val SUPPLIERS = "suppliers"
    const val ARG_SUPPLIER_ID = "supplierId"
    const val PURCHASE_NEW = "suppliers/purchase?$ARG_SUPPLIER_ID={$ARG_SUPPLIER_ID}"
    fun purchaseNew(supplierId: String? = null) =
        if (supplierId.isNullOrBlank()) "suppliers/purchase"
        else "suppliers/purchase?$ARG_SUPPLIER_ID=${Uri.encode(supplierId)}"

    const val ACCOUNT = "account"
    const val CHEQUES = "cheques"
}