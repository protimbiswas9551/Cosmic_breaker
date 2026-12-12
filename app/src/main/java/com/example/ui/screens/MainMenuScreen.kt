package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NebulaPink
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StarGold
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningRed
import kotlin.math.sin

@Composable
fun MainMenuScreen(
    world: GameWorldState,
    highScore: Int,
    coins: Int,
    campaignStars: Int,
    readyRewardsCount: Int,
    onPlayNow: () -> Unit,
    onCampaign: () -> Unit,
    onSpaceships: () -> Unit,
    onWeapons: () -> Unit,
    onRewards: () -> Unit,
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
                .padding(horizontal = 24.dp, vertical = 12.dp),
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
                        text = if (highScore > 0) "${stringResource(R.string.hud_best_label)}: $highScore • ★ $campaignStars/30" else world.selectedShip.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    CoinBalanceBadge(coins = coins)
                }

                Spacer(modifier = Modifier.height(6.dp))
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
                Spacer(modifier = Modifier.height(4.dp))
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

            // Centerpiece animated selected spaceship with equipped skin & trail
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val shipScale = (size.minDimension * 0.25f).coerceIn(38f, 76f)
                    val offsetY = sin(hoverPhase) * 12f
                    val bank = sin(hoverPhase * 0.5f) * 6f
                    drawSpaceship(
                        cx = size.width * 0.5f,
                        cy = size.height * 0.48f + offsetY,
                        shipScalePx = shipScale,
                        bankAngleDeg = bank,
                        timeSec = world.totalTimeSec,
                        shipId = world.selectedShip.id,
                        skin = world.selectedSkin,
                        trail = world.selectedTrail
                    )
                }
            }

            // Menu Action Buttons
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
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
                    text = "${stringResource(R.string.menu_campaign)} ($campaignStars/30 ★)",
                    onClick = onCampaign,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "campaign_button",
                    icon = Icons.Default.Explore
                )
                NeonArcadeButton(
                    text = stringResource(R.string.menu_spaceships),
                    onClick = onSpaceships,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "spaceships_button",
                    icon = Icons.Default.RocketLaunch
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeonArcadeButton(
                        text = stringResource(R.string.menu_weapons),
                        onClick = onWeapons,
                        modifier = Modifier.weight(1f),
                        testTag = "weapons_button",
                        icon = Icons.Default.Bolt
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        NeonArcadeButton(
                            text = stringResource(R.string.menu_rewards),
                            onClick = onRewards,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "rewards_button",
                            icon = Icons.Default.CardGiftcard
                        )
                        if (readyRewardsCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 4.dp, end = 6.dp)
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(StarGold)
                                    .border(1.dp, DeepNavy, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = readyRewardsCount.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = DeepNavy
                                )
                            }
                        }
                    }
                }
                NeonArcadeButton(
                    text = stringResource(R.string.menu_how_to_play),
                    onClick = onHowToPlay,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "how_to_play_button",
                    icon = Icons.AutoMirrored.Filled.HelpOutline
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeonArcadeButton(
                        text = stringResource(R.string.menu_settings),
                        onClick = onSettings,
                        modifier = Modifier.weight(1f),
                        testTag = "settings_button",
                        icon = Icons.Default.Settings
                    )
                    NeonArcadeButton(
                        text = stringResource(R.string.menu_high_score),
                        onClick = onHighScore,
                        modifier = Modifier.weight(1f),
                        testTag = "high_score_button",
                        icon = Icons.Default.EmojiEvents
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
            }
        }
    }
}
