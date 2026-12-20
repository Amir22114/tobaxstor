package com.example.tobax.ui.auth.onboarding

import androidx.lifecycle.ViewModel
import com.example.tobax.domain.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val sessionRepository: SessionRepository
) : ViewModel() {

    suspend fun markSeen() = sessionRepository.markOnboardingSeen()
}