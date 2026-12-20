package com.example.tobax.ui.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tobax.core.notification.AppNotification
import com.example.tobax.core.notification.NotificationCenter
import com.example.tobax.core.notification.NotificationSection
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class NotificationViewModel @Inject constructor(
    private val center: NotificationCenter
) : ViewModel() {

    val notifications = center.notifications.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    fun set(section: NotificationSection, list: List<AppNotification>) = center.set(section, list)

    fun markAllRead() = center.markAllRead()
}