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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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
import com.example.ui.theme.CosmicPurple
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ExplosionOrange
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StarGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningRed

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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Coin Economy Summary Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CosmicIndigo.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, StarGold.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        EconomyStat(
                            label = "AVAILABLE",
                            value = "${records.coins} C",
                            color = StarGold
                        )
                        EconomyStat(
                            label = "EARNED",
                            value = "${records.totalCoinsEarned} C",
                            color = NeonCyan
                        )
                        EconomyStat(
                            label = "ACHIEVEMENTS",
                            value = "$unlockedAchievementsCount / ${AchievementId.entries.size}",
                            color = CosmicPurple
                        )
                    }
                }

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
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "ROTATES EVERY 24H",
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
                        subtitle = "Progress: ${progress.coerceAtMost(mission.target)} / ${mission.target}",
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

                Spacer(modifier = Modifier.height(4.dp))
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
                    Spacer(modifier = Modifier.height(4.dp))
                    SectionHeader(title = "RECENT REWARD LEDGER", accent = CosmicPurple)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = DeepNavy.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            records.recentRewards.take(8).forEach { entry ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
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
            style = MaterialTheme.typography.titleLarge,
            color = color
        )
    }
}

@Composable
private fun SectionHeader(title: String, accent: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Default.AutoAwesome,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = accent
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
        shape = RoundedCornerShape(16.dp),
        color = DeepNavy.copy(alpha = 0.88f),
        border = BorderStroke(
            width = if (ready) 1.5.dp else 1.dp,
            color = if (ready) StarGold else accent.copy(alpha = 0.35f)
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
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CosmicIndigo.copy(alpha = 0.78f))
                        .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (claimed) Icons.Default.CheckCircle else icon,
                        contentDescription = null,
                        tint = if (claimed) ExplosionOrange else accent,
                        modifier = Modifier.size(22.dp)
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.MonetizationOn,
                        contentDescription = null,
                        tint = StarGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "+$rewardCoins",
                        style = MaterialTheme.typography.labelLarge,
                        color = StarGold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(NebulaSurface)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Brush.horizontalGradient(listOf(accent, StarGold)))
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
