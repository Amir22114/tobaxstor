package com.example.tobax.domain.repository

import com.example.tobax.domain.model.AuthSession
import kotlinx.coroutines.flow.Flow

interface SessionRepository {
    /** null یعنی کاربر وارد نشده است. */
    val session: Flow<AuthSession?>
    val onboardingSeen: Flow<Boolean>

    suspend fun saveSession(session: AuthSession)
    suspend fun clearSession()
    suspend fun markOnboardingSeen()
}