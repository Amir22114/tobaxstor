package com.example.tobax.ui.finance

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tobax.util.fa
import com.example.tobax.util.money

data class ChartSlice(val label: String, val amount: Long)

/** Summary of staff for the current month. Fill it from your staff module when it exists. */
data class StaffSummary(
    val employeeCount: Int = 0,
    val advanceCount: Int = 0,
    val advanceTotal: Long = 0
)

/* ---------- Classification of categories by name ---------- */

fun isMiscCategory(name: String) = name.contains("متفرقه")

fun isNonStoreCategory(name: String) =
    listOf("حقوق", "مساعده", "وام", "مالیات", "بیمه", "تبلیغ").any { name.contains(it) }

/** Keeps the biggest [n] slices and merges the rest into «سایر». */
fun List<ChartSlice>.topWithOthers(n: Int = 5): List<ChartSlice> {
    val sorted = sortedByDescending { it.amount }
    if (sorted.size <= n) return sorted
    val rest = sorted.drop(n).sumOf { it.amount }
    return sorted.take(n) + ChartSlice("سایر", rest)
}

val ChartPalette = listOf(
    Color(0xFF2DD4BF), Color(0xFF8B5CF6), Color(0xFF38BDF8),
    Color(0xFFFBBF24), Color(0xFFFB7185), Color(0xFF94A3B8)
)

/* ---------- Donut chart ---------- */

@Composable
fun DonutChartPanel(title: String, slices: List<ChartSlice>) {
    val shown = slices.topWithOthers(5)
    val total = shown.sumOf { it.amount }

    Panel(Modifier.fillMaxWidth()) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        if (total <= 0L) {
            Text(
                "برای این ماه هزینه‌ای ثبت نشده است.",
                color = FC.Muted,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 12.dp)
            )
            return@Panel
        }

        var started by remember { mutableStateOf(false) }
        LaunchedEffect(shown) { started = true }
        val progress by animateFloatAsState(
            if (started) 1f else 0f,
            animationSpec = tween(900),
            label = "donut"
        )

        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(160.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(160.dp)) {
                    val stroke = 24.dp.toPx()
                    val d = size.minDimension - stroke
                    val topLeft = Offset(stroke / 2, stroke / 2)
                    val arcSize = Size(d, d)
                    drawArc(
                        color = Color(0x1AFFFFFF),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(stroke)
                    )
                    var start = -90f
                    val gap = if (shown.size > 1) 3f else 0f
                    shown.forEachIndexed { i, s ->
                        val sweep = 360f * s.amount / total * progress
                        drawArc(
                            color = ChartPalette[i % ChartPalette.size],
                            startAngle = start + gap / 2,
                            sweepAngle = (sweep - gap).coerceAtLeast(0f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(stroke, cap = StrokeCap.Butt)
                        )
                        start += sweep
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("مجموع", color = FC.Muted, fontSize = 11.sp)
                    Text(
                        total.money(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 30.dp)
                    )
                }
            }

            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 14.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                shown.forEachIndexed { i, s ->
                    val pct = (s.amount * 100f / total).toInt()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(ChartPalette[i % ChartPalette.size])
                        )
                        Text(
                            s.label,
                            Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp),
                            fontSize = 13.sp,
                            maxLines = 1
                        )
                        Text(
                            "${pct.fa()}٪",
                            color = FC.Muted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/* ---------- Horizontal bar chart ---------- */

@Composable
fun BarChartPanel(title: String, subtitle: String, slices: List<ChartSlice>) {
    val shown = slices.sortedByDescending { it.amount }.take(6)
    val max = (shown.firstOrNull()?.amount ?: 0L).coerceAtLeast(1L)

    Panel(Modifier.fillMaxWidth()) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(subtitle, color = FC.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))

        if (shown.isEmpty()) {
            Text(
                "برای این ماه هزینه‌ی متفرقه‌ای ثبت نشده است.",
                color = FC.Muted,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 12.dp)
            )
            return@Panel
        }

        var started by remember { mutableStateOf(false) }
        LaunchedEffect(shown) { started = true }

        Column(
            Modifier.padding(top = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            shown.forEachIndexed { i, s ->
                val frac by animateFloatAsState(
                    if (started) s.amount.toFloat() / max else 0f,
                    animationSpec = tween(800),
                    label = "bar$i"
                )
                val color = ChartPalette[i % ChartPalette.size]
                Column {
                    Row(Modifier.fillMaxWidth()) {
                        Text(s.label, Modifier.weight(1f), fontSize = 13.sp, maxLines = 1)
                        Text(
                            s.amount.money(),
                            color = FC.Muted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        Modifier
                            .padding(top = 6.dp)
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(Color(0x1AFFFFFF))
                    ) {
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(frac.coerceIn(0.02f, 1f))
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(color, color.copy(alpha = 0.55f))
                                    )
                                )
                        )
                    }
                }
            }
        }
    }
}

/* ---------- Small stat card ---------- */

@Composable
fun StatCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier
            .glass()
            .padding(horizontal = 12.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = color, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Text(
            label,
            color = FC.Muted,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
