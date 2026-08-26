package com.adityaverma.liftify.profile.presentation.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.adityaverma.liftify.screens.profile.ProfileViewModel
import com.adityaverma.liftify.settings.domain.model.HeightUnit
import com.adityaverma.liftify.settings.domain.model.WeightUnit
import com.adityaverma.liftify.ui.components.LiftifyPrimaryButton
import com.adityaverma.liftify.ui.components.LiftifyTextField
import com.adityaverma.liftify.ui.theme.LiftifyDesignSystem
import com.adityaverma.liftify.ui.utils.UnitConverter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    viewModel: ProfileViewModel,
    onBackClick: () -> Unit
) {
    val profile by viewModel.userProfile.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val weightUnit by viewModel.weightUnit.collectAsState()
    val heightUnit by viewModel.heightUnit.collectAsState()
    val isMetricWeight = weightUnit == WeightUnit.KG
    val isMetricHeight = heightUnit == HeightUnit.CM
    val spacing = LiftifyDesignSystem.spacing

    var name by remember(profile, currentUser) { mutableStateOf(profile?.name ?: currentUser?.name ?: "") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        photoUri = uri
    }
    
    // Height state
    var heightCmStr by remember(profile) { mutableStateOf(profile?.heightCm?.toString() ?: "") }
    var ftStr by remember(profile) { 
        mutableStateOf(profile?.heightCm?.let { UnitConverter.cmToFtIn(it).first.toString() } ?: "") 
    }
    var inStr by remember(profile) { 
        mutableStateOf(profile?.heightCm?.let { UnitConverter.cmToFtIn(it).second.toString() } ?: "") 
    }
    
    // Weight state
    var weightStr by remember(profile, weightUnit) { 
        val w = profile?.currentWeightKg
        val displayWeight = if (w == null) "" else {
            if (isMetricWeight) w.toString() else UnitConverter.kgToLb(w).toString()
        }
        mutableStateOf(displayWeight)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit Profile") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(spacing.md)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            // Profile Photo
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .align(Alignment.CenterHorizontally)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { photoPickerLauncher.launch("image/*") },
                contentAlignment = Alignment.Center
            ) {
                val displayPhoto = photoUri ?: profile?.photoUrl
                if (displayPhoto != null) {
                    AsyncImage(
                        model = displayPhoto,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        modifier = Modifier.size(60.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.3f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = "Change Photo",
                        tint = Color.White
                    )
                }
            }

            LiftifyTextField(
                value = name,
                onValueChange = { name = it },
                label = "Name",
                modifier = Modifier.fillMaxWidth()
            )

            if (isMetricHeight) {
                LiftifyTextField(
                    value = heightCmStr,
                    onValueChange = { heightCmStr = it },
                    label = "Height (cm)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    LiftifyTextField(
                        value = ftStr,
                        onValueChange = { ftStr = it },
                        label = "ft",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    LiftifyTextField(
                        value = inStr,
                        onValueChange = { inStr = it },
                        label = "in",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            LiftifyTextField(
                value = weightStr,
                onValueChange = { weightStr = it },
                label = "Weight (${if (isMetricWeight) "kg" else "lb"})",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(spacing.xl))

            LiftifyPrimaryButton(
                text = "Save Profile",
                onClick = {
                    val finalHeightCm = if (isMetricHeight) {
                        heightCmStr.toDoubleOrNull()?.takeIf { it > 0 }
                    } else {
                        val ft = ftStr.toIntOrNull() ?: 0
                        val inch = inStr.toIntOrNull() ?: 0
                        val cm = UnitConverter.ftInToCm(ft, inch)
                        if (cm > 0) cm else null
                    }
                    
                    val finalWeightKg = if (isMetricWeight) {
                        weightStr.toDoubleOrNull()?.takeIf { it > 0 }
                    } else {
                        weightStr.toDoubleOrNull()?.let { UnitConverter.lbToKg(it) }?.takeIf { it > 0 }
                    }
                    
                    if (name.isNotBlank()) {
                        viewModel.updateProfile(
                            name = name,
                            heightCm = finalHeightCm,
                            weightKg = finalWeightKg,
                            photoUri = photoUri
                        )
                        onBackClick()
                    }
                }
            )
        }
    }
}
