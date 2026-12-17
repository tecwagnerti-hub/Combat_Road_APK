package com.example.combatroad.gl

import com.example.combatroad.game.Catalog
import com.example.combatroad.model.CarBodyStyle
import com.example.combatroad.model.CarSpec
import com.example.combatroad.model.KombiSkin
import kotlin.math.*

/**
 * High-fidelity VW Kombi T1 Samba / Custom Widebody 3D geometry generator:
 * - Authentic sculpted rounded front nose with raised V-panel ridge, central 3D VW emblem, and split Safari windshield
 * - Real front & rear wheel arch cutouts with dark wheelhouse liners and widebody fender flares
 * - Samba 23-window curved roof skylights on classic/custom skins; clean solid roof on Race-Taxi #5, Kombosa Matte, & Futurista
 * - Distinct skin builds matching every reference image:
 *   * RACE_TAXI_5: Gunmetal upper + racing white lower + orange pinstripe + #5 door roundels + amber fogs + rear spoiler
 *   * KOMBOSA_MATTE: Matte stealth black + high-contrast chrome arches/bumpers/skirts + LED Halo lights + "KOMBOSA" yellow plate
 *   * MAQUINA_MISTERIOS: Turquoise & lime Mystery Machine with conformal side graphics, wood-slat roof rack, front spare + flower wheels
 *   * FUTURISTA_AZUL: Pearl white & royal blue with glowing cyan LED accent strips on V-nose, splitter & side beltline
 *   * CEREJA_TUNER / MARTINI_WIDE / SAIA_BLUSA_AZUL: Classic lowered two-tone Samba widebody w/ roof wing & boxer exhausts
 */
object KombiGeometry {

    private const val FRONT_AXLE_Z = 1.32f
    private const val REAR_AXLE_Z = -1.32f
    private const val WHEEL_RADIUS = 0.35f
    private const val WHEEL_WIDTH = 0.285f
    private const val WHEEL_TRACK_X = 0.875f
    private const val ROOF_Y = 1.76f

    fun assembleKombi(
        spec: CarSpec,
        bodyParts: MutableList<MeshData>,
        trimParts: MutableList<MeshData>,
        headParts: MutableList<MeshData>,
        tailParts: MutableList<MeshData>,
        chromeParts: MutableList<MeshData>,
        amberParts: MutableList<MeshData>,
        extraDecals: MutableList<Pair<Int, MeshData>>
    ): CarBlueprint {
        val skin = Catalog.getKombiSkin(spec)
        val isRaceTaxi = skin == KombiSkin.RACE_TAXI_5
        val isKombosa = skin == KombiSkin.KOMBOSA_MATTE
        val isMystery = skin == KombiSkin.MAQUINA_MISTERIOS
        val isFuturista = skin == KombiSkin.FUTURISTA_AZUL
        val hasSkylights = skin in listOf(
            KombiSkin.CEREJA_TUNER, KombiSkin.MAQUINA_MISTERIOS,
            KombiSkin.MARTINI_WIDE, KombiSkin.SAIA_BLUSA_AZUL
        )

        val p = spec.primaryHex
        val s = spec.secondaryHex
        val a = spec.accentHex
        val glass = 0xFF132032.toInt()
        val darkTrim = 0xFF151922.toInt()
        val wheelWellDark = 0xFF0A0D12.toInt()
        val chrome = 0xFFDCE6F0.toInt()
        val redTail = 0xFFEF4444.toInt()
        val cyanLed = 0xFF22D3EE.toInt()
        val blueFut = 0xFF1D4ED8.toInt()
        val limeGreen = 0xFF84CC16.toInt()

        val upperCol = when {
            isRaceTaxi -> 0xFF475569.toInt() // Gunmetal Porsche upper
            isKombosa -> p
            isMystery -> 0xFF06B6D4.toInt()
            isFuturista -> 0xFFF1F5F9.toInt()
            skin == KombiSkin.SAIA_BLUSA_AZUL -> 0xFFF8FAFC.toInt()
            skin == KombiSkin.CEREJA_TUNER -> p
            else -> 0xFFF8FAFC.toInt()
        }
        val lowerCol = when {
            isRaceTaxi -> 0xFFF8FAFC.toInt() // Racing white lower
            isKombosa -> p
            isMystery -> 0xFF06B6D4.toInt()
            isFuturista -> blueFut
            else -> p
        }
        val archCol = when {
            isKombosa -> chrome
            isRaceTaxi -> 0xFF475569.toInt()
            isMystery -> limeGreen
            else -> s
        }

        val c = CarMeshCollector(bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts, p, darkTrim, chrome)

        // 1. Dark Inset Underbody Tub + 4 Wheelhouse Liners (zero corner protrusion through curved nose)
        c.addTrim(
            MeshBuilder.createSlopedUnderbodyTub(
                width = 1.54f, yBottom = 0.27f,
                zRear = -1.92f, yRearTop = 0.89f, zRearTop = -1.78f,
                yBeltMid = 0.90f, zCowl = 1.70f, yCowlTop = 0.90f,
                zFront = 1.92f, yFrontTop = 0.88f, topTaperX = 0.10f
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

        // 2. Sculpted Kombi Lower Side Panels + Widebody Wheel Arches + Air Louvers
        for (side in floatArrayOf(-1f, 1f)) {
            c.addBody(buildLowerSideGrid(side), lowerCol)
            c.addBody(buildWheelArchLip(side, isFront = true), archCol)
            c.addBody(buildWheelArchLip(side, isFront = false), archCol)

            // Side widebody rocker skirts (chrome on Kombosa Matte, dark/painted otherwise)
            val skirtCol = if (isKombosa) chrome else if (isFuturista) darkTrim else s
            c.addChrome(MeshBuilder.createBox(0.09f, 0.11f, 1.82f), skirtCol, tx = side * 0.92f, ty = 0.25f, tz = 0.0f)

            // Beltline dividing molding / LED strip
            when {
                isRaceTaxi -> {
                    c.addBody(MeshBuilder.createBox(0.032f, 0.048f, 4.10f), 0xFFF97316.toInt(), tx = side * 0.928f, ty = 0.98f, tz = 0.0f)
                }
                isFuturista -> {
                    c.addHead(MeshBuilder.createBox(0.034f, 0.032f, 4.06f), cyanLed, tx = side * 0.928f, ty = 0.98f, tz = 0.0f)
                }
                else -> {
                    c.addChrome(MeshBuilder.createBox(0.028f, 0.032f, 4.06f), if (isKombosa) chrome else 0xFFE2E8F0.toInt(), tx = side * 0.925f, ty = 0.98f, tz = 0.0f)
                }
            }

            // Rear side air-cooling intake louvers (aletas)
            for (louver in 0..3) {
                c.addTrim(MeshBuilder.createBox(0.03f, 0.16f, 0.028f), darkTrim, tx = side * 0.918f, ty = 0.84f, tz = -1.66f - louver * 0.06f)
            }

            // Door handles & Kombi wing mirrors
            c.addChrome(MeshBuilder.createBox(0.03f, 0.032f, 0.12f), chrome, tx = side * 0.928f, ty = 0.88f, tz = 1.02f)
            c.addChrome(MeshBuilder.createCylinder(0.014f, 0.014f, 0.16f, 8), if (isKombosa) chrome else darkTrim, tx = side * 0.94f, ty = 1.18f, tz = 1.62f, rz = -side * 0.42f)
            c.addChrome(MeshBuilder.createBox(0.09f, 0.14f, 0.06f), if (isKombosa) chrome else darkTrim, tx = side * 1.01f, ty = 1.24f, tz = 1.64f)
        }

        // 3. Upper Window Greenhouse + Curved Painted T1 Roof + Safari Split Bar + Samba Skylights
        CabinBuilder.assembleCabin(
            CabinSpec(
                zFrontBot = 2.00f, yFrontBot = 1.00f, wFrontBot = 0.855f,
                zFrontTop = 1.80f, yFrontTop = 1.61f, wFrontTop = 0.745f,
                zRearBot = -1.98f, yRearBot = 0.99f, wRearBot = 0.855f,
                zRearTop = -1.84f, yRearTop = 1.61f, wRearTop = 0.745f,
                midRoofZ = 0f, midRoofY = 1.685f, midRoofW = 0.770f,
                midBeltZ = 0f, midBeltY = 0.99f, midBeltW = 0.888f,
                roofCrownY = 0.075f,
                windshieldCrownZ = 0.075f,
                rearGlassCrownZ = 0.045f,
                aPillarWidthZ = 0.068f,
                cPillarBotWidthZ = 0.130f,
                cPillarTopWidthZ = 0.110f,
                extraSidePostsZ = listOf(0.86f, 0.02f, -0.86f),
                extraSidePostWidthZ = 0.062f,
                hasCenterWindshieldBar = true,
                roofColor = upperCol,
                pillarColor = upperCol,
                trimColor = darkTrim,
                chromeColor = chrome,
                useChromeBeltTrim = isKombosa,
                skylightOffsetsZ = if (hasSkylights) listOf(0.46f, -0.42f, -1.30f) else emptyList(),
                skylightLengthZ = 0.54f
            ),
            c
        )

        // 4. Sculpted Front V-Nose + Windshield Cowl Shelf + Central 3D VW Emblem + Curved Flush Headlights
        c.addBody(buildFrontNosePanel(), lowerCol)
        c.addBody(MeshBuilder.createTaperedBox(1.68f, 0.06f, 0.24f, 0.94f, 0.92f), lowerCol, ty = 0.972f, tz = 1.96f, rx = 0.08f)
        c.addBody(MeshBuilder.createTaperedBox(1.68f, 0.06f, 0.22f, 0.94f, 0.92f), lowerCol, ty = 0.972f, tz = -1.96f)
        // Raised sculpted V-panel hugging the exact curvature of frontNoseZAt(x, y) without crossing turn signals
        for (side in floatArrayOf(-1f, 1f)) {
            val vCol = if (isFuturista) cyanLed else if (isRaceTaxi) upperCol else if (isKombosa) darkTrim else upperCol
            val vMesh = buildCurvedVNoseBar(side)
            if (isFuturista) {
                c.addHead(vMesh, cyanLed)
            } else {
                c.addBody(vMesh, vCol)
            }
        }
        // Central 3D Circular VW Emblem
        val emblemCol = if (isKombosa || isFuturista) chrome else 0xFFE2E8F0.toInt()
        val emblemZ = frontNoseZAt(0f, 0.72f) + 0.015f
        c.addChrome(MeshBuilder.createCylinder(0.155f, 0.155f, 0.045f, 16), emblemCol, ty = 0.72f, tz = emblemZ, rx = PI.toFloat() * 0.5f)
        c.addTrim(MeshBuilder.createCylinder(0.128f, 0.128f, 0.052f, 16), if (isKombosa) darkTrim else lowerCol, ty = 0.72f, tz = emblemZ + 0.002f, rx = PI.toFloat() * 0.5f)
        c.addChrome(MeshBuilder.createBox(0.032f, 0.19f, 0.058f), emblemCol, tx = -0.048f, ty = 0.72f, tz = emblemZ + 0.007f, rz = -0.26f)
        c.addChrome(MeshBuilder.createBox(0.032f, 0.19f, 0.058f), emblemCol, tx = 0.048f, ty = 0.72f, tz = emblemZ + 0.007f, rz = 0.26f)

        // Round Kombi Headlights (deep chrome buckets embedded into curved nose + angled with nose tangent!)
        for (side in floatArrayOf(-1f, 1f)) {
            val hx = side * 0.63f
            val hy = 0.58f
            val hzBase = frontNoseZAt(0.63f, hy)
            val yaw = side * 0.18f
            val sinY = sin(yaw)
            val cosY = cos(yaw)

            c.addChrome(
                MeshBuilder.createCylinder(0.135f, 0.135f, 0.095f, 16),
                if (isKombosa) chrome else 0xFFE2E8F0.toInt(),
                tx = hx + sinY * 0.012f, ty = hy, tz = hzBase + cosY * 0.012f,
                rx = PI.toFloat() * 0.5f, ry = yaw
            )
            if (isKombosa || isFuturista) {
                c.addHead(
                    MeshBuilder.createCylinder(0.112f, 0.112f, 0.040f, 16),
                    cyanLed,
                    tx = hx + sinY * 0.044f, ty = hy, tz = hzBase + cosY * 0.044f,
                    rx = PI.toFloat() * 0.5f, ry = yaw
                )
                c.addTrim(
                    MeshBuilder.createCylinder(0.072f, 0.072f, 0.048f, 12),
                    darkTrim,
                    tx = hx + sinY * 0.047f, ty = hy, tz = hzBase + cosY * 0.047f,
                    rx = PI.toFloat() * 0.5f, ry = yaw
                )
            } else {
                c.addHead(
                    MeshBuilder.createCylinder(0.108f, 0.108f, 0.040f, 16),
                    0xFFFFF8DC.toInt(),
                    tx = hx + sinY * 0.044f, ty = hy, tz = hzBase + cosY * 0.044f,
                    rx = PI.toFloat() * 0.5f, ry = yaw
                )
            }

            // Amber bullet turn indicators flush on curved front corner above headlights
            val sx = side * 0.68f
            val sy = 0.825f
            val szBase = frontNoseZAt(0.68f, sy)
            val sYaw = side * 0.20f
            c.addTrim(
                MeshBuilder.createCylinder(0.052f, 0.052f, 0.055f, 10),
                darkTrim,
                tx = sx + sin(sYaw) * 0.004f, ty = sy, tz = szBase + cos(sYaw) * 0.004f,
                rx = PI.toFloat() * 0.5f, ry = sYaw
            )
            c.addAmber(
                MeshBuilder.createCylinder(0.042f, 0.042f, 0.040f, 10),
                0xFFF59E0B.toInt(),
                tx = sx + sin(sYaw) * 0.024f, ty = sy, tz = szBase + cos(sYaw) * 0.024f,
                rx = PI.toFloat() * 0.5f, ry = sYaw
            )
        }

        // Front & Rear Wraparound Bumpers + Race-Taxi Amber Fogs + Futurista LED Splitter
        val bumperCol = if (isKombosa) chrome else if (isRaceTaxi) darkTrim else 0xFFE2E8F0.toInt()
        c.addChrome(MeshBuilder.createBox(1.84f, 0.13f, 0.13f), bumperCol, ty = 0.34f, tz = 2.13f)
        c.addChrome(MeshBuilder.createBox(1.84f, 0.13f, 0.13f), bumperCol, ty = 0.34f, tz = -2.13f)
        for (side in floatArrayOf(-1f, 1f)) {
            c.addChrome(MeshBuilder.createBox(0.09f, 0.125f, 0.22f), bumperCol, tx = side * 0.89f, ty = 0.34f, tz = 2.04f)
            c.addChrome(MeshBuilder.createBox(0.09f, 0.125f, 0.22f), bumperCol, tx = side * 0.89f, ty = 0.34f, tz = -2.04f)
        }
        if (isRaceTaxi) {
            for (side in floatArrayOf(-1f, 1f)) {
                c.addAmber(MeshBuilder.createCylinder(0.068f, 0.068f, 0.06f, 12), 0xFFF59E0B.toInt(), tx = side * 0.34f, ty = 0.44f, tz = 2.15f, rx = PI.toFloat() * 0.5f)
            }
        }
        if (isFuturista) {
            c.addTrim(MeshBuilder.createBox(1.88f, 0.06f, 0.22f), darkTrim, ty = 0.21f, tz = 2.12f)
            c.addHead(MeshBuilder.createBox(1.84f, 0.025f, 0.04f), cyanLed, ty = 0.215f, tz = 2.225f)
        }

        // 5. Rear Fascia: Rear Engine Decklid, Taillights (Continuous LED on Kombosa/Futurista), & Dual Exhausts
        c.addBody(buildRearTailPanel(), lowerCol)
        c.addTrim(MeshBuilder.createBox(0.98f, 0.34f, 0.05f), darkTrim, ty = 0.66f, tz = -2.09f)
        if (isKombosa || isFuturista) {
            // Full-width modern glowing LED taillight bar
            c.addTail(MeshBuilder.createBox(1.64f, 0.065f, 0.05f), redTail, ty = 0.72f, tz = -2.115f)
        } else {
            for (side in floatArrayOf(-1f, 1f)) {
                val rYaw = -side * 0.10f
                val tBaseZ = -2.08f + (0.72f / 0.88f).pow(2.1f) * 0.08f
                c.addTrim(MeshBuilder.createBox(0.17f, 0.24f, 0.06f), darkTrim, tx = side * 0.72f, ty = 0.64f, tz = tBaseZ - 0.015f, ry = rYaw)
                c.addTail(MeshBuilder.createBox(0.135f, 0.21f, 0.05f), redTail, tx = side * 0.72f - sin(rYaw) * 0.025f, ty = 0.64f, tz = tBaseZ - cos(rYaw) * 0.025f - 0.015f, ry = rYaw)
            }
        }
        // Dual chrome exhaust pipes (central twin on Kombosa Matte, standard outer on others)
        val exSpan = if (isKombosa) 0.14f else 0.52f
        for (side in floatArrayOf(-1f, 1f)) {
            c.addChrome(MeshBuilder.createCylinder(0.048f, 0.048f, 0.22f, 10), chrome, tx = side * exSpan, ty = 0.24f, tz = -2.16f, rx = PI.toFloat() * 0.5f)
        }

        // 6. Skin-Specific Roof Accessories & Conformal Decals
        when {
            isMystery -> {
                // Wood-slat classic roof rack
                c.addTrim(MeshBuilder.createBox(1.24f, 0.07f, 1.88f), chrome, ty = ROOF_Y + 0.04f, tz = -0.30f)
                for (rxPos in floatArrayOf(-0.44f, -0.22f, 0f, 0.22f, 0.44f)) {
                    c.addTrim(MeshBuilder.createBox(0.06f, 0.025f, 1.78f), 0xFF92400E.toInt(), tx = rxPos, ty = ROOF_Y + 0.055f, tz = -0.30f)
                }
                // Front nose Mystery spare wheel cover
                c.addTrim(MeshBuilder.createCylinder(0.24f, 0.24f, 0.10f, 14), limeGreen, ty = 0.68f, tz = 2.16f, rx = PI.toFloat() * 0.5f)
                // Conformal Mystery Machine side graphic decals (6)
                extraDecals.add(6 to MeshBuilder.merge(listOf(makeSidePanelQuad(-1f, 0.34f, 0.96f, 1.56f, -1.56f, 0.922f), makeSidePanelQuad(1f, 0.34f, 0.96f, 1.56f, -1.56f, 0.922f))))
            }
            isRaceTaxi -> {
                // Large motorsport roof spoiler + #5 roundels on both doors (7)
                c.addBody(MeshBuilder.createTaperedBox(1.56f, 0.07f, 0.32f, 0.92f, 0.88f), upperCol, ty = ROOF_Y + 0.08f, tz = -1.94f, rx = -0.10f)
                for (side in floatArrayOf(-1f, 1f)) {
                    c.addBody(MeshBuilder.createBox(0.045f, 0.18f, 0.34f), 0xFFF97316.toInt(), tx = side * 0.77f, ty = ROOF_Y + 0.06f, tz = -1.94f)
                }
                extraDecals.add(7 to MeshBuilder.merge(listOf(makeSidePanelQuad(-1f, 0.42f, 0.94f, 1.18f, 0.58f, 0.924f), makeSidePanelQuad(1f, 0.42f, 0.94f, 1.18f, 0.58f, 0.924f))))
            }
            isKombosa -> {
                // Signature yellow "KOMBOSA" license plate on rear deck (9)
                val plate = MeshBuilder.transformMesh(MeshBuilder.createPlaneXY(0.46f, 0.15f), ty = 0.56f, tz = -2.14f, ry = PI.toFloat())
                extraDecals.add(9 to plate)
            }
            else -> {
                // Widebody rear roof wing
                c.addBody(MeshBuilder.createTaperedBox(1.54f, 0.065f, 0.28f, 0.92f, 0.88f), archCol, ty = ROOF_Y + 0.07f, tz = -1.92f, rx = -0.08f)
            }
        }

        if (!isKombosa) {
            val frontPlate = MeshBuilder.transformMesh(MeshBuilder.createPlaneXY(0.44f, 0.145f), ty = 0.34f, tz = 2.215f)
            val rearPlate = MeshBuilder.transformMesh(MeshBuilder.createPlaneXY(0.42f, 0.14f), ty = 0.56f, tz = -2.13f, ry = PI.toFloat())
            extraDecals.add(5 to MeshBuilder.merge(listOf(frontPlate, rearPlate)))
        }

        val wStyle = when {
            isMystery -> WheelStyle.MYSTERY_FLOWER
            isRaceTaxi || skin == KombiSkin.CEREJA_TUNER || skin == KombiSkin.MARTINI_WIDE -> WheelStyle.DEEP_DISH
            isKombosa -> WheelStyle.FORGED_SPOKE
            isFuturista -> WheelStyle.RACING_ALLOY
            else -> WheelStyle.WHITEWALL
        }

        return CarBlueprint(
            style = CarBodyStyle.KOMBI,
            wheelStyle = wStyle,
            wheelRadius = WHEEL_RADIUS,
            wheelWidth = WHEEL_WIDTH,
            wheelTrackX = WHEEL_TRACK_X,
            frontAxleZ = FRONT_AXLE_Z,
            rearAxleZ = REAR_AXLE_Z,
            roofY = ROOF_Y,
            hoodY = 0.98f,
            lengthZ = 4.30f
        )
    }

    private fun makeSidePanelQuad(side: Float, yBot: Float, yTop: Float, zFront: Float, zBack: Float, xOff: Float): MeshData {
        val x = side * xOff
        val verts = if (side > 0f) {
            floatArrayOf(
                x, yBot, zFront, side, 0f, 0f, 0f, 1f,
                x, yBot, zBack,  side, 0f, 0f, 1f, 1f,
                x, yTop, zBack,  side, 0f, 0f, 1f, 0f,
                x, yTop, zFront, side, 0f, 0f, 0f, 0f
            )
        } else {
            floatArrayOf(
                x, yBot, zBack,  side, 0f, 0f, 0f, 1f,
                x, yBot, zFront, side, 0f, 0f, 1f, 1f,
                x, yTop, zFront, side, 0f, 0f, 1f, 0f,
                x, yTop, zBack,  side, 0f, 0f, 0f, 0f
            )
        }
        return MeshData(verts, intArrayOf(0, 1, 2, 0, 2, 3))
    }

    private fun halfWidthAtZ(z: Float): Float = when {
        z >= 1.70f -> 0.90f - 0.045f * ((z - 1.70f) / 0.42f).coerceIn(0f, 1f)
        z <= -1.70f -> 0.90f - 0.035f * ((-1.70f - z) / 0.42f).coerceIn(0f, 1f)
        else -> 0.90f
    }

    private fun buildLowerSideGrid(side: Float): MeshData {
        val stations = listOf(
            2.10f to 0.28f,
            1.80f to 0.26f,
            1.70f to 0.56f,
            1.56f to 0.675f,
            1.32f to 0.695f,
            1.08f to 0.675f,
            0.94f to 0.56f,
            0.84f to 0.25f,
            0.28f to 0.24f,
            -0.28f to 0.24f,
            -0.84f to 0.25f,
            -0.94f to 0.56f,
            -1.08f to 0.675f,
            -1.32f to 0.695f,
            -1.56f to 0.675f,
            -1.70f to 0.56f,
            -1.80f to 0.26f,
            -2.08f to 0.28f
        )
        val grid = Array(4) { ArrayList<FloatArray>(stations.size) }
        for ((z, botY) in stations) {
            val beltY = 0.99f
            val hw = halfWidthAtZ(z)
            val creaseY = max(botY + 0.05f, 0.78f)
            val midY = botY + (creaseY - botY) * 0.52f
            grid[0].add(floatArrayOf(side * (hw - 0.025f), botY, z))
            grid[1].add(floatArrayOf(side * (hw + 0.015f), midY, z))
            grid[2].add(floatArrayOf(side * (hw + 0.022f), creaseY, z))
            grid[3].add(floatArrayOf(side * (hw - 0.012f), beltY, z))
        }
        return MeshBuilder.createSmoothGrid(grid.toList(), outX = side, outY = 0f, outZ = 0f, creaseRow = 2)
    }

    private fun buildWheelArchLip(side: Float, isFront: Boolean): MeshData {
        val pts = if (isFront) {
            listOf(
                1.76f to 0.26f, 1.70f to 0.56f, 1.56f to 0.675f,
                1.32f to 0.695f, 1.08f to 0.675f, 0.94f to 0.56f, 0.88f to 0.26f
            )
        } else {
            listOf(
                -0.88f to 0.26f, -0.94f to 0.56f, -1.08f to 0.675f,
                -1.32f to 0.695f, -1.56f to 0.675f, -1.70f to 0.56f, -1.76f to 0.26f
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
            grid[1].add(floatArrayOf(side * (hw + 0.058f), (y + oy) * 0.5f, (z + oz) * 0.5f))
            grid[2].add(floatArrayOf(side * (hw + 0.010f), oy, oz))
        }
        return MeshBuilder.createSmoothGrid(grid, outX = side, outY = 0.1f, outZ = 0f)
    }

    private fun frontNoseZAt(xAbs: Float, y: Float): Float {
        val uY = ((y - 0.30f) / (1.01f - 0.30f)).coerceIn(0f, 1f)
        val curveZ = 2.10f + (1f - uY * 0.22f) * 0.03f
        val wrap = (xAbs / 0.88f).coerceIn(0f, 1f).pow(2.1f) * 0.12f
        return curveZ - wrap
    }

    private fun buildCurvedVNoseBar(side: Float): MeshData {
        // Curved raised V-panel ribbon starting at center bottom (0, 0.48) and sweeping out to (side*0.56, 0.94)
        val steps = 6
        val halfThick = 0.024f
        val grid = ArrayList<List<FloatArray>>(steps + 1)
        for (i in 0..steps) {
            val u = i / steps.toFloat()
            val x = side * (0.56f * u)
            val yBot = 0.46f + 0.44f * u
            val yTop = yBot + 0.048f
            val zSurf = frontNoseZAt(abs(x), (yBot + yTop) * 0.5f) + 0.018f
            grid.add(
                listOf(
                    floatArrayOf(x, yBot, zSurf),
                    floatArrayOf(x, yTop, zSurf)
                )
            )
        }
        return MeshBuilder.createSmoothGrid(grid, outX = 0f, outY = 0.1f, outZ = 1f)
    }

    private fun buildFrontNosePanel(): MeshData {
        val xs = floatArrayOf(-0.875f, -0.58f, -0.28f, 0f, 0.28f, 0.58f, 0.875f)
        val ys = floatArrayOf(0.28f, 0.54f, 0.80f, 1.01f)
        val grid = ys.map { y ->
            xs.map { x ->
                floatArrayOf(x, y, frontNoseZAt(abs(x), y))
            }
        }
        return MeshBuilder.createSmoothGrid(grid, outX = 0f, outY = 0.05f, outZ = 1f)
    }

    private fun buildRearTailPanel(): MeshData {
        val xs = floatArrayOf(-0.875f, -0.56f, 0f, 0.56f, 0.875f)
        val ys = floatArrayOf(0.30f, 0.66f, 0.99f)
        val grid = ys.map { y ->
            xs.map { x ->
                val wrap = (abs(x) / 0.88f).coerceIn(0f, 1f).pow(2.1f) * 0.08f
                floatArrayOf(x, y, -2.08f + wrap)
            }
        }
        return MeshBuilder.createSmoothGrid(grid, outX = 0f, outY = 0.05f, outZ = -1f)
    }
}
