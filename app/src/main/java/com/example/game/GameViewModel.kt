package com.example.game

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioController
import com.example.audio.CosmicAudioEngine
import com.example.audio.SoundEffect
import com.example.data.CosmicRecords
import com.example.data.DataStoreRecordsRepository
import com.example.data.RecordsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CosmicViewModel(
    private val recordsRepository: RecordsRepository,
    private val audioController: AudioController
) : ViewModel() {

    private val engine = CosmicGameEngine(
        onSoundEffect = { effect -> audioController.playSfx(effect) }
    )

    private val _currentScreen = MutableStateFlow(ScreenRoute.MAIN_MENU)
    val currentScreen: StateFlow<ScreenRoute> = _currentScreen.asStateFlow()

    private val _worldState = MutableStateFlow(engine.world)
    val worldState: StateFlow<GameWorldState> = _worldState.asStateFlow()

    val records: StateFlow<CosmicRecords> = recordsRepository.recordsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = CosmicRecords()
        )

    private var aspectRatio: Float = 0.5625f
    private var hasRecordedCurrentGameOver = false
    private var isShootButtonHeld = false
    private var latestRecords = CosmicRecords()

    init {
        viewModelScope.launch {
            recordsRepository.recordsFlow.collect { rec ->
                latestRecords = rec
                audioController.setMusicEnabled(rec.musicEnabled)
                audioController.setSfxEnabled(rec.sfxEnabled)
                engine.setSelectedShip(ShipCatalog.byId(rec.selectedShipId))
                _worldState.value = engine.world
            }
        }
    }

    fun updateViewportSize(widthPx: Float, heightPx: Float) {
        if (widthPx > 0f && heightPx > 0f) {
            aspectRatio = widthPx / heightPx
        }
    }

    fun navigateTo(route: ScreenRoute) {
        audioController.playSfx(SoundEffect.BUTTON_TAP)
        isShootButtonHeld = false
        if (route != ScreenRoute.GAMEPLAY) {
            audioController.setEngineActive(false)
            engine.returnToMenu()
            _worldState.value = engine.world
        }
        _currentScreen.value = route
    }

    fun startMission() {
        audioController.playSfx(SoundEffect.BUTTON_TAP)
        hasRecordedCurrentGameOver = false
        isShootButtonHeld = false
        val ship = ShipCatalog.byId(latestRecords.selectedShipId)
        engine.startNewGame(ship)
        _worldState.value = engine.world
        _currentScreen.value = ScreenRoute.GAMEPLAY
        audioController.setEngineActive(true)
    }

    fun restartMission() {
        audioController.playSfx(SoundEffect.BUTTON_TAP)
        hasRecordedCurrentGameOver = false
        isShootButtonHeld = false
        val ship = ShipCatalog.byId(latestRecords.selectedShipId)
        engine.startNewGame(ship)
        _worldState.value = engine.world
        audioController.setEngineActive(true)
    }

    fun pauseMission() {
        if (engine.world.phase == GamePhase.PLAYING) {
            audioController.playSfx(SoundEffect.BUTTON_TAP)
            isShootButtonHeld = false
            engine.pauseGame()
            _worldState.value = engine.world
            audioController.setEngineActive(false)
        }
    }

    fun resumeMission() {
        if (engine.world.phase == GamePhase.PAUSED) {
            audioController.playSfx(SoundEffect.BUTTON_TAP)
            engine.resumeGame()
            _worldState.value = engine.world
            audioController.setEngineActive(true)
        }
    }

    fun onShipDragDeltaPx(deltaXPx: Float, widthPx: Float) {
        if (widthPx <= 0f) return
        engine.moveShipByNormalizedDelta(deltaXPx / widthPx)
    }

    fun setShootHeld(held: Boolean) {
        isShootButtonHeld = held
        if (held && _currentScreen.value == ScreenRoute.GAMEPLAY) {
            engine.fireLaserOnce()
            _worldState.value = engine.world
        }
    }

    fun triggerShootTap() {
        if (_currentScreen.value == ScreenRoute.GAMEPLAY) {
            engine.fireLaserOnce()
            _worldState.value = engine.world
        }
    }

    fun onFrameTick(dtSec: Float) {
        if (_currentScreen.value == ScreenRoute.GAMEPLAY) {
            val shouldFire = isShootButtonHeld || latestRecords.autoShootEnabled
            val result = engine.stepGame(dtSec, aspectRatio, shouldFire = shouldFire)
            if (result.justEnded && !hasRecordedCurrentGameOver) {
                hasRecordedCurrentGameOver = true
                isShootButtonHeld = false
                audioController.setEngineActive(false)
                val finalWorld = engine.world
                viewModelScope.launch {
                    val isNewHigh = recordsRepository.recordMissionResult(
                        score = finalWorld.score,
                        starsCollected = finalWorld.starsCollected,
                        survivalMs = (finalWorld.survivalTimeSec * 1000L).toLong(),
                        coinsEarned = finalWorld.coinsEarnedThisRun
                    )
                    if (isNewHigh) {
                        engine.markNewHighScore()
                        _worldState.value = engine.world
                    }
                }
            }
        } else {
            engine.stepAmbient(dtSec)
        }
        _worldState.value = engine.world
    }

    fun setMusicEnabled(enabled: Boolean) {
        audioController.playSfx(SoundEffect.BUTTON_TAP)
        audioController.setMusicEnabled(enabled)
        viewModelScope.launch {
            recordsRepository.setMusicEnabled(enabled)
        }
    }

    fun setSfxEnabled(enabled: Boolean) {
        audioController.setSfxEnabled(enabled)
        if (enabled) {
            audioController.playSfx(SoundEffect.BUTTON_TAP)
        }
        viewModelScope.launch {
            recordsRepository.setSfxEnabled(enabled)
        }
    }

    fun setAutoShootEnabled(enabled: Boolean) {
        audioController.playSfx(SoundEffect.BUTTON_TAP)
        viewModelScope.launch {
            recordsRepository.setAutoShootEnabled(enabled)
        }
    }

    fun selectShip(shipId: ShipId) {
        audioController.playSfx(SoundEffect.BUTTON_TAP)
        viewModelScope.launch {
            recordsRepository.selectShip(shipId)
        }
    }

    fun unlockShip(spec: SpaceshipSpec) {
        viewModelScope.launch {
            val unlocked = recordsRepository.unlockShip(spec.id, spec.priceCoins)
            if (unlocked) {
                audioController.playSfx(SoundEffect.SHIP_UNLOCK)
            } else {
                audioController.playSfx(SoundEffect.ASTEROID_HIT)
            }
        }
    }

    fun resetRecords() {
        audioController.playSfx(SoundEffect.BUTTON_TAP)
        viewModelScope.launch {
            recordsRepository.resetRecords()
        }
    }

    fun onAppForegroundChanged(inForeground: Boolean) {
        audioController.setAppForeground(inForeground)
        if (!inForeground && _currentScreen.value == ScreenRoute.GAMEPLAY &&
            engine.world.phase == GamePhase.PLAYING
        ) {
            isShootButtonHeld = false
            engine.pauseGame()
            _worldState.value = engine.world
            audioController.setEngineActive(false)
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioController.release()
    }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return CosmicViewModel(
                        recordsRepository = DataStoreRecordsRepository(application.applicationContext),
                        audioController = CosmicAudioEngine()
                    ) as T
                }
            }
    }
}
