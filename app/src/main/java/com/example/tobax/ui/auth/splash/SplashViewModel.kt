package com.example.tobax.ui.auth.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tobax.domain.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SplashDestination { Onboarding, Login, Home }

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val sessionRepository: SessionRepository
) : ViewModel() {

    private val _destination = MutableStateFlow<SplashDestination?>(null)
    val destination: StateFlow<SplashDestination?> = _destination.asStateFlow()

    init {
        viewModelScope.launch {
            // حداقل زمان نمایش اسپلش، موازی با خواندن نشست
            val minimumDelay = launch { delay(1200) }
            val session = sessionRepository.session.first()
            val onboardingSeen = sessionRepository.onboardingSeen.first()
            minimumDelay.join()

            _destination.value = when {
                session != null -> SplashDestination.Home
                onboardingSeen -> SplashDestination.Login
                else -> SplashDestination.Onboarding
            }
        }
    }
}