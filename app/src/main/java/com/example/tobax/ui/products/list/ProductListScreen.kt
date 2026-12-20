package com.example.tobax.ui.products.list

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.domain.model.Product
import com.example.tobax.ui.components.ChipTone
import com.example.tobax.ui.components.TobaxChoiceChip
import com.example.tobax.ui.components.TobaxSearchField
import com.example.tobax.ui.components.TobaxTopBar
import com.example.tobax.ui.theme.Tobax
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun ProductListScreen(
    onAddProduct: () -> Unit,
    onEditProduct: (productId: String) -> Unit,
    onDrawerOpenChange: (Boolean) -> Unit = {},
    viewModel: ProductListViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val c = Tobax.colors

    // نمایش صفحه‌ی تمام‌صفحه‌ی سود هر کالا
    var showProfit by remember { mutableStateOf(false) }

    // وقتی منو یا صفحه‌ی سود باز است نوار پایین اپ مخفی می‌شود
    val drawerOpen = drawerState.targetValue == DrawerValue.Open
    val hideBottomBar = drawerOpen || showProfit
    LaunchedEffect(hideBottomBar) { onDrawerOpenChange(hideBottomBar) }
    DisposableEffect(Unit) {
        onDispose { onDrawerOpenChange(false) }
    }

    snackbarMsg?.let { msg ->
        AlertDialog(
            onDismissRequest = viewModel::onDismissSnackbar,
            title = { Text("اطلاعیه", style = MaterialTheme.typography.titleMedium) },
            text = { Text(msg, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = viewModel::onDismissSnackbar) {
                    Text("باشه")
                }
            }
        )
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(modifier = Modifier.fillMaxSize()) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = c.surface,
                        modifier = Modifier.width(280.dp)
                    ) {
                        ProductsDrawerContent(
                            state = state,
                            onFilterSelect = { filter ->
                                viewModel.onFilterChange(filter)
                                scope.launch { drawerState.close() }
                            },
                            onAddProduct = {
                                scope.launch { drawerState.close() }
                                onAddProduct()
                            },
                            onShowProfit = {
                                scope.launch { drawerState.close() }
                                showProfit = true
                            },
                            onCloseDrawer = {
                                scope.launch { drawerState.close() }
                            }
                        )
                    }
                }
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    ProductListContent(
                        state = state,
                        onMenuClick = { scope.launch { drawerState.open() } },
                        onQueryChange = viewModel::onQueryChange,
                        onFilterClear = { viewModel.onFilterChange(ProductFilter.ALL) },
                        onEditProduct = onEditProduct,
                        onDeleteProduct = viewModel::onDeleteProduct
                    )
                    BottomBarGlow(modifier = Modifier.align(Alignment.BottomCenter))
                }
            }

            // لایه‌ی تمام‌صفحه‌ی سود هر کالا (روی کل صفحه، بدون دیالوگ)
            if (showProfit) {
                BackHandler { showProfit = false }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        // جلوگیری از رسیدن لمس‌ها به لیست زیرین
                        .pointerInput(Unit) {}
                ) {
                    ProductProfitContent(
                        products = state.products,
                        onClose = { showProfit = false }
                    )
                }
            }
        }
    }
}

/**
 * هاله‌ی نور کم‌رنگ پشت نوار پایین (جایگزین گرادیان)
 * نوار پایین روی این لایه کشیده می‌شود؛ اگر هاله با نوار هم‌تراز نبود
 * مقدارهای barHeight / barBottomGap / barHorizontalGap را تنظیم کن.
 */
@Composable
private fun BottomBarGlow(modifier: Modifier = Modifier) {
    val c = Tobax.colors
    val barHeight = 64.dp
    val barBottomGap = 12.dp
    val barHorizontalGap = 16.dp
    val shape = RoundedCornerShape(50)

    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = barHorizontalGap)
            .padding(bottom = barBottomGap)
            .fillMaxWidth()
            .height(barHeight)
            .shadow(
                elevation = 26.dp,
                shape = shape,
                clip = false,
                ambientColor = c.primary.copy(alpha = 0.30f),
                spotColor = c.primary.copy(alpha = 0.30f)
            )
    )
}

@Composable
private fun ProductsDrawerContent(
    state: ProductListUiState,
    onFilterSelect: (ProductFilter) -> Unit,
    onAddProduct: () -> Unit,
    onShowProfit: () -> Unit,
    onCloseDrawer: () -> Unit
) {
    val c = Tobax.colors

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        // سربرگ منو
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(c.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Inventory2,
                        contentDescription = null,
                        tint = c.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = "مدیریت انبار و کالاها",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = c.text
                    )
                    Text(
                        text = "منوی دسترسی سریع",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = c.muted
                    )
                }
            }
            IconButton(
                onClick = onCloseDrawer,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "بستن منو",
                    tint = c.muted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // آمار خلاصه انبار
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatCard(
                title = "کل کالاها",
                value = "${FormatUtils.toPersianDigits(state.totalCount.toString())} عدد",
                color = c.primary,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = "کم‌موجودی",
                value = "${FormatUtils.toPersianDigits(state.lowStockCount.toString())} عدد",
                color = if (state.lowStockCount > 0) c.error else c.success,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = c.outline)
        Spacer(modifier = Modifier.height(12.dp))

        // بخش میانی (قابل اسکرول)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "فیلترها و دسترسی‌ها",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = c.muted,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )

            DrawerItem(
                label = "همه کالاها",
                icon = Icons.Outlined.Inventory2,
                selected = state.filter == ProductFilter.ALL,
                accent = c.primary,
                onClick = { onFilterSelect(ProductFilter.ALL) }
            )

            DrawerItem(
                label = "کالاهای کم‌موجودی",
                icon = Icons.Outlined.WarningAmber,
                selected = state.filter == ProductFilter.LOW_STOCK,
                accent = c.error,
                onClick = { onFilterSelect(ProductFilter.LOW_STOCK) },
                badge = if (state.lowStockCount > 0) {
                    FormatUtils.toPersianDigits(state.lowStockCount.toString())
                } else null
            )

            DrawerItem(
                label = "سود هر کالا",
                icon = Icons.Outlined.MonetizationOn,
                selected = false,
                accent = c.success,
                onClick = onShowProfit
            )

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = c.outline.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.height(6.dp))

            DrawerItem(
                label = "افزودن کالای جدید",
                icon = Icons.Outlined.AddCircleOutline,
                selected = false,
                accent = c.primary,
                onClick = onAddProduct,
                highlighted = true
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // توضیحات پایین منو (ثابت)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(c.background)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = "برای ویرایش قیمت یا موجودی، کالا را از لیست انتخاب کنید.",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 17.sp),
                color = c.muted
            )
        }
    }
}

/**
 * آیتم فشرده و حرفه‌ای منوی کشویی
 */
@Composable
private fun DrawerItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
    highlighted: Boolean = false
) {
    val c = Tobax.colors
    val shape = RoundedCornerShape(10.dp)

    val containerColor = when {
        selected -> accent.copy(alpha = 0.12f)
        highlighted -> c.primaryContainer.copy(alpha = 0.45f)
        else -> Color.Transparent
    }
    val contentColor = when {
        selected || highlighted -> accent
        else -> c.text
    }
    val iconColor = if (selected || highlighted) accent else c.muted

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(shape)
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(end = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // نوار شاخص آیتم انتخاب‌شده
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(20.dp)
                .clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                .background(if (selected) accent else Color.Transparent)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.sp,
                fontWeight = if (selected || highlighted) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = contentColor,
            modifier = Modifier.weight(1f)
        )
        if (badge != null) {
            BadgeText(text = badge, color = c.error)
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val c = Tobax.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.08f))
            .border(1.dp, color.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = c.muted
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = color
            )
        }
    }
}

@Composable
private fun BadgeText(text: String, color: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
        color = color,
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 7.dp, vertical = 2.dp)
    )
}

// ───────────────────────── سود هر کالا ─────────────────────────

/** سود هر واحد = قیمت فروش − قیمت خرید */
private fun profitOf(product: Product): Long =
    product.salePrice - product.purchasePrice

/** درصد سود بر اساس قیمت فروش */
private fun marginOf(product: Product): Double {
    val sale = product.salePrice.toDouble()
    return if (sale > 0.0) profitOf(product).toDouble() / sale * 100.0 else 0.0
}

@Composable
private fun ProductProfitContent(
    products: List<Product>,
    onClose: () -> Unit
) {
    val c = Tobax.colors
    val sorted = remember(products) { products.sortedByDescending { profitOf(it) } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "سود هر کالا",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = c.text
                )
                Text(
                    text = "${FormatUtils.toPersianDigits(products.size.toString())} کالا؛ مرتب‌شده از بیشترین سود",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = c.muted
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "بستن",
                    tint = c.muted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (sorted.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "هنوز کالایی ثبت نشده است.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.muted
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items = sorted, key = { it.id }) { product ->
                    ProfitItem(product = product)
                }
            }
        }
    }
}

@Composable
private fun ProfitItem(product: Product) {
    val c = Tobax.colors
    val shape = RoundedCornerShape(14.dp)

    val profit = profitOf(product)
    val margin = marginOf(product)
    val isLoss = profit < 0L
    val tone = if (isLoss) c.error else c.success
    val marginText = FormatUtils.toPersianDigits(String.format(Locale.US, "%.1f", margin))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.surface)
            .border(1.dp, c.outline, shape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            BadgeText(text = "$marginText٪", color = tone)
        }

        HorizontalDivider(color = c.outline.copy(alpha = 0.6f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ProfitCell(
                title = "قیمت خرید",
                value = "${FormatUtils.formatAmount(product.purchasePrice)} تومان",
                color = c.text,
                modifier = Modifier.weight(1f)
            )
            ProfitCell(
                title = "قیمت فروش",
                value = "${FormatUtils.formatAmount(product.salePrice)} تومان",
                color = c.primary,
                modifier = Modifier.weight(1f)
            )
            ProfitCell(
                title = if (isLoss) "زیان هر واحد" else "سود هر واحد",
                value = "${FormatUtils.formatAmount(profit)} تومان",
                color = tone,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ProfitCell(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val c = Tobax.colors
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = c.muted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            ),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ───────────────────────── لیست کالاها ─────────────────────────

@Composable
private fun ProductListContent(
    state: ProductListUiState,
    onMenuClick: () -> Unit,
    onQueryChange: (String) -> Unit,
    onFilterClear: () -> Unit,
    onEditProduct: (String) -> Unit,
    onDeleteProduct: (String) -> Unit
) {
    val c = Tobax.colors
    var deletingProduct by remember { mutableStateOf<Product?>(null) }

    deletingProduct?.let { product ->
        AlertDialog(
            onDismissRequest = { deletingProduct = null },
            title = { Text("حذف کالا", style = MaterialTheme.typography.titleMedium) },
            text = { Text("آیا از حذف «${product.name}» اطمینان دارید؟", style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProduct(product.id)
                        deletingProduct = null
                    }
                ) {
                    Text("حذف", color = c.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingProduct = null }) {
                    Text("انصراف")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .statusBarsPadding()
            .padding(start = 14.dp, end = 14.dp, top = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TobaxTopBar(
            title = "کالاها",
            onMenuClick = onMenuClick
        )

        if (state.filter == ProductFilter.LOW_STOCK) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TobaxChoiceChip(
                    text = "فیلتر: کالاهای کم‌موجودی ✕",
                    tone = ChipTone.Error,
                    onClick = onFilterClear
                )
                Text(
                    text = "${FormatUtils.toPersianDigits(state.products.size.toString())} کالا",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted
                )
            }
        }

        TobaxSearchField(
            value = state.query,
            onValueChange = onQueryChange,
            placeholder = "جستجوی نام یا بارکد"
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            when {
                state.isLoading -> Unit
                state.products.isEmpty() -> {
                    Text(
                        text = if (state.filter == ProductFilter.LOW_STOCK) {
                            "هیچ کالای کم‌موجودی یافت نشد."
                        } else if (state.query.isBlank()) {
                            "هنوز کالایی ثبت نشده است.\nاز منوی کنار می‌توانید کالای جدید اضافه کنید."
                        } else {
                            "کالایی با این مشخصات پیدا نشد."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.muted,
                        modifier = Modifier.padding(bottom = 96.dp)
                    )
                }
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 108.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(items = state.products, key = { it.id }) { product ->
                            ProductCard(
                                product = product,
                                onClick = { onEditProduct(product.id) },
                                onDelete = { deletingProduct = product }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductCard(
    product: Product,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val c = Tobax.colors
    val shape = RoundedCornerShape(16.dp)
    val imageUri: String? = product.imageUri

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.surface)
            .border(1.dp, c.outline, shape)
            .clickable(onClick = onClick)
    ) {
        // بخش عکس
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.25f)
                .background(c.primary.copy(alpha = 0.06f))
        ) {
            if (!imageUri.isNullOrBlank()) {
                AsyncImage(
                    model = imageUri,
                    contentDescription = product.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.Image,
                    contentDescription = null,
                    tint = c.muted.copy(alpha = 0.6f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(34.dp)
                )
            }

            if (product.isLowStock) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(CircleShape)
                        .background(c.surface.copy(alpha = 0.92f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "کم‌موجودی",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = c.error
                    )
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(c.surface.copy(alpha = 0.92f))
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "حذف",
                    tint = c.error,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // اطلاعات کالا
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "موجودی: ${FormatUtils.toPersianDigits(product.stockQuantity.toString())} ${product.unit}",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = if (product.isLowStock) c.error else c.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${FormatUtils.formatAmount(product.salePrice)} تومان",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = c.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}