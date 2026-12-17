package com.example.combatroad.gl

import com.example.combatroad.game.Catalog
import com.example.combatroad.model.*
import kotlin.math.*

enum class WheelStyle {
    STEELIE, BABY_MOON, WHITEWALL, RAT_LUG, DEEP_DISH,
    TURBO_RALLY, FORGED_SPOKE, F40_STAR, RACING_ALLOY,
    MUSCLE_5SPOKE, MUSCLE_5SPOKE_BRONZE,
    TURBO_UNO_ALLOY, WIRE_LOWRIDER, DIAMOND_SUV, MYSTERY_FLOWER, MULTI_SPOKE_EURO
}

data class CarBlueprint(
    val style: CarBodyStyle,
    val wheelStyle: WheelStyle,
    val wheelRadius: Float,
    val wheelWidth: Float,
    val wheelTrackX: Float,
    val frontAxleZ: Float,
    val rearAxleZ: Float,
    val roofY: Float,
    val hoodY: Float,
    val lengthZ: Float,
    val rearWheelWidth: Float = wheelWidth
)

object CarBodyParts {

    fun buildWheelMesh(style: WheelStyle): MeshData {
        val parts = mutableListOf<MeshData>()
        val tireColor = 0xFF14161B.toInt()
        val treadColor = 0xFF1E222B.toInt()
        val rimSilver = 0xFFD4DEE8.toInt()
        val rimGold = 0xFFFACC15.toInt()
        val chrome = 0xFFD8E2EC.toInt()
        val darkMetal = 0xFF334155.toInt()
        val caliperRed = 0xFFDC2626.toInt()

        // Outer rubber sidewall + shoulder chamfer rings
        parts.add(
            MeshBuilder.colorize(
                MeshBuilder.transformMesh(
                    MeshBuilder.createCylinder(0.36f, 0.36f, 0.25f, 18, capped = true),
                    rz = PI.toFloat() * 0.5f
                ),
                tireColor
            )
        )
        parts.add(
            MeshBuilder.colorize(
                MeshBuilder.transformMesh(
                    MeshBuilder.createCylinder(0.345f, 0.345f, 0.29f, 18, capped = true),
                    rz = PI.toFloat() * 0.5f
                ),
                treadColor
            )
        )

        // Vintage whitewall stripe
        if (style == WheelStyle.WHITEWALL || style == WheelStyle.WIRE_LOWRIDER) {
            parts.add(
                MeshBuilder.colorize(
                    MeshBuilder.transformMesh(
                        MeshBuilder.createCylinder(0.292f, 0.292f, 0.296f, 18, capped = true),
                        rz = PI.toFloat() * 0.5f
                    ),
                    0xFFF1F5F9.toInt()
                )
            )
            if (style == WheelStyle.WIRE_LOWRIDER) {
                parts.add(
                    MeshBuilder.colorize(
                        MeshBuilder.transformMesh(
                            MeshBuilder.createCylinder(0.258f, 0.258f, 0.300f, 18, capped = true),
                            rz = PI.toFloat() * 0.5f
                        ),
                        tireColor
                    )
                )
            }
        }

        // Raised white-letter / muscle sidewall accent ring
        if (style == WheelStyle.MUSCLE_5SPOKE) {
            parts.add(
                MeshBuilder.colorize(
                    MeshBuilder.transformMesh(
                        MeshBuilder.createCylinder(0.312f, 0.312f, 0.258f, 18, capped = true),
                        rz = PI.toFloat() * 0.5f
                    ),
                    0xFFE2E8F0.toInt()
                )
            )
            parts.add(
                MeshBuilder.colorize(
                    MeshBuilder.transformMesh(
                        MeshBuilder.createCylinder(0.288f, 0.288f, 0.264f, 18, capped = true),
                        rz = PI.toFloat() * 0.5f
                    ),
                    tireColor
                )
            )
        }

        // Rim barrel & face color
        val dishRadius = when (style) {
            WheelStyle.DEEP_DISH -> 0.25f
            WheelStyle.BABY_MOON, WheelStyle.STEELIE -> 0.21f
            WheelStyle.FORGED_SPOKE, WheelStyle.RACING_ALLOY, WheelStyle.F40_STAR,
            WheelStyle.MULTI_SPOKE_EURO, WheelStyle.DIAMOND_SUV -> 0.255f
            WheelStyle.MUSCLE_5SPOKE, WheelStyle.MUSCLE_5SPOKE_BRONZE, WheelStyle.TURBO_UNO_ALLOY -> 0.245f
            WheelStyle.WIRE_LOWRIDER, WheelStyle.MYSTERY_FLOWER -> 0.235f
            else -> 0.23f
        }
        val dishColor = when (style) {
            WheelStyle.STEELIE -> 0xFF475569.toInt()
            WheelStyle.RAT_LUG -> 0xFF991B1B.toInt()
            WheelStyle.DEEP_DISH -> 0xFF1F242D.toInt()
            WheelStyle.TURBO_RALLY, WheelStyle.TURBO_UNO_ALLOY -> 0xFFE2E8F0.toInt()
            WheelStyle.BABY_MOON -> 0xFFE6ECF2.toInt()
            WheelStyle.MYSTERY_FLOWER -> 0xFF06B6D4.toInt()
            else -> rimSilver
        }

        val isSportySpoke = style in listOf(
            WheelStyle.FORGED_SPOKE,
            WheelStyle.RACING_ALLOY,
            WheelStyle.F40_STAR,
            WheelStyle.DEEP_DISH,
            WheelStyle.MUSCLE_5SPOKE,
            WheelStyle.MUSCLE_5SPOKE_BRONZE,
            WheelStyle.DIAMOND_SUV,
            WheelStyle.MULTI_SPOKE_EURO,
            WheelStyle.WIRE_LOWRIDER,
            WheelStyle.MYSTERY_FLOWER
        )

        // Inner dark brake rotor barrel on sporty wheels
        if (isSportySpoke) {
            val barrelOuterCol = when (style) {
                WheelStyle.MYSTERY_FLOWER -> 0xFF84CC16.toInt()
                else -> chrome
            }
            val barrelInnerCol = when (style) {
                WheelStyle.MYSTERY_FLOWER -> 0xFF06B6D4.toInt()
                WheelStyle.WIRE_LOWRIDER -> 0xFF475569.toInt()
                else -> 0xFF1A202C.toInt()
            }
            parts.add(
                MeshBuilder.colorize(
                    MeshBuilder.transformMesh(
                        MeshBuilder.createCylinder(dishRadius, dishRadius, 0.305f, 16, capped = true),
                        rz = PI.toFloat() * 0.5f
                    ),
                    barrelOuterCol
                )
            )
            parts.add(
                MeshBuilder.colorize(
                    MeshBuilder.transformMesh(
                        MeshBuilder.createCylinder(dishRadius * 0.86f, dishRadius * 0.86f, 0.312f, 16, capped = true),
                        rz = PI.toFloat() * 0.5f
                    ),
                    barrelInnerCol
                )
            )
            if (style != WheelStyle.WIRE_LOWRIDER && style != WheelStyle.MYSTERY_FLOWER) {
                parts.add(
                    MeshBuilder.colorize(
                        MeshBuilder.transformMesh(
                            MeshBuilder.createBox(0.24f, 0.11f, 0.09f),
                            ty = 0.06f, tz = 0.11f
                        ),
                        caliperRed
                    )
                )
            }
            val spokeCount = when (style) {
                WheelStyle.WIRE_LOWRIDER -> 12
                WheelStyle.MULTI_SPOKE_EURO -> 10
                WheelStyle.F40_STAR, WheelStyle.MUSCLE_5SPOKE, WheelStyle.MUSCLE_5SPOKE_BRONZE,
                WheelStyle.DIAMOND_SUV, WheelStyle.MYSTERY_FLOWER -> 5
                else -> 6
            }
            val spokeCol = when (style) {
                WheelStyle.DEEP_DISH -> rimGold
                WheelStyle.MUSCLE_5SPOKE -> 0xFF2B313B.toInt()
                WheelStyle.MUSCLE_5SPOKE_BRONZE -> 0xFF9A7B4F.toInt()
                WheelStyle.WIRE_LOWRIDER -> chrome
                WheelStyle.DIAMOND_SUV -> 0xFFD8E2EC.toInt()
                WheelStyle.MYSTERY_FLOWER -> 0xFFF97316.toInt()
                WheelStyle.MULTI_SPOKE_EURO -> 0xFFE2E8F0.toInt()
                else -> rimSilver
            }
            val spokeThickness = when (style) {
                WheelStyle.WIRE_LOWRIDER -> 0.022f
                WheelStyle.MULTI_SPOKE_EURO -> 0.032f
                WheelStyle.MYSTERY_FLOWER -> 0.088f
                WheelStyle.DIAMOND_SUV -> 0.072f
                else -> 0.062f
            }
            val radialSpoke = MeshBuilder.transformMesh(
                MeshBuilder.createTaperedBox(0.302f, dishRadius * 0.90f, spokeThickness, 0.90f, 0.65f),
                ty = dishRadius * 0.45f
            )
            for (k in 0 until spokeCount) {
                val ang = k * (PI.toFloat() * 2f / spokeCount)
                parts.add(
                    MeshBuilder.colorize(
                        MeshBuilder.transformMesh(radialSpoke, rx = ang),
                        spokeCol
                    )
                )
            }
        } else {
            // Classic steelie / baby moon / turbo Uno Speedline wheel
            parts.add(
                MeshBuilder.colorize(
                    MeshBuilder.transformMesh(
                        MeshBuilder.createCylinder(dishRadius, dishRadius, 0.304f, 18, capped = true),
                        rz = PI.toFloat() * 0.5f
                    ),
                    dishColor
                )
            )
            parts.add(
                MeshBuilder.colorize(
                    MeshBuilder.transformMesh(
                        MeshBuilder.createCylinder(dishRadius * 0.88f, dishRadius * 0.88f, 0.308f, 18, capped = true),
                        rz = PI.toFloat() * 0.5f
                    ),
                    if (style == WheelStyle.BABY_MOON) 0xFFE2E8F0.toInt() else dishColor
                )
            )
            if (style == WheelStyle.TURBO_UNO_ALLOY) {
                // Iconic Speedline perimeter cooling holes on Uno Turbo i.e. alloy wheel!
                for (k in 0 until 12) {
                    val ang = k * (PI.toFloat() * 2f / 12f)
                    val hy = cos(ang) * dishRadius * 0.72f
                    val hz = sin(ang) * dishRadius * 0.72f
                    parts.add(
                        MeshBuilder.colorize(
                            MeshBuilder.transformMesh(
                                MeshBuilder.createCylinder(0.022f, 0.022f, 0.318f, 8, capped = true),
                                ty = hy, tz = hz, rz = PI.toFloat() * 0.5f
                            ),
                            0xFF1A202C.toInt()
                        )
                    )
                }
            }
            if (style == WheelStyle.BABY_MOON || style == WheelStyle.WHITEWALL) {
                for (side in floatArrayOf(-1f, 1f)) {
                    parts.add(
                        MeshBuilder.colorize(
                            MeshBuilder.transformMesh(
                                MeshBuilder.createSphere(0.145f, 14, 10),
                                tx = side * 0.115f, sx = 0.42f
                            ),
                            chrome
                        )
                    )
                }
            }
        }

        // Center hub cap / lug nut (omitted on smooth chrome Baby Moon / Whitewall hubcaps)
        if (style != WheelStyle.BABY_MOON && style != WheelStyle.WHITEWALL) {
            val hubCol = when (style) {
                WheelStyle.RAT_LUG -> 0xFFF59E0B.toInt()
                WheelStyle.TURBO_UNO_ALLOY -> 0xFFDC2626.toInt()
                WheelStyle.MYSTERY_FLOWER -> 0xFFF97316.toInt()
                WheelStyle.MUSCLE_5SPOKE, WheelStyle.MUSCLE_5SPOKE_BRONZE, WheelStyle.WIRE_LOWRIDER -> chrome
                else -> darkMetal
            }
            parts.add(
                MeshBuilder.colorize(
                    MeshBuilder.transformMesh(
                        MeshBuilder.createCylinder(0.072f, 0.072f, 0.328f, 12, capped = true),
                        rz = PI.toFloat() * 0.5f
                    ),
                    hubCol
                )
            )
        }
        return MeshBuilder.merge(parts, forceColors = true)
    }

    /**
     * Builds full Horizon Chase extruded bodywork & iconic vehicle accessories per CarSpec.
     */
    fun assembleCarGeometry(
        spec: CarSpec,
        bodyParts: MutableList<MeshData>,
        trimParts: MutableList<MeshData>,
        headParts: MutableList<MeshData>,
        tailParts: MutableList<MeshData>,
        chromeParts: MutableList<MeshData> = mutableListOf(),
        amberParts: MutableList<MeshData> = mutableListOf(),
        extraDecals: MutableList<Pair<Int, MeshData>> = mutableListOf()
    ): CarBlueprint {
        val p = spec.primaryHex
        val s = spec.secondaryHex
        val a = spec.accentHex
        val glass = 0xFF132032.toInt()
        val darkTrim = 0xFF181C24.toInt()
        val chrome = 0xFFD8E2EC.toInt()
        val gold = 0xFFFACC15.toInt()

        val wheelWellDark = 0xFF0A0D12.toInt()
        val grilleDark = 0xFF0C1016.toInt()

        fun addBody(m: MeshData, col: Int, tx: Float = 0f, ty: Float = 0f, tz: Float = 0f, rx: Float = 0f, ry: Float = 0f, rz: Float = 0f) {
            bodyParts.add(MeshBuilder.colorize(MeshBuilder.transformMesh(m, tx, ty, tz, rx, ry, rz), col))
        }
        fun addTrim(m: MeshData, col: Int, tx: Float = 0f, ty: Float = 0f, tz: Float = 0f, rx: Float = 0f, ry: Float = 0f, rz: Float = 0f) {
            trimParts.add(MeshBuilder.colorize(MeshBuilder.transformMesh(m, tx, ty, tz, rx, ry, rz), col))
        }
        fun addChrome(m: MeshData, col: Int = chrome, tx: Float = 0f, ty: Float = 0f, tz: Float = 0f, rx: Float = 0f, ry: Float = 0f, rz: Float = 0f) {
            chromeParts.add(MeshBuilder.colorize(MeshBuilder.transformMesh(m, tx, ty, tz, rx, ry, rz), col))
        }
        fun addHead(m: MeshData, col: Int, tx: Float = 0f, ty: Float = 0f, tz: Float = 0f, rx: Float = 0f, ry: Float = 0f, rz: Float = 0f) {
            headParts.add(MeshBuilder.colorize(MeshBuilder.transformMesh(m, tx, ty, tz, rx, ry, rz), col))
        }
        fun addTail(m: MeshData, col: Int, tx: Float = 0f, ty: Float = 0f, tz: Float = 0f, rx: Float = 0f, ry: Float = 0f, rz: Float = 0f) {
            tailParts.add(MeshBuilder.colorize(MeshBuilder.transformMesh(m, tx, ty, tz, rx, ry, rz), col))
        }
        fun addAmber(m: MeshData, col: Int = 0xFFF59E0B.toInt(), tx: Float = 0f, ty: Float = 0f, tz: Float = 0f, rx: Float = 0f, ry: Float = 0f, rz: Float = 0f) {
            amberParts.add(MeshBuilder.colorize(MeshBuilder.transformMesh(m, tx, ty, tz, rx, ry, rz), col))
        }

        fun addWheelWellArchTrim(frontZ: Float, rearZ: Float, wheelR: Float, trackX: Float, bodyW: Float, flareCol: Int = darkTrim) {
            val linerX = (trackX - 0.16f).coerceAtMost(bodyW * 0.5f - 0.04f)
            for (side in floatArrayOf(-1f, 1f)) {
                for (wz in floatArrayOf(frontZ, rearZ)) {
                    addTrim(
                        MeshBuilder.createCylinder(wheelR + 0.06f, wheelR + 0.06f, 0.34f, 14),
                        wheelWellDark,
                        tx = side * linerX, ty = wheelR + 0.01f, tz = wz,
                        rz = PI.toFloat() * 0.5f
                    )
                    addTrim(
                        MeshBuilder.createCylinder(wheelR + 0.075f, wheelR + 0.075f, 0.06f, 14),
                        flareCol,
                        tx = side * (bodyW * 0.5f - 0.01f), ty = wheelR + 0.02f, tz = wz,
                        rz = PI.toFloat() * 0.5f
                    )
                }
            }
        }

        fun addFramedCabin(
            widthBot: Float,
            widthTop: Float,
            height: Float,
            lenBot: Float,
            lenTop: Float,
            centerY: Float,
            centerZ: Float,
            roofCapCol: Int = p,
            pillarCol: Int = p
        ) {
            val taperX = (widthTop / widthBot).coerceIn(0.65f, 0.96f)
            val taperZ = (lenTop / lenBot).coerceIn(0.62f, 0.96f)
            // Recessed glass block
            addTrim(MeshBuilder.createTaperedBox(widthBot, height, lenBot, taperX, taperZ), glass, ty = centerY, tz = centerZ)
            // Painted roof cap sitting cleanly on top
            addBody(
                MeshBuilder.createBox(widthTop + 0.04f, 0.045f, lenTop + 0.04f),
                roofCapCol,
                ty = centerY + height * 0.5f + 0.012f,
                tz = centerZ
            )
            // Symmetrical front A-pillars & rear C-pillars framing glass corners
            val xMid = (widthBot + widthTop) * 0.25f
            val aZ = centerZ + (lenBot + lenTop) * 0.25f
            val cZ = centerZ - (lenBot + lenTop) * 0.25f
            val aSlope = atan2((lenBot - lenTop) * 0.5f, height)
            val cSlope = -atan2((lenBot - lenTop) * 0.5f, height)
            val sideTilt = atan2((widthBot - widthTop) * 0.5f, height)
            for (side in floatArrayOf(-1f, 1f)) {
                addBody(
                    MeshBuilder.createBox(0.055f, hypot(height, (lenBot - lenTop) * 0.5f) * 0.98f, 0.065f),
                    pillarCol,
                    tx = side * xMid, ty = centerY, tz = aZ,
                    rx = -aSlope, rz = side * sideTilt
                )
                addBody(
                    MeshBuilder.createBox(0.065f, hypot(height, (lenBot - lenTop) * 0.5f) * 0.98f, 0.11f),
                    pillarCol,
                    tx = side * xMid, ty = centerY, tz = cZ,
                    rx = -cSlope, rz = side * sideTilt
                )
                // B-pillar vertical divider
                addTrim(
                    MeshBuilder.createBox(0.042f, height * 0.94f, 0.068f),
                    darkTrim,
                    tx = side * xMid, ty = centerY, tz = centerZ + 0.04f,
                    rz = side * sideTilt
                )
            }
        }

        fun addDualExhausts(y: Float, z: Float, spanX: Float, twinPerSide: Boolean = false) {
            val xs = if (twinPerSide) floatArrayOf(-spanX, -spanX + 0.14f, spanX - 0.14f, spanX) else floatArrayOf(-spanX, spanX)
            for (ex in xs) {
                addTrim(MeshBuilder.createCylinder(0.058f, 0.058f, 0.22f, 10), chrome, tx = ex, ty = y, tz = z, rx = PI.toFloat() * 0.5f)
            }
        }

        fun addSideMirrors(wHalf: Float, y: Float, z: Float, col: Int = p) {
            for (side in floatArrayOf(-1f, 1f)) {
                addBody(MeshBuilder.createBox(0.16f, 0.09f, 0.13f), col, tx = side * (wHalf + 0.06f), ty = y, tz = z)
            }
        }

        fun addRearWing(width: Float, heightY: Float, zPos: Float, wingCol: Int = s, swanNeck: Boolean = false) {
            addBody(MeshBuilder.createTaperedBox(width, 0.075f, 0.36f, 0.96f, 0.88f), wingCol, ty = heightY, tz = zPos, rx = -0.08f)
            // Endplates
            for (side in floatArrayOf(-1f, 1f)) {
                addBody(MeshBuilder.createBox(0.045f, 0.22f, 0.42f), wingCol, tx = side * (width * 0.5f), ty = heightY, tz = zPos)
                val strutY = if (swanNeck) heightY - 0.14f else heightY - 0.16f
                addTrim(MeshBuilder.createBox(0.06f, 0.30f, 0.18f), darkTrim, tx = side * (width * 0.28f), ty = strutY, tz = zPos + 0.02f)
            }
        }

        val beetleSkin = Catalog.getBeetleSkin(spec)
        val fordGtSkin = Catalog.getFordGtSkin(spec)

        return when (spec.bodyStyle) {
            CarBodyStyle.OPENWHEEL, CarBodyStyle.WINGCAR -> {
                val isWing = spec.bodyStyle == CarBodyStyle.WINGCAR
                // Sculpted F1 monocoque side silhouette
                val f1Profile = listOf(
                    2.25f to 0.24f, 2.25f to 0.36f, 1.35f to 0.54f, 0.35f to 0.68f,
                    -0.35f to 0.72f, -1.05f to 0.92f, -1.85f to 0.64f, -2.18f to 0.42f, -2.18f to 0.20f
                )
                addBody(MeshBuilder.createExtrudedProfile(f1Profile, 0.76f, topTaperX = 0.22f), p)
                // Sidepods + floor plank
                addBody(MeshBuilder.createTaperedBox(1.56f, 0.32f, 1.88f, 0.86f, 0.82f), s, ty = 0.40f, tz = -0.22f)
                addTrim(MeshBuilder.createBox(1.62f, 0.07f, 3.65f), darkTrim, ty = 0.18f, tz = -0.1f)
                // Front multi-element wing + endplates
                addBody(MeshBuilder.createBox(2.04f, 0.06f, 0.48f), a, ty = 0.22f, tz = 2.18f)
                for (side in floatArrayOf(-1f, 1f)) {
                    addBody(MeshBuilder.createBox(0.05f, 0.22f, 0.52f), p, tx = side * 1.01f, ty = 0.28f, tz = 2.16f)
                }
                // Halo cockpit guard + airbox + helmet
                addTrim(MeshBuilder.createTorus(0.32f, 0.042f, 8, 16), darkTrim, ty = 0.76f, tz = 0.22f, rx = PI.toFloat() * 0.5f)
                addBody(MeshBuilder.createSphere(0.19f, 10, 8), a, ty = 0.74f, tz = 0.04f)
                addTrim(MeshBuilder.createBox(0.24f, 0.07f, 0.14f), glass, ty = 0.76f, tz = 0.18f)
                // High rear wing + shark fin (WingCar gets extra double-deck wing)
                addBody(MeshBuilder.createBox(0.05f, 0.44f, 0.85f), s, ty = 0.92f, tz = -1.35f)
                addRearWing(if (isWing) 2.02f else 1.88f, if (isWing) 1.14f else 1.04f, -2.06f, wingCol = p, swanNeck = true)
                if (isWing) {
                    addBody(MeshBuilder.createBox(1.94f, 0.06f, 0.26f), a, ty = 0.86f, tz = -2.04f)
                }
                addHead(MeshBuilder.createBox(0.22f, 0.06f, 0.08f), 0xFFFFFFFF.toInt(), ty = 0.38f, tz = 2.26f)
                addTail(MeshBuilder.createBox(0.18f, 0.16f, 0.08f), 0xFFEF4444.toInt(), ty = 0.38f, tz = -2.20f)
                CarBlueprint(spec.bodyStyle, WheelStyle.RACING_ALLOY, 0.39f, 0.36f, 1.05f, 1.62f, -1.48f, 1.06f, 0.56f, 4.45f)
            }

            CarBodyStyle.FORDGT -> {
                val era = when (fordGtSkin) {
                    FordGtSkin.GT05_MARK4_RED, FordGtSkin.GT06_GULF_01 -> FordGtEra.GT_05
                    FordGtSkin.GT21_HERITAGE_98, FordGtSkin.GT21_MIDNIGHT_21 -> FordGtEra.GT_2021
                    else -> FordGtEra.GT40_66
                }
                // Low, sweeping Le Mans silhouette
                val gtProfile = listOf(
                    2.18f to 0.26f, 2.16f to 0.46f, 1.65f to 0.66f, 0.88f to 0.72f,
                    0.22f to 1.08f, -0.78f to 1.08f, -1.68f to 0.82f, -2.18f to 0.72f, -2.22f to 0.28f
                )
                addBody(MeshBuilder.createExtrudedProfile(gtProfile, 1.98f, topTaperX = 0.18f), p)
                addWheelWellArchTrim(1.48f, -1.44f, 0.37f, 1.00f, 1.98f, darkTrim)
                addTrim(MeshBuilder.createBox(2.04f, 0.10f, 4.48f), darkTrim, ty = 0.24f)
                addTrim(MeshBuilder.createBox(1.52f, 0.14f, 0.10f), grilleDark, ty = 0.36f, tz = 2.17f)
                // Framed teardrop canopy glass
                addFramedCabin(1.40f, 1.02f, 0.35f, 1.72f, 1.18f, 0.91f, -0.14f, roofCapCol = p, pillarCol = p)
                // Sunken twin hood nostrils
                addTrim(MeshBuilder.createBox(0.32f, 0.08f, 0.52f), darkTrim, tx = -0.34f, ty = 0.68f, tz = 1.38f, rx = 0.12f)
                addTrim(MeshBuilder.createBox(0.32f, 0.08f, 0.52f), darkTrim, tx = 0.34f, ty = 0.68f, tz = 1.38f, rx = 0.12f)
                if (era == FordGtEra.GT_2021) {
                    // Iconic 2021 hollow flying buttresses + active rear wing + twin high exhausts
                    for (side in floatArrayOf(-1f, 1f)) {
                        addBody(MeshBuilder.createBox(0.18f, 0.12f, 1.15f), s, tx = side * 0.74f, ty = 0.94f, tz = -1.24f, rx = -0.16f)
                    }
                    addRearWing(1.86f, 1.02f, -2.06f, wingCol = s, swanNeck = false)
                    addDualExhausts(0.60f, -2.22f, 0.14f)
                } else {
                    // Classic 1966 Mk II / 2005 ducktail + rear intake snorkels
                    addBody(MeshBuilder.createTaperedBox(1.82f, 0.18f, 0.32f, 0.94f, 0.7f), p, ty = 0.80f, tz = -2.14f, rx = -0.25f)
                    addTrim(MeshBuilder.createBox(0.20f, 0.18f, 0.45f), s, tx = -0.78f, ty = 0.74f, tz = -1.18f)
                    addTrim(MeshBuilder.createBox(0.20f, 0.18f, 0.45f), s, tx = 0.78f, ty = 0.74f, tz = -1.18f)
                    addDualExhausts(0.32f, -2.24f, 0.18f)
                }
                addSideMirrors(0.99f, 0.74f, 0.48f, p)
                for (side in floatArrayOf(-1f, 1f)) {
                    // Sloped front headlamp pods flush on fender contour
                    addTrim(MeshBuilder.createBox(0.32f, 0.09f, 0.24f), grilleDark, tx = side * 0.66f, ty = 0.51f, tz = 1.98f, rx = 0.34f, ry = side * 0.10f)
                    addHead(MeshBuilder.createBox(0.26f, 0.06f, 0.18f), 0xFFFFFBEB.toInt(), tx = side * 0.66f, ty = 0.525f, tz = 1.99f, rx = 0.34f, ry = side * 0.10f)
                    // Iconic large round Ford GT taillights with chrome rings
                    addChrome(MeshBuilder.createCylinder(0.135f, 0.135f, 0.06f, 14), chrome, tx = side * 0.66f, ty = 0.56f, tz = -2.21f, rx = PI.toFloat() * 0.5f)
                    addTail(MeshBuilder.createCylinder(0.112f, 0.112f, 0.05f, 14), 0xFFEF4444.toInt(), tx = side * 0.66f, ty = 0.56f, tz = -2.23f, rx = PI.toFloat() * 0.5f)
                }
                val wStyle = if (era == FordGtEra.GT40_66) WheelStyle.DEEP_DISH else WheelStyle.FORGED_SPOKE
                CarBlueprint(spec.bodyStyle, wStyle, 0.37f, 0.32f, 1.00f, 1.48f, -1.44f, 1.10f, 0.70f, 4.42f)
            }

            CarBodyStyle.HYPER, CarBodyStyle.AGERAR, CarBodyStyle.TRACKCAR, CarBodyStyle.GT, CarBodyStyle.NSX, CarBodyStyle.FUTURE -> {
                val isFuture = spec.bodyStyle == CarBodyStyle.FUTURE
                val isF40 = spec.id.contains("f40", ignoreCase = true) || spec.bodyStyle == CarBodyStyle.SPORT
                val isPorscheGt3 = spec.id.contains("911", ignoreCase = true) || spec.id.contains("gt3", ignoreCase = true) || spec.bodyStyle == CarBodyStyle.GT
                val superProfile = listOf(
                    2.22f to 0.24f, 2.24f to 0.42f, 1.55f to 0.68f, 0.85f to 0.74f,
                    0.18f to 1.14f, -0.78f to 1.14f, -1.58f to 0.84f, -2.18f to 0.78f, -2.20f to 0.26f
                )
                addBody(MeshBuilder.createExtrudedProfile(superProfile, 2.02f, topTaperX = 0.18f), p)
                addWheelWellArchTrim(1.48f, -1.44f, 0.37f, 1.01f, 2.02f, darkTrim)
                // Aggressive front splitter, lower intake grille, side skirts & rear venturi diffuser
                addTrim(MeshBuilder.createBox(2.08f, 0.08f, 0.36f), darkTrim, ty = 0.22f, tz = 2.16f)
                addTrim(MeshBuilder.createBox(1.58f, 0.14f, 0.10f), grilleDark, ty = 0.33f, tz = 2.22f)
                addTrim(MeshBuilder.createBox(2.08f, 0.11f, 3.2f), darkTrim, ty = 0.25f, tz = -0.1f)
                addFramedCabin(1.50f, 1.10f, 0.36f, 1.76f, 1.24f, 0.96f, -0.16f, roofCapCol = p, pillarCol = p)
                // Side air intake blades (R8 / NSX / Agera style)
                addTrim(MeshBuilder.createBox(0.08f, 0.34f, 0.78f), s, tx = -1.03f, ty = 0.56f, tz = -0.55f)
                addTrim(MeshBuilder.createBox(0.08f, 0.34f, 0.78f), s, tx = 1.03f, ty = 0.56f, tz = -0.55f)
                addSideMirrors(1.01f, 0.78f, 0.54f, s)

                if (spec.bodyStyle == CarBodyStyle.AGERAR) {
                    // Roof snorkel + Koenigsegg dihedral wing
                    addTrim(MeshBuilder.createBox(0.28f, 0.18f, 0.95f), darkTrim, ty = 1.18f, tz = -0.82f)
                    addRearWing(1.94f, 1.16f, -2.02f, wingCol = a, swanNeck = true)
                } else if (isF40) {
                    // Iconic Ferrari F40 integrated box wing + black rub strip + triple center exhaust + rear grille
                    addRearWing(2.00f, 1.12f, -2.08f, wingCol = p, swanNeck = false)
                    addTrim(MeshBuilder.createBox(2.04f, 0.045f, 4.44f), darkTrim, ty = 0.42f, tz = 0.02f)
                    addTrim(MeshBuilder.createBox(1.78f, 0.24f, 0.08f), grilleDark, ty = 0.62f, tz = -2.18f)
                    addTrim(MeshBuilder.createCylinder(0.055f, 0.055f, 0.22f, 10), chrome, tx = 0f, ty = 0.34f, tz = -2.22f, rx = PI.toFloat() * 0.5f)
                    addDualExhausts(0.34f, -2.22f, 0.13f)
                } else {
                    addRearWing(1.90f, 1.14f, -2.04f, wingCol = s, swanNeck = isPorscheGt3)
                    addDualExhausts(0.34f, -2.22f, 0.54f, twinPerSide = true)
                }

                if (isFuture) {
                    // Rimac Nevera full-width cyan LED lightblades embedded on front & rear
                    addTrim(MeshBuilder.createBox(1.88f, 0.10f, 0.10f), grilleDark, ty = 0.44f, tz = 2.16f)
                    addHead(MeshBuilder.createBox(1.82f, 0.055f, 0.08f), 0xFF22D3EE.toInt(), ty = 0.44f, tz = 2.185f)
                    addTrim(MeshBuilder.createBox(1.88f, 0.12f, 0.08f), grilleDark, ty = 0.66f, tz = -2.19f)
                    addTail(MeshBuilder.createBox(1.82f, 0.065f, 0.07f), 0xFFF43F5E.toInt(), ty = 0.66f, tz = -2.215f)
                } else {
                    val headCol = if (spec.bodyStyle == CarBodyStyle.HYPER || spec.bodyStyle == CarBodyStyle.AGERAR) 0xFFBAE6FD.toInt() else 0xFFFFFBEB.toInt()
                    for (side in floatArrayOf(-1f, 1f)) {
                        // Sloped front headlamp pods seated cleanly on front fenders (no floating!)
                        addTrim(MeshBuilder.createBox(0.36f, 0.09f, 0.28f), grilleDark, tx = side * 0.68f, ty = 0.50f, tz = 2.00f, rx = 0.34f, ry = side * 0.12f)
                        addHead(MeshBuilder.createBox(0.30f, 0.06f, 0.22f), headCol, tx = side * 0.68f, ty = 0.515f, tz = 2.01f, rx = 0.34f, ry = side * 0.12f)
                    }
                    when {
                        isF40 -> {
                            // Iconic Ferrari F40 4 round rear taillights (2 per side) + inner amber turn circles
                            for (side in floatArrayOf(-1f, 1f)) {
                                for (rxOff in floatArrayOf(0.56f, 0.76f)) {
                                    addTrim(MeshBuilder.createCylinder(0.085f, 0.085f, 0.06f, 12), darkTrim, tx = side * rxOff, ty = 0.62f, tz = -2.20f, rx = PI.toFloat() * 0.5f)
                                    addTail(MeshBuilder.createCylinder(0.068f, 0.068f, 0.05f, 12), 0xFFEF4444.toInt(), tx = side * rxOff, ty = 0.62f, tz = -2.22f, rx = PI.toFloat() * 0.5f)
                                }
                            }
                        }
                        isPorscheGt3 -> {
                            // Porsche 911 GT3 RS full-width slim LED rear lightbar
                            addTrim(MeshBuilder.createBox(1.80f, 0.10f, 0.07f), darkTrim, ty = 0.66f, tz = -2.19f)
                            addTail(MeshBuilder.createBox(1.74f, 0.052f, 0.06f), 0xFFEF4444.toInt(), ty = 0.66f, tz = -2.215f)
                        }
                        else -> {
                            for (side in floatArrayOf(-1f, 1f)) {
                                addTrim(MeshBuilder.createBox(0.54f, 0.12f, 0.08f), grilleDark, tx = side * 0.64f, ty = 0.66f, tz = -2.19f, ry = -side * 0.08f)
                                addTail(MeshBuilder.createBox(0.48f, 0.08f, 0.06f), 0xFFEF4444.toInt(), tx = side * 0.64f, ty = 0.66f, tz = -2.215f, ry = -side * 0.08f)
                            }
                        }
                    }
                }
                val ws = if (isF40) WheelStyle.F40_STAR else WheelStyle.FORGED_SPOKE
                CarBlueprint(spec.bodyStyle, ws, 0.37f, 0.31f, 1.01f, 1.48f, -1.44f, 1.14f, 0.74f, 4.46f)
            }

            CarBodyStyle.BEETLE -> {
                val isRat = beetleSkin == BeetleSkin.RAT_ROD
                val brightCol = if (isRat) darkTrim else chrome

                // 1. Lower Beetle Body Tub + Waterfall Hood + Rear Engine Decklid (mates cleanly with CabinBuilder beltline)
                val fuscaLowerRibs = listOf(
                    MeshBuilder.FuselageRib(-1.90f, 0.30f, 0.54f, 0.60f, 0.40f, 0.48f, 0.36f),
                    MeshBuilder.FuselageRib(-1.72f, 0.28f, 0.72f, 0.85f, 0.50f, 0.60f, 0.48f),
                    MeshBuilder.FuselageRib(-1.40f, 0.26f, 0.82f, 1.05f, 0.56f, 0.65f, 0.51f),
                    MeshBuilder.FuselageRib(-1.14f, 0.26f, 0.96f, 1.12f, 0.58f, 0.67f, 0.50f),
                    MeshBuilder.FuselageRib(-0.88f, 0.25f, 0.91f, 0.93f, 0.60f, 0.68f, 0.54f),
                    MeshBuilder.FuselageRib(-0.34f, 0.25f, 0.88f, 0.88f, 0.60f, 0.68f, 0.55f),
                    MeshBuilder.FuselageRib(0.36f, 0.25f, 0.88f, 0.88f, 0.59f, 0.67f, 0.54f),
                    MeshBuilder.FuselageRib(0.58f, 0.26f, 0.87f, 0.94f, 0.58f, 0.65f, 0.53f),
                    MeshBuilder.FuselageRib(0.74f, 0.26f, 0.86f, 0.945f, 0.56f, 0.63f, 0.51f),
                    MeshBuilder.FuselageRib(1.02f, 0.26f, 0.80f, 0.90f, 0.52f, 0.59f, 0.45f),
                    MeshBuilder.FuselageRib(1.38f, 0.27f, 0.68f, 0.78f, 0.46f, 0.53f, 0.38f),
                    MeshBuilder.FuselageRib(1.70f, 0.29f, 0.54f, 0.62f, 0.38f, 0.44f, 0.28f),
                    MeshBuilder.FuselageRib(1.90f, 0.32f, 0.42f, 0.47f, 0.30f, 0.34f, 0.20f)
                )
                addBody(MeshBuilder.createLoftedRibs(fuscaLowerRibs), p)

                // Police white door contrasting panels
                if (beetleSkin == BeetleSkin.POLICE) {
                    addBody(MeshBuilder.createBox(1.37f, 0.50f, 0.92f), 0xFFF1F5F9.toInt(), ty = 0.61f, tz = 0.04f)
                }

                // 2. Watertight Rounded Beetle Greenhouse + Arched Roof + Symmetrical A, B, C Pillars + Quebra-Vento
                val collector = CarMeshCollector(
                    bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts,
                    p, darkTrim, brightCol
                )
                CabinBuilder.assembleCabin(
                    CabinSpec(
                        zFrontBot = 0.58f, yFrontBot = 0.925f, wFrontBot = 0.590f,
                        zFrontTop = 0.32f, yFrontTop = 1.385f, wFrontTop = 0.485f,
                        zRearBot = -1.10f, yRearBot = 1.015f, wRearBot = 0.575f,
                        zRearTop = -0.78f, yRearTop = 1.365f, wRearTop = 0.480f,
                        midRoofZ = -0.18f, midRoofY = 1.445f, midRoofW = 0.505f,
                        midBeltZ = -0.76f, midBeltY = 0.892f, midBeltW = 0.625f,
                        roofCrownY = 0.060f,
                        windshieldCrownZ = 0.042f,
                        rearGlassCrownZ = 0.032f,
                        aPillarWidthZ = 0.048f,
                        bPillarZ = -0.20f,
                        bPillarWidthZ = 0.064f,
                        cPillarBotWidthZ = 0.145f,
                        cPillarTopWidthZ = 0.115f,
                        ventPostZ = 0.16f,
                        roofColor = p,
                        pillarColor = p,
                        bPillarColor = p,
                        trimColor = darkTrim,
                        chromeColor = brightCol,
                        useChromeBeltTrim = !isRat
                    ),
                    collector
                )

                // Windshield wipers tucked cleanly above cowl
                for (wx in floatArrayOf(-0.22f, 0.16f)) {
                    addChrome(MeshBuilder.createBox(0.26f, 0.016f, 0.020f), brightCol, tx = wx, ty = 0.96f, tz = 0.59f, rz = 0.12f)
                }

                // Crisp door front/rear shut-lines, chrome lower beltline spear & door handle
                for (side in floatArrayOf(-1f, 1f)) {
                    addTrim(MeshBuilder.createBox(0.020f, 0.46f, 0.014f), darkTrim, tx = side * 0.635f, ty = 0.60f, tz = 0.44f, rz = -side * 0.11f)
                    addTrim(MeshBuilder.createBox(0.020f, 0.46f, 0.014f), darkTrim, tx = side * 0.658f, ty = 0.60f, tz = -0.28f, rz = -side * 0.11f)
                    addChrome(MeshBuilder.createBox(0.030f, 0.026f, 1.54f), brightCol, tx = side * 0.668f, ty = 0.855f, tz = -0.06f)
                    addChrome(MeshBuilder.createBox(0.042f, 0.030f, 0.14f), brightCol, tx = side * 0.688f, ty = 0.79f, tz = -0.14f)
                }

                // Driver-side round chrome wing mirror on curved stalk (+X = car's left/driver side)
                addChrome(MeshBuilder.createCylinder(0.018f, 0.018f, 0.14f, 8), brightCol, tx = 0.70f, ty = 0.94f, tz = 0.42f, rz = -0.72f)
                addChrome(MeshBuilder.createCylinder(0.075f, 0.075f, 0.046f, 14), brightCol, tx = 0.78f, ty = 0.98f, tz = 0.42f, rx = PI.toFloat() * 0.5f)

                // 4. Sculpted curved pontoon fenders with real arched wheel-well cutouts & dark wheel-well liners
                for (side in floatArrayOf(-1f, 1f)) {
                    addBody(
                        MeshBuilder.createCurvedFenderArch(
                            sideSign = side, centerZ = 1.22f, wheelY = 0.35f,
                            innerX = 0.54f, outerX = 0.96f, archRadius = 0.42f, crownRadius = 0.57f,
                            frontStretchZ = 1.15f, rearStretchZ = 0.98f, segs = 20
                        ), p
                    )
                    addBody(
                        MeshBuilder.createCurvedFenderArch(
                            sideSign = side, centerZ = -1.22f, wheelY = 0.35f,
                            innerX = 0.54f, outerX = 0.96f, archRadius = 0.42f, crownRadius = 0.56f,
                            frontStretchZ = 0.98f, rearStretchZ = 1.12f, segs = 20
                        ), p
                    )
                    for (wz in floatArrayOf(1.22f, -1.22f)) {
                        addTrim(
                            MeshBuilder.createCylinder(0.42f, 0.42f, 0.36f, 14),
                            0xFF0A0D12.toInt(), tx = side * 0.68f, ty = 0.37f, tz = wz, rz = PI.toFloat() * 0.5f
                        )
                    }
                    // Running boards (estribos) + chrome outer rocker trim
                    addTrim(MeshBuilder.createBox(0.32f, 0.065f, 1.66f), darkTrim, tx = side * 0.73f, ty = 0.27f, tz = 0f)
                    addChrome(MeshBuilder.createBox(0.03f, 0.032f, 1.64f), brightCol, tx = side * 0.89f, ty = 0.28f, tz = 0f)
                }
                // Inner dark underbody tub so Fusca has zero see-through gaps under hood/fenders
                addTrim(MeshBuilder.createBox(1.16f, 0.42f, 3.44f), wheelWellDark, ty = 0.46f, tz = 0.0f)

                // Front hood center chrome spear + vertical hood latch handle
                addChrome(MeshBuilder.createBox(0.030f, 0.020f, 0.74f), brightCol, ty = 0.82f, tz = 1.24f, rx = 0.28f)
                addChrome(MeshBuilder.createBox(0.040f, 0.070f, 0.085f), brightCol, ty = 0.61f, tz = 1.74f, rx = 0.48f)

                // Rear engine lid louver vents + decklid chrome T-handle
                for (louverZ in floatArrayOf(-1.26f, -1.32f, -1.38f)) {
                    addTrim(MeshBuilder.createBox(0.52f, 0.020f, 0.024f), darkTrim, ty = 1.07f - (louverZ + 1.26f) * 0.56f, tz = louverZ)
                }
                addChrome(MeshBuilder.createBox(0.045f, 0.055f, 0.08f), brightCol, ty = 0.74f, tz = -1.80f)

                // 5. Authentic Tubular Chrome Double Bumpers w/ Overriders (Front & Rear)
                for (endSign in floatArrayOf(1f, -1f)) {
                    val bz = endSign * 1.99f
                    addChrome(MeshBuilder.createBox(1.52f, 0.11f, 0.08f), brightCol, ty = 0.36f, tz = bz)
                    for (side in floatArrayOf(-1f, 1f)) {
                        addChrome(MeshBuilder.createBox(0.24f, 0.105f, 0.075f), brightCol, tx = side * 0.84f, ty = 0.36f, tz = bz - endSign * 0.05f, ry = -side * endSign * 0.42f)
                        addChrome(MeshBuilder.createCapsule(0.042f, 0.22f), brightCol, tx = side * 0.42f, ty = 0.41f, tz = bz + endSign * 0.025f)
                        addChrome(MeshBuilder.createCylinder(0.020f, 0.020f, 0.18f, 8), brightCol, tx = side * 0.82f, ty = 0.45f, tz = bz - endSign * 0.01f)
                    }
                    addChrome(MeshBuilder.createCylinder(0.022f, 0.022f, 1.64f, 10), brightCol, ty = 0.535f, tz = bz + endSign * 0.025f, rz = PI.toFloat() * 0.5f)
                }

                // 6. Front Fender "Olho de Boi" Round Chrome Headlights + Top-Fender Bullet Amber Signals + Rear Taillights
                val headCol = if (beetleSkin == BeetleSkin.TUNED_XENON) 0xFF7DD3FC.toInt() else 0xFFFFF8DC.toInt()
                for (side in floatArrayOf(-1f, 1f)) {
                    addTrim(MeshBuilder.createCylinder(0.145f, 0.145f, 0.12f, 14), grilleDark, tx = side * 0.74f, ty = 0.652f, tz = 1.725f, rx = PI.toFloat() * 0.5f - 0.22f)
                    addChrome(MeshBuilder.createCylinder(0.162f, 0.162f, 0.14f, 16), brightCol, tx = side * 0.74f, ty = 0.65f, tz = 1.72f, rx = PI.toFloat() * 0.5f - 0.22f)
                    addHead(MeshBuilder.createCylinder(0.132f, 0.132f, 0.06f, 16), headCol, tx = side * 0.74f, ty = 0.66f, tz = 1.785f, rx = PI.toFloat() * 0.5f - 0.22f)

                    addChrome(MeshBuilder.createCylinder(0.044f, 0.058f, 0.14f, 10), brightCol, tx = side * 0.75f, ty = 0.90f, tz = 1.40f, rx = PI.toFloat() * 0.5f)
                    addAmber(MeshBuilder.createSphere(0.048f, 10, 8), 0xFFF59E0B.toInt(), tx = side * 0.75f, ty = 0.905f, tz = 1.47f)

                    addChrome(MeshBuilder.createBox(0.13f, 0.24f, 0.08f), brightCol, tx = side * 0.75f, ty = 0.60f, tz = -1.78f)
                    addTail(MeshBuilder.createBox(0.10f, 0.14f, 0.08f), 0xFFEF4444.toInt(), tx = side * 0.75f, ty = 0.56f, tz = -1.81f)
                    addAmber(MeshBuilder.createBox(0.10f, 0.07f, 0.08f), 0xFFF59E0B.toInt(), tx = side * 0.75f, ty = 0.66f, tz = -1.81f)
                }

                // Dual VW pea-shooter chrome exhaust tailpipes
                addChrome(MeshBuilder.createCylinder(0.038f, 0.038f, 0.24f, 10), brightCol, tx = -0.32f, ty = 0.26f, tz = -1.96f, rx = PI.toFloat() * 0.5f)
                addChrome(MeshBuilder.createCylinder(0.038f, 0.038f, 0.24f, 10), brightCol, tx = 0.32f, ty = 0.26f, tz = -1.96f, rx = PI.toFloat() * 0.5f)

                // 6. Skin-specific accessories (Taxi roof sign, Tuned Xenon whale tail, Rat Rod wood roof rack)
                if (beetleSkin == BeetleSkin.TAXI) {
                    addHead(MeshBuilder.createBox(0.44f, 0.16f, 0.22f), gold, ty = 1.56f, tz = 0.04f)
                } else if (beetleSkin == BeetleSkin.TUNED_XENON) {
                    addRearWing(1.48f, 1.06f, -1.72f, wingCol = s)
                } else if (beetleSkin == BeetleSkin.RAT_ROD) {
                    addTrim(MeshBuilder.createBox(0.92f, 0.05f, 1.06f), 0xFF78350F.toInt(), ty = 1.535f, tz = -0.22f)
                }

                // 7. Mercosul Brazilian License Plate ("RLS1A20") below front bumper + on rear decklid
                if (!isRat) {
                    val frontPlate = MeshBuilder.transformMesh(MeshBuilder.createPlaneXY(0.46f, 0.15f), ty = 0.27f, tz = 2.025f)
                    val rearPlate = MeshBuilder.transformMesh(MeshBuilder.createPlaneXY(0.42f, 0.14f), ty = 0.65f, tz = -1.84f, ry = PI.toFloat(), rx = -0.34f)
                    extraDecals.add(5 to MeshBuilder.merge(listOf(frontPlate, rearPlate)))
                }

                // 8. Conformal Herbie #53 Hood Racing Stripes & Both Door Roundels (ZERO flat floating box!)
                if (beetleSkin == BeetleSkin.HERBIE) {
                    // Build curved hood decal conforming strictly to ribs 8..12 (+0.015m surface offset)
                    val hoodSlices = listOf(
                        Triple(0.68f, 0.975f, 0.48f),
                        Triple(0.86f, 0.948f, 0.45f),
                        Triple(1.04f, 0.916f, 0.42f),
                        Triple(1.22f, 0.862f, 0.39f),
                        Triple(1.40f, 0.794f, 0.36f),
                        Triple(1.58f, 0.712f, 0.32f),
                        Triple(1.74f, 0.625f, 0.28f),
                        Triple(1.86f, 0.545f, 0.23f)
                    )
                    val hv = ArrayList<Float>()
                    val hi = ArrayList<Int>()
                    val maxHalfU = 0.46f
                    for (si in hoodSlices.indices) {
                        val (hz, hy, hw) = hoodSlices[si]
                        val vTex = si.toFloat() / (hoodSlices.size - 1)
                        val sideY = hy - 0.032f
                        // Left edge, left-crown, center, right-crown, right edge
                        val xs = floatArrayOf(-hw, -hw * 0.5f, 0f, hw * 0.5f, hw)
                        val ys = floatArrayOf(sideY, hy - 0.008f, hy, hy - 0.008f, sideY)
                        for (c in 0 until 5) {
                            val uTex = 0.5f + (xs[c] / (2f * maxHalfU))
                            hv.addAll(listOf(xs[c], ys[c], hz, 0f, 0.92f, 0.39f, uTex.coerceIn(0f, 1f), vTex))
                        }
                        if (si < hoodSlices.size - 1) {
                            val row0 = si * 5; val row1 = (si + 1) * 5
                            for (c in 0 until 4) {
                                hi.addAll(listOf(row0 + c, row1 + c, row1 + c + 1, row0 + c, row1 + c + 1, row0 + c + 1))
                            }
                        }
                    }
                    extraDecals.add(1 to MeshData(hv.toFloatArray(), hi.toIntArray()))

                    // Left & Right Door #53 roundels hugging exact door tumblehome angle
                    fun makeDoorRoundel(side: Float): MeshData {
                        val xBot = side * 0.634f; val xTop = side * 0.688f
                        val yBot = 0.36f; val yTop = 0.84f
                        val zBack = -0.22f; val zFront = 0.28f
                        val nx = side * 0.99f; val ny = -0.09f
                        val verts = if (side > 0f) {
                            floatArrayOf(
                                xBot, yBot, zFront, nx, ny, 0f, 0f, 1f,
                                xBot, yBot, zBack,  nx, ny, 0f, 1f, 1f,
                                xTop, yTop, zBack,  nx, ny, 0f, 1f, 0f,
                                xTop, yTop, zFront, nx, ny, 0f, 0f, 0f
                            )
                        } else {
                            floatArrayOf(
                                xBot, yBot, zBack,  nx, ny, 0f, 0f, 1f,
                                xBot, yBot, zFront, nx, ny, 0f, 1f, 1f,
                                xTop, yTop, zFront, nx, ny, 0f, 1f, 0f,
                                xTop, yTop, zBack,  nx, ny, 0f, 0f, 0f
                            )
                        }
                        return MeshData(verts, intArrayOf(0, 1, 2, 0, 2, 3))
                    }
                    extraDecals.add(4 to MeshBuilder.merge(listOf(makeDoorRoundel(-1f), makeDoorRoundel(1f))))
                }

                val wStyle = when (beetleSkin) {
                    BeetleSkin.HERBIE, BeetleSkin.CLASSIC, BeetleSkin.AZUL, BeetleSkin.POLICE, BeetleSkin.TAXI -> WheelStyle.BABY_MOON
                    BeetleSkin.RAT_ROD -> WheelStyle.RAT_LUG
                    BeetleSkin.TUNED_XENON, BeetleSkin.BUMBLEBEE -> WheelStyle.FORGED_SPOKE
                }
                CarBlueprint(spec.bodyStyle, wStyle, 0.35f, 0.26f, 0.80f, 1.22f, -1.22f, 1.50f, 0.94f, 3.88f)
            }

            CarBodyStyle.UNO -> {
                UnoGeometry.assembleUno(
                    spec, bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts, extraDecals
                )
            }

            CarBodyStyle.ASTRA20, CarBodyStyle.ASTRAGT -> {
                AstraGeometry.assembleAstra(
                    spec, bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts, extraDecals
                )
            }

            CarBodyStyle.TORO -> {
                ToroGeometry.assembleToro(
                    spec, bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts, extraDecals
                )
            }

            CarBodyStyle.LOWRIDER -> {
                Impala64Geometry.assembleImpala64(
                    spec, bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts, extraDecals
                )
            }

            CarBodyStyle.KOMBI -> {
                KombiGeometry.assembleKombi(
                    spec, bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts, extraDecals
                )
            }

            CarBodyStyle.CROSSFOX -> {
                CrossFoxGeometry.assembleCrossFox(
                    spec, bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts, extraDecals
                )
            }

            CarBodyStyle.POPULAR -> {
                GolfGtiGeometry.assembleGolfGti(
                    spec, bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts, extraDecals
                )
            }

            CarBodyStyle.GOL99 -> {
                CeltaTunadoGeometry.assembleCeltaTunado(
                    spec, bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts, extraDecals
                )
            }

            CarBodyStyle.GOLGL, CarBodyStyle.GOL_QUADRADO_BR -> {
                GolQuadradoGeometry.assembleGolQuadrado(
                    spec, bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts, extraDecals
                )
            }

            CarBodyStyle.PICKUP, CarBodyStyle.OFFROAD, CarBodyStyle.SUV, CarBodyStyle.RANGER_POLICE, CarBodyStyle.SAVEIRO_PAREDAO -> {
                val isSuv = spec.bodyStyle == CarBodyStyle.SUV || spec.bodyStyle == CarBodyStyle.RANGER_POLICE
                val isOffroad = spec.bodyStyle == CarBodyStyle.OFFROAD
                val isLowPickup = spec.bodyStyle == CarBodyStyle.SAVEIRO_PAREDAO
                val baseY = if (isLowPickup) 0.54f else 0.70f
                val roofTop = if (isLowPickup) 1.44f else 1.76f
                val wheelR = if (isLowPickup) 0.36f else 0.42f
                val trackX = if (isLowPickup) 0.94f else 1.03f

                val truckProf = if (isSuv) {
                    listOf(2.26f to 0.34f, 2.26f to 0.98f, 1.12f to 1.08f, 0.55f to roofTop, -2.02f to roofTop, -2.24f to 0.94f, -2.26f to 0.34f)
                } else {
                    listOf(2.24f to 0.30f, 2.24f to 0.92f, 1.06f to 1.02f, 0.52f to roofTop, -0.45f to roofTop, -0.62f to 1.02f, -2.22f to 1.02f, -2.26f to 0.30f)
                }
                addBody(MeshBuilder.createExtrudedProfile(truckProf, 1.96f, topTaperX = 0.08f), p)
                addWheelWellArchTrim(1.46f, -1.42f, wheelR, trackX, 1.96f, darkTrim)

                if (isSuv) {
                    addFramedCabin(1.80f, 1.56f, 0.46f, 2.52f, 2.24f, baseY + 0.68f, -0.58f, roofCapCol = p, pillarCol = p)
                    if (isOffroad) {
                        // Jeep Wrangler Rubicon spare tire + red tow hooks + black fender cladding
                        addTrim(MeshBuilder.createCylinder(0.40f, 0.40f, 0.26f, 14), darkTrim, ty = baseY + 0.30f, tz = -2.32f, rx = PI.toFloat() * 0.5f)
                        addChrome(MeshBuilder.createCylinder(0.22f, 0.22f, 0.28f, 12), 0xFF334155.toInt(), ty = baseY + 0.30f, tz = -2.33f, rx = PI.toFloat() * 0.5f)
                        for (side in floatArrayOf(-1f, 1f)) {
                            addBody(MeshBuilder.createBox(0.10f, 0.08f, 0.14f), 0xFFDC2626.toInt(), tx = side * 0.46f, ty = baseY - 0.16f, tz = 2.34f)
                        }
                    }
                } else {
                    addFramedCabin(1.80f, 1.56f, 0.44f, 1.44f, 1.04f, baseY + 0.64f, 0.14f, roofCapCol = p, pillarCol = p)
                    addTrim(MeshBuilder.createBox(1.66f, 0.10f, 1.54f), darkTrim, ty = baseY + 0.26f, tz = -1.42f)
                    if (!isLowPickup) {
                        addTrim(MeshBuilder.createBox(1.72f, 0.48f, 0.12f), chrome, ty = baseY + 0.52f, tz = -0.66f)
                    }
                }
                addTrim(MeshBuilder.createBox(2.04f, 0.18f, 0.22f), darkTrim, ty = baseY - 0.22f, tz = 2.26f)
                addTrim(MeshBuilder.createBox(2.04f, 0.18f, 0.22f), darkTrim, ty = baseY - 0.22f, tz = -2.26f)
                if (spec.bodyStyle == CarBodyStyle.RANGER_POLICE) {
                    addTrim(MeshBuilder.createBox(1.65f, 0.32f, 0.18f), darkTrim, ty = baseY + 0.05f, tz = 2.34f)
                }
                addSideMirrors(0.98f, baseY + 0.48f, 0.68f, darkTrim)

                if (isOffroad) {
                    // Iconic Jeep Wrangler Rubicon 7-slot grille + round halo LED headlights + square taillights
                    addTrim(MeshBuilder.createBox(1.84f, 0.32f, 0.08f), darkTrim, ty = baseY + 0.08f, tz = 2.26f)
                    for (slot in -3..3) {
                        addTrim(MeshBuilder.createBox(0.068f, 0.22f, 0.095f), grilleDark, tx = slot * 0.125f, ty = baseY + 0.08f, tz = 2.275f)
                    }
                    for (side in floatArrayOf(-1f, 1f)) {
                        addChrome(MeshBuilder.createCylinder(0.145f, 0.145f, 0.07f, 14), chrome, tx = side * 0.69f, ty = baseY + 0.08f, tz = 2.27f, rx = PI.toFloat() * 0.5f)
                        addHead(MeshBuilder.createCylinder(0.122f, 0.122f, 0.05f, 14), 0xFFF8FAFC.toInt(), tx = side * 0.69f, ty = baseY + 0.08f, tz = 2.29f, rx = PI.toFloat() * 0.5f)
                        addAmber(MeshBuilder.createBox(0.14f, 0.055f, 0.08f), 0xFFF59E0B.toInt(), tx = side * 0.90f, ty = baseY - 0.05f, tz = 2.18f)
                        addTrim(MeshBuilder.createBox(0.20f, 0.28f, 0.08f), darkTrim, tx = side * 0.85f, ty = baseY + 0.10f, tz = -2.26f)
                        addTail(MeshBuilder.createBox(0.16f, 0.22f, 0.06f), 0xFFEF4444.toInt(), tx = side * 0.85f, ty = baseY + 0.10f, tz = -2.285f)
                    }
                } else {
                    // Raptor / Ranger / SVR / Saveiro wide mesh grille + framed headlights + amber Raptor LEDs
                    addTrim(MeshBuilder.createBox(1.10f, 0.28f, 0.08f), grilleDark, ty = baseY + 0.06f, tz = 2.26f)
                    addTrim(MeshBuilder.createBox(1.12f, 0.045f, 0.095f), if (isLowPickup) chrome else 0xFF334155.toInt(), ty = baseY + 0.06f, tz = 2.272f)
                    if (spec.bodyStyle == CarBodyStyle.PICKUP) {
                        for (ax in floatArrayOf(-0.22f, 0f, 0.22f)) {
                            addAmber(MeshBuilder.createBox(0.08f, 0.032f, 0.04f), 0xFFF59E0B.toInt(), tx = ax, ty = baseY + 0.18f, tz = 2.285f)
                        }
                    }
                    for (side in floatArrayOf(-1f, 1f)) {
                        addTrim(MeshBuilder.createBox(0.38f, 0.20f, 0.09f), grilleDark, tx = side * 0.72f, ty = baseY + 0.08f, tz = 2.26f, ry = side * 0.08f)
                        addHead(MeshBuilder.createBox(0.33f, 0.15f, 0.07f), 0xFFFFFBEB.toInt(), tx = side * 0.72f + sin(side * 0.08f) * 0.025f, ty = baseY + 0.08f, tz = 2.285f, ry = side * 0.08f)
                        addTrim(MeshBuilder.createBox(0.24f, 0.38f, 0.08f), grilleDark, tx = side * 0.84f, ty = baseY + 0.12f, tz = -2.26f, ry = -side * 0.06f)
                        addTail(MeshBuilder.createBox(0.19f, 0.33f, 0.07f), 0xFFEF4444.toInt(), tx = side * 0.84f, ty = baseY + 0.12f, tz = -2.285f, ry = -side * 0.06f)
                    }
                }
                addDualExhausts(baseY - 0.30f, -2.28f, 0.62f)
                val wStyle = if (isLowPickup) WheelStyle.FORGED_SPOKE else if (isOffroad) WheelStyle.RAT_LUG else WheelStyle.STEELIE
                CarBlueprint(spec.bodyStyle, wStyle, wheelR, 0.34f, trackX, 1.46f, -1.42f, roofTop, baseY + 0.28f, 4.52f)
            }

            CarBodyStyle.CAMARORAT -> {
                Camaro69Geometry.assembleCamaro69(
                    spec = spec,
                    bodyParts = bodyParts,
                    trimParts = trimParts,
                    headParts = headParts,
                    tailParts = tailParts,
                    chromeParts = chromeParts,
                    amberParts = amberParts
                )
            }

            CarBodyStyle.MUSCLE, CarBodyStyle.MUSTANG60, CarBodyStyle.RAT -> {
                val isRatHotRod = spec.bodyStyle == CarBodyStyle.RAT
                val hasBlower = spec.bodyStyle in listOf(CarBodyStyle.MUSCLE, CarBodyStyle.RAT)
                val isMustang = spec.bodyStyle == CarBodyStyle.MUSTANG60
                if (isRatHotRod) {
                    // Open-fender '32 Ford Rat Rod with vertical chrome radiator + exposed V8 velocity stacks
                    addBody(MeshBuilder.createTaperedBox(1.38f, 0.56f, 2.35f, 0.88f, 0.85f), p, ty = 0.76f, tz = -0.58f)
                    addFramedCabin(1.24f, 1.00f, 0.44f, 1.25f, 0.96f, 1.18f, -0.68f, roofCapCol = p, pillarCol = p)
                    addTrim(MeshBuilder.createBox(0.76f, 0.68f, 0.22f), 0xFF78350F.toInt(), ty = 0.66f, tz = 1.98f) // tall vertical grille
                    addChrome(MeshBuilder.createBox(0.62f, 0.58f, 0.06f), chrome, ty = 0.66f, tz = 2.09f)
                    addTrim(MeshBuilder.createBox(0.74f, 0.38f, 1.28f), darkTrim, ty = 0.68f, tz = 1.18f) // V8 block
                    for (side in floatArrayOf(-1f, 1f)) {
                        for (c in 0 until 4) {
                            addTrim(MeshBuilder.createCylinder(0.055f, 0.04f, 0.28f, 8), chrome, tx = side * 0.26f, ty = 0.98f, tz = 0.78f + c * 0.26f)
                        }
                        addTrim(MeshBuilder.createCylinder(0.07f, 0.07f, 1.85f, 10), chrome, tx = side * 0.86f, ty = 0.38f, tz = -0.1f, rx = PI.toFloat() * 0.5f)
                        // Vintage '32 Ford round headlight buckets on stalks
                        addChrome(MeshBuilder.createCylinder(0.14f, 0.12f, 0.14f, 14), chrome, tx = side * 0.56f, ty = 0.62f, tz = 1.94f, rx = PI.toFloat() * 0.5f)
                        addHead(MeshBuilder.createCylinder(0.115f, 0.115f, 0.06f, 14), 0xFFFFF8DC.toInt(), tx = side * 0.56f, ty = 0.62f, tz = 2.01f, rx = PI.toFloat() * 0.5f)
                        addTail(MeshBuilder.createCylinder(0.095f, 0.095f, 0.06f, 12), 0xFFEF4444.toInt(), tx = side * 0.54f, ty = 0.64f, tz = -1.78f, rx = PI.toFloat() * 0.5f)
                    }
                } else {
                    // Fastback Mustang 60s / Hardtop Dodge Charger R/T '70
                    val muscleProf = if (isMustang) {
                        listOf(2.22f to 0.28f, 2.22f to 0.72f, 0.78f to 0.84f, 0.24f to 1.26f, -0.55f to 1.28f, -1.96f to 0.84f, -2.20f to 0.74f, -2.22f to 0.30f)
                    } else {
                        listOf(2.24f to 0.28f, 2.24f to 0.76f, 0.72f to 0.86f, 0.22f to 1.30f, -0.82f to 1.28f, -1.42f to 0.84f, -2.22f to 0.80f, -2.24f to 0.30f)
                    }
                    addBody(MeshBuilder.createExtrudedProfile(muscleProf, 1.94f, topTaperX = 0.12f), p)
                    addWheelWellArchTrim(1.44f, -1.38f, 0.38f, 0.98f, 1.94f, darkTrim)
                    addFramedCabin(1.62f, 1.28f, 0.38f, 1.72f, 1.18f, 1.06f, -0.24f, roofCapCol = p, pillarCol = p)
                    addTrim(MeshBuilder.createBox(1.98f, 0.14f, 0.18f), chrome, ty = 0.38f, tz = 2.26f)
                    addTrim(MeshBuilder.createBox(1.98f, 0.14f, 0.18f), chrome, ty = 0.38f, tz = -2.26f)
                    addSideMirrors(0.97f, 0.86f, 0.56f, chrome)

                    if (isMustang) {
                        // Mustang honeycomb grille + twin Le Mans racing stripes + round chrome headlamps + triple bar taillights
                        addTrim(MeshBuilder.createBox(1.06f, 0.22f, 0.08f), grilleDark, ty = 0.58f, tz = 2.22f)
                        addChrome(MeshBuilder.createBox(1.10f, 0.025f, 0.09f), chrome, ty = 0.695f, tz = 2.225f)
                        addChrome(MeshBuilder.createBox(0.32f, 0.03f, 0.09f), chrome, ty = 0.58f, tz = 2.24f)
                        for (side in floatArrayOf(-1f, 1f)) {
                            addBody(MeshBuilder.createBox(0.18f, 0.018f, 1.38f), s, tx = side * 0.22f, ty = 0.80f, tz = 1.48f, rx = 0.08f)
                            addChrome(MeshBuilder.createCylinder(0.135f, 0.135f, 0.08f, 14), chrome, tx = side * 0.72f, ty = 0.59f, tz = 2.22f, rx = PI.toFloat() * 0.5f)
                            addHead(MeshBuilder.createCylinder(0.112f, 0.112f, 0.055f, 14), 0xFFFFF8DC.toInt(), tx = side * 0.72f, ty = 0.59f, tz = 2.245f, rx = PI.toFloat() * 0.5f)
                            for (bar in -1..1) {
                                addChrome(MeshBuilder.createBox(0.11f, 0.19f, 0.06f), chrome, tx = side * (0.64f + bar * 0.13f), ty = 0.62f, tz = -2.21f)
                                addTail(MeshBuilder.createBox(0.075f, 0.155f, 0.05f), 0xFFEF4444.toInt(), tx = side * (0.64f + bar * 0.13f), ty = 0.62f, tz = -2.235f)
                            }
                        }
                    } else {
                        // Dodge Charger R/T '70 chrome loop front grille + hidden headlight slits + full-width Charger taillight bar!
                        addTrim(MeshBuilder.createBox(1.88f, 0.26f, 0.08f), grilleDark, ty = 0.60f, tz = 2.23f)
                        addChrome(MeshBuilder.createBox(1.92f, 0.028f, 0.09f), chrome, ty = 0.735f, tz = 2.24f)
                        addChrome(MeshBuilder.createBox(1.92f, 0.028f, 0.09f), chrome, ty = 0.465f, tz = 2.24f)
                        addChrome(MeshBuilder.createBox(0.04f, 0.26f, 0.095f), chrome, tx = 0f, ty = 0.60f, tz = 2.245f)
                        addTrim(MeshBuilder.createBox(1.86f, 0.20f, 0.08f), grilleDark, ty = 0.64f, tz = -2.22f)
                        for (side in floatArrayOf(-1f, 1f)) {
                            addHead(MeshBuilder.createBox(0.32f, 0.10f, 0.05f), 0xFFFFF8DC.toInt(), tx = side * 0.68f, ty = 0.60f, tz = 2.255f)
                            addTail(MeshBuilder.createBox(0.68f, 0.11f, 0.06f), 0xFFEF4444.toInt(), tx = side * 0.52f, ty = 0.64f, tz = -2.248f)
                        }
                    }
                }
                if (hasBlower) {
                    // Towering Chrome V8 Supercharger Blower + Butterfly Scoops!
                    addTrim(MeshBuilder.createBox(0.46f, 0.24f, 0.72f), chrome, ty = 0.96f, tz = 1.28f)
                    addTrim(MeshBuilder.createBox(0.38f, 0.12f, 0.28f), a, ty = 1.12f, tz = 1.44f)
                    addTrim(MeshBuilder.createCylinder(0.08f, 0.08f, 0.12f, 10), 0xFFDC2626.toInt(), tx = -0.10f, ty = 1.12f, tz = 1.56f, rx = PI.toFloat() * 0.5f)
                    addTrim(MeshBuilder.createCylinder(0.08f, 0.08f, 0.12f, 10), 0xFFDC2626.toInt(), tx = 0.10f, ty = 1.12f, tz = 1.56f, rx = PI.toFloat() * 0.5f)
                }
                addDualExhausts(0.28f, -2.26f, 0.58f, twinPerSide = true)
                val wStyle = when (spec.bodyStyle) {
                    CarBodyStyle.LOWRIDER -> WheelStyle.WHITEWALL
                    CarBodyStyle.RAT -> WheelStyle.RAT_LUG
                    else -> WheelStyle.DEEP_DISH
                }
                CarBlueprint(spec.bodyStyle, wStyle, 0.38f, 0.32f, 0.98f, 1.44f, -1.38f, 1.32f, 0.86f, 4.46f)
            }

            CarBodyStyle.WAGON, CarBodyStyle.ELBA, CarBodyStyle.VARIANT -> {
                val isRs6 = spec.bodyStyle == CarBodyStyle.WAGON
                val wagonProf = listOf(
                    2.18f to 0.28f, 2.18f to 0.72f, 0.92f to 0.86f, 0.32f to 1.40f,
                    -1.92f to 1.38f, -2.18f to 0.84f, -2.20f to 0.30f
                )
                addBody(MeshBuilder.createExtrudedProfile(wagonProf, 1.86f, topTaperX = 0.12f), p)
                addWheelWellArchTrim(1.38f, -1.36f, 0.35f, 0.93f, 1.86f, darkTrim)
                addFramedCabin(1.62f, 1.36f, 0.42f, 2.48f, 2.14f, 1.12f, -0.56f, roofCapCol = p, pillarCol = p)
                for (side in floatArrayOf(-1f, 1f)) {
                    addChrome(MeshBuilder.createBox(0.045f, 0.055f, 1.95f), if (isRs6) chrome else darkTrim, tx = side * 0.58f, ty = 1.44f, tz = -0.68f)
                }
                addTrim(MeshBuilder.createBox(1.90f, 0.14f, 0.18f), darkTrim, ty = 0.36f, tz = 2.20f)
                addTrim(MeshBuilder.createBox(1.90f, 0.14f, 0.18f), darkTrim, ty = 0.36f, tz = -2.20f)
                addSideMirrors(0.93f, 0.86f, 0.62f, p)
                addDualExhausts(0.28f, -2.22f, 0.56f)

                addTrim(MeshBuilder.createBox(0.92f, 0.20f, 0.07f), grilleDark, ty = 0.56f, tz = 2.19f)
                for (side in floatArrayOf(-1f, 1f)) {
                    val yaw = side * 0.10f
                    addTrim(MeshBuilder.createBox(0.38f, 0.16f, 0.08f), grilleDark, tx = side * 0.66f, ty = 0.62f, tz = 2.185f, ry = yaw)
                    addHead(MeshBuilder.createBox(0.33f, 0.12f, 0.06f), if (isRs6) 0xFFE0F2FE.toInt() else 0xFFFFFBEB.toInt(), tx = side * 0.66f + sin(yaw) * 0.024f, ty = 0.62f, tz = 2.21f, ry = yaw)
                    addTrim(MeshBuilder.createBox(0.42f, 0.18f, 0.08f), grilleDark, tx = side * 0.66f, ty = 0.68f, tz = -2.19f, ry = -side * 0.08f)
                    addTail(MeshBuilder.createBox(0.37f, 0.13f, 0.06f), 0xFFEF4444.toInt(), tx = side * 0.66f, ty = 0.68f, tz = -2.215f, ry = -side * 0.08f)
                }
                val ws = if (isRs6) WheelStyle.FORGED_SPOKE else WheelStyle.STEELIE
                CarBlueprint(spec.bodyStyle, ws, 0.35f, 0.28f, 0.93f, 1.38f, -1.36f, 1.44f, 0.86f, 4.38f)
            }

            else -> {
                // Detailed Hatches, Sedans, Brazukas & Street Classics!
                val isUno = spec.bodyStyle == CarBodyStyle.UNO || spec.bodyStyle == CarBodyStyle.FIAT147
                val isBmw = spec.bodyStyle == CarBodyStyle.BMWE30 || spec.bodyStyle == CarBodyStyle.TOURING
                val isSkyline = spec.bodyStyle == CarBodyStyle.DRIFT
                val isRally = spec.bodyStyle == CarBodyStyle.RALLY
                val isBoxyBrazuka = spec.bodyStyle in listOf(
                    CarBodyStyle.UNO, CarBodyStyle.FIAT147, CarBodyStyle.GOL_QUADRADO_BR,
                    CarBodyStyle.GOLGL, CarBodyStyle.CHEVETTE, CarBodyStyle.VOYAGE,
                    CarBodyStyle.PREMIO_BR, CarBodyStyle.CORCEL, CarBodyStyle.BMWE30
                )
                val isCompact = spec.bodyStyle in listOf(
                    CarBodyStyle.UNO, CarBodyStyle.FIAT147, CarBodyStyle.CELTA_BR,
                    CarBodyStyle.KA_BARATINHA, CarBodyStyle.GOL99, CarBodyStyle.GOL_QUADRADO_BR,
                    CarBodyStyle.CORSA_WIND, CarBodyStyle.PALIO_BR, CarBodyStyle.HATCH_BR,
                    CarBodyStyle.PEUGEOT_206, CarBodyStyle.CLIO_BR, CarBodyStyle.FIESTA_CHORAO,
                    CarBodyStyle.PUNTO_BR, CarBodyStyle.BRASILIA, CarBodyStyle.POPULAR
                )
                val len = if (isCompact) 3.92f else 4.28f
                val hl = len * 0.5f
                val roofTop = if (isCompact) 1.42f else 1.35f
                val wheelR = if (isCompact) 0.34f else 0.36f
                val trackX = if (isCompact) 0.88f else 0.94f

                val profile = if (isCompact) {
                    listOf(
                        hl to 0.28f, hl to 0.68f, (hl * 0.44f) to 0.84f, 0.22f to roofTop,
                        (-hl * 0.72f) to (roofTop - 0.04f), (-hl * 0.98f) to 0.78f, -hl to 0.30f
                    )
                } else {
                    listOf(
                        hl to 0.26f, hl to 0.70f, (hl * 0.38f) to 0.84f, 0.16f to roofTop,
                        (-hl * 0.38f) to (roofTop - 0.04f), (-hl * 0.66f) to 0.84f, -hl to 0.78f, -hl to 0.28f
                    )
                }
                addBody(MeshBuilder.createExtrudedProfile(profile, 1.82f, topTaperX = if (isBoxyBrazuka) 0.08f else 0.14f), p)
                addWheelWellArchTrim(hl * 0.66f, -hl * 0.66f, wheelR, trackX, 1.82f, if (spec.bodyStyle == CarBodyStyle.BMWE30) p else darkTrim)

                val cabLen = if (isCompact) 2.15f else 1.88f
                val cabZ = if (isCompact) -0.34f else -0.22f
                addFramedCabin(1.56f, 1.28f, 0.40f, cabLen * 0.88f, cabLen * 0.64f, roofTop - 0.28f, cabZ, roofCapCol = p, pillarCol = p)

                // Bumpers & side trim strip
                val bumperCol = if (isBoxyBrazuka) darkTrim else s
                addTrim(MeshBuilder.createBox(1.86f, 0.15f, 0.20f), bumperCol, ty = 0.34f, tz = hl)
                addTrim(MeshBuilder.createBox(1.86f, 0.15f, 0.20f), bumperCol, ty = 0.34f, tz = -hl)
                addTrim(MeshBuilder.createBox(1.86f, 0.07f, len * 0.58f), a, ty = 0.42f)
                addSideMirrors(0.91f, 0.88f, 0.56f, if (isBoxyBrazuka) darkTrim else p)

                // Iconic Uno Firm Ladder on roof!
                if (spec.bodyStyle == CarBodyStyle.UNO) {
                    addTrim(MeshBuilder.createBox(1.02f, 0.05f, 1.85f), darkTrim, ty = roofTop + 0.04f, tz = -0.32f)
                    for (side in floatArrayOf(-0.34f, 0.34f)) {
                        addTrim(MeshBuilder.createBox(0.06f, 0.08f, 2.52f), chrome, tx = side, ty = roofTop + 0.11f, tz = -0.26f)
                    }
                    for (r in 0..6) {
                        addTrim(MeshBuilder.createBox(0.68f, 0.04f, 0.05f), chrome, ty = roofTop + 0.11f, tz = -1.28f + r * 0.34f)
                    }
                }
                // Rally / DTM / Touring / Gol GL / BMW E30 aero wing & hood scoops
                if (spec.bodyStyle in listOf(
                        CarBodyStyle.RALLY, CarBodyStyle.TOURING, CarBodyStyle.BMWE30,
                        CarBodyStyle.DRIFT, CarBodyStyle.SPORT, CarBodyStyle.GOLGL,
                        CarBodyStyle.ASTRAGT, CarBodyStyle.GOL99
                    )
                ) {
                    addRearWing(1.72f, if (isCompact) 1.44f else 1.08f, -hl + 0.16f, wingCol = s)
                    if (isRally || spec.bodyStyle == CarBodyStyle.GOLGL) {
                        addBody(MeshBuilder.createTaperedBox(0.56f, 0.10f, 0.52f, 0.88f, 0.82f), p, ty = 0.89f, tz = 1.08f)
                        addTrim(MeshBuilder.createBox(0.46f, 0.06f, 0.08f), grilleDark, ty = 0.90f, tz = 1.33f)
                    }
                }
                addDualExhausts(0.28f, -hl - 0.02f, 0.52f)

                // Front Grille & Headlights (zero Z-fighting, model-authentic!)
                addTrim(MeshBuilder.createBox(0.84f, 0.15f, 0.07f), grilleDark, ty = 0.56f, tz = hl + 0.005f)
                if (isBmw) {
                    // Iconic BMW twin-kidney front grille + quad round headlights in black backing!
                    for (kx in floatArrayOf(-0.10f, 0.10f)) {
                        addChrome(MeshBuilder.createBox(0.14f, 0.17f, 0.08f), chrome, tx = kx, ty = 0.56f, tz = hl + 0.015f)
                        addTrim(MeshBuilder.createBox(0.10f, 0.13f, 0.09f), grilleDark, tx = kx, ty = 0.56f, tz = hl + 0.020f)
                    }
                    for (side in floatArrayOf(-1f, 1f)) {
                        addTrim(MeshBuilder.createBox(0.38f, 0.16f, 0.07f), grilleDark, tx = side * 0.62f, ty = 0.57f, tz = hl + 0.010f)
                        for (hx in floatArrayOf(0.52f, 0.71f)) {
                            addChrome(MeshBuilder.createCylinder(0.072f, 0.072f, 0.06f, 12), chrome, tx = side * hx, ty = 0.57f, tz = hl + 0.022f, rx = PI.toFloat() * 0.5f)
                            addHead(MeshBuilder.createCylinder(0.058f, 0.058f, 0.05f, 12), 0xFFFFF8DC.toInt(), tx = side * hx, ty = 0.57f, tz = hl + 0.038f, rx = PI.toFloat() * 0.5f)
                        }
                    }
                } else {
                    for (side in floatArrayOf(-1f, 1f)) {
                        val yaw = if (isBoxyBrazuka) 0f else side * 0.10f
                        addTrim(MeshBuilder.createBox(0.35f, 0.16f, 0.08f), grilleDark, tx = side * 0.62f, ty = 0.57f, tz = hl + 0.008f, ry = yaw)
                        addHead(MeshBuilder.createBox(0.28f, 0.115f, 0.06f), if (isSkyline) 0xFFE0F2FE.toInt() else 0xFFFFFBEB.toInt(), tx = side * 0.59f + sin(yaw) * 0.02f, ty = 0.57f, tz = hl + 0.030f, ry = yaw)
                        addAmber(MeshBuilder.createBox(0.07f, 0.115f, 0.06f), 0xFFF59E0B.toInt(), tx = side * 0.77f, ty = 0.57f, tz = hl + 0.026f, ry = yaw)
                    }
                }

                if (isRally) {
                    // Subaru WRC 4-pod rally lightbar mounted cleanly onto lower front bumper shelf
                    addTrim(MeshBuilder.createBox(1.06f, 0.06f, 0.12f), darkTrim, ty = 0.44f, tz = hl + 0.08f)
                    for (px in floatArrayOf(-0.34f, -0.11f, 0.11f, 0.34f)) {
                        addTrim(MeshBuilder.createCylinder(0.092f, 0.092f, 0.08f, 12), darkTrim, tx = px, ty = 0.48f, tz = hl + 0.11f, rx = PI.toFloat() * 0.5f)
                        addHead(MeshBuilder.createCylinder(0.074f, 0.074f, 0.05f, 12), 0xFFFFFBEB.toInt(), tx = px, ty = 0.48f, tz = hl + 0.135f, rx = PI.toFloat() * 0.5f)
                    }
                }

                // Rear Taillights (Skyline R34 quad round lamps vs framed standard/BMW horizontal lamps)
                if (isSkyline) {
                    addTrim(MeshBuilder.createBox(1.76f, 0.22f, 0.07f), grilleDark, ty = 0.65f, tz = -hl - 0.005f)
                    for (side in floatArrayOf(-1f, 1f)) {
                        addChrome(MeshBuilder.createCylinder(0.082f, 0.082f, 0.055f, 14), chrome, tx = side * 0.69f, ty = 0.65f, tz = -hl - 0.022f, rx = PI.toFloat() * 0.5f)
                        addTail(MeshBuilder.createCylinder(0.068f, 0.068f, 0.045f, 14), 0xFFEF4444.toInt(), tx = side * 0.69f, ty = 0.65f, tz = -hl - 0.040f, rx = PI.toFloat() * 0.5f)
                        addChrome(MeshBuilder.createCylinder(0.064f, 0.064f, 0.055f, 12), chrome, tx = side * 0.49f, ty = 0.65f, tz = -hl - 0.022f, rx = PI.toFloat() * 0.5f)
                        addTail(MeshBuilder.createCylinder(0.050f, 0.050f, 0.045f, 12), 0xFFEF4444.toInt(), tx = side * 0.49f, ty = 0.65f, tz = -hl - 0.040f, rx = PI.toFloat() * 0.5f)
                    }
                } else {
                    val tailCol = if (isUno) 0xFFF59E0B.toInt() else 0xFFEF4444.toInt()
                    for (side in floatArrayOf(-1f, 1f)) {
                        addTrim(MeshBuilder.createBox(0.40f, 0.20f, 0.07f), grilleDark, tx = side * 0.62f, ty = 0.64f, tz = -hl - 0.008f)
                        addTail(MeshBuilder.createBox(0.34f, 0.14f, 0.06f), tailCol, tx = side * 0.62f, ty = 0.64f, tz = -hl - 0.032f)
                    }
                }

                val wStyle = when {
                    isRally -> WheelStyle.TURBO_RALLY
                    isBoxyBrazuka || spec.bodyStyle == CarBodyStyle.UNO -> WheelStyle.STEELIE
                    spec.bodyStyle in listOf(CarBodyStyle.BMWE30, CarBodyStyle.TOURING, CarBodyStyle.SPORT, CarBodyStyle.DRIFT) -> WheelStyle.FORGED_SPOKE
                    else -> WheelStyle.RACING_ALLOY
                }
                CarBlueprint(
                    spec.bodyStyle, wStyle,
                    wheelR,
                    if (isCompact) 0.27f else 0.29f,
                    trackX,
                    hl * 0.66f, -hl * 0.66f,
                    roofTop, 0.84f, len
                )
            }
        }
    }
}
