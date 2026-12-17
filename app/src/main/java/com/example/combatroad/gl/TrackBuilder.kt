package com.example.combatroad.gl

import android.opengl.GLES30
import android.opengl.Matrix
import com.example.combatroad.game.TrackMath
import com.example.combatroad.model.*
import kotlin.math.*

class RoadRibbonChunk(
    val cx: Float,
    val cy: Float,
    val cz: Float,
    val radius: Float,
    val roadMesh: Mesh,
    val leftCurbMesh: Mesh,
    val rightCurbMesh: Mesh,
    val shoulderMesh: Mesh,
    val structureMesh: Mesh?,
    val emissiveMesh: Mesh?
) {
    fun dispose() {
        roadMesh.dispose()
        leftCurbMesh.dispose()
        rightCurbMesh.dispose()
        shoulderMesh.dispose()
        structureMesh?.dispose()
        emissiveMesh?.dispose()
    }
}

class BuiltTrackMeshes(
    val trackSpec: TrackSpec,
    val roadChunks: List<RoadRibbonChunk>,
    val terrainPatches: List<TerrainPatch>,
    val waterPatches: List<TerrainPatch>,
    val sceneryChunks: List<SceneryChunkData>,
    val chevronLeftMatrices: List<FloatArray>,
    val chevronRightMatrices: List<FloatArray>,
    val boostArrowMatrices: List<FloatArray>,
    val gantryCheckerMatrices: List<FloatArray>,
    val countdownLightPositions: List<FloatArray>,
    val billboardMatrices: List<FloatArray>
) {
    fun dispose() {
        roadChunks.forEach { it.dispose() }
        terrainPatches.forEach { it.dispose() }
        waterPatches.forEach { it.dispose() }
        sceneryChunks.forEach { it.dispose() }
    }
}

class TrackBuilder(private val textures: TextureManager) {

    // Tight sky dome drawn with GL_DEPTH_TEST disabled so it renders cleanly even at tightened far clips
    val skyDomeMesh: Mesh = MeshBuilder.createSphere(120f, 24, 16).toMesh()
    val studioGarageMesh: Mesh
    val studioPedestalMesh: Mesh
    val studioPedestalGlowMesh: Mesh
    val chevronSignMesh: Mesh
    val boostArrowQuadMesh: Mesh
    val checkerBannerMesh: Mesh
    val billboardPlaneMesh: Mesh
    val lightBulbMesh: Mesh

    init {
        chevronSignMesh = MeshBuilder.createPlaneXY(2.3f, 2.3f).toMesh()
        boostArrowQuadMesh = MeshBuilder.createPlaneXZ(3.2f, 5.2f).toMesh()
        checkerBannerMesh = MeshBuilder.createPlaneXY(16f, 2.1f).toMesh()
        billboardPlaneMesh = MeshBuilder.createPlaneXY(13f, 6.2f).toMesh()
        lightBulbMesh = MeshBuilder.createSphere(0.36f, 10, 8).toMesh()

        val garageParts = listOf(
            MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCylinder(16f, 16f, 0.25f, 32), ty = -0.14f), 0xFF0F172A.toInt()),
            MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCylinder(14f, 14f, 0.04f, 32), ty = 9.2f), 0xFF1E293B.toInt()),
            MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(32f, 10f, 0.8f), tz = -15f, ty = 4.8f), 0xFF111827.toInt()),
            MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(0.8f, 10f, 32f), tx = -15f, ty = 4.8f), 0xFF0F172A.toInt()),
            MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(0.8f, 10f, 32f), tx = 15f, ty = 4.8f), 0xFF0F172A.toInt())
        )
        studioGarageMesh = MeshBuilder.merge(garageParts, forceColors = true).toMesh()
        studioPedestalMesh = MeshBuilder.merge(
            listOf(
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCylinder(3.8f, 4.2f, 0.28f, 36), ty = -0.02f), 0xFF1E293B.toInt()),
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCylinder(3.2f, 3.2f, 0.06f, 36), ty = 0.14f), 0xFF0F172A.toInt())
            ),
            forceColors = true
        ).toMesh()
        studioPedestalGlowMesh = MeshBuilder.transformMesh(MeshBuilder.createTorus(3.65f, 0.08f, 8, 40), rx = PI.toFloat() * 0.5f, ty = 0.14f).toMesh()
    }

    fun buildTrackMeshes(spec: TrackSpec, track: BuiltTrack): BuiltTrackMeshes {
        val samples = track.samples
        val n = samples.size
        val halfW = track.roadWidth * 0.5f
        val isOpen = track.isPointToPoint
        val chunkSpan = 22
        val roadChunks = mutableListOf<RoadRibbonChunk>()

        val shoulderColor = when (spec.theme) {
            TrackTheme.COASTAL, TrackTheme.RIO_COAST -> 0xFFFDE68A.toInt()
            TrackTheme.CANYON -> 0xFFD97706.toInt()
            TrackTheme.ALPINE -> 0xFFE2E8F0.toInt()
            TrackTheme.NEON, TrackTheme.CYBERPUNK -> 0xFF1E293B.toInt()
            else -> spec.groundHex
        }
        val shR = ((shoulderColor ushr 16) and 0xFF) / 255f
        val shG = ((shoulderColor ushr 8) and 0xFF) / 255f
        val shB = (shoulderColor and 0xFF) / 255f
        val rCol = if (spec.theme == TrackTheme.NEON || spec.theme == TrackTheme.CYBERPUNK) 0xFF334155.toInt() else 0xFFCBD5E1.toInt()
        val cr = ((rCol ushr 16) and 0xFF) / 255f
        val cg = ((rCol ushr 8) and 0xFF) / 255f
        val cb = (rCol and 0xFF) / 255f

        var i0 = 0
        while (i0 < n - (if (isOpen) 1 else 0)) {
            val segs = minOf(chunkSpan, (if (isOpen) n - 1 else n) - i0)
            val vertCount = segs + 1

            val roadV = ArrayList<Float>(vertCount * 2 * 8)
            val roadI = ArrayList<Int>(segs * 6)
            val lcV = ArrayList<Float>(vertCount * 2 * 8)
            val lcI = ArrayList<Int>(segs * 6)
            val rcV = ArrayList<Float>(vertCount * 2 * 8)
            val rcI = ArrayList<Int>(segs * 6)
            val shV = ArrayList<Float>(vertCount * 4 * 12)
            val shI = ArrayList<Int>(segs * 12)

            val chunkStruct = mutableListOf<MeshData>()
            val chunkEmissive = mutableListOf<MeshData>()

            var minX = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE
            var minY = Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
            var minZ = Float.MAX_VALUE; var maxZ = -Float.MAX_VALUE

            for (k in 0..segs) {
                val idx = (i0 + k) % n
                val s = samples[idx]
                minX = min(minX, s.x); maxX = max(maxX, s.x)
                minY = min(minY, s.y); maxY = max(maxY, s.y)
                minZ = min(minZ, s.z); maxZ = max(maxZ, s.z)

                val vRoad = s.arcLength / 10f
                val vCurb = s.arcLength / 5.5f
                roadV.addAll(listOf(s.x - s.rx * halfW, s.y - s.ry * halfW + 0.02f * s.uy, s.z - s.rz * halfW, s.ux, s.uy, s.uz, 0f, vRoad))
                roadV.addAll(listOf(s.x + s.rx * halfW, s.y + s.ry * halfW + 0.02f * s.uy, s.z + s.rz * halfW, s.ux, s.uy, s.uz, 1f, vRoad))

                val inner = halfW; val outer = halfW + 1.45f
                lcV.addAll(listOf(s.x - s.rx * outer, s.y - s.ry * outer + 0.04f * s.uy, s.z - s.rz * outer, s.ux, s.uy, s.uz, 0f, vCurb))
                lcV.addAll(listOf(s.x - s.rx * inner, s.y - s.ry * inner + 0.04f * s.uy, s.z - s.rz * inner, s.ux, s.uy, s.uz, 1f, vCurb))
                rcV.addAll(listOf(s.x + s.rx * inner, s.y + s.ry * inner + 0.04f * s.uy, s.z + s.rz * inner, s.ux, s.uy, s.uz, 0f, vCurb))
                rcV.addAll(listOf(s.x + s.rx * outer, s.y + s.ry * outer + 0.04f * s.uy, s.z + s.rz * outer, s.ux, s.uy, s.uz, 1f, vCurb))

                // Road shoulders extending out +3.8m on both sides (clean grassy/sandy apron!)
                val shOuter = halfW + 4.1f
                shV.addAll(listOf(s.x - s.rx * shOuter, s.y - s.ry * shOuter - 0.04f * s.uy, s.z - s.rz * shOuter, s.ux, s.uy, s.uz, 0f, vCurb, shR, shG, shB, 1f))
                shV.addAll(listOf(s.x - s.rx * outer, s.y - s.ry * outer + 0.02f * s.uy, s.z - s.rz * outer, s.ux, s.uy, s.uz, 1f, vCurb, shR, shG, shB, 1f))
                shV.addAll(listOf(s.x + s.rx * outer, s.y + s.ry * outer + 0.02f * s.uy, s.z + s.rz * outer, s.ux, s.uy, s.uz, 0f, vCurb, shR, shG, shB, 1f))
                shV.addAll(listOf(s.x + s.rx * shOuter, s.y + s.ry * shOuter - 0.04f * s.uy, s.z + s.rz * shOuter, s.ux, s.uy, s.uz, 1f, vCurb, shR, shG, shB, 1f))
            }

            for (k in 0 until segs) {
                val a = k * 2; val b = a + 1; val c = a + 2; val d = a + 3
                roadI.addAll(listOf(a, c, d, a, d, b))
                lcI.addAll(listOf(a, c, d, a, d, b))
                rcI.addAll(listOf(a, c, d, a, d, b))
                val sa = k * 4
                shI.addAll(listOf(sa, sa + 4, sa + 5, sa, sa + 5, sa + 1))
                shI.addAll(listOf(sa + 2, sa + 6, sa + 7, sa + 2, sa + 7, sa + 3))
            }

            // Guardrails in chunk
            val railDist = halfW + 3.85f
            for (side in floatArrayOf(-1f, 1f)) {
                val rv = ArrayList<Float>(vertCount * 2 * 12)
                val ri = ArrayList<Int>(segs * 6)
                for (k in 0..segs) {
                    val s = samples[(i0 + k) % n]
                    val rxP = s.x + s.rx * side * railDist
                    val ryP = s.y + s.ry * side * railDist
                    val rzP = s.z + s.rz * side * railDist
                    rv.addAll(listOf(rxP, ryP, rzP, -s.rx * side, 0f, -s.rz * side, 0f, 0f, cr, cg, cb, 1f))
                    rv.addAll(listOf(rxP + s.ux * 0.92f, ryP + s.uy * 0.92f, rzP + s.uz * 0.92f, -s.rx * side, 0f, -s.rz * side, 0f, 1f, cr, cg, cb, 1f))
                }
                for (k in 0 until segs) {
                    val sA = samples[(i0 + k) % n]; val sB = samples[(i0 + k + 1) % n]
                    if (sA.inLoop || sB.inLoop) continue
                    val a = k * 2; val b = a + 1; val c = a + 2; val d = a + 3
                    if (side > 0f) ri.addAll(listOf(a, b, d, a, d, c)) else ri.addAll(listOf(a, d, b, a, c, d))
                }
                if (ri.isNotEmpty()) chunkStruct.add(MeshData(rv.toFloatArray(), ri.toIntArray(), hasVertexColors = true))
            }

            // Loop deck + tunnels + viaduct piers inside chunk
            for (k in 0 until segs step 3) {
                val idx = (i0 + k) % n
                val s = samples[idx]
                val yaw = atan2(s.tx, s.tz)
                val prog = idx.toFloat() / max(1, n - 1)
                if (s.inLoop) {
                    chunkStruct.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(track.roadWidth + 1.4f, 0.45f, 3.2f), tx = s.x - s.ux * 0.35f, ty = s.y - s.uy * 0.35f, tz = s.z - s.uz * 0.35f, ry = yaw), 0xFF1E293B.toInt()))
                    chunkEmissive.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(0.35f, 0.25f, 2.8f), tx = s.x + s.rx * (halfW + 0.5f), ty = s.y + s.ry * (halfW + 0.5f) + 0.2f * s.uy, tz = s.z + s.rz * (halfW + 0.5f), ry = yaw), spec.accentLightHex))
                }
                if (spec.tunnelZones.isNotEmpty() && TrackMath.isProgressInZones(prog, spec.tunnelZones)) {
                    chunkStruct.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(1.4f, 7.2f, 5.2f), tx = s.x - s.rx * (halfW + 2.8f), ty = s.y + 3.4f, tz = s.z - s.rz * (halfW + 2.8f), ry = yaw), 0xFF1E293B.toInt()))
                    chunkStruct.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(1.4f, 7.2f, 5.2f), tx = s.x + s.rx * (halfW + 2.8f), ty = s.y + 3.4f, tz = s.z + s.rz * (halfW + 2.8f), ry = yaw), 0xFF1E293B.toInt()))
                    chunkStruct.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(track.roadWidth + 7.2f, 1.0f, 5.2f), tx = s.x, ty = s.y + 7.2f, tz = s.z, ry = yaw), 0xFF0F172A.toInt()))
                    if (k % 6 == 0) {
                        chunkEmissive.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(4.8f, 0.22f, 2.2f), tx = s.x, ty = s.y + 6.6f, tz = s.z, ry = yaw), spec.accentLightHex))
                    }
                }
                if (spec.viaductZones.isNotEmpty() && k % 6 == 0 && TrackMath.isProgressInZones(prog, spec.viaductZones) && s.y >= 1.5f) {
                    val h = s.y + 4f
                    chunkStruct.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(2.4f, h, 2.4f), tx = s.x, ty = s.y - h * 0.5f - 0.2f, tz = s.z, ry = yaw), 0xFF475569.toInt()))
                }
            }

            // Static obstacles in chunk
            for (obs in track.roadsideObstacles) {
                if (obs.x in (minX - 18f)..(maxX + 18f) && obs.z in (minZ - 18f)..(maxZ + 18f)) {
                    when (obs.kind) {
                        RoadsideObstacleKind.ROCK -> chunkStruct.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createSphere(obs.radius * 1.15f, 7, 5), tx = obs.x, ty = obs.y + obs.radius * 0.5f, tz = obs.z, ry = obs.rotY), 0xFF64748B.toInt()))
                        RoadsideObstacleKind.BARRIER -> chunkStruct.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(1.1f, 0.95f, 2.2f), tx = obs.x, ty = obs.y + 0.45f, tz = obs.z, ry = obs.rotY), 0xFFF97316.toInt()))
                        RoadsideObstacleKind.PILLAR -> {
                            chunkStruct.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCylinder(0.28f, 0.34f, 4.8f, 8), tx = obs.x, ty = obs.y + 2.4f, tz = obs.z), 0xFF94A3B8.toInt()))
                            chunkEmissive.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(0.95f, 0.16f, 0.32f), tx = obs.x, ty = obs.y + 4.7f, tz = obs.z, ry = obs.rotY), spec.accentLightHex))
                        }
                    }
                }
            }

            val cx = (minX + maxX) * 0.5f; val cy = (minY + maxY) * 0.5f; val cz = (minZ + maxZ) * 0.5f
            val rad = (sqrt((maxX - cx) * (maxX - cx) + (maxY - cy) * (maxY - cy) + (maxZ - cz) * (maxZ - cz)) + 25f)
            roadChunks.add(
                RoadRibbonChunk(
                    cx, cy, cz, rad,
                    Mesh(roadV.toFloatArray(), roadI.toIntArray(), hasVertexColors = false),
                    Mesh(lcV.toFloatArray(), lcI.toIntArray(), hasVertexColors = false),
                    Mesh(rcV.toFloatArray(), rcI.toIntArray(), hasVertexColors = false),
                    Mesh(shV.toFloatArray(), shI.toIntArray(), hasVertexColors = true),
                    if (chunkStruct.isNotEmpty()) MeshBuilder.merge(chunkStruct, forceColors = true).toMesh() else null,
                    if (chunkEmissive.isNotEmpty()) MeshBuilder.merge(chunkEmissive, forceColors = true).toMesh() else null
                )
            )
            i0 += segs
        }

        // Start/Finish Gantries + Chevron Signs + Boost Arrows
        val gantryCheckerMatrices = mutableListOf<FloatArray>()
        val countdownLightPositions = mutableListOf<FloatArray>()
        val archStruct = mutableListOf<MeshData>()
        val archIndices = if (isOpen) listOf(TrackMath.getP2PStartArchIdx(n), TrackMath.getP2PFinishArchIdx(n)) else listOf(0)
        for ((aOrder, aIdx) in archIndices.withIndex()) {
            val s = samples[aIdx.coerceIn(0, n - 1)]
            val yaw = atan2(s.tx, s.tz)
            val pillarSpan = halfW + 3.2f
            for (side in floatArrayOf(-1f, 1f)) {
                archStruct.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCylinder(0.45f, 0.55f, 9.2f, 10), tx = s.x + s.rx * side * pillarSpan, ty = s.y + 4.5f, tz = s.z + s.rz * side * pillarSpan), 0xFF334155.toInt()))
            }
            archStruct.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(track.roadWidth + 7.4f, 0.9f, 1.35f), tx = s.x, ty = s.y + 8.9f, tz = s.z, ry = yaw), 0xFF0F172A.toInt()))
            val mBanner = FloatArray(16)
            Matrix.setIdentityM(mBanner, 0)
            Matrix.translateM(mBanner, 0, s.x, s.y + 8.9f, s.z)
            Matrix.rotateM(mBanner, 0, yaw * 57.29578f, 0f, 1f, 0f)
            Matrix.translateM(mBanner, 0, 0f, 0f, -0.72f)
            gantryCheckerMatrices.add(mBanner)
            if (aOrder == 0) {
                for (bx in floatArrayOf(-2.0f, 0f, 2.0f)) {
                    countdownLightPositions.add(floatArrayOf(s.x + s.rx * bx - s.tx * 0.72f, s.y + 7.8f, s.z + s.rz * bx - s.tz * 0.72f))
                }
            }
        }
        val chevL = mutableListOf<FloatArray>()
        val chevR = mutableListOf<FloatArray>()
        for (cs in track.curveSigns) {
            archStruct.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCylinder(0.08f, 0.1f, 2.2f, 6), tx = cs.x, ty = cs.y + 1.1f, tz = cs.z), 0xFF64748B.toInt()))
            val m = FloatArray(16)
            Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, cs.x, cs.y + 2.45f, cs.z)
            Matrix.rotateM(m, 0, cs.rotY * 57.29578f, 0f, 1f, 0f)
            if (cs.turnDir < 0) chevL.add(m) else chevR.add(m)
        }
        val sceneryChunks = TrackLandmarks.buildChunkedScenery(spec, track).toMutableList()
        if (archStruct.isNotEmpty()) {
            val s0 = samples[0]
            sceneryChunks.add(
                SceneryChunkData(s0.x, s0.y, s0.z, 9999f, MeshBuilder.merge(archStruct, forceColors = true).toMesh(), null, null, null)
            )
        }

        val billboardMatrices = mutableListOf<FloatArray>()
        if (spec.theme == TrackTheme.CYBERPUNK || spec.theme == TrackTheme.NEON) {
            for (i in 0 until n step 24) {
                val s = samples[i]
                if (s.inLoop) continue
                val bm = FloatArray(16)
                Matrix.setIdentityM(bm, 0)
                Matrix.translateM(bm, 0, s.x + s.rx * (halfW + 11f), s.y + 12f, s.z + s.rz * (halfW + 11f))
                Matrix.rotateM(bm, 0, (atan2(-s.rx, -s.rz)) * 57.29578f, 0f, 1f, 0f)
                billboardMatrices.add(bm)
            }
        }

        val arrowMats = track.boostArrows.map { a ->
            val m = FloatArray(16)
            Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, a.x, a.y + 0.08f, a.z)
            Matrix.rotateM(m, 0, a.rotY * 57.29578f, 0f, 1f, 0f)
            Matrix.scaleM(m, 0, a.widthScale, 1f, 1.3f)
            m
        }

        val (terrainPatches, waterPatches) = TrackLandmarks.buildTerrainPatches(spec, track)

        return BuiltTrackMeshes(
            trackSpec = spec,
            roadChunks = roadChunks,
            terrainPatches = terrainPatches,
            waterPatches = waterPatches,
            sceneryChunks = sceneryChunks,
            chevronLeftMatrices = chevL,
            chevronRightMatrices = chevR,
            boostArrowMatrices = arrowMats,
            gantryCheckerMatrices = gantryCheckerMatrices,
            countdownLightPositions = countdownLightPositions,
            billboardMatrices = billboardMatrices
        )
    }

    fun drawSky(
        skyShader: ShaderProgram,
        viewProj: FloatArray,
        camX: Float, camY: Float, camZ: Float,
        topColor: Int, horizonColor: Int,
        sunDirX: Float, sunDirY: Float, sunDirZ: Float,
        sunColor: Int, sunIntensity: Float, nightFactor: Float
    ) {
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glDepthMask(false)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        skyShader.use()
        val m = FloatArray(16)
        Matrix.setIdentityM(m, 0)
        Matrix.translateM(m, 0, camX, camY, camZ)
        val mvp = FloatArray(16)
        Matrix.multiplyMM(mvp, 0, viewProj, 0, m, 0)
        skyShader.setMat4("uMvpMatrix", mvp)
        skyShader.setVec3Color("uSkyTopColor", topColor)
        skyShader.setVec3Color("uSkyHorizonColor", horizonColor)
        skyShader.setVec3("uSunDir", sunDirX, sunDirY, sunDirZ)
        skyShader.setVec3Color("uSunColor", sunColor)
        skyShader.setFloat("uSunIntensity", sunIntensity)
        skyShader.setFloat("uNightFactor", nightFactor)
        skyDomeMesh.draw()
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glDepthMask(true)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
    }

    fun drawStudioGarage(lit: ShaderProgram, viewProj: FloatArray, time: Float, accentHex: Int) {
        lit.use()
        val id = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }
        drawLit(lit, studioGarageMesh, id, viewProj, roughness = 0.72f, metalness = 0.15f)
        val ped = FloatArray(16)
        Matrix.setIdentityM(ped, 0)
        Matrix.rotateM(ped, 0, time * 14f, 0f, 1f, 0f)
        drawLit(lit, studioPedestalMesh, ped, viewProj, roughness = 0.25f, metalness = 0.65f)
        val r = ((accentHex ushr 16) and 0xFF) / 255f
        val g = ((accentHex ushr 8) and 0xFF) / 255f
        val b = (accentHex and 0xFF) / 255f
        drawLit(
            lit, studioPedestalGlowMesh, ped, viewProj,
            useVertexColor = false, baseR = r, baseG = g, baseB = b,
            emissiveX = r * 1.1f, emissiveY = g * 1.1f, emissiveZ = b * 1.1f
        )
    }

    private fun isVisible(
        cx: Float, cy: Float, cz: Float, rad: Float,
        camX: Float, camY: Float, camZ: Float,
        fwdX: Float, fwdY: Float, fwdZ: Float,
        maxDist: Float
    ): Boolean {
        val dx = cx - camX; val dy = cy - camY; val dz = cz - camZ
        val maxR = maxDist + rad
        val d2 = dx * dx + dy * dy + dz * dz
        if (d2 > maxR * maxR) return false
        val along = dx * fwdX + dy * fwdY + dz * fwdZ
        return along >= -rad * 1.35f
    }

    fun drawTrack(
        lit: ShaderProgram,
        unlit: ShaderProgram,
        meshes: BuiltTrackMeshes,
        viewProj: FloatArray,
        countdownStep: Int,
        countdownLabel: String,
        raceTime: Float,
        camX: Float = 0f, camY: Float = 0f, camZ: Float = 0f,
        fwdX: Float = 0f, fwdY: Float = 0f, fwdZ: Float = 1f,
        maxDrawDist: Float = 360f,
        hasCamFilter: Boolean = false
    ) {
        val id = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }
        lit.use()

        // 1. Culled Local Terrain & Coastal Water Patches
        for (tp in meshes.terrainPatches) {
            if (!hasCamFilter || isVisible(tp.cx, tp.cy, tp.cz, tp.radius, camX, camY, camZ, fwdX, fwdY, fwdZ, maxDrawDist)) {
                drawLit(lit, tp.mesh, id, viewProj, roughness = 0.90f, metalness = 0.04f)
            }
        }
        for (wp in meshes.waterPatches) {
            if (!hasCamFilter || isVisible(wp.cx, wp.cy, wp.cz, wp.radius, camX, camY, camZ, fwdX, fwdY, fwdZ, maxDrawDist)) {
                drawLit(lit, wp.mesh, id, viewProj, roughness = 0.14f, metalness = 0.55f)
            }
        }

        // 2. Distance- & Frustum-Culled RoadChunks (Road + Curbs + Shoulders + Barriers/Tunnels)
        val roadTint = meshes.trackSpec.roadHex
        val rr = (((roadTint ushr 16) and 0xFF) / 255f * 2.2f).coerceIn(0.45f, 1.15f)
        val rg = (((roadTint ushr 8) and 0xFF) / 255f * 2.2f).coerceIn(0.45f, 1.15f)
        val rb = ((roadTint and 0xFF) / 255f * 2.2f).coerceIn(0.45f, 1.15f)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        for (rc in meshes.roadChunks) {
            if (hasCamFilter && !isVisible(rc.cx, rc.cy, rc.cz, rc.radius, camX, camY, camZ, fwdX, fwdY, fwdZ, maxDrawDist)) continue

            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.asphaltTexId)
            drawLit(lit, rc.roadMesh, id, viewProj, useTexture = true, useVertexColor = false, baseR = rr, baseG = rg, baseB = rb, roughness = 0.68f, metalness = 0.10f)

            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.curbTexId)
            drawLit(lit, rc.leftCurbMesh, id, viewProj, useTexture = true, useVertexColor = false, roughness = 0.60f, metalness = 0.05f)
            drawLit(lit, rc.rightCurbMesh, id, viewProj, useTexture = true, useVertexColor = false, roughness = 0.60f, metalness = 0.05f)

            drawLit(lit, rc.shoulderMesh, id, viewProj, roughness = 0.85f, metalness = 0.04f)
            rc.structureMesh?.let { drawLit(lit, it, id, viewProj, roughness = 0.56f, metalness = 0.25f) }
            rc.emissiveMesh?.let { drawLit(lit, it, id, viewProj, emissiveX = 0.9f, emissiveY = 0.9f, emissiveZ = 1.0f) }
        }

        // 3. Culled Scenery & Hero Landmark Chunks
        for (sc in meshes.sceneryChunks) {
            if (hasCamFilter && sc.radius < 2000f && !isVisible(sc.cx, sc.cy, sc.cz, sc.radius, camX, camY, camZ, fwdX, fwdY, fwdZ, maxDrawDist)) continue
            sc.structMesh?.let { drawLit(lit, it, id, viewProj, roughness = 0.62f, metalness = 0.18f) }
            sc.emissiveMesh?.let { drawLit(lit, it, id, viewProj, emissiveX = 0.95f, emissiveY = 0.88f, emissiveZ = 1.0f) }
            sc.buildingMesh?.let { bm ->
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.buildingFacadeTexId)
                drawLit(lit, bm, id, viewProj, useTexture = true, useVertexColor = false, uvScaleX = 2f, uvScaleY = 3f, roughness = 0.42f, metalness = 0.35f)
            }
            sc.copacabanaMesh?.let { cm ->
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.copacabanaTexId)
                drawLit(lit, cm, id, viewProj, useTexture = true, useVertexColor = false, uvScaleX = 1f, uvScaleY = 2f, roughness = 0.72f, metalness = 0.05f)
            }
        }

        // 4. Signs, Checker Banners & Boost Arrows (culled to maxDrawDist)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.checkerTexId)
        for (bm in meshes.gantryCheckerMatrices) {
            drawLit(lit, checkerBannerMesh, bm, viewProj, useTexture = true, useVertexColor = false, roughness = 0.4f)
        }

        if (meshes.billboardMatrices.isNotEmpty()) {
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.cyberBillboardTexId)
            for (bm in meshes.billboardMatrices) {
                if (!hasCamFilter || isVisible(bm[12], bm[13], bm[14], 15f, camX, camY, camZ, fwdX, fwdY, fwdZ, maxDrawDist)) {
                    drawLit(lit, billboardPlaneMesh, bm, viewProj, useTexture = true, useVertexColor = false, emissiveX = 0.35f, emissiveY = 0.45f, emissiveZ = 0.6f)
                }
            }
        }

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.chevronLeftTexId)
        for (cm in meshes.chevronLeftMatrices) {
            if (!hasCamFilter || isVisible(cm[12], cm[13], cm[14], 8f, camX, camY, camZ, fwdX, fwdY, fwdZ, maxDrawDist)) {
                drawLit(lit, chevronSignMesh, cm, viewProj, useTexture = true, useVertexColor = false, emissiveX = 0.38f, emissiveY = 0.35f, emissiveZ = 0.10f)
            }
        }
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.chevronRightTexId)
        for (cm in meshes.chevronRightMatrices) {
            if (!hasCamFilter || isVisible(cm[12], cm[13], cm[14], 8f, camX, camY, camZ, fwdX, fwdY, fwdZ, maxDrawDist)) {
                drawLit(lit, chevronSignMesh, cm, viewProj, useTexture = true, useVertexColor = false, emissiveX = 0.38f, emissiveY = 0.35f, emissiveZ = 0.10f)
            }
        }

        if (meshes.boostArrowMatrices.isNotEmpty()) {
            GLES30.glEnable(GLES30.GL_BLEND)
            GLES30.glDepthMask(false)
            unlit.use()
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.boostArrowTexId)
            unlit.setInt("uUseTexture", 1)
            unlit.setInt("uUseVertexColor", 0)
            unlit.setInt("uTexture", 0)
            unlit.setVec2("uUvScale", 1f, 1f)
            val pulse = 0.75f + 0.25f * sin(raceTime * 8f)
            unlit.setVec4("uColor", 1f, 1f, 1f, pulse)
            for (am in meshes.boostArrowMatrices) {
                if (hasCamFilter && !isVisible(am[12], am[13], am[14], 10f, camX, camY, camZ, fwdX, fwdY, fwdZ, maxDrawDist)) continue
                val mvp = FloatArray(16)
                Matrix.multiplyMM(mvp, 0, viewProj, 0, am, 0)
                unlit.setMat4("uMvpMatrix", mvp)
                boostArrowQuadMesh.draw()
            }
            GLES30.glDepthMask(true)
        }

        val goLit = countdownLabel == "VAI!" || countdownStep <= 0
        val bulbColR = if (goLit) 0.12f else 1f
        val bulbColG = if (goLit) 0.95f else 0.18f
        val bulbColB = if (goLit) 0.35f else 0.12f
        val bulbMat = FloatArray(16)
        val mvpBulb = FloatArray(16)
        unlit.use()
        unlit.setInt("uUseTexture", 0)
        unlit.setInt("uUseVertexColor", 0)
        unlit.setVec2("uUvScale", 1f, 1f)
        meshes.countdownLightPositions.forEachIndexed { idx, pos ->
            val litUp = goLit || (3 - countdownStep) > idx
            Matrix.setIdentityM(bulbMat, 0)
            Matrix.translateM(bulbMat, 0, pos[0], pos[1], pos[2])
            Matrix.multiplyMM(mvpBulb, 0, viewProj, 0, bulbMat, 0)
            unlit.setMat4("uMvpMatrix", mvpBulb)
            if (litUp) unlit.setVec4("uColor", bulbColR, bulbColG, bulbColB, 1f)
            else unlit.setVec4("uColor", 0.22f, 0.24f, 0.28f, 1f)
            lightBulbMesh.draw()
        }

        GLES30.glEnable(GLES30.GL_CULL_FACE)
    }

    private fun drawLit(
        lit: ShaderProgram,
        mesh: Mesh,
        modelMat: FloatArray,
        viewProj: FloatArray,
        useTexture: Boolean = false,
        useVertexColor: Boolean = true,
        uvScaleX: Float = 1f,
        uvScaleY: Float = 1f,
        baseR: Float = 1f,
        baseG: Float = 1f,
        baseB: Float = 1f,
        emissiveX: Float = 0f,
        emissiveY: Float = 0f,
        emissiveZ: Float = 0f,
        roughness: Float = 0.45f,
        metalness: Float = 0.2f
    ) {
        val mvp = FloatArray(16)
        Matrix.multiplyMM(mvp, 0, viewProj, 0, modelMat, 0)
        lit.setMat4("uMvpMatrix", mvp)
        lit.setMat4("uModelMatrix", modelMat)
        lit.setMat3(
            "uNormalMatrix",
            floatArrayOf(
                modelMat[0], modelMat[1], modelMat[2],
                modelMat[4], modelMat[5], modelMat[6],
                modelMat[8], modelMat[9], modelMat[10]
            )
        )
        lit.setVec2("uUvScale", uvScaleX, uvScaleY)
        lit.setInt("uUseTexture", if (useTexture) 1 else 0)
        lit.setInt("uUseVertexColor", if (useVertexColor && mesh.hasVertexColors) 1 else 0)
        lit.setVec4("uBaseColor", baseR, baseG, baseB, 1f)
        lit.setVec3("uEmissiveColor", emissiveX, emissiveY, emissiveZ)
        lit.setFloat("uRoughness", roughness)
        lit.setFloat("uMetalness", metalness)
        lit.setFloat("uHitFlash", 0f)
        lit.setFloat("uOpacity", 1f)
        if (useTexture) lit.setInt("uTexture", 0)
        mesh.draw()
    }

    fun dispose() {
        skyDomeMesh.dispose()
        studioGarageMesh.dispose()
        studioPedestalMesh.dispose()
        studioPedestalGlowMesh.dispose()
        chevronSignMesh.dispose()
        boostArrowQuadMesh.dispose()
        checkerBannerMesh.dispose()
        billboardPlaneMesh.dispose()
        lightBulbMesh.dispose()
    }
}
