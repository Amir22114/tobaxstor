package com.example.tobax.ui.more

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tobax.ui.theme.Tobax
import com.example.tobax.ui.theme.TobaxTheme

private val Bg: Color @Composable get() = MaterialTheme.colorScheme.background
private val CardBg: Color @Composable get() = MaterialTheme.colorScheme.surface
private val Line: Color @Composable get() = MaterialTheme.colorScheme.outline
private val Teal: Color @Composable get() = MaterialTheme.colorScheme.primary
private val Mint: Color @Composable get() = MaterialTheme.colorScheme.primaryContainer
private val Ink: Color @Composable get() = MaterialTheme.colorScheme.onSurface
private val Muted: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
private val Red: Color @Composable get() = MaterialTheme.colorScheme.error
private val Green: Color @Composable get() = MaterialTheme.colorScheme.primary
private val Orange: Color @Composable get() = MaterialTheme.colorScheme.secondary
private val Shape = RoundedCornerShape(20.dp)

// ---------- داده ----------
data class Product(
    val id: Int, val name: String, val barcode: String,
    val buy: Long, val sell: Long, val stock: Int,
    val unit: String, val alert: Int
)

internal sealed interface Page {
    object Items : Page
    object Count : Page
    data class Form(val id: Int?) : Page
    data class Detail(val id: Int) : Page
}

class InventoryViewModel : ViewModel() {
    val products = mutableStateListOf(
        Product(1, "برنج طارم ۱۰ کیلویی", "6260001234567", 700000, 850000, 20, "کیسه", 5),
        Product(2, "روغن مایع ۱ لیتری", "6260001234574", 100000, 120000, 40, "عدد", 5),
        Product(3, "نوشابه ۱٫۵ لیتری", "6260001234581", 35000, 45000, 3, "عدد", 5),
        Product(4, "ماست کم‌چرب", "6260001234598", 38000, 45000, 12, "عدد", 5)
    )
    val counts = mutableStateMapOf<Int, Int>()
    private var stack by mutableStateOf(listOf<Page>(Page.Items))
    internal val page get() = stack.last()
    internal val canBack get() = stack.size > 1
    internal fun open(p: Page) { stack = stack + p }
    fun back() { if (canBack) stack = stack.dropLast(1) }

    fun save(p: Product) {
        val i = products.indexOfFirst { it.id == p.id }
        if (i >= 0) products[i] = p else products.add(p)
    }
    fun nextId() = (products.maxOfOrNull { it.id } ?: 0) + 1
    fun applyCounts() {
        counts.forEach { (id, n) ->
            val i = products.indexOfFirst { it.id == id }
            if (i >= 0) products[i] = products[i].copy(stock = n)
        }
        counts.clear()
    }
}

// ---------- ارقام ----------
private fun String.fa() = map { if (it in '0'..'9') '۰' + (it - '0') else it }.joinToString("")
private fun String.en() = map {
    when (it) { in '۰'..'۹' -> '0' + (it - '۰'); in '٠'..'٩' -> '0' + (it - '٠'); else -> it }
}.joinToString("")
private fun Int.fa() = toString().fa()
private fun Long.money() = "%,d".format(java.util.Locale.US, this).fa()

// ---------- ریشه ----------
@Composable
fun InventoryRoot(
    vm: InventoryViewModel = viewModel(),
    onScan: ((String) -> Unit) -> Unit = {}
) {
    BackHandler(enabled = vm.canBack) { vm.back() }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        TobaxTheme {
            Surface(Modifier.fillMaxSize(), color = Bg, contentColor = Ink) {
                Box(Modifier.systemBarsPadding().imePadding().padding(16.dp)) {
                    when (val p = vm.page) {
                        Page.Items -> ItemsScreen(vm, onScan)
                        Page.Count -> CountScreen(vm, onScan)
                        is Page.Form -> FormScreen(vm, p.id, onScan)
                        is Page.Detail -> DetailScreen(vm, p.id)
                    }
                }
            }
        }
    }
}

// ---------- اجزای مشترک ----------
@Composable
private fun Header(title: String, action: @Composable () -> Unit = {}) =
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), fontSize = 24.sp, fontWeight = FontWeight.Bold)
        action()
    }

@Composable
private fun Panel(modifier: Modifier = Modifier, color: Color = CardBg, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.clip(Shape).background(color).border(1.dp, Line, Shape).padding(16.dp), content = content)

@Composable
private fun MainButton(text: String, modifier: Modifier = Modifier.fillMaxWidth(), outlined: Boolean = false, onClick: () -> Unit) =
    Button(
        onClick, modifier.height(56.dp), shape = Shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (outlined) CardBg else Mint,
            contentColor = if (outlined) Teal else Bg
        ),
        border = if (outlined) BorderStroke(1.dp, Teal) else null
    ) { Text(text, fontWeight = FontWeight.Bold) }

@Composable
private fun ItemRow(p: Product, subtitle: String, onClick: () -> Unit, end: @Composable () -> Unit) =
    Row(
        Modifier.fillMaxWidth().clip(Shape).background(CardBg).border(1.dp, Line, Shape)
            .clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(46.dp).clip(CircleShape).background(Color(0xFF103A38)), Alignment.Center) {
            Text(p.name.take(1), color = Teal, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(p.name, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Muted, fontSize = 13.sp)
        }
        end()
    }

@Composable
private fun Field(
    label: String, value: String, modifier: Modifier = Modifier.fillMaxWidth(),
    number: Boolean = false, trailing: (@Composable () -> Unit)? = null, onChange: (String) -> Unit
) = Column(modifier) {
    Text(label, color = Muted, fontSize = 13.sp)
    Spacer(Modifier.height(4.dp))
    OutlinedTextField(
        value, onChange, Modifier.fillMaxWidth(), singleLine = true, shape = Shape,
        trailingIcon = trailing,
        keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = CardBg, focusedContainerColor = CardBg,
            unfocusedBorderColor = Line, focusedBorderColor = Teal
        )
    )
}

// ---------- ۱۱: لیست کالاها ----------
@Composable
private fun ItemsScreen(vm: InventoryViewModel, onScan: ((String) -> Unit) -> Unit) {
    var query by remember { mutableStateOf("") }
    val q = query.trim()
    val list = vm.products.filter { q.isEmpty() || it.name.fa().contains(q.fa()) || it.barcode.contains(q.en()) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Header("کالاها") {
            IconButton({ onScan { query = it } }) { Icon(Icons.Default.QrCodeScanner, "اسکن بارکد") }
        }
        Field("جستجو یا اسکن بارکد", query) { query = it }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (list.isEmpty()) item { Text("کالایی پیدا نشد. می‌توانید آن را اضافه کنید.", color = Muted) }
            items(list, key = { it.id }) { p ->
                ItemRow(p, "موجودی: ${p.stock.fa()}", { vm.open(Page.Detail(p.id)) }) {
                    Text(p.sell.money(), color = if (p.stock <= p.alert) Red else Ink, fontWeight = FontWeight.Bold)
                }
            }
        }
        MainButton("انبارگردانی", outlined = true) { vm.open(Page.Count) }
        MainButton("+ افزودن کالا") { vm.open(Page.Form(null)) }
    }
}

// ---------- ۱۲: افزودن و ویرایش کالا ----------
@Composable
private fun FormScreen(vm: InventoryViewModel, id: Int?, onScan: ((String) -> Unit) -> Unit) {
    val old = vm.products.find { it.id == id }
    var name by remember { mutableStateOf(old?.name ?: "") }
    var code by remember { mutableStateOf(old?.barcode ?: "") }
    var buy by remember { mutableStateOf(old?.buy?.toString() ?: "") }
    var sell by remember { mutableStateOf(old?.sell?.toString() ?: "") }
    var stock by remember { mutableStateOf(old?.stock?.toString() ?: "") }
    var unit by remember { mutableStateOf(old?.unit ?: "عدد") }
    var alert by remember { mutableStateOf(old?.alert?.toString() ?: "5") }
    val context = LocalContext.current
    fun digits(s: String) = s.en().filter { it in '0'..'9' }.take(12)

    Column {
        Header(if (old == null) "کالای جدید" else "ویرایش کالا")
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Field("نام کالا", name) { name = it }
            Field("بارکد", code, number = true, trailing = {
                IconButton({ onScan { code = it } }) { Icon(Icons.Default.QrCodeScanner, "اسکن") }
            }) { code = digits(it) }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Field("قیمت خرید", buy, Modifier.weight(1f), true) { buy = digits(it) }
                Field("قیمت فروش", sell, Modifier.weight(1f), true) { sell = digits(it) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Field("واحد", unit, Modifier.weight(1f)) { unit = it }
                Field("هشدار کمبود", alert, Modifier.weight(1f), true) { alert = digits(it) }
            }
            Field("موجودی", stock, number = true) { stock = digits(it) }
        }
        MainButton("ذخیره کالا") {
            if (name.isBlank() || sell.isBlank()) {
                Toast.makeText(context, "نام و قیمت فروش را وارد کنید", Toast.LENGTH_SHORT).show()
            } else {
                vm.save(
                    Product(
                        old?.id ?: vm.nextId(), name.trim(), code,
                        buy.toLongOrNull() ?: 0, sell.toLongOrNull() ?: 0,
                        stock.toIntOrNull() ?: 0, unit.trim(), alert.toIntOrNull() ?: 0
                    )
                )
                vm.back()
            }
        }
    }
}

// ---------- ۱۳: انبارگردانی ----------
@Composable
private fun CountScreen(vm: InventoryViewModel, onScan: ((String) -> Unit) -> Unit) {
    var editing by remember { mutableStateOf<Product?>(null) }
    var input by remember { mutableStateOf("") }
    val context = LocalContext.current
    fun edit(p: Product) { editing = p; input = vm.counts[p.id]?.toString() ?: "" }
    val done = vm.counts.size
    val total = vm.products.size

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Header("انبارگردانی")
        Panel(Modifier.fillMaxWidth()) {
            Text("${done.fa()} از ${total.fa()} کالا شمارش شد", color = Muted)
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(Line)) {
                Box(Modifier.fillMaxWidth(if (total == 0) 0f else done / total.toFloat()).fillMaxHeight().background(Teal))
            }
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(vm.products, key = { it.id }) { p ->
                val n = vm.counts[p.id]
                ItemRow(p, "سیستم ${p.stock.fa()}، شمارش ${n?.fa() ?: "—"}", { edit(p) }) {
                    if (n != null) {
                        val d = n - p.stock
                        val (text, color) = when {
                            d == 0 -> "مطابق" to Green
                            d < 0 -> "${(-d).fa()} کسری" to Red
                            else -> "${d.fa()} اضافه" to Orange
                        }
                        Text(text, Modifier.clip(CircleShape).background(color.copy(alpha = .18f)).padding(12.dp, 6.dp), color = color)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MainButton("اسکن", Modifier.weight(1f), outlined = true) {
                onScan { code ->
                    val p = vm.products.find { it.barcode == code.en() }
                    if (p != null) edit(p)
                    else Toast.makeText(context, "کالایی با این بارکد نیست", Toast.LENGTH_SHORT).show()
                }
            }
            MainButton("ثبت مغایرت", Modifier.weight(1f)) {
                if (vm.counts.isNotEmpty()) {
                    vm.applyCounts()
                    Toast.makeText(context, "مغایرت ثبت شد", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    editing?.let { p ->
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("شمارش ${p.name}") },
            text = { Field("تعداد", input, number = true) { input = it.en().filter { c -> c in '0'..'9' }.take(7) } },
            confirmButton = {
                TextButton({ input.toIntOrNull()?.let { vm.counts[p.id] = it; editing = null } }) { Text("ثبت") }
            },
            dismissButton = { TextButton({ editing = null }) { Text("انصراف") } }
        )
    }
}

// ---------- جزئیات کالا ----------
@Composable
private fun DetailScreen(vm: InventoryViewModel, id: Int) {
    val p = vm.products.find { it.id == id } ?: return
    val context = LocalContext.current
    val week = listOf(.75f, .95f, .65f, .85f, .55f, .70f, .45f) // داده نمونه

    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Header(p.name) { IconButton({ vm.open(Page.Form(null)) }) { Icon(Icons.Default.Add, "کالای جدید") } }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Panel(Modifier.weight(1f), Color(0xFF12382B)) {
                Text("قیمت فروش", color = Green)
                Text(p.sell.money(), color = Green, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
            Panel(Modifier.weight(1f)) {
                Text("موجودی", color = Muted)
                Text("${p.stock.fa()} ${p.unit}", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Text("سود هر واحد", color = Teal, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text((p.sell - p.buy).money(), color = Teal, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Panel(Modifier.fillMaxWidth()) {
            Text("فروش ۷ روز اخیر", color = Muted)
            Row(
                Modifier.fillMaxWidth().height(130.dp).padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom
            ) {
                week.forEach {
                    Box(Modifier.weight(1f).fillMaxHeight(it).clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)).background(Teal))
                }
            }
        }
        MainButton("مشاهده کاردکس", outlined = true) {
            Toast.makeText(context, "کاردکس به‌زودی اضافه می‌شود", Toast.LENGTH_SHORT).show()
        }
        MainButton("ویرایش کالا") { vm.open(Page.Form(p.id)) }
    }
}