package com.example.combatroad.game

import com.example.combatroad.model.*
import kotlin.math.*
import kotlin.random.Random

data class AiDifficultyProfile(
    val level: DifficultyLevel,
    val label: String,
    val description: String,
    val throttleCap: Float,
    val cornerConfidence: Float,
    val lookaheadBase: Float,
    val brakeSafetyMargin: Float,
    val draftSeekStrength: Float,
    val overtakeAggression: Float,
    val defenseStrength: Float,
    val mineAvoidance: Float,
    val powerUpUseRate: Float,
    val smartWeaponUse: Boolean,
    val driftSkill: Float,
    val mistakeChancePerSec: Float,
    val mistakeSpread: Float
)

data class AiGridRoleSpec(
    val isRival: Boolean,
    val aiTier: AiTier,
    val aiPaceFactor: Float,
    val aiLearningRate: Float
)

data class AiHazardPos(
    val kind: PowerUpType,
    val x: Float,
    val z: Float,
    val targetId: String? = null
)

data class FirePowerUpCommand(val fire: Boolean = false, val backward: Boolean = false)

data class AiDecisionResult(
    val input: DriverInput,
    val firePowerUp: FirePowerUpCommand = FirePowerUpCommand()
)

object AiController {

    const val AI_SECTOR_COUNT = 8

    val AI_DIFFICULTY_PROFILES: Map<DifficultyLevel, AiDifficultyProfile> = mapOf(
        DifficultyLevel.AMADOR to AiDifficultyProfile(
            DifficultyLevel.AMADOR, "Amador",
            "Ritmo suave e acessível para iniciantes, com freadas antecipadas e erros frequentes.",
            0.76f, 0.80f, 8f, 0.84f, 0.12f, 0.22f, 0.0f, 0.25f, 0.35f, false, 0.35f, 0.18f, 1.35f
        ),
        DifficultyLevel.PRO to AiDifficultyProfile(
            DifficultyLevel.PRO, "Pro",
            "Dificuldade normal e balanceada: disputas roda a roda, ritmo competitivo e erros pontuais sem trapaças.",
            0.86f, 0.92f, 9.5f, 0.92f, 0.45f, 0.52f, 0.25f, 0.65f, 0.70f, true, 0.65f, 0.08f, 0.95f
        ),
        DifficultyLevel.LENDA to AiDifficultyProfile(
            DifficultyLevel.LENDA, "Lenda",
            "Modo extremo: linha de corrida cirúrgica, tangentes afiadas, freadas tardias e armas calculadas.",
            0.98f, 1.20f, 11f, 1.02f, 0.96f, 0.98f, 0.88f, 0.96f, 1.45f, true, 0.98f, 0.015f, 0.45f
        )
    )

    fun getAiDifficultyProfile(difficulty: DifficultyLevel): AiDifficultyProfile =
        AI_DIFFICULTY_PROFILES[difficulty] ?: AI_DIFFICULTY_PROFILES.getValue(DifficultyLevel.PRO)

    fun assignAiGridRole(
        aiIndex: Int,
        difficulty: DifficultyLevel,
        randomFn: () -> Float = { Random.nextFloat() }
    ): AiGridRoleSpec = when {
        aiIndex == 0 -> AiGridRoleSpec(
            isRival = true,
            aiTier = AiTier.RIVAL_MAIN,
            aiPaceFactor = when (difficulty) { DifficultyLevel.LENDA -> 1.025f; DifficultyLevel.PRO -> 0.985f; DifficultyLevel.AMADOR -> 0.94f },
            aiLearningRate = when (difficulty) { DifficultyLevel.LENDA -> 0.9f; DifficultyLevel.PRO -> 0.65f; DifficultyLevel.AMADOR -> 0.4f }
        )
        aiIndex == 1 -> AiGridRoleSpec(
            isRival = false,
            aiTier = AiTier.RIVAL_ELITE,
            aiPaceFactor = when (difficulty) { DifficultyLevel.LENDA -> 1.015f; DifficultyLevel.PRO -> 0.975f; DifficultyLevel.AMADOR -> 0.925f },
            aiLearningRate = when (difficulty) { DifficultyLevel.LENDA -> 0.78f; DifficultyLevel.PRO -> 0.55f; DifficultyLevel.AMADOR -> 0.3f }
        )
        aiIndex == 2 -> AiGridRoleSpec(
            isRival = false,
            aiTier = AiTier.RIVAL_CONTENDER,
            aiPaceFactor = when (difficulty) { DifficultyLevel.LENDA -> 1.005f; DifficultyLevel.PRO -> 0.965f; DifficultyLevel.AMADOR -> 0.91f },
            aiLearningRate = when (difficulty) { DifficultyLevel.LENDA -> 0.68f; DifficultyLevel.PRO -> 0.45f; DifficultyLevel.AMADOR -> 0.25f }
        )
        aiIndex >= 8 -> AiGridRoleSpec(
            isRival = false,
            aiTier = AiTier.BACKMARKER,
            aiPaceFactor = when (difficulty) {
                DifficultyLevel.LENDA -> 0.91f + randomFn() * 0.03f
                DifficultyLevel.PRO -> 0.85f + randomFn() * 0.03f
                DifficultyLevel.AMADOR -> 0.79f + randomFn() * 0.035f
            },
            aiLearningRate = 0f
        )
        else -> AiGridRoleSpec(
            isRival = false,
            aiTier = AiTier.MIDFIELD,
            aiPaceFactor = when (difficulty) {
                DifficultyLevel.LENDA -> 0.985f + randomFn() * 0.03f
                DifficultyLevel.PRO -> 0.935f + randomFn() * 0.035f
                DifficultyLevel.AMADOR -> 0.865f + randomFn() * 0.035f
            },
            aiLearningRate = when (difficulty) { DifficultyLevel.LENDA -> 0.4f; DifficultyLevel.PRO -> 0.25f; DifficultyLevel.AMADOR -> 0.1f }
        )
    }

    fun recordAiSectorFault(racer: RacerState, weight: Int = 1) {
        if (racer.isPlayer) return
        racer.aiSectorFaults += weight
    }

    fun stepAiSectorLearning(racer: RacerState) {
        if (racer.isPlayer || racer.lap < 1) return
        val normProg = ((racer.progress % 1f) + 1f) % 1f
        val sector = min(AI_SECTOR_COUNT - 1, floor(normProg * AI_SECTOR_COUNT).toInt())
        if (racer.aiLastSector < 0) {
            racer.aiLastSector = sector
            racer.aiSectorFaults = 0
            return
        }
        if (sector == racer.aiLastSector) return

        val rate = racer.aiLearningRate
        if (rate <= 0f) {
            racer.aiLastSector = sector
            racer.aiSectorFaults = 0
            return
        }
        val prevSector = racer.aiLastSector
        val faults = racer.aiSectorFaults
        val curSkill = racer.aiSectorSkills[prevSector]
        val curBonus = racer.aiCornerLearnBonus
        if (faults == 0) {
            racer.aiSectorSkills[prevSector] = min(0.08f, curSkill + 0.02f * rate)
            racer.aiCornerLearnBonus = min(0.07f, curBonus + 0.009f * rate)
        } else {
            racer.aiSectorSkills[prevSector] = max(-0.02f, curSkill - 0.012f * rate)
            racer.aiCornerLearnBonus = min(0.07f, curBonus + 0.003f * rate)
        }
        racer.aiLastSector = sector
        racer.aiSectorFaults = 0
    }

    fun computeAiDecision(
        racer: RacerState,
        allRacers: List<RacerState>,
        hazards: List<AiHazardPos>,
        track: BuiltTrack,
        playerDistance: Float,
        difficulty: DifficultyLevel,
        dt: Float,
        randomFn: () -> Float = { Random.nextFloat() }
    ): AiDecisionResult {
        val baseProfile = getAiDifficultyProfile(difficulty)
        val tier = racer.aiTier
        val isBackmarker = tier == AiTier.BACKMARKER
        val isRivalTier = tier == AiTier.RIVAL_MAIN || tier == AiTier.RIVAL_ELITE || tier == AiTier.RIVAL_CONTENDER

        var profile = when (tier) {
            AiTier.RIVAL_MAIN -> baseProfile.copy(
                throttleCap = min(1.0f, baseProfile.throttleCap + (if (difficulty == DifficultyLevel.AMADOR) 0.05f else 0.03f)),
                cornerConfidence = baseProfile.cornerConfidence + (if (difficulty == DifficultyLevel.AMADOR) 0.08f else 0.06f),
                lookaheadBase = baseProfile.lookaheadBase + 1f,
                brakeSafetyMargin = min(1.05f, baseProfile.brakeSafetyMargin + 0.03f),
                draftSeekStrength = min(1.0f, baseProfile.draftSeekStrength + 0.25f),
                overtakeAggression = min(1.0f, baseProfile.overtakeAggression + 0.18f),
                defenseStrength = min(1.0f, max(0.75f, baseProfile.defenseStrength + 0.2f)),
                mineAvoidance = min(0.99f, baseProfile.mineAvoidance + 0.2f),
                powerUpUseRate = baseProfile.powerUpUseRate * 1.35f,
                smartWeaponUse = true,
                driftSkill = max(baseProfile.driftSkill, 0.94f),
                mistakeChancePerSec = baseProfile.mistakeChancePerSec * 0.2f,
                mistakeSpread = baseProfile.mistakeSpread * 0.5f
            )
            AiTier.RIVAL_ELITE -> baseProfile.copy(
                throttleCap = min(1.0f, baseProfile.throttleCap + 0.025f),
                cornerConfidence = baseProfile.cornerConfidence + 0.05f,
                lookaheadBase = baseProfile.lookaheadBase + 1f,
                brakeSafetyMargin = min(1.04f, baseProfile.brakeSafetyMargin + 0.02f),
                draftSeekStrength = min(1.0f, baseProfile.draftSeekStrength + 0.2f),
                overtakeAggression = min(1.0f, baseProfile.overtakeAggression + 0.15f),
                defenseStrength = min(1.0f, max(0.65f, baseProfile.defenseStrength + 0.15f)),
                mineAvoidance = min(0.98f, baseProfile.mineAvoidance + 0.16f),
                powerUpUseRate = baseProfile.powerUpUseRate * 1.25f,
                smartWeaponUse = true,
                driftSkill = max(baseProfile.driftSkill, 0.9f),
                mistakeChancePerSec = baseProfile.mistakeChancePerSec * 0.28f,
                mistakeSpread = baseProfile.mistakeSpread * 0.6f
            )
            AiTier.RIVAL_CONTENDER -> baseProfile.copy(
                throttleCap = min(1.0f, baseProfile.throttleCap + 0.015f),
                cornerConfidence = baseProfile.cornerConfidence + 0.035f,
                lookaheadBase = baseProfile.lookaheadBase + 1f,
                brakeSafetyMargin = min(1.03f, baseProfile.brakeSafetyMargin + 0.015f),
                draftSeekStrength = min(1.0f, baseProfile.draftSeekStrength + 0.14f),
                overtakeAggression = min(1.0f, baseProfile.overtakeAggression + 0.1f),
                defenseStrength = min(1.0f, max(0.55f, baseProfile.defenseStrength + 0.1f)),
                mineAvoidance = min(0.96f, baseProfile.mineAvoidance + 0.12f),
                powerUpUseRate = baseProfile.powerUpUseRate * 1.15f,
                smartWeaponUse = true,
                driftSkill = max(baseProfile.driftSkill, 0.84f),
                mistakeChancePerSec = baseProfile.mistakeChancePerSec * 0.4f,
                mistakeSpread = baseProfile.mistakeSpread * 0.7f
            )
            AiTier.BACKMARKER -> baseProfile.copy(
                throttleCap = max(0.68f, baseProfile.throttleCap - 0.07f),
                cornerConfidence = baseProfile.cornerConfidence * 0.78f,
                lookaheadBase = max(8f, baseProfile.lookaheadBase - 1f),
                brakeSafetyMargin = max(0.82f, baseProfile.brakeSafetyMargin - 0.09f),
                draftSeekStrength = baseProfile.draftSeekStrength * 0.3f,
                overtakeAggression = baseProfile.overtakeAggression * 0.55f,
                defenseStrength = 0.05f,
                mineAvoidance = max(0.22f, baseProfile.mineAvoidance * 0.65f),
                powerUpUseRate = baseProfile.powerUpUseRate * 0.6f,
                smartWeaponUse = false,
                driftSkill = 0.15f,
                mistakeChancePerSec = max(0.18f, baseProfile.mistakeChancePerSec * 1.4f),
                mistakeSpread = max(1.2f, baseProfile.mistakeSpread * 1.15f)
            )
            AiTier.MIDFIELD -> baseProfile
        }

        val samples = track.samples
        val n = samples.size
        val segLen = (track.totalLength / n).let { if (it > 1e-4f) it else 1f }
        val normProg = ((racer.progress % 1f) + 1f) % 1f
        val curSector = min(AI_SECTOR_COUNT - 1, floor(normProg * AI_SECTOR_COUNT).toInt())
        if (racer.aiLearningRate > 0f && !isBackmarker) {
            val sectorSkill = racer.aiSectorSkills[curSector]
            val learnBonus = min(0.07f, racer.aiCornerLearnBonus)
            profile = profile.copy(
                throttleCap = min(1.0f, profile.throttleCap + max(0f, sectorSkill) * 0.45f),
                cornerConfidence = min(1.42f, profile.cornerConfidence + sectorSkill * 1.15f + learnBonus * 0.85f),
                brakeSafetyMargin = min(1.12f, profile.brakeSafetyMargin + learnBonus * 0.35f),
                mistakeChancePerSec = profile.mistakeChancePerSec * max(0.35f, 1f - learnBonus * 6.0f)
            )
        }

        val halfRoad = track.roadWidth * 0.5f
        val safeAsphaltHalf = max(2.4f, halfRoad - 1.65f)
        val metrics = VehiclePhysics.computeVehicleMetrics(racer.carSpec.stats, racer.carSpec.bodyStyle, racer.carSpec.engineTorqueMult)

        if (racer.aiLaunchDelay > 0f) {
            racer.aiLaunchDelay = max(0f, racer.aiLaunchDelay - dt)
            if (racer.aiLaunchDelay > 0f) {
                val launchThrottle = when {
                    isRivalTier -> 0.88f
                    isBackmarker -> 0.3f
                    difficulty == DifficultyLevel.LENDA -> 0.85f
                    difficulty == DifficultyLevel.PRO -> 0.62f
                    else -> 0.35f
                }
                return AiDecisionResult(DriverInput(throttle = launchThrottle))
            }
        }

        val fx = sin(racer.heading); val fz = cos(racer.heading)
        val rx = cos(racer.heading); val rz = -sin(racer.heading)

        val curProj = TrackMath.projectPointToTrack(track, racer.x, racer.z, racer.trackIndex, racer.y)
        val latVel = racer.vx * curProj.rx + racer.vz * curProj.rz
        val predictedLat = curProj.lateralOffset + latVel * 0.35f
        val activeLat = if (abs(predictedLat) > abs(curProj.lateralOffset)) predictedLat else curProj.lateralOffset
        val latSign = if ((if (activeLat != 0f) activeLat else curProj.lateralOffset) >= 0f) 1f else -1f
        val inwardWorldX = -curProj.rx * latSign
        val inwardWorldZ = -curProj.rz * latSign
        val inwardCarSide = inwardWorldX * rx + inwardWorldZ * rz

        if (racer.inLoop || curProj.inLoop) {
            val steerToCenter = (-curProj.lateralOffset * 0.14f).coerceIn(-1f, 1f)
            val slotItem = racer.slots[racer.activeSlot]
            val shouldFire = slotItem == PowerUpType.NITRO || slotItem == PowerUpType.SHIELD
            return AiDecisionResult(
                DriverInput(throttle = 1f, steer = steerToCenter),
                FirePowerUpCommand(fire = shouldFire, backward = false)
            )
        }

        var avoidSteer = 0f
        var blockedAheadFactor = 1.0f
        var nearestAheadSide = 0f
        var nearestAheadDist = Float.POSITIVE_INFINITY
        var nearestBehindDist = Float.POSITIVE_INFINITY
        var draftTargetSide: Float? = null
        var draftTargetDist = Float.POSITIVE_INFINITY
        var incomingShunt = false
        val isPolice = racer.isPolice
        val policeMode = if (isPolice) racer.policeBehavior else null

        if (policeMode == PoliceBehavior.PARKED) {
            return AiDecisionResult(DriverInput())
        }

        var policeTargetSide: Float? = null
        var policeTargetDist = Float.POSITIVE_INFINITY
        var policeTargetLat: Float? = null
        var policeTargetAlong = 0f

        val absLat = abs(curProj.lateralOffset)
        val absActiveLat = abs(activeLat)
        val corridorSafeEdge = max(2.5f, halfRoad - 1.9f)
        if (absActiveLat > corridorSafeEdge) {
            val edgeExcess = absActiveLat - corridorSafeEdge
            avoidSteer += inwardCarSide * min(1.25f, edgeExcess * 0.62f)
        }

        fun checkObstacleAvoidance(ox: Float, oy: Float?, oz: Float, radius: Float, lookDist: Float) {
            if (oy != null && abs(oy - racer.y) > 4.5f) return
            val dx = ox - racer.x; val dz = oz - racer.z
            if (abs(dx) > lookDist + 4f || abs(dz) > lookDist + 4f) return
            val along = dx * fx + dz * fz
            if (along < -0.6f || along > lookDist) return
            val side = dx * rx + dz * rz
            val safeClearance = radius + 2.35f
            if (abs(side) < safeClearance) {
                val urgency = 1f - max(0f, along) / lookDist
                val clearanceRatio = (safeClearance - abs(side)) / safeClearance
                val rawAway = if (side >= 0f) -1f else 1f
                val dodgeDir = if (absLat > halfRoad * 0.35f && abs(inwardCarSide) > 0.25f) {
                    if (inwardCarSide >= 0f) 1f else -1f
                } else rawAway
                avoidSteer += dodgeDir * urgency * clearanceRatio * 1.55f
                if (along > 0f && along < 13f && abs(side) < radius + 1.45f) {
                    blockedAheadFactor = min(blockedAheadFactor, 0.56f + (along / 13f) * 0.32f)
                }
            }
        }

        for (pillar in track.gantryPillars) {
            checkObstacleAvoidance(pillar.x, pillar.y, pillar.z, pillar.radius, 36f)
        }
        if (absLat > halfRoad * 0.28f) {
            for (obs in track.roadsideObstacles) {
                checkObstacleAvoidance(obs.x, obs.y, obs.z, obs.radius, 30f)
            }
        }

        for (other in allRacers) {
            if (other.id == racer.id || other.wreckTimer > 0f) continue
            if (abs(other.y - racer.y) > 4.5f) continue
            val dx = other.x - racer.x; val dz = other.z - racer.z
            val distSq = dx * dx + dz * dz
            val maxScanDistSq = if (isPolice) 67600f else 11025f
            if (distSq > maxScanDistSq) continue
            val along = dx * fx + dz * fz
            val side = dx * rx + dz * rz

            if (isPolice && !other.isPolice) {
                if (policeMode == PoliceBehavior.PURSUIT && racer.policeTargetId != null && other.id == racer.policeTargetId) {
                    if (along > -120f && along < 250f) {
                        policeTargetDist = abs(along)
                        policeTargetSide = side
                        policeTargetAlong = along
                        val tProj = TrackMath.projectPointToTrack(track, other.x, other.z, other.trackIndex, other.y)
                        policeTargetLat = tProj.lateralOffset
                        if (along > 0.5f && along < 105f && abs(side) < 8.5f && along < nearestAheadDist) {
                            nearestAheadDist = along; nearestAheadSide = side
                        }
                        if (along < -2f && along > -22f && abs(side) < 4.5f) {
                            val bDist = abs(along)
                            if (bDist < nearestBehindDist) nearestBehindDist = bDist
                        }
                    }
                    continue
                }
                if (policeMode == PoliceBehavior.PATROL && along > 0.5f && along < 18f && abs(side) < 3.4f) {
                    val urgency = 1f - along / 18f
                    val dodgeDir = if (side >= 0f) -1f else 1f
                    avoidSteer += dodgeDir * urgency * 0.45f
                }
                continue
            }

            if (along > 0.5f && along < 105f && abs(side) < 8.5f && along < nearestAheadDist) {
                nearestAheadDist = along; nearestAheadSide = side
            }
            if (distSq > 900f) continue

            if (along > 5f && along < 26f && abs(side) < 5.5f && along < draftTargetDist) {
                draftTargetDist = along; draftTargetSide = side
            }
            if (along < -2f && along > -22f && abs(side) < 4.5f) {
                val bDist = abs(along)
                if (bDist < nearestBehindDist) nearestBehindDist = bDist
            }
            if (along > 0.5f && along < 22f && abs(side) < 3.9f) {
                val urgency = 1f - along / 22f
                val dodgeDir = if (side >= 0f) -1f else 1f
                avoidSteer += dodgeDir * urgency * (0.42f + profile.overtakeAggression * 0.35f)
                val minGap = if (isRivalTier || difficulty == DifficultyLevel.LENDA) 5.2f else 7.8f
                if (along < minGap && abs(side) < 2.2f && racer.speed > other.speed + 2.0f) {
                    val baseB = if (isRivalTier || difficulty == DifficultyLevel.LENDA) 0.72f else 0.52f
                    blockedAheadFactor = min(blockedAheadFactor, baseB + (along / minGap) * 0.28f)
                }
            }
            if (along > -4.2f && along < 5.5f && abs(side) < 3.2f) {
                val pushStr = (3.2f - abs(side)) / 3.2f
                val pushDir = if (side >= 0f) -1f else 1f
                avoidSteer += pushDir * pushStr * 0.62f
            }
            if (!isPolice && Catalog.getBeetleSkin(other.carSpec) == BeetleSkin.POLICE &&
                along > -28f && along < 4f && abs(side) < 4.2f && absLat < corridorSafeEdge - 0.5f
            ) {
                val proximity = 1f - max(0f, -along) / 28f
                val rawYield = if (side >= 0f) -1f else 1f
                avoidSteer += rawYield * proximity * 0.34f
            }
        }

        var nearbySnowball = false
        for (h in hazards) {
            if (h.kind == PowerUpType.SHUNT && h.targetId == racer.id) {
                incomingShunt = true
                continue
            }
            if (h.kind == PowerUpType.SNOWBALL) {
                val dx = h.x - racer.x; val dz = h.z - racer.z
                if (hypot(dx, dz) < 17f) nearbySnowball = true
                val along = dx * fx + dz * fz; val side = dx * rx + dz * rz
                if (along > -1f && along < 36f && abs(side) < 4.5f) {
                    val dodge = if (side >= 0f) -1f else 1f
                    avoidSteer += dodge * (1f - max(0f, along) / 36f) * 1.45f * max(0.4f, profile.mineAvoidance)
                }
                continue
            }
            if (h.kind != PowerUpType.MINE || profile.mineAvoidance <= 0.1f) continue
            val dx = h.x - racer.x; val dz = h.z - racer.z
            val along = dx * fx + dz * fz; val side = dx * rx + dz * rz
            if (along > 1f && along < 24f && abs(side) < 3.6f) {
                val dodge = if (side >= 0f) -1f else 1f
                avoidSteer += dodge * (1f - along / 24f) * 1.15f * profile.mineAvoidance
            }
        }

        if (track.boostArrows.isNotEmpty() && !isBackmarker) {
            for (arrow in track.boostArrows) {
                if (abs(arrow.y - racer.y) > 6.5f) continue
                val dx = arrow.x - racer.x; val dz = arrow.z - racer.z
                val along = dx * fx + dz * fz
                if (along > 4f && along < 52f) {
                    val side = dx * rx + dz * rz
                    if (abs(side) < track.roadWidth * 0.65f) {
                        avoidSteer += (side * 0.13f).coerceIn(-0.55f, 0.55f)
                    }
                    break
                }
            }
        }

        if (draftTargetSide != null && nearestAheadDist > 8f && profile.draftSeekStrength > 0.15f) {
            avoidSteer += (draftTargetSide * 0.08f).coerceIn(-0.35f, 0.35f) * profile.draftSeekStrength
        }

        var mistakeBrakeFactor = 1.0f
        if (racer.aiMistakeTimer > 0f) {
            racer.aiMistakeTimer = max(0f, racer.aiMistakeTimer - dt)
            mistakeBrakeFactor = when {
                isBackmarker -> 0.80f
                isRivalTier || difficulty == DifficultyLevel.LENDA -> 0.95f
                else -> 0.88f
            }
        } else {
            racer.aiMistakeOffset = 0f
        }

        fun signedKappaAt(offset: Int): Float {
            val raw = curProj.index + offset
            val idx = if (track.isPointToPoint) raw.coerceIn(0, n - 1) else ((raw % n) + n) % n
            if (samples[idx].inLoop) return 0f
            return samples[idx].curvature / segLen
        }

        fun peakSignedKappaInRange(startOff: Int, endOff: Int): Float {
            var best = 0f
            for (o in startOff..endOff) {
                val k = signedKappaAt(o)
                if (abs(k) > abs(best)) best = k
            }
            return best
        }

        val kappaCar = (signedKappaAt(-1) + signedKappaAt(0) + signedKappaAt(1)) / 3f
        val kappaNear = peakSignedKappaInRange(2, 6)
        val kappaMid = peakSignedKappaInRange(7, 13)
        val kappaFar = peakSignedKappaInRange(14, 20)

        val absKappaCar = abs(kappaCar)
        val absKappaNear = abs(kappaNear)
        val absKappaMid = abs(kappaMid)
        val absKappaFar = abs(kappaFar)

        val lineSkill = when {
            isBackmarker -> 0.25f
            isRivalTier || difficulty == DifficultyLevel.LENDA -> 1.0f
            difficulty == DifficultyLevel.PRO -> 0.88f
            else -> 0.45f
        }
        var racingLineOffset = 0f
        if (absKappaNear >= 0.0055f) {
            val apexShare = min(1f, (absKappaNear - 0.004f) / 0.013f)
            val apexOffset = -sign(kappaNear) * safeAsphaltHalf * 0.68f * apexShare
            if (absKappaCar > absKappaMid * 1.65f && absKappaNear < 0.012f && absKappaMid < 0.005f) {
                val kRef = if (kappaCar != 0f) kappaCar else kappaNear
                val exitOutside = sign(kRef) * safeAsphaltHalf * 0.36f
                racingLineOffset = apexOffset * 0.45f + exitOutside * 0.55f
            } else {
                racingLineOffset = apexOffset
            }
        } else if (absKappaMid >= 0.007f || absKappaFar >= 0.009f) {
            val upcomingK = if (absKappaMid >= 0.007f) kappaMid else kappaFar
            val openShare = min(1f, (abs(upcomingK) - 0.0055f) / 0.013f)
            racingLineOffset = sign(upcomingK) * safeAsphaltHalf * 0.66f * openShare
        } else if (absKappaCar >= 0.0065f) {
            racingLineOffset = sign(kappaCar) * safeAsphaltHalf * 0.28f
        }
        racingLineOffset *= lineSkill

        racer.aiReactionTimer -= dt
        if (racer.aiReactionTimer <= 0f) {
            racer.aiReactionTimer = when {
                isRivalTier || difficulty == DifficultyLevel.LENDA -> 0.28f + randomFn() * 0.25f
                isBackmarker -> 0.95f + randomFn() * 0.9f
                difficulty == DifficultyLevel.PRO -> 0.48f + randomFn() * 0.42f
                else -> 0.85f + randomFn() * 0.8f
            }
            if (policeMode == PoliceBehavior.PATROL) {
                racer.aiTargetOffset = (halfRoad - 1.65f).coerceIn(-safeAsphaltHalf, safeAsphaltHalf)
            } else if (isPolice && policeTargetLat != null) {
                racer.aiTargetOffset = policeTargetLat.coerceIn(-safeAsphaltHalf, safeAsphaltHalf)
            } else if (nearestAheadDist < 20f) {
                val overtakeSide = if (nearestAheadSide >= 0f) -1f else 1f
                val overtakeShift = overtakeSide * min(safeAsphaltHalf * 0.72f, 4.5f)
                racer.aiTargetOffset = (racingLineOffset * 0.45f + overtakeShift).coerceIn(-safeAsphaltHalf, safeAsphaltHalf)
            } else if (profile.defenseStrength > 0.5f && nearestBehindDist < 12f && absKappaNear > 0.005f) {
                racer.aiTargetOffset = -sign(kappaNear) * safeAsphaltHalf * 0.55f
            } else {
                racer.aiTargetOffset = racingLineOffset
            }
            if (!isPolice && randomFn() < profile.mistakeChancePerSec * 1.2f) {
                racer.aiMistakeTimer = (if (isBackmarker) 0.75f else 0.42f) + randomFn() * 0.45f
                racer.aiMistakeOffset = (if (randomFn() < 0.5f) -1f else 1f) * profile.mistakeSpread
            }
        } else if (policeMode == PoliceBehavior.PATROL) {
            val patrolLane = (halfRoad - 1.65f).coerceIn(-safeAsphaltHalf, safeAsphaltHalf)
            racer.aiTargetOffset += (patrolLane - racer.aiTargetOffset) * min(1f, 6f * dt)
        } else if (isPolice && policeTargetLat != null) {
            val clampedTargetLat = policeTargetLat.coerceIn(-safeAsphaltHalf, safeAsphaltHalf)
            racer.aiTargetOffset += (clampedTargetLat - racer.aiTargetOffset) * min(1f, 7.5f * dt)
            if (policeTargetSide != null && abs(policeTargetDist) < 12f) {
                avoidSteer += (policeTargetSide * 0.028f).coerceIn(-0.18f, 0.18f)
            }
        } else if (nearestAheadDist >= 20f) {
            racer.aiTargetOffset += (racingLineOffset - racer.aiTargetOffset) * min(1f, 9.5f * dt)
        }

        val activeCornerKappa = max(absKappaCar, absKappaNear)
        val localRadius = 1f / max(0.0025f, activeCornerKappa)
        val straightLookMeters = max(22f, profile.lookaheadBase * 3.6f + racer.speed * 0.32f)
        val cornerMaxChordMeters = (localRadius * 0.8f).coerceIn(17.5f, 64f)
        val lookDistMeters = min(straightLookMeters, cornerMaxChordMeters)
        val lookSamples = max(3, (lookDistMeters / segLen).roundToInt())
        val lookIdx = if (track.isPointToPoint) min(n - 1, curProj.index + lookSamples)
        else (curProj.index + lookSamples) % n
        val targetSample = samples[lookIdx]
        val effectiveOffset = (racer.aiTargetOffset + racer.aiMistakeOffset).coerceIn(-safeAsphaltHalf, safeAsphaltHalf)
        val tx = targetSample.x + targetSample.rx * effectiveOffset
        val tz = targetSample.z + targetSample.rz * effectiveOffset

        val desiredHeading = atan2(tx - racer.x, tz - racer.z)
        val velHeading = if (racer.speed > 12f) atan2(racer.vx, racer.vz) else racer.heading
        val driftHeadingBlend = if (racer.drifting) 0.36f else 0.16f
        val effectiveHeading = TrackMath.normalizeAngle(racer.heading + TrackMath.normalizeAngle(velHeading - racer.heading) * driftHeadingBlend)
        val angleDiff = TrackMath.normalizeAngle(desiredHeading - effectiveHeading)

        val kappaImmediate = (signedKappaAt(0) + signedKappaAt(1) + signedKappaAt(2)) / 3f
        val curvFeedForward = if (abs(kappaImmediate) > 0.004f) {
            -sign(kappaImmediate) * min(0.24f, abs(kappaImmediate) * 6.5f) * lineSkill
        } else 0f

        val steerGain = when {
            isRivalTier || difficulty == DifficultyLevel.LENDA -> 2.6f
            isBackmarker -> 1.78f
            difficulty == DifficultyLevel.PRO -> 2.32f
            else -> 1.88f
        }
        val steer = (angleDiff * steerGain + curvFeedForward + avoidSteer).coerceIn(-1f, 1f)

        var peakKappaAhead = 0f
        var minAllowedSpeed = Float.POSITIVE_INFINITY
        val canAbuseDrift = profile.driftSkill > 0.45f
        val speedStab = 1f - min(0.42f, max(0f, racer.speed / 112f) * 0.4f)
        val turnRateCap = metrics.steerRate * (if (canAbuseDrift) 1.08f else 0.92f) * speedStab
        val brakeDecel = when {
            isBackmarker -> 16f
            isRivalTier || difficulty == DifficultyLevel.LENDA -> 27f
            difficulty == DifficultyLevel.PRO -> 22f
            else -> 18f
        }
        val cornerConfCap = when {
            isBackmarker -> 0.84f
            isRivalTier || difficulty == DifficultyLevel.LENDA -> 1.03f
            difficulty == DifficultyLevel.PRO -> 0.97f
            else -> 0.88f
        }
        val scanSteps = (95f / segLen).roundToInt().coerceIn(10, 20)
        for (k in 0..scanSteps) {
            val kAbs = abs(signedKappaAt(k))
            if (k >= 2 && kAbs > peakKappaAhead) peakKappaAhead = kAbs
            if (kAbs > 0.0115f) {
                val distAhead = k * segLen
                val radiusK = 1f / kAbs
                val lineRadiusBonus = if (isBackmarker) 0.94f else 1.05f
                val vGeom = turnRateCap * (radiusK * lineRadiusBonus) * cornerConfCap
                val vGrip = sqrt(metrics.grip * 8.6f * radiusK * lineRadiusBonus) * cornerConfCap
                val speedCapMult = if (isBackmarker) 0.78f else if (isRivalTier || difficulty == DifficultyLevel.LENDA) 0.98f else 0.94f
                val vCorner = min(metrics.maxSpeedUnits * speedCapMult, max(20f, min(vGeom, vGrip)))
                val brakingDist = max(0f, distAhead - 14.5f)
                val vAllowed = sqrt(vCorner * vCorner + 2f * brakeDecel * brakingDist) * profile.brakeSafetyMargin
                if (vAllowed < minAllowedSpeed) minAllowedSpeed = vAllowed
            }
        }

        val distGap = playerDistance - racer.totalDistance
        val packTweak = when {
            isBackmarker -> (distGap * 0.00018f).coerceIn(-0.08f, 0.015f)
            isRivalTier -> (distGap * 0.00055f).coerceIn(0f, 0.065f)
            difficulty == DifficultyLevel.AMADOR -> (distGap * 0.00022f).coerceIn(-0.07f, 0.03f)
            difficulty == DifficultyLevel.PRO -> (distGap * 0.0004f).coerceIn(-0.03f, 0.055f)
            else -> (distGap * 0.0005f).coerceIn(0f, 0.06f)
        }

        if (policeMode == PoliceBehavior.PATROL) {
            val patrolMax = 11.2f
            return AiDecisionResult(
                DriverInput(
                    throttle = if (racer.speed < patrolMax) 0.34f else 0f,
                    brake = if (racer.speed > patrolMax + 2.5f) 0.25f else 0f,
                    steer = steer
                )
            )
        }

        val individualPace = if (isPolice) {
            when {
                policeTargetAlong > 18f -> 0.99f
                policeTargetAlong < -18f -> 0.8f
                else -> 0.94f
            }
        } else racer.aiPaceFactor

        val minFloor = when {
            isPolice -> 0.86f
            isBackmarker -> 0.62f
            isRivalTier || difficulty == DifficultyLevel.LENDA -> 0.95f
            else -> 0.74f
        }
        val maxAllowedThrottle = max(minFloor, min(1.0f, (profile.throttleCap + packTweak) * individualPace * mistakeBrakeFactor))
        var throttle = maxAllowedThrottle * (if (isPolice) 1.0f else blockedAheadFactor)
        var brake = 0f

        if (isPolice && policeTargetAlong < -18f) {
            throttle = min(throttle, 0.42f)
        }
        if (racer.speed > minAllowedSpeed) {
            val excess = racer.speed - minAllowedSpeed
            brake = if (isBackmarker) (excess / 10f).coerceIn(0.32f, 0.95f) else (excess / 14f).coerceIn(0.22f, 0.92f)
            throttle = when {
                isBackmarker -> 0.02f
                isRivalTier || difficulty == DifficultyLevel.LENDA -> 0.35f
                difficulty == DifficultyLevel.PRO -> 0.18f
                else -> 0.06f
            }
        } else if (absKappaNear > 0.015f && abs(angleDiff) > (if (isBackmarker) 0.3f else 0.44f)) {
            throttle = min(throttle, when {
                isBackmarker -> 0.56f
                isRivalTier || difficulty == DifficultyLevel.LENDA -> 0.90f
                else -> 0.72f
            })
        }
        if (!isPolice && blockedAheadFactor < 0.6f && nearestAheadDist < 5.5f) {
            brake = max(brake, 0.38f)
        }

        val cornerCurvDrive = max(absKappaCar, absKappaNear)
        val edgeUnsafeForDrift = absLat > halfRoad - 1.1f && sign(steer) == -sign(curProj.lateralOffset)
        val driftThresholdCurv = if (isRivalTier || difficulty == DifficultyLevel.LENDA) 0.0075f else if (difficulty == DifficultyLevel.PRO) 0.0095f else 0.0145f
        val driftThresholdSteer = if (isRivalTier || difficulty == DifficultyLevel.LENDA) 0.18f else if (difficulty == DifficultyLevel.PRO) 0.22f else 0.3f
        val minDriftSpd = if (isRivalTier || difficulty == DifficultyLevel.LENDA) 19f else 24f
        val drift = profile.driftSkill > 0.3f && racer.speed > minDriftSpd && brake < 0.32f && !edgeUnsafeForDrift &&
            ((cornerCurvDrive > driftThresholdCurv && abs(steer) > driftThresholdSteer) ||
                (racer.drifting && cornerCurvDrive > 0.006f && abs(angleDiff) > 0.11f))

        var fire = false
        var backward = false
        val slotItem = racer.slots[racer.activeSlot]
        if (slotItem != null && (!isPolice || policeMode == PoliceBehavior.PURSUIT)) {
            val facingTrackForward = fx * curProj.tx + fz * curProj.tz > 0.65f
            if (!profile.smartWeaponUse && !isPolice) {
                if (randomFn() < dt * profile.powerUpUseRate) {
                    when (slotItem) {
                        PowerUpType.REPAIR -> fire = racer.hp < racer.maxHp * 0.85f
                        PowerUpType.BOLT -> fire = facingTrackForward && nearestAheadDist < 95f && abs(nearestAheadSide) < 4.5f
                        else -> fire = true
                    }
                }
            } else {
                when (slotItem) {
                    PowerUpType.SHIELD -> fire = incomingShunt || nearbySnowball
                    PowerUpType.REPAIR -> fire = racer.hp < racer.maxHp * (if (isRivalTier || difficulty == DifficultyLevel.LENDA) 0.65f else 0.74f)
                    PowerUpType.BARGE -> fire = nearbySnowball || ((nearestAheadDist < 14f || nearestBehindDist < 14f) &&
                        randomFn() < dt * (if (isPolice) 1.15f else 2.6f))
                    PowerUpType.SNOWBALL -> {
                        val expT = racer.slotExpireTimers[racer.activeSlot]
                        val expSoon = expT > 0f && expT <= 3.5f
                        fire = (racer.rank != 1 || expSoon) && randomFn() < dt * (if (expSoon) 3.5f else profile.powerUpUseRate * 1.2f)
                    }
                    PowerUpType.MINE -> fire = nearestBehindDist < 20f &&
                        randomFn() < dt * (if (isPolice) 0.75f else if (isRivalTier || difficulty == DifficultyLevel.LENDA) 2.4f else 1.2f)
                    PowerUpType.SHUNT -> {
                        val useRate = if (isPolice) 0.65f else profile.powerUpUseRate * 1.3f
                        if (nearestAheadDist < 110f && randomFn() < dt * useRate) {
                            fire = true; backward = false
                        } else if ((isRivalTier || difficulty == DifficultyLevel.LENDA || isPolice) && nearestBehindDist < 24f &&
                            randomFn() < dt * (if (isPolice) 0.55f else 1.4f)
                        ) {
                            fire = true; backward = true
                        }
                    }
                    PowerUpType.BOLT -> {
                        val useRate = if (isPolice) 0.65f else profile.powerUpUseRate * 1.25f
                        if (facingTrackForward && nearestAheadDist < 90f && abs(nearestAheadSide) < 3.4f && randomFn() < dt * useRate) {
                            fire = true; backward = false
                        }
                    }
                    PowerUpType.NITRO -> fire = peakKappaAhead < 0.012f && randomFn() < dt * (if (isPolice) 0.85f else profile.powerUpUseRate * 1.4f)
                }
            }
        }

        return AiDecisionResult(
            DriverInput(throttle.coerceIn(0f, 1f), brake.coerceIn(0f, 1f), steer, drift),
            FirePowerUpCommand(fire, backward)
        )
    }
}
