package com.example.combatroad.gl

import com.example.combatroad.game.Catalog
import com.example.combatroad.model.Camaro69Skin
import com.example.combatroad.model.CarBodyStyle
import com.example.combatroad.model.CarSpec
import kotlin.math.*

/**
 * High-fidelity 1969 Chevrolet Camaro SS / RS 3D body & trim generator.
 * Features authentic proportions: pointed V-nose header, cowl-induction hood,
 * flat-topped squared wheel arches with flared eyebrow lips, Coke-bottle rear
 * quarter hip kick-up, 3 slanted rear quarter gills, fastback C-pillar sail
 * panels, D80 front chin & rear ducktail spoilers, triple-element 1969 taillights,
 * SS exposed round headlights vs RS slotted hideaway doors, optional 6-71 chrome
 * 3-barrel supercharger blower, and conformal Z28/SS rally or hockey-stick stripes.
 */
object Camaro69Geometry {

    private const val FRONT_AXLE_Z = 1.42f
    private const val REAR_AXLE_Z = -1.34f
    private const val WHEEL_RADIUS = 0.37f
    private const val FRONT_WHEEL_WIDTH = 0.28f
    private const val REAR_WHEEL_WIDTH = 0.34f
    private const val WHEEL_TRACK_X = 0.87f

    fun assembleCamaro69(
        spec: CarSpec,
        bodyParts: MutableList<MeshData>,
        trimParts: MutableList<MeshData>,
        headParts: MutableList<MeshData>,
        tailParts: MutableList<MeshData>,
        chromeParts: MutableList<MeshData>,
        amberParts: MutableList<MeshData>
    ): CarBlueprint {
        val skin = Catalog.getCamaro69Skin(spec)
        val p = spec.primaryHex
        val s = spec.secondaryHex
        val a = spec.accentHex
        val glass = 0xFF132032.toInt()
        val darkTrim = 0xFF151922.toInt()
        val wheelWellDark = 0xFF0A0D12.toInt()
        val grilleDark = 0xFF0D1017.toInt()
        val chrome = 0xFFD8E2EC.toInt()
        val redTail = 0xFFEF4444.toInt()
        val redButterfly = 0xFFDC2626.toInt()
        val amber = 0xFFF59E0B.toInt()

        val isRestomod = skin == Camaro69Skin.RS_RESTOMOD_GRAFITE
        val isRat = skin == Camaro69Skin.RAT_BLOWER
        val hasBlower = skin == Camaro69Skin.RAT_BLOWER || skin == Camaro69Skin.SS_GOLD_BLOWER
        val isRsHideaway = skin == Camaro69Skin.SS_WHITE_HUGGER ||
            skin == Camaro69Skin.RS_RESTOMOD_GRAFITE ||
            skin == Camaro69Skin.RS_BLACK_BLUE
        val hasRallyStripes = skin == Camaro69Skin.SS_LEMANS_BLUE ||
            skin == Camaro69Skin.SS_GOLD_BLOWER ||
            skin == Camaro69Skin.SS_WHITE_HUGGER ||
            skin == Camaro69Skin.RAT_BLOWER
        val hasHockeyStripe = skin == Camaro69Skin.RS_BLACK_BLUE

        // Restomod swaps bright chrome bumpers/bezels for dark satin titanium; Rat uses weathered dark gunmetal
        val brightTrim = when {
            isRestomod -> 0xFF282E3A.toInt()
            isRat -> 0xFF94A3B8.toInt()
            else -> chrome
        }
        val bumperCol = when {
            isRestomod -> 0xFF1E242E.toInt()
            isRat -> 0xFF333945.toInt()
            else -> chrome
        }

        val collector = CarMeshCollector(
            bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts,
            defaultBody = p, defaultTrim = darkTrim, defaultChrome = brightTrim,
            defaultTail = redTail, defaultAmber = amber
        )
        fun addBody(m: MeshData, col: Int = p, tx: Float = 0f, ty: Float = 0f, tz: Float = 0f, rx: Float = 0f, ry: Float = 0f, rz: Float = 0f) =
            collector.addBody(m, col, tx, ty, tz, rx, ry, rz)
        fun addTrim(m: MeshData, col: Int = darkTrim, tx: Float = 0f, ty: Float = 0f, tz: Float = 0f, rx: Float = 0f, ry: Float = 0f, rz: Float = 0f) =
            collector.addTrim(m, col, tx, ty, tz, rx, ry, rz)
        fun addChrome(m: MeshData, col: Int = brightTrim, tx: Float = 0f, ty: Float = 0f, tz: Float = 0f, rx: Float = 0f, ry: Float = 0f, rz: Float = 0f) =
            collector.addChrome(m, col, tx, ty, tz, rx, ry, rz)
        fun addTail(m: MeshData, col: Int = redTail, tx: Float = 0f, ty: Float = 0f, tz: Float = 0f, rx: Float = 0f, ry: Float = 0f) =
            collector.addTail(m, col, tx, ty, tz, rx, ry)
        fun addAmber(m: MeshData, col: Int = amber, tx: Float = 0f, ty: Float = 0f, tz: Float = 0f, rx: Float = 0f, ry: Float = 0f) =
            collector.addAmber(m, col, tx, ty, tz, rx, ry)

        // 1. Sculpted Hood + V-Nose Brow + Cowl-Induction Bulge
        addBody(buildHoodAndNoseGrid(), p)

        // Rat primer fender / hood patch detail
        if (isRat) {
            addBody(MeshBuilder.createBox(0.32f, 0.015f, 0.56f), s, tx = -0.58f, ty = 0.818f, tz = 1.48f, rx = 0.04f)
            addBody(MeshBuilder.createBox(0.05f, 0.22f, 0.54f), 0xFF52321E.toInt(), tx = 0.945f, ty = 0.62f, tz = 0.34f)
        }

        // Cowl-induction rear vent slot & black cowl wiper grille
        addTrim(MeshBuilder.createBox(0.54f, 0.048f, 0.06f), grilleDark, ty = 0.895f, tz = 0.645f)
        addTrim(MeshBuilder.createBox(1.36f, 0.025f, 0.14f), grilleDark, ty = 0.865f, tz = 0.60f)

        // 2. Sloped Underbody Tub + Dark Wheelhouse Arch Liners (inset behind V-nose and tail panel)
        addTrim(
            MeshBuilder.createSlopedUnderbodyTub(
                width = 1.60f, yBottom = 0.25f,
                zRear = -2.06f, yRearTop = 0.69f, zRearTop = -1.28f,
                yBeltMid = 0.76f, zCowl = 0.62f, yCowlTop = 0.76f,
                zFront = 2.04f, yFrontTop = 0.60f, topTaperX = 0.14f
            ),
            wheelWellDark
        )
        for (side in floatArrayOf(-1f, 1f)) {
            for (wz in floatArrayOf(FRONT_AXLE_Z, REAR_AXLE_Z)) {
                addTrim(
                    MeshBuilder.createCylinder(0.44f, 0.44f, 0.38f, 14),
                    wheelWellDark,
                    tx = side * 0.70f, ty = WHEEL_RADIUS + 0.02f, tz = wz,
                    rz = PI.toFloat() * 0.5f
                )
            }
        }

        // 3. Left & Right Sculpted Side Panels (Flat-Topped 1969 Arches + Coke-Bottle Hip + Character Crease)
        for (side in floatArrayOf(-1f, 1f)) {
            addBody(buildSideBodyMesh(side), p)
            // Flat-topped 1969 flared wheel arch eyebrow lips (front & rear) + dark inner return lip
            addBody(buildWheelArchLip(side, isFront = true, outwardOffset = 0.042f), p)
            addBody(buildWheelArchLip(side, isFront = false, outwardOffset = 0.052f), p)
            addTrim(buildWheelArchReturn(side, isFront = true), wheelWellDark)
            addTrim(buildWheelArchReturn(side, isFront = false), wheelWellDark)

            // Signature 3 slanted 1969 Camaro rear quarter louvers / gills ahead of rear wheel arch
            for (g in 0 until 3) {
                val gz = -0.76f - g * 0.062f
                val gx = side * 0.968f
                addTrim(MeshBuilder.createBox(0.032f, 0.19f, 0.024f), grilleDark, tx = gx, ty = 0.49f, tz = gz, rx = 0.24f)
                addChrome(MeshBuilder.createBox(0.028f, 0.19f, 0.014f), brightTrim, tx = gx + side * 0.008f, ty = 0.49f, tz = gz + 0.018f, rx = 0.24f)
            }

            // Lower rocker molding & Restomod side skirts
            addChrome(MeshBuilder.createBox(0.035f, 0.038f, 1.84f), brightTrim, tx = side * 0.905f, ty = 0.235f, tz = 0.04f)
            if (isRestomod) {
                addTrim(MeshBuilder.createBox(0.11f, 0.045f, 1.86f), darkTrim, tx = side * 0.92f, ty = 0.205f, tz = 0.04f)
            }

            // Crisp door shut-lines & chrome push-button door handle
            addTrim(MeshBuilder.createBox(0.018f, 0.56f, 0.014f), darkTrim, tx = side * 0.942f, ty = 0.52f, tz = 0.72f)
            addTrim(MeshBuilder.createBox(0.018f, 0.58f, 0.014f), darkTrim, tx = side * 0.955f, ty = 0.54f, tz = -0.46f, rx = -0.06f)
            addChrome(MeshBuilder.createBox(0.035f, 0.028f, 0.145f), brightTrim, tx = side * 0.955f, ty = 0.735f, tz = -0.28f)

            // Front amber & rear red side marker lights on fender corners
            addAmber(MeshBuilder.createBox(0.025f, 0.042f, 0.12f), amber, tx = side * 0.935f, ty = 0.43f, tz = 1.98f)
            addTail(MeshBuilder.createBox(0.025f, 0.042f, 0.12f), redTail, tx = side * 0.932f, ty = 0.44f, tz = -1.98f)
        }

        // 4. Rear Trunk Decklid + D80 Ducktail Spoiler + Tail Panel + Triple 1969 Taillights
        addBody(buildTrunkDeckGrid(), p)
        // D80 Rear Ducktail Spoiler
        val spoilerCol = if (isRestomod) darkTrim else p
        addBody(buildRearDucktailSpoiler(), spoilerCol)

        // Recessed Rear Tail Panel + Chrome/Trim Border
        addBody(buildRearTailSurround(), p)
        addTrim(MeshBuilder.createBox(1.74f, 0.25f, 0.04f), grilleDark, ty = 0.625f, tz = -2.225f)
        // Perimeter tail bezel
        addChrome(MeshBuilder.createBox(1.76f, 0.022f, 0.045f), brightTrim, ty = 0.752f, tz = -2.23f)
        addChrome(MeshBuilder.createBox(1.76f, 0.022f, 0.045f), brightTrim, ty = 0.498f, tz = -2.23f)
        for (side in floatArrayOf(-1f, 1f)) {
            addChrome(MeshBuilder.createBox(0.024f, 0.26f, 0.045f), brightTrim, tx = side * 0.875f, ty = 0.625f, tz = -2.23f)
            // Iconic 1969 Camaro triple-element horizontal taillights per side
            for (pod in 0 until 3) {
                val px = side * (0.41f + pod * 0.165f)
                addChrome(MeshBuilder.createBox(0.152f, 0.145f, 0.042f), brightTrim, tx = px, ty = 0.625f, tz = -2.232f)
                addTail(MeshBuilder.createBox(0.125f, 0.115f, 0.045f), redTail, tx = px, ty = 0.625f, tz = -2.240f)
            }
        }
        // Center tail emblem + twin reverse lamp accents
        addChrome(MeshBuilder.createBox(0.12f, 0.055f, 0.04f), brightTrim, ty = 0.625f, tz = -2.238f)

        // Wraparound Rear Bumper + Rear License Plate + Dual Chrome Exhausts
        addChrome(MeshBuilder.createBox(1.86f, 0.115f, 0.11f), bumperCol, ty = 0.41f, tz = -2.285f)
        for (side in floatArrayOf(-1f, 1f)) {
            addChrome(MeshBuilder.createBox(0.09f, 0.11f, 0.24f), bumperCol, tx = side * 0.91f, ty = 0.41f, tz = -2.20f)
            addChrome(MeshBuilder.createBox(0.055f, 0.16f, 0.05f), bumperCol, tx = side * 0.36f, ty = 0.42f, tz = -2.33f)
        }
        // Rear plate & lower valance
        addTrim(MeshBuilder.createBox(0.36f, 0.16f, 0.04f), 0xFF0F172A.toInt(), ty = 0.34f, tz = -2.24f)
        addChrome(MeshBuilder.createBox(0.38f, 0.18f, 0.025f), brightTrim, ty = 0.34f, tz = -2.235f)
        if (isRestomod) {
            // Restomod rear diffuser + rectangular exhaust finishers
            addTrim(MeshBuilder.createBox(1.38f, 0.11f, 0.16f), darkTrim, ty = 0.24f, tz = -2.23f)
            for (fx in floatArrayOf(-0.48f, -0.18f, 0.18f, 0.48f)) {
                addTrim(MeshBuilder.createBox(0.03f, 0.10f, 0.18f), darkTrim, tx = fx, ty = 0.22f, tz = -2.24f)
            }
            for (side in floatArrayOf(-1f, 1f)) {
                addChrome(MeshBuilder.createBox(0.18f, 0.075f, 0.18f), chrome, tx = side * 0.62f, ty = 0.24f, tz = -2.27f)
            }
        } else {
            // Classic Camaro dual/quad chrome exhaust tips
            for (ex in floatArrayOf(-0.56f, -0.44f, 0.44f, 0.56f)) {
                addChrome(
                    MeshBuilder.createCylinder(0.046f, 0.046f, 0.24f, 10),
                    chrome,
                    tx = ex, ty = 0.245f, tz = -2.26f, rx = PI.toFloat() * 0.5f
                )
            }
        }

        // 5. Symmetrical CabinBuilder Greenhouse + Fastback C-Pillar Sail Panels + Door Shoulder Bridges
        CabinBuilder.assembleCabin(
            CabinSpec(
                zFrontBot = 0.64f, yFrontBot = 0.862f, wFrontBot = 0.910f,
                zFrontTop = 0.22f, yFrontTop = 1.255f, wFrontTop = 0.695f,
                zRearBot = -1.42f, yRearBot = 0.875f, wRearBot = 0.915f,
                zRearTop = -0.82f, yRearTop = 1.258f, wRearTop = 0.695f,
                midRoofZ = -0.25f, midRoofY = 1.278f, midRoofW = 0.708f,
                midBeltZ = -0.35f, midBeltY = 0.840f, midBeltW = 0.915f,
                roofCrownY = 0.022f,
                windshieldCrownZ = 0.036f,
                rearGlassCrownZ = 0.026f,
                aPillarWidthZ = 0.052f,
                bPillarZ = -0.24f,
                bPillarWidthZ = 0.022f,
                bPillarIsChrome = true,
                cPillarBotWidthZ = 0.165f,
                cPillarTopWidthZ = 0.125f,
                roofColor = p,
                pillarColor = p,
                chromeColor = brightTrim,
                trimColor = darkTrim,
                useChromeBeltTrim = true
            ),
            collector
        )

        // Twin chrome wipers tucked cleanly above cowl
        for (wx in floatArrayOf(-0.26f, 0.22f)) {
            addChrome(MeshBuilder.createBox(0.36f, 0.016f, 0.022f), brightTrim, tx = wx, ty = 0.892f, tz = 0.62f, rz = 0.10f)
        }

        // Left & Right Door/Haunch Shoulder Decks + Fastback C-Pillar Sail Panels + Side Mirrors
        for (side in floatArrayOf(-1f, 1f)) {
            addBody(buildDoorShoulderStrip(side), p)
            addBody(buildFastbackSailPanel(side), p)

            // Classic Camaro side mirror on angled stalk
            addChrome(MeshBuilder.createBox(0.032f, 0.095f, 0.045f), brightTrim, tx = side * 0.945f, ty = 0.875f, tz = 0.46f, rz = -side * 0.32f)
            addChrome(MeshBuilder.createTaperedBox(0.145f, 0.088f, 0.11f, 0.82f, 0.82f), brightTrim, tx = side * 0.99f, ty = 0.925f, tz = 0.45f)
        }

        // 6. Front Fascia: V-Recessed Grille, SS Round Headlights or RS Slotted Doors, V-Bumper, Fog Lamps & Chin Spoiler
        buildFrontFascia(
            skin = skin,
            p = p,
            s = s,
            brightTrim = brightTrim,
            bumperCol = bumperCol,
            grilleDark = grilleDark,
            darkTrim = darkTrim,
            isRestomod = isRestomod,
            isRsHideaway = isRsHideaway,
            c = collector
        )

        // 7. 6-71 Chrome Supercharger Blower & 3-Barrel Injector Scoop (RAT_BLOWER & SS_GOLD_BLOWER)
        if (hasBlower) {
            buildSuperchargerBlower(
                chromeCol = chrome,
                darkTrim = darkTrim,
                redButterfly = redButterfly,
                c = collector
            )
        }

        // 8. Conformal 3D Twin Rally Stripes (Hood, Trunk & Ducktail Spoiler) OR Hockey-Stick Side Stripe
        if (hasRallyStripes) {
            val stripeCol = if (isRat) 0xFF1F242D.toInt() else s
            addBody(buildConformalHoodStripes(extendOverNose = skin == Camaro69Skin.SS_GOLD_BLOWER), stripeCol)
            addBody(buildConformalTrunkAndSpoilerStripes(), stripeCol)
            // Twin chrome hood pins on SS / Rat variants
            for (side in floatArrayOf(-1f, 1f)) {
                addChrome(MeshBuilder.createCylinder(0.026f, 0.026f, 0.016f, 10), brightTrim, tx = side * 0.56f, ty = hoodSurfaceY(2.04f, 0.56f) + 0.010f, tz = 2.04f)
            }
        }
        if (hasHockeyStripe) {
            for (side in floatArrayOf(-1f, 1f)) {
                addBody(buildHockeySideStripe(side), s)
            }
        }

        val wStyle = when {
            isRat -> WheelStyle.RAT_LUG
            isRestomod -> WheelStyle.MUSCLE_5SPOKE_BRONZE
            else -> WheelStyle.MUSCLE_5SPOKE
        }

        return CarBlueprint(
            style = CarBodyStyle.CAMARORAT,
            wheelStyle = wStyle,
            wheelRadius = WHEEL_RADIUS,
            wheelWidth = FRONT_WHEEL_WIDTH,
            wheelTrackX = WHEEL_TRACK_X,
            frontAxleZ = FRONT_AXLE_Z,
            rearAxleZ = REAR_AXLE_Z,
            roofY = 1.285f,
            hoodY = 0.875f,
            lengthZ = 4.60f,
            rearWheelWidth = REAR_WHEEL_WIDTH
        )
    }

    // ==================== PARAMETRIC CAMARO '69 SHAPE FUNCTIONS ====================

    private fun noseZ(xAbs: Float): Float {
        val t = (xAbs / 0.96f).coerceIn(0f, 1.05f)
        return 2.31f - 0.11f * t.pow(1.25f)
    }

    private fun hoodSurfaceY(z: Float, xAbs: Float): Float {
        val nz = noseZ(xAbs)
        val u = ((z - 0.62f) / (nz - 0.62f)).coerceIn(0f, 1f)
        var y = 0.875f - 0.105f * u - 0.028f * u.pow(3.2f)
        // Cowl induction center power bulge
        if (xAbs < 0.36f) {
            val cowlHeight = 0.056f * (1f - u.pow(1.45f)) * (0.25f + 0.75f * (1f - u * 0.6f))
            val tX = if (xAbs <= 0.23f) 1f else {
                val edge = ((xAbs - 0.23f) / 0.13f).coerceIn(0f, 1f)
                0.5f + 0.5f * cos(edge * PI.toFloat())
            }
            y += cowlHeight * tX
        }
        // Outer fender shoulder crest
        if (xAbs > 0.66f) {
            val fT = ((xAbs - 0.66f) / 0.28f).coerceIn(0f, 1f)
            val ridge = sin(fT * PI.toFloat()) * 0.022f * (0.6f + 0.4f * (1f - u))
            y += ridge
        }
        return y
    }

    private fun beltHeightAtZ(z: Float): Float {
        return when {
            z >= 0.62f -> {
                val t = ((z - 0.62f) / (2.20f - 0.62f)).coerceIn(0f, 1f)
                0.862f - 0.102f * t - 0.015f * t.pow(3f)
            }
            z >= -0.25f -> {
                // Subtle door waist dip
                val t = ((0.62f - z) / 0.87f).coerceIn(0f, 1f)
                0.862f - 0.045f * sin(t * PI.toFloat())
            }
            z >= -1.15f -> {
                // Iconic 1969 Camaro Coke-bottle rear quarter hip kick-up!
                val t = ((-0.25f - z) / 0.90f).coerceIn(0f, 1f)
                val s = 0.5f - 0.5f * cos(t * PI.toFloat())
                0.862f + 0.036f * s
            }
            else -> {
                // Rear quarter taper toward deck tail
                val t = ((-1.15f - z) / 1.09f).coerceIn(0f, 1f)
                0.898f - 0.083f * t
            }
        }
    }

    private fun halfWidthBeltAtZ(z: Float): Float {
        return when {
            z >= 1.42f -> {
                val t = ((z - 1.42f) / (2.20f - 1.42f)).coerceIn(0f, 1f)
                0.955f - 0.035f * t.pow(1.4f)
            }
            z >= 0.10f -> {
                val t = ((1.42f - z) / 1.32f).coerceIn(0f, 1f)
                0.955f - 0.030f * sin(t * PI.toFloat() * 0.65f)
            }
            z >= -1.25f -> {
                // Coke-bottle rear haunch flare
                val t = ((0.10f - z) / 1.35f).coerceIn(0f, 1f)
                val s = 0.5f - 0.5f * cos(t * PI.toFloat())
                0.928f + 0.072f * s
            }
            else -> {
                val t = ((-1.25f - z) / 0.99f).coerceIn(0f, 1f)
                1.000f - 0.072f * t
            }
        }
    }

    // ==================== SCULPTED BODY BUILDERS ====================

    private fun buildHoodAndNoseGrid(): MeshData {
        val xsNorm = floatArrayOf(-1f, -0.90f, -0.74f, -0.50f, -0.37f, -0.24f, 0f, 0.24f, 0.37f, 0.50f, 0.74f, 0.90f, 1f)
        val zSteps = 10
        val grid = ArrayList<List<FloatArray>>()

        // Row 0..zSteps: Cowl to Nose edge (matching exact fender beltwidth at every Z so zero hood gaps!)
        for (zi in 0..zSteps) {
            val u = zi.toFloat() / zSteps
            val row = ArrayList<FloatArray>(xsNorm.size)
            for (xn in xsNorm) {
                val xAbsEst = abs(xn) * 0.93f
                val nz = noseZ(xAbsEst)
                val z = 0.62f + (nz - 0.62f) * u
                val hw = halfWidthBeltAtZ(z) - 0.004f
                val x = xn * hw
                val xAbs = abs(x)
                val baseY = hoodSurfaceY(z, xAbs)
                val y = if (abs(xn) >= 0.98f) beltHeightAtZ(z) + 0.002f else baseY
                row.add(floatArrayOf(x, y, z))
            }
            grid.add(row)
        }
        // Row zSteps+1: Turned-down front nose header brow (overhangs grille!)
        val browRow = ArrayList<FloatArray>(xsNorm.size)
        for (xn in xsNorm) {
            val hw = halfWidthBeltAtZ(2.20f) - 0.004f
            val x = xn * hw
            val xAbs = abs(x)
            val nz = noseZ(xAbs) + 0.014f
            val y = hoodSurfaceY(nz, xAbs) - 0.052f
            browRow.add(floatArrayOf(x, y, nz))
        }
        grid.add(browRow)

        return buildSmoothGrid(grid, outX = 0f, outY = 0.9f, outZ = 0.35f, creaseRow = zSteps)
    }

    private fun buildSideBodyMesh(side: Float): MeshData {
        // Ordered Z stations from front nose corner (+2.20) to rear tail (-2.24)
        // with exact flat-topped 1969 wheel arch cutouts around +1.42 and -1.34!
        data class SideStation(val z: Float, val botY: Float)

        val stations = listOf(
            // Region 1: Front fender ahead of front wheel
            SideStation(2.20f, 0.24f),
            SideStation(2.02f, 0.24f),
            SideStation(1.85f, 0.24f),
            // Region 2: Flat-topped 1969 Front Wheel Arch
            SideStation(1.74f, 0.56f),
            SideStation(1.66f, 0.675f),
            SideStation(1.42f, 0.692f),
            SideStation(1.18f, 0.675f),
            SideStation(1.10f, 0.56f),
            SideStation(0.99f, 0.23f),
            // Region 3: Door & Coke-bottle hip transition
            SideStation(0.68f, 0.215f),
            SideStation(0.32f, 0.215f),
            SideStation(-0.04f, 0.215f),
            SideStation(-0.38f, 0.215f),
            SideStation(-0.68f, 0.220f),
            SideStation(-0.90f, 0.230f),
            // Region 4: Flat-topped 1969 Rear Wheel Arch
            SideStation(-1.02f, 0.58f),
            SideStation(-1.11f, 0.695f),
            SideStation(-1.34f, 0.712f),
            SideStation(-1.57f, 0.695f),
            SideStation(-1.66f, 0.58f),
            SideStation(-1.78f, 0.250f),
            // Region 5: Rear quarter tail
            SideStation(-2.02f, 0.260f),
            SideStation(-2.24f, 0.270f)
        )

        // Build 4 vertical rows per station: bottom, mid-lower, sharp character crease, top shoulder
        val grid = ArrayList<MutableList<FloatArray>>(4)
        for (r in 0 until 4) grid.add(ArrayList(stations.size))

        for (st in stations) {
            val z = st.z
            val beltY = beltHeightAtZ(z)
            val hwBelt = halfWidthBeltAtZ(z)
            val hwCrease = hwBelt + 0.045f
            val hwLower = hwBelt - 0.032f

            val rawCreaseY = beltY - 0.165f
            val creaseY = max(st.botY + 0.038f, rawCreaseY)
            val midY = st.botY + (creaseY - st.botY) * 0.52f
            val hwMid = (hwLower + hwCrease) * 0.5f

            val pts = arrayOf(
                floatArrayOf(side * hwLower, st.botY, z),
                floatArrayOf(side * hwMid, midY, z),
                floatArrayOf(side * hwCrease, creaseY, z),
                floatArrayOf(side * hwBelt, beltY, z)
            )
            for (r in 0 until 4) {
                grid[r].add(pts[r])
            }
        }

        // Split smoothing at row 2 (sharp 1969 horizontal character crease!)
        return buildSmoothGrid(grid, outX = side, outY = 0f, outZ = 0f, creaseRow = 2)
    }

    private fun archContour(isFront: Boolean): List<Pair<Float, Float>> {
        return if (isFront) {
            listOf(
                1.85f to 0.24f,
                1.74f to 0.56f,
                1.66f to 0.675f,
                1.42f to 0.692f,
                1.18f to 0.675f,
                1.10f to 0.56f,
                0.99f to 0.23f
            )
        } else {
            listOf(
                -0.90f to 0.230f,
                -1.02f to 0.58f,
                -1.11f to 0.695f,
                -1.34f to 0.712f,
                -1.57f to 0.695f,
                -1.66f to 0.58f,
                -1.78f to 0.250f
            )
        }
    }

    private fun buildWheelArchLip(side: Float, isFront: Boolean, outwardOffset: Float): MeshData {
        val pts = archContour(isFront)
        val centerZ = if (isFront) FRONT_AXLE_Z else REAR_AXLE_Z
        val grid = listOf(ArrayList<FloatArray>(), ArrayList<FloatArray>(), ArrayList<FloatArray>())

        for ((z, y) in pts) {
            val hw = halfWidthBeltAtZ(z) + 0.022f
            val dz = z - centerZ
            val dy = y - 0.35f
            val len = hypot(dz, dy).coerceAtLeast(0.01f)
            val oz = z + (dz / len) * 0.048f
            val oy = (y + (dy / len) * 0.048f).coerceAtLeast(0.22f)

            grid[0].add(floatArrayOf(side * hw, y, z))
            grid[1].add(floatArrayOf(side * (hw + outwardOffset), (y + oy) * 0.5f, (z + oz) * 0.5f))
            grid[2].add(floatArrayOf(side * (hw + 0.005f), oy, oz))
        }
        return buildSmoothGrid(grid, outX = side, outY = 0.1f, outZ = 0f)
    }

    private fun buildWheelArchReturn(side: Float, isFront: Boolean): MeshData {
        val pts = archContour(isFront)
        val grid = listOf(ArrayList<FloatArray>(), ArrayList<FloatArray>())
        for ((z, y) in pts) {
            val hw = halfWidthBeltAtZ(z) + 0.015f
            grid[0].add(floatArrayOf(side * (hw - 0.22f), y, z))
            grid[1].add(floatArrayOf(side * hw, y, z))
        }
        return buildSmoothGrid(grid, outX = 0f, outY = -1f, outZ = 0f)
    }

    private fun trunkSurfaceY(z: Float, xAbs: Float): Float {
        val t = ((-1.36f - z) / (-1.36f - (-2.23f))).coerceIn(0f, 1f)
        val hw = halfWidthBeltAtZ(z).coerceAtLeast(0.1f)
        val xn = (xAbs / hw).coerceIn(0f, 1f)
        val yBase = 0.875f - 0.060f * t
        val crown = (1f - xn * xn) * 0.016f
        return yBase + crown
    }

    private fun buildTrunkDeckGrid(): MeshData {
        val zs = floatArrayOf(-1.36f, -1.62f, -1.92f, -2.23f)
        val xsNorm = floatArrayOf(-1f, -0.68f, -0.34f, 0f, 0.34f, 0.68f, 1f)
        val grid = ArrayList<List<FloatArray>>(zs.size)
        for (z in zs) {
            val hw = halfWidthBeltAtZ(z)
            val row = ArrayList<FloatArray>(xsNorm.size)
            for (xn in xsNorm) {
                val x = xn * hw
                row.add(floatArrayOf(x, trunkSurfaceY(z, abs(x)), z))
            }
            grid.add(row)
        }
        return buildSmoothGrid(grid, outX = 0f, outY = 1f, outZ = 0f)
    }

    private fun buildRearDucktailSpoiler(): MeshData {
        // D80 rear ducktail spoiler sweeping cleanly up at rear trunk edge
        val profile = listOf(
            -2.02f to 0.822f,
            -2.25f to 0.948f,
            -2.29f to 0.935f,
            -2.23f to 0.802f
        )
        return MeshBuilder.createExtrudedProfile(profile, width = 1.82f, bevel = 0.01f, topTaperX = 0.05f)
    }

    private fun buildRearTailSurround(): MeshData {
        // Painted outer rear bumper/valance wrap & upper deck lip
        val parts = listOf(
            MeshBuilder.transformMesh(MeshBuilder.createBox(1.86f, 0.075f, 0.08f), ty = 0.785f, tz = -2.22f),
            MeshBuilder.transformMesh(MeshBuilder.createBox(1.84f, 0.22f, 0.08f), ty = 0.34f, tz = -2.21f),
            MeshBuilder.transformMesh(MeshBuilder.createBox(0.11f, 0.26f, 0.08f), tx = -0.885f, ty = 0.625f, tz = -2.22f),
            MeshBuilder.transformMesh(MeshBuilder.createBox(0.11f, 0.26f, 0.08f), tx = 0.885f, ty = 0.625f, tz = -2.22f)
        )
        return MeshBuilder.merge(parts)
    }

    private fun buildDoorShoulderStrip(side: Float): MeshData {
        val zs = floatArrayOf(0.64f, 0.20f, -0.25f, -0.75f, -1.15f, -1.42f)
        val grid = listOf(ArrayList<FloatArray>(), ArrayList<FloatArray>())
        for (z in zs) {
            val beltY = beltHeightAtZ(z)
            val hw = halfWidthBeltAtZ(z)
            grid[0].add(floatArrayOf(side * (hw - 0.11f), beltY + 0.002f, z))
            grid[1].add(floatArrayOf(side * hw, beltY, z))
        }
        return buildSmoothGrid(grid, outX = side * 0.15f, outY = 1f, outZ = 0f)
    }

    private fun buildFrontGrilleBacking(): MeshData {
        val xs = floatArrayOf(-0.91f, -0.60f, -0.30f, 0f, 0.30f, 0.60f, 0.91f)
        val ys = floatArrayOf(0.26f, 0.50f, 0.72f)
        val grid = ys.map { y ->
            xs.map { x ->
                floatArrayOf(x, y, noseZ(abs(x)) - 0.07f)
            }
        }
        return buildSmoothGrid(grid, outX = 0f, outY = 0f, outZ = 1f)
    }

    private fun buildFastbackSailPanel(side: Float): MeshData {
        // Thick sweeping 1969 Camaro C-pillar sail panel framing recessed rear glass & CabinBuilder C-pillar
        val grid = listOf(
            listOf(
                floatArrayOf(side * 0.695f, 1.248f, -0.78f),
                floatArrayOf(side * 0.765f, 1.06f, -1.10f),
                floatArrayOf(side * 0.895f, 0.875f, -1.42f)
            ),
            listOf(
                floatArrayOf(side * 0.725f, 1.240f, -0.82f),
                floatArrayOf(side * 0.835f, 1.06f, -1.14f),
                floatArrayOf(side * 0.945f, 0.880f, -1.46f)
            ),
            listOf(
                floatArrayOf(side * 0.78f, 0.855f, -0.82f),
                floatArrayOf(side * 0.88f, 0.880f, -1.14f),
                floatArrayOf(side * 0.965f, 0.865f, -1.46f)
            )
        )
        return buildSmoothGrid(grid, outX = side * 0.6f, outY = 0.7f, outZ = -0.3f, creaseRow = 1)
    }

    private fun buildFrontFascia(
        skin: Camaro69Skin,
        p: Int,
        s: Int,
        brightTrim: Int,
        bumperCol: Int,
        grilleDark: Int,
        darkTrim: Int,
        isRestomod: Boolean,
        isRsHideaway: Boolean,
        c: CarMeshCollector
    ) {
        // Solid backing behind full V-nose fascia so zero holes show from any angle
        c.addBody(buildFrontGrilleBacking(), p)

        // Painted outer grille cheek panels on far left/right corners (positive yaw on +side sweeps back!)
        for (side in floatArrayOf(-1f, 1f)) {
            c.addBody(MeshBuilder.createBox(0.12f, 0.30f, 0.14f), p, tx = side * 0.875f, ty = 0.59f, tz = 2.16f, ry = side * 0.12f)
        }

        // V-angled recessed black grille cavity (positive yaw on +side creates authentic forward V-point!)
        for (side in floatArrayOf(-1f, 1f)) {
            val yaw = side * 0.112f
            val sinY = sin(yaw)
            val cosY = cos(yaw)
            val gx = side * 0.43f
            val gz = 2.21f
            // Backing grille plate
            c.addTrim(MeshBuilder.createBox(0.86f, 0.24f, 0.04f), grilleDark, tx = gx, ty = 0.585f, tz = gz - 0.02f, ry = yaw)
            // 5 horizontal slats across full width
            for (slat in -2..2) {
                c.addTrim(MeshBuilder.createBox(0.86f, 0.014f, 0.05f), 0xFF28303E.toInt(), tx = gx, ty = 0.585f + slat * 0.044f, tz = gz, ry = yaw)
            }
            // Bright chrome perimeter surround molding (top & bottom V-bars + outer vertical frame)
            c.addChrome(MeshBuilder.createBox(0.87f, 0.020f, 0.055f), brightTrim, tx = gx + sinY * 0.015f, ty = 0.708f, tz = gz + cosY * 0.015f, ry = yaw)
            c.addChrome(MeshBuilder.createBox(0.87f, 0.020f, 0.055f), brightTrim, tx = gx + sinY * 0.015f, ty = 0.472f, tz = gz + cosY * 0.015f, ry = yaw)
            c.addChrome(MeshBuilder.createBox(0.022f, 0.25f, 0.055f), brightTrim, tx = side * 0.855f, ty = 0.59f, tz = 2.165f, ry = yaw)

            // Headlights: RS Slotted Hideaway Doors vs SS Exposed Round Headlamps
            val hx = side * 0.645f
            val hz = noseZ(0.645f) - 0.055f
            if (isRsHideaway) {
                val doorCol = if (isRestomod) darkTrim else 0xFF1E242E.toInt()
                c.addTrim(MeshBuilder.createBox(0.32f, 0.19f, 0.045f), doorCol, tx = hx, ty = 0.585f, tz = hz, ry = yaw)
                // Subtle dual glowing slots recessed BEHIND the 3 chrome bars so they never clip/glitch!
                for (slotY in floatArrayOf(0.558f, 0.612f)) {
                    c.addHead(
                        MeshBuilder.createBox(0.24f, 0.022f, 0.025f),
                        0xFFE0F2FE.toInt(),
                        tx = hx + sinY * 0.016f, ty = slotY, tz = hz + cosY * 0.016f, ry = yaw
                    )
                }
                // 3 horizontal RS chrome bars sit cleanly IN FRONT of the door & glow slots
                for (bar in -1..1) {
                    c.addChrome(
                        MeshBuilder.createBox(0.31f, 0.018f, 0.036f),
                        brightTrim,
                        tx = hx + sinY * 0.026f, ty = 0.585f + bar * 0.054f, tz = hz + cosY * 0.026f, ry = yaw
                    )
                }
            } else {
                // Iconic 1969 SS Exposed Round Headlights with thick chrome bezel rings
                c.addChrome(
                    MeshBuilder.createCylinder(0.132f, 0.132f, 0.075f, 16),
                    brightTrim,
                    tx = hx + sinY * 0.010f, ty = 0.585f, tz = hz + cosY * 0.010f,
                    rx = PI.toFloat() * 0.5f, ry = yaw
                )
                c.addHead(
                    MeshBuilder.createCylinder(0.106f, 0.106f, 0.042f, 16),
                    0xFFFFF8DC.toInt(),
                    tx = hx + sinY * 0.034f, ty = 0.585f, tz = hz + cosY * 0.034f,
                    rx = PI.toFloat() * 0.5f, ry = yaw
                )
            }
        }

        // Center "SS" Grille Badge (or subtle RS center bar)
        if (!isRestomod) {
            c.addChrome(MeshBuilder.createBox(0.145f, 0.068f, 0.04f), brightTrim, ty = 0.585f, tz = 2.272f)
            c.addTrim(MeshBuilder.createBox(0.115f, 0.042f, 0.045f), 0xFFDC2626.toInt(), ty = 0.585f, tz = 2.276f)
        }

        // V-Pointed Wraparound Front Bumper (positive yaw on +side creates center V-point!)
        for (side in floatArrayOf(-1f, 1f)) {
            val yaw = side * 0.112f
            c.addChrome(MeshBuilder.createBox(0.95f, 0.098f, 0.10f), bumperCol, tx = side * 0.47f, ty = 0.435f, tz = 2.285f, ry = yaw)
            // Wraparound fender corner wing
            c.addChrome(MeshBuilder.createBox(0.085f, 0.095f, 0.22f), bumperCol, tx = side * 0.92f, ty = 0.435f, tz = 2.13f)
        }

        // Painted Lower Front Valance Panel
        for (side in floatArrayOf(-1f, 1f)) {
            val yaw = side * 0.112f
            c.addBody(MeshBuilder.createBox(0.90f, 0.19f, 0.10f), p, tx = side * 0.445f, ty = 0.315f, tz = 2.205f, rx = -0.14f, ry = yaw)
        }
        // Continuation of rally stripes onto valance on Gold Blower
        if (skin == Camaro69Skin.SS_GOLD_BLOWER) {
            for (side in floatArrayOf(-1f, 1f)) {
                c.addBody(MeshBuilder.createBox(0.24f, 0.18f, 0.11f), s, tx = side * 0.27f, ty = 0.315f, tz = 2.225f, rx = -0.14f, ry = side * 0.112f)
            }
        }

        // Twin Round Fog / Driving Lamps + Amber Valance Turn Signals + Center Plate
        for (side in floatArrayOf(-1f, 1f)) {
            val yaw = side * 0.112f
            val sinY = sin(yaw)
            val cosY = cos(yaw)
            val fx = side * 0.35f
            val fz = 2.245f
            c.addChrome(
                MeshBuilder.createCylinder(0.068f, 0.068f, 0.055f, 12),
                brightTrim,
                tx = fx, ty = 0.315f, tz = fz, rx = PI.toFloat() * 0.5f, ry = yaw
            )
            c.addHead(
                MeshBuilder.createCylinder(0.050f, 0.050f, 0.035f, 12),
                0xFFFFFBEB.toInt(),
                tx = fx + sinY * 0.020f, ty = 0.315f, tz = fz + cosY * 0.020f, rx = PI.toFloat() * 0.5f, ry = yaw
            )
            c.addAmber(
                MeshBuilder.createBox(0.14f, 0.048f, 0.04f),
                0xFFF59E0B.toInt(),
                tx = side * 0.67f, ty = 0.355f, tz = 2.212f, ry = yaw
            )
        }
        c.addTrim(MeshBuilder.createBox(0.28f, 0.14f, 0.04f), 0xFF0F172A.toInt(), ty = 0.315f, tz = 2.295f)
        c.addChrome(MeshBuilder.createBox(0.30f, 0.155f, 0.025f), brightTrim, ty = 0.315f, tz = 2.287f)

        // Matte-Black D80 Front Chin Spoiler / Splitter
        val chinDepth = if (isRestomod) 0.28f else 0.19f
        val chinZ = if (isRestomod) 2.22f else 2.18f
        val chinY = if (isRestomod) 0.175f else 0.195f
        c.addTrim(MeshBuilder.createTaperedBox(1.74f, 0.075f, chinDepth, 0.94f, 0.90f), darkTrim, ty = chinY, tz = chinZ, rx = 0.22f)
    }

    private fun buildSuperchargerBlower(
        chromeCol: Int,
        darkTrim: Int,
        redButterfly: Int,
        c: CarMeshCollector
    ) {
        // Dark intake manifold recess & base plate on hood
        c.addTrim(MeshBuilder.createBox(0.46f, 0.06f, 0.66f), darkTrim, ty = 0.875f, tz = 1.32f, rx = 0.05f)
        // Finned chrome 6-71 blower housing
        c.addChrome(MeshBuilder.createBox(0.39f, 0.18f, 0.58f), chromeCol, ty = 0.965f, tz = 1.32f)
        for (fin in 0 until 4) {
            c.addChrome(MeshBuilder.createBox(0.43f, 0.018f, 0.56f), chromeCol, ty = 0.905f + fin * 0.040f, tz = 1.32f)
        }
        // Front chrome drive snout + upper/lower Gilmer pulleys + dark drive belt
        c.addChrome(MeshBuilder.createCylinder(0.052f, 0.065f, 0.18f, 10), chromeCol, ty = 0.975f, tz = 1.68f, rx = PI.toFloat() * 0.5f)
        c.addChrome(MeshBuilder.createCylinder(0.072f, 0.072f, 0.045f, 14), chromeCol, ty = 0.975f, tz = 1.77f, rx = PI.toFloat() * 0.5f)
        c.addChrome(MeshBuilder.createCylinder(0.058f, 0.058f, 0.045f, 12), chromeCol, ty = 0.855f, tz = 1.77f, rx = PI.toFloat() * 0.5f)
        c.addTrim(MeshBuilder.createBox(0.088f, 0.15f, 0.036f), darkTrim, ty = 0.915f, tz = 1.77f)

        // 3-barrel chrome bug-catcher injector scoop + 3 red throttle butterflies!
        c.addChrome(MeshBuilder.createTaperedBox(0.37f, 0.125f, 0.42f, 0.90f, 0.84f), chromeCol, ty = 1.115f, tz = 1.34f)
        for (bx in floatArrayOf(-0.105f, 0f, 0.105f)) {
            c.addChrome(MeshBuilder.createCylinder(0.052f, 0.052f, 0.10f, 12), chromeCol, tx = bx, ty = 1.12f, tz = 1.545f, rx = PI.toFloat() * 0.5f)
            c.addTrim(MeshBuilder.createCylinder(0.038f, 0.038f, 0.03f, 10), redButterfly, tx = bx, ty = 1.12f, tz = 1.588f, rx = PI.toFloat() * 0.5f)
        }
    }

    private fun buildConformalHoodStripes(extendOverNose: Boolean): MeshData {
        // Left & right rally stripes + outer pinstripes conforming to hoodSurfaceY(z, x)
        val bands = listOf(
            -0.435f to -0.415f, // left pinstripe
            -0.395f to -0.135f, // left main stripe
            0.135f to 0.395f,   // right main stripe
            0.415f to 0.435f    // right pinstripe
        )
        val parts = ArrayList<MeshData>()
        val zSteps = 9
        for ((x0, x1) in bands) {
            val grid = ArrayList<List<FloatArray>>()
            for (zi in 0..zSteps) {
                val u = zi.toFloat() / zSteps
                val row = ArrayList<FloatArray>(4)
                for (xm in floatArrayOf(x0, x0 + (x1 - x0) * 0.33f, x0 + (x1 - x0) * 0.67f, x1)) {
                    val zEnd = if (extendOverNose) noseZ(abs(xm)) + 0.006f else noseZ(abs(xm)) - 0.06f
                    val z = 0.65f + (zEnd - 0.65f) * u
                    val y = hoodSurfaceY(z, abs(xm)) + 0.008f
                    row.add(floatArrayOf(xm, y, z))
                }
                grid.add(row)
            }
            if (extendOverNose) {
                val browRow = ArrayList<FloatArray>(4)
                for (xm in floatArrayOf(x0, x0 + (x1 - x0) * 0.33f, x0 + (x1 - x0) * 0.67f, x1)) {
                    val nz = noseZ(abs(xm)) + 0.017f
                    val y = hoodSurfaceY(nz, abs(xm)) - 0.048f
                    browRow.add(floatArrayOf(xm, y, nz))
                }
                grid.add(browRow)
            }
            parts.add(buildSmoothGrid(grid, outX = 0f, outY = 0.9f, outZ = 0.3f))
        }
        return MeshBuilder.merge(parts)
    }

    private fun buildConformalTrunkAndSpoilerStripes(): MeshData {
        val bands = listOf(
            -0.435f to -0.415f,
            -0.395f to -0.135f,
            0.135f to 0.395f,
            0.415f to 0.435f
        )
        val parts = ArrayList<MeshData>()
        val deckZs = floatArrayOf(-1.42f, -1.62f, -1.84f, -2.03f)
        for ((x0, x1) in bands) {
            val deckGrid = ArrayList<List<FloatArray>>(deckZs.size)
            for (dz in deckZs) {
                deckGrid.add(
                    listOf(
                        floatArrayOf(x0, trunkSurfaceY(dz, abs(x0)) + 0.008f, dz),
                        floatArrayOf(x1, trunkSurfaceY(dz, abs(x1)) + 0.008f, dz)
                    )
                )
            }
            parts.add(buildSmoothGrid(deckGrid, outX = 0f, outY = 1f, outZ = 0f))

            // D80 ducktail spoiler front face segment
            val spGrid = listOf(
                listOf(
                    floatArrayOf(x0, 0.836f, -2.025f),
                    floatArrayOf(x1, 0.836f, -2.025f)
                ),
                listOf(
                    floatArrayOf(x0, 0.955f, -2.255f),
                    floatArrayOf(x1, 0.955f, -2.255f)
                )
            )
            parts.add(buildSmoothGrid(spGrid, outX = 0f, outY = 0.85f, outZ = 0.5f))
        }
        return MeshBuilder.merge(parts)
    }

    private fun buildHockeySideStripe(side: Float): MeshData {
        val parts = ArrayList<MeshData>()
        // Horizontal hockey-stick spear from front fender down the door shoulder
        val zs = floatArrayOf(1.94f, 1.42f, 0.90f, 0.35f, -0.25f)
        val grid = listOf(ArrayList<FloatArray>(), ArrayList<FloatArray>())
        for (z in zs) {
            val yTop = beltHeightAtZ(z) - 0.045f
            val yBot = yTop - 0.068f
            val hw = halfWidthBeltAtZ(z) + 0.022f
            grid[0].add(floatArrayOf(side * hw, yBot, z))
            grid[1].add(floatArrayOf(side * (hw - 0.004f), yTop, z))
        }
        parts.add(buildSmoothGrid(grid, outX = side, outY = 0.1f, outZ = 0f))
        // Vertical hockey drop right behind the front wheel arch
        val drop = MeshBuilder.transformMesh(
            MeshBuilder.createBox(0.024f, 0.42f, 0.11f),
            tx = side * 0.968f, ty = 0.49f, tz = 0.86f
        )
        parts.add(drop)
        return MeshBuilder.merge(parts)
    }

    // ==================== ORIENTED SMOOTH GRID BUILDER ====================

    private fun buildSmoothGrid(
        grid: List<List<FloatArray>>,
        outX: Float,
        outY: Float,
        outZ: Float,
        creaseRow: Int = -1
    ): MeshData {
        val rows = grid.size
        val cols = grid[0].size
        if (rows < 2 || cols < 2) return MeshData(FloatArray(0), IntArray(0))

        // Determine consistent winding from center quad against outward hint
        val cr = (rows - 1) / 2
        val cc = (cols - 1) / 2
        val pA = grid[cr][cc]
        val pB = grid[cr + 1][cc]
        val pC = grid[cr + 1][cc + 1]
        val ux = pB[0] - pA[0]; val uy = pB[1] - pA[1]; val uz = pB[2] - pA[2]
        val vx = pC[0] - pA[0]; val vy = pC[1] - pA[1]; val vz = pC[2] - pA[2]
        val nx = uy * vz - uz * vy
        val ny = uz * vx - ux * vz
        val nz = ux * vy - uy * vx
        val flipWinding = (nx * outX + ny * outY + nz * outZ) < 0f

        // Duplicate vertices at creaseRow so upper/lower surfaces keep sharp automotive creases
        val rowBands = if (creaseRow in 1 until rows - 1) {
            listOf(0..creaseRow, creaseRow until rows)
        } else {
            listOf(0 until rows)
        }

        val bandMeshes = ArrayList<MeshData>(rowBands.size)
        for (band in rowBands) {
            val bRows = band.last - band.first + 1
            val vCount = bRows * cols
            val positions = FloatArray(vCount * 3)
            val uvs = FloatArray(vCount * 2)
            val normals = FloatArray(vCount * 3)
            val indices = ArrayList<Int>((bRows - 1) * (cols - 1) * 6)

            for (ri in 0 until bRows) {
                val srcR = band.first + ri
                val vTex = ri.toFloat() / max(1, bRows - 1)
                for (c in 0 until cols) {
                    val pt = grid[srcR][c]
                    val idx = ri * cols + c
                    positions[idx * 3] = pt[0]
                    positions[idx * 3 + 1] = pt[1]
                    positions[idx * 3 + 2] = pt[2]
                    uvs[idx * 2] = c.toFloat() / max(1, cols - 1)
                    uvs[idx * 2 + 1] = vTex
                }
            }

            for (ri in 0 until bRows - 1) {
                for (c in 0 until cols - 1) {
                    val a = ri * cols + c
                    val b = (ri + 1) * cols + c
                    val cIdx = (ri + 1) * cols + (c + 1)
                    val d = ri * cols + (c + 1)
                    if (!flipWinding) {
                        indices.add(a); indices.add(b); indices.add(cIdx)
                        indices.add(a); indices.add(cIdx); indices.add(d)
                    } else {
                        indices.add(a); indices.add(cIdx); indices.add(b)
                        indices.add(a); indices.add(d); indices.add(cIdx)
                    }
                }
            }

            for (k in indices.indices step 3) {
                val ia = indices[k]; val ib = indices[k + 1]; val ic = indices[k + 2]
                val ax = positions[ia * 3]; val ay = positions[ia * 3 + 1]; val az = positions[ia * 3 + 2]
                val qx = positions[ib * 3] - ax; val qy = positions[ib * 3 + 1] - ay; val qz = positions[ib * 3 + 2] - az
                val rx = positions[ic * 3] - ax; val ry = positions[ic * 3 + 1] - ay; val rz = positions[ic * 3 + 2] - az
                val fnx = qy * rz - qz * ry
                val fny = qz * rx - qx * rz
                val fnz = qx * ry - qy * rx
                for (vi in intArrayOf(ia, ib, ic)) {
                    normals[vi * 3] += fnx
                    normals[vi * 3 + 1] += fny
                    normals[vi * 3 + 2] += fnz
                }
            }

            val outVerts = FloatArray(vCount * 8)
            for (i in 0 until vCount) {
                val cnx = normals[i * 3]; val cny = normals[i * 3 + 1]; val cnz = normals[i * 3 + 2]
                val len = sqrt(cnx * cnx + cny * cny + cnz * cnz).coerceAtLeast(1e-5f)
                val o = i * 8
                outVerts[o] = positions[i * 3]
                outVerts[o + 1] = positions[i * 3 + 1]
                outVerts[o + 2] = positions[i * 3 + 2]
                outVerts[o + 3] = cnx / len
                outVerts[o + 4] = cny / len
                outVerts[o + 5] = cnz / len
                outVerts[o + 6] = uvs[i * 2]
                outVerts[o + 7] = uvs[i * 2 + 1]
            }
            bandMeshes.add(MeshData(outVerts, indices.toIntArray()))
        }
        return MeshBuilder.merge(bandMeshes)
    }
}
