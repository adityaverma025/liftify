package com.adityaverma.liftify.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import com.adityaverma.liftify.profile.domain.model.WeightEntry
import com.adityaverma.liftify.ui.components.LiftifyTextField
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import com.adityaverma.liftify.settings.domain.model.HeightUnit
import com.adityaverma.liftify.settings.domain.model.WeightUnit
import com.adityaverma.liftify.ui.theme.LiftifyDesignSystem
import com.adityaverma.liftify.ui.utils.UnitConverter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onSettingsClick: () -> Unit,
    onEditProfileClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LiftifyDesignSystem.spacing
    val currentUser by viewModel.currentUser.collectAsState()
    val profile by viewModel.userProfile.collectAsState()
    val weightUnit by viewModel.weightUnit.collectAsState()
    val heightUnit by viewModel.heightUnit.collectAsState()
    val isMetricWeight = weightUnit == WeightUnit.KG
    val isMetricHeight = heightUnit == HeightUnit.CM

    var showWeightDialog by remember { mutableStateOf(false) }
    var weightInput by remember { mutableStateOf("") }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        "Profile", 
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold
                    ) 
                },
                actions = {
                    IconButton(onClick = onSettingsClick) {
                        Icon(imageVector = Icons.Default.Settings, contentDescription = "Settings")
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
            item {
                Card(
                    onClick = onEditProfileClick,
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(spacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.md)
                    ) {
                        // Profile Image
                        val photoUrl = profile?.photoUrl ?: currentUser?.photoUrl
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .clip(MaterialTheme.shapes.extraLarge)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            if (photoUrl != null) {
                                AsyncImage(
                                    model = photoUrl,
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    modifier = Modifier.size(40.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        
                        Column(modifier = Modifier.weight(1f)) {
                            val displayName = profile?.name ?: currentUser?.name ?: "Welcome to Liftify"
                            val email = currentUser?.email ?: "Log in to sync your data"
                            Text(displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.md)
                ) {
                    ProfileStatCard(
                        label = "Height",
                        value = profile?.heightCm?.let { UnitConverter.formatHeight(it, isMetricHeight) } ?: "-",
                        modifier = Modifier.weight(1f)
                    )
                    ProfileStatCard(
                        label = "Weight",
                        value = profile?.currentWeightKg?.let { UnitConverter.formatWeight(it, isMetricWeight) } ?: "-",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Weight History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        TextButton(onClick = { 
                            weightInput = profile?.currentWeightKg?.let { 
                                if (isMetricWeight) it.toString() else UnitConverter.kgToLb(it).toString()
                            } ?: ""
                            showWeightDialog = true 
                        }) {
                            Text("Log Weight")
                        }
                    }
                    
                    val history = profile?.weightHistory ?: emptyList()
                    if (history.isNotEmpty()) {
                        val sortedHistory = history.sortedBy { it.date }
                        
                        WeightStatisticsSummary(sortedHistory, isMetricWeight)
                        
                        Spacer(modifier = Modifier.height(spacing.md))
                        
                        Text(
                            text = "Body Weight Progress",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        
                        Spacer(modifier = Modifier.height(spacing.sm))
                        
                        WeightGraph(
                            history = sortedHistory,
                            isMetric = isMetricWeight,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .padding(horizontal = spacing.xs)
                        )
                    } else {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Box(modifier = Modifier.padding(spacing.xl).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Text("No weight history yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Removed Statistics section placeholder
        }
    }

    if (showWeightDialog) {
        AlertDialog(
            onDismissRequest = { showWeightDialog = false },
            title = { Text("Log Current Weight") },
            text = {
                LiftifyTextField(
                    value = weightInput,
                    onValueChange = { weightInput = it },
                    label = "Weight (${if (isMetricWeight) "kg" else "lb"})",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val weight = weightInput.toDoubleOrNull()
                    if (weight != null && weight > 0) {
                        val weightKg = if (isMetricWeight) weight else UnitConverter.lbToKg(weight)
                        viewModel.logWeight(weightKg)
                    }
                    showWeightDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showWeightDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun WeightStatisticsSummary(history: List<WeightEntry>, isMetric: Boolean) {
    val currentWeight = history.last().weightKg
    val startingWeight = history.first().weightKg
    val weightChange = currentWeight - startingWeight
    val spacing = LiftifyDesignSystem.spacing

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(spacing.md)) {
                Text("Current", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(UnitConverter.formatWeight(currentWeight, isMetric), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(spacing.md)) {
                val color = if (weightChange < 0) MaterialTheme.colorScheme.primary else if (weightChange > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                Text("Change", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    (if (weightChange > 0) "+" else "") + UnitConverter.formatWeight(weightChange, isMetric),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            }
        }
    }
}

@Composable
private fun WeightGraph(
    history: List<WeightEntry>,
    isMetric: Boolean,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurfaceColor = MaterialTheme.colorScheme.onSurfaceVariant
    val textPaint = remember {
        Paint().apply {
            color = onSurfaceColor.toArgb()
            textSize = 24f
            isAntiAlias = true
        }
    }
    
    // Data is already sorted by caller
    val dataPoints = history.map { 
        if (isMetric) it.weightKg else UnitConverter.kgToLb(it.weightKg) 
    }

    if (dataPoints.size < 2) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text("Not enough data for graph", style = MaterialTheme.typography.bodySmall, color = onSurfaceColor)
        }
        return
    }

    val minWeight = dataPoints.minOrNull()!!
    val maxWeight = dataPoints.maxOrNull()!!
    val paddingFactor = 0.15
    val displayMin = minWeight - (maxWeight - minWeight).coerceAtLeast(1.0) * paddingFactor
    val displayMax = maxWeight + (maxWeight - minWeight).coerceAtLeast(1.0) * paddingFactor
    val weightRange = (displayMax - displayMin).coerceAtLeast(1.0)

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val horizontalPadding = 40.dp.toPx()
            val verticalPadding = 20.dp.toPx()
            
            val graphWidth = width - horizontalPadding * 2
            val graphHeight = height - verticalPadding * 2
            val spacing = graphWidth / (dataPoints.size - 1)

            // Draw line
            val path = Path().apply {
                dataPoints.forEachIndexed { index, weight ->
                    val x = horizontalPadding + index * spacing
                    val y = height - verticalPadding - ((weight - displayMin) / weightRange * graphHeight).toFloat()
                    if (index == 0) moveTo(x, y) else lineTo(x, y)
                }
            }

            drawPath(
                path = path,
                color = primaryColor,
                style = Stroke(width = 3.dp.toPx())
            )

            // Draw points and labels
            dataPoints.forEachIndexed { index, weight ->
                val x = horizontalPadding + index * spacing
                val y = height - verticalPadding - ((weight - displayMin) / weightRange * graphHeight).toFloat()
                
                drawCircle(
                    color = primaryColor,
                    radius = 4.dp.toPx(),
                    center = Offset(x, y)
                )

                // Draw min/max labels
                if (weight == minWeight || weight == maxWeight) {
                    drawContext.canvas.nativeCanvas.drawText(
                        "${weight.toInt()}",
                        x,
                        if (weight == maxWeight) y - 10.dp.toPx() else y + 25.dp.toPx(),
                        textPaint
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val spacing = LiftifyDesignSystem.spacing
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}
