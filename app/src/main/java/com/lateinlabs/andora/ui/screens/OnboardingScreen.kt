package com.lateinlabs.andora.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lateinlabs.andora.ui.components.M3EMotion
import com.lateinlabs.andora.ui.components.expressivePressScale
import com.lateinlabs.andora.ui.theme.AsymmetricHeroShape
import com.lateinlabs.andora.ui.theme.ExpressiveEmerald
import com.lateinlabs.andora.ui.theme.ExpressivePillShape

private data class OnboardingPage(
    val icon: ImageVector,
    val title: String,
    val body: String,
    val accent: Color
)

@Composable
fun OnboardingScreen(
    onRequestPermissions: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    var step by remember { mutableIntStateOf(0) }
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    val pages = remember(primary, secondary) {
        listOf(
            OnboardingPage(
                icon = Icons.Rounded.Radar,
                title = "Willkommen bei Andora",
                body = "Entdecke Geräte im WLAN, analysiere Signalstärke & Kanäle, prüfe offene Ports und überwache deine wichtigsten Hosts.",
                accent = primary
            ),
            OnboardingPage(
                icon = Icons.Rounded.LocationOn,
                title = "Berechtigungen für WLAN-Details",
                body = "Android benötigt Standort- bzw. Nearby-Wi-Fi-Rechte, um SSID, BSSID und die Kanalbelegung auszulesen. Es werden keine Bewegungsdaten gespeichert.",
                accent = secondary
            ),
            OnboardingPage(
                icon = Icons.Rounded.CheckCircle,
                title = "Alles startklar",
                body = "Du kannst jetzt direkt dein lokales Netzwerk scannen. Updates lädst du optional über deinen GitHub-Token in den Einstellungen.",
                accent = ExpressiveEmerald
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            if (step < pages.lastIndex) {
                TextButton(
                    onClick = onFinish,
                    shape = ExpressivePillShape,
                    modifier = Modifier.testTag("onboarding_skip_button")
                ) {
                    Text("Überspringen")
                }
            } else {
                Spacer(Modifier.height(48.dp))
            }
        }

        AnimatedContent(
            targetState = step,
            transitionSpec = { M3EMotion.fadeForwards(targetState > initialState) },
            label = "onboarding_page"
        ) { currentStep ->
            val page = pages[currentStep]
            val iconCircleBg = page.accent.copy(alpha = 0.14f).compositeOver(MaterialTheme.colorScheme.surfaceContainerLow)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = AsymmetricHeroShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 2.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(30.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(iconCircleBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            page.icon,
                            contentDescription = null,
                            tint = page.accent,
                            modifier = Modifier.size(42.dp)
                        )
                    }
                    Text(
                        text = page.title,
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = page.body,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (currentStep == 1) {
                        val permInteraction = remember { MutableInteractionSource() }
                        FilledTonalButton(
                            onClick = onRequestPermissions,
                            interactionSource = permInteraction,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .expressivePressScale(permInteraction)
                                .testTag("onboarding_permissions_button"),
                            shape = ExpressivePillShape
                        ) {
                            Text("Berechtigungen erteilen", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(pages.size) { idx ->
                    val width by animateDpAsState(
                        targetValue = if (idx == step) 32.dp else 10.dp,
                        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
                        label = "onboarding_dot_width"
                    )
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(
                                if (idx == step) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                    )
                }
            }
            val nextInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = {
                    if (step < pages.lastIndex) step++ else onFinish()
                },
                interactionSource = nextInteraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .expressivePressScale(nextInteraction)
                    .testTag("onboarding_next_button"),
                shape = ExpressivePillShape
            ) {
                Text(
                    text = when (step) {
                        0 -> "Los geht's"
                        1 -> "Weiter"
                        else -> "Andora starten"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
