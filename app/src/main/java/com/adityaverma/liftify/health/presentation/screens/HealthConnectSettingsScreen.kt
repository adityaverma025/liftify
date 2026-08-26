package com.adityaverma.liftify.health.presentation.screens

import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.adityaverma.liftify.health.domain.repository.HealthConnectStatus
import com.adityaverma.liftify.health.presentation.viewmodel.HealthConnectViewModel
import com.adityaverma.liftify.health.presentation.viewmodel.HealthConnectionState
import com.adityaverma.liftify.ui.components.LiftifyPrimaryButton
import com.adityaverma.liftify.ui.theme.LiftifyDesignSystem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HealthConnectSettingsScreen(
    viewModel: HealthConnectViewModel,
    onBackClick: () -> Unit
) {
    val spacing = LiftifyDesignSystem.spacing
    val status by viewModel.status.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                Log.d("HealthConnect", "[HC] Screen resumed, checking permissions")
                viewModel.checkPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        Log.d("HealthConnect", "[HC] Screen opened")
    }

    LaunchedEffect(status) {
        Log.d("HealthConnect", "[HC] SDK Status = $status")
    }

    LaunchedEffect(uiState.connectionState) {
        Log.d("HealthConnect", "[HC] Connection State = ${uiState.connectionState}")
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        Log.d("HealthConnect", "[HC] Permission result = $granted")
        viewModel.checkPermissions()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Health Connect") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.lg)
        ) {
            Icon(
                imageVector = Icons.Default.Favorite,
                contentDescription = null,
                modifier = Modifier.size(80.dp),
                tint = MaterialTheme.colorScheme.primary
            )

            Text(
                text = "Sync with Health Connect",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Liftify can sync your workouts and active calories with Health Connect, making it easier to track your fitness in one place.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.weight(1f))

            when (status) {
                HealthConnectStatus.AVAILABLE -> {
                    when (uiState.connectionState) {
                        HealthConnectionState.CONNECTED -> {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(spacing.md),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                                ) {
                                    Icon(Icons.Default.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(
                                        "Connected",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            
                            OutlinedButton(
                                onClick = { viewModel.openHealthConnectSettings() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Manage Access")
                            }
                        }
                        HealthConnectionState.PARTIALLY_CONNECTED -> {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(spacing.md),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                                ) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                    Text(
                                        "Partial Permissions",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }

                            Text(
                                "Some permissions are missing. Liftify needs all permissions to sync correctly.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            
                            LiftifyPrimaryButton(
                                text = "Complete Connection",
                                onClick = { 
                                    val permissions = viewModel.getPermissions()
                                    Log.d("HealthConnect", "[HC] Launching permission request (Partial)")
                                    permissionLauncher.launch(permissions) 
                                },
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedButton(
                                onClick = { viewModel.openHealthConnectSettings() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Manage Access")
                            }
                        }
                        HealthConnectionState.DISCONNECTED -> {
                            LiftifyPrimaryButton(
                                text = "Connect to Health Connect",
                                onClick = { 
                                    try {
                                        val permissions = viewModel.getPermissions()
                                        Log.d("HealthConnect", "[HC] Connect button clicked")
                                        Log.d("HealthConnect", "[HC] Required permissions = $permissions")
                                        Log.d("HealthConnect", "[HC] Launching permission request")
                                        permissionLauncher.launch(permissions) 
                                    } catch (e: Exception) {
                                        Log.e("HealthConnect", "[HC] Exception during launch: ${e.javaClass.simpleName}", e)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                HealthConnectStatus.PROVIDER_UPDATE_REQUIRED -> {
                    Text(
                        text = "An update is required for Health Connect to work correctly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                    LiftifyPrimaryButton(
                        text = "Update Health Connect",
                        onClick = { viewModel.openPlayStoreForHealthConnect() },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                HealthConnectStatus.NOT_INSTALLED -> {
                    Text(
                        text = "Health Connect is not installed on your device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                    LiftifyPrimaryButton(
                        text = "Install Health Connect",
                        onClick = { viewModel.openPlayStoreForHealthConnect() },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                HealthConnectStatus.NOT_SUPPORTED -> {
                    Text(
                        text = "Health Connect is not supported on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
