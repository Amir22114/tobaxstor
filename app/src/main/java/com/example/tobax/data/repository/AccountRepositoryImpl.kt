package com.example.tobax.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.tobax.core.security.KeystoreCipher
import com.example.tobax.core.time.DeviceClock
import com.example.tobax.data.local.AccountCacheJson
import com.example.tobax.data.remote.AccountApi
import com.example.tobax.data.remote.AccountResponse
import com.example.tobax.domain.model.AccountInfo
import com.example.tobax.domain.model.AccountSnapshot
import com.example.tobax.domain.model.AuthException
import com.example.tobax.domain.model.AuthSession
import com.example.tobax.domain.model.SubUser
import com.example.tobax.domain.model.SubUserStatus
import com.example.tobax.domain.model.Subscription
import com.example.tobax.domain.model.SubscriptionStatus
import com.example.tobax.domain.repository.AccountRepository
import com.example.tobax.domain.repository.SessionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AccountRepositoryImpl @Inject constructor(
    private val api: AccountApi,
    private val sessionRepository: SessionRepository,
    private val dataStore: DataStore<Preferences>,
    private val cipher: KeystoreCipher,
    private val deviceClock: DeviceClock
) : AccountRepository {

    private val cached: Flow<AccountSnapshot?> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { prefs ->
            prefs[CACHE_KEY]
                ?.let(cipher::decrypt)
                ?.let(AccountCacheJson::decode)
        }
        .distinctUntilChanged()

    // کش فقط وقتی نشان داده می‌شود که متعلق به همان کاربرِ واردشده باشد
    override val snapshot: Flow<AccountSnapshot?> =
        combine(sessionRepository.session, cached) { session, cache ->
            if (session != null && cache != null && cache.account.phone == session.phone) cache else null
        }

    override suspend fun refresh(): Result<Unit> {
        val session = sessionRepository.session.first()
            ?: return Result.failure(AuthException.Unauthorized())

        return safeCall {
            val response = api.getAccount(session.accessToken)
            val snapshot = AccountSnapshot(
                account = response.toDomain(session),
                syncedAt = deviceClock.read()
            )
            dataStore.edit { prefs ->
                prefs[CACHE_KEY] = cipher.encrypt(AccountCacheJson.encode(snapshot))
            }
        }
    }

    override suspend fun clearCache() {
        dataStore.edit { it.remove(CACHE_KEY) }
    }

    private fun AccountResponse.toDomain(session: AuthSession) = AccountInfo(
        userName = session.userName,
        phone = session.phone,
        serverTimeMillis = serverTimeMillis,
        subscription = subscription?.let {
            Subscription(
                planName = it.planName,
                startAtMillis = it.startAtMillis,
                endAtMillis = it.endAtMillis,
                status = when (it.status) {
                    "active" -> SubscriptionStatus.Active
                    "cancelled" -> SubscriptionStatus.Cancelled
                    else -> SubscriptionStatus.Expired
                }
            )
        },
        subUsers = subUsers.map {
            SubUser(
                id = it.id,
                name = it.name,
                phone = it.phone,
                roleTitle = it.roleTitle,
                status = when (it.status) {
                    "active" -> SubUserStatus.Active
                    "invited" -> SubUserStatus.Invited
                    else -> SubUserStatus.Suspended
                }
            )
        }
    )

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

    private companion object {
        val CACHE_KEY = stringPreferencesKey("account_cache")
    }
}