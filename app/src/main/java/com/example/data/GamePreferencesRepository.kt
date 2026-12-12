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

data class CosmicRecords(
    val highScore: Int = 0,
    val bestSurvivalMs: Long = 0L,
    val bestRunStars: Int = 0,
    val totalStarsLifetime: Int = 0,
    val totalMissionsPlayed: Int = 0,
    val totalAsteroidsDestroyed: Int = 0,
    val totalBossesDefeated: Int = 0,
    val maxCampaignLevel: Int = 1,
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val autoShootEnabled: Boolean = false,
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
    val dailyBosses: Int = 0,
    val claimedDailyMissionIds: Set<String> = emptySet(),
    val claimedAchievements: Set<AchievementId> = emptySet(),
    val recentRewards: List<String> = emptyList()
)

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
        currentDayEpoch: Long
    ): Boolean

    suspend fun setMusicEnabled(enabled: Boolean)
    suspend fun setSfxEnabled(enabled: Boolean)
    suspend fun setAutoShootEnabled(enabled: Boolean)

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
        val BEST_RUN_STARS = intPreferencesKey("best_run_stars")
        val TOTAL_STARS_LIFETIME = intPreferencesKey("total_stars_lifetime")
        val TOTAL_MISSIONS_PLAYED = intPreferencesKey("total_missions_played")
        val TOTAL_ASTEROIDS_DESTROYED = intPreferencesKey("total_asteroids_destroyed")
        val TOTAL_BOSSES_DEFEATED = intPreferencesKey("total_bosses_defeated")
        val MAX_CAMPAIGN_LEVEL = intPreferencesKey("max_campaign_level")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
        val AUTO_SHOOT_ENABLED = booleanPreferencesKey("auto_shoot_enabled")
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
        val DAILY_BOSSES = intPreferencesKey("daily_bosses")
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
            bestRunStars = prefs[Keys.BEST_RUN_STARS] ?: 0,
            totalStarsLifetime = prefs[Keys.TOTAL_STARS_LIFETIME] ?: 0,
            totalMissionsPlayed = prefs[Keys.TOTAL_MISSIONS_PLAYED] ?: 0,
            totalAsteroidsDestroyed = prefs[Keys.TOTAL_ASTEROIDS_DESTROYED] ?: 0,
            totalBossesDefeated = prefs[Keys.TOTAL_BOSSES_DEFEATED] ?: 0,
            maxCampaignLevel = prefs[Keys.MAX_CAMPAIGN_LEVEL] ?: 1,
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
            sfxEnabled = prefs[Keys.SFX_ENABLED] ?: true,
            autoShootEnabled = prefs[Keys.AUTO_SHOOT_ENABLED] ?: false,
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
            dailyBosses = prefs[Keys.DAILY_BOSSES] ?: 0,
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
        currentDayEpoch: Long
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
            prefs[Keys.TOTAL_ASTEROIDS_DESTROYED] = (prefs[Keys.TOTAL_ASTEROIDS_DESTROYED] ?: 0) + asteroidsDestroyed
            prefs[Keys.TOTAL_BOSSES_DEFEATED] = (prefs[Keys.TOTAL_BOSSES_DEFEATED] ?: 0) + bossesDefeated
            prefs[Keys.MAX_CAMPAIGN_LEVEL] = maxOf(prefs[Keys.MAX_CAMPAIGN_LEVEL] ?: 1, campaignLevelReached)

            val safeCoins = coinsEarned.coerceAtLeast(0)
            prefs[Keys.COINS] = ((prefs[Keys.COINS] ?: 0) + safeCoins).coerceAtLeast(0)
            prefs[Keys.TOTAL_COINS_EARNED] = (prefs[Keys.TOTAL_COINS_EARNED] ?: 0) + safeCoins
            if (safeCoins > 0) {
                prefs[Keys.RECENT_REWARDS] = appendRewardLog(
                    prefs[Keys.RECENT_REWARDS],
                    "Mission Reward: +$safeCoins C"
                )
            }

            // Daily progress rollover if new day
            val storedEpoch = prefs[Keys.DAILY_EPOCH] ?: 0L
            if (storedEpoch != currentDayEpoch) {
                prefs[Keys.DAILY_EPOCH] = currentDayEpoch
                prefs[Keys.DAILY_ASTEROIDS] = asteroidsDestroyed
                prefs[Keys.DAILY_STARS] = starsCollected
                prefs[Keys.DAILY_BOSSES] = bossesDefeated
                prefs[Keys.CLAIMED_DAILY] = emptySet()
            } else {
                prefs[Keys.DAILY_ASTEROIDS] = (prefs[Keys.DAILY_ASTEROIDS] ?: 0) + asteroidsDestroyed
                prefs[Keys.DAILY_STARS] = (prefs[Keys.DAILY_STARS] ?: 0) + starsCollected
                prefs[Keys.DAILY_BOSSES] = (prefs[Keys.DAILY_BOSSES] ?: 0) + bossesDefeated
            }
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
        val spec = MissionCatalog.dailyMissions.firstOrNull { it.id == missionId } ?: return 0
        context.cosmicDataStore.edit { prefs ->
            val storedEpoch = prefs[Keys.DAILY_EPOCH] ?: 0L
            if (storedEpoch != currentDayEpoch) return@edit
            val claimed = prefs[Keys.CLAIMED_DAILY] ?: emptySet()
            if (missionId in claimed) return@edit // Prevent duplicate reward

            val progress = when (missionId) {
                "daily_asteroids" -> prefs[Keys.DAILY_ASTEROIDS] ?: 0
                "daily_stars" -> prefs[Keys.DAILY_STARS] ?: 0
                "daily_boss" -> prefs[Keys.DAILY_BOSSES] ?: 0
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
            if (achievement.name in claimed) return@edit // Prevent duplicate reward

            val progress = when (achievement) {
                AchievementId.FIRST_BLOOD -> prefs[Keys.TOTAL_ASTEROIDS_DESTROYED] ?: 0
                AchievementId.BOSS_SLAYER -> prefs[Keys.TOTAL_BOSSES_DEFEATED] ?: 0
                AchievementId.STAR_COLLECTOR -> prefs[Keys.TOTAL_STARS_LIFETIME] ?: 0
                AchievementId.SURVIVOR_60 -> ((prefs[Keys.BEST_SURVIVAL_MS] ?: 0L) / 1000L).toInt()
                AchievementId.FLEET_CAPTAIN -> (prefs[Keys.UNLOCKED_SHIPS] ?: setOf(ShipId.NOVA.name)).size
                AchievementId.MAX_ARMORY -> parseWeaponLevels(prefs[Keys.WEAPON_LEVELS]).values.maxOrNull() ?: 1
            }
            val targetNeeded = if (achievement == AchievementId.MAX_ARMORY) 3 else achievement.target
            if (progress >= targetNeeded) {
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
            prefs[Keys.BEST_RUN_STARS] = 0
            prefs[Keys.TOTAL_STARS_LIFETIME] = 0
            prefs[Keys.TOTAL_MISSIONS_PLAYED] = 0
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

    private fun appendRewardLog(existing: String?, entry: String): String {
        val current = existing?.split("|")?.filter { it.isNotBlank() }?.toMutableList() ?: mutableListOf()
        current.add(0, entry)
        return current.take(12).joinToString("|")
    }
}
