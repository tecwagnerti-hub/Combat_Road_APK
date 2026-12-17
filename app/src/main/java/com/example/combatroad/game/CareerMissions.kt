package com.example.combatroad.game

import com.example.combatroad.model.*
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

object CareerMissions {

    val CAREER_TRACK_ORDER = listOf(
        "costa-do-sol",
        "floresta-esmeralda",
        "interlagos",
        "canion-dourado",
        "pico-glacial",
        "viaduto-tunel",
        "metropole-neon",
        "neo-seul-cyberpunk"
    )

    val CAREER_STAGE_LAPS = mapOf(
        "costa-do-sol" to 2,
        "floresta-esmeralda" to 2,
        "interlagos" to 2,
        "canion-dourado" to 3,
        "pico-glacial" to 3,
        "viaduto-tunel" to 3,
        "metropole-neon" to 3,
        "neo-seul-cyberpunk" to 3
    )

    val CAREER_MEDAL_POINTS = mapOf(
        CareerMedal.NONE to 0,
        CareerMedal.BRONZE to 45,
        CareerMedal.SILVER to 90,
        CareerMedal.GOLD to 150
    )

    val CAREER_MEDAL_LABELS = mapOf(
        CareerMedal.NONE to "Sem Medalha",
        CareerMedal.BRONZE to "Bronze",
        CareerMedal.SILVER to "Prata",
        CareerMedal.GOLD to "Ouro"
    )

    private val MISSION_DIFFICULTY_MULTS = mapOf(
        CareerMissionDifficulty.FACIL to 1.0f,
        CareerMissionDifficulty.MEDIA to 1.25f,
        CareerMissionDifficulty.DIFICIL to 1.55f
    )

    private val AI_DIFFICULTY_MULTS = mapOf(
        DifficultyLevel.AMADOR to 1.0f,
        DifficultyLevel.PRO to 1.3f,
        DifficultyLevel.LENDA to 1.65f
    )

    private val AI_MEDAL_MULTS = mapOf(
        DifficultyLevel.AMADOR to 1.0f,
        DifficultyLevel.PRO to 1.25f,
        DifficultyLevel.LENDA to 1.55f
    )

    private data class WeightedWeather(val weather: WeatherType, val weight: Int)

    private val CAREER_WEATHER_POOLS: Map<TrackTheme, List<WeightedWeather>> = mapOf(
        TrackTheme.COASTAL to listOf(
            WeightedWeather(WeatherType.CLEAR, 46), WeightedWeather(WeatherType.RAIN, 28),
            WeightedWeather(WeatherType.FOG, 14), WeightedWeather(WeatherType.STORM, 12)
        ),
        TrackTheme.FOREST to listOf(
            WeightedWeather(WeatherType.CLEAR, 32), WeightedWeather(WeatherType.FOG, 30),
            WeightedWeather(WeatherType.RAIN, 24), WeightedWeather(WeatherType.STORM, 14)
        ),
        TrackTheme.INTERLAGOS to listOf(
            WeightedWeather(WeatherType.CLEAR, 32), WeightedWeather(WeatherType.RAIN, 30),
            WeightedWeather(WeatherType.NIGHT, 20), WeightedWeather(WeatherType.STORM, 18)
        ),
        TrackTheme.CANYON to listOf(
            WeightedWeather(WeatherType.CLEAR, 46), WeightedWeather(WeatherType.SANDSTORM, 40),
            WeightedWeather(WeatherType.FOG, 14)
        ),
        TrackTheme.ALPINE to listOf(
            WeightedWeather(WeatherType.SNOW, 46), WeightedWeather(WeatherType.FOG, 24),
            WeightedWeather(WeatherType.CLEAR, 18), WeightedWeather(WeatherType.STORM, 12)
        ),
        TrackTheme.NEON to listOf(
            WeightedWeather(WeatherType.RAIN, 34), WeightedWeather(WeatherType.STORM, 30),
            WeightedWeather(WeatherType.CLEAR, 22), WeightedWeather(WeatherType.FOG, 14)
        ),
        TrackTheme.VIADUCT to listOf(
            WeightedWeather(WeatherType.RAIN, 36), WeightedWeather(WeatherType.FOG, 26),
            WeightedWeather(WeatherType.STORM, 20), WeightedWeather(WeatherType.CLEAR, 18)
        ),
        TrackTheme.RIO_COAST to listOf(
            WeightedWeather(WeatherType.CLEAR, 50), WeightedWeather(WeatherType.NIGHT, 24),
            WeightedWeather(WeatherType.RAIN, 16), WeightedWeather(WeatherType.STORM, 10)
        ),
        TrackTheme.PAULISTA to listOf(
            WeightedWeather(WeatherType.NIGHT, 32), WeightedWeather(WeatherType.RAIN, 30),
            WeightedWeather(WeatherType.CLEAR, 24), WeightedWeather(WeatherType.STORM, 14)
        ),
        TrackTheme.SERRA_RASTRO to listOf(
            WeightedWeather(WeatherType.CLEAR, 40), WeightedWeather(WeatherType.NIGHT, 24),
            WeightedWeather(WeatherType.RAIN, 24), WeightedWeather(WeatherType.STORM, 12)
        ),
        TrackTheme.NATAL_BRIDGE to listOf(
            WeightedWeather(WeatherType.CLEAR, 52), WeightedWeather(WeatherType.NIGHT, 22),
            WeightedWeather(WeatherType.RAIN, 16), WeightedWeather(WeatherType.STORM, 10)
        ),
        TrackTheme.BRASILIA_EIXAO to listOf(
            WeightedWeather(WeatherType.CLEAR, 48), WeightedWeather(WeatherType.NIGHT, 24),
            WeightedWeather(WeatherType.RAIN, 18), WeightedWeather(WeatherType.STORM, 10)
        ),
        TrackTheme.CYBERPUNK to listOf(
            WeightedWeather(WeatherType.NIGHT, 40), WeightedWeather(WeatherType.RAIN, 28),
            WeightedWeather(WeatherType.STORM, 20), WeightedWeather(WeatherType.FOG, 12)
        )
    )

    fun getMedalForRank(rank: Int): CareerMedal = when {
        rank == 1 -> CareerMedal.GOLD
        rank in 2..3 -> CareerMedal.SILVER
        rank in 4..6 -> CareerMedal.BRONZE
        else -> CareerMedal.NONE
    }

    fun getMedalStarCount(medal: CareerMedal?): Int = (medal ?: CareerMedal.NONE).rank

    fun medalPassesTrack(medal: CareerMedal?): Boolean =
        medal == CareerMedal.BRONZE || medal == CareerMedal.SILVER || medal == CareerMedal.GOLD

    fun pickBetterMedal(a: CareerMedal?, b: CareerMedal): CareerMedal {
        val prev = a ?: CareerMedal.NONE
        return if (b.rank > prev.rank) b else prev
    }

    fun inferMissionDifficulty(spec: CareerMissionSpec): CareerMissionDifficulty {
        spec.missionDifficulty?.let { return it }
        return when (spec.type) {
            CareerMissionType.USE_POWERUP, CareerMissionType.RINGS -> CareerMissionDifficulty.FACIL
            CareerMissionType.DRIFT_SECONDS, CareerMissionType.HIT_POWERUP, CareerMissionType.HOLD_RANK_TIME -> CareerMissionDifficulty.MEDIA
            CareerMissionType.WRECK_ENEMIES, CareerMissionType.FINISH_UNDER_TIME, CareerMissionType.FINISH_RANK -> CareerMissionDifficulty.DIFICIL
        }
    }

    fun getScaledMissionPoints(spec: CareerMissionSpec, difficulty: DifficultyLevel = DifficultyLevel.PRO): Int {
        val mDiff = inferMissionDifficulty(spec)
        val raw = spec.bonusPoints * (MISSION_DIFFICULTY_MULTS[mDiff] ?: 1f) * (AI_DIFFICULTY_MULTS[difficulty] ?: 1f)
        return max(10, (raw / 5f).roundToInt() * 5)
    }

    fun getScaledMedalBonusPoints(medal: CareerMedal, difficulty: DifficultyLevel = DifficultyLevel.PRO): Int {
        val base = CAREER_MEDAL_POINTS[medal] ?: 0
        if (base <= 0) return 0
        return ((base * (AI_MEDAL_MULTS[difficulty] ?: 1f)) / 5f).roundToInt() * 5
    }

    fun getAllowedWeathersForTrack(track: TrackSpec): List<WeatherType> =
        (CAREER_WEATHER_POOLS[track.theme] ?: CAREER_WEATHER_POOLS.getValue(TrackTheme.COASTAL)).map { it.weather }

    fun pickRandomCareerWeather(track: TrackSpec, rng: () -> Float = { Random.nextFloat() }): WeatherType {
        val pool = CAREER_WEATHER_POOLS[track.theme] ?: CAREER_WEATHER_POOLS.getValue(TrackTheme.COASTAL)
        val total = pool.sumOf { it.weight }.toFloat()
        var roll = rng().coerceIn(0f, 0.999999f) * total
        for (entry in pool) {
            roll -= entry.weight
            if (roll <= 0f) return entry.weather
        }
        return pool.firstOrNull()?.weather ?: track.defaultWeather
    }

    fun getCareerTrackSpecs(): List<TrackSpec> =
        CAREER_TRACK_ORDER.mapNotNull { id -> Catalog.TRACKS_CATALOG.find { it.id == id } }
            .ifEmpty { Catalog.TRACKS_CATALOG }

    fun getCareerStageLaps(trackId: String): Int {
        val track = Catalog.TRACKS_CATALOG.find { it.id == trackId }
        return CAREER_STAGE_LAPS[trackId] ?: track?.defaultLaps ?: 3
    }

    fun getCareerPassedCount(records: CareerRecords): Int {
        var passed = 0
        for (trackId in CAREER_TRACK_ORDER) {
            if (medalPassesTrack(records.careerMedalsByTrack[trackId])) passed++ else break
        }
        return passed
    }

    fun getCareerFrontierIndex(records: CareerRecords): Int =
        min(CAREER_TRACK_ORDER.size - 1, getCareerPassedCount(records))

    fun isCareerTrackAccessible(trackId: String, records: CareerRecords): Boolean {
        val idx = CAREER_TRACK_ORDER.indexOf(trackId)
        return idx >= 0 && idx <= getCareerFrontierIndex(records)
    }

    fun isCareerTrackPassed(trackId: String, records: CareerRecords): Boolean =
        medalPassesTrack(records.careerMedalsByTrack[trackId])

    fun getNextCareerTrack(currentTrackId: String): TrackSpec? {
        val idx = CAREER_TRACK_ORDER.indexOf(currentTrackId)
        if (idx < 0 || idx >= CAREER_TRACK_ORDER.size - 1) return null
        val nextId = CAREER_TRACK_ORDER[idx + 1]
        return Catalog.TRACKS_CATALOG.find { it.id == nextId }
    }

    fun computeTrackLengthMeters(trackId: String): Int {
        val spec = Catalog.TRACKS_CATALOG.find { it.id == trackId } ?: return 2200
        return TrackMath.buildTrackData(spec.controlPoints, spec.roadWidth, 240).totalLength.roundToInt()
    }

    fun generateRandomCareerMission(
        trackId: String,
        trackLengthMeters: Int,
        laps: Int,
        rng: () -> Float = { Random.nextFloat() }
    ): CareerMissionSpec {
        val stageIdx = max(0, CAREER_TRACK_ORDER.indexOf(trackId))
        val lateStage = stageIdx >= 3
        val uid = "${trackId}_${floor(rng() * 1_000_000f).toInt()}"

        val hitWeapons = listOf(PowerUpType.SHUNT, PowerUpType.BARGE, PowerUpType.BOLT, PowerUpType.MINE)
        val hitWeapon = hitWeapons[floor(rng() * hitWeapons.size).toInt().coerceIn(0, hitWeapons.lastIndex)]
        val hitCount = if (hitWeapon == PowerUpType.BOLT) 2f else 1f
        val hitMetaName = Catalog.POWERUP_META[hitWeapon]?.name ?: "Míssil"

        val useWeapons = listOf(
            PowerUpType.NITRO to 2f,
            PowerUpType.SHIELD to 1f,
            PowerUpType.BARGE to 1f,
            PowerUpType.REPAIR to 1f
        )
        val (useType, useCount) = useWeapons[floor(rng() * useWeapons.size).toInt().coerceIn(0, useWeapons.lastIndex)]
        val useMetaName = Catalog.POWERUP_META[useType]?.name ?: "Nitro"

        val ringTarget = if (laps >= 3) 8f else 6f
        val wreckTarget = if (lateStage) 2f else 1f
        val driftSeconds = if (laps >= 3) 10f else 7f
        val targetTimeSec = max(45, ((trackLengthMeters * laps) / 48f).roundToInt() + 12).toFloat()
        val holdRankThreshold = when { stageIdx <= 3 -> 3; else -> 2 }
        val holdSeconds = if (laps >= 3) 18f else 14f
        val finishRankTarget = if (stageIdx <= 1) 2 else 1

        val candidates = listOf(
            CareerMissionSpec(
                id = "m_rings_$uid", type = CareerMissionType.RINGS, missionDifficulty = CareerMissionDifficulty.FACIL,
                title = "Passar por ${ringTarget.toInt()} Argolas",
                description = "Atravesse ${ringTarget.toInt()} argolas luminosas de checkpoint espalhadas pelo circuito.",
                targetValue = ringTarget, bonusPoints = 105
            ),
            CareerMissionSpec(
                id = "m_wreck_$uid", type = CareerMissionType.WRECK_ENEMIES, missionDifficulty = CareerMissionDifficulty.DIFICIL,
                title = if (wreckTarget == 1f) "Destruir 1 Rival" else "Destruir ${wreckTarget.toInt()} Rivais",
                description = if (wreckTarget == 1f) "Avarie completamente 1 adversário usando power-ups ou colisões fortes."
                else "Avarie completamente ${wreckTarget.toInt()} adversários durante a corrida.",
                targetValue = wreckTarget, bonusPoints = if (wreckTarget == 1f) 120 else 135
            ),
            CareerMissionSpec(
                id = "m_hit_$uid", type = CareerMissionType.HIT_POWERUP, missionDifficulty = CareerMissionDifficulty.MEDIA,
                title = "Acertar ${hitCount.toInt()}x com $hitMetaName",
                description = "Atinja adversários ${hitCount.toInt()} ${if (hitCount == 1f) "vez" else "vezes"} usando $hitMetaName.",
                targetValue = hitCount, powerUpType = hitWeapon, bonusPoints = 110
            ),
            CareerMissionSpec(
                id = "m_use_$uid", type = CareerMissionType.USE_POWERUP, missionDifficulty = CareerMissionDifficulty.FACIL,
                title = "Usar $useMetaName (${useCount.toInt()}x)",
                description = "Colete e ative $useMetaName ${useCount.toInt()} ${if (useCount == 1f) "vez" else "vezes"} na pista.",
                targetValue = useCount, powerUpType = useType, bonusPoints = 100
            ),
            CareerMissionSpec(
                id = "m_drift_$uid", type = CareerMissionType.DRIFT_SECONDS, missionDifficulty = CareerMissionDifficulty.MEDIA,
                title = "Fazer ${driftSeconds.toInt()}s de Drift",
                description = "Acumule ${driftSeconds.toInt()} segundos em derrapagem ativa durante a corrida.",
                targetValue = driftSeconds, bonusPoints = 105
            ),
            CareerMissionSpec(
                id = "m_time_$uid", type = CareerMissionType.FINISH_UNDER_TIME, missionDifficulty = CareerMissionDifficulty.DIFICIL,
                title = "Cruzar em até ${targetTimeSec.toInt()}s",
                description = "Complete todas as $laps voltas em no máximo ${targetTimeSec.toInt()} segundos.",
                targetValue = targetTimeSec, bonusPoints = 115
            ),
            CareerMissionSpec(
                id = "m_hold_$uid", type = CareerMissionType.HOLD_RANK_TIME, missionDifficulty = CareerMissionDifficulty.MEDIA,
                title = "Ficar no Top $holdRankThreshold por ${holdSeconds.toInt()}s",
                description = "Permaneça entre os $holdRankThreshold primeiros colocados por ${holdSeconds.toInt()}s acumulados.",
                targetValue = holdSeconds, rankThreshold = holdRankThreshold, bonusPoints = 115
            ),
            CareerMissionSpec(
                id = "m_rank_$uid", type = CareerMissionType.FINISH_RANK, missionDifficulty = CareerMissionDifficulty.DIFICIL,
                title = if (finishRankTarget == 1) "Chegar em 1° Lugar" else "Chegar no Top $finishRankTarget",
                description = if (finishRankTarget == 1) "Cruze a linha de chegada na 1ª colocação."
                else "Cruze a linha de chegada em $finishRankTarget° lugar ou melhor.",
                targetValue = finishRankTarget.toFloat(), rankThreshold = finishRankTarget,
                bonusPoints = if (finishRankTarget == 1) 125 else 115
            )
        )
        return candidates[floor(rng() * candidates.size).toInt().coerceIn(0, candidates.lastIndex)]
    }

    fun ensureCareerTrackMission(
        records: CareerRecords,
        trackId: String,
        trackLengthMeters: Int,
        laps: Int,
        rng: () -> Float = { Random.nextFloat() }
    ): CareerRecords {
        if (records.careerMissionCompletedByTrack[trackId] == true) {
            if (!records.careerActiveMissionsByTrack.containsKey(trackId)) return records
            val nextActive = records.careerActiveMissionsByTrack.toMutableMap()
            nextActive.remove(trackId)
            return records.copy(careerActiveMissionsByTrack = nextActive)
        }
        if (records.careerActiveMissionsByTrack.containsKey(trackId)) return records
        val generated = generateRandomCareerMission(trackId, trackLengthMeters, laps, rng)
        return records.copy(
            careerActiveMissionsByTrack = records.careerActiveMissionsByTrack + (trackId to generated)
        )
    }

    fun getActiveCareerMissionForTrack(records: CareerRecords, trackId: String): CareerMissionSpec? {
        if (records.careerMissionCompletedByTrack[trackId] == true) return null
        return records.careerActiveMissionsByTrack[trackId]
    }

    fun buildMissionStatusText(
        spec: CareerMissionSpec,
        currentValue: Float,
        completed: Boolean,
        failed: Boolean,
        currentRank: Int = 1,
        rewardPoints: Int? = null
    ): String {
        val pts = rewardPoints ?: spec.bonusPoints
        if (completed) return "CONCLUÍDA (+$pts PTS)"
        if (failed) return "NÃO CONCLUÍDA"
        val tgt = spec.targetValue.toInt()
        return when (spec.type) {
            CareerMissionType.RINGS -> "Argolas: ${min(tgt, floor(currentValue).toInt())}/$tgt"
            CareerMissionType.WRECK_ENEMIES -> "Rivais destruídos: ${min(tgt, floor(currentValue).toInt())}/$tgt"
            CareerMissionType.HIT_POWERUP -> {
                val n = Catalog.POWERUP_META[spec.powerUpType ?: PowerUpType.SHUNT]?.name ?: "Míssil"
                "Acertos ($n): ${min(tgt, floor(currentValue).toInt())}/$tgt"
            }
            CareerMissionType.USE_POWERUP -> {
                val n = Catalog.POWERUP_META[spec.powerUpType ?: PowerUpType.NITRO]?.name ?: "Nitro"
                "Usos ($n): ${min(tgt, floor(currentValue).toInt())}/$tgt"
            }
            CareerMissionType.DRIFT_SECONDS -> "Drift: ${"%.1f".format(min(spec.targetValue, currentValue))}s / ${tgt}s"
            CareerMissionType.FINISH_UNDER_TIME -> "Tempo: ${"%.1f".format(currentValue)}s / ${tgt}s"
            CareerMissionType.HOLD_RANK_TIME -> "Top ${spec.rankThreshold ?: 3}: ${"%.1f".format(min(spec.targetValue, currentValue))}s / ${tgt}s"
            CareerMissionType.FINISH_RANK -> {
                val goal = if (spec.rankThreshold == 1) "1°" else "Top ${spec.rankThreshold ?: 2}"
                "Posição: ${currentRank}° (Meta: $goal)"
            }
        }
    }

    fun makeInitialMissionSnapshot(spec: CareerMissionSpec, difficulty: DifficultyLevel = DifficultyLevel.PRO): CareerMissionSnapshot {
        val rewardPoints = getScaledMissionPoints(spec, difficulty)
        return CareerMissionSnapshot(
            spec = spec,
            currentValue = 0f,
            targetValue = spec.targetValue,
            completed = false,
            failed = false,
            rewardPoints = rewardPoints,
            statusText = buildMissionStatusText(spec, 0f, false, false, 7, rewardPoints)
        )
    }
}
