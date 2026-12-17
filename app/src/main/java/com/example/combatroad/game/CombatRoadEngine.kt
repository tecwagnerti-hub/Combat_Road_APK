package com.example.combatroad.game

import android.opengl.Matrix
import com.example.combatroad.gl.*
import com.example.combatroad.model.*
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.*
import kotlin.random.Random

data class ShowcaseCarState(
    val carSpec: CarSpec,
    val orbitYaw: Float = 0.65f,
    val orbitPitch: Float = 0.24f,
    val autoSpinYaw: Float = 0f,
    val wheelSpin: Float = 0f
)

data class EnvironmentLighting(
    val skyTopHex: Int,
    val skyHorizonHex: Int,
    val fogHex: Int,
    val fogNear: Float,
    val fogFar: Float,
    val fogExpDensity: Float,
    val sunDirX: Float,
    val sunDirY: Float,
    val sunDirZ: Float,
    val sunColorHex: Int,
    val sunIntensity: Float,
    val hemiSkyHex: Int,
    val hemiGroundHex: Int,
    val ambientIntensity: Float,
    val nightFactor: Float,
    val headlightStrength: Float
)

data class CameraTransform(
    val viewMatrix: FloatArray,
    val projMatrix: FloatArray,
    val viewProjMatrix: FloatArray,
    val posX: Float,
    val posY: Float,
    val posZ: Float,
    val fwdX: Float,
    val fwdY: Float,
    val fwdZ: Float,
    val rightX: Float,
    val rightY: Float,
    val rightZ: Float,
    val upX: Float,
    val upY: Float,
    val upZ: Float
)

data class ViewportCameraSmooth(
    var posX: Float = 0f,
    var posY: Float = 5f,
    var posZ: Float = -10f,
    var lookX: Float = 0f,
    var lookY: Float = 1f,
    var lookZ: Float = 0f,
    var shake: Float = 0f,
    var currentFov: Float = 66f,
    var initialized: Boolean = false
)

class CombatRoadEngine(
    val audio: AudioSynthesizer,
    private val onHudUpdate: (HudSnapshot) -> Unit,
    private val onTrackChanged: (TrackSpec, BuiltTrack) -> Unit,
    private val onRecordResult: (RaceResultEntry?, Float, String, String, CareerMedal, Boolean, CareerMissionSnapshot?) -> Unit
) {

    var phase: GamePhase = GamePhase.TITLE
        private set
    var raceMode: RaceMode = RaceMode.QUICK
        private set
    var currentTrackSpec: TrackSpec = Catalog.TRACKS_CATALOG.first()
        private set
    var builtTrack: BuiltTrack = TrackMath.buildTrackData(
        currentTrackSpec.controlPoints,
        currentTrackSpec.roadWidth,
        360,
        BuildTrackOptions(
            viaductZones = currentTrackSpec.viaductZones,
            tunnelZones = currentTrackSpec.tunnelZones,
            loopZones = currentTrackSpec.loopZones,
            seedKey = currentTrackSpec.id,
            isPointToPoint = currentTrackSpec.isPointToPoint,
            includeStrategicBoostArrows = true
        )
    )
        private set

    var currentWeather: WeatherType = currentTrackSpec.defaultWeather
        private set
    var difficulty: DifficultyLevel = DifficultyLevel.PRO
        private set
    var totalLaps: Int = 3
        private set

    // Showcase state
    var showcaseMode: Boolean = true
        private set
    var showcaseSplitMode: Boolean = false
        private set
    var showcaseCars: MutableList<CarSpec> = mutableListOf(Catalog.findCarById("fusca-1600"))
    var showcaseYawOffset: Float = 0.65f
    var showcasePitchOffset: Float = 0.24f
    private var showcaseTime: Float = 0f

    // Racers & World Objects
    val racers = mutableListOf<RacerState>()
    val trafficCars = mutableListOf<TrafficPhysicsState>()
    val pickups = mutableListOf<PowerUpPickup>()
    val projectiles = mutableListOf<ProjectileState>()
    val ruralAnimals = mutableListOf<RuralAnimalState>()
    val careerRings = mutableListOf<CareerRingState>()

    // Particles & VFX
    val particles = mutableListOf<ParticleData>()
    val smokeParticles = mutableListOf<ParticleData>()
    val skidMarks = mutableListOf<SkidMarkData>()
    val shockwaves = mutableListOf<ShockwaveData>()
    val lightningBolts = mutableListOf<LightningBoltData>()
    val weatherFlakes = mutableListOf<WeatherFlakeData>()

    // Race Timing & State
    var raceTime: Float = 0f
        private set
    var countdownTimer: Float = 3f
        private set
    var countdownStep: Int = 3
        private set
    var countdownLabel: String = "3"
        private set
    private var finishCountdownTimer: Float = 0f
    private var finishOrderCounter: Int = 0
    private var nextProjectileId = 1
    private var nextFeedId = 1
    private var nextPopupId = 1
    private var nextBannerId = 1

    // Camera per viewport (0..3)
    val cameraModes = Array(4) { CameraMode.BLUR_CLOSE }
    private val camSmooth = Array(4) { ViewportCameraSmooth() }

    // Player HUD transient popups/banners/feed
    private val combatFeed = mutableListOf<CombatFeedEntry>()
    private val viewportPopup = arrayOfNulls<HudPopupEvent>(4)
    private val viewportPopupTimer = FloatArray(4)
    private val viewportBanner = arrayOfNulls<ActivePowerUpBanner>(4)
    private var powerUpBannerLockUntil = 0f

    // Police & Cheats & Career
    private var policeActive = false
    private var trafficEnabled = false
    private var animalsEnabled = false
    private var powerUpsEnabled = true
    private var allowedPowerUps: List<PowerUpType> = PowerUpType.ALL_STANDARD
    private var powerUpRespawnRandom = true
    private var policePursuitStartTime = 0f
    private var lastPoliceRewardBonusTime = -999f
    private var stormLightningTimer = 3.5f
    private var lightningFlashAlpha = 0f
    private var careerMissionSnapshot: CareerMissionSnapshot? = null
    private var careerHoldRankAccum = 0f
    private var careerHoldRankBest = 0f
    private var careerDriftAccum = 0f
    private var careerHitCount = 0f
    private var careerUseCount = 0f
    private var careerWreckCount = 0f
    private var careerRingCount = 0f

    // Split Screen config
    var splitConfig: SplitScreenConfig = SplitScreenConfig()
        private set
    private var splitTimeLimitRemaining = 0f
    private var splitGraceRemaining = -1f
    private var splitWinnerIndex: Int? = null

    // Cheats active for current race
    var cheatInfiniteNitro = false
    var cheatGodMode = false
    var cheatOneHitKo = false
    var cheatUnlockAll = false

    // Thread-safe inputs from UI/Controllers
    val touchStates = Array(4) { TouchControlState() }
    val splitTouchButtons = Array(4) { TouchControlState() }
    @Volatile var pressedKeys: Set<Int> = emptySet()
    val gamepadSteer = FloatArray(4)
    val gamepadThrottle = FloatArray(4)
    val gamepadBrake = FloatArray(4)

    @Volatile var mirrorRectPx: ScreenRectPx = ScreenRectPx()
    @Volatile var surfaceWidthPx: Int = 1280
    @Volatile var surfaceHeightPx: Int = 720

    private val commandQueue = ConcurrentLinkedQueue<() -> Unit>()
    private var hudEmitAccum = 0f
    private var hudDirty = true
    private var resultEmittedForRace = false

    init {
        initWeatherFlakes()
    }

    fun postCommand(block: () -> Unit) {
        commandQueue.add(block)
    }

    private fun initWeatherFlakes() {
        weatherFlakes.clear()
        for (i in 0 until 260) {
            weatherFlakes.add(
                WeatherFlakeData(
                    ox = (Random.nextFloat() - 0.5f) * 56f,
                    oy = Random.nextFloat() * 24f - 4f,
                    oz = (Random.nextFloat() - 0.5f) * 56f,
                    speedY = 8f + Random.nextFloat() * 14f,
                    swayPhase = Random.nextFloat() * 6.28f,
                    size = 0.7f + Random.nextFloat() * 0.8f
                )
            )
        }
    }

    fun rebuildTrack(trackId: String) {
        val spec = Catalog.findTrackById(trackId)
        currentTrackSpec = spec
        builtTrack = TrackMath.buildTrackData(
            spec.controlPoints,
            spec.roadWidth,
            360,
            BuildTrackOptions(
                viaductZones = spec.viaductZones,
                tunnelZones = spec.tunnelZones,
                loopZones = spec.loopZones,
                seedKey = spec.id,
                isPointToPoint = spec.isPointToPoint,
                includeStrategicBoostArrows = true
            )
        )
        currentWeather = spec.defaultWeather
        onTrackChanged(currentTrackSpec, builtTrack)
    }

    fun enterMenuShowcase(carSpec: CarSpec, splitCars: List<CarSpec>? = null) {
        postCommand {
            phase = GamePhase.TITLE
            showcaseMode = true
            showcaseSplitMode = splitCars != null
            showcaseCars = (splitCars ?: listOf(carSpec)).toMutableList()
            audio.updateEngine(false, 0f, false)
            audio.updatePoliceSiren(999f, false)
            audio.setMusicTheme("menu")
            hudDirty = true
        }
    }

    fun rotateShowcase(deltaYaw: Float, deltaPitch: Float) {
        showcaseYawOffset += deltaYaw
        showcasePitchOffset = (showcasePitchOffset + deltaPitch).coerceIn(0.06f, 0.72f)
    }

    fun startRace(
        mode: RaceMode,
        playerCar: CarSpec,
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
        splitCfg: SplitScreenConfig? = null
    ) {
        postCommand {
            if (currentTrackSpec.id != trackId) {
                rebuildTrack(trackId)
            }
            raceMode = mode
            difficulty = diff
            totalLaps = if (builtTrack.isPointToPoint) 1 else laps.coerceAtLeast(1)
            currentWeather = weather ?: if (mode == RaceMode.CAREER) {
                CareerMissions.pickRandomCareerWeather(currentTrackSpec)
            } else currentTrackSpec.defaultWeather

            showcaseMode = false
            showcaseSplitMode = false
            phase = GamePhase.PLAYING
            raceTime = 0f
            countdownTimer = 3.2f
            countdownStep = 3
            countdownLabel = "3"
            finishCountdownTimer = 0f
            finishOrderCounter = 0
            resultEmittedForRace = false

            trafficEnabled = traffic || mode == RaceMode.STREET
            policeEnabledFlags(police || mode == RaceMode.STREET)
            animalsEnabled = animals || currentTrackSpec.theme == TrackTheme.SERRA_RASTRO
            powerUpsEnabled = powerUpsOn
            allowedPowerUps = if (allowedPups.isEmpty()) PowerUpType.ALL_STANDARD else allowedPups
            powerUpRespawnRandom = splitCfg?.powerUpRespawnRandom ?: true
            if (splitCfg != null) {
                splitConfig = splitCfg
                splitTimeLimitRemaining = if (splitCfg.subMode == SplitScreenSubMode.TIME_ATTACK) {
                    (splitCfg.timeLimitSec.takeIf { it > 0 } ?: 120).toFloat()
                } else 0f
                splitGraceRemaining = -1f
                splitWinnerIndex = null
            }

            racers.clear()
            trafficCars.clear()
            pickups.clear()
            projectiles.clear()
            ruralAnimals.clear()
            careerRings.clear()
            particles.clear()
            smokeParticles.clear()
            skidMarks.clear()
            shockwaves.clear()
            lightningBolts.clear()
            combatFeed.clear()
            for (i in 0 until 4) {
                viewportPopup[i] = null
                viewportPopupTimer[i] = 0f
                viewportBanner[i] = null
                camSmooth[i] = ViewportCameraSmooth()
                cameraModes[i] = CameraMode.BLUR_CLOSE
                touchStates[i] = TouchControlState()
                splitTouchButtons[i] = TouchControlState()
            }
            VehiclePhysics.resetPoliceBoostState()

            // Build Grid
            val samples = builtTrack.samples
            val startIdx = if (builtTrack.isPointToPoint) TrackMath.getP2PStartArchIdx(samples.size) else 0
            val roadW = builtTrack.roadWidth
            val gridCols = 2

            if (mode == RaceMode.SPLIT) {
                val pCount = splitConfig.playerCount.coerceIn(2, 4)
                val aiCount = splitConfig.aiCount.coerceIn(0, 10)
                val baseCar = Catalog.findCarById(splitConfig.players.first().carId)
                val oppSpecs = Catalog.buildGridOpponentSpecs(baseCar, max(1, aiCount))
                var slotIdx = 0

                for (p in 0 until pCount) {
                    val pCfg = splitConfig.players.getOrElse(p) { SplitPlayerConfig(p, "Jogador ${p + 1}", baseCar.id) }
                    val rawCar = Catalog.findCarById(pCfg.carId)
                    val paintedCar = Catalog.applyCarColorPalette(rawCar, pCfg.paletteId)
                    val normalized = VehiclePhysics.normalizeSpecForRaceClass(paintedCar, splitConfig.category)
                    racers.add(
                        createGridRacer(
                            id = "player_$p",
                            name = pCfg.name,
                            countryCode = CountryCode.BR,
                            isPlayer = true,
                            playerIndex = p,
                            isRival = false,
                            spec = normalized,
                            gridSlot = slotIdx++,
                            startIdx = startIdx,
                            roadW = roadW,
                            aiIndex = 0
                        )
                    )
                }
                val roster = Catalog.getRacerProfilesForMode(mode == RaceMode.STREET)
                for (a in 0 until aiCount) {
                    val dr = roster[a % roster.size]
                    val oppSpec = VehiclePhysics.normalizeSpecForRaceClass(oppSpecs[a], splitConfig.category)
                    racers.add(
                        createGridRacer(
                            id = "ai_$a",
                            name = dr.name,
                            countryCode = dr.countryCode,
                            isPlayer = false,
                            playerIndex = 0,
                            isRival = a == 0,
                            spec = oppSpec,
                            gridSlot = slotIdx++,
                            startIdx = startIdx,
                            roadW = roadW,
                            aiIndex = a
                        )
                    )
                }
            } else {
                val oppCount = 11
                val oppSpecs = Catalog.buildGridOpponentSpecs(playerCar, oppCount)
                val roster = Catalog.getRacerProfilesForMode(mode == RaceMode.STREET)
                for (a in 0 until oppCount) {
                    val dr = roster[a % roster.size]
                    racers.add(
                        createGridRacer(
                            id = "ai_$a",
                            name = dr.name,
                            countryCode = dr.countryCode,
                            isPlayer = false,
                            playerIndex = 0,
                            isRival = a == 0,
                            spec = oppSpecs[a],
                            gridSlot = a,
                            startIdx = startIdx,
                            roadW = roadW,
                            aiIndex = a
                        )
                    )
                }
                // Player starts P12 (last grid slot) or P8 for dramatic overtakes
                racers.add(
                    createGridRacer(
                        id = "player_0",
                        name = "Você",
                        countryCode = CountryCode.BR,
                        isPlayer = true,
                        playerIndex = 0,
                        isRival = false,
                        spec = playerCar,
                        gridSlot = oppCount,
                        startIdx = startIdx,
                        roadW = roadW,
                        aiIndex = 0
                    )
                )
            }

            if (powerUpsEnabled && (mode != RaceMode.SPLIT || splitConfig.subMode != SplitScreenSubMode.PURE_RACE)) {
                spawnTrackPickups()
            }
            if (trafficEnabled) {
                spawnStreetTraffic()
            }
            if (policeActive) {
                spawnPoliceCruisers()
            }
            if (animalsEnabled) {
                spawnRuralAnimals()
            }
            setupCareerMission(missionSpec)

            TrackMath.computeRaceRankings(racers)
            audio.setMusicTheme(currentTrackSpec.id)
            audio.playCountdownBeep(finalGo = false)
            hudDirty = true
        }
    }

    private fun policeEnabledFlags(enabled: Boolean) {
        policeActive = enabled
    }

    private fun createGridRacer(
        id: String,
        name: String,
        countryCode: CountryCode,
        isPlayer: Boolean,
        playerIndex: Int,
        isRival: Boolean,
        spec: CarSpec,
        gridSlot: Int,
        startIdx: Int,
        roadW: Float,
        aiIndex: Int
    ): RacerState {
        val samples = builtTrack.samples
        val n = samples.size
        val row = gridSlot / 2
        val col = gridSlot % 2
        val backSteps = (row + 1) * 3
        val idx = if (builtTrack.isPointToPoint) max(0, startIdx - backSteps) else ((startIdx - backSteps) % n + n) % n
        val s = samples[idx]
        val lane = if (col == 0) -roadW * 0.22f else roadW * 0.22f
        val metrics = VehiclePhysics.computeVehicleMetrics(spec.stats, spec.bodyStyle, spec.engineTorqueMult)
        val role = if (!isPlayer) AiController.assignAiGridRole(aiIndex, difficulty) else null

        val r = RacerState(
            id = id,
            name = name,
            countryCode = countryCode,
            isPlayer = isPlayer,
            playerIndex = playerIndex,
            isRival = role?.isRival ?: isRival,
            carSpec = spec,
            colorHex = spec.primaryHex,
            x = s.x + s.rx * lane,
            y = s.y,
            z = s.z + s.rz * lane,
            heading = atan2(s.tx, s.tz),
            massKg = metrics.massKg,
            hp = metrics.maxHp,
            maxHp = metrics.maxHp,
            ghostHp = metrics.maxHp,
            trackIndex = idx,
            progress = idx.toFloat() / max(1, n),
            aiTier = role?.aiTier ?: AiTier.MIDFIELD,
            aiPaceFactor = role?.aiPaceFactor ?: 1f,
            aiLearningRate = role?.aiLearningRate ?: 0.2f,
            aiLaunchDelay = if (!isPlayer && role?.aiTier == AiTier.BACKMARKER) 0.35f + Random.nextFloat() * 0.4f else 0f
        )
        // Rolling grid initial cruise speed
        r.speed = 18f
        r.vx = sin(r.heading) * r.speed
        r.vz = cos(r.heading) * r.speed
        r.autopilotTimer = if (isPlayer) 3.2f else 0f
        return r
    }

    private fun spawnTrackPickups() {
        val samples = builtTrack.samples
        val n = samples.size
        val lanes = floatArrayOf(-builtTrack.roadWidth * 0.26f, 0f, builtTrack.roadWidth * 0.26f)
        val count = 16
        var idGen = 1
        for (k in 1..count) {
            val frac = k.toFloat() / (count + 1)
            if (builtTrack.isPointToPoint && (frac < 0.14f || frac > 0.87f)) continue
            val idx = ((frac * n).toInt()).coerceIn(0, n - 1)
            val s = samples[idx]
            if (s.inLoop) continue
            for (l in lanes) {
                val pType = pickRandomPowerUpType()
                pickups.add(
                    PowerUpPickup(
                        id = idGen++,
                        type = pType,
                        trackIndex = idx,
                        arcDist = s.arcLength,
                        lane = l,
                        x = s.x + s.rx * l,
                        y = s.y,
                        z = s.z + s.rz * l,
                        rotPhase = Random.nextFloat() * 6.28f
                    )
                )
            }
        }
    }

    private fun pickRandomPowerUpType(): PowerUpType {
        val pool = if (currentWeather == WeatherType.SNOW && allowedPowerUps.contains(PowerUpType.NITRO)) {
            allowedPowerUps + PowerUpType.SNOWBALL
        } else allowedPowerUps
        return pool[Random.nextInt(pool.size)]
    }

    private fun spawnStreetTraffic() {
        val count = 16
        val samples = builtTrack.samples
        val n = samples.size
        val trafficPool = Catalog.getCarsByCategory(CarCategoryId.BRAZUKA) + Catalog.getCarsByCategory(CarCategoryId.D)
        val halfW = builtTrack.roadWidth * 0.5f
        for (i in 0 until count) {
            val frac = 0.08f + (i.toFloat() / count) * 0.78f
            val idx = (frac * (n - 1)).toInt().coerceIn(0, n - 1)
            val spec = trafficPool[i % trafficPool.size]
            val lane = if (i % 2 == 0) -halfW * 0.45f else halfW * 0.45f
            val baseSpd = 16f + (i % 4) * 3.5f
            trafficCars.add(VehiclePhysics.createTrafficPhysicsState(i + 1, builtTrack, idx, lane, baseSpd, spec, spec.primaryHex))
        }
    }

    private fun spawnPoliceCruisers() {
        val samples = builtTrack.samples
        val n = samples.size
        val policeSpec = Catalog.findCarById("ford-ranger-policia")
        val metrics = VehiclePhysics.computeVehicleMetrics(policeSpec.stats, policeSpec.bodyStyle, policeSpec.engineTorqueMult)
        for (p in 0 until 3) {
            val frac = 0.25f + p * 0.25f
            val idx = (frac * (n - 1)).toInt().coerceIn(0, n - 1)
            val s = samples[idx]
            val lane = builtTrack.roadWidth * 0.5f - 1.65f
            val unit = RacerState(
                id = "police_$p",
                name = "Viatura ${p + 1}",
                countryCode = CountryCode.BR,
                isPlayer = false,
                isPolice = true,
                policeBehavior = PoliceBehavior.PATROL,
                policeAnchorIndex = idx,
                carSpec = policeSpec,
                colorHex = policeSpec.primaryHex,
                x = s.x + s.rx * lane,
                y = s.y,
                z = s.z + s.rz * lane,
                heading = atan2(s.tx, s.tz),
                massKg = metrics.massKg,
                hp = metrics.maxHp * 1.35f,
                maxHp = metrics.maxHp * 1.35f,
                ghostHp = metrics.maxHp * 1.35f,
                trackIndex = idx,
                progress = idx.toFloat() / max(1, n)
            )
            unit.speed = 11f
            unit.vx = sin(unit.heading) * unit.speed
            unit.vz = cos(unit.heading) * unit.speed
            racers.add(unit)
        }
    }

    private fun spawnRuralAnimals() {
        val samples = builtTrack.samples
        val n = samples.size
        val kinds = AnimalKind.entries
        var idGen = 1
        for (i in 0 until 8) {
            val prog = 0.14f + (i / 8f) * 0.7f
            if (!VehiclePhysics.canSpawnAnimalOnTrack(currentTrackSpec, prog, allowExtra = true)) continue
            val idx = (prog * (n - 1)).toInt().coerceIn(0, n - 1)
            val s = samples[idx]
            val dir = if (i % 2 == 0) 1 else -1
            val startLat = -dir * (builtTrack.roadWidth * 0.5f + 2.4f)
            ruralAnimals.add(
                RuralAnimalState(
                    id = idGen++,
                    kind = kinds[i % kinds.size],
                    arcDist = s.arcLength,
                    trackIndex = idx,
                    x = s.x + s.rx * startLat,
                    y = s.y,
                    z = s.z + s.rz * startLat,
                    heading = atan2(s.rx * dir, s.rz * dir),
                    lat = startLat,
                    dir = dir,
                    speed = 4.8f + (i % 3) * 1.5f
                )
            )
        }
    }

    private fun setupCareerMission(spec: CareerMissionSpec?) {
        careerHoldRankAccum = 0f
        careerHoldRankBest = 0f
        careerDriftAccum = 0f
        careerHitCount = 0f
        careerUseCount = 0f
        careerWreckCount = 0f
        careerRingCount = 0f
        if (raceMode != RaceMode.CAREER || spec == null) {
            careerMissionSnapshot = null
            return
        }
        careerMissionSnapshot = CareerMissions.makeInitialMissionSnapshot(spec, difficulty)
        if (spec.type == CareerMissionType.RINGS) {
            val ringGoal = spec.targetValue.toInt().coerceAtLeast(6)
            val spawnTotal = ringGoal + 4
            val samples = builtTrack.samples
            val n = samples.size
            for (i in 0 until spawnTotal) {
                val frac = 0.1f + (i.toFloat() / spawnTotal) * 0.78f
                val idx = (frac * (n - 1)).toInt().coerceIn(0, n - 1)
                val s = samples[idx]
                if (s.inLoop) continue
                val lane = ((i % 3) - 1) * (builtTrack.roadWidth * 0.24f)
                careerRings.add(
                    CareerRingState(
                        id = i + 1,
                        arcDist = s.arcLength,
                        laneOffset = lane,
                        x = s.x + s.rx * lane,
                        y = s.y + 2.4f,
                        z = s.z + s.rz * lane,
                        rotY = atan2(s.tx, s.tz)
                    )
                )
            }
        }
    }

    fun togglePause() {
        postCommand {
            if (phase == GamePhase.PLAYING) {
                phase = GamePhase.PAUSED
                audio.updateEngine(false, 0f, false)
                audio.updatePoliceSiren(999f, false)
                hudDirty = true
            } else if (phase == GamePhase.PAUSED) {
                phase = GamePhase.PLAYING
                hudDirty = true
            }
        }
    }

    fun skipFinishCelebration() {
        postCommand {
            if (phase == GamePhase.FINISHING) {
                finalizeRaceToGameOver()
            }
        }
    }

    fun cycleCamera(playerIndex: Int = 0) {
        postCommand {
            val idx = playerIndex.coerceIn(0, 3)
            cameraModes[idx] = cameraModes[idx].next()
            hudDirty = true
        }
    }

    fun cyclePowerUp(playerIndex: Int = 0) {
        postCommand {
            val racer = racers.firstOrNull { it.isPlayer && it.playerIndex == playerIndex } ?: return@postCommand
            VehiclePhysics.cycleActiveSlot(racer)
            hudDirty = true
        }
    }

    fun selectPowerUpSlot(playerIndex: Int = 0, slotIdx: Int) {
        postCommand {
            val racer = racers.firstOrNull { it.isPlayer && it.playerIndex == playerIndex } ?: return@postCommand
            if (slotIdx in 0..2 && racer.slots[slotIdx] != null) {
                racer.activeSlot = slotIdx
                hudDirty = true
            }
        }
    }

    fun handleMirrorOrBagTap(normX: Float, normY: Float, playerIndex: Int = 0) {
        postCommand {
            val racer = racers.firstOrNull { it.isPlayer && it.playerIndex == playerIndex } ?: return@postCommand
            for (i in 0 until 3) {
                val anchor = racer.bagScreenSlots[i]
                if (!anchor.visible || racer.slots[i] == null) continue
                val dx = (normX - anchor.normX) * surfaceWidthPx
                val dy = (normY - anchor.normY) * surfaceHeightPx
                if (hypot(dx, dy) <= anchor.hitRadiusPx * 1.45f) {
                    if (racer.activeSlot == i) {
                        activatePowerUp(racer, backward = false)
                    } else {
                        racer.activeSlot = i
                    }
                    hudDirty = true
                    return@postCommand
                }
            }
        }
    }

    fun triggerPowerUp(playerIndex: Int = 0, backward: Boolean = false) {
        postCommand {
            val racer = racers.firstOrNull { it.isPlayer && it.playerIndex == playerIndex } ?: return@postCommand
            activatePowerUp(racer, backward)
        }
    }

    private fun activatePowerUp(racer: RacerState, backward: Boolean) {
        if (phase != GamePhase.PLAYING || countdownTimer > 0f || racer.wreckTimer > 0f) return
        val type = VehiclePhysics.consumeActiveSlot(racer) ?: return

        if (racer.isPlayer) {
            audio.playPowerUpUse(type)
            if (racer.playerIndex == 0) {
                val meta = Catalog.POWERUP_META[type]
                if (meta != null) {
                    viewportBanner[0] = ActivePowerUpBanner(
                        id = nextBannerId++,
                        type = type,
                        title = meta.name,
                        subtitle = meta.role,
                        colorHex = meta.colorHex,
                        timer = 2.6f,
                        maxTimer = 2.6f
                    )
                }
                if (raceMode == RaceMode.CAREER) {
                    val m = careerMissionSnapshot?.spec
                    if (m?.type == CareerMissionType.USE_POWERUP && m.powerUpType == type) {
                        careerUseCount += 1f
                    }
                }
            }
        }

        val fx = sin(racer.heading); val fz = cos(racer.heading)
        when (type) {
            PowerUpType.NITRO -> {
                racer.boostTimer = max(racer.boostTimer, 2.35f)
                racer.fanScore += 25
                spawnBurstParticles(racer.x - fx * 2f, racer.y + 0.6f, racer.z - fz * 2f, 18, 0.2f, 0.85f, 1f)
            }
            PowerUpType.SHIELD -> {
                racer.shieldTimer = max(racer.shieldTimer, 5.5f)
                racer.fanScore += 25
                shockwaves.add(ShockwaveData(racer.x, racer.y, racer.z, 0.45f, 0.45f, 6.5f, 0.25f, 0.55f, 1f))
            }
            PowerUpType.REPAIR -> {
                racer.hp = min(racer.maxHp, racer.hp + racer.maxHp * 0.42f)
                racer.fanScore += 20
                spawnBurstParticles(racer.x, racer.y + 1.0f, racer.z, 18, 0.2f, 0.95f, 0.55f)
            }
            PowerUpType.BARGE -> {
                shockwaves.add(ShockwaveData(racer.x, racer.y, racer.z, 0.55f, 0.55f, 15.5f, 0.98f, 0.78f, 0.1f))
                if (racer.isPlayer) triggerCameraShake(racer.playerIndex, 0.48f)
                // Barge EMP intercepts nearby incoming mines/shunts/snowballs!
                var intercepted = 0
                for (p in projectiles) {
                    if (!p.alive || p.ownerId == racer.id) continue
                    val dist = hypot(p.x - racer.x, p.z - racer.z)
                    if (dist <= 16.5f) {
                        p.alive = false
                        intercepted++
                        spawnBurstParticles(p.x, p.y, p.z, 14, 1f, 0.85f, 0.25f)
                    }
                }
                if (intercepted > 0 && racer.isPlayer) {
                    audio.playCounterInterception()
                    awardPlayerPopup(racer.playerIndex, "EMP INTERCEPT x$intercepted", intercepted * 60, "amber")
                }
                for (other in racers) {
                    if (other.id == racer.id || other.wreckTimer > 0f) continue
                    val dx = other.x - racer.x; val dz = other.z - racer.z
                    val dist = hypot(dx, dz)
                    if (dist < 14.5f && abs(other.y - racer.y) < 5f) {
                        val dmg = VehiclePhysics.applyDamageToRacer(other, if (cheatOneHitKo && racer.isPlayer) 999f else 22f)
                        if (dmg.blockedByShield) {
                            addFeed("${other.name} bloqueou EMP!", null, null, "shield")
                        } else {
                            VehiclePhysics.applyWeaponImpactToRacer(other, PowerUpType.BARGE, dx / max(0.5f, dist), dz / max(0.5f, dist), 30f)
                            other.lastDamagerId = racer.id
                            other.lastDamagerTime = raceTime
                            onWeaponHitSuccess(racer, other, PowerUpType.BARGE, dmg.wrecked)
                        }
                    }
                }
            }
            PowerUpType.SHUNT -> {
                val target = VehiclePhysics.selectShuntTarget(racer, racers, builtTrack, backward = backward)
                val spdProf = VehiclePhysics.computeShuntSpeedProfile(racer.speed)
                val dir = if (backward) -1f else 1f
                projectiles.add(
                    ProjectileState(
                        id = nextProjectileId++,
                        kind = ProjectileKind.SHUNT,
                        ownerId = racer.id,
                        targetId = target?.id,
                        backward = backward,
                        x = racer.x + fx * dir * 2.8f,
                        y = racer.y + 1.15f,
                        z = racer.z + fz * dir * 2.8f,
                        dirX = fx * dir, dirZ = fz * dir,
                        trackIndex = racer.trackIndex,
                        heading = racer.heading + (if (backward) PI.toFloat() else 0f),
                        speed = spdProf.initialSpeed,
                        targetSpeed = spdProf.targetSpeed,
                        life = 5.5f,
                        maxLife = 5.5f,
                        radius = 2.0f
                    )
                )
            }
            PowerUpType.BOLT -> {
                val dir = if (backward) -1f else 1f
                projectiles.add(
                    ProjectileState(
                        id = nextProjectileId++,
                        kind = ProjectileKind.BOLT,
                        ownerId = racer.id,
                        backward = backward,
                        x = racer.x + fx * dir * 2.8f,
                        y = racer.y + 1.0f,
                        z = racer.z + fz * dir * 2.8f,
                        dirX = fx * dir, dirZ = fz * dir,
                        trackIndex = racer.trackIndex,
                        heading = racer.heading + (if (backward) PI.toFloat() else 0f),
                        speed = max(145f, racer.speed + 85f),
                        targetSpeed = 165f,
                        life = 1.65f,
                        maxLife = 1.65f,
                        radius = 1.65f
                    )
                )
            }
            PowerUpType.MINE -> {
                projectiles.add(
                    ProjectileState(
                        id = nextProjectileId++,
                        kind = ProjectileKind.MINE,
                        ownerId = racer.id,
                        x = racer.x - fx * 3.1f,
                        y = racer.y + 0.7f,
                        z = racer.z - fz * 3.1f,
                        trackIndex = racer.trackIndex,
                        speed = 0f,
                        life = 28f,
                        maxLife = 28f,
                        radius = 2.15f
                    )
                )
            }
            PowerUpType.SNOWBALL -> {
                projectiles.add(
                    ProjectileState(
                        id = nextProjectileId++,
                        kind = ProjectileKind.SNOWBALL,
                        ownerId = racer.id,
                        x = racer.x + fx * 3.4f,
                        y = racer.y + 1.35f,
                        z = racer.z + fz * 3.4f,
                        dirX = fx, dirZ = fz,
                        trackIndex = racer.trackIndex,
                        heading = racer.heading,
                        speed = max(36f, racer.speed + 24f),
                        snowSpeedUnits = max(32f, racer.speed + 18f),
                        life = VehiclePhysics.SNOWBALL_HAZARD_LIFE_SEC,
                        maxLife = VehiclePhysics.SNOWBALL_HAZARD_LIFE_SEC,
                        radius = 2.35f
                    )
                )
            }
        }
        hudDirty = true
    }

    private fun onWeaponHitSuccess(attacker: RacerState, victim: RacerState, weapon: PowerUpType, wrecked: Boolean) {
        if (attacker.isPlayer) {
            attacker.fanScore += if (wrecked) 180 else 75
            if (wrecked) attacker.kills++
            val label = if (wrecked) "WRECK! ${victim.name}" else "${Catalog.POWERUP_META[weapon]?.name ?: "HIT"}!"
            awardPlayerPopup(attacker.playerIndex, label, if (wrecked) 180 else 75, if (wrecked) "rose" else "amber")
            triggerCameraShake(attacker.playerIndex, if (wrecked) 0.55f else 0.25f)
            if (raceMode == RaceMode.CAREER) {
                val m = careerMissionSnapshot?.spec
                if (m?.type == CareerMissionType.HIT_POWERUP && m.powerUpType == weapon) careerHitCount += 1f
                if (wrecked && m?.type == CareerMissionType.WRECK_ENEMIES) careerWreckCount += 1f
            }
        }
        if (wrecked) {
            victim.wrecks++
            audio.playExplosion()
            spawnBurstParticles(victim.x, victim.y + 1.1f, victim.z, 28, 1f, 0.45f, 0.12f)
            shockwaves.add(ShockwaveData(victim.x, victim.y, victim.z, 0.6f, 0.6f, 11f, 1f, 0.4f, 0.1f))
            addFeed("${attacker.name} destruiu ${victim.name}", Catalog.POWERUP_META[weapon]?.name, null, "wreck")
        } else {
            audio.playImpact(heavy = true)
            spawnBurstParticles(victim.x, victim.y + 0.9f, victim.z, 14, 1f, 0.7f, 0.2f)
            addFeed("${attacker.name} atingiu ${victim.name}", Catalog.POWERUP_META[weapon]?.name, null, "hit")
        }
    }

    private fun awardPlayerPopup(playerIndex: Int, label: String, points: Int, tone: String) {
        if (playerIndex !in 0..3) return
        viewportPopup[playerIndex] = HudPopupEvent(nextPopupId++, label, points, tone)
        viewportPopupTimer[playerIndex] = 2.0f
    }

    private fun addFeed(text: String, badge: String?, subtext: String?, tone: String) {
        combatFeed.add(0, CombatFeedEntry(nextFeedId++, text, badge, subtext, tone))
        while (combatFeed.size > 4) combatFeed.removeAt(combatFeed.lastIndex)
    }

    private fun triggerCameraShake(playerIndex: Int, amount: Float) {
        if (playerIndex in 0..3) {
            camSmooth[playerIndex].shake = max(camSmooth[playerIndex].shake, amount)
        }
    }

    private fun spawnBurstParticles(x: Float, y: Float, z: Float, count: Int, r: Float, g: Float, b: Float) {
        for (i in 0 until count) {
            if (particles.size > 380) particles.removeAt(0)
            val ang = Random.nextFloat() * 6.283f
            val spd = 3f + Random.nextFloat() * 14f
            particles.add(
                ParticleData(
                    x = x, y = y, z = z,
                    vx = cos(ang) * spd,
                    vy = 2f + Random.nextFloat() * 9f,
                    vz = sin(ang) * spd,
                    life = 0.35f + Random.nextFloat() * 0.45f,
                    maxLife = 0.8f,
                    size = 0.28f + Random.nextFloat() * 0.42f,
                    r = r, g = g, b = b
                )
            )
        }
    }

    /**
     * Called once per OpenGL frame inside GLSurfaceView.Renderer.onDrawFrame
     */
    fun stepFrame(rawDt: Float) {
        while (true) {
            val cmd = commandQueue.poll() ?: break
            cmd()
        }

        val dt = rawDt.coerceIn(0.001f, 0.05f)
        if (showcaseMode) {
            showcaseTime += dt
            return
        }
        if (phase == GamePhase.PAUSED || phase == GamePhase.GAMEOVER) {
            return
        }

        // Active race or FINISHING celebration
        raceTime += dt
        stepWeatherAndStorm(dt)

        if (countdownTimer > 0f) {
            val prevStep = countdownStep
            countdownTimer = max(0f, countdownTimer - dt)
            countdownStep = ceil(countdownTimer).toInt().coerceIn(0, 3)
            if (countdownStep != prevStep && countdownStep > 0) {
                audio.playCountdownBeep(finalGo = false)
                countdownLabel = countdownStep.toString()
                hudDirty = true
            }
            if (countdownTimer == 0f) {
                audio.playCountdownBeep(finalGo = true)
                countdownLabel = "VAI!"
                hudDirty = true
            }
        } else if (raceTime > 4.2f && countdownLabel == "VAI!") {
            countdownLabel = ""
        }

        if (phase == GamePhase.FINISHING) {
            finishCountdownTimer = max(0f, finishCountdownTimer - dt)
            if (finishCountdownTimer == 0f) {
                finalizeRaceToGameOver()
                return
            }
        }

        // Check Split Screen Time Attack timer
        if (raceMode == RaceMode.SPLIT && splitConfig.subMode == SplitScreenSubMode.TIME_ATTACK && countdownTimer <= 0f) {
            splitTimeLimitRemaining = max(0f, splitTimeLimitRemaining - dt)
            if (splitTimeLimitRemaining == 0f) {
                finalizeRaceToGameOver()
                return
            }
        }
        if (splitGraceRemaining > 0f) {
            splitGraceRemaining = max(0f, splitGraceRemaining - dt)
            if (splitGraceRemaining == 0f) {
                finalizeRaceToGameOver()
                return
            }
        }

        // Pickups respawn
        for (p in pickups) {
            p.rotPhase += dt
            if (p.respawnTimer > 0f) {
                p.respawnTimer = max(0f, p.respawnTimer - dt)
            }
        }

        // Gather AI hazard hints
        val hazards = projectiles.filter { it.alive }.map {
            val pk = when (it.kind) {
                ProjectileKind.SHUNT -> PowerUpType.SHUNT
                ProjectileKind.MINE -> PowerUpType.MINE
                ProjectileKind.SNOWBALL -> PowerUpType.SNOWBALL
                ProjectileKind.BOLT -> PowerUpType.BOLT
            }
            AiHazardPos(pk, it.x, it.z, it.targetId)
        }

        val leaderPlayer = racers.firstOrNull { it.isPlayer }
        val playerDist = leaderPlayer?.totalDistance ?: 0f

        // Update Racers
        for (r in racers) {
            if (cheatGodMode && r.isPlayer) r.hp = r.maxHp
            if (cheatInfiniteNitro && r.isPlayer && countdownTimer <= 0f) r.boostTimer = max(r.boostTimer, 0.25f)

            val expired = VehiclePhysics.tickRacerSlotTimers(r, dt)
            if (expired.isNotEmpty() && r.isPlayer) hudDirty = true

            // Ghost HP smooth catch-up
            r.ghostHp += (r.hp - r.ghostHp) * min(1f, 3.2f * dt)

            // Bumblebee robot morph ratio
            val isBee = Catalog.getBeetleSkin(r.carSpec) == BeetleSkin.BUMBLEBEE
            val targetBot = if (isBee && ((r.boostTimer > 0f && r.speed > 26f) || VehiclePhysics.isBumblebeeVictoryRun(r, true))) 1f else 0f
            r.bumblebeeBotRatio += (targetBot - r.bumblebeeBotRatio) * min(1f, 4.5f * dt)

            // Pending Auto-Nitro from Police evade reward
            if (r.pendingAutoNitroTimer > 0f) {
                r.pendingAutoNitroTimer = max(0f, r.pendingAutoNitroTimer - dt)
                if (r.pendingAutoNitroTimer == 0f) {
                    r.boostTimer = max(r.boostTimer, 2.3f)
                    if (r.isPlayer) audio.playPowerUpUse(PowerUpType.NITRO)
                }
            }

            // Compute Input (Rolling Start / Autopilot / Player / Police / AI)
            var input = DriverInput()
            if (countdownTimer > 0f) {
                // Rolling start pace before green light
                val autoDecision = AiController.computeAiDecision(r, racers, emptyList(), builtTrack, playerDist, DifficultyLevel.PRO, dt)
                input = autoDecision.input.copy(throttle = (autoDecision.input.throttle * 0.42f).coerceIn(0.2f, 0.52f))
            } else if (r.finished) {
                val postDecision = AiController.computeAiDecision(r, racers, emptyList(), builtTrack, playerDist, DifficultyLevel.PRO, dt)
                input = postDecision.input.copy(throttle = postDecision.input.throttle * 0.6f)
            } else if (r.isPlayer) {
                input = readHumanInput(r, dt)
            } else {
                if (r.isPolice) stepPoliceTarget(r, dt)
                val dec = AiController.computeAiDecision(r, racers, hazards, builtTrack, playerDist, difficulty, dt)
                input = dec.input
                if (dec.firePowerUp.fire) {
                    activatePowerUp(r, dec.firePowerUp.backward)
                }
                AiController.stepAiSectorLearning(r)
            }

            // Physics step
            val inDraft = computeSlipstream(r)
            r.inDraft = inDraft
            val weatherGrip = when (currentWeather) {
                WeatherType.RAIN -> 0.88f
                WeatherType.STORM -> 0.83f
                WeatherType.SNOW -> 0.76f
                WeatherType.SANDSTORM -> 0.9f
                else -> 1.0f
            }
            val env = EnvironmentForces(
                windX = currentTrackSpec.windX,
                windZ = currentTrackSpec.windZ,
                inDraft = inDraft,
                trackGripMult = currentTrackSpec.gripFactor,
                weatherGripMult = weatherGrip
            )
            val prevWrecked = r.wreckTimer > 0f
            val res = VehiclePhysics.stepRacerPhysics(r, input, builtTrack, dt, totalLaps, raceTime, env)
            if (r.isPlayer && (res.wallImpact > 8f || res.pillarImpact > 5f || res.obstacleImpact > 5f)) {
                audio.playImpact(heavy = res.pillarImpact > 10f)
                triggerCameraShake(r.playerIndex, 0.25f)
            }
            if (!r.isPlayer && (res.wallImpact > 9f || res.pillarImpact > 4f)) {
                AiController.recordAiSectorFault(r, 1)
            }
            if (!prevWrecked && r.wreckTimer > 0f && r.isPolice && r.lastDamagerId != null) {
                val killer = racers.firstOrNull { it.id == r.lastDamagerId }
                if (killer != null && killer.isPlayer) {
                    killer.fanScore += 250
                    killer.kills++
                    awardPlayerPopup(killer.playerIndex, "VIATURA ABATIDA!", 250, "emerald")
                }
            }

            // Finish line crossing
            if (r.finished && r.finishOrder == Int.MAX_VALUE) {
                r.finishOrder = ++finishOrderCounter
                if (r.isPlayer) {
                    if (phase == GamePhase.PLAYING) {
                        TrackMath.computeRaceRankings(racers)
                        audio.playFinishCelebration(r.rank)
                        if (raceMode != RaceMode.SPLIT || racers.count { it.isPlayer && !it.finished } == 0) {
                            phase = GamePhase.FINISHING
                            finishCountdownTimer = 4.2f
                        } else if (splitGraceRemaining < 0f) {
                            splitGraceRemaining = 12f
                        }
                    }
                }
            }

            // Boost Arrows on road
            if (r.arrowBoostCooldown > 0f) r.arrowBoostCooldown = max(0f, r.arrowBoostCooldown - dt)
            else if (r.wreckTimer <= 0f) {
                for (arrow in builtTrack.boostArrows) {
                    val d = hypot(r.x - arrow.x, r.z - arrow.z)
                    if (d < (if (arrow.isLoopEntry) 6.5f else 3.2f) && abs(r.y - arrow.y) < 3.5f) {
                        r.boostTimer = max(r.boostTimer, 1.35f)
                        r.arrowBoostCooldown = 2.0f
                        if (r.isPlayer) {
                            audio.playDriftBoost(2)
                            awardPlayerPopup(r.playerIndex, "BOOST PAD!", 45, "cyan")
                        }
                        break
                    }
                }
            }

            // Pickup collection
            if (powerUpsEnabled && r.wreckTimer <= 0f && countdownTimer <= 0f) {
                for (p in pickups) {
                    if (p.respawnTimer > 0f) continue
                    if (hypot(r.x - p.x, r.z - p.z) < 2.55f && abs(r.y - p.y) < 3.5f) {
                        if (VehiclePhysics.addPowerUpToSlot(r, p.type)) {
                            p.respawnTimer = if (powerUpRespawnRandom) 7f + Random.nextFloat() * 5f else 8f
                            if (r.isPlayer) {
                                audio.playPickup()
                                hudDirty = true
                            }
                            break
                        }
                    }
                }
            }

            // Career rings collection & mission tracking
            if (r.isPlayer && r.playerIndex == 0 && raceMode == RaceMode.CAREER) {
                for (ring in careerRings) {
                    if (ring.collected) continue
                    if (hypot(r.x - ring.x, r.z - ring.z) < 4.2f && abs((r.y + 1.5f) - ring.y) < 4.2f) {
                        ring.collected = true
                        careerRingCount += 1f
                        audio.playPickup()
                        awardPlayerPopup(0, "ARGOLA!", 50, "amber")
                    }
                }
                if (r.drifting) careerDriftAccum += dt
                val m = careerMissionSnapshot?.spec
                if (m?.type == CareerMissionType.HOLD_RANK_TIME && countdownTimer <= 0f && r.rank <= (m.rankThreshold ?: 3)) {
                    careerHoldRankAccum += dt
                    careerHoldRankBest = max(careerHoldRankBest, careerHoldRankAccum)
                }
            }

            // Tire Smoke, Nitro particles & Skid Marks
            emitCarParticlesAndSkids(r, dt)
        }

        // Racer vs Racer collisions
        for (i in 0 until racers.size) {
            for (j in i + 1 until racers.size) {
                val res = VehiclePhysics.resolveRacerPairCollision(racers[i], racers[j])
                if (res.collided) {
                    if (res.impactSpeed > 6f) {
                        spawnBurstParticles(res.contactX, racers[i].y + 0.7f, res.contactZ, 10, 1f, 0.8f, 0.3f)
                        if (racers[i].isPlayer || racers[j].isPlayer) {
                            audio.playImpact(res.impactSpeed > 15f)
                        }
                    }
                }
            }
        }

        // Street Traffic
        if (trafficCars.isNotEmpty()) {
            if (policeActive) VehiclePhysics.applyPoliceTrafficYielding(trafficCars, racers, builtTrack, dt)
            for (tc in trafficCars) {
                VehiclePhysics.stepStreetTrafficUnit(tc, builtTrack, dt)
                for (r in racers) {
                    val cres = VehiclePhysics.resolveTrafficRacerCollision(tc, r)
                    if (cres.collided) {
                        spawnBurstParticles(cres.contactX, tc.y + 0.7f, cres.contactZ, 10, 1f, 0.75f, 0.25f)
                        if (r.isPlayer) {
                            audio.playImpact(cres.relSpeed > 14f)
                            if (cres.trafficWrecked) {
                                r.fanScore += 90
                                awardPlayerPopup(r.playerIndex, "TRÁFEGO NOCAUTE!", 90, "amber")
                            }
                        }
                    }
                }
            }
        }

        // Rural Animals
        stepRuralAnimals(dt)

        // Projectiles
        stepProjectiles(dt)

        // Particles & SkidMarks & Shockwaves
        stepVfx(dt)

        // Rankings & Police radar check + Career mission snapshot
        TrackMath.computeRaceRankings(racers)
        updatePoliceRadarAndAudio(dt)
        updateCareerMissionSnapshot()

        // Engine audio for primary player
        val p0 = racers.firstOrNull { it.isPlayer && it.playerIndex == 0 }
        if (p0 != null) {
            audio.updateEngine(phase == GamePhase.PLAYING || countdownTimer > 0f, p0.rpmRatio, p0.boostTimer > 0f)
        }

        // Emit HUD snapshot ~30Hz
        hudEmitAccum += dt
        if (hudDirty || hudEmitAccum >= 0.032f) {
            hudEmitAccum = 0f
            hudDirty = false
            onHudUpdate(buildHudSnapshot())
        }
    }

    private fun readHumanInput(racer: RacerState, dt: Float): DriverInput {
        val pIdx = racer.playerIndex.coerceIn(0, 3)
        val ts = touchStates[pIdx]
        val stb = splitTouchButtons[pIdx]
        var throttle = 0f
        var brake = 0f
        var steer = 0f
        var drift = ts.drift || stb.drift

        // Touch zones / virtual controls
        if (raceMode == RaceMode.SPLIT) {
            if (stb.throttle || ts.throttle) throttle = 1f
            if (stb.brake || ts.brake) brake = 1f
            steer = (stb.steer + ts.steer).coerceIn(-1f, 1f)
        } else {
            val touchThrot = if (ts.autoAccelerate && !ts.brake) 1f else if (ts.throttle) 1f else 0f
            throttle = max(throttle, touchThrot)
            if (ts.brake) brake = 1f
            steer = ts.steer.coerceIn(-1f, 1f)
        }

        // Hardware Gamepad
        if (abs(gamepadSteer[pIdx]) > 0.08f) steer = gamepadSteer[pIdx].coerceIn(-1f, 1f)
        if (gamepadThrottle[pIdx] > 0.05f) throttle = max(throttle, gamepadThrottle[pIdx])
        if (gamepadBrake[pIdx] > 0.05f) brake = max(brake, gamepadBrake[pIdx])

        // Hardware Keyboard (WASD or Arrows)
        val keys = pressedKeys
        if (keys.isNotEmpty()) {
            val useArrows = pIdx == 1 || (pIdx == 0 && raceMode != RaceMode.SPLIT)
            val useWasd = pIdx == 0
            if (useWasd) {
                if (keys.contains(android.view.KeyEvent.KEYCODE_W)) throttle = 1f
                if (keys.contains(android.view.KeyEvent.KEYCODE_S)) brake = 1f
                if (keys.contains(android.view.KeyEvent.KEYCODE_A)) steer -= 1f
                if (keys.contains(android.view.KeyEvent.KEYCODE_D)) steer += 1f
                if (keys.contains(android.view.KeyEvent.KEYCODE_SHIFT_LEFT)) drift = true
            }
            if (useArrows) {
                if (keys.contains(android.view.KeyEvent.KEYCODE_DPAD_UP)) throttle = 1f
                if (keys.contains(android.view.KeyEvent.KEYCODE_DPAD_DOWN)) brake = 1f
                if (keys.contains(android.view.KeyEvent.KEYCODE_DPAD_LEFT)) steer -= 1f
                if (keys.contains(android.view.KeyEvent.KEYCODE_DPAD_RIGHT)) steer += 1f
            }
        }
        return DriverInput(throttle.coerceIn(0f, 1f), brake.coerceIn(0f, 1f), steer.coerceIn(-1f, 1f), drift)
    }

    private fun computeSlipstream(racer: RacerState): Boolean {
        if (racer.speed < 20f || racer.wreckTimer > 0f) return false
        val fx = sin(racer.heading); val fz = cos(racer.heading)
        for (other in racers) {
            if (other.id == racer.id || other.wreckTimer > 0f) continue
            val dx = other.x - racer.x; val dz = other.z - racer.z
            val distSq = dx * dx + dz * dz
            if (distSq > 900f || distSq < 9f) continue
            val along = dx * fx + dz * fz
            if (along > 3.5f && along < 28f) {
                val lat = abs(dx * cos(racer.heading) - dz * sin(racer.heading))
                if (lat < 2.4f) return true
            }
        }
        return false
    }

    private fun stepPoliceTarget(police: RacerState, dt: Float) {
        var bestTarget: RacerState? = null
        var bestDist = Float.POSITIVE_INFINITY
        for (other in racers) {
            if (other.isPolice || other.wreckTimer > 0f || other.finished) continue
            val spdKmh = other.speed * VehiclePhysics.SPEED_UNITS_TO_KMH
            val d = hypot(other.x - police.x, other.z - police.z)
            if ((spdKmh > 100f || police.policeTargetId == other.id) && d < 185f) {
                if (d < bestDist) {
                    bestDist = d
                    bestTarget = other
                }
            }
        }
        if (bestTarget != null) {
            if (police.policeBehavior != PoliceBehavior.PURSUIT) {
                police.policeBehavior = PoliceBehavior.PURSUIT
                policePursuitStartTime = raceTime
                if (bestTarget.isPlayer) {
                    addFeed("RADAR! ${police.name} em perseguição!", "POLÍCIA", null, "hit")
                }
            }
            police.policeTargetId = bestTarget.id
            VehiclePhysics.stepPoliceCatchupBoost(police, bestTarget, dt)
        } else {
            police.policeBehavior = PoliceBehavior.PATROL
            police.policeTargetId = null
            VehiclePhysics.stepPoliceCatchupBoost(police, null, dt)
        }
    }

    private fun updatePoliceRadarAndAudio(dt: Float) {
        if (!policeActive) {
            audio.updatePoliceSiren(999f, false)
            return
        }
        val p0 = racers.firstOrNull { it.isPlayer && it.playerIndex == 0 } ?: return
        var closestPolice: RacerState? = null
        var closestDist = Float.POSITIVE_INFINITY
        var anyPursuit = false
        for (u in racers) {
            if (!u.isPolice || u.wreckTimer > 0f) continue
            val d = hypot(u.x - p0.x, u.z - p0.z)
            if (u.policeBehavior == PoliceBehavior.PURSUIT && u.policeTargetId == p0.id) {
                anyPursuit = true
            }
            if (d < closestDist) {
                closestDist = d
                closestPolice = u
            }
        }
        audio.updatePoliceSiren(closestDist, anyPursuit || closestDist < 120f)
        if (anyPursuit && raceTime - policePursuitStartTime > 12f && closestDist > 165f && raceTime - lastPoliceRewardBonusTime > 15f) {
            lastPoliceRewardBonusTime = raceTime
            p0.fanScore += 150
            p0.pendingAutoNitroTimer = 2.0f
            awardPlayerPopup(0, "FUGA POLICIAL! NITRO EM 2s", 150, "emerald")
        }
    }

    private fun stepRuralAnimals(dt: Float) {
        if (ruralAnimals.isEmpty()) return
        val n = builtTrack.samples.size
        val halfW = builtTrack.roadWidth * 0.5f
        for (a in ruralAnimals) {
            a.animPhase += dt * (a.speed * 2.2f)
            val s = builtTrack.samples[a.trackIndex.coerceIn(0, n - 1)]
            if (a.state == AnimalMotionState.CROSSING) {
                val step = a.dir * a.speed * dt
                a.lat += step
                if (abs(a.lat) > halfW + 4.5f) {
                    a.dir = -a.dir
                }
                a.x = s.x + s.rx * a.lat
                a.y = s.y
                a.z = s.z + s.rz * a.lat
                a.heading = atan2(s.rx * a.dir, s.rz * a.dir)

                // Check vehicle collision
                if (!a.intangible) {
                    for (r in racers) {
                        if (r.wreckTimer > 0f || r.airHeight > 1.2f) continue
                        if (hypot(r.x - a.x, r.z - a.z) < 2.2f && abs(r.y - a.y) < 3f) {
                            VehiclePhysics.launchAnimalFromImpact(a, r.vx, r.vz, r.speed)
                            r.vx *= 0.62f; r.vz *= 0.62f; r.speed = hypot(r.vx, r.vz)
                            VehiclePhysics.triggerBump(r, 1f, 0.9f)
                            if (r.isPlayer) {
                                audio.playImpact(heavy = true)
                                awardPlayerPopup(r.playerIndex, "IMPACTO ANIMAL!", 0, "rose")
                            }
                            break
                        }
                    }
                }
            } else {
                val proj = TrackMath.projectPointToTrack(builtTrack, a.x, a.z, a.trackIndex, a.y)
                VehiclePhysics.stepLaunchedOrFleeingAnimal(a, proj.nearestY, proj.rx, proj.rz, proj.lateralOffset, dt)
            }
        }
    }

    private fun stepProjectiles(dt: Float) {
        val it = projectiles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            if (!p.alive) {
                it.remove()
                continue
            }
            p.life = max(0f, p.life - dt)
            if (p.life == 0f) {
                p.alive = false
                it.remove()
                continue
            }
            when (p.kind) {
                ProjectileKind.SHUNT -> {
                    p.speed = VehiclePhysics.stepShuntProgressiveSpeed(p.speed, p.targetSpeed, dt)
                    val target = racers.firstOrNull { it.id == p.targetId && it.wreckTimer <= 0f }
                    VehiclePhysics.stepTrackFollowingProjectile(p, builtTrack, target, dt)
                }
                ProjectileKind.BOLT -> {
                    if (VehiclePhysics.stepStraightProjectile(p, builtTrack, dt)) {
                        p.alive = false
                        spawnBurstParticles(p.x, p.y, p.z, 8, 0.9f, 0.4f, 1f)
                        continue
                    }
                }
                ProjectileKind.SNOWBALL -> {
                    p.speed = p.snowSpeedUnits
                    val target = racers.firstOrNull { it.id != p.ownerId && !it.isPolice && it.wreckTimer <= 0f && hypot(it.x - p.x, it.z - p.z) < 28f }
                    VehiclePhysics.stepTrackFollowingProjectile(p, builtTrack, target, dt, hoverHeight = 1.35f, lateralSeekRate = 2.8f)
                }
                ProjectileKind.MINE -> { /* stationary */ }
            }

            // Collision with Racers
            val owner = racers.firstOrNull { it.id == p.ownerId }
            var consumed = false
            for (r in racers) {
                if (r.id == p.ownerId || r.wreckTimer > 0f || r.airHeight > 1.8f) continue
                if (hypot(r.x - p.x, r.z - p.z) <= p.radius + 1.05f && abs(r.y - p.y) < 3.6f) {
                    val rawDmg = when (p.kind) {
                        ProjectileKind.SHUNT -> 34f
                        ProjectileKind.MINE -> 36f
                        ProjectileKind.BOLT -> VehiclePhysics.BOLT_RACER_DAMAGE.toFloat()
                        ProjectileKind.SNOWBALL -> 26f
                    }
                    val dmgRes = VehiclePhysics.applyDamageToRacer(r, if (cheatOneHitKo && owner?.isPlayer == true) 999f else rawDmg)
                    val pType = when (p.kind) {
                        ProjectileKind.SHUNT -> PowerUpType.SHUNT
                        ProjectileKind.BOLT -> PowerUpType.BOLT
                        ProjectileKind.MINE -> PowerUpType.MINE
                        ProjectileKind.SNOWBALL -> PowerUpType.SNOWBALL
                    }
                    if (dmgRes.blockedByShield) {
                        addFeed("${r.name} bloqueou ${p.kind.name}!", null, null, "shield")
                    } else if (owner != null) {
                        VehiclePhysics.applyWeaponImpactToRacer(r, pType, p.dirX, p.dirZ)
                        r.lastDamagerId = owner.id
                        r.lastDamagerTime = raceTime
                        onWeaponHitSuccess(owner, r, pType, dmgRes.wrecked)
                    }
                    p.alive = false
                    consumed = true
                    break
                }
            }
            if (consumed) continue

            // Collision with Traffic NPC
            for (tc in trafficCars) {
                if (tc.wreckTimer > 0f) continue
                if (hypot(tc.x - p.x, tc.z - p.z) <= p.radius + 1.15f) {
                    tc.hp = max(0f, tc.hp - VehiclePhysics.BOLT_TRAFFIC_DAMAGE)
                    if (tc.hp == 0f) tc.wreckTimer = 1.65f
                    p.alive = false
                    spawnBurstParticles(tc.x, tc.y + 0.8f, tc.z, 12, 1f, 0.6f, 0.2f)
                    break
                }
            }
        }
    }

    private fun emitCarParticlesAndSkids(r: RacerState, dt: Float) {
        if ((r.drifting || r.onCurb) && r.speed > 12f && r.airHeight < 0.25f) {
            if (Random.nextFloat() < 0.55f) {
                if (skidMarks.size > 380) skidMarks.removeAt(0)
                val rx = cos(r.heading); val rz = -sin(r.heading)
                val fx = sin(r.heading); val fz = cos(r.heading)
                for (side in floatArrayOf(-0.82f, 0.82f)) {
                    skidMarks.add(
                        SkidMarkData(
                            x = r.x - fx * 1.2f + rx * side,
                            y = r.y,
                            z = r.z - fz * 1.2f + rz * side,
                            heading = r.heading,
                            life = 2.6f,
                            maxLife = 2.6f
                        )
                    )
                }
            }
            if (Random.nextFloat() < 0.45f) {
                if (smokeParticles.size > 240) smokeParticles.removeAt(0)
                val fx = sin(r.heading); val fz = cos(r.heading)
                smokeParticles.add(
                    ParticleData(
                        x = r.x - fx * 1.5f + (Random.nextFloat() - 0.5f) * 0.9f,
                        y = r.y + 0.25f,
                        z = r.z - fz * 1.5f + (Random.nextFloat() - 0.5f) * 0.9f,
                        vx = (Random.nextFloat() - 0.5f) * 1.6f,
                        vy = 0.8f + Random.nextFloat() * 1.5f,
                        vz = (Random.nextFloat() - 0.5f) * 1.6f,
                        life = 0.5f,
                        maxLife = 0.5f,
                        size = 0.55f,
                        r = 0.82f, g = 0.84f, b = 0.88f,
                        additive = false
                    )
                )
            }
        }
        if (r.boostTimer > 0f && Random.nextFloat() < 0.7f) {
            if (particles.size > 380) particles.removeAt(0)
            val fx = sin(r.heading); val fz = cos(r.heading)
            particles.add(
                ParticleData(
                    x = r.x - fx * 2.2f + (Random.nextFloat() - 0.5f) * 0.5f,
                    y = r.y + 0.42f,
                    z = r.z - fz * 2.2f + (Random.nextFloat() - 0.5f) * 0.5f,
                    vx = -fx * 6f, vy = 0.4f, vz = -fz * 6f,
                    life = 0.22f, maxLife = 0.22f, size = 0.35f,
                    r = 0.2f, g = 0.85f, b = 1f
                )
            )
        }
    }

    private fun stepWeatherAndStorm(dt: Float) {
        if (currentWeather == WeatherType.STORM) {
            stormLightningTimer -= dt
            if (stormLightningTimer <= 0f) {
                stormLightningTimer = 3.5f + Random.nextFloat() * 5.5f
                lightningFlashAlpha = 0.9f
                val p0 = racers.firstOrNull { it.isPlayer }
                if (p0 != null) {
                    val baseX = p0.x + (Random.nextFloat() - 0.5f) * 90f
                    val baseZ = p0.z + (Random.nextFloat() - 0.5f) * 90f
                    val pts = FloatArray(7 * 3)
                    for (k in 0 until 7) {
                        val frac = k / 6f
                        pts[k * 3] = baseX + (if (k == 0) 0f else (Random.nextFloat() - 0.5f) * 7f)
                        pts[k * 3 + 1] = p0.y + 52f * (1f - frac)
                        pts[k * 3 + 2] = baseZ + (if (k == 0) 0f else (Random.nextFloat() - 0.5f) * 7f)
                    }
                    lightningBolts.add(LightningBoltData(pts, 0.24f, 0.24f))
                }
            }
        }
        lightningFlashAlpha = max(0f, lightningFlashAlpha - dt * 3.8f)

        val isSand = currentWeather == WeatherType.SANDSTORM
        val isSnow = currentWeather == WeatherType.SNOW
        for (f in weatherFlakes) {
            f.swayPhase += dt * 3f
            f.oy -= (if (isSnow) f.speedY * 0.35f else if (isSand) f.speedY * 0.15f else f.speedY * 1.4f) * dt
            if (isSnow) f.ox += sin(f.swayPhase) * 2.2f * dt
            if (isSand) f.ox += 16f * dt
            if (f.oy < -3f) f.oy += 24f
            if (f.ox > 28f) f.ox -= 56f
            if (f.ox < -28f) f.ox += 56f
        }
    }

    private fun stepVfx(dt: Float) {
        val pIt = particles.iterator()
        while (pIt.hasNext()) {
            val p = pIt.next()
            p.life -= dt
            if (p.life <= 0f) { pIt.remove(); continue }
            p.vy -= 12f * dt
            p.x += p.vx * dt; p.y += p.vy * dt; p.z += p.vz * dt
        }
        val sIt = smokeParticles.iterator()
        while (sIt.hasNext()) {
            val s = sIt.next()
            s.life -= dt
            if (s.life <= 0f) { sIt.remove(); continue }
            s.x += s.vx * dt; s.y += s.vy * dt; s.z += s.vz * dt
        }
        val skIt = skidMarks.iterator()
        while (skIt.hasNext()) {
            val sk = skIt.next()
            sk.life -= dt
            if (sk.life <= 0f) skIt.remove()
        }
        val wIt = shockwaves.iterator()
        while (wIt.hasNext()) {
            val w = wIt.next()
            w.life -= dt
            if (w.life <= 0f) wIt.remove()
        }
        val lIt = lightningBolts.iterator()
        while (lIt.hasNext()) {
            val l = lIt.next()
            l.life -= dt
            if (l.life <= 0f) lIt.remove()
        }
        for (i in 0 until 4) {
            if (viewportPopupTimer[i] > 0f) {
                viewportPopupTimer[i] = max(0f, viewportPopupTimer[i] - dt)
                if (viewportPopupTimer[i] == 0f) viewportPopup[i] = null
            }
            val b = viewportBanner[i]
            if (b != null) {
                val nt = max(0f, b.timer - dt)
                viewportBanner[i] = if (nt <= 0f) null else b.copy(timer = nt)
            }
        }
    }

    private fun updateCareerMissionSnapshot() {
        val snap = careerMissionSnapshot ?: return
        if (raceMode != RaceMode.CAREER) return
        val p0 = racers.firstOrNull { it.isPlayer && it.playerIndex == 0 } ?: return
        val spec = snap.spec
        val curVal = when (spec.type) {
            CareerMissionType.RINGS -> careerRingCount
            CareerMissionType.WRECK_ENEMIES -> careerWreckCount
            CareerMissionType.HIT_POWERUP -> careerHitCount
            CareerMissionType.USE_POWERUP -> careerUseCount
            CareerMissionType.DRIFT_SECONDS -> careerDriftAccum
            CareerMissionType.FINISH_UNDER_TIME -> raceTime
            CareerMissionType.HOLD_RANK_TIME -> careerHoldRankBest
            CareerMissionType.FINISH_RANK -> p0.rank.toFloat()
        }
        val done = when (spec.type) {
            CareerMissionType.FINISH_UNDER_TIME -> p0.finished && p0.finishTime <= spec.targetValue
            CareerMissionType.FINISH_RANK -> p0.finished && p0.rank <= (spec.rankThreshold ?: 1)
            else -> curVal >= spec.targetValue
        }
        val failed = when (spec.type) {
            CareerMissionType.FINISH_UNDER_TIME -> !done && ((p0.finished && p0.finishTime > spec.targetValue) || raceTime > spec.targetValue)
            CareerMissionType.FINISH_RANK -> p0.finished && p0.rank > (spec.rankThreshold ?: 1)
            else -> p0.finished && !done
        }
        careerMissionSnapshot = snap.copy(
            currentValue = curVal,
            completed = done,
            failed = failed,
            statusText = CareerMissions.buildMissionStatusText(spec, curVal, done, failed, p0.rank, snap.rewardPoints)
        )
    }

    private fun finalizeRaceToGameOver() {
        if (resultEmittedForRace) return
        resultEmittedForRace = true
        phase = GamePhase.GAMEOVER
        audio.updateEngine(false, 0f, false)
        audio.updatePoliceSiren(999f, false)

        // Ensure everyone has a finish time estimate
        for (r in racers) {
            if (!r.isPolice && !r.finished) {
                r.finishTime = raceTime + max(0.5f, (totalLaps * builtTrack.totalLength - r.totalDistance) / max(15f, r.speed))
            }
        }
        val sorted = TrackMath.computeRaceRankings(racers)
        if (raceMode == RaceMode.SPLIT) {
            splitWinnerIndex = sorted.firstOrNull { it.isPlayer }?.playerIndex
        }
        updateCareerMissionSnapshot()

        val p0 = racers.firstOrNull { it.isPlayer && it.playerIndex == 0 }
        val p0Rank = p0?.rank ?: 12
        val medal = if (raceMode == RaceMode.CAREER) CareerMissions.getMedalForRank(p0Rank) else CareerMedal.NONE
        val missionDone = careerMissionSnapshot?.completed == true
        val bestLap = racers.filter { it.isPlayer && it.bestLapTime > 0f }.minOfOrNull { it.bestLapTime } ?: 0f
        val p0Entry = p0?.let {
            RaceResultEntry(it.rank, it.id, it.name, it.countryCode, it.carSpec.name, it.carSpec.category, true, 0, false, it.finishTime, it.bestLapTime, it.fanScore, it.colorHex)
        }
        onRecordResult(p0Entry, bestLap, currentTrackSpec.id, p0?.carSpec?.name ?: "", medal, missionDone, careerMissionSnapshot)
        hudDirty = true
        onHudUpdate(buildHudSnapshot())
    }

    fun getEnvironmentLighting(playerRef: RacerState?): EnvironmentLighting {
        if (showcaseMode) {
            return EnvironmentLighting(
                skyTopHex = 0xFF090D16.toInt(), skyHorizonHex = 0xFF1E293B.toInt(),
                fogHex = 0xFF0F172A.toInt(), fogNear = 25f, fogFar = 120f, fogExpDensity = 0.008f,
                sunDirX = 0.45f, sunDirY = 0.85f, sunDirZ = 0.45f,
                sunColorHex = 0xFFFFFFFF.toInt(), sunIntensity = 0.9f,
                hemiSkyHex = 0xFF93C5FD.toInt(), hemiGroundHex = 0xFF1E293B.toInt(),
                ambientIntensity = 0.72f, nightFactor = 0.4f, headlightStrength = 0f
            )
        }
        val inTunnel = playerRef?.let {
            TrackMath.isWorldPosInTunnel(builtTrack, currentTrackSpec.tunnelZones, it.x, it.z, it.trackIndex, it.y)
        } ?: false
        val isNight = currentWeather == WeatherType.NIGHT || currentTrackSpec.theme == TrackTheme.NEON || currentTrackSpec.theme == TrackTheme.CYBERPUNK
        val isStorm = currentWeather == WeatherType.STORM
        val isFog = currentWeather == WeatherType.FOG
        val isRain = currentWeather == WeatherType.RAIN
        val isSand = currentWeather == WeatherType.SANDSTORM

        val skyTop = when {
            isNight -> 0xFF030712.toInt()
            isStorm -> 0xFF1E293B.toInt()
            isFog -> 0xFF94A3B8.toInt()
            isSand -> 0xFF92400E.toInt()
            else -> currentTrackSpec.skyTopHex
        }
        val skyHor = when {
            isNight -> 0xFF0F172A.toInt()
            isStorm -> 0xFF334155.toInt()
            isFog -> 0xFFCBD5E1.toInt()
            isSand -> 0xFFD97706.toInt()
            else -> currentTrackSpec.skyHorizonHex
        }
        val fogHex = when {
            inTunnel -> 0xFF090D16.toInt()
            isFog -> 0xFFCBD5E1.toInt()
            isSand -> 0xFFD97706.toInt()
            else -> currentTrackSpec.fogHex
        }
        val fogNear = if (inTunnel) 18f else if (isFog) 16f else if (isSand) 22f else 95f
        val fogFar = if (inTunnel) 95f else if (isFog) 125f else if (isSand) 180f else 365f
        val sunInt = (if (isNight) 0.35f else if (isStorm || isRain) 0.52f else 1.0f) + lightningFlashAlpha * 1.4f
        val ambInt = (if (inTunnel) 0.32f else if (isNight) 0.44f else 0.78f) + lightningFlashAlpha * 0.9f
        val headStrength = if (inTunnel || isNight || isStorm) 1.0f else if (isRain || isFog) 0.45f else 0f

        return EnvironmentLighting(
            skyTopHex = skyTop,
            skyHorizonHex = skyHor,
            fogHex = fogHex,
            fogNear = fogNear,
            fogFar = fogFar,
            fogExpDensity = if (isFog) 0.011f else if (isSand) 0.007f else 0.0020f,
            sunDirX = 0.42f, sunDirY = if (isNight) 0.48f else 0.78f, sunDirZ = 0.46f,
            sunColorHex = if (isNight) 0xFF93C5FD.toInt() else 0xFFFFFBEB.toInt(),
            sunIntensity = sunInt,
            hemiSkyHex = skyHor,
            hemiGroundHex = currentTrackSpec.groundHex,
            ambientIntensity = ambInt,
            nightFactor = if (isNight) 1f else 0f,
            headlightStrength = headStrength
        )
    }

    fun computeShowcaseCamera(aspect: Float, viewportIdx: Int, totalViewports: Int): CameraTransform {
        val dist = if (showcaseSplitMode) 6.4f else 6.2f
        val yaw = showcaseYawOffset + showcaseTime * 0.35f
        val pitch = showcasePitchOffset
        val cx = sin(yaw) * cos(pitch) * dist
        val cy = 0.95f + sin(pitch) * dist
        val cz = cos(yaw) * cos(pitch) * dist
        return buildCameraTransform(cx, cy, cz, 0f, 0.72f, 0f, 46f, aspect, flipped180 = false)
    }

    fun computeViewportCamera(viewportIdx: Int, aspect: Float, flipped180: Boolean, dt: Float): CameraTransform {
        val target = racers.firstOrNull { it.isPlayer && it.playerIndex == viewportIdx }
            ?: racers.firstOrNull { it.isPlayer }
            ?: return buildCameraTransform(0f, 12f, -20f, 0f, 0f, 0f, 65f, aspect, flipped180)

        val smooth = camSmooth[viewportIdx.coerceIn(0, 3)]
        val mode = cameraModes[viewportIdx.coerceIn(0, 3)]

        val fx = sin(target.heading); val fz = cos(target.heading)
        val spdNorm = (target.speed / 100f).coerceIn(0f, 1.2f)
        val boostFov = if (target.boostTimer > 0f) 11f else 0f
        val targetFov = (when (mode) {
            CameraMode.BLUR_CLOSE -> 64f + spdNorm * 14f + boostFov
            CameraMode.BLUR_FAR -> 68f + spdNorm * 15f + boostFov
            CameraMode.BUMPER -> 74f + spdNorm * 12f + boostFov
        }).coerceIn(58f, 94f)
        smooth.currentFov += (targetFov - smooth.currentFov) * min(1f, 8f * dt)

        val desiredX: Float
        val desiredY: Float
        val desiredZ: Float
        val lookX: Float
        val lookY: Float
        val lookZ: Float

        if (phase == GamePhase.FINISHING || phase == GamePhase.GAMEOVER) {
            val orbit = raceTime * 1.15f
            desiredX = target.x + sin(orbit) * 8.5f
            desiredY = target.y + target.airHeight + 3.2f
            desiredZ = target.z + cos(orbit) * 8.5f
            lookX = target.x
            lookY = target.y + target.airHeight + 1.0f
            lookZ = target.z
        } else if (mode == CameraMode.BUMPER) {
            desiredX = target.x + fx * 1.15f
            desiredY = target.y + target.airHeight + 1.48f
            desiredZ = target.z + fz * 1.15f
            lookX = target.x + fx * 28f
            lookY = target.y + target.airHeight + 1.1f + target.slopeGrade * 10f
            lookZ = target.z + fz * 28f
        } else {
            val backDist = if (mode == CameraMode.BLUR_CLOSE) 6.3f else 8.8f
            val height = if (mode == CameraMode.BLUR_CLOSE) 2.65f else 3.85f
            desiredX = target.x - fx * backDist
            desiredY = target.y + target.airHeight + height
            desiredZ = target.z - fz * backDist
            lookX = target.x + fx * 14f
            lookY = target.y + target.airHeight + 1.15f + target.slopeGrade * 6f
            lookZ = target.z + fz * 14f
        }

        if (!smooth.initialized || mode == CameraMode.BUMPER) {
            smooth.posX = desiredX; smooth.posY = desiredY; smooth.posZ = desiredZ
            smooth.lookX = lookX; smooth.lookY = lookY; smooth.lookZ = lookZ
            smooth.initialized = true
        } else {
            val posAlpha = 1f - exp(-15f * dt)
            val lookAlpha = 1f - exp(-18f * dt)
            smooth.posX += (desiredX - smooth.posX) * posAlpha
            smooth.posY += (desiredY - smooth.posY) * posAlpha
            smooth.posZ += (desiredZ - smooth.posZ) * posAlpha
            smooth.lookX += (lookX - smooth.lookX) * lookAlpha
            smooth.lookY += (lookY - smooth.lookY) * lookAlpha
            smooth.lookZ += (lookZ - smooth.lookZ) * lookAlpha
        }

        smooth.shake = max(0f, smooth.shake - dt * 1.8f)
        val sx = (Random.nextFloat() - 0.5f) * smooth.shake * 0.55f
        val sy = (Random.nextFloat() - 0.5f) * smooth.shake * 0.45f

        return buildCameraTransform(
            smooth.posX + sx, smooth.posY + sy, smooth.posZ,
            smooth.lookX, smooth.lookY, smooth.lookZ,
            smooth.currentFov, aspect, flipped180
        )
    }

    fun computeRearviewMirrorCamera(player: RacerState, aspect: Float): CameraTransform {
        val fx = sin(player.heading); val fz = cos(player.heading)
        val camX = player.x - fx * 1.6f
        val camY = player.y + player.airHeight + 1.95f
        val camZ = player.z - fz * 1.6f
        val lookX = player.x - fx * 32f
        val lookY = player.y + player.airHeight + 1.35f
        val lookZ = player.z - fz * 32f
        return buildCameraTransform(camX, camY, camZ, lookX, lookY, lookZ, 68f, aspect, flipped180 = false, farClip = 240f)
    }

    private fun buildCameraTransform(
        px: Float, py: Float, pz: Float,
        lx: Float, ly: Float, lz: Float,
        fovDeg: Float, aspect: Float, flipped180: Boolean,
        farClip: Float = 410f
    ): CameraTransform {
        val view = FloatArray(16)
        val proj = FloatArray(16)
        val vp = FloatArray(16)
        val upY = if (flipped180) -1f else 1f
        Matrix.setLookAtM(view, 0, px, py, pz, lx, ly, lz, 0f, upY, 0f)
        Matrix.perspectiveM(proj, 0, fovDeg, aspect.coerceAtLeast(0.2f), 0.35f, farClip)
        Matrix.multiplyMM(vp, 0, proj, 0, view, 0)

        val dx = lx - px; val dy = ly - py; val dz = lz - pz
        val dLen = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.001f)
        val fx = dx / dLen; val fy = dy / dLen; val fz = dz / dLen
        // Right vector from view matrix first column
        val rx = view[0]; val ry = view[4]; val rz = view[8]
        val ux = view[1]; val uy = view[5]; val uz = view[9]
        return CameraTransform(view, proj, vp, px, py, pz, fx, fy, fz, rx, ry, rz, ux, uy, uz)
    }

    fun getTargetForPlayer(racer: RacerState): RacerState? {
        val activeSlotItem = racer.slots[racer.activeSlot]
        if (activeSlotItem == PowerUpType.SHUNT || activeSlotItem == PowerUpType.BOLT) {
            return VehiclePhysics.selectShuntTarget(racer, racers, builtTrack, backward = false, maxRange = 180f)
        }
        return null
    }

    fun buildHudSnapshot(): HudSnapshot {
        val p0 = racers.firstOrNull { it.isPlayer && it.playerIndex == 0 }
        val sorted = TrackMath.computeRaceRankings(racers)
        val results = sorted.map {
            RaceResultEntry(
                it.rank, it.id, it.name, it.countryCode, it.carSpec.name,
                it.carSpec.category, it.isPlayer, it.playerIndex, it.isRival,
                it.finishTime, it.bestLapTime, it.fanScore, it.colorHex
            )
        }

        val minimap = racers.map {
            MinimapRacerDot(it.x, it.z, it.isPlayer, it.playerIndex, it.isRival, it.isPolice, it.colorHex)
        }

        val splitVps = if (raceMode == RaceMode.SPLIT) {
            val pCount = splitConfig.playerCount.coerceIn(2, 4)
            (0 until pCount).mapNotNull { idx ->
                val r = racers.firstOrNull { it.isPlayer && it.playerIndex == idx } ?: return@mapNotNull null
                val cfg = splitConfig.players.getOrNull(idx)
                buildSplitViewportHud(r, cfg?.controlScheme?.label ?: "Toque")
            }
        } else emptyList()

        if (p0 == null) {
            return HudSnapshot(phase = phase, weather = currentWeather, results = results, minimapRacers = minimap)
        }

        val kmRemaining = ((totalLaps * builtTrack.totalLength - p0.totalDistance).coerceAtLeast(0f) / 1000f)
        val incomingMissile = findIncomingMissileWarning(p0)
        val policeAlert = findPoliceAlertInfo(p0)
        val wrongWay = computeWrongWay(p0)
        val slotsUi = (0 until 3).map { s ->
            PowerUpSlotUi(
                type = p0.slots[s],
                charges = p0.slotCharges[s],
                expireTimer = p0.slotExpireTimers[s],
                normX = p0.bagScreenSlots[s].normX,
                normY = p0.bagScreenSlots[s].normY,
                visible = p0.bagScreenSlots[s].visible
            )
        }
        val target = getTargetForPlayer(p0)
        val lockedInfo = if (target != null && p0.slots[p0.activeSlot] == PowerUpType.SHUNT) {
            LockedTargetInfo(target.name, target.isRival, hypot(target.x - p0.x, target.z - p0.z), 0.5f, 0.35f, true)
        } else null
        val boltInfo = if (p0.slots[p0.activeSlot] == PowerUpType.BOLT) {
            BoltSightInfo(0.5f, 0.44f, target != null, true)
        } else null

        val odKmh = if (p0.carSpec.bodyStyle == CarBodyStyle.BEETLE) {
            VehiclePhysics.computeBeetleOverdriveBonusKmh(p0.cleanRunTime)
        } else 0

        return HudSnapshot(
            phase = phase,
            countdown = countdownStep,
            countdownLabel = countdownLabel,
            finishCountdown = ceil(finishCountdownTimer).toInt(),
            rank = p0.rank,
            totalRacers = sorted.size,
            lap = p0.lap.coerceIn(1, totalLaps),
            totalLaps = totalLaps,
            raceTime = raceTime,
            bestLapTime = p0.bestLapTime,
            speedKmh = (p0.speed * VehiclePhysics.SPEED_UNITS_TO_KMH).roundToInt(),
            rpmRatio = p0.rpmRatio,
            gear = p0.gear,
            gearCount = VehiclePhysics.getCarGearCount(p0.carSpec),
            braking = touchStates[0].brake,
            onCurb = p0.onCurb,
            surfaceType = p0.surfaceType,
            inDraft = p0.inDraft,
            slopePct = (p0.slopeGrade * 100f).roundToInt(),
            rollingOver = p0.rolloverTimer > 0f,
            hp = p0.hp,
            maxHp = p0.maxHp,
            ghostHp = p0.ghostHp,
            slots = slotsUi,
            activeSlot = p0.activeSlot,
            boostActive = p0.boostTimer > 0f,
            boostRemaining = p0.boostTimer,
            beetleOverdriveBonusKmh = odKmh,
            isPointToPoint = builtTrack.isPointToPoint,
            routeProgressPct = (p0.progress * 100f).roundToInt().coerceIn(0, 100),
            distanceKmRemaining = kmRemaining,
            policeActive = policeActive,
            policeAlertInfo = policeAlert,
            autoNitroCountdown = p0.pendingAutoNitroTimer,
            shieldActive = p0.shieldTimer > 0f,
            shieldRemaining = p0.shieldTimer,
            drifting = p0.drifting,
            wrongWay = wrongWay,
            wrecked = p0.wreckTimer > 0f,
            fanScore = p0.fanScore,
            cameraMode = cameraModes[0],
            weather = currentWeather,
            incomingThreat = incomingMissile != null,
            missileWarning = incomingMissile,
            activePowerUpBanner = viewportBanner[0],
            lockedTarget = lockedInfo,
            boltSight = boltInfo,
            combatFeed = combatFeed.toList(),
            popup = viewportPopup[0],
            careerMission = careerMissionSnapshot,
            minimapRacers = minimap,
            results = results,
            isSplitScreen = raceMode == RaceMode.SPLIT,
            splitPlayerCount = splitConfig.playerCount,
            splitSubMode = splitConfig.subMode,
            splitMobileTabletopNoGamepad = splitConfig.mobileTabletopNoGamepad,
            splitTimeRemainingSec = if (splitConfig.subMode == SplitScreenSubMode.TIME_ATTACK) ceil(splitTimeLimitRemaining).toInt() else null,
            splitGraceRemainingSec = if (splitGraceRemaining > 0f) ceil(splitGraceRemaining).toInt() else null,
            splitWinnerIndex = splitWinnerIndex,
            splitViewports = splitVps
        )
    }

    private fun buildSplitViewportHud(r: RacerState, ctrlLabel: String): SplitViewportHudSnapshot {
        val inc = findIncomingMissileWarning(r)
        val slots = (0 until 3).map { s ->
            PowerUpSlotUi(
                type = r.slots[s], charges = r.slotCharges[s], expireTimer = r.slotExpireTimers[s],
                normX = r.bagScreenSlots[s].normX, normY = r.bagScreenSlots[s].normY, visible = r.bagScreenSlots[s].visible
            )
        }
        val target = getTargetForPlayer(r)
        return SplitViewportHudSnapshot(
            playerIndex = r.playerIndex,
            name = r.name,
            accentHex = SplitScreenHelper.SPLIT_PLAYER_ACCENTS.getOrElse(r.playerIndex) { 0xFF06B6D4.toInt() },
            controlLabel = ctrlLabel,
            rank = r.rank,
            lap = r.lap.coerceIn(1, totalLaps),
            totalLaps = totalLaps,
            speedKmh = (r.speed * VehiclePhysics.SPEED_UNITS_TO_KMH).roundToInt(),
            rpmRatio = r.rpmRatio,
            gear = r.gear,
            gearCount = VehiclePhysics.getCarGearCount(r.carSpec),
            braking = splitTouchButtons[r.playerIndex].brake || touchStates[r.playerIndex].brake,
            inDraft = r.inDraft,
            drifting = r.drifting,
            hp = r.hp,
            maxHp = r.maxHp,
            ghostHp = r.ghostHp,
            slots = slots,
            activeSlot = r.activeSlot,
            boostActive = r.boostTimer > 0f,
            boostRemaining = r.boostTimer,
            shieldActive = r.shieldTimer > 0f,
            shieldRemaining = r.shieldTimer,
            wrongWay = computeWrongWay(r),
            wrecked = r.wreckTimer > 0f,
            finished = r.finished,
            finishOrder = if (r.finished) r.finishOrder else 0,
            fanScore = r.fanScore,
            routeProgressPct = (r.progress * 100f).roundToInt().coerceIn(0, 100),
            distanceKmRemaining = ((totalLaps * builtTrack.totalLength - r.totalDistance).coerceAtLeast(0f) / 1000f),
            incomingThreat = inc != null,
            missileWarning = inc,
            activePowerUpBanner = viewportBanner[r.playerIndex],
            lockedTarget = if (target != null && r.slots[r.activeSlot] == PowerUpType.SHUNT)
                LockedTargetInfo(target.name, target.isRival, hypot(target.x - r.x, target.z - r.z), 0.5f, 0.35f, true) else null,
            boltSight = if (r.slots[r.activeSlot] == PowerUpType.BOLT) BoltSightInfo(0.5f, 0.44f, target != null, true) else null,
            popup = viewportPopup[r.playerIndex],
            cameraMode = cameraModes[r.playerIndex]
        )
    }

    private fun findIncomingMissileWarning(r: RacerState): MissileWarningInfo? {
        for (p in projectiles) {
            if (!p.alive || p.targetId != r.id) continue
            val d = hypot(p.x - r.x, p.z - r.z)
            if (d < 130f) {
                val eta = d / max(20f, p.speed)
                audio.playMissileLockWarning(eta)
                return MissileWarningInfo(eta, d, p.kind.name)
            }
        }
        return null
    }

    private fun findPoliceAlertInfo(p0: RacerState): PoliceAlertInfo? {
        if (!policeActive) return null
        val activeUnit = racers.filter { it.isPolice && it.wreckTimer <= 0f }
            .minByOrNull { hypot(it.x - p0.x, it.z - p0.z) } ?: return null
        val d = hypot(activeUnit.x - p0.x, activeUnit.z - p0.z)
        if (d > 175f && activeUnit.policeBehavior != PoliceBehavior.PURSUIT) return null
        val tgt = racers.firstOrNull { it.id == activeUnit.policeTargetId }
        return PoliceAlertInfo(
            id = activeUnit.id,
            name = activeUnit.name,
            hp = activeUnit.hp,
            maxHp = activeUnit.maxHp,
            distM = d,
            chasingPlayer = activeUnit.policeTargetId == p0.id,
            targetName = tgt?.name,
            screenX = 0.5f,
            screenY = 0.25f,
            visible3d = d < 90f
        )
    }

    private fun computeWrongWay(r: RacerState): Boolean {
        if (r.speed < 8f || r.wreckTimer > 0f || countdownTimer > 0f) return false
        val s = builtTrack.samples[r.trackIndex.coerceIn(0, builtTrack.samples.size - 1)]
        val dot = sin(r.heading) * s.tx + cos(r.heading) * s.tz
        return dot < -0.45f
    }
}
