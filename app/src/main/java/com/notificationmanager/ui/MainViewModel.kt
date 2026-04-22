package com.notificationmanager.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.notificationmanager.NotificationManagerApp
import com.notificationmanager.data.entity.NotificationEntity
import com.notificationmanager.ui.model.ContactNotificationGroup
import com.notificationmanager.ui.model.NotificationMessageItem
import com.notificationmanager.ui.model.NotificationGroup
import com.notificationmanager.ui.state.OnboardingStore
import com.notificationmanager.util.PermissionUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class MainUiState(
    val onboardingDone: Boolean = false,
    val hasNotificationAccess: Boolean = false,
    val showRestrictedGuide: Boolean = false,
    val groupedNotifications: List<NotificationGroup> = emptyList()
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as NotificationManagerApp).repository
    private val onboardingStore = OnboardingStore(application)

    private val _state = MutableStateFlow(
        MainUiState(
            onboardingDone = onboardingStore.isOnboardingDone(),
            hasNotificationAccess = PermissionUtils.hasNotificationAccess(application),
            showRestrictedGuide = PermissionUtils.shouldShowRestrictedSettingsGuide(application)
        )
    )
    val state: StateFlow<MainUiState> = _state.asStateFlow()

    init {
        observeNotifications()
    }

    fun refreshPermissionState() {
        _state.value = _state.value.copy(
            hasNotificationAccess = PermissionUtils.hasNotificationAccess(getApplication()),
            showRestrictedGuide = PermissionUtils.shouldShowRestrictedSettingsGuide(getApplication())
        )
    }

    fun completeOnboarding() {
        onboardingStore.setOnboardingDone(true)
        _state.value = _state.value.copy(onboardingDone = true)
    }

    fun deleteNotificationsByApp(packageName: String) {
        viewModelScope.launch {
            repository.deleteNotificationsByApp(packageName)
        }
    }

    fun deleteNotificationsByContact(packageName: String, title: String) {
        viewModelScope.launch {
            repository.deleteNotificationsByContact(packageName, title)
        }
    }

    private fun observeNotifications() {
        viewModelScope.launch {
            repository.observeNotifications().collectLatest { notifications ->
                _state.value = _state.value.copy(
                    groupedNotifications = notifications.toGroups()
                )
            }
        }
    }

    private fun List<NotificationEntity>.toGroups(): List<NotificationGroup> {
        return groupBy { it.packageName }
            .map { (pkg, records) ->
                val contacts = records
                    .groupBy { it.title.ifBlank { "Unknown sender" } }
                    .map { (contact, items) ->
                        val sorted = items.sortedByDescending { it.postedAt }
                        ContactNotificationGroup(
                            contactOrTitle = contact,
                            messages = sorted.map {
                                NotificationMessageItem(
                                    id = it.id,
                                    message = it.message,
                                    postedAt = it.postedAt
                                )
                            },
                            latestPostedAt = sorted.maxOfOrNull { it.postedAt } ?: 0L
                        )
                    }
                    .sortedByDescending { it.latestPostedAt }

                NotificationGroup(
                    packageName = pkg,
                    appName = repository.getAppName(pkg),
                    contacts = contacts,
                    latestPostedAt = records.maxOfOrNull { it.postedAt } ?: 0L
                )
            }
            .sortedByDescending { it.latestPostedAt }
    }
}
