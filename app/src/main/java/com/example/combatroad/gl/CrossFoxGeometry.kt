package com.example.combatroad.gl

import com.example.combatroad.game.Catalog
import com.example.combatroad.model.CarBodyStyle
import com.example.combatroad.model.CarSpec
import com.example.combatroad.model.CrossFoxSkin
import kotlin.math.*

/**
 * High-fidelity Novo VW CrossFox (G3 Facelift) 3D geometry generator:
 * - Authentic tall monovolume-hatch stance with short sloped hood, steep curved windshield,
 *   symmetrical body-colored A/C pillars, matte-black B-pillar, and recessed glass via CabinBuilder
 * - Sleek brushed-silver longitudinal roof rails with matte-black end mounts & rear roof antenna
 * - Facelift front fascia: sculpted body-colored bumper, slim black upper grille w/ chrome lower bar
 *   and 3D VW emblem, angular DRL projector headlamps, wide black lower intake, brushed-silver
 *   "peito de aço" lip wrapping up around trapezoidal fog lights
 * - Matte-black SUV arch flares + two-tone silver/black lower door sill cladding + silver mirror caps
 * - Facelift rear fascia: body-colored roof spoiler w/ LED 3rd brake light, horizontal wraparound
 *   two-piece taillights, left-offset tailgate swing-arm carrying an exposed 10-spoke alloy spare
 *   wheel, body-colored rear bumper w/ matte-black lower apron, twin reflectors, and Mercosul plates
 */
object CrossFoxGeometry {

    private const val FRONT_AXLE_Z = 1.24f
    private const val REAR_AXLE_Z = -1.24f
    private const val WHEEL_RADIUS = 0.365f
    private const val WHEEL_WIDTH = 0.270f
    private const val WHEEL_TRACK_X = 0.845f
    private const val ROOF_Y = 1.57f

    fun assembleCrossFox(
        spec: CarSpec,
        bodyParts: MutableList<MeshData>,
        trimParts: MutableList<MeshData>,
        headParts: MutableList<MeshData>,
        tailParts: MutableList<MeshData>,
        chromeParts: MutableList<MeshData>,
        amberParts: MutableList<MeshData>,
        extraDecals: MutableList<Pair<Int, MeshData>>
    ): CarBlueprint {
        val skin = Catalog.getCrossFoxSkin(spec)
        val isStealth = skin == CrossFoxSkin.PRETO_NINJA

        val p = spec.primaryHex
        val darkTrim = 0xFF151922.toInt()
        val claddingDark = 0xFF1A1F28.toInt()
        val wheelWellDark = 0xFF0A0D12.toInt()
        val grilleDark = 0xFF0D1117.toInt()
        val chrome = 0xFFDCE6F0.toInt()
        val silverSatin = 0xFFCBD5E1.toInt()
        val redTail = 0xFFEF4444.toInt()
        val drlWhite = 0xFFF8FAFC.toInt()
        val amber = 0xFFF59E0B.toInt()

        val c = CarMeshCollector(bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts, p, darkTrim, chrome)

        // 1. Sloped SUV Underbody Tub + Closed Wheelhouse Liners (zero protruding black slabs)
        c.addTrim(
            MeshBuilder.createSlopedUnderbodyTub(
                width = 1.48f, yBottom = 0.31f,
                zRear = -1.72f, yRearTop = 0.88f, zRearTop = -1.45f,
                yBeltMid = 0.87f, zCowl = 0.84f, yCowlTop = 0.85f,
                zFront = 1.74f, yFrontTop = 0.64f, topTaperX = 0.14f
            ),
            wheelWellDark
        )
        for (side in floatArrayOf(-1f, 1f)) {
            for (wz in floatArrayOf(FRONT_AXLE_Z, REAR_AXLE_Z)) {
                c.addTrim(
                    MeshBuilder.createCylinder(0.43f, 0.43f, 0.36f, 14),
                    wheelWellDark,
                    tx = side * 0.67f, ty = WHEEL_RADIUS + 0.02f, tz = wz,
                    rz = PI.toFloat() * 0.5f
                )
            }
        }

        // 2. Short Steeply Sloped Hood + Black Cowl Grille + Twin Wipers
        c.addBody(buildHoodGrid(), p)
        c.addTrim(MeshBuilder.createBox(1.28f, 0.024f, 0.12f), grilleDark, ty = 0.930f, tz = 0.85f)
        for (wx in floatArrayOf(-0.24f, 0.18f)) {
            c.addTrim(MeshBuilder.createBox(0.34f, 0.016f, 0.022f), darkTrim, tx = wx, ty = 0.965f, tz = 0.82f, rz = 0.10f)
        }

        // 3. Sculpted Side Panels + Black Arch Flares + Two-Tone Silver/Black Sill Cladding + Mirrors
        for (side in floatArrayOf(-1f, 1f)) {
            c.addBody(buildSideBodyGrid(side), p)
            c.addTrim(buildWheelArchLip(side, isFront = true), claddingDark)
            c.addTrim(buildWheelArchLip(side, isFront = false), claddingDark)

            // Prominent CrossFox two-tone side sill molding (black upper/lower border + wide satin-silver insert)
            c.addTrim(MeshBuilder.createBox(0.068f, 0.135f, 1.54f), claddingDark, tx = side * 0.872f, ty = 0.325f, tz = 0.0f)
            c.addChrome(MeshBuilder.createBox(0.076f, 0.082f, 1.44f), silverSatin, tx = side * 0.876f, ty = 0.320f, tz = 0.0f)
            // Subtle "CROSSFOX" dark badge strip ahead of rear wheel arch (matching photo 1 & 2)
            c.addTrim(MeshBuilder.createBox(0.024f, 0.024f, 0.24f), darkTrim, tx = side * 0.884f, ty = 0.445f, tz = -0.64f)

            // Crisp 4-door shut lines & body-colored door handles
            c.addTrim(MeshBuilder.createBox(0.018f, 0.50f, 0.014f), darkTrim, tx = side * 0.880f, ty = 0.65f, tz = 0.64f)
            c.addTrim(MeshBuilder.createBox(0.018f, 0.54f, 0.014f), darkTrim, tx = side * 0.884f, ty = 0.66f, tz = -0.34f)
            c.addTrim(MeshBuilder.createBox(0.018f, 0.52f, 0.014f), darkTrim, tx = side * 0.882f, ty = 0.68f, tz = -0.96f)
            c.addBody(MeshBuilder.createBox(0.028f, 0.036f, 0.125f), if (isStealth) silverSatin else p, tx = side * 0.896f, ty = 0.84f, tz = -0.22f)
            c.addBody(MeshBuilder.createBox(0.028f, 0.036f, 0.125f), if (isStealth) silverSatin else p, tx = side * 0.896f, ty = 0.85f, tz = -0.84f)

            // Mirror-corner black window triangle + satin-silver CrossFox side mirrors
            c.addTrim(MeshBuilder.createBox(0.035f, 0.14f, 0.16f), darkTrim, tx = side * 0.835f, ty = 1.00f, tz = 0.69f)
            c.addTrim(MeshBuilder.createBox(0.055f, 0.048f, 0.065f), darkTrim, tx = side * 0.865f, ty = 0.945f, tz = 0.66f)
            c.addChrome(MeshBuilder.createTaperedBox(0.155f, 0.095f, 0.115f, 0.86f, 0.86f), silverSatin, tx = side * 0.950f, ty = 0.97f, tz = 0.65f)
            c.addTrim(MeshBuilder.createBox(0.145f, 0.028f, 0.105f), darkTrim, tx = side * 0.950f, ty = 0.935f, tz = 0.65f)
        }
        // Round fuel filler cap on right-rear quarter panel (-X = right/passenger side)
        c.addTrim(MeshBuilder.createCylinder(0.068f, 0.068f, 0.018f, 14), darkTrim, tx = -0.860f, ty = 0.86f, tz = -1.42f, rz = PI.toFloat() * 0.5f)
        c.addBody(MeshBuilder.createCylinder(0.062f, 0.062f, 0.022f, 14), p, tx = -0.861f, ty = 0.86f, tz = -1.42f, rz = PI.toFloat() * 0.5f)

        // 4. Watertight Steep Monovolume-Hatch Greenhouse via CabinBuilder
        CabinBuilder.assembleCabin(
            CabinSpec(
                zFrontBot = 0.84f, yFrontBot = 0.935f, wFrontBot = 0.858f,
                zFrontTop = 0.14f, yFrontTop = 1.505f, wFrontTop = 0.695f,
                zRearBot = -1.80f, yRearBot = 0.980f, wRearBot = 0.825f,
                zRearTop = -1.50f, yRearTop = 1.495f, wRearTop = 0.685f,
                midRoofZ = -0.66f, midRoofY = 1.535f, midRoofW = 0.712f,
                midBeltZ = -0.48f, midBeltY = 0.958f, midBeltW = 0.858f,
                roofCrownY = 0.026f,
                windshieldCrownZ = 0.042f,
                rearGlassCrownZ = 0.024f,
                aPillarWidthZ = 0.056f,
                bPillarZ = -0.36f,
                bPillarWidthZ = 0.072f,
                cPillarBotWidthZ = 0.155f,
                cPillarTopWidthZ = 0.118f,
                roofColor = p,
                pillarColor = p,
                bPillarColor = darkTrim,
                trimColor = darkTrim
            ),
            c
        )

        // Sleek aerodynamic longitudinal satin-silver roof rails + black end mounts + rear roof antenna
        for (side in floatArrayOf(-1f, 1f)) {
            c.addChrome(MeshBuilder.createTaperedBox(0.044f, 0.048f, 1.32f, 0.94f, 0.92f), silverSatin, tx = side * 0.56f, ty = 1.572f, tz = -0.70f)
            c.addTrim(MeshBuilder.createBox(0.050f, 0.045f, 0.22f), darkTrim, tx = side * 0.56f, ty = 1.545f, tz = 0.02f, rx = 0.18f)
            c.addTrim(MeshBuilder.createBox(0.050f, 0.045f, 0.22f), darkTrim, tx = side * 0.56f, ty = 1.542f, tz = -1.42f, rx = -0.16f)
        }
        c.addTrim(MeshBuilder.createCylinder(0.012f, 0.006f, 0.26f, 8), darkTrim, ty = 1.66f, tz = -1.28f, rx = -0.45f)

        // 5. Novo CrossFox Facelift Front Fascia: Sculpted Painted Nose, Slim Grille w/ VW Emblem, DRL Headlamps & Silver Lower Lip
        c.addBody(buildFrontBumperPanel(), p)

        // Slim black horizontal upper grille bar + thin chrome bottom accent + 3D VW emblem
        c.addTrim(MeshBuilder.createBox(0.92f, 0.082f, 0.06f), grilleDark, ty = 0.655f, tz = 1.882f)
        c.addChrome(MeshBuilder.createBox(0.92f, 0.018f, 0.065f), chrome, ty = 0.614f, tz = 1.888f)
        c.addChrome(MeshBuilder.createCylinder(0.076f, 0.076f, 0.04f, 16), chrome, ty = 0.648f, tz = 1.908f, rx = PI.toFloat() * 0.5f)
        c.addTrim(MeshBuilder.createCylinder(0.058f, 0.058f, 0.044f, 16), grilleDark, ty = 0.648f, tz = 1.910f, rx = PI.toFloat() * 0.5f)
        c.addChrome(MeshBuilder.createBox(0.017f, 0.094f, 0.048f), chrome, tx = -0.023f, ty = 0.648f, tz = 1.913f, rz = -0.25f)
        c.addChrome(MeshBuilder.createBox(0.017f, 0.094f, 0.048f), chrome, tx = 0.023f, ty = 0.648f, tz = 1.913f, rz = 0.25f)
        // Small silver CrossFox grille badge on right side
        c.addChrome(MeshBuilder.createBox(0.11f, 0.018f, 0.02f), chrome, tx = 0.31f, ty = 0.655f, tz = 1.912f)

        // Sleek swept-back angular VW Headlights with lower DRL blade & dual reflectors aligned cleanly along +side yaw
        for (side in floatArrayOf(-1f, 1f)) {
            val yaw = side * 0.20f
            val hx = side * 0.63f
            val hy = 0.648f
            val hz = 1.830f
            val cosY = cos(yaw); val sinY = sin(yaw)
            val innerDx = -side * 0.082f
            val outerDx = side * 0.055f
            val amberDx = side * 0.140f
            val fwd = 0.036f
            c.addTrim(MeshBuilder.createBox(0.38f, 0.145f, 0.075f), grilleDark, tx = hx, ty = hy, tz = hz, ry = yaw)
            c.addHead(MeshBuilder.createBox(0.34f, 0.024f, 0.045f), drlWhite, tx = hx, ty = 0.592f, tz = hz + 0.024f, ry = yaw)
            c.addHead(
                MeshBuilder.createCylinder(0.040f, 0.040f, 0.038f, 12), 0xFFFFF8DC.toInt(),
                tx = hx + innerDx * cosY + fwd * sinY, ty = 0.660f, tz = hz - innerDx * sinY + fwd * cosY,
                rx = PI.toFloat() * 0.5f, ry = yaw
            )
            c.addHead(
                MeshBuilder.createCylinder(0.042f, 0.042f, 0.038f, 12), 0xFFFFF8DC.toInt(),
                tx = hx + outerDx * cosY + fwd * sinY, ty = 0.660f, tz = hz - outerDx * sinY + fwd * cosY,
                rx = PI.toFloat() * 0.5f, ry = yaw
            )
            c.addAmber(
                MeshBuilder.createBox(0.055f, 0.042f, 0.045f), amber,
                tx = hx + amberDx * cosY + 0.024f * sinY, ty = 0.650f, tz = hz - amberDx * sinY + 0.024f * cosY,
                ry = yaw
            )
        }

        // Wide black trapezoidal lower intake + painted outer cheeks + brushed-silver "peito de aço" lip wrapping fog lights
        c.addTrim(MeshBuilder.createTaperedBox(1.52f, 0.195f, 0.14f, 0.92f, 1.0f), grilleDark, ty = 0.345f, tz = 1.895f)
        for (slat in -1..1) {
            c.addTrim(MeshBuilder.createBox(1.06f, 0.016f, 0.05f), 0xFF2B313C.toInt(), ty = 0.345f + slat * 0.042f, tz = 1.945f)
        }
        // Brushed-silver lower skid lip + upturned C-trim framing the trapezoidal fog lights (photo 1!)
        c.addChrome(MeshBuilder.createBox(1.48f, 0.045f, 0.14f), silverSatin, ty = 0.245f, tz = 1.930f)
        for (side in floatArrayOf(-1f, 1f)) {
            c.addChrome(MeshBuilder.createBox(0.042f, 0.155f, 0.08f), silverSatin, tx = side * 0.73f, ty = 0.315f, tz = 1.930f, rz = -side * 0.22f)
            c.addChrome(MeshBuilder.createBox(0.18f, 0.026f, 0.08f), silverSatin, tx = side * 0.62f, ty = 0.275f, tz = 1.935f)
            c.addTrim(MeshBuilder.createBox(0.16f, 0.095f, 0.06f), grilleDark, tx = side * 0.61f, ty = 0.350f, tz = 1.935f)
            c.addHead(MeshBuilder.createBox(0.12f, 0.068f, 0.04f), 0xFFFFFBEB.toInt(), tx = side * 0.61f, ty = 0.350f, tz = 1.955f)
            // Matte black lower corner chin under painted cheek
            c.addTrim(MeshBuilder.createBox(0.14f, 0.075f, 0.24f), claddingDark, tx = side * 0.81f, ty = 0.265f, tz = 1.78f)
        }

        // 6. Novo CrossFox Rear Fascia: Body-Colored Roof Spoiler + Horizontal Taillights + Left-Offset Exposed Alloy Spare Wheel
        c.addBody(buildRearHatchPanel(), p)

        // Body-colored roof spoiler w/ centered wide red LED 3rd brake light + rear wiper
        c.addBody(MeshBuilder.createTaperedBox(1.26f, 0.055f, 0.19f, 0.94f, 0.88f), p, ty = 1.505f, tz = -1.58f, rx = -0.06f)
        c.addTail(MeshBuilder.createBox(0.36f, 0.024f, 0.035f), redTail, ty = 1.505f, tz = -1.675f)
        c.addTrim(MeshBuilder.createBox(0.34f, 0.018f, 0.022f), darkTrim, tx = -0.14f, ty = 1.005f, tz = -1.805f)

        // Horizontal two-piece wraparound VW taillights (photo 2!)
        for (side in floatArrayOf(-1f, 1f)) {
            val yaw = -side * 0.10f
            c.addTrim(MeshBuilder.createBox(0.38f, 0.165f, 0.065f), 0xFF7F1D1D.toInt(), tx = side * 0.61f, ty = 0.845f, tz = -1.850f, ry = yaw)
            c.addTail(MeshBuilder.createBox(0.35f, 0.105f, 0.045f), redTail, tx = side * 0.61f, ty = 0.870f, tz = -1.874f, ry = yaw)
            c.addHead(MeshBuilder.createBox(0.24f, 0.038f, 0.045f), 0xFFF1F5F9.toInt(), tx = side * 0.56f, ty = 0.800f, tz = -1.878f, ry = yaw)
        }

        // Left-Offset Exposed Full-Size 10-Spoke Alloy Spare Wheel on Body-Colored Swing-Arm (photo 2!)
        val spareX = 0.25f
        val spareY = 0.84f
        val spareZ = -2.015f
        // Body-colored horizontal swing-arm hinge carrier + latch housing
        c.addBody(MeshBuilder.createBox(0.38f, 0.17f, 0.12f), p, tx = 0.10f, ty = 0.83f, tz = -1.88f)
        c.addTrim(MeshBuilder.createBox(0.10f, 0.16f, 0.11f), darkTrim, tx = -0.07f, ty = 0.83f, tz = -1.885f)
        // Exposed tire (rubber sidewall + deep tread)
        c.addTrim(
            MeshBuilder.createCylinder(0.335f, 0.335f, 0.21f, 20),
            0xFF14161B.toInt(),
            tx = spareX, ty = spareY, tz = spareZ,
            rx = PI.toFloat() * 0.5f
        )
        c.addTrim(
            MeshBuilder.createCylinder(0.322f, 0.322f, 0.235f, 20),
            0xFF1E222B.toInt(),
            tx = spareX, ty = spareY, tz = spareZ,
            rx = PI.toFloat() * 0.5f
        )
        // Bright silver exposed 10-spoke alloy wheel face matching WheelStyle.MULTI_SPOKE_EURO
        c.addChrome(
            MeshBuilder.createCylinder(0.240f, 0.240f, 0.242f, 18),
            chrome,
            tx = spareX, ty = spareY, tz = spareZ - 0.004f,
            rx = PI.toFloat() * 0.5f
        )
        c.addTrim(
            MeshBuilder.createCylinder(0.206f, 0.206f, 0.248f, 18),
            0xFF1A202C.toInt(),
            tx = spareX, ty = spareY, tz = spareZ - 0.006f,
            rx = PI.toFloat() * 0.5f
        )
        val spareSpokeBase = MeshBuilder.transformMesh(
            MeshBuilder.createTaperedBox(0.030f, 0.220f, 0.030f, 0.90f, 0.72f),
            ty = 0.110f
        )
        for (k in 0 until 10) {
            val ang = k * (PI.toFloat() * 2f / 10f)
            c.addChrome(
                MeshBuilder.transformMesh(spareSpokeBase, rz = ang),
                0xFFE2E8F0.toInt(),
                tx = spareX, ty = spareY, tz = spareZ - 0.120f
            )
        }
        // Central hub cap on spare wheel
        c.addChrome(
            MeshBuilder.createCylinder(0.056f, 0.056f, 0.032f, 12),
            0xFFE2E8F0.toInt(),
            tx = spareX, ty = spareY, tz = spareZ - 0.125f,
            rx = PI.toFloat() * 0.5f
        )

        // Body-Colored Rear Bumper + Matte-Black Lower Apron + Twin Red Reflectors + Chrome Exhaust
        c.addBody(MeshBuilder.createBox(1.74f, 0.21f, 0.16f), p, ty = 0.44f, tz = -1.89f)
        c.addTrim(MeshBuilder.createBox(1.72f, 0.125f, 0.175f), claddingDark, ty = 0.295f, tz = -1.90f)
        for (side in floatArrayOf(-1f, 1f)) {
            c.addTail(MeshBuilder.createBox(0.24f, 0.042f, 0.035f), redTail, tx = side * 0.62f, ty = 0.305f, tz = -1.975f)
        }
        c.addChrome(
            MeshBuilder.createCylinder(0.046f, 0.046f, 0.20f, 10),
            chrome,
            tx = 0.54f, ty = 0.230f, tz = -1.95f,
            rx = PI.toFloat() * 0.5f
        )

        // 7. Mercosul Brazilian License Plates Front & Rear (photo 1 & 2 exact plate pockets!)
        val frontPlate = MeshBuilder.transformMesh(MeshBuilder.createPlaneXY(0.42f, 0.14f), ty = 0.50f, tz = 1.955f)
        val rearPlate = MeshBuilder.transformMesh(MeshBuilder.createPlaneXY(0.40f, 0.135f), tx = 0.22f, ty = 0.42f, tz = -1.978f, ry = PI.toFloat())
        extraDecals.add(5 to MeshBuilder.merge(listOf(frontPlate, rearPlate)))

        return CarBlueprint(
            style = CarBodyStyle.CROSSFOX,
            wheelStyle = WheelStyle.MULTI_SPOKE_EURO,
            wheelRadius = WHEEL_RADIUS,
            wheelWidth = WHEEL_WIDTH,
            wheelTrackX = WHEEL_TRACK_X,
            frontAxleZ = FRONT_AXLE_Z,
            rearAxleZ = REAR_AXLE_Z,
            roofY = ROOF_Y,
            hoodY = 0.935f,
            lengthZ = 3.96f
        )
    }

    private fun hoodSurfaceY(z: Float, xAbs: Float): Float {
        val u = ((z - 0.84f) / (1.88f - 0.84f)).coerceIn(0f, 1f)
        val bulge = (1f - (xAbs / 0.84f).coerceIn(0f, 1f).pow(1.8f)) * 0.024f
        return 0.935f - 0.205f * u - 0.022f * u.pow(2f) + bulge
    }

    private fun buildHoodGrid(): MeshData {
        val xsNorm = floatArrayOf(-1f, -0.72f, -0.38f, 0f, 0.38f, 0.72f, 1f)
        val zSteps = 7
        val grid = ArrayList<List<FloatArray>>(zSteps + 2)
        for (zi in 0..zSteps) {
            val u = zi.toFloat() / zSteps
            val z = 0.84f + (1.88f - 0.84f) * u
            grid.add(xsNorm.map { xn ->
                val x = xn * (halfWidthAtZ(z) - 0.005f)
                floatArrayOf(x, hoodSurfaceY(z, abs(x)), z - abs(x) * 0.05f)
            })
        }
        grid.add(xsNorm.map { xn ->
            val x = xn * (halfWidthAtZ(1.88f) - 0.008f)
            floatArrayOf(x, hoodSurfaceY(1.89f, abs(x)) - 0.050f, 1.90f - abs(x) * 0.06f)
        })
        return MeshBuilder.createSmoothGrid(grid, outX = 0f, outY = 0.9f, outZ = 0.42f, creaseRow = zSteps)
    }

    private fun buildFrontBumperPanel(): MeshData {
        val xs = floatArrayOf(-0.830f, -0.58f, -0.28f, 0f, 0.28f, 0.58f, 0.830f)
        val ys = floatArrayOf(0.28f, 0.44f, 0.58f, 0.72f)
        val grid = ys.mapIndexed { yi, y ->
            val zBase = 1.945f - yi * 0.024f
            xs.map { x ->
                val wrap = (abs(x) / 0.85f).pow(2.2f) * 0.145f
                floatArrayOf(x, y, zBase - wrap)
            }
        }
        return MeshBuilder.createSmoothGrid(grid, outX = 0f, outY = 0.1f, outZ = 1f)
    }

    private fun beltYAtZ(z: Float): Float = when {
        z >= 0.84f -> 0.935f - 0.215f * ((z - 0.84f) / (1.88f - 0.84f)).coerceIn(0f, 1f)
        else -> 0.935f + 0.045f * ((0.84f - z) / (0.84f - (-1.80f))).coerceIn(0f, 1f)
    }

    private fun halfWidthAtZ(z: Float): Float = when {
        z >= 1.46f -> 0.870f - 0.045f * ((z - 1.46f) / 0.44f).coerceIn(0f, 1f)
        z <= -1.46f -> 0.870f - 0.042f * ((-1.46f - z) / 0.42f).coerceIn(0f, 1f)
        else -> 0.870f
    }

    private fun buildSideBodyGrid(side: Float): MeshData {
        val stations = listOf(
            1.86f to 0.33f,
            1.62f to 0.32f,
            1.54f to 0.62f,
            1.42f to 0.74f,
            1.24f to 0.78f,
            1.06f to 0.74f,
            0.94f to 0.62f,
            0.86f to 0.30f,
            0.34f to 0.30f,
            -0.24f to 0.30f,
            -0.86f to 0.30f,
            -0.94f to 0.62f,
            -1.06f to 0.74f,
            -1.24f to 0.78f,
            -1.42f to 0.74f,
            -1.54f to 0.62f,
            -1.62f to 0.32f,
            -1.86f to 0.35f
        )
        val grid = Array(4) { ArrayList<FloatArray>(stations.size) }
        for ((z, botY) in stations) {
            val beltY = beltYAtZ(z)
            val hw = halfWidthAtZ(z)
            val creaseY = max(botY + 0.04f, beltY - 0.17f)
            val midY = botY + (creaseY - botY) * 0.52f
            grid[0].add(floatArrayOf(side * (hw - 0.025f), botY, z))
            grid[1].add(floatArrayOf(side * (hw + 0.012f), midY, z))
            grid[2].add(floatArrayOf(side * (hw + 0.024f), creaseY, z))
            grid[3].add(floatArrayOf(side * (hw - 0.010f), beltY, z))
        }
        return MeshBuilder.createSmoothGrid(grid.toList(), outX = side, outY = 0f, outZ = 0f, creaseRow = 2)
    }

    private fun buildWheelArchLip(side: Float, isFront: Boolean): MeshData {
        val pts = if (isFront) {
            listOf(
                1.60f to 0.33f, 1.54f to 0.62f, 1.42f to 0.74f,
                1.24f to 0.78f, 1.06f to 0.74f, 0.94f to 0.62f, 0.88f to 0.31f
            )
        } else {
            listOf(
                -0.88f to 0.31f, -0.94f to 0.62f, -1.06f to 0.74f,
                -1.24f to 0.78f, -1.42f to 0.74f, -1.54f to 0.62f, -1.60f to 0.33f
            )
        }
        val cz = if (isFront) FRONT_AXLE_Z else REAR_AXLE_Z
        val grid = listOf(ArrayList<FloatArray>(), ArrayList<FloatArray>(), ArrayList<FloatArray>())
        for ((z, y) in pts) {
            val hw = halfWidthAtZ(z) + 0.018f
            val dz = z - cz
            val dy = y - 0.365f
            val len = hypot(dz, dy).coerceAtLeast(0.01f)
            val oz = z + (dz / len) * 0.056f
            val oy = (y + (dy / len) * 0.056f).coerceAtLeast(0.30f)
            grid[0].add(floatArrayOf(side * hw, y, z))
            grid[1].add(floatArrayOf(side * (hw + 0.062f), (y + oy) * 0.5f, (z + oz) * 0.5f))
            grid[2].add(floatArrayOf(side * (hw + 0.012f), oy, oz))
        }
        return MeshBuilder.createSmoothGrid(grid, outX = side, outY = 0.1f, outZ = 0f)
    }

    private fun buildRearHatchPanel(): MeshData {
        val xs = floatArrayOf(-0.830f, -0.52f, 0f, 0.52f, 0.830f)
        val grid = listOf(
            xs.map { x -> floatArrayOf(x * 0.99f, 0.40f, -1.855f + abs(x) * 0.035f) },
            xs.map { x -> floatArrayOf(x * 0.985f, 0.74f, -1.870f + abs(x) * 0.035f) },
            xs.map { x -> floatArrayOf(x * 0.985f, 0.980f, -1.795f + abs(x) * 0.030f) }
        )
        return MeshBuilder.createSmoothGrid(grid, outX = 0f, outY = 0.15f, outZ = -1f)
    }
}
