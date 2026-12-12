package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CosmicRecords
import com.example.game.AchievementId
import com.example.game.GameWorldState
import com.example.game.MissionCatalog
import com.example.ui.canvas.drawCosmicBackground
import com.example.ui.components.CoinBalanceBadge
import com.example.ui.components.CosmicTopBar
import com.example.ui.components.NeonArcadeButton
import com.example.ui.components.RewardCelebrationBanner
import com.example.ui.theme.CosmicIndigo
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ExplosionOrange
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.NeonBorder
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SpaceVoidBlack
import com.example.ui.theme.StarGold
import com.example.ui.theme.StarGoldBright
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun RewardsScreen(
    world: GameWorldState,
    records: CosmicRecords,
    currentDayEpoch: Long,
    rewardCelebration: String?,
    onClaimDailyMission: (String) -> Unit,
    onClaimAchievement: (AchievementId) -> Unit,
    onDismissCelebration: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val isSameDay = records.dailyDayEpoch == currentDayEpoch
    val todaysMissions = MissionCatalog.dailyMissionsForEpoch(currentDayEpoch)
    val unlockedAchievementsCount = AchievementId.entries.count { ach ->
        records.achievementProgress(ach) >= ach.target
    }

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
                title = stringResource(R.string.rewards_title),
                onBack = onBack,
                modifier = Modifier.widthIn(max = 600.dp),
                trailingContent = { CoinBalanceBadge(coins = records.coins) }
            )

            RewardCelebrationBanner(
                message = rewardCelebration,
                onDismiss = onDismissCelebration,
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 18.dp, vertical = 4.dp)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Clean Telemetry Summary Strip
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DeepNavy.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, NeonBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp, horizontal = 14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EconomyStat(
                            label = "AVAILABLE",
                            value = "${records.coins} C",
                            color = StarGold
                        )
                        Box(modifier = Modifier.size(width = 1.dp, height = 28.dp).background(NeonBorder))
                        EconomyStat(
                            label = "EARNED",
                            value = "${records.totalCoinsEarned} C",
                            color = NeonCyan
                        )
                        Box(modifier = Modifier.size(width = 1.dp, height = 28.dp).background(NeonBorder))
                        EconomyStat(
                            label = "BADGES",
                            value = "$unlockedAchievementsCount / ${AchievementId.entries.size}",
                            color = TextPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(title = "DAILY MISSIONS", accent = NeonCyan)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "24H ROTATION",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = TextSecondary
                        )
                    }
                }

                todaysMissions.forEach { mission ->
                    val progress = records.dailyMissionProgress(mission.id, currentDayEpoch)
                    val claimed = isSameDay && (mission.id in records.claimedDailyMissionIds)
                    val ready = !claimed && progress >= mission.target

                    RewardProgressCard(
                        title = mission.title,
                        subtitle = "${progress.coerceAtMost(mission.target)} / ${mission.target}",
                        rewardCoins = mission.rewardCoins,
                        fraction = (progress.toFloat() / mission.target.toFloat()).coerceIn(0f, 1f),
                        claimed = claimed,
                        ready = ready,
                        accent = NeonCyan,
                        icon = iconForDailyMission(mission.id),
                        buttonTestTag = "claim_${mission.id}",
                        onClaim = { onClaimDailyMission(mission.id) }
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                SectionHeader(title = "CAREER ACHIEVEMENTS", accent = StarGold)

                AchievementId.entries.forEach { ach ->
                    val progress = records.achievementProgress(ach)
                    val claimed = ach in records.claimedAchievements
                    val ready = !claimed && progress >= ach.target

                    RewardProgressCard(
                        title = ach.title,
                        subtitle = "${ach.description} (${progress.coerceAtMost(ach.target)}/${ach.target})",
                        rewardCoins = ach.rewardCoins,
                        fraction = (progress.toFloat() / ach.target.toFloat()).coerceIn(0f, 1f),
                        claimed = claimed,
                        ready = ready,
                        accent = StarGold,
                        icon = iconForAchievement(ach),
                        buttonTestTag = "claim_${ach.name}",
                        onClaim = { onClaimAchievement(ach) }
                    )
                }

                if (records.recentRewards.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    SectionHeader(title = "REWARD LEDGER", accent = TextSecondary)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = DeepNavy.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, NeonBorder)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            records.recentRewards.take(8).forEachIndexed { idx, entry ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Stars,
                                        contentDescription = null,
                                        tint = StarGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = entry,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                                if (idx < minOf(records.recentRewards.size, 8) - 1) {
                                    HorizontalDivider(color = NeonBorder.copy(alpha = 0.45f))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

private fun iconForDailyMission(id: String): ImageVector = when (id) {
    "daily_asteroids" -> Icons.Default.Whatshot
    "daily_stars" -> Icons.Default.Stars
    "daily_score" -> Icons.Default.EmojiEvents
    "daily_boss" -> Icons.Default.Warning
    "daily_matches" -> Icons.Default.RocketLaunch
    else -> Icons.Default.MonetizationOn
}

private fun iconForAchievement(ach: AchievementId): ImageVector = when (ach) {
    AchievementId.FIRST_FLIGHT -> Icons.Default.RocketLaunch
    AchievementId.ASTEROID_HUNTER -> Icons.Default.Whatshot
    AchievementId.STAR_COLLECTOR -> Icons.Default.Stars
    AchievementId.SURVIVOR -> Icons.Default.Timer
    AchievementId.UNTOUCHABLE -> Icons.Default.Shield
    AchievementId.BOSS_SLAYER -> Icons.Default.Warning
    AchievementId.WEAPON_MASTER -> Icons.Default.Bolt
    AchievementId.MILLIONAIRE -> Icons.Default.MonetizationOn
    AchievementId.GALACTIC_CHAMPION -> Icons.Default.MilitaryTech
}

@Composable
private fun EconomyStat(
    label: String,
    value: String,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = color
        )
    }
}

@Composable
private fun SectionHeader(title: String, accent: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            ),
            color = accent
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = NeonBorder.copy(alpha = 0.65f)
        )
    }
}

@Composable
private fun RewardProgressCard(
    title: String,
    subtitle: String,
    rewardCoins: Int,
    fraction: Float,
    claimed: Boolean,
    ready: Boolean,
    accent: Color,
    icon: ImageVector,
    buttonTestTag: String,
    onClaim: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (ready) CosmicIndigo.copy(alpha = 0.96f) else DeepNavy.copy(alpha = 0.88f),
        border = BorderStroke(
            width = 1.dp,
            color = if (ready) StarGold.copy(alpha = 0.75f) else NeonBorder
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(SpaceVoidBlack.copy(alpha = 0.65f))
                        .border(1.dp, NeonBorder, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (claimed) Icons.Default.CheckCircle else icon,
                        contentDescription = null,
                        tint = if (claimed) ExplosionOrange else accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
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
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "+$rewardCoins C",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = StarGoldBright
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(NebulaSurface)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(4.dp)
                        .background(if (ready) StarGold else accent)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            NeonArcadeButton(
                text = when {
                    claimed -> stringResource(R.string.rewards_claimed)
                    ready -> "${stringResource(R.string.rewards_claim)} (+$rewardCoins C)"
                    else -> "IN PROGRESS"
                },
                onClick = onClaim,
                modifier = Modifier.fillMaxWidth(),
                testTag = buttonTestTag,
                icon = if (claimed) Icons.Default.CheckCircle else Icons.Default.MonetizationOn,
                isPrimary = ready,
                enabled = ready
            )
        }
    }
}
