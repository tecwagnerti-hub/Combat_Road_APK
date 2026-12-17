package com.example.combatroad.gl

import kotlin.math.*

data class CabinSpec(
    val zFrontBot: Float,
    val yFrontBot: Float,
    val wFrontBot: Float,
    val zFrontTop: Float,
    val yFrontTop: Float,
    val wFrontTop: Float,
    val zRearBot: Float,
    val yRearBot: Float,
    val wRearBot: Float,
    val zRearTop: Float,
    val yRearTop: Float,
    val wRearTop: Float,
    val midRoofZ: Float = (zFrontTop + zRearTop) * 0.5f,
    val midRoofY: Float = max(yFrontTop, yRearTop) + 0.025f,
    val midRoofW: Float = max(wFrontTop, wRearTop) + 0.015f,
    val midBeltZ: Float = (zFrontBot + zRearBot) * 0.5f,
    val midBeltY: Float = (yFrontBot + yRearBot) * 0.5f,
    val midBeltW: Float = max(wFrontBot, wRearBot) + 0.015f,
    val roofCrownY: Float = 0.028f,
    val windshieldCrownZ: Float = 0.036f,
    val rearGlassCrownZ: Float = 0.026f,
    val aPillarWidthZ: Float = 0.056f,
    val bPillarZ: Float? = null,
    val bPillarWidthZ: Float = 0.068f,
    val bPillarIsChrome: Boolean = false,
    val cPillarBotWidthZ: Float = 0.145f,
    val cPillarTopWidthZ: Float = 0.115f,
    val extraSidePostsZ: List<Float> = emptyList(),
    val extraSidePostWidthZ: Float = 0.065f,
    val ventPostZ: Float? = null,
    val hasCenterWindshieldBar: Boolean = false,
    val roofColor: Int,
    val pillarColor: Int = roofColor,
    val bPillarColor: Int = 0xFF151922.toInt(),
    val trimColor: Int = 0xFF151922.toInt(),
    val chromeColor: Int = 0xFFD8E2EC.toInt(),
    val glassColor: Int = 0xFF132032.toInt(),
    val useChromeBeltTrim: Boolean = false,
    val skylightOffsetsZ: List<Float> = emptyList(),
    val skylightLengthZ: Float = 0.52f
)

/**
 * Generates watertight, symmetrical, zero-clipping automotive cabins (glass, roof, A/B/C pillars,
 * window sills, rain rails, and optional Samba skylights) from exact shared corner coordinates.
 */
object CabinBuilder {

    fun assembleCabin(
        spec: CabinSpec,
        c: CarMeshCollector,
        paintRoofAndPillars: Boolean = true,
        includeRearGlass: Boolean = true
    ) {
        val xsNorm = floatArrayOf(-1f, -0.68f, -0.34f, 0f, 0.34f, 0.68f, 1f)
        val glassInset = 0.020f

        fun roofWAtZ(z: Float): Float {
            return if (z >= spec.midRoofZ) {
                val u = ((z - spec.midRoofZ) / max(0.01f, spec.zFrontTop - spec.midRoofZ)).coerceIn(0f, 1f)
                spec.midRoofW + (spec.wFrontTop - spec.midRoofW) * u
            } else {
                val u = ((spec.midRoofZ - z) / max(0.01f, spec.midRoofZ - spec.zRearTop)).coerceIn(0f, 1f)
                spec.midRoofW + (spec.wRearTop - spec.midRoofW) * u
            }
        }

        fun roofEdgeYAtZ(z: Float): Float {
            return if (z >= spec.midRoofZ) {
                val u = ((z - spec.midRoofZ) / max(0.01f, spec.zFrontTop - spec.midRoofZ)).coerceIn(0f, 1f)
                spec.midRoofY + (spec.yFrontTop - spec.midRoofY) * u * u
            } else {
                val u = ((spec.midRoofZ - z) / max(0.01f, spec.midRoofZ - spec.zRearTop)).coerceIn(0f, 1f)
                spec.midRoofY + (spec.yRearTop - spec.midRoofY) * u * u
            }
        }

        fun beltWAtZ(z: Float): Float {
            return if (z >= spec.midBeltZ) {
                val u = ((z - spec.midBeltZ) / max(0.01f, spec.zFrontBot - spec.midBeltZ)).coerceIn(0f, 1f)
                spec.midBeltW + (spec.wFrontBot - spec.midBeltW) * u
            } else {
                val u = ((spec.midBeltZ - z) / max(0.01f, spec.midBeltZ - spec.zRearBot)).coerceIn(0f, 1f)
                spec.midBeltW + (spec.wRearBot - spec.midBeltW) * u
            }
        }

        fun beltYAtZ(z: Float): Float {
            return if (z >= spec.midBeltZ) {
                val u = ((z - spec.midBeltZ) / max(0.01f, spec.zFrontBot - spec.midBeltZ)).coerceIn(0f, 1f)
                spec.midBeltY + (spec.yFrontBot - spec.midBeltY) * u
            } else {
                val u = ((spec.midBeltZ - z) / max(0.01f, spec.midBeltZ - spec.zRearBot)).coerceIn(0f, 1f)
                spec.midBeltY + (spec.yRearBot - spec.midBeltY) * u
            }
        }

        // 1. Front Windshield (recessed cleanly behind A-pillars & roof brow, tucked into cowl)
        val frontGrid = ArrayList<List<FloatArray>>(4)
        for (ri in 0..3) {
            val t = ri / 3f
            val zBase = spec.zFrontBot + (spec.zFrontTop - spec.zFrontBot) * t - 0.016f
            val yBase = spec.yFrontBot + (spec.yFrontTop - spec.yFrontBot) * t - 0.018f * (1f - t)
            val wBase = (spec.wFrontBot + (spec.wFrontTop - spec.wFrontBot) * t) - glassInset
            frontGrid.add(xsNorm.map { xn ->
                val bow = (1f - xn * xn)
                val z = zBase + spec.windshieldCrownZ * bow
                val y = yBase + spec.roofCrownY * 0.45f * bow * t
                floatArrayOf(xn * wBase, y, z)
            })
        }
        c.addTrim(MeshBuilder.createSmoothGrid(frontGrid, outX = 0f, outY = 0.65f, outZ = 0.75f), spec.glassColor)

        // 2. Rear Window (recessed cleanly behind C-pillars & rear roof header, tucked into rear deck)
        if (includeRearGlass) {
            val rearGrid = ArrayList<List<FloatArray>>(4)
            for (ri in 0..3) {
                val t = ri / 3f
                val zBase = spec.zRearBot + (spec.zRearTop - spec.zRearBot) * t + 0.016f
                val yBase = spec.yRearBot + (spec.yRearTop - spec.yRearBot) * t - 0.018f * (1f - t)
                val wBase = (spec.wRearBot + (spec.wRearTop - spec.wRearBot) * t) - glassInset
                rearGrid.add(xsNorm.map { xn ->
                    val bow = (1f - xn * xn)
                    val z = zBase - spec.rearGlassCrownZ * bow
                    val y = yBase + spec.roofCrownY * 0.45f * bow * t
                    floatArrayOf(xn * wBase, y, z)
                })
            }
            c.addTrim(MeshBuilder.createSmoothGrid(rearGrid, outX = 0f, outY = 0.65f, outZ = -0.75f), spec.glassColor)
        }

        // 3. Left & Right Recessed Side Glass (strictly enclosed inside windshield/rear/roof bounds)
        val zRearGlassStart = spec.zRearBot + 0.055f
        val zFrontGlassEnd = spec.zFrontBot - 0.045f
        val sideZStations = listOf(
            zRearGlassStart,
            spec.zRearBot + (spec.zRearTop - spec.zRearBot) * 0.55f,
            spec.zRearTop,
            (spec.zRearTop + spec.midRoofZ) * 0.5f,
            spec.midRoofZ,
            (spec.midRoofZ + spec.zFrontTop) * 0.5f,
            spec.zFrontTop,
            spec.zFrontTop + (spec.zFrontBot - spec.zFrontTop) * 0.45f,
            zFrontGlassEnd
        )
        for (side in floatArrayOf(-1f, 1f)) {
            val sGrid = ArrayList<List<FloatArray>>(3)
            for (row in 0..2) {
                val fy = row / 2f
                val pts = sideZStations.map { z ->
                    val yBot = beltYAtZ(z)
                    val wBot = beltWAtZ(z) - glassInset
                    val (yTop, wTop) = when {
                        z > spec.zFrontTop -> {
                            val u = ((z - spec.zFrontTop) / max(0.01f, spec.zFrontBot - spec.zFrontTop)).coerceIn(0f, 1f)
                            (spec.yFrontTop + (spec.yFrontBot - spec.yFrontTop) * u) to
                                ((spec.wFrontTop + (spec.wFrontBot - spec.wFrontTop) * u) - glassInset)
                        }
                        z < spec.zRearTop -> {
                            val u = ((spec.zRearTop - z) / max(0.01f, spec.zRearTop - spec.zRearBot)).coerceIn(0f, 1f)
                            (spec.yRearTop + (spec.yRearBot - spec.yRearTop) * u) to
                                ((spec.wRearTop + (spec.wRearBot - spec.wRearTop) * u) - glassInset)
                        }
                        else -> roofEdgeYAtZ(z) to (roofWAtZ(z) - glassInset)
                    }
                    val y = yBot + (yTop - yBot) * fy - 0.01f * fy
                    val w = wBot + (wTop - wBot) * fy
                    floatArrayOf(side * w, y, z)
                }
                sGrid.add(pts)
            }
            c.addTrim(MeshBuilder.createSmoothGrid(sGrid, outX = side, outY = 0.25f, outZ = 0f), spec.glassColor)
        }

        // 4. Contoured Trapezoidal Dark Cabin Backing Core (strictly inset inside sloped A/C glass & roof!)
        val innerBotY = min(spec.yFrontBot, spec.yRearBot) - 0.05f
        val innerTopY = min(spec.yFrontTop, spec.yRearTop) - 0.055f
        val innerRearBotZ = if (includeRearGlass) (spec.zRearBot + 0.11f) else (spec.midRoofZ - 0.08f)
        val innerRearTopZ = if (includeRearGlass) (spec.zRearTop + 0.075f) else (spec.midRoofZ - 0.12f)
        val innerFrontBotZ = spec.zFrontBot - 0.11f
        val innerFrontTopZ = spec.zFrontTop - 0.075f
        val innerBotW = ((min(spec.wFrontBot, spec.wRearBot) - 0.085f) * 2f).coerceAtLeast(0.45f)
        val innerTopW = ((min(spec.wFrontTop, spec.wRearTop) - 0.085f) * 2f).coerceAtLeast(0.36f)
        val taperX = (1f - (innerTopW / innerBotW)).coerceIn(0f, 0.35f)
        if (innerFrontTopZ > innerRearTopZ + 0.08f && innerFrontBotZ > innerRearBotZ + 0.08f && innerTopY > innerBotY + 0.06f) {
            val linerPoly = listOf(
                innerFrontBotZ to innerBotY,
                innerFrontTopZ to innerTopY,
                innerRearTopZ to innerTopY,
                innerRearBotZ to innerBotY
            )
            c.addTrim(MeshBuilder.createExtrudedProfile(linerPoly, innerBotW, bevel = 0f, topTaperX = taperX), 0xFF0B111C.toInt())
        }

        // 5. Painted Arched Roof Panel + Crisp Sheet-Metal Thickness Rim
        val roofZs = floatArrayOf(
            spec.zRearTop - 0.01f,
            (spec.zRearTop + spec.midRoofZ) * 0.5f,
            spec.midRoofZ,
            (spec.midRoofZ + spec.zFrontTop) * 0.5f,
            spec.zFrontTop + 0.015f
        )
        val roofGrid = roofZs.map { z ->
            val w = roofWAtZ(z) + 0.010f
            val yEdge = roofEdgeYAtZ(z) + 0.010f
            xsNorm.map { xn ->
                val crown = (1f - xn * xn) * spec.roofCrownY
                floatArrayOf(xn * w, yEdge + crown, z)
            }
        }
        if (paintRoofAndPillars) {
            c.addBody(MeshBuilder.createSmoothGrid(roofGrid, outX = 0f, outY = 1f, outZ = 0f), spec.roofColor)
            // Roof front & rear header lip thickness
            val frontRimGrid = listOf(
                xsNorm.map { xn ->
                    val w = spec.wFrontTop + 0.010f
                    val crown = (1f - xn * xn) * spec.roofCrownY
                    val zBow = spec.zFrontTop + 0.015f + spec.windshieldCrownZ * 0.65f * (1f - xn * xn)
                    floatArrayOf(xn * w, spec.yFrontTop + 0.010f + crown, zBow)
                },
                xsNorm.map { xn ->
                    val w = spec.wFrontTop + 0.004f
                    val crown = (1f - xn * xn) * spec.roofCrownY
                    val zBow = spec.zFrontTop + 0.008f + spec.windshieldCrownZ * 0.65f * (1f - xn * xn)
                    floatArrayOf(xn * w, spec.yFrontTop - 0.022f + crown, zBow)
                }
            )
            c.addBody(MeshBuilder.createSmoothGrid(frontRimGrid, outX = 0f, outY = 0.2f, outZ = 1f), spec.roofColor)

            val rearRimGrid = listOf(
                xsNorm.map { xn ->
                    val w = spec.wRearTop + 0.010f
                    val crown = (1f - xn * xn) * spec.roofCrownY
                    val zBow = spec.zRearTop - 0.010f - spec.rearGlassCrownZ * 0.55f * (1f - xn * xn)
                    floatArrayOf(xn * w, spec.yRearTop + 0.010f + crown, zBow)
                },
                xsNorm.map { xn ->
                    val w = spec.wRearTop + 0.004f
                    val crown = (1f - xn * xn) * spec.roofCrownY
                    val zBow = spec.zRearTop - 0.004f - spec.rearGlassCrownZ * 0.55f * (1f - xn * xn)
                    floatArrayOf(xn * w, spec.yRearTop - 0.022f + crown, zBow)
                }
            )
            c.addBody(MeshBuilder.createSmoothGrid(rearRimGrid, outX = 0f, outY = 0.2f, outZ = -1f), spec.roofColor)
        }

        // Optional Samba Skylight Curved Windows along roof edges (flush above arched roof)
        if (spec.skylightOffsetsZ.isNotEmpty()) {
            for (side in floatArrayOf(-1f, 1f)) {
                for (sz in spec.skylightOffsetsZ) {
                    val rw = roofWAtZ(sz) + 0.010f
                    val baseY = roofEdgeYAtZ(sz) + 0.010f
                    val xnOut = 0.94f
                    val xnIn = 0.74f
                    val yOut = baseY + (1f - xnOut * xnOut) * spec.roofCrownY + 0.008f
                    val yIn = baseY + (1f - xnIn * xnIn) * spec.roofCrownY + 0.008f
                    val skyGrid = listOf(
                        listOf(
                            floatArrayOf(side * (rw * xnOut), yOut, sz - spec.skylightLengthZ * 0.5f),
                            floatArrayOf(side * (rw * xnOut), yOut, sz + spec.skylightLengthZ * 0.5f)
                        ),
                        listOf(
                            floatArrayOf(side * (rw * xnIn), yIn, sz - spec.skylightLengthZ * 0.5f),
                            floatArrayOf(side * (rw * xnIn), yIn, sz + spec.skylightLengthZ * 0.5f)
                        )
                    )
                    c.addTrim(MeshBuilder.createSmoothGrid(skyGrid, outX = side * 0.45f, outY = 0.9f, outZ = 0f), spec.glassColor)
                }
            }
        }

        // 6. Optional Center Split Windshield Bar (VW Kombi Safari windshield — flush with windshield curve!)
        if (spec.hasCenterWindshieldBar) {
            val barHalf = 0.025f
            val barGrid = (0..3).map { ri ->
                val t = ri / 3f
                val z = spec.zFrontBot + (spec.zFrontTop - spec.zFrontBot) * t - 0.008f + spec.windshieldCrownZ
                val y = spec.yFrontBot + (spec.yFrontTop - spec.yFrontBot) * t + spec.roofCrownY * 0.45f * t
                listOf(floatArrayOf(-barHalf, y, z), floatArrayOf(barHalf, y, z))
            }
            c.addBody(MeshBuilder.createSmoothGrid(barGrid, outX = 0f, outY = 0.65f, outZ = 0.75f), spec.pillarColor)
        }

        // 7. Exact Lofted Left & Right Pillars (Zero Euler twist, identical thickness on left/right!)
        for (side in floatArrayOf(-1f, 1f)) {
            // A-Pillar (sleek, flush with windshield corners)
            addLoftedPillar(
                c = c,
                side = side,
                wBot = spec.wFrontBot + 0.008f,
                yBot = spec.yFrontBot - 0.008f,
                zBotF = spec.zFrontBot + 0.006f,
                zBotB = spec.zFrontBot + 0.006f - spec.aPillarWidthZ,
                wTop = spec.wFrontTop + 0.008f,
                yTop = spec.yFrontTop + 0.008f,
                zTopF = spec.zFrontTop + 0.014f,
                zTopB = spec.zFrontTop + 0.014f - spec.aPillarWidthZ,
                inwardX = 0.044f,
                color = spec.pillarColor,
                isChrome = false
            )

            // C-Pillar (sleek tapered rear pillar — flush with rear glass & trunk/roof!)
            addLoftedPillar(
                c = c,
                side = side,
                wBot = spec.wRearBot + 0.008f,
                yBot = spec.yRearBot - 0.008f,
                zBotF = spec.zRearBot - 0.006f + spec.cPillarBotWidthZ,
                zBotB = spec.zRearBot - 0.006f,
                wTop = spec.wRearTop + 0.008f,
                yTop = spec.yRearTop + 0.008f,
                zTopF = spec.zRearTop - 0.010f + spec.cPillarTopWidthZ,
                zTopB = spec.zRearTop - 0.010f,
                inwardX = 0.052f,
                color = spec.pillarColor,
                isChrome = false
            )

            // B-Pillar (optional middle vertical pillar or chrome hardtop bar)
            spec.bPillarZ?.let { bz ->
                val hw = spec.bPillarWidthZ * 0.5f
                addLoftedPillar(
                    c = c,
                    side = side,
                    wBot = beltWAtZ(bz) + 0.006f,
                    yBot = beltYAtZ(bz) - 0.006f,
                    zBotF = bz + hw,
                    zBotB = bz - hw,
                    wTop = roofWAtZ(bz) + 0.006f,
                    yTop = roofEdgeYAtZ(bz) + 0.004f,
                    zTopF = bz + hw,
                    zTopB = bz - hw,
                    inwardX = 0.040f,
                    color = if (spec.bPillarIsChrome) spec.chromeColor else spec.bPillarColor,
                    isChrome = spec.bPillarIsChrome
                )
            }

            // Extra Side Window Posts (e.g. Kombi side windows)
            for (pz in spec.extraSidePostsZ) {
                val hw = spec.extraSidePostWidthZ * 0.5f
                addLoftedPillar(
                    c = c,
                    side = side,
                    wBot = beltWAtZ(pz) + 0.006f,
                    yBot = beltYAtZ(pz) - 0.006f,
                    zBotF = pz + hw,
                    zBotB = pz - hw,
                    wTop = roofWAtZ(pz) + 0.006f,
                    yTop = roofEdgeYAtZ(pz) + 0.004f,
                    zTopF = pz + hw,
                    zTopB = pz - hw,
                    inwardX = 0.038f,
                    color = spec.pillarColor,
                    isChrome = false
                )
            }

            // Optional slim chrome vent window divider (quebra-vento)
            spec.ventPostZ?.let { vz ->
                val hw = 0.011f
                addLoftedPillar(
                    c = c,
                    side = side,
                    wBot = beltWAtZ(vz) + 0.004f,
                    yBot = beltYAtZ(vz) - 0.004f,
                    zBotF = vz + hw,
                    zBotB = vz - hw,
                    wTop = roofWAtZ(vz) + 0.004f,
                    yTop = roofEdgeYAtZ(vz) + 0.002f,
                    zTopF = vz + hw,
                    zTopB = vz - hw,
                    inwardX = 0.030f,
                    color = spec.chromeColor,
                    isChrome = true
                )
            }

            // Lower Window Sill Molding + Upper Roof Drip Rail
            val sillGrid = listOf(
                listOf(
                    floatArrayOf(side * (spec.wRearBot + 0.008f), spec.yRearBot - 0.012f, spec.zRearBot),
                    floatArrayOf(side * (spec.midBeltW + 0.008f), spec.midBeltY - 0.012f, spec.midBeltZ),
                    floatArrayOf(side * (spec.wFrontBot + 0.008f), spec.yFrontBot - 0.012f, spec.zFrontBot)
                ),
                listOf(
                    floatArrayOf(side * (spec.wRearBot + 0.008f), spec.yRearBot + 0.014f, spec.zRearBot),
                    floatArrayOf(side * (spec.midBeltW + 0.008f), spec.midBeltY + 0.014f, spec.midBeltZ),
                    floatArrayOf(side * (spec.wFrontBot + 0.008f), spec.yFrontBot + 0.014f, spec.zFrontBot)
                )
            )
            val railGrid = listOf(
                listOf(
                    floatArrayOf(side * (spec.wRearTop + 0.010f), spec.yRearTop - 0.018f, spec.zRearTop - 0.01f),
                    floatArrayOf(side * (spec.midRoofW + 0.010f), spec.midRoofY - 0.018f, spec.midRoofZ),
                    floatArrayOf(side * (spec.wFrontTop + 0.010f), spec.yFrontTop - 0.018f, spec.zFrontTop + 0.01f)
                ),
                listOf(
                    floatArrayOf(side * (spec.wRearTop + 0.012f), spec.yRearTop + 0.012f, spec.zRearTop - 0.01f),
                    floatArrayOf(side * (spec.midRoofW + 0.012f), spec.midRoofY + 0.012f, spec.midRoofZ),
                    floatArrayOf(side * (spec.wFrontTop + 0.012f), spec.yFrontTop + 0.012f, spec.zFrontTop + 0.01f)
                )
            )
            val sillCol = if (spec.useChromeBeltTrim) spec.chromeColor else spec.trimColor
            if (spec.useChromeBeltTrim) {
                c.addChrome(MeshBuilder.createSmoothGrid(sillGrid, outX = side, outY = 0.1f, outZ = 0f), sillCol)
                c.addChrome(MeshBuilder.createSmoothGrid(railGrid, outX = side, outY = 0.1f, outZ = 0f), sillCol)
            } else {
                c.addTrim(MeshBuilder.createSmoothGrid(sillGrid, outX = side, outY = 0.1f, outZ = 0f), sillCol)
                c.addTrim(MeshBuilder.createSmoothGrid(railGrid, outX = side, outY = 0.1f, outZ = 0f), sillCol)
            }
        }
    }

    private fun addLoftedPillar(
        c: CarMeshCollector,
        side: Float,
        wBot: Float, yBot: Float, zBotF: Float, zBotB: Float,
        wTop: Float, yTop: Float, zTopF: Float, zTopB: Float,
        inwardX: Float,
        color: Int,
        isChrome: Boolean
    ) {
        val bOutF = floatArrayOf(side * wBot, yBot, zBotF)
        val bOutB = floatArrayOf(side * wBot, yBot, zBotB)
        val tOutF = floatArrayOf(side * wTop, yTop, zTopF)
        val tOutB = floatArrayOf(side * wTop, yTop, zTopB)

        val bInF = floatArrayOf(side * (wBot - inwardX), yBot, zBotF)
        val bInB = floatArrayOf(side * (wBot - inwardX), yBot, zBotB)
        val tInF = floatArrayOf(side * (wTop - inwardX), yTop, zTopF)
        val tInB = floatArrayOf(side * (wTop - inwardX), yTop, zTopB)

        val outerFace = MeshBuilder.createSmoothGrid(
            listOf(listOf(bOutB, bOutF), listOf(tOutB, tOutF)),
            outX = side, outY = 0.15f, outZ = 0f
        )
        val frontEdge = MeshBuilder.createSmoothGrid(
            listOf(listOf(bInF, bOutF), listOf(tInF, tOutF)),
            outX = 0f, outY = 0.15f, outZ = 1f
        )
        val backEdge = MeshBuilder.createSmoothGrid(
            listOf(listOf(bOutB, bInB), listOf(tOutB, tInB)),
            outX = 0f, outY = 0.15f, outZ = -1f
        )
        val mesh = MeshBuilder.merge(listOf(outerFace, frontEdge, backEdge))
        if (isChrome) c.addChrome(mesh, color) else c.addBody(mesh, color)
    }
}
