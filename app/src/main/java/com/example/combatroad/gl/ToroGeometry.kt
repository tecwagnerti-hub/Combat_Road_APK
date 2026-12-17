package com.example.combatroad.gl

import com.example.combatroad.game.Catalog
import com.example.combatroad.model.CarBodyStyle
import com.example.combatroad.model.CarSpec
import com.example.combatroad.model.ToroSkin
import kotlin.math.*

/**
 * High-fidelity Fiat Toro SUP (Sport Utility Pickup) 3D geometry generator:
 * - Sculpted muscular hood with twin longitudinal power ribs
 * - Split-level LED front fascia: slim upper LED DRL eyebrows, wide hexagonal Toro grille with
 *   vertical slats & central "FIAT" letter bars, recessed lower projector headlamps, and rugged skidplate
 * - 4-door crew cab with rising SUV beltline, silver roof rails, side steps (estribos), and black SUV arch cladding
 * - Sculpted bed with Santo Antônio rollbar, black tonneau cover (capota marítima), 50/50 split dual-swing tailgate,
 *   central FIAT emblem, and wraparound horizontal C-shaped LED taillights
 * - 5-spoke diamond-cut SUV alloy wheels (WheelStyle.DIAMOND_SUV)
 */
object ToroGeometry {

    private const val FRONT_AXLE_Z = 1.46f
    private const val REAR_AXLE_Z = -1.38f
    private const val WHEEL_RADIUS = 0.40f
    private const val WHEEL_WIDTH = 0.305f
    private const val WHEEL_TRACK_X = 0.935f
    private const val ROOF_Y = 1.66f

    fun assembleToro(
        spec: CarSpec,
        bodyParts: MutableList<MeshData>,
        trimParts: MutableList<MeshData>,
        headParts: MutableList<MeshData>,
        tailParts: MutableList<MeshData>,
        chromeParts: MutableList<MeshData>,
        amberParts: MutableList<MeshData>,
        extraDecals: MutableList<Pair<Int, MeshData>>
    ): CarBlueprint {
        val skin = Catalog.getToroSkin(spec)
        val hasChromePack = skin == ToroSkin.PRETO_RANCH || skin == ToroSkin.AZUL_JAZZ

        val p = spec.primaryHex
        val s = spec.secondaryHex
        val a = spec.accentHex
        val glass = 0xFF132032.toInt()
        val darkTrim = 0xFF151922.toInt()
        val wheelWellDark = 0xFF0A0D12.toInt()
        val grilleDark = 0xFF0C1016.toInt()
        val chrome = 0xFFD8E2EC.toInt()
        val silverSkid = 0xFF94A3B8.toInt()
        val redTail = 0xFFEF4444.toInt()
        val ledWhite = 0xFFF8FAFC.toInt()

        val c = CarMeshCollector(bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts, p, darkTrim, chrome)

        // 1. Sloped SUV Underbody Tub + Wheelhouse Arch Liners (zero protruding corners)
        c.addTrim(
            MeshBuilder.createSlopedUnderbodyTub(
                width = 1.64f, yBottom = 0.34f,
                zRear = -2.08f, yRearTop = 1.00f, zRearTop = -0.60f,
                yBeltMid = 1.00f, zCowl = 0.96f, yCowlTop = 1.00f,
                zFront = 2.08f, yFrontTop = 0.84f, topTaperX = 0.14f
            ),
            wheelWellDark
        )
        for (side in floatArrayOf(-1f, 1f)) {
            for (wz in floatArrayOf(FRONT_AXLE_Z, REAR_AXLE_Z)) {
                c.addTrim(
                    MeshBuilder.createCylinder(0.485f, 0.485f, 0.40f, 14),
                    wheelWellDark,
                    tx = side * 0.74f, ty = WHEEL_RADIUS + 0.02f, tz = wz,
                    rz = PI.toFloat() * 0.5f
                )
            }
        }

        // 2. Muscular Hood with Twin Longitudinal Vincos + Cowl
        c.addBody(buildHoodGrid(), p)
        c.addTrim(MeshBuilder.createBox(1.38f, 0.025f, 0.13f), grilleDark, ty = 1.09f, tz = 0.96f)

        // 3. Sculpted High-Waist Sides, Rugged Black Arch Cladding, Running Boards & Rising Beltline
        for (side in floatArrayOf(-1f, 1f)) {
            c.addBody(buildSideBodyGrid(side), p)
            // Rugged black Toro SUV wheel arch cladding + lower door armor molding
            c.addTrim(buildWheelArchLip(side, isFront = true), darkTrim)
            c.addTrim(buildWheelArchLip(side, isFront = false), darkTrim)
            c.addTrim(MeshBuilder.createBox(0.055f, 0.125f, 1.84f), darkTrim, tx = side * 0.975f, ty = 0.44f, tz = 0.04f)
            // Side step running boards (estribos)
            c.addTrim(MeshBuilder.createBox(0.16f, 0.045f, 1.78f), darkTrim, tx = side * 1.01f, ty = 0.30f, tz = 0.04f)
            c.addChrome(MeshBuilder.createBox(0.03f, 0.032f, 1.76f), if (hasChromePack) chrome else silverSkid, tx = side * 1.08f, ty = 0.305f, tz = 0.04f)

            // Front & Rear door shut lines + handles
            c.addTrim(MeshBuilder.createBox(0.018f, 0.58f, 0.014f), darkTrim, tx = side * 0.965f, ty = 0.72f, tz = 0.90f)
            c.addTrim(MeshBuilder.createBox(0.018f, 0.60f, 0.014f), darkTrim, tx = side * 0.972f, ty = 0.74f, tz = 0.14f)
            c.addTrim(MeshBuilder.createBox(0.018f, 0.62f, 0.014f), darkTrim, tx = side * 0.972f, ty = 0.76f, tz = -0.62f)
            val handleCol = if (hasChromePack) chrome else p
            c.addChrome(MeshBuilder.createBox(0.032f, 0.038f, 0.14f), handleCol, tx = side * 0.985f, ty = 0.96f, tz = 0.24f)
            c.addChrome(MeshBuilder.createBox(0.032f, 0.038f, 0.14f), handleCol, tx = side * 0.985f, ty = 0.98f, tz = -0.46f)

            // SUV side mirrors + turn signal strip
            c.addChrome(MeshBuilder.createTaperedBox(0.18f, 0.115f, 0.14f, 0.86f, 0.86f), if (hasChromePack) chrome else darkTrim, tx = side * 1.04f, ty = 1.15f, tz = 0.82f)
            c.addAmber(MeshBuilder.createBox(0.14f, 0.022f, 0.03f), 0xFFF59E0B.toInt(), tx = side * 1.05f, ty = 1.15f, tz = 0.89f)
        }

        // 4. 4-Door Cabin Glass + Roof + Silver Roof Rails + Bed + Santo Antônio + Capota Marítima
        CabinBuilder.assembleCabin(
            CabinSpec(
                zFrontBot = 0.98f, yFrontBot = 1.095f, wFrontBot = 0.940f,
                zFrontTop = 0.64f, yFrontTop = 1.615f, wFrontTop = 0.765f,
                zRearBot = -0.60f, yRearBot = 1.140f, wRearBot = 0.940f,
                zRearTop = -0.54f, yRearTop = 1.625f, wRearTop = 0.765f,
                midRoofZ = 0.05f, midRoofY = 1.648f, midRoofW = 0.780f,
                midBeltZ = 0.18f, midBeltY = 1.118f, midBeltW = 0.942f,
                roofCrownY = 0.025f,
                windshieldCrownZ = 0.036f,
                rearGlassCrownZ = 0.020f,
                aPillarWidthZ = 0.060f,
                bPillarZ = 0.14f,
                bPillarWidthZ = 0.080f,
                cPillarBotWidthZ = 0.135f,
                cPillarTopWidthZ = 0.115f,
                roofColor = p,
                pillarColor = p,
                bPillarColor = darkTrim,
                trimColor = darkTrim
            ),
            c
        )

        // Silver longitudinal roof rails
        for (side in floatArrayOf(-1f, 1f)) {
            c.addChrome(MeshBuilder.createBox(0.042f, 0.048f, 1.12f), silverSkid, tx = side * 0.65f, ty = 1.665f, tz = 0.04f)
        }

        // Bed Walls, Lower Cab Rear Bulkhead (below rear window), Black Capota Marítima & Santo Antônio Rollbar
        c.addBody(MeshBuilder.createBox(1.86f, 0.62f, 0.16f), p, ty = 0.86f, tz = -0.62f)
        c.addTrim(MeshBuilder.createBox(1.78f, 0.34f, 1.58f), wheelWellDark, ty = 0.96f, tz = -1.44f)
        c.addTrim(MeshBuilder.createBox(1.72f, 0.06f, 1.56f), darkTrim, ty = 1.15f, tz = -1.44f) // Black tonneau cover
        for (side in floatArrayOf(-1f, 1f)) {
            c.addBody(MeshBuilder.createBox(0.14f, 0.16f, 1.56f), p, tx = side * 0.88f, ty = 1.12f, tz = -1.44f)
            // Sleek angled Santo Antônio tubes
            c.addChrome(MeshBuilder.createCylinder(0.036f, 0.036f, 0.68f, 10), if (hasChromePack) chrome else darkTrim, tx = side * 0.74f, ty = 1.36f, tz = -0.86f, rx = 0.62f)
        }
        c.addChrome(MeshBuilder.createCylinder(0.034f, 0.034f, 1.48f, 10), if (hasChromePack) chrome else darkTrim, ty = 1.58f, tz = -0.68f, rz = PI.toFloat() * 0.5f)

        // 5. Split-Level Front Fascia: Sealed Nose Panel, Hexagonal Grille w/ FIAT Badge, Upper LED Eyebrows, Lower Headlights & Skidplate
        c.addBody(buildFrontNosePanel(), p)
        val grilleAccent = if (hasChromePack) chrome else darkTrim
        // Deep hexagonal grille cavity
        c.addTrim(MeshBuilder.createTaperedBox(1.22f, 0.34f, 0.08f, 0.86f, 1.0f), grilleDark, ty = 0.72f, tz = 2.26f)
        // Perimeter bezel + vertical grille ribs (signature Toro facelift)
        c.addChrome(MeshBuilder.createBox(1.16f, 0.032f, 0.085f), grilleAccent, ty = 0.89f, tz = 2.275f)
        c.addChrome(MeshBuilder.createBox(1.04f, 0.028f, 0.085f), grilleAccent, ty = 0.545f, tz = 2.275f)
        for (gx in -4..4) {
            if (abs(gx) <= 1) continue
            c.addChrome(MeshBuilder.createBox(0.024f, 0.30f, 0.055f), if (hasChromePack) chrome else 0xFF334155.toInt(), tx = gx * 0.115f, ty = 0.72f, tz = 2.288f)
        }
        // Center horizontal bar + 4 miniature silver bars simulating "FIAT" emblem
        c.addTrim(MeshBuilder.createBox(0.36f, 0.10f, 0.045f), grilleDark, ty = 0.73f, tz = 2.292f)
        for (fx in floatArrayOf(-0.105f, -0.035f, 0.035f, 0.105f)) {
            c.addChrome(MeshBuilder.createBox(0.036f, 0.068f, 0.03f), chrome, tx = fx, ty = 0.73f, tz = 2.310f, rz = -0.18f)
        }

        // Upper Slim LED DRL Eyebrows & Lower Main Projector Headlights + Fog Lamps (positive yaw on +side!)
        for (side in floatArrayOf(-1f, 1f)) {
            val yaw = side * 0.18f
            val sinY = sin(yaw)
            val cosY = cos(yaw)
            c.addTrim(MeshBuilder.createBox(0.34f, 0.072f, 0.07f), grilleDark, tx = side * 0.71f, ty = 0.945f, tz = 2.185f, ry = yaw)
            c.addHead(MeshBuilder.createBox(0.31f, 0.046f, 0.05f), ledWhite, tx = side * 0.71f + sinY * 0.024f, ty = 0.945f, tz = 2.185f + cosY * 0.024f, ry = yaw)

            c.addTrim(MeshBuilder.createBox(0.28f, 0.135f, 0.08f), grilleDark, tx = side * 0.72f, ty = 0.73f, tz = 2.195f, ry = yaw)
            c.addHead(
                MeshBuilder.createCylinder(0.048f, 0.048f, 0.036f, 12),
                0xFFE0F2FE.toInt(),
                tx = side * 0.72f + sinY * 0.032f, ty = 0.73f, tz = 2.195f + cosY * 0.032f,
                rx = PI.toFloat() * 0.5f, ry = yaw
            )
            // Lower fog lamp pocket
            c.addTrim(MeshBuilder.createBox(0.20f, 0.10f, 0.06f), grilleDark, tx = side * 0.68f, ty = 0.48f, tz = 2.23f, ry = yaw)
            c.addHead(
                MeshBuilder.createCylinder(0.036f, 0.036f, 0.034f, 10),
                0xFFFFFBEB.toInt(),
                tx = side * 0.68f + sinY * 0.026f, ty = 0.48f, tz = 2.23f + cosY * 0.026f,
                rx = PI.toFloat() * 0.5f, ry = yaw
            )
            c.addTrim(MeshBuilder.createBox(0.11f, 0.22f, 0.18f), darkTrim, tx = side * 0.90f, ty = 0.42f, tz = 2.17f)
        }

        // Rugged front bumper + silver/black lower skidplate
        c.addTrim(MeshBuilder.createBox(1.88f, 0.22f, 0.18f), darkTrim, ty = 0.42f, tz = 2.23f)
        c.addChrome(MeshBuilder.createTaperedBox(1.12f, 0.14f, 0.16f, 0.88f, 0.90f), silverSkid, ty = 0.30f, tz = 2.26f)

        // 6. Rear 50/50 Split Tailgate + Central FIAT Badge + Horizontal LED C-Taillights
        c.addBody(MeshBuilder.createBox(1.82f, 0.70f, 0.12f), p, ty = 0.81f, tz = -2.22f)
        // Iconic 50/50 vertical split seam in the center of the Toro tailgate!
        c.addTrim(MeshBuilder.createBox(0.018f, 0.60f, 0.13f), grilleDark, ty = 0.85f, tz = -2.23f)
        // Central FIAT badge oval
        c.addChrome(MeshBuilder.createCylinder(0.085f, 0.085f, 0.04f, 14), chrome, ty = 0.92f, tz = -2.28f, rx = PI.toFloat() * 0.5f)
        c.addTrim(MeshBuilder.createCylinder(0.068f, 0.068f, 0.046f, 14), 0xFF991B1B.toInt(), ty = 0.92f, tz = -2.282f, rx = PI.toFloat() * 0.5f)

        // Signature horizontal LED C-shaped Toro taillights
        for (side in floatArrayOf(-1f, 1f)) {
            val rearYaw = -side * 0.08f
            val sinR = sin(rearYaw)
            val cosR = cos(rearYaw)
            val tx = side * 0.63f
            val tz = -2.25f
            c.addTrim(MeshBuilder.createBox(0.46f, 0.18f, 0.06f), 0xFF7F1D1D.toInt(), tx = tx, ty = 0.96f, tz = tz, ry = rearYaw)
            c.addTail(MeshBuilder.createBox(0.42f, 0.036f, 0.04f), redTail, tx = tx - sinR * 0.024f, ty = 1.02f, tz = tz - cosR * 0.024f, ry = rearYaw)
            c.addTail(MeshBuilder.createBox(0.42f, 0.036f, 0.04f), redTail, tx = tx - sinR * 0.024f, ty = 0.90f, tz = tz - cosR * 0.024f, ry = rearYaw)
            val outerDx = side * 0.18f
            c.addTail(
                MeshBuilder.createBox(0.05f, 0.14f, 0.04f),
                redTail,
                tx = tx + outerDx * cosR - sinR * 0.024f,
                ty = 0.96f,
                tz = tz - outerDx * sinR - cosR * 0.024f,
                ry = rearYaw
            )
            c.addTrim(MeshBuilder.createBox(0.11f, 0.22f, 0.18f), darkTrim, tx = side * 0.90f, ty = 0.45f, tz = -2.16f)
        }

        // Rear rugged bumper + skidplate + twin rectangular chrome exhaust tips
        c.addTrim(MeshBuilder.createBox(1.88f, 0.22f, 0.18f), darkTrim, ty = 0.45f, tz = -2.25f)
        c.addChrome(MeshBuilder.createBox(1.06f, 0.11f, 0.10f), silverSkid, ty = 0.36f, tz = -2.29f)
        for (side in floatArrayOf(-1f, 1f)) {
            c.addChrome(MeshBuilder.createBox(0.18f, 0.065f, 0.14f), chrome, tx = side * 0.66f, ty = 0.36f, tz = -2.30f)
        }

        // Mercosul Brazilian License Plates Front & Rear
        val frontPlate = MeshBuilder.transformMesh(MeshBuilder.createPlaneXY(0.46f, 0.15f), ty = 0.46f, tz = 2.33f)
        val rearPlate = MeshBuilder.transformMesh(MeshBuilder.createPlaneXY(0.44f, 0.145f), ty = 0.67f, tz = -2.295f, ry = PI.toFloat())
        extraDecals.add(5 to MeshBuilder.merge(listOf(frontPlate, rearPlate)))

        return CarBlueprint(
            style = CarBodyStyle.TORO,
            wheelStyle = WheelStyle.DIAMOND_SUV,
            wheelRadius = WHEEL_RADIUS,
            wheelWidth = WHEEL_WIDTH,
            wheelTrackX = WHEEL_TRACK_X,
            frontAxleZ = FRONT_AXLE_Z,
            rearAxleZ = REAR_AXLE_Z,
            roofY = ROOF_Y,
            hoodY = 1.07f,
            lengthZ = 4.66f
        )
    }

    private fun hoodSurfaceY(z: Float, xAbs: Float): Float {
        val u = ((z - 0.96f) / (2.22f - 0.96f)).coerceIn(0f, 1f)
        val base = beltYAtZ(z) - 0.015f * u.pow(2.4f)
        // Twin muscular longitudinal hood ribs (vincos) at |x| ~ 0.38..0.52
        val ribDist = abs(xAbs - 0.44f)
        val ribBump = if (ribDist < 0.14f) cos((ribDist / 0.14f) * PI.toFloat() * 0.5f) * 0.026f * (1f - u * 0.55f) else 0f
        return base + ribBump
    }

    private fun buildHoodGrid(): MeshData {
        val xsNorm = floatArrayOf(-1f, -0.78f, -0.60f, -0.47f, -0.32f, 0f, 0.32f, 0.47f, 0.60f, 0.78f, 1f)
        val zSteps = 8
        val grid = ArrayList<List<FloatArray>>(zSteps + 2)
        for (zi in 0..zSteps) {
            val u = zi.toFloat() / zSteps
            val z = 0.96f + (2.22f - 0.96f) * u
            val hw = halfWidthAtZ(z) - 0.004f
            grid.add(xsNorm.map { xn ->
                val x = xn * hw
                floatArrayOf(x, hoodSurfaceY(z, abs(x)), z - abs(xn) * 0.065f)
            })
        }
        val hwNose = halfWidthAtZ(2.24f) - 0.004f
        grid.add(xsNorm.map { xn ->
            val x = xn * hwNose
            floatArrayOf(x, hoodSurfaceY(2.24f, abs(x)) - 0.062f, 2.25f - abs(xn) * 0.075f)
        })
        return MeshBuilder.createSmoothGrid(grid, outX = 0f, outY = 0.9f, outZ = 0.4f, creaseRow = zSteps)
    }

    private fun buildFrontNosePanel(): MeshData {
        val xsNorm = floatArrayOf(-1f, -0.70f, -0.35f, 0f, 0.35f, 0.70f, 1f)
        val ys = floatArrayOf(0.40f, 0.68f, 0.96f)
        val grid = ys.map { y ->
            val hw = 0.905f
            xsNorm.map { xn ->
                val wrap = abs(xn).pow(1.8f) * 0.085f
                floatArrayOf(xn * hw, y, 2.24f - wrap)
            }
        }
        return MeshBuilder.createSmoothGrid(grid, outX = 0f, outY = 0.05f, outZ = 1f)
    }

    private fun beltYAtZ(z: Float): Float = when {
        z >= 0.96f -> 1.095f - 0.155f * ((z - 0.96f) / 1.26f).coerceIn(0f, 1f)
        z >= -0.60f -> 1.095f + 0.045f * ((0.96f - z) / 1.56f).coerceIn(0f, 1f)
        else -> 1.14f + 0.045f * ((-0.60f - z) / 1.62f).coerceIn(0f, 1f)
    }

    private fun halfWidthAtZ(z: Float): Float = when {
        z >= 1.72f -> 0.96f - 0.055f * ((z - 1.72f) / 0.52f).coerceIn(0f, 1f)
        z <= -1.72f -> 0.96f - 0.038f * ((-1.72f - z) / 0.52f).coerceIn(0f, 1f)
        else -> 0.96f
    }

    private fun buildSideBodyGrid(side: Float): MeshData {
        val stations = listOf(
            2.20f to 0.34f,
            1.96f to 0.33f,
            1.85f to 0.68f,
            1.70f to 0.80f,
            1.46f to 0.82f,
            1.22f to 0.80f,
            1.07f to 0.68f,
            0.94f to 0.33f,
            0.34f to 0.32f,
            -0.24f to 0.32f,
            -0.82f to 0.33f,
            -0.98f to 0.68f,
            -1.14f to 0.80f,
            -1.38f to 0.82f,
            -1.62f to 0.80f,
            -1.78f to 0.68f,
            -1.92f to 0.36f,
            -2.22f to 0.38f
        )
        val grid = Array(4) { ArrayList<FloatArray>(stations.size) }
        for ((z, botY) in stations) {
            val beltY = beltYAtZ(z)
            val hw = halfWidthAtZ(z)
            val creaseY = max(botY + 0.05f, beltY - 0.21f)
            val midY = botY + (creaseY - botY) * 0.52f
            grid[0].add(floatArrayOf(side * (hw - 0.035f), botY, z))
            grid[1].add(floatArrayOf(side * (hw + 0.015f), midY, z))
            grid[2].add(floatArrayOf(side * (hw + 0.032f), creaseY, z))
            grid[3].add(floatArrayOf(side * (hw - 0.018f), beltY, z))
        }
        return MeshBuilder.createSmoothGrid(grid.toList(), outX = side, outY = 0f, outZ = 0f, creaseRow = 2)
    }

    private fun buildWheelArchLip(side: Float, isFront: Boolean): MeshData {
        val pts = if (isFront) {
            listOf(
                1.92f to 0.34f, 1.85f to 0.68f, 1.70f to 0.80f,
                1.46f to 0.82f, 1.22f to 0.80f, 1.07f to 0.68f, 0.99f to 0.34f
            )
        } else {
            listOf(
                -0.89f to 0.34f, -0.98f to 0.68f, -1.14f to 0.80f,
                -1.38f to 0.82f, -1.62f to 0.80f, -1.78f to 0.68f, -1.87f to 0.36f
            )
        }
        val cz = if (isFront) FRONT_AXLE_Z else REAR_AXLE_Z
        val grid = listOf(ArrayList<FloatArray>(), ArrayList<FloatArray>(), ArrayList<FloatArray>())
        for ((z, y) in pts) {
            val hw = halfWidthAtZ(z) + 0.02f
            val dz = z - cz
            val dy = y - 0.40f
            val len = hypot(dz, dy).coerceAtLeast(0.01f)
            val oz = z + (dz / len) * 0.062f
            val oy = (y + (dy / len) * 0.062f).coerceAtLeast(0.34f)
            grid[0].add(floatArrayOf(side * hw, y, z))
            grid[1].add(floatArrayOf(side * (hw + 0.056f), (y + oy) * 0.5f, (z + oz) * 0.5f))
            grid[2].add(floatArrayOf(side * (hw + 0.014f), oy, oz))
        }
        return MeshBuilder.createSmoothGrid(grid, outX = side, outY = 0.1f, outZ = 0f)
    }
}
