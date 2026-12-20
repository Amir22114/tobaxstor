package com.example.tobax.ui.suppliers

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.tobax.core.util.hasCameraPermission
import com.example.tobax.data.files.InvoiceImageStore
import com.example.tobax.ui.theme.Tobax
import kotlinx.coroutines.launch

class InvoicePhotoActions(
    val takePhoto: () -> Unit,
    val pickPhoto: () -> Unit
)

/**
 * دوربین و گالری برای عکس فاکتور. وقتی عکس آماده شد، مسیر فایل داخل برنامه به onPhoto داده می‌شود.
 */
@Composable
fun rememberInvoicePhotoActions(
    store: InvoiceImageStore,
    onPhoto: (String) -> Unit
): InvoicePhotoActions {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnPhoto by rememberUpdatedState(onPhoto)
    var pendingPath by rememberSaveable { mutableStateOf<String?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val path = pendingPath
        pendingPath = null
        if (path != null) {
            if (ok) {
                scope.launch {
                    store.compress(path)
                    currentOnPhoto(path)
                }
            } else {
                store.delete(path)
            }
        }
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch { store.importFrom(uri)?.let { currentOnPhoto(it) } }
        }
    }

    fun launchCamera() {
        val file = store.newFile()
        pendingPath = file.absolutePath
        cameraLauncher.launch(store.uriFor(file))
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) launchCamera()
    }

    return remember(store) {
        InvoicePhotoActions(
            takePhoto = {
                if (context.hasCameraPermission()) launchCamera()
                else permissionLauncher.launch(Manifest.permission.CAMERA)
            },
            pickPhoto = { galleryLauncher.launch("image/*") }
        )
    }
}

private data class ThumbState(val image: ImageBitmap?, val done: Boolean)

/** پیش‌نمایش عکس فاکتور */
@Composable
fun InvoiceThumbnail(
    store: InvoiceImageStore,
    path: String,
    modifier: Modifier = Modifier,
    maxSide: Int = 900,
    onClick: (() -> Unit)? = null
) {
    val c = Tobax.colors
    val state by produceState(ThumbState(null, false), path) {
        value = ThumbState(store.load(path, maxSide)?.asImageBitmap(), true)
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(c.surface.copy(alpha = 0.4f))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        val image = state.image
        when {
            image != null -> Image(
                bitmap = image,
                contentDescription = "عکس فاکتور",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            state.done -> Text("تصویر در دسترس نیست", color = c.muted, fontSize = 12.sp)
            else -> Text("در حال بارگذاری...", color = c.muted, fontSize = 12.sp)
        }
    }
}

/** نمایش تمام‌صفحه‌ی عکس با امکان بزرگ‌نمایی */
@Composable
fun InvoiceViewerDialog(
    store: InvoiceImageStore,
    path: String,
    onDismiss: () -> Unit
) {
    val state by produceState(ThumbState(null, false), path) {
        value = ThumbState(store.load(path, 2000)?.asImageBitmap(), true)
    }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .systemBarsPadding()
        ) {
            val image = state.image
            if (image != null) {
                Image(
                    bitmap = image,
                    contentDescription = "عکس فاکتور",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 5f)
                                offset = if (scale == 1f) Offset.Zero else offset + pan
                            }
                        }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        }
                )
            } else {
                Text(
                    if (state.done) "تصویر در دسترس نیست" else "در حال بارگذاری...",
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            GlassIconButton(
                icon = Icons.Outlined.Close,
                description = "بستن",
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
            )
        }
    }
}
