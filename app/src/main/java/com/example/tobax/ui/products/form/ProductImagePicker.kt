package com.example.tobax.ui.products.form

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.tobax.ui.theme.Tobax

/**
 * کادر انتخاب عکس اختیاری کالا.
 * نیازی به مجوز ندارد؛ از انتخابگر عکس سیستم استفاده می‌کند.
 */
@Composable
fun ProductImagePicker(
    imageUri: String?,
    onImagePicked: (Uri?) -> Unit,
    onImageRemoved: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val c = Tobax.colors
    val shape = RoundedCornerShape(16.dp)

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = onImagePicked
    )
    val openPicker = {
        launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.6f)
            .clip(shape)
            .background(c.surface)
            .border(1.dp, c.outline, shape)
            .alpha(if (enabled) 1f else 0.6f)
            .clickable(enabled = enabled && imageUri.isNullOrBlank()) { openPicker() }
    ) {
        if (imageUri.isNullOrBlank()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Outlined.AddPhotoAlternate,
                    contentDescription = null,
                    tint = c.primary,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = "افزودن عکس کالا (اختیاری)",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = c.muted,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        } else {
            AsyncImage(
                model = imageUri,
                contentDescription = "عکس کالا",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PickerActionButton(
                    icon = Icons.Outlined.Edit,
                    description = "تغییر عکس",
                    tint = c.primary,
                    enabled = enabled,
                    onClick = { openPicker() }
                )
                PickerActionButton(
                    icon = Icons.Outlined.Delete,
                    description = "حذف عکس",
                    tint = c.error,
                    enabled = enabled,
                    onClick = onImageRemoved
                )
            }
        }
    }
}

@Composable
private fun PickerActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    tint: androidx.compose.ui.graphics.Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val c = Tobax.colors
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(c.surface.copy(alpha = 0.92f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}