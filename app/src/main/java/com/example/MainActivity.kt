package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.CosmicViewModel
import com.example.game.ScreenRoute
import com.example.ui.screens.CampaignMapScreen
import com.example.ui.screens.GameplayScreen
import com.example.ui.screens.HighScoreScreen
import com.example.ui.screens.HowToPlayScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.RewardsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SpaceshipHangarScreen
import com.example.ui.screens.WeaponArmoryScreen
import com.example.ui.theme.CosmicBreakerTheme
import com.example.ui.theme.SpaceVoidBlack

class MainActivity : ComponentActivity() {

    private val viewModel: CosmicViewModel by viewModels {
        CosmicViewModel.factory(application)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            CosmicBreakerTheme {
                CosmicBreakerApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun CosmicBreakerApp(viewModel: CosmicViewModel) {
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val world by viewModel.worldState.collectAsStateWithLifecycle()
    val records by viewModel.records.collectAsStateWithLifecycle()
    val rewardCelebration by viewModel.rewardCelebration.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onAppForegroundChanged(true)
                Lifecycle.Event.ON_PAUSE -> viewModel.onAppForegroundChanged(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        var lastFrameNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { frameNanos ->
                val dtSec = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastFrameNanos = frameNanos
                viewModel.onFrameTick(dtSec)
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = SpaceVoidBlack
    ) {
        Crossfade(
            targetState = currentScreen,
            animationSpec = tween(durationMillis = 260),
            label = "screenCrossfade"
        ) { screen ->
            val dayEpoch = viewModel.currentDayEpoch()
            when (screen) {
                ScreenRoute.MAIN_MENU -> MainMenuScreen(
                    world = world,
                    highScore = records.highScore,
                    coins = records.coins,
                    campaignStars = records.totalCampaignStars,
                    readyRewardsCount = records.readyRewardsCount(dayEpoch),
                    onPlayNow = { viewModel.startMission() },
                    onCampaign = { viewModel.navigateTo(ScreenRoute.CAMPAIGN_MAP) },
                    onSpaceships = { viewModel.navigateTo(ScreenRoute.SPACESHIP_HANGAR) },
                    onWeapons = { viewModel.navigateTo(ScreenRoute.WEAPON_ARMORY) },
                    onRewards = { viewModel.navigateTo(ScreenRoute.REWARDS) },
                    onHowToPlay = { viewModel.navigateTo(ScreenRoute.HOW_TO_PLAY) },
                    onSettings = { viewModel.navigateTo(ScreenRoute.SETTINGS) },
                    onHighScore = { viewModel.navigateTo(ScreenRoute.HIGH_SCORE) }
                )

                ScreenRoute.CAMPAIGN_MAP -> CampaignMapScreen(
                    world = world,
                    records = records,
                    onLaunchLevel = viewModel::startCampaignLevel,
                    onBack = { viewModel.navigateTo(ScreenRoute.MAIN_MENU) }
                )

                ScreenRoute.GAMEPLAY -> GameplayScreen(
                    world = world,
                    bestScore = records.highScore,
                    autoShootEnabled = records.autoShootEnabled,
                    screenShakeEnabled = records.screenShakeEnabled,
                    onViewportChanged = viewModel::updateViewportSize,
                    onShipDragDeltaPx = viewModel::onShipDragDeltaPx,
                    onShootHeld = viewModel::setShootHeld,
                    onShootTap = viewModel::triggerShootTap,
                    onPause = viewModel::pauseMission,
                    onResume = viewModel::resumeMission,
                    onRestart = viewModel::restartMission,
                    onNextCampaignLevel = viewModel::startNextCampaignLevel,
                    onOpenCampaignMap = { viewModel.navigateTo(ScreenRoute.CAMPAIGN_MAP) },
                    onMainMenu = { viewModel.navigateTo(ScreenRoute.MAIN_MENU) }
                )

                ScreenRoute.SPACESHIP_HANGAR -> SpaceshipHangarScreen(
                    world = world,
                    records = records,
                    onSelectShip = viewModel::selectShip,
                    onUnlockShip = viewModel::unlockShip,
                    onSelectSkin = viewModel::selectSkin,
                    onUnlockSkin = viewModel::unlockSkin,
                    onSelectTrail = viewModel::selectTrail,
                    onUnlockTrail = viewModel::unlockTrail,
                    onBack = { viewModel.navigateTo(ScreenRoute.MAIN_MENU) }
                )

                ScreenRoute.WEAPON_ARMORY -> WeaponArmoryScreen(
                    world = world,
                    records = records,
                    onSelectWeapon = viewModel::selectWeapon,
                    onUnlockOrUpgradeWeapon = viewModel::unlockOrUpgradeWeapon,
                    onBack = { viewModel.navigateTo(ScreenRoute.MAIN_MENU) }
                )

                ScreenRoute.REWARDS -> RewardsScreen(
                    world = world,
                    records = records,
                    currentDayEpoch = dayEpoch,
                    rewardCelebration = rewardCelebration,
                    onClaimDailyMission = viewModel::claimDailyMission,
                    onClaimAchievement = viewModel::claimAchievement,
                    onDismissCelebration = viewModel::dismissRewardCelebration,
                    onBack = { viewModel.navigateTo(ScreenRoute.MAIN_MENU) }
                )

                ScreenRoute.HOW_TO_PLAY -> HowToPlayScreen(
                    world = world,
                    onBack = { viewModel.navigateTo(ScreenRoute.MAIN_MENU) },
                    onPlayNow = { viewModel.startMission() }
                )

                ScreenRoute.SETTINGS -> SettingsScreen(
                    world = world,
                    records = records,
                    onToggleMusic = viewModel::setMusicEnabled,
                    onToggleSfx = viewModel::setSfxEnabled,
                    onToggleAutoShoot = viewModel::setAutoShootEnabled,
                    onToggleShake = viewModel::setScreenShakeEnabled,
                    onResetRecords = viewModel::resetRecords,
                    onBack = { viewModel.navigateTo(ScreenRoute.MAIN_MENU) }
                )

                ScreenRoute.HIGH_SCORE -> HighScoreScreen(
                    world = world,
                    records = records,
                    onPlayNow = { viewModel.startMission() },
                    onBack = { viewModel.navigateTo(ScreenRoute.MAIN_MENU) }
                )
            }
        }
    }
}
