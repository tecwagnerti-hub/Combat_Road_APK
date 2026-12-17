package com.example.combatroad.gl

import android.opengl.GLES30
import android.opengl.Matrix
import com.example.combatroad.game.Catalog
import com.example.combatroad.model.*
import kotlin.math.*

data class CarVisualTemplate(
    val bodyMesh: Mesh,
    val trimMesh: Mesh,
    val chromeMesh: Mesh?,
    val tailEmissiveMesh: Mesh,
    val headEmissiveMesh: Mesh,
    val amberEmissiveMesh: Mesh?,
    val wheelStyle: WheelStyle,
    val wheelRadius: Float,
    val wheelWidth: Float,
    val wheelTrackX: Float,
    val frontAxleZ: Float,
    val rearAxleZ: Float,
    val decalLayers: List<Pair<Int, Mesh>>, // 1 = herbie hood, 2 = racing stripe, 3 = uno grille, 4 = herbie door, 5 = mercosul plate
    val tintedGlassMesh: Mesh? = null,
    val hasBumblebeeRig: Boolean = false,
    val hasParedaoRig: Boolean = false,
    val hasPoliceLightbar: Boolean = false,
    val roofY: Float = 1.38f,
    val hoodY: Float = 0.86f,
    val rearWheelWidth: Float = wheelWidth
) {
    fun dispose() {
        bodyMesh.dispose()
        trimMesh.dispose()
        chromeMesh?.dispose()
        tailEmissiveMesh.dispose()
        headEmissiveMesh.dispose()
        amberEmissiveMesh?.dispose()
        tintedGlassMesh?.dispose()
        decalLayers.forEach { it.second.dispose() }
    }
}

class CarBuilder(private val textures: TextureManager) {

    private val templateCache = HashMap<String, CarVisualTemplate>()
    private val wheelMeshes = HashMap<WheelStyle, Mesh>()

    private val lazyMeshes = mutableListOf<Mesh>()
    private fun lazyMesh(builder: () -> Mesh): Lazy<Mesh> = lazy(LazyThreadSafetyMode.NONE) {
        builder().also { lazyMeshes.add(it) }
    }

    val shadowQuadMesh: Mesh = MeshBuilder.createPlaneXZ(2.9f, 5.4f).toMesh()
    val headlightPoolMesh: Mesh by lazyMesh { MeshBuilder.createPlaneXZ(4.6f, 12.2f).toMesh() }
    val shieldSphereMesh: Mesh by lazyMesh { MeshBuilder.createSphere(2.45f, 16, 10).toMesh() }
    val shieldRingMesh: Mesh by lazyMesh {
        MeshBuilder.transformMesh(
            MeshBuilder.createTorus(2.42f, 0.06f, 8, 24),
            rx = PI.toFloat() * 0.5f
        ).toMesh()
    }
    val flameOuterMesh: Mesh by lazyMesh {
        MeshBuilder.transformMesh(MeshBuilder.createCone(0.20f, 1.15f, 10), rx = -PI.toFloat() * 0.5f).toMesh()
    }
    val flameCoreMesh: Mesh by lazyMesh {
        MeshBuilder.transformMesh(MeshBuilder.createCone(0.11f, 0.72f, 8), rx = -PI.toFloat() * 0.5f).toMesh()
    }

    // Bumblebee articulated robot parts (lazy)
    val botTorsoMesh: Mesh by lazyMesh {
        MeshBuilder.merge(
            listOf(
                MeshBuilder.colorize(MeshBuilder.createTaperedBox(1.15f, 0.95f, 0.72f, 1.15f, 0.95f), 0xFFFACC15.toInt()),
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(0.68f, 0.42f, 0.76f), ty = -0.1f), 0xFF1E293B.toInt())
            ),
            forceColors = true
        ).toMesh()
    }
    val botHeadMesh: Mesh by lazyMesh {
        MeshBuilder.merge(
            listOf(
                MeshBuilder.colorize(MeshBuilder.createTaperedBox(0.42f, 0.44f, 0.42f, 0.85f, 0.85f), 0xFFFACC15.toInt()),
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(0.08f, 0.2f, 0.14f), tx = -0.22f, ty = 0.18f, rz = 0.35f), 0xFFFACC15.toInt()),
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(0.08f, 0.2f, 0.14f), tx = 0.22f, ty = 0.18f, rz = -0.35f), 0xFFFACC15.toInt())
            ),
            forceColors = true
        ).toMesh()
    }
    val botVisorMesh: Mesh by lazyMesh { MeshBuilder.colorize(MeshBuilder.createBox(0.32f, 0.1f, 0.08f), 0xFF38BDF8.toInt()).toMesh() }
    val botArmMesh: Mesh by lazyMesh {
        MeshBuilder.merge(
            listOf(
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(0.24f, 0.46f, 0.24f), ty = -0.2f), 0xFFFACC15.toInt()),
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(0.26f, 0.42f, 0.26f), ty = -0.62f), 0xFF1E293B.toInt())
            ),
            forceColors = true
        ).toMesh()
    }
    val botLegMesh: Mesh by lazyMesh {
        MeshBuilder.merge(
            listOf(
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(0.32f, 0.56f, 0.34f), ty = -0.28f), 0xFF1E293B.toInt()),
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(0.36f, 0.22f, 0.54f), ty = -0.64f, tz = 0.1f), 0xFFFACC15.toInt())
            ),
            forceColors = true
        ).toMesh()
    }
    val botWingMesh: Mesh by lazyMesh { MeshBuilder.colorize(MeshBuilder.createTaperedBox(0.95f, 0.48f, 0.08f, 0.65f, 1f), 0xFFFACC15.toInt()).toMesh() }
    val botPodMesh: Mesh by lazyMesh { MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCylinder(0.14f, 0.18f, 0.52f, 10), rx = PI.toFloat() * 0.5f), 0xFF0EA5E9.toInt()).toMesh() }

    // Saveiro Paredao rig (lazy)
    val paredaoWallMesh: Mesh by lazyMesh { MeshBuilder.colorize(MeshBuilder.createBox(1.56f, 0.88f, 0.52f), 0xFF0F172A.toInt()).toMesh() }
    val paredaoSpeakerConeMesh: Mesh by lazyMesh {
        MeshBuilder.merge(
            listOf(
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCylinder(0.25f, 0.20f, 0.12f, 14), rx = PI.toFloat() * 0.5f), 0xFF334155.toInt()),
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createSphere(0.105f, 10, 8), tz = 0.04f), 0xFF0EA5E9.toInt())
            ),
            forceColors = true
        ).toMesh()
    }
    val paredaoLedBarMesh: Mesh by lazyMesh { MeshBuilder.createBox(1.50f, 0.11f, 0.12f).toMesh() }

    // Police siren lightbar (lazy)
    val policeBarBaseMesh: Mesh by lazyMesh { MeshBuilder.colorize(MeshBuilder.createBox(1.02f, 0.11f, 0.24f), 0xFF1E293B.toInt()).toMesh() }
    val policeBarRedMesh: Mesh by lazyMesh { MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(0.42f, 0.14f, 0.26f), tx = -0.26f), 0xFFEF4444.toInt()).toMesh() }
    val policeBarBlueMesh: Mesh by lazyMesh { MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(0.42f, 0.14f, 0.26f), tx = 0.26f), 0xFF3B82F6.toInt()).toMesh() }

    fun getTemplate(spec: CarSpec): CarVisualTemplate {
        val key = "${spec.id}_${spec.bodyStyle.name}_${spec.primaryHex}_${spec.secondaryHex}_${spec.accentHex}_${spec.paletteId ?: ""}"
        return templateCache.getOrPut(key) { buildCarTemplate(spec) }
    }

    private fun buildCarTemplate(spec: CarSpec): CarVisualTemplate {
        val bodyParts = mutableListOf<MeshData>()
        val trimParts = mutableListOf<MeshData>()
        val chromeParts = mutableListOf<MeshData>()
        val headParts = mutableListOf<MeshData>()
        val tailParts = mutableListOf<MeshData>()
        val amberParts = mutableListOf<MeshData>()
        val extraDecalData = mutableListOf<Pair<Int, MeshData>>()
        val tintedGlassParts = mutableListOf<MeshData>()

        val bp = CarBodyParts.assembleCarGeometry(
            spec, bodyParts, trimParts, headParts, tailParts, chromeParts, amberParts, extraDecalData, tintedGlassParts
        )

        val beetleSkin = Catalog.getBeetleSkin(spec)
        val fordGtSkin = Catalog.getFordGtSkin(spec)
        val isBeetle = spec.bodyStyle == CarBodyStyle.BEETLE
        val isPoliceCar = spec.bodyStyle == CarBodyStyle.RANGER_POLICE || (isBeetle && beetleSkin == BeetleSkin.POLICE)
        val isBumblebee = isBeetle && beetleSkin == BeetleSkin.BUMBLEBEE
        val isParedao = spec.bodyStyle == CarBodyStyle.SAVEIRO_PAREDAO

        val decalLayers = extraDecalData.map { (texType, mData) -> texType to mData.toMesh() }.toMutableList()
        when {
            spec.bodyStyle == CarBodyStyle.FORDGT && (
                fordGtSkin == FordGtSkin.MK2_GULF_1 ||
                fordGtSkin == FordGtSkin.MK2_WHITE_66 ||
                fordGtSkin == FordGtSkin.GT06_GULF_01 ||
                fordGtSkin == FordGtSkin.GT21_HERITAGE_98
            ) -> {
                decalLayers.add(2 to MeshBuilder.transformMesh(MeshBuilder.createPlaneXZ(1.18f, 3.65f), ty = 1.10f, tz = -0.06f).toMesh())
            }
            spec.bodyStyle == CarBodyStyle.MUSTANG60 || spec.bodyStyle == CarBodyStyle.MUSCLE || spec.bodyStyle == CarBodyStyle.TRACKCAR -> {
                decalLayers.add(2 to MeshBuilder.transformMesh(MeshBuilder.createPlaneXZ(1.06f, 3.55f), ty = bp.hoodY + 0.02f, tz = 0.25f).toMesh())
            }
        }

        return CarVisualTemplate(
            bodyMesh = MeshBuilder.merge(bodyParts, forceColors = true).toMesh(),
            trimMesh = MeshBuilder.merge(trimParts, forceColors = true).toMesh(),
            chromeMesh = if (chromeParts.isNotEmpty()) MeshBuilder.merge(chromeParts, forceColors = true).toMesh() else null,
            tailEmissiveMesh = MeshBuilder.merge(tailParts, forceColors = true).toMesh(),
            headEmissiveMesh = MeshBuilder.merge(headParts, forceColors = true).toMesh(),
            amberEmissiveMesh = if (amberParts.isNotEmpty()) MeshBuilder.merge(amberParts, forceColors = true).toMesh() else null,
            wheelStyle = bp.wheelStyle,
            wheelRadius = bp.wheelRadius,
            wheelWidth = bp.wheelWidth,
            wheelTrackX = bp.wheelTrackX,
            frontAxleZ = bp.frontAxleZ,
            rearAxleZ = bp.rearAxleZ,
            decalLayers = decalLayers,
            tintedGlassMesh = if (tintedGlassParts.isNotEmpty()) MeshBuilder.merge(tintedGlassParts, forceColors = true).toMesh() else null,
            hasBumblebeeRig = isBumblebee,
            hasParedaoRig = isParedao,
            hasPoliceLightbar = isPoliceCar,
            roofY = bp.roofY,
            hoodY = bp.hoodY,
            rearWheelWidth = bp.rearWheelWidth
        )
    }

    fun drawCar(
        lit: ShaderProgram,
        unlit: ShaderProgram,
        racer: RacerState,
        viewProj: FloatArray,
        isBraking: Boolean,
        wheelSpin: Float,
        steerAngle: Float,
        raceTime: Float,
        bumblebeeRatio: Float = racer.bumblebeeBotRatio,
        isInTunnelOrNight: Boolean = false
    ) {
        val tmpl = getTemplate(racer.carSpec)
        val modelMat = FloatArray(16)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, racer.x, racer.y + racer.airHeight + racer.hopY, racer.z)
        Matrix.rotateM(modelMat, 0, racer.heading * 57.29578f, 0f, 1f, 0f)
        if (racer.slopeGrade != 0f) {
            Matrix.rotateM(modelMat, 0, (-asin(racer.slopeGrade.coerceIn(-0.45f, 0.45f))) * 57.29578f, 1f, 0f, 0f)
        }
        val rollDeg = (racer.bumpTiltZ + racer.rolloverAngleZ) * 57.29578f
        val pitchDeg = (racer.bumpPitchX + racer.rolloverAngleX) * 57.29578f
        if (rollDeg != 0f) Matrix.rotateM(modelMat, 0, rollDeg, 0f, 0f, 1f)
        if (pitchDeg != 0f) Matrix.rotateM(modelMat, 0, pitchDeg, 1f, 0f, 0f)

        // Sculpted 4-wheel contact shadow + tunnel headlight cone pool
        if (racer.airHeight < 4.5f) {
            GLES30.glEnable(GLES30.GL_BLEND)
            GLES30.glDepthMask(false)
            unlit.use()
            val shMat = FloatArray(16)
            Matrix.setIdentityM(shMat, 0)
            Matrix.translateM(shMat, 0, racer.x, racer.y + 0.045f, racer.z)
            Matrix.rotateM(shMat, 0, racer.heading * 57.29578f, 0f, 1f, 0f)
            val mvpSh = FloatArray(16)
            Matrix.multiplyMM(mvpSh, 0, viewProj, 0, shMat, 0)
            unlit.setMat4("uMvpMatrix", mvpSh)
            unlit.setVec2("uUvScale", 1f, 1f)
            unlit.setInt("uUseTexture", 1)
            unlit.setInt("uUseVertexColor", 0)
            val shAlpha = (0.82f * (1f - racer.airHeight * 0.16f)).coerceIn(0.1f, 0.85f)
            unlit.setVec4("uColor", 1f, 1f, 1f, shAlpha)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.shadowTexId)
            unlit.setInt("uTexture", 0)
            shadowQuadMesh.draw()

            if (isInTunnelOrNight && racer.wreckTimer <= 0f) {
                val hlMat = FloatArray(16)
                Matrix.setIdentityM(hlMat, 0)
                Matrix.translateM(hlMat, 0, racer.x, racer.y + 0.055f, racer.z)
                Matrix.rotateM(hlMat, 0, racer.heading * 57.29578f, 0f, 1f, 0f)
                Matrix.translateM(hlMat, 0, 0f, 0f, 8.2f)
                val mvpHl = FloatArray(16)
                Matrix.multiplyMM(mvpHl, 0, viewProj, 0, hlMat, 0)
                unlit.setMat4("uMvpMatrix", mvpHl)
                unlit.setVec4("uColor", 1f, 0.98f, 0.86f, 0.62f)
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.headlightPoolTexId)
                headlightPoolMesh.draw()
            }
            GLES30.glDepthMask(true)
        }

        lit.use()
        val hitFlash = (racer.hitFlashTimer / 0.14f).coerceIn(0f, 1f)
        val carScale = 1f - bumblebeeRatio * 0.82f

        if (carScale > 0.08f) {
            val chassisMat = FloatArray(16)
            Matrix.setIdentityM(chassisMat, 0)
            Matrix.multiplyMM(chassisMat, 0, modelMat, 0, FloatArray(16).apply { Matrix.setIdentityM(this, 0) }, 0)
            Matrix.scaleM(chassisMat, 0, carScale, carScale, carScale)

            // Clean satin-gloss automotive paint, rubber/glass trim, & subtle chrome
            drawLitMesh(lit, tmpl.bodyMesh, chassisMat, viewProj, roughness = 0.34f, metalness = 0.22f, hitFlash = hitFlash)
            drawLitMesh(lit, tmpl.trimMesh, chassisMat, viewProj, roughness = 0.44f, metalness = 0.12f, hitFlash = hitFlash)
            tmpl.chromeMesh?.let { cm ->
                drawLitMesh(lit, cm, chassisMat, viewProj, roughness = 0.24f, metalness = 0.65f, hitFlash = hitFlash)
            }
            val headGlow = if (isInTunnelOrNight) 0.95f else 0.42f
            drawLitMesh(
                lit, tmpl.headEmissiveMesh, chassisMat, viewProj,
                emissiveX = headGlow, emissiveY = headGlow, emissiveZ = headGlow * 0.86f,
                roughness = 0.22f, metalness = 0.1f, hitFlash = hitFlash
            )
            val tailBoost = if (isBraking) 1.15f else 0.34f
            drawLitMesh(
                lit, tmpl.tailEmissiveMesh, chassisMat, viewProj,
                emissiveX = tailBoost, emissiveY = 0.06f, emissiveZ = 0.06f,
                roughness = 0.24f, metalness = 0.1f, hitFlash = hitFlash
            )
            tmpl.amberEmissiveMesh?.let { am ->
                drawLitMesh(
                    lit, am, chassisMat, viewProj,
                    emissiveX = 0.28f, emissiveY = 0.16f, emissiveZ = 0.01f,
                    roughness = 0.22f, metalness = 0.1f, hitFlash = hitFlash
                )
            }

            // Optional roof/hood/door/plate decals
            if (tmpl.decalLayers.isNotEmpty()) {
                GLES30.glEnable(GLES30.GL_BLEND)
                GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
                for ((texType, dMesh) in tmpl.decalLayers) {
                    val texId = when (texType) {
                        1 -> textures.herbieDecalTexId
                        2 -> textures.racingStripeTexId
                        3 -> textures.unoGrilleTexId
                        4 -> textures.herbieDoorTexId
                        5 -> textures.fuscaPlateTexId
                        6 -> textures.mysteryMachineSideTexId
                        7 -> textures.raceTaxiDoorTexId
                        8 -> textures.astraTribalSideTexId
                        9 -> textures.kombosaPlateTexId
                        10 -> textures.golfNextLevelSideTexId
                        11 -> textures.golfDarkShineSideTexId
                        12 -> textures.golfNextLevelHoodTexId
                        13 -> textures.golfDarkShineHoodTexId
                        14 -> textures.celtaRollCageRearTexId
                        else -> continue
                    }
                    GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
                    drawLitMesh(
                        lit, dMesh, chassisMat, viewProj,
                        useTexture = true, useVertexColor = false,
                        roughness = 0.36f, metalness = 0.10f, hitFlash = hitFlash
                    )
                }
                GLES30.glDisable(GLES30.GL_BLEND)
            }

            // Optional translucent tinted cabin glass (e.g., over interior roll cages)
            tmpl.tintedGlassMesh?.let { tgMesh ->
                GLES30.glEnable(GLES30.GL_BLEND)
                GLES30.glDepthMask(false)
                drawLitMesh(
                    lit, tgMesh, chassisMat, viewProj,
                    roughness = 0.16f, metalness = 0.18f, hitFlash = hitFlash, opacity = 0.54f
                )
                GLES30.glDepthMask(true)
                GLES30.glDisable(GLES30.GL_BLEND)
            }

            // 4 Wheels matching authentic WheelStyle (built on demand)
            val activeWheelMesh = wheelMeshes.getOrPut(tmpl.wheelStyle) {
                CarBodyParts.buildWheelMesh(tmpl.wheelStyle).toMesh()
            }
            val wheelPositions = arrayOf(
                floatArrayOf(-tmpl.wheelTrackX, tmpl.wheelRadius, tmpl.frontAxleZ, 1f),
                floatArrayOf(tmpl.wheelTrackX, tmpl.wheelRadius, tmpl.frontAxleZ, 1f),
                floatArrayOf(-tmpl.wheelTrackX, tmpl.wheelRadius, tmpl.rearAxleZ, 0f),
                floatArrayOf(tmpl.wheelTrackX, tmpl.wheelRadius, tmpl.rearAxleZ, 0f)
            )
            val wMat = FloatArray(16)
            val wRadiusScale = tmpl.wheelRadius / 0.36f
            for (wp in wheelPositions) {
                val isFront = wp[3] > 0.5f
                val wWidthScale = (if (isFront) tmpl.wheelWidth else tmpl.rearWheelWidth) / 0.28f
                Matrix.setIdentityM(wMat, 0)
                Matrix.multiplyMM(wMat, 0, chassisMat, 0, FloatArray(16).apply { Matrix.setIdentityM(this, 0) }, 0)
                Matrix.translateM(wMat, 0, wp[0], wp[1], wp[2])
                if (isFront && steerAngle != 0f) {
                    Matrix.rotateM(wMat, 0, steerAngle * 57.29578f, 0f, 1f, 0f)
                }
                Matrix.rotateM(wMat, 0, wheelSpin * 57.29578f, 1f, 0f, 0f)
                Matrix.scaleM(wMat, 0, wWidthScale, wRadiusScale, wRadiusScale)
                drawLitMesh(lit, activeWheelMesh, wMat, viewProj, roughness = 0.38f, metalness = 0.48f, hitFlash = hitFlash)
            }

            // Police siren lightbar
            if (tmpl.hasPoliceLightbar) {
                val barMat = FloatArray(16)
                Matrix.setIdentityM(barMat, 0)
                Matrix.multiplyMM(barMat, 0, chassisMat, 0, FloatArray(16).apply { Matrix.setIdentityM(this, 0) }, 0)
                Matrix.translateM(barMat, 0, 0f, tmpl.roofY + 0.1f, -0.15f)
                drawLitMesh(lit, policeBarBaseMesh, barMat, viewProj, roughness = 0.35f, metalness = 0.4f)
                val pulse = sin(raceTime * 16f)
                val redE = if (pulse >= 0f) 1.7f else 0.18f
                val blueE = if (pulse < 0f) 1.7f else 0.18f
                drawLitMesh(lit, policeBarRedMesh, barMat, viewProj, emissiveX = redE, emissiveY = 0.08f, emissiveZ = 0.08f)
                drawLitMesh(lit, policeBarBlueMesh, barMat, viewProj, emissiveX = 0.1f, emissiveY = 0.38f, emissiveZ = blueE)
            }

            // Saveiro Paredao animated speakers & RGB bar
            if (tmpl.hasParedaoRig) {
                val beat = 0.5f + 0.5f * sin(raceTime * 15f)
                val bassScale = 1f + beat * 0.22f
                val wallMat = FloatArray(16)
                Matrix.setIdentityM(wallMat, 0)
                Matrix.multiplyMM(wallMat, 0, chassisMat, 0, FloatArray(16).apply { Matrix.setIdentityM(this, 0) }, 0)
                Matrix.translateM(wallMat, 0, 0f, 1.24f, -1.25f)
                drawLitMesh(lit, paredaoWallMesh, wallMat, viewProj, roughness = 0.42f, metalness = 0.3f)
                for (sx in floatArrayOf(-0.44f, 0.44f)) {
                    for (sy in floatArrayOf(-0.18f, 0.18f)) {
                        val spMat = FloatArray(16)
                        Matrix.setIdentityM(spMat, 0)
                        Matrix.multiplyMM(spMat, 0, wallMat, 0, FloatArray(16).apply { Matrix.setIdentityM(this, 0) }, 0)
                        Matrix.translateM(spMat, 0, sx, sy, -0.26f)
                        Matrix.scaleM(spMat, 0, bassScale, bassScale, bassScale)
                        drawLitMesh(lit, paredaoSpeakerConeMesh, spMat, viewProj, emissiveX = 0.15f, emissiveY = 0.45f * beat, emissiveZ = 0.65f * beat)
                    }
                }
                val ledMat = FloatArray(16)
                Matrix.setIdentityM(ledMat, 0)
                Matrix.multiplyMM(ledMat, 0, wallMat, 0, FloatArray(16).apply { Matrix.setIdentityM(this, 0) }, 0)
                Matrix.translateM(ledMat, 0, 0f, 0.47f, -0.24f)
                val lr = 0.5f + 0.5f * sin(raceTime * 5f)
                val lg = 0.5f + 0.5f * sin(raceTime * 5f + 2.1f)
                val lb = 0.5f + 0.5f * sin(raceTime * 5f + 4.2f)
                drawLitMesh(lit, paredaoLedBarMesh, ledMat, viewProj, emissiveX = lr * 1.5f, emissiveY = lg * 1.5f, emissiveZ = lb * 1.5f, useVertexColor = false, baseR = lr, baseG = lg, baseB = lb)
            }
        }

        // Bumblebee articulated robot rig when transformed
        if (tmpl.hasBumblebeeRig && bumblebeeRatio > 0.04f) {
            drawBumblebeeRig(lit, modelMat, viewProj, bumblebeeRatio, raceTime, hitFlash)
        }

        // Dual-layer plasma Nitro exhaust flames (outer cyan aura + white-hot core)
        if (racer.boostTimer > 0f && racer.wreckTimer <= 0f) {
            val flicker = 0.85f + 0.42f * sin(raceTime * 42f)
            GLES30.glEnable(GLES30.GL_BLEND)
            for (ex in floatArrayOf(-0.42f, 0.42f)) {
                val fMat = FloatArray(16)
                Matrix.setIdentityM(fMat, 0)
                Matrix.multiplyMM(fMat, 0, modelMat, 0, FloatArray(16).apply { Matrix.setIdentityM(this, 0) }, 0)
                Matrix.translateM(fMat, 0, ex, 0.34f, -2.35f)
                Matrix.scaleM(fMat, 0, flicker, flicker, 1.15f + flicker * 0.45f)
                drawLitMesh(
                    lit, flameOuterMesh, fMat, viewProj,
                    useVertexColor = false,
                    baseR = 0.14f, baseG = 0.78f, baseB = 1f,
                    emissiveX = 0.25f, emissiveY = 1.05f, emissiveZ = 1.55f,
                    opacity = 0.82f
                )
                drawLitMesh(
                    lit, flameCoreMesh, fMat, viewProj,
                    useVertexColor = false,
                    baseR = 0.92f, baseG = 0.98f, baseB = 1f,
                    emissiveX = 1.1f, emissiveY = 1.3f, emissiveZ = 1.5f
                )
            }
        }

        // Shield bubble + equatorial energy ring
        if (racer.shieldTimer > 0f) {
            GLES30.glEnable(GLES30.GL_BLEND)
            GLES30.glDepthMask(false)
            val sMat = FloatArray(16)
            Matrix.setIdentityM(sMat, 0)
            Matrix.multiplyMM(sMat, 0, modelMat, 0, FloatArray(16).apply { Matrix.setIdentityM(this, 0) }, 0)
            Matrix.translateM(sMat, 0, 0f, 0.72f, 0f)
            val pulse = 1f + 0.04f * sin(raceTime * 9f)
            Matrix.scaleM(sMat, 0, pulse, pulse * 0.72f, pulse * 1.12f)
            drawLitMesh(
                lit, shieldSphereMesh, sMat, viewProj,
                useVertexColor = false,
                baseR = 0.23f, baseG = 0.56f, baseB = 1f,
                emissiveX = 0.18f, emissiveY = 0.52f, emissiveZ = 1.05f,
                opacity = 0.30f
            )
            Matrix.rotateM(sMat, 0, raceTime * 125f, 0f, 1f, 0f)
            drawLitMesh(
                lit, shieldRingMesh, sMat, viewProj,
                useVertexColor = false,
                baseR = 0.45f, baseG = 0.88f, baseB = 1f,
                emissiveX = 0.45f, emissiveY = 0.98f, emissiveZ = 1.3f,
                opacity = 0.86f
            )
            GLES30.glDepthMask(true)
        }
    }

    private fun drawBumblebeeRig(
        lit: ShaderProgram,
        carModel: FloatArray,
        viewProj: FloatArray,
        ratio: Float,
        time: Float,
        hitFlash: Float
    ) {
        val hoverBob = sin(time * 7.5f) * 0.12f * ratio
        val robotBase = FloatArray(16)
        Matrix.setIdentityM(robotBase, 0)
        Matrix.multiplyMM(robotBase, 0, carModel, 0, FloatArray(16).apply { Matrix.setIdentityM(this, 0) }, 0)
        Matrix.translateM(robotBase, 0, 0f, 1.45f * ratio + hoverBob, 0f)
        Matrix.scaleM(robotBase, 0, ratio, ratio, ratio)

        drawLitMesh(lit, botTorsoMesh, robotBase, viewProj, roughness = 0.22f, metalness = 0.65f, hitFlash = hitFlash)

        val headM = FloatArray(16)
        Matrix.setIdentityM(headM, 0)
        Matrix.multiplyMM(headM, 0, robotBase, 0, FloatArray(16).apply { Matrix.setIdentityM(this, 0) }, 0)
        Matrix.translateM(headM, 0, 0f, 0.72f, 0.04f)
        Matrix.rotateM(headM, 0, sin(time * 2.5f) * 8f, 0f, 1f, 0f)
        drawLitMesh(lit, botHeadMesh, headM, viewProj, roughness = 0.20f, metalness = 0.58f, hitFlash = hitFlash)
        Matrix.translateM(headM, 0, 0f, 0.04f, 0.2f)
        drawLitMesh(lit, botVisorMesh, headM, viewProj, emissiveX = 0.2f, emissiveY = 0.9f, emissiveZ = 1.4f)

        val armSwing = sin(time * 9f) * 28f
        for (side in floatArrayOf(-1f, 1f)) {
            val aM = FloatArray(16)
            Matrix.setIdentityM(aM, 0)
            Matrix.multiplyMM(aM, 0, robotBase, 0, FloatArray(16).apply { Matrix.setIdentityM(this, 0) }, 0)
            Matrix.translateM(aM, 0, side * 0.76f, 0.34f, 0f)
            Matrix.rotateM(aM, 0, side * armSwing, 1f, 0f, 0f)
            Matrix.rotateM(aM, 0, side * -12f, 0f, 0f, 1f)
            drawLitMesh(lit, botArmMesh, aM, viewProj, roughness = 0.25f, metalness = 0.55f, hitFlash = hitFlash)
        }

        val legSwing = cos(time * 9f) * 18f
        for (side in floatArrayOf(-1f, 1f)) {
            val lM = FloatArray(16)
            Matrix.setIdentityM(lM, 0)
            Matrix.multiplyMM(lM, 0, robotBase, 0, FloatArray(16).apply { Matrix.setIdentityM(this, 0) }, 0)
            Matrix.translateM(lM, 0, side * 0.32f, -0.5f, 0f)
            Matrix.rotateM(lM, 0, side * legSwing, 1f, 0f, 0f)
            drawLitMesh(lit, botLegMesh, lM, viewProj, roughness = 0.28f, metalness = 0.52f, hitFlash = hitFlash)
        }

        for (side in floatArrayOf(-1f, 1f)) {
            val wM = FloatArray(16)
            Matrix.setIdentityM(wM, 0)
            Matrix.multiplyMM(wM, 0, robotBase, 0, FloatArray(16).apply { Matrix.setIdentityM(this, 0) }, 0)
            Matrix.translateM(wM, 0, side * 0.65f, 0.38f, -0.36f)
            Matrix.rotateM(wM, 0, side * -28f, 0f, 1f, 0f)
            Matrix.rotateM(wM, 0, side * 22f, 0f, 0f, 1f)
            drawLitMesh(lit, botWingMesh, wM, viewProj, roughness = 0.20f, metalness = 0.58f, hitFlash = hitFlash)

            val pM = FloatArray(16)
            Matrix.setIdentityM(pM, 0)
            Matrix.multiplyMM(pM, 0, robotBase, 0, FloatArray(16).apply { Matrix.setIdentityM(this, 0) }, 0)
            Matrix.translateM(pM, 0, side * 0.42f, -0.05f, -0.52f)
            drawLitMesh(lit, botPodMesh, pM, viewProj, emissiveX = 0.2f, emissiveY = 0.85f, emissiveZ = 1.4f)
        }
    }

    private fun drawLitMesh(
        lit: ShaderProgram,
        mesh: Mesh,
        modelMat: FloatArray,
        viewProj: FloatArray,
        useTexture: Boolean = false,
        useVertexColor: Boolean = true,
        baseR: Float = 1f,
        baseG: Float = 1f,
        baseB: Float = 1f,
        emissiveX: Float = 0f,
        emissiveY: Float = 0f,
        emissiveZ: Float = 0f,
        roughness: Float = 0.32f,
        metalness: Float = 0.35f,
        hitFlash: Float = 0f,
        opacity: Float = 1f
    ) {
        val mvp = FloatArray(16)
        Matrix.multiplyMM(mvp, 0, viewProj, 0, modelMat, 0)
        val normMat = extractNormalMat3(modelMat)
        lit.setMat4("uMvpMatrix", mvp)
        lit.setMat4("uModelMatrix", modelMat)
        lit.setMat3("uNormalMatrix", normMat)
        lit.setVec2("uUvScale", 1f, 1f)
        lit.setInt("uUseTexture", if (useTexture) 1 else 0)
        lit.setInt("uUseVertexColor", if (useVertexColor && mesh.hasVertexColors) 1 else 0)
        lit.setVec4("uBaseColor", baseR, baseG, baseB, 1f)
        lit.setVec3("uEmissiveColor", emissiveX, emissiveY, emissiveZ)
        lit.setFloat("uRoughness", roughness)
        lit.setFloat("uMetalness", metalness)
        lit.setFloat("uHitFlash", hitFlash)
        lit.setFloat("uOpacity", opacity)
        if (useTexture) lit.setInt("uTexture", 0)
        mesh.draw()
    }

    private fun extractNormalMat3(m: FloatArray): FloatArray = floatArrayOf(
        m[0], m[1], m[2],
        m[4], m[5], m[6],
        m[8], m[9], m[10]
    )

    fun dispose() {
        templateCache.values.forEach { it.dispose() }
        templateCache.clear()
        wheelMeshes.values.forEach { it.dispose() }
        wheelMeshes.clear()
        shadowQuadMesh.dispose()
        lazyMeshes.forEach { it.dispose() }
        lazyMeshes.clear()
    }
}
