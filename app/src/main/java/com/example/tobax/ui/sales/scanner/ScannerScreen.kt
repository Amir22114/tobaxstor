package com.example.tobax.ui.sales.scanner

import android.Manifest
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tobax.core.util.hasCameraPermission
import com.example.tobax.core.util.isCameraPermissionPermanentlyDenied
import com.example.tobax.core.util.openAppSettings
import com.example.tobax.ui.components.ThousandsSeparatorTransformation
import com.example.tobax.ui.components.TobaxButton
import com.example.tobax.ui.components.TobaxTextField
import com.example.tobax.ui.components.TobaxTopBar
import com.example.tobax.ui.theme.Tobax
import java.util.concurrent.Executors

/** نسبت ارتفاع دوربین به ناحیه‌ی پیام‌ها (زیر دکمه‌ها) */
private const val CAMERA_WEIGHT = 1f
private const val INFO_WEIGHT = 0.5f

/** همه‌ی اتفاق‌هایی که UI به ViewModel یا ناوبری گزارش می‌دهد */
private class ScannerActions(
    val onBack: () -> Unit,
    val onBarcodeDetected: (String) -> Unit,
    val onCameraError: () -> Unit,
    val onScanHoldChanged: (Boolean) -> Unit,
    val onRequestPermission: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onNewProductNameChanged: (String) -> Unit,
    val onNewProductPriceChanged: (String) -> Unit,
    val onNewProductStockChanged: (String) -> Unit,
    val onNewProductUnitChanged: (String) -> Unit,
    val onNewProductSaved: () -> Unit,
    val onNewProductDismissed: () -> Unit
)

/**
 * لایه‌ی View: فقط کارهای فریم‌ورک اندروید (مجوز، تنظیمات، صدا) را انجام می‌دهد.
 * همه‌ی state و منطق در ScannerViewModel است.
 */
@Composable
fun ScannerScreen(
    onBack: () -> Unit,
    viewModel: ScannerViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toneGenerator = rememberToneGenerator()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onPermissionStatusChanged(
            when {
                granted -> CameraPermissionStatus.Granted
                context.isCameraPermissionPermanentlyDenied() -> CameraPermissionStatus.PermanentlyDenied
                else -> CameraPermissionStatus.Denied
            }
        )
    }

    LaunchedEffect(Unit) {
        if (context.hasCameraPermission()) {
            viewModel.onPermissionStatusChanged(CameraPermissionStatus.Granted)
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // بعد از برگشت از تنظیمات، اگر مجوز داده شده باشد دوربین روشن می‌شود
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (context.hasCameraPermission()) {
            viewModel.onPermissionStatusChanged(CameraPermissionStatus.Granted)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.sounds.collect { sound ->
            when (sound) {
                ScanSound.Success -> toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 150)
                ScanSound.Error -> toneGenerator?.startTone(ToneGenerator.TONE_PROP_NACK, 300)
            }
        }
    }

    ScannerContent(
        state = state,
        actions = ScannerActions(
            onBack = onBack,
            onBarcodeDetected = viewModel::onBarcodeDetected,
            onCameraError = viewModel::onCameraError,
            onScanHoldChanged = viewModel::onScanHoldChanged,
            onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            onOpenSettings = { context.openAppSettings() },
            onNewProductNameChanged = viewModel::onNewProductNameChanged,
            onNewProductPriceChanged = viewModel::onNewProductPriceChanged,
            onNewProductStockChanged = viewModel::onNewProductStockChanged,
            onNewProductUnitChanged = viewModel::onNewProductUnitChanged,
            onNewProductSaved = viewModel::onNewProductSaved,
            onNewProductDismissed = viewModel::onNewProductDismissed
        )
    )
}

@Composable
private fun rememberToneGenerator(): ToneGenerator? {
    // روی بعضی دستگاه‌ها ساخت ToneGenerator خطا می‌دهد؛ در این صورت فقط صدا نمی‌آید
    val tone = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 100) }.getOrNull()
    }
    DisposableEffect(tone) {
        onDispose { tone?.release() }
    }
    return tone
}

@Composable
private fun ScannerContent(
    state: ScannerUiState,
    actions: ScannerActions
) {
    val c = Tobax.colors

    state.newProduct?.let { form ->
        NewProductDialog(form = form, actions = actions)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .statusBarsPadding()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TobaxTopBar(title = "اسکن بارکد")

        // دوربین
        CameraArea(
            state = state,
            actions = actions,
            modifier = Modifier
                .weight(CAMERA_WEIGHT)
                .fillMaxWidth()
        )

        // دکمه‌ی اسکن و بازگشت: درست زیر دوربین
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HoldToScanButton(
                holding = state.isScanning,
                enabled = state.canScan,
                onHoldChange = actions.onScanHoldChanged,
                modifier = Modifier.weight(1f)
            )
            TobaxButton(
                text = "بازگشت",
                onClick = actions.onBack,
                modifier = Modifier.weight(1f)
            )
        }

        // پیام‌ها زیر دکمه‌ها
        Column(
            modifier = Modifier
                .weight(INFO_WEIGHT)
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (val scan = state.lastScan) {
                is ScanResult.Added -> Text(
                    text = "«${scan.product.name}» به فاکتور اضافه شد (تعداد: ${scan.quantity}).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.primary,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
                is ScanResult.NotFound -> Text(
                    text = "کالایی با بارکد ${scan.barcode} پیدا نشد.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.error,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
                is ScanResult.Shortage -> Text(
                    text = scan.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.error,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
                null -> Unit
            }

            Text(
                text = "اقلام سبد: ${state.itemCount}",
                style = MaterialTheme.typography.bodyMedium,
                color = c.muted,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CameraArea(
    state: ScannerUiState,
    actions: ScannerActions,
    modifier: Modifier = Modifier
) {
    val c = Tobax.colors
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .border(1.dp, c.primary, shape)
            .background(c.surface, shape),
        contentAlignment = Alignment.Center
    ) {
        when (state.permission) {
            CameraPermissionStatus.Unknown -> Unit

            CameraPermissionStatus.Denied -> CameraMessage(
                text = "برای اسکن بارکد به دسترسی دوربین نیاز است.",
                actionText = "اجازه‌ی دسترسی",
                onAction = actions.onRequestPermission
            )

            CameraPermissionStatus.PermanentlyDenied -> CameraMessage(
                text = "دسترسی دوربین رد شده است. از تنظیمات برنامه آن را فعال کنید.",
                actionText = "باز کردن تنظیمات",
                onAction = actions.onOpenSettings
            )

            CameraPermissionStatus.Granted -> {
                if (state.isCameraFailed) {
                    CameraMessage(
                        text = "دوربین در دسترس نیست.",
                        actionText = null,
                        onAction = {}
                    )
                } else {
                    CameraPreview(
                        onBarcode = actions.onBarcodeDetected,
                        onCameraError = actions.onCameraError,
                        modifier = Modifier.fillMaxSize()
                    )
                    // کادر راهنما؛ هنگام اسکن سبز می‌شود
                    Box(
                        modifier = Modifier
                            .width(240.dp)
                            .height(110.dp)
                            .border(
                                width = 2.dp,
                                color = if (state.isScanning) c.success else c.primary,
                                shape = RoundedCornerShape(12.dp)
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun CameraMessage(
    text: String,
    actionText: String?,
    onAction: () -> Unit
) {
    Column(
        modifier = Modifier.padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = Tobax.colors.muted,
            textAlign = TextAlign.Center
        )
        if (actionText != null) {
            TobaxButton(text = actionText, onClick = onAction)
        }
    }
}

@Composable
private fun HoldToScanButton(
    holding: Boolean,
    enabled: Boolean,
    onHoldChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = Tobax.colors
    val currentOnHoldChange by rememberUpdatedState(onHoldChange)

    val container = when {
        !enabled -> c.outline
        holding -> c.success
        else -> c.primaryButton
    }
    val content = when {
        !enabled -> c.muted
        holding -> Color.White
        else -> c.onPrimaryButton
    }

    Box(
        modifier = modifier
            .height(56.dp)
            .background(container, RoundedCornerShape(16.dp))
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onPress = {
                        currentOnHoldChange(true)
                        try {
                            tryAwaitRelease()
                        } finally {
                            currentOnHoldChange(false)
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (holding) "در حال اسکن..." else "نگه دارید",
            style = MaterialTheme.typography.labelLarge,
            color = content
        )
    }
}

@Composable
private fun NewProductDialog(
    form: NewProductForm,
    actions: ScannerActions
) {
    val thousands = ThousandsSeparatorTransformation()
    val numberKeyboard = KeyboardOptions(keyboardType = KeyboardType.Number)

    AlertDialog(
        onDismissRequest = { if (!form.isSaving) actions.onNewProductDismissed() },
        title = { Text(text = "ثبت کالای جدید", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "بارکد: ${form.barcode}",
                    style = MaterialTheme.typography.bodyMedium
                )
                TobaxTextField(
                    value = form.name,
                    onValueChange = actions.onNewProductNameChanged,
                    label = "نام کالا",
                    enabled = !form.isSaving
                )
                TobaxTextField(
                    value = form.salePrice,
                    onValueChange = actions.onNewProductPriceChanged,
                    label = "قیمت فروش (تومان)",
                    placeholder = "850,000",
                    enabled = !form.isSaving,
                    keyboardOptions = numberKeyboard,
                    visualTransformation = thousands
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TobaxTextField(
                        value = form.stock,
                        onValueChange = actions.onNewProductStockChanged,
                        label = "موجودی",
                        placeholder = "0",
                        enabled = !form.isSaving,
                        keyboardOptions = numberKeyboard,
                        modifier = Modifier.weight(1f)
                    )
                    TobaxTextField(
                        value = form.unit,
                        onValueChange = actions.onNewProductUnitChanged,
                        label = "واحد",
                        enabled = !form.isSaving,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (form.error != null) {
                    Text(
                        text = form.error,
                        style = MaterialTheme.typography.bodySmall,
                        color = Tobax.colors.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = actions.onNewProductSaved,
                enabled = !form.isSaving
            ) {
                Text(if (form.isSaving) "در حال ذخیره..." else "افزودن")
            }
        },
        dismissButton = {
            TextButton(
                onClick = actions.onNewProductDismissed,
                enabled = !form.isSaving
            ) {
                Text("انصراف")
            }
        }
    )
}

@Composable
private fun CameraPreview(
    onBarcode: (String) -> Unit,
    onCameraError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnBarcode by rememberUpdatedState(onBarcode)
    val currentOnCameraError by rememberUpdatedState(onCameraError)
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
                currentOnCameraError()
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            disposed = true
            cameraProvider?.unbindAll()
            // بستن اسکنر بعد از اتمام فریم‌های در حال پردازش
            executor.execute { analyzer.close() }
            executor.shutdown()
        }
    }

    AndroidView(factory = { previewView }, modifier = modifier)
}
