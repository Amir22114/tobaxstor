package com.example.tobax.ui.sales.invoice

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast

object InvoiceShare {

    private val whatsappPackages = listOf("com.whatsapp", "com.whatsapp.w4b")

    fun launch(context: Context, event: InvoiceExportEvent) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = event.mimeType
            putExtra(Intent.EXTRA_STREAM, event.uri)
            putExtra(Intent.EXTRA_TEXT, event.caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        try {
            when (event.kind) {
                ExportKind.WHATSAPP -> if (!sendToWhatsapp(context, send)) chooser(context, send)
                ExportKind.PDF -> openPdf(context, event, send)
                ExportKind.SHARE, ExportKind.EXCEL -> chooser(context, send)
            }
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "برنامه‌ای برای این کار پیدا نشد.", Toast.LENGTH_SHORT).show()
        }
    }

    /** اگر واتساپ نصب نباشد false برمی‌گرداند */
    private fun sendToWhatsapp(context: Context, send: Intent): Boolean {
        for (pkg in whatsappPackages) {
            try {
                context.startActivity(Intent(send).setPackage(pkg).withNewTask(context))
                return true
            } catch (e: ActivityNotFoundException) {
                // بسته‌ی بعدی را امتحان می‌کنیم
            }
        }
        return false
    }

    /** PDF را در برنامه‌ی PDF خوان باز می‌کند؛ اگر نبود، پنجره‌ی اشتراک‌گذاری */
    private fun openPdf(context: Context, event: InvoiceExportEvent, send: Intent) {
        val view = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(event.uri, event.mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(view.withNewTask(context))
        } catch (e: ActivityNotFoundException) {
            chooser(context, send)
        }
    }

    private fun chooser(context: Context, send: Intent) {
        val chooser = Intent.createChooser(send, "ارسال فاکتور").withNewTask(context)
        context.startActivity(chooser)
    }

    private fun Intent.withNewTask(context: Context): Intent = apply {
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}