package com.example.combatroad.game

import com.example.combatroad.model.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

data class CareerLadderEntry(
    val car: CarSpec,
    val order: Int,
    val unlockPoints: Int
)

data class CareerStageOutcomeResult(
    val nextRecords: CareerRecords,
    val earnedMedal: CareerMedal,
    val medalBonusPoints: Int,
    val missionBonusPoints: Int
)

object TournamentManager {

    val TOURNAMENT_POINTS_BY_RANK = intArrayOf(15, 12, 10, 8, 7, 6, 5, 4, 3, 2, 1, 0)
    val CAREER_POINTS_BY_RANK = intArrayOf(160, 125, 100, 82, 68, 56, 46, 38, 32, 26, 20, 15)

    private val CAREER_UNLOCK_THRESHOLDS = intArrayOf(
        0, 90, 190, 300, 420, 550, 690, 840, 1000, 1170, 1350, 1540, 1740, 1950, 2170, 2400, 2640,
        2890, 3150, 3420, 3700, 3990, 4290, 4600, 4920, 5250, 5590, 5940, 6300, 6670, 7050, 7440,
        7840, 8250
    )

    val STREET_TRACK_CATALOG_IDS = listOf(
        "rio-atlantica",
        "sp-paulista-minhocao",
        "sc-serra-rastro",
        "rn-ponte-navarro",
        "df-eixao-jk"
    )

    val CUP_NAMES_BY_CATEGORY = mapOf(
        CarCategoryId.D to "Copa Rua & Custom",
        CarCategoryId.C to "Copa Força Bruta",
        CarCategoryId.B to "Copa Super GT",
        CarCategoryId.A to "Copa Apex Mundial",
        CarCategoryId.BRAZUKA to "Copa Racha de Rua"
    )

    val CUP_TRACK_CALENDARS = mapOf(
        CarCategoryId.D to listOf("costa-do-sol", "floresta-esmeralda", "interlagos", "neo-seul-cyberpunk"),
        CarCategoryId.C to listOf("canion-dourado", "floresta-esmeralda", "viaduto-tunel", "neo-seul-cyberpunk"),
        CarCategoryId.B to listOf("interlagos", "viaduto-tunel", "neo-seul-cyberpunk", "metropole-neon"),
        CarCategoryId.A to listOf("viaduto-tunel", "metropole-neon", "pico-glacial", "neo-seul-cyberpunk"),
        CarCategoryId.BRAZUKA to STREET_TRACK_CATALOG_IDS
    )

    fun computeCarPowerRating(car: CarSpec): Float =
        car.stats.speed * 1.1f + car.stats.acceleration * 1.0f + car.stats.handling * 0.9f + car.stats.armor * 0.45f

    fun getCareerLadder(): List<CareerLadderEntry> {
        val classOrder = mapOf(
            CarCategoryId.D to 0, CarCategoryId.C to 1, CarCategoryId.B to 2, CarCategoryId.A to 3, CarCategoryId.BRAZUKA to 4
        )
        val sorted = Catalog.CARS_CATALOG
            .filter { it.category != CarCategoryId.BRAZUKA }
            .sortedWith(
                compareBy<CarSpec> { classOrder[it.category] ?: 4 }
                    .thenBy { computeCarPowerRating(it) }
                    .thenBy { it.id }
            )
        return sorted.mapIndexed { idx, car ->
            CareerLadderEntry(
                car = car,
                order = idx,
                unlockPoints = CAREER_UNLOCK_THRESHOLDS.getOrElse(idx) { idx * 250 }
            )
        }
    }

    fun getUnlockPointsForCar(carId: String): Int {
        val baseId = carId.substringBefore("_rival_")
        return getCareerLadder().firstOrNull { it.car.id == baseId }?.unlockPoints ?: 0
    }

    fun isCarUnlockedInCareer(carId: String, careerPoints: Int): Boolean =
        careerPoints >= getUnlockPointsForCar(carId)

    fun getUnlockedCareerCars(careerPoints: Int): List<CarSpec> =
        getCareerLadder().filter { careerPoints >= it.unlockPoints }.map { it.car }

    fun getCareerPointsForRace(rank: Int, difficulty: DifficultyLevel, beatRival: Boolean): Int {
        val base = if (rank in 1..CAREER_POINTS_BY_RANK.size) CAREER_POINTS_BY_RANK[rank - 1] else 15
        val diffMult = when (difficulty) {
            DifficultyLevel.LENDA -> 1.35f
            DifficultyLevel.PRO -> 1.15f
            DifficultyLevel.AMADOR -> 1.0f
        }
        return (base * diffMult).roundToInt() + (if (beatRival) 25 else 0)
    }

    fun getPointsForRank(rank: Int): Int =
        if (rank in 1..TOURNAMENT_POINTS_BY_RANK.size) TOURNAMENT_POINTS_BY_RANK[rank - 1] else 0

    fun createTournamentState(
        playerCar: CarSpec,
        difficulty: DifficultyLevel,
        lapsPerStage: Int = 2
    ): TournamentState {
        val rivals = Catalog.buildGridOpponentSpecs(playerCar, 11)
        val isBrazuka = playerCar.category == CarCategoryId.BRAZUKA
        val profiles = Catalog.getRacerProfilesForMode(isBrazuka)

        val standings = buildList {
            add(
                TournamentDriverStanding(
                    id = "player",
                    name = "Você",
                    countryCode = CountryCode.BR,
                    carName = playerCar.name,
                    isPlayer = true,
                    colorHex = playerCar.primaryHex,
                    points = 0, wins = 0, podiums = 0, lastStageRank = 0, lastStagePoints = 0
                )
            )
            rivals.forEachIndexed { idx, spec ->
                val profile = profiles.getOrNull(idx)
                add(
                    TournamentDriverStanding(
                        id = "cup_rival_$idx",
                        name = profile?.name ?: "Piloto ${idx + 1}",
                        countryCode = profile?.countryCode ?: if (isBrazuka) CountryCode.BR else CountryCode.IT,
                        carName = spec.name,
                        isPlayer = false,
                        isRival = idx == 0,
                        colorHex = spec.primaryHex,
                        points = 0, wins = 0, podiums = 0, lastStageRank = 0, lastStagePoints = 0
                    )
                )
            }
        }

        val expectedTracks = CUP_TRACK_CALENDARS[playerCar.category].orEmpty()
        val validTrackIds = expectedTracks.filter { id -> Catalog.TRACKS_CATALOG.any { it.id == id } }
        val trackIds = if (validTrackIds.size == expectedTracks.size && validTrackIds.isNotEmpty()) {
            validTrackIds
        } else Catalog.TRACKS_CATALOG.take(4).map { it.id }

        return TournamentState(
            id = "cup_${playerCar.category.id}_${System.currentTimeMillis()}",
            cupName = CUP_NAMES_BY_CATEGORY[playerCar.category] ?: "Copa",
            category = playerCar.category,
            playerCarId = playerCar.id,
            difficulty = difficulty,
            stageIndex = 0,
            trackIds = trackIds,
            lapsPerStage = if (isBrazuka) 1 else lapsPerStage,
            standings = standings,
            completed = false
        )
    }

    fun createStreetCupTournamentState(playerCar: CarSpec, difficulty: DifficultyLevel): TournamentState {
        val brazukaCar = if (playerCar.category == CarCategoryId.BRAZUKA) playerCar
        else Catalog.CARS_CATALOG.firstOrNull { it.category == CarCategoryId.BRAZUKA } ?: playerCar
        return createTournamentState(brazukaCar, difficulty, 1).copy(
            id = "street_cup_${System.currentTimeMillis()}",
            cupName = "Copa Racha de Rua",
            category = CarCategoryId.BRAZUKA,
            lapsPerStage = 1
        )
    }

    fun applyTournamentRaceResult(state: TournamentState, results: List<RaceResultEntry>): TournamentState {
        val byKey = results.associateBy { if (it.isPlayer) "__PLAYER__" else it.name }
        val nextStandings = state.standings.map { driver ->
            val res = byKey[if (driver.isPlayer) "__PLAYER__" else driver.name]
            if (res == null) {
                driver.copy(lastStageRank = 12, lastStagePoints = 0)
            } else {
                val pts = getPointsForRank(res.rank)
                driver.copy(
                    points = driver.points + pts,
                    wins = driver.wins + (if (res.rank == 1) 1 else 0),
                    podiums = driver.podiums + (if (res.rank <= 3) 1 else 0),
                    lastStageRank = res.rank,
                    lastStagePoints = pts
                )
            }
        }.sortedWith(
            compareByDescending<TournamentDriverStanding> { it.points }
                .thenByDescending { it.wins }
                .thenByDescending { it.podiums }
                .thenBy { if (it.lastStageRank > 0) it.lastStageRank else 99 }
        )
        val isFinalStage = state.stageIndex >= state.trackIds.size - 1
        return state.copy(
            stageIndex = if (isFinalStage) state.stageIndex else state.stageIndex + 1,
            standings = nextStandings,
            completed = isFinalStage
        )
    }

    fun recordRaceOutcome(
        prev: CareerRecords,
        trackId: String,
        carName: String,
        playerRank: Int,
        bestLapTime: Float,
        earnedCareerPoints: Int = 0
    ): CareerRecords {
        val nextBest = prev.bestLapsByTrack.toMutableMap()
        if (bestLapTime > 4f) {
            val existing = nextBest[trackId]
            val rounded = (bestLapTime * 100f).roundToInt() / 100f
            if (existing == null || bestLapTime < existing.timeSec) {
                nextBest[trackId] = BestLapRecord(rounded, carName)
            }
        }
        return prev.copy(
            bestLapsByTrack = nextBest,
            totalRaces = prev.totalRaces + 1,
            totalWins = prev.totalWins + (if (playerRank == 1) 1 else 0),
            careerPoints = prev.careerPoints + max(0, earnedCareerPoints)
        )
    }

    fun recordCareerStageOutcome(
        prev: CareerRecords,
        trackId: String,
        playerRank: Int,
        missionSpec: CareerMissionSpec?,
        missionCompleted: Boolean,
        difficulty: DifficultyLevel = DifficultyLevel.PRO
    ): CareerStageOutcomeResult {
        val earnedMedal = CareerMissions.getMedalForRank(playerRank)
        val prevMedal = prev.careerMedalsByTrack[trackId] ?: CareerMedal.NONE
        val bestMedal = CareerMissions.pickBetterMedal(prevMedal, earnedMedal)
        val medalBonusPoints = CareerMissions.getScaledMedalBonusPoints(earnedMedal, difficulty)
        val alreadyCompletedMission = prev.careerMissionCompletedByTrack[trackId] == true
        val newlyCompletedMission = missionSpec != null && missionCompleted && !alreadyCompletedMission
        val missionBonusPoints = if (newlyCompletedMission && missionSpec != null) {
            CareerMissions.getScaledMissionPoints(missionSpec, difficulty)
        } else 0

        val nextCompleted = prev.careerMissionCompletedByTrack.toMutableMap()
        val nextActive = prev.careerActiveMissionsByTrack.toMutableMap()
        if (newlyCompletedMission) {
            nextCompleted[trackId] = true
            nextActive.remove(trackId)
        }
        val nextRecords = prev.copy(
            careerPoints = prev.careerPoints + medalBonusPoints + missionBonusPoints,
            careerMedalsByTrack = prev.careerMedalsByTrack + (trackId to bestMedal),
            careerMissionCompletedByTrack = nextCompleted,
            careerActiveMissionsByTrack = nextActive
        )
        return CareerStageOutcomeResult(nextRecords, earnedMedal, medalBonusPoints, missionBonusPoints)
    }

    fun updateSelectedCarPalette(prev: CareerRecords, carId: String, paletteId: String): CareerRecords {
        val baseId = carId.substringBefore("_rival_")
        return prev.copy(selectedPalettesByCar = prev.selectedPalettesByCar + (baseId to paletteId))
    }

    fun recordCupTrophy(prev: CareerRecords, tournament: TournamentState, playerCarName: String): CareerRecords {
        val playerIdx = tournament.standings.indexOfFirst { it.isPlayer }
        val rank = if (playerIdx >= 0) playerIdx + 1 else 12
        val playerPts = if (playerIdx >= 0) tournament.standings[playerIdx].points else 0
        if (rank > 3) return prev
        val dateIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val trophy = CupTrophyRecord(
            category = tournament.category,
            cupName = tournament.cupName,
            difficulty = tournament.difficulty,
            rank = rank,
            points = playerPts,
            carName = playerCarName,
            dateIso = dateIso
        )
        return prev.copy(trophies = (listOf(trophy) + prev.trophies).take(24))
    }
}
