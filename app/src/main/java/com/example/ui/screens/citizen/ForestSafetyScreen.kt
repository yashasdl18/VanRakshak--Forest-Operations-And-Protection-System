package com.example.ui.screens.citizen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.DemoDisclaimerBanner
import com.example.ui.theme.VanRakshakThemeExtras

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForestSafetyScreen(
    onBack: () -> Unit
) {
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Forest Safety Info") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("safety_info_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Navigate back"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("safety_info_screen"),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    DemoDisclaimerBanner(
                        title = "Community Forest Safety Guide (Demo)",
                        subtitle = "Educational safety guidance for citizens living near or visiting buffer zones."
                    )
                }

                item {
                    SafetyTipCard(
                        icon = Icons.Outlined.LocalFireDepartment,
                        title = "Fire Prevention & Smoke Sightings",
                        body = "Avoid open flames near dry boundary grasslands. If you observe smoke plumes, move to a safe clear zone and submit a report with clear landmark references."
                    )
                }

                item {
                    SafetyTipCard(
                        icon = Icons.Outlined.Pets,
                        title = "Wildlife Corridor Etiquette",
                        body = "Never approach or corner wildlife along river crossings. Travel in groups during dawn or dusk and keep livestock secured inside designated enclosures."
                    )
                }

                item {
                    SafetyTipCard(
                        icon = Icons.Outlined.Report,
                        title = "Responsible Community Reporting",
                        body = "Observe from a safe distance without confronting suspected offenders. Provide accurate descriptions in your citizen report so range teams can verify safely."
                    )
                }

                item {
                    SafetyTipCard(
                        icon = Icons.Outlined.Shield,
                        title = "Prototype Emergency Notice",
                        body = "This application is an academic demonstration. For real emergencies, contact local fire, police, or forest emergency numbers directly."
                    )
                }
            }
        }
    }
}

@Composable
private fun SafetyTipCard(
    icon: ImageVector,
    title: String,
    body: String
) {
    val extras = VanRakshakThemeExtras.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, extras.border)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.small
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(8.dp)
                        .size(20.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
