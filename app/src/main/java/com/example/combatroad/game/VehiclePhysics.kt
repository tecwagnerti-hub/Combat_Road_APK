package com.example.combatroad.game

import com.example.combatroad.model.*
import kotlin.math.*
import kotlin.random.Random

data class EnvironmentForces(
    val windX: Float = 0f,
    val windZ: Float = 0f,
    val inDraft: Boolean = false,
    val trackGripMult: Float = 1f,
    val weatherGripMult: Float = 1f
)

data class StyleHandlingProfile(
    val steerMult: Float,
    val gripMult: Float,
    val yawStiffness: Float,
    val rearSlipBias: Float,
    val shoulderPenalty: Float,
    val rollScale: Float,
    val highSpeedDownforce: Float
)

data class StepPhysicsResult(
    val wallImpact: Float = 0f,
    val pillarImpact: Float = 0f,
    val obstacleImpact: Float = 0f,
    val obstacleKind: RoadsideObstacleKind? = null,
    val onCurb: Boolean = false,
    val surfaceType: SurfaceType = SurfaceType.ASPHALT,
    val rolloverTriggered: Boolean = false,
    val rolloverBounce: Boolean = false,
    val slipSpeed: Float = 0f,
    val loopFell: Boolean = false,
    val loopRespawned: Boolean = false
)

data class SnowballMeltVisualState(
    val isWarning: Boolean,
    val blinkVisible: Boolean,
    val blinkPulse: Float,
    val meltRatio: Float,
    val snowScaleXZ: Float,
    val snowScaleY: Float,
    val iceSinkY: Float,
    val puddleScale: Float,
    val puddleOpacity: Float
)

data class DamageApplyResult(
    val blockedByShield: Boolean,
    val wrecked: Boolean,
    val damageApplied: Int
)

data class PairCollisionResult(
    val collided: Boolean = false,
    val impactSpeed: Float = 0f,
    val rearEndedId: String? = null,
    val attackerId: String? = null,
    val contactX: Float = 0f,
    val contactZ: Float = 0f,
    val rolloverId: String? = null,
    val rolloverAttackerIsA: Boolean = false
)

data class InterpolatedTrackPose(
    val index: Int,
    val progress: Float,
    val x: Float,
    val y: Float,
    val z: Float,
    val tx: Float,
    val ty: Float,
    val tz: Float,
    val rx: Float,
    val ry: Float,
    val rz: Float,
    val ux: Float,
    val uy: Float,
    val uz: Float,
    val inLoop: Boolean
)

data class TrafficRacerCollisionResult(
    val collided: Boolean = false,
    val relSpeed: Float = 0f,
    val trafficWrecked: Boolean = false,
    val contactX: Float = 0f,
    val contactZ: Float = 0f
)

data class PoliceBoostStepResult(
    val triggered: Boolean = false,
    val ended: Boolean = false
)

data class AnimalCrossingPlan(
    val crossWindowSec: Float,
    val leadMeters: Float,
    val startLat: Float,
    val interceptLat: Float,
    val crossingSpeed: Float
)

data class ShuntSpeedProfile(
    val initialSpeed: Float,
    val targetSpeed: Float
)

object VehiclePhysics {

    const val REDLINE_START_RPM = 0.84f
    const val SPEED_UNITS_TO_KMH = 3.45f
    const val SHUNT_MIN_INITIAL_KMH = 120f
    const val SHUNT_LAUNCH_BONUS_KMH = 20f
    const val SHUNT_PROGRESSIVE_ACCEL_UNITS = 85f
    const val BOLT_RACER_DAMAGE = 17
    const val BOLT_TRAFFIC_DAMAGE = 28

    const val SNOWBALL_EXPIRY_SEC = 15.0f
    const val SNOWBALL_HAZARD_LIFE_SEC = 10.0f
    const val SNOWBALL_MELT_WARN_SEC = 3.0f
    const val POLICE_BOOST_COOLDOWN_SEC = 10.0f

    private const val BEETLE_OD_INITIAL_DELAY_SEC = 20.0f
    private const val BEETLE_OD_MAX_BONUS_KMH = 55

    private val policeBoostActiveElapsed = mutableMapOf<String, Float>()

    private val STYLE_DEFAULT_GEARS = mapOf(
        CarBodyStyle.FUTURE to 1,
        CarBodyStyle.BEETLE to 4, CarBodyStyle.KOMBI to 4, CarBodyStyle.LOWRIDER to 4,
        CarBodyStyle.RAT to 4, CarBodyStyle.MUSTANG60 to 4, CarBodyStyle.CAMARORAT to 4,
        CarBodyStyle.MUSCLE to 4, CarBodyStyle.BRASILIA to 4, CarBodyStyle.VARIANT to 4,
        CarBodyStyle.CHEVETTE to 4, CarBodyStyle.FIAT147 to 4, CarBodyStyle.CORCEL to 4,
        CarBodyStyle.VOYAGE to 4,
        CarBodyStyle.UNO to 5, CarBodyStyle.CROSSFOX to 5, CarBodyStyle.ASTRA20 to 5,
        CarBodyStyle.POPULAR to 5, CarBodyStyle.GOL99 to 5, CarBodyStyle.ASTRAGT to 5,
        CarBodyStyle.GOLGL to 5, CarBodyStyle.BMWE30 to 5, CarBodyStyle.NSX to 5,
        CarBodyStyle.SPORT to 5, CarBodyStyle.ELBA to 5, CarBodyStyle.KA_BARATINHA to 5,
        CarBodyStyle.HATCH_BR to 5, CarBodyStyle.SEDAN_BR to 5, CarBodyStyle.GOL_QUADRADO_BR to 5,
        CarBodyStyle.CORSA_WIND to 5, CarBodyStyle.PALIO_BR to 5, CarBodyStyle.FIESTA_CHORAO to 5,
        CarBodyStyle.CLIO_BR to 5, CarBodyStyle.PEUGEOT_206 to 5, CarBodyStyle.CELTA_BR to 5,
        CarBodyStyle.PUNTO_BR to 5, CarBodyStyle.PREMIO_BR to 5, CarBodyStyle.SAVEIRO_PAREDAO to 5,
        CarBodyStyle.TORO to 6, CarBodyStyle.OFFROAD to 6, CarBodyStyle.PICKUP to 6,
        CarBodyStyle.AUDITTS to 6, CarBodyStyle.RALLY to 6, CarBodyStyle.DRIFT to 6,
        CarBodyStyle.TOURING to 6, CarBodyStyle.FORDGT to 6, CarBodyStyle.RANGER_POLICE to 6,
        CarBodyStyle.GT to 7, CarBodyStyle.HYPER to 7, CarBodyStyle.TRACKCAR to 7,
        CarBodyStyle.AGERAR to 7,
        CarBodyStyle.SUV to 8, CarBodyStyle.WAGON to 8, CarBodyStyle.OPENWHEEL to 8,
        CarBodyStyle.WINGCAR to 9
    )

    private val STYLE_BASE_MASS = mapOf(
        CarBodyStyle.POPULAR to 1020f, CarBodyStyle.RAT to 1320f, CarBodyStyle.LOWRIDER to 1580f,
        CarBodyStyle.UNO to 830f, CarBodyStyle.BEETLE to 840f, CarBodyStyle.MUSCLE to 1620f,
        CarBodyStyle.PICKUP to 2450f, CarBodyStyle.SUV to 2180f, CarBodyStyle.WAGON to 1760f,
        CarBodyStyle.OFFROAD to 2050f, CarBodyStyle.GT to 1380f, CarBodyStyle.RALLY to 1310f,
        CarBodyStyle.SPORT to 1220f, CarBodyStyle.DRIFT to 1460f, CarBodyStyle.TOURING to 1180f,
        CarBodyStyle.HYPER to 880f, CarBodyStyle.OPENWHEEL to 760f, CarBodyStyle.FUTURE to 2160f,
        CarBodyStyle.TRACKCAR to 1030f, CarBodyStyle.WINGCAR to 1340f, CarBodyStyle.KOMBI to 1220f,
        CarBodyStyle.GOL99 to 940f, CarBodyStyle.GOLGL to 960f, CarBodyStyle.CROSSFOX to 1120f,
        CarBodyStyle.ASTRAGT to 1150f, CarBodyStyle.ASTRA20 to 1180f, CarBodyStyle.TORO to 1700f,
        CarBodyStyle.MUSTANG60 to 1390f, CarBodyStyle.CAMARORAT to 1480f, CarBodyStyle.AUDITTS to 1380f,
        CarBodyStyle.BMWE30 to 1190f, CarBodyStyle.NSX to 1350f, CarBodyStyle.FORDGT to 1390f,
        CarBodyStyle.AGERAR to 1360f, CarBodyStyle.BRASILIA to 910f, CarBodyStyle.VARIANT to 960f,
        CarBodyStyle.CHEVETTE to 920f, CarBodyStyle.FIAT147 to 810f, CarBodyStyle.CORCEL to 980f,
        CarBodyStyle.VOYAGE to 950f, CarBodyStyle.ELBA to 940f, CarBodyStyle.KA_BARATINHA to 870f,
        CarBodyStyle.HATCH_BR to 945f, CarBodyStyle.SEDAN_BR to 990f, CarBodyStyle.GOL_QUADRADO_BR to 920f,
        CarBodyStyle.CORSA_WIND to 915f, CarBodyStyle.PALIO_BR to 950f, CarBodyStyle.FIESTA_CHORAO to 955f,
        CarBodyStyle.CLIO_BR to 910f, CarBodyStyle.PEUGEOT_206 to 960f, CarBodyStyle.CELTA_BR to 845f,
        CarBodyStyle.PUNTO_BR to 1020f, CarBodyStyle.PREMIO_BR to 940f,
        CarBodyStyle.SAVEIRO_PAREDAO to 1220f, CarBodyStyle.RANGER_POLICE to 1760f
    )

    private val STYLE_TORQUE_BIAS = mapOf(
        CarBodyStyle.POPULAR to 0.96f, CarBodyStyle.RAT to 1.12f, CarBodyStyle.LOWRIDER to 1.06f,
        CarBodyStyle.UNO to 0.88f, CarBodyStyle.BEETLE to 0.75f, CarBodyStyle.MUSCLE to 1.3f,
        CarBodyStyle.PICKUP to 1.38f, CarBodyStyle.SUV to 1.28f, CarBodyStyle.WAGON to 1.24f,
        CarBodyStyle.OFFROAD to 1.28f, CarBodyStyle.GT to 1.15f, CarBodyStyle.RALLY to 1.18f,
        CarBodyStyle.SPORT to 1.19f, CarBodyStyle.DRIFT to 1.18f, CarBodyStyle.TOURING to 1.16f,
        CarBodyStyle.HYPER to 1.26f, CarBodyStyle.OPENWHEEL to 1.04f, CarBodyStyle.FUTURE to 2.04f,
        CarBodyStyle.TRACKCAR to 1.2f, CarBodyStyle.WINGCAR to 1.28f, CarBodyStyle.KOMBI to 1.03f,
        CarBodyStyle.GOL99 to 1.02f, CarBodyStyle.GOLGL to 1.04f, CarBodyStyle.CROSSFOX to 0.99f,
        CarBodyStyle.ASTRAGT to 1.1f, CarBodyStyle.ASTRA20 to 1.08f, CarBodyStyle.TORO to 1.18f,
        CarBodyStyle.MUSTANG60 to 1.24f, CarBodyStyle.CAMARORAT to 1.22f, CarBodyStyle.AUDITTS to 1.16f,
        CarBodyStyle.BMWE30 to 1.08f, CarBodyStyle.NSX to 1.14f, CarBodyStyle.FORDGT to 1.3f,
        CarBodyStyle.AGERAR to 1.34f, CarBodyStyle.BRASILIA to 1.0f, CarBodyStyle.VARIANT to 1.0f,
        CarBodyStyle.CHEVETTE to 1.03f, CarBodyStyle.FIAT147 to 1.0f, CarBodyStyle.CORCEL to 1.0f,
        CarBodyStyle.VOYAGE to 1.02f, CarBodyStyle.ELBA to 0.99f, CarBodyStyle.KA_BARATINHA to 1.01f,
        CarBodyStyle.HATCH_BR to 1.01f, CarBodyStyle.SEDAN_BR to 1.02f, CarBodyStyle.GOL_QUADRADO_BR to 1.02f,
        CarBodyStyle.CORSA_WIND to 1.0f, CarBodyStyle.PALIO_BR to 1.01f, CarBodyStyle.FIESTA_CHORAO to 1.0f,
        CarBodyStyle.CLIO_BR to 1.02f, CarBodyStyle.PEUGEOT_206 to 1.04f, CarBodyStyle.CELTA_BR to 1.01f,
        CarBodyStyle.PUNTO_BR to 1.04f, CarBodyStyle.PREMIO_BR to 1.0f,
        CarBodyStyle.SAVEIRO_PAREDAO to 1.04f, CarBodyStyle.RANGER_POLICE to 1.16f
    )

    private val STYLE_DRAG_AREA = mapOf(
        CarBodyStyle.POPULAR to 1.0f, CarBodyStyle.RAT to 1.06f, CarBodyStyle.LOWRIDER to 1.01f,
        CarBodyStyle.UNO to 0.96f, CarBodyStyle.BEETLE to 0.99f, CarBodyStyle.MUSCLE to 1.03f,
        CarBodyStyle.PICKUP to 1.08f, CarBodyStyle.SUV to 1.06f, CarBodyStyle.WAGON to 1.0f,
        CarBodyStyle.OFFROAD to 1.08f, CarBodyStyle.GT to 0.94f, CarBodyStyle.RALLY to 0.99f,
        CarBodyStyle.SPORT to 0.92f, CarBodyStyle.DRIFT to 0.96f, CarBodyStyle.TOURING to 0.94f,
        CarBodyStyle.HYPER to 0.9f, CarBodyStyle.OPENWHEEL to 0.92f, CarBodyStyle.FUTURE to 0.89f,
        CarBodyStyle.TRACKCAR to 0.91f, CarBodyStyle.WINGCAR to 0.86f, CarBodyStyle.KOMBI to 1.03f,
        CarBodyStyle.GOL99 to 0.98f, CarBodyStyle.GOLGL to 1.0f, CarBodyStyle.CROSSFOX to 1.04f,
        CarBodyStyle.ASTRAGT to 0.96f, CarBodyStyle.ASTRA20 to 0.98f, CarBodyStyle.TORO to 1.06f,
        CarBodyStyle.MUSTANG60 to 1.01f, CarBodyStyle.CAMARORAT to 1.05f, CarBodyStyle.AUDITTS to 0.93f,
        CarBodyStyle.BMWE30 to 0.97f, CarBodyStyle.NSX to 0.91f, CarBodyStyle.FORDGT to 0.86f,
        CarBodyStyle.AGERAR to 0.88f, CarBodyStyle.BRASILIA to 0.99f, CarBodyStyle.VARIANT to 1.01f,
        CarBodyStyle.CHEVETTE to 0.98f, CarBodyStyle.FIAT147 to 0.97f, CarBodyStyle.CORCEL to 1.0f,
        CarBodyStyle.VOYAGE to 0.98f, CarBodyStyle.ELBA to 1.01f, CarBodyStyle.KA_BARATINHA to 0.96f,
        CarBodyStyle.HATCH_BR to 0.97f, CarBodyStyle.SEDAN_BR to 0.97f, CarBodyStyle.GOL_QUADRADO_BR to 0.99f,
        CarBodyStyle.CORSA_WIND to 0.95f, CarBodyStyle.PALIO_BR to 0.97f, CarBodyStyle.FIESTA_CHORAO to 0.96f,
        CarBodyStyle.CLIO_BR to 0.96f, CarBodyStyle.PEUGEOT_206 to 0.94f, CarBodyStyle.CELTA_BR to 0.95f,
        CarBodyStyle.PUNTO_BR to 0.95f, CarBodyStyle.PREMIO_BR to 0.98f,
        CarBodyStyle.SAVEIRO_PAREDAO to 1.05f, CarBodyStyle.RANGER_POLICE to 1.07f
    )

    private val STYLE_HANDLING_PROFILE = mapOf(
        CarBodyStyle.POPULAR to StyleHandlingProfile(1.07f, 0.94f, 12.6f, 1.08f, 0.98f, 0.032f, 0.02f),
        CarBodyStyle.RAT to StyleHandlingProfile(0.99f, 0.88f, 10.4f, 0.7f, 0.88f, 0.036f, 0.0f),
        CarBodyStyle.LOWRIDER to StyleHandlingProfile(0.95f, 0.93f, 9.8f, 0.86f, 1.06f, 0.04f, 0.02f),
        CarBodyStyle.UNO to StyleHandlingProfile(1.1f, 0.93f, 12.9f, 0.95f, 0.72f, 0.038f, 0.01f),
        CarBodyStyle.BEETLE to StyleHandlingProfile(1.08f, 0.99f, 12.8f, 0.8f, 0.68f, 0.036f, 0.03f),
        CarBodyStyle.MUSCLE to StyleHandlingProfile(0.99f, 0.91f, 10.8f, 0.74f, 0.95f, 0.036f, 0.05f),
        CarBodyStyle.PICKUP to StyleHandlingProfile(0.91f, 0.91f, 9.4f, 0.86f, 0.44f, 0.042f, 0.02f),
        CarBodyStyle.SUV to StyleHandlingProfile(0.93f, 0.93f, 9.8f, 0.95f, 0.46f, 0.04f, 0.04f),
        CarBodyStyle.WAGON to StyleHandlingProfile(1.0f, 1.01f, 12.0f, 0.96f, 0.82f, 0.032f, 0.08f),
        CarBodyStyle.OFFROAD to StyleHandlingProfile(0.99f, 0.95f, 11.4f, 0.86f, 0.25f, 0.042f, 0.02f),
        CarBodyStyle.GT to StyleHandlingProfile(1.07f, 1.09f, 14.2f, 0.94f, 1.06f, 0.026f, 0.16f),
        CarBodyStyle.RALLY to StyleHandlingProfile(1.13f, 1.03f, 15.2f, 0.8f, 0.34f, 0.032f, 0.11f),
        CarBodyStyle.SPORT to StyleHandlingProfile(1.07f, 1.06f, 14.4f, 0.88f, 1.1f, 0.025f, 0.16f),
        CarBodyStyle.DRIFT to StyleHandlingProfile(1.15f, 1.0f, 14.9f, 0.68f, 1.02f, 0.03f, 0.11f),
        CarBodyStyle.TOURING to StyleHandlingProfile(1.11f, 1.14f, 15.8f, 1.02f, 1.04f, 0.024f, 0.22f),
        CarBodyStyle.HYPER to StyleHandlingProfile(1.12f, 1.18f, 16.4f, 1.03f, 1.26f, 0.02f, 0.27f),
        CarBodyStyle.OPENWHEEL to StyleHandlingProfile(1.24f, 1.3f, 18.8f, 1.12f, 1.48f, 0.016f, 0.34f),
        CarBodyStyle.FUTURE to StyleHandlingProfile(1.14f, 1.14f, 16.4f, 0.98f, 1.18f, 0.022f, 0.22f),
        CarBodyStyle.TRACKCAR to StyleHandlingProfile(1.19f, 1.26f, 17.8f, 1.05f, 1.34f, 0.018f, 0.32f),
        CarBodyStyle.WINGCAR to StyleHandlingProfile(1.07f, 1.24f, 16.8f, 1.06f, 1.24f, 0.02f, 0.33f),
        CarBodyStyle.KOMBI to StyleHandlingProfile(1.0f, 0.97f, 11.6f, 0.86f, 0.62f, 0.04f, 0.03f),
        CarBodyStyle.GOL99 to StyleHandlingProfile(1.09f, 0.98f, 13.0f, 1.04f, 0.84f, 0.032f, 0.04f),
        CarBodyStyle.GOLGL to StyleHandlingProfile(1.06f, 0.95f, 12.4f, 0.9f, 0.78f, 0.034f, 0.03f),
        CarBodyStyle.CROSSFOX to StyleHandlingProfile(1.02f, 0.96f, 12.0f, 0.98f, 0.38f, 0.038f, 0.03f),
        CarBodyStyle.ASTRAGT to StyleHandlingProfile(1.04f, 0.99f, 13.3f, 0.98f, 0.94f, 0.03f, 0.08f),
        CarBodyStyle.ASTRA20 to StyleHandlingProfile(1.02f, 1.02f, 13.5f, 1.05f, 0.9f, 0.03f, 0.07f),
        CarBodyStyle.TORO to StyleHandlingProfile(0.96f, 0.96f, 11.0f, 0.96f, 0.36f, 0.038f, 0.03f),
        CarBodyStyle.MUSTANG60 to StyleHandlingProfile(1.02f, 0.94f, 11.8f, 0.74f, 0.92f, 0.035f, 0.05f),
        CarBodyStyle.CAMARORAT to StyleHandlingProfile(0.98f, 0.88f, 10.6f, 0.68f, 0.85f, 0.036f, 0.03f),
        CarBodyStyle.AUDITTS to StyleHandlingProfile(1.12f, 1.12f, 15.2f, 1.06f, 0.86f, 0.026f, 0.14f),
        CarBodyStyle.BMWE30 to StyleHandlingProfile(1.13f, 1.04f, 14.7f, 0.78f, 0.96f, 0.028f, 0.12f),
        CarBodyStyle.NSX to StyleHandlingProfile(1.11f, 1.13f, 15.6f, 0.92f, 1.08f, 0.024f, 0.18f),
        CarBodyStyle.FORDGT to StyleHandlingProfile(1.12f, 1.19f, 16.4f, 0.96f, 1.18f, 0.021f, 0.28f),
        CarBodyStyle.AGERAR to StyleHandlingProfile(1.14f, 1.19f, 16.5f, 0.9f, 1.24f, 0.02f, 0.26f),
        CarBodyStyle.BRASILIA to StyleHandlingProfile(1.09f, 0.98f, 12.6f, 0.74f, 0.62f, 0.038f, 0.03f),
        CarBodyStyle.VARIANT to StyleHandlingProfile(1.05f, 0.98f, 12.2f, 0.77f, 0.64f, 0.038f, 0.04f),
        CarBodyStyle.CHEVETTE to StyleHandlingProfile(1.13f, 0.97f, 13.3f, 0.7f, 0.8f, 0.034f, 0.04f),
        CarBodyStyle.FIAT147 to StyleHandlingProfile(1.14f, 0.97f, 13.6f, 0.78f, 0.66f, 0.037f, 0.02f),
        CarBodyStyle.CORCEL to StyleHandlingProfile(1.05f, 1.04f, 13.3f, 1.08f, 0.74f, 0.035f, 0.06f),
        CarBodyStyle.VOYAGE to StyleHandlingProfile(1.07f, 1.01f, 13.4f, 0.95f, 0.78f, 0.033f, 0.06f),
        CarBodyStyle.ELBA to StyleHandlingProfile(1.05f, 1.0f, 12.7f, 0.96f, 0.68f, 0.037f, 0.03f),
        CarBodyStyle.KA_BARATINHA to StyleHandlingProfile(1.18f, 1.07f, 14.8f, 1.1f, 0.82f, 0.029f, 0.04f),
        CarBodyStyle.HATCH_BR to StyleHandlingProfile(1.09f, 1.01f, 13.4f, 0.98f, 0.8f, 0.032f, 0.05f),
        CarBodyStyle.SEDAN_BR to StyleHandlingProfile(1.06f, 1.05f, 13.7f, 1.08f, 0.82f, 0.031f, 0.07f),
        CarBodyStyle.GOL_QUADRADO_BR to StyleHandlingProfile(1.09f, 1.02f, 13.5f, 0.96f, 0.74f, 0.033f, 0.05f),
        CarBodyStyle.CORSA_WIND to StyleHandlingProfile(1.11f, 1.05f, 13.8f, 1.1f, 0.82f, 0.032f, 0.04f),
        CarBodyStyle.PALIO_BR to StyleHandlingProfile(1.08f, 1.05f, 13.5f, 1.1f, 0.74f, 0.034f, 0.04f),
        CarBodyStyle.FIESTA_CHORAO to StyleHandlingProfile(1.07f, 1.04f, 13.2f, 1.11f, 0.78f, 0.034f, 0.04f),
        CarBodyStyle.CLIO_BR to StyleHandlingProfile(1.14f, 1.03f, 14.0f, 0.95f, 0.8f, 0.03f, 0.06f),
        CarBodyStyle.PEUGEOT_206 to StyleHandlingProfile(1.15f, 1.01f, 14.1f, 0.76f, 0.84f, 0.03f, 0.06f),
        CarBodyStyle.CELTA_BR to StyleHandlingProfile(1.12f, 1.01f, 13.6f, 0.97f, 0.76f, 0.032f, 0.04f),
        CarBodyStyle.PUNTO_BR to StyleHandlingProfile(1.09f, 1.08f, 14.3f, 1.12f, 0.82f, 0.027f, 0.08f),
        CarBodyStyle.PREMIO_BR to StyleHandlingProfile(1.05f, 1.01f, 13.3f, 0.98f, 0.76f, 0.034f, 0.05f),
        CarBodyStyle.SAVEIRO_PAREDAO to StyleHandlingProfile(1.05f, 0.99f, 12.8f, 0.74f, 0.5f, 0.032f, 0.05f),
        CarBodyStyle.RANGER_POLICE to StyleHandlingProfile(1.03f, 1.02f, 12.4f, 0.94f, 0.35f, 0.036f, 0.06f)
    )

    fun getCarGearCount(car: CarSpec): Int = car.gearCount?.coerceAtLeast(1) ?: (STYLE_DEFAULT_GEARS[car.bodyStyle] ?: 6)

    fun getStyleHandlingProfile(bodyStyle: CarBodyStyle): StyleHandlingProfile =
        STYLE_HANDLING_PROFILE[bodyStyle] ?: STYLE_HANDLING_PROFILE.getValue(CarBodyStyle.GT)

    fun computeGearRedlineBounds(gearCount: Int, dragArea: Float): FloatArray {
        val gears = max(1, gearCount)
        val soloCruiseRatio = (0.835f / max(0.65f, dragArea).pow(0.28f)).coerceIn(0.74f, 0.91f)
        if (gears == 1) return floatArrayOf(soloCruiseRatio * 1.12f)
        val lastShift = soloCruiseRatio * 0.78f
        val topRedline = soloCruiseRatio * 1.11f
        if (gears == 2) return floatArrayOf(lastShift, topRedline)

        val firstFrac = when {
            gears <= 4 -> 0.27f
            gears <= 5 -> 0.23f
            gears <= 6 -> 0.21f
            gears <= 7 -> 0.19f
            gears <= 8 -> 0.175f
            else -> 0.16f
        }
        val firstShift = lastShift * firstFrac
        val bounds = FloatArray(gears)
        for (i in 0 until gears - 1) {
            val t = i.toFloat() / (gears - 2)
            bounds[i] = firstShift + (lastShift - firstShift) * t.pow(1.12f)
        }
        bounds[gears - 1] = topRedline
        return bounds
    }

    fun normalizeSpecForRaceClass(spec: CarSpec, raceCategory: CarCategoryId): CarSpec {
        if (spec.category == raceCategory) return spec
        val (spdMin, spdMax, accMin, accMax) = when (raceCategory) {
            CarCategoryId.D -> intArrayOf(49, 54, 40, 53)
            CarCategoryId.C -> intArrayOf(58, 64, 58, 68)
            CarCategoryId.B -> intArrayOf(75, 82, 77, 86)
            CarCategoryId.A -> intArrayOf(92, 100, 92, 100)
            CarCategoryId.BRAZUKA -> intArrayOf(46, 53, 40, 52)
        }.let { Quad(it[0], it[1], it[2], it[3]) }
        val spdNorm = ((spec.stats.speed - 49f) / 51f).coerceIn(0f, 1f)
        val accNorm = ((spec.stats.acceleration - 39f) / 61f).coerceIn(0f, 1f)
        return spec.copy(
            stats = spec.stats.copy(
                speed = (spdMin + spdNorm * (spdMax - spdMin)).roundToInt(),
                acceleration = (accMin + accNorm * (accMax - accMin)).roundToInt()
            )
        )
    }

    private data class Quad(val a: Int, val b: Int, val c: Int, val d: Int)

    fun computeVehicleMetrics(
        stats: CarStats,
        bodyStyle: CarBodyStyle = CarBodyStyle.GT,
        engineTorqueMult: Float = 1f
    ): PhysicsMetrics {
        val maxSpeedUnits = 34.5f + (stats.speed / 100f) * 82.5f
        val massKg = ((STYLE_BASE_MASS[bodyStyle] ?: 1300f) + stats.armor * 1.4f).roundToInt().toFloat()
        val peakTorqueNm = ((150f + (stats.acceleration / 100f).pow(1.35f) * 650f) *
            (STYLE_TORQUE_BIAS[bodyStyle] ?: 1.1f) * engineTorqueMult).roundToInt().toFloat()
        val powerToWeight = (peakTorqueNm / massKg) * 100f
        val accelUnits = 3.0f + (stats.acceleration / 100f).pow(1.5f) * 12.8f + min(6.5f, powerToWeight * 0.055f)
        val profile = getStyleHandlingProfile(bodyStyle)
        val massNorm = ((massKg - 1100f) / 800f).coerceIn(-0.3f, 1.2f)
        val steerRate = (1.54f + (stats.handling / 100f) * 0.56f - massNorm * 0.1f) * profile.steerMult
        val grip = (5.0f + (stats.handling / 100f) * 4.2f - massNorm * 0.35f) * profile.gripMult
        val yawStiffness = profile.yawStiffness - massNorm * 1.4f
        val maxHp = (90f + (stats.armor / 100f) * 75f).roundToInt().toFloat()
        val dragArea = STYLE_DRAG_AREA[bodyStyle] ?: 1.0f
        val dragFactor = ((accelUnits * 0.56f) / (maxSpeedUnits * maxSpeedUnits)) * dragArea
        val zeroToHundredSec = (12.8f - max(0.5f, accelUnits - 3.2f).pow(0.78f) * 1.12f).coerceIn(1.8f, 12.8f)

        return PhysicsMetrics(
            maxSpeedUnits = maxSpeedUnits,
            accelUnits = accelUnits,
            steerRate = steerRate,
            grip = grip,
            maxHp = maxHp,
            massKg = massKg,
            peakTorqueNm = peakTorqueNm,
            zeroToHundredSec = ((zeroToHundredSec * 10f).roundToInt() / 10f),
            yawStiffness = yawStiffness,
            dragFactor = dragFactor,
            dragArea = dragArea
        )
    }

    fun computeBeetleOverdriveBonusKmh(cleanRunTime: Float): Int {
        if (!cleanRunTime.isFinite() || cleanRunTime <= BEETLE_OD_INITIAL_DELAY_SEC) return 0
        var remaining = cleanRunTime - BEETLE_OD_INITIAL_DELAY_SEC
        var bonus = 0
        while (bonus < BEETLE_OD_MAX_BONUS_KMH) {
            val stepCostSec = 8.5f + bonus * 0.4f
            if (remaining < stepCostSec) break
            remaining -= stepCostSec
            bonus++
        }
        return bonus
    }

    fun isBumblebeeVictoryRun(racer: RacerState, hasBumblebeeRig: Boolean): Boolean =
        hasBumblebeeRig && racer.finished && racer.rank == 1 && !racer.loopFalling &&
            racer.wreckTimer <= 0f && racer.rolloverTimer <= 0f

    private fun torqueCurveMultiplier(rpmNorm: Float, bodyStyle: CarBodyStyle): Float = when (bodyStyle) {
        CarBodyStyle.MUSCLE, CarBodyStyle.PICKUP, CarBodyStyle.SUV, CarBodyStyle.WAGON,
        CarBodyStyle.OFFROAD, CarBodyStyle.RAT, CarBodyStyle.TORO, CarBodyStyle.MUSTANG60,
        CarBodyStyle.CAMARORAT, CarBodyStyle.KOMBI, CarBodyStyle.SAVEIRO_PAREDAO,
        CarBodyStyle.RANGER_POLICE -> 0.88f + sin(min(1f, rpmNorm * 1.1f) * PI.toFloat()) * 0.34f
        CarBodyStyle.HYPER, CarBodyStyle.OPENWHEEL, CarBodyStyle.FUTURE, CarBodyStyle.TRACKCAR,
        CarBodyStyle.WINGCAR, CarBodyStyle.FORDGT, CarBodyStyle.AGERAR ->
            0.72f + rpmNorm.coerceAtLeast(0f).pow(0.7f) * 0.44f
        else -> 0.78f + sin(rpmNorm * PI.toFloat() * 0.92f) * 0.36f
    }

    fun triggerBump(racer: RacerState, lateralSign: Float, strength: Float = 0.7f) {
        if (racer.rolloverTimer > 0f || racer.wreckTimer > 0f) return
        val clamped = strength.coerceIn(0.25f, 1.5f)
        racer.hopVel = max(racer.hopVel, 1.7f + clamped * 2.1f)
        val s = if (lateralSign == 0f) 1f else sign(lateralSign)
        racer.bumpRollVel += s * (2.6f + clamped * 3.6f)
    }

    fun triggerPitch(racer: RacerState, pitchSign: Float, strength: Float = 0.85f) {
        if (racer.rolloverTimer > 0f || racer.wreckTimer > 0f) return
        val dir = if (pitchSign == 0f) 1f else sign(pitchSign)
        val clamped = strength.coerceIn(0.25f, 1.6f)
        racer.bumpPitchVel += dir * (2.4f + clamped * 2.6f)
        racer.bumpPitchX = (racer.bumpPitchX + dir * clamped * 0.045f).coerceIn(-0.24f, 0.28f)
    }

    fun triggerRollover(racer: RacerState, rollSign: Float, impactSpeed: Float): Boolean {
        if (racer.rolloverTimer > 0f || racer.wreckTimer > 0f) return false
        val dir = if (rollSign == 0f) (if (Random.nextFloat() < 0.5f) -1f else 1f) else sign(rollSign)
        val intensity = (impactSpeed / 32f).coerceIn(0.7f, 1.5f)
        racer.rolloverTimer = 1.25f + intensity * 0.25f
        racer.rolloverSpinZ = dir * (8.4f + intensity * 3.0f)
        racer.rolloverSpinX = 2.8f + intensity * 1.9f
        racer.verticalVel = 7.2f + intensity * 2.6f
        racer.airHeight = max(0.15f, racer.airHeight)
        racer.hopY = 0f
        racer.hopVel = 0f
        racer.bumpTiltZ = 0f
        racer.bumpRollVel = 0f
        racer.bumpPitchX = 0f
        racer.bumpPitchVel = 0f
        racer.drifting = false
        racer.boostTimer = 0f
        racer.cleanRunTime = 0f
        return true
    }

    fun applyWeaponImpactToRacer(
        racer: RacerState,
        kind: PowerUpType,
        pushDirX: Float? = null,
        pushDirZ: Float? = null,
        pushStrength: Float = 30f,
        lateralSign: Float? = null
    ) {
        if (racer.wreckTimer > 0f) return
        racer.cleanRunTime = 0f
        val latSign = if (lateralSign != null && lateralSign != 0f) sign(lateralSign) else (if (Random.nextFloat() < 0.5f) -1f else 1f)
        val rx = cos(racer.heading)
        val rz = -sin(racer.heading)

        when (kind) {
            PowerUpType.MINE -> {
                racer.vx *= 0.25f; racer.vz *= 0.25f
                racer.vx += rx * latSign * 11.5f; racer.vz += rz * latSign * 11.5f
                racer.angularVel += latSign * 1.65f
                racer.hitStunTimer = max(racer.hitStunTimer, 1.25f)
                triggerBump(racer, latSign, 1.48f)
                triggerPitch(racer, -1f, 1.5f)
            }
            PowerUpType.SNOWBALL -> {
                racer.vx *= 0.34f; racer.vz *= 0.34f
                racer.vx += rx * latSign * 8.2f; racer.vz += rz * latSign * 8.2f
                racer.angularVel += latSign * 1.18f
                racer.hitStunTimer = max(racer.hitStunTimer, 1.05f)
                triggerBump(racer, latSign, 1.34f)
                triggerPitch(racer, 1f, 1.2f)
            }
            PowerUpType.SHUNT -> {
                racer.vx *= 0.28f; racer.vz *= 0.28f
                racer.vx += rx * latSign * 8.8f; racer.vz += rz * latSign * 8.8f
                racer.angularVel += latSign * 1.25f
                racer.hitStunTimer = max(racer.hitStunTimer, 1.05f)
                triggerBump(racer, latSign, 1.42f)
                triggerPitch(racer, 1f, 1.4f)
            }
            PowerUpType.BOLT -> {
                val scale = 2f / 3f
                val retain = 1f - (1f - 0.74f) * scale
                racer.vx *= retain; racer.vz *= retain
                racer.vx += rx * latSign * (6.4f * scale); racer.vz += rz * latSign * (6.4f * scale)
                racer.angularVel += latSign * (0.72f * scale)
                racer.hitStunTimer = max(racer.hitStunTimer, 0.45f * scale)
                triggerBump(racer, latSign, 0.82f * scale)
                triggerPitch(racer, 1f, 0.65f * scale)
            }
            else -> {
                racer.vx *= 0.5f; racer.vz *= 0.5f
                val dx = pushDirX ?: (rx * latSign)
                val dz = pushDirZ ?: (rz * latSign)
                racer.vx += dx * pushStrength; racer.vz += dz * pushStrength
                racer.angularVel += latSign * 1.05f
                racer.hitStunTimer = max(racer.hitStunTimer, 0.85f)
                triggerBump(racer, latSign, 1.38f)
                triggerPitch(racer, 1f, 0.95f)
            }
        }
        racer.speed = hypot(racer.vx, racer.vz)
    }

    fun applyDamageToRacer(target: RacerState, rawDamage: Float): DamageApplyResult {
        target.cleanRunTime = 0f
        if (target.wreckTimer > 0f) return DamageApplyResult(false, false, 0)
        if (target.shieldTimer > 0f) {
            target.shieldTimer = 0f
            target.hitFlashTimer = 0.12f
            return DamageApplyResult(true, false, 0)
        }
        val mitigation = 1f - (target.carSpec.stats.armor / 100f) * 0.25f
        val dmg = (rawDamage * mitigation).roundToInt()
        target.hp = max(0f, target.hp - dmg)
        target.hitFlashTimer = 0.14f
        if (target.hp == 0f) {
            target.wreckTimer = 1.85f
            target.boostTimer = 0f
            target.verticalVel = 9.2f
            target.airHeight = 0.25f
            target.rolloverSpinZ = (if (Random.nextFloat() < 0.5f) -1f else 1f) * 11f
            target.rolloverSpinX = 5.5f
            return DamageApplyResult(false, true, dmg)
        }
        return DamageApplyResult(false, false, dmg)
    }

    fun computeEffectiveCornerGrip(
        metrics: PhysicsMetrics,
        profile: StyleHandlingProfile,
        forwardSpeed: Float,
        steerInput: Float,
        drifting: Boolean,
        surfaceGripMult: Float = 1.0f
    ): Float {
        val absSpeed = abs(forwardSpeed)
        val highSpeedFactor = ((absSpeed - 18f) / 74f).coerceIn(0f, 1.15f)
        val aeroMitigation = profile.highSpeedDownforce * 0.36f
        val speedGripMult = max(0.45f, 1f - highSpeedFactor * (0.42f - aeroMitigation))
        val loadOversteer = if (abs(steerInput) > 0.32f && absSpeed > 24f) {
            min(1.0f, profile.rearSlipBias + (1f - profile.rearSlipBias) * 0.32f)
        } else 1.0f
        val driftGripMult = if (drifting) 0.6f * min(1f, profile.rearSlipBias + 0.08f) else 1.0f
        return metrics.grip * speedGripMult * loadOversteer * driftGripMult * surfaceGripMult
    }

    fun sampleTrackAtArcDistance(
        track: BuiltTrack,
        arcDistance: Float,
        hintIndex: Int = 0
    ): InterpolatedTrackPose {
        val samples = track.samples
        val n = samples.size
        val totalLen = max(1f, track.totalLength)
        val clampedArc = if (track.isPointToPoint) arcDistance.coerceIn(0f, totalLen)
        else ((arcDistance % totalLen) + totalLen) % totalLen

        var idx = ((hintIndex % n) + n) % n
        if (idx >= n - 1 || samples[idx].arcLength > clampedArc) {
            var lo = 0
            var hi = n - 1
            while (lo < hi) {
                val mid = (lo + hi + 1) ushr 1
                if (samples[mid].arcLength <= clampedArc) lo = mid else hi = mid - 1
            }
            idx = lo
        } else {
            while (idx + 1 < n && samples[idx + 1].arcLength <= clampedArc) idx++
        }

        val nextIdx = if (track.isPointToPoint) min(n - 1, idx + 1) else (idx + 1) % n
        val sa = samples[idx]
        val sb = samples[nextIdx]
        val segArc = when {
            nextIdx == idx -> 1f
            nextIdx == 0 && !track.isPointToPoint -> max(0.01f, totalLen - sa.arcLength)
            else -> max(0.01f, sb.arcLength - sa.arcLength)
        }
        val alpha = if (nextIdx == idx) 0f else ((clampedArc - sa.arcLength) / segArc).coerceIn(0f, 1f)
        val inLoop = sa.inLoop || sb.inLoop
        val txRaw = sa.tx + (sb.tx - sa.tx) * alpha
        val tyRaw = sa.ty + (sb.ty - sa.ty) * alpha
        val tzRaw = sa.tz + (sb.tz - sa.tz) * alpha

        val tx: Float; val ty: Float; val tz: Float
        var ux = 0f; var uy = 1f; var uz = 0f
        val rx: Float; var ry = 0f; val rz: Float

        if (inLoop) {
            val t3Len = sqrt(txRaw * txRaw + tyRaw * tyRaw + tzRaw * tzRaw).let { if (it > 1e-4f) it else 1f }
            tx = txRaw / t3Len; ty = tyRaw / t3Len; tz = tzRaw / t3Len
            val uxRaw = sa.ux + (sb.ux - sa.ux) * alpha
            val uyRaw = sa.uy + (sb.uy - sa.uy) * alpha
            val uzRaw = sa.uz + (sb.uz - sa.uz) * alpha
            val uLen = sqrt(uxRaw * uxRaw + uyRaw * uyRaw + uzRaw * uzRaw).let { if (it > 1e-4f) it else 1f }
            ux = uxRaw / uLen; uy = uyRaw / uLen; uz = uzRaw / uLen
            val rxRaw = uy * tz - uz * ty
            val ryRaw = uz * tx - ux * tz
            val rzRaw = ux * ty - uy * tx
            val rLen = sqrt(rxRaw * rxRaw + ryRaw * ryRaw + rzRaw * rzRaw).let { if (it > 1e-4f) it else 1f }
            rx = rxRaw / rLen; ry = ryRaw / rLen; rz = rzRaw / rLen
        } else {
            val tPlanar = hypot(txRaw, tzRaw).let { if (it > 1e-4f) it else 1f }
            tx = txRaw / tPlanar; ty = tyRaw; tz = tzRaw / tPlanar
            rx = tz; rz = -tx
        }

        return InterpolatedTrackPose(
            index = idx,
            progress = clampedArc / totalLen,
            x = sa.x + (sb.x - sa.x) * alpha,
            y = sa.y + (sb.y - sa.y) * alpha,
            z = sa.z + (sb.z - sa.z) * alpha,
            tx = tx, ty = ty, tz = tz,
            rx = rx, ry = ry, rz = rz,
            ux = ux, uy = uy, uz = uz,
            inLoop = inLoop
        )
    }

    fun stepRacerPhysics(
        racer: RacerState,
        input: DriverInput,
        track: BuiltTrack,
        dt: Float,
        totalLaps: Int,
        raceTime: Float,
        env: EnvironmentForces = EnvironmentForces()
    ): StepPhysicsResult {
        val profile = getStyleHandlingProfile(racer.carSpec.bodyStyle)
        val metrics = computeVehicleMetrics(racer.carSpec.stats, racer.carSpec.bodyStyle, racer.carSpec.engineTorqueMult)
        racer.massKg = metrics.massKg

        var wallImpact = 0f
        var pillarImpact = 0f
        var obstacleImpact = 0f
        var obstacleKind: RoadsideObstacleKind? = null
        var rolloverTriggered = false
        var rolloverBounce = false

        if (racer.boostTimer > 0f) racer.boostTimer = max(0f, racer.boostTimer - dt)
        if (racer.shieldTimer > 0f) racer.shieldTimer = max(0f, racer.shieldTimer - dt)
        if (racer.hitFlashTimer > 0f) racer.hitFlashTimer = max(0f, racer.hitFlashTimer - dt)
        if (racer.hitStunTimer > 0f) {
            racer.hitStunTimer = max(0f, racer.hitStunTimer - dt)
            racer.cleanRunTime = 0f
        }
        if (racer.bumpCooldown > 0f) racer.bumpCooldown = max(0f, racer.bumpCooldown - dt)

        if (racer.hopY > 0f || racer.hopVel != 0f) {
            racer.hopVel -= 28f * dt
            racer.hopY += racer.hopVel * dt
            if (racer.hopY <= 0f) {
                racer.hopY = 0f
                racer.hopVel = if (racer.hopVel < -1.8f) -racer.hopVel * 0.24f else 0f
            }
        }
        if (abs(racer.bumpTiltZ) > 0.001f || abs(racer.bumpRollVel) > 0.001f) {
            val springAcc = -95f * racer.bumpTiltZ - 12f * racer.bumpRollVel
            racer.bumpRollVel += springAcc * dt
            racer.bumpTiltZ = (racer.bumpTiltZ + racer.bumpRollVel * dt).coerceIn(-0.22f, 0.22f)
        } else {
            racer.bumpTiltZ = 0f; racer.bumpRollVel = 0f
        }
        if (abs(racer.bumpPitchX) > 0.001f || abs(racer.bumpPitchVel) > 0.001f) {
            val pitchAcc = -72f * racer.bumpPitchX - 10.5f * racer.bumpPitchVel
            racer.bumpPitchVel += pitchAcc * dt
            racer.bumpPitchX = (racer.bumpPitchX + racer.bumpPitchVel * dt).coerceIn(-0.24f, 0.28f)
        } else {
            racer.bumpPitchX = 0f; racer.bumpPitchVel = 0f
        }

        // Wrecked state
        if (racer.wreckTimer > 0f) {
            racer.cleanRunTime = 0f
            if (racer.isPolice && racer.hp <= 0f) {
                if (racer.wreckTimer > 0.02f) {
                    racer.wreckTimer = max(0.01f, racer.wreckTimer - dt)
                    val damp = exp(-3.6f * dt)
                    racer.vx *= damp; racer.vz *= damp
                    racer.x += racer.vx * dt; racer.z += racer.vz * dt
                    val pw = TrackMath.projectPointToTrack(track, racer.x, racer.z, racer.trackIndex)
                    racer.y = pw.nearestY; racer.trackIndex = pw.index; racer.slopeGrade = pw.ty
                    racer.speed = hypot(racer.vx, racer.vz)
                    racer.rpmRatio = max(0.15f, racer.rpmRatio - dt * 1.8f)
                    racer.verticalVel -= 24f * dt
                    racer.airHeight += racer.verticalVel * dt
                    if (racer.airHeight < 0f) {
                        racer.airHeight = 0f
                        if (racer.verticalVel < -3.5f) {
                            racer.verticalVel = -racer.verticalVel * 0.42f
                            rolloverBounce = true
                        } else racer.verticalVel = 0f
                    }
                    racer.rolloverAngleZ += racer.rolloverSpinZ * dt
                    racer.rolloverAngleX += racer.rolloverSpinX * dt
                } else {
                    racer.wreckTimer = 0.01f; racer.vx = 0f; racer.vz = 0f; racer.speed = 0f; racer.rpmRatio = 0.15f
                }
                return StepPhysicsResult(surfaceType = racer.surfaceType, rolloverBounce = rolloverBounce)
            }

            racer.wreckTimer = max(0f, racer.wreckTimer - dt)
            val damp = exp(-3.6f * dt)
            racer.vx *= damp; racer.vz *= damp
            racer.x += racer.vx * dt; racer.z += racer.vz * dt
            val pw = TrackMath.projectPointToTrack(track, racer.x, racer.z, racer.trackIndex, racer.y)
            racer.inLoop = false
            racer.y = pw.nearestY; racer.trackIndex = pw.index; racer.slopeGrade = pw.ty
            racer.speed = hypot(racer.vx, racer.vz)
            racer.rpmRatio = max(0.15f, racer.rpmRatio - dt * 1.8f)
            racer.longitudinalG *= exp(-8f * dt); racer.lateralG *= exp(-8f * dt)
            racer.verticalVel -= 24f * dt
            racer.airHeight += racer.verticalVel * dt
            if (racer.airHeight < 0f) {
                racer.airHeight = 0f
                if (racer.verticalVel < -3.5f) {
                    racer.verticalVel = -racer.verticalVel * 0.42f
                    rolloverBounce = true
                } else racer.verticalVel = 0f
            }
            racer.rolloverAngleZ += racer.rolloverSpinZ * dt
            racer.rolloverAngleX += racer.rolloverSpinX * dt

            if (racer.wreckTimer == 0f) {
                val sample = track.samples[racer.trackIndex]
                racer.x = sample.x; racer.y = sample.y; racer.z = sample.z
                racer.heading = atan2(sample.tx, sample.tz)
                racer.vx = sample.tx * 28f; racer.vz = sample.tz * 28f
                racer.angularVel = 0f
                racer.rolloverTimer = 0f; racer.rolloverAngleZ = 0f; racer.rolloverAngleX = 0f
                racer.rolloverSpinZ = 0f; racer.rolloverSpinX = 0f
                racer.airHeight = 0f; racer.verticalVel = 0f
                racer.hopY = 0f; racer.hopVel = 0f
                racer.bumpTiltZ = 0f; racer.bumpRollVel = 0f; racer.bumpPitchX = 0f; racer.bumpPitchVel = 0f
                racer.hp = racer.maxHp
                racer.hitStunTimer = 0f
                racer.shieldTimer = 2.2f
            }
            return StepPhysicsResult(surfaceType = racer.surfaceType, rolloverBounce = rolloverBounce)
        }

        // Active rollover recovery
        if (racer.rolloverTimer > 0f) {
            racer.rolloverTimer = max(0f, racer.rolloverTimer - dt)
            racer.inDraft = false; racer.drifting = false
            val damp = exp(-1.15f * dt)
            racer.vx *= damp; racer.vz *= damp
            racer.x += racer.vx * dt; racer.z += racer.vz * dt
            racer.verticalVel -= 24f * dt
            racer.airHeight += racer.verticalVel * dt
            if (racer.airHeight <= 0f) {
                racer.airHeight = 0f
                if (racer.verticalVel < -3.0f && racer.rolloverTimer > 0.25f) {
                    racer.verticalVel = -racer.verticalVel * 0.45f
                    rolloverBounce = true
                } else racer.verticalVel = 0f
            }
            racer.rolloverAngleZ += racer.rolloverSpinZ * dt
            racer.rolloverAngleX += racer.rolloverSpinX * dt

            val projRoll = TrackMath.projectPointToTrack(track, racer.x, racer.z, racer.trackIndex, racer.y)
            racer.inLoop = false
            racer.y = projRoll.nearestY; racer.slopeGrade = projRoll.ty
            val barrierLimit = track.roadWidth * 0.5f + 3.25f
            if (abs(projRoll.lateralOffset) > barrierLimit) {
                val sign = sign(projRoll.lateralOffset)
                val excess = abs(projRoll.lateralOffset) - barrierLimit
                racer.x -= projRoll.rx * sign * excess
                racer.z -= projRoll.rz * sign * excess
                val vAlong = racer.vx * projRoll.tx + racer.vz * projRoll.tz
                racer.vx = projRoll.tx * vAlong * 0.92f - projRoll.rx * sign * 3.5f
                racer.vz = projRoll.tz * vAlong * 0.92f - projRoll.rz * sign * 3.5f
            }
            racer.trackIndex = projRoll.index
            racer.progress = projRoll.progress
            racer.speed = hypot(racer.vx, racer.vz)
            racer.rpmRatio = max(0.2f, racer.rpmRatio - dt * 1.4f)

            if (racer.rolloverTimer == 0f) {
                racer.rolloverAngleZ = 0f; racer.rolloverAngleX = 0f
                racer.rolloverSpinZ = 0f; racer.rolloverSpinX = 0f
                racer.airHeight = 0f; racer.verticalVel = 0f
                racer.heading = atan2(projRoll.tx, projRoll.tz)
                val recoverSpd = min(racer.speed * 0.85f, metrics.maxSpeedUnits * 0.52f).coerceAtLeast(20f)
                racer.vx = projRoll.tx * recoverSpd
                racer.vz = projRoll.tz * recoverSpd
                racer.angularVel = 0f
                racer.shieldTimer = max(racer.shieldTimer, 1.0f)
            }
            return StepPhysicsResult(surfaceType = racer.surfaceType, rolloverBounce = rolloverBounce)
        }

        // Stationary parked police
        if (racer.isPolice && racer.policeBehavior == PoliceBehavior.PARKED && racer.hitFlashTimer <= 0f && racer.speed < 2.2f) {
            racer.vx = 0f; racer.vz = 0f; racer.speed = 0f; racer.rpmRatio = 0.18f
            return StepPhysicsResult(surfaceType = SurfaceType.SHOULDER)
        }

        val boostActive = racer.boostTimer > 0f
        racer.inDraft = env.inDraft

        // Free-fall from upside-down 360° loop ceiling + auto respawn
        if (racer.loopFalling && track.loopZones.isNotEmpty()) {
            racer.inLoop = false; racer.drifting = false
            racer.loopFallTimer += dt
            val damp = exp(-0.55f * dt)
            racer.vx *= damp; racer.vz *= damp
            racer.x += racer.vx * dt; racer.z += racer.vz * dt
            racer.verticalVel -= 26f * dt
            racer.y += racer.verticalVel * dt
            racer.rolloverAngleZ += racer.rolloverSpinZ * dt
            racer.rolloverAngleX += racer.rolloverSpinX * dt
            racer.speed = sqrt(racer.vx * racer.vx + racer.vz * racer.vz + racer.verticalVel * racer.verticalVel)
            racer.rpmRatio = max(0.18f, racer.rpmRatio - dt * 1.4f)

            val baseGroundY = racer.loopFallBaseY
            if (racer.loopFallTimer >= 0.92f || racer.y <= baseGroundY + 5.5f) {
                val fallDist = racer.loopFallStartDist
                val fallProg = fallDist / max(1f, track.totalLength)
                val lz = track.loopZones.firstOrNull { fallProg >= it.start - 0.05f && fallProg <= it.end + 0.05f }
                    ?: track.loopZones[0]
                val loopStartDist = lz.start * track.totalLength
                val loopEndDist = lz.end * track.totalLength
                val loopSpan = max(20f, loopEndDist - loopStartDist)
                val targetRespawnDist = max(
                    loopStartDist + loopSpan * 0.22f,
                    min(loopStartDist + loopSpan * 0.38f, fallDist - loopSpan * 0.14f)
                )
                val respawnPose = sampleTrackAtArcDistance(track, targetRespawnDist, racer.trackIndex)
                val launchSpd = max(58f, metrics.maxSpeedUnits * 1.14f)
                racer.loopFalling = false; racer.loopFallTimer = 0f
                racer.inLoop = true; racer.loopDist = targetRespawnDist
                racer.loopLat = 0f; racer.loopLatSpeed = 0f; racer.loopAlongSpeed = launchSpd
                racer.boostTimer = max(racer.boostTimer, 2.35f)
                racer.shieldTimer = max(racer.shieldTimer, 2.0f)
                racer.hitStunTimer = 0f; racer.rolloverTimer = 0f
                racer.rolloverAngleZ = 0f; racer.rolloverAngleX = 0f
                racer.rolloverSpinZ = 0f; racer.rolloverSpinX = 0f
                racer.airHeight = 0f; racer.verticalVel = 0f
                racer.x = respawnPose.x; racer.y = respawnPose.y; racer.z = respawnPose.z
                racer.slopeGrade = respawnPose.ty
                racer.heading = atan2(respawnPose.tx, respawnPose.tz)
                racer.vx = respawnPose.tx * launchSpd; racer.vz = respawnPose.tz * launchSpd
                racer.speed = launchSpd
                racer.trackIndex = respawnPose.index; racer.progress = respawnPose.progress
                return StepPhysicsResult(surfaceType = SurfaceType.ASPHALT, loopRespawned = true)
            }
            return StepPhysicsResult(surfaceType = SurfaceType.ASPHALT)
        }

        // 360° Vertical Loop Kinematics
        if (track.loopZones.isNotEmpty()) {
            val preLoopProj = TrackMath.projectPointToTrack(track, racer.x, racer.z, racer.trackIndex, racer.y)
            if (racer.inLoop || preLoopProj.inLoop) {
                if (!racer.inLoop) {
                    racer.inLoop = true
                    racer.loopDist = preLoopProj.distanceAlong
                    racer.loopLat = preLoopProj.lateralOffset
                    val entryAlong = racer.vx * preLoopProj.tx + racer.vz * preLoopProj.tz
                    val entryLat = racer.vx * preLoopProj.rx + racer.vz * preLoopProj.rz
                    racer.loopAlongSpeed = max(8f, entryAlong)
                    racer.loopLatSpeed = entryLat
                    racer.drifting = false; racer.driftTime = 0f
                    racer.airHeight = 0f; racer.verticalVel = 0f
                }

                val gearCount = getCarGearCount(racer.carSpec)
                val redlineBounds = computeGearRedlineBounds(gearCount, metrics.dragArea)
                racer.gear = racer.gear.coerceIn(1, gearCount)
                var vAlong = if (racer.loopAlongSpeed > 0f) racer.loopAlongSpeed else max(26f, racer.speed)
                val absRatio = abs(vAlong) / metrics.maxSpeedUnits
                fun gearRpmAtSpeed(gearIdx: Int, speedRatio: Float): Float {
                    val vRed = redlineBounds[(gearIdx - 1).coerceIn(0, gearCount - 1)]
                    val idleBase = if (gearIdx == 1) 0.2f + input.throttle * 0.16f else 0.14f
                    if (speedRatio <= 0.008f) return 0.2f + input.throttle * 0.24f
                    val mechRpm = (speedRatio / max(0.08f, vRed)) * REDLINE_START_RPM
                    return min(1.0f, max(idleBase, mechRpm))
                }
                var shiftedUp = false
                while (racer.gear < gearCount && vAlong > 1f && gearRpmAtSpeed(racer.gear, absRatio) >= REDLINE_START_RPM) {
                    racer.gear++
                    shiftedUp = true
                }
                while (racer.gear > 1 && !shiftedUp && absRatio < redlineBounds[racer.gear - 2] * 0.78f) {
                    racer.gear--
                }
                val targetRpm = (gearRpmAtSpeed(racer.gear, absRatio) + if (boostActive) 0.06f else 0f).coerceIn(0.18f, 1.0f)
                racer.rpmRatio = if (shiftedUp) targetRpm else racer.rpmRatio + (targetRpm - racer.rpmRatio) * min(1f, 16f * dt)

                val curPoseSlope = sampleTrackAtArcDistance(track, racer.loopDist, racer.trackIndex)
                val isStunnedLoop = racer.hitStunTimer > 0f
                val drivePush = (if (input.throttle > 0f) {
                    input.throttle * metrics.accelUnits * (if (boostActive) 2.15f else if (isStunnedLoop) 0.42f else 1.05f)
                } else 0f) + if (boostActive) metrics.accelUnits * 1.1f else 0f
                val loopDrag = metrics.dragFactor * vAlong * abs(vAlong) * (if (boostActive) 0.3f else 0.72f)
                val climbGravity = curPoseSlope.ty * 13.5f
                val prevVAlong = vAlong
                vAlong += (drivePush - loopDrag - climbGravity) * dt
                if (input.brake > 0f) vAlong -= input.brake * 34f * dt
                val minLoopSpd = if (boostActive) 46f else 0f
                val maxLoopSpd = metrics.maxSpeedUnits * (if (boostActive) 1.26f else 1.08f)
                vAlong = vAlong.coerceIn(minLoopSpd, maxLoopSpd)
                racer.loopAlongSpeed = vAlong

                val targetSteerAngle = input.steer * 0.44f
                racer.steerAngle += (targetSteerAngle - racer.steerAngle) * min(1f, 10f * dt)
                val targetLatVel = (racer.steerAngle / 0.44f) * 19f
                var vLat = racer.loopLatSpeed
                vLat += (targetLatVel - vLat) * min(1f, 11f * dt)
                var lat = racer.loopLat + vLat * dt

                val halfRoad = track.roadWidth * 0.5f
                val barrierLimit = halfRoad + 3.45f
                if (abs(lat) > barrierLimit) {
                    val sgn = sign(lat)
                    lat = sgn * barrierLimit
                    if (vLat * sgn > 0f) {
                        wallImpact = abs(vLat)
                        vLat = -sgn * min(7.5f, abs(vLat) * 0.36f + 1.2f)
                    }
                }
                racer.loopLatSpeed = vLat
                racer.loopLat = lat

                val absLat = abs(lat)
                when {
                    absLat <= halfRoad -> { racer.surfaceType = SurfaceType.ASPHALT; racer.onCurb = false }
                    absLat <= halfRoad + 1.5f -> { racer.surfaceType = SurfaceType.CURB; racer.onCurb = true }
                    else -> { racer.surfaceType = SurfaceType.SHOULDER; racer.onCurb = false }
                }

                val nextDist = racer.loopDist + vAlong * dt
                racer.loopDist = if (track.isPointToPoint) nextDist.coerceIn(0f, track.totalLength)
                else ((nextDist % track.totalLength) + track.totalLength) % track.totalLength
                val pose = sampleTrackAtArcDistance(track, racer.loopDist, racer.trackIndex)

                racer.x = pose.x + pose.rx * lat
                racer.y = pose.y + pose.ry * lat
                racer.z = pose.z + pose.rz * lat
                racer.slopeGrade = pose.ty
                racer.heading = atan2(pose.tx, pose.tz)
                racer.angularVel = 0f
                racer.vx = pose.tx * vAlong + pose.rx * vLat
                racer.vz = pose.tz * vAlong + pose.rz * vLat
                racer.speed = hypot(vAlong, vLat)
                racer.longitudinalG = ((vAlong - prevVAlong) / (dt * 28f)).coerceIn(-1.6f, 1.6f)
                racer.lateralG = (vLat / 24f).coerceIn(-1.4f, 1.4f)

                val prevProg = racer.progress
                racer.trackIndex = pose.index
                racer.progress = pose.progress
                if (track.isPointToPoint) {
                    racer.lap = 1
                    racer.totalDistance = racer.progress * track.totalLength
                } else {
                    val dProg = racer.progress - prevProg
                    if (dProg < -0.55f) {
                        racer.lap++
                        if (racer.lap > totalLaps && !racer.finished) {
                            racer.finished = true
                            racer.finishTime = max(0.01f, raceTime)
                            racer.lap = totalLaps
                        }
                    } else if (dProg > 0.55f) {
                        racer.lap = max(0, racer.lap - 1)
                    }
                    racer.totalDistance = (racer.lap - 1 + racer.progress) * track.totalLength
                }

                if (!pose.inLoop) {
                    racer.inLoop = false
                    val planarLen = hypot(pose.tx, pose.tz).let { if (it > 1e-4f) it else 1f }
                    val ptx = pose.tx / planarLen; val ptz = pose.tz / planarLen
                    racer.heading = atan2(ptx, ptz)
                    racer.vx = ptx * vAlong + pose.rx * vLat
                    racer.vz = ptz * vAlong + pose.rz * vLat
                    racer.speed = hypot(racer.vx, racer.vz)
                } else if (!boostActive && ((pose.uy < -0.18f && vAlong < 27.5f) || (pose.uy < 0.35f && pose.ty > 0.4f && vAlong < 12f))) {
                    val baseIdx = ((track.loopZones.firstOrNull()?.start ?: 0.7f) * track.samples.size).toInt().coerceAtLeast(0)
                    val baseSample = track.samples.getOrNull(baseIdx)
                    racer.inLoop = false
                    racer.loopFalling = true
                    racer.loopFallTimer = 0f
                    racer.loopFallBaseY = baseSample?.y ?: 1.5f
                    racer.loopFallStartDist = racer.loopDist
                    racer.vx = pose.tx * vAlong + pose.rx * vLat
                    racer.vz = pose.tz * vAlong + pose.rz * vLat
                    racer.verticalVel = pose.ty * vAlong - 4.0f
                    racer.rolloverAngleZ = if (pose.uy < 0f) PI.toFloat() else 0f
                    racer.rolloverAngleX = -asin(pose.ty.coerceIn(-1f, 1f))
                    racer.rolloverSpinZ = (if (lat >= 0f) 1f else -1f) * 3.1f
                    racer.rolloverSpinX = 1.6f
                    return StepPhysicsResult(
                        wallImpact = wallImpact,
                        onCurb = racer.onCurb,
                        surfaceType = racer.surfaceType,
                        slipSpeed = abs(vLat) * 0.25f,
                        loopFell = true
                    )
                }
                return StepPhysicsResult(
                    wallImpact = wallImpact,
                    onCurb = racer.onCurb,
                    surfaceType = racer.surfaceType,
                    slipSpeed = abs(vLat) * 0.25f
                )
            }
        }

        // Standard Road Surface Kinematics
        val fx = sin(racer.heading); val fz = cos(racer.heading)
        val rx = cos(racer.heading); val rz = -sin(racer.heading)

        val prevForwardSpeed = racer.vx * fx + racer.vz * fz
        var forwardSpeed = prevForwardSpeed
        var lateralSpeed = racer.vx * rx + racer.vz * rz

        val canDrift = abs(forwardSpeed) > 16f && abs(input.steer) > 0.14f
        if (input.drift && canDrift) {
            if (!racer.drifting) {
                racer.drifting = true
                racer.driftDir = sign(input.steer)
                racer.driftTime = 0f
            }
            racer.driftTime += dt
        } else {
            racer.drifting = false
            racer.driftTime = 0f
        }

        val gearCount = getCarGearCount(racer.carSpec)
        val redlineBounds = computeGearRedlineBounds(gearCount, metrics.dragArea)
        racer.gear = racer.gear.coerceIn(1, gearCount)
        val absRatio = abs(forwardSpeed) / metrics.maxSpeedUnits
        fun gearRpm(gearIdx: Int, speedRatio: Float): Float {
            val vRed = redlineBounds[(gearIdx - 1).coerceIn(0, gearCount - 1)]
            val idleBase = if (gearIdx == 1) 0.2f + input.throttle * 0.16f else 0.14f
            if (speedRatio <= 0.008f) return 0.2f + input.throttle * 0.24f
            val mechRpm = (speedRatio / max(0.08f, vRed)) * REDLINE_START_RPM
            return min(1.0f, max(idleBase, mechRpm))
        }
        var shiftedUp = false
        while (racer.gear < gearCount && forwardSpeed > 1f && gearRpm(racer.gear, absRatio) >= REDLINE_START_RPM) {
            racer.gear++
            shiftedUp = true
        }
        while (racer.gear > 1 && !shiftedUp && absRatio < redlineBounds[racer.gear - 2] * 0.78f) {
            racer.gear--
        }
        val currentGearRpm = gearRpm(racer.gear, absRatio)
        val boostOverrev = if (boostActive && racer.gear == gearCount) 0.06f else 0f
        val targetRpm = (currentGearRpm + boostOverrev).coerceIn(0.18f, 1.0f)
        if (shiftedUp) {
            racer.rpmRatio = targetRpm
        } else {
            val rpmRate = if (targetRpm < racer.rpmRatio) 20f else 15f
            racer.rpmRatio += (targetRpm - racer.rpmRatio) * min(1f, rpmRate * dt)
        }

        val surfaceRollMult = when (racer.surfaceType) {
            SurfaceType.SHOULDER -> 1.0f + 0.95f * profile.shoulderPenalty
            SurfaceType.CURB -> 1.08f + 0.06f * profile.shoulderPenalty
            SurfaceType.ASPHALT -> 1.0f
        }
        val baseSurfaceGrip = when (racer.surfaceType) {
            SurfaceType.SHOULDER -> max(0.5f, 0.86f - 0.24f * profile.shoulderPenalty)
            SurfaceType.CURB -> 0.95f
            SurfaceType.ASPHALT -> 1.0f
        }
        val isStunned = racer.hitStunTimer > 0f
        val isBeetle = racer.carSpec.bodyStyle == CarBodyStyle.BEETLE
        if (isBeetle) {
            val pushingClean = !isStunned && racer.wreckTimer <= 0f && racer.rolloverTimer <= 0f &&
                !racer.drifting && racer.surfaceType == SurfaceType.ASPHALT &&
                input.throttle >= 0.85f && input.brake < 0.05f && forwardSpeed >= 52f && absRatio >= 0.68f
            if (pushingClean) {
                racer.cleanRunTime = min(720f, racer.cleanRunTime + dt)
            } else if (input.brake > 0.25f || racer.surfaceType == SurfaceType.SHOULDER || forwardSpeed < 44f) {
                racer.cleanRunTime = max(0f, racer.cleanRunTime - dt * 2.5f)
            } else if (racer.cleanRunTime > 0f) {
                racer.cleanRunTime = max(0f, racer.cleanRunTime - dt * 0.45f)
            }
        }
        val beetleBonusKmh = if (isBeetle) computeBeetleOverdriveBonusKmh(racer.cleanRunTime) else 0
        val beetleBonusUnits = beetleBonusKmh / SPEED_UNITS_TO_KMH
        val effectiveMaxSpeed = metrics.maxSpeedUnits + beetleBonusUnits
        val effectiveAbsRatio = abs(forwardSpeed) / effectiveMaxSpeed
        if (beetleBonusKmh > 0 && racer.gear == gearCount) {
            val odTargetRpm = (0.72f + effectiveAbsRatio * 0.24f).coerceIn(0.58f, 0.97f)
            racer.rpmRatio += (odTargetRpm - racer.rpmRatio) * min(1f, 14f * dt)
        }
        val stunGripMult = if (isStunned) 0.68f else 1.0f
        val surfaceGripMult = baseSurfaceGrip * env.trackGripMult * env.weatherGripMult * stunGripMult

        val gearFrac = if (gearCount <= 1) 0.35f else (racer.gear - 1).toFloat() / (gearCount - 1)
        val gearMult = if (gearCount <= 1) 1.24f - min(0.36f, absRatio * 0.42f) else 1.44f - gearFrac * 0.54f
        val dynoMult = if (boostActive) 1.06f else 0.88f + sin(min(1f, racer.rpmRatio) * PI.toFloat()) * 0.22f
        val beetleTorqueRelief = 1f + min(0.18f, beetleBonusKmh * 0.0025f)
        val driveMult = (if (boostActive) 2.2f else if (isStunned) 0.44f else 1.0f) * beetleTorqueRelief
        val highEndFade = if (boostActive) {
            max(0.1f, 1f - min(1.08f, effectiveAbsRatio / 1.08f).pow(3.4f))
        } else {
            max(0.3f, 1f - min(1.12f, effectiveAbsRatio).pow(2.1f) * 0.58f)
        }

        var longitudinalAccel = 0f
        if (input.throttle > 0f) {
            longitudinalAccel += input.throttle * metrics.accelUnits * gearMult * 0.68f * dynoMult * driveMult * highEndFade
        } else if (boostActive) {
            longitudinalAccel += metrics.accelUnits * 1.35f
        }

        val windAlong = env.windX * fx + env.windZ * fz
        val airSpeed = forwardSpeed - windAlong
        val draftDragMult = if (racer.inDraft) 0.54f else 1.0f
        val boostAeroMult = if (boostActive) 0.44f else 1.0f
        val refCruiseUnits = 60.0f
        val beetleAeroMult = if (beetleBonusUnits > 0f) {
            max(0.36f, (refCruiseUnits / (refCruiseUnits + beetleBonusUnits)).pow(2.02f))
        } else 1.0f
        val aeroDrag = metrics.dragFactor * airSpeed * abs(airSpeed) * draftDragMult * boostAeroMult * beetleAeroMult
        val rollingDrag = forwardSpeed * (0.014f * surfaceRollMult * (if (isStunned) 2.1f else 1.0f))
        val grade = racer.slopeGrade
        val slopeGravity = if (grade > 0f) grade * 7.5f else grade * 11.5f
        val driftScrubMult = if (racer.drifting) 0.22f - (racer.carSpec.stats.handling / 100f) * 0.11f else 1.0f
        val cornerScrub = abs(racer.lateralG) * (1.85f - (racer.carSpec.stats.handling / 100f) * 0.55f) *
            min(1.2f, abs(forwardSpeed) / 36f) * driftScrubMult

        longitudinalAccel -= aeroDrag + rollingDrag + slopeGravity + cornerScrub

        if (input.brake > 0f) {
            if (forwardSpeed > 2f) {
                val brakePower = 56f - min(10f, (metrics.massKg - 1100f) * 0.012f)
                longitudinalAccel -= input.brake * brakePower
            } else {
                forwardSpeed = max(-22f, forwardSpeed - input.brake * 26f * dt)
            }
        }

        val speedRatio = min(1f, abs(forwardSpeed) / 18f)
        val highSpeedStability = 1f - min(0.46f, max(0f, forwardSpeed / 112f) * 0.44f)
        val reverseSign = if (forwardSpeed >= -0.5f) 1f else -1f
        val driftTurnMult = if (racer.drifting) 1.1f else 1.0f

        val targetSteerAngle = input.steer * 0.44f
        val steerLerpRate = if (abs(input.steer) > 0.05f) 8.8f else 12.0f
        racer.steerAngle += (targetSteerAngle - racer.steerAngle) * min(1f, steerLerpRate * dt)
        val steerNorm = (racer.steerAngle / 0.44f).coerceIn(-1f, 1f)
        val progressiveSteer = steerNorm * 0.8f + sign(steerNorm) * steerNorm * steerNorm * 0.2f

        val desiredYawRate = progressiveSteer * metrics.steerRate * driftTurnMult *
            (if (racer.longitudinalG < -0.15f) 1.08f else 1.0f) * highSpeedStability * speedRatio * reverseSign
        racer.angularVel += (desiredYawRate - racer.angularVel) * min(1f, metrics.yawStiffness * 0.78f * dt)
        racer.heading = TrackMath.normalizeAngle(racer.heading + racer.angularVel * dt)

        val preProj = TrackMath.projectPointToTrack(track, racer.x, racer.z, racer.trackIndex, racer.y)
        if (abs(input.steer) < 0.04f && !racer.drifting && abs(lateralSpeed) < 2.2f && forwardSpeed > 22f) {
            val noseDot = sin(racer.heading) * preProj.tx + cos(racer.heading) * preProj.tz
            if (noseDot > 0.65f) {
                val roadYaw = atan2(preProj.tx, preProj.tz)
                val alignErr = TrackMath.normalizeAngle(roadYaw - racer.heading)
                racer.heading = TrackMath.normalizeAngle(racer.heading + alignErr * min(0.25f, 0.55f * dt))
            }
        }

        val nfx = sin(racer.heading); val nfz = cos(racer.heading)
        val nrx = cos(racer.heading); val nrz = -sin(racer.heading)
        if (forwardSpeed > 2f || input.brake == 0f) {
            forwardSpeed = racer.vx * nfx + racer.vz * nfz + longitudinalAccel * dt
            if (input.throttle == 0f && input.brake == 0f && abs(forwardSpeed) < 0.05f) {
                forwardSpeed = 0f
            }
        }
        lateralSpeed = racer.vx * nrx + racer.vz * nrz

        val instLongG = ((forwardSpeed - prevForwardSpeed) / (dt * 28f)).coerceIn(-1.6f, 1.6f)
        racer.longitudinalG += (instLongG - racer.longitudinalG) * min(1f, 10f * dt)

        val activeGrip = computeEffectiveCornerGrip(metrics, profile, forwardSpeed, input.steer, racer.drifting, surfaceGripMult)
        val prevAbsLat = abs(lateralSpeed)
        val preDecayPlanar = hypot(forwardSpeed, prevAbsLat)
        lateralSpeed *= exp(-activeGrip * dt)
        val latDecay = max(0f, prevAbsLat - abs(lateralSpeed))
        if (latDecay > 0f && forwardSpeed > 12f) {
            val redirectFactor = if (racer.drifting && input.throttle > 0f) 0.94f else 0.14f
            val candidateForward = forwardSpeed + latDecay * redirectFactor
            val energyCap = sqrt(max(0f, preDecayPlanar * preDecayPlanar - lateralSpeed * lateralSpeed))
            forwardSpeed = min(candidateForward, max(forwardSpeed, energyCap))
        }
        val slipSpeed = abs(lateralSpeed)
        val instLatG = ((racer.angularVel * abs(forwardSpeed)) / 40f).coerceIn(-1.6f, 1.6f)
        racer.lateralG += (instLatG - racer.lateralG) * min(1f, 10f * dt)

        racer.vx = nfx * forwardSpeed + nrx * lateralSpeed
        racer.vz = nfz * forwardSpeed + nrz * lateralSpeed
        racer.x += racer.vx * dt
        racer.z += racer.vz * dt

        val proj = TrackMath.projectPointToTrack(track, racer.x, racer.z, racer.trackIndex, racer.y)
        racer.slopeGrade = proj.ty
        racer.y = proj.nearestY
        if (proj.inLoop) {
            racer.inLoop = true
            racer.loopDist = proj.distanceAlong
            racer.loopLat = proj.lateralOffset
            racer.loopAlongSpeed = max(26f, racer.vx * proj.tx + racer.vz * proj.tz)
            racer.loopLatSpeed = racer.vx * proj.rx + racer.vz * proj.rz
        }

        val halfRoad = track.roadWidth * 0.5f
        val absLat = abs(proj.lateralOffset)
        when {
            absLat <= halfRoad -> { racer.surfaceType = SurfaceType.ASPHALT; racer.onCurb = false }
            absLat <= halfRoad + 1.5f -> { racer.surfaceType = SurfaceType.CURB; racer.onCurb = true }
            else -> { racer.surfaceType = SurfaceType.SHOULDER; racer.onCurb = false }
        }

        val barrierLimit = halfRoad + 3.65f
        if (absLat > barrierLimit) {
            val sgn = sign(proj.lateralOffset)
            val excess = absLat - barrierLimit
            racer.x -= proj.rx * sgn * excess
            racer.z -= proj.rz * sgn * excess
            val vAlong = racer.vx * proj.tx + racer.vz * proj.tz
            val vOut = racer.vx * proj.rx + racer.vz * proj.rz
            if (vOut * sgn > 0f) {
                val normalImpact = abs(vOut)
                wallImpact = normalImpact
                if (normalImpact > 50f && normalImpact > abs(vAlong) * 1.15f) {
                    rolloverTriggered = triggerRollover(racer, -sgn, normalImpact)
                    racer.vx = proj.tx * (vAlong * 0.58f) - proj.rx * sgn * 8.5f
                    racer.vz = proj.tz * (vAlong * 0.58f) - proj.rz * sgn * 8.5f
                } else {
                    val bounceOut = if (normalImpact > 3.2f) -min(normalImpact * 0.36f, 9.2f) * sgn else -0.9f * sgn
                    val impactRatio = if (normalImpact > 7.5f) min(0.18f, ((normalImpact - 7.5f) / max(26f, abs(vAlong))) * 0.14f) else 0f
                    val railScrape = exp(-0.24f * dt)
                    val vAlongAfter = vAlong * (1f - impactRatio) * railScrape
                    racer.vx = proj.tx * vAlongAfter + proj.rx * bounceOut
                    racer.vz = proj.tz * vAlongAfter + proj.rz * bounceOut
                    if (normalImpact > 5.5f && racer.bumpCooldown <= 0f) {
                        triggerBump(racer, -sgn, min(1.1f, normalImpact / 16f))
                        racer.bumpCooldown = 0.22f
                    }
                    val noseOutDot = sin(racer.heading) * proj.rx + cos(racer.heading) * proj.rz
                    if (noseOutDot * sgn > 0f) {
                        val trackYaw = atan2(proj.tx, proj.tz)
                        val yawErr = TrackMath.normalizeAngle(trackYaw - racer.heading)
                        racer.heading = TrackMath.normalizeAngle(racer.heading + yawErr * min(0.7f, 11f * dt))
                        racer.angularVel *= 0.2f
                    }
                }
            }
        }

        // Gantry pillars collision
        if (track.gantryPillars.isNotEmpty() && racer.airHeight < 5.5f) {
            val carRadius = 1.08f
            for (pillar in track.gantryPillars) {
                if (pillar.y != null && abs(pillar.y - racer.y) > 4.5f) continue
                val pdx = racer.x - pillar.x
                val pdz = racer.z - pillar.z
                val pDist = hypot(pdx, pdz)
                val minDist = pillar.radius + carRadius
                if (pDist < minDist) {
                    val nx = if (pDist > 0.001f) pdx / pDist else -proj.rx
                    val nz = if (pDist > 0.001f) pdz / pDist else -proj.rz
                    val overlap = minDist - pDist
                    racer.x += nx * overlap; racer.z += nz * overlap
                    val vn = racer.vx * nx + racer.vz * nz
                    if (vn < 0f) {
                        val impact = abs(vn)
                        pillarImpact = max(pillarImpact, impact)
                        val restitution = 0.42f
                        racer.vx -= (1f + restitution) * vn * nx
                        racer.vz -= (1f + restitution) * vn * nz
                        racer.vx *= 0.62f; racer.vz *= 0.62f
                        if (racer.bumpCooldown <= 0f && impact > 2.5f) {
                            val rightX = cos(racer.heading); val rightZ = -sin(racer.heading)
                            val ls = sign(nx * rightX + nz * rightZ).let { if (it == 0f) 1f else it }
                            triggerBump(racer, ls, min(1.4f, 0.55f + impact / 20f))
                            triggerPitch(racer, 1f, min(1.3f, 0.45f + impact / 22f))
                            racer.bumpCooldown = 0.18f
                        }
                        if (impact > 9f) applyDamageToRacer(racer, min(24f, impact * 0.52f))
                    }
                }
            }
        }

        // Roadside obstacles
        if (track.roadsideObstacles.isNotEmpty() && absLat > halfRoad + 2.05f && racer.airHeight < 3.5f) {
            val carObsRadius = 0.78f
            val latEdgeSign = sign(if (proj.lateralOffset == 0f) 1f else proj.lateralOffset)
            val inwardX = -proj.rx * latEdgeSign
            val inwardZ = -proj.rz * latEdgeSign
            for (obs in track.roadsideObstacles) {
                if (abs(obs.y - racer.y) > 4.5f) continue
                val odx = racer.x - obs.x
                val odz = racer.z - obs.z
                val maxCheck = obs.radius + carObsRadius
                if (abs(odx) > maxCheck || abs(odz) > maxCheck) continue
                val oDist = hypot(odx, odz)
                if (oDist < maxCheck) {
                    val rawNx = if (oDist > 0.001f) odx / oDist else inwardX
                    val rawNz = if (oDist > 0.001f) odz / oDist else inwardZ
                    val bx = rawNx * 0.45f + inwardX * 0.75f
                    val bz = rawNz * 0.45f + inwardZ * 0.75f
                    val bLen = hypot(bx, bz).let { if (it > 1e-4f) it else 1f }
                    val nx = bx / bLen; val nz = bz / bLen
                    val overlap = maxCheck - oDist
                    racer.x += nx * overlap; racer.z += nz * overlap
                    val vn = racer.vx * nx + racer.vz * nz
                    if (vn < -1.2f) {
                        val impact = abs(vn)
                        if (impact > obstacleImpact) {
                            obstacleImpact = impact
                            obstacleKind = obs.kind
                        }
                        val restitution = if (obs.kind == RoadsideObstacleKind.ROCK) 0.36f else 0.42f
                        racer.vx -= (1f + restitution) * vn * nx
                        racer.vz -= (1f + restitution) * vn * nz
                        val retain = if (obs.kind == RoadsideObstacleKind.ROCK) 0.76f else 0.82f
                        racer.vx *= retain; racer.vz *= retain
                        if (racer.bumpCooldown <= 0f && impact > 2.5f) {
                            val rightX = cos(racer.heading); val rightZ = -sin(racer.heading)
                            val ls = sign(nx * rightX + nz * rightZ).let { if (it == 0f) 1f else it }
                            triggerBump(racer, ls, min(1.25f, 0.48f + impact / 22f))
                            triggerPitch(racer, 1f, min(1.15f, 0.35f + impact / 24f))
                            racer.bumpCooldown = 0.18f
                        }
                        if (impact > 10f) applyDamageToRacer(racer, min(20f, impact * 0.45f))
                    }
                }
            }
        }

        racer.speed = hypot(racer.vx, racer.vz)

        // Lap & progress
        val prevProgress = racer.progress
        racer.trackIndex = proj.index
        racer.progress = proj.progress

        if (track.isPointToPoint) {
            racer.lap = 1
            val finishProg = TrackMath.getFinishProgress(track)
            if (racer.progress >= finishProg && !racer.finished) {
                val span = racer.progress - prevProgress
                val overshoot = if (span > 1e-6f) ((racer.progress - finishProg) / span).coerceIn(0f, 1f) else 0f
                val exactFinishTime = max(0.01f, raceTime - dt * overshoot)
                val lapDuration = exactFinishTime - racer.lapStartTime
                if (lapDuration > 4f && (racer.bestLapTime == 0f || lapDuration < racer.bestLapTime)) {
                    racer.bestLapTime = lapDuration
                }
                racer.finished = true
                racer.finishTime = exactFinishTime
            }
            racer.totalDistance = racer.progress * track.totalLength
        } else {
            val deltaProg = racer.progress - prevProgress
            if (deltaProg < -0.55f) {
                val lapSpan = 1f - prevProgress + racer.progress
                val overshoot = if (lapSpan > 1e-6f) (racer.progress / lapSpan).coerceIn(0f, 1f) else 0f
                val exactCrossTime = max(0.01f, raceTime - dt * overshoot)
                if (racer.lap >= 1 && raceTime > 3f) {
                    val lapDuration = exactCrossTime - racer.lapStartTime
                    if (lapDuration > 4f && (racer.bestLapTime == 0f || lapDuration < racer.bestLapTime)) {
                        racer.bestLapTime = lapDuration
                    }
                    racer.lapStartTime = exactCrossTime
                }
                racer.lap++
                if (racer.lap > totalLaps && !racer.finished) {
                    racer.finished = true
                    racer.finishTime = exactCrossTime
                    racer.lap = totalLaps
                }
            } else if (deltaProg > 0.55f) {
                racer.lap = max(0, racer.lap - 1)
            }
            racer.totalDistance = (racer.lap - 1 + racer.progress) * track.totalLength
        }

        if (wallImpact > 0.9f || pillarImpact > 0f || obstacleImpact > 0f || rolloverTriggered) {
            racer.cleanRunTime = 0f
        }

        return StepPhysicsResult(
            wallImpact = wallImpact,
            pillarImpact = pillarImpact,
            obstacleImpact = obstacleImpact,
            obstacleKind = obstacleKind,
            onCurb = racer.onCurb,
            surfaceType = racer.surfaceType,
            rolloverTriggered = rolloverTriggered,
            rolloverBounce = rolloverBounce,
            slipSpeed = slipSpeed
        )
    }

    fun computeSnowballMeltState(lifeRemaining: Float): SnowballMeltVisualState {
        if (lifeRemaining > SNOWBALL_MELT_WARN_SEC) {
            return SnowballMeltVisualState(false, true, 0f, 0f, 1f, 1f, 0f, 0f, 0f)
        }
        val clamped = max(0f, lifeRemaining)
        val warnElapsed = SNOWBALL_MELT_WARN_SEC - clamped
        val meltRatio = (warnElapsed / SNOWBALL_MELT_WARN_SEC).coerceIn(0f, 1f)
        val blinkWave = sin((warnElapsed * 10f + warnElapsed * warnElapsed * 5f) * PI.toFloat())
        val blinkVisible = blinkWave >= -0.22f
        val blinkPulse = 0.5f + 0.5f * blinkWave
        val snowScaleY = max(0.05f, 1f - meltRatio.pow(0.85f) * 0.95f)
        val snowScaleXZ = max(0.16f, 1f + sin(meltRatio * PI.toFloat() * 0.45f) * 0.16f - meltRatio * meltRatio * 0.84f)
        val iceSinkY = -1.28f * meltRatio
        val puddleScale = 0.25f + 1.45f * (1f - (1f - meltRatio).pow(2.2f))
        val puddleOpacity = if (meltRatio < 0.35f) (meltRatio / 0.35f) * 0.68f
        else 0.68f * max(0f, 1f - (meltRatio - 0.35f) / 0.65f)
        return SnowballMeltVisualState(true, blinkVisible, blinkPulse, meltRatio, snowScaleXZ, snowScaleY, iceSinkY, puddleScale, puddleOpacity)
    }

    fun addPowerUpToSlot(racer: RacerState, powerUp: PowerUpType): Boolean {
        val maxSlots = if (racer.isPolice) 1 else 3
        if (racer.isPolice) {
            racer.slots[1] = null; racer.slots[2] = null
            racer.slotCharges[1] = 0; racer.slotCharges[2] = 0
            racer.slotExpireTimers[1] = 0f; racer.slotExpireTimers[2] = 0f
            racer.activeSlot = 0
        }
        for (i in 0 until maxSlots) {
            if (racer.slots[i] == null) {
                racer.slots[i] = powerUp
                racer.slotCharges[i] = if (powerUp == PowerUpType.BOLT) 3 else 1
                racer.slotExpireTimers[i] = if (powerUp == PowerUpType.SNOWBALL) SNOWBALL_EXPIRY_SEC else 0f
                if (racer.slots[racer.activeSlot] == null) racer.activeSlot = i
                return true
            }
        }
        return false
    }

    fun cycleActiveSlot(racer: RacerState) {
        if (racer.isPolice) {
            racer.activeSlot = 0
            return
        }
        for (step in 1..3) {
            val next = (racer.activeSlot + step) % 3
            if (racer.slots[next] != null) {
                racer.activeSlot = next
                return
            }
        }
        racer.activeSlot = (racer.activeSlot + 1) % 3
    }

    fun consumeActiveSlot(racer: RacerState): PowerUpType? {
        val maxSlots = if (racer.isPolice) 1 else 3
        var slotIdx = if (racer.isPolice) 0 else racer.activeSlot
        if (racer.slots[slotIdx] == null) {
            slotIdx = (0 until maxSlots).firstOrNull { racer.slots[it] != null } ?: return null
        }
        val item = racer.slots[slotIdx]!!
        val currentCharges = if (racer.slotCharges[slotIdx] > 0) racer.slotCharges[slotIdx]
        else if (item == PowerUpType.BOLT) 3 else 1
        val remaining = currentCharges - 1
        racer.slotCharges[slotIdx] = max(0, remaining)
        if (remaining <= 0) {
            racer.slots[slotIdx] = null
            racer.slotCharges[slotIdx] = 0
            racer.slotExpireTimers[slotIdx] = 0f
            for (step in 1..maxSlots) {
                val next = (slotIdx + step) % maxSlots
                if (racer.slots[next] != null) {
                    racer.activeSlot = next
                    break
                }
            }
        }
        return item
    }

    fun tickRacerSlotTimers(racer: RacerState, dt: Float): List<PowerUpType> {
        val expired = mutableListOf<PowerUpType>()
        val maxSlots = if (racer.isPolice) 1 else 3
        for (i in 0 until maxSlots) {
            val item = racer.slots[i]
            if (item == null || racer.slotExpireTimers[i] <= 0f) {
                if (item == null) racer.slotExpireTimers[i] = 0f
                continue
            }
            racer.slotExpireTimers[i] = max(0f, racer.slotExpireTimers[i] - dt)
            if (racer.slotExpireTimers[i] <= 0f) {
                expired.add(item)
                racer.slots[i] = null
                racer.slotCharges[i] = 0
                racer.slotExpireTimers[i] = 0f
                if (racer.activeSlot == i) {
                    for (step in 1..maxSlots) {
                        val next = (i + step) % maxSlots
                        if (racer.slots[next] != null) {
                            racer.activeSlot = next
                            break
                        }
                    }
                }
            }
        }
        return expired
    }

    fun resetPoliceBoostState() {
        policeBoostActiveElapsed.clear()
    }

    fun stepPoliceCatchupBoost(police: RacerState, target: RacerState?, dt: Float): PoliceBoostStepResult {
        val safeDt = max(0f, dt)
        police.policeBoostCooldown = max(0f, police.policeBoostCooldown - safeDt)
        val canPursue = police.isPolice && police.policeBehavior == PoliceBehavior.PURSUIT &&
            police.wreckTimer <= 0f && target != null && target.wreckTimer <= 0f && !target.finished
        if (!canPursue || target == null) {
            if (police.policeBoosting) {
                police.policeBoosting = false
                police.policeBoostCooldown = POLICE_BOOST_COOLDOWN_SEC
                policeBoostActiveElapsed.remove(police.id)
                return PoliceBoostStepResult(ended = true)
            }
            return PoliceBoostStepResult()
        }
        val dist = hypot(target.x - police.x, target.z - police.z)
        val alongGap = target.totalDistance - police.totalDistance
        if (police.policeBoosting) {
            val elapsed = (policeBoostActiveElapsed[police.id] ?: 0f) + safeDt
            policeBoostActiveElapsed[police.id] = elapsed
            if ((dist <= 16f && alongGap <= 14f) || elapsed >= 6.5f) {
                police.policeBoosting = false
                police.policeBoostCooldown = POLICE_BOOST_COOLDOWN_SEC
                police.boostTimer = min(police.boostTimer, 0.25f)
                policeBoostActiveElapsed.remove(police.id)
                return PoliceBoostStepResult(ended = true)
            }
            police.boostTimer = max(police.boostTimer, 0.45f)
            return PoliceBoostStepResult()
        }
        if ((alongGap > 28f || (dist > 34f && alongGap > 10f)) && police.policeBoostCooldown <= 0f) {
            police.policeBoosting = true
            police.boostTimer = max(police.boostTimer, 0.7f)
            policeBoostActiveElapsed[police.id] = 0f
            return PoliceBoostStepResult(triggered = true)
        }
        return PoliceBoostStepResult()
    }

    fun canSpawnAnimalOnTrack(spec: TrackSpec, progress: Float, allowExtra: Boolean = false): Boolean {
        if (!allowExtra && spec.theme != TrackTheme.SERRA_RASTRO) return false
        if (progress < 0.08f || progress > 0.88f) return false
        val inTunnel = spec.tunnelZones.any { progress >= it.start - 0.02f && progress <= it.end + 0.02f }
        val inViaduct = spec.viaductZones.any { progress >= it.start - 0.02f && progress <= it.end + 0.02f }
        return !inTunnel && !inViaduct
    }

    fun computeAnimalCrossingPlan(
        playerSpeed: Float,
        roadWidth: Float,
        playerLat: Float,
        lateralDir: Int,
        randWindow: Float = Random.nextFloat(),
        randLat: Float = Random.nextFloat()
    ): AnimalCrossingPlan {
        val halfW = roadWidth * 0.5f
        val crossWindowSec = 2.0f + randWindow.coerceIn(0f, 1f) * 1.15f
        val effectiveSpeed = max(14f, playerSpeed)
        val leadMeters = (effectiveSpeed * crossWindowSec).coerceIn(44f, 185f)
        val startLat = -lateralDir * (halfW + 2.2f)
        val interceptLat = (playerLat + (randLat.coerceIn(0f, 1f) - 0.5f) * 3.4f).coerceIn(-halfW * 0.65f, halfW * 0.65f)
        val crossingSpeed = (abs(interceptLat - startLat) / crossWindowSec).coerceIn(3.2f, 13.5f)
        return AnimalCrossingPlan(crossWindowSec, leadMeters, startLat, interceptLat, crossingSpeed)
    }

    fun launchAnimalFromImpact(animal: RuralAnimalState, carVx: Float, carVz: Float, carSpeed: Float) {
        animal.state = AnimalMotionState.LAUNCHED
        animal.intangible = true
        val spd = max(20f, carSpeed)
        val dirX = if (carSpeed > 0.5f) carVx / carSpeed else sin(animal.heading)
        val dirZ = if (carSpeed > 0.5f) carVz / carSpeed else cos(animal.heading)
        val sideX = -dirZ; val sideZ = dirX
        val sideSign = if (animal.dir != 0) animal.dir.sign else 1
        val launchSpd = max(26f, spd * 0.85f + 14f)
        val sideSpd = 9f + min(8f, spd * 0.16f)
        animal.vx = dirX * launchSpd + sideX * sideSign * sideSpd
        animal.vz = dirZ * launchSpd + sideZ * sideSign * sideSpd
        animal.vy = 11.5f + min(7.5f, spd * 0.14f)
        animal.airY = max(0.2f, animal.airY)
        animal.tumbleVelX = 7.5f
        animal.tumbleVelZ = sideSign * 10.5f
        animal.heading = atan2(animal.vx, animal.vz)
    }

    fun stepLaunchedOrFleeingAnimal(
        animal: RuralAnimalState,
        groundY: Float,
        roadRx: Float,
        roadRz: Float,
        roadLat: Float,
        dt: Float
    ) {
        val safeDt = dt.coerceIn(0.001f, 0.05f)
        if (animal.state == AnimalMotionState.LAUNCHED) {
            animal.vy -= 26f * safeDt
            animal.x += animal.vx * safeDt
            animal.z += animal.vz * safeDt
            val damp = exp(-0.55f * safeDt)
            animal.vx *= damp; animal.vz *= damp
            animal.airY += animal.vy * safeDt
            animal.tumbleX += animal.tumbleVelX * safeDt
            animal.tumbleZ += animal.tumbleVelZ * safeDt
            animal.y = groundY
            if (animal.airY <= 0f) {
                animal.airY = 0f; animal.vy = 0f
                animal.tumbleX = 0f; animal.tumbleZ = 0f
                animal.tumbleVelX = 0f; animal.tumbleVelZ = 0f
                animal.state = AnimalMotionState.FLEEING
                animal.intangible = true
                animal.lat = roadLat
                animal.dir = if (roadLat >= 0f) 1 else -1
                animal.speed = 16.5f
                animal.heading = atan2(roadRx * animal.dir, roadRz * animal.dir)
            }
            return
        }
        if (animal.state == AnimalMotionState.FLEEING) {
            animal.intangible = true; animal.airY = 0f; animal.tumbleX = 0f; animal.tumbleZ = 0f
            val fleeDir = if (animal.dir != 0) animal.dir.sign else 1
            val fleeStep = max(14f, animal.speed) * safeDt
            animal.lat += fleeDir * fleeStep
            animal.x += roadRx * fleeDir * fleeStep
            animal.z += roadRz * fleeDir * fleeStep
            animal.y = groundY
            animal.heading = atan2(roadRx * fleeDir, roadRz * fleeDir)
        }
    }

    fun selectShuntTarget(
        shooter: RacerState,
        racers: List<RacerState>,
        track: BuiltTrack,
        backward: Boolean = false,
        maxRange: Float = 230f
    ): RacerState? {
        if (shooter.isPolice && shooter.policeTargetId != null) {
            return racers.firstOrNull { it.id == shooter.policeTargetId && it.wreckTimer <= 0f && !it.finished }
        }
        val totalLen = track.totalLength
        val isP2P = track.isPointToPoint
        val sfx = sin(shooter.heading); val sfz = cos(shooter.heading)
        val srx = cos(shooter.heading); val srz = -sin(shooter.heading)
        val sightMaxDist = min(maxRange, 135f)
        val sightHalfWidth = track.roadWidth * 0.65f
        val eligible = racers.filter { it.id != shooter.id && !it.isPolice && it.wreckTimer <= 0f && !it.finished }
        if (eligible.isEmpty()) return null

        fun alongDist(other: RacerState): Float {
            var dProg = other.progress - shooter.progress
            if (!isP2P) {
                if (dProg > 0.5f) dProg -= 1f
                if (dProg < -0.5f) dProg += 1f
            }
            return dProg * totalLen
        }

        if (backward) {
            var bestBack: RacerState? = null
            var bestBackDist = Float.POSITIVE_INFINITY
            for (other in eligible) {
                val ad = alongDist(other)
                if (ad < -2f && -ad < maxRange && -ad < bestBackDist) {
                    bestBackDist = -ad; bestBack = other
                }
            }
            if (bestBack != null) return bestBack
            return eligible.filter { it.rank > shooter.rank }.minByOrNull { it.rank }
        }

        var visibleBest: RacerState? = null
        var visibleBestDist = Float.POSITIVE_INFINITY
        for (other in eligible) {
            val dx = other.x - shooter.x; val dz = other.z - shooter.z
            val dist = hypot(dx, dz)
            if (dist < 1f || dist > sightMaxDist) continue
            val fwdDist = dx * sfx + dz * sfz
            val latOff = abs(dx * srx + dz * srz)
            val dot = fwdDist / dist
            if (dot > 0.68f && fwdDist > 2f && latOff <= sightHalfWidth && dist < visibleBestDist) {
                visibleBestDist = dist; visibleBest = other
            }
        }
        if (visibleBest != null) return visibleBest

        if (shooter.rank > 1) {
            val ahead = eligible.filter { it.rank > 0 && it.rank < shooter.rank }.maxByOrNull { it.rank }
            if (ahead != null) return ahead
        }

        var bestAhead: RacerState? = null
        var bestAheadDist = Float.POSITIVE_INFINITY
        for (other in eligible) {
            val ad = alongDist(other)
            if (ad > 2f && ad < maxRange && ad < bestAheadDist) {
                bestAheadDist = ad; bestAhead = other
            }
        }
        return bestAhead
    }

    fun computeShuntSpeedProfile(shooterSpeedUnits: Float): ShuntSpeedProfile {
        val safe = max(0f, shooterSpeedUnits)
        val targetSpeed = max(152f, safe + 108f)
        val minInitial = SHUNT_MIN_INITIAL_KMH / SPEED_UNITS_TO_KMH
        val bonus = SHUNT_LAUNCH_BONUS_KMH / SPEED_UNITS_TO_KMH
        val initialSpeed = min(targetSpeed, max(minInitial, safe + bonus))
        return ShuntSpeedProfile(initialSpeed, targetSpeed)
    }

    fun stepShuntProgressiveSpeed(currentSpeed: Float, targetSpeed: Float, dt: Float): Float {
        if (currentSpeed >= targetSpeed || dt <= 0f) return targetSpeed
        return min(targetSpeed, currentSpeed + SHUNT_PROGRESSIVE_ACCEL_UNITS * dt)
    }

    fun stepStraightProjectile(proj: ProjectileState, track: BuiltTrack, dt: Float): Boolean {
        val len = hypot(proj.dirX, proj.dirZ).let { if (it > 1e-4f) it else 1f }
        val nx = proj.dirX / len; val nz = proj.dirZ / len
        proj.vx = nx * proj.speed; proj.vz = nz * proj.speed
        proj.x += proj.vx * dt; proj.z += proj.vz * dt
        val postProj = TrackMath.projectPointToTrack(track, proj.x, proj.z, proj.trackIndex)
        proj.trackIndex = postProj.index
        proj.y = postProj.nearestY + 1.0f
        proj.heading = atan2(nx, nz)
        return abs(postProj.lateralOffset) > track.roadWidth * 0.5f + 3.8f
    }

    fun stepTrackFollowingProjectile(
        proj: ProjectileState,
        track: BuiltTrack,
        target: RacerState?,
        dt: Float,
        hoverHeight: Float = 1.15f,
        lateralSeekRate: Float = 5.6f
    ) {
        val curProj = TrackMath.projectPointToTrack(track, proj.x, proj.z, proj.trackIndex)
        proj.trackIndex = curProj.index
        val maxOffset = track.roadWidth * 0.48f
        var desiredOffset = curProj.lateralOffset * 0.85f
        if (target != null) {
            val tgtProj = TrackMath.projectPointToTrack(track, target.x, target.z, target.trackIndex)
            desiredOffset = tgtProj.lateralOffset.coerceIn(-maxOffset, maxOffset)
        }
        val clampedOffset = (curProj.lateralOffset + (desiredOffset - curProj.lateralOffset) * min(1f, lateralSeekRate * dt))
            .coerceIn(-maxOffset, maxOffset)
        val dir = if (proj.backward) -1 else 1
        val rawAhead = curProj.index + dir * 3
        val aheadIdx = if (track.isPointToPoint) rawAhead.coerceIn(0, track.samples.size - 1)
        else ((rawAhead % track.samples.size) + track.samples.size) % track.samples.size
        val aheadSample = track.samples[aheadIdx]
        var aimX = aheadSample.x + aheadSample.rx * clampedOffset
        var aimZ = aheadSample.z + aheadSample.rz * clampedOffset

        if (target != null) {
            val tdx = target.x - proj.x; val tdz = target.z - proj.z
            val tDist = hypot(tdx, tdz)
            val curSample = track.samples[curProj.index]
            val curFwdDot = (tdx * curSample.tx + tdz * curSample.tz) * dir
            if (tDist < 24f && curFwdDot > -2.5f) {
                aimX = target.x; aimZ = target.z
            }
        }
        val dx = aimX - proj.x; val dz = aimZ - proj.z
        val len = hypot(dx, dz).let { if (it > 1e-4f) it else 1f }
        val dirX = dx / len; val dirZ = dz / len
        proj.vx = dirX * proj.speed; proj.vz = dirZ * proj.speed
        proj.x += proj.vx * dt; proj.z += proj.vz * dt
        val postProj = TrackMath.projectPointToTrack(track, proj.x, proj.z, curProj.index)
        proj.trackIndex = postProj.index
        proj.y = postProj.nearestY + hoverHeight
        proj.heading = atan2(dirX, dirZ)
    }

    fun segmentPointDistSq(ax: Float, az: Float, bx: Float, bz: Float, px: Float, pz: Float): Float {
        val abx = bx - ax; val abz = bz - az
        val abLenSq = abx * abx + abz * abz
        if (abLenSq <= 0.00001f) {
            val dx = px - ax; val dz = pz - az
            return dx * dx + dz * dz
        }
        val t = (((px - ax) * abx + (pz - az) * abz) / abLenSq).coerceIn(0f, 1f)
        val cx = ax + abx * t; val cz = az + abz * t
        val dx = px - cx; val dz = pz - cz
        return dx * dx + dz * dz
    }

    private data class SpineClosest(val c1x: Float, val c1z: Float, val c2x: Float, val c2z: Float, val s: Float, val t: Float)

    private fun closestPointsBetweenSpines(
        ax: Float, az: Float, aFwdX: Float, aFwdZ: Float,
        bx: Float, bz: Float, bFwdX: Float, bFwdZ: Float,
        halfSpine: Float
    ): SpineClosest {
        val p1x = ax - aFwdX * halfSpine; val p1z = az - aFwdZ * halfSpine
        val d1x = aFwdX * halfSpine * 2f; val d1z = aFwdZ * halfSpine * 2f
        val p2x = bx - bFwdX * halfSpine; val p2z = bz - bFwdZ * halfSpine
        val d2x = bFwdX * halfSpine * 2f; val d2z = bFwdZ * halfSpine * 2f
        val rx = p1x - p2x; val rz = p1z - p2z
        val aLen = d1x * d1x + d1z * d1z
        val eLen = d2x * d2x + d2z * d2z
        val f = d2x * rx + d2z * rz
        val c = d1x * rx + d1z * rz
        val bDot = d1x * d2x + d1z * d2z
        val denom = aLen * eLen - bDot * bDot
        var u = if (denom > 1e-6f) ((bDot * f - c * eLen) / denom).coerceIn(0f, 1f) else 0.5f
        var v = (bDot * u + f) / (if (eLen != 0f) eLen else 1f)
        if (v < 0f) {
            v = 0f; u = (-c / (if (aLen != 0f) aLen else 1f)).coerceIn(0f, 1f)
        } else if (v > 1f) {
            v = 1f; u = ((bDot - c) / (if (aLen != 0f) aLen else 1f)).coerceIn(0f, 1f)
        }
        return SpineClosest(p1x + u * d1x, p1z + u * d1z, p2x + v * d2x, p2z + v * d2z, u * 2f - 1f, v * 2f - 1f)
    }

    fun resolveRacerPairCollision(a: RacerState, b: RacerState): PairCollisionResult {
        if (a.wreckTimer > 0f || b.wreckTimer > 0f || a.loopFalling || b.loopFalling) return PairCollisionResult()
        val cdx = b.x - a.x; val cdz = b.z - a.z
        val centerDistSq = cdx * cdx + cdz * cdz
        if (centerDistSq > 28f) return PairCollisionResult()
        if (abs(a.airHeight - b.airHeight) > 1.35f) return PairCollisionResult()
        if (abs((a.y + a.airHeight) - (b.y + b.airHeight)) > 3.2f) return PairCollisionResult()

        val radius = 1.05f; val minDist = radius * 2f; val halfSpine = 1.25f
        val aFwdX = sin(a.heading); val aFwdZ = cos(a.heading)
        val bFwdX = sin(b.heading); val bFwdZ = cos(b.heading)
        val spine = closestPointsBetweenSpines(a.x, a.z, aFwdX, aFwdZ, b.x, b.z, bFwdX, bFwdZ, halfSpine)
        val dx = spine.c2x - spine.c1x; val dz = spine.c2z - spine.c1z
        val dist = hypot(dx, dz)
        if (dist >= minDist) return PairCollisionResult()

        val centerDist = sqrt(centerDistSq).let { if (it > 0.001f) it else 0.001f }
        val cNx = cdx / centerDist; val cNz = cdz / centerDist
        var bestNx = cNx; var bestNz = cNz
        if (dist > 0.08f && dx * cNx + dz * cNz > 0.15f) {
            bestNx = dx / dist; bestNz = dz / dist
        }
        val mA = if (a.massKg > 0f) a.massKg else 1300f
        val mB = if (b.massKg > 0f) b.massKg else 1300f
        val invA = 1f / mA; val invB = 1f / mB; val invSum = invA + invB
        val overlap = max(0.05f, minDist - dist)
        a.x -= bestNx * overlap * (invA / invSum)
        a.z -= bestNz * overlap * (invA / invSum)
        b.x += bestNx * overlap * (invB / invSum)
        b.z += bestNz * overlap * (invB / invSum)

        val rvx = b.vx - a.vx; val rvz = b.vz - a.vz
        val velAlongNormal = rvx * bestNx + rvz * bestNz
        val velAlongCenter = rvx * cNx + rvz * cNz
        val closingNormal = if (velAlongNormal < 0f) velAlongNormal else velAlongCenter
        if (closingNormal >= -0.05f) return PairCollisionResult()

        val impactSpeed = abs(closingNormal)
        val aSpeed = hypot(a.vx, a.vz); val bSpeed = hypot(b.vx, b.vz)
        val centerABehindB = bFwdX * cNx + bFwdZ * cNz > 0.48f && aFwdX * cNx + aFwdZ * cNz > 0.38f
        val spineABehindB = spine.s > 0.3f && spine.t < -0.3f && bFwdX * bestNx + bFwdZ * bestNz > 0.42f
        val aHitB = (centerABehindB || spineABehindB) && aSpeed > bSpeed + 1.2f

        val centerBBehindA = -(aFwdX * cNx + aFwdZ * cNz) > 0.48f && -(bFwdX * cNx + bFwdZ * cNz) > 0.38f
        val spineBBehindA = spine.t > 0.3f && spine.s < -0.3f && -(aFwdX * bestNx + aFwdZ * bestNz) > 0.42f
        val bHitA = (centerBBehindA || spineBBehindA) && bSpeed > aSpeed + 1.2f

        var rearEndedId: String? = null
        var attackerId: String? = null
        var rolloverId: String? = null
        var rolloverAttackerIsA = false

        if (aHitB || bHitA) {
            val attacker = if (aHitB) a else b
            val victim = if (aHitB) b else a
            val attFwdX = if (aHitB) aFwdX else bFwdX
            val attFwdZ = if (aHitB) aFwdZ else bFwdZ
            val vicFwdX = if (aHitB) bFwdX else aFwdX
            val vicFwdZ = if (aHitB) bFwdZ else aFwdZ
            val attSpeed = if (aHitB) aSpeed else bSpeed
            val vicSpeed = if (aHitB) bSpeed else aSpeed
            val closing = max(0f, attSpeed - vicSpeed)
            val vicOverAtt = (if (victim.massKg > 0f) victim.massKg else 1300f) / (if (attacker.massKg > 0f) attacker.massKg else 1300f)
            val attOverVic = 1f / vicOverAtt
            rearEndedId = victim.id; attackerId = attacker.id

            val pushGain = min(14f, (closing * 0.32f + 2.2f) * attOverVic.coerceIn(0.55f, 1.5f))
            val newVicSpeed = vicSpeed + pushGain
            victim.vx = vicFwdX * newVicSpeed + (Random.nextFloat() - 0.5f) * 2.2f
            victim.vz = vicFwdZ * newVicSpeed + (Random.nextFloat() - 0.5f) * 2.2f
            victim.speed = hypot(victim.vx, victim.vz)
            victim.longitudinalG = min(1.5f, 0.75f + closing * 0.03f)
            if (closing > 5.5f) {
                victim.angularVel += (if (Random.nextFloat() < 0.5f) -1f else 1f) * min(0.85f, closing * 0.032f)
                victim.hitStunTimer = max(victim.hitStunTimer, min(0.65f, 0.28f + closing * 0.014f))
                victim.hitFlashTimer = max(victim.hitFlashTimer, 0.14f)
            }

            val penaltyDrop = closing * (0.76f + min(0.45f, (closing / 32f) * 0.38f)) * vicOverAtt.coerceIn(0.8f, 1.5f) + 6.5f
            val newAttSpeed = max(8f, min(attSpeed - penaltyDrop, newVicSpeed - 5.0f))
            val attRx = cos(attacker.heading); val attRz = -sin(attacker.heading)
            val latSign = sign((attacker.x - victim.x) * attRx + (attacker.z - victim.z) * attRz).let { if (it == 0f) 1f else it }
            val sideDodge = latSign * min(5.4f, 2.2f + closing * 0.11f)
            attacker.vx = attFwdX * newAttSpeed + attRx * sideDodge
            attacker.vz = attFwdZ * newAttSpeed + attRz * sideDodge
            attacker.speed = hypot(attacker.vx, attacker.vz)
            attacker.longitudinalG = -1.6f
            if (closing > 5f) attacker.hitStunTimer = max(attacker.hitStunTimer, min(0.65f, 0.25f + closing * 0.015f))

            val pitchInt = min(1.55f, 0.55f + closing / 14f)
            if (attacker.bumpCooldown <= 0f) {
                triggerPitch(attacker, 1f, pitchInt)
                triggerBump(attacker, latSign, min(1.35f, 0.55f + closing / 16f))
                attacker.bumpCooldown = 0.16f
            }
            if (victim.bumpCooldown <= 0f) {
                triggerPitch(victim, -1f, pitchInt * 0.9f)
                triggerBump(victim, -latSign, min(0.95f, 0.35f + closing / 20f))
                victim.bumpCooldown = 0.16f
            }
            if (closing > 5f) {
                applyDamageToRacer(attacker, min(26f, closing * 0.78f * vicOverAtt))
                applyDamageToRacer(victim, min(18f, closing * 0.52f * max(0.65f, attOverVic)))
            }
        } else {
            val restitution = 0.78f
            val jImpulse = (-(1f + restitution) * closingNormal) / invSum
            a.vx -= bestNx * jImpulse * invA; a.vz -= bestNz * jImpulse * invA
            b.vx += bestNx * jImpulse * invB; b.vz += bestNz * jImpulse * invB

            val aInto = max(0f, a.vx * bestNx + a.vz * bestNz)
            val bInto = max(0f, -(b.vx * bestNx + b.vz * bestNz))
            val massRatioA = (mB / mA).coerceIn(0.58f, 1.55f)
            val massRatioB = (mA / mB).coerceIn(0.58f, 1.55f)
            val aDrag = min(0.45f, (impactSpeed / 22f) * massRatioA * (if (aInto >= bInto) 0.38f else 0.2f))
            val bDrag = min(0.45f, (impactSpeed / 22f) * massRatioB * (if (bInto > aInto) 0.38f else 0.2f))
            a.vx *= 1f - aDrag; a.vz *= 1f - aDrag
            b.vx *= 1f - bDrag; b.vz *= 1f - bDrag
            a.speed = hypot(a.vx, a.vz); b.speed = hypot(b.vx, b.vz)

            val aSideCross = aFwdX * bestNz - aFwdZ * bestNx
            val bSideCross = bFwdX * bestNz - bFwdZ * bestNx
            val yawKick = min(1.4f, impactSpeed * 0.044f)
            val sA = (aSideCross * spine.s).let { if (it == 0f) 1f else sign(it) }
            val sB = (bSideCross * spine.t).let { if (it == 0f) 1f else sign(it) }
            a.angularVel -= sA * yawKick * max(0.32f, invA / invSum)
            b.angularVel += sB * yawKick * max(0.32f, invB / invSum)

            if (impactSpeed > 6.5f) {
                val stunDur = min(0.54f, 0.24f + (impactSpeed - 6.5f) * 0.018f)
                a.hitStunTimer = max(a.hitStunTimer, stunDur)
                b.hitStunTimer = max(b.hitStunTimer, stunDur)
                a.hitFlashTimer = max(a.hitFlashTimer, 0.14f)
                b.hitFlashTimer = max(b.hitFlashTimer, 0.14f)
                a.cleanRunTime = 0f; b.cleanRunTime = 0f
            }
            if (impactSpeed > 2.4f) {
                val aRx = cos(a.heading); val aRz = -sin(a.heading)
                val bRx = cos(b.heading); val bRz = -sin(b.heading)
                val aLatSign = sign(-(bestNx * aRx + bestNz * aRz)).let { if (it == 0f) 1f else it }
                val bLatSign = sign(bestNx * bRx + bestNz * bRz).let { if (it == 0f) -1f else it }
                val baseStr = min(1.45f, impactSpeed / 11f)
                if (a.bumpCooldown <= 0f) { triggerBump(a, aLatSign, baseStr * massRatioA); a.bumpCooldown = 0.16f }
                if (b.bumpCooldown <= 0f) { triggerBump(b, bLatSign, baseStr * massRatioB); b.bumpCooldown = 0.16f }
            }
            if (impactSpeed > 32f) {
                val aRel = impactSpeed * (mB / mA); val bRel = impactSpeed * (mA / mB)
                if (aRel > 38f && a.rolloverTimer <= 0f) {
                    if (triggerRollover(a, -sign(if (aSideCross == 0f) 1f else aSideCross), aRel)) {
                        rolloverId = a.id; rolloverAttackerIsA = false
                    }
                } else if (bRel > 38f && b.rolloverTimer <= 0f) {
                    if (triggerRollover(b, sign(if (bSideCross == 0f) 1f else bSideCross), bRel)) {
                        rolloverId = b.id; rolloverAttackerIsA = true
                    }
                }
            }
            if (impactSpeed > 6.5f) {
                val dmg = min(24f, (impactSpeed - 5.5f) * 0.62f)
                applyDamageToRacer(a, dmg * massRatioA)
                applyDamageToRacer(b, dmg * massRatioB)
            }
        }
        return PairCollisionResult(
            collided = true,
            impactSpeed = impactSpeed,
            rearEndedId = rearEndedId,
            attackerId = attackerId,
            contactX = (spine.c1x + spine.c2x) * 0.5f,
            contactZ = (spine.c1z + spine.c2z) * 0.5f,
            rolloverId = rolloverId,
            rolloverAttackerIsA = rolloverAttackerIsA
        )
    }

    fun createTrafficPhysicsState(
        id: Int,
        track: BuiltTrack,
        sampleIndex: Int,
        laneOffset: Float,
        baseSpeed: Float,
        spec: CarSpec,
        colorHex: Int
    ): TrafficPhysicsState {
        val clampedIdx = sampleIndex.coerceIn(0, track.samples.size - 1)
        val s = track.samples[clampedIdx]
        val x = s.x + s.rx * laneOffset
        val z = s.z + s.rz * laneOffset
        val heading = atan2(s.tx, s.tz)
        val massKg = ((STYLE_BASE_MASS[spec.bodyStyle] ?: 1000f) + spec.stats.armor * 1.1f).roundToInt().toFloat()
        val maxHp = (62f + (spec.stats.armor / 100f) * 38f).roundToInt().toFloat()
        return TrafficPhysicsState(
            id = id, spec = spec, colorHex = colorHex,
            arcDistance = s.arcLength, trackIndex = clampedIdx, laneOffset = laneOffset,
            baseSpeed = baseSpeed, speed = baseSpeed,
            x = x, y = s.y, z = z, vx = s.tx * baseSpeed, vz = s.tz * baseSpeed,
            heading = heading, slopePitch = -asin(s.ty.coerceIn(-0.28f, 0.28f)),
            hp = maxHp, maxHp = maxHp, massKg = massKg
        )
    }

    fun stepStreetTrafficUnit(tc: TrafficPhysicsState, track: BuiltTrack, dt: Float): Boolean {
        val safeDt = dt.coerceIn(0.001f, 0.05f)
        val totalLen = max(10f, track.totalLength)
        val isP2P = track.isPointToPoint
        val halfRoad = track.roadWidth * 0.5f
        var respawned = false

        if (tc.hitCooldown > 0f) tc.hitCooldown = max(0f, tc.hitCooldown - safeDt)
        if (tc.hitFlashTimer > 0f) tc.hitFlashTimer = max(0f, tc.hitFlashTimer - safeDt)
        if (tc.stunTimer > 0f) tc.stunTimer = max(0f, tc.stunTimer - safeDt)

        if (tc.wreckTimer > 0f) {
            tc.wreckTimer = max(0f, tc.wreckTimer - safeDt)
            val damp = exp(-2.2f * safeDt)
            tc.vx *= damp; tc.vz *= damp
            tc.x += tc.vx * safeDt; tc.z += tc.vz * safeDt
            val proj = TrackMath.projectPointToTrack(track, tc.x, tc.z, tc.trackIndex)
            tc.trackIndex = proj.index; tc.y = proj.nearestY
            tc.rolloverAngleZ += 5.4f * safeDt; tc.rolloverAngleX += 2.8f * safeDt
            if (tc.wreckTimer == 0f) {
                tc.arcDistance = if (isP2P) min(totalLen - 120f, max(totalLen * 0.12f, tc.arcDistance + 180f))
                else (tc.arcDistance + 220f) % totalLen
                val pose = sampleTrackAtArcDistance(track, tc.arcDistance, tc.trackIndex)
                tc.trackIndex = pose.index
                tc.lateralShift = 0f; tc.lateralVel = 0f; tc.spinOffset = 0f; tc.spinVel = 0f
                tc.speed = tc.baseSpeed; tc.hp = tc.maxHp
                tc.bumpTiltZ = 0f; tc.bumpRollVel = 0f; tc.bumpPitchX = 0f; tc.bumpPitchVel = 0f
                tc.rolloverAngleZ = 0f; tc.rolloverAngleX = 0f
                tc.x = pose.x + pose.rx * tc.laneOffset; tc.z = pose.z + pose.rz * tc.laneOffset
                val spawnProj = TrackMath.projectPointToTrack(track, tc.x, tc.z, tc.trackIndex)
                tc.y = spawnProj.nearestY
                tc.heading = atan2(pose.tx, pose.tz)
                tc.slopePitch = -asin(spawnProj.ty.coerceIn(-0.28f, 0.28f))
                tc.vx = pose.tx * tc.speed; tc.vz = pose.tz * tc.speed
                respawned = true
            }
            return respawned
        }

        tc.bumpRollVel += (-tc.bumpTiltZ * 42f - tc.bumpRollVel * 7.5f) * safeDt
        tc.bumpTiltZ = (tc.bumpTiltZ + tc.bumpRollVel * safeDt).coerceIn(-0.24f, 0.24f)
        tc.bumpPitchVel += (-tc.bumpPitchX * 44f - tc.bumpPitchVel * 8.2f) * safeDt
        tc.bumpPitchX = (tc.bumpPitchX + tc.bumpPitchVel * safeDt).coerceIn(-0.2f, 0.2f)

        tc.spinVel *= exp(-5.0f * safeDt)
        tc.spinOffset = (tc.spinOffset * exp((if (tc.stunTimer > 0f) -1.4f else -4.2f) * safeDt) + tc.spinVel * safeDt).coerceIn(-1.4f, 1.4f)

        if (tc.stunTimer > 0f) tc.speed = max(3.5f, tc.speed * exp(-1.5f * safeDt))
        else tc.speed += (tc.baseSpeed - tc.speed) * min(1f, 2.2f * safeDt)

        tc.lateralVel *= exp(-4.6f * safeDt)
        tc.lateralShift += tc.lateralVel * safeDt
        if (tc.stunTimer <= 0f) tc.lateralShift *= exp(-2.4f * safeDt)
        val maxShiftLeft = halfRoad + 2.2f - tc.laneOffset
        val maxShiftRight = -(halfRoad + 2.2f) - tc.laneOffset
        if (tc.lateralShift > maxShiftLeft) {
            tc.lateralShift = maxShiftLeft; tc.lateralVel = min(0f, -tc.lateralVel * 0.35f)
        } else if (tc.lateralShift < maxShiftRight) {
            tc.lateralShift = maxShiftRight; tc.lateralVel = max(0f, -tc.lateralVel * 0.35f)
        }

        tc.arcDistance += tc.speed * safeDt
        var wrappedInstant = false
        if (isP2P) {
            if (tc.arcDistance >= totalLen * 0.87f) {
                tc.arcDistance = min(totalLen * 0.6f, totalLen * 0.08f + (tc.id % 5) * 45f)
                tc.lateralShift = 0f; tc.lateralVel = 0f; tc.spinOffset = 0f; tc.spinVel = 0f
                tc.speed = tc.baseSpeed; wrappedInstant = true
            }
        } else {
            tc.arcDistance = ((tc.arcDistance % totalLen) + totalLen) % totalLen
        }

        val pose = sampleTrackAtArcDistance(track, tc.arcDistance, tc.trackIndex)
        tc.trackIndex = pose.index
        val targetX = pose.x + pose.rx * (tc.laneOffset + tc.lateralShift)
        val targetZ = pose.z + pose.rz * (tc.laneOffset + tc.lateralShift)
        if (wrappedInstant) {
            tc.x = targetX; tc.z = targetZ
        } else {
            val posLerp = 1f - exp(-12f * safeDt)
            tc.x += (targetX - tc.x) * posLerp
            tc.z += (targetZ - tc.z) * posLerp
        }
        val proj = TrackMath.projectPointToTrack(track, tc.x, tc.z, tc.trackIndex)
        tc.trackIndex = proj.index
        tc.y = proj.nearestY
        tc.heading = TrackMath.normalizeAngle(atan2(pose.tx, pose.tz) + tc.spinOffset)
        tc.slopePitch = -asin(proj.ty.coerceIn(-0.28f, 0.28f))
        tc.vx = pose.tx * tc.speed + pose.rx * tc.lateralVel
        tc.vz = pose.tz * tc.speed + pose.rz * tc.lateralVel
        tc.wheelSpin += tc.speed * safeDt * 1.3f
        return false
    }

    fun resolveTrafficRacerCollision(tc: TrafficPhysicsState, racer: RacerState): TrafficRacerCollisionResult {
        if (tc.wreckTimer > 0f || racer.wreckTimer > 0f || tc.hitCooldown > 0f) return TrafficRacerCollisionResult()
        if (racer.airHeight > 1.35f) return TrafficRacerCollisionResult()

        val dx = racer.x - tc.x; val dz = racer.z - tc.z
        val distSq = dx * dx + dz * dz
        val minDist = 2.65f
        if (distSq >= minDist * minDist || distSq < 0.0001f) return TrafficRacerCollisionResult()

        val dist = sqrt(distSq)
        val nx = dx / dist; val nz = dz / dist
        val mR = if (racer.massKg > 0f) racer.massKg else 1250f
        val mT = if (tc.massKg > 0f) tc.massKg else 1000f
        val invR = 1f / mR; val invT = 1f / mT; val invSum = invR + invT
        val overlap = minDist - dist
        racer.x += nx * overlap * (invR / invSum); racer.z += nz * overlap * (invR / invSum)
        tc.x -= nx * overlap * (invT / invSum); tc.z -= nz * overlap * (invT / invSum)

        val rvx = racer.vx - tc.vx; val rvz = racer.vz - tc.vz
        val closingNormal = rvx * nx + rvz * nz
        val relSpeed = max(5f, hypot(rvx, rvz))
        val tcFwdX = sin(tc.heading); val tcFwdZ = cos(tc.heading)
        val tcRx = cos(tc.heading); val tcRz = -sin(tc.heading)

        val restitution = 0.65f
        val effectiveClosing = min(-3.5f, closingNormal)
        val j = (-(1f + restitution) * effectiveClosing) / invSum
        racer.vx += nx * j * invR; racer.vz += nz * j * invR
        val racerDrag = min(0.28f, (relSpeed / 45f) * (mT / mR) * 0.24f)
        racer.vx *= 1f - racerDrag; racer.vz *= 1f - racerDrag
        racer.speed = hypot(racer.vx, racer.vz)

        val tcImpX = -nx * j * invT; val tcImpZ = -nz * j * invT
        val tcLatImp = tcImpX * tcRx + tcImpZ * tcRz
        val tcFwdImp = tcImpX * tcFwdX + tcImpZ * tcFwdZ
        val latPushSign = if (tcLatImp != 0f) sign(tcLatImp) else sign(-(nx * tcRx + nz * tcRz)).let { if (it == 0f) 1f else it }
        tc.lateralVel += latPushSign * max(4.5f, min(18f, abs(tcLatImp) * 1.15f + relSpeed * 0.18f))
        tc.lateralShift += latPushSign * 0.35f

        if (tcFwdImp > 2f) {
            tc.speed = min(tc.baseSpeed + 12f, tc.speed + min(8f, tcFwdImp * 0.45f))
            tc.bumpPitchVel -= 3.2f
        } else {
            tc.speed = max(4.5f, tc.speed * 0.62f - min(6f, abs(tcFwdImp) * 0.4f))
            tc.bumpPitchVel += 3.0f
        }
        tc.bumpRollVel += -latPushSign * min(6.0f, 2.5f + relSpeed * 0.14f)
        tc.spinVel += latPushSign * min(4.8f, 1.4f + relSpeed * 0.08f)
        tc.stunTimer = max(tc.stunTimer, min(1.15f, 0.45f + relSpeed * 0.02f))
        tc.hitFlashTimer = 0.24f
        tc.hitCooldown = 0.42f

        val npcDmg = min(85f, max(12f, relSpeed * 1.45f * max(0.75f, mR / mT)))
        tc.hp = max(0f, tc.hp - npcDmg)
        var trafficWrecked = false
        if (tc.hp <= 0f) {
            tc.wreckTimer = 1.65f
            tc.vx = tcFwdX * max(6f, tc.speed * 0.7f) + tcRx * tc.lateralVel
            tc.vz = tcFwdZ * max(6f, tc.speed * 0.7f) + tcRz * tc.lateralVel
            trafficWrecked = true
        }
        val rRx = cos(racer.heading); val rRz = -sin(racer.heading)
        val rLatSign = sign(-(nx * rRx + nz * rRz)).let { if (it == 0f) 1f else it }
        triggerBump(racer, rLatSign, min(1.2f, 0.45f + relSpeed * 0.025f))
        if (relSpeed > 4.5f) racer.cleanRunTime = 0f
        if (relSpeed > 9f) {
            racer.hitStunTimer = max(racer.hitStunTimer, 0.25f)
            applyDamageToRacer(racer, min(18f, relSpeed * 0.45f * min(1.3f, mT / mR)))
        }
        return TrafficRacerCollisionResult(true, relSpeed, trafficWrecked, (racer.x + tc.x) * 0.5f, (racer.z + tc.z) * 0.5f)
    }

    fun applyPoliceTrafficYielding(
        trafficCars: List<TrafficPhysicsState>,
        racers: List<RacerState>,
        track: BuiltTrack,
        dt: Float
    ) {
        if (trafficCars.isEmpty() || racers.isEmpty() || track.samples.isEmpty()) return
        val safeDt = dt.coerceIn(0.001f, 0.05f)
        val totalLen = max(10f, track.totalLength)
        val isP2P = track.isPointToPoint
        val samples = track.samples
        val n = samples.size
        val shoulderLane = max(2.1f, track.roadWidth * 0.5f - 1.35f)

        for (r in racers) {
            if (r.wreckTimer > 0f || Catalog.getBeetleSkin(r.carSpec) != BeetleSkin.POLICE) continue
            val rs = samples[r.trackIndex.coerceIn(0, n - 1)]
            val policeArc = rs.arcLength
            val policeLat = (r.x - rs.x) * rs.rx + (r.z - rs.z) * rs.rz
            for (tc in trafficCars) {
                if (tc.wreckTimer > 0f || tc.stunTimer > 0f) continue
                var arcDelta = tc.arcDistance - policeArc
                if (!isP2P) {
                    if (arcDelta < -totalLen * 0.5f) arcDelta += totalLen
                    else if (arcDelta > totalLen * 0.5f) arcDelta -= totalLen
                }
                if (arcDelta < -6f || arcDelta > 76f) continue
                val tcLat = tc.laneOffset + tc.lateralShift
                val latDiff = tcLat - policeLat
                if (abs(latDiff) > 6.2f) continue
                val yieldDir = if (abs(latDiff) >= 0.45f) (if (latDiff > 0f) 1 else -1) else (if (tcLat >= 0f) 1 else -1)
                val targetLat = yieldDir * shoulderLane
                val targetShift = targetLat - tc.laneOffset
                val shiftDiff = targetShift - tc.lateralShift
                val proximity = 1f - max(0f, arcDelta) / 82f
                val steerForce = (3.4f + proximity * 3.8f) * safeDt
                tc.lateralShift += shiftDiff * min(1f, steerForce)
                tc.lateralVel = (tc.lateralVel + shiftDiff * 4.2f * safeDt).coerceIn(-7.5f, 7.5f)
            }
        }
    }
}
