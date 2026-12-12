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
import com.example.data.CosmicRecords
import com.example.data.RecordsRepository
import com.example.game.CosmicViewModel
import com.example.game.ShipId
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
        val state = MutableStateFlow(CosmicRecords(highScore = 120, coins = 300))
        override val recordsFlow: Flow<CosmicRecords> = state

        override suspend fun recordMissionResult(
            score: Int,
            starsCollected: Int,
            survivalMs: Long,
            coinsEarned: Int
        ): Boolean {
            val prev = state.value
            val isNew = score > prev.highScore
            state.value = prev.copy(
                highScore = maxOf(prev.highScore, score),
                bestSurvivalMs = maxOf(prev.bestSurvivalMs, survivalMs),
                bestRunStars = maxOf(prev.bestRunStars, starsCollected),
                totalStarsLifetime = prev.totalStarsLifetime + starsCollected,
                totalMissionsPlayed = prev.totalMissionsPlayed + 1,
                coins = prev.coins + coinsEarned
            )
            return isNew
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
    fun `main menu, hangar ship unlock, settings autoshoot, and gameplay shoot button work`() {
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
        composeRule.onNodeWithTag("spaceships_button").assertIsDisplayed()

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

        // Settings: toggle music, sfx, autoshoot
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("music_toggle").performClick()
        composeRule.onNodeWithTag("sfx_toggle").performClick()
        composeRule.onNodeWithTag("autoshoot_toggle").performClick()
        composeRule.waitForIdle()
        assertFalse(repo.state.value.musicEnabled)
        assertFalse(repo.state.value.sfxEnabled)
        assertTrue(repo.state.value.autoShootEnabled)
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()

        // Gameplay: verify shoot button & pause flow
        composeRule.onNodeWithTag("play_now_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shoot_button").assertIsDisplayed()
        composeRule.onNodeWithTag("shoot_button").performClick()
        composeRule.waitForIdle()
        assertTrue(viewModel.worldState.value.lasers.isNotEmpty())
    }
}
