package com.example.tobax.domain.usecase

import com.example.tobax.domain.repository.AccountRepository
import com.example.tobax.domain.repository.SessionRepository
import javax.inject.Inject

class LogoutUseCase @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val accountRepository: AccountRepository
) {
    suspend operator fun invoke() {
        accountRepository.clearCache()
        sessionRepository.clearSession()
    }
}