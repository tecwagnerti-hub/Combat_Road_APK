package com.example.combatroad.gl

import com.example.combatroad.game.Catalog
import com.example.combatroad.model.CarBodyStyle
import com.example.combatroad.model.CarSpec
import com.example.combatroad.model.UnoSkin
import kotlin.math.*

/**
 * High-fidelity Fiat Uno Mk1/Mk2 3D geometry generator:
 * - Authentic Giugiaro boxy wedge hood, steep A-pillars, 3-window side profile, and flat hatchback tail
 * - Real wheel-arch cutouts with dark wheelhouse liners and flared arch lips
 * - Classic Fiat 5-bar slanted chrome grille (3D physical bars), wraparound square headlights & corner turn signals
 * - Uno Turbo i.e. variant: glass sunroof, black cladding w/ red pinstripe, twin bumper fog lamps,
 *   black rear spoiler & hatch surround, round racing fuel cap, tricolor tail lamps, Speedline alloy wheels
 * - Uno da Firma / c/ Escada variants: matte-black bumpers, front chin lip, visible interior red roll-cage,
 *   and iconic roof rack with aluminum & red-tipped extension ladder
 */
object UnoGeometry {

    private const val FRONT_AXLE_Z = 1.18f
    private const val REAR_AXLE_Z = -1.16f
    private const val WHEEL_RADIUS = 0.335f
    private const val WHEEL_WIDTH = 0.255f
    private const val WHEEL_TRACK_X = 0.80f
    private const val ROOF_Y = 1.43f

    fun assembleUno(
        spec: CarSpec,
        bodyParts: MutableList<MeshData>,
        trimParts: MutableList<MeshData>,
        headParts: MutableList<MeshData>,
        tailParts: MutableList<MeshData>,
        chromeParts: MutableList<MeshData>,
        amberParts: MutableList<MeshData>,
        extraDecals: MutableList<Pair<Int, MeshData>>
    ): CarBlueprint {
        val skin = Catalog.getUnoSkin(spec)
        val isTurbo = skin == UnoSkin.TURBO_IE
        val hasLadder = !isTurbo
        val hasCage = skin == UnoSkin.FIRMA_ESCADA || skin == UnoSkin.VERMELHO_ESCADA

        val p = spec.primaryHex
        val s = spec.secondaryHex
        val a = spec.accentHex
        val glass = 0xFF132032.toInt()
        val darkTrim = 0xFF161A22.toInt()
        val wheelWellDark = 0xFF0A0D12.toInt()
        val grilleDark = 0xFF0E1117.toInt()
        val chrome = 0xFFD8E2EC.toInt()
        val redCol = 0xFFDC2626.toInt()
        val redTail = 0xFFEF4444.toInt()
        val amber = 0xFFF59E0B.toInt()

        val c = CarMeshCollector(bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts, p, darkTrim, chrome)

        // 1. Sloped Underbody Tub + Closed Cylindrical Wheelhouse Liners (zero protruding black slabs)
        c.addTrim(
            MeshBuilder.createSlopedUnderbodyTub(
                width = 1.44f, yBottom = 0.28f,
                zRear = -1.75f, yRearTop = 0.80f, zRearTop = -1.55f,
                yBeltMid = 0.80f, zCowl = 0.68f, yCowlTop = 0.79f,
                zFront = 1.76f, yFrontTop = 0.61f, topTaperX = 0.14f
            ),
            wheelWellDark
        )
        for (side in floatArrayOf(-1f, 1f)) {
            for (wz in floatArrayOf(FRONT_AXLE_Z, REAR_AXLE_Z)) {
                c.addTrim(
                    MeshBuilder.createCylinder(0.405f, 0.405f, 0.34f, 14),
                    wheelWellDark,
                    tx = side * 0.64f, ty = WHEEL_RADIUS + 0.015f, tz = wz,
                    rz = PI.toFloat() * 0.5f
                )
            }
        }

        // 2. Sculpted Sloped Hood + Front Nose Brow
        c.addBody(buildHoodGrid(), p)
        // Black cowl intake grille + single iconic Uno giant windshield wiper
        c.addTrim(MeshBuilder.createBox(1.18f, 0.025f, 0.12f), grilleDark, ty = 0.872f, tz = 0.71f)
        c.addTrim(MeshBuilder.createBox(0.52f, 0.018f, 0.024f), darkTrim, tx = 0.08f, ty = 0.96f, tz = 0.64f, rz = 0.24f)

        // 3. Left & Right Sculpted Side Panels (Real trapezoidal/arched wheel cutouts + crisp belt crease)
        for (side in floatArrayOf(-1f, 1f)) {
            c.addBody(buildSideBodyGrid(side), p)
            c.addBody(buildWheelArchLip(side, isFront = true), if (isTurbo || hasCage) darkTrim else p)
            c.addBody(buildWheelArchLip(side, isFront = false), if (isTurbo || hasCage) darkTrim else p)

            // Side bump strips (cladding) + Turbo i.e. signature red pinstripe along door/fenders
            val stripCol = darkTrim
            c.addTrim(MeshBuilder.createBox(0.036f, 0.105f, 1.54f), stripCol, tx = side * 0.848f, ty = 0.42f, tz = 0.01f)
            if (isTurbo) {
                // Turbo i.e. red pinstripe along side molding + rocker sill
                c.addTrim(MeshBuilder.createBox(0.042f, 0.024f, 1.54f), redCol, tx = side * 0.852f, ty = 0.455f, tz = 0.01f)
                c.addTrim(MeshBuilder.createBox(0.075f, 0.095f, 1.58f), darkTrim, tx = side * 0.835f, ty = 0.265f, tz = 0.01f)
                c.addTrim(MeshBuilder.createBox(0.080f, 0.022f, 1.56f), redCol, tx = side * 0.838f, ty = 0.295f, tz = 0.01f)
            }

            // Crisp door shut lines & recessed square Fiat door handle
            c.addTrim(MeshBuilder.createBox(0.018f, 0.48f, 0.014f), darkTrim, tx = side * 0.838f, ty = 0.58f, tz = 0.66f)
            c.addTrim(MeshBuilder.createBox(0.018f, 0.50f, 0.014f), darkTrim, tx = side * 0.842f, ty = 0.58f, tz = -0.34f)
            c.addTrim(MeshBuilder.createBox(0.028f, 0.042f, 0.12f), darkTrim, tx = side * 0.848f, ty = 0.78f, tz = -0.22f)

            // Boxy Uno side mirrors
            c.addTrim(MeshBuilder.createBox(0.14f, 0.095f, 0.11f), darkTrim, tx = side * 0.89f, ty = 0.90f, tz = 0.56f)
            c.addTrim(MeshBuilder.createBox(0.05f, 0.055f, 0.06f), darkTrim, tx = side * 0.81f, ty = 0.89f, tz = 0.56f)
        }

        // Right-rear racing fuel filler cap on Uno Turbo i.e.
        if (isTurbo) {
            c.addChrome(MeshBuilder.createCylinder(0.056f, 0.056f, 0.03f, 12), darkTrim, tx = 0.842f, ty = 0.78f, tz = -1.42f, rz = PI.toFloat() * 0.5f)
            c.addChrome(MeshBuilder.createCylinder(0.038f, 0.038f, 0.036f, 12), chrome, tx = 0.844f, ty = 0.78f, tz = -1.42f, rz = PI.toFloat() * 0.5f)
        }

        // 4. Greenhouse: Recessed Cabin Glass + Painted Roof + Crisp Symmetrical A, B, C Pillars
        CabinBuilder.assembleCabin(
            CabinSpec(
                zFrontBot = 0.70f, yFrontBot = 0.875f, wFrontBot = 0.815f,
                zFrontTop = 0.32f, yFrontTop = 1.405f, wFrontTop = 0.685f,
                zRearBot = -1.80f, yRearBot = 0.900f, wRearBot = 0.790f,
                zRearTop = -1.52f, yRearTop = 1.400f, wRearTop = 0.680f,
                midRoofZ = -0.58f, midRoofY = 1.425f, midRoofW = 0.695f,
                midBeltZ = -0.55f, midBeltY = 0.888f, midBeltW = 0.818f,
                roofCrownY = 0.022f,
                windshieldCrownZ = 0.028f,
                rearGlassCrownZ = 0.020f,
                aPillarWidthZ = 0.056f,
                bPillarZ = -0.34f,
                bPillarWidthZ = 0.068f,
                cPillarBotWidthZ = 0.140f,
                cPillarTopWidthZ = 0.115f,
                roofColor = p,
                pillarColor = p,
                bPillarColor = darkTrim,
                trimColor = darkTrim
            ),
            c
        )

        // Interior roll-cage kept safely inside cabin envelope on Firma / Vermelho Escada
        if (hasCage) {
            c.addTrim(MeshBuilder.createCylinder(0.024f, 0.024f, 0.38f, 8), redCol, tx = -0.44f, ty = 1.10f, tz = -0.30f)
            c.addTrim(MeshBuilder.createCylinder(0.024f, 0.024f, 0.38f, 8), redCol, tx = 0.44f, ty = 1.10f, tz = -0.30f)
            c.addTrim(MeshBuilder.createCylinder(0.024f, 0.024f, 0.88f, 8), redCol, ty = 1.28f, tz = -0.30f, rz = PI.toFloat() * 0.5f)
        }

        // Turbo i.e. glass sunroof flush on arched roof
        if (isTurbo) {
            c.addTrim(MeshBuilder.createBox(0.76f, 0.020f, 0.50f), 0xFF0B1320.toInt(), ty = 1.448f, tz = -0.25f)
            c.addTrim(MeshBuilder.createBox(0.80f, 0.014f, 0.54f), darkTrim, ty = 1.442f, tz = -0.25f)
        }

        // 5. Front Fascia: Closed Uno Nose Panel, 5-Bar Slanted Fiat Grille, Square Headlights, Corner Signals & Bumper
        c.addBody(buildFrontNosePanel(), p)
        // Painted upper grille header panel
        c.addBody(MeshBuilder.createBox(1.56f, 0.055f, 0.08f), p, ty = 0.70f, tz = 1.87f)
        // Grille black cavity
        c.addTrim(MeshBuilder.createBox(0.76f, 0.195f, 0.06f), grilleDark, ty = 0.575f, tz = 1.872f)
        // Iconic 5 slanted Fiat/Uno silver/chrome diagonal grille bars (/)
        for (bar in -2..2) {
            c.addChrome(
                MeshBuilder.createBox(0.028f, 0.19f, 0.045f),
                chrome,
                tx = bar * 0.075f, ty = 0.575f, tz = 1.894f,
                rz = -0.34f
            )
        }
        // Horizontal grille slats behind the 5 bars
        for (slat in -1..1) {
            c.addTrim(MeshBuilder.createBox(0.74f, 0.015f, 0.04f), 0xFF2B313C.toInt(), ty = 0.575f + slat * 0.052f, tz = 1.886f)
        }
        if (isTurbo) {
            // Subtle red Turbo i.e. badge on right side of grille
            c.addTrim(MeshBuilder.createBox(0.11f, 0.036f, 0.03f), redCol, tx = -0.26f, ty = 0.535f, tz = 1.904f)
        }

        // Wraparound Square Headlights + Corner Turn Signals (zero overlap, true corner wrap!)
        for (side in floatArrayOf(-1f, 1f)) {
            c.addTrim(MeshBuilder.createBox(0.27f, 0.195f, 0.06f), darkTrim, tx = side * 0.535f, ty = 0.575f, tz = 1.872f)
            c.addHead(MeshBuilder.createBox(0.235f, 0.165f, 0.045f), 0xFFFFF8DC.toInt(), tx = side * 0.535f, ty = 0.575f, tz = 1.892f)
            // Corner indicator lens wrapping cleanly around the fender corner (+side yaw)
            val blinkerYaw = side * 0.22f
            c.addTrim(
                MeshBuilder.createBox(0.115f, 0.190f, 0.075f),
                darkTrim,
                tx = side * 0.725f, ty = 0.575f, tz = 1.845f,
                ry = blinkerYaw
            )
            c.addAmber(
                MeshBuilder.createBox(0.088f, 0.155f, 0.045f),
                if (isTurbo) 0xFFFDE68A.toInt() else amber,
                tx = side * 0.725f + sin(blinkerYaw) * 0.024f, ty = 0.575f, tz = 1.845f + cos(blinkerYaw) * 0.024f,
                ry = blinkerYaw
            )
        }

        // Rugged Boxy Front Bumper + Lower Air Dam + Fog Lamps (Turbo i.e.)
        c.addTrim(MeshBuilder.createBox(1.66f, 0.18f, 0.17f), darkTrim, ty = 0.37f, tz = 1.90f)
        for (side in floatArrayOf(-1f, 1f)) {
            c.addTrim(MeshBuilder.createBox(0.085f, 0.175f, 0.28f), darkTrim, tx = side * 0.80f, ty = 0.37f, tz = 1.78f)
        }
        if (isTurbo) {
            // Red stripe along front bumper + cooling grille + twin rectangular fog lights in deep lower valence
            c.addTrim(MeshBuilder.createBox(1.67f, 0.026f, 0.03f), redCol, ty = 0.435f, tz = 1.982f)
            c.addTrim(MeshBuilder.createBox(1.60f, 0.11f, 0.14f), darkTrim, ty = 0.245f, tz = 1.88f)
            c.addTrim(MeshBuilder.createBox(0.76f, 0.078f, 0.04f), grilleDark, ty = 0.255f, tz = 1.936f)
            for (side in floatArrayOf(-1f, 1f)) {
                c.addTrim(MeshBuilder.createBox(0.22f, 0.090f, 0.045f), grilleDark, tx = side * 0.54f, ty = 0.255f, tz = 1.938f)
                c.addHead(MeshBuilder.createBox(0.18f, 0.070f, 0.038f), 0xFFFEF9C3.toInt(), tx = side * 0.54f, ty = 0.255f, tz = 1.950f)
            }
        } else {
            // Lower black front lip + red tow hook on Firma Escada
            c.addTrim(MeshBuilder.createBox(1.58f, 0.07f, 0.16f), darkTrim, ty = 0.245f, tz = 1.89f)
            if (hasCage) {
                c.addTrim(MeshBuilder.createBox(0.06f, 0.05f, 0.08f), redCol, tx = -0.45f, ty = 0.245f, tz = 1.98f)
            }
        }

        // 6. Rear Hatchback Fascia: Slanted Hatch Panel, Roof/Hatch Spoiler, Tricolor Taillights & Bumper
        c.addBody(buildRearHatchPanel(), p)
        if (isTurbo) {
            // Black rubberized hatch spoiler on Uno Turbo i.e.
            c.addTrim(MeshBuilder.createBox(1.24f, 0.055f, 0.16f), darkTrim, ty = 1.405f, tz = -1.62f, rx = -0.08f)
        } else {
            // Subtle black rear roof visor on Mille/Firma
            c.addTrim(MeshBuilder.createBox(1.18f, 0.040f, 0.11f), darkTrim, ty = 1.410f, tz = -1.59f)
        }

        // Tricolor Fiat Uno Taillights (smoked fumê upper on Turbo i.e.)
        val tailCaseCol = if (isTurbo) 0xFF1F242D.toInt() else darkTrim
        for (side in floatArrayOf(-1f, 1f)) {
            c.addTrim(MeshBuilder.createBox(0.24f, 0.26f, 0.06f), tailCaseCol, tx = side * 0.67f, ty = 0.68f, tz = -1.875f)
            c.addTail(MeshBuilder.createBox(0.21f, 0.085f, 0.045f), redTail, tx = side * 0.67f, ty = 0.755f, tz = -1.895f)
            c.addAmber(MeshBuilder.createBox(0.21f, 0.078f, 0.045f), if (isTurbo) 0xFFB45309.toInt() else amber, tx = side * 0.67f, ty = 0.672f, tz = -1.895f)
            c.addHead(MeshBuilder.createBox(0.21f, 0.072f, 0.045f), if (isTurbo) 0xFF94A3B8.toInt() else 0xFFF1F5F9.toInt(), tx = side * 0.67f, ty = 0.596f, tz = -1.895f)
        }

        // Rear Bumper + Single Left Chrome Exhaust
        c.addTrim(MeshBuilder.createBox(1.68f, 0.19f, 0.17f), darkTrim, ty = 0.38f, tz = -1.89f)
        if (isTurbo) {
            c.addTrim(MeshBuilder.createBox(1.69f, 0.026f, 0.03f), redCol, ty = 0.445f, tz = -1.972f)
        }
        c.addChrome(
            MeshBuilder.createCylinder(0.052f, 0.052f, 0.22f, 10),
            chrome,
            tx = 0.52f, ty = 0.255f, tz = -1.94f,
            rx = PI.toFloat() * 0.5f
        )

        // 7. Iconic Roof Rack + Aluminum & Red-Tipped Ladder on Uno da Firma / Mille c/ Escada
        if (hasLadder) {
            val rackY = 1.46f
            for (side in floatArrayOf(-0.48f, 0.48f)) {
                c.addTrim(MeshBuilder.createBox(0.045f, 0.045f, 1.56f), darkTrim, tx = side, ty = rackY, tz = -0.60f)
            }
            for (crossZ in floatArrayOf(-1.32f, -0.60f, 0.12f)) {
                c.addTrim(MeshBuilder.createBox(1.02f, 0.04f, 0.05f), darkTrim, ty = rackY + 0.02f, tz = crossZ)
            }
            // Aluminum extension ladder with 9 rungs + signature red end caps
            val ladY = rackY + 0.085f
            for (side in floatArrayOf(-0.26f, 0.26f)) {
                c.addChrome(MeshBuilder.createBox(0.048f, 0.068f, 2.38f), chrome, tx = side, ty = ladY, tz = -0.46f)
                // Red rubber protective ladder tips (front & rear)
                c.addTrim(MeshBuilder.createBox(0.054f, 0.074f, 0.11f), redCol, tx = side, ty = ladY, tz = 0.72f)
                c.addTrim(MeshBuilder.createBox(0.054f, 0.074f, 0.11f), redCol, tx = side, ty = ladY, tz = -1.64f)
            }
            for (r in 0..8) {
                c.addChrome(MeshBuilder.createCylinder(0.018f, 0.018f, 0.50f, 8), chrome, ty = ladY, tz = -1.48f + r * 0.26f, rz = PI.toFloat() * 0.5f)
            }
        }

        // 8. Mercosul Brazilian License Plates ("RLS1A20") Front & Rear
        val frontPlate = MeshBuilder.transformMesh(MeshBuilder.createPlaneXY(0.42f, 0.14f), ty = 0.36f, tz = 1.99f)
        val rearPlate = MeshBuilder.transformMesh(MeshBuilder.createPlaneXY(0.40f, 0.135f), ty = 0.65f, tz = -1.89f, ry = PI.toFloat())
        extraDecals.add(5 to MeshBuilder.merge(listOf(frontPlate, rearPlate)))

        val wStyle = when (skin) {
            UnoSkin.TURBO_IE -> WheelStyle.TURBO_UNO_ALLOY
            UnoSkin.PRATA_FROTA -> WheelStyle.STEELIE
            else -> WheelStyle.DEEP_DISH
        }

        return CarBlueprint(
            style = CarBodyStyle.UNO,
            wheelStyle = wStyle,
            wheelRadius = WHEEL_RADIUS,
            wheelWidth = WHEEL_WIDTH,
            wheelTrackX = WHEEL_TRACK_X,
            frontAxleZ = FRONT_AXLE_Z,
            rearAxleZ = REAR_AXLE_Z,
            roofY = if (hasLadder) ROOF_Y + 0.14f else ROOF_Y,
            hoodY = 0.875f,
            lengthZ = 3.84f
        )
    }

    private fun hoodSurfaceY(z: Float, xAbs: Float): Float {
        val u = ((z - 0.68f) / (1.87f - 0.68f)).coerceIn(0f, 1f)
        val crown = (1f - (xAbs / 0.80f).coerceIn(0f, 1f).pow(2f)) * 0.016f
        return 0.875f - 0.165f * u - 0.020f * u.pow(2f) + crown
    }

    private fun buildHoodGrid(): MeshData {
        val xsNorm = floatArrayOf(-1f, -0.72f, -0.38f, 0f, 0.38f, 0.72f, 1f)
        val zSteps = 7
        val grid = ArrayList<List<FloatArray>>(zSteps + 2)
        for (zi in 0..zSteps) {
            val u = zi.toFloat() / zSteps
            val z = 0.68f + (1.87f - 0.68f) * u
            grid.add(xsNorm.map { xn ->
                val x = xn * (halfWidthAtZ(z) - 0.004f)
                floatArrayOf(x, hoodSurfaceY(z, abs(x)), z)
            })
        }
        grid.add(xsNorm.map { xn ->
            val x = xn * (halfWidthAtZ(1.88f) - 0.006f)
            floatArrayOf(x, hoodSurfaceY(1.88f, abs(x)) - 0.045f, 1.885f)
        })
        return MeshBuilder.createSmoothGrid(grid, outX = 0f, outY = 0.9f, outZ = 0.4f, creaseRow = zSteps)
    }

    private fun buildFrontNosePanel(): MeshData {
        val xs = floatArrayOf(-0.785f, -0.54f, -0.26f, 0f, 0.26f, 0.54f, 0.785f)
        val ys = floatArrayOf(0.32f, 0.52f, 0.715f)
        val grid = ys.map { y ->
            xs.map { x ->
                val wrap = (abs(x) / 0.80f).pow(2.4f) * 0.055f
                floatArrayOf(x, y, 1.862f - wrap)
            }
        }
        return MeshBuilder.createSmoothGrid(grid, outX = 0f, outY = 0.05f, outZ = 1f)
    }

    private fun beltYAtZ(z: Float): Float = when {
        z >= 0.68f -> 0.875f - 0.155f * ((z - 0.68f) / (1.87f - 0.68f)).coerceIn(0f, 1f)
        else -> 0.875f + 0.025f * ((-z + 0.68f) / 2.55f).coerceIn(0f, 1f)
    }

    private fun halfWidthAtZ(z: Float): Float = when {
        z >= 1.45f -> 0.825f - 0.040f * ((z - 1.45f) / 0.42f).coerceIn(0f, 1f)
        z <= -1.45f -> 0.825f - 0.030f * ((-1.45f - z) / 0.42f).coerceIn(0f, 1f)
        else -> 0.825f
    }

    private fun buildSideBodyGrid(side: Float): MeshData {
        val stations = listOf(
            1.87f to 0.28f,
            1.66f to 0.27f,
            1.56f to 0.56f,
            1.42f to 0.665f,
            1.18f to 0.68f,
            0.94f to 0.665f,
            0.80f to 0.56f,
            0.68f to 0.26f,
            0.22f to 0.26f,
            -0.24f to 0.26f,
            -0.70f to 0.26f,
            -0.80f to 0.56f,
            -0.94f to 0.675f,
            -1.16f to 0.69f,
            -1.38f to 0.675f,
            -1.52f to 0.56f,
            -1.62f to 0.27f,
            -1.86f to 0.29f
        )
        val grid = Array(4) { ArrayList<FloatArray>(stations.size) }
        for ((z, botY) in stations) {
            val beltY = beltYAtZ(z)
            val hw = halfWidthAtZ(z)
            val creaseY = max(botY + 0.04f, beltY - 0.14f)
            val midY = botY + (creaseY - botY) * 0.52f
            grid[0].add(floatArrayOf(side * (hw - 0.025f), botY, z))
            grid[1].add(floatArrayOf(side * (hw + 0.012f), midY, z))
            grid[2].add(floatArrayOf(side * (hw + 0.022f), creaseY, z))
            grid[3].add(floatArrayOf(side * (hw - 0.008f), beltY, z))
        }
        return MeshBuilder.createSmoothGrid(grid.toList(), outX = side, outY = 0f, outZ = 0f, creaseRow = 2)
    }

    private fun buildWheelArchLip(side: Float, isFront: Boolean): MeshData {
        val pts = if (isFront) {
            listOf(
                1.58f to 0.29f, 1.54f to 0.56f, 1.42f to 0.665f,
                1.18f to 0.68f, 0.94f to 0.665f, 0.80f to 0.56f, 0.76f to 0.28f
            )
        } else {
            listOf(
                -0.78f to 0.28f, -0.82f to 0.56f, -0.94f to 0.675f,
                -1.16f to 0.69f, -1.38f to 0.675f, -1.52f to 0.56f, -1.58f to 0.29f
            )
        }
        val cz = if (isFront) FRONT_AXLE_Z else REAR_AXLE_Z
        val grid = listOf(ArrayList<FloatArray>(), ArrayList<FloatArray>(), ArrayList<FloatArray>())
        for ((z, y) in pts) {
            val hw = halfWidthAtZ(z) + 0.018f
            val dz = z - cz
            val dy = y - 0.34f
            val len = hypot(dz, dy).coerceAtLeast(0.01f)
            val oz = z + (dz / len) * 0.048f
            val oy = (y + (dy / len) * 0.048f).coerceAtLeast(0.27f)
            grid[0].add(floatArrayOf(side * hw, y, z))
            grid[1].add(floatArrayOf(side * (hw + 0.048f), (y + oy) * 0.5f, (z + oz) * 0.5f))
            grid[2].add(floatArrayOf(side * (hw + 0.008f), oy, oz))
        }
        return MeshBuilder.createSmoothGrid(grid, outX = side, outY = 0.1f, outZ = 0f)
    }

    private fun buildRearHatchPanel(): MeshData {
        val xs = floatArrayOf(-0.795f, -0.50f, 0f, 0.50f, 0.795f)
        val grid = listOf(
            xs.map { x -> floatArrayOf(x, 0.36f, -1.855f) },
            xs.map { x -> floatArrayOf(x, 0.72f, -1.865f) },
            xs.map { x -> floatArrayOf(x * 0.99f, 0.900f, -1.800f) }
        )
        return MeshBuilder.createSmoothGrid(grid, outX = 0f, outY = 0.15f, outZ = -1f)
    }
}
