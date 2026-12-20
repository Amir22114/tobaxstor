package com.example.tobax.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.tobax.core.security.KeystoreCipher
import com.example.tobax.domain.model.AuthSession
import com.example.tobax.domain.repository.SessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val cipher: KeystoreCipher
) : SessionRepository {

    private val prefs: Flow<Preferences> = dataStore.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    override val session: Flow<AuthSession?> = prefs.map { p ->
        val access = p[ACCESS_TOKEN]?.let(cipher::decrypt)
        val refresh = p[REFRESH_TOKEN]?.let(cipher::decrypt)
        val phone = p[PHONE]
        if (access == null || refresh == null || phone == null) {
            null
        } else {
            AuthSession(
                accessToken = access,
                refreshToken = refresh,
                userName = p[USER_NAME].orEmpty(),
                phone = phone
            )
        }
    }

    override val onboardingSeen: Flow<Boolean> = prefs.map { it[ONBOARDING_SEEN] ?: false }

    override suspend fun saveSession(session: AuthSession) {
        dataStore.edit { p ->
            p[ACCESS_TOKEN] = cipher.encrypt(session.accessToken)
            p[REFRESH_TOKEN] = cipher.encrypt(session.refreshToken)
            p[USER_NAME] = session.userName
            p[PHONE] = session.phone
        }
    }

    // فقط کلیدهای نشست پاک می‌شوند؛ وضعیت «معرفی دیده شد» می‌ماند
    override suspend fun clearSession() {
        dataStore.edit { p ->
            p.remove(ACCESS_TOKEN)
            p.remove(REFRESH_TOKEN)
            p.remove(USER_NAME)
            p.remove(PHONE)
        }
    }

    override suspend fun markOnboardingSeen() {
        dataStore.edit { it[ONBOARDING_SEEN] = true }
    }

    private companion object {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val USER_NAME = stringPreferencesKey("user_name")
        val PHONE = stringPreferencesKey("phone")
        val ONBOARDING_SEEN = booleanPreferencesKey("onboarding_seen")
    }
}