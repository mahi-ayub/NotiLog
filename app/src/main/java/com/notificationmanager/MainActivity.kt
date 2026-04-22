package com.notificationmanager

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import androidx.core.view.WindowCompat
import com.notificationmanager.ui.MainViewModel
import com.notificationmanager.ui.NotificationManagerRoot
import com.notificationmanager.ui.theme.NotificationManagerTheme

class MainActivity : ComponentActivity() {
    private val mainViewModel by viewModels<MainViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val uiState by mainViewModel.state.collectAsState()

            LaunchedEffect(Unit) {
                mainViewModel.refreshPermissionState()
            }

            NotificationManagerTheme(darkTheme = true) {
                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    controller.isAppearanceLightStatusBars = false
                }

                NotificationManagerRoot(
                    state = uiState,
                    onContinueOnboarding = { mainViewModel.completeOnboarding() },
                    onDeleteByApp = { packageName ->
                        mainViewModel.deleteNotificationsByApp(packageName)
                    },
                    onDeleteByContact = { packageName, title ->
                        mainViewModel.deleteNotificationsByContact(packageName, title)
                    },
                    onOpenNotificationAccessSettings = {
                        startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        mainViewModel.refreshPermissionState()
    }
}
