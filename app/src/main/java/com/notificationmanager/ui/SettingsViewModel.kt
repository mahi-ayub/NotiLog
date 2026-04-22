package com.notificationmanager.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.notificationmanager.NotificationManagerApp
import com.notificationmanager.ui.model.AppSettingItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SettingsUiState(
    val isLoading: Boolean = true,
    val apps: List<AppSettingItem> = emptyList(),
    val allTracked: Boolean = true
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as NotificationManagerApp).repository

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        refreshApps()
    }

    fun refreshApps() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            val apps = repository.getInstalledUserApps().map {
                AppSettingItem(
                    packageName = it.packageName,
                    appName = it.appName,
                    tracked = it.tracked
                )
            }
            _state.value = SettingsUiState(
                isLoading = false,
                apps = apps,
                allTracked = apps.all { it.tracked }
            )
        }
    }

    fun setTracked(packageName: String, tracked: Boolean) {
        viewModelScope.launch {
            repository.setTracked(packageName, tracked)
            val updated = _state.value.apps.map {
                if (it.packageName == packageName) it.copy(tracked = tracked) else it
            }
            _state.value = _state.value.copy(
                apps = updated,
                allTracked = updated.all { it.tracked }
            )
        }
    }

    fun toggleAllTracked(tracked: Boolean) {
        viewModelScope.launch {
            repository.setTrackedForAllInstalledApps(tracked)
            val updated = _state.value.apps.map { it.copy(tracked = tracked) }
            _state.value = _state.value.copy(apps = updated, allTracked = tracked)
        }
    }

    fun clearAllNotifications() {
        viewModelScope.launch {
            repository.deleteAllNotifications()
        }
    }
}
