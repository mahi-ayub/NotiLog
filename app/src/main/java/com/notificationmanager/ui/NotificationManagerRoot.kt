package com.notificationmanager.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import java.text.DateFormat
import java.util.Date

private const val ROUTE_HOME = "home"
private const val ROUTE_SETTINGS = "settings"

@Composable
fun NotificationManagerRoot(
    state: MainUiState,
    onContinueOnboarding: () -> Unit,
    onDeleteByApp: (String) -> Unit,
    onDeleteByContact: (String, String) -> Unit,
    onOpenNotificationAccessSettings: () -> Unit
) {
    if (!state.onboardingDone) {
        OnboardingScreen(onContinue = onContinueOnboarding)
        return
    }

    if (!state.hasNotificationAccess) {
        PermissionRequiredScreen(
            showRestrictedGuide = state.showRestrictedGuide,
            onOpenSettings = onOpenNotificationAccessSettings
        )
        return
    }

    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = ROUTE_HOME) {
        composable(ROUTE_HOME) {
            HomeScreen(
                state = state,
                onDeleteByApp = onDeleteByApp,
                onDeleteByContact = onDeleteByContact,
                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) }
            )
        }
        composable(ROUTE_SETTINGS) {
            val vm: SettingsViewModel = viewModel()
            val settingsState by vm.state.collectAsState()
            SettingsScreen(
                state = settingsState,
                onBack = { navController.popBackStack() },
                onToggle = vm::setTracked,
                onToggleAll = vm::toggleAllTracked,
                onClearAllData = vm::clearAllNotifications,
                onRefresh = vm::refreshApps
            )
        }
    }
}

@Composable
private fun OnboardingScreen(onContinue: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = "NotiLog",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "This app stores your notifications locally on your device so you can browse them later by app category."
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Why permissions are needed:",
            fontWeight = FontWeight.SemiBold
        )
        Text(text = "• Notification Access: to capture incoming notifications")
        Text(text = "• App visibility (QUERY_ALL_PACKAGES): to show installed apps for per-app tracking toggles")
        Text(text = "No internet permission is used. Your data never leaves this device.")
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onContinue) {
            Text("Continue")
        }
    }
}

@Composable
private fun PermissionRequiredScreen(
    showRestrictedGuide: Boolean,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Security, contentDescription = null)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Enable Notification Access",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text("To log notifications, enable access for NotiLog in the system settings.")

        if (showRestrictedGuide) {
            Spacer(modifier = Modifier.height(16.dp))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Android 13+ Restricted Settings",
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("If access is blocked, do this:")
                    Text("1) Go to Phone Settings -> Apps -> NotiLog")
                    Text("2) Tap the 3 dots in the top right")
                    Text("3) Tap Allow restricted settings")
                    Text("4) Return and enable Notification Access")
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Button(onClick = onOpenSettings) {
            Text("Open Notification Access Settings")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(
    state: MainUiState,
    onDeleteByApp: (String) -> Unit,
    onDeleteByContact: (String, String) -> Unit,
    onOpenSettings: () -> Unit
) {
    val expandedApps = remember { mutableStateMapOf<String, Boolean>() }
    val expandedContacts = remember { mutableStateMapOf<String, Boolean>() }
    var pendingAppDelete by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingContactDelete by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Notifications") },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                    }
                }
            )
        }
    ) { padding ->
        if (state.groupedNotifications.isEmpty()) {
            EmptyState(modifier = Modifier.padding(padding))
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(state.groupedNotifications, key = { it.packageName }) { group ->
                    val appExpanded = expandedApps[group.packageName] ?: false
                    AppSectionCard(
                        appName = group.appName,
                        expanded = appExpanded,
                        onToggle = { expandedApps[group.packageName] = !appExpanded },
                        onLongPress = {
                            pendingAppDelete = group.packageName to group.appName
                        },
                        content = {
                            group.contacts.forEach { contactGroup ->
                                val contactKey = "${group.packageName}:${contactGroup.contactOrTitle}"
                                val contactExpanded = expandedContacts[contactKey] ?: false

                                ContactSectionCard(
                                    contact = contactGroup.contactOrTitle,
                                    expanded = contactExpanded,
                                    onToggle = {
                                        expandedContacts[contactKey] = !contactExpanded
                                    },
                                    onLongPress = {
                                        pendingContactDelete = Triple(
                                            group.packageName,
                                            group.appName,
                                            contactGroup.contactOrTitle
                                        )
                                    },
                                    content = {
                                        contactGroup.messages.forEach { msg ->
                                            MessageRow(
                                                message = msg.message,
                                                postedAt = msg.postedAt
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    )
                }
            }
        }
    }

    pendingAppDelete?.let { (packageName, appName) ->
        AlertDialog(
            onDismissRequest = { pendingAppDelete = null },
            title = { Text("Delete app notifications?") },
            text = { Text("Delete all notifications from $appName?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteByApp(packageName)
                        pendingAppDelete = null
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingAppDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    pendingContactDelete?.let { (packageName, appName, contact) ->
        AlertDialog(
            onDismissRequest = { pendingContactDelete = null },
            title = { Text("Delete contact notifications?") },
            text = { Text("Delete all notifications for $contact in $appName?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteByContact(packageName, contact)
                        pendingContactDelete = null
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingContactDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.NotificationsOff,
            contentDescription = null,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        Text(
            text = "No notifications yet",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(text = "Incoming notifications will appear here, grouped by app.")
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppSectionCard(
    appName: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    onLongPress: () -> Unit,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .animateContentSize()
    )
    {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onToggle,
                    onLongClick = onLongPress
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = appName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = null
            )
        }

        if (expanded) {
            HorizontalDivider()
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                content()
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContactSectionCard(
    contact: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    onLongPress: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .animateContentSize(),
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = onToggle,
                        onLongClick = onLongPress
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = contact,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null
                )
            }

            if (expanded) {
                HorizontalDivider()
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun MessageRow(message: String, postedAt: Long) {
    val timestamp = DateFormat.getDateTimeInstance().format(Date(postedAt))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .background(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.small
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(text = message, style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = timestamp, style = MaterialTheme.typography.bodySmall)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onToggleAll: (Boolean) -> Unit,
    onClearAllData: () -> Unit,
    onRefresh: () -> Unit
) {
    var showClearAllDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Tracked Apps") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh apps"
                        )
                    }
                }
            )
        }
    ) { padding ->
        if (state.isLoading) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            item {
                ListItem(
                    headlineContent = { Text("Toggle All") },
                    supportingContent = { Text("Enable or disable tracking for all apps") },
                    trailingContent = {
                        Switch(
                            checked = state.allTracked,
                            onCheckedChange = { checked -> onToggleAll(checked) }
                        )
                    }
                )
                HorizontalDivider()
            }

            item {
                Button(
                    onClick = { showClearAllDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text("Clear All Data")
                }
            }

            items(state.apps, key = { it.packageName }) { app ->
                ListItem(
                    headlineContent = { Text(app.appName) },
                    supportingContent = { Text(app.packageName) },
                    trailingContent = {
                        Switch(
                            checked = app.tracked,
                            onCheckedChange = { checked -> onToggle(app.packageName, checked) }
                        )
                    }
                )
                HorizontalDivider()
            }
        }
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text("Clear all data?") },
            text = { Text("This will delete all logged notifications permanently.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAllData()
                        showClearAllDialog = false
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
