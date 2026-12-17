package com.example.combatroad.gl

import com.example.combatroad.game.Catalog
import com.example.combatroad.model.CarBodyStyle
import com.example.combatroad.model.CarSpec
import com.example.combatroad.model.CeltaTunadoSkin
import kotlin.math.*

/**
 * High-fidelity Chevrolet Celta Tunado 3D geometry generator matching both reference builds:
 * - PRATA_WIDEBODY: Silver widebody track Celta on dyno — flared widebody fenders w/ side vents,
 *   deep side skirts, black roof wing, visible yellow interior roll-cage through rear glass,
 *   signature vertical teardrop/triangular Celta taillights, Chevrolet bowtie emblem, and
 *   aggressive matte-black rear diffuser with twin large round exhaust tips
 * - PRATA_MAGENTA: Silver Celta with matte-black hood + neon-magenta offset racing stripe,
 *   black roof, magenta mirror accents, split twin-port Chevy grille w/ bowtie, smoked angular
 *   Celta headlights, deep mesh lower bumper mouth w/ corner fog lights, and front splitter lip
 */
object CeltaTunadoGeometry {

    private const val FRONT_AXLE_Z = 1.21f
    private const val REAR_AXLE_Z = -1.21f
    private const val WHEEL_RADIUS = 0.34f
    private const val WHEEL_WIDTH = 0.270f
    private const val WHEEL_TRACK_X = 0.875f
    private const val ROOF_Y = 1.40f

    fun assembleCeltaTunado(
        spec: CarSpec,
        bodyParts: MutableList<MeshData>,
        trimParts: MutableList<MeshData>,
        headParts: MutableList<MeshData>,
        tailParts: MutableList<MeshData>,
        chromeParts: MutableList<MeshData>,
        amberParts: MutableList<MeshData>,
        extraDecals: MutableList<Pair<Int, MeshData>>,
        tintedGlassParts: MutableList<MeshData> = mutableListOf()
    ): CarBlueprint {
        val skin = Catalog.getCeltaTunadoSkin(spec)
        val isWideDyno = skin == CeltaTunadoSkin.PRATA_WIDEBODY
        val isMagenta = skin == CeltaTunadoSkin.PRATA_MAGENTA
        val isBlackTrack = skin == CeltaTunadoSkin.PRETO_TRACK

        val p = spec.primaryHex
        val darkTrim = 0xFF141820.toInt()
        val matteBlack = 0xFF181C24.toInt()
        val wheelWellDark = 0xFF090C11.toInt()
        val grilleDark = 0xFF0C1016.toInt()
        val chrome = 0xFFDCE6F0.toInt()
        val goldChevy = 0xFFFACC15.toInt()
        val magentaPink = 0xFFEC4899.toInt()
        val redTail = 0xFFEF4444.toInt()
        val drlWhite = 0xFFF8FAFC.toInt()
        val amber = 0xFFF59E0B.toInt()

        val c = CarMeshCollector(
            bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts,
            p, darkTrim, chrome, tintedGlassParts = tintedGlassParts
        )

        // 1. Sloped Underbody Tub + Closed Wheelhouse Liners (zero protruding black slabs)
        c.addTrim(
            MeshBuilder.createSlopedUnderbodyTub(
                width = 1.48f, yBottom = 0.26f,
                zRear = -1.74f, yRearTop = 0.82f, zRearTop = -1.56f,
                yBeltMid = 0.81f, zCowl = 0.75f, yCowlTop = 0.80f,
                zFront = 1.76f, yFrontTop = 0.61f, topTaperX = 0.14f
            ),
            wheelWellDark
        )
        for (side in floatArrayOf(-1f, 1f)) {
            for (wz in floatArrayOf(FRONT_AXLE_Z, REAR_AXLE_Z)) {
                c.addTrim(
                    MeshBuilder.createCylinder(0.415f, 0.415f, 0.36f, 14),
                    wheelWellDark,
                    tx = side * 0.67f, ty = WHEEL_RADIUS + 0.02f, tz = wz,
                    rz = PI.toFloat() * 0.5f
                )
            }
        }

        // 2. Sculpted Celta Hood (Matte-Black + Magenta Offset Stripe on PRATA_MAGENTA!) + Cowl + Wipers
        val hoodCol = if (isMagenta) matteBlack else p
        c.addBody(buildHoodGrid(), hoodCol)
        if (isMagenta) {
            // Iconic magenta offset stripe running from windshield up to the grille (photo 6!)
            val stripeGrid = listOf(0.76f, 1.12f, 1.48f, 1.84f).map { z ->
                floatArrayOf(-0.34f, -0.22f).map { x ->
                    floatArrayOf(x, hoodSurfaceY(z, abs(x)) + 0.009f, z)
                }
            }
            c.addBody(MeshBuilder.createSmoothGrid(stripeGrid, outX = 0f, outY = 0.9f, outZ = 0.4f), magentaPink)
        }
        c.addTrim(MeshBuilder.createBox(1.24f, 0.022f, 0.11f), grilleDark, ty = 0.875f, tz = 0.75f)
        for (wx in floatArrayOf(-0.22f, 0.18f)) {
            c.addTrim(MeshBuilder.createBox(0.32f, 0.015f, 0.020f), darkTrim, tx = wx, ty = 0.905f, tz = 0.73f, rz = 0.10f)
        }

        // 3. Widebody Sculpted Sides, Flared Fenders, Side Extraction Vents, Skirts & Mirrors
        val archFlare = if (isWideDyno || isBlackTrack) 0.082f else 0.056f
        for (side in floatArrayOf(-1f, 1f)) {
            c.addBody(buildSideBodyGrid(side), p)
            c.addBody(buildWheelArchLip(side, isFront = true, flare = archFlare), p)
            c.addBody(buildWheelArchLip(side, isFront = false, flare = archFlare + 0.008f), p)

            // Front fender side extraction gill behind front arch (matching photo 5!)
            c.addTrim(MeshBuilder.createBox(0.045f, 0.22f, 0.085f), grilleDark, tx = side * 0.905f, ty = 0.50f, tz = 0.80f)
            // Deep sculpted widebody side skirt + lower black splitter edge
            c.addBody(MeshBuilder.createTaperedBox(0.095f, 0.115f, 1.66f, 0.90f, 0.94f), p, tx = side * 0.895f, ty = 0.24f, tz = 0.0f)
            c.addTrim(MeshBuilder.createBox(0.11f, 0.036f, 1.70f), matteBlack, tx = side * 0.902f, ty = 0.180f, tz = 0.0f)
            // Rear bumper/widebody side extraction scoop behind rear wheel arch (matching photo 5!)
            c.addTrim(MeshBuilder.createBox(0.048f, 0.24f, 0.11f), grilleDark, tx = side * 0.890f, ty = 0.44f, tz = -1.66f)

            // Crisp 2-door shut lines & black/body door handles
            c.addTrim(MeshBuilder.createBox(0.018f, 0.50f, 0.014f), darkTrim, tx = side * 0.875f, ty = 0.58f, tz = 0.66f)
            c.addTrim(MeshBuilder.createBox(0.018f, 0.52f, 0.014f), darkTrim, tx = side * 0.878f, ty = 0.58f, tz = -0.46f)
            c.addTrim(MeshBuilder.createBox(0.028f, 0.036f, 0.135f), matteBlack, tx = side * 0.888f, ty = 0.77f, tz = -0.28f)

            // Compact sporty mirrors (white + magenta bottom trim on PRATA_MAGENTA matching photo 6!)
            c.addTrim(MeshBuilder.createBox(0.034f, 0.13f, 0.14f), darkTrim, tx = side * 0.835f, ty = 0.92f, tz = 0.64f)
            c.addTrim(MeshBuilder.createBox(0.052f, 0.042f, 0.060f), darkTrim, tx = side * 0.860f, ty = 0.87f, tz = 0.61f)
            val mirrorTop = if (isMagenta) 0xFFF8FAFC.toInt() else p
            c.addBody(MeshBuilder.createTaperedBox(0.150f, 0.065f, 0.110f, 0.85f, 0.85f), mirrorTop, tx = side * 0.945f, ty = 0.905f, tz = 0.60f)
            c.addBody(MeshBuilder.createTaperedBox(0.150f, 0.032f, 0.110f, 0.85f, 0.85f), if (isMagenta) magentaPink else matteBlack, tx = side * 0.945f, ty = 0.865f, tz = 0.60f)
        }
        // Round fuel cap on right-rear quarter (-X)
        c.addTrim(MeshBuilder.createCylinder(0.062f, 0.062f, 0.018f, 14), darkTrim, tx = -0.855f, ty = 0.81f, tz = -1.40f, rz = PI.toFloat() * 0.5f)
        c.addBody(MeshBuilder.createCylinder(0.056f, 0.056f, 0.022f, 14), p, tx = -0.856f, ty = 0.81f, tz = -1.40f, rz = PI.toFloat() * 0.5f)

        // 4. Watertight Celta Hatchback Greenhouse via CabinBuilder (Black Roof on PRATA_MAGENTA!)
        val roofCol = if (isMagenta) matteBlack else p
        CabinBuilder.assembleCabin(
            CabinSpec(
                zFrontBot = 0.76f, yFrontBot = 0.880f, wFrontBot = 0.855f,
                zFrontTop = 0.24f, yFrontTop = 1.375f, wFrontTop = 0.685f,
                zRearBot = -1.72f, yRearBot = 0.935f, wRearBot = 0.815f,
                zRearTop = -1.34f, yRearTop = 1.365f, wRearTop = 0.675f,
                midRoofZ = -0.54f, midRoofY = 1.395f, midRoofW = 0.700f,
                midBeltZ = -0.45f, midBeltY = 0.908f, midBeltW = 0.855f,
                roofCrownY = 0.025f,
                windshieldCrownZ = 0.038f,
                rearGlassCrownZ = 0.026f,
                aPillarWidthZ = 0.054f,
                bPillarZ = -0.36f,
                bPillarWidthZ = 0.068f,
                cPillarBotWidthZ = 0.165f,
                cPillarTopWidthZ = 0.120f,
                roofColor = roofCol,
                pillarColor = p,
                bPillarColor = darkTrim,
                trimColor = darkTrim
            ),
            c,
            includeRearGlass = false
        )

        // Dark sealed rear interior cargo tub behind rear glass + real 3D Yellow Tubular X-Brace Roll Cage + Translucent Rear Glass
        c.addTrim(MeshBuilder.createBox(1.36f, 0.14f, 1.06f), 0xFF0A0F18.toInt(), ty = 0.84f, tz = -1.16f)
        for (side in floatArrayOf(-1f, 1f)) {
            c.addTrim(MeshBuilder.createBox(0.14f, 0.36f, 1.04f), 0xFF0B111C.toInt(), tx = side * 0.65f, ty = 1.04f, tz = -1.18f)
        }
        if (isWideDyno || isBlackTrack) {
            fun addCageTube(x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float, r: Float = 0.026f) {
                val dx = x1 - x0; val dy = y1 - y0; val dz = z1 - z0
                val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.01f)
                val horiz = hypot(dx, dz)
                val rx = -atan2(dy, horiz)
                val ry = atan2(dx, dz)
                c.addBody(
                    MeshBuilder.createCylinder(r, r, len, 10),
                    goldChevy,
                    tx = (x0 + x1) * 0.5f, ty = (y0 + y1) * 0.5f, tz = (z0 + z1) * 0.5f,
                    rx = rx, ry = ry
                )
            }
            // Main upper horizontal hoop + X-brace diagonal bars clearly visible inside rear window!
            c.addBody(MeshBuilder.createCylinder(0.028f, 0.028f, 1.08f, 10), goldChevy, ty = 1.24f, tz = -1.24f, rz = PI.toFloat() * 0.5f)
            c.addBody(MeshBuilder.createCylinder(0.028f, 0.028f, 1.12f, 10), goldChevy, ty = 0.94f, tz = -1.52f, rz = PI.toFloat() * 0.5f)
            addCageTube(-0.52f, 1.24f, -1.24f,  0.54f, 0.94f, -1.52f)
            addCageTube( 0.52f, 1.24f, -1.24f, -0.54f, 0.94f, -1.52f)
            addCageTube(-0.54f, 1.24f, -1.24f, -0.56f, 0.94f, -1.52f)
            addCageTube( 0.54f, 1.24f, -1.24f,  0.56f, 0.94f, -1.52f)
        }
        val rearGlassXs = floatArrayOf(-1f, -0.68f, -0.34f, 0f, 0.34f, 0.68f, 1f)
        val rearGlassGrid = ArrayList<List<FloatArray>>(4)
        for (ri in 0..3) {
            val t = ri / 3f
            val zBase = -1.72f + (-1.34f - (-1.72f)) * t + 0.016f
            val yBase = 0.935f + (1.365f - 0.935f) * t - 0.018f * (1f - t)
            val wBase = (0.815f + (0.675f - 0.815f) * t) - 0.020f
            rearGlassGrid.add(rearGlassXs.map { xn ->
                val bow = 1f - xn * xn
                val z = zBase - 0.026f * bow
                val y = yBase + 0.025f * 0.45f * bow * t
                floatArrayOf(xn * wBase, y, z)
            })
        }
        c.addGlass(MeshBuilder.createSmoothGrid(rearGlassGrid, outX = 0f, outY = 0.65f, outZ = -0.75f), 0xFF17273C.toInt())

        // 5. Celta Front Fascia (Photo 6 exact details!): Twin-Port Split Grille + Bowtie, Smoked Swept Headlights, Big Mesh Mouth & Splitter
        c.addBody(buildFrontBumperPanel(), p)

        // Split twin-port Chevrolet grille frame + horizontal crossbar + Bowtie emblem!
        c.addTrim(MeshBuilder.createBox(0.76f, 0.165f, 0.06f), grilleDark, ty = 0.625f, tz = 1.885f)
        c.addTrim(MeshBuilder.createBox(0.80f, 0.036f, 0.072f), matteBlack, ty = 0.630f, tz = 1.895f)
        if (isMagenta) {
            // Matching vertical magenta grille dash continuation
            c.addBody(MeshBuilder.createBox(0.11f, 0.16f, 0.068f), magentaPink, tx = -0.25f, ty = 0.625f, tz = 1.890f)
        }
        // 3D Chevrolet Bowtie badge (chrome outer + gold/magenta inner cross)
        val bowtieCol = if (isMagenta) magentaPink else goldChevy
        c.addChrome(MeshBuilder.createBox(0.175f, 0.056f, 0.030f), chrome, ty = 0.630f, tz = 1.922f)
        c.addBody(MeshBuilder.createBox(0.152f, 0.038f, 0.034f), bowtieCol, ty = 0.630f, tz = 1.925f)
        c.addChrome(MeshBuilder.createBox(0.066f, 0.072f, 0.032f), chrome, ty = 0.630f, tz = 1.923f)
        c.addBody(MeshBuilder.createBox(0.050f, 0.054f, 0.036f), bowtieCol, ty = 0.630f, tz = 1.926f)

        // Swept-back angular smoked Celta headlights (Bi-LED projector + Angel-Eye ring + DRL + amber corner)
        for (side in floatArrayOf(-1f, 1f)) {
            val yaw = side * 0.22f
            val hx = side * 0.59f
            val hy = 0.630f
            val hz = 1.825f
            val cosY = cos(yaw); val sinY = sin(yaw)
            c.addTrim(MeshBuilder.createBox(0.36f, 0.160f, 0.080f), grilleDark, tx = hx, ty = hy, tz = hz, ry = yaw)
            val innerDx = -side * 0.065f
            val outerDx = side * 0.055f
            val amberDx = side * 0.130f
            val fwd = 0.036f
            // Main Bi-LED projector & chrome Angel-Eye ring aligned cleanly to housing normal
            c.addChrome(
                MeshBuilder.createCylinder(0.054f, 0.054f, 0.034f, 12), chrome,
                tx = hx + innerDx * cosY + fwd * sinY, ty = 0.635f, tz = hz - innerDx * sinY + fwd * cosY,
                rx = PI.toFloat() * 0.5f, ry = yaw
            )
            c.addHead(
                MeshBuilder.createCylinder(0.042f, 0.042f, 0.040f, 12), 0xFFFFF8DC.toInt(),
                tx = hx + innerDx * cosY + (fwd + 0.006f) * sinY, ty = 0.635f, tz = hz - innerDx * sinY + (fwd + 0.006f) * cosY,
                rx = PI.toFloat() * 0.5f, ry = yaw
            )
            c.addHead(
                MeshBuilder.createCylinder(0.036f, 0.036f, 0.038f, 12), 0xFFE0F2FE.toInt(),
                tx = hx + outerDx * cosY + fwd * sinY, ty = 0.638f, tz = hz - outerDx * sinY + fwd * cosY,
                rx = PI.toFloat() * 0.5f, ry = yaw
            )
            c.addHead(MeshBuilder.createBox(0.24f, 0.022f, 0.040f), drlWhite, tx = hx, ty = 0.570f, tz = hz + 0.022f, ry = yaw)
            c.addAmber(
                MeshBuilder.createBox(0.06f, 0.046f, 0.045f), amber,
                tx = hx + amberDx * cosY + 0.022f * sinY, ty = 0.640f, tz = hz - amberDx * sinY + 0.022f * cosY,
                ry = yaw
            )
        }

        // Tall aggressive mesh lower grille + corner fog light housings + tow-hook port + front splitter lip
        c.addTrim(MeshBuilder.createTaperedBox(0.84f, 0.27f, 0.12f, 0.92f, 1.0f), grilleDark, ty = 0.340f, tz = 1.895f)
        for (slat in -2..2) {
            c.addTrim(MeshBuilder.createBox(0.78f, 0.014f, 0.04f), 0xFF2B313C.toInt(), ty = 0.340f + slat * 0.044f, tz = 1.945f)
        }
        for (side in floatArrayOf(-1f, 1f)) {
            val fogYaw = side * 0.16f
            val fx = side * 0.64f
            val fy = 0.285f
            val fz = 1.870f
            c.addTrim(MeshBuilder.createBox(0.25f, 0.12f, 0.08f), grilleDark, tx = fx, ty = fy, tz = fz, ry = fogYaw)
            c.addChrome(MeshBuilder.createCylinder(0.042f, 0.042f, 0.04f, 10), chrome, tx = fx + sin(fogYaw) * 0.026f, ty = fy, tz = fz + cos(fogYaw) * 0.026f, rx = PI.toFloat() * 0.5f, ry = fogYaw)
            c.addHead(MeshBuilder.createCylinder(0.032f, 0.032f, 0.042f, 10), 0xFFFFFBEB.toInt(), tx = fx + sin(fogYaw) * 0.032f, ty = fy, tz = fz + cos(fogYaw) * 0.032f, rx = PI.toFloat() * 0.5f, ry = fogYaw)
        }
        // Circular tow-hook cutout on bumper corner (matching photo 6!)
        c.addTrim(MeshBuilder.createCylinder(0.036f, 0.036f, 0.04f, 10), grilleDark, tx = -0.44f, ty = 0.445f, tz = 1.915f, rx = PI.toFloat() * 0.5f)
        // Aggressive matte-black front splitter lip
        c.addTrim(MeshBuilder.createTaperedBox(1.74f, 0.044f, 0.22f, 0.94f, 0.90f), matteBlack, ty = 0.185f, tz = 1.91f)

        // 6. Celta Rear Fascia (Photo 5 exact details!): Big Black Roof Wing, Triangular Vertical Taillights, Bowtie & Diffuser w/ Twin Exhausts
        c.addBody(buildRearHatchPanel(), p)

        // Big aggressive black roof wing mounted cleanly onto rear roof header (zero rear glass intersection!)
        c.addTrim(MeshBuilder.createTaperedBox(1.48f, 0.060f, 0.24f, 0.94f, 0.88f), matteBlack, ty = 1.448f, tz = -1.49f, rx = -0.09f)
        for (side in floatArrayOf(-1f, 1f)) {
            c.addTrim(MeshBuilder.createBox(0.040f, 0.16f, 0.28f), matteBlack, tx = side * 0.74f, ty = 1.448f, tz = -1.49f)
            c.addTrim(MeshBuilder.createBox(0.052f, 0.075f, 0.13f), matteBlack, tx = side * 0.48f, ty = 1.402f, tz = -1.36f, rx = -0.15f)
        }
        c.addTrim(MeshBuilder.createBox(0.30f, 0.016f, 0.020f), darkTrim, tx = -0.14f, ty = 0.955f, tz = -1.725f)

        // Signature Chevrolet Bowtie centered on rear hatch
        c.addChrome(MeshBuilder.createBox(0.140f, 0.046f, 0.028f), chrome, ty = 0.855f, tz = -1.835f)
        c.addBody(MeshBuilder.createBox(0.120f, 0.032f, 0.032f), goldChevy, ty = 0.855f, tz = -1.838f)
        c.addChrome(MeshBuilder.createBox(0.052f, 0.060f, 0.030f), chrome, ty = 0.855f, tz = -1.836f)
        c.addBody(MeshBuilder.createBox(0.040f, 0.046f, 0.034f), goldChevy, ty = 0.855f, tz = -1.839f)

        // Iconic Celta vertical-triangular corner taillights (smoked housing + bright red frame + round white reverse core)
        for (side in floatArrayOf(-1f, 1f)) {
            val yaw = -side * 0.16f
            val txT = side * 0.68f
            val tyT = 0.775f
            val tzT = -1.810f
            c.addTrim(MeshBuilder.createTaperedBox(0.24f, 0.27f, 0.075f, 0.65f, 0.85f), 0xFF450A0A.toInt(), tx = txT, ty = tyT, tz = tzT, ry = yaw)
            c.addTail(MeshBuilder.createTaperedBox(0.19f, 0.22f, 0.050f, 0.68f, 0.88f), redTail, tx = txT, ty = tyT, tz = tzT - 0.022f, ry = yaw)
            c.addHead(
                MeshBuilder.createCylinder(0.042f, 0.042f, 0.040f, 12), drlWhite,
                tx = txT - sin(yaw) * 0.036f, ty = 0.755f, tz = tzT - cos(yaw) * 0.036f,
                rx = PI.toFloat() * 0.5f, ry = yaw
            )
        }

        // Rear widebody bumper + aggressive black aero diffuser with vertical fins & twin large exhaust tips
        c.addBody(MeshBuilder.createBox(1.70f, 0.24f, 0.16f), p, ty = 0.43f, tz = -1.84f)
        c.addTrim(MeshBuilder.createBox(1.66f, 0.16f, 0.17f), grilleDark, ty = 0.255f, tz = -1.86f)
        for (finX in floatArrayOf(-0.26f, -0.09f, 0.09f, 0.26f)) {
            c.addTrim(MeshBuilder.createBox(0.024f, 0.145f, 0.10f), matteBlack, tx = finX, ty = 0.250f, tz = -1.92f)
        }
        for (side in floatArrayOf(-1f, 1f)) {
            c.addTrim(MeshBuilder.createBox(0.22f, 0.14f, 0.06f), grilleDark, tx = side * 0.70f, ty = 0.355f, tz = -1.875f, ry = -side * 0.18f)
            c.addChrome(MeshBuilder.createCylinder(0.064f, 0.064f, 0.22f, 12), chrome, tx = side * 0.50f, ty = 0.245f, tz = -1.90f, rx = PI.toFloat() * 0.5f)
            c.addTrim(MeshBuilder.createCylinder(0.048f, 0.048f, 0.225f, 12), grilleDark, tx = side * 0.50f, ty = 0.245f, tz = -1.903f, rx = PI.toFloat() * 0.5f)
        }

        // 7. Mercosul License Plates Front & Rear
        val frontPlate = MeshBuilder.transformMesh(MeshBuilder.createPlaneXY(0.40f, 0.135f), ty = 0.46f, tz = 1.945f)
        val rearPlate = MeshBuilder.transformMesh(MeshBuilder.createPlaneXY(0.40f, 0.135f), ty = 0.67f, tz = -1.875f, ry = PI.toFloat())
        extraDecals.add(5 to MeshBuilder.merge(listOf(frontPlate, rearPlate)))

        val wStyle = when {
            isWideDyno -> WheelStyle.DEEP_DISH
            isMagenta -> WheelStyle.FORGED_SPOKE
            else -> WheelStyle.RACING_ALLOY
        }

        return CarBlueprint(
            style = CarBodyStyle.GOL99,
            wheelStyle = wStyle,
            wheelRadius = WHEEL_RADIUS,
            wheelWidth = WHEEL_WIDTH,
            wheelTrackX = WHEEL_TRACK_X,
            frontAxleZ = FRONT_AXLE_Z,
            rearAxleZ = REAR_AXLE_Z,
            roofY = ROOF_Y,
            hoodY = 0.875f,
            lengthZ = 3.84f
        )
    }

    private fun hoodSurfaceY(z: Float, xAbs: Float): Float {
        val u = ((z - 0.75f) / (1.88f - 0.75f)).coerceIn(0f, 1f)
        val bulge = (1f - (xAbs / 0.84f).coerceIn(0f, 1f).pow(1.7f)) * 0.028f
        return 0.880f - 0.195f * u - 0.022f * u.pow(2f) + bulge
    }

    private fun buildHoodGrid(): MeshData {
        val xsNorm = floatArrayOf(-1f, -0.74f, -0.40f, 0f, 0.40f, 0.74f, 1f)
        val zSteps = 7
        val grid = ArrayList<List<FloatArray>>(zSteps + 2)
        for (zi in 0..zSteps) {
            val u = zi.toFloat() / zSteps
            val zBase = 0.75f + (1.87f - 0.75f) * u
            grid.add(xsNorm.map { xn ->
                val x = xn * (halfWidthAtZ(zBase) - 0.004f)
                floatArrayOf(x, hoodSurfaceY(zBase, abs(x)), zBase - abs(x) * 0.055f)
            })
        }
        grid.add(xsNorm.map { xn ->
            val x = xn * (halfWidthAtZ(1.88f) - 0.008f)
            floatArrayOf(x, hoodSurfaceY(1.88f, abs(x)) - 0.050f, 1.89f - abs(x) * 0.065f)
        })
        return MeshBuilder.createSmoothGrid(grid, outX = 0f, outY = 0.9f, outZ = 0.4f, creaseRow = zSteps)
    }

    private fun buildFrontBumperPanel(): MeshData {
        val xs = floatArrayOf(-0.825f, -0.56f, -0.28f, 0f, 0.28f, 0.56f, 0.825f)
        val ys = floatArrayOf(0.24f, 0.38f, 0.54f, 0.70f)
        val grid = ys.mapIndexed { yi, y ->
            val zBase = 1.925f - yi * 0.022f
            xs.map { x ->
                val wrap = (abs(x) / 0.84f).pow(2.2f) * 0.140f
                floatArrayOf(x, y, zBase - wrap)
            }
        }
        return MeshBuilder.createSmoothGrid(grid, outX = 0f, outY = 0.1f, outZ = 1f)
    }

    private fun beltYAtZ(z: Float): Float = when {
        z >= 0.75f -> 0.880f - 0.195f * ((z - 0.75f) / (1.88f - 0.75f)).coerceIn(0f, 1f)
        else -> 0.880f + 0.055f * ((0.75f - z) / (0.75f - (-1.72f))).coerceIn(0f, 1f)
    }

    private fun halfWidthAtZ(z: Float): Float = when {
        z >= 1.46f -> 0.868f - 0.048f * ((z - 1.46f) / 0.42f).coerceIn(0f, 1f)
        z <= -1.44f -> 0.868f - 0.044f * ((-1.44f - z) / 0.42f).coerceIn(0f, 1f)
        else -> 0.868f
    }

    private fun buildSideBodyGrid(side: Float): MeshData {
        val stations = listOf(
            1.86f to 0.26f,
            1.60f to 0.25f,
            1.50f to 0.55f,
            1.38f to 0.67f,
            1.21f to 0.70f,
            1.04f to 0.67f,
            0.92f to 0.55f,
            0.82f to 0.24f,
            0.28f to 0.23f,
            -0.24f to 0.23f,
            -0.82f to 0.24f,
            -0.92f to 0.55f,
            -1.04f to 0.67f,
            -1.21f to 0.70f,
            -1.38f to 0.67f,
            -1.50f to 0.55f,
            -1.60f to 0.26f,
            -1.84f to 0.29f
        )
        val grid = Array(4) { ArrayList<FloatArray>(stations.size) }
        for ((z, botY) in stations) {
            val beltY = beltYAtZ(z)
            val hw = halfWidthAtZ(z)
            val creaseY = max(botY + 0.04f, beltY - 0.16f)
            val midY = botY + (creaseY - botY) * 0.52f
            grid[0].add(floatArrayOf(side * (hw - 0.025f), botY, z))
            grid[1].add(floatArrayOf(side * (hw + 0.014f), midY, z))
            grid[2].add(floatArrayOf(side * (hw + 0.028f), creaseY, z))
            grid[3].add(floatArrayOf(side * (hw - 0.010f), beltY, z))
        }
        return MeshBuilder.createSmoothGrid(grid.toList(), outX = side, outY = 0f, outZ = 0f, creaseRow = 2)
    }

    private fun buildWheelArchLip(side: Float, isFront: Boolean, flare: Float): MeshData {
        val pts = if (isFront) {
            listOf(
                1.56f to 0.26f, 1.50f to 0.55f, 1.38f to 0.67f,
                1.21f to 0.70f, 1.04f to 0.67f, 0.92f to 0.55f, 0.84f to 0.25f
            )
        } else {
            listOf(
                -0.84f to 0.25f, -0.92f to 0.55f, -1.04f to 0.67f,
                -1.21f to 0.70f, -1.38f to 0.67f, -1.50f to 0.55f, -1.56f to 0.27f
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
        val xs = floatArrayOf(-0.825f, -0.50f, 0f, 0.50f, 0.825f)
        val grid = listOf(
            xs.map { x -> floatArrayOf(x * 0.99f, 0.36f, -1.835f + abs(x) * 0.04f) },
            xs.map { x -> floatArrayOf(x * 0.985f, 0.68f, -1.845f + abs(x) * 0.04f) },
            xs.map { x -> floatArrayOf(x * 0.985f, 0.935f, -1.725f + abs(x) * 0.035f) }
        )
        return MeshBuilder.createSmoothGrid(grid, outX = 0f, outY = 0.18f, outZ = -1f)
    }
}
