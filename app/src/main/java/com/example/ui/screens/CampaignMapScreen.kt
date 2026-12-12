package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CosmicRecords
import com.example.game.CampaignCatalog
import com.example.game.CampaignLevelSpec
import com.example.game.CampaignStage
import com.example.game.GameWorldState
import com.example.ui.canvas.drawCosmicBackground
import com.example.ui.components.CoinBalanceBadge
import com.example.ui.components.CosmicTopBar
import com.example.ui.components.NeonArcadeButton
import com.example.ui.theme.CosmicIndigo
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StarGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningRed

@Composable
fun CampaignMapScreen(
    world: GameWorldState,
    records: CosmicRecords,
    onLaunchLevel: (Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedLevelNum by remember(records.highestUnlockedCampaignLevel) {
        mutableIntStateOf(records.highestUnlockedCampaignLevel.coerceIn(1, 10))
    }
    val selectedSpec = CampaignCatalog.byNumber(selectedLevelNum)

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
                title = stringResource(R.string.campaign_map_title),
                onBack = onBack,
                modifier = Modifier.widthIn(max = 600.dp),
                trailingContent = { CoinBalanceBadge(coins = records.coins) }
            )

            // Campaign Summary Progress Banner
            Surface(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                color = CosmicIndigo.copy(alpha = 0.86f),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "CAMPAIGN PROGRESS",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = NeonCyan
                            )
                            Text(
                                text = "${records.completedCampaignLevelsCount} / 10 LEVELS CLEARED",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(DeepNavy.copy(alpha = 0.8f))
                                .border(1.dp, StarGold.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = StarGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${records.totalCampaignStars} / 30",
                                style = MaterialTheme.typography.labelLarge,
                                color = StarGold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(DeepNavy)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((records.completedCampaignLevelsCount / 10f).coerceIn(0f, 1f))
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Brush.horizontalGradient(listOf(NeonCyan, StarGold)))
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "LOADOUT: ${world.selectedShip.name} • ${world.equippedWeapon.displayName} LV.${records.weaponLevels[world.equippedWeapon] ?: 1}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = TextSecondary
                    )
                }
            }

            // Scrollable Galaxy Map
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CampaignStage.entries.forEach { stage ->
                    val stageLevels = CampaignCatalog.levels.filter { it.stage == stage }
                    val stageAccent = Color(stage.accentHex)
                    val stageGlow = Color(stage.nebulaPrimaryHex)

                    // Stage Region Header
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(stage.bgMidHex).copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, stageAccent.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stage.title,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                color = stageAccent
                            )
                            val stageStars = stageLevels.sumOf { records.campaignStars[it.levelNumber] ?: 0 }
                            val stageMaxStars = stageLevels.size * 3
                            Text(
                                text = "$stageStars / $stageMaxStars ★",
                                style = MaterialTheme.typography.labelSmall,
                                color = StarGold
                            )
                        }
                    }

                    // Planet Nodes in Stage
                    stageLevels.forEachIndexed { idx, level ->
                        val unlocked = level.levelNumber <= records.highestUnlockedCampaignLevel
                        val stars = records.campaignStars[level.levelNumber] ?: 0
                        val selected = level.levelNumber == selectedLevelNum
                        val alignLeft = idx % 2 == 0

                        GalaxyPlanetRow(
                            level = level,
                            stars = stars,
                            unlocked = unlocked,
                            selected = selected,
                            alignLeft = alignLeft,
                            stageAccent = stageAccent,
                            stageGlow = stageGlow,
                            onSelect = { selectedLevelNum = level.levelNumber }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            // Bottom Selected Level Mission Briefing & Launch Bar
            SelectedLevelBriefingCard(
                level = selectedSpec,
                starsEarned = records.campaignStars[selectedSpec.levelNumber] ?: 0,
                unlocked = selectedSpec.levelNumber <= records.highestUnlockedCampaignLevel,
                onLaunch = { onLaunchLevel(selectedSpec.levelNumber) },
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun GalaxyPlanetRow(
    level: CampaignLevelSpec,
    stars: Int,
    unlocked: Boolean,
    selected: Boolean,
    alignLeft: Boolean,
    stageAccent: Color,
    stageGlow: Color,
    onSelect: () -> Unit
) {
    val nodeBorderColor = when {
        selected -> StarGold
        unlocked -> stageAccent
        else -> TextSecondary.copy(alpha = 0.35f)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        // Star-lane connector behind card
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = 40.dp)
        ) {
            drawLine(
                color = if (unlocked) stageAccent.copy(alpha = 0.38f) else TextSecondary.copy(alpha = 0.16f),
                start = Offset(size.width * 0.5f, 0f),
                end = Offset(size.width * 0.5f, size.height),
                strokeWidth = 3f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
            )
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (alignLeft) 0.dp else 28.dp,
                    end = if (alignLeft) 28.dp else 0.dp
                )
                .testTag("campaign_level_${level.levelNumber}")
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onSelect)
                .minimumInteractiveComponentSize(),
            shape = RoundedCornerShape(18.dp),
            color = if (selected) NebulaSurface.copy(alpha = 0.94f) else DeepNavy.copy(alpha = 0.86f),
            border = BorderStroke(if (selected) 2.dp else 1.dp, nodeBorderColor)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Planet Node Orb
                Box(
                    modifier = Modifier.size(52.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = size.minDimension * 0.42f
                        if (unlocked) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(stageGlow.copy(alpha = 0.45f), Color.Transparent),
                                    center = center,
                                    radius = r * 1.45f
                                ),
                                radius = r * 1.45f,
                                center = center
                            )
                        }
                        drawCircle(
                            brush = Brush.linearGradient(
                                colors = if (unlocked) {
                                    listOf(stageAccent, stageGlow, DeepNavy)
                                } else {
                                    listOf(Color(0xFF334155), Color(0xFF0F172A))
                                }
                            ),
                            radius = r,
                            center = center
                        )
                        drawCircle(
                            color = nodeBorderColor,
                            radius = r,
                            center = center,
                            style = Stroke(width = if (selected) 3f else 1.6f)
                        )
                    }
                    if (unlocked) {
                        Text(
                            text = "${level.levelNumber}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = level.name.uppercase(),
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                            color = if (unlocked) TextPrimary else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (level.bossKind != null) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(WarningRed.copy(alpha = 0.22f))
                                    .border(1.dp, WarningRed.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = WarningRed,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = if (level.levelNumber == 10) "FINAL" else "BOSS",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = WarningRed
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = level.objectiveText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        for (s in 1..3) {
                            Icon(
                                imageVector = if (s <= stars) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = null,
                                tint = if (s <= stars) StarGold else TextSecondary.copy(alpha = 0.4f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "+${level.rewardCoins} C",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = StarGold
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectedLevelBriefingCard(
    level: CampaignLevelSpec,
    starsEarned: Int,
    unlocked: Boolean,
    onLaunch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val stageAccent = Color(level.stage.accentHex)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = DeepNavy.copy(alpha = 0.94f),
        border = BorderStroke(1.5.dp, if (unlocked) stageAccent else TextSecondary.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LEVEL ${level.levelNumber}: ${level.name.uppercase()}",
                        style = MaterialTheme.typography.titleMedium,
                        color = stageAccent
                    )
                    Text(
                        text = level.objectiveText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = TextPrimary
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(CosmicIndigo)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "★ ${starsEarned}/3",
                        style = MaterialTheme.typography.labelLarge,
                        color = StarGold
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "2★: ${level.twoStarScore} pts  •  3★: ${level.threeStarScore} pts (≤1 hit)  •  Reward: +${level.rewardCoins} C",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = StarGold.copy(alpha = 0.9f)
            )

            Spacer(modifier = Modifier.height(10.dp))
            NeonArcadeButton(
                text = if (unlocked) "LAUNCH LEVEL ${level.levelNumber}" else "CLEAR LEVEL ${level.levelNumber - 1} TO UNLOCK",
                onClick = onLaunch,
                modifier = Modifier.fillMaxWidth(),
                testTag = "launch_campaign_button",
                icon = if (unlocked) Icons.Default.PlayArrow else Icons.Default.Lock,
                isPrimary = unlocked,
                enabled = unlocked
            )
        }
    }
}
