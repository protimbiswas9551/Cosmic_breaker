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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.StrokeCap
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
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.NeonBorder
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SpaceVoidBlack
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

            // Compact Navigation Telemetry Strip
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${records.completedCampaignLevelsCount} / 10 SECTORS CLEARED",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = StarGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${records.totalCampaignStars} / 30",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = StarGold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(NebulaSurface)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((records.completedCampaignLevelsCount / 10f).coerceIn(0f, 1f))
                            .height(4.dp)
                            .background(Brush.horizontalGradient(listOf(NeonCyan, StarGold)))
                    )
                }
            }

            // Scrollable Tactical Star Chart
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CampaignStage.entries.forEach { stage ->
                    val stageLevels = CampaignCatalog.levels.filter { it.stage == stage }
                    val stageAccent = Color(stage.accentHex)
                    val stageGlow = Color(stage.nebulaPrimaryHex)

                    // Minimalist Sector Coordinate Divider
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stage.title,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = stageAccent
                        )
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            thickness = 1.dp,
                            color = stageAccent.copy(alpha = 0.28f)
                        )
                        val stageStars = stageLevels.sumOf { records.campaignStars[it.levelNumber] ?: 0 }
                        val stageMaxStars = stageLevels.size * 3
                        Text(
                            text = "$stageStars/$stageMaxStars ★",
                            style = MaterialTheme.typography.labelSmall,
                            color = StarGold
                        )
                    }

                    // Sector Orbital Nodes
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

            // Bottom Mission Briefing Console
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
        unlocked -> stageAccent.copy(alpha = 0.65f)
        else -> NeonBorder.copy(alpha = 0.5f)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        // Flight trajectory line
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = 42.dp)
        ) {
            drawLine(
                color = if (unlocked) stageAccent.copy(alpha = 0.30f) else NeonBorder.copy(alpha = 0.35f),
                start = Offset(size.width * 0.5f, 0f),
                end = Offset(size.width * 0.5f, size.height),
                strokeWidth = 2.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
            )
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (alignLeft) 0.dp else 22.dp,
                    end = if (alignLeft) 22.dp else 0.dp
                )
                .testTag("campaign_level_${level.levelNumber}")
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onSelect)
                .minimumInteractiveComponentSize(),
            shape = RoundedCornerShape(10.dp),
            color = if (selected) CosmicIndigo else DeepNavy.copy(alpha = 0.90f),
            border = BorderStroke(if (selected) 1.5.dp else 1.dp, nodeBorderColor)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Shaded Planetary Node
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = size.minDimension * 0.40f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = if (unlocked) {
                                    listOf(stageAccent, stageGlow, SpaceVoidBlack)
                                } else {
                                    listOf(Color(0xFF334155), Color(0xFF0E141F))
                                },
                                center = Offset(center.x - r * 0.32f, center.y - r * 0.32f),
                                radius = r * 1.4f
                            ),
                            radius = r,
                            center = center
                        )
                        drawArc(
                            color = if (unlocked) Color.White.copy(alpha = 0.35f) else Color.Transparent,
                            startAngle = 155f,
                            sweepAngle = 120f,
                            useCenter = false,
                            topLeft = Offset(center.x - r, center.y - r),
                            size = androidx.compose.ui.geometry.Size(r * 2f, r * 2f),
                            style = Stroke(width = 1.6f, cap = StrokeCap.Round)
                        )
                        if (selected) {
                            drawCircle(
                                color = StarGold,
                                radius = r * 1.18f,
                                center = center,
                                style = Stroke(width = 1.8f)
                            )
                        }
                    }
                    if (unlocked) {
                        Text(
                            text = "${level.levelNumber}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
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
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(WarningRed.copy(alpha = 0.16f))
                                    .border(1.dp, WarningRed.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = WarningRed,
                                    modifier = Modifier.size(10.dp)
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

                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = level.objectiveText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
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
                                tint = if (s <= stars) StarGold else TextSecondary.copy(alpha = 0.35f),
                                modifier = Modifier.size(15.dp)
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
        shape = RoundedCornerShape(12.dp),
        color = DeepNavy.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, if (unlocked) stageAccent.copy(alpha = 0.65f) else NeonBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SECTOR ${level.levelNumber}: ${level.name.uppercase()}",
                        style = MaterialTheme.typography.titleMedium,
                        color = stageAccent
                    )
                    Text(
                        text = level.objectiveText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = TextPrimary
                    )
                }
                Text(
                    text = "★ $starsEarned/3",
                    style = MaterialTheme.typography.labelLarge,
                    color = StarGold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "2★ ${level.twoStarScore} pts  •  3★ ${level.threeStarScore} pts (≤1 hit)  •  +${level.rewardCoins} C",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = TextSecondary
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
