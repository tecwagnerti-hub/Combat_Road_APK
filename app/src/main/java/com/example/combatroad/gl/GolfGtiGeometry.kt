package com.example.combatroad.gl

import com.example.combatroad.game.Catalog
import com.example.combatroad.model.CarBodyStyle
import com.example.combatroad.model.CarSpec
import com.example.combatroad.model.GolfGtiSkin
import kotlin.math.*

/**
 * High-fidelity VW Golf GTI (Mk7.5) 3D geometry generator matching the 4 reference builds:
 * - VERMELHO_TORNADO: Tornado Red GTI with twin-tier gloss-black/carbon roof spoiler, black rear
 *   diffuser with vertical strakes, side bumper vents, twin big round chrome exhausts, honeycomb
 *   lower bumper w/ triple side strakes, red GTI grille bar + VW emblem, and multi-spoke alloy rims
 * - NEXT_LEVEL_18: White/black/red geometric chevron livery across sides & black rear quarter,
 *   hood/roof stripe, red splitter under-lip accent, and bright silver 10-spoke mesh rims
 * - LIBERTY_WALK: Flared riveted widebody arches, aggressive black front splitter w/ side canards
 *   and red pinstripe, deep side skirts, tall GT rear wing, and deep-dish 6-spoke wheels
 * - DARK_SHINE: Anthracite grey body with neon-yellow GTI grille stripe & headlight accent,
 *   twin yellow hood/roof stripes, diagonal yellow side graphic & rear quarter wrap
 */
object GolfGtiGeometry {

    private const val FRONT_AXLE_Z = 1.28f
    private const val REAR_AXLE_Z = -1.26f
    private const val WHEEL_RADIUS = 0.35f
    private const val WHEEL_WIDTH = 0.275f
    private const val WHEEL_TRACK_X = 0.875f
    private const val ROOF_Y = 1.38f

    fun assembleGolfGti(
        spec: CarSpec,
        bodyParts: MutableList<MeshData>,
        trimParts: MutableList<MeshData>,
        headParts: MutableList<MeshData>,
        tailParts: MutableList<MeshData>,
        chromeParts: MutableList<MeshData>,
        amberParts: MutableList<MeshData>,
        extraDecals: MutableList<Pair<Int, MeshData>>
    ): CarBlueprint {
        val skin = Catalog.getGolfGtiSkin(spec)
        val isTornado = skin == GolfGtiSkin.VERMELHO_TORNADO
        val isNextLevel = skin == GolfGtiSkin.NEXT_LEVEL_18
        val isLiberty = skin == GolfGtiSkin.LIBERTY_WALK
        val isDarkShine = skin == GolfGtiSkin.DARK_SHINE

        val p = spec.primaryHex
        val darkTrim = 0xFF141820.toInt()
        val glossBlack = 0xFF0E1218.toInt()
        val wheelWellDark = 0xFF090C11.toInt()
        val grilleDark = 0xFF0B0E14.toInt()
        val chrome = 0xFFDCE6F0.toInt()
        val redGti = 0xFFDC2626.toInt()
        val neonYellow = 0xFFEAD418.toInt()
        val gtiStripeCol = if (isDarkShine) neonYellow else redGti
        val redTail = 0xFFEF4444.toInt()
        val drlWhite = 0xFFF8FAFC.toInt()
        val amber = 0xFFF59E0B.toInt()

        val c = CarMeshCollector(bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts, p, darkTrim, chrome)

        // 1. Sloped Underbody Tub + Closed Wheelhouse Liners (zero protruding black slabs)
        c.addTrim(
            MeshBuilder.createSlopedUnderbodyTub(
                width = 1.50f, yBottom = 0.25f,
                zRear = -1.80f, yRearTop = 0.83f, zRearTop = -1.62f,
                yBeltMid = 0.82f, zCowl = 0.76f, yCowlTop = 0.80f,
                zFront = 1.82f, yFrontTop = 0.59f, topTaperX = 0.14f
            ),
            wheelWellDark
        )
        for (side in floatArrayOf(-1f, 1f)) {
            for (wz in floatArrayOf(FRONT_AXLE_Z, REAR_AXLE_Z)) {
                c.addTrim(
                    MeshBuilder.createCylinder(0.425f, 0.425f, 0.36f, 14),
                    wheelWellDark,
                    tx = side * 0.69f, ty = WHEEL_RADIUS + 0.02f, tz = wz,
                    rz = PI.toFloat() * 0.5f
                )
            }
        }

        // 2. Sculpted Mk7.5 Hood + Black Windshield Cowl + Twin Wipers
        c.addBody(buildHoodGrid(), p)
        c.addTrim(MeshBuilder.createBox(1.28f, 0.022f, 0.11f), grilleDark, ty = 0.875f, tz = 0.76f)
        for (wx in floatArrayOf(-0.24f, 0.18f)) {
            c.addTrim(MeshBuilder.createBox(0.32f, 0.015f, 0.020f), darkTrim, tx = wx, ty = 0.905f, tz = 0.74f, rz = 0.10f)
        }

        // 3. Sculpted Golf Sides, Arched Wheel Wells (Widebody Flares on Liberty Walk), Skirts & Mirrors
        val archFlare = if (isLiberty) 0.078f else 0.036f
        for (side in floatArrayOf(-1f, 1f)) {
            c.addBody(buildSideBodyGrid(side), p)
            c.addBody(buildWheelArchLip(side, isFront = true, flare = archFlare), p)
            c.addBody(buildWheelArchLip(side, isFront = false, flare = archFlare + 0.006f), p)

            if (isLiberty) {
                // Widebody black fender arch edge trim + deep Liberty Walk side skirt & side canard
                c.addTrim(MeshBuilder.createBox(0.115f, 0.055f, 1.88f), glossBlack, tx = side * 0.918f, ty = 0.205f, tz = 0.0f)
                c.addTrim(MeshBuilder.createBox(0.036f, 0.11f, 0.24f), glossBlack, tx = side * 0.945f, ty = 0.255f, tz = -0.82f)
                c.addTrim(MeshBuilder.createBox(0.10f, 0.016f, 1.84f), redGti, tx = side * 0.922f, ty = 0.175f, tz = 0.0f)
            } else {
                // Crisp GTI gloss-black side sill blades
                c.addTrim(MeshBuilder.createBox(0.080f, 0.068f, 1.76f), glossBlack, tx = side * 0.892f, ty = 0.220f, tz = 0.02f)
            }

            // Crisp door shut-lines, GTI red/yellow front fender blade badge & flush painted handles
            c.addTrim(MeshBuilder.createBox(0.018f, 0.50f, 0.014f), darkTrim, tx = side * 0.890f, ty = 0.58f, tz = 0.68f)
            c.addTrim(MeshBuilder.createBox(0.018f, 0.52f, 0.014f), darkTrim, tx = side * 0.894f, ty = 0.58f, tz = -0.34f)
            if (!isNextLevel && !isDarkShine) {
                c.addTrim(MeshBuilder.createBox(0.018f, 0.50f, 0.014f), darkTrim, tx = side * 0.892f, ty = 0.59f, tz = -0.96f)
                c.addBody(MeshBuilder.createBox(0.028f, 0.034f, 0.13f), p, tx = side * 0.902f, ty = 0.77f, tz = -0.84f)
            }
            c.addBody(MeshBuilder.createBox(0.028f, 0.034f, 0.13f), p, tx = side * 0.902f, ty = 0.76f, tz = -0.22f)
            // Signature GTI fender badge ahead of A-pillar
            c.addTrim(MeshBuilder.createBox(0.026f, 0.024f, 0.14f), gtiStripeCol, tx = side * 0.898f, ty = 0.76f, tz = 0.82f)

            // Aerodynamic Golf side mirrors + black window corner triangle
            c.addTrim(MeshBuilder.createBox(0.034f, 0.13f, 0.15f), darkTrim, tx = side * 0.845f, ty = 0.92f, tz = 0.64f)
            c.addTrim(MeshBuilder.createBox(0.055f, 0.044f, 0.062f), darkTrim, tx = side * 0.875f, ty = 0.87f, tz = 0.61f)
            c.addBody(MeshBuilder.createTaperedBox(0.155f, 0.088f, 0.115f, 0.85f, 0.85f), p, tx = side * 0.955f, ty = 0.895f, tz = 0.60f)
        }
        // Right-rear fuel filler door (-X)
        c.addTrim(MeshBuilder.createBox(0.018f, 0.11f, 0.14f), darkTrim, tx = -0.880f, ty = 0.79f, tz = -1.42f)
        c.addBody(MeshBuilder.createBox(0.022f, 0.10f, 0.13f), if (isDarkShine) neonYellow else p, tx = -0.881f, ty = 0.79f, tz = -1.42f)

        // Conformal Liveries for Next Level 2018 & Dark Shine (strictly clipped between wheel arches — zero black plate over wheels!)
        if (isNextLevel || isDarkShine) {
            val sideTexId = if (isNextLevel) 10 else 11
            val hoodTexId = if (isNextLevel) 12 else 13
            fun makeDoorDecal(side: Float): MeshData {
                // Keep decal strictly inside the solid door panel (z = 0.85..-0.84) clear of front/rear wheel wells
                val stations = listOf(0.84f, 0.42f, 0.0f, -0.42f, -0.84f)
                val grid = listOf(
                    stations.map { z -> floatArrayOf(side * (halfWidthAtZ(z) + 0.026f), 0.28f, z) },
                    stations.map { z -> floatArrayOf(side * (halfWidthAtZ(z) + 0.029f), beltYAtZ(z) - 0.01f, z) }
                )
                val raw = MeshBuilder.createSmoothGrid(grid, outX = side, outY = 0f, outZ = 0f)
                // Crop U strictly to [0.16..0.72] so the chevron/diagonal door graphic fills the doors cleanly
                val v = raw.vertices.copyOf()
                for (i in 0 until v.size / 8) {
                    val u = v[i * 8 + 6]
                    v[i * 8 + 6] = 0.16f + u * 0.56f
                }
                return MeshData(v, raw.indices, raw.hasVertexColors)
            }
            extraDecals.add(sideTexId to MeshBuilder.merge(listOf(makeDoorDecal(-1f), makeDoorDecal(1f))))

            // Clean sculpted rear-quarter accent behind rear wheel arch (matching Next Level black wrap / Dark Shine yellow wrap)
            val quarterWrapCol = if (isNextLevel) glossBlack else neonYellow
            for (side in floatArrayOf(-1f, 1f)) {
                c.addBody(MeshBuilder.createBox(0.032f, 0.44f, 0.22f), quarterWrapCol, tx = side * 0.856f, ty = 0.62f, tz = -1.78f)
            }

            // Conformal hood + roof racing stripe matching exact curved hood X/Z sweep
            val xsStripe = floatArrayOf(-0.36f, -0.18f, 0f, 0.18f, 0.36f)
            val hoodDecalGrid = listOf(0.80f, 1.16f, 1.52f, 1.88f).map { z ->
                xsStripe.map { x -> floatArrayOf(x, hoodSurfaceY(z, abs(x)) + 0.008f, z - abs(x) * 0.055f) }
            }
            val roofDecalGrid = listOf(-1.26f, -0.80f, -0.32f, 0.16f).map { z ->
                xsStripe.map { x -> floatArrayOf(x, 1.402f - (x * x) * 0.04f, z) }
            }
            extraDecals.add(hoodTexId to MeshBuilder.merge(listOf(
                MeshBuilder.createSmoothGrid(hoodDecalGrid, outX = 0f, outY = 0.9f, outZ = 0.4f),
                MeshBuilder.createSmoothGrid(roofDecalGrid, outX = 0f, outY = 1f, outZ = 0f)
            )))
        }

        // 4. Watertight Golf Mk7.5 Greenhouse via CabinBuilder + Shark-Fin Antenna
        CabinBuilder.assembleCabin(
            CabinSpec(
                zFrontBot = 0.78f, yFrontBot = 0.880f, wFrontBot = 0.875f,
                zFrontTop = 0.22f, yFrontTop = 1.355f, wFrontTop = 0.700f,
                zRearBot = -1.78f, yRearBot = 0.935f, wRearBot = 0.840f,
                zRearTop = -1.38f, yRearTop = 1.345f, wRearTop = 0.690f,
                midRoofZ = -0.58f, midRoofY = 1.375f, midRoofW = 0.715f,
                midBeltZ = -0.45f, midBeltY = 0.908f, midBeltW = 0.875f,
                roofCrownY = 0.024f,
                windshieldCrownZ = 0.038f,
                rearGlassCrownZ = 0.024f,
                aPillarWidthZ = 0.056f,
                bPillarZ = -0.34f,
                bPillarWidthZ = 0.070f,
                cPillarBotWidthZ = 0.185f,
                cPillarTopWidthZ = 0.130f,
                roofColor = p,
                pillarColor = p,
                bPillarColor = glossBlack,
                trimColor = glossBlack
            ),
            c
        )
        // Shark-fin roof antenna + Next Level rear C-pillar black blackout trim
        c.addTrim(MeshBuilder.createTaperedBox(0.045f, 0.075f, 0.18f, 0.5f, 0.4f), glossBlack, ty = 1.405f, tz = -1.18f)

        // 5. Mk7.5 Golf GTI Front Fascia: Slim Honeycomb Grille, Signature GTI Stripe, 3D VW Emblem, LED Headlamps & Bumper Strakes
        c.addBody(buildFrontBumperPanel(), p)
        // Upper slim honeycomb grille + signature red (or neon-yellow) GTI stripe + VW 3D emblem
        c.addTrim(MeshBuilder.createBox(0.88f, 0.088f, 0.06f), grilleDark, ty = 0.625f, tz = 1.975f)
        c.addTrim(MeshBuilder.createBox(0.88f, 0.022f, 0.068f), gtiStripeCol, ty = 0.592f, tz = 1.984f)
        c.addChrome(MeshBuilder.createCylinder(0.078f, 0.078f, 0.042f, 16), chrome, ty = 0.625f, tz = 1.998f, rx = PI.toFloat() * 0.5f)
        c.addTrim(MeshBuilder.createCylinder(0.060f, 0.060f, 0.046f, 16), grilleDark, ty = 0.625f, tz = 2.000f, rx = PI.toFloat() * 0.5f)
        c.addChrome(MeshBuilder.createBox(0.017f, 0.095f, 0.050f), chrome, tx = -0.023f, ty = 0.625f, tz = 2.003f, rz = -0.25f)
        c.addChrome(MeshBuilder.createBox(0.017f, 0.095f, 0.050f), chrome, tx = 0.023f, ty = 0.625f, tz = 2.003f, rz = 0.25f)
        c.addChrome(MeshBuilder.createBox(0.11f, 0.022f, 0.02f), chrome, tx = 0.28f, ty = 0.628f, tz = 2.005f)

        // Swept-back Mk7.5 LED Headlights with double-L DRL blades, GTI stripe & properly angled projectors
        for (side in floatArrayOf(-1f, 1f)) {
            val yaw = side * 0.20f
            val hx = side * 0.63f
            val hy = 0.620f
            val hz = 1.920f
            // Local headlight cluster rotated cleanly as one unit around (hx, hy, hz)
            c.addTrim(MeshBuilder.createBox(0.39f, 0.145f, 0.075f), grilleDark, tx = hx, ty = hy, tz = hz, ry = yaw)
            c.addTrim(MeshBuilder.createBox(0.35f, 0.018f, 0.050f), gtiStripeCol, tx = hx, ty = 0.596f, tz = hz + 0.022f, ry = yaw)
            c.addHead(MeshBuilder.createBox(0.34f, 0.024f, 0.045f), drlWhite, tx = hx, ty = 0.570f, tz = hz + 0.024f, ry = yaw)
            // Outer L-tick vertical DRL + inner projector optics placed along rotated face normal
            val cosY = cos(yaw); val sinY = sin(yaw)
            val innerDx = -side * 0.085f
            val outerDx = side * 0.065f
            val amberDx = side * 0.145f
            val fwdOff = 0.036f
            c.addHead(
                MeshBuilder.createCylinder(0.038f, 0.038f, 0.038f, 12), 0xFFFFF8DC.toInt(),
                tx = hx + innerDx * cosY + fwdOff * sinY, ty = 0.632f, tz = hz - innerDx * sinY + fwdOff * cosY,
                rx = PI.toFloat() * 0.5f, ry = yaw
            )
            c.addHead(
                MeshBuilder.createCylinder(0.040f, 0.040f, 0.038f, 12), 0xFFFFF8DC.toInt(),
                tx = hx + outerDx * cosY + fwdOff * sinY, ty = 0.632f, tz = hz - outerDx * sinY + fwdOff * cosY,
                rx = PI.toFloat() * 0.5f, ry = yaw
            )
            c.addAmber(
                MeshBuilder.createBox(0.055f, 0.044f, 0.045f), amber,
                tx = hx + amberDx * cosY + 0.024f * sinY, ty = 0.625f, tz = hz - amberDx * sinY + 0.024f * cosY,
                ry = yaw
            )
        }

        // Wide Mk7.5 Honeycomb Lower Bumper Mouth + Gloss-Black Side Aero Strakes/Fins + Splitter Lip
        c.addTrim(MeshBuilder.createTaperedBox(1.48f, 0.21f, 0.14f, 0.94f, 1.0f), grilleDark, ty = 0.310f, tz = 1.985f)
        for (side in floatArrayOf(-1f, 1f)) {
            val finYaw = side * 0.16f
            // Iconic Mk7.5 triple horizontal black aero fins in bumper corners
            for (fin in 0..2) {
                c.addTrim(
                    MeshBuilder.createBox(0.24f, 0.022f, 0.06f),
                    glossBlack,
                    tx = side * 0.66f, ty = 0.255f + fin * 0.052f, tz = 2.005f,
                    ry = finYaw
                )
            }
            c.addTrim(MeshBuilder.createBox(0.035f, 0.18f, 0.07f), glossBlack, tx = side * 0.52f, ty = 0.315f, tz = 2.025f)
        }
        // Front splitter lip (red under-lip accent on Next Level & Liberty Walk; side canards on Liberty Walk)
        val splitterWidth = if (isLiberty) 1.86f else 1.72f
        c.addTrim(MeshBuilder.createTaperedBox(splitterWidth, 0.046f, 0.22f, 0.94f, 0.90f), glossBlack, ty = 0.190f, tz = 2.01f)
        if (isNextLevel || isLiberty) {
            c.addTrim(MeshBuilder.createBox(splitterWidth - 0.04f, 0.018f, 0.23f), redGti, ty = 0.168f, tz = 2.015f)
        }
        if (isLiberty) {
            for (side in floatArrayOf(-1f, 1f)) {
                c.addTrim(MeshBuilder.createBox(0.045f, 0.13f, 0.20f), glossBlack, tx = side * 0.91f, ty = 0.24f, tz = 1.98f)
            }
        }

        // 6. Mk7.5 Rear Fascia (Foto 2 Tornado Red exact details!)
        c.addBody(buildRearHatchPanel(), p)
        // Centered hatch VW round badge + rear wiper (flush with hatch contour)
        c.addChrome(MeshBuilder.createCylinder(0.062f, 0.062f, 0.03f, 14), if (isTornado || isLiberty) glossBlack else chrome, ty = 0.78f, tz = -1.875f, rx = PI.toFloat() * 0.5f)
        c.addTrim(MeshBuilder.createBox(0.32f, 0.016f, 0.020f), darkTrim, tx = -0.14f, ty = 0.960f, tz = -1.775f)

        // Wide horizontal smoked/red Mk7.5 LED taillights seated flush in hatch
        for (side in floatArrayOf(-1f, 1f)) {
            val yaw = -side * 0.08f
            c.addTrim(MeshBuilder.createBox(0.42f, 0.145f, 0.065f), 0xFF5C1111.toInt(), tx = side * 0.61f, ty = 0.800f, tz = -1.845f, ry = yaw)
            c.addTail(MeshBuilder.createBox(0.39f, 0.095f, 0.045f), redTail, tx = side * 0.61f, ty = 0.815f, tz = -1.865f, ry = yaw)
            c.addHead(MeshBuilder.createBox(0.24f, 0.026f, 0.045f), drlWhite, tx = side * 0.56f, ty = 0.762f, tz = -1.868f, ry = yaw)
        }

        // Rear Bumper + Aggressive Gloss-Black Diffuser w/ Vertical Fins + Side Bumper Vents + Twin Big Chrome Exhausts
        c.addBody(MeshBuilder.createBox(1.74f, 0.23f, 0.16f), p, ty = 0.42f, tz = -1.94f)
        c.addTrim(MeshBuilder.createBox(1.72f, 0.145f, 0.18f), glossBlack, ty = 0.255f, tz = -1.95f)
        for (finX in floatArrayOf(-0.32f, -0.11f, 0.11f, 0.32f)) {
            c.addTrim(MeshBuilder.createBox(0.024f, 0.13f, 0.09f), darkTrim, tx = finX, ty = 0.245f, tz = -2.02f)
        }
        for (side in floatArrayOf(-1f, 1f)) {
            val ventYaw = -side * 0.16f
            // Gloss-black side bumper vent bezel + red reflector bar (exact match to photo 2!)
            c.addTrim(MeshBuilder.createBox(0.28f, 0.135f, 0.055f), glossBlack, tx = side * 0.70f, ty = 0.41f, tz = -1.975f, ry = ventYaw)
            c.addTail(MeshBuilder.createBox(0.22f, 0.028f, 0.035f), redTail, tx = side * 0.67f, ty = 0.365f, tz = -1.998f, ry = ventYaw)
            // Twin big round chrome GTI exhaust tips (one left, one right)
            c.addChrome(
                MeshBuilder.createCylinder(0.062f, 0.062f, 0.22f, 12),
                chrome,
                tx = side * 0.54f, ty = 0.235f, tz = -2.00f,
                rx = PI.toFloat() * 0.5f
            )
            c.addTrim(
                MeshBuilder.createCylinder(0.046f, 0.046f, 0.225f, 12),
                grilleDark,
                tx = side * 0.54f, ty = 0.235f, tz = -2.003f,
                rx = PI.toFloat() * 0.5f
            )
        }

        // Signature Roof Spoiler / GT Wing per Skin
        when {
            isLiberty -> {
                // Tall Liberty Walk Carbon GT Wing (photo 3!)
                c.addTrim(MeshBuilder.createTaperedBox(1.76f, 0.062f, 0.28f, 0.95f, 0.88f), glossBlack, ty = 1.46f, tz = -1.78f, rx = -0.10f)
                for (side in floatArrayOf(-1f, 1f)) {
                    c.addTrim(MeshBuilder.createBox(0.042f, 0.19f, 0.34f), glossBlack, tx = side * 0.87f, ty = 1.46f, tz = -1.78f)
                    c.addTrim(MeshBuilder.createBox(0.050f, 0.24f, 0.14f), glossBlack, tx = side * 0.44f, ty = 1.33f, tz = -1.66f, rx = 0.28f)
                }
            }
            isTornado || isNextLevel -> {
                // Aggressive Twin-Tier Oettinger-style Gloss-Black Roof Spoiler w/ LED 3rd brake light (photo 1 & 2!)
                c.addTrim(MeshBuilder.createTaperedBox(1.30f, 0.050f, 0.22f, 0.94f, 0.88f), glossBlack, ty = 1.355f, tz = -1.49f, rx = -0.06f)
                c.addTrim(MeshBuilder.createTaperedBox(1.34f, 0.045f, 0.18f, 0.96f, 0.90f), glossBlack, ty = 1.410f, tz = -1.56f, rx = -0.12f)
                c.addTail(MeshBuilder.createBox(0.36f, 0.022f, 0.035f), redTail, ty = 1.360f, tz = -1.60f)
            }
            else -> {
                // Clubsport two-tone roof spoiler (Dark Shine)
                c.addBody(MeshBuilder.createTaperedBox(1.28f, 0.050f, 0.19f, 0.94f, 0.88f), glossBlack, ty = 1.360f, tz = -1.49f, rx = -0.08f)
                c.addTail(MeshBuilder.createBox(0.34f, 0.022f, 0.035f), redTail, ty = 1.360f, tz = -1.585f)
            }
        }

        // 7. Mercosul License Plates Front & Rear
        val frontPlate = MeshBuilder.transformMesh(MeshBuilder.createPlaneXY(0.42f, 0.14f), ty = 0.44f, tz = 2.045f)
        val rearPlate = MeshBuilder.transformMesh(MeshBuilder.createPlaneXY(0.40f, 0.135f), ty = 0.48f, tz = -2.025f, ry = PI.toFloat())
        extraDecals.add(5 to MeshBuilder.merge(listOf(frontPlate, rearPlate)))

        val wStyle = when {
            isLiberty -> WheelStyle.DEEP_DISH
            else -> WheelStyle.MULTI_SPOKE_EURO
        }

        return CarBlueprint(
            style = CarBodyStyle.POPULAR,
            wheelStyle = wStyle,
            wheelRadius = WHEEL_RADIUS,
            wheelWidth = WHEEL_WIDTH,
            wheelTrackX = WHEEL_TRACK_X,
            frontAxleZ = FRONT_AXLE_Z,
            rearAxleZ = REAR_AXLE_Z,
            roofY = ROOF_Y,
            hoodY = 0.875f,
            lengthZ = 4.08f
        )
    }

    private fun hoodSurfaceY(z: Float, xAbs: Float): Float {
        val u = ((z - 0.76f) / (1.96f - 0.76f)).coerceIn(0f, 1f)
        val crease = (1f - (xAbs / 0.86f).coerceIn(0f, 1f).pow(1.8f)) * 0.026f
        return 0.880f - 0.215f * u - 0.024f * u.pow(2f) + crease
    }

    private fun buildHoodGrid(): MeshData {
        val xsNorm = floatArrayOf(-1f, -0.74f, -0.40f, 0f, 0.40f, 0.74f, 1f)
        val zSteps = 7
        val grid = ArrayList<List<FloatArray>>(zSteps + 2)
        for (zi in 0..zSteps) {
            val u = zi.toFloat() / zSteps
            val zBase = 0.76f + (1.96f - 0.76f) * u
            grid.add(xsNorm.map { xn ->
                val x = xn * (halfWidthAtZ(zBase) - 0.005f)
                floatArrayOf(x, hoodSurfaceY(zBase, abs(x)), zBase - abs(x) * 0.055f)
            })
        }
        grid.add(xsNorm.map { xn ->
            val x = xn * (halfWidthAtZ(1.96f) - 0.008f)
            floatArrayOf(x, hoodSurfaceY(1.97f, abs(x)) - 0.050f, 1.98f - abs(x) * 0.065f)
        })
        return MeshBuilder.createSmoothGrid(grid, outX = 0f, outY = 0.9f, outZ = 0.4f, creaseRow = zSteps)
    }

    private fun buildFrontBumperPanel(): MeshData {
        val xs = floatArrayOf(-0.845f, -0.60f, -0.30f, 0f, 0.30f, 0.60f, 0.845f)
        val ys = floatArrayOf(0.24f, 0.38f, 0.54f, 0.70f)
        val grid = ys.mapIndexed { yi, y ->
            val zBase = 2.025f - yi * 0.024f
            xs.map { x ->
                val wrap = (abs(x) / 0.86f).pow(2.2f) * 0.145f
                floatArrayOf(x, y, zBase - wrap)
            }
        }
        return MeshBuilder.createSmoothGrid(grid, outX = 0f, outY = 0.1f, outZ = 1f)
    }

    private fun beltYAtZ(z: Float): Float = when {
        z >= 0.76f -> 0.880f - 0.215f * ((z - 0.76f) / (1.96f - 0.76f)).coerceIn(0f, 1f)
        else -> 0.880f + 0.055f * ((0.76f - z) / (0.76f - (-1.78f))).coerceIn(0f, 1f)
    }

    private fun halfWidthAtZ(z: Float): Float = when {
        z >= 1.54f -> 0.885f - 0.048f * ((z - 1.54f) / 0.44f).coerceIn(0f, 1f)
        z <= -1.52f -> 0.885f - 0.044f * ((-1.52f - z) / 0.44f).coerceIn(0f, 1f)
        else -> 0.885f
    }

    private fun buildSideBodyGrid(side: Float): MeshData {
        val stations = listOf(
            1.95f to 0.25f,
            1.68f to 0.24f,
            1.58f to 0.56f,
            1.46f to 0.68f,
            1.28f to 0.71f,
            1.10f to 0.68f,
            0.98f to 0.56f,
            0.88f to 0.23f,
            0.30f to 0.23f,
            -0.24f to 0.23f,
            -0.86f to 0.23f,
            -0.96f to 0.56f,
            -1.08f to 0.68f,
            -1.26f to 0.71f,
            -1.44f to 0.68f,
            -1.56f to 0.56f,
            -1.66f to 0.25f,
            -1.92f to 0.28f
        )
        val grid = Array(4) { ArrayList<FloatArray>(stations.size) }
        for ((z, botY) in stations) {
            val beltY = beltYAtZ(z)
            val hw = halfWidthAtZ(z)
            val creaseY = max(botY + 0.04f, beltY - 0.16f)
            val midY = botY + (creaseY - botY) * 0.52f
            grid[0].add(floatArrayOf(side * (hw - 0.025f), botY, z))
            grid[1].add(floatArrayOf(side * (hw + 0.012f), midY, z))
            grid[2].add(floatArrayOf(side * (hw + 0.026f), creaseY, z))
            grid[3].add(floatArrayOf(side * (hw - 0.010f), beltY, z))
        }
        return MeshBuilder.createSmoothGrid(grid.toList(), outX = side, outY = 0f, outZ = 0f, creaseRow = 2)
    }

    private fun buildWheelArchLip(side: Float, isFront: Boolean, flare: Float): MeshData {
        val pts = if (isFront) {
            listOf(
                1.64f to 0.26f, 1.58f to 0.56f, 1.46f to 0.68f,
                1.28f to 0.71f, 1.10f to 0.68f, 0.98f to 0.56f, 0.90f to 0.24f
            )
        } else {
            listOf(
                -0.88f to 0.24f, -0.96f to 0.56f, -1.08f to 0.68f,
                -1.26f to 0.71f, -1.44f to 0.68f, -1.56f to 0.56f, -1.62f to 0.26f
            )
        }
        val cz = if (isFront) FRONT_AXLE_Z else REAR_AXLE_Z
        val grid = listOf(ArrayList<FloatArray>(), ArrayList<FloatArray>(), ArrayList<FloatArray>())
        for ((z, y) in pts) {
            val hw = halfWidthAtZ(z) + 0.018f
            val dz = z - cz
            val dy = y - WHEEL_RADIUS
            val len = hypot(dz, dy).coerceAtLeast(0.01f)
            val oz = z + (dz / len) * 0.052f
            val oy = (y + (dy / len) * 0.052f).coerceAtLeast(0.24f)
            grid[0].add(floatArrayOf(side * hw, y, z))
            grid[1].add(floatArrayOf(side * (hw + flare), (y + oy) * 0.5f, (z + oz) * 0.5f))
            grid[2].add(floatArrayOf(side * (hw + 0.010f), oy, oz))
        }
        return MeshBuilder.createSmoothGrid(grid, outX = side, outY = 0.1f, outZ = 0f)
    }

    private fun buildRearHatchPanel(): MeshData {
        val xs = floatArrayOf(-0.845f, -0.52f, 0f, 0.52f, 0.845f)
        val grid = listOf(
            xs.map { x -> floatArrayOf(x * 0.99f, 0.36f, -1.925f + abs(x) * 0.04f) },
            xs.map { x -> floatArrayOf(x * 0.985f, 0.68f, -1.935f + abs(x) * 0.04f) },
            xs.map { x -> floatArrayOf(x * 0.99f, 0.935f, -1.785f + abs(x) * 0.035f) }
        )
        return MeshBuilder.createSmoothGrid(grid, outX = 0f, outY = 0.18f, outZ = -1f)
    }
}
