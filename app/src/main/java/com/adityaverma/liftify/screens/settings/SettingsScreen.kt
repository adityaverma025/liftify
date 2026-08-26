package com.adityaverma.liftify.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.adityaverma.liftify.screens.settings.viewmodel.SettingsViewModel
import com.adityaverma.liftify.settings.domain.model.HeightUnit
import com.adityaverma.liftify.settings.domain.model.WeightUnit
import com.adityaverma.liftify.health.domain.repository.HealthConnectStatus
import com.adityaverma.liftify.ui.components.LiftifyTextField
import com.adityaverma.liftify.ui.theme.LiftifyAppearance
import com.adityaverma.liftify.ui.theme.LiftifyDesignSystem
import android.app.TimePickerDialog
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBackClick: () -> Unit,
    onHealthConnectClick: () -> Unit,
    onAccountClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LiftifyDesignSystem.spacing
    val currentAppearance by viewModel.appearance.collectAsState()
    val weightUnit by viewModel.weightUnit.collectAsState()
    val heightUnit by viewModel.heightUnit.collectAsState()
    val healthConnectStatus by viewModel.healthConnectStatus.collectAsState()
    val isHealthConnectConnected by viewModel.isHealthConnectConnected.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val isWeightReminderEnabled by viewModel.isWeightReminderEnabled.collectAsState()
    val weightReminderTime by viewModel.weightReminderTime.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.checkHealthConnectConnection()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var showReauthDialog by remember { mutableStateOf(false) }
    var passwordForReauth by remember { mutableStateOf("") }
    var showLogoutConfirmation by remember { mutableStateOf(false) }
    var showAppearanceDialog by remember { mutableStateOf(false) }
    var showWeightUnitDialog by remember { mutableStateOf(false) }
    var showHeightUnitDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.setWeightReminderEnabled(context, true)
        }
    }

    LaunchedEffect(uiState.requiresReauth) {
        if (uiState.requiresReauth) {
            showReauthDialog = true
            viewModel.clearReauthFlag()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        "Settings", 
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                windowInsets = WindowInsets.statusBars
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.lg)
        ) {
            // Appearance Section
            item {
                SettingsSection(title = "Appearance") {
                    SettingsRow(
                        title = "Theme",
                        subtitle = currentAppearance.name.lowercase().replaceFirstChar { it.uppercase() },
                        icon = Icons.Default.ColorLens,
                        onClick = { showAppearanceDialog = true }
                    )
                }
            }

            // Health Section
            item {
                SettingsSection(title = "Health & Fitness") {
                    val healthSubtitle = when (healthConnectStatus) {
                        HealthConnectStatus.AVAILABLE -> if (isHealthConnectConnected) "Connected" else "Not connected"
                        HealthConnectStatus.PROVIDER_UPDATE_REQUIRED -> "Update required"
                        HealthConnectStatus.NOT_INSTALLED -> "Not installed"
                        HealthConnectStatus.NOT_SUPPORTED -> "Not supported"
                    }
                    SettingsRow(
                        title = "Health Connect",
                        subtitle = healthSubtitle,
                        icon = Icons.Default.Favorite,
                        onClick = onHealthConnectClick
                    )
                }
            }

            // Preferences Section
            item {
                SettingsSection(title = "Preferences") {
                    SettingsRow(
                        title = "Weight Unit",
                        subtitle = weightUnit.label,
                        icon = Icons.Default.MonitorWeight,
                        onClick = { showWeightUnitDialog = true }
                    )
                    SettingsRow(
                        title = "Height Unit",
                        subtitle = heightUnit.label,
                        icon = Icons.Default.Straighten,
                        onClick = { showHeightUnitDialog = true }
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = spacing.sm),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Daily Weight Reminder", style = MaterialTheme.typography.bodyLarge)
                            if (isWeightReminderEnabled) {
                                Text(
                                    "Reminder at ${weightReminderTime.format(DateTimeFormatter.ofPattern("hh:mm a"))}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = isWeightReminderEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.setWeightReminderEnabled(context, enabled)
                                }
                            }
                        )
                    }

                    if (isWeightReminderEnabled) {
                        SettingsRow(
                            title = "Reminder Time",
                            subtitle = weightReminderTime.format(DateTimeFormatter.ofPattern("hh:mm a")),
                            icon = Icons.Default.Notifications,
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, hour, minute ->
                                        viewModel.setWeightReminderTime(context, LocalTime.of(hour, minute))
                                    },
                                    weightReminderTime.hour,
                                    weightReminderTime.minute,
                                    false
                                ).show()
                            }
                        )
                    }
                }
            }

            // Account Section
            item {
                SettingsSection(title = "Account") {
                    if (currentUser != null) {
                        SettingsRow(
                            title = "Manage Account",
                            subtitle = currentUser?.email,
                            icon = Icons.Default.Person,
                            onClick = onAccountClick
                        )

                        TextButton(
                            onClick = { 
                                // Direct logout and login
                                viewModel.logout()
                                onAccountClick() // This will now go to Welcome since currentUser will be null (after recomposition)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Change Account", color = MaterialTheme.colorScheme.primary)
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = spacing.sm),
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
                        )

                        SettingsRow(
                            title = "Log Out",
                            icon = Icons.AutoMirrored.Filled.Logout,
                            onClick = { showLogoutConfirmation = true }
                        )

                        SettingsRow(
                            title = "Delete Account",
                            icon = Icons.Default.Delete,
                            contentColor = MaterialTheme.colorScheme.error,
                            onClick = { showDeleteConfirmation = true }
                        )
                    } else {
                        SettingsRow(
                            title = "Sign In",
                            subtitle = "Backup your data to the cloud",
                            icon = Icons.Default.Person,
                            onClick = onAccountClick
                        )
                    }
                }
            }
            
            item {
                Spacer(modifier = Modifier.height(spacing.xl))
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        "Liftify v2.0.0",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }

    // Dialogs
    if (showAppearanceDialog) {
        AlertDialog(
            onDismissRequest = { showAppearanceDialog = false },
            title = { Text("Choose Theme") },
            text = {
                Column {
                    AppearanceOption(
                        title = "System default",
                        selected = currentAppearance == LiftifyAppearance.SYSTEM,
                        onClick = { 
                            viewModel.setAppearance(LiftifyAppearance.SYSTEM)
                            showAppearanceDialog = false
                        }
                    )
                    AppearanceOption(
                        title = "Light",
                        selected = currentAppearance == LiftifyAppearance.LIGHT,
                        onClick = { 
                            viewModel.setAppearance(LiftifyAppearance.LIGHT)
                            showAppearanceDialog = false
                        }
                    )
                    AppearanceOption(
                        title = "Dark",
                        selected = currentAppearance == LiftifyAppearance.DARK,
                        onClick = { 
                            viewModel.setAppearance(LiftifyAppearance.DARK)
                            showAppearanceDialog = false
                        }
                    )
                }
            },
            confirmButton = {}
        )
    }

    if (showWeightUnitDialog) {
        AlertDialog(
            onDismissRequest = { showWeightUnitDialog = false },
            title = { Text("Weight Unit") },
            text = {
                Column {
                    WeightUnit.entries.forEach { unit ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setWeightUnit(unit)
                                    showWeightUnitDialog = false
                                }
                                .padding(vertical = spacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(unit.name, style = MaterialTheme.typography.bodyLarge)
                            RadioButton(
                                selected = weightUnit == unit,
                                onClick = {
                                    viewModel.setWeightUnit(unit)
                                    showWeightUnitDialog = false
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    if (showHeightUnitDialog) {
        AlertDialog(
            onDismissRequest = { showHeightUnitDialog = false },
            title = { Text("Height Unit") },
            text = {
                Column {
                    HeightUnit.entries.forEach { unit ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setHeightUnit(unit)
                                    showHeightUnitDialog = false
                                }
                                .padding(vertical = spacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(unit.label, style = MaterialTheme.typography.bodyLarge)
                            RadioButton(
                                selected = heightUnit == unit,
                                onClick = {
                                    viewModel.setHeightUnit(unit)
                                    showHeightUnitDialog = false
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    if (showLogoutConfirmation) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirmation = false },
            title = { Text("Log out?") },
            text = { Text("Are you sure you want to log out of Liftify?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.logout()
                    showLogoutConfirmation = false
                    onBackClick() // Navigate back to profile after logout
                }) {
                    Text("Log out")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirmation = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Delete account?") },
            text = { Text("This permanently deletes your Liftify account. This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmation = false
                        viewModel.deleteAccount()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete Account")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showReauthDialog) {
        AlertDialog(
            onDismissRequest = { 
                showReauthDialog = false
                passwordForReauth = ""
            },
            title = { Text("Re-authenticate") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    Text("For security, please enter your password to confirm account deletion.")
                    LiftifyTextField(
                        value = passwordForReauth,
                        onValueChange = { passwordForReauth = it },
                        label = "Password",
                        isPassword = true
                    )
                    if (uiState.error != null) {
                        Text(uiState.error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.reauthenticateAndDelete(passwordForReauth)
                    },
                    enabled = passwordForReauth.isNotBlank() && !uiState.isLoading
                ) {
                    if (uiState.isLoading) CircularProgressIndicator(modifier = Modifier.size(20.dp))
                    else Text("Confirm Deletion")
                }
            },
            dismissButton = {
                TextButton(onClick = { 
                    showReauthDialog = false
                    passwordForReauth = ""
                }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    contentColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    val spacing = LiftifyDesignSystem.spacing
    Surface(
        onClick = onClick,
        color = androidx.compose.ui.graphics.Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = contentColor.copy(alpha = 0.8f)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = contentColor
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
        }
    }
}

@Composable
private fun AppearanceOption(
    title: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val spacing = LiftifyDesignSystem.spacing
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        RadioButton(selected = selected, onClick = onClick)
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    val spacing = LiftifyDesignSystem.spacing
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = spacing.xs, bottom = spacing.xs)
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large
        ) {
            Column(modifier = Modifier.padding(horizontal = spacing.md)) {
                content()
            }
        }
    }
}
