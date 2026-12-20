package com.example.tobax.ui.auth.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tobax.ui.components.TobaxButton
import com.example.tobax.ui.components.TobaxTextField
import com.example.tobax.ui.components.TobaxTopBar
import com.example.tobax.ui.theme.Tobax

@Composable
fun LoginScreen(
    onNavigateToOtp: (phone: String) -> Unit,
    viewModel: LoginViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is LoginEvent.NavigateToOtp -> onNavigateToOtp(event.phone)
            }
        }
    }

    LoginContent(
        state = state,
        onNameChange = viewModel::onNameChange,
        onPhoneChange = viewModel::onPhoneChange,
        onSubmit = viewModel::onSubmit
    )
}

@Composable
private fun LoginContent(
    state: LoginUiState,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    val c = Tobax.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TobaxTopBar(title = "ورود")

        Text(
            text = "نام و شماره موبایل خود را وارد کنید",
            style = MaterialTheme.typography.headlineMedium,
            color = c.text
        )
        Text(
            text = "کد تأیید برای شما پیامک می‌شود.",
            style = MaterialTheme.typography.bodySmall,
            color = c.muted
        )

        TobaxTextField(
            value = state.name,
            onValueChange = onNameChange,
            label = "نام و نام خانوادگی",
            placeholder = "مثلاً علی رضایی",
            error = state.nameError,
            enabled = !state.isLoading,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
        )

        TobaxTextField(
            value = state.phone,
            onValueChange = onPhoneChange,
            label = "شماره موبایل",
            placeholder = "09123456789",
            error = state.phoneError,
            enabled = !state.isLoading,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { onSubmit() })
        )

        if (state.errorMessage != null) {
            Text(
                text = state.errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = c.error
            )
        }

        TobaxButton(
            text = "دریافت کد تأیید",
            onClick = onSubmit,
            loading = state.isLoading
        )
    }
}