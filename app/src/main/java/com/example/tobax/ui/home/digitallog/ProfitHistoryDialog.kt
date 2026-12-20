package com.example.tobax.ui.home

import android.icu.text.SimpleDateFormat
import android.icu.util.ULocale
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.data.repository.DailyProfit
import java.util.Date
import kotlin.math.abs

@Composable
internal fun ProfitHistoryDialog(history: List<DailyProfit>, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(HomeBackground)
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تاریخچه سود و زیان", color = TextMain, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = onDismiss) { Text("بستن") }
                }
                LazyColumn(
                    modifier = Modifier.heightIn(max = 480.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(history, key = { it.dayStartMillis }) { day -> DayCard(day) }
                }
            }
        }
    }
}

@Composable
private fun DayCard(day: DailyProfit) {
    val date = remember(day.dayStartMillis) {
        SimpleDateFormat("EEEE d MMMM y", ULocale("fa_IR@calendar=persian"))
            .format(Date(day.dayStartMillis))
    }
    val dark = isSystemInDarkTheme()
    val profitColor = if (day.netProfit >= 0) {
        if (dark) Color(0xFF35C47C) else Color(0xFF1E9E5E)
    } else {
        if (dark) Color(0xFFF06A6A) else Color(0xFFD64545)
    }
    val shape = RoundedCornerShape(16.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CardColor)
            .border(1.dp, CardBorder, shape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(date, color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        AmountRow("فروش", day.sales)
        AmountRow("بهای خرید کالا", day.cost)
        if (day.expense > 0) AmountRow("هزینه‌ها", day.expense)
        if (day.otherIncome > 0) AmountRow("سایر درآمدها", day.otherIncome)
        AmountRow(
            label = if (day.netProfit >= 0) "سود خالص" else "زیان",
            amount = abs(day.netProfit),
            color = profitColor
        )
    }
}

@Composable
private fun AmountRow(label: String, amount: Long, color: Color? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        val weight = if (color != null) FontWeight.Bold else FontWeight.Normal
        Text(label, color = color ?: TextMuted, fontSize = 12.sp, fontWeight = weight)
        Text(
            "${FormatUtils.formatAmount(amount)} تومان",
            color = color ?: TextMain,
            fontSize = 12.sp,
            fontWeight = weight
        )
    }
}
