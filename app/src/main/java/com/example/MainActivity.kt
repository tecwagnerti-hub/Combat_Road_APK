package com.example

import android.os.Bundle
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.combatroad.game.CareerMissions
import com.example.combatroad.game.Catalog
import com.example.combatroad.gl.CombatRoadSurfaceView
import com.example.combatroad.model.GamePhase
import com.example.combatroad.model.MenuStep
import com.example.combatroad.model.RaceMode
import com.example.combatroad.viewmodel.GameViewModel
import com.example.ui.hud.RacingHudOverlay
import com.example.ui.hud.SplitScreenHudOverlay
import com.example.ui.menus.*
import com.example.ui.theme.CombatRoadTheme
import kotlin.math.abs

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureImmersiveMode()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContent {
            CombatRoadTheme {
                CombatRoadAppRoot(viewModel = viewModel)
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            configureImmersiveMode()
        }
    }

    private fun configureImmersiveMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (viewModel.onHardwareKeyDown(keyCode, event)) return true
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (viewModel.onHardwareKeyUp(keyCode)) return true
        return super.onKeyUp(keyCode, event)
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        val isJoystick = (event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
            (event.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        if (isJoystick && event.action == MotionEvent.ACTION_MOVE) {
            val rawX = event.getAxisValue(MotionEvent.AXIS_X)
            val steer = if (abs(rawX) < 0.12f) 0f else rawX
            val rt = event.getAxisValue(MotionEvent.AXIS_RTRIGGER)
                .coerceAtLeast(event.getAxisValue(MotionEvent.AXIS_GAS))
            val lt = event.getAxisValue(MotionEvent.AXIS_LTRIGGER)
                .coerceAtLeast(event.getAxisValue(MotionEvent.AXIS_BRAKE))
            viewModel.onGamepadAxis(steer, rt, lt)
            return true
        }
        return super.onGenericMotionEvent(event)
    }
}

@Composable
fun CombatRoadAppRoot(viewModel: GameViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val hud by viewModel.hudSnapshot.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    var surfaceViewRef by remember { mutableStateOf<CombatRoadSurfaceView?>(null) }

    DisposableEffect(lifecycleOwner, surfaceViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    surfaceViewRef?.onResume()
                    viewModel.onHostResume()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    viewModel.onHostPause()
                    surfaceViewRef?.onPause()
                }
                Lifecycle.Event.ON_DESTROY -> {
                    surfaceViewRef?.releaseGl()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val selectedCar = remember(uiState.selectedCarId, uiState.careerRecords.selectedPalettesByCar) {
        viewModel.selectedCarSpec()
    }
    val selectedTrack = remember(uiState.selectedTrackId) {
        Catalog.findTrackById(uiState.selectedTrackId)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Native OpenGL ES 3.0 Renderer View
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                CombatRoadSurfaceView(ctx, viewModel.engine).also { glView ->
                    viewModel.attachRenderer(glView.renderer)
                    surfaceViewRef = glView
                }
            }
        )

        // 2. Compose Overlay Layer (Menus vs Race HUD vs Modals)
        when (hud.phase) {
            GamePhase.TITLE -> {
                when (uiState.menuStep) {
                    MenuStep.TITLE -> {
                        TitleMenuOverlay(
                            selectedCar = selectedCar,
                            touchMode = uiState.touchMode,
                            muted = uiState.muted,
                            musicMuted = uiState.musicMuted,
                            careerPoints = uiState.careerRecords.careerPoints,
                            cheatNotice = uiState.cheatNotice,
                            onOrbitShowcase = { dx, dy ->
                                viewModel.engine.rotateShowcase(-dx * 0.008f, dy * 0.005f)
                            },
                            onQuickRace = { viewModel.startQuickRace() },
                            onOpenHub = { viewModel.setMenuStep(MenuStep.HUB) },
                            onOpenGarage = { viewModel.setMenuStep(MenuStep.STEP_CAR) },
                            onOpenRecords = { viewModel.setMenuStep(MenuStep.RECORDS) },
                            onCycleTouchMode = { viewModel.cycleTouchMode() },
                            onToggleMute = { viewModel.toggleMute() },
                            onToggleMusicMute = { viewModel.toggleMusicMute() },
                            onDismissCheat = { viewModel.dismissCheatNotice() }
                        )
                    }
                    MenuStep.HUB -> {
                        ModeHubOverlay(
                            career = uiState.careerRecords,
                            onSelectMode = { mode -> viewModel.openMode(mode) },
                            onOpenRecords = { viewModel.setMenuStep(MenuStep.RECORDS) },
                            onBackToTitle = { viewModel.setMenuStep(MenuStep.TITLE) }
                        )
                    }
                    MenuStep.STEP_CAR -> {
                        CarSelectOverlay(
                            raceMode = uiState.raceMode,
                            selectedCategory = uiState.selectedCategory,
                            selectedCar = selectedCar,
                            careerPoints = uiState.careerRecords.careerPoints,
                            unlockedCheck = { id -> viewModel.isCarUnlocked(id) },
                            onOrbitShowcase = { dx, dy ->
                                viewModel.engine.rotateShowcase(-dx * 0.008f, dy * 0.005f)
                            },
                            onSelectCategory = { cat -> viewModel.selectCategory(cat) },
                            onSelectCar = { carId -> viewModel.selectCar(carId) },
                            onSelectPalette = { carId, palId -> viewModel.selectCarPalette(carId, palId) },
                            onBack = { viewModel.setMenuStep(MenuStep.HUB) },
                            onNext = { viewModel.setMenuStep(MenuStep.STEP_TRACK) }
                        )
                    }
                    MenuStep.STEP_TRACK -> {
                        TrackSelectOverlay(
                            raceMode = uiState.raceMode,
                            selectedCar = selectedCar,
                            selectedTrack = selectedTrack,
                            builtTrack = uiState.builtTrack,
                            laps = uiState.laps,
                            difficulty = uiState.difficulty,
                            selectedWeather = uiState.selectedWeather,
                            trafficEnabled = uiState.trafficEnabled,
                            policeEnabled = uiState.policeEnabled,
                            animalsEnabled = uiState.animalsEnabled,
                            career = uiState.careerRecords,
                            onSelectTrack = { id -> viewModel.selectTrack(id) },
                            onSetLaps = { l -> viewModel.setLaps(l) },
                            onSetDifficulty = { d -> viewModel.setDifficulty(d) },
                            onSetWeather = { w -> viewModel.setWeather(w) },
                            onToggleTraffic = { viewModel.toggleTraffic() },
                            onTogglePolice = { viewModel.togglePolice() },
                            onToggleAnimals = { viewModel.toggleAnimals() },
                            onBack = { viewModel.setMenuStep(MenuStep.STEP_CAR) },
                            onStartRace = { viewModel.startConfiguredRace() }
                        )
                    }
                    MenuStep.SPLIT_SETUP -> {
                        SplitSetupOverlay(
                            config = uiState.splitConfig,
                            builtTrack = uiState.builtTrack,
                            onChangeConfig = { cfg -> viewModel.updateSplitConfig(cfg) },
                            onBack = { viewModel.setMenuStep(MenuStep.HUB) },
                            onNext = { viewModel.setMenuStep(MenuStep.SPLIT_CAR_SELECT) }
                        )
                    }
                    MenuStep.SPLIT_CAR_SELECT -> {
                        SplitCarSelectOverlay(
                            config = uiState.splitConfig,
                            onChangeConfig = { cfg -> viewModel.updateSplitConfig(cfg) },
                            onBackToSetup = { viewModel.setMenuStep(MenuStep.SPLIT_SETUP) },
                            onStartSplitRace = { viewModel.startSplitScreenRace() }
                        )
                    }
                    MenuStep.RECORDS -> {
                        RecordsOverlay(
                            career = uiState.careerRecords,
                            cheatNotice = uiState.cheatNotice,
                            onApplyCheatCode = { code -> viewModel.applyCheatCode(code) },
                            onBack = { viewModel.setMenuStep(MenuStep.HUB) },
                            onQuickStart = { viewModel.startQuickRace() }
                        )
                    }
                }
            }

            GamePhase.PLAYING, GamePhase.PAUSED, GamePhase.FINISHING -> {
                if (hud.isSplitScreen) {
                    SplitScreenHudOverlay(
                        hud = hud,
                        builtTrack = uiState.builtTrack,
                        trackSpec = selectedTrack,
                        splitConfig = uiState.splitConfig,
                        touchStates = viewModel.engine.touchStates,
                        onTapBlurBag = { nx, ny, pIdx ->
                            viewModel.engine.handleMirrorOrBagTap(nx, ny, pIdx)
                            true
                        },
                        onCycleCamera = { pIdx -> viewModel.engine.cycleCamera(pIdx) },
                        onTogglePause = { viewModel.engine.togglePause() }
                    )
                } else {
                    RacingHudOverlay(
                        hud = hud,
                        builtTrack = uiState.builtTrack,
                        trackSpec = selectedTrack,
                        touchMode = uiState.touchMode,
                        autoAccelerate = uiState.autoAccelerate,
                        rearviewEnabled = uiState.rearviewEnabled,
                        touchState = viewModel.engine.touchStates[0],
                        onUpdateMirrorRect = { rect -> viewModel.engine.mirrorRectPx = rect },
                        onTapBlurBag = { nx, ny ->
                            val hit = hud.slots.any { s ->
                                s.visible && s.type != null &&
                                    kotlin.math.hypot((nx - s.normX).toDouble(), (ny - s.normY).toDouble()) < 0.08
                            }
                            if (hit) {
                                viewModel.engine.handleMirrorOrBagTap(nx, ny, 0)
                                true
                            } else false
                        },
                        onSelectPowerUpSlot = { slot -> viewModel.engine.selectPowerUpSlot(0, slot) },
                        onFirePowerUp = { back -> viewModel.engine.triggerPowerUp(0, back) },
                        onCycleSlot = { viewModel.engine.cyclePowerUp(0) },
                        onCycleCamera = { viewModel.engine.cycleCamera(0) },
                        onTogglePause = { viewModel.engine.togglePause() }
                    )
                }

                if (hud.phase == GamePhase.PAUSED) {
                    PauseModalOverlay(
                        cameraMode = hud.cameraMode,
                        muted = uiState.muted,
                        musicMuted = uiState.musicMuted,
                        touchMode = uiState.touchMode,
                        autoAccelerate = uiState.autoAccelerate,
                        rearviewEnabled = uiState.rearviewEnabled,
                        isSplitScreen = hud.isSplitScreen,
                        onCycleCamera = { viewModel.engine.cycleCamera(0) },
                        onToggleMute = { viewModel.toggleMute() },
                        onToggleMusicMute = { viewModel.toggleMusicMute() },
                        onCycleTouchMode = { viewModel.cycleTouchMode() },
                        onToggleAutoAccelerate = { viewModel.toggleAutoAccelerate() },
                        onToggleRearview = { viewModel.toggleRearview() },
                        onResume = { viewModel.engine.togglePause() },
                        onRestart = { viewModel.restartCurrentRace() },
                        onBackToHub = { viewModel.returnToHub() }
                    )
                } else if (hud.phase == GamePhase.FINISHING) {
                    FinishCelebrationOverlay(
                        hud = hud,
                        trackName = selectedTrack.name,
                        onSkipToResults = { viewModel.engine.skipFinishCelebration() }
                    )
                }
            }

            GamePhase.GAMEOVER -> {
                val nextCareerTrack = if (uiState.raceMode == RaceMode.CAREER) {
                    CareerMissions.getNextCareerTrack(uiState.selectedTrackId)
                } else null

                ResultsModalOverlay(
                    hud = hud,
                    trackName = selectedTrack.name,
                    raceMode = uiState.raceMode,
                    earnedCareerPoints = uiState.lastEarnedCareerPoints,
                    newlyUnlockedCarNames = uiState.newlyUnlockedCarNames,
                    careerStageResult = uiState.lastCareerStageResult,
                    nextCareerTrackName = nextCareerTrack?.name,
                    tournament = uiState.tournamentState,
                    onNextCupStage = { viewModel.startNextTournamentStage() },
                    onNextCareerStage = { viewModel.startNextCareerStage() },
                    onRestart = { viewModel.restartCurrentRace() },
                    onBackToHub = { viewModel.returnToHub() }
                )
            }
        }
    }
}
