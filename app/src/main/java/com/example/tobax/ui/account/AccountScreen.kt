package com.example.tobax.ui.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tobax.ui.account.components.AccountErrorBanner
import com.example.tobax.ui.account.components.ProfileCard
import com.example.tobax.ui.account.components.SubUsersSection
import com.example.tobax.ui.account.components.SubscriptionCard
import com.example.tobax.ui.components.TobaxButton
import com.example.tobax.ui.components.TobaxButtonStyle
import com.example.tobax.ui.components.TobaxTopBar
import com.example.tobax.ui.theme.Tobax
import kotlinx.coroutines.launch

@Composable
fun AccountScreen(
    onBack: () -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: AccountViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    AccountContent(
        state = state,
        onBack = onBack,
        onRefresh = viewModel::refresh,
        onLogout = {
            scope.launch {
                viewModel.logout()
                onLoggedOut()
            }
        }
    )
}

@Composable
private fun AccountContent(
    state: AccountUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit
) {
    val c = Tobax.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TobaxTopBar(
            title = "حساب کاربری",
            onBack = onBack,
            trailing = {
                if (state.isRefreshing) {
                    Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.5.dp,
                            color = c.primary
                        )
                    }
                } else {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "به‌روزرسانی",
                            tint = c.primary
                        )
                    }
                }
            }
        )

        if (state.errorMessage != null) {
            AccountErrorBanner(
                message = state.errorMessage,
                showsCachedData = state.hasData
            )
        }

        if (state.hasData) {
            ProfileCard(name = state.userName, phone = state.phone)
            SubscriptionCard(subscription = state.subscription, isStale = state.isStale)
            SubUsersSection(subUsers = state.subUsers)
        } else if (state.isRefreshing) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 48.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = c.primary)
            }
        } else {
            TobaxButton(
                text = "تلاش دوباره",
                style = TobaxButtonStyle.Outline,
                onClick = onRefresh
            )
        }

        TobaxButton(
            text = "خروج از حساب",
            style = TobaxButtonStyle.Danger,
            onClick = onLogout
        )
    }
}