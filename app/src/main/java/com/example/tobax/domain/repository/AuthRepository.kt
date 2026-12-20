package com.example.tobax.domain.repository

import com.example.tobax.domain.model.AuthSession

interface AuthRepository {
    suspend fun requestOtp(name: String, phone: String): Result<Unit>
    suspend fun resendOtp(phone: String): Result<Unit>
    suspend fun verifyOtp(phone: String, code: String): Result<AuthSession>
}