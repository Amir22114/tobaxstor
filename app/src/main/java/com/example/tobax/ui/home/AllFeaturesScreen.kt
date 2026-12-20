package com.example.tobax.ui.home

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tobax.core.util.FormatUtils

/** صفحه «بیشتر»: همه امکانات با ستاره برای انتخاب دسترسی سریع */
@Composable
fun AllFeaturesScreen(
    onFeatureClick: (AppFeature) -> Unit,
    onOpenAccount: () -> Unit
) {
    val context = LocalContext.current
    val favorites by FavoriteFeatures.items.collectAsState()

    LaunchedEffect(Unit) { FavoriteFeatures.load(context) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(HomeBackground)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("همه امکانات", color = TextMain, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(
                text = "تا ۴ مورد را ستاره‌دار کنید تا در صفحه اصلی نمایش داده شوند " +
                        "(${FormatUtils.toPersianDigits(favorites.size.toString())} از ۴)",
                color = TextMuted,
                fontSize = 13.sp
            )

            AppFeature.entries.forEach { feature ->
                val selected = feature in favorites
                val shape = RoundedCornerShape(18.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(CardColor)
                        .border(1.dp, CardBorder, shape)
                        .clickable { onFeatureClick(feature) }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconBox(feature.icon, feature.tint, 42)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(feature.title, color = TextMain, fontSize = 15.sp)
                        if (!feature.available) {
                            Text("به‌زودی", color = TextMuted, fontSize = 11.sp)
                        }
                    }
                    IconButton(
                        onClick = {
                            if (!FavoriteFeatures.toggle(context, feature)) {
                                Toast.makeText(
                                    context,
                                    "اول ستاره یکی از موارد را بردارید.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (selected) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = if (selected) "حذف از دسترسی سریع" else "افزودن به دسترسی سریع",
                            tint = if (selected) Color(0xFFF0A93B) else TextMuted
                        )
                    }
                }
            }

            val accountShape = RoundedCornerShape(18.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(accountShape)
                    .background(CardColor)
                    .border(1.dp, CardBorder, accountShape)
                    .clickable(onClick = onOpenAccount)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconBox(Icons.Outlined.AccountCircle, Color(0xFF179E93), 42)
                Spacer(Modifier.width(12.dp))
                Text("حساب کاربری", color = TextMain, fontSize = 15.sp)
            }

            // فضای انتهایی تا آخرین مورد پشت نوار پایین نماند
            Spacer(
                Modifier
                    .navigationBarsPadding()
                    .height(96.dp)
            )
        }
    }
}