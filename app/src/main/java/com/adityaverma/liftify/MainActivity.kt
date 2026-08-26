package com.adityaverma.liftify

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.adityaverma.liftify.ui.components.LiftifyLogo
import com.adityaverma.liftify.navigation.LiftifyNavHost
import com.adityaverma.liftify.ui.theme.LiftifyDesignSystem
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.adityaverma.liftify.settings.data.repository.SharedPreferencesSettingsRepository
import com.adityaverma.liftify.ui.theme.LiftifyAppearance
import com.adityaverma.liftify.ui.theme.LiftifyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settingsRepository = remember { SharedPreferencesSettingsRepository(this) }
            val appearance by settingsRepository.getAppearance().collectAsState(initial = LiftifyAppearance.SYSTEM)

            LiftifyTheme(appearance = appearance) {
                LiftifyNavHost()
            }
        }
    }
}

@Composable
fun LiftifySplashScreen(modifier: Modifier = Modifier) {
    val spacing = LiftifyDesignSystem.spacing

    Box(
        modifier = modifier
            .fillMaxSize()
            .systemBarsPadding()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.lg)
        ) {
            LiftifyLogo()

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.xs)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.liftify_tagline),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Normal
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun LiftifySplashScreenPreview() {
    LiftifyTheme {
        LiftifySplashScreen()
    }
}
