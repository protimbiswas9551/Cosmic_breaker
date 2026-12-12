package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameMode
import com.example.game.GamePhase
import com.example.game.GameWorldState
import com.example.game.PowerUpKind
import com.example.ui.canvas.drawAsteroid
import com.example.ui.canvas.drawBoss
import com.example.ui.canvas.drawBossWarnings
import com.example.ui.canvas.drawCollectible
import com.example.ui.canvas.drawCosmicBackground
import com.example.ui.canvas.drawEnemyProjectile
import com.example.ui.canvas.drawFxParticlesAndTexts
import com.example.ui.canvas.drawLaserBolt
import com.example.ui.canvas.drawPowerUpItem
import com.example.ui.canvas.drawSpaceship
import com.example.ui.canvas.drawWeaponUpgradeItem
import com.example.ui.components.BossHealthBarOverlay
import com.example.ui.components.ComboMultiplierBadge
import com.example.ui.components.HudLifeShipIcon
import com.example.ui.components.NeonArcadeButton
import com.example.ui.components.PowerUpTimerPill
import com.example.ui.components.WeaponTimerPill
import com.example.ui.theme.CosmicIndigo
import com.example.ui.theme.CosmicPurple
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ExplosionOrange
import com.example.ui.theme.MagnetMagenta
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SpaceVoidBlack
import com.example.ui.theme.StarGold
import com.example.ui.theme.StarGoldBright
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningRed
import java.util.Locale
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GameplayScreen(
    world: GameWorldState,
    bestScore: Int,
    autoShootEnabled: Boolean,
    screenShakeEnabled: Boolean = true,
    onViewportChanged: (Float, Float) -> Unit,
    onShipDragDeltaPx: (Float, Float) -> Unit,
    onShootHeld: (Boolean) -> Unit,
    onShootTap: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onNextCampaignLevel: () -> Unit = {},
    onOpenCampaignMap: () -> Unit = {},
    onMainMenu: () -> Unit
) {
    var canvasWidthPx by remember { mutableFloatStateOf(1f) }
    var isShootPressed by remember { mutableStateOf(false) }

    BackHandler {
        when (world.phase) {
            GamePhase.PLAYING -> onPause()
            GamePhase.PAUSED -> onResume()
            GamePhase.VICTORY -> if (world.gameMode == GameMode.CAMPAIGN) onOpenCampaignMap() else onMainMenu()
            GamePhase.GAME_OVER, GamePhase.IDLE -> onMainMenu()
        }
    }

    val displayedBest = maxOf(bestScore, world.score)

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed interactive gameplay canvas
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("gameplay_canvas")
                .onSizeChanged { size ->
                    canvasWidthPx = size.width.toFloat().coerceAtLeast(1f)
                    onViewportChanged(size.width.toFloat(), size.height.toFloat())
                }
                .pointerInput(world.phase) {
                    if (world.phase == GamePhase.PLAYING) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            onShipDragDeltaPx(dragAmount, canvasWidthPx)
                        }
                    }
                }
        ) {
            val shakeOffset = if (screenShakeEnabled && world.screenShakeSec > 0f && world.phase == GamePhase.PLAYING) {
                val mag = world.screenShakeIntensity.coerceIn(0.15f, 1.2f) * 20f *
                    (world.screenShakeSec / 0.28f).coerceIn(0.35f, 1.0f)
                Offset(
                    x = sin(world.totalTimeSec * 96f) * mag,
                    y = sin(world.totalTimeSec * 77f + 1.3f) * mag
                )
            } else {
                Offset.Zero
            }

            drawCosmicBackground(world)

            drawContext.canvas.save()
            drawContext.canvas.translate(shakeOffset.x, shakeOffset.y)

            drawBossWarnings(world.bossWarnings, world.totalTimeSec)

            for (ep in world.enemyProjectiles) {
                drawEnemyProjectile(ep, world.totalTimeSec)
            }
            for (laser in world.lasers) {
                drawLaserBolt(laser)
            }
            for (collectible in world.collectibles) {
                drawCollectible(collectible)
            }
            for (powerUp in world.powerUps) {
                drawPowerUpItem(powerUp)
            }
            for (weapon in world.weaponUpgrades) {
                drawWeaponUpgradeItem(weapon)
            }
            for (asteroid in world.asteroids) {
                drawAsteroid(asteroid)
            }
            world.activeBoss?.let { boss ->
                drawBoss(boss, world.totalTimeSec)
            }
            if (!world.shipDestroyed) {
                val shipScalePx = (size.width * 0.056f).coerceIn(30f, 68f)
                drawSpaceship(
                    cx = world.shipX * size.width,
                    cy = world.shipY * size.height,
                    shipScalePx = shipScalePx,
                    bankAngleDeg = world.shipBankAngleDeg,
                    timeSec = world.totalTimeSec,
                    shipId = world.selectedShip.id,
                    skin = world.selectedSkin,
                    trail = world.selectedTrail,
                    shieldRemainingSec = world.activePowerUps.shieldRemainingSec,
                    magnetRemainingSec = world.activePowerUps.magnetRemainingSec,
                    doubleScoreRemainingSec = world.activePowerUps.doubleScoreRemainingSec,
                    invulnerableSec = world.invulnerableSec
                )
            }
            drawFxParticlesAndTexts(world.particles, world.floatingTexts)

            drawContext.canvas.restore()
        }

        // Screen flash overlay for boss defeats & heavy impacts
        if (world.screenFlashAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = world.screenFlashAlpha.coerceIn(0f, 0.55f)))
            )
        }

        // Top HUD + Boss Health Bar + Combo Meter
        if (world.phase == GamePhase.PLAYING || world.phase == GamePhase.PAUSED) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    // Upper Left: Current Score, Survival Time, Coins
                    val levelHeader = if (world.gameMode == GameMode.CAMPAIGN && world.activeCampaignLevel != null) {
                        "LV.${world.activeCampaignLevel.levelNumber} • ${world.activeCampaignLevel.name.uppercase()}"
                    } else {
                        "${stringResource(R.string.hud_score_label)} • SEC ${world.campaignLevel}"
                    }
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(DeepNavy.copy(alpha = 0.65f))
                            .border(1.dp, NeonCyan.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = levelHeader,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = NeonCyan
                        )
                        Text(
                            text = world.score.toString(),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 20.sp,
                                shadow = Shadow(NeonCyan.copy(alpha = 0.45f), blurRadius = 10f)
                            ),
                            color = TextPrimary,
                            modifier = Modifier.testTag("hud_score_text")
                        )
                        val campaignSpec = world.activeCampaignLevel
                        val subline = if (world.gameMode == GameMode.CAMPAIGN && campaignSpec != null && campaignSpec.bossKind == null) {
                            val secLeft = (campaignSpec.targetSurvivalSec - world.survivalTimeSec).coerceAtLeast(0f).toInt()
                            "${secLeft}s LEFT • ${world.score}/${campaignSpec.targetScore} • +${world.coinsEarnedThisRun}C"
                        } else {
                            "${formatSurvivalTime(world.survivalTimeSec)}  •  +${world.coinsEarnedThisRun}C"
                        }
                        Text(
                            text = subline,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = StarGold
                        )
                    }

                    // Upper Center: Dynamic Spaceship Life Icons
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(DeepNavy.copy(alpha = 0.65f))
                            .border(1.dp, ElectricBlue.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(world.maxLives) { idx ->
                            HudLifeShipIcon(active = idx < world.lives)
                        }
                    }

                    // Upper Right: Best Score + Pause Button
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(DeepNavy.copy(alpha = 0.65f))
                                .border(1.dp, StarGold.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.hud_best_label),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = StarGold
                            )
                            Text(
                                text = displayedBest.toString(),
                                style = MaterialTheme.typography.titleLarge.copy(fontSize = 17.sp),
                                color = TextPrimary
                            )
                        }

                        IconButton(
                            onClick = onPause,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pause_button")
                                .clip(RoundedCornerShape(12.dp))
                                .background(NebulaSurface.copy(alpha = 0.80f))
                                .border(1.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Pause,
                                contentDescription = stringResource(R.string.hud_pause_desc),
                                tint = NeonCyan
                            )
                        }
                    }
                }

                // Active Boss Health Bar Overlay
                world.activeBoss?.let { boss ->
                    Spacer(modifier = Modifier.height(8.dp))
                    BossHealthBarOverlay(
                        boss = boss,
                        campaignLevel = world.campaignLevel,
                        modifier = Modifier.widthIn(max = 540.dp)
                    )
                }

                // Live Combo Multiplier & Tier Announcement
                if (world.comboCount > 0 || world.comboAnnouncementText != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    ComboMultiplierBadge(
                        comboCount = world.comboCount,
                        comboMultiplier = world.comboMultiplier,
                        comboTimerSec = world.comboTimerSec,
                        announcementText = world.comboAnnouncementText
                    )
                }

                // Boss Warning / Level Banner
                val announce = world.bossAnnouncementText
                if (announce != null && world.bossAnnouncementSec > 0f) {
                    Spacer(modifier = Modifier.height(8.dp))
                    val isWarning = announce.startsWith("WARNING") || announce.startsWith("FINAL BOSS")
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DeepNavy.copy(alpha = 0.88f),
                        border = BorderStroke(1.5.dp, if (isWarning) WarningRed else StarGold)
                    ) {
                        Text(
                            text = announce,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isWarning) WarningRed else StarGold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                // Active Power-Up & Temporary Weapon Duration Pills
                val active = world.activePowerUps
                if (active.isShieldActive || active.isMagnetActive ||
                    active.isDoubleScoreActive || active.isTemporaryWeaponActive
                ) {
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (active.isShieldActive) {
                            PowerUpTimerPill(
                                kind = PowerUpKind.SHIELD,
                                remainingSec = active.shieldRemainingSec
                            )
                        }
                        if (active.isMagnetActive) {
                            PowerUpTimerPill(
                                kind = PowerUpKind.MAGNET,
                                remainingSec = active.magnetRemainingSec
                            )
                        }
                        if (active.isDoubleScoreActive) {
                            PowerUpTimerPill(
                                kind = PowerUpKind.DOUBLE_SCORE,
                                remainingSec = active.doubleScoreRemainingSec
                            )
                        }
                        val tempWep = active.temporaryWeapon
                        if (tempWep != null && active.temporaryWeaponRemainingSec > 0f) {
                            WeaponTimerPill(
                                weaponType = tempWep,
                                level = world.activeWeaponLevel,
                                remainingSec = active.temporaryWeaponRemainingSec
                            )
                        }
                    }
                }
            }

            // Bottom Weapon Badge (left) & Dedicated SHOOT button (right)
            if (world.phase == GamePhase.PLAYING) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(start = 16.dp, end = 18.dp, bottom = 26.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .testTag("hud_weapon_badge"),
                        shape = RoundedCornerShape(12.dp),
                        color = DeepNavy.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "${world.activeWeaponType.displayName} LV.${world.activeWeaponLevel}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = NeonCyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(76.dp)
                            .testTag("shoot_button")
                            .shadow(
                                elevation = if (isShootPressed) 18.dp else 10.dp,
                                shape = CircleShape,
                                ambientColor = NeonCyan,
                                spotColor = ElectricBlue
                            )
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = if (isShootPressed || autoShootEnabled) {
                                        listOf(NeonCyan.copy(alpha = 0.55f), ElectricBlue.copy(alpha = 0.78f))
                                    } else {
                                        listOf(ElectricBlue.copy(alpha = 0.42f), DeepNavy.copy(alpha = 0.88f))
                                    }
                                )
                            )
                            .border(
                                width = 2.dp,
                                brush = Brush.linearGradient(listOf(NeonCyan, ElectricBlue)),
                                shape = CircleShape
                            )
                            .clickable(onClick = onShootTap)
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onPress = {
                                        isShootPressed = true
                                        onShootHeld(true)
                                        try {
                                            tryAwaitRelease()
                                        } finally {
                                            isShootPressed = false
                                            onShootHeld(false)
                                        }
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = stringResource(R.string.hud_shoot_button),
                                tint = NeonCyan,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = if (autoShootEnabled) "AUTO" else stringResource(R.string.hud_shoot_button),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }

        // Pause Menu Overlay
        AnimatedVisibility(
            visible = world.phase == GamePhase.PAUSED,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SpaceVoidBlack.copy(alpha = 0.78f))
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 380.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = DeepNavy.copy(alpha = 0.95f),
                    border = BorderStroke(
                        1.5.dp,
                        Brush.linearGradient(listOf(NeonCyan, ElectricBlue, CosmicPurple))
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.pause_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = NeonCyan,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        NeonArcadeButton(
                            text = stringResource(R.string.pause_resume),
                            onClick = onResume,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "resume_button",
                            icon = Icons.Default.PlayArrow,
                            isPrimary = true
                        )
                        NeonArcadeButton(
                            text = stringResource(R.string.pause_restart),
                            onClick = onRestart,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "restart_button",
                            icon = Icons.Default.Refresh
                        )
                        if (world.gameMode == GameMode.CAMPAIGN) {
                            NeonArcadeButton(
                                text = stringResource(R.string.victory_galaxy_map),
                                onClick = onOpenCampaignMap,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "pause_galaxy_map_button",
                                icon = Icons.Default.Explore
                            )
                        }
                        NeonArcadeButton(
                            text = stringResource(R.string.pause_main_menu),
                            onClick = onMainMenu,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "pause_main_menu_button",
                            icon = Icons.Default.Home
                        )
                    }
                }
            }
        }

        // Campaign Victory Overlay (with special Final Boss celebration on Level 10)
        AnimatedVisibility(
            visible = world.phase == GamePhase.VICTORY,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut()
        ) {
            val isFinalVictory = world.activeCampaignLevel?.levelNumber == 10
            val pulseTransition = rememberInfiniteTransition(label = "victoryPulse")
            val starPulse by pulseTransition.animateFloat(
                initialValue = 0.95f,
                targetValue = 1.08f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "victoryStarScale"
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SpaceVoidBlack.copy(alpha = 0.74f))
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 410.dp)
                        .testTag("campaign_victory_overlay"),
                    shape = RoundedCornerShape(24.dp),
                    color = DeepNavy.copy(alpha = 0.94f),
                    border = BorderStroke(
                        2.dp,
                        Brush.linearGradient(
                            if (isFinalVictory) listOf(StarGoldBright, MagnetMagenta, NeonCyan)
                            else listOf(NeonCyan, StarGold, ElectricBlue)
                        )
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isFinalVictory) {
                                stringResource(R.string.victory_final_title)
                            } else {
                                stringResource(R.string.victory_title)
                            },
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                shadow = Shadow(StarGold.copy(alpha = 0.65f), blurRadius = 18f)
                            ),
                            color = if (isFinalVictory) StarGoldBright else NeonCyan,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isFinalVictory) {
                                stringResource(R.string.victory_final_subtitle)
                            } else {
                                val lv = world.activeCampaignLevel
                                "LEVEL ${lv?.levelNumber ?: world.campaignLevel}: ${lv?.name?.uppercase() ?: ""}"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isFinalVictory) MagnetMagenta else StarGold,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // 3-Star Rating Display
                        Row(
                            modifier = Modifier.scale(if (isFinalVictory) starPulse else 1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (s in 1..3) {
                                val earned = s <= world.campaignVictoryStars
                                Icon(
                                    imageVector = if (earned) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = null,
                                    tint = if (earned) StarGoldBright else TextSecondary.copy(alpha = 0.4f),
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(CosmicIndigo.copy(alpha = 0.58f))
                                .border(1.dp, StarGold.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatRow(
                                label = stringResource(R.string.game_over_final_score),
                                value = world.score.toString(),
                                highlight = NeonCyan
                            )
                            StatRow(
                                label = if (world.campaignVictoryFirstClear) "FIRST CLEAR BONUS" else "REPLAY BONUS",
                                value = "+${world.campaignVictoryRewardCoins} C",
                                highlight = StarGoldBright
                            )
                            StatRow(
                                label = "TOTAL COINS EARNED",
                                value = "+${world.coinsEarnedThisRun + world.campaignVictoryRewardCoins} C",
                                highlight = StarGold
                            )
                            StatRow(
                                label = "PEAK COMBO",
                                value = "${world.maxComboThisRun}X",
                                highlight = MagnetMagenta
                            )
                            StatRow(
                                label = "HULL DAMAGE TAKEN",
                                value = world.damageTakenThisRun.toString(),
                                highlight = if (world.damageTakenThisRun == 0) NeonCyan else TextPrimary
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        if (!isFinalVictory) {
                            NeonArcadeButton(
                                text = stringResource(R.string.victory_next_level),
                                onClick = onNextCampaignLevel,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "victory_next_level_button",
                                icon = Icons.Default.PlayArrow,
                                isPrimary = true
                            )
                        } else {
                            NeonArcadeButton(
                                text = stringResource(R.string.victory_replay),
                                onClick = onRestart,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "victory_replay_button",
                                icon = Icons.Default.Refresh,
                                isPrimary = true
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        NeonArcadeButton(
                            text = stringResource(R.string.victory_galaxy_map),
                            onClick = onOpenCampaignMap,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "victory_galaxy_map_button",
                            icon = Icons.Default.Explore
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        NeonArcadeButton(
                            text = stringResource(R.string.game_over_main_menu),
                            onClick = onMainMenu,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "victory_main_menu_button",
                            icon = Icons.Default.Home
                        )
                    }
                }
            }
        }

        // Game Over Overlay
        AnimatedVisibility(
            visible = world.phase == GamePhase.GAME_OVER,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SpaceVoidBlack.copy(alpha = 0.68f))
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 400.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = DeepNavy.copy(alpha = 0.92f),
                    border = BorderStroke(
                        1.5.dp,
                        Brush.linearGradient(listOf(ExplosionOrange, WarningRed, CosmicPurple))
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.game_over_title),
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                shadow = Shadow(WarningRed.copy(alpha = 0.6f), blurRadius = 16f)
                            ),
                            color = WarningRed,
                            textAlign = TextAlign.Center
                        )

                        if (world.isNewHighScore) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = StarGold.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, StarGold)
                            ) {
                                Text(
                                    text = stringResource(R.string.game_over_new_high_score),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = StarGold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(CosmicIndigo.copy(alpha = 0.55f))
                                .border(1.dp, ElectricBlue.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatRow(
                                label = stringResource(R.string.game_over_final_score),
                                value = world.score.toString(),
                                highlight = NeonCyan
                            )
                            StatRow(
                                label = stringResource(R.string.game_over_highest_score),
                                value = displayedBest.toString(),
                                highlight = StarGold
                            )
                            StatRow(
                                label = stringResource(R.string.game_over_stars_collected),
                                value = world.starsCollected.toString(),
                                highlight = StarGold
                            )
                            StatRow(
                                label = stringResource(R.string.game_over_coins_earned),
                                value = "+${world.coinsEarnedThisRun}",
                                highlight = StarGold
                            )
                            StatRow(
                                label = stringResource(R.string.game_over_bosses_defeated),
                                value = world.bossesDefeatedThisRun.toString(),
                                highlight = ExplosionOrange
                            )
                            StatRow(
                                label = "PEAK COMBO",
                                value = "${world.maxComboThisRun}X",
                                highlight = MagnetMagenta
                            )
                            StatRow(
                                label = stringResource(R.string.game_over_survival_time),
                                value = formatSurvivalTime(world.survivalTimeSec),
                                highlight = TextPrimary
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        NeonArcadeButton(
                            text = stringResource(R.string.game_over_play_again),
                            onClick = onRestart,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "play_again_button",
                            icon = Icons.Default.Refresh,
                            isPrimary = true
                        )
                        if (world.gameMode == GameMode.CAMPAIGN) {
                            Spacer(modifier = Modifier.height(10.dp))
                            NeonArcadeButton(
                                text = stringResource(R.string.victory_galaxy_map),
                                onClick = onOpenCampaignMap,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "game_over_galaxy_map_button",
                                icon = Icons.Default.Explore
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        NeonArcadeButton(
                            text = stringResource(R.string.game_over_main_menu),
                            onClick = onMainMenu,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "game_over_main_menu_button",
                            icon = Icons.Default.Home
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatRow(
    label: String,
    value: String,
    highlight: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = highlight
        )
    }
}

fun formatSurvivalTime(seconds: Float): String {
    val totalSec = seconds.toInt().coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
