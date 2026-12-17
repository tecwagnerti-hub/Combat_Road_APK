package com.example.combatroad.gl

import com.example.combatroad.game.Catalog
import com.example.combatroad.model.CarBodyStyle
import com.example.combatroad.model.CarSpec
import com.example.combatroad.model.GolQuadradoSkin
import kotlin.math.*

/**
 * High-fidelity VW Gol G1 "Quadrado" 3D geometry generator:
 * - Authentic boxy '80s/'90s 2-door hatch silhouette with straight horizontal crease, flat boxy hood,
 *   upright windshield & steep boxy C-pillars via CabinBuilder
 * - VERDE_LIMAO_TUNADO: Exact match to lime-green tuned Gol Quadrado — matte-black vented hood w/
 *   chrome hood pins, 4 diagonal fender gills behind front arch, black VW slatted grille, rectangular
 *   headlamps w/ smoked corner blinkers, body-colored bumper w/ black rubbing strip & fog lights,
 *   clean painted side skirts, and 5-spoke star alloy rims
 * - PRATA_AP_TURBO / BRANCO_GTS / VERMELHO_GTI: Classic tuned AP Turbo & GTS/GTi trim with front chin
 *   spoiler, rear hatch spoiler, and performance exhaust
 * - STOCK_PRATA_91: Authentic Brazuka 1.0 stock trim with matte-black bumpers, side molding & steelies
 */
object GolQuadradoGeometry {

    private const val FRONT_AXLE_Z = 1.21f
    private const val REAR_AXLE_Z = -1.21f
    private const val WHEEL_RADIUS = 0.34f
    private const val WHEEL_WIDTH = 0.265f
    private const val WHEEL_TRACK_X = 0.855f
    private const val ROOF_Y = 1.385f

    fun assembleGolQuadrado(
        spec: CarSpec,
        bodyParts: MutableList<MeshData>,
        trimParts: MutableList<MeshData>,
        headParts: MutableList<MeshData>,
        tailParts: MutableList<MeshData>,
        chromeParts: MutableList<MeshData>,
        amberParts: MutableList<MeshData>,
        extraDecals: MutableList<Pair<Int, MeshData>>
    ): CarBlueprint {
        val skin = Catalog.getGolQuadradoSkin(spec)
        val isLimeTuned = skin == GolQuadradoSkin.VERDE_LIMAO_TUNADO
        val isApTurbo = skin == GolQuadradoSkin.PRATA_AP_TURBO
        val isGts = skin == GolQuadradoSkin.BRANCO_GTS
        val isGti = skin == GolQuadradoSkin.VERMELHO_GTI
        val isStock91 = skin == GolQuadradoSkin.STOCK_PRATA_91
        val isTuned = !isStock91

        val p = spec.primaryHex
        val darkTrim = 0xFF141820.toInt()
        val matteBlack = 0xFF181C24.toInt()
        val wheelWellDark = 0xFF090C11.toInt()
        val grilleDark = 0xFF0B0E14.toInt()
        val smokedGlass = 0xFF1C2330.toInt()
        val chrome = 0xFFDCE6F0.toInt()
        val redTail = 0xFFEF4444.toInt()
        val gtiGreyBumper = 0xFF64748B.toInt()
        val amber = 0xFFF59E0B.toInt()

        val c = CarMeshCollector(bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts, p, darkTrim, chrome)

        // 1. Sloped Underbody Tub + Closed Wheelhouse Liners (zero protruding black slabs)
        c.addTrim(
            MeshBuilder.createSlopedUnderbodyTub(
                width = 1.46f, yBottom = 0.28f,
                zRear = -1.74f, yRearTop = 0.82f, zRearTop = -1.45f,
                yBeltMid = 0.81f, zCowl = 0.73f, yCowlTop = 0.81f,
                zFront = 1.76f, yFrontTop = 0.67f, topTaperX = 0.12f
            ),
            wheelWellDark
        )
        for (side in floatArrayOf(-1f, 1f)) {
            for (wz in floatArrayOf(FRONT_AXLE_Z, REAR_AXLE_Z)) {
                c.addTrim(
                    MeshBuilder.createCylinder(0.41f, 0.41f, 0.34f, 14),
                    wheelWellDark,
                    tx = side * 0.66f, ty = WHEEL_RADIUS + 0.02f, tz = wz,
                    rz = PI.toFloat() * 0.5f
                )
            }
        }

        // 2. Boxy Flat Gol Quadrado Hood (Matte-Black Vented Hood + Hood Pins on Lime Tuned / AP Turbo!)
        val hasBlackHood = isLimeTuned || isApTurbo
        c.addBody(buildHoodGrid(), if (hasBlackHood) matteBlack else p)
        if (hasBlackHood) {
            // Dual side hood louver vents + 2 chrome racing hood pins (photo 7!)
            for (side in floatArrayOf(-1f, 1f)) {
                for (vz in floatArrayOf(1.10f, 1.24f, 1.38f)) {
                    c.addTrim(MeshBuilder.createBox(0.24f, 0.018f, 0.055f), grilleDark, tx = side * 0.44f, ty = 0.858f - (vz - 1.10f) * 0.08f, tz = vz)
                }
                c.addChrome(MeshBuilder.createCylinder(0.024f, 0.024f, 0.018f, 10), chrome, tx = side * 0.54f, ty = 0.785f, tz = 1.72f)
            }
        }
        c.addTrim(MeshBuilder.createBox(1.26f, 0.022f, 0.11f), grilleDark, ty = 0.885f, tz = 0.73f)
        for (wx in floatArrayOf(-0.22f, 0.18f)) {
            c.addTrim(MeshBuilder.createBox(0.32f, 0.015f, 0.020f), darkTrim, tx = wx, ty = 0.915f, tz = 0.71f, rz = 0.08f)
        }

        // 3. Boxy Gol Quadrado Sides, Arch Lips, Side Skirts, 4 Fender Gills (Photo 7!) & Square Mirrors
        val skirtCol = when {
            isGti -> gtiGreyBumper
            isTuned -> p
            else -> matteBlack
        }
        for (side in floatArrayOf(-1f, 1f)) {
            c.addBody(buildSideBodyGrid(side), p)
            c.addBody(buildWheelArchLip(side, isFront = true, flare = 0.044f), if (isGti) gtiGreyBumper else if (isStock91) p else p)
            c.addBody(buildWheelArchLip(side, isFront = false, flare = 0.048f), if (isGti) gtiGreyBumper else p)

            if (isTuned) {
                // Clean lower side skirt matching photo 7
                c.addBody(MeshBuilder.createBox(0.075f, 0.115f, 1.66f), skirtCol, tx = side * 0.865f, ty = 0.255f, tz = 0.0f)
                c.addTrim(MeshBuilder.createBox(0.080f, 0.032f, 1.66f), matteBlack, tx = side * 0.868f, ty = 0.355f, tz = 0.0f)
            } else {
                // Classic Gol 1000 black side rubbing strip
                c.addTrim(MeshBuilder.createBox(0.026f, 0.065f, 1.64f), matteBlack, tx = side * 0.858f, ty = 0.44f, tz = 0.0f)
            }

            // 4 diagonal fender extraction gills behind front wheel arch (exact match to photo 7!)
            if (isLimeTuned || isApTurbo) {
                for (g in 0..3) {
                    c.addTrim(
                        MeshBuilder.createBox(0.024f, 0.095f, 0.020f),
                        grilleDark,
                        tx = side * 0.858f, ty = 0.72f, tz = 0.88f - g * 0.048f,
                        rx = 0.24f
                    )
                }
            }

            // 2-door shut lines & classic black VW door handles
            c.addTrim(MeshBuilder.createBox(0.018f, 0.50f, 0.014f), darkTrim, tx = side * 0.852f, ty = 0.58f, tz = 0.65f)
            c.addTrim(MeshBuilder.createBox(0.018f, 0.52f, 0.014f), darkTrim, tx = side * 0.854f, ty = 0.58f, tz = -0.48f)
            c.addTrim(MeshBuilder.createBox(0.032f, 0.034f, 0.140f), matteBlack, tx = side * 0.868f, ty = 0.77f, tz = -0.32f)

            // Square vintage Gol Quadrado matte-black side mirrors
            c.addTrim(MeshBuilder.createBox(0.034f, 0.13f, 0.14f), darkTrim, tx = side * 0.825f, ty = 0.93f, tz = 0.62f)
            c.addTrim(MeshBuilder.createBox(0.055f, 0.040f, 0.058f), matteBlack, tx = side * 0.850f, ty = 0.89f, tz = 0.58f)
            c.addTrim(MeshBuilder.createBox(0.155f, 0.095f, 0.110f), matteBlack, tx = side * 0.935f, ty = 0.905f, tz = 0.57f)
        }
        // Round fuel cap on right-rear quarter (-X)
        c.addTrim(MeshBuilder.createCylinder(0.055f, 0.055f, 0.018f, 14), darkTrim, tx = -0.840f, ty = 0.80f, tz = -1.46f, rz = PI.toFloat() * 0.5f)
        c.addBody(MeshBuilder.createCylinder(0.050f, 0.050f, 0.022f, 14), p, tx = -0.841f, ty = 0.80f, tz = -1.46f, rz = PI.toFloat() * 0.5f)

        // 4. Watertight Boxy 2-Door Gol Quadrado Greenhouse via CabinBuilder
        CabinBuilder.assembleCabin(
            CabinSpec(
                zFrontBot = 0.72f, yFrontBot = 0.890f, wFrontBot = 0.838f,
                zFrontTop = 0.28f, yFrontTop = 1.365f, wFrontTop = 0.688f,
                zRearBot = -1.78f, yRearBot = 0.915f, wRearBot = 0.812f,
                zRearTop = -1.36f, yRearTop = 1.355f, wRearTop = 0.680f,
                midRoofZ = -0.54f, midRoofY = 1.380f, midRoofW = 0.698f,
                midBeltZ = -0.50f, midBeltY = 0.902f, midBeltW = 0.835f,
                roofCrownY = 0.018f,
                windshieldCrownZ = 0.024f,
                rearGlassCrownZ = 0.018f,
                aPillarWidthZ = 0.054f,
                bPillarZ = -0.36f,
                bPillarWidthZ = 0.064f,
                cPillarBotWidthZ = 0.205f,
                cPillarTopWidthZ = 0.145f,
                roofColor = p,
                pillarColor = p,
                bPillarColor = darkTrim,
                trimColor = darkTrim
            ),
            c
        )

        // 5. Classic Boxy Gol G1 Front Fascia: Closed Nose Panel, Black Slatted Grille, Rectangular Lights + Corner Blinkers, Enveloping Bumpers
        c.addBody(buildFrontFasciaPanel(), p)
        // Black multi-slat horizontal grille + 3D VW chrome emblem + GTi/GTS badge
        c.addTrim(MeshBuilder.createBox(0.74f, 0.19f, 0.06f), grilleDark, ty = 0.640f, tz = 1.880f)
        for (slat in -1..1) {
            c.addTrim(MeshBuilder.createBox(0.72f, 0.018f, 0.068f), 0xFF282E3A.toInt(), ty = 0.640f + slat * 0.052f, tz = 1.888f)
        }
        c.addChrome(MeshBuilder.createCylinder(0.068f, 0.068f, 0.036f, 16), chrome, ty = 0.642f, tz = 1.912f, rx = PI.toFloat() * 0.5f)
        c.addTrim(MeshBuilder.createCylinder(0.052f, 0.052f, 0.040f, 16), grilleDark, ty = 0.642f, tz = 1.914f, rx = PI.toFloat() * 0.5f)
        c.addChrome(MeshBuilder.createBox(0.015f, 0.082f, 0.044f), chrome, tx = -0.020f, ty = 0.642f, tz = 1.917f, rz = -0.25f)
        c.addChrome(MeshBuilder.createBox(0.015f, 0.082f, 0.044f), chrome, tx = 0.020f, ty = 0.642f, tz = 1.917f, rz = 0.25f)
        if (isGti || isGts) {
            c.addTrim(MeshBuilder.createBox(0.10f, 0.030f, 0.025f), redTail, tx = 0.24f, ty = 0.605f, tz = 1.915f)
        }

        // Rectangular Gol G1 headlights + flush wraparound corner turn signals (zero overlap!)
        for (side in floatArrayOf(-1f, 1f)) {
            c.addTrim(MeshBuilder.createBox(0.26f, 0.190f, 0.065f), 0xFFCBD5E1.toInt(), tx = side * 0.515f, ty = 0.640f, tz = 1.878f)
            c.addHead(MeshBuilder.createBox(0.23f, 0.155f, 0.045f), 0xFFFFFBEB.toInt(), tx = side * 0.515f, ty = 0.640f, tz = 1.894f)
            // Corner turn signal wrapping cleanly around the front fender corner (+side yaw!)
            val blinkerYaw = side * 0.22f
            val blinkerCol = if (isLimeTuned || isApTurbo || isGti || isGts) smokedGlass else amber
            c.addTrim(MeshBuilder.createBox(0.125f, 0.185f, 0.075f), blinkerCol, tx = side * 0.720f, ty = 0.640f, tz = 1.855f, ry = blinkerYaw)
            c.addAmber(
                MeshBuilder.createBox(0.075f, 0.095f, 0.045f), amber,
                tx = side * 0.720f + sin(blinkerYaw) * 0.024f, ty = 0.640f, tz = 1.855f + cos(blinkerYaw) * 0.024f,
                ry = blinkerYaw
            )
        }

        // Enveloping Wraparound Front Bumper + Corner Extensions + Black Rubbing Strip + Chin Spoiler + Fog Lamps
        val frontBumperCol = when {
            isGti -> gtiGreyBumper
            isTuned -> p
            else -> matteBlack
        }
        c.addBody(MeshBuilder.createBox(1.74f, 0.16f, 0.16f), frontBumperCol, ty = 0.445f, tz = 1.91f)
        for (side in floatArrayOf(-1f, 1f)) {
            c.addBody(MeshBuilder.createBox(0.085f, 0.16f, 0.24f), frontBumperCol, tx = side * 0.835f, ty = 0.445f, tz = 1.78f)
        }
        c.addTrim(MeshBuilder.createBox(1.76f, 0.048f, 0.175f), matteBlack, ty = 0.495f, tz = 1.925f)
        if (isGts || isGti) {
            c.addTrim(MeshBuilder.createBox(1.76f, 0.016f, 0.180f), redTail, ty = 0.460f, tz = 1.928f)
        }
        // Lower painted/black chin apron with central intake & rectangular corner fog lights
        c.addBody(MeshBuilder.createBox(1.68f, 0.145f, 0.14f), frontBumperCol, ty = 0.305f, tz = 1.90f)
        c.addTrim(MeshBuilder.createBox(0.76f, 0.095f, 0.08f), grilleDark, ty = 0.300f, tz = 1.94f)
        if (isTuned) {
            for (side in floatArrayOf(-1f, 1f)) {
                c.addTrim(MeshBuilder.createBox(0.20f, 0.080f, 0.055f), grilleDark, tx = side * 0.58f, ty = 0.305f, tz = 1.945f)
                c.addHead(MeshBuilder.createBox(0.16f, 0.056f, 0.038f), 0xFFFFF8DC.toInt(), tx = side * 0.58f, ty = 0.305f, tz = 1.960f)
            }
        }

        // 6. Boxy Gol G1 Rear Fascia: Horizontal Multi-Color / Smoked Fumê Taillights, Hatch Panel & Enveloping Bumper
        c.addBody(buildRearHatchPanel(), p)
        // Rear wiper + subtle GTS/GTi hatch edge spoiler
        c.addTrim(MeshBuilder.createBox(0.28f, 0.016f, 0.020f), darkTrim, tx = -0.14f, ty = 0.940f, tz = -1.785f)
        if (isGts || isGti) {
            c.addTrim(MeshBuilder.createBox(1.30f, 0.045f, 0.15f), matteBlack, ty = 1.365f, tz = -1.45f, rx = -0.06f)
        }

        // Iconic horizontal boxy Gol Quadrado multi-band taillights (smoked fumê on GTi/GTS/Tuned) + black center trim strip
        val tailHousingCol = if (isGti || isGts || isLimeTuned) 0xFF1F242D.toInt() else 0xFF450A0A.toInt()
        c.addTrim(MeshBuilder.createBox(0.76f, 0.165f, 0.040f), darkTrim, ty = 0.720f, tz = -1.872f)
        for (side in floatArrayOf(-1f, 1f)) {
            c.addTrim(MeshBuilder.createBox(0.42f, 0.175f, 0.065f), tailHousingCol, tx = side * 0.59f, ty = 0.725f, tz = -1.875f)
            c.addTail(MeshBuilder.createBox(0.39f, 0.080f, 0.045f), redTail, tx = side * 0.59f, ty = 0.685f, tz = -1.896f)
            c.addAmber(MeshBuilder.createBox(0.20f, 0.065f, 0.045f), if (isGti || isGts) 0xFFB45309.toInt() else amber, tx = side * 0.68f, ty = 0.760f, tz = -1.896f)
            c.addHead(MeshBuilder.createBox(0.18f, 0.065f, 0.045f), if (isGti || isGts) 0xFF94A3B8.toInt() else 0xFFF1F5F9.toInt(), tx = side * 0.49f, ty = 0.760f, tz = -1.896f)
        }

        // Enveloping Rear bumper + corner wraps + black rubbing strip + chrome exhaust tailpipe
        c.addBody(MeshBuilder.createBox(1.74f, 0.22f, 0.16f), frontBumperCol, ty = 0.41f, tz = -1.88f)
        for (side in floatArrayOf(-1f, 1f)) {
            c.addBody(MeshBuilder.createBox(0.085f, 0.22f, 0.24f), frontBumperCol, tx = side * 0.835f, ty = 0.41f, tz = -1.75f)
        }
        c.addTrim(MeshBuilder.createBox(1.76f, 0.048f, 0.175f), matteBlack, ty = 0.475f, tz = -1.895f)
        c.addTrim(MeshBuilder.createBox(1.68f, 0.090f, 0.14f), grilleDark, ty = 0.265f, tz = -1.87f)
        c.addChrome(
            MeshBuilder.createCylinder(0.048f, 0.048f, 0.22f, 10),
            chrome,
            tx = 0.52f, ty = 0.250f, tz = -1.92f,
            rx = PI.toFloat() * 0.5f
        )

        // 7. Mercosul License Plates Front & Rear
        val frontPlate = MeshBuilder.transformMesh(MeshBuilder.createPlaneXY(0.40f, 0.135f), ty = 0.34f, tz = 1.995f)
        val rearPlate = MeshBuilder.transformMesh(MeshBuilder.createPlaneXY(0.40f, 0.135f), ty = 0.70f, tz = -1.885f, ry = PI.toFloat())
        extraDecals.add(5 to MeshBuilder.merge(listOf(frontPlate, rearPlate)))

        val wStyle = when {
            isLimeTuned || isGts || isGti -> WheelStyle.F40_STAR
            isApTurbo -> WheelStyle.FORGED_SPOKE
            else -> WheelStyle.STEELIE
        }

        return CarBlueprint(
            style = spec.bodyStyle,
            wheelStyle = wStyle,
            wheelRadius = WHEEL_RADIUS,
            wheelWidth = WHEEL_WIDTH,
            wheelTrackX = WHEEL_TRACK_X,
            frontAxleZ = FRONT_AXLE_Z,
            rearAxleZ = REAR_AXLE_Z,
            roofY = ROOF_Y,
            hoodY = 0.890f,
            lengthZ = 3.84f
        )
    }

    private fun hoodSurfaceY(z: Float, xAbs: Float): Float {
        val u = ((z - 0.73f) / (1.88f - 0.73f)).coerceIn(0f, 1f)
        val centerCrown = (1f - (xAbs / 0.82f).coerceIn(0f, 1f).pow(2.2f)) * 0.016f
        return 0.890f - 0.130f * u + centerCrown
    }

    private fun buildHoodGrid(): MeshData {
        val xsNorm = floatArrayOf(-1f, -0.72f, -0.36f, 0f, 0.36f, 0.72f, 1f)
        val zSteps = 6
        val grid = ArrayList<List<FloatArray>>(zSteps + 2)
        for (zi in 0..zSteps) {
            val u = zi.toFloat() / zSteps
            val z = 0.73f + (1.87f - 0.73f) * u
            grid.add(xsNorm.map { xn ->
                val x = xn * (halfWidthAtZ(z) - 0.004f)
                floatArrayOf(x, hoodSurfaceY(z, abs(x)), z)
            })
        }
        grid.add(xsNorm.map { xn ->
            val x = xn * (halfWidthAtZ(1.88f) - 0.006f)
            floatArrayOf(x, hoodSurfaceY(1.88f, abs(x)) - 0.045f, 1.89f)
        })
        return MeshBuilder.createSmoothGrid(grid, outX = 0f, outY = 0.9f, outZ = 0.4f, creaseRow = zSteps)
    }

    private fun buildFrontFasciaPanel(): MeshData {
        val xs = floatArrayOf(-0.815f, -0.56f, -0.28f, 0f, 0.28f, 0.56f, 0.815f)
        val ys = floatArrayOf(0.32f, 0.54f, 0.745f)
        val grid = ys.map { y ->
            xs.map { x ->
                val wrap = (abs(x) / 0.83f).pow(2.4f) * 0.055f
                floatArrayOf(x, y, 1.868f - wrap)
            }
        }
        return MeshBuilder.createSmoothGrid(grid, outX = 0f, outY = 0.05f, outZ = 1f)
    }

    private fun beltYAtZ(z: Float): Float = when {
        z >= 0.73f -> 0.890f - 0.130f * ((z - 0.73f) / (1.88f - 0.73f)).coerceIn(0f, 1f)
        else -> 0.890f + 0.025f * ((0.73f - z) / (0.73f - (-1.78f))).coerceIn(0f, 1f)
    }

    private fun halfWidthAtZ(z: Float): Float = when {
        z >= 1.56f -> 0.845f - 0.030f * ((z - 1.56f) / 0.34f).coerceIn(0f, 1f)
        z <= -1.56f -> 0.845f - 0.028f * ((-1.56f - z) / 0.34f).coerceIn(0f, 1f)
        else -> 0.845f
    }

    private fun buildSideBodyGrid(side: Float): MeshData {
        val stations = listOf(
            1.86f to 0.30f,
            1.60f to 0.28f,
            1.50f to 0.56f,
            1.38f to 0.67f,
            1.21f to 0.70f,
            1.04f to 0.67f,
            0.92f to 0.56f,
            0.82f to 0.27f,
            0.28f to 0.26f,
            -0.24f to 0.26f,
            -0.82f to 0.27f,
            -0.92f to 0.56f,
            -1.04f to 0.67f,
            -1.21f to 0.70f,
            -1.38f to 0.67f,
            -1.50f to 0.56f,
            -1.60f to 0.28f,
            -1.85f to 0.30f
        )
        val grid = Array(4) { ArrayList<FloatArray>(stations.size) }
        for ((z, botY) in stations) {
            val beltY = beltYAtZ(z)
            val hw = halfWidthAtZ(z)
            val creaseY = max(botY + 0.04f, beltY - 0.145f)
            val midY = botY + (creaseY - botY) * 0.52f
            grid[0].add(floatArrayOf(side * (hw - 0.018f), botY, z))
            grid[1].add(floatArrayOf(side * (hw + 0.010f), midY, z))
            grid[2].add(floatArrayOf(side * (hw + 0.020f), creaseY, z))
            grid[3].add(floatArrayOf(side * (hw - 0.008f), beltY, z))
        }
        return MeshBuilder.createSmoothGrid(grid.toList(), outX = side, outY = 0f, outZ = 0f, creaseRow = 2)
    }

    private fun buildWheelArchLip(side: Float, isFront: Boolean, flare: Float): MeshData {
        val pts = if (isFront) {
            listOf(
                1.56f to 0.28f, 1.50f to 0.56f, 1.38f to 0.67f,
                1.21f to 0.70f, 1.04f to 0.67f, 0.92f to 0.56f, 0.84f to 0.27f
            )
        } else {
            listOf(
                -0.84f to 0.27f, -0.92f to 0.56f, -1.04f to 0.67f,
                -1.21f to 0.70f, -1.38f to 0.67f, -1.50f to 0.56f, -1.56f to 0.28f
            )
        }
        val cz = if (isFront) FRONT_AXLE_Z else REAR_AXLE_Z
        val grid = listOf(ArrayList<FloatArray>(), ArrayList<FloatArray>(), ArrayList<FloatArray>())
        for ((z, y) in pts) {
            val hw = halfWidthAtZ(z) + 0.014f
            val dz = z - cz
            val dy = y - WHEEL_RADIUS
            val len = hypot(dz, dy).coerceAtLeast(0.01f)
            val oz = z + (dz / len) * 0.048f
            val oy = (y + (dy / len) * 0.048f).coerceAtLeast(0.26f)
            grid[0].add(floatArrayOf(side * hw, y, z))
            grid[1].add(floatArrayOf(side * (hw + flare), (y + oy) * 0.5f, (z + oz) * 0.5f))
            grid[2].add(floatArrayOf(side * (hw + 0.008f), oy, oz))
        }
        return MeshBuilder.createSmoothGrid(grid, outX = side, outY = 0.1f, outZ = 0f)
    }

    private fun buildRearHatchPanel(): MeshData {
        val xs = floatArrayOf(-0.820f, -0.50f, 0f, 0.50f, 0.820f)
        val grid = listOf(
            xs.map { x -> floatArrayOf(x, 0.36f, -1.855f) },
            xs.map { x -> floatArrayOf(x, 0.72f, -1.860f) },
            xs.map { x -> floatArrayOf(x * 0.99f, 0.915f, -1.780f) }
        )
        return MeshBuilder.createSmoothGrid(grid, outX = 0f, outY = 0.12f, outZ = -1f)
    }
}
