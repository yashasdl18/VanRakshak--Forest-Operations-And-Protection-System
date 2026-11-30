package com.example.ui.screens.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.constants.AppConstants
import com.example.ui.components.VanRakshakBrandMark
import com.example.ui.theme.VanRakshakThemeExtras
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onboardingCompleted: Boolean,
    isAuthenticated: Boolean,
    onNavigateNext: (completed: Boolean, authenticated: Boolean) -> Unit
) {
    val scale = remember { Animatable(0.88f) }
    val alpha = remember { Animatable(0f) }
    val latestCompleted by rememberUpdatedState(onboardingCompleted)
    val latestAuthenticated by rememberUpdatedState(isAuthenticated)

    LaunchedEffect(Unit) {
        alpha.animateTo(1f, animationSpec = tween(durationMillis = 450))
        scale.animateTo(1f, animationSpec = tween(durationMillis = 450))
        delay(850)
        onNavigateNext(latestCompleted, latestAuthenticated)
    }

    val deepForest = VanRakshakThemeExtras.colors.deepForest
    val secondaryGreen = VanRakshakThemeExtras.colors.secondaryGreen

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(deepForest)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp)
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .scale(scale.value)
                .alpha(alpha.value)
        ) {
            Surface(
                color = Color.White.copy(alpha = 0.12f),
                shape = MaterialTheme.shapes.extraLarge
            ) {
                Box(modifier = Modifier.padding(18.dp)) {
                    VanRakshakBrandMark(
                        size = 72.dp,
                        shieldColor = secondaryGreen,
                        leafColor = Color(0xFFA7F3D0),
                        accentColor = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = AppConstants.APP_NAME,
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = AppConstants.APP_TAGLINE,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(28.dp))

            LinearProgressIndicator(
                modifier = Modifier.size(width = 140.dp, height = 3.dp),
                color = Color(0xFFA7F3D0),
                trackColor = Color.White.copy(alpha = 0.18f)
            )
        }

        Text(
            text = "Phase 2 Prototype • Demo Authentication",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.65f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
        )
    }
}
