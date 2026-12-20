package com.example.tobax.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tobax.core.time.DeviceClock
import com.example.tobax.core.util.DateUtils
import com.example.tobax.domain.model.AccountSnapshot
import com.example.tobax.domain.model.SubscriptionStatus
import com.example.tobax.domain.repository.AccountRepository
import com.example.tobax.domain.usecase.LogoutUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.ceil

private const val DAY_MILLIS = 24L * 60 * 60 * 1000
private const val STALE_AFTER_MILLIS = 7 * DAY_MILLIS

private data class RefreshState(
    val isRefreshing: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class AccountViewModel @Inject constructor(
    private val accountRepository: AccountRepository,
    private val logoutUseCase: LogoutUseCase,
    private val deviceClock: DeviceClock
) : ViewModel() {

    private val refreshState = MutableStateFlow(RefreshState())

    val state: StateFlow<AccountUiState> = combine(
        accountRepository.snapshot,
        refreshState
    ) { snapshot, refresh -> buildState(snapshot, refresh) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AccountUiState(isRefreshing = true)
        )

    init {
        refresh()
    }

    fun refresh() {
        if (refreshState.value.isRefreshing) return
        viewModelScope.launch {
            refreshState.value = RefreshState(isRefreshing = true)
            val result = accountRepository.refresh()
            refreshState.value = RefreshState(
                isRefreshing = false,
                error = result.exceptionOrNull()?.message
            )
        }
    }

    suspend fun logout() = logoutUseCase()

    private fun buildState(snapshot: AccountSnapshot?, refresh: RefreshState): AccountUiState {
        if (snapshot == null) {
            return AccountUiState(
                isRefreshing = refresh.isRefreshing,
                errorMessage = refresh.error
            )
        }

        val now = deviceClock.read()
        val serverNow = snapshot.estimatedServerNow(now)
        val account = snapshot.account

        val subscription = account.subscription?.let { sub ->
            val remainingMillis = sub.endAtMillis - serverNow
            val remainingDays = if (remainingMillis <= 0) {
                0
            } else {
                ceil(remainingMillis.toDouble() / DAY_MILLIS).toInt()
            }
            val totalDays = ceil((sub.endAtMillis - sub.startAtMillis).toDouble() / DAY_MILLIS)
                .toInt()
                .coerceAtLeast(1)
            val status = when {
                sub.status == SubscriptionStatus.Cancelled -> SubscriptionStatus.Cancelled
                remainingMillis <= 0 -> SubscriptionStatus.Expired
                else -> sub.status
            }
            SubscriptionUi(
                planName = sub.planName,
                status = status,
                remainingDays = remainingDays,
                progress = (remainingDays.toFloat() / totalDays).coerceIn(0f, 1f),
                endDateText = DateUtils.formatJalali(sub.endAtMillis)
            )
        }

        return AccountUiState(
            hasData = true,
            userName = account.userName,
            phone = account.phone,
            subscription = subscription,
            subUsers = account.subUsers,
            isStale = snapshot.millisSinceSync(now) > STALE_AFTER_MILLIS,
            isRefreshing = refresh.isRefreshing,
            errorMessage = refresh.error
        )
    }
}