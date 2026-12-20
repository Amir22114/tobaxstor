package com.example.tobax.ui.customers.detail

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.telephony.SmsManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tobax.core.util.DateUtils
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.domain.model.Cheque
import com.example.tobax.domain.model.ChequeStatus
import com.example.tobax.domain.model.ChequeType
import com.example.tobax.domain.model.Customer
import com.example.tobax.domain.model.CustomerInvoice
import com.example.tobax.domain.model.InstallmentItem
import com.example.tobax.domain.model.InstallmentPlan
import com.example.tobax.domain.model.InstallmentType
import com.example.tobax.domain.model.SaleLine
import com.example.tobax.ui.components.TobaxTextField
import com.example.tobax.ui.theme.Tobax
import kotlinx.coroutines.launch

private fun Long.money(): String = FormatUtils.formatAmount(this) + " تومان"
private fun String.fa(): String = FormatUtils.toPersianDigits(this)
private fun Int.fa(): String = FormatUtils.toPersianDigits(this.toString())
private fun Long.date(): String = DateUtils.formatJalali(this).fa()

/** ارسال مستقیم و خودکار پیامک بدون ورود به برنامه پیامک گوشی */
private fun Context.sendSmsDirect(phone: String, body: String): Boolean {
    if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
        Toast.makeText(this, "دسترسی ارسال پیامک داده نشده است", Toast.LENGTH_SHORT).show()
        return false
    }
    return try {
        val smsManager: SmsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            getSystemService(SmsManager::class.java) ?: @Suppress("DEPRECATION") SmsManager.getDefault()
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        }
        val parts = smsManager.divideMessage(body)
        if (parts.size > 1) {
            smsManager.sendMultipartTextMessage(phone, null, parts, null, null)
        } else {
            smsManager.sendTextMessage(phone, null, body, null, null)
        }
        Toast.makeText(this, "پیامک با موفقیت ارسال شد", Toast.LENGTH_SHORT).show()
        true
    } catch (e: Exception) {
        Toast.makeText(this, "خطا در ارسال پیامک: ${e.localizedMessage ?: "خطای ناشناخته"}", Toast.LENGTH_LONG).show()
        false
    }
}

private fun Context.dial(phone: String) =
    startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))

private val CustomerSection.icon: ImageVector
    get() = when (this) {
        CustomerSection.OVERVIEW -> Icons.Outlined.Person
        CustomerSection.INVOICES -> Icons.Outlined.ReceiptLong
        CustomerSection.TRANSACTIONS -> Icons.Outlined.Payments
        CustomerSection.CHEQUES -> Icons.Outlined.Event
        CustomerSection.INSTALLMENTS -> Icons.Outlined.Schedule
        CustomerSection.SMS -> Icons.Outlined.Sms
        CustomerSection.CALLS -> Icons.Outlined.Phone
    }

@Composable
fun CustomerDetailScreen(
    onBack: () -> Unit,
    onOpenInvoice: (saleId: String) -> Unit,
    onStartSale: () -> Unit,
    // نام و آدرس فروشگاه برای متن پیامک‌ها؛ از تنظیمات فروشگاه خودت به اینجا پاس بده
    storeName: String = "فروشگاه",
    storeAddress: String = "",
    viewModel: CustomerDetailViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val c = Tobax.colors
    val customer = state.customer
    val context = LocalContext.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var smsKind by remember { mutableStateOf<SmsKind?>(null) }
    var pendingSms by remember { mutableStateOf<Pair<String, String>?>(null) }
    var customSmsPhone by remember { mutableStateOf<String?>(null) }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        val pending = pendingSms
        if (pending != null) {
            if (isGranted) {
                context.sendSmsDirect(pending.first, pending.second)
            } else {
                Toast.makeText(context, "برای ارسال خودکار پیامک، دسترسی پیامک لازم است", Toast.LENGTH_LONG).show()
            }
            pendingSms = null
        }
    }

    val sendSms: (phone: String, body: String) -> Unit = { phone, body ->
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED) {
            context.sendSmsDirect(phone, body)
        } else {
            pendingSms = Pair(phone, body)
            smsPermissionLauncher.launch(Manifest.permission.SEND_SMS)
        }
    }

    val closeDrawer: () -> Unit = { scope.launch { drawerState.close() } }

    // صفحه پشت منوی شیشه‌ای و فرم‌ها تار می‌شود (اندروید ۱۲ به بالا)
    val blur by animateDpAsState(
        targetValue = if (drawerState.targetValue == DrawerValue.Open || smsKind != null || customSmsPhone != null) 16.dp else 0.dp,
        label = "drawerBlur"
    )

    val activeKind = smsKind
    val phoneForSms = customer?.phone?.takeIf { it.isNotBlank() }
    if (activeKind != null && customer != null && phoneForSms != null) {
        SmsPickerDialog(
            kind = activeKind,
            customerName = customer.name,
            items = pickItemsFor(activeKind, state),
            onDismiss = { smsKind = null },
            onConfirm = { ids ->
                smsKind = null
                if (activeKind == SmsKind.INVOICE) {
                    // اقلام فاکتور از دیتابیس خوانده می‌شود، بعد پیام ساخته و خودکار ارسال می‌شود
                    viewModel.loadInvoiceLines(ids) { linesBySale ->
                        val body = buildSmsBody(
                            activeKind, state, customer, ids, storeName, storeAddress, linesBySale
                        )
                        sendSms(phoneForSms, body)
                    }
                } else {
                    val body = buildSmsBody(
                        activeKind, state, customer, ids, storeName, storeAddress, emptyMap()
                    )
                    sendSms(phoneForSms, body)
                }
            }
        )
    }

    val customPhone = customSmsPhone
    if (customPhone != null && customer != null) {
        CustomSmsDialog(
            phone = customPhone,
            customerName = customer.name,
            onDismiss = { customSmsPhone = null },
            onSend = { body ->
                customSmsPhone = null
                sendSms(customPhone, body)
            }
        )
    }

    if (showDeleteConfirm && customer != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("حذف مشتری", style = MaterialTheme.typography.titleMedium) },
            text = { Text("آیا از حذف «${customer.name}» اطمینان دارید؟", style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.onDeleteCustomer(onDeleted = onBack)
                    }
                ) { Text("حذف", color = c.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("انصراف") }
            }
        )
    }

    if (state.isEditing) {
        AlertDialog(
            onDismissRequest = viewModel::onDismissEdit,
            title = { Text("ویرایش مشتری", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TobaxTextField(
                        value = state.editName,
                        onValueChange = viewModel::onEditNameChange,
                        label = "نام مشتری"
                    )
                    TobaxTextField(
                        value = state.editPhone,
                        onValueChange = viewModel::onEditPhoneChange,
                        label = "شماره موبایل",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )
                    state.editError?.let { err ->
                        Text(text = err, style = MaterialTheme.typography.bodySmall, color = c.error)
                    }
                }
            },
            confirmButton = { TextButton(onClick = viewModel::onSaveEdit) { Text("ذخیره") } },
            dismissButton = { TextButton(onClick = viewModel::onDismissEdit) { Text("انصراف") } }
        )
    }

    state.actionMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = viewModel::onDismissActionMessage,
            title = { Text("اطلاعیه", style = MaterialTheme.typography.titleMedium) },
            text = { Text(msg, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = { TextButton(onClick = viewModel::onDismissActionMessage) { Text("باشه") } }
        )
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = customer != null,
            scrimColor = Color.Black.copy(alpha = 0.28f),
            drawerContent = {
                ModalDrawerSheet(
                    drawerContainerColor = Color.Transparent,
                    drawerTonalElevation = 0.dp,
                    modifier = Modifier.width(300.dp)
                ) {
                    if (customer != null) {
                        GlassDrawer(
                            customer = customer,
                            current = state.currentSection,
                            counts = mapOf(
                                CustomerSection.INVOICES to state.invoices.size,
                                CustomerSection.CHEQUES to state.cheques.size,
                                CustomerSection.INSTALLMENTS to state.installmentPlans.size
                            ),
                            onSelect = {
                                viewModel.setSection(it)
                                closeDrawer()
                            },
                            onEdit = {
                                closeDrawer()
                                viewModel.onStartEdit()
                            },
                            onDelete = {
                                closeDrawer()
                                showDeleteConfirm = true
                            }
                        )
                    }
                }
            }
        ) {
            // دکمه برگشت گوشی اول منو را می‌بندد
            BackHandler(enabled = drawerState.isOpen) { closeDrawer() }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .blur(blur)
                    .background(c.background)
                    .systemBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                HeaderCard(
                    title = if (state.currentSection == CustomerSection.OVERVIEW) "مشتری"
                    else state.currentSection.title,
                    showMenu = customer != null,
                    onMenu = { scope.launch { drawerState.open() } },
                    onBack = onBack
                )

                when {
                    state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = c.primary, strokeWidth = 2.dp)
                    }
                    customer == null -> EmptyState("مشتری پیدا نشد.")
                    else -> when (state.currentSection) {
                        CustomerSection.OVERVIEW -> OverviewTab(
                            state = state,
                            customer = customer,
                            onOpenInvoice = onOpenInvoice,
                            onStartSale = {
                                viewModel.onStartSale(customer)
                                onStartSale()
                            },
                            onOpenSms = { viewModel.setSection(CustomerSection.SMS) }
                        )
                        CustomerSection.INVOICES -> InvoicesTab(state.invoices, onOpenInvoice)
                        CustomerSection.TRANSACTIONS -> TransactionsTab(state.invoices, onOpenInvoice)
                        CustomerSection.CHEQUES -> ChequesTab(state)
                        CustomerSection.INSTALLMENTS -> InstallmentsTab(state)
                        CustomerSection.SMS -> SmsTab(
                            state = state,
                            customer = customer,
                            onOpenKind = { smsKind = it },
                            onNewMessage = { phone -> customSmsPhone = phone }
                        )
                        CustomerSection.CALLS -> ContactTab(customer, "برقراری تماس", Icons.Outlined.Phone) { context.dial(it) }
                    }
                }
            }
        }
    }
}

/* ---------- سربرگ ---------- */

// در چیدمان راست‌به‌چپ، اولین عنصر سمت راست و آخرین عنصر سمت چپ قرار می‌گیرد
@Composable
private fun HeaderCard(
    title: String,
    showMenu: Boolean,
    onMenu: () -> Unit,
    onBack: () -> Unit
) {
    val c = Tobax.colors

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showMenu) {
            HeaderButton(Icons.Outlined.Menu, "منو", onMenu)
        } else {
            Spacer(Modifier.size(48.dp))
        }
        Text(
            title,
            color = c.text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        // فلش رو به چپ، چون دکمه در سمت چپ است
        HeaderButton(Icons.Outlined.ChevronLeft, "بازگشت", onBack)
    }
}

@Composable
private fun HeaderButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    val c = Tobax.colors
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .size(48.dp)
            .shadow(4.dp, shape)
            .clip(shape)
            .background(c.surface)
            .border(1.dp, c.outline.copy(alpha = 0.6f), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = c.text, modifier = Modifier.size(22.dp))
    }
}

/* ---------- شیشه‌ای ---------- */

/** پنل شیشه‌ای مشترک بین فرم‌ها و پاپ‌آپ‌ها */
@Composable
private fun GlassCard(
    modifier: Modifier = Modifier,
    corner: Int = 28,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = Tobax.colors
    val dark = c.background.luminance() < 0.5f
    val shape = RoundedCornerShape(corner.dp)

    Column(
        modifier = modifier
            .shadow(12.dp, shape)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(c.surface.copy(alpha = 0.92f), c.surface.copy(alpha = 0.74f))
                )
            )
            .background(
                Brush.verticalGradient(
                    0f to c.primary.copy(alpha = 0.18f),
                    0.4f to Color.Transparent
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (dark) 0.30f else 0.95f),
                        Color.White.copy(alpha = 0.06f),
                        c.primary.copy(alpha = 0.40f)
                    )
                ),
                shape
            )
            .padding(16.dp),
        content = content
    )
}

@Composable
private fun GlassDrawer(
    customer: Customer,
    current: CustomerSection,
    counts: Map<CustomerSection, Int>,
    onSelect: (CustomerSection) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val c = Tobax.colors
    val dark = c.background.luminance() < 0.5f
    val shape = RoundedCornerShape(28.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(c.surface.copy(alpha = 0.90f), c.surface.copy(alpha = 0.68f))
                )
            )
            // هاله رنگی ملایم بالای پنل
            .background(
                Brush.verticalGradient(
                    0f to c.primary.copy(alpha = 0.18f),
                    0.4f to Color.Transparent
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (dark) 0.30f else 0.95f),
                        Color.White.copy(alpha = 0.06f),
                        c.primary.copy(alpha = 0.40f)
                    )
                ),
                shape
            )
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(customer.name, 52)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    customer.name,
                    color = c.text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(customer.phone?.fa() ?: "بدون شماره موبایل", color = c.muted, fontSize = 12.sp)
            }
        }

        HorizontalDivider(Modifier.padding(vertical = 14.dp), color = c.muted.copy(alpha = 0.18f))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CustomerSection.entries.forEach { section ->
                DrawerRow(
                    icon = section.icon,
                    title = section.title,
                    tint = if (section == current) c.primary else c.text,
                    selected = section == current,
                    count = counts[section] ?: 0,
                    onClick = { onSelect(section) }
                )
            }
        }

        HorizontalDivider(Modifier.padding(vertical = 10.dp), color = c.muted.copy(alpha = 0.18f))
        DrawerRow(Icons.Outlined.Edit, "ویرایش مشتری", c.text, onClick = onEdit)
        DrawerRow(Icons.Outlined.Delete, "حذف مشتری", c.error, onClick = onDelete)
    }
}

@Composable
private fun DrawerRow(
    icon: ImageVector,
    title: String,
    tint: Color,
    selected: Boolean = false,
    count: Int = 0,
    onClick: () -> Unit
) {
    val c = Tobax.colors
    val shape = RoundedCornerShape(16.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) c.primary.copy(alpha = 0.14f) else Color.Transparent)
            .border(1.dp, if (selected) c.primary.copy(alpha = 0.30f) else Color.Transparent, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            title,
            color = tint,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        if (count > 0) {
            Text(count.fa(), color = c.muted, fontSize = 12.sp)
        }
    }
}

/* ---------- اجزای مشترک ---------- */

@Composable
private fun Avatar(name: String, sizeDp: Int) {
    val c = Tobax.colors
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(c.primary.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            name.trim().take(1),
            color = c.primary,
            fontSize = (sizeDp / 2.6f).sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun Panel(onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val c = Tobax.colors
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.surface)
            .border(1.dp, c.outline.copy(alpha = 0.6f), shape)
            .clickable(enabled = onClick != null) { onClick?.invoke() }
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = content
    )
}

@Composable
private fun InfoRow(
    title: String,
    subtitle: String,
    value: String,
    onClick: (() -> Unit)? = null
) {
    val c = Tobax.colors
    Panel(onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = c.muted, fontSize = 12.sp)
            }
            Text(value, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun EmptyState(message: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(message, color = Tobax.colors.muted, fontSize = 14.sp, textAlign = TextAlign.Center)
    }
}

/* ---------- بخش‌ها ---------- */

@Composable
private fun OverviewTab(
    state: CustomerDetailUiState,
    customer: Customer,
    onOpenInvoice: (String) -> Unit,
    onStartSale: () -> Unit,
    onOpenSms: () -> Unit
) {
    val c = Tobax.colors
    val context = LocalContext.current
    val phone = customer.phone?.takeIf { it.isNotBlank() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Avatar(customer.name, 72)
                Spacer(Modifier.height(10.dp))
                Text(customer.name, color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(phone?.fa() ?: "بدون شماره موبایل", color = c.muted, fontSize = 13.sp)
            }
        }
        item {
            Panel {
                Text("نسیه باقی‌مانده", color = c.muted, fontSize = 12.sp)
                Text(
                    state.debt.money(),
                    color = if (state.debt > 0) c.error else c.text,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
                HorizontalDivider(Modifier.padding(vertical = 6.dp), color = c.outline.copy(alpha = 0.6f))
                Row {
                    Stat("جمع خرید", state.totalPurchases.money(), Modifier.weight(1f))
                    Stat("تعداد خرید", state.purchaseCount.toString().fa(), Modifier.weight(1f))
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onStartSale,
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary)
                ) {
                    Text("فروش جدید", fontWeight = FontWeight.Bold)
                }
                if (phone != null) {
                    ActionIcon(Icons.Outlined.Phone, "تماس") { context.dial(phone) }
                    ActionIcon(Icons.Outlined.Sms, "پیامک") { onOpenSms() }
                }
            }
        }
        item {
            Text(
                "خریدهای اخیر",
                color = c.text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        if (state.invoices.isEmpty()) {
            item { Text("این مشتری هنوز خریدی نداشته است.", color = c.muted, fontSize = 13.sp) }
        } else {
            items(state.invoices.take(5), key = { it.saleId }) { InvoiceRow(it, onOpenInvoice) }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier = Modifier) {
    val c = Tobax.colors
    Column(modifier) {
        Text(label, color = c.muted, fontSize = 12.sp)
        Text(value, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ActionIcon(icon: ImageVector, description: String, onClick: () -> Unit) {
    val c = Tobax.colors
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .size(50.dp)
            .clip(shape)
            .background(c.surface)
            .border(1.dp, c.outline.copy(alpha = 0.6f), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = c.primary)
    }
}

@Composable
private fun InvoiceRow(invoice: CustomerInvoice, onOpenInvoice: (String) -> Unit) {
    InfoRow(
        title = "فاکتور ${invoice.invoiceNumber.toString().fa()}",
        subtitle = "${invoice.createdAtMillis.date()} · ساعت ${DateUtils.formatTime(invoice.createdAtMillis).fa()}",
        value = invoice.totalAmount.money(),
        onClick = { onOpenInvoice(invoice.saleId) }
    )
}

@Composable
private fun InvoicesTab(invoices: List<CustomerInvoice>, onOpenInvoice: (String) -> Unit) {
    if (invoices.isEmpty()) {
        EmptyState("فاکتوری برای این مشتری ثبت نشده است.")
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(invoices, key = { it.saleId }) { InvoiceRow(it, onOpenInvoice) }
        }
    }
}

@Composable
private fun TransactionsTab(invoices: List<CustomerInvoice>, onOpenInvoice: (String) -> Unit) {
    if (invoices.isEmpty()) {
        EmptyState("تراکنشی ثبت نشده است.")
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(invoices, key = { it.saleId }) { invoice ->
                InfoRow(
                    title = "فروش · فاکتور ${invoice.invoiceNumber.toString().fa()}",
                    subtitle = invoice.createdAtMillis.date(),
                    value = invoice.totalAmount.money(),
                    onClick = { onOpenInvoice(invoice.saleId) }
                )
            }
        }
    }
}

@Composable
private fun ChequesTab(state: CustomerDetailUiState) {
    if (state.cheques.isEmpty()) {
        EmptyState("چکی مرتبط با این مشتری ثبت نشده است.")
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.cheques, key = { it.id }) { cheque ->
                val type = if (cheque.type == ChequeType.RECEIVED) "دریافتی" else "پرداختی"
                InfoRow(
                    title = "${cheque.bankName} · $type",
                    subtitle = "شماره ${cheque.chequeNumber.fa()} · سررسید ${cheque.dueDateMillis.date()}",
                    value = cheque.amount.money()
                )
            }
        }
    }
}

@Composable
private fun InstallmentsTab(state: CustomerDetailUiState) {
    val c = Tobax.colors
    if (state.installmentPlans.isEmpty()) {
        EmptyState("طرح اقساطی مرتبط با این مشتری ثبت نشده است.")
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.installmentPlans, key = { it.id }) { plan ->
                val paid = plan.items.count { it.isPaid }
                val progress = if (plan.items.isEmpty()) 0f else paid.toFloat() / plan.items.size
                Panel {
                    Text(plan.title, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("مبلغ کل: ${plan.totalAmount.money()}", color = c.muted, fontSize = 12.sp)
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                        color = c.success,
                        trackColor = c.outline.copy(alpha = 0.4f)
                    )
                    Text("${paid.fa()} از ${plan.items.size.fa()} قسط پرداخت شده", color = c.muted, fontSize = 12.sp)
                }
            }
        }
    }
}

/* ---------- پیامک: انواع پیام ---------- */

private enum class SmsKind(
    val title: String,
    val description: String,
    val pickHint: String,
    val icon: ImageVector,
    val multi: Boolean
) {
    INVOICE(
        title = "ارسال فاکتور",
        description = "فاکتور خرید را برای مشتری بفرست",
        pickHint = "فاکتور مورد نظر را انتخاب کنید",
        icon = Icons.Outlined.ReceiptLong,
        multi = false
    ),
    INSTALLMENT(
        title = "ارسال آخرین سررسید قسط",
        description = "سررسید قسط بعدی را یادآوری کن",
        pickHint = "طرح اقساطی مورد نظر را انتخاب کنید",
        icon = Icons.Outlined.Schedule,
        multi = false
    ),
    CHEQUE(
        title = "ارسال یادآوری چک",
        description = "سررسید چک‌های در جریان را یادآوری کن",
        pickHint = "چک‌های مورد نظر را انتخاب کنید",
        icon = Icons.Outlined.Event,
        multi = true
    )
}

private data class PickItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val value: String
)

/** فقط طرح‌های اقساطی مشتری که هنوز قسط پرداخت‌نشده دارند */
private fun sendablePlans(state: CustomerDetailUiState): List<InstallmentPlan> =
    state.installmentPlans.filter { plan ->
        plan.type == InstallmentType.CUSTOMER && plan.items.any { !it.isPaid }
    }

/** فقط چک‌های در جریان؛ چک پاس‌شده، برگشتی، باطل یا منتقل‌شده یادآوری نمی‌شود */
private fun sendableCheques(state: CustomerDetailUiState): List<Cheque> =
    state.cheques.filter { it.status == ChequeStatus.PENDING }

/** نزدیک‌ترین قسط پرداخت‌نشده */
private fun nextInstallment(plan: InstallmentPlan): InstallmentItem? =
    plan.items.filter { !it.isPaid }.minByOrNull { it.dueDateMillis }

private fun pickItemsFor(kind: SmsKind, state: CustomerDetailUiState): List<PickItem> = when (kind) {
    SmsKind.INVOICE -> state.invoices.map { invoice ->
        PickItem(
            id = invoice.saleId,
            title = "فاکتور ${invoice.invoiceNumber.toString().fa()}",
            subtitle = "${invoice.createdAtMillis.date()} · ساعت ${DateUtils.formatTime(invoice.createdAtMillis).fa()}",
            value = invoice.totalAmount.money()
        )
    }
    SmsKind.INSTALLMENT -> sendablePlans(state).mapNotNull { plan ->
        val next = nextInstallment(plan) ?: return@mapNotNull null
        val overdue = next.dueDateMillis < System.currentTimeMillis()
        PickItem(
            id = plan.id.toString(),
            title = plan.title,
            subtitle = "قسط ${next.installmentNumber.fa()} · سررسید ${next.dueDateMillis.date()}" +
                    if (overdue) " · معوق" else "",
            value = next.amount.money()
        )
    }
    SmsKind.CHEQUE -> sendableCheques(state).map { cheque ->
        val type = if (cheque.type == ChequeType.RECEIVED) "دریافتی" else "پرداختی"
        PickItem(
            id = cheque.id.toString(),
            title = "${cheque.bankName} · $type",
            subtitle = "شماره ${cheque.chequeNumber.fa()} · سررسید ${cheque.dueDateMillis.date()}",
            value = cheque.amount.money()
        )
    }
}

/**
 * ساخت متن نهایی پیامک بر اساس موارد انتخاب‌شده.
 * [linesBySale] اقلام فاکتورها (کلید: saleId) است و فقط برای پیام فاکتور استفاده می‌شود.
 */
private fun buildSmsBody(
    kind: SmsKind,
    state: CustomerDetailUiState,
    customer: Customer,
    ids: List<String>,
    storeName: String,
    storeAddress: String,
    linesBySale: Map<String, List<SaleLine>>
): String {
    val selected = ids.toSet()
    val sb = StringBuilder()
    val headerName = state.userName.ifBlank { storeName }
    if (headerName.isNotBlank()) {
        sb.append(headerName).append("\n")
    }
    sb.append("سلام ${customer.name} عزیز").append("\n\n")

    when (kind) {
        SmsKind.INVOICE -> {
            state.invoices.filter { it.saleId in selected }.forEach { invoice ->
                sb.append("فاکتور شماره ${invoice.invoiceNumber.toString().fa()}").append("\n")
                sb.append("تاریخ: ${invoice.createdAtMillis.date()}").append("\n")
                sb.append("ساعت: ${DateUtils.formatTime(invoice.createdAtMillis).fa()}").append("\n")

                val lines = linesBySale[invoice.saleId].orEmpty()
                if (lines.isNotEmpty()) {
                    sb.append("\nاقلام:").append("\n")
                    lines.forEach { line ->
                        val lineTotal = line.unitPrice * line.quantity
                        sb.append("- ${line.productName}")
                            .append(" | ${line.quantity.fa()} × ${line.unitPrice.money()}")
                            .append(" = ${lineTotal.money()}")
                            .append("\n")
                    }
                    sb.append("\n")
                }

                sb.append("مبلغ کل: ${invoice.totalAmount.money()}").append("\n")
            }
            sb.append("\nاز خرید شما سپاسگزاریم.")
        }
        SmsKind.INSTALLMENT -> {
            sendablePlans(state).filter { it.id.toString() in selected }.forEach { plan ->
                val next = nextInstallment(plan) ?: return@forEach
                val remaining = plan.items.count { !it.isPaid }
                val overdue = next.dueDateMillis < System.currentTimeMillis()
                sb.append("یادآوری سررسید قسط").append("\n")
                sb.append("طرح: ${plan.title}").append("\n")
                sb.append("قسط شماره ${next.installmentNumber.fa()} از ${plan.items.size.fa()}").append("\n")
                sb.append("مبلغ قسط: ${next.amount.money()}").append("\n")
                sb.append("سررسید: ${next.dueDateMillis.date()}")
                if (overdue) sb.append(" (معوق)")
                sb.append("\n")
                sb.append("اقساط باقی‌مانده: ${remaining.fa()}").append("\n")
            }
            sb.append("\nلطفاً نسبت به پرداخت قسط اقدام فرمایید. با تشکر")
        }
        SmsKind.CHEQUE -> {
            sb.append("یادآوری سررسید چک").append("\n")
            sendableCheques(state).filter { it.id.toString() in selected }.forEach { cheque ->
                sb.append("\n")
                sb.append("چک شماره ${cheque.chequeNumber.fa()} بانک ${cheque.bankName}").append("\n")
                sb.append("مبلغ: ${cheque.amount.money()}").append("\n")
                sb.append("سررسید: ${cheque.dueDateMillis.date()}").append("\n")
            }
            sb.append("\nبا تشکر")
        }
    }

    if (storeAddress.isNotBlank()) {
        sb.append("\n\nآدرس: ").append(storeAddress)
    }
    return sb.toString()
}

/* ---------- پیامک: تب و فرم شیشه‌ای ---------- */

@Composable
private fun SmsTab(
    state: CustomerDetailUiState,
    customer: Customer,
    onOpenKind: (SmsKind) -> Unit,
    onNewMessage: (phone: String) -> Unit
) {
    val c = Tobax.colors
    val phone = customer.phone?.takeIf { it.isNotBlank() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Avatar(customer.name, 64)
                Spacer(Modifier.height(8.dp))
                Text(customer.name, color = c.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(phone?.fa() ?: "شماره‌ای ثبت نشده است", color = c.muted, fontSize = 13.sp)
            }
        }

        if (phone == null) {
            item {
                Text(
                    "برای ارسال پیامک ابتدا شماره موبایل مشتری را ثبت کنید.",
                    color = c.muted,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            item {
                Text(
                    "ارسال پیام",
                    color = c.text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(SmsKind.entries.toList(), key = { it.name }) { kind ->
                val count = pickItemsFor(kind, state).size
                SmsKindRow(kind = kind, count = count) { onOpenKind(kind) }
            }
            item {
                Button(
                    onClick = { onNewMessage(phone) },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary)
                ) {
                    Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("پیام جدید", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SmsKindRow(kind: SmsKind, count: Int, onClick: () -> Unit) {
    val c = Tobax.colors
    Panel(onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(c.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(kind.icon, contentDescription = null, tint = c.primary, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(kind.title, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(kind.description, color = c.muted, fontSize = 12.sp)
            }
            if (count > 0) {
                Text(count.fa(), color = c.muted, fontSize = 12.sp)
                Spacer(Modifier.width(6.dp))
            }
            Icon(
                Icons.Outlined.ChevronLeft,
                contentDescription = null,
                tint = c.muted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** فرم شیشه‌ای انتخاب مورد + پاپ‌آپ تأیید ارسال */
@Composable
private fun SmsPickerDialog(
    kind: SmsKind,
    customerName: String,
    items: List<PickItem>,
    onDismiss: () -> Unit,
    onConfirm: (List<String>) -> Unit
) {
    val c = Tobax.colors
    var selected by remember { mutableStateOf(listOf<String>()) }
    var showConfirm by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 580.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(c.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(kind.icon, contentDescription = null, tint = c.primary, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(kind.title, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(kind.pickHint, color = c.muted, fontSize = 12.sp)
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "بستن", tint = c.muted)
                        }
                    }

                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = c.muted.copy(alpha = 0.18f))

                    if (items.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                when (kind) {
                                    SmsKind.INVOICE -> "فاکتوری برای این مشتری ثبت نشده است."
                                    SmsKind.INSTALLMENT -> "قسط پرداخت‌نشده‌ای برای این مشتری وجود ندارد."
                                    SmsKind.CHEQUE -> "چک در جریانی برای این مشتری وجود ندارد."
                                },
                                color = c.muted,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f, fill = false),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(items, key = { it.id }) { item ->
                                val isSelected = item.id in selected
                                PickRow(item = item, selected = isSelected) {
                                    selected = when {
                                        isSelected -> selected - item.id
                                        kind.multi -> selected + item.id
                                        else -> listOf(item.id)
                                    }
                                }
                            }
                        }
                    }

                    if (selected.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { showConfirm = true },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = c.primary)
                        ) {
                            Icon(Icons.Outlined.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (kind.multi) "ادامه (${selected.size.fa()} مورد)" else "ادامه",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showConfirm) {
        Dialog(
            onDismissRequest = { showConfirm = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GlassCard(modifier = Modifier.fillMaxWidth(), corner = 24) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(c.primary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Sms, contentDescription = null, tint = c.primary, modifier = Modifier.size(28.dp))
                            }
                            Spacer(Modifier.height(12.dp))
                            Text("ارسال پیامک", color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "این پیام برای «$customerName» ارسال شود؟",
                                color = c.muted,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(18.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        showConfirm = false
                                        onConfirm(selected)
                                    },
                                    modifier = Modifier.weight(1f).height(46.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = c.primary)
                                ) { Text("بله، ارسال شود", fontWeight = FontWeight.Bold) }
                                OutlinedButton(
                                    onClick = { showConfirm = false },
                                    modifier = Modifier.weight(1f).height(46.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) { Text("انصراف", color = c.text) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PickRow(item: PickItem, selected: Boolean, onClick: () -> Unit) {
    val c = Tobax.colors
    val shape = RoundedCornerShape(16.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) c.primary.copy(alpha = 0.14f) else c.surface.copy(alpha = 0.55f))
            .border(
                1.dp,
                if (selected) c.primary.copy(alpha = 0.55f) else c.outline.copy(alpha = 0.5f),
                shape
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // دایره تیک
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(if (selected) c.primary else Color.Transparent)
                .border(1.5.dp, if (selected) c.primary else c.muted.copy(alpha = 0.6f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    Icons.Outlined.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                item.title,
                color = c.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                item.subtitle,
                color = c.muted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(item.value, color = c.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ContactTab(
    customer: Customer,
    actionTitle: String,
    icon: ImageVector,
    onAction: (String) -> Unit
) {
    val c = Tobax.colors
    val phone = customer.phone?.takeIf { it.isNotBlank() }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Avatar(customer.name, 72)
        Spacer(Modifier.height(12.dp))
        Text(customer.name, color = c.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(phone?.fa() ?: "شماره‌ای ثبت نشده است", color = c.muted, fontSize = 13.sp)
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = { phone?.let(onAction) },
            enabled = phone != null,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = c.primary)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(actionTitle, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CustomSmsDialog(
    phone: String,
    customerName: String,
    onDismiss: () -> Unit,
    onSend: (body: String) -> Unit
) {
    var text by remember { mutableStateOf("") }
    val c = Tobax.colors

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    corner = 24
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            "ارسال پیامک جدید",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.text
                        )
                        Text(
                            "گیرنده: $customerName (${phone.fa()})",
                            fontSize = 13.sp,
                            color = c.muted
                        )

                        OutlinedTextField(
                            value = text,
                            onValueChange = { text = it },
                            label = { Text("متن پیامک") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = c.primary,
                                unfocusedBorderColor = c.outline,
                                focusedLabelColor = c.primary,
                                unfocusedLabelColor = c.muted,
                                focusedTextColor = c.text,
                                unfocusedTextColor = c.text
                            )
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                modifier = Modifier.weight(1f).height(46.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("انصراف", color = c.text)
                            }
                            Button(
                                onClick = {
                                    if (text.isNotBlank()) {
                                        onSend(text.trim())
                                    }
                                },
                                enabled = text.isNotBlank(),
                                modifier = Modifier.weight(1f).height(46.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = c.primary)
                            ) {
                                Text("ارسال پیامک", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}