package com.example.tobax.ui.suppliers

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.core.util.hasCameraPermission
import com.example.tobax.core.util.isCameraPermissionPermanentlyDenied
import com.example.tobax.core.util.openAppSettings
import com.example.tobax.data.repository.ProductPick
import com.example.tobax.data.repository.PurchaseLine
import com.example.tobax.ui.components.ThousandsSeparatorTransformation
import com.example.tobax.ui.sales.scanner.BarcodeAnalyzer
import com.example.tobax.ui.theme.Tobax
import java.util.concurrent.Executors

@Composable
fun PurchaseScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: PurchaseViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val products by viewModel.productResults.collectAsStateWithLifecycle()
    val c = Tobax.colors

    var showScanner by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    var showViewer by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<String?>(null) }
    val editing = state.lines.firstOrNull { it.productId == editingId }

    val photo = rememberInvoicePhotoActions(viewModel.images, onPhoto = viewModel::setImage)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        GlassBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .imePadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "ثبت فاکتور خرید",
                        color = c.text,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    GlassIconButton(Icons.Outlined.ChevronLeft, "بازگشت", onBack)
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "info") {
                        GlassCard(Modifier.fillMaxWidth()) {
                            SectionTitle("مشخصات فاکتور", Icons.Outlined.Receipt)
                            GlassPicker(
                                label = "تأمین‌کننده",
                                valueText = state.suppliers.firstOrNull { it.id == state.supplierId }?.name,
                                hint = if (state.suppliers.isEmpty()) "ابتدا یک تأمین‌کننده اضافه کنید"
                                else "انتخاب تأمین‌کننده",
                                options = state.suppliers.map { it.id to it.name },
                                onSelect = viewModel::selectSupplier
                            )
                            GlassTextField(
                                value = state.invoiceNumber,
                                onValueChange = viewModel::onInvoiceNumberChange,
                                label = "شماره‌ی فاکتور تأمین‌کننده (اختیاری)"
                            )
                            GlassTextField(
                                value = state.note,
                                onValueChange = viewModel::onNoteChange,
                                label = "توضیحات (اختیاری)",
                                singleLine = false,
                                minLines = 2
                            )
                        }
                    }

                    item(key = "photo") {
                        GlassCard(Modifier.fillMaxWidth()) {
                            SectionTitle("عکس فاکتور", Icons.Outlined.PhotoCamera)
                            val path = state.imagePath
                            if (path != null) {
                                InvoiceThumbnail(
                                    store = viewModel.images,
                                    path = path,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(190.dp),
                                    onClick = { showViewer = true }
                                )
                            } else {
                                Text(
                                    "عکس فاکتور کاغذی را بگیرید یا از گالری انتخاب کنید (اختیاری).",
                                    color = c.muted,
                                    fontSize = 13.sp
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GlassButton(
                                    text = "دوربین",
                                    onClick = photo.takePhoto,
                                    style = GlassButtonStyle.Soft,
                                    icon = Icons.Outlined.PhotoCamera,
                                    modifier = Modifier.weight(1f)
                                )
                                GlassButton(
                                    text = "گالری",
                                    onClick = photo.pickPhoto,
                                    style = GlassButtonStyle.Soft,
                                    icon = Icons.Outlined.PhotoLibrary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (path != null) {
                                GlassButton(
                                    text = "حذف عکس",
                                    onClick = viewModel::removeImage,
                                    style = GlassButtonStyle.Danger,
                                    icon = Icons.Outlined.Delete,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    item(key = "lines_header") {
                        GlassCard(Modifier.fillMaxWidth()) {
                            SectionTitle("اقلام خریداری‌شده (${state.lines.size.toFa()})", Icons.Outlined.ShoppingCart)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GlassButton(
                                    text = "اسکن اقلام",
                                    onClick = { showScanner = true },
                                    style = GlassButtonStyle.Soft,
                                    icon = Icons.Outlined.QrCodeScanner,
                                    modifier = Modifier.weight(1f)
                                )
                                GlassButton(
                                    text = "افزودن دستی",
                                    onClick = { showPicker = true },
                                    style = GlassButtonStyle.Soft,
                                    icon = Icons.Outlined.Add,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (state.lines.isEmpty()) {
                                Text(
                                    "کالاهای خریداری‌شده را اسکن کنید یا دستی اضافه کنید.",
                                    color = c.muted,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    items(state.lines, key = { it.productId }) { line ->
                        LineItem(line) { editingId = line.productId }
                    }

                    item(key = "payment") {
                        GlassCard(Modifier.fillMaxWidth()) {
                            SectionTitle("پرداخت", Icons.Outlined.Payments)
                            GlassTextField(
                                value = state.paid,
                                onValueChange = { viewModel.onPaidChange(FormatUtils.digitsOnly(it, 12)) },
                                label = "پرداخت نقدی هنگام خرید (اختیاری)",
                                placeholder = "۰",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                visualTransformation = ThousandsSeparatorTransformation()
                            )

                            state.cheques.forEachIndexed { index, cheque ->
                                key(cheque.key) {
                                    GlassCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(18.dp),
                                        padding = 12.dp
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                "چک ${(index + 1).toFa()}",
                                                color = c.text,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Icon(
                                                Icons.Outlined.Delete,
                                                contentDescription = "حذف چک",
                                                tint = c.error,
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .clickable { viewModel.removeCheque(cheque.key) }
                                                    .padding(3.dp)
                                            )
                                        }
                                        ChequeFields(cheque = cheque, onChange = viewModel::updateCheque)
                                    }
                                }
                            }

                            GlassButton(
                                text = "افزودن چک به این فاکتور",
                                onClick = viewModel::addCheque,
                                style = GlassButtonStyle.Soft,
                                icon = Icons.Outlined.Add,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (state.cheques.isNotEmpty()) {
                                Text(
                                    "چک‌ها هم‌زمان در بخش «چک و اقساط» به‌عنوان چک پرداختی ثبت می‌شوند.",
                                    color = c.muted,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    item(key = "summary") {
                        GlassCard(Modifier.fillMaxWidth()) {
                            SummaryRow("جمع کل فاکتور", "${state.total.toMoney()} تومان", bold = true)
                            SummaryRow("پرداخت نقدی", "${state.paidAmount.toMoney()} تومان")
                            SummaryRow(
                                "چک‌ها (${state.cheques.size.toFa()} فقره)",
                                "${state.chequesTotal.toMoney()} تومان"
                            )
                            SummaryRow(
                                "مانده‌ی نسیه (بدهی)",
                                "${state.credit.toMoney()} تومان",
                                color = when {
                                    state.credit < 0 -> c.error
                                    state.credit > 0 -> GlassAmber
                                    else -> GlassGreen
                                },
                                bold = true
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.error?.let { Text(it, color = c.error, fontSize = 13.sp) }
                    GlassButton(
                        text = if (state.isSaving) "در حال ثبت..." else "ثبت فاکتور خرید",
                        onClick = { viewModel.save(onSaved) },
                        enabled = !state.isSaving,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showScanner) {
        ScannerDialog(
            message = state.scanMessage,
            isError = state.scanIsError,
            itemCount = state.lines.size,
            onBarcode = viewModel::onBarcode,
            onClose = {
                showScanner = false
                viewModel.clearScanMessage()
            }
        )
    }

    if (showPicker) {
        ProductPickerDialog(
            products = products,
            onQuery = viewModel::onProductQueryChange,
            onPick = {
                viewModel.addProduct(it)
                showPicker = false
            },
            onDismiss = {
                showPicker = false
                viewModel.onProductQueryChange("")
            }
        )
    }

    editing?.let { line ->
        EditLineDialog(
            line = line,
            onDismiss = { editingId = null },
            onSave = { quantity, price ->
                viewModel.updateLine(line.productId, quantity, price)
                editingId = null
            },
            onRemove = {
                viewModel.removeLine(line.productId)
                editingId = null
            }
        )
    }

    val viewerPath = state.imagePath
    if (showViewer && viewerPath != null) {
        InvoiceViewerDialog(
            store = viewModel.images,
            path = viewerPath,
            onDismiss = { showViewer = false }
        )
    }
}

@Composable
private fun LineItem(line: PurchaseLine, onClick: () -> Unit) {
    val c = Tobax.colors
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        padding = 12.dp,
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(c.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Text(line.productName.trim().take(1), color = c.primary, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(line.productName, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(
                    "${line.quantity.toFa()} × ${line.unitPrice.toMoney()}",
                    color = c.muted,
                    fontSize = 12.sp
                )
            }
            Text(
                (line.unitPrice * line.quantity).toMoney(),
                color = c.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun EditLineDialog(
    line: PurchaseLine,
    onDismiss: () -> Unit,
    onSave: (quantity: Int, unitPrice: Long) -> Unit,
    onRemove: () -> Unit
) {
    var quantity by remember { mutableStateOf(line.quantity.toString()) }
    var price by remember { mutableStateOf(line.unitPrice.toString()) }

    GlassDialog(title = line.productName, onDismiss = onDismiss) {
        GlassTextField(
            value = quantity,
            onValueChange = { quantity = FormatUtils.digitsOnly(it, 6) },
            label = "تعداد",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        GlassTextField(
            value = price,
            onValueChange = { price = FormatUtils.digitsOnly(it, 12) },
            label = "قیمت خرید هر واحد (تومان)",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            visualTransformation = ThousandsSeparatorTransformation()
        )
        GlassButton(
            text = "ذخیره",
            onClick = { onSave(quantity.toIntOrNull() ?: 0, price.toLongOrNull() ?: 0L) },
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton(
                text = "حذف از فاکتور",
                onClick = onRemove,
                style = GlassButtonStyle.Danger,
                modifier = Modifier.weight(1f)
            )
            GlassButton(
                text = "انصراف",
                onClick = onDismiss,
                style = GlassButtonStyle.Soft,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ProductPickerDialog(
    products: List<ProductPick>,
    onQuery: (String) -> Unit,
    onPick: (ProductPick) -> Unit,
    onDismiss: () -> Unit
) {
    val c = Tobax.colors
    var query by remember { mutableStateOf("") }

    GlassDialog(title = "افزودن کالا", onDismiss = onDismiss) {
        GlassTextField(
            value = query,
            onValueChange = { query = it; onQuery(it) },
            label = "جستجوی نام یا بارکد"
        )
        if (products.isEmpty()) {
            Text("کالایی پیدا نشد.", color = c.muted, fontSize = 13.sp)
        } else {
            products.forEach { product ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onPick(product) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(product.name, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("موجودی: ${product.stockQuantity.toFa()}", color = c.muted, fontSize = 12.sp)
                    }
                    Text(product.purchasePrice.toMoney(), color = c.text, fontSize = 13.sp)
                }
            }
        }
        GlassButton(
            text = "بستن",
            onClick = onDismiss,
            style = GlassButtonStyle.Soft,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** اسکن پیوسته‌ی بارکد؛ تا زمانی که کاربر «پایان اسکن» نزده باز می‌ماند */
@Composable
private fun ScannerDialog(
    message: String?,
    isError: Boolean,
    itemCount: Int,
    onBarcode: (String) -> Unit,
    onClose: () -> Unit
) {
    val c = Tobax.colors
    val context = LocalContext.current
    var granted by remember { mutableStateOf(context.hasCameraPermission()) }
    var permanentlyDenied by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        permanentlyDenied = !ok && context.isCameraPermissionPermanentlyDenied()
    }
    LaunchedEffect(Unit) {
        if (!granted) launcher.launch(Manifest.permission.CAMERA)
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            GlassBackground {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .systemBarsPadding()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("اسکن اقلام خرید", color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)

                    val shape = RoundedCornerShape(24.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(shape)
                            .border(1.dp, c.primary, shape)
                            .background(c.surface.copy(alpha = 0.5f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (granted) {
                            PurchaseCameraPreview(onBarcode = onBarcode, modifier = Modifier.fillMaxSize())
                            Box(
                                Modifier
                                    .width(240.dp)
                                    .height(110.dp)
                                    .border(2.dp, c.primary, RoundedCornerShape(12.dp))
                            )
                        } else {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    if (permanentlyDenied) "دسترسی دوربین رد شده است. از تنظیمات برنامه آن را فعال کنید."
                                    else "برای اسکن بارکد به دسترسی دوربین نیاز است.",
                                    color = c.muted,
                                    textAlign = TextAlign.Center
                                )
                                GlassButton(
                                    text = if (permanentlyDenied) "باز کردن تنظیمات" else "اجازه‌ی دسترسی",
                                    onClick = {
                                        if (permanentlyDenied) context.openAppSettings()
                                        else launcher.launch(Manifest.permission.CAMERA)
                                    }
                                )
                            }
                        }
                    }

                    GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), padding = 12.dp) {
                        Text(
                            message ?: "بارکد کالا را جلوی دوربین بگیرید.",
                            color = when {
                                message == null -> c.muted
                                isError -> c.error
                                else -> c.primary
                            },
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "اقلام فاکتور: ${itemCount.toFa()}",
                            color = c.muted,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    GlassButton(text = "پایان اسکن", onClick = onClose, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun PurchaseCameraPreview(
    onBarcode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnBarcode by rememberUpdatedState(onBarcode)
    val previewView = remember {
        PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
    }

    DisposableEffect(lifecycleOwner) {
        val executor = Executors.newSingleThreadExecutor()
        val analyzer = BarcodeAnalyzer { code -> currentOnBarcode(code) }
        val providerFuture = ProcessCameraProvider.getInstance(context)
        var cameraProvider: ProcessCameraProvider? = null
        var disposed = false

        providerFuture.addListener({
            if (disposed) return@addListener
            try {
                val provider = providerFuture.get()
                cameraProvider = provider

                val preview = Preview.Builder().build()
                preview.setSurfaceProvider(previewView.surfaceProvider)

                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analysis.setAnalyzer(executor, analyzer)

                provider.unbindAll()
                provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis
                )
            } catch (e: Exception) {
                // دوربین در دسترس نیست؛ کاربر می‌تواند از «افزودن دستی» استفاده کند
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            disposed = true
            cameraProvider?.unbindAll()
            executor.execute { analyzer.close() }
            executor.shutdown()
        }
    }

    AndroidView(factory = { previewView }, modifier = modifier)
}