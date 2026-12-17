package com.example.combatroad.gl

import com.example.combatroad.model.CarBodyStyle
import com.example.combatroad.model.CarSpec
import kotlin.math.*

/**
 * High-fidelity 3D geometry generator for 4x4 off-roaders, pickups, tactical SUVs, and open-wheel Rat Rods:
 * - OFFROAD: Jeep Wrangler Rubicon Unlimited 4-Door (iconic 7-slot grille, round halo LEDs, high-clearance
 *   matte-black trapezoid fender flares w/ DRL corner lights, matte-black Freedom Hardtop & rear cargo corners
 *   over body-colored 4-door greenhouse, exposed hinges, red Rubicon tow hooks, rock rails, tailgate-mounted
 *   full-size off-road spare tire, and square JL LED taillights — never a generic pickup!).
 * - PICKUP: Ford F-150 SVT Raptor SuperCrew (sculpted 4-door cab via CabinBuilder, dark bedliner floor inside
 *   open bed, wide matte-black flares, 3 amber Raptor grille LEDs, brushed-silver skid plate, chase bar).
 * - SUV: Range Rover Sport SVR (floating gloss-black roof, sleek horizontal LED lighting, quad exhausts).
 * - RANGER_POLICE: Interceptor SUV cruiser w/ heavy front pushbar and police door contrast.
 * - SAVEIRO_PAREDAO: Slammed VW Saveiro 2-door pickup sized around CarBuilder's animated Paredão speaker wall.
 * - RAT: Open-wheel '32 Ford Rat Rod w/ exposed frame rails, solid axles, vertical radiator shell, exposed V8
 *   blower & lake pipes, round chrome stalk headlights, chopped cab via CabinBuilder, and short plank pickup bed.
 */
object OffroadAndRatGeometry {

    fun assembleOffroadUtility(
        spec: CarSpec,
        bodyParts: MutableList<MeshData>,
        trimParts: MutableList<MeshData>,
        headParts: MutableList<MeshData>,
        tailParts: MutableList<MeshData>,
        chromeParts: MutableList<MeshData>,
        amberParts: MutableList<MeshData>
    ): CarBlueprint {
        return when (spec.bodyStyle) {
            CarBodyStyle.OFFROAD -> assembleWranglerRubicon(
                spec, bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts
            )
            CarBodyStyle.PICKUP -> assembleF150Raptor(
                spec, bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts
            )
            CarBodyStyle.SUV -> assembleRangeRoverSvr(
                spec, bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts
            )
            CarBodyStyle.RANGER_POLICE -> assemblePoliceInterceptor(
                spec, bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts
            )
            CarBodyStyle.SAVEIRO_PAREDAO -> assembleSaveiroParedao(
                spec, bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts
            )
            else -> assembleF150Raptor(
                spec, bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts
            )
        }
    }

    // ---------------------------------------------------------------------------------------------
    // 1. JEEP WRANGLER RUBICON UNLIMITED (4-DOOR BOXY 4x4 SUV)
    // ---------------------------------------------------------------------------------------------
    private fun assembleWranglerRubicon(
        spec: CarSpec,
        bodyParts: MutableList<MeshData>,
        trimParts: MutableList<MeshData>,
        headParts: MutableList<MeshData>,
        tailParts: MutableList<MeshData>,
        chromeParts: MutableList<MeshData>,
        amberParts: MutableList<MeshData>
    ): CarBlueprint {
        val p = spec.primaryHex
        val hardtopDark = 0xFF1A1F28.toInt()
        val darkTrim = 0xFF141820.toInt()
        val wheelWellDark = 0xFF0A0D12.toInt()
        val grilleDark = 0xFF0D1117.toInt()
        val chrome = 0xFFD8E2EC.toInt()
        val rubiconRed = 0xFFDC2626.toInt()
        val amber = 0xFFF59E0B.toInt()
        val redTail = 0xFFEF4444.toInt()

        val frontAxleZ = 1.46f
        val rearAxleZ = -1.36f
        val wheelR = 0.425f
        val trackX = 0.96f

        val c = CarMeshCollector(bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts, p, darkTrim, chrome)

        // Sloped underbody tub safely inset behind hood, grille, and vertical tailgate (zero protruding plates!)
        c.addTrim(
            MeshBuilder.createSlopedUnderbodyTub(
                width = 1.42f, yBottom = 0.46f,
                zRear = -1.96f, yRearTop = 1.05f, zRearTop = -1.58f,
                yBeltMid = 1.06f, zCowl = 0.86f, yCowlTop = 1.08f,
                zFront = 1.94f, yFrontTop = 0.98f, topTaperX = 0.08f
            ),
            wheelWellDark
        )
        // Closed cylindrical wheelhouse liners + exposed 4x4 chassis frame rails & axle diffs underneath
        for (side in floatArrayOf(-1f, 1f)) {
            for (wz in floatArrayOf(frontAxleZ, rearAxleZ)) {
                c.addTrim(
                    MeshBuilder.createCylinder(0.49f, 0.49f, 0.36f, 14),
                    wheelWellDark,
                    tx = side * 0.68f, ty = wheelR + 0.02f, tz = wz, rz = PI.toFloat() * 0.5f
                )
            }
            c.addTrim(MeshBuilder.createBox(0.10f, 0.11f, 3.85f), darkTrim, tx = side * 0.44f, ty = 0.44f, tz = 0.04f)
            // Heavy-duty matte-black steel rock sliders under doors
            c.addTrim(MeshBuilder.createBox(0.14f, 0.07f, 1.84f), hardtopDark, tx = side * 0.89f, ty = 0.47f, tz = 0.04f)
        }
        // Front & rear solid axle tubes + differential housings visible under high-clearance stance
        for (az in floatArrayOf(frontAxleZ, rearAxleZ)) {
            c.addTrim(MeshBuilder.createCylinder(0.055f, 0.055f, 1.66f, 10), darkTrim, ty = wheelR, tz = az, rz = PI.toFloat() * 0.5f)
            c.addTrim(MeshBuilder.createSphere(0.12f, 10, 8), darkTrim, tx = 0.12f, ty = wheelR, tz = az)
        }

        // Sculpted 4-Door Wrangler side panels w/ crisp beltline & open wheel cutouts (halfW = 0.855f)
        for (side in floatArrayOf(-1f, 1f)) {
            c.addBody(
                buildBoxySidePanel(
                    side = side,
                    zFrontNose = 2.02f, zRearTail = -2.04f,
                    frontAxleZ = frontAxleZ, rearAxleZ = rearAxleZ,
                    archRadius = 0.51f, wheelY = wheelR + 0.01f,
                    yBotRocker = 0.49f, yBeltFront = 1.13f, yBeltRear = 1.14f,
                    xHalfBot = 0.835f, xHalfMid = 0.865f, xHalfTop = 0.810f,
                    taperNoseScale = 0.88f
                ),
                p
            )
            // Iconic high-clearance matte-black Wrangler trapezoid fender flares (extend over 0.96m track!)
            c.addTrim(buildTrapezoidFlare(side, frontAxleZ, wheelR + 0.01f, innerX = 0.72f, outerX = 1.055f, isFront = true), hardtopDark)
            c.addTrim(buildTrapezoidFlare(side, rearAxleZ, wheelR + 0.01f, innerX = 0.75f, outerX = 1.045f, isFront = false), hardtopDark)

            // Front fender flare integrated amber + white LED DRL lightbar (photo 1!)
            c.addAmber(MeshBuilder.createBox(0.14f, 0.048f, 0.06f), amber, tx = side * 0.96f, ty = 0.91f, tz = 1.94f)
            c.addHead(MeshBuilder.createBox(0.12f, 0.042f, 0.06f), 0xFFF8FAFC.toInt(), tx = side * 0.85f, ty = 0.91f, tz = 1.95f)

            // Door shut-lines, exposed matte-black exterior door hinges (2 per door), & rectangular handles
            for (doorZ in floatArrayOf(0.84f, -0.18f, -1.08f)) {
                c.addTrim(MeshBuilder.createBox(0.018f, 0.58f, 0.014f), darkTrim, tx = side * 0.866f, ty = 0.81f, tz = doorZ)
            }
            for (hingeZ in floatArrayOf(0.79f, -0.23f)) {
                for (hy in floatArrayOf(0.74f, 0.98f)) {
                    c.addTrim(MeshBuilder.createBox(0.032f, 0.038f, 0.075f), hardtopDark, tx = side * 0.868f, ty = hy, tz = hingeZ)
                }
            }
            c.addTrim(MeshBuilder.createBox(0.038f, 0.042f, 0.14f), hardtopDark, tx = side * 0.878f, ty = 0.99f, tz = -0.02f)
            c.addTrim(MeshBuilder.createBox(0.038f, 0.042f, 0.14f), hardtopDark, tx = side * 0.878f, ty = 0.99f, tz = -0.92f)

            // Side trail badge behind front fender + rugged boxy matte-black Wrangler mirrors
            c.addTrim(MeshBuilder.createBox(0.024f, 0.055f, 0.12f), hardtopDark, tx = side * 0.868f, ty = 1.03f, tz = 0.94f)
            c.addTrim(MeshBuilder.createBox(0.07f, 0.05f, 0.07f), hardtopDark, tx = side * 0.855f, ty = 1.19f, tz = 0.78f)
            c.addTrim(MeshBuilder.createBox(0.16f, 0.145f, 0.105f), hardtopDark, tx = side * 0.95f, ty = 1.24f, tz = 0.76f)
        }

        // Clamshell Wrangler Hood tapering toward 7-slot grille nose + twin Rubicon louvers & black latches
        c.addBody(
            buildTaperedHood(
                zCowl = 0.88f, yCowl = 1.175f, halfWCowl = 0.79f,
                zFront = 2.04f, yFront = 1.135f, halfWFront = 0.675f,
                crownY = 0.038f
            ),
            p
        )
        // Hood cowl grille, twin wipers, dual black hood vents, & "RUBICON" red accent hood side strips
        c.addTrim(MeshBuilder.createBox(1.34f, 0.026f, 0.12f), grilleDark, ty = 1.175f, tz = 0.88f)
        for (wx in floatArrayOf(-0.28f, 0.22f)) {
            c.addTrim(MeshBuilder.createBox(0.40f, 0.018f, 0.024f), darkTrim, tx = wx, ty = 1.21f, tz = 0.84f, rz = 0.08f)
        }
        for (side in floatArrayOf(-1f, 1f)) {
            c.addTrim(MeshBuilder.createTaperedBox(0.24f, 0.036f, 0.42f, 0.88f, 0.90f), hardtopDark, tx = side * 0.31f, ty = 1.19f, tz = 1.44f, rx = 0.04f)
            // Exposed black rubber hood latches on front hood edge + Rubicon hood-side red decal trim
            c.addTrim(MeshBuilder.createBox(0.055f, 0.065f, 0.095f), hardtopDark, tx = side * 0.71f, ty = 1.105f, tz = 1.78f)
            c.addBody(MeshBuilder.createBox(0.024f, 0.036f, 0.44f), rubiconRed, tx = side * 0.735f, ty = 1.148f, tz = 1.26f)
        }

        // Upright Boxy 4-Door Wrangler Greenhouse via CabinBuilder:
        // Body-colored A/B door frames + Matte-Black Freedom Hardtop Roof & Rear Hardtop Shell!
        CabinBuilder.assembleCabin(
            CabinSpec(
                zFrontBot = 0.86f, yFrontBot = 1.145f, wFrontBot = 0.800f,
                zFrontTop = 0.56f, yFrontTop = 1.725f, wFrontTop = 0.725f,
                zRearBot = -2.02f, yRearBot = 1.145f, wRearBot = 0.800f,
                zRearTop = -1.94f, yRearTop = 1.720f, wRearTop = 0.725f,
                midRoofZ = -0.68f, midRoofY = 1.740f, midRoofW = 0.730f,
                midBeltZ = -0.58f, midBeltY = 1.145f, midBeltW = 0.810f,
                roofCrownY = 0.018f,
                windshieldCrownZ = 0.016f,
                rearGlassCrownZ = 0.010f,
                aPillarWidthZ = 0.064f,
                bPillarZ = -0.20f,
                bPillarWidthZ = 0.072f,
                cPillarBotWidthZ = 0.145f,
                cPillarTopWidthZ = 0.130f,
                extraSidePostsZ = listOf(-1.10f),
                extraSidePostWidthZ = 0.088f,
                roofColor = hardtopDark,
                pillarColor = p,
                bPillarColor = hardtopDark,
                trimColor = darkTrim
            ),
            c
        )
        // Matte-black hardtop rear cargo corner shell framing behind rear door (z = -1.12..-2.02, matches photo 1!)
        for (side in floatArrayOf(-1f, 1f)) {
            c.addTrim(MeshBuilder.createBox(0.055f, 0.58f, 0.15f), hardtopDark, tx = side * 0.768f, ty = 1.43f, tz = -1.95f, rz = side * 0.13f)
            c.addTrim(MeshBuilder.createBox(0.052f, 0.060f, 0.92f), hardtopDark, tx = side * 0.735f, ty = 1.705f, tz = -1.52f)
            c.addTrim(MeshBuilder.createBox(0.048f, 0.055f, 0.92f), hardtopDark, tx = side * 0.795f, ty = 1.165f, tz = -1.54f)
        }
        c.addTrim(MeshBuilder.createBox(1.48f, 0.065f, 0.09f), hardtopDark, ty = 1.71f, tz = -1.94f)
        c.addTrim(MeshBuilder.createBox(1.46f, 0.055f, 0.12f), hardtopDark, ty = 1.71f, tz = 0.57f)

        // Iconic Upright 7-Slot Jeep Front Grille + Round Halo LED Headlights + Heavy Steel Bumper w/ Red Tow Hooks
        c.addBody(MeshBuilder.createTaperedBox(1.44f, 0.43f, 0.14f, 0.94f, 0.90f), p, ty = 0.955f, tz = 2.04f)
        c.addTrim(MeshBuilder.createBox(0.98f, 0.31f, 0.07f), grilleDark, ty = 0.955f, tz = 2.088f)
        // 7 vertical slotted Jeep grille vents framed cleanly
        for (slot in -3..3) {
            c.addTrim(MeshBuilder.createBox(0.078f, 0.255f, 0.055f), 0xFF06080C.toInt(), tx = slot * 0.128f, ty = 0.955f, tz = 2.110f)
            c.addBody(MeshBuilder.createBox(0.038f, 0.275f, 0.045f), p, tx = slot * 0.128f - 0.064f, ty = 0.955f, tz = 2.104f)
        }
        c.addBody(MeshBuilder.createBox(0.038f, 0.275f, 0.045f), p, tx = 3 * 0.128f + 0.064f, ty = 0.955f, tz = 2.104f)

        for (side in floatArrayOf(-1f, 1f)) {
            // Iconic JL Round Halo LED Headlights nested in grille outer corners
            c.addTrim(MeshBuilder.createCylinder(0.142f, 0.142f, 0.07f, 16), darkTrim, tx = side * 0.585f, ty = 0.965f, tz = 2.085f, rx = PI.toFloat() * 0.5f)
            c.addChrome(MeshBuilder.createCylinder(0.122f, 0.122f, 0.055f, 16), chrome, tx = side * 0.585f, ty = 0.965f, tz = 2.102f, rx = PI.toFloat() * 0.5f)
            c.addHead(MeshBuilder.createCylinder(0.105f, 0.105f, 0.045f, 16), 0xFFF8FAFC.toInt(), tx = side * 0.585f, ty = 0.965f, tz = 2.118f, rx = PI.toFloat() * 0.5f)
        }

        // Heavy Matte-Black Steel Rubicon Front Bumper + Twin Red Tow Hooks + Fog Lights + Skid Plate
        c.addTrim(MeshBuilder.createTaperedBox(1.94f, 0.205f, 0.26f, 0.92f, 0.88f), hardtopDark, ty = 0.625f, tz = 2.19f)
        c.addTrim(MeshBuilder.createBox(0.76f, 0.18f, 0.09f), darkTrim, ty = 0.625f, tz = 2.30f)
        c.addTrim(MeshBuilder.createBox(0.42f, 0.12f, 0.04f), 0xFF1F2937.toInt(), ty = 0.625f, tz = 2.33f) // center plate mount
        c.addTrim(MeshBuilder.createTaperedBox(1.16f, 0.11f, 0.22f, 0.86f, 0.72f), 0xFF1E293B.toInt(), ty = 0.48f, tz = 2.12f, rx = 0.35f)
        for (side in floatArrayOf(-1f, 1f)) {
            // Iconic Rubicon red forged tow hooks on bumper top!
            c.addBody(MeshBuilder.createBox(0.068f, 0.085f, 0.145f), rubiconRed, tx = side * 0.42f, ty = 0.755f, tz = 2.21f)
            c.addTrim(MeshBuilder.createCylinder(0.070f, 0.070f, 0.07f, 12), darkTrim, tx = side * 0.69f, ty = 0.625f, tz = 2.29f, rx = PI.toFloat() * 0.5f)
            c.addHead(MeshBuilder.createCylinder(0.052f, 0.052f, 0.05f, 12), 0xFFFFFBEB.toInt(), tx = side * 0.69f, ty = 0.625f, tz = 2.31f, rx = PI.toFloat() * 0.5f)
        }

        // Vertical Rear Tailgate + Square JL LED Taillights + Exposed Full-Size Knobby Spare Wheel!
        c.addBody(MeshBuilder.createBox(1.56f, 0.66f, 0.10f), p, ty = 0.82f, tz = -2.01f)
        // High-mount 3rd brake light stalk peeking above spare tire
        c.addTrim(MeshBuilder.createBox(0.10f, 0.16f, 0.08f), hardtopDark, ty = 1.40f, tz = -2.14f)
        c.addTail(MeshBuilder.createBox(0.24f, 0.045f, 0.045f), redTail, ty = 1.47f, tz = -2.18f)
        // Exposed Spare Tire & 5-spoke Alloy Center matching DIAMOND_SUV!
        c.addTrim(MeshBuilder.createCylinder(0.415f, 0.415f, 0.28f, 18), wheelWellDark, ty = 0.99f, tz = -2.21f, rx = PI.toFloat() * 0.5f)
        c.addTrim(MeshBuilder.createCylinder(0.245f, 0.245f, 0.295f, 16), 0xFF1E293B.toInt(), ty = 0.99f, tz = -2.22f, rx = PI.toFloat() * 0.5f)
        c.addChrome(MeshBuilder.createCylinder(0.225f, 0.225f, 0.305f, 14), chrome, ty = 0.99f, tz = -2.225f, rx = PI.toFloat() * 0.5f)
        c.addTrim(MeshBuilder.createCylinder(0.175f, 0.175f, 0.312f, 14), darkTrim, ty = 0.99f, tz = -2.228f, rx = PI.toFloat() * 0.5f)
        for (k in 0 until 5) {
            val ang = k * (PI.toFloat() * 2f / 5f)
            c.addChrome(
                MeshBuilder.createTaperedBox(0.055f, 0.21f, 0.04f, 0.85f, 0.85f), chrome,
                tx = sin(ang) * 0.105f, ty = 0.99f + cos(ang) * 0.105f, tz = -2.365f, rz = -ang
            )
        }
        c.addTrim(MeshBuilder.createCylinder(0.068f, 0.068f, 0.04f, 12), darkTrim, ty = 0.99f, tz = -2.375f, rx = PI.toFloat() * 0.5f)

        // Tailgate hinges, heavy rear steel bumper, square JL LED taillights, & rear red tow hook
        for (hy in floatArrayOf(0.76f, 0.98f)) {
            c.addTrim(MeshBuilder.createBox(0.12f, 0.055f, 0.05f), hardtopDark, tx = -0.58f, ty = hy, tz = -2.06f)
        }
        c.addTrim(MeshBuilder.createTaperedBox(1.88f, 0.19f, 0.22f, 0.94f, 0.90f), hardtopDark, ty = 0.58f, tz = -2.14f)
        c.addBody(MeshBuilder.createBox(0.065f, 0.075f, 0.12f), rubiconRed, tx = 0.58f, ty = 0.52f, tz = -2.22f)
        for (side in floatArrayOf(-1f, 1f)) {
            c.addTrim(MeshBuilder.createBox(0.17f, 0.27f, 0.10f), hardtopDark, tx = side * 0.82f, ty = 0.86f, tz = -2.06f)
            c.addTail(MeshBuilder.createBox(0.135f, 0.22f, 0.06f), redTail, tx = side * 0.82f, ty = 0.86f, tz = -2.105f)
            c.addTail(MeshBuilder.createBox(0.15f, 0.045f, 0.04f), redTail, tx = side * 0.64f, ty = 0.58f, tz = -2.255f)
        }

        return CarBlueprint(
            spec.bodyStyle, WheelStyle.DIAMOND_SUV,
            wheelR, 0.34f, trackX, frontAxleZ, rearAxleZ,
            roofY = 1.76f, hoodY = 1.19f, lengthZ = 4.46f
        )
    }

    // ---------------------------------------------------------------------------------------------
    // 2. FORD F-150 SVT RAPTOR SUPERCREW (WIDE BAJA V8 PICKUP)
    // ---------------------------------------------------------------------------------------------
    private fun assembleF150Raptor(
        spec: CarSpec,
        bodyParts: MutableList<MeshData>,
        trimParts: MutableList<MeshData>,
        headParts: MutableList<MeshData>,
        tailParts: MutableList<MeshData>,
        chromeParts: MutableList<MeshData>,
        amberParts: MutableList<MeshData>
    ): CarBlueprint {
        val p = spec.primaryHex
        val s = spec.secondaryHex
        val claddingDark = 0xFF1A1F28.toInt()
        val darkTrim = 0xFF141820.toInt()
        val wheelWellDark = 0xFF0A0D12.toInt()
        val grilleDark = 0xFF0C1016.toInt()
        val chrome = 0xFFD8E2EC.toInt()
        val skidSilver = 0xFF94A3B8.toInt()
        val amber = 0xFFF59E0B.toInt()
        val redTail = 0xFFEF4444.toInt()

        val frontAxleZ = 1.48f
        val rearAxleZ = -1.42f
        val wheelR = 0.42f
        val trackX = 1.02f

        val c = CarMeshCollector(bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts, p, darkTrim, chrome)

        // Sloped underbody tub safely below hood & open bed floor (zero black protrusion!)
        c.addTrim(
            MeshBuilder.createSlopedUnderbodyTub(
                width = 1.46f, yBottom = 0.42f,
                zRear = -2.14f, yRearTop = 0.80f, zRearTop = -0.56f,
                yBeltMid = 1.00f, zCowl = 0.94f, yCowlTop = 1.02f,
                zFront = 2.14f, yFrontTop = 0.90f, topTaperX = 0.08f
            ),
            wheelWellDark
        )
        for (side in floatArrayOf(-1f, 1f)) {
            for (wz in floatArrayOf(frontAxleZ, rearAxleZ)) {
                c.addTrim(
                    MeshBuilder.createCylinder(0.49f, 0.49f, 0.36f, 14),
                    wheelWellDark,
                    tx = side * 0.72f, ty = wheelR + 0.02f, tz = wz, rz = PI.toFloat() * 0.5f
                )
            }
            // Wide Raptor side body panels
            c.addBody(
                buildBoxySidePanel(
                    side = side,
                    zFrontNose = 2.20f, zRearTail = -2.22f,
                    frontAxleZ = frontAxleZ, rearAxleZ = rearAxleZ,
                    archRadius = 0.50f, wheelY = wheelR + 0.01f,
                    yBotRocker = 0.46f, yBeltFront = 1.12f, yBeltRear = 1.14f,
                    xHalfBot = 0.94f, xHalfMid = 0.97f, xHalfTop = 0.91f,
                    taperNoseScale = 0.92f
                ),
                p
            )
            // Muscular black off-road Raptor arch flares + heavy-duty side steps
            c.addTrim(buildTrapezoidFlare(side, frontAxleZ, wheelR + 0.01f, innerX = 0.85f, outerX = 1.09f, isFront = true), claddingDark)
            c.addTrim(buildTrapezoidFlare(side, rearAxleZ, wheelR + 0.01f, innerX = 0.86f, outerX = 1.08f, isFront = false), claddingDark)
            c.addTrim(MeshBuilder.createBox(0.18f, 0.06f, 1.72f), claddingDark, tx = side * 0.98f, ty = 0.44f, tz = 0.24f)

            // SuperCrew 4-door shut lines, handles, & bold tow mirrors
            for (dz in floatArrayOf(0.88f, 0.14f, -0.50f)) {
                c.addTrim(MeshBuilder.createBox(0.018f, 0.56f, 0.014f), darkTrim, tx = side * 0.972f, ty = 0.80f, tz = dz)
            }
            c.addTrim(MeshBuilder.createBox(0.036f, 0.042f, 0.14f), darkTrim, tx = side * 0.985f, ty = 0.98f, tz = 0.28f)
            c.addTrim(MeshBuilder.createBox(0.036f, 0.042f, 0.14f), darkTrim, tx = side * 0.985f, ty = 0.98f, tz = -0.36f)
            c.addTrim(MeshBuilder.createBox(0.18f, 0.14f, 0.11f), darkTrim, tx = side * 1.04f, ty = 1.24f, tz = 0.82f)
        }

        // Open Pickup Cargo Bed inner walls, dark bedliner floor (y=0.80 below rails 1.14!), & rear tailgate
        c.addTrim(MeshBuilder.createBox(1.52f, 0.05f, 1.62f), darkTrim, ty = 0.80f, tz = -1.39f)
        c.addBody(MeshBuilder.createBox(1.56f, 0.34f, 0.08f), p, ty = 0.96f, tz = -0.56f) // cab bulkhead wall
        for (side in floatArrayOf(-1f, 1f)) {
            c.addTrim(MeshBuilder.createBox(0.05f, 0.32f, 1.62f), darkTrim, tx = side * 0.76f, ty = 0.96f, tz = -1.39f)
            c.addTrim(MeshBuilder.createBox(0.12f, 0.03f, 1.64f), claddingDark, tx = side * 0.87f, ty = 1.145f, tz = -1.39f)
        }
        c.addBody(MeshBuilder.createBox(1.80f, 0.64f, 0.10f), p, ty = 0.82f, tz = -2.20f)
        // Subtle black Raptor bed chase rollbar
        c.addTrim(MeshBuilder.createBox(1.66f, 0.07f, 0.09f), s, ty = 1.56f, tz = -0.74f)
        for (side in floatArrayOf(-1f, 1f)) {
            c.addTrim(MeshBuilder.createBox(0.08f, 0.44f, 0.36f), s, tx = side * 0.80f, ty = 1.35f, tz = -0.82f, rx = -0.35f)
        }

        // Sculpted Raptor Power Hood + Extractor Vent
        c.addBody(
            buildTaperedHood(
                zCowl = 0.96f, yCowl = 1.165f, halfWCowl = 0.90f,
                zFront = 2.22f, yFront = 1.075f, halfWFront = 0.82f,
                crownY = 0.045f
            ),
            p
        )
        c.addTrim(MeshBuilder.createTaperedBox(0.68f, 0.045f, 0.46f, 0.90f, 0.86f), claddingDark, ty = 1.165f, tz = 1.56f)

        // SuperCrew 4-Door Cab via CabinBuilder
        CabinBuilder.assembleCabin(
            CabinSpec(
                zFrontBot = 0.94f, yFrontBot = 1.145f, wFrontBot = 0.88f,
                zFrontTop = 0.48f, yFrontTop = 1.725f, wFrontTop = 0.77f,
                zRearBot = -0.52f, yRearBot = 1.145f, wRearBot = 0.88f,
                zRearTop = -0.44f, yRearTop = 1.720f, wRearTop = 0.77f,
                midRoofZ = 0.02f, midRoofY = 1.745f, midRoofW = 0.78f,
                midBeltZ = 0.21f, midBeltY = 1.145f, midBeltW = 0.89f,
                roofCrownY = 0.025f,
                windshieldCrownZ = 0.028f,
                rearGlassCrownZ = 0.012f,
                aPillarWidthZ = 0.060f,
                bPillarZ = 0.14f,
                bPillarWidthZ = 0.075f,
                cPillarBotWidthZ = 0.115f,
                cPillarTopWidthZ = 0.095f,
                roofColor = p,
                pillarColor = p,
                bPillarColor = darkTrim,
                trimColor = darkTrim
            ),
            c
        )

        // Bold Black Raptor Honeycomb Grille + 3 Amber Grille Marker LEDs + C-Clamp Headlights
        c.addTrim(MeshBuilder.createBox(1.16f, 0.34f, 0.10f), grilleDark, ty = 0.90f, tz = 2.22f)
        c.addTrim(MeshBuilder.createBox(1.06f, 0.065f, 0.06f), 0xFF334155.toInt(), ty = 0.90f, tz = 2.25f)
        for (ax in floatArrayOf(-0.22f, 0f, 0.22f)) {
            c.addAmber(MeshBuilder.createBox(0.085f, 0.032f, 0.04f), amber, tx = ax, ty = 1.035f, tz = 2.265f)
        }
        c.addTrim(MeshBuilder.createBox(1.94f, 0.18f, 0.20f), claddingDark, ty = 0.62f, tz = 2.25f)
        c.addChrome(MeshBuilder.createTaperedBox(1.04f, 0.12f, 0.18f, 0.88f, 0.78f), skidSilver, ty = 0.46f, tz = 2.18f, rx = 0.34f)
        c.addTrim(MeshBuilder.createBox(1.92f, 0.18f, 0.20f), claddingDark, ty = 0.56f, tz = -2.25f)

        for (side in floatArrayOf(-1f, 1f)) {
            c.addTrim(MeshBuilder.createBox(0.32f, 0.26f, 0.09f), grilleDark, tx = side * 0.74f, ty = 0.91f, tz = 2.21f, ry = side * 0.10f)
            c.addHead(MeshBuilder.createBox(0.24f, 0.18f, 0.07f), 0xFFFFFBEB.toInt(), tx = side * 0.73f, ty = 0.91f, tz = 2.235f, ry = side * 0.10f)
            c.addAmber(MeshBuilder.createBox(0.06f, 0.22f, 0.06f), amber, tx = side * 0.87f, ty = 0.91f, tz = 2.215f, ry = side * 0.10f)
            c.addBody(MeshBuilder.createBox(0.07f, 0.08f, 0.12f), 0xFFDC2626.toInt(), tx = side * 0.46f, ty = 0.58f, tz = 2.34f)

            // C-clamp F-150 LED taillights
            c.addTrim(MeshBuilder.createBox(0.20f, 0.36f, 0.08f), grilleDark, tx = side * 0.84f, ty = 0.88f, tz = -2.23f)
            c.addTail(MeshBuilder.createBox(0.15f, 0.31f, 0.06f), redTail, tx = side * 0.84f, ty = 0.88f, tz = -2.255f)
            c.addChrome(MeshBuilder.createCylinder(0.062f, 0.062f, 0.24f, 10), chrome, tx = side * 0.56f, ty = 0.44f, tz = -2.28f, rx = PI.toFloat() * 0.5f)
        }

        return CarBlueprint(
            spec.bodyStyle, WheelStyle.DIAMOND_SUV,
            wheelR, 0.34f, trackX, frontAxleZ, rearAxleZ,
            roofY = 1.75f, hoodY = 1.16f, lengthZ = 4.50f
        )
    }

    // ---------------------------------------------------------------------------------------------
    // 3. RANGE ROVER SPORT SVR (SLEEK LUXURY PERFORMANCE SUV)
    // ---------------------------------------------------------------------------------------------
    private fun assembleRangeRoverSvr(
        spec: CarSpec,
        bodyParts: MutableList<MeshData>,
        trimParts: MutableList<MeshData>,
        headParts: MutableList<MeshData>,
        tailParts: MutableList<MeshData>,
        chromeParts: MutableList<MeshData>,
        amberParts: MutableList<MeshData>
    ): CarBlueprint {
        val p = spec.primaryHex
        val s = spec.secondaryHex
        val darkTrim = 0xFF12161F.toInt()
        val wheelWellDark = 0xFF0A0D12.toInt()
        val grilleDark = 0xFF0C1016.toInt()
        val chrome = 0xFFD8E2EC.toInt()
        val redTail = 0xFFEF4444.toInt()

        val frontAxleZ = 1.44f
        val rearAxleZ = -1.40f
        val wheelR = 0.395f
        val trackX = 0.99f

        val c = CarMeshCollector(bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts, p, darkTrim, chrome)

        c.addTrim(
            MeshBuilder.createSlopedUnderbodyTub(
                width = 1.50f, yBottom = 0.34f,
                zRear = -2.06f, yRearTop = 1.00f, zRearTop = -1.78f,
                yBeltMid = 1.02f, zCowl = 0.96f, yCowlTop = 1.02f,
                zFront = 2.12f, yFrontTop = 0.86f, topTaperX = 0.10f
            ),
            wheelWellDark
        )
        for (side in floatArrayOf(-1f, 1f)) {
            for (wz in floatArrayOf(frontAxleZ, rearAxleZ)) {
                c.addTrim(
                    MeshBuilder.createCylinder(0.46f, 0.46f, 0.36f, 14),
                    wheelWellDark,
                    tx = side * 0.72f, ty = wheelR + 0.02f, tz = wz, rz = PI.toFloat() * 0.5f
                )
            }
            c.addBody(
                buildBoxySidePanel(
                    side = side,
                    zFrontNose = 2.20f, zRearTail = -2.20f,
                    frontAxleZ = frontAxleZ, rearAxleZ = rearAxleZ,
                    archRadius = 0.465f, wheelY = wheelR + 0.01f,
                    yBotRocker = 0.36f, yBeltFront = 1.08f, yBeltRear = 1.12f,
                    xHalfBot = 0.93f, xHalfMid = 0.97f, xHalfTop = 0.89f,
                    taperNoseScale = 0.92f
                ),
                p
            )
            // Body-colored sporty arch lips + Range Rover side fender vents
            c.addBody(buildTrapezoidFlare(side, frontAxleZ, wheelR + 0.01f, innerX = 0.86f, outerX = 0.995f, isFront = true), p)
            c.addBody(buildTrapezoidFlare(side, rearAxleZ, wheelR + 0.01f, innerX = 0.86f, outerX = 0.995f, isFront = false), p)
            c.addTrim(MeshBuilder.createBox(0.03f, 0.22f, 0.16f), darkTrim, tx = side * 0.972f, ty = 0.86f, tz = 0.94f)
            c.addTrim(MeshBuilder.createBox(0.16f, 0.10f, 0.11f), s, tx = side * 1.01f, ty = 1.16f, tz = 0.80f)
        }

        // Sculpted Clamshell Hood + Vents
        c.addBody(
            buildTaperedHood(
                zCowl = 0.96f, yCowl = 1.135f, halfWCowl = 0.88f,
                zFront = 2.20f, yFront = 1.025f, halfWFront = 0.81f,
                crownY = 0.040f
            ),
            p
        )
        for (side in floatArrayOf(-1f, 1f)) {
            c.addTrim(MeshBuilder.createBox(0.24f, 0.025f, 0.30f), darkTrim, tx = side * 0.42f, ty = 1.115f, tz = 1.48f)
        }

        // Floating-roof Range Rover greenhouse (black pillars + contrasting dark roof)
        CabinBuilder.assembleCabin(
            CabinSpec(
                zFrontBot = 0.94f, yFrontBot = 1.11f, wFrontBot = 0.87f,
                zFrontTop = 0.34f, yFrontTop = 1.66f, wFrontTop = 0.74f,
                zRearBot = -2.08f, yRearBot = 1.15f, wRearBot = 0.85f,
                zRearTop = -1.78f, yRearTop = 1.64f, wRearTop = 0.73f,
                midRoofZ = -0.72f, midRoofY = 1.68f, midRoofW = 0.745f,
                midBeltZ = -0.56f, midBeltY = 1.13f, midBeltW = 0.88f,
                roofCrownY = 0.022f,
                windshieldCrownZ = 0.036f,
                rearGlassCrownZ = 0.024f,
                aPillarWidthZ = 0.056f,
                bPillarZ = -0.22f,
                bPillarWidthZ = 0.070f,
                cPillarBotWidthZ = 0.145f,
                cPillarTopWidthZ = 0.118f,
                extraSidePostsZ = listOf(-1.14f),
                roofColor = s,
                pillarColor = darkTrim,
                bPillarColor = darkTrim,
                trimColor = darkTrim
            ),
            c
        )
        c.addBody(MeshBuilder.createTaperedBox(1.42f, 0.055f, 0.22f, 0.92f, 0.85f), s, ty = 1.65f, tz = -1.86f)

        // Range Rover SVR grille, slim LED headlamps, large SVR lower bumper intakes & quad exhausts
        c.addTrim(MeshBuilder.createBox(1.02f, 0.22f, 0.08f), grilleDark, ty = 0.90f, tz = 2.21f)
        c.addTrim(MeshBuilder.createBox(1.88f, 0.18f, 0.12f), grilleDark, ty = 0.56f, tz = 2.22f)
        c.addBody(MeshBuilder.createBox(1.94f, 0.14f, 0.18f), p, ty = 0.42f, tz = 2.22f)
        c.addTrim(MeshBuilder.createBox(1.90f, 0.16f, 0.18f), s, ty = 0.44f, tz = -2.23f)
        for (side in floatArrayOf(-1f, 1f)) {
            c.addTrim(MeshBuilder.createBox(0.38f, 0.13f, 0.08f), grilleDark, tx = side * 0.68f, ty = 0.90f, tz = 2.20f, ry = side * 0.14f)
            c.addHead(MeshBuilder.createBox(0.32f, 0.085f, 0.06f), 0xFFE0F2FE.toInt(), tx = side * 0.67f, ty = 0.90f, tz = 2.225f, ry = side * 0.14f)
            c.addTrim(MeshBuilder.createBox(0.46f, 0.16f, 0.08f), grilleDark, tx = side * 0.62f, ty = 1.00f, tz = -2.21f, ry = -side * 0.08f)
            c.addTail(MeshBuilder.createBox(0.39f, 0.105f, 0.06f), redTail, tx = side * 0.62f, ty = 1.00f, tz = -2.235f, ry = -side * 0.08f)
            for (ex in floatArrayOf(0.56f, 0.72f)) {
                c.addChrome(MeshBuilder.createCylinder(0.056f, 0.056f, 0.22f, 10), chrome, tx = side * ex, ty = 0.42f, tz = -2.27f, rx = PI.toFloat() * 0.5f)
            }
        }
        c.addTrim(MeshBuilder.createBox(0.68f, 0.07f, 0.05f), darkTrim, ty = 1.00f, tz = -2.22f)

        return CarBlueprint(
            spec.bodyStyle, WheelStyle.DIAMOND_SUV,
            wheelR, 0.34f, trackX, frontAxleZ, rearAxleZ,
            roofY = 1.70f, hoodY = 1.12f, lengthZ = 4.46f
        )
    }

    // ---------------------------------------------------------------------------------------------
    // 4. FORD RANGER POLÍCIA (INTERCEPTOR CRUISER W/ PUSHBAR)
    // ---------------------------------------------------------------------------------------------
    private fun assemblePoliceInterceptor(
        spec: CarSpec,
        bodyParts: MutableList<MeshData>,
        trimParts: MutableList<MeshData>,
        headParts: MutableList<MeshData>,
        tailParts: MutableList<MeshData>,
        chromeParts: MutableList<MeshData>,
        amberParts: MutableList<MeshData>
    ): CarBlueprint {
        val p = spec.primaryHex
        val whiteDoor = spec.secondaryHex
        val darkTrim = 0xFF141820.toInt()
        val wheelWellDark = 0xFF0A0D12.toInt()
        val grilleDark = 0xFF0C1016.toInt()
        val chrome = 0xFFD8E2EC.toInt()
        val redTail = 0xFFEF4444.toInt()

        val frontAxleZ = 1.44f
        val rearAxleZ = -1.40f
        val wheelR = 0.40f
        val trackX = 0.99f

        val c = CarMeshCollector(bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts, p, darkTrim, chrome)

        c.addTrim(
            MeshBuilder.createSlopedUnderbodyTub(
                width = 1.48f, yBottom = 0.36f,
                zRear = -2.06f, yRearTop = 1.02f, zRearTop = -1.74f,
                yBeltMid = 1.04f, zCowl = 0.92f, yCowlTop = 1.04f,
                zFront = 2.12f, yFrontTop = 0.88f, topTaperX = 0.08f
            ),
            wheelWellDark
        )
        for (side in floatArrayOf(-1f, 1f)) {
            for (wz in floatArrayOf(frontAxleZ, rearAxleZ)) {
                c.addTrim(
                    MeshBuilder.createCylinder(0.47f, 0.47f, 0.36f, 14),
                    wheelWellDark,
                    tx = side * 0.72f, ty = wheelR + 0.02f, tz = wz, rz = PI.toFloat() * 0.5f
                )
            }
            c.addBody(
                buildBoxySidePanel(
                    side = side,
                    zFrontNose = 2.20f, zRearTail = -2.20f,
                    frontAxleZ = frontAxleZ, rearAxleZ = rearAxleZ,
                    archRadius = 0.47f, wheelY = wheelR + 0.01f,
                    yBotRocker = 0.38f, yBeltFront = 1.08f, yBeltRear = 1.12f,
                    xHalfBot = 0.92f, xHalfMid = 0.96f, xHalfTop = 0.89f,
                    taperNoseScale = 0.92f
                ),
                p
            )
            // Classic police contrasting white door panel inset
            c.addBody(MeshBuilder.createBox(0.032f, 0.56f, 1.46f), whiteDoor, tx = side * 0.952f, ty = 0.76f, tz = 0.04f)
            c.addTrim(buildTrapezoidFlare(side, frontAxleZ, wheelR + 0.01f, innerX = 0.84f, outerX = 1.02f, isFront = true), darkTrim)
            c.addTrim(buildTrapezoidFlare(side, rearAxleZ, wheelR + 0.01f, innerX = 0.84f, outerX = 1.02f, isFront = false), darkTrim)
            c.addTrim(MeshBuilder.createBox(0.16f, 0.11f, 0.10f), darkTrim, tx = side * 1.01f, ty = 1.18f, tz = 0.78f)
        }

        c.addBody(
            buildTaperedHood(
                zCowl = 0.94f, yCowl = 1.145f, halfWCowl = 0.88f,
                zFront = 2.20f, yFront = 1.045f, halfWFront = 0.80f,
                crownY = 0.035f
            ),
            p
        )
        CabinBuilder.assembleCabin(
            CabinSpec(
                zFrontBot = 0.92f, yFrontBot = 1.12f, wFrontBot = 0.87f,
                zFrontTop = 0.42f, yFrontTop = 1.69f, wFrontTop = 0.75f,
                zRearBot = -2.06f, yRearBot = 1.14f, wRearBot = 0.85f,
                zRearTop = -1.84f, yRearTop = 1.68f, wRearTop = 0.74f,
                midRoofZ = -0.68f, midRoofY = 1.71f, midRoofW = 0.755f,
                midBeltZ = -0.56f, midBeltY = 1.13f, midBeltW = 0.88f,
                roofCrownY = 0.02f,
                windshieldCrownZ = 0.03f,
                rearGlassCrownZ = 0.02f,
                bPillarZ = -0.18f,
                extraSidePostsZ = listOf(-1.12f),
                roofColor = whiteDoor,
                pillarColor = p,
                bPillarColor = darkTrim,
                trimColor = darkTrim
            ),
            c
        )

        // Heavy tactical front pushbar (mata-cachorro) + grille + strobe-ready light fixtures
        c.addTrim(MeshBuilder.createBox(1.94f, 0.18f, 0.20f), darkTrim, ty = 0.56f, tz = 2.23f)
        c.addTrim(MeshBuilder.createBox(1.94f, 0.18f, 0.20f), darkTrim, ty = 0.56f, tz = -2.23f)
        c.addTrim(MeshBuilder.createBox(1.10f, 0.06f, 0.08f), darkTrim, ty = 1.02f, tz = 2.38f)
        c.addTrim(MeshBuilder.createBox(1.10f, 0.06f, 0.08f), darkTrim, ty = 0.78f, tz = 2.38f)
        for (px in floatArrayOf(-0.42f, 0.42f)) {
            c.addTrim(MeshBuilder.createBox(0.08f, 0.46f, 0.14f), darkTrim, tx = px, ty = 0.84f, tz = 2.35f)
        }
        c.addTrim(MeshBuilder.createBox(1.06f, 0.26f, 0.08f), grilleDark, ty = 0.89f, tz = 2.21f)
        for (side in floatArrayOf(-1f, 1f)) {
            c.addTrim(MeshBuilder.createBox(0.36f, 0.20f, 0.08f), grilleDark, tx = side * 0.71f, ty = 0.90f, tz = 2.20f, ry = side * 0.10f)
            c.addHead(MeshBuilder.createBox(0.30f, 0.14f, 0.06f), 0xFFE0F2FE.toInt(), tx = side * 0.70f, ty = 0.90f, tz = 2.225f, ry = side * 0.10f)
            c.addTrim(MeshBuilder.createBox(0.22f, 0.34f, 0.08f), grilleDark, tx = side * 0.84f, ty = 0.92f, tz = -2.21f)
            c.addTail(MeshBuilder.createBox(0.17f, 0.29f, 0.06f), redTail, tx = side * 0.84f, ty = 0.92f, tz = -2.235f)
            c.addChrome(MeshBuilder.createCylinder(0.056f, 0.056f, 0.22f, 10), chrome, tx = side * 0.56f, ty = 0.42f, tz = -2.27f, rx = PI.toFloat() * 0.5f)
        }

        return CarBlueprint(
            spec.bodyStyle, WheelStyle.STEELIE,
            wheelR, 0.33f, trackX, frontAxleZ, rearAxleZ,
            roofY = 1.72f, hoodY = 1.14f, lengthZ = 4.46f
        )
    }

    // ---------------------------------------------------------------------------------------------
    // 5. VW SAVEIRO PAREDÃO (SLAMMED BRAZILIAN PICKUP BUILT AROUND ANIMATED SPEAKER WALL)
    // ---------------------------------------------------------------------------------------------
    private fun assembleSaveiroParedao(
        spec: CarSpec,
        bodyParts: MutableList<MeshData>,
        trimParts: MutableList<MeshData>,
        headParts: MutableList<MeshData>,
        tailParts: MutableList<MeshData>,
        chromeParts: MutableList<MeshData>,
        amberParts: MutableList<MeshData>
    ): CarBlueprint {
        val p = spec.primaryHex
        val s = spec.secondaryHex
        val darkTrim = 0xFF141820.toInt()
        val wheelWellDark = 0xFF0A0D12.toInt()
        val grilleDark = 0xFF0C1016.toInt()
        val chrome = 0xFFD8E2EC.toInt()
        val redTail = 0xFFEF4444.toInt()

        val frontAxleZ = 1.38f
        val rearAxleZ = -1.36f
        val wheelR = 0.35f
        val trackX = 0.91f

        val c = CarMeshCollector(bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts, p, darkTrim, chrome)

        // Sloped low underbody tub (yFrontTop=0.66, bedFloor=0.58 — zero black slabs!)
        c.addTrim(
            MeshBuilder.createSlopedUnderbodyTub(
                width = 1.38f, yBottom = 0.24f,
                zRear = -2.06f, yRearTop = 0.62f, zRearTop = -0.44f,
                yBeltMid = 0.80f, zCowl = 0.84f, yCowlTop = 0.82f,
                zFront = 2.02f, yFrontTop = 0.64f, topTaperX = 0.10f
            ),
            wheelWellDark
        )
        for (side in floatArrayOf(-1f, 1f)) {
            for (wz in floatArrayOf(frontAxleZ, rearAxleZ)) {
                c.addTrim(
                    MeshBuilder.createCylinder(0.41f, 0.41f, 0.34f, 14),
                    wheelWellDark,
                    tx = side * 0.68f, ty = wheelR + 0.01f, tz = wz, rz = PI.toFloat() * 0.5f
                )
            }
            c.addBody(
                buildBoxySidePanel(
                    side = side,
                    zFrontNose = 2.08f, zRearTail = -2.10f,
                    frontAxleZ = frontAxleZ, rearAxleZ = rearAxleZ,
                    archRadius = 0.42f, wheelY = wheelR + 0.01f,
                    yBotRocker = 0.24f, yBeltFront = 0.83f, yBeltRear = 0.88f,
                    xHalfBot = 0.86f, xHalfMid = 0.89f, xHalfTop = 0.82f,
                    taperNoseScale = 0.90f
                ),
                p
            )
            c.addTrim(buildTrapezoidFlare(side, frontAxleZ, wheelR + 0.01f, innerX = 0.80f, outerX = 0.92f, isFront = true), darkTrim)
            c.addTrim(buildTrapezoidFlare(side, rearAxleZ, wheelR + 0.01f, innerX = 0.80f, outerX = 0.92f, isFront = false), darkTrim)
            c.addTrim(MeshBuilder.createBox(0.14f, 0.09f, 0.10f), p, tx = side * 0.93f, ty = 0.92f, tz = 0.68f)
        }

        // Open cargo bed framing CarBuilder's paredaoWallMesh at (0, 1.24, -1.25)
        c.addTrim(MeshBuilder.createBox(1.44f, 0.05f, 1.60f), darkTrim, ty = 0.62f, tz = -1.26f)
        c.addBody(MeshBuilder.createBox(1.50f, 0.28f, 0.07f), p, ty = 0.76f, tz = -0.44f)
        c.addBody(MeshBuilder.createBox(1.66f, 0.56f, 0.08f), p, ty = 0.60f, tz = -2.08f)

        // Sloped VW Saveiro hood + crisp 2-door cab
        c.addBody(
            buildTaperedHood(
                zCowl = 0.84f, yCowl = 0.865f, halfWCowl = 0.81f,
                zFront = 2.08f, yFront = 0.715f, halfWFront = 0.72f,
                crownY = 0.032f
            ),
            p
        )
        CabinBuilder.assembleCabin(
            CabinSpec(
                zFrontBot = 0.82f, yFrontBot = 0.85f, wFrontBot = 0.79f,
                zFrontTop = 0.28f, yFrontTop = 1.40f, wFrontTop = 0.67f,
                zRearBot = -0.42f, yRearBot = 0.87f, wRearBot = 0.79f,
                zRearTop = -0.34f, yRearTop = 1.40f, wRearTop = 0.67f,
                midRoofZ = -0.04f, midRoofY = 1.42f, midRoofW = 0.68f,
                midBeltZ = 0.20f, midBeltY = 0.86f, midBeltW = 0.80f,
                roofCrownY = 0.022f,
                windshieldCrownZ = 0.030f,
                rearGlassCrownZ = 0.012f,
                roofColor = p,
                pillarColor = p,
                bPillarColor = darkTrim,
                trimColor = darkTrim
            ),
            c
        )

        // Saveiro front bumper, chrome VW bar grille, angular headlights, & rear taillights
        c.addTrim(MeshBuilder.createBox(1.78f, 0.16f, 0.18f), darkTrim, ty = 0.36f, tz = 2.11f)
        c.addTrim(MeshBuilder.createBox(1.78f, 0.16f, 0.18f), darkTrim, ty = 0.36f, tz = -2.11f)
        c.addTrim(MeshBuilder.createBox(0.92f, 0.14f, 0.07f), grilleDark, ty = 0.60f, tz = 2.09f)
        c.addChrome(MeshBuilder.createBox(0.92f, 0.028f, 0.08f), chrome, ty = 0.60f, tz = 2.10f)
        for (side in floatArrayOf(-1f, 1f)) {
            c.addTrim(MeshBuilder.createBox(0.36f, 0.15f, 0.07f), grilleDark, tx = side * 0.63f, ty = 0.60f, tz = 2.08f, ry = side * 0.12f)
            c.addHead(MeshBuilder.createBox(0.30f, 0.105f, 0.05f), 0xFFFFFBEB.toInt(), tx = side * 0.62f, ty = 0.60f, tz = 2.105f, ry = side * 0.12f)
            c.addTrim(MeshBuilder.createBox(0.20f, 0.32f, 0.07f), grilleDark, tx = side * 0.76f, ty = 0.66f, tz = -2.09f)
            c.addTail(MeshBuilder.createBox(0.16f, 0.27f, 0.05f), redTail, tx = side * 0.76f, ty = 0.66f, tz = -2.115f)
            c.addChrome(MeshBuilder.createCylinder(0.048f, 0.048f, 0.20f, 10), chrome, tx = side * 0.48f, ty = 0.24f, tz = -2.14f, rx = PI.toFloat() * 0.5f)
        }

        return CarBlueprint(
            spec.bodyStyle, WheelStyle.FORGED_SPOKE,
            wheelR, 0.29f, trackX, frontAxleZ, rearAxleZ,
            roofY = 1.42f, hoodY = 0.85f, lengthZ = 4.24f
        )
    }

    // ---------------------------------------------------------------------------------------------
    // 6. FORD MODEL A / '32 RAT ROD (OPEN-WHEEL EXPOSED V8 HOT ROD)
    // ---------------------------------------------------------------------------------------------
    fun assembleRatRod(
        spec: CarSpec,
        bodyParts: MutableList<MeshData>,
        trimParts: MutableList<MeshData>,
        headParts: MutableList<MeshData>,
        tailParts: MutableList<MeshData>,
        chromeParts: MutableList<MeshData>,
        amberParts: MutableList<MeshData>
    ): CarBlueprint {
        val p = spec.primaryHex
        val s = spec.secondaryHex
        val darkSteel = 0xFF1E222A.toInt()
        val rustedSteel = 0xFF5A3420.toInt()
        val woodBed = 0xFF6B3E26.toInt()
        val chrome = 0xFFD8E2EC.toInt()
        val amber = 0xFFF59E0B.toInt()
        val redTail = 0xFFEF4444.toInt()

        val frontAxleZ = 1.48f
        val rearAxleZ = -1.42f
        val wheelR = 0.39f
        val trackX = 0.98f

        val c = CarMeshCollector(bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts, p, darkSteel, chrome)

        // Exposed C-channel frame rails + front I-beam dropped axle + rear banjo differential
        for (side in floatArrayOf(-1f, 1f)) {
            c.addTrim(MeshBuilder.createBox(0.085f, 0.12f, 4.02f), darkSteel, tx = side * 0.36f, ty = 0.38f, tz = 0.02f)
        }
        c.addTrim(MeshBuilder.createBox(1.80f, 0.06f, 0.08f), darkSteel, ty = 0.38f, tz = frontAxleZ)
        c.addTrim(MeshBuilder.createCylinder(0.055f, 0.055f, 1.76f, 10), darkSteel, ty = 0.38f, tz = rearAxleZ, rz = PI.toFloat() * 0.5f)
        c.addTrim(MeshBuilder.createSphere(0.13f, 10, 8), rustedSteel, ty = 0.38f, tz = rearAxleZ)
        // Exposed front & rear crossmembers + chrome radius rods
        c.addTrim(MeshBuilder.createBox(0.84f, 0.10f, 0.12f), darkSteel, ty = 0.38f, tz = 1.98f)
        c.addTrim(MeshBuilder.createBox(0.84f, 0.10f, 0.12f), darkSteel, ty = 0.38f, tz = -1.94f)

        // Tall '32 Ford vertical radiator shell + vertical chrome/patina grille slats + rad cap
        c.addBody(MeshBuilder.createTaperedBox(0.68f, 0.68f, 0.22f, 0.92f, 0.90f), s, ty = 0.68f, tz = 1.92f)
        c.addChrome(MeshBuilder.createBox(0.56f, 0.58f, 0.06f), chrome, ty = 0.68f, tz = 2.02f)
        for (gx in -3..3) {
            c.addTrim(MeshBuilder.createBox(0.024f, 0.54f, 0.07f), darkSteel, tx = gx * 0.068f, ty = 0.68f, tz = 2.025f)
        }
        c.addChrome(MeshBuilder.createCylinder(0.036f, 0.036f, 0.08f, 10), chrome, ty = 1.05f, tz = 1.94f)

        // Completely Exposed V8 Engine Block + Finned Valve Covers + Towering Chrome Blower & Lake Pipes
        c.addTrim(MeshBuilder.createBox(0.60f, 0.38f, 1.08f), rustedSteel, ty = 0.64f, tz = 1.16f)
        c.addTrim(MeshBuilder.createBox(0.64f, 0.10f, 0.92f), darkSteel, ty = 0.44f, tz = 1.16f) // oil pan
        c.addChrome(MeshBuilder.createBox(0.42f, 0.22f, 0.66f), chrome, ty = 0.94f, tz = 1.16f)   // V8 supercharger blower
        c.addChrome(MeshBuilder.createBox(0.36f, 0.11f, 0.26f), s, ty = 1.09f, tz = 1.30f)        // scoop
        for (side in floatArrayOf(-1f, 1f)) {
            c.addBody(MeshBuilder.createBox(0.18f, 0.12f, 0.78f), s, tx = side * 0.27f, ty = 0.80f, tz = 1.16f, rz = side * 0.42f)
            c.addTrim(MeshBuilder.createCylinder(0.068f, 0.068f, 0.10f, 10), 0xFFDC2626.toInt(), tx = side * 0.09f, ty = 1.09f, tz = 1.42f, rx = PI.toFloat() * 0.5f)
            // 4 open Zoomie/V8 exhaust header pipes per side + long chrome/steel side lake pipes
            for (h in 0 until 4) {
                c.addChrome(
                    MeshBuilder.createCylinder(0.042f, 0.036f, 0.34f, 8), chrome,
                    tx = side * 0.38f, ty = 0.66f, tz = 0.84f + h * 0.21f, rz = side * 0.72f
                )
            }
            c.addChrome(MeshBuilder.createCylinder(0.056f, 0.056f, 1.85f, 10), chrome, tx = side * 0.74f, ty = 0.38f, tz = -0.05f, rx = PI.toFloat() * 0.5f)
        }

        // Vintage '32 Ford big round chrome headlights on crossbeam stalks
        c.addTrim(MeshBuilder.createCylinder(0.018f, 0.018f, 1.36f, 8), darkSteel, ty = 0.66f, tz = 1.84f, rz = PI.toFloat() * 0.5f)
        for (side in floatArrayOf(-1f, 1f)) {
            c.addChrome(MeshBuilder.createCylinder(0.14f, 0.11f, 0.15f, 14), chrome, tx = side * 0.62f, ty = 0.70f, tz = 1.86f, rx = PI.toFloat() * 0.5f)
            c.addHead(MeshBuilder.createCylinder(0.115f, 0.115f, 0.05f, 14), 0xFFFFF8DC.toInt(), tx = side * 0.62f, ty = 0.70f, tz = 1.94f, rx = PI.toFloat() * 0.5f)
            c.addAmber(MeshBuilder.createSphere(0.038f, 8, 8), amber, tx = side * 0.44f, ty = 0.60f, tz = 1.88f)
        }

        // Sculpted Patina '32 Ford Cab Lower Body (tapers forward at firewall z = +0.52!) + Chopped Pickup Bed
        val cabLowerProf = listOf(
            0.54f to 0.40f, 0.54f to 0.94f, -0.96f to 0.94f, -0.96f to 0.40f
        )
        c.addBody(MeshBuilder.createExtrudedProfile(cabLowerProf, 1.24f, bevel = 0.03f, topTaperX = 0.08f), p)
        // Firewall recessed dark plate
        c.addTrim(MeshBuilder.createBox(1.12f, 0.46f, 0.05f), darkSteel, ty = 0.66f, tz = 0.55f)

        // Chopped '32 Ford Greenhouse via CabinBuilder (boxy visor brow & split vintage windshield)
        CabinBuilder.assembleCabin(
            CabinSpec(
                zFrontBot = 0.46f, yFrontBot = 0.935f, wFrontBot = 0.57f,
                zFrontTop = 0.32f, yFrontTop = 1.385f, wFrontTop = 0.50f,
                zRearBot = -0.94f, yRearBot = 0.935f, wRearBot = 0.57f,
                zRearTop = -0.88f, yRearTop = 1.380f, wRearTop = 0.50f,
                midRoofZ = -0.28f, midRoofY = 1.400f, midRoofW = 0.51f,
                midBeltZ = -0.24f, midBeltY = 0.935f, midBeltW = 0.58f,
                roofCrownY = 0.020f,
                windshieldCrownZ = 0.014f,
                rearGlassCrownZ = 0.010f,
                aPillarWidthZ = 0.064f,
                cPillarBotWidthZ = 0.145f,
                cPillarTopWidthZ = 0.125f,
                hasCenterWindshieldBar = true,
                roofColor = p,
                pillarColor = p,
                bPillarColor = p,
                trimColor = darkSteel
            ),
            c
        )

        // Sun visor over chopped windshield + round vintage mirror
        c.addBody(MeshBuilder.createBox(1.02f, 0.035f, 0.16f), s, ty = 1.39f, tz = 0.39f, rx = 0.25f)
        c.addChrome(MeshBuilder.createCylinder(0.065f, 0.065f, 0.035f, 12), chrome, tx = 0.68f, ty = 1.02f, tz = 0.34f, rx = PI.toFloat() * 0.5f)

        // Short Chopped Rat Pickup Bed behind cab (z = -0.98..-1.92) w/ recessed weathered wood planks!
        c.addTrim(MeshBuilder.createBox(1.12f, 0.06f, 0.92f), woodBed, ty = 0.58f, tz = -1.45f)
        for (side in floatArrayOf(-1f, 1f)) {
            c.addBody(MeshBuilder.createBox(0.07f, 0.42f, 0.96f), p, tx = side * 0.59f, ty = 0.68f, tz = -1.45f)
            c.addBody(MeshBuilder.createBox(0.11f, 0.04f, 0.98f), s, tx = side * 0.60f, ty = 0.89f, tz = -1.45f)
            // Classic round vintage Model-A taillights
            c.addChrome(MeshBuilder.createCylinder(0.088f, 0.088f, 0.06f, 12), chrome, tx = side * 0.50f, ty = 0.62f, tz = -1.94f, rx = PI.toFloat() * 0.5f)
            c.addTail(MeshBuilder.createCylinder(0.068f, 0.068f, 0.05f, 12), redTail, tx = side * 0.50f, ty = 0.62f, tz = -1.96f, rx = PI.toFloat() * 0.5f)
        }
        c.addBody(MeshBuilder.createBox(1.24f, 0.40f, 0.07f), p, ty = 0.68f, tz = -1.91f)

        return CarBlueprint(
            spec.bodyStyle, WheelStyle.RAT_LUG,
            wheelR, 0.30f, trackX, frontAxleZ, rearAxleZ,
            roofY = 1.40f, hoodY = 0.96f, lengthZ = 4.18f, rearWheelWidth = 0.38f
        )
    }

    // ---------------------------------------------------------------------------------------------
    // SHARED SCULPTED MESH BUILDERS (OPEN WHEEL CUTOUTS, FLARES, & CLAMSHELL HOOD)
    // ---------------------------------------------------------------------------------------------
    private fun buildBoxySidePanel(
        side: Float,
        zFrontNose: Float,
        zRearTail: Float,
        frontAxleZ: Float,
        rearAxleZ: Float,
        archRadius: Float,
        wheelY: Float,
        yBotRocker: Float,
        yBeltFront: Float,
        yBeltRear: Float,
        xHalfBot: Float,
        xHalfMid: Float,
        xHalfTop: Float,
        taperNoseScale: Float = 0.92f
    ): MeshData {
        val zStations = ArrayList<Float>()
        fun addArchStations(cz: Float) {
            for (k in 0..8) {
                val ang = PI.toFloat() * (1f - k / 8f)
                zStations.add(cz + cos(ang) * archRadius)
            }
        }
        zStations.add(zFrontNose)
        zStations.add((zFrontNose + frontAxleZ + archRadius) * 0.5f)
        addArchStations(frontAxleZ)
        zStations.add(frontAxleZ - archRadius - 0.14f)
        zStations.add((frontAxleZ + rearAxleZ) * 0.5f)
        zStations.add(rearAxleZ + archRadius + 0.14f)
        addArchStations(rearAxleZ)
        zStations.add((zRearTail + rearAxleZ - archRadius) * 0.5f)
        zStations.add(zRearTail)

        val sortedZs = zStations.sortedDescending()
        val totalSpanZ = (zFrontNose - zRearTail).coerceAtLeast(1f)
        val grid = ArrayList<List<FloatArray>>(sortedZs.size)

        for (z in sortedZs) {
            val tzNorm = ((zFrontNose - z) / totalSpanZ).coerceIn(0f, 1f)
            val yTop = yBeltFront + (yBeltRear - yBeltFront) * tzNorm
            val yBot = when {
                abs(z - frontAxleZ) < archRadius - 0.005f -> {
                    val dx = z - frontAxleZ
                    wheelY + sqrt((archRadius * archRadius - dx * dx).coerceAtLeast(0f))
                }
                abs(z - rearAxleZ) < archRadius - 0.005f -> {
                    val dx = z - rearAxleZ
                    wheelY + sqrt((archRadius * archRadius - dx * dx).coerceAtLeast(0f))
                }
                else -> yBotRocker
            }
            val noseTaper = if (z > frontAxleZ + 0.18f) {
                val u = ((z - (frontAxleZ + 0.18f)) / max(0.01f, zFrontNose - (frontAxleZ + 0.18f))).coerceIn(0f, 1f)
                1f - (1f - taperNoseScale) * u * u
            } else 1f

            val xb = xHalfBot * noseTaper
            val xm = xHalfMid * noseTaper
            val xt = xHalfTop * noseTaper
            val yMid = yBot + (yTop - yBot) * 0.58f
            val yUnder = (yBot - 0.01f).coerceAtLeast(yBotRocker)

            grid.add(
                listOf(
                    floatArrayOf(side * (xb - 0.07f), yUnder, z),
                    floatArrayOf(side * xb, yBot, z),
                    floatArrayOf(side * xm, yMid, z),
                    floatArrayOf(side * xt, yTop, z),
                    floatArrayOf(side * (xt - 0.10f), yTop - 0.015f, z)
                )
            )
        }
        return MeshBuilder.createSmoothGrid(grid, outX = side, outY = 0.08f, outZ = 0f, creaseRow = -1)
    }

    private fun buildTrapezoidFlare(
        side: Float,
        centerZ: Float,
        wheelY: Float,
        innerX: Float,
        outerX: Float,
        isFront: Boolean
    ): MeshData {
        // High-clearance octagonal/trapezoid Jeep/offroad flare profile cleanly surrounding the wheel arch
        val angles = if (isFront) {
            floatArrayOf(-0.22f, 0.25f, 0.85f, 1.35f, 1.78f, 2.28f, 2.86f, 3.22f)
        } else {
            floatArrayOf(-0.18f, 0.25f, 0.85f, 1.35f, 1.78f, 2.28f, 2.86f, 3.26f)
        }
        val rInner = 0.495f
        val rOuter = 0.575f
        val grid = ArrayList<List<FloatArray>>(angles.size)
        for (a in angles) {
            val ca = cos(a); val sa = sin(a)
            val zIn = centerZ + ca * rInner
            val yIn = wheelY + sa * rInner
            val zOut = centerZ + ca * rOuter
            val yOut = wheelY + sa * rOuter
            grid.add(
                listOf(
                    floatArrayOf(side * (innerX - 0.02f), yIn, zIn),
                    floatArrayOf(side * outerX, yOut, zOut),
                    floatArrayOf(side * (outerX - 0.02f), yOut - 0.055f, zOut - ca * 0.04f),
                    floatArrayOf(side * (innerX - 0.03f), yIn - 0.02f, zIn)
                )
            )
        }
        return MeshBuilder.createSmoothGrid(grid, outX = side, outY = 0.45f, outZ = 0f)
    }

    private fun buildTaperedHood(
        zCowl: Float,
        yCowl: Float,
        halfWCowl: Float,
        zFront: Float,
        yFront: Float,
        halfWFront: Float,
        crownY: Float
    ): MeshData {
        val xsNorm = floatArrayOf(-1f, -0.68f, -0.34f, 0f, 0.34f, 0.68f, 1f)
        val grid = ArrayList<List<FloatArray>>(6)
        for (ri in 0..5) {
            val t = ri / 5f
            val z = zCowl + (zFront - zCowl) * t
            val yBase = yCowl + (yFront - yCowl) * t
            val hw = halfWCowl + (halfWFront - halfWCowl) * (t * t * 0.65f + t * 0.35f)
            grid.add(
                xsNorm.map { xn ->
                    val crown = (1f - xn * xn) * crownY * (1f - 0.18f * t)
                    floatArrayOf(xn * hw, yBase + crown, z)
                }
            )
        }
        return MeshBuilder.createSmoothGrid(grid, outX = 0f, outY = 1f, outZ = 0.15f)
    }
}
