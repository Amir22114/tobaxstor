package com.example.tobax.ui.customers.form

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
fun CustomerFormScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: CustomerFormViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                CustomerFormEvent.Saved -> onSaved()
            }
        }
    }

    CustomerFormContent(
        state = state,
        onBack = onBack,
        onNameChange = viewModel::onNameChange,
        onPhoneChange = viewModel::onPhoneChange,
        onSave = viewModel::onSave
    )
}

@Composable
private fun CustomerFormContent(
    state: CustomerFormUiState,
    onBack: () -> Unit,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onSave: () -> Unit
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
        TobaxTopBar(title = "مشتری جدید", onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TobaxTextField(
                value = state.name,
                onValueChange = onNameChange,
                label = "نام و نام خانوادگی",
                placeholder = "مثلاً علی رضایی",
                error = state.nameError,
                enabled = !state.isSaving,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
            )

            TobaxTextField(
                value = state.phone,
                onValueChange = onPhoneChange,
                label = "شماره موبایل (اختیاری)",
                placeholder = "09123456789",
                error = state.phoneError,
                enabled = !state.isSaving,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { onSave() })
            )

            if (state.errorMessage != null) {
                Text(
                    text = state.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.error
                )
            }
        }

        TobaxButton(
            text = "ذخیره مشتری",
            onClick = onSave,
            loading = state.isSaving
        )
    }
}