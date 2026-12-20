package com.example.tobax.ui.auth.onboarding

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.tobax.ui.components.TobaxButton
import com.example.tobax.ui.theme.Tobax
import kotlinx.coroutines.launch

private data class OnboardingPage(
    val icon: ImageVector,
    val title: String,
    val description: String
)

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val c = Tobax.colors
    val pages = remember {
        listOf(
            OnboardingPage(
                icon = Icons.Outlined.QrCodeScanner,
                title = "فروش سریع با بارکد",
                description = "کالا را اسکن کنید و فاکتور را در چند ثانیه صادر کنید."
            ),
            OnboardingPage(
                icon = Icons.Outlined.AccountBalanceWallet,
                title = "حساب مشتری و چک",
                description = "طلب‌ها، نسیه و سررسید چک‌ها را یک‌جا ببینید و یادآوری بگیرید."
            ),
            OnboardingPage(
                icon = Icons.Outlined.BarChart,
                title = "سود واقعی کسب‌وکار",
                description = "بدون واژه‌های حسابداری بفهمید امروز و این ماه چقدر سود کرده‌اید."
            )
        )
    }

    val pagerState = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val isLast = pagerState.currentPage == pages.lastIndex

    // اول وضعیت «معرفی دیده شد» ذخیره می‌شود، بعد ناوبری
    val finish: () -> Unit = {
        scope.launch {
            viewModel.markSeen()
            onFinished()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .systemBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f)
        ) { index ->
            OnboardingPageContent(pages[index])
        }

        PageDots(count = pages.size, current = pagerState.currentPage)

        TobaxButton(
            text = if (isLast) "شروع کنید" else "بعدی",
            onClick = {
                if (isLast) {
                    finish()
                } else {
                    scope.launch {
                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                    }
                }
            }
        )

        // ارتفاع ثابت تا با رفتن به اسلاید آخر، دکمه جابه‌جا نشود
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            contentAlignment = Alignment.Center
        ) {
            if (!isLast) {
                TextButton(onClick = finish) {
                    Text(
                        text = "رد کردن",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingPageContent(page: OnboardingPage) {
    val c = Tobax.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
    ) {
        Box(
            modifier = Modifier
                .size(150.dp)
                .clip(CircleShape)
                .background(c.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = page.icon,
                contentDescription = null,
                tint = c.primary,
                modifier = Modifier.size(64.dp)
            )
        }
        Text(
            text = page.title,
            style = MaterialTheme.typography.headlineMedium,
            color = c.text,
            textAlign = TextAlign.Center
        )
        Text(
            text = page.description,
            style = MaterialTheme.typography.bodyMedium,
            color = c.muted,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun PageDots(count: Int, current: Int) {
    val c = Tobax.colors

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
    ) {
        repeat(count) { i ->
            val selected = i == current
            val dotWidth by animateDpAsState(
                targetValue = if (selected) 24.dp else 8.dp,
                label = "dotWidth"
            )
            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(dotWidth)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (selected) c.primary else c.outline)
            )
        }
    }
}