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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Stars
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
import androidx.compose.ui.platform.testTag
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
import com.example.ui.theme.CosmicPurple
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ExplosionOrange
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StarGold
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
                            label = "SPENT",
                            value = "${records.totalCoinsSpent} C",
                            color = CosmicPurple
                        )
                    }
                }

                SectionHeader(title = "DAILY MISSIONS", accent = NeonCyan)

                MissionCatalog.dailyMissions.forEach { mission ->
                    val progress = if (!isSameDay) 0 else when (mission.id) {
                        "daily_asteroids" -> records.dailyAsteroids
                        "daily_stars" -> records.dailyStars
                        "daily_boss" -> records.dailyBosses
                        else -> 0
                    }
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
                        buttonTestTag = "claim_${mission.id}",
                        onClaim = { onClaimDailyMission(mission.id) }
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                SectionHeader(title = "CAREER ACHIEVEMENTS", accent = StarGold)

                AchievementId.entries.forEach { ach ->
                    val progress = when (ach) {
                        AchievementId.FIRST_BLOOD -> records.totalAsteroidsDestroyed
                        AchievementId.BOSS_SLAYER -> records.totalBossesDefeated
                        AchievementId.STAR_COLLECTOR -> records.totalStarsLifetime
                        AchievementId.SURVIVOR_60 -> (records.bestSurvivalMs / 1000L).toInt()
                        AchievementId.FLEET_CAPTAIN -> records.unlockedShipIds.size
                        AchievementId.MAX_ARMORY -> records.weaponLevels.values.maxOrNull() ?: 1
                    }
                    val targetNeeded = if (ach == AchievementId.MAX_ARMORY) 3 else ach.target
                    val claimed = ach in records.claimedAchievements
                    val ready = !claimed && progress >= targetNeeded

                    RewardProgressCard(
                        title = ach.title,
                        subtitle = "${ach.description} (${progress.coerceAtMost(targetNeeded)}/$targetNeeded)",
                        rewardCoins = ach.rewardCoins,
                        fraction = (progress.toFloat() / targetNeeded.toFloat()).coerceIn(0f, 1f),
                        claimed = claimed,
                        ready = ready,
                        accent = StarGold,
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
            imageVector = Icons.Default.EmojiEvents,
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
