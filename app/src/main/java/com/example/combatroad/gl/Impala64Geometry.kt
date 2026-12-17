package com.example.combatroad.gl

import com.example.combatroad.game.Catalog
import com.example.combatroad.model.CarBodyStyle
import com.example.combatroad.model.CarSpec
import com.example.combatroad.model.Impala64Skin
import kotlin.math.*

/**
 * High-fidelity 1964 Chevrolet Impala 2-Door Hardtop / Lowrider 3D geometry generator:
 * - Authentic 4.86m long, low, razor-sharp 1964 Impala jet-age body with full-length side chrome spear
 * - Flat long hood with center chrome spear, twin fender brows, and wide chrome eggcrate grille
 * - Quad round headlights (2 per side) in chrome bezels + heavy wraparound chrome bumpers
 * - Pillarless hardtop coupe greenhouse (white roof on AZUL_WHITE_TOP & VERDE_LOWRIDER; painted on SS & others)
 * - Iconic brushed-silver U-shaped rear cove trim framing 6 triple-pod round taillights (2 red + 1 white per side)
 * - Twin slanted chrome rear quarter antennas + dual chrome exhausts + Mercosul plates
 * - 12-wire spoke lowrider wheels w/ whitewalls (WheelStyle.WIRE_LOWRIDER), Baby Moon whitewalls, or SS 5-spoke alloys
 */
object Impala64Geometry {

    private const val FRONT_AXLE_Z = 1.46f
    private const val REAR_AXLE_Z = -1.42f
    private const val WHEEL_RADIUS = 0.36f
    private const val WHEEL_WIDTH = 0.275f
    private const val WHEEL_TRACK_X = 0.89f
    private const val ROOF_Y = 1.29f

    fun assembleImpala64(
        spec: CarSpec,
        bodyParts: MutableList<MeshData>,
        trimParts: MutableList<MeshData>,
        headParts: MutableList<MeshData>,
        tailParts: MutableList<MeshData>,
        chromeParts: MutableList<MeshData>,
        amberParts: MutableList<MeshData>,
        extraDecals: MutableList<Pair<Int, MeshData>>
    ): CarBlueprint {
        val skin = Catalog.getImpala64Skin(spec)
        val isSs = skin == Impala64Skin.PRETO_SS
        val hasWhiteRoof = skin == Impala64Skin.AZUL_WHITE_TOP || skin == Impala64Skin.VERDE_LOWRIDER

        val p = spec.primaryHex
        val s = spec.secondaryHex
        val glass = 0xFF132032.toInt()
        val darkTrim = 0xFF151922.toInt()
        val wheelWellDark = 0xFF0A0D12.toInt()
        val grilleDark = 0xFF0D1118.toInt()
        val chrome = 0xFFDCE6F0.toInt()
        val brushedSilver = 0xFFBAC4D0.toInt()
        val redTail = 0xFFEF4444.toInt()
        val amber = 0xFFF59E0B.toInt()

        val c = CarMeshCollector(bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts, p, darkTrim, chrome)

        // 1. Sloped Underbody Tub + Wheelhouse Liners (strictly inset inside front/rear coves)
        c.addTrim(
            MeshBuilder.createSlopedUnderbodyTub(
                width = 1.62f, yBottom = 0.26f,
                zRear = -2.22f, yRearTop = 0.68f, zRearTop = -1.26f,
                yBeltMid = 0.75f, zCowl = 0.76f, yCowlTop = 0.76f,
                zFront = 2.22f, yFrontTop = 0.66f, topTaperX = 0.12f
            ),
            wheelWellDark
        )
        for (side in floatArrayOf(-1f, 1f)) {
            for (wz in floatArrayOf(FRONT_AXLE_Z, REAR_AXLE_Z)) {
                c.addTrim(
                    MeshBuilder.createCylinder(0.435f, 0.435f, 0.38f, 14),
                    wheelWellDark,
                    tx = side * 0.70f, ty = WHEEL_RADIUS + 0.01f, tz = wz,
                    rz = PI.toFloat() * 0.5f
                )
            }
        }

        // 2. Sculpted Long Hood + Center Chrome Spear + Cowl Vent
        c.addBody(buildHoodGrid(), p)
        c.addChrome(MeshBuilder.createBox(0.036f, 0.022f, 1.32f), chrome, ty = 0.81f, tz = 1.48f, rx = 0.042f)
        c.addTrim(MeshBuilder.createBox(1.36f, 0.022f, 0.12f), grilleDark, ty = 0.845f, tz = 0.76f)

        // 3. Left & Right Sculpted 1964 Impala Side Panels + Full-Length Jet-Age Chrome Spear + Skirts
        for (side in floatArrayOf(-1f, 1f)) {
            c.addBody(buildSideBodyGrid(side), p)
            c.addChrome(buildWheelArchLip(side, isFront = true), chrome)
            // Classic Impala low rear quarter wheel eyebrow / partial skirt
            c.addBody(buildWheelArchLip(side, isFront = false), p)

            // Full-length iconic 1964 Impala horizontal chrome body-side molding + white/accent insert strip
            c.addChrome(MeshBuilder.createBox(0.034f, 0.042f, 4.54f), chrome, tx = side * 0.946f, ty = 0.675f, tz = 0.0f)
            c.addBody(MeshBuilder.createBox(0.038f, 0.018f, 4.18f), if (hasWhiteRoof) 0xFFF8FAFC.toInt() else chrome, tx = side * 0.950f, ty = 0.675f, tz = -0.04f)
            // Lower rocker chrome molding
            c.addChrome(MeshBuilder.createBox(0.028f, 0.034f, 2.02f), chrome, tx = side * 0.912f, ty = 0.245f, tz = 0.04f)

            // Door shut-lines & chrome push-button door handle
            c.addTrim(MeshBuilder.createBox(0.018f, 0.50f, 0.014f), darkTrim, tx = side * 0.932f, ty = 0.54f, tz = 0.78f)
            c.addTrim(MeshBuilder.createBox(0.018f, 0.52f, 0.014f), darkTrim, tx = side * 0.938f, ty = 0.54f, tz = -0.44f)
            c.addChrome(MeshBuilder.createBox(0.032f, 0.028f, 0.14f), chrome, tx = side * 0.945f, ty = 0.76f, tz = -0.24f)

            // Chrome side mirror on front fender/door
            c.addChrome(MeshBuilder.createBox(0.028f, 0.085f, 0.04f), chrome, tx = side * 0.92f, ty = 0.86f, tz = 0.64f, rz = -side * 0.26f)
            c.addChrome(MeshBuilder.createCylinder(0.062f, 0.062f, 0.045f, 12), chrome, tx = side * 0.97f, ty = 0.90f, tz = 0.64f, rx = PI.toFloat() * 0.5f)

            // Twin slanted chrome rear quarter antennas (iconic Lowrider look)
            c.addChrome(MeshBuilder.createCylinder(0.010f, 0.006f, 0.72f, 8), chrome, tx = side * 0.82f, ty = 1.12f, tz = -2.14f, rx = -0.28f)
        }

        // 4. Long Trunk Decklid (sloped gently toward rear chrome cove)
        c.addBody(buildTrunkGrid(), p)

        // 5. Pillarless Hardtop Coupe Greenhouse + Crisp White/Body-Color Roof
        val roofCol = if (hasWhiteRoof) 0xFFF8FAFC.toInt() else p
        CabinBuilder.assembleCabin(
            CabinSpec(
                zFrontBot = 0.78f, yFrontBot = 0.845f, wFrontBot = 0.916f,
                zFrontTop = 0.34f, yFrontTop = 1.270f, wFrontTop = 0.715f,
                zRearBot = -1.26f, yRearBot = 0.838f, wRearBot = 0.916f,
                zRearTop = -0.84f, yRearTop = 1.270f, wRearTop = 0.710f,
                midRoofZ = -0.24f, midRoofY = 1.288f, midRoofW = 0.725f,
                midBeltZ = -0.24f, midBeltY = 0.842f, midBeltW = 0.918f,
                roofCrownY = 0.022f,
                windshieldCrownZ = 0.034f,
                rearGlassCrownZ = 0.028f,
                aPillarWidthZ = 0.052f,
                bPillarZ = -0.22f,
                bPillarWidthZ = 0.022f,
                bPillarIsChrome = true,
                cPillarBotWidthZ = 0.155f,
                cPillarTopWidthZ = 0.115f,
                roofColor = roofCol,
                pillarColor = roofCol,
                chromeColor = chrome,
                useChromeBeltTrim = true
            ),
            c
        )

        // 6. Front Fascia: Sealed Front Backing, Wide Chrome Eggcrate Grille + Quad Round Headlights + Heavy Chrome Bumper
        c.addBody(buildFrontFasciaPanel(), p)
        c.addTrim(MeshBuilder.createBox(1.80f, 0.22f, 0.05f), grilleDark, ty = 0.56f, tz = 2.345f)
        c.addChrome(MeshBuilder.createBox(1.84f, 0.024f, 0.060f), chrome, ty = 0.675f, tz = 2.355f)
        c.addChrome(MeshBuilder.createBox(1.84f, 0.024f, 0.060f), chrome, ty = 0.445f, tz = 2.355f)
        // Eggcrate chrome horizontal & vertical grille bars in center
        for (row in -1..1) {
            c.addChrome(MeshBuilder.createBox(0.84f, 0.014f, 0.045f), chrome, ty = 0.56f + row * 0.056f, tz = 2.362f)
        }
        for (col in -5..5) {
            c.addChrome(MeshBuilder.createBox(0.016f, 0.21f, 0.045f), chrome, tx = col * 0.075f, ty = 0.56f, tz = 2.362f)
        }
        // Center Chevrolet bowtie/badge
        c.addChrome(MeshBuilder.createBox(0.11f, 0.045f, 0.035f), chrome, ty = 0.56f, tz = 2.382f)

        // Iconic 1964 Impala Quad Round Headlights (2 per side) with clean Z separation & subtle fender follow angle
        for (side in floatArrayOf(-1f, 1f)) {
            val yaw = side * 0.05f
            val sinY = sin(yaw)
            val cosY = cos(yaw)
            for (hx in floatArrayOf(0.54f, 0.74f)) {
                val bz = 2.352f - (hx - 0.54f) * 0.04f
                c.addChrome(
                    MeshBuilder.createCylinder(0.092f, 0.092f, 0.055f, 14),
                    chrome,
                    tx = side * hx, ty = 0.56f, tz = bz,
                    rx = PI.toFloat() * 0.5f, ry = yaw
                )
                c.addHead(
                    MeshBuilder.createCylinder(0.074f, 0.074f, 0.04f, 14),
                    0xFFFFF8DC.toInt(),
                    tx = side * hx + sinY * 0.024f, ty = 0.56f, tz = bz + cosY * 0.024f,
                    rx = PI.toFloat() * 0.5f, ry = yaw
                )
            }
            // Amber turn indicators in front bumper valance
            c.addAmber(MeshBuilder.createBox(0.15f, 0.05f, 0.05f), amber, tx = side * 0.62f, ty = 0.34f, tz = 2.365f)
        }

        // Heavy Wraparound Chrome Front & Rear Bumpers
        c.addChrome(MeshBuilder.createBox(1.94f, 0.125f, 0.12f), chrome, ty = 0.39f, tz = 2.40f)
        c.addChrome(MeshBuilder.createBox(1.94f, 0.125f, 0.12f), chrome, ty = 0.39f, tz = -2.40f)
        for (side in floatArrayOf(-1f, 1f)) {
            c.addChrome(MeshBuilder.createBox(0.09f, 0.12f, 0.28f), chrome, tx = side * 0.94f, ty = 0.39f, tz = 2.28f)
            c.addChrome(MeshBuilder.createBox(0.09f, 0.12f, 0.28f), chrome, tx = side * 0.94f, ty = 0.39f, tz = -2.28f)
            // Bumper vertical overriders
            c.addChrome(MeshBuilder.createBox(0.055f, 0.17f, 0.055f), chrome, tx = side * 0.42f, ty = 0.40f, tz = 2.45f)
            c.addChrome(MeshBuilder.createBox(0.055f, 0.17f, 0.055f), chrome, tx = side * 0.42f, ty = 0.40f, tz = -2.45f)
        }

        // 7. Iconic 1964 Impala Rear Cove: Sealed Backing, Brushed Silver U-Trim + 6 Round Triple-Pod Taillights
        c.addBody(buildRearCovePanel(), p)
        c.addTrim(MeshBuilder.createBox(1.80f, 0.23f, 0.05f), brushedSilver, ty = 0.60f, tz = -2.348f)
        c.addChrome(MeshBuilder.createBox(1.82f, 0.022f, 0.060f), chrome, ty = 0.72f, tz = -2.358f)
        c.addChrome(MeshBuilder.createBox(1.82f, 0.022f, 0.060f), chrome, ty = 0.48f, tz = -2.358f)
        for (side in floatArrayOf(-1f, 1f)) {
            // 3 round taillights per side (outer 2 red + inner 1 white reverse!)
            val pods = listOf(0.75f to true, 0.59f to true, 0.43f to false)
            for ((px, isRed) in pods) {
                c.addChrome(MeshBuilder.createCylinder(0.068f, 0.068f, 0.050f, 12), chrome, tx = side * px, ty = 0.60f, tz = -2.365f, rx = PI.toFloat() * 0.5f)
                if (isRed) {
                    c.addTail(MeshBuilder.createCylinder(0.052f, 0.052f, 0.036f, 12), redTail, tx = side * px, ty = 0.60f, tz = -2.385f, rx = PI.toFloat() * 0.5f)
                } else {
                    c.addHead(MeshBuilder.createCylinder(0.052f, 0.052f, 0.036f, 12), 0xFFF1F5F9.toInt(), tx = side * px, ty = 0.60f, tz = -2.385f, rx = PI.toFloat() * 0.5f)
                }
            }
        }
        // Center Impala badge + dual chrome exhaust pipes
        c.addChrome(MeshBuilder.createCylinder(0.055f, 0.055f, 0.04f, 12), chrome, ty = 0.60f, tz = -2.382f, rx = PI.toFloat() * 0.5f)
        for (ex in floatArrayOf(-0.58f, 0.58f)) {
            c.addChrome(MeshBuilder.createCylinder(0.045f, 0.045f, 0.24f, 10), chrome, tx = ex, ty = 0.245f, tz = -2.39f, rx = PI.toFloat() * 0.5f)
        }

        // Mercosul plates
        val frontPlate = MeshBuilder.transformMesh(MeshBuilder.createPlaneXY(0.42f, 0.14f), ty = 0.29f, tz = 2.40f)
        val rearPlate = MeshBuilder.transformMesh(MeshBuilder.createPlaneXY(0.42f, 0.14f), ty = 0.36f, tz = -2.41f, ry = PI.toFloat())
        extraDecals.add(5 to MeshBuilder.merge(listOf(frontPlate, rearPlate)))

        val wStyle = when {
            isSs -> WheelStyle.MUSCLE_5SPOKE
            skin == Impala64Skin.AZUL_WHITE_TOP -> WheelStyle.BABY_MOON
            else -> WheelStyle.WIRE_LOWRIDER
        }

        return CarBlueprint(
            style = CarBodyStyle.LOWRIDER,
            wheelStyle = wStyle,
            wheelRadius = WHEEL_RADIUS,
            wheelWidth = WHEEL_WIDTH,
            wheelTrackX = WHEEL_TRACK_X,
            frontAxleZ = FRONT_AXLE_Z,
            rearAxleZ = REAR_AXLE_Z,
            roofY = ROOF_Y,
            hoodY = 0.84f,
            lengthZ = 4.86f
        )
    }

    private fun hoodSurfaceY(z: Float, xAbs: Float, hw: Float = halfWidthAtZ(z)): Float {
        val u = ((z - 0.76f) / (2.34f - 0.76f)).coerceIn(0f, 1f)
        val crown = (1f - (xAbs / hw.coerceAtLeast(0.1f)).coerceIn(0f, 1f).pow(2f)) * 0.022f
        return beltYAtZ(z) - 0.015f * u.pow(2f) + crown
    }

    private fun buildHoodGrid(): MeshData {
        val xsNorm = floatArrayOf(-1f, -0.74f, -0.38f, 0f, 0.38f, 0.74f, 1f)
        val zSteps = 8
        val grid = ArrayList<List<FloatArray>>(zSteps + 2)
        for (zi in 0..zSteps) {
            val u = zi.toFloat() / zSteps
            val z = 0.76f + (2.34f - 0.76f) * u
            val hw = halfWidthAtZ(z) - 0.004f
            grid.add(xsNorm.map { xn ->
                val x = xn * hw
                floatArrayOf(x, hoodSurfaceY(z, abs(x), hw), z)
            })
        }
        val hwNose = halfWidthAtZ(2.35f) - 0.004f
        grid.add(xsNorm.map { xn ->
            val x = xn * hwNose
            floatArrayOf(x, hoodSurfaceY(2.35f, abs(x), hwNose) - 0.048f, 2.36f)
        })
        return MeshBuilder.createSmoothGrid(grid, outX = 0f, outY = 0.9f, outZ = 0.35f, creaseRow = zSteps)
    }

    private fun buildFrontFasciaPanel(): MeshData {
        val xs = floatArrayOf(-0.90f, -0.60f, -0.30f, 0f, 0.30f, 0.60f, 0.90f)
        val ys = floatArrayOf(0.28f, 0.52f, 0.75f)
        val grid = ys.map { y ->
            xs.map { x -> floatArrayOf(x, y, 2.332f) }
        }
        return MeshBuilder.createSmoothGrid(grid, outX = 0f, outY = 0f, outZ = 1f)
    }

    private fun buildRearCovePanel(): MeshData {
        val xs = floatArrayOf(-0.90f, -0.60f, -0.30f, 0f, 0.30f, 0.60f, 0.90f)
        val ys = floatArrayOf(0.28f, 0.52f, 0.74f)
        val grid = ys.map { y ->
            xs.map { x -> floatArrayOf(x, y, -2.332f) }
        }
        return MeshBuilder.createSmoothGrid(grid, outX = 0f, outY = 0f, outZ = -1f)
    }

    private fun buildTrunkGrid(): MeshData {
        val xsNorm = floatArrayOf(-1f, -0.68f, -0.34f, 0f, 0.34f, 0.68f, 1f)
        val zs = floatArrayOf(-1.26f, -1.64f, -2.02f, -2.35f)
        val grid = zs.mapIndexed { zi, z ->
            val u = zi / 3f
            val hw = halfWidthAtZ(z) - 0.004f
            xsNorm.map { xn ->
                val x = xn * hw
                val crown = (1f - (abs(xn)).pow(2f)) * 0.016f
                floatArrayOf(x, 0.835f - 0.095f * u + crown, z)
            }
        }
        return MeshBuilder.createSmoothGrid(grid, outX = 0f, outY = 1f, outZ = 0f)
    }

    private fun beltYAtZ(z: Float): Float = when {
        z >= 0.76f -> 0.845f - 0.095f * ((z - 0.76f) / 1.58f).coerceIn(0f, 1f)
        z <= -1.26f -> 0.835f - 0.095f * ((-1.26f - z) / 1.09f).coerceIn(0f, 1f)
        else -> 0.840f
    }

    private fun halfWidthAtZ(z: Float): Float = when {
        z >= 1.78f -> 0.93f - 0.025f * ((z - 1.78f) / 0.58f).coerceIn(0f, 1f)
        z <= -1.78f -> 0.93f - 0.025f * ((-1.78f - z) / 0.58f).coerceIn(0f, 1f)
        else -> 0.93f
    }

    private fun buildSideBodyGrid(side: Float): MeshData {
        val stations = listOf(
            2.34f to 0.27f,
            1.90f to 0.25f,
            1.80f to 0.54f,
            1.68f to 0.65f,
            1.46f to 0.675f,
            1.24f to 0.65f,
            1.12f to 0.54f,
            1.00f to 0.24f,
            0.34f to 0.23f,
            -0.32f to 0.23f,
            -0.98f to 0.24f,
            -1.10f to 0.52f,
            -1.22f to 0.62f,
            -1.42f to 0.64f,
            -1.62f to 0.62f,
            -1.74f to 0.52f,
            -1.86f to 0.26f,
            -2.34f to 0.28f
        )
        val grid = Array(4) { ArrayList<FloatArray>(stations.size) }
        for ((z, botY) in stations) {
            val beltY = beltYAtZ(z)
            val hw = halfWidthAtZ(z)
            val creaseY = max(botY + 0.04f, beltY - 0.145f)
            val midY = botY + (creaseY - botY) * 0.52f
            grid[0].add(floatArrayOf(side * (hw - 0.028f), botY, z))
            grid[1].add(floatArrayOf(side * (hw + 0.014f), midY, z))
            grid[2].add(floatArrayOf(side * (hw + 0.028f), creaseY, z))
            grid[3].add(floatArrayOf(side * (hw - 0.012f), beltY, z))
        }
        return MeshBuilder.createSmoothGrid(grid.toList(), outX = side, outY = 0f, outZ = 0f, creaseRow = 2)
    }

    private fun buildWheelArchLip(side: Float, isFront: Boolean): MeshData {
        val pts = if (isFront) {
            listOf(
                1.88f to 0.26f, 1.80f to 0.54f, 1.68f to 0.65f,
                1.46f to 0.675f, 1.24f to 0.65f, 1.12f to 0.54f, 1.04f to 0.26f
            )
        } else {
            listOf(
                -1.02f to 0.26f, -1.10f to 0.52f, -1.22f to 0.62f,
                -1.42f to 0.64f, -1.62f to 0.62f, -1.74f to 0.52f, -1.82f to 0.28f
            )
        }
        val cz = if (isFront) FRONT_AXLE_Z else REAR_AXLE_Z
        val grid = listOf(ArrayList<FloatArray>(), ArrayList<FloatArray>(), ArrayList<FloatArray>())
        for ((z, y) in pts) {
            val hw = halfWidthAtZ(z) + 0.016f
            val dz = z - cz
            val dy = y - 0.35f
            val len = hypot(dz, dy).coerceAtLeast(0.01f)
            val oz = z + (dz / len) * 0.045f
            val oy = (y + (dy / len) * 0.045f).coerceAtLeast(0.25f)
            grid[0].add(floatArrayOf(side * hw, y, z))
            grid[1].add(floatArrayOf(side * (hw + 0.036f), (y + oy) * 0.5f, (z + oz) * 0.5f))
            grid[2].add(floatArrayOf(side * (hw + 0.008f), oy, oz))
        }
        return MeshBuilder.createSmoothGrid(grid, outX = side, outY = 0.1f, outZ = 0f)
    }
}
