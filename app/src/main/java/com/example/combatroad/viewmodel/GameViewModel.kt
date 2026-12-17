package com.example.combatroad.viewmodel

import android.app.Application
import android.view.KeyEvent
import androidx.lifecycle.AndroidViewModel
import com.example.combatroad.game.*
import com.example.combatroad.gl.CombatRoadRenderer
import com.example.combatroad.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicReference

data class CareerStageResultInfo(
    val earnedMedal: CareerMedal,
    val medalBonusPoints: Int,
    val missionBonusPoints: Int,
    val missionResult: CareerMissionSnapshot?,
    val trackId: String
)

data class CombatRoadUiState(
    val menuStep: MenuStep = MenuStep.TITLE,
    val raceMode: RaceMode = RaceMode.QUICK,
    val selectedCategory: CarCategoryId = CarCategoryId.D,
    val selectedCarId: String = "fusca-1600",
    val selectedTrackId: String = "costa-do-sol",
    val laps: Int = 3,
    val difficulty: DifficultyLevel = DifficultyLevel.PRO,
    val selectedWeather: WeatherType? = null, // null = automático / pista padrão
    val trafficEnabled: Boolean = false,
    val policeEnabled: Boolean = false,
    val animalsEnabled: Boolean = false,
    val touchMode: TouchControlMode = TouchControlMode.TOUCH,
    val autoAccelerate: Boolean = true,
    val rearviewEnabled: Boolean = true,
    val muted: Boolean = false,
    val musicMuted: Boolean = false,
    val careerRecords: CareerRecords = CareerRecords(),
    val tournamentState: TournamentState? = null,
    val splitConfig: SplitScreenConfig = SplitScreenConfig(),
    val builtTrack: BuiltTrack = BuiltTrack(
        samples = emptyList(),
        totalLength = 0f,
        roadWidth = 18f,
        isPointToPoint = false,
        bounds = TrackBounds2D(0f, 0f, 0f, 0f),
        gantryPillars = emptyList(),
        roadsideObstacles = emptyList(),
        curveSigns = emptyList(),
        boostArrows = emptyList(),
        loopZones = emptyList()
    ),
    val lastEarnedCareerPoints: Int = 0,
    val newlyUnlockedCarNames: List<String> = emptyList(),
    val lastCareerStageResult: CareerStageResultInfo? = null,
    val cheatNotice: String? = null
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val storage = CareerStorage(application.applicationContext)
    val audio = AudioSynthesizer()

    private val _uiState = MutableStateFlow(
        CombatRoadUiState(careerRecords = storage.load())
    )
    val uiState: StateFlow<CombatRoadUiState> = _uiState.asStateFlow()

    private val _hudSnapshot = MutableStateFlow(HudSnapshot())
    val hudSnapshot: StateFlow<HudSnapshot> = _hudSnapshot.asStateFlow()

    private val rendererRef = AtomicReference<CombatRoadRenderer?>(null)
    private val hardwareKeys = mutableSetOf<Int>()

    val engine: CombatRoadEngine = CombatRoadEngine(
        audio = audio,
        onHudUpdate = { snap ->
            _hudSnapshot.value = snap
        },
        onTrackChanged = { spec, built ->
            rendererRef.get()?.requestTrackMeshesRebuild(spec, built)
            _uiState.update { it.copy(builtTrack = built) }
        },
        onRecordResult = { p0Entry, bestLap, trackId, carName, medal, missionDone, missionSnap ->
            handleRaceCompleted(p0Entry, bestLap, trackId, carName, medal, missionDone, missionSnap)
        }
    )

    init {
        _uiState.update { it.copy(builtTrack = engine.builtTrack) }
        syncShowcaseToSelectedCar()
        audio.setMusicTheme("menu")
    }

    fun attachRenderer(renderer: CombatRoadRenderer) {
        rendererRef.set(renderer)
    }

    fun onHostResume() {
        audio.resume()
    }

    fun onHostPause() {
        audio.pause()
        if (_hudSnapshot.value.phase == GamePhase.PLAYING) {
            engine.togglePause()
        }
    }

    fun selectedCarSpec(): CarSpec {
        val st = _uiState.value
        val base = Catalog.findCarById(st.selectedCarId)
        val palId = st.careerRecords.selectedPalettesByCar[base.id]
        return Catalog.applyCarColorPalette(base, palId)
    }

    fun selectedTrackSpec(): TrackSpec = Catalog.findTrackById(_uiState.value.selectedTrackId)

    fun isCarUnlocked(carId: String): Boolean {
        val st = _uiState.value
        if (st.careerRecords.unlockedCheats.contains(CheatCodeId.TURBO_ALL.code)) return true
        if (st.raceMode == RaceMode.QUICK || st.raceMode == RaceMode.STREET || st.raceMode == RaceMode.SPLIT) return true
        return TournamentManager.isCarUnlockedInCareer(carId, st.careerRecords.careerPoints)
    }

    fun setMenuStep(step: MenuStep) {
        _uiState.update { it.copy(menuStep = step) }
        if (step == MenuStep.SPLIT_CAR_SELECT) {
            syncShowcaseToSplitPlayers()
        } else {
            syncShowcaseToSelectedCar()
        }
    }

    fun openMode(mode: RaceMode) {
        val cat = if (mode == RaceMode.STREET) CarCategoryId.BRAZUKA else _uiState.value.selectedCategory
        val trackId = when (mode) {
            RaceMode.STREET -> TournamentManager.STREET_TRACK_CATALOG_IDS.first()
            RaceMode.CAREER -> {
                val recs = _uiState.value.careerRecords
                val idx = CareerMissions.getCareerFrontierIndex(recs)
                CareerMissions.CAREER_TRACK_ORDER.getOrElse(idx) { "costa-do-sol" }
            }
            else -> _uiState.value.selectedTrackId
        }
        val track = Catalog.findTrackById(trackId)
        val curCar = Catalog.findCarById(_uiState.value.selectedCarId)
        val nextCar = if (mode == RaceMode.STREET && curCar.category != CarCategoryId.BRAZUKA) {
            Catalog.getCarsByCategory(CarCategoryId.BRAZUKA).first()
        } else if (mode != RaceMode.STREET && curCar.category == CarCategoryId.BRAZUKA) {
            Catalog.getCarsByCategory(CarCategoryId.D).first()
        } else curCar

        val nextStep = if (mode == RaceMode.SPLIT) MenuStep.SPLIT_SETUP else MenuStep.STEP_CAR
        _uiState.update {
            it.copy(
                raceMode = mode,
                selectedCategory = nextCar.category,
                selectedCarId = nextCar.id,
                selectedTrackId = track.id,
                laps = if (track.isPointToPoint) 1 else track.defaultLaps,
                menuStep = nextStep,
                trafficEnabled = mode == RaceMode.STREET,
                policeEnabled = mode == RaceMode.STREET
            )
        }
        if (mode == RaceMode.SPLIT) {
            syncShowcaseToSelectedCar()
        } else {
            syncShowcaseToSelectedCar()
        }
    }

    fun selectCategory(cat: CarCategoryId) {
        val cars = Catalog.getCarsByCategory(cat)
        val firstCar = cars.firstOrNull() ?: return
        _uiState.update {
            it.copy(
                selectedCategory = cat,
                selectedCarId = firstCar.id
            )
        }
        syncShowcaseToSelectedCar()
    }

    fun selectCar(carId: String) {
        val car = Catalog.findCarById(carId)
        _uiState.update {
            it.copy(
                selectedCategory = car.category,
                selectedCarId = car.id
            )
        }
        syncShowcaseToSelectedCar()
    }

    fun selectCarPalette(carId: String, paletteId: String) {
        val nextRec = TournamentManager.updateSelectedCarPalette(_uiState.value.careerRecords, carId, paletteId)
        storage.save(nextRec)
        _uiState.update { it.copy(careerRecords = nextRec) }
        syncShowcaseToSelectedCar()
    }

    fun selectTrack(trackId: String) {
        val spec = Catalog.findTrackById(trackId)
        val built = TrackMath.buildTrackData(
            spec.controlPoints,
            spec.roadWidth,
            320,
            BuildTrackOptions(
                viaductZones = spec.viaductZones,
                tunnelZones = spec.tunnelZones,
                loopZones = spec.loopZones,
                seedKey = spec.id,
                isPointToPoint = spec.isPointToPoint
            )
        )
        var nextRecords = _uiState.value.careerRecords
        val lapsForTrack = if (_uiState.value.raceMode == RaceMode.CAREER) {
            CareerMissions.getCareerStageLaps(spec.id)
        } else spec.defaultLaps

        if (_uiState.value.raceMode == RaceMode.CAREER) {
            nextRecords = CareerMissions.ensureCareerTrackMission(
                nextRecords, spec.id, built.totalLength.toInt(), lapsForTrack
            )
            storage.save(nextRecords)
        }
        _uiState.update {
            it.copy(
                selectedTrackId = spec.id,
                laps = if (spec.isPointToPoint) 1 else lapsForTrack,
                builtTrack = built,
                careerRecords = nextRecords
            )
        }
    }

    fun setLaps(laps: Int) {
        _uiState.update { it.copy(laps = laps.coerceIn(1, 5)) }
    }

    fun setDifficulty(diff: DifficultyLevel) {
        _uiState.update { it.copy(difficulty = diff) }
    }

    fun setWeather(weather: WeatherType?) {
        _uiState.update { it.copy(selectedWeather = weather) }
    }

    fun toggleTraffic() {
        _uiState.update { it.copy(trafficEnabled = !it.trafficEnabled) }
    }

    fun togglePolice() {
        _uiState.update { it.copy(policeEnabled = !it.policeEnabled) }
    }

    fun toggleAnimals() {
        _uiState.update { it.copy(animalsEnabled = !it.animalsEnabled) }
    }

    fun updateSplitConfig(config: SplitScreenConfig) {
        val trackChanged = config.trackId != _uiState.value.splitConfig.trackId
        _uiState.update { it.copy(splitConfig = config) }
        if (trackChanged) {
            selectTrack(config.trackId)
        }
        if (_uiState.value.menuStep == MenuStep.SPLIT_CAR_SELECT) {
            syncShowcaseToSplitPlayers()
        }
    }

    fun cycleTouchMode() {
        _uiState.update { st ->
            val next = st.touchMode.next()
            st.copy(touchMode = next)
        }
    }

    fun toggleAutoAccelerate() {
        _uiState.update { st ->
            val next = !st.autoAccelerate
            for (i in 0 until 4) {
                engine.touchStates[i].autoAccelerate = next
                engine.splitTouchButtons[i].autoAccelerate = next
            }
            st.copy(autoAccelerate = next)
        }
    }

    fun toggleRearview() {
        _uiState.update { it.copy(rearviewEnabled = !it.rearviewEnabled) }
    }

    fun toggleMute() {
        _uiState.update { st ->
            val next = !st.muted
            audio.setMuted(next)
            st.copy(muted = next)
        }
    }

    fun toggleMusicMute() {
        _uiState.update { st ->
            val next = !st.musicMuted
            audio.setMusicMuted(next)
            st.copy(musicMuted = next)
        }
    }

    fun applyCheatCode(rawCode: String): Boolean {
        val cheat = CheatManager.matchExact(rawCode) ?: return false
        activateCheat(cheat)
        return true
    }

    private fun activateCheat(cheat: CheatCodeId) {
        val prev = _uiState.value.careerRecords
        val next = prev.copy(unlockedCheats = prev.unlockedCheats + cheat.code)
        storage.save(next)
        when (cheat) {
            CheatCodeId.TURBO_ALL -> engine.cheatUnlockAll = true
            CheatCodeId.GOD_ARMOR -> engine.cheatGodMode = true
            CheatCodeId.INSTANT_NITRO -> engine.cheatInfiniteNitro = true
            CheatCodeId.COP_MAGNET -> _uiState.update { it.copy(policeEnabled = true) }
            CheatCodeId.SNOW_STORM -> engine.cheatOneHitKo = true
        }
        _uiState.update {
            it.copy(
                careerRecords = next,
                cheatNotice = "${cheat.title}: ${cheat.description}"
            )
        }
    }

    fun dismissCheatNotice() {
        _uiState.update { it.copy(cheatNotice = null) }
    }

    fun startQuickRace() {
        val st = _uiState.value
        val car = selectedCarSpec()
        _uiState.update {
            it.copy(
                raceMode = RaceMode.QUICK,
                lastEarnedCareerPoints = 0,
                newlyUnlockedCarNames = emptyList(),
                lastCareerStageResult = null,
                tournamentState = null
            )
        }
        launchEngineRace(
            mode = RaceMode.QUICK,
            car = car,
            trackId = st.selectedTrackId,
            laps = st.laps,
            weather = st.selectedWeather,
            diff = st.difficulty,
            traffic = st.trafficEnabled,
            police = st.policeEnabled,
            animals = st.animalsEnabled,
            powerUpsOn = true,
            allowedPups = PowerUpType.ALL_STANDARD,
            missionSpec = null,
            splitCfg = null
        )
    }

    fun startConfiguredRace() {
        val st = _uiState.value
        val car = selectedCarSpec()
        when (st.raceMode) {
            RaceMode.TOURNAMENT -> {
                val cup = TournamentManager.createTournamentState(car, st.difficulty, st.laps.coerceIn(1, 3))
                val firstTrackId = cup.trackIds.firstOrNull() ?: st.selectedTrackId
                val track = Catalog.findTrackById(firstTrackId)
                _uiState.update {
                    it.copy(
                        tournamentState = cup,
                        selectedTrackId = track.id,
                        lastEarnedCareerPoints = 0,
                        newlyUnlockedCarNames = emptyList(),
                        lastCareerStageResult = null
                    )
                }
                launchEngineRace(
                    mode = RaceMode.TOURNAMENT,
                    car = car,
                    trackId = track.id,
                    laps = if (track.isPointToPoint) 1 else cup.lapsPerStage,
                    weather = st.selectedWeather,
                    diff = st.difficulty,
                    traffic = false,
                    police = false,
                    animals = st.animalsEnabled,
                    powerUpsOn = true,
                    allowedPups = PowerUpType.ALL_STANDARD,
                    missionSpec = null,
                    splitCfg = null
                )
            }
            RaceMode.STREET -> {
                val cup = st.tournamentState ?: TournamentManager.createStreetCupTournamentState(car, st.difficulty)
                val stageTrackId = cup.trackIds.getOrElse(cup.stageIndex) { st.selectedTrackId }
                _uiState.update {
                    it.copy(
                        tournamentState = cup,
                        selectedTrackId = stageTrackId,
                        lastEarnedCareerPoints = 0,
                        newlyUnlockedCarNames = emptyList(),
                        lastCareerStageResult = null
                    )
                }
                launchEngineRace(
                    mode = RaceMode.STREET,
                    car = car,
                    trackId = stageTrackId,
                    laps = 1,
                    weather = st.selectedWeather,
                    diff = st.difficulty,
                    traffic = true,
                    police = true,
                    animals = false,
                    powerUpsOn = true,
                    allowedPups = PowerUpType.ALL_STANDARD,
                    missionSpec = null,
                    splitCfg = null
                )
            }
            RaceMode.CAREER -> {
                val track = selectedTrackSpec()
                val stageLaps = CareerMissions.getCareerStageLaps(track.id)
                val built = TrackMath.buildTrackData(track.controlPoints, track.roadWidth, 240)
                val nextRecords = CareerMissions.ensureCareerTrackMission(
                    st.careerRecords, track.id, built.totalLength.toInt(), stageLaps
                )
                storage.save(nextRecords)
                val activeMission = CareerMissions.getActiveCareerMissionForTrack(nextRecords, track.id)
                _uiState.update {
                    it.copy(
                        careerRecords = nextRecords,
                        tournamentState = null,
                        lastEarnedCareerPoints = 0,
                        newlyUnlockedCarNames = emptyList(),
                        lastCareerStageResult = null
                    )
                }
                launchEngineRace(
                    mode = RaceMode.CAREER,
                    car = car,
                    trackId = track.id,
                    laps = if (track.isPointToPoint) 1 else stageLaps,
                    weather = st.selectedWeather,
                    diff = st.difficulty,
                    traffic = false,
                    police = false,
                    animals = st.animalsEnabled,
                    powerUpsOn = true,
                    allowedPups = PowerUpType.ALL_STANDARD,
                    missionSpec = activeMission,
                    splitCfg = null
                )
            }
            RaceMode.SPLIT -> startSplitScreenRace()
            RaceMode.QUICK -> startQuickRace()
        }
    }

    fun startSplitScreenRace() {
        val st = _uiState.value
        val cfg = st.splitConfig
        val firstPlayerCar = Catalog.findCarById(cfg.players.first().carId)
        val track = Catalog.findTrackById(cfg.trackId)
        _uiState.update {
            it.copy(
                raceMode = RaceMode.SPLIT,
                selectedTrackId = track.id,
                tournamentState = null,
                lastEarnedCareerPoints = 0,
                newlyUnlockedCarNames = emptyList(),
                lastCareerStageResult = null
            )
        }
        launchEngineRace(
            mode = RaceMode.SPLIT,
            car = firstPlayerCar,
            trackId = cfg.trackId,
            laps = if (track.isPointToPoint) 1 else cfg.laps,
            weather = cfg.weather,
            diff = cfg.difficulty,
            traffic = cfg.trafficEnabled,
            police = cfg.policeEnabled,
            animals = cfg.withAnimals,
            powerUpsOn = cfg.powerUpsEnabled,
            allowedPups = cfg.allowedPowerUps,
            missionSpec = null,
            splitCfg = cfg
        )
    }

    fun startNextTournamentStage() {
        val st = _uiState.value
        val cup = st.tournamentState ?: return
        if (cup.completed) {
            startConfiguredRace()
            return
        }
        val trackId = cup.trackIds.getOrElse(cup.stageIndex) { st.selectedTrackId }
        val track = Catalog.findTrackById(trackId)
        val car = selectedCarSpec()
        _uiState.update { it.copy(selectedTrackId = track.id) }
        launchEngineRace(
            mode = st.raceMode,
            car = car,
            trackId = track.id,
            laps = if (track.isPointToPoint) 1 else cup.lapsPerStage,
            weather = st.selectedWeather,
            diff = st.difficulty,
            traffic = st.raceMode == RaceMode.STREET,
            police = st.raceMode == RaceMode.STREET,
            animals = st.animalsEnabled,
            powerUpsOn = true,
            allowedPups = PowerUpType.ALL_STANDARD,
            missionSpec = null,
            splitCfg = null
        )
    }

    fun startNextCareerStage() {
        val nextTrack = CareerMissions.getNextCareerTrack(_uiState.value.selectedTrackId) ?: return
        selectTrack(nextTrack.id)
        startConfiguredRace()
    }

    fun restartCurrentRace() {
        val st = _uiState.value
        val car = selectedCarSpec()
        if (st.raceMode == RaceMode.SPLIT) {
            startSplitScreenRace()
            return
        }
        if ((st.raceMode == RaceMode.TOURNAMENT || st.raceMode == RaceMode.STREET) && st.tournamentState?.completed == true) {
            startConfiguredRace()
            return
        }
        val track = selectedTrackSpec()
        val mission = if (st.raceMode == RaceMode.CAREER) {
            CareerMissions.getActiveCareerMissionForTrack(st.careerRecords, track.id)
        } else null
        launchEngineRace(
            mode = st.raceMode,
            car = car,
            trackId = track.id,
            laps = if (track.isPointToPoint) 1 else st.laps,
            weather = st.selectedWeather,
            diff = st.difficulty,
            traffic = st.trafficEnabled || st.raceMode == RaceMode.STREET,
            police = st.policeEnabled || st.raceMode == RaceMode.STREET,
            animals = st.animalsEnabled,
            powerUpsOn = true,
            allowedPups = PowerUpType.ALL_STANDARD,
            missionSpec = mission,
            splitCfg = null
        )
    }

    fun returnToHub() {
        _uiState.update { it.copy(menuStep = MenuStep.HUB) }
        syncShowcaseToSelectedCar()
    }

    private fun launchEngineRace(
        mode: RaceMode,
        car: CarSpec,
        trackId: String,
        laps: Int,
        weather: WeatherType?,
        diff: DifficultyLevel,
        traffic: Boolean,
        police: Boolean,
        animals: Boolean,
        powerUpsOn: Boolean,
        allowedPups: List<PowerUpType>,
        missionSpec: CareerMissionSpec?,
        splitCfg: SplitScreenConfig?
    ) {
        val cheats = _uiState.value.careerRecords.unlockedCheats
        engine.cheatUnlockAll = cheats.contains(CheatCodeId.TURBO_ALL.code)
        engine.cheatGodMode = cheats.contains(CheatCodeId.GOD_ARMOR.code)
        engine.cheatInfiniteNitro = cheats.contains(CheatCodeId.INSTANT_NITRO.code)
        val autoAcc = _uiState.value.autoAccelerate
        for (i in 0 until 4) {
            engine.touchStates[i].autoAccelerate = autoAcc
            engine.splitTouchButtons[i].autoAccelerate = autoAcc
        }
        engine.startRace(
            mode = mode,
            playerCar = car,
            trackId = trackId,
            laps = laps,
            weather = weather,
            diff = diff,
            traffic = traffic,
            police = police,
            animals = animals,
            powerUpsOn = powerUpsOn,
            allowedPups = allowedPups,
            missionSpec = missionSpec,
            splitCfg = splitCfg
        )
    }

    private fun syncShowcaseToSelectedCar() {
        engine.enterMenuShowcase(selectedCarSpec(), splitCars = null)
    }

    private fun syncShowcaseToSplitPlayers() {
        val cfg = _uiState.value.splitConfig
        val cars = (0 until cfg.playerCount.coerceIn(2, 4)).map { idx ->
            val p = cfg.players.getOrNull(idx)
            val raw = Catalog.findCarById(p?.carId ?: "fusca-1600")
            Catalog.applyCarColorPalette(raw, p?.paletteId)
        }
        engine.enterMenuShowcase(cars.first(), splitCars = cars)
    }

    private fun handleRaceCompleted(
        p0Entry: RaceResultEntry?,
        bestLap: Float,
        trackId: String,
        carName: String,
        medal: CareerMedal,
        missionDone: Boolean,
        missionSnap: CareerMissionSnapshot?
    ) {
        val st = _uiState.value
        val results = _hudSnapshot.value.results.ifEmpty {
            p0Entry?.let { listOf(it) } ?: emptyList()
        }
        val pRank = p0Entry?.rank ?: 12
        val rivalEntry = results.firstOrNull { it.isRival }
        val beatRival = rivalEntry != null && pRank < rivalEntry.rank
        val baseCareerPts = if (st.raceMode == RaceMode.SPLIT) 0
        else TournamentManager.getCareerPointsForRace(pRank, st.difficulty, beatRival)

        val beforeUnlocked = TournamentManager.getUnlockedCareerCars(st.careerRecords.careerPoints)
            .map { it.id }.toSet()

        var nextRecords = TournamentManager.recordRaceOutcome(
            st.careerRecords,
            trackId = trackId,
            carName = carName,
            playerRank = pRank,
            bestLapTime = bestLap,
            earnedCareerPoints = baseCareerPts
        )

        var stageOutcomeInfo: CareerStageResultInfo? = null
        var totalEarned = baseCareerPts
        if (st.raceMode == RaceMode.CAREER) {
            val outcome = TournamentManager.recordCareerStageOutcome(
                prev = nextRecords,
                trackId = trackId,
                playerRank = pRank,
                missionSpec = missionSnap?.spec,
                missionCompleted = missionDone,
                difficulty = st.difficulty
            )
            nextRecords = outcome.nextRecords
            totalEarned += outcome.medalBonusPoints + outcome.missionBonusPoints
            stageOutcomeInfo = CareerStageResultInfo(
                earnedMedal = outcome.earnedMedal,
                medalBonusPoints = outcome.medalBonusPoints,
                missionBonusPoints = outcome.missionBonusPoints,
                missionResult = missionSnap,
                trackId = trackId
            )
        }

        var nextCup = st.tournamentState
        if (nextCup != null && (st.raceMode == RaceMode.TOURNAMENT || st.raceMode == RaceMode.STREET)) {
            nextCup = TournamentManager.applyTournamentRaceResult(nextCup, results)
            if (nextCup.completed) {
                nextRecords = TournamentManager.recordCupTrophy(nextRecords, nextCup, carName)
            }
        }

        val afterUnlocked = TournamentManager.getUnlockedCareerCars(nextRecords.careerPoints)
        val newNames = afterUnlocked.filter { !beforeUnlocked.contains(it.id) }.map { it.name }

        storage.save(nextRecords)
        _uiState.update {
            it.copy(
                careerRecords = nextRecords,
                tournamentState = nextCup,
                lastEarnedCareerPoints = totalEarned,
                newlyUnlockedCarNames = newNames,
                lastCareerStageResult = stageOutcomeInfo
            )
        }
    }

    // --- Hardware Keyboard & Gamepad forwarding ---

    fun onHardwareKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val snap = _hudSnapshot.value
        if (snap.phase == GamePhase.TITLE) {
            val unicode = event.unicodeChar
            if (unicode > 0) {
                val cheat = CheatManager.feedCharacter(unicode.toChar())
                if (cheat != null) {
                    activateCheat(cheat)
                    return true
                }
            }
            return false
        }
        if (keyCode == KeyEvent.KEYCODE_ESCAPE || keyCode == KeyEvent.KEYCODE_P) {
            if (snap.phase == GamePhase.PLAYING || snap.phase == GamePhase.PAUSED) {
                engine.togglePause()
                return true
            }
        }
        if (snap.phase != GamePhase.PLAYING) return false

        when (keyCode) {
            KeyEvent.KEYCODE_C, KeyEvent.KEYCODE_BUTTON_Y -> {
                engine.cycleCamera(0)
                return true
            }
            KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_E, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_BUTTON_A -> {
                engine.triggerPowerUp(0, backward = false)
                return true
            }
            KeyEvent.KEYCODE_Q, KeyEvent.KEYCODE_F -> {
                engine.triggerPowerUp(0, backward = true)
                return true
            }
            KeyEvent.KEYCODE_TAB, KeyEvent.KEYCODE_R, KeyEvent.KEYCODE_BUTTON_X -> {
                engine.cyclePowerUp(0)
                return true
            }
            KeyEvent.KEYCODE_M -> {
                toggleMute()
                return true
            }
        }
        hardwareKeys.add(keyCode)
        engine.pressedKeys = hardwareKeys.toSet()
        return true
    }

    fun onHardwareKeyUp(keyCode: Int): Boolean {
        if (hardwareKeys.remove(keyCode)) {
            engine.pressedKeys = hardwareKeys.toSet()
            return true
        }
        return false
    }

    fun onGamepadAxis(steer: Float, throttle: Float, brake: Float) {
        engine.gamepadSteer[0] = -steer.coerceIn(-1f, 1f)
        engine.gamepadThrottle[0] = throttle.coerceIn(0f, 1f)
        engine.gamepadBrake[0] = brake.coerceIn(0f, 1f)
    }

    override fun onCleared() {
        super.onCleared()
        audio.dispose()
    }
}
