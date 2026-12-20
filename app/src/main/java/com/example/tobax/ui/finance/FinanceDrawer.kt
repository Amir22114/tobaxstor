package com.example.tobax.ui.finance

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class DrawerItem(val key: String, val title: String)

data class DrawerGroup(
    val key: String,
    val title: String,
    val icon: ImageVector,
    val items: List<DrawerItem> = emptyList()
)

/**
 * Menu keys sent to onItem:
 * staff_add, staff_salary, staff_loan, staff_advance, staff_payslip
 * store_water, store_electricity, store_gas, store_rent, store_telecom,
 * store_maintenance, store_packaging, store_cleaning, store_transport, store_other
 * ads, tax, insurance, misc
 * categories, reports
 */
val financeDrawerGroups = listOf(
    DrawerGroup("categories", "دسته‌بندی‌ها", Icons.Default.Settings),
    DrawerGroup("reports", "گزارش‌ها", Icons.Default.DateRange),
    DrawerGroup(
        "staff", "حقوق و درآمد کارکنان", Icons.Default.Person,
        listOf(
            DrawerItem("staff_add", "افزودن کارمند"),
            DrawerItem("staff_salary", "ثبت حقوق ماهانه"),
            DrawerItem("staff_loan", "وام کارمندان"),
            DrawerItem("staff_advance", "مساعده"),
            DrawerItem("staff_payslip", "فیش حقوقی")
        )
    ),
    DrawerGroup(
        "store", "هزینه‌های فروشگاه", Icons.Default.ShoppingCart,
        listOf(
            DrawerItem("store_water", "آب"),
            DrawerItem("store_electricity", "برق"),
            DrawerItem("store_gas", "گاز"),
            DrawerItem("store_rent", "اجاره و شارژ"),
            DrawerItem("store_telecom", "تلفن و اینترنت"),
            DrawerItem("store_maintenance", "تعمیر و نگهداری"),
            DrawerItem("store_packaging", "بسته‌بندی و ملزومات"),
            DrawerItem("store_cleaning", "نظافت و خدمات"),
            DrawerItem("store_transport", "حمل و نقل"),
            DrawerItem("store_other", "سایر هزینه‌های فروشگاه")
        )
    ),
    DrawerGroup("ads", "هزینه‌های تبلیغاتی", Icons.Default.Notifications),
    DrawerGroup("tax", "مالیات", Icons.Default.Info),
    DrawerGroup("insurance", "بیمه", Icons.Default.Lock),
    DrawerGroup("misc", "هزینه‌های متفرقه", Icons.Default.MoreVert)
)

@Composable
fun FinanceDrawerContent(onItem: (String) -> Unit) {
    var expanded by remember { mutableStateOf<String?>(null) }
    val shape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)

    Column(
        Modifier
            .fillMaxHeight()
            .width(316.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(Color(0xB3142226), Color(0x990E1A1D)))
            )
            .border(
                1.dp,
                Brush.linearGradient(listOf(Color(0x66FFFFFF), Color(0x14FFFFFF))),
                shape
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        // Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(FC.Teal, FC.Violet))),
                contentAlignment = Alignment.Center
            ) {
                Text("م", color = FC.Bg0, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            }
            Column(Modifier.padding(start = 12.dp)) {
                Text("مدیریت مالی", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = FC.Text)
                Text("دسترسی سریع به بخش‌ها", color = FC.Muted, fontSize = 12.sp)
            }
        }

        Spacer(Modifier.height(16.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(FC.Line)
        )
        Spacer(Modifier.height(12.dp))

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            financeDrawerGroups.forEach { g ->
                val open = expanded == g.key
                val angle by animateFloatAsState(if (open) 180f else 0f, label = "arrow")

                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (open) Color(0x1FFFFFFF) else Color.Transparent)
                        .clickable {
                            if (g.items.isEmpty()) onItem(g.key)
                            else expanded = if (open) null else g.key
                        }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(FC.Teal.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(g.icon, null, tint = FC.Teal)
                    }
                    Text(
                        g.title,
                        Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp),
                        fontWeight = FontWeight.SemiBold,
                        color = FC.Text,
                        fontSize = 15.sp
                    )
                    if (g.items.isNotEmpty()) {
                        Icon(
                            Icons.Default.KeyboardArrowDown, null,
                            Modifier.rotate(angle),
                            tint = FC.Muted
                        )
                    }
                }

                AnimatedVisibility(visible = open) {
                    Column(Modifier.padding(start = 24.dp, bottom = 6.dp)) {
                        g.items.forEach { item ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onItem(item.key) }
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(FC.Teal)
                                )
                                Text(
                                    item.title,
                                    Modifier.padding(start = 12.dp),
                                    color = FC.Text,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}