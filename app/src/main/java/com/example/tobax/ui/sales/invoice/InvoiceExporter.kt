package com.example.tobax.ui.sales.invoice

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.icu.text.SimpleDateFormat
import android.icu.util.ULocale
import android.net.Uri
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import com.example.tobax.core.util.FormatUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.Date
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max

enum class ExportKind { WHATSAPP, SHARE, PDF, EXCEL }

data class InvoiceExportEvent(
    val kind: ExportKind,
    val uri: Uri,
    val mimeType: String,
    val caption: String
)

// نام فروشگاه روی PDF و Excel. وقتی جای ذخیره‌ی نام فروشگاه مشخص شد، از آنجا خوانده شود.
private const val STORE_NAME = "Tobstore"

private val RED = Color.rgb(211, 47, 47)
private val ORANGE = Color.rgb(245, 124, 0)
private val GREEN = Color.rgb(46, 125, 50)
private val DARK = Color.rgb(30, 30, 30)
private val GRAY = Color.rgb(120, 120, 120)

private fun fa(text: String): String = FormatUtils.toPersianDigits(text)

private fun money(value: Long): String = fa(FormatUtils.formatAmount(value))

private fun dateText(millis: Long): String =
    SimpleDateFormat("d MMMM yyyy، HH:mm", ULocale("fa_IR@calendar=persian"))
        .format(Date(millis))

private class Status(val text: String, val color: Int)

private fun statusOf(state: InvoiceDetailState): Status = when {
    state.isCancelled -> Status("ابطال‌شده", RED)
    state.fullyReturned -> Status("کامل مرجوع شده", RED)
    state.hasReturns -> Status("مرجوعی‌دار", RED)
    state.accounting.remainingDebt > 0 -> Status("نسیه", ORANGE)
    else -> Status("تسویه‌شده", GREEN)
}

@Singleton
class InvoiceExporter @Inject constructor(
    @ApplicationContext private val context: Context
) {

    companion object {
        const val MIME_PDF = "application/pdf"
        const val MIME_XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    }

    /** متن کوتاهی که کنار فایل در واتساپ و بقیه‌ی برنامه‌ها فرستاده می‌شود */
    fun caption(state: InvoiceDetailState): String = buildString {
        if (state.number > 0) append("فاکتور شماره ${fa(state.number.toString())}") else append("فاکتور")
        append("\nمشتری: ${state.customer}")
        append("\nجمع فاکتور: ${money(state.accounting.total)} تومان")
        if (state.accounting.remainingDebt > 0) {
            append("\nمانده‌ی نسیه: ${money(state.accounting.remainingDebt)} تومان")
        }
    }

    fun caption(state: ProformaDetailState): String = buildString {
        if (state.number > 0) append("پیش‌فاکتور شماره ${fa(state.number.toString())}") else append("پیش‌فاکتور")
        append("\nمشتری: ${state.customer}")
        append("\nجمع پیش‌فاکتور: ${money(state.total)} تومان")
        if (state.isConverted) {
            append("\nوضعیت: تبدیل‌شده به فاکتور")
        }
    }

    // ───────────────────────── PDF ─────────────────────────

    fun createPdf(state: InvoiceDetailState): Uri {
        val file = newFile("invoice-${state.number}.pdf")
        val document = PdfDocument()
        try {
            InvoicePdfWriter(
                document = document,
                state = state,
                storeName = STORE_NAME,
                regular = loadTypeface(bold = false),
                bold = loadTypeface(bold = true)
            ).write()
            file.outputStream().use { document.writeTo(it) }
        } finally {
            document.close()
        }
        return uriFor(file)
    }

    fun createPdf(state: ProformaDetailState): Uri {
        val file = newFile("proforma-${state.number}.pdf")
        val document = PdfDocument()
        try {
            ProformaPdfWriter(
                document = document,
                state = state,
                storeName = STORE_NAME,
                regular = loadTypeface(bold = false),
                bold = loadTypeface(bold = true)
            ).write()
            file.outputStream().use { document.writeTo(it) }
        } finally {
            document.close()
        }
        return uriFor(file)
    }

    /** فونت فارسی از assets/fonts؛ اگر نبود فونت سیستم استفاده می‌شود */
    private fun loadTypeface(bold: Boolean): Typeface {
        val path = if (bold) "fonts/Vazirmatn-Bold.ttf" else "fonts/Vazirmatn-Regular.ttf"
        return try {
            Typeface.createFromAsset(context.assets, path)
        } catch (e: Exception) {
            if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }
    }

    // ───────────────────────── Excel ─────────────────────────

    fun createXlsx(state: InvoiceDetailState): Uri {
        val file = newFile("invoice-${state.number}.xlsx")
        ZipOutputStream(file.outputStream().buffered()).use { zip ->
            zip.entry("[Content_Types].xml", CONTENT_TYPES)
            zip.entry("_rels/.rels", ROOT_RELS)
            zip.entry("xl/workbook.xml", WORKBOOK)
            zip.entry("xl/_rels/workbook.xml.rels", WORKBOOK_RELS)
            zip.entry("xl/styles.xml", STYLES)
            zip.entry("xl/worksheets/sheet1.xml", sheetXml(buildRows(state)))
        }
        return uriFor(file)
    }

    fun createXlsx(state: ProformaDetailState): Uri {
        val file = newFile("proforma-${state.number}.xlsx")
        ZipOutputStream(file.outputStream().buffered()).use { zip ->
            zip.entry("[Content_Types].xml", CONTENT_TYPES)
            zip.entry("_rels/.rels", ROOT_RELS)
            zip.entry("xl/workbook.xml", WORKBOOK)
            zip.entry("xl/_rels/workbook.xml.rels", WORKBOOK_RELS)
            zip.entry("xl/styles.xml", STYLES)
            zip.entry("xl/worksheets/sheet1.xml", sheetXml(buildProformaRows(state)))
        }
        return uriFor(file)
    }

    private fun buildProformaRows(state: ProformaDetailState): List<List<Cell?>> {
        val rows = mutableListOf<List<Cell?>>()

        rows += listOf(t(if (state.number > 0) "پیش‌فاکتور شماره ${state.number}" else "پیش‌فاکتور", true))
        rows += listOf(t("فروشگاه", true), t(STORE_NAME))
        rows += listOf(t("مشتری", true), t(state.customer))
        rows += listOf(t("تاریخ", true), t(dateText(state.createdAt)))
        rows += listOf(t("وضعیت", true), t(if (state.isConverted) "تبدیل‌شده به فاکتور" else "پیش‌فاکتور"))
        rows += listOf<Cell?>(null)

        rows += listOf(
            t("ردیف", true),
            t("نام کالا", true),
            t("تعداد", true),
            t("قیمت واحد (تومان)", true),
            t("جمع (تومان)", true)
        )
        state.items.forEachIndexed { index, item ->
            rows += listOf(
                n((index + 1).toLong()),
                t(item.name),
                n(item.quantity.toLong()),
                n(item.unitPrice),
                n(item.lineTotal)
            )
        }
        rows += listOf<Cell?>(null)

        rows += listOf(null, null, null, t("جمع کل پیش‌فاکتور", true), n(state.total, true))
        return rows
    }

    private class Cell(
        val text: String? = null,
        val number: Long? = null,
        val style: Int = 0
    )

    // style: 0 معمولی، 1 بولد، 2 عدد با جداکننده، 3 عدد بولد
    private fun t(text: String, bold: Boolean = false) = Cell(text = text, style = if (bold) 1 else 0)

    private fun n(value: Long, bold: Boolean = false) = Cell(number = value, style = if (bold) 3 else 2)

    private fun buildRows(state: InvoiceDetailState): List<List<Cell?>> {
        val a = state.accounting
        val rows = mutableListOf<List<Cell?>>()

        rows += listOf(t(if (state.number > 0) "فاکتور شماره ${state.number}" else "فاکتور", true))
        rows += listOf(t("فروشگاه", true), t(STORE_NAME))
        rows += listOf(t("مشتری", true), t(state.customer))
        rows += listOf(t("تاریخ", true), t(dateText(state.createdAt)))
        rows += listOf(t("وضعیت", true), t(statusOf(state).text))
        rows += listOf<Cell?>(null)

        rows += listOf(
            t("ردیف", true),
            t("نام کالا", true),
            t("تعداد", true),
            t("قیمت واحد (تومان)", true),
            t("جمع (تومان)", true),
            t("مرجوع شده", true)
        )
        state.items.forEachIndexed { index, item ->
            rows += listOf(
                n((index + 1).toLong()),
                t(item.name),
                n(item.quantity.toLong()),
                n(item.unitPrice),
                n(item.lineTotal),
                n(item.returnedQuantity.toLong())
            )
        }
        rows += listOf<Cell?>(null)

        rows += listOf(null, null, null, t("جمع فاکتور", true), n(a.total, true))
        rows += listOf(null, null, null, t("دریافتی از مشتری"), n(a.paid))
        if (a.returnedAmount > 0) {
            rows += listOf(null, null, null, t("مرجوعی کالا"), n(a.returnedAmount))
        }
        rows += listOf(null, null, null, t("فروش خالص", true), n(a.netSale, true))
        if (a.remainingDebt > 0) {
            rows += listOf(null, null, null, t("مانده‌ی نسیه", true), n(a.remainingDebt, true))
        }
        rows += listOf<Cell?>(null)

        rows += listOf(null, t("پرداخت‌ها", true))
        if (state.payments.isEmpty()) {
            rows += listOf(null, t("پرداختی ثبت نشده است (نسیه)"))
        } else {
            state.payments.forEach { payment ->
                rows += listOf(null, t(payment.label), null, null, n(payment.amount))
            }
        }
        return rows
    }

    private fun sheetXml(rows: List<List<Cell?>>): String {
        val widths = listOf(8, 34, 10, 20, 18, 14)
        val sb = StringBuilder()
        sb.append(XML_HEADER)
        sb.append("""<worksheet xmlns="$NS_MAIN">""")
        sb.append("""<sheetViews><sheetView rightToLeft="1" workbookViewId="0"/></sheetViews>""")
        sb.append("<cols>")
        widths.forEachIndexed { i, w ->
            sb.append("""<col min="${i + 1}" max="${i + 1}" width="$w" customWidth="1"/>""")
        }
        sb.append("</cols><sheetData>")
        rows.forEachIndexed { r, cells ->
            val rowNumber = r + 1
            if (cells.all { it == null }) {
                sb.append("""<row r="$rowNumber"/>""")
                return@forEachIndexed
            }
            sb.append("""<row r="$rowNumber">""")
            cells.forEachIndexed { c, cell ->
                if (cell == null) return@forEachIndexed
                val ref = "${'A' + c}$rowNumber"
                if (cell.number != null) {
                    sb.append("""<c r="$ref" s="${cell.style}"><v>${cell.number}</v></c>""")
                } else {
                    sb.append(
                        """<c r="$ref" s="${cell.style}" t="inlineStr"><is>""" +
                                """<t xml:space="preserve">${escapeXml(cell.text.orEmpty())}</t></is></c>"""
                    )
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun escapeXml(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun ZipOutputStream.entry(name: String, content: String) {
        putNextEntry(ZipEntry(name))
        write(content.toByteArray(Charsets.UTF_8))
        closeEntry()
    }

    // ───────────────────────── فایل‌ها ─────────────────────────

    private fun newFile(name: String): File {
        val dir = File(context.cacheDir, "invoices").apply { mkdirs() }
        // فایل‌های قدیمی‌تر از یک روز پاک می‌شوند
        val cutoff = System.currentTimeMillis() - 24L * 60 * 60 * 1000
        dir.listFiles()?.filter { it.lastModified() < cutoff }?.forEach { it.delete() }
        return File(dir, name)
    }

    private fun uriFor(file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    private val XML_HEADER = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>"""
    private val NS_MAIN = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
    private val NS_REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
    private val NS_PKG_REL = "http://schemas.openxmlformats.org/package/2006/relationships"

    private val CONTENT_TYPES = XML_HEADER +
            """<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""" +
            """<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""" +
            """<Default Extension="xml" ContentType="application/xml"/>""" +
            """<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""" +
            """<Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""" +
            """<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""" +
            """</Types>"""

    private val ROOT_RELS = XML_HEADER +
            """<Relationships xmlns="$NS_PKG_REL">""" +
            """<Relationship Id="rId1" Type="$NS_REL/officeDocument" Target="xl/workbook.xml"/>""" +
            """</Relationships>"""

    private val WORKBOOK = XML_HEADER +
            """<workbook xmlns="$NS_MAIN" xmlns:r="$NS_REL">""" +
            """<sheets><sheet name="فاکتور" sheetId="1" r:id="rId1"/></sheets>""" +
            """</workbook>"""

    private val WORKBOOK_RELS = XML_HEADER +
            """<Relationships xmlns="$NS_PKG_REL">""" +
            """<Relationship Id="rId1" Type="$NS_REL/worksheet" Target="worksheets/sheet1.xml"/>""" +
            """<Relationship Id="rId2" Type="$NS_REL/styles" Target="styles.xml"/>""" +
            """</Relationships>"""

    private val STYLES = XML_HEADER +
            """<styleSheet xmlns="$NS_MAIN">""" +
            """<fonts count="2">""" +
            """<font><sz val="11"/><name val="Tahoma"/></font>""" +
            """<font><b/><sz val="11"/><name val="Tahoma"/></font>""" +
            """</fonts>""" +
            """<fills count="2"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill></fills>""" +
            """<borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>""" +
            """<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>""" +
            """<cellXfs count="4">""" +
            """<xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>""" +
            """<xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>""" +
            """<xf numFmtId="3" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>""" +
            """<xf numFmtId="3" fontId="1" fillId="0" borderId="0" xfId="0" applyNumberFormat="1" applyFont="1"/>""" +
            """</cellXfs>""" +
            """</styleSheet>"""
}

/** رسم فاکتور روی صفحه‌های A4 با پشتیبانی از چند صفحه */
private class InvoicePdfWriter(
    private val document: PdfDocument,
    private val state: InvoiceDetailState,
    private val storeName: String,
    private val regular: Typeface,
    private val bold: Typeface
) {
    private val pageWidth = 595
    private val pageHeight = 842
    private val left = 36f
    private val right = pageWidth - 36f
    private val bottomLimit = pageHeight - 56f

    // ستون‌های جدول (لبه‌ی راست هر ستون؛ جدول از راست شروع می‌شود)
    private val colIndexRight = right - 4f
    private val colNameRight = right - 30f
    private val colQtyCenter = 257f
    private val colUnitRight = 232f
    private val colTotalRight = 128f
    private val nameMaxWidth = colNameRight - 285f

    private var page: PdfDocument.Page? = null
    private lateinit var canvas: Canvas
    private var pageNumber = 0
    private var y = 0f

    private val linePaint = Paint().apply {
        color = Color.rgb(220, 220, 220)
        strokeWidth = 0.7f
    }
    private val fillPaint = Paint().apply { color = Color.rgb(240, 242, 245) }

    private class Line(
        val label: String,
        val amount: Long,
        val color: Int = DARK,
        val bold: Boolean = false
    )

    private fun paint(
        size: Float,
        isBold: Boolean = false,
        color: Int = DARK,
        align: Paint.Align = Paint.Align.RIGHT
    ) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = if (isBold) bold else regular
        textSize = size
        this.color = color
        textAlign = align
    }

    private fun fit(text: String, p: TextPaint, width: Float): String =
        TextUtils.ellipsize(text, p, width, TextUtils.TruncateAt.END).toString()

    fun write() {
        startPage()
        drawHeader()
        drawTableHeader()
        state.items.forEachIndexed { index, item -> drawItemRow(index + 1, item) }
        drawSummary()
        finishPage()
    }

    private fun startPage() {
        pageNumber++
        val info = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        val newPage = document.startPage(info)
        page = newPage
        canvas = newPage.canvas
        y = 40f
        if (state.isCancelled) drawWatermark()
    }

    private fun finishPage() {
        val current = page ?: return
        canvas.drawText(
            "صفحه ${fa(pageNumber.toString())}",
            pageWidth / 2f,
            pageHeight - 24f,
            paint(9f, color = GRAY, align = Paint.Align.CENTER)
        )
        document.finishPage(current)
        page = null
    }

    private fun ensureSpace(height: Float, repeatTableHeader: Boolean) {
        if (y + height <= bottomLimit) return
        finishPage()
        startPage()
        if (repeatTableHeader) drawTableHeader()
    }

    private fun drawWatermark() {
        canvas.save()
        canvas.rotate(-35f, pageWidth / 2f, pageHeight / 2f)
        canvas.drawText(
            "ابطال شد",
            pageWidth / 2f,
            pageHeight / 2f,
            paint(90f, true, Color.argb(45, 211, 47, 47), Paint.Align.CENTER)
        )
        canvas.restore()
    }

    private fun drawHeader() {
        canvas.drawText(fit(storeName, paint(20f, true), 300f), right, y + 18f, paint(20f, true))
        canvas.drawText("فاکتور فروش", right, y + 38f, paint(12f, color = GRAY))

        if (state.number > 0) {
            canvas.drawText(
                "شماره: ${fa(state.number.toString())}",
                left, y + 18f, paint(14f, true, align = Paint.Align.LEFT)
            )
        }
        canvas.drawText(
            "تاریخ: ${dateText(state.createdAt)}",
            left, y + 38f, paint(11f, color = GRAY, align = Paint.Align.LEFT)
        )
        y += 54f
        canvas.drawLine(left, y, right, y, linePaint)
        y += 22f

        val customerPaint = paint(13f, true)
        canvas.drawText(
            fit("مشتری: ${state.customer}", customerPaint, 360f),
            right, y, customerPaint
        )
        val status = statusOf(state)
        canvas.drawText(
            status.text, left, y,
            paint(13f, true, status.color, Paint.Align.LEFT)
        )
        y += 24f
    }

    private fun drawTableHeader() {
        val height = 26f
        canvas.drawRect(left, y, right, y + height, fillPaint)
        val base = y + 17f
        val p = paint(10.5f, true)
        canvas.drawText("ردیف", colIndexRight, base, p)
        canvas.drawText("شرح کالا", colNameRight, base, p)
        canvas.drawText("تعداد", colQtyCenter, base, paint(10.5f, true, align = Paint.Align.CENTER))
        canvas.drawText("قیمت واحد (تومان)", colUnitRight, base, p)
        canvas.drawText("جمع (تومان)", colTotalRight, base, p)
        y += height
    }

    private fun drawItemRow(index: Int, item: InvoiceItemUi) {
        val height = 26f
        ensureSpace(height, repeatTableHeader = true)
        val base = y + 17f
        val p = paint(11f)

        canvas.drawText(fa(index.toString()), colIndexRight, base, p)

        var name = item.name
        if (item.returnedQuantity > 0) {
            name += " (مرجوع: ${fa(item.returnedQuantity.toString())})"
        }
        canvas.drawText(fit(name, p, nameMaxWidth), colNameRight, base, p)

        canvas.drawText(
            fa(item.quantity.toString()), colQtyCenter, base,
            paint(11f, align = Paint.Align.CENTER)
        )
        canvas.drawText(money(item.unitPrice), colUnitRight, base, p)
        canvas.drawText(money(item.lineTotal), colTotalRight, base, paint(11f, true))

        y += height
        canvas.drawLine(left, y, right, y, linePaint)
    }

    private fun drawSummary() {
        val a = state.accounting
        val summary = mutableListOf(
            Line("جمع فاکتور", a.total),
            Line("دریافتی از مشتری", a.paid)
        )
        if (a.returnedAmount > 0) summary += Line("مرجوعی کالا", a.returnedAmount, RED)
        summary += Line("فروش خالص", a.netSale, GREEN, true)
        if (a.remainingDebt > 0) summary += Line("مانده‌ی نسیه", a.remainingDebt, RED, true)

        val rowHeight = 22f
        val paymentRows = max(1, state.payments.size) + 1
        val blockHeight = max(summary.size, paymentRows) * rowHeight + 24f
        y += 18f
        ensureSpace(blockHeight, repeatTableHeader = false)
        val top = y

        // پرداخت‌ها (سمت راست)
        canvas.drawText("پرداخت‌ها", right, top + 14f, paint(12f, true))
        var py = top + 14f + rowHeight
        if (state.payments.isEmpty()) {
            canvas.drawText("پرداختی ثبت نشده است (نسیه)", right, py, paint(11f, color = GRAY))
        } else {
            state.payments.forEach { payment ->
                canvas.drawText(payment.label, right, py, paint(11f))
                canvas.drawText("${money(payment.amount)} تومان", 440f, py, paint(11f))
                py += rowHeight
            }
        }

        // جمع‌بندی (سمت چپ)
        var sy = top + 14f
        summary.forEach { line ->
            canvas.drawText(line.label, 300f, sy, paint(11.5f, line.bold))
            canvas.drawText("${money(line.amount)} تومان", 160f, sy, paint(11.5f, line.bold, line.color))
            sy += rowHeight
        }

        y = max(top + summary.size * rowHeight, top + paymentRows * rowHeight) + 14f
    }
}

/** رسم پیش‌فاکتور روی صفحه‌های A4 */
private class ProformaPdfWriter(
    private val document: PdfDocument,
    private val state: ProformaDetailState,
    private val storeName: String,
    private val regular: Typeface,
    private val bold: Typeface
) {
    private val pageWidth = 595
    private val pageHeight = 842
    private val left = 36f
    private val right = pageWidth - 36f
    private val bottomLimit = pageHeight - 56f

    private val colIndexRight = right - 4f
    private val colNameRight = right - 30f
    private val colQtyCenter = 257f
    private val colUnitRight = 232f
    private val colTotalRight = 128f
    private val nameMaxWidth = colNameRight - 285f

    private var page: PdfDocument.Page? = null
    private lateinit var canvas: Canvas
    private var pageNumber = 0
    private var y = 0f

    private val linePaint = Paint().apply {
        color = Color.rgb(220, 220, 220)
        strokeWidth = 0.7f
    }
    private val fillPaint = Paint().apply { color = Color.rgb(240, 242, 245) }

    private fun paint(
        size: Float,
        isBold: Boolean = false,
        color: Int = Color.rgb(30, 30, 30),
        align: Paint.Align = Paint.Align.RIGHT
    ) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = if (isBold) bold else regular
        textSize = size
        this.color = color
        textAlign = align
    }

    private fun fit(text: String, p: TextPaint, width: Float): String =
        TextUtils.ellipsize(text, p, width, TextUtils.TruncateAt.END).toString()

    private fun fa(text: String): String = FormatUtils.toPersianDigits(text)
    private fun money(value: Long): String = fa(FormatUtils.formatAmount(value))
    private fun dateText(millis: Long): String =
        SimpleDateFormat("d MMMM yyyy، HH:mm", ULocale("fa_IR@calendar=persian"))
            .format(Date(millis))

    fun write() {
        startPage()
        drawHeader()
        drawTableHeader()
        state.items.forEachIndexed { index, item -> drawItemRow(index + 1, item) }
        drawSummary()
        finishPage()
    }

    private fun startPage() {
        pageNumber++
        val info = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        val newPage = document.startPage(info)
        page = newPage
        canvas = newPage.canvas
        y = 40f
    }

    private fun finishPage() {
        val current = page ?: return
        canvas.drawText(
            "صفحه ${fa(pageNumber.toString())}",
            pageWidth / 2f,
            pageHeight - 24f,
            paint(9f, color = Color.rgb(120, 120, 120), align = Paint.Align.CENTER)
        )
        document.finishPage(current)
        page = null
    }

    private fun ensureSpace(height: Float, repeatTableHeader: Boolean) {
        if (y + height <= bottomLimit) return
        finishPage()
        startPage()
        if (repeatTableHeader) drawTableHeader()
    }

    private fun drawHeader() {
        canvas.drawText(fit(storeName, paint(20f, true), 300f), right, y + 18f, paint(20f, true))
        canvas.drawText("پیش‌فاکتور فروش", right, y + 38f, paint(12f, color = Color.rgb(120, 120, 120)))

        if (state.number > 0) {
            canvas.drawText(
                "شماره: ${fa(state.number.toString())}",
                left, y + 18f, paint(14f, true, align = Paint.Align.LEFT)
            )
        }
        canvas.drawText(
            "تاریخ: ${dateText(state.createdAt)}",
            left, y + 38f, paint(11f, color = Color.rgb(120, 120, 120), align = Paint.Align.LEFT)
        )
        y += 54f
        canvas.drawLine(left, y, right, y, linePaint)
        y += 22f

        val customerPaint = paint(13f, true)
        canvas.drawText(
            fit("مشتری: ${state.customer}", customerPaint, 360f),
            right, y, customerPaint
        )
        val statusText = if (state.isConverted) "تبدیل‌شده به فاکتور" else "پیش‌فاکتور"
        val statusColor = if (state.isConverted) Color.rgb(46, 125, 50) else Color.rgb(245, 124, 0)
        canvas.drawText(
            statusText, left, y,
            paint(13f, true, statusColor, Paint.Align.LEFT)
        )
        y += 24f
    }

    private fun drawTableHeader() {
        val height = 26f
        canvas.drawRect(left, y, right, y + height, fillPaint)
        val base = y + 17f
        val p = paint(10.5f, true)
        canvas.drawText("ردیف", colIndexRight, base, p)
        canvas.drawText("شرح کالا", colNameRight, base, p)
        canvas.drawText("تعداد", colQtyCenter, base, paint(10.5f, true, align = Paint.Align.CENTER))
        canvas.drawText("قیمت واحد (تومان)", colUnitRight, base, p)
        canvas.drawText("جمع (تومان)", colTotalRight, base, p)
        y += height
    }

    private fun drawItemRow(index: Int, item: ProformaItemUi) {
        val height = 26f
        ensureSpace(height, repeatTableHeader = true)
        val base = y + 17f
        val p = paint(11f)

        canvas.drawText(fa(index.toString()), colIndexRight, base, p)
        canvas.drawText(fit(item.name, p, nameMaxWidth), colNameRight, base, p)

        canvas.drawText(
            fa(item.quantity.toString()), colQtyCenter, base,
            paint(11f, align = Paint.Align.CENTER)
        )
        canvas.drawText(money(item.unitPrice), colUnitRight, base, p)
        canvas.drawText(money(item.lineTotal), colTotalRight, base, paint(11f, true))

        y += height
        canvas.drawLine(left, y, right, y, linePaint)
    }

    private fun drawSummary() {
        val rowHeight = 22f
        y += 18f
        ensureSpace(rowHeight * 2, repeatTableHeader = false)

        canvas.drawText("جمع کل پیش‌فاکتور", 300f, y + 14f, paint(12f, true))
        canvas.drawText("${money(state.total)} تومان", 160f, y + 14f, paint(12f, true, Color.rgb(46, 125, 50)))
        y += rowHeight + 14f
    }
}