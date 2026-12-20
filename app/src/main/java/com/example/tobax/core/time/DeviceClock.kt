package com.example.tobax.core.time

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import com.example.tobax.domain.model.ClockReading
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeviceClock @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun read(): ClockReading = ClockReading(
        elapsedMillis = SystemClock.elapsedRealtime(),
        wallMillis = System.currentTimeMillis(),
        bootCount = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
    )
}