package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioController
import com.example.audio.SoundEffect
import com.example.data.CampaignClearResult
import com.example.data.CosmicRecords
import com.example.data.RecordsRepository
import com.example.game.AchievementId
import com.example.game.CosmicViewModel
import com.example.game.EngineTrail
import com.example.game.MissionCatalog
import com.example.game.ShipId
import com.example.game.ShipSkin
import com.example.game.WeaponType
import com.example.ui.theme.CosmicBreakerTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakeRecordsRepository : RecordsRepository {
        val state = MutableStateFlow(CosmicRecords(highScore = 120, coins = 400))
        override val recordsFlow: Flow<CosmicRecords> = state

        override suspend fun recordMissionResult(
            score: Int,
            starsCollected: Int,
            survivalMs: Long,
            coinsEarned: Int,
            asteroidsDestroyed: Int,
            bossesDefeated: Int,
            campaignLevelReached: Int,
            currentDayEpoch: Long,
            maxComboMultiplier: Int
        ): Boolean {
            val prev = state.value
            val isNew = score > prev.highScore
            state.value = prev.copy(
                highScore = maxOf(prev.highScore, score),
                bestSurvivalMs = maxOf(prev.bestSurvivalMs, survivalMs),
                totalSurvivalMs = prev.totalSurvivalMs + survivalMs,
                bestRunStars = maxOf(prev.bestRunStars, starsCollected),
                totalStarsLifetime = prev.totalStarsLifetime + starsCollected,
                totalMissionsPlayed = prev.totalMissionsPlayed + 1,
                totalAsteroidsDestroyed = prev.totalAsteroidsDestroyed + asteroidsDestroyed,
                totalBossesDefeated = prev.totalBossesDefeated + bossesDefeated,
                maxCampaignLevel = maxOf(prev.maxCampaignLevel, campaignLevelReached),
                bestComboMultiplier = maxOf(prev.bestComboMultiplier, maxComboMultiplier),
                coins = prev.coins + coinsEarned
            )
            return isNew
        }

        override suspend fun recordCampaignVictory(
            levelNumber: Int,
            starsEarned: Int,
            baseRewardCoins: Int,
            damageTaken: Int,
            score: Int,
            starsCollected: Int,
            survivalMs: Long,
            coinsEarnedInRun: Int,
            asteroidsDestroyed: Int,
            bossesDefeated: Int,
            maxComboMultiplier: Int,
            currentDayEpoch: Long
        ): CampaignClearResult {
            val prev = state.value
            val isFirst = (prev.campaignStars[levelNumber] ?: 0) == 0
            val bonus = if (isFirst) baseRewardCoins else (baseRewardCoins / 3).coerceAtLeast(10)
            val updatedStars = prev.campaignStars.toMutableMap().apply {
                put(levelNumber, maxOf(this[levelNumber] ?: 0, starsEarned))
            }
            state.value = prev.copy(
                coins = prev.coins + coinsEarnedInRun + bonus,
                highestUnlockedCampaignLevel = maxOf(prev.highestUnlockedCampaignLevel, (levelNumber + 1).coerceAtMost(10)),
                campaignStars = updatedStars
            )
            return CampaignClearResult(bonus, isFirst, score > prev.highScore)
        }

        override suspend fun setMusicEnabled(enabled: Boolean) {
            state.value = state.value.copy(musicEnabled = enabled)
        }

        override suspend fun setSfxEnabled(enabled: Boolean) {
            state.value = state.value.copy(sfxEnabled = enabled)
        }

        override suspend fun setAutoShootEnabled(enabled: Boolean) {
            state.value = state.value.copy(autoShootEnabled = enabled)
        }

        override suspend fun setScreenShakeEnabled(enabled: Boolean) {
            state.value = state.value.copy(screenShakeEnabled = enabled)
        }

        override suspend fun unlockShip(shipId: ShipId, priceCoins: Int): Boolean {
            val cur = state.value
            if (cur.coins < priceCoins) return false
            state.value = cur.copy(
                coins = cur.coins - priceCoins,
                unlockedShipIds = cur.unlockedShipIds + shipId,
                selectedShipId = shipId
            )
            return true
        }

        override suspend fun selectShip(shipId: ShipId) {
            state.value = state.value.copy(selectedShipId = shipId)
        }

        override suspend fun unlockSkin(skin: ShipSkin): Boolean {
            val cur = state.value
            if (cur.coins < skin.priceCoins) return false
            state.value = cur.copy(
                coins = cur.coins - skin.priceCoins,
                unlockedSkins = cur.unlockedSkins + skin,
                selectedSkin = skin
            )
            return true
        }

        override suspend fun selectSkin(skin: ShipSkin) {
            state.value = state.value.copy(selectedSkin = skin)
        }

        override suspend fun unlockTrail(trail: EngineTrail): Boolean {
            val cur = state.value
            if (cur.coins < trail.priceCoins) return false
            state.value = cur.copy(
                coins = cur.coins - trail.priceCoins,
                unlockedTrails = cur.unlockedTrails + trail,
                selectedTrail = trail
            )
            return true
        }

        override suspend fun selectTrail(trail: EngineTrail) {
            state.value = state.value.copy(selectedTrail = trail)
        }

        override suspend fun unlockOrUpgradeWeapon(weapon: WeaponType): Boolean {
            val cur = state.value
            val lv = cur.weaponLevels[weapon] ?: 0
            val cost = if (lv == 0) weapon.unlockPrice else weapon.upgradeCostForNextLevel(lv)
            if (cost == null || cur.coins < cost) return false
            val updated = cur.weaponLevels.toMutableMap().apply { put(weapon, lv + 1) }
            state.value = cur.copy(
                coins = cur.coins - cost,
                weaponLevels = updated,
                equippedWeapon = weapon
            )
            return true
        }

        override suspend fun selectWeapon(weapon: WeaponType) {
            state.value = state.value.copy(equippedWeapon = weapon)
        }

        override suspend fun claimDailyMission(missionId: String, currentDayEpoch: Long): Int {
            val cur = state.value
            if (missionId in cur.claimedDailyMissionIds) return 0
            val spec = MissionCatalog.byId(missionId) ?: return 0
            state.value = cur.copy(
                coins = cur.coins + spec.rewardCoins,
                claimedDailyMissionIds = cur.claimedDailyMissionIds + missionId
            )
            return spec.rewardCoins
        }

        override suspend fun claimAchievement(achievement: AchievementId): Int {
            val cur = state.value
            if (achievement in cur.claimedAchievements) return 0
            state.value = cur.copy(
                coins = cur.coins + achievement.rewardCoins,
                claimedAchievements = cur.claimedAchievements + achievement
            )
            return achievement.rewardCoins
        }

        override suspend fun resetRecords() {
            state.value = state.value.copy(
                highScore = 0,
                bestSurvivalMs = 0L,
                bestRunStars = 0,
                totalStarsLifetime = 0,
                totalMissionsPlayed = 0
            )
        }
    }

    private class FakeAudioController : AudioController {
        var isMusicOn = true
        var isSfxOn = true
        var isEngineOn = false
        val playedEffects = mutableListOf<SoundEffect>()

        override fun setMusicEnabled(enabled: Boolean) {
            isMusicOn = enabled
        }

        override fun setSfxEnabled(enabled: Boolean) {
            isSfxOn = enabled
        }

        override fun setEngineActive(active: Boolean) {
            isEngineOn = active
        }

        override fun setAppForeground(inForeground: Boolean) {}

        override fun playSfx(effect: SoundEffect) {
            playedEffects.add(effect)
        }

        override fun release() {}
    }

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Cosmic Breaker", appName)
    }

    @Test
    fun `main menu, campaign galaxy map, hangar, weapon armory, rewards center, settings, and gameplay work`() {
        val repo = FakeRecordsRepository()
        val audio = FakeAudioController()
        val viewModel = CosmicViewModel(repo, audio)

        composeRule.setContent {
            CosmicBreakerTheme {
                CosmicBreakerApp(viewModel = viewModel)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("COSMIC BREAKER").assertIsDisplayed()
        composeRule.onNodeWithTag("play_now_button").assertIsDisplayed()
        composeRule.onNodeWithTag("campaign_button").assertIsDisplayed()
        composeRule.onNodeWithTag("weapons_button").assertIsDisplayed()
        composeRule.onNodeWithTag("rewards_button").assertIsDisplayed()

        // Campaign Galaxy Map: view stages & launch Level 1, then go back
        composeRule.onNodeWithTag("campaign_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("GALAXY CAMPAIGN").assertIsDisplayed()
        composeRule.onNodeWithTag("campaign_level_1").assertIsDisplayed()
        composeRule.onNodeWithTag("launch_campaign_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hud_score_text").assertIsDisplayed()
        composeRule.onNodeWithTag("pause_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pause_main_menu_button").performClick()
        composeRule.waitForIdle()

        // Weapon Armory: unlock Double Laser
        composeRule.onNodeWithTag("weapons_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("WEAPON ARMORY").assertIsDisplayed()
        composeRule.onNodeWithTag("upgrade_weapon_DOUBLE_LASER").performClick()
        composeRule.waitForIdle()
        assertEquals(WeaponType.DOUBLE_LASER, repo.state.value.equippedWeapon)
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()

        // Rewards Center screen
        composeRule.onNodeWithTag("rewards_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("REWARDS CENTER").assertIsDisplayed()
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()

        // Hangar: unlock Phantom
        composeRule.onNodeWithTag("spaceships_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("STARSHIP HANGAR").assertIsDisplayed()
        composeRule.onNodeWithTag("ship_card_PHANTOM").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ship_action_button").performClick()
        composeRule.waitForIdle()
        assertEquals(ShipId.PHANTOM, repo.state.value.selectedShipId)
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()

        // Settings: toggle music, sfx, autoshoot, screen shake
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("music_toggle").performClick()
        composeRule.onNodeWithTag("sfx_toggle").performClick()
        composeRule.onNodeWithTag("autoshoot_toggle").performClick()
        composeRule.onNodeWithTag("shake_toggle").performClick()
        composeRule.waitForIdle()
        assertFalse(repo.state.value.musicEnabled)
        assertFalse(repo.state.value.sfxEnabled)
        assertTrue(repo.state.value.autoShootEnabled)
        assertFalse(repo.state.value.screenShakeEnabled)
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()

        // Gameplay: verify shoot button & active weapon badge
        composeRule.onNodeWithTag("play_now_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hud_weapon_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("shoot_button").assertIsDisplayed()
        composeRule.onNodeWithTag("shoot_button").performClick()
        composeRule.waitForIdle()
        assertTrue(viewModel.worldState.value.lasers.isNotEmpty())
    }
}
