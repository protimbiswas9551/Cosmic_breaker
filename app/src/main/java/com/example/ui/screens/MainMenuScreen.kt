package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameWorldState
import com.example.ui.canvas.drawCosmicBackground
import com.example.ui.canvas.drawSpaceship
import com.example.ui.components.CoinBalanceBadge
import com.example.ui.components.NeonArcadeButton
import com.example.ui.theme.CosmicPurple
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NebulaPink
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextSecondary
import kotlin.math.sin

@Composable
fun MainMenuScreen(
    world: GameWorldState,
    highScore: Int,
    coins: Int,
    onPlayNow: () -> Unit,
    onSpaceships: () -> Unit,
    onHowToPlay: () -> Unit,
    onSettings: () -> Unit,
    onHighScore: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "menuHero")
    val hoverPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hoverPhase"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCosmicBackground(world)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (highScore > 0) "${stringResource(R.string.hud_best_label)}: $highScore" else world.selectedShip.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    CoinBalanceBadge(coins = coins)
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.game_title),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 35.sp,
                        fontWeight = FontWeight.ExtraBold,
                        brush = Brush.linearGradient(
                            colors = listOf(NeonCyan, ElectricBlue, CosmicPurple, NebulaPink)
                        ),
                        shadow = Shadow(
                            color = NeonCyan.copy(alpha = 0.55f),
                            offset = Offset(0f, 0f),
                            blurRadius = 22f
                        )
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.game_tagline),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 11.sp,
                        letterSpacing = 2.4.sp
                    ),
                    color = NeonCyan.copy(alpha = 0.90f),
                    textAlign = TextAlign.Center
                )
            }

            // Centerpiece animated selected spaceship
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(165.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val shipScale = (size.minDimension * 0.25f).coerceIn(40f, 82f)
                    val offsetY = sin(hoverPhase) * 12f
                    val bank = sin(hoverPhase * 0.5f) * 6f
                    drawSpaceship(
                        cx = size.width * 0.5f,
                        cy = size.height * 0.48f + offsetY,
                        shipScalePx = shipScale,
                        bankAngleDeg = bank,
                        timeSec = world.totalTimeSec,
                        shipId = world.selectedShip.id
                    )
                }
            }

            // Menu Action Buttons
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 400.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NeonArcadeButton(
                    text = stringResource(R.string.menu_play_now),
                    onClick = onPlayNow,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "play_now_button",
                    icon = Icons.Default.PlayArrow,
                    isPrimary = true
                )
                NeonArcadeButton(
                    text = stringResource(R.string.menu_spaceships),
                    onClick = onSpaceships,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "spaceships_button",
                    icon = Icons.Default.RocketLaunch
                )
                NeonArcadeButton(
                    text = stringResource(R.string.menu_how_to_play),
                    onClick = onHowToPlay,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "how_to_play_button",
                    icon = Icons.AutoMirrored.Filled.HelpOutline
                )
                NeonArcadeButton(
                    text = stringResource(R.string.menu_settings),
                    onClick = onSettings,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "settings_button",
                    icon = Icons.Default.Settings
                )
                NeonArcadeButton(
                    text = stringResource(R.string.menu_high_score),
                    onClick = onHighScore,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "high_score_button",
                    icon = Icons.Default.EmojiEvents
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}
