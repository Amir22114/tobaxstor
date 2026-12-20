package com.example.tobax.data.repository

import com.example.tobax.data.remote.AuthApi
import com.example.tobax.domain.model.AuthException
import com.example.tobax.domain.model.AuthSession
import com.example.tobax.domain.repository.AuthRepository
import kotlinx.coroutines.CancellationException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val api: AuthApi
) : AuthRepository {

    override suspend fun requestOtp(name: String, phone: String): Result<Unit> =
        safeCall { api.requestOtp(name, phone) }

    override suspend fun resendOtp(phone: String): Result<Unit> =
        safeCall { api.resendOtp(phone) }

    override suspend fun verifyOtp(phone: String, code: String): Result<AuthSession> =
        safeCall {
            val response = api.verifyOtp(phone, code)
            AuthSession(
                accessToken = response.accessToken,
                refreshToken = response.refreshToken,
                userName = response.userName,
                phone = phone
            )
        }

    private suspend fun <T> safeCall(block: suspend () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: AuthException) {
            Result.failure(e)
        } catch (e: IOException) {
            Result.failure(AuthException.Network())
        }
}