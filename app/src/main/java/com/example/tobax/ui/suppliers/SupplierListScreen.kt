package com.example.tobax.ui.suppliers

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tobax.domain.model.ChequeInput
import com.example.tobax.domain.model.PurchaseDates
import com.example.tobax.domain.model.chequeStatusLabel
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.data.files.InvoiceImageStore
import com.example.tobax.data.local.db.dao.PaymentRow
import com.example.tobax.data.local.db.dao.PurchaseRow
import com.example.tobax.data.local.db.dao.SupplierRow
import com.example.tobax.data.local.db.entity.PurchaseItemEntity
import com.example.tobax.data.repository.ChequeDraft
import com.example.tobax.data.repository.SupplierRepository
import com.example.tobax.ui.components.ThousandsSeparatorTransformation
import com.example.tobax.ui.theme.Tobax
import kotlinx.coroutines.delay

/** بخش‌هایی که از منوی سمت راست انتخاب می‌شوند */
private enum class HubSection(val title: String) {
    SUPPLIERS("فهرست تأمین‌کنندگان"),
    PURCHASES("فاکتورهای خرید"),
    PAYMENTS("پرداخت‌ها و چک‌ها")
}

/** supplierId می‌تواند null باشد؛ در این حالت تأمین‌کننده داخل دیالوگ انتخاب می‌شود */
private data class PayTarget(val supplierId: String?)

@Composable
fun SupplierListScreen(
    onBack: () -> Unit,
    onNewPurchase: (supplierId: String?) -> Unit,
    onOpenCheques: () -> Unit,
    viewModel: SupplierHubViewModel = hiltViewModel()
) {
    val suppliers by viewModel.suppliers.collectAsStateWithLifecycle()
    val purchases by viewModel.purchases.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val c = Tobax.colors

    var section by rememberSaveable { mutableStateOf(HubSection.SUPPLIERS) }
    var drawerOpen by rememberSaveable { mutableStateOf(false) }
    var showAddSupplier by remember { mutableStateOf(false) }
    var payTarget by remember { mutableStateOf<PayTarget?>(null) }
    var detailId by rememberSaveable { mutableStateOf<String?>(null) }

    val totalDebt = suppliers.sumOf { it.debt }

    BackHandler(enabled = drawerOpen) { drawerOpen = false }

    LaunchedEffect(message) {
        if (message != null) {
            delay(2_800)
            viewModel.clearMessage()
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        GlassBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // منو در بالا سمت راست، بازگشت در سمت چپ
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassIconButton(Icons.Outlined.Menu, "منو", { drawerOpen = true })
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text("تأمین‌کنندگان", color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(section.title, color = c.muted, fontSize = 12.sp)
                    }
                    GlassIconButton(Icons.Outlined.ChevronLeft, "بازگشت", onBack)
                }

                SummaryCard(
                    totalDebt = totalDebt,
                    supplierCount = suppliers.size,
                    purchaseCount = purchases.size
                )

                Box(Modifier.weight(1f)) {
                    when (section) {
                        HubSection.SUPPLIERS -> SuppliersSection(
                            suppliers = suppliers,
                            onAdd = { showAddSupplier = true },
                            onPurchase = { onNewPurchase(it) },
                            onPay = { payTarget = PayTarget(it) }
                        )
                        HubSection.PURCHASES -> PurchasesSection(
                            purchases = purchases,
                            onOpen = { detailId = it }
                        )
                        HubSection.PAYMENTS -> PaymentsSection(payments)
                    }
                }

                GlassButton(
                    text = "ثبت خرید جدید",
                    onClick = { onNewPurchase(null) },
                    icon = Icons.Outlined.ShoppingCart,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // پیام کوتاه نتیجه‌ی عملیات
            AnimatedVisibility(
                visible = message != null,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .systemBarsPadding()
                    .padding(top = 74.dp, start = 24.dp, end = 24.dp),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                GlassCard(
                    shape = RoundedCornerShape(18.dp),
                    opaque = true,
                    padding = 12.dp
                ) {
                    Text(message.orEmpty(), color = c.text, fontSize = 13.sp, textAlign = TextAlign.Center)
                }
            }

            // پرده‌ی تیره پشت منو
            AnimatedVisibility(visible = drawerOpen, enter = fadeIn(), exit = fadeOut()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.40f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { drawerOpen = false }
                )
            }

            // منوی سمت راست؛ در چیدمان راست‌به‌چپ، CenterStart همان سمت راست است
            AnimatedVisibility(
                visible = drawerOpen,
                modifier = Modifier.align(Alignment.CenterStart),
                enter = slideInHorizontally { it },
                exit = slideOutHorizontally { it }
            ) {
                DrawerPanel(
                    section = section,
                    supplierCount = suppliers.size,
                    purchaseCount = purchases.size,
                    paymentCount = payments.size,
                    totalDebt = totalDebt,
                    onSection = {
                        section = it
                        drawerOpen = false
                    },
                    onNewPurchase = {
                        drawerOpen = false
                        onNewPurchase(null)
                    },
                    onAddSupplier = {
                        drawerOpen = false
                        showAddSupplier = true
                    },
                    onPay = {
                        drawerOpen = false
                        payTarget = PayTarget(null)
                    },
                    onCheques = {
                        drawerOpen = false
                        onOpenCheques()
                    }
                )
            }
        }
    }

    if (showAddSupplier) {
        AddSupplierDialog(
            onDismiss = { showAddSupplier = false },
            onSubmit = { name, phone, onResult -> viewModel.addSupplier(name, phone, onResult) }
        )
    }

    payTarget?.let { target ->
        PaySupplierDialog(
            suppliers = suppliers,
            initialSupplierId = target.supplierId,
            onDismiss = { payTarget = null },
            onPayCash = viewModel::payCash,
            onPayCheque = viewModel::payCheque
        )
    }

    val detail = purchases.firstOrNull { it.id == detailId }
    if (detail != null) {
        PurchaseDetailDialog(
            purchase = detail,
            linkedPayments = payments.filter { it.purchaseId == detail.id },
            store = viewModel.images,
            loadItems = viewModel::items,
            onSetImage = { path -> viewModel.setPurchaseImage(detail.id, detail.imagePath, path) },
            onDismiss = { detailId = null }
        )
    }
}

@Composable
private fun SummaryCard(totalDebt: Long, supplierCount: Int, purchaseCount: Int) {
    val c = Tobax.colors
    GlassCard(Modifier.fillMaxWidth(), padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("جمع بدهی به تأمین‌کنندگان", color = c.muted, fontSize = 12.sp)
                Text(
                    "${totalDebt.toMoney()} تومان",
                    color = if (totalDebt > 0) GlassAmber else GlassGreen,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${supplierCount.toFa()} تأمین‌کننده", color = c.text, fontSize = 12.sp)
                Text("${purchaseCount.toFa()} فاکتور خرید", color = c.text, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun EmptyHint(text: String) {
    val c = Tobax.colors
    Box(Modifier.fillMaxSize(), Alignment.Center) {
        GlassCard(shape = RoundedCornerShape(20.dp)) {
            Text(text, color = c.muted, fontSize = 13.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun SuppliersSection(
    suppliers: List<SupplierRow>,
    onAdd: () -> Unit,
    onPurchase: (String) -> Unit,
    onPay: (String) -> Unit
) {
    if (suppliers.isEmpty()) {
        Box(Modifier.fillMaxSize(), Alignment.Center) {
            GlassCard(shape = RoundedCornerShape(20.dp)) {
                Text(
                    "هنوز تأمین‌کننده‌ای ثبت نشده است.",
                    color = Tobax.colors.muted,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
                GlassButton("افزودن تأمین‌کننده", onAdd, icon = Icons.Outlined.PersonAdd)
            }
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(suppliers, key = { it.id }) { row ->
            SupplierCard(row, onPurchase = { onPurchase(row.id) }, onPay = { onPay(row.id) })
        }
    }
}

@Composable
private fun SupplierCard(row: SupplierRow, onPurchase: () -> Unit, onPay: () -> Unit) {
    val c = Tobax.colors
    GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(row.name, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                row.phone?.let { Text(it.toFa(), color = c.muted, fontSize = 12.sp) }
                Text(
                    row.lastPurchaseAt?.let { "آخرین خرید: ${PurchaseDates.format(it)}" } ?: "هنوز خریدی ثبت نشده",
                    color = c.muted,
                    fontSize = 12.sp
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("بدهی", color = c.muted, fontSize = 11.sp)
                Text(
                    row.debt.toMoney(),
                    color = if (row.debt > 0) GlassAmber else GlassGreen,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton(
                text = "ثبت خرید",
                onClick = onPurchase,
                style = GlassButtonStyle.Soft,
                icon = Icons.Outlined.ShoppingCart,
                modifier = Modifier.weight(1f).height(44.dp)
            )
            GlassButton(
                text = "پرداخت",
                onClick = onPay,
                style = GlassButtonStyle.Soft,
                enabled = row.debt > 0,
                icon = Icons.Outlined.Payments,
                modifier = Modifier.weight(1f).height(44.dp)
            )
        }
    }
}

@Composable
private fun PurchasesSection(purchases: List<PurchaseRow>, onOpen: (String) -> Unit) {
    if (purchases.isEmpty()) {
        EmptyHint("هنوز فاکتور خریدی ثبت نشده است.")
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(purchases, key = { it.id }) { row ->
            val c = Tobax.colors
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                padding = 14.dp,
                onClick = { onOpen(row.id) }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(row.supplierName, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(
                            buildString {
                                append(PurchaseDates.format(row.createdAt))
                                if (row.invoiceNumber.isNotBlank()) append(" · فاکتور ${row.invoiceNumber.toFa()}")
                                append(" · ${row.itemCount.toFa()} قلم")
                            },
                            color = c.muted,
                            fontSize = 12.sp
                        )
                    }
                    Text(
                        row.totalAmount.toMoney(),
                        color = c.text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (row.creditAmount > 0) GlassChip("نسیه ${row.creditAmount.toMoney()}", GlassAmber)
                    else GlassChip("تسویه‌شده", GlassGreen)
                    if (row.paidAmount > 0) GlassChip("نقد ${row.paidAmount.toMoney()}", c.primary)
                    if (row.linkedAmount > 0) GlassChip("چک ${row.linkedAmount.toMoney()}", Color(0xFF8B6FE8))
                    if (row.imagePath != null) GlassChip("عکس دارد", c.muted)
                }
            }
        }
    }
}

@Composable
private fun PaymentsSection(payments: List<PaymentRow>) {
    if (payments.isEmpty()) {
        EmptyHint("هنوز پرداختی به تأمین‌کنندگان ثبت نشده است.")
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(payments, key = { it.id }) { row ->
            val c = Tobax.colors
            val isCheque = row.method == SupplierRepository.METHOD_CHEQUE
            val inactive = row.chequeStatus == "RETURNED" || row.chequeStatus == "CANCELLED"
            GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), padding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(row.supplierName, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(PurchaseDates.format(row.createdAt), color = c.muted, fontSize = 12.sp)
                    }
                    Text(
                        row.amount.toMoney(),
                        color = if (inactive) c.muted else c.text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    GlassChip(if (isCheque) "چک" else "نقدی", if (isCheque) Color(0xFF8B6FE8) else c.primary)
                    if (row.purchaseId != null) GlassChip("همراه فاکتور", c.muted)
                    if (isCheque) {
                        GlassChip(
                            chequeStatusLabel(row.chequeStatus),
                            when (row.chequeStatus) {
                                "RETURNED", "CANCELLED" -> c.error
                                "PENDING" -> GlassAmber
                                else -> GlassGreen
                            }
                        )
                    }
                }
                if (isCheque) {
                    Text(
                        buildString {
                            row.chequeNumber?.let { append("شماره ${it.toFa()}") }
                            if (!row.bankName.isNullOrBlank()) append(" · ${row.bankName}")
                            row.dueDateMillis?.let { append(" · سررسید ${PurchaseDates.format(it)}") }
                        },
                        color = c.muted,
                        fontSize = 12.sp
                    )
                    if (inactive) {
                        Text("این چک از بدهی کم نمی‌کند.", color = c.error, fontSize = 11.sp)
                    }
                }
                if (!row.note.isNullOrBlank()) Text(row.note, color = c.muted, fontSize = 12.sp)
            }
        }
    }
}

// ───────────────────────── منوی سمت راست ─────────────────────────

@Composable
private fun DrawerPanel(
    section: HubSection,
    supplierCount: Int,
    purchaseCount: Int,
    paymentCount: Int,
    totalDebt: Long,
    onSection: (HubSection) -> Unit,
    onNewPurchase: () -> Unit,
    onAddSupplier: () -> Unit,
    onPay: () -> Unit,
    onCheques: () -> Unit
) {
    val c = Tobax.colors
    val shape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(292.dp)
            .then(glassModifier(shape, opaque = true))
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.LocalShipping, null, tint = c.primary, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.padding(horizontal = 10.dp)) {
                Text("منوی تأمین‌کنندگان", color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("خرید، نسیه و چک", color = c.muted, fontSize = 11.sp)
            }
        }

        DrawerLabel("بخش‌ها")
        DrawerItem(
            Icons.Outlined.LocalShipping, HubSection.SUPPLIERS.title,
            selected = section == HubSection.SUPPLIERS, badge = supplierCount.toFa()
        ) { onSection(HubSection.SUPPLIERS) }
        DrawerItem(
            Icons.Outlined.Receipt, HubSection.PURCHASES.title,
            selected = section == HubSection.PURCHASES, badge = purchaseCount.toFa()
        ) { onSection(HubSection.PURCHASES) }
        DrawerItem(
            Icons.Outlined.Payments, HubSection.PAYMENTS.title,
            selected = section == HubSection.PAYMENTS, badge = paymentCount.toFa()
        ) { onSection(HubSection.PAYMENTS) }

        DrawerLabel("عملیات")
        DrawerItem(Icons.Outlined.ShoppingCart, "ثبت خرید جدید", onClick = onNewPurchase)
        DrawerItem(Icons.Outlined.PersonAdd, "افزودن تأمین‌کننده", onClick = onAddSupplier)
        DrawerItem(Icons.Outlined.AccountBalanceWallet, "پرداخت به تأمین‌کننده", onClick = onPay)

        DrawerLabel("حسابداری")
        DrawerItem(Icons.Outlined.Event, "چک و اقساط", onClick = onCheques)

        Spacer(Modifier.height(10.dp))
        GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), padding = 12.dp) {
            Text("جمع بدهی فعلی", color = c.muted, fontSize = 11.sp)
            Text(
                "${totalDebt.toMoney()} تومان",
                color = if (totalDebt > 0) GlassAmber else GlassGreen,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun DrawerLabel(text: String) {
    Text(
        text,
        color = Tobax.colors.muted,
        fontSize = 11.sp,
        modifier = Modifier.padding(top = 10.dp, bottom = 2.dp, start = 6.dp)
    )
}

@Composable
private fun DrawerItem(
    icon: ImageVector,
    title: String,
    selected: Boolean = false,
    badge: String? = null,
    onClick: () -> Unit
) {
    val c = Tobax.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) c.primary.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = if (selected) c.primary else c.muted, modifier = Modifier.size(20.dp))
        Text(
            title,
            color = if (selected) c.primary else c.text,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.weight(1f).padding(horizontal = 10.dp)
        )
        if (badge != null) {
            Text(badge, color = c.muted, fontSize = 11.sp)
        }
    }
}

// ───────────────────────── دیالوگ‌ها ─────────────────────────

@Composable
private fun AddSupplierDialog(
    onDismiss: () -> Unit,
    onSubmit: (name: String, phone: String, onResult: (String?) -> Unit) -> Unit
) {
    val c = Tobax.colors
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    GlassDialog(title = "افزودن تأمین‌کننده", onDismiss = onDismiss) {
        GlassTextField(
            value = name,
            onValueChange = { name = it; error = null },
            label = "نام تأمین‌کننده"
        )
        GlassTextField(
            value = phone,
            onValueChange = { phone = FormatUtils.digitsOnly(it, 11); error = null },
            label = "شماره‌ی تماس (اختیاری)",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
        )
        error?.let { Text(it, color = c.error, fontSize = 13.sp) }
        GlassButton(
            text = if (busy) "در حال ثبت..." else "ثبت",
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                busy = true
                onSubmit(name, phone) { err ->
                    busy = false
                    if (err == null) onDismiss() else error = err
                }
            }
        )
        GlassButton(
            text = "انصراف",
            onClick = onDismiss,
            style = GlassButtonStyle.Soft,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PaySupplierDialog(
    suppliers: List<SupplierRow>,
    initialSupplierId: String?,
    onDismiss: () -> Unit,
    onPayCash: (supplierId: String, amount: Long, note: String, onResult: (String?) -> Unit) -> Unit,
    onPayCheque: (supplierId: String, cheque: ChequeDraft, note: String, onResult: (String?) -> Unit) -> Unit
) {
    val c = Tobax.colors
    var supplierId by remember { mutableStateOf(initialSupplierId) }
    var byCheque by remember { mutableStateOf(false) }
    var amount by remember { mutableStateOf("") }
    var cheque by remember { mutableStateOf(ChequeInput(key = 0L)) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    val supplier = suppliers.firstOrNull { it.id == supplierId }

    GlassDialog(title = "پرداخت به تأمین‌کننده", onDismiss = onDismiss) {
        GlassPicker(
            label = "تأمین‌کننده",
            valueText = supplier?.name,
            hint = "انتخاب تأمین‌کننده",
            options = suppliers.map { it.id to it.name },
            onSelect = { supplierId = it; error = null }
        )
        supplier?.let {
            Text(
                "بدهی فعلی: ${it.debt.toMoney()} تومان",
                color = if (it.debt > 0) GlassAmber else GlassGreen,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton(
                text = "نقدی",
                onClick = { byCheque = false; error = null },
                style = if (!byCheque) GlassButtonStyle.Primary else GlassButtonStyle.Soft,
                modifier = Modifier.weight(1f).height(46.dp)
            )
            GlassButton(
                text = "چک",
                onClick = { byCheque = true; error = null },
                style = if (byCheque) GlassButtonStyle.Primary else GlassButtonStyle.Soft,
                modifier = Modifier.weight(1f).height(46.dp)
            )
        }

        if (byCheque) {
            ChequeFields(cheque = cheque, onChange = { cheque = it; error = null })
        } else {
            GlassTextField(
                value = amount,
                onValueChange = { amount = FormatUtils.digitsOnly(it, 12); error = null },
                label = "مبلغ پرداخت (تومان)",
                placeholder = "۰",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                visualTransformation = ThousandsSeparatorTransformation()
            )
        }
        GlassTextField(
            value = note,
            onValueChange = { note = it },
            label = "توضیحات (اختیاری)"
        )
        error?.let { Text(it, color = c.error, fontSize = 13.sp) }

        GlassButton(
            text = if (busy) "در حال ثبت..." else "ثبت پرداخت",
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val target = supplier
                if (target == null) {
                    error = "تأمین‌کننده را انتخاب کنید."
                    return@GlassButton
                }
                val finish: (String?) -> Unit = { err ->
                    busy = false
                    if (err == null) onDismiss() else error = err
                }
                if (byCheque) {
                    val problem = cheque.validate()
                    when {
                        problem != null -> error = problem
                        cheque.amountValue > target.debt -> error = "مبلغ چک بیشتر از بدهی فعلی است."
                        else -> {
                            busy = true
                            onPayCheque(target.id, cheque.toDraft(), note, finish)
                        }
                    }
                } else {
                    val value = amount.toLongOrNull() ?: 0L
                    when {
                        value <= 0 -> error = "مبلغ پرداخت را وارد کنید."
                        value > target.debt -> error = "مبلغ بیشتر از بدهی فعلی است."
                        else -> {
                            busy = true
                            onPayCash(target.id, value, note, finish)
                        }
                    }
                }
            }
        )
        GlassButton(
            text = "انصراف",
            onClick = onDismiss,
            style = GlassButtonStyle.Soft,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PurchaseDetailDialog(
    purchase: PurchaseRow,
    linkedPayments: List<PaymentRow>,
    store: InvoiceImageStore,
    loadItems: suspend (String) -> List<PurchaseItemEntity>,
    onSetImage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val c = Tobax.colors
    var items by remember { mutableStateOf<List<PurchaseItemEntity>>(emptyList()) }
    var showViewer by remember { mutableStateOf(false) }
    val photo = rememberInvoicePhotoActions(store) { onSetImage(it) }

    LaunchedEffect(purchase.id) { items = loadItems(purchase.id) }

    GlassDialog(title = purchase.supplierName, onDismiss = onDismiss) {
        Text(
            buildString {
                append(PurchaseDates.format(purchase.createdAt))
                if (purchase.invoiceNumber.isNotBlank()) append(" · فاکتور شماره ${purchase.invoiceNumber.toFa()}")
            },
            color = c.muted,
            fontSize = 12.sp
        )

        SummaryRow("جمع کل", "${purchase.totalAmount.toMoney()} تومان", bold = true)
        SummaryRow("پرداخت نقدی", "${purchase.paidAmount.toMoney()} تومان")
        SummaryRow("چک‌های همراه فاکتور", "${purchase.linkedAmount.toMoney()} تومان")
        SummaryRow(
            "نسیه",
            "${purchase.creditAmount.toMoney()} تومان",
            color = if (purchase.creditAmount > 0) GlassAmber else GlassGreen,
            bold = true
        )

        Text("اقلام", color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        if (items.isEmpty()) {
            Text("در حال بارگذاری...", color = c.muted, fontSize = 12.sp)
        } else {
            items.forEach { item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(item.productName, color = c.text, fontSize = 13.sp)
                        Text(
                            "${item.quantity.toFa()} × ${item.unitPrice.toMoney()}",
                            color = c.muted,
                            fontSize = 11.sp
                        )
                    }
                    Text((item.unitPrice * item.quantity).toMoney(), color = c.text, fontSize = 13.sp)
                }
            }
        }

        if (linkedPayments.isNotEmpty()) {
            Text("چک‌های این فاکتور", color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            linkedPayments.forEach { p ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "چک ${p.chequeNumber.orEmpty().toFa()}" +
                                    if (!p.bankName.isNullOrBlank()) " · ${p.bankName}" else "",
                            color = c.text,
                            fontSize = 13.sp
                        )
                        p.dueDateMillis?.let {
                            Text("سررسید ${PurchaseDates.format(it)}", color = c.muted, fontSize = 11.sp)
                        }
                    }
                    GlassChip(
                        chequeStatusLabel(p.chequeStatus),
                        when (p.chequeStatus) {
                            "RETURNED", "CANCELLED" -> c.error
                            "PENDING" -> GlassAmber
                            else -> GlassGreen
                        }
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(p.amount.toMoney(), color = c.text, fontSize = 13.sp)
                }
            }
        }

        if (purchase.note.isNotBlank()) {
            Text("توضیحات: ${purchase.note}", color = c.muted, fontSize = 12.sp)
        }

        Text("عکس فاکتور", color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        val path = purchase.imagePath
        if (path != null) {
            InvoiceThumbnail(
                store = store,
                path = path,
                modifier = Modifier.fillMaxWidth().height(170.dp),
                onClick = { showViewer = true }
            )
        } else {
            Text("برای این فاکتور عکسی ثبت نشده است.", color = c.muted, fontSize = 12.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton(
                text = "دوربین",
                onClick = photo.takePhoto,
                style = GlassButtonStyle.Soft,
                icon = Icons.Outlined.PhotoCamera,
                modifier = Modifier.weight(1f).height(46.dp)
            )
            GlassButton(
                text = "گالری",
                onClick = photo.pickPhoto,
                style = GlassButtonStyle.Soft,
                icon = Icons.Outlined.PhotoLibrary,
                modifier = Modifier.weight(1f).height(46.dp)
            )
        }
        GlassButton(
            text = "بستن",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (showViewer && purchase.imagePath != null) {
        InvoiceViewerDialog(store = store, path = purchase.imagePath, onDismiss = { showViewer = false })
    }
}