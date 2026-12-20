package com.example.tobax.ui.auth.otp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tobax.ui.components.OtpInput
import com.example.tobax.ui.components.TobaxButton
import com.example.tobax.ui.components.TobaxTopBar
import com.example.tobax.ui.theme.Tobax
import java.util.Locale

@Composable
fun OtpScreen(
    onVerified: () -> Unit,
    viewModel: OtpViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                OtpEvent.Verified -> onVerified()
            }
        }
    }

    OtpContent(
        state = state,
        onCodeChange = viewModel::onCodeChange,
        onSubmit = viewModel::onSubmit,
        onResend = viewModel::onResend
    )
}

@Composable
private fun OtpContent(
    state: OtpUiState,
    onCodeChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onResend: () -> Unit
) {
    val c = Tobax.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .systemBarsPadding()
            .imePadding()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TobaxTopBar(title = "کد تأیید")

        Text(
            text = "کد ارسال‌شده را وارد کنید",
            style = MaterialTheme.typography.headlineMedium,
            color = c.text
        )
        Text(
            text = "کد ۴ رقمی به شماره ${state.phone} پیامک شد.",
            style = MaterialTheme.typography.bodySmall,
            color = c.muted
        )

        OtpInput(
            value = state.code,
            onValueChange = onCodeChange,
            isError = state.errorMessage != null,
            enabled = !state.isLoading
        )

        if (state.errorMessage != null) {
            Text(
                text = state.errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = c.error
            )
        }

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            if (state.canResend) {
                TextButton(onClick = onResend) {
                    Text(
                        text = "ارسال دوباره کد",
                        style = MaterialTheme.typography.labelLarge,
                        color = c.primary
                    )
                }
            } else {
                Text(
                    text = "ارسال دوباره کد تا ${formatTime(state.secondsLeft)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        TobaxButton(
            text = "ورود",
            onClick = onSubmit,
            enabled = state.canSubmit || state.isLoading,
            loading = state.isLoading
        )
    }
}

private fun formatTime(totalSeconds: Int): String =
    String.format(Locale.US, "%02d:%02d", totalSeconds / 60, totalSeconds % 60)