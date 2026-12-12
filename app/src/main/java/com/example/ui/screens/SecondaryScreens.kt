package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CosmicRecords
import com.example.game.Asteroid
import com.example.game.AsteroidKind
import com.example.game.BossEntity
import com.example.game.BossKind
import com.example.game.Collectible
import com.example.game.CollectibleKind
import com.example.game.GameWorldState
import com.example.game.PowerUpItem
import com.example.game.PowerUpKind
import com.example.game.WeaponType
import com.example.game.WeaponUpgradeItem
import com.example.ui.canvas.drawAsteroid
import com.example.ui.canvas.drawBoss
import com.example.ui.canvas.drawCollectible
import com.example.ui.canvas.drawCosmicBackground
import com.example.ui.canvas.drawPowerUpItem
import com.example.ui.canvas.drawSpaceship
import com.example.ui.canvas.drawWeaponUpgradeItem
import com.example.ui.components.CoinBalanceBadge
import com.example.ui.components.CosmicTopBar
import com.example.ui.components.HudLifeShipIcon
import com.example.ui.components.NeonArcadeButton
import com.example.ui.theme.CosmicIndigo
import com.example.ui.theme.CosmicPurple
import com.example.ui.theme.CrystalBlue
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ExplosionOrange
import com.example.ui.theme.MagnetMagenta
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ShieldCyan
import com.example.ui.theme.StarGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningRed

@Composable
fun HowToPlayScreen(
    world: GameWorldState,
    onBack: () -> Unit,
    onPlayNow: () -> Unit
) {
    BackHandler(onBack = onBack)

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCosmicBackground(world)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CosmicTopBar(
                title = stringResource(R.string.how_to_play_title),
                onBack = onBack,
                modifier = Modifier.widthIn(max = 600.dp)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TutorialCard(
                    title = "FLIGHT & LASER CONTROLS",
                    description = "Drag left and right to steer. Tap or hold SHOOT on the right—or enable Auto-Shoot in Settings—to fire your equipped weapon.",
                    accent = NeonCyan
                ) {
                    Canvas(modifier = Modifier.size(64.dp)) {
                        drawSpaceship(
                            cx = size.width * 0.5f,
                            cy = size.height * 0.45f,
                            shipScalePx = size.minDimension * 0.34f,
                            bankAngleDeg = -8f,
                            timeSec = world.totalTimeSec,
                            shipId = world.selectedShip.id,
                            skin = world.selectedSkin,
                            trail = world.selectedTrail
                        )
                    }
                }

                TutorialCard(
                    title = "10-LEVEL GALAXY CAMPAIGN",
                    description = "Conquer 4 space stages from The Outer Rim to Cosmic Overlord. Earn 1–3 stars per level based on score and hull integrity!",
                    accent = CrystalBlue
                ) {
                    Icon(
                        imageVector = Icons.Default.Explore,
                        contentDescription = null,
                        tint = CrystalBlue,
                        modifier = Modifier.size(36.dp)
                    )
                }

                TutorialCard(
                    title = "COMBO MULTIPLIERS (UP TO 10X)",
                    description = "Destroy asteroids rapidly within 3.2s to build 2X, 3X, 5X, and 10X combo multipliers for huge scores and bonus coins. Taking damage resets your combo!",
                    accent = MagnetMagenta
                ) {
                    Icon(
                        imageVector = Icons.Default.Whatshot,
                        contentDescription = null,
                        tint = MagnetMagenta,
                        modifier = Modifier.size(36.dp)
                    )
                }

                TutorialCard(
                    title = "SECTOR BOSS BATTLES",
                    description = "Every sector culminates in a multi-phase alien warship boss! Watch for red beam & missile warning locks, dodge, and strike its core.",
                    accent = WarningRed
                ) {
                    Canvas(modifier = Modifier.size(64.dp)) {
                        drawBoss(
                            BossEntity(
                                id = 1L,
                                kind = BossKind.IRON_DREADNOUGHT,
                                x = 0.5f,
                                y = 0.5f,
                                targetY = 0.5f,
                                vx = 0f,
                                radiusW = 0.34f,
                                hp = 40f,
                                maxHp = 46f,
                                phase = 1,
                                attackTimerSec = 1f,
                                attackPatternIndex = 0,
                                hitFlashSec = 0f,
                                ageSec = world.totalTimeSec
                            ),
                            timeSec = world.totalTimeSec
                        )
                    }
                }

                TutorialCard(
                    title = "6 UPGRADABLE WEAPONS",
                    description = "Unlock & upgrade Basic, Double, Triple, Spread Shot, Plasma Cannon & Homing Missiles (Lv.1–Lv.3) in the Armory or grab in-flight pods.",
                    accent = CrystalBlue
                ) {
                    Canvas(modifier = Modifier.size(64.dp)) {
                        drawWeaponUpgradeItem(
                            WeaponUpgradeItem(
                                id = 10, x = 0.5f, y = 0.5f, vy = 0f,
                                radiusW = 0.34f, weaponType = WeaponType.SPREAD_SHOT,
                                pulsePhase = world.totalTimeSec * 4f
                            )
                        )
                    }
                }

                TutorialCard(
                    title = "SHATTER ASTEROIDS",
                    description = "Small rocks break quickly while large boulders take sustained fire. Destroyed asteroids award points & Cosmic Coin drops.",
                    accent = ExplosionOrange
                ) {
                    Canvas(modifier = Modifier.size(64.dp)) {
                        drawAsteroid(
                            Asteroid(
                                id = 1,
                                x = 0.5f,
                                y = 0.54f,
                                vx = 0f,
                                vy = 0f,
                                radiusW = 0.34f,
                                rotationRad = world.totalTimeSec * 0.7f,
                                rotationSpeed = 0f,
                                kind = AsteroidKind.MAGMA_CRACKED,
                                vertexScales = listOf(0.95f, 1.05f, 0.85f, 1.0f, 0.9f, 1.08f, 0.82f, 0.96f),
                                craterOffsets = listOf(Pair(-0.25f, -0.2f), Pair(0.25f, 0.2f)),
                                swayAmplitude = 0f,
                                swayFrequency = 0f,
                                hp = 2.2f,
                                maxHp = 4.0f
                            )
                        )
                    }
                }

                TutorialCard(
                    title = "STARS, CRYSTALS & COINS",
                    description = "Collect stars (+10), crystals (+50), and Cosmic Coins. Claim rotating Daily Missions & 9 Achievements in the Rewards Center!",
                    accent = StarGold
                ) {
                    Canvas(modifier = Modifier.size(64.dp)) {
                        drawCollectible(
                            Collectible(
                                id = 1, x = 0.30f, y = 0.36f, vx = 0f, vy = 0f,
                                radiusW = 0.20f, rotationRad = world.totalTimeSec * 1.4f,
                                kind = CollectibleKind.GOLDEN_STAR, pulsePhase = world.totalTimeSec * 4f
                            )
                        )
                        drawCollectible(
                            Collectible(
                                id = 2, x = 0.72f, y = 0.40f, vx = 0f, vy = 0f,
                                radiusW = 0.19f, rotationRad = -world.totalTimeSec * 1.2f,
                                kind = CollectibleKind.BLUE_CRYSTAL, pulsePhase = world.totalTimeSec * 4f
                            )
                        )
                        drawCollectible(
                            Collectible(
                                id = 3, x = 0.52f, y = 0.74f, vx = 0f, vy = 0f,
                                radiusW = 0.19f, rotationRad = 0f,
                                kind = CollectibleKind.COSMIC_COIN, pulsePhase = world.totalTimeSec * 4f
                            )
                        )
                    }
                }

                TutorialCard(
                    title = "SHIELD, MAGNET & 2X SCORE",
                    description = "Shield (5s) blocks hits, Magnet (8s) pulls stars & coins, and 2X Score (10s) doubles points earned.",
                    accent = ShieldCyan
                ) {
                    Canvas(modifier = Modifier.size(64.dp)) {
                        drawPowerUpItem(
                            PowerUpItem(
                                id = 1, x = 0.32f, y = 0.5f, vy = 0f,
                                radiusW = 0.22f, kind = PowerUpKind.SHIELD,
                                pulsePhase = world.totalTimeSec * 4f
                            )
                        )
                        drawPowerUpItem(
                            PowerUpItem(
                                id = 2, x = 0.72f, y = 0.5f, vy = 0f,
                                radiusW = 0.22f, kind = PowerUpKind.MAGNET,
                                pulsePhase = world.totalTimeSec * 4f
                            )
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DeepNavy.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            repeat(3) { HudLifeShipIcon(active = true) }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = "Customize ships with Skins and Engine Trails in the Hangar!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            NeonArcadeButton(
                text = stringResource(R.string.menu_play_now),
                onClick = onPlayNow,
                modifier = Modifier
                    .widthIn(max = 400.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                testTag = "tutorial_play_button",
                icon = Icons.Default.PlayArrow,
                isPrimary = true
            )
        }
    }
}

@Composable
private fun TutorialCard(
    title: String,
    description: String,
    accent: Color,
    illustration: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = DeepNavy.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .background(CosmicIndigo.copy(alpha = 0.65f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                illustration()
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = accent
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
fun SettingsScreen(
    world: GameWorldState,
    records: CosmicRecords,
    onToggleMusic: (Boolean) -> Unit,
    onToggleSfx: (Boolean) -> Unit,
    onToggleAutoShoot: (Boolean) -> Unit,
    onToggleShake: (Boolean) -> Unit,
    onResetRecords: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var resetDone by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCosmicBackground(world)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CosmicTopBar(
                title = stringResource(R.string.settings_title),
                onBack = onBack,
                modifier = Modifier.widthIn(max = 560.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AudioToggleCard(
                    title = stringResource(R.string.settings_music_label),
                    subtitle = stringResource(R.string.settings_music_desc),
                    icon = Icons.Default.MusicNote,
                    checked = records.musicEnabled,
                    testTag = "music_toggle",
                    onCheckedChange = onToggleMusic
                )

                AudioToggleCard(
                    title = stringResource(R.string.settings_sfx_label),
                    subtitle = stringResource(R.string.settings_sfx_desc),
                    icon = Icons.Default.VolumeUp,
                    checked = records.sfxEnabled,
                    testTag = "sfx_toggle",
                    onCheckedChange = onToggleSfx
                )

                AudioToggleCard(
                    title = stringResource(R.string.settings_autoshoot_label),
                    subtitle = stringResource(R.string.settings_autoshoot_desc),
                    icon = Icons.Default.Bolt,
                    checked = records.autoShootEnabled,
                    testTag = "autoshoot_toggle",
                    onCheckedChange = onToggleAutoShoot
                )

                AudioToggleCard(
                    title = stringResource(R.string.settings_shake_label),
                    subtitle = stringResource(R.string.settings_shake_desc),
                    icon = Icons.Default.Vibration,
                    checked = records.screenShakeEnabled,
                    testTag = "shake_toggle",
                    onCheckedChange = onToggleShake
                )

                Spacer(modifier = Modifier.height(8.dp))

                NeonArcadeButton(
                    text = if (resetDone) {
                        stringResource(R.string.settings_reset_confirm)
                    } else {
                        stringResource(R.string.settings_reset_scores)
                    },
                    onClick = {
                        onResetRecords()
                        resetDone = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "reset_scores_button",
                    icon = Icons.Default.DeleteOutline
                )
            }
        }
    }
}

@Composable
private fun AudioToggleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = DeepNavy.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = NeonCyan,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = NeonCyan,
                    checkedTrackColor = ElectricBlue.copy(alpha = 0.55f),
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = NebulaSurface
                )
            )
        }
    }
}

@Composable
fun HighScoreScreen(
    world: GameWorldState,
    records: CosmicRecords,
    onPlayNow: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCosmicBackground(world)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CosmicTopBar(
                title = stringResource(R.string.high_score_title),
                onBack = onBack,
                modifier = Modifier.widthIn(max = 560.dp),
                trailingContent = { CoinBalanceBadge(coins = records.coins) }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RecordStatCard(
                    label = stringResource(R.string.high_score_best_score),
                    value = records.highScore.toString(),
                    icon = Icons.Default.EmojiEvents,
                    accent = StarGold
                )
                RecordStatCard(
                    label = "CAMPAIGN PROGRESS",
                    value = "${records.completedCampaignLevelsCount}/10 • ${records.totalCampaignStars}★",
                    icon = Icons.Default.Explore,
                    accent = NeonCyan
                )
                RecordStatCard(
                    label = "PEAK COMBO MULTIPLIER",
                    value = "${records.bestComboMultiplier}X",
                    icon = Icons.Default.Whatshot,
                    accent = MagnetMagenta
                )
                RecordStatCard(
                    label = stringResource(R.string.high_score_best_time),
                    value = formatSurvivalTime(records.bestSurvivalMs / 1000f),
                    icon = Icons.Default.Timer,
                    accent = NeonCyan
                )
                RecordStatCard(
                    label = "TOTAL TIME IN SPACE",
                    value = formatSurvivalTime(records.totalSurvivalMs / 1000f),
                    icon = Icons.Default.Timer,
                    accent = CrystalBlue
                )
                RecordStatCard(
                    label = "BOSSES DEFEATED",
                    value = records.totalBossesDefeated.toString(),
                    icon = Icons.Default.Warning,
                    accent = WarningRed
                )
                RecordStatCard(
                    label = stringResource(R.string.high_score_best_stars),
                    value = records.bestRunStars.toString(),
                    icon = Icons.Default.Star,
                    accent = StarGold
                )
                RecordStatCard(
                    label = stringResource(R.string.high_score_total_stars),
                    value = records.totalStarsLifetime.toString(),
                    icon = Icons.Default.Star,
                    accent = CrystalBlue
                )
                RecordStatCard(
                    label = stringResource(R.string.high_score_missions),
                    value = records.totalMissionsPlayed.toString(),
                    icon = Icons.Default.RocketLaunch,
                    accent = CosmicPurple
                )
            }

            NeonArcadeButton(
                text = stringResource(R.string.menu_play_now),
                onClick = onPlayNow,
                modifier = Modifier
                    .widthIn(max = 400.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                testTag = "highscore_play_button",
                icon = Icons.Default.PlayArrow,
                isPrimary = true
            )
        }
    }
}

@Composable
private fun RecordStatCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = DeepNavy.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accent
            )
        }
    }
}
