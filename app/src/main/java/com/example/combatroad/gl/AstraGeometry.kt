package com.example.combatroad.gl

import com.example.combatroad.game.Catalog
import com.example.combatroad.model.AstraSkin
import com.example.combatroad.model.CarBodyStyle
import com.example.combatroad.model.CarSpec
import kotlin.math.*

/**
 * High-fidelity Opel / Chevrolet Astra G 2-Door Coupé & GSi/OPC 3D geometry generator:
 * - Sculpted wedge hood with center power ridge, slanted crystal headlights, and wide lower bumper mouth
 * - Real arched wheel cutouts, dark wheelhouse liners, widebody arch flares, and deep sculpted side skirts
 * - Distinct skin kits:
 *   * GSI_VERMELHO: Clean factory GSi red with honeycomb grille, fogs, and subtle roof spoiler
 *   * PRATA_TRIBAL: Silver body with conformal blue tribal decals, blue wing endplates, Altezza clear taillights
 *   * AMARELO_INTERCOOLER: Yellow widebody, exposed polished front-mount intercooler, hood vent, sunroof, cyan Angel-Eyes DRLs, tall GT wing
 *   * PRATA_EURO: Clean silver Euro widebody stance with smoked lamps & black roof
 *   * AZUL_OPC: Opel Arden Blue OPC kit with two-tier rear wing and chrome crossbar grille
 */
object AstraGeometry {

    private const val FRONT_AXLE_Z = 1.32f
    private const val REAR_AXLE_Z = -1.28f
    private const val WHEEL_RADIUS = 0.35f
    private const val WHEEL_WIDTH = 0.275f
    private const val WHEEL_TRACK_X = 0.875f
    private const val ROOF_Y = 1.34f

    fun assembleAstra(
        spec: CarSpec,
        bodyParts: MutableList<MeshData>,
        trimParts: MutableList<MeshData>,
        headParts: MutableList<MeshData>,
        tailParts: MutableList<MeshData>,
        chromeParts: MutableList<MeshData>,
        amberParts: MutableList<MeshData>,
        extraDecals: MutableList<Pair<Int, MeshData>>
    ): CarBlueprint {
        val skin = Catalog.getAstraSkin(spec)
        val isTribal = skin == AstraSkin.PRATA_TRIBAL
        val isYellowIc = skin == AstraSkin.AMARELO_INTERCOOLER
        val isEuro = skin == AstraSkin.PRATA_EURO
        val isOpc = skin == AstraSkin.AZUL_OPC
        val isWide = isYellowIc || isEuro || isTribal

        val p = spec.primaryHex
        val s = spec.secondaryHex
        val a = spec.accentHex
        val glass = 0xFF132032.toInt()
        val darkTrim = 0xFF151922.toInt()
        val wheelWellDark = 0xFF0A0D12.toInt()
        val grilleDark = 0xFF0D1017.toInt()
        val chrome = 0xFFD8E2EC.toInt()
        val redTail = 0xFFEF4444.toInt()
        val cyanDrls = 0xFF38BDF8.toInt()
        val blueOpc = 0xFF2563EB.toInt()

        val c = CarMeshCollector(bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts, p, darkTrim, chrome)

        // 1. Sloped Underbody Tub + Closed Wheelhouse Liners (zero protruding black slabs)
        c.addTrim(
            MeshBuilder.createSlopedUnderbodyTub(
                width = 1.54f, yBottom = 0.25f,
                zRear = -1.94f, yRearTop = 0.80f, zRearTop = -1.62f,
                yBeltMid = 0.79f, zCowl = 0.70f, yCowlTop = 0.78f,
                zFront = 1.94f, yFrontTop = 0.59f, topTaperX = 0.14f
            ),
            wheelWellDark
        )
        for (side in floatArrayOf(-1f, 1f)) {
            for (wz in floatArrayOf(FRONT_AXLE_Z, REAR_AXLE_Z)) {
                c.addTrim(
                    MeshBuilder.createCylinder(0.425f, 0.425f, 0.38f, 14),
                    wheelWellDark,
                    tx = side * 0.70f, ty = WHEEL_RADIUS + 0.02f, tz = wz,
                    rz = PI.toFloat() * 0.5f
                )
            }
        }

        // 2. Sculpted Wedge Hood + Center Ridge + Yellow Intercooler Hood Extractor
        c.addBody(buildHoodGrid(), p)
        c.addTrim(MeshBuilder.createBox(1.26f, 0.022f, 0.11f), grilleDark, ty = 0.85f, tz = 0.70f)
        if (isYellowIc) {
            // Louvered black carbon hood extractor vent
            c.addTrim(MeshBuilder.createBox(0.56f, 0.036f, 0.36f), darkTrim, ty = 0.785f, tz = 1.38f, rx = 0.15f)
            for (slat in -1..1) {
                c.addTrim(MeshBuilder.createBox(0.48f, 0.018f, 0.03f), 0xFF334155.toInt(), ty = 0.798f, tz = 1.38f + slat * 0.09f, rx = 0.15f)
            }
        }

        // 3. Sculpted Sides, Arched Wheel Wells, Widebody Flares & Deep Side Skirts
        for (side in floatArrayOf(-1f, 1f)) {
            c.addBody(buildSideBodyGrid(side), p)
            c.addBody(buildWheelArchLip(side, isFront = true, flare = if (isWide) 0.068f else 0.038f), p)
            c.addBody(buildWheelArchLip(side, isFront = false, flare = if (isWide) 0.072f else 0.042f), p)

            // Deep contoured side skirts
            c.addBody(MeshBuilder.createTaperedBox(0.095f, 0.12f, 1.78f, 0.90f, 0.94f), p, tx = side * 0.905f, ty = 0.24f, tz = 0.02f)
            c.addTrim(MeshBuilder.createBox(0.11f, 0.038f, 1.82f), darkTrim, tx = side * 0.912f, ty = 0.175f, tz = 0.02f)
            if (isYellowIc) {
                // Widebody rear brake cooling vent scoop ahead of rear wheel
                c.addTrim(MeshBuilder.createBox(0.065f, 0.16f, 0.24f), grilleDark, tx = side * 0.935f, ty = 0.36f, tz = -0.78f)
            }

            // Door shut-lines, flush handles & sculpted aerodynamic mirrors
            c.addTrim(MeshBuilder.createBox(0.018f, 0.50f, 0.014f), darkTrim, tx = side * 0.90f, ty = 0.56f, tz = 0.66f)
            c.addTrim(MeshBuilder.createBox(0.018f, 0.52f, 0.014f), darkTrim, tx = side * 0.905f, ty = 0.56f, tz = -0.44f, rx = -0.05f)
            c.addBody(MeshBuilder.createBox(0.028f, 0.036f, 0.135f), p, tx = side * 0.912f, ty = 0.76f, tz = -0.26f)

            c.addBody(MeshBuilder.createBox(0.06f, 0.05f, 0.07f), p, tx = side * 0.87f, ty = 0.88f, tz = 0.54f)
            c.addBody(MeshBuilder.createTaperedBox(0.16f, 0.092f, 0.125f, 0.84f, 0.84f), p, tx = side * 0.955f, ty = 0.90f, tz = 0.53f)
        }

        // Conformal blue tribal side decal on Prata Tribal
        if (isTribal) {
            fun makeSideDecal(side: Float): MeshData {
                val x = side * 0.915f
                val yB = 0.28f; val yT = 0.74f
                val zF = 0.86f; val zB = -0.82f
                val verts = if (side > 0f) {
                    floatArrayOf(
                        x, yB, zF, side, 0f, 0f, 0f, 1f,
                        x, yB, zB, side, 0f, 0f, 1f, 1f,
                        x, yT, zB, side, 0f, 0f, 1f, 0f,
                        x, yT, zF, side, 0f, 0f, 0f, 0f
                    )
                } else {
                    floatArrayOf(
                        x, yB, zB, side, 0f, 0f, 0f, 1f,
                        x, yB, zF, side, 0f, 0f, 1f, 1f,
                        x, yT, zF, side, 0f, 0f, 1f, 0f,
                        x, yT, zB, side, 0f, 0f, 0f, 0f
                    )
                }
                return MeshData(verts, intArrayOf(0, 1, 2, 0, 2, 3))
            }
            extraDecals.add(8 to MeshBuilder.merge(listOf(makeSideDecal(-1f), makeSideDecal(1f))))
        }

        // 4. Sweeping Astra Coupé Greenhouse + Roof + Sunroof (Yellow IC) / Black Roof (Euro)
        val roofCol = if (isEuro) darkTrim else p
        CabinBuilder.assembleCabin(
            CabinSpec(
                zFrontBot = 0.74f, yFrontBot = 0.855f, wFrontBot = 0.885f,
                zFrontTop = 0.30f, yFrontTop = 1.315f, wFrontTop = 0.705f,
                zRearBot = -1.66f, yRearBot = 0.893f, wRearBot = 0.876f,
                zRearTop = -0.94f, yRearTop = 1.320f, wRearTop = 0.700f,
                midRoofZ = -0.28f, midRoofY = 1.340f, midRoofW = 0.720f,
                midBeltZ = -0.45f, midBeltY = 0.874f, midBeltW = 0.888f,
                roofCrownY = 0.024f,
                windshieldCrownZ = 0.036f,
                rearGlassCrownZ = 0.028f,
                aPillarWidthZ = 0.056f,
                bPillarZ = -0.34f,
                bPillarWidthZ = 0.072f,
                cPillarBotWidthZ = 0.145f,
                cPillarTopWidthZ = 0.115f,
                roofColor = roofCol,
                pillarColor = p,
                bPillarColor = darkTrim,
                trimColor = darkTrim
            ),
            c
        )
        if (isYellowIc) {
            c.addTrim(MeshBuilder.createBox(0.82f, 0.020f, 0.46f), 0xFF0A111D.toInt(), ty = 1.364f, tz = -0.18f)
        }

        // 5. Front Fascia: Sealed Nose Panel, Astra Grille w/ Chrome Crossbar, Crystal/Angel-Eye Headlights, Deep Bumper & Intercooler
        c.addBody(buildFrontFasciaPanel(), p)
        c.addTrim(MeshBuilder.createBox(0.82f, 0.145f, 0.06f), grilleDark, ty = 0.585f, tz = 2.08f)
        c.addChrome(MeshBuilder.createBox(0.84f, 0.022f, 0.065f), if (isYellowIc) darkTrim else chrome, ty = 0.655f, tz = 2.090f)
        if (!isYellowIc) {
            c.addChrome(MeshBuilder.createBox(0.76f, 0.026f, 0.065f), chrome, ty = 0.59f, tz = 2.096f)
            c.addChrome(MeshBuilder.createCylinder(0.048f, 0.048f, 0.035f, 12), chrome, ty = 0.59f, tz = 2.106f, rx = PI.toFloat() * 0.5f)
        }

        // Slanted Astra G Headlamps (positive yaw on +side angles outer corner rearward along fender!)
        for (side in floatArrayOf(-1f, 1f)) {
            val yaw = side * 0.18f
            val hx = side * 0.635f
            val hz = 2.03f
            val sinY = sin(yaw)
            val cosY = cos(yaw)
            c.addTrim(
                MeshBuilder.createBox(0.36f, 0.155f, 0.08f),
                if (isEuro || isYellowIc) grilleDark else 0xFFCBD5E1.toInt(),
                tx = hx, ty = 0.59f, tz = hz, ry = yaw
            )
            c.addHead(
                MeshBuilder.createBox(0.31f, 0.115f, 0.045f),
                if (isYellowIc) cyanDrls else 0xFFF8FAFC.toInt(),
                tx = hx + sinY * 0.028f, ty = 0.59f, tz = hz + cosY * 0.028f, ry = yaw
            )
            if (isYellowIc) {
                // Twin glowing projector circles aligned cleanly along the rotated headlamp housing
                for (dx in floatArrayOf(-side * 0.065f, side * 0.065f)) {
                    val fwd = 0.042f
                    c.addHead(
                        MeshBuilder.createCylinder(0.042f, 0.042f, 0.035f, 12),
                        0xFFE0F2FE.toInt(),
                        tx = hx + dx * cosY + fwd * sinY,
                        ty = 0.59f,
                        tz = hz - dx * sinY + fwd * cosY,
                        rx = PI.toFloat() * 0.5f,
                        ry = yaw
                    )
                }
            }
        }

        // Sculpted Sport Front Bumper + Side Cheek Wraps + Deep Intake + Exposed Intercooler (Yellow IC) or Fog Bezels
        c.addBody(MeshBuilder.createBox(1.78f, 0.19f, 0.18f), p, ty = 0.36f, tz = 2.04f)
        for (side in floatArrayOf(-1f, 1f)) {
            c.addBody(MeshBuilder.createBox(0.10f, 0.19f, 0.18f), p, tx = side * 0.855f, ty = 0.36f, tz = 2.00f)
        }
        c.addTrim(MeshBuilder.createBox(0.96f, 0.17f, 0.12f), grilleDark, ty = 0.295f, tz = 2.08f)
        if (isYellowIc) {
            // Polished aluminum front-mount intercooler core + horizontal cooling fins
            c.addChrome(MeshBuilder.createBox(0.84f, 0.135f, 0.08f), chrome, ty = 0.295f, tz = 2.115f)
            for (fin in -2..2) {
                c.addTrim(MeshBuilder.createBox(0.84f, 0.012f, 0.086f), 0xFF64748B.toInt(), ty = 0.295f + fin * 0.025f, tz = 2.118f)
            }
        }
        // Fog lamps + lower black front splitter
        for (side in floatArrayOf(-1f, 1f)) {
            val fogYaw = side * 0.14f
            val fx = side * 0.67f
            val fz = 2.075f
            c.addTrim(MeshBuilder.createBox(0.24f, 0.105f, 0.08f), grilleDark, tx = fx, ty = 0.305f, tz = fz, ry = fogYaw)
            c.addHead(
                MeshBuilder.createCylinder(0.040f, 0.040f, 0.036f, 10),
                0xFFFFFBEB.toInt(),
                tx = fx + sin(fogYaw) * 0.028f, ty = 0.305f, tz = fz + cos(fogYaw) * 0.028f,
                rx = PI.toFloat() * 0.5f, ry = fogYaw
            )
        }
        c.addTrim(MeshBuilder.createTaperedBox(1.80f, 0.055f, 0.24f, 0.94f, 0.92f), darkTrim, ty = 0.19f, tz = 2.06f)

        // 6. Rear Fascia: Hatch Deck, Altezza/Smoked Taillights, Rear Wing & Sport Diffuser
        c.addBody(buildRearDeckPanel(), p)
        for (side in floatArrayOf(-1f, 1f)) {
            val rearYaw = -side * 0.08f
            val sinR = sin(rearYaw)
            val cosR = cos(rearYaw)
            val tx = side * 0.64f
            val tz = -2.07f
            if (isTribal) {
                // Clear-lens Altezza taillights (silver housing + dual red round optics)
                c.addChrome(MeshBuilder.createBox(0.38f, 0.175f, 0.06f), chrome, tx = tx, ty = 0.72f, tz = tz, ry = rearYaw)
                for (dx in floatArrayOf(-0.08f, 0.08f)) {
                    val back = -0.024f
                    c.addTail(
                        MeshBuilder.createCylinder(0.055f, 0.055f, 0.036f, 12),
                        redTail,
                        tx = tx + dx * cosR + back * sinR, ty = 0.72f, tz = tz - dx * sinR + back * cosR,
                        rx = PI.toFloat() * 0.5f, ry = rearYaw
                    )
                }
            } else {
                // Clean Astra G smoked/red wraparound taillights
                c.addTrim(
                    MeshBuilder.createBox(0.40f, 0.18f, 0.06f),
                    if (isEuro || isYellowIc) darkTrim else 0xFF7F1D1D.toInt(),
                    tx = tx, ty = 0.72f, tz = tz, ry = rearYaw
                )
                c.addTail(
                    MeshBuilder.createBox(0.36f, 0.12f, 0.04f),
                    redTail,
                    tx = tx - sinR * 0.022f, ty = 0.72f, tz = tz - cosR * 0.022f, ry = rearYaw
                )
            }
            c.addBody(MeshBuilder.createBox(0.10f, 0.24f, 0.18f), p, tx = side * 0.855f, ty = 0.39f, tz = -2.00f)
        }
        // Rear bumper + diffuser + dual/quad chrome exhausts
        c.addBody(MeshBuilder.createBox(1.78f, 0.24f, 0.18f), p, ty = 0.39f, tz = -2.04f)
        val diffCol = if (isTribal) blueOpc else darkTrim
        c.addTrim(MeshBuilder.createBox(1.42f, 0.12f, 0.14f), diffCol, ty = 0.25f, tz = -2.07f)
        val exXs = if (isYellowIc || isOpc) floatArrayOf(-0.56f, -0.44f, 0.44f, 0.56f) else floatArrayOf(-0.50f, 0.50f)
        for (ex in exXs) {
            c.addChrome(MeshBuilder.createCylinder(0.048f, 0.048f, 0.22f, 10), chrome, tx = ex, ty = 0.24f, tz = -2.12f, rx = PI.toFloat() * 0.5f)
        }

        // Rear Wing tailored per variant
        when {
            isYellowIc -> {
                // Tall black GT carbon wing
                c.addTrim(MeshBuilder.createTaperedBox(1.74f, 0.065f, 0.30f, 0.94f, 0.88f), darkTrim, ty = 1.24f, tz = -1.94f, rx = -0.10f)
                for (side in floatArrayOf(-1f, 1f)) {
                    c.addTrim(MeshBuilder.createBox(0.04f, 0.20f, 0.36f), darkTrim, tx = side * 0.86f, ty = 1.24f, tz = -1.94f)
                    c.addTrim(MeshBuilder.createBox(0.05f, 0.36f, 0.15f), darkTrim, tx = side * 0.46f, ty = 1.05f, tz = -1.92f)
                }
            }
            isTribal || isOpc || spec.bodyStyle == CarBodyStyle.ASTRAGT -> {
                val wingMain = if (isTribal) s else p
                val endCol = if (isTribal) blueOpc else wingMain
                c.addBody(MeshBuilder.createTaperedBox(1.66f, 0.065f, 0.26f, 0.94f, 0.88f), wingMain, ty = 1.12f, tz = -1.92f, rx = -0.08f)
                for (side in floatArrayOf(-1f, 1f)) {
                    c.addBody(MeshBuilder.createBox(0.045f, 0.18f, 0.32f), endCol, tx = side * 0.82f, ty = 1.12f, tz = -1.92f)
                    c.addTrim(MeshBuilder.createBox(0.06f, 0.22f, 0.14f), darkTrim, tx = side * 0.48f, ty = 0.99f, tz = -1.90f)
                }
            }
            else -> {
                // Clean GSi roof-edge hatch lip spoiler
                c.addBody(MeshBuilder.createBox(1.34f, 0.050f, 0.16f), p, ty = 1.34f, tz = -1.03f, rx = -0.08f)
            }
        }

        // Mercosul plates
        val frontPlate = MeshBuilder.transformMesh(MeshBuilder.createPlaneXY(0.42f, 0.14f), ty = 0.38f, tz = 2.135f)
        val rearPlate = MeshBuilder.transformMesh(MeshBuilder.createPlaneXY(0.40f, 0.135f), ty = 0.56f, tz = -2.11f, ry = PI.toFloat())
        extraDecals.add(5 to MeshBuilder.merge(listOf(frontPlate, rearPlate)))

        val wStyle = when {
            isYellowIc -> WheelStyle.DEEP_DISH
            isTribal || isEuro || isOpc -> WheelStyle.MULTI_SPOKE_EURO
            else -> WheelStyle.FORGED_SPOKE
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
            hoodY = 0.845f,
            lengthZ = 4.24f
        )
    }

    private fun hoodSurfaceY(z: Float, xAbs: Float, hw: Float = halfWidthAtZ(z)): Float {
        val u = ((z - 0.70f) / (2.06f - 0.70f)).coerceIn(0f, 1f)
        val centerRidge = (1f - (xAbs / hw.coerceAtLeast(0.1f)).coerceIn(0f, 1f).pow(1.6f)) * 0.032f
        return beltYAtZ(z) - 0.010f * u.pow(2.2f) + centerRidge
    }

    private fun buildHoodGrid(): MeshData {
        val xsNorm = floatArrayOf(-1f, -0.78f, -0.40f, 0f, 0.40f, 0.78f, 1f)
        val zSteps = 8
        val grid = ArrayList<List<FloatArray>>(zSteps + 2)
        for (zi in 0..zSteps) {
            val u = zi.toFloat() / zSteps
            val z = 0.70f + (2.05f - 0.70f) * u
            val hw = halfWidthAtZ(z) - 0.004f
            grid.add(xsNorm.map { xn ->
                val x = xn * hw
                floatArrayOf(x, hoodSurfaceY(z, abs(x), hw), z - abs(xn) * 0.055f)
            })
        }
        val hwNose = halfWidthAtZ(2.06f) - 0.004f
        grid.add(xsNorm.map { xn ->
            val x = xn * hwNose
            floatArrayOf(x, hoodSurfaceY(2.06f, abs(x), hwNose) - 0.060f, 2.08f - abs(xn) * 0.065f)
        })
        return MeshBuilder.createSmoothGrid(grid, outX = 0f, outY = 0.9f, outZ = 0.4f, creaseRow = zSteps)
    }

    private fun buildFrontFasciaPanel(): MeshData {
        val xsNorm = floatArrayOf(-1f, -0.70f, -0.35f, 0f, 0.35f, 0.70f, 1f)
        val ys = floatArrayOf(0.24f, 0.46f, 0.695f)
        val grid = ys.map { y ->
            val hw = 0.85f
            xsNorm.map { xn ->
                val wrap = abs(xn).pow(1.8f) * 0.075f
                floatArrayOf(xn * hw, y, 2.07f - wrap)
            }
        }
        return MeshBuilder.createSmoothGrid(grid, outX = 0f, outY = 0.05f, outZ = 1f)
    }

    private fun beltYAtZ(z: Float): Float = when {
        z >= 0.70f -> 0.855f - 0.175f * ((z - 0.70f) / (2.06f - 0.70f)).coerceIn(0f, 1f)
        else -> 0.855f + 0.045f * ((-z + 0.70f) / 2.78f).coerceIn(0f, 1f)
    }

    private fun halfWidthAtZ(z: Float): Float = when {
        z >= 1.56f -> 0.90f - 0.050f * ((z - 1.56f) / 0.50f).coerceIn(0f, 1f)
        z <= -1.56f -> 0.90f - 0.042f * ((-1.56f - z) / 0.52f).coerceIn(0f, 1f)
        else -> 0.90f
    }

    private fun buildSideBodyGrid(side: Float): MeshData {
        val stations = listOf(
            2.05f to 0.25f,
            1.80f to 0.24f,
            1.69f to 0.55f,
            1.56f to 0.665f,
            1.32f to 0.685f,
            1.08f to 0.665f,
            0.94f to 0.55f,
            0.82f to 0.24f,
            0.28f to 0.23f,
            -0.24f to 0.23f,
            -0.76f to 0.24f,
            -0.90f to 0.55f,
            -1.04f to 0.675f,
            -1.28f to 0.695f,
            -1.52f to 0.675f,
            -1.66f to 0.55f,
            -1.78f to 0.26f,
            -2.06f to 0.28f
        )
        val grid = Array(4) { ArrayList<FloatArray>(stations.size) }
        for ((z, botY) in stations) {
            val beltY = beltYAtZ(z)
            val hw = halfWidthAtZ(z)
            val creaseY = max(botY + 0.04f, beltY - 0.155f)
            val midY = botY + (creaseY - botY) * 0.52f
            grid[0].add(floatArrayOf(side * (hw - 0.028f), botY, z))
            grid[1].add(floatArrayOf(side * (hw + 0.014f), midY, z))
            grid[2].add(floatArrayOf(side * (hw + 0.028f), creaseY, z))
            grid[3].add(floatArrayOf(side * (hw - 0.012f), beltY, z))
        }
        return MeshBuilder.createSmoothGrid(grid.toList(), outX = side, outY = 0f, outZ = 0f, creaseRow = 2)
    }

    private fun buildWheelArchLip(side: Float, isFront: Boolean, flare: Float): MeshData {
        val pts = if (isFront) {
            listOf(
                1.74f to 0.28f, 1.69f to 0.55f, 1.56f to 0.665f,
                1.32f to 0.685f, 1.08f to 0.665f, 0.94f to 0.55f, 0.88f to 0.26f
            )
        } else {
            listOf(
                -0.84f to 0.26f, -0.90f to 0.55f, -1.04f to 0.675f,
                -1.28f to 0.695f, -1.52f to 0.675f, -1.66f to 0.55f, -1.72f to 0.28f
            )
        }
        val cz = if (isFront) FRONT_AXLE_Z else REAR_AXLE_Z
        val grid = listOf(ArrayList<FloatArray>(), ArrayList<FloatArray>(), ArrayList<FloatArray>())
        for ((z, y) in pts) {
            val hw = halfWidthAtZ(z) + 0.018f
            val dz = z - cz
            val dy = y - 0.35f
            val len = hypot(dz, dy).coerceAtLeast(0.01f)
            val oz = z + (dz / len) * 0.052f
            val oy = (y + (dy / len) * 0.052f).coerceAtLeast(0.25f)
            grid[0].add(floatArrayOf(side * hw, y, z))
            grid[1].add(floatArrayOf(side * (hw + flare), (y + oy) * 0.5f, (z + oz) * 0.5f))
            grid[2].add(floatArrayOf(side * (hw + 0.01f), oy, oz))
        }
        return MeshBuilder.createSmoothGrid(grid, outX = side, outY = 0.1f, outZ = 0f)
    }

    private fun buildRearDeckPanel(): MeshData {
        val xs = floatArrayOf(-0.87f, -0.54f, 0f, 0.54f, 0.87f)
        val grid = listOf(
            xs.map { x -> floatArrayOf(x * 0.98f, 0.34f, -2.04f + abs(x) * 0.04f) },
            xs.map { x -> floatArrayOf(x * 0.98f, 0.56f, -2.065f + abs(x) * 0.04f) },
            xs.map { x -> floatArrayOf(x * 0.98f, 0.76f, -2.07f + abs(x) * 0.04f) },
            xs.map { x -> floatArrayOf(x * 0.98f, 0.898f, -2.02f + abs(x) * 0.04f) },
            xs.map { x -> floatArrayOf(x, 0.898f, -1.64f) }
        )
        return MeshBuilder.createSmoothGrid(grid, outX = 0f, outY = 0.45f, outZ = -0.9f, creaseRow = 3)
    }
}
