package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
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
import com.example.ui.theme.CosmicIndigo
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.NeonBorder
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SpaceVoidBlack
import com.example.ui.theme.StarGold
import com.example.ui.theme.StarGoldBright
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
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
            animation = tween(durationMillis = 3400, easing = FastOutSlowInEasing),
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
                .padding(horizontal = 22.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Telemetry Strip & Handcrafted Brand Emblem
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
                        text = if (highScore > 0) {
                            "${stringResource(R.string.hud_best_label)} $highScore  •  $campaignStars/30 ★"
                        } else {
                            "${world.selectedShip.name} READY"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    CoinBalanceBadge(coins = coins)
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Handcrafted geometric wing crest above wordmark
                Canvas(modifier = Modifier.size(width = 72.dp, height = 20.dp)) {
                    val w = size.width
                    val h = size.height
                    val crest = Path().apply {
                        moveTo(w * 0.5f, h * 0.05f)
                        lineTo(w * 0.96f, h * 0.72f)
                        lineTo(w * 0.68f, h * 0.95f)
                        lineTo(w * 0.5f, h * 0.54f)
                        lineTo(w * 0.32f, h * 0.95f)
                        lineTo(w * 0.04f, h * 0.72f)
                        close()
                    }
                    drawPath(
                        crest,
                        brush = Brush.verticalGradient(listOf(StarGoldBright, StarGold))
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.game_title),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 31.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 3.2.sp,
                        brush = Brush.verticalGradient(
                            colors = listOf(TextPrimary, StarGoldBright, StarGold)
                        ),
                        shadow = Shadow(
                            color = SpaceVoidBlack.copy(alpha = 0.85f),
                            offset = Offset(0f, 4f),
                            blurRadius = 10f
                        )
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.widthIn(max = 320.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        thickness = 1.dp,
                        color = NeonBorder
                    )
                    Text(
                        text = stringResource(R.string.game_tagline),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 1.6.sp
                        ),
                        color = NeonCyan.copy(alpha = 0.88f),
                        textAlign = TextAlign.Center
                    )
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        thickness = 1.dp,
                        color = NeonBorder
                    )
                }
            }

            // Centerpiece Illustrated Spaceship Floating Over Deep Space
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(156.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val shipScale = (size.minDimension * 0.27f).coerceIn(42f, 76f)
                        val offsetY = sin(hoverPhase) * 10f
                        val bank = sin(hoverPhase * 0.5f) * 5.5f
                        drawSpaceship(
                            cx = size.width * 0.5f,
                            cy = size.height * 0.46f + offsetY,
                            shipScalePx = shipScale,
                            bankAngleDeg = bank,
                            timeSec = world.totalTimeSec,
                            shipId = world.selectedShip.id,
                            skin = world.selectedSkin,
                            trail = world.selectedTrail
                        )
                    }
                }
                Text(
                    text = "${world.selectedShip.name}  •  ${world.equippedWeapon.displayName}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 1.1.sp
                    ),
                    color = TextSecondary.copy(alpha = 0.85f)
                )
            }

            // Structured Hierarchy Command Deck
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Prominent Primary PLAY CTA
                NeonArcadeButton(
                    text = stringResource(R.string.menu_play_now),
                    subtitle = "ENDLESS SURVIVAL",
                    onClick = onPlayNow,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "play_now_button",
                    icon = Icons.Default.PlayArrow,
                    isPrimary = true
                )

                // 2. Secondary Campaign Mode Option
                NeonArcadeButton(
                    text = "${stringResource(R.string.menu_campaign)}  •  $campaignStars / 30 ★",
                    onClick = onCampaign,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "campaign_button",
                    icon = Icons.Default.Explore
                )

                // 3. Dedicated Loadout Section (Spaceships + Weapons)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "LOADOUT",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 1.4.sp
                        ),
                        color = TextSecondary
                    )
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        thickness = 1.dp,
                        color = NeonBorder.copy(alpha = 0.7f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeonArcadeButton(
                        text = stringResource(R.string.menu_spaceships),
                        onClick = onSpaceships,
                        modifier = Modifier.weight(1f),
                        testTag = "spaceships_button",
                        icon = Icons.Default.RocketLaunch
                    )
                    NeonArcadeButton(
                        text = stringResource(R.string.menu_weapons),
                        onClick = onWeapons,
                        modifier = Modifier.weight(1f),
                        testTag = "weapons_button",
                        icon = Icons.Default.Bolt
                    )
                }

                // 4. Rewards & Daily Missions Bar
                Box(modifier = Modifier.fillMaxWidth()) {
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
                                .align(Alignment.CenterEnd)
                                .padding(end = 14.dp)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(StarGold)
                                .border(1.dp, DeepNavy, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = readyRewardsCount.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = SpaceVoidBlack
                            )
                        }
                    }
                }

                // 5. Compact Utility Navigation Strip
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = DeepNavy.copy(alpha = 0.76f),
                    border = BorderStroke(1.dp, NeonBorder.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MenuUtilityItem(
                            label = "GUIDE",
                            icon = Icons.AutoMirrored.Filled.HelpOutline,
                            testTag = "how_to_play_button",
                            onClick = onHowToPlay,
                            modifier = Modifier.weight(1f)
                        )
                        MenuUtilityItem(
                            label = "SETTINGS",
                            icon = Icons.Default.Settings,
                            testTag = "settings_button",
                            onClick = onSettings,
                            modifier = Modifier.weight(1f)
                        )
                        MenuUtilityItem(
                            label = "RECORDS",
                            icon = Icons.Default.EmojiEvents,
                            testTag = "high_score_button",
                            onClick = onHighScore,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuUtilityItem(
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = TextSecondary,
            modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = TextSecondary
        )
    }
}
