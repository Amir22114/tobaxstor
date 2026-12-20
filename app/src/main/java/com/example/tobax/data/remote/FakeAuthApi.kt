package com.example.tobax.data.remote

import com.example.tobax.domain.model.AuthException
import kotlinx.coroutines.delay
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * شبیه‌ساز سرور برای توسعه. کد تأیید همیشه 1234 است.
 * وقتی سرور آماده شد، فقط این کلاس با پیاده‌سازی Retrofit جایگزین می‌شود.
 */
@Singleton
class FakeAuthApi @Inject constructor() : AuthApi {

    // سرور واقعی نام را کنار شماره نگه می‌دارد تا بعد از تأیید OTP کاربر ساخته شود
    private val pendingNames = ConcurrentHashMap<String, String>()

    override suspend fun requestOtp(name: String, phone: String) {
        delay(800)
        pendingNames[phone] = name
    }

    override suspend fun resendOtp(phone: String) {
        delay(800)
    }

    override suspend fun verifyOtp(phone: String, code: String): VerifyOtpResponse {
        delay(800)
        if (code != FAKE_OTP_CODE) throw AuthException.InvalidOtp()
        return VerifyOtpResponse(
            accessToken = "fake-access-token",
            refreshToken = "fake-refresh-token",
            userName = pendingNames[phone].orEmpty()
        )
    }

    companion object {
        const val FAKE_OTP_CODE = "1234"
    }
}