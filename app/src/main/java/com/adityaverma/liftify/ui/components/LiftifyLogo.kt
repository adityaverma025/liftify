package com.adityaverma.liftify.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import com.adityaverma.liftify.R
import com.adityaverma.liftify.ui.theme.LiftifyDesignSystem

import androidx.compose.ui.tooling.preview.Preview
import com.adityaverma.liftify.ui.theme.LiftifyTheme

@Composable
fun LiftifyLogo(
    modifier: Modifier = Modifier
) {
    val spacing = LiftifyDesignSystem.spacing

    Box(
        modifier = modifier
            .size(spacing.logoSize)
            .background(Color.Transparent),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = "Liftify Logo",
            modifier = Modifier.size(spacing.logoSize),
            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.primary)
        )
    }
}

@Preview(showBackground = true)
@Composable
fun LiftifyLogoPreview() {
    LiftifyTheme {
        LiftifyLogo()
    }
}
