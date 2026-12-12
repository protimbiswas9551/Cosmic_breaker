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
import com.example.game.AchievementId
import com.example.game.EngineTrail
import com.example.game.MissionCatalog
import com.example.game.ShipCatalog
import com.example.game.ShipId
import com.example.game.ShipSkin
import com.example.game.WeaponType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cosmicDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cosmic_breaker_prefs"
)

data class CampaignClearResult(
    val coinsAwarded: Int,
    val isFirstClear: Boolean,
    val isNewHighScore: Boolean
)

data class CosmicRecords(
    val highScore: Int = 0,
    val bestSurvivalMs: Long = 0L,
    val totalSurvivalMs: Long = 0L,
    val bestRunStars: Int = 0,
    val totalStarsLifetime: Int = 0,
    val totalMissionsPlayed: Int = 0,
    val totalAsteroidsDestroyed: Int = 0,
    val totalBossesDefeated: Int = 0,
    val maxCampaignLevel: Int = 1,
    val bestComboMultiplier: Int = 1,
    val highestUnlockedCampaignLevel: Int = 1,
    val campaignStars: Map<Int, Int> = emptyMap(),
    val untouchableCleared: Boolean = false,
    val campaignCompleted: Boolean = false,
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val autoShootEnabled: Boolean = false,
    val screenShakeEnabled: Boolean = true,
    val coins: Int = 0,
    val totalCoinsEarned: Int = 0,
    val totalCoinsSpent: Int = 0,
    val unlockedShipIds: Set<ShipId> = setOf(ShipId.NOVA),
    val selectedShipId: ShipId = ShipId.NOVA,
    val unlockedSkins: Set<ShipSkin> = setOf(ShipSkin.CYBER_DEFAULT),
    val selectedSkin: ShipSkin = ShipSkin.CYBER_DEFAULT,
    val unlockedTrails: Set<EngineTrail> = setOf(EngineTrail.PLASMA_CYAN),
    val selectedTrail: EngineTrail = EngineTrail.PLASMA_CYAN,
    val weaponLevels: Map<WeaponType, Int> = mapOf(WeaponType.BASIC_LASER to 1),
    val equippedWeapon: WeaponType = WeaponType.BASIC_LASER,
    val dailyDayEpoch: Long = 0L,
    val dailyAsteroids: Int = 0,
    val dailyStars: Int = 0,
    val dailyBestScore: Int = 0,
    val dailyBosses: Int = 0,
    val dailyMatches: Int = 0,
    val dailyCoins: Int = 0,
    val claimedDailyMissionIds: Set<String> = emptySet(),
    val claimedAchievements: Set<AchievementId> = emptySet(),
    val recentRewards: List<String> = emptyList()
) {
    val totalCampaignStars: Int get() = campaignStars.values.sum()
    val completedCampaignLevelsCount: Int get() = campaignStars.count { it.value > 0 }

    fun dailyMissionProgress(missionId: String, currentDayEpoch: Long): Int {
        if (dailyDayEpoch != currentDayEpoch) return 0
        return when (missionId) {
            "daily_asteroids" -> dailyAsteroids
            "daily_stars" -> dailyStars
            "daily_score" -> dailyBestScore
            "daily_boss" -> dailyBosses
            "daily_matches" -> dailyMatches
            "daily_coins" -> dailyCoins
            else -> 0
        }
    }

    fun achievementProgress(ach: AchievementId): Int = when (ach) {
        AchievementId.FIRST_FLIGHT -> totalMissionsPlayed
        AchievementId.ASTEROID_HUNTER -> totalAsteroidsDestroyed
        AchievementId.STAR_COLLECTOR -> totalStarsLifetime
        AchievementId.SURVIVOR -> (totalSurvivalMs / 1000L).toInt()
        AchievementId.UNTOUCHABLE -> if (untouchableCleared) 1 else 0
        AchievementId.BOSS_SLAYER -> totalBossesDefeated
        AchievementId.WEAPON_MASTER -> weaponLevels.values.maxOrNull() ?: 1
        AchievementId.MILLIONAIRE -> totalCoinsEarned
        AchievementId.GALACTIC_CHAMPION -> if (campaignCompleted) 1 else 0
    }

    fun readyRewardsCount(currentDayEpoch: Long): Int {
        val dailyReady = MissionCatalog.dailyMissionsForEpoch(currentDayEpoch).count { spec ->
            val claimed = dailyDayEpoch == currentDayEpoch && spec.id in claimedDailyMissionIds
            !claimed && dailyMissionProgress(spec.id, currentDayEpoch) >= spec.target
        }
        val achReady = AchievementId.entries.count { ach ->
            ach !in claimedAchievements && achievementProgress(ach) >= ach.target
        }
        return dailyReady + achReady
    }
}

interface RecordsRepository {
    val recordsFlow: Flow<CosmicRecords>

    suspend fun recordMissionResult(
        score: Int,
        starsCollected: Int,
        survivalMs: Long,
        coinsEarned: Int,
        asteroidsDestroyed: Int,
        bossesDefeated: Int,
        campaignLevelReached: Int,
        currentDayEpoch: Long,
        maxComboMultiplier: Int = 1
    ): Boolean

    suspend fun recordCampaignVictory(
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
    ): CampaignClearResult

    suspend fun setMusicEnabled(enabled: Boolean)
    suspend fun setSfxEnabled(enabled: Boolean)
    suspend fun setAutoShootEnabled(enabled: Boolean)
    suspend fun setScreenShakeEnabled(enabled: Boolean)

    suspend fun unlockShip(shipId: ShipId, priceCoins: Int): Boolean
    suspend fun selectShip(shipId: ShipId)

    suspend fun unlockSkin(skin: ShipSkin): Boolean
    suspend fun selectSkin(skin: ShipSkin)

    suspend fun unlockTrail(trail: EngineTrail): Boolean
    suspend fun selectTrail(trail: EngineTrail)

    suspend fun unlockOrUpgradeWeapon(weapon: WeaponType): Boolean
    suspend fun selectWeapon(weapon: WeaponType)

    suspend fun claimDailyMission(missionId: String, currentDayEpoch: Long): Int
    suspend fun claimAchievement(achievement: AchievementId): Int

    suspend fun resetRecords()
}

class DataStoreRecordsRepository(
    private val context: Context
) : RecordsRepository {

    private object Keys {
        val HIGH_SCORE = intPreferencesKey("high_score")
        val BEST_SURVIVAL_MS = longPreferencesKey("best_survival_ms")
        val TOTAL_SURVIVAL_MS = longPreferencesKey("total_survival_ms")
        val BEST_RUN_STARS = intPreferencesKey("best_run_stars")
        val TOTAL_STARS_LIFETIME = intPreferencesKey("total_stars_lifetime")
        val TOTAL_MISSIONS_PLAYED = intPreferencesKey("total_missions_played")
        val TOTAL_ASTEROIDS_DESTROYED = intPreferencesKey("total_asteroids_destroyed")
        val TOTAL_BOSSES_DEFEATED = intPreferencesKey("total_bosses_defeated")
        val MAX_CAMPAIGN_LEVEL = intPreferencesKey("max_campaign_level")
        val BEST_COMBO_MULT = intPreferencesKey("best_combo_multiplier")
        val HIGHEST_UNLOCKED_CAMPAIGN = intPreferencesKey("highest_unlocked_campaign")
        val CAMPAIGN_STARS_CSV = stringPreferencesKey("campaign_stars_csv")
        val UNTOUCHABLE_CLEARED = booleanPreferencesKey("untouchable_cleared")
        val CAMPAIGN_COMPLETED = booleanPreferencesKey("campaign_completed")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
        val AUTO_SHOOT_ENABLED = booleanPreferencesKey("auto_shoot_enabled")
        val SCREEN_SHAKE_ENABLED = booleanPreferencesKey("screen_shake_enabled")
        val COINS = intPreferencesKey("cosmic_coins")
        val TOTAL_COINS_EARNED = intPreferencesKey("total_coins_earned")
        val TOTAL_COINS_SPENT = intPreferencesKey("total_coins_spent")
        val UNLOCKED_SHIPS = stringSetPreferencesKey("unlocked_ships")
        val SELECTED_SHIP = stringPreferencesKey("selected_ship")
        val UNLOCKED_SKINS = stringSetPreferencesKey("unlocked_skins")
        val SELECTED_SKIN = stringPreferencesKey("selected_skin")
        val UNLOCKED_TRAILS = stringSetPreferencesKey("unlocked_trails")
        val SELECTED_TRAIL = stringPreferencesKey("selected_trail")
        val WEAPON_LEVELS = stringPreferencesKey("weapon_levels_csv")
        val EQUIPPED_WEAPON = stringPreferencesKey("equipped_weapon")
        val DAILY_EPOCH = longPreferencesKey("daily_epoch")
        val DAILY_ASTEROIDS = intPreferencesKey("daily_asteroids")
        val DAILY_STARS = intPreferencesKey("daily_stars")
        val DAILY_BEST_SCORE = intPreferencesKey("daily_best_score")
        val DAILY_BOSSES = intPreferencesKey("daily_bosses")
        val DAILY_MATCHES = intPreferencesKey("daily_matches")
        val DAILY_COINS = intPreferencesKey("daily_coins")
        val CLAIMED_DAILY = stringSetPreferencesKey("claimed_daily_missions")
        val CLAIMED_ACHIEVEMENTS = stringSetPreferencesKey("claimed_achievements")
        val RECENT_REWARDS = stringPreferencesKey("recent_rewards_log")
    }

    override val recordsFlow: Flow<CosmicRecords> = context.cosmicDataStore.data.map { prefs ->
        val unlockedShips = (prefs[Keys.UNLOCKED_SHIPS] ?: setOf(ShipId.NOVA.name))
            .mapNotNull { name -> ShipId.entries.firstOrNull { it.name == name } }
            .toSet()
            .ifEmpty { setOf(ShipId.NOVA) }

        val selectedShip = ShipId.entries.firstOrNull { it.name == prefs[Keys.SELECTED_SHIP] }
            ?.takeIf { it in unlockedShips } ?: ShipId.NOVA

        val unlockedSkins = (prefs[Keys.UNLOCKED_SKINS] ?: setOf(ShipSkin.CYBER_DEFAULT.name))
            .mapNotNull { name -> ShipSkin.entries.firstOrNull { it.name == name } }
            .toSet()
            .ifEmpty { setOf(ShipSkin.CYBER_DEFAULT) }

        val selectedSkin = ShipSkin.entries.firstOrNull { it.name == prefs[Keys.SELECTED_SKIN] }
            ?.takeIf { it in unlockedSkins } ?: ShipSkin.CYBER_DEFAULT

        val unlockedTrails = (prefs[Keys.UNLOCKED_TRAILS] ?: setOf(EngineTrail.PLASMA_CYAN.name))
            .mapNotNull { name -> EngineTrail.entries.firstOrNull { it.name == name } }
            .toSet()
            .ifEmpty { setOf(EngineTrail.PLASMA_CYAN) }

        val selectedTrail = EngineTrail.entries.firstOrNull { it.name == prefs[Keys.SELECTED_TRAIL] }
            ?.takeIf { it in unlockedTrails } ?: EngineTrail.PLASMA_CYAN

        val weaponLevels = parseWeaponLevels(prefs[Keys.WEAPON_LEVELS])
        val equippedWeapon = WeaponType.entries.firstOrNull { it.name == prefs[Keys.EQUIPPED_WEAPON] }
            ?.takeIf { (weaponLevels[it] ?: 0) >= 1 } ?: WeaponType.BASIC_LASER

        val claimedAch = (prefs[Keys.CLAIMED_ACHIEVEMENTS] ?: emptySet())
            .mapNotNull { name -> AchievementId.entries.firstOrNull { it.name == name } }
            .toSet()

        val recentRewards = prefs[Keys.RECENT_REWARDS]
            ?.split("|")
            ?.filter { it.isNotBlank() }
            ?: emptyList()

        CosmicRecords(
            highScore = prefs[Keys.HIGH_SCORE] ?: 0,
            bestSurvivalMs = prefs[Keys.BEST_SURVIVAL_MS] ?: 0L,
            totalSurvivalMs = prefs[Keys.TOTAL_SURVIVAL_MS] ?: 0L,
            bestRunStars = prefs[Keys.BEST_RUN_STARS] ?: 0,
            totalStarsLifetime = prefs[Keys.TOTAL_STARS_LIFETIME] ?: 0,
            totalMissionsPlayed = prefs[Keys.TOTAL_MISSIONS_PLAYED] ?: 0,
            totalAsteroidsDestroyed = prefs[Keys.TOTAL_ASTEROIDS_DESTROYED] ?: 0,
            totalBossesDefeated = prefs[Keys.TOTAL_BOSSES_DEFEATED] ?: 0,
            maxCampaignLevel = prefs[Keys.MAX_CAMPAIGN_LEVEL] ?: 1,
            bestComboMultiplier = prefs[Keys.BEST_COMBO_MULT] ?: 1,
            highestUnlockedCampaignLevel = (prefs[Keys.HIGHEST_UNLOCKED_CAMPAIGN] ?: 1).coerceIn(1, 10),
            campaignStars = parseCampaignStars(prefs[Keys.CAMPAIGN_STARS_CSV]),
            untouchableCleared = prefs[Keys.UNTOUCHABLE_CLEARED] ?: false,
            campaignCompleted = prefs[Keys.CAMPAIGN_COMPLETED] ?: false,
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
            sfxEnabled = prefs[Keys.SFX_ENABLED] ?: true,
            autoShootEnabled = prefs[Keys.AUTO_SHOOT_ENABLED] ?: false,
            screenShakeEnabled = prefs[Keys.SCREEN_SHAKE_ENABLED] ?: true,
            coins = prefs[Keys.COINS] ?: 0,
            totalCoinsEarned = prefs[Keys.TOTAL_COINS_EARNED] ?: 0,
            totalCoinsSpent = prefs[Keys.TOTAL_COINS_SPENT] ?: 0,
            unlockedShipIds = unlockedShips,
            selectedShipId = selectedShip,
            unlockedSkins = unlockedSkins,
            selectedSkin = selectedSkin,
            unlockedTrails = unlockedTrails,
            selectedTrail = selectedTrail,
            weaponLevels = weaponLevels,
            equippedWeapon = equippedWeapon,
            dailyDayEpoch = prefs[Keys.DAILY_EPOCH] ?: 0L,
            dailyAsteroids = prefs[Keys.DAILY_ASTEROIDS] ?: 0,
            dailyStars = prefs[Keys.DAILY_STARS] ?: 0,
            dailyBestScore = prefs[Keys.DAILY_BEST_SCORE] ?: 0,
            dailyBosses = prefs[Keys.DAILY_BOSSES] ?: 0,
            dailyMatches = prefs[Keys.DAILY_MATCHES] ?: 0,
            dailyCoins = prefs[Keys.DAILY_COINS] ?: 0,
            claimedDailyMissionIds = prefs[Keys.CLAIMED_DAILY] ?: emptySet(),
            claimedAchievements = claimedAch,
            recentRewards = recentRewards
        )
    }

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
        var isNewHigh = false
        context.cosmicDataStore.edit { prefs ->
            isNewHigh = applyRunStatsToPrefs(
                prefs = prefs,
                score = score,
                starsCollected = starsCollected,
                survivalMs = survivalMs,
                totalCoinsToAdd = coinsEarned.coerceAtLeast(0),
                asteroidsDestroyed = asteroidsDestroyed,
                bossesDefeated = bossesDefeated,
                campaignLevelReached = campaignLevelReached,
                maxComboMultiplier = maxComboMultiplier,
                currentDayEpoch = currentDayEpoch,
                rewardLabel = if (coinsEarned > 0) "Mission Reward: +$coinsEarned C" else null
            )
        }
        return isNewHigh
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
        var completionBonus = 0
        var isFirstClear = false
        var isNewHigh = false

        context.cosmicDataStore.edit { prefs ->
            val starsMap = parseCampaignStars(prefs[Keys.CAMPAIGN_STARS_CSV]).toMutableMap()
            val prevStars = starsMap[levelNumber] ?: 0
            isFirstClear = prevStars == 0
            starsMap[levelNumber] = maxOf(prevStars, starsEarned.coerceIn(1, 3))
            prefs[Keys.CAMPAIGN_STARS_CSV] = serializeCampaignStars(starsMap)

            val prevUnlocked = prefs[Keys.HIGHEST_UNLOCKED_CAMPAIGN] ?: 1
            prefs[Keys.HIGHEST_UNLOCKED_CAMPAIGN] = maxOf(prevUnlocked, (levelNumber + 1).coerceAtMost(10))

            if (damageTaken == 0) {
                prefs[Keys.UNTOUCHABLE_CLEARED] = true
            }
            if (levelNumber >= 10) {
                prefs[Keys.CAMPAIGN_COMPLETED] = true
            }

            completionBonus = if (isFirstClear) {
                baseRewardCoins
            } else {
                (baseRewardCoins / 3).coerceAtLeast(10)
            }
            val totalCoins = coinsEarnedInRun.coerceAtLeast(0) + completionBonus

            isNewHigh = applyRunStatsToPrefs(
                prefs = prefs,
                score = score,
                starsCollected = starsCollected,
                survivalMs = survivalMs,
                totalCoinsToAdd = totalCoins,
                asteroidsDestroyed = asteroidsDestroyed,
                bossesDefeated = bossesDefeated,
                campaignLevelReached = levelNumber,
                maxComboMultiplier = maxComboMultiplier,
                currentDayEpoch = currentDayEpoch,
                rewardLabel = "Level $levelNumber Clear (${starsEarned}★): +$totalCoins C"
            )
        }
        return CampaignClearResult(
            coinsAwarded = completionBonus,
            isFirstClear = isFirstClear,
            isNewHighScore = isNewHigh
        )
    }

    private fun applyRunStatsToPrefs(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        score: Int,
        starsCollected: Int,
        survivalMs: Long,
        totalCoinsToAdd: Int,
        asteroidsDestroyed: Int,
        bossesDefeated: Int,
        campaignLevelReached: Int,
        maxComboMultiplier: Int,
        currentDayEpoch: Long,
        rewardLabel: String?
    ): Boolean {
        var isNewHigh = false
        val currentHigh = prefs[Keys.HIGH_SCORE] ?: 0
        if (score > currentHigh) {
            prefs[Keys.HIGH_SCORE] = score
            isNewHigh = score > 0
        }
        val currentBestTime = prefs[Keys.BEST_SURVIVAL_MS] ?: 0L
        if (survivalMs > currentBestTime) {
            prefs[Keys.BEST_SURVIVAL_MS] = survivalMs
        }
        prefs[Keys.TOTAL_SURVIVAL_MS] = (prefs[Keys.TOTAL_SURVIVAL_MS] ?: 0L) + survivalMs.coerceAtLeast(0L)

        val currentBestStars = prefs[Keys.BEST_RUN_STARS] ?: 0
        if (starsCollected > currentBestStars) {
            prefs[Keys.BEST_RUN_STARS] = starsCollected
        }
        prefs[Keys.TOTAL_STARS_LIFETIME] = (prefs[Keys.TOTAL_STARS_LIFETIME] ?: 0) + starsCollected
        prefs[Keys.TOTAL_MISSIONS_PLAYED] = (prefs[Keys.TOTAL_MISSIONS_PLAYED] ?: 0) + 1
        prefs[Keys.TOTAL_ASTEROIDS_DESTROYED] = (prefs[Keys.TOTAL_ASTEROIDS_DESTROYED] ?: 0) + asteroidsDestroyed
        prefs[Keys.TOTAL_BOSSES_DEFEATED] = (prefs[Keys.TOTAL_BOSSES_DEFEATED] ?: 0) + bossesDefeated
        prefs[Keys.MAX_CAMPAIGN_LEVEL] = maxOf(prefs[Keys.MAX_CAMPAIGN_LEVEL] ?: 1, campaignLevelReached)
        prefs[Keys.BEST_COMBO_MULT] = maxOf(prefs[Keys.BEST_COMBO_MULT] ?: 1, maxComboMultiplier)

        val safeCoins = totalCoinsToAdd.coerceAtLeast(0)
        prefs[Keys.COINS] = ((prefs[Keys.COINS] ?: 0) + safeCoins).coerceAtLeast(0)
        prefs[Keys.TOTAL_COINS_EARNED] = (prefs[Keys.TOTAL_COINS_EARNED] ?: 0) + safeCoins
        if (rewardLabel != null && safeCoins > 0) {
            prefs[Keys.RECENT_REWARDS] = appendRewardLog(prefs[Keys.RECENT_REWARDS], rewardLabel)
        }

        val storedEpoch = prefs[Keys.DAILY_EPOCH] ?: 0L
        if (storedEpoch != currentDayEpoch) {
            prefs[Keys.DAILY_EPOCH] = currentDayEpoch
            prefs[Keys.DAILY_ASTEROIDS] = asteroidsDestroyed
            prefs[Keys.DAILY_STARS] = starsCollected
            prefs[Keys.DAILY_BEST_SCORE] = score
            prefs[Keys.DAILY_BOSSES] = bossesDefeated
            prefs[Keys.DAILY_MATCHES] = 1
            prefs[Keys.DAILY_COINS] = safeCoins
            prefs[Keys.CLAIMED_DAILY] = emptySet()
        } else {
            prefs[Keys.DAILY_ASTEROIDS] = (prefs[Keys.DAILY_ASTEROIDS] ?: 0) + asteroidsDestroyed
            prefs[Keys.DAILY_STARS] = (prefs[Keys.DAILY_STARS] ?: 0) + starsCollected
            prefs[Keys.DAILY_BEST_SCORE] = maxOf(prefs[Keys.DAILY_BEST_SCORE] ?: 0, score)
            prefs[Keys.DAILY_BOSSES] = (prefs[Keys.DAILY_BOSSES] ?: 0) + bossesDefeated
            prefs[Keys.DAILY_MATCHES] = (prefs[Keys.DAILY_MATCHES] ?: 0) + 1
            prefs[Keys.DAILY_COINS] = (prefs[Keys.DAILY_COINS] ?: 0) + safeCoins
        }
        return isNewHigh
    }

    override suspend fun setMusicEnabled(enabled: Boolean) {
        context.cosmicDataStore.edit { it[Keys.MUSIC_ENABLED] = enabled }
    }

    override suspend fun setSfxEnabled(enabled: Boolean) {
        context.cosmicDataStore.edit { it[Keys.SFX_ENABLED] = enabled }
    }

    override suspend fun setAutoShootEnabled(enabled: Boolean) {
        context.cosmicDataStore.edit { it[Keys.AUTO_SHOOT_ENABLED] = enabled }
    }

    override suspend fun setScreenShakeEnabled(enabled: Boolean) {
        context.cosmicDataStore.edit { it[Keys.SCREEN_SHAKE_ENABLED] = enabled }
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
                prefs[Keys.TOTAL_COINS_SPENT] = (prefs[Keys.TOTAL_COINS_SPENT] ?: 0) + priceCoins
                prefs[Keys.UNLOCKED_SHIPS] = currentUnlocked + shipId.name
                prefs[Keys.SELECTED_SHIP] = shipId.name
                prefs[Keys.RECENT_REWARDS] = appendRewardLog(
                    prefs[Keys.RECENT_REWARDS],
                    "Unlocked ${shipId.name} (-$priceCoins C)"
                )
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

    override suspend fun unlockSkin(skin: ShipSkin): Boolean {
        var success = false
        context.cosmicDataStore.edit { prefs ->
            val coins = prefs[Keys.COINS] ?: 0
            val unlocked = prefs[Keys.UNLOCKED_SKINS] ?: setOf(ShipSkin.CYBER_DEFAULT.name)
            if (skin.name in unlocked) {
                prefs[Keys.SELECTED_SKIN] = skin.name
                success = true
            } else if (coins >= skin.priceCoins) {
                prefs[Keys.COINS] = coins - skin.priceCoins
                prefs[Keys.TOTAL_COINS_SPENT] = (prefs[Keys.TOTAL_COINS_SPENT] ?: 0) + skin.priceCoins
                prefs[Keys.UNLOCKED_SKINS] = unlocked + skin.name
                prefs[Keys.SELECTED_SKIN] = skin.name
                prefs[Keys.RECENT_REWARDS] = appendRewardLog(
                    prefs[Keys.RECENT_REWARDS],
                    "Skin ${skin.displayName} (-${skin.priceCoins} C)"
                )
                success = true
            }
        }
        return success
    }

    override suspend fun selectSkin(skin: ShipSkin) {
        context.cosmicDataStore.edit { prefs ->
            val unlocked = prefs[Keys.UNLOCKED_SKINS] ?: setOf(ShipSkin.CYBER_DEFAULT.name)
            if (skin.name in unlocked || skin.priceCoins == 0) {
                prefs[Keys.SELECTED_SKIN] = skin.name
            }
        }
    }

    override suspend fun unlockTrail(trail: EngineTrail): Boolean {
        var success = false
        context.cosmicDataStore.edit { prefs ->
            val coins = prefs[Keys.COINS] ?: 0
            val unlocked = prefs[Keys.UNLOCKED_TRAILS] ?: setOf(EngineTrail.PLASMA_CYAN.name)
            if (trail.name in unlocked) {
                prefs[Keys.SELECTED_TRAIL] = trail.name
                success = true
            } else if (coins >= trail.priceCoins) {
                prefs[Keys.COINS] = coins - trail.priceCoins
                prefs[Keys.TOTAL_COINS_SPENT] = (prefs[Keys.TOTAL_COINS_SPENT] ?: 0) + trail.priceCoins
                prefs[Keys.UNLOCKED_TRAILS] = unlocked + trail.name
                prefs[Keys.SELECTED_TRAIL] = trail.name
                prefs[Keys.RECENT_REWARDS] = appendRewardLog(
                    prefs[Keys.RECENT_REWARDS],
                    "Trail ${trail.displayName} (-${trail.priceCoins} C)"
                )
                success = true
            }
        }
        return success
    }

    override suspend fun selectTrail(trail: EngineTrail) {
        context.cosmicDataStore.edit { prefs ->
            val unlocked = prefs[Keys.UNLOCKED_TRAILS] ?: setOf(EngineTrail.PLASMA_CYAN.name)
            if (trail.name in unlocked || trail.priceCoins == 0) {
                prefs[Keys.SELECTED_TRAIL] = trail.name
            }
        }
    }

    override suspend fun unlockOrUpgradeWeapon(weapon: WeaponType): Boolean {
        var success = false
        context.cosmicDataStore.edit { prefs ->
            val levels = parseWeaponLevels(prefs[Keys.WEAPON_LEVELS]).toMutableMap()
            val curLv = levels[weapon] ?: 0
            val cost = if (curLv == 0) weapon.unlockPrice else weapon.upgradeCostForNextLevel(curLv)
            val coins = prefs[Keys.COINS] ?: 0
            if (cost != null && coins >= cost) {
                val nextLv = (curLv + 1).coerceAtMost(3)
                levels[weapon] = nextLv
                prefs[Keys.COINS] = coins - cost
                prefs[Keys.TOTAL_COINS_SPENT] = (prefs[Keys.TOTAL_COINS_SPENT] ?: 0) + cost
                prefs[Keys.WEAPON_LEVELS] = serializeWeaponLevels(levels)
                prefs[Keys.EQUIPPED_WEAPON] = weapon.name
                val action = if (curLv == 0) "Unlocked" else "Upgraded Lv.$nextLv"
                prefs[Keys.RECENT_REWARDS] = appendRewardLog(
                    prefs[Keys.RECENT_REWARDS],
                    "$action ${weapon.displayName} (-$cost C)"
                )
                success = true
            }
        }
        return success
    }

    override suspend fun selectWeapon(weapon: WeaponType) {
        context.cosmicDataStore.edit { prefs ->
            val levels = parseWeaponLevels(prefs[Keys.WEAPON_LEVELS])
            if ((levels[weapon] ?: 0) >= 1) {
                prefs[Keys.EQUIPPED_WEAPON] = weapon.name
            }
        }
    }

    override suspend fun claimDailyMission(missionId: String, currentDayEpoch: Long): Int {
        var awarded = 0
        val activeMissions = MissionCatalog.dailyMissionsForEpoch(currentDayEpoch)
        val spec = activeMissions.firstOrNull { it.id == missionId } ?: return 0
        context.cosmicDataStore.edit { prefs ->
            val storedEpoch = prefs[Keys.DAILY_EPOCH] ?: 0L
            if (storedEpoch != currentDayEpoch) return@edit
            val claimed = prefs[Keys.CLAIMED_DAILY] ?: emptySet()
            if (missionId in claimed) return@edit

            val progress = when (missionId) {
                "daily_asteroids" -> prefs[Keys.DAILY_ASTEROIDS] ?: 0
                "daily_stars" -> prefs[Keys.DAILY_STARS] ?: 0
                "daily_score" -> prefs[Keys.DAILY_BEST_SCORE] ?: 0
                "daily_boss" -> prefs[Keys.DAILY_BOSSES] ?: 0
                "daily_matches" -> prefs[Keys.DAILY_MATCHES] ?: 0
                "daily_coins" -> prefs[Keys.DAILY_COINS] ?: 0
                else -> 0
            }
            if (progress >= spec.target) {
                awarded = spec.rewardCoins
                prefs[Keys.CLAIMED_DAILY] = claimed + missionId
                prefs[Keys.COINS] = (prefs[Keys.COINS] ?: 0) + awarded
                prefs[Keys.TOTAL_COINS_EARNED] = (prefs[Keys.TOTAL_COINS_EARNED] ?: 0) + awarded
                prefs[Keys.RECENT_REWARDS] = appendRewardLog(
                    prefs[Keys.RECENT_REWARDS],
                    "Daily: ${spec.title} (+$awarded C)"
                )
            }
        }
        return awarded
    }

    override suspend fun claimAchievement(achievement: AchievementId): Int {
        var awarded = 0
        context.cosmicDataStore.edit { prefs ->
            val claimed = prefs[Keys.CLAIMED_ACHIEVEMENTS] ?: emptySet()
            if (achievement.name in claimed) return@edit

            val progress = when (achievement) {
                AchievementId.FIRST_FLIGHT -> prefs[Keys.TOTAL_MISSIONS_PLAYED] ?: 0
                AchievementId.ASTEROID_HUNTER -> prefs[Keys.TOTAL_ASTEROIDS_DESTROYED] ?: 0
                AchievementId.STAR_COLLECTOR -> prefs[Keys.TOTAL_STARS_LIFETIME] ?: 0
                AchievementId.SURVIVOR -> ((prefs[Keys.TOTAL_SURVIVAL_MS] ?: 0L) / 1000L).toInt()
                AchievementId.UNTOUCHABLE -> if (prefs[Keys.UNTOUCHABLE_CLEARED] == true) 1 else 0
                AchievementId.BOSS_SLAYER -> prefs[Keys.TOTAL_BOSSES_DEFEATED] ?: 0
                AchievementId.WEAPON_MASTER -> parseWeaponLevels(prefs[Keys.WEAPON_LEVELS]).values.maxOrNull() ?: 1
                AchievementId.MILLIONAIRE -> prefs[Keys.TOTAL_COINS_EARNED] ?: 0
                AchievementId.GALACTIC_CHAMPION -> if (prefs[Keys.CAMPAIGN_COMPLETED] == true) 1 else 0
            }
            if (progress >= achievement.target) {
                awarded = achievement.rewardCoins
                prefs[Keys.CLAIMED_ACHIEVEMENTS] = claimed + achievement.name
                prefs[Keys.COINS] = (prefs[Keys.COINS] ?: 0) + awarded
                prefs[Keys.TOTAL_COINS_EARNED] = (prefs[Keys.TOTAL_COINS_EARNED] ?: 0) + awarded
                prefs[Keys.RECENT_REWARDS] = appendRewardLog(
                    prefs[Keys.RECENT_REWARDS],
                    "Achievement: ${achievement.title} (+$awarded C)"
                )
            }
        }
        return awarded
    }

    override suspend fun resetRecords() {
        context.cosmicDataStore.edit { prefs ->
            prefs[Keys.HIGH_SCORE] = 0
            prefs[Keys.BEST_SURVIVAL_MS] = 0L
            prefs[Keys.TOTAL_SURVIVAL_MS] = 0L
            prefs[Keys.BEST_RUN_STARS] = 0
            prefs[Keys.TOTAL_STARS_LIFETIME] = 0
            prefs[Keys.TOTAL_MISSIONS_PLAYED] = 0
            prefs[Keys.BEST_COMBO_MULT] = 1
        }
    }

    private fun parseWeaponLevels(raw: String?): Map<WeaponType, Int> {
        val result = mutableMapOf(WeaponType.BASIC_LASER to 1)
        if (raw.isNullOrBlank()) return result
        raw.split(",").forEach { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val type = WeaponType.entries.firstOrNull { it.name == parts[0] }
                val lv = parts[1].toIntOrNull()?.coerceIn(1, 3)
                if (type != null && lv != null) {
                    result[type] = lv
                }
            }
        }
        return result
    }

    private fun serializeWeaponLevels(map: Map<WeaponType, Int>): String =
        map.entries.joinToString(",") { "${it.key.name}:${it.value}" }

    private fun parseCampaignStars(raw: String?): Map<Int, Int> {
        val result = mutableMapOf<Int, Int>()
        if (raw.isNullOrBlank()) return result
        raw.split(",").forEach { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val lv = parts[0].toIntOrNull()
                val stars = parts[1].toIntOrNull()?.coerceIn(0, 3)
                if (lv != null && stars != null) {
                    result[lv] = stars
                }
            }
        }
        return result
    }

    private fun serializeCampaignStars(map: Map<Int, Int>): String =
        map.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" }

    private fun appendRewardLog(existing: String?, entry: String): String {
        val current = existing?.split("|")?.filter { it.isNotBlank() }?.toMutableList() ?: mutableListOf()
        current.add(0, entry)
        return current.take(12).joinToString("|")
    }
}
