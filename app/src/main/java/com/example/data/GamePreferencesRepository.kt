package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.ShipCatalog
import com.example.game.ShipId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cosmicDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cosmic_breaker_prefs"
)

data class CosmicRecords(
    val highScore: Int = 0,
    val bestSurvivalMs: Long = 0L,
    val bestRunStars: Int = 0,
    val totalStarsLifetime: Int = 0,
    val totalMissionsPlayed: Int = 0,
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val autoShootEnabled: Boolean = false,
    val coins: Int = 0,
    val unlockedShipIds: Set<ShipId> = setOf(ShipId.NOVA),
    val selectedShipId: ShipId = ShipId.NOVA
)

interface RecordsRepository {
    val recordsFlow: Flow<CosmicRecords>
    suspend fun recordMissionResult(
        score: Int,
        starsCollected: Int,
        survivalMs: Long,
        coinsEarned: Int
    ): Boolean

    suspend fun setMusicEnabled(enabled: Boolean)
    suspend fun setSfxEnabled(enabled: Boolean)
    suspend fun setAutoShootEnabled(enabled: Boolean)
    suspend fun unlockShip(shipId: ShipId, priceCoins: Int): Boolean
    suspend fun selectShip(shipId: ShipId)
    suspend fun resetRecords()
}

class DataStoreRecordsRepository(
    private val context: Context
) : RecordsRepository {

    private object Keys {
        val HIGH_SCORE = intPreferencesKey("high_score")
        val BEST_SURVIVAL_MS = longPreferencesKey("best_survival_ms")
        val BEST_RUN_STARS = intPreferencesKey("best_run_stars")
        val TOTAL_STARS_LIFETIME = intPreferencesKey("total_stars_lifetime")
        val TOTAL_MISSIONS_PLAYED = intPreferencesKey("total_missions_played")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
        val AUTO_SHOOT_ENABLED = booleanPreferencesKey("auto_shoot_enabled")
        val COINS = intPreferencesKey("cosmic_coins")
        val UNLOCKED_SHIPS = stringSetPreferencesKey("unlocked_ships")
        val SELECTED_SHIP = stringPreferencesKey("selected_ship")
    }

    override val recordsFlow: Flow<CosmicRecords> = context.cosmicDataStore.data.map { prefs ->
        val unlockedRaw = prefs[Keys.UNLOCKED_SHIPS] ?: setOf(ShipId.NOVA.name)
        val unlocked = unlockedRaw.mapNotNull { name ->
            ShipId.entries.firstOrNull { it.name == name }
        }.toSet().ifEmpty { setOf(ShipId.NOVA) }

        val selectedRaw = prefs[Keys.SELECTED_SHIP] ?: ShipId.NOVA.name
        val selected = ShipId.entries.firstOrNull { it.name == selectedRaw }
            ?.takeIf { it in unlocked }
            ?: ShipId.NOVA

        CosmicRecords(
            highScore = prefs[Keys.HIGH_SCORE] ?: 0,
            bestSurvivalMs = prefs[Keys.BEST_SURVIVAL_MS] ?: 0L,
            bestRunStars = prefs[Keys.BEST_RUN_STARS] ?: 0,
            totalStarsLifetime = prefs[Keys.TOTAL_STARS_LIFETIME] ?: 0,
            totalMissionsPlayed = prefs[Keys.TOTAL_MISSIONS_PLAYED] ?: 0,
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
            sfxEnabled = prefs[Keys.SFX_ENABLED] ?: true,
            autoShootEnabled = prefs[Keys.AUTO_SHOOT_ENABLED] ?: false,
            coins = prefs[Keys.COINS] ?: 0,
            unlockedShipIds = unlocked,
            selectedShipId = selected
        )
    }

    override suspend fun recordMissionResult(
        score: Int,
        starsCollected: Int,
        survivalMs: Long,
        coinsEarned: Int
    ): Boolean {
        var isNewHigh = false
        context.cosmicDataStore.edit { prefs ->
            val currentHigh = prefs[Keys.HIGH_SCORE] ?: 0
            if (score > currentHigh) {
                prefs[Keys.HIGH_SCORE] = score
                isNewHigh = score > 0
            }
            val currentBestTime = prefs[Keys.BEST_SURVIVAL_MS] ?: 0L
            if (survivalMs > currentBestTime) {
                prefs[Keys.BEST_SURVIVAL_MS] = survivalMs
            }
            val currentBestStars = prefs[Keys.BEST_RUN_STARS] ?: 0
            if (starsCollected > currentBestStars) {
                prefs[Keys.BEST_RUN_STARS] = starsCollected
            }
            prefs[Keys.TOTAL_STARS_LIFETIME] = (prefs[Keys.TOTAL_STARS_LIFETIME] ?: 0) + starsCollected
            prefs[Keys.TOTAL_MISSIONS_PLAYED] = (prefs[Keys.TOTAL_MISSIONS_PLAYED] ?: 0) + 1
            prefs[Keys.COINS] = ((prefs[Keys.COINS] ?: 0) + coinsEarned).coerceAtLeast(0)
        }
        return isNewHigh
    }

    override suspend fun setMusicEnabled(enabled: Boolean) {
        context.cosmicDataStore.edit { prefs ->
            prefs[Keys.MUSIC_ENABLED] = enabled
        }
    }

    override suspend fun setSfxEnabled(enabled: Boolean) {
        context.cosmicDataStore.edit { prefs ->
            prefs[Keys.SFX_ENABLED] = enabled
        }
    }

    override suspend fun setAutoShootEnabled(enabled: Boolean) {
        context.cosmicDataStore.edit { prefs ->
            prefs[Keys.AUTO_SHOOT_ENABLED] = enabled
        }
    }

    override suspend fun unlockShip(shipId: ShipId, priceCoins: Int): Boolean {
        var unlockedNow = false
        context.cosmicDataStore.edit { prefs ->
            val currentCoins = prefs[Keys.COINS] ?: 0
            val currentUnlocked = prefs[Keys.UNLOCKED_SHIPS] ?: setOf(ShipId.NOVA.name)
            if (shipId.name in currentUnlocked) {
                prefs[Keys.SELECTED_SHIP] = shipId.name
                unlockedNow = true
            } else if (currentCoins >= priceCoins) {
                prefs[Keys.COINS] = currentCoins - priceCoins
                prefs[Keys.UNLOCKED_SHIPS] = currentUnlocked + shipId.name
                prefs[Keys.SELECTED_SHIP] = shipId.name
                unlockedNow = true
            }
        }
        return unlockedNow
    }

    override suspend fun selectShip(shipId: ShipId) {
        context.cosmicDataStore.edit { prefs ->
            val currentUnlocked = prefs[Keys.UNLOCKED_SHIPS] ?: setOf(ShipId.NOVA.name)
            if (shipId.name in currentUnlocked || ShipCatalog.byId(shipId).priceCoins == 0) {
                prefs[Keys.SELECTED_SHIP] = shipId.name
            }
        }
    }

    override suspend fun resetRecords() {
        context.cosmicDataStore.edit { prefs ->
            prefs[Keys.HIGH_SCORE] = 0
            prefs[Keys.BEST_SURVIVAL_MS] = 0L
            prefs[Keys.BEST_RUN_STARS] = 0
            prefs[Keys.TOTAL_STARS_LIFETIME] = 0
            prefs[Keys.TOTAL_MISSIONS_PLAYED] = 0
        }
    }
}
