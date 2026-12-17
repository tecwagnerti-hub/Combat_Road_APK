package com.example.combatroad.gl

import android.opengl.GLES30
import android.opengl.Matrix
import com.example.combatroad.game.Catalog
import com.example.combatroad.game.VehiclePhysics
import com.example.combatroad.model.*
import kotlin.math.*

data class ParticleData(
    var x: Float, var y: Float, var z: Float,
    var vx: Float, var vy: Float, var vz: Float,
    var life: Float, var maxLife: Float,
    var size: Float,
    var r: Float, var g: Float, var b: Float,
    var additive: Boolean = true
)

data class ShockwaveData(
    var x: Float, var y: Float, var z: Float,
    var life: Float, var maxLife: Float,
    var maxRadius: Float,
    var r: Float, var g: Float, var b: Float
)

data class SkidMarkData(
    var x: Float, var y: Float, var z: Float,
    var heading: Float,
    var life: Float, var maxLife: Float,
    var width: Float = 0.28f
)

data class LightningBoltData(
    val points: FloatArray,
    var life: Float,
    val maxLife: Float
)

data class WeatherFlakeData(
    var ox: Float, var oy: Float, var oz: Float,
    var speedY: Float, var swayPhase: Float, var size: Float
)

class DynamicQuadBatch(private val maxQuads: Int) {
    private val vertices = FloatArray(maxQuads * 6 * 12)
    private val mesh = Mesh(vertices, null, hasVertexColors = true, usage = GLES30.GL_DYNAMIC_DRAW)
    private var quadCount = 0

    fun begin() {
        quadCount = 0
    }

    fun addBillboardQuad(
        wx: Float, wy: Float, wz: Float,
        rightX: Float, rightY: Float, rightZ: Float,
        upX: Float, upY: Float, upZ: Float,
        halfW: Float, halfH: Float,
        r: Float, g: Float, b: Float, a: Float
    ) {
        if (quadCount >= maxQuads) return
        val rx = rightX * halfW; val ry = rightY * halfW; val rz = rightZ * halfW
        val ux = upX * halfH; val uy = upY * halfH; val uz = upZ * halfH
        pushQuad(
            wx - rx - ux, wy - ry - uy, wz - rz - uz, 0f, 1f,
            wx + rx - ux, wy + ry - uy, wz + rz - uz, 1f, 1f,
            wx + rx + ux, wy + ry + uy, wz + rz + uz, 1f, 0f,
            wx - rx + ux, wy - ry + uy, wz - rz + uz, 0f, 0f,
            r, g, b, a
        )
    }

    fun addGroundQuad(
        wx: Float, wy: Float, wz: Float,
        fwdX: Float, fwdZ: Float,
        halfW: Float, halfLen: Float,
        r: Float, g: Float, b: Float, a: Float
    ) {
        if (quadCount >= maxQuads) return
        val rightX = fwdZ
        val rightZ = -fwdX
        val rx = rightX * halfW; val rz = rightZ * halfW
        val fx = fwdX * halfLen; val fz = fwdZ * halfLen
        pushQuad(
            wx - rx - fx, wy, wz - rz - fz, 0f, 1f,
            wx + rx - fx, wy, wz + rz - fz, 1f, 1f,
            wx + rx + fx, wy, wz + rz + fz, 1f, 0f,
            wx - rx + fx, wy, wz - rz + fz, 0f, 0f,
            r, g, b, a
        )
    }

    private fun pushQuad(
        x0: Float, y0: Float, z0: Float, u0: Float, v0: Float,
        x1: Float, y1: Float, z1: Float, u1: Float, v1: Float,
        x2: Float, y2: Float, z2: Float, u2: Float, v2: Float,
        x3: Float, y3: Float, z3: Float, u3: Float, v3: Float,
        r: Float, g: Float, b: Float, a: Float
    ) {
        var o = quadCount * 72
        fun put(x: Float, y: Float, z: Float, u: Float, v: Float) {
            vertices[o++] = x; vertices[o++] = y; vertices[o++] = z
            vertices[o++] = 0f; vertices[o++] = 1f; vertices[o++] = 0f
            vertices[o++] = u; vertices[o++] = v
            vertices[o++] = r; vertices[o++] = g; vertices[o++] = b; vertices[o++] = a
        }
        put(x0, y0, z0, u0, v0); put(x1, y1, z1, u1, v1); put(x2, y2, z2, u2, v2)
        put(x0, y0, z0, u0, v0); put(x2, y2, z2, u2, v2); put(x3, y3, z3, u3, v3)
        quadCount++
    }

    fun flush(unlit: ShaderProgram, viewProj: FloatArray, texId: Int = 0, additive: Boolean = false) {
        if (quadCount == 0) return
        val activeVerts = quadCount * 6
        mesh.updateDynamicVertices(vertices, activeVerts)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glDepthMask(false)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        if (additive) {
            GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)
        } else {
            GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        }
        unlit.use()
        unlit.setMat4("uMvpMatrix", viewProj)
        unlit.setVec2("uUvScale", 1f, 1f)
        unlit.setVec4("uColor", 1f, 1f, 1f, 1f)
        unlit.setInt("uUseVertexColor", 1)
        if (texId != 0) {
            unlit.setInt("uUseTexture", 1)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
            unlit.setInt("uTexture", 0)
        } else {
            unlit.setInt("uUseTexture", 0)
        }
        mesh.draw(GLES30.GL_TRIANGLES, activeVerts)
        if (additive) GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glDepthMask(true)
    }

    fun dispose() = mesh.dispose()
}

class PowerUpVisualBuilder(private val textures: TextureManager) {

    // Bespoke 3D sculptures per PowerUpType
    private val pickupMeshes: Map<PowerUpType, Mesh>
    private val orbRingMesh: Mesh = MeshBuilder.createTorus(1.18f, 0.075f, 8, 26).toMesh()
    private val pickupAuraDiscMesh: Mesh = MeshBuilder.createPlaneXZ(3.2f, 3.2f).toMesh()
    private val badgeQuadMesh: Mesh = MeshBuilder.createPlaneXY(1.42f, 1.42f).toMesh()

    // Bespoke Projectiles
    private val shuntMesh: Mesh
    private val boltMesh: Mesh
    private val mineMesh: Mesh
    private val mineBeaconMesh: Mesh = MeshBuilder.createSphere(0.28f, 12, 10).toMesh()
    private val minePillarMesh: Mesh = MeshBuilder.createCylinder(0.12f, 0.36f, 5.6f, 10, capped = false).toMesh()
    private val snowballMesh: Mesh
    private val puddleMesh: Mesh = MeshBuilder.createPlaneXZ(5.4f, 5.4f).toMesh()

    // Career golden hoop
    private val careerRingOuterMesh: Mesh = MeshBuilder.createTorus(3.2f, 0.24f, 10, 28).toMesh()
    private val careerRingInnerMesh: Mesh = MeshBuilder.createTorus(2.65f, 0.1f, 8, 28).toMesh()

    // Reticle, Shockwaves & 3D Blur bag capsules
    private val targetReticleMesh: Mesh = MeshBuilder.createTorus(1.92f, 0.10f, 8, 26).toMesh()
    private val targetInnerReticleMesh: Mesh = MeshBuilder.createTorus(1.42f, 0.06f, 8, 24).toMesh()
    private val shockwaveTorusMesh: Mesh = MeshBuilder.transformMesh(MeshBuilder.createTorus(1f, 0.12f, 8, 28), rx = PI.toFloat() * 0.5f).toMesh()
    private val bagCapsuleMesh: Mesh = MeshBuilder.createCapsule(0.24f, 0.42f).toMesh()
    private val bagHaloMesh: Mesh = MeshBuilder.createTorus(0.46f, 0.055f, 8, 20).toMesh()

    // Rural animals (sculpted organic torsos + swinging legs)
    private val animalTorsoCat: Mesh
    private val animalTorsoDog: Mesh
    private val animalTorsoCow: Mesh
    private val animalTorsoHorse: Mesh
    private val animalLegMesh: Mesh = MeshBuilder.colorize(
        MeshBuilder.transformMesh(MeshBuilder.createCylinder(0.085f, 0.07f, 0.68f, 8), ty = -0.34f),
        0xFF334155.toInt()
    ).toMesh()

    val additiveBatch = DynamicQuadBatch(1100)
    val alphaBatch = DynamicQuadBatch(1100)
    private val lightningVerts = FloatArray(16 * 12 * 6)
    private val lightningMesh = Mesh(lightningVerts, null, hasVertexColors = true, usage = GLES30.GL_DYNAMIC_DRAW)

    init {
        val chrome = 0xFFE2E8F0.toInt()
        val dark = 0xFF1E293B.toInt()

        // 1. Bespoke 3D Pickup Icon Sculptures matching Blur / Horizon Chase silhouettes
        pickupMeshes = mapOf(
            PowerUpType.NITRO to MeshBuilder.merge(
                listOf(
                    MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCylinder(0.22f, 0.24f, 0.92f, 12), tx = -0.22f, rz = -0.25f), 0xFFF97316.toInt()),
                    MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCylinder(0.22f, 0.24f, 0.92f, 12), tx = 0.22f, rz = -0.25f), 0xFFF97316.toInt()),
                    MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCone(0.18f, 0.42f, 10), tx = -0.14f, ty = 0.56f, rz = -0.25f), 0xFFFEF08A.toInt()),
                    MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCone(0.18f, 0.42f, 10), tx = 0.30f, ty = 0.56f, rz = -0.25f), 0xFFFEF08A.toInt()),
                    MeshBuilder.colorize(MeshBuilder.createBox(0.56f, 0.16f, 0.28f), chrome)
                ),
                forceColors = true
            ).toMesh(),

            PowerUpType.SHUNT to MeshBuilder.merge(
                listOf(
                    MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCylinder(0.24f, 0.26f, 1.1f, 12), rx = PI.toFloat() * 0.4f), 0xFFEF4444.toInt()),
                    MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCone(0.28f, 0.52f, 12), rx = PI.toFloat() * 0.4f, ty = 0.24f, tz = 0.72f), 0xFFFECACA.toInt()),
                    MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(0.86f, 0.05f, 0.34f), ty = -0.18f, tz = -0.45f), 0xFF991B1B.toInt()),
                    MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(0.05f, 0.86f, 0.34f), ty = -0.18f, tz = -0.45f), 0xFF991B1B.toInt())
                ),
                forceColors = true
            ).toMesh(),

            PowerUpType.BARGE to MeshBuilder.merge(
                listOf(
                    MeshBuilder.colorize(MeshBuilder.createIcosahedron(0.48f), 0xFFFACC15.toInt()),
                    MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createTorus(0.76f, 0.07f, 8, 20), rx = 0.8f), 0xFFFEF08A.toInt()),
                    MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createTorus(0.76f, 0.07f, 8, 20), rx = -0.8f, ry = 1.0f), 0xFFF59E0B.toInt())
                ),
                forceColors = true
            ).toMesh(),

            PowerUpType.SHIELD to MeshBuilder.merge(
                listOf(
                    MeshBuilder.colorize(MeshBuilder.createCylinder(0.68f, 0.54f, 0.22f, 6), 0xFF3B82F6.toInt()),
                    MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createOctahedron(0.42f), ty = 0.14f), 0xFF93C5FD.toInt())
                ),
                forceColors = true
            ).toMesh(),

            PowerUpType.BOLT to MeshBuilder.merge(
                listOf(
                    MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCone(0.16f, 1.25f, 8), rx = PI.toFloat() * 0.45f), 0xFFE879F9.toInt()),
                    MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCone(0.11f, 0.92f, 8), tx = -0.34f, ty = -0.1f, rx = PI.toFloat() * 0.45f), 0xFFF5D0FE.toInt()),
                    MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCone(0.11f, 0.92f, 8), tx = 0.34f, ty = -0.1f, rx = PI.toFloat() * 0.45f), 0xFFF5D0FE.toInt())
                ),
                forceColors = true
            ).toMesh(),

            PowerUpType.MINE to MeshBuilder.merge(
                buildList {
                    add(MeshBuilder.colorize(MeshBuilder.createSphere(0.46f, 12, 10), dark))
                    add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createSphere(0.22f, 10, 8), ty = 0.44f), 0xFFE11D48.toInt()))
                    for (k in 0 until 6) {
                        val ang = k * PI.toFloat() / 3f
                        add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCone(0.11f, 0.36f, 8), tx = sin(ang) * 0.56f, tz = cos(ang) * 0.56f, rx = -cos(ang) * 1.4f, rz = sin(ang) * 1.4f), 0xFFF43F5E.toInt()))
                    }
                },
                forceColors = true
            ).toMesh(),

            PowerUpType.REPAIR to MeshBuilder.merge(
                listOf(
                    MeshBuilder.colorize(MeshBuilder.createBox(0.92f, 0.30f, 0.28f), 0xFF10B981.toInt()),
                    MeshBuilder.colorize(MeshBuilder.createBox(0.30f, 0.92f, 0.28f), 0xFF10B981.toInt()),
                    MeshBuilder.colorize(MeshBuilder.createTorus(0.76f, 0.07f, 8, 22), chrome)
                ),
                forceColors = true
            ).toMesh(),

            PowerUpType.SNOWBALL to MeshBuilder.merge(
                buildList {
                    add(MeshBuilder.colorize(MeshBuilder.createIcosahedron(0.58f), 0xFFE0F2FE.toInt()))
                    add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createTorus(0.84f, 0.06f, 8, 22), rx = 0.65f, ry = 0.4f), 0xFF7DD3FC.toInt()))
                    add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createTorus(0.84f, 0.06f, 8, 22), rx = -0.75f, rz = 0.5f), 0xFFBAE6FD.toInt()))
                },
                forceColors = true
            ).toMesh()
        )

        // 2. Winged Homing Shunt Missile Projectile
        shuntMesh = MeshBuilder.merge(
            listOf(
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCylinder(0.24f, 0.28f, 1.55f, 12), rx = PI.toFloat() * 0.5f), 0xFFDC2626.toInt()),
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCone(0.28f, 0.58f, 12), rx = PI.toFloat() * 0.5f, tz = 1.05f), 0xFFFCA5A5.toInt()),
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(0.94f, 0.05f, 0.36f), tz = -0.52f), chrome),
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(0.05f, 0.94f, 0.36f), tz = -0.52f), chrome),
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCone(0.22f, 0.55f, 10), rx = -PI.toFloat() * 0.5f, tz = -0.96f), 0xFFF97316.toInt())
            ),
            forceColors = true
        ).toMesh()

        // 3. Triple-Lance Plasma Bolt Projectile
        boltMesh = MeshBuilder.merge(
            listOf(
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCylinder(0.11f, 0.16f, 2.35f, 10), rx = PI.toFloat() * 0.5f), 0xFFF5D0FE.toInt()),
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCylinder(0.07f, 0.09f, 1.65f, 8), rx = PI.toFloat() * 0.5f, tx = -0.32f), 0xFFD946EF.toInt()),
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCylinder(0.07f, 0.09f, 1.65f, 8), rx = PI.toFloat() * 0.5f, tx = 0.32f), 0xFFD946EF.toInt())
            ),
            forceColors = true
        ).toMesh()

        // 4. Spiked Armored Mine
        mineMesh = MeshBuilder.merge(
            buildList {
                add(MeshBuilder.colorize(MeshBuilder.createCylinder(0.95f, 1.08f, 0.34f, 14), 0xFF0F172A.toInt()))
                add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createTorus(0.86f, 0.09f, 8, 18), rx = PI.toFloat() * 0.5f, ty = 0.14f), 0xFFE11D48.toInt()))
                for (i in 0 until 6) {
                    val ang = i * PI.toFloat() / 3f
                    add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCone(0.13f, 0.38f, 8), tx = sin(ang) * 0.88f, ty = 0.16f, tz = cos(ang) * 0.88f, rx = 0.5f * cos(ang), rz = -0.5f * sin(ang)), chrome))
                }
            },
            forceColors = true
        ).toMesh()

        // 5. Lumpy Multi-Clump Glacial Snowball
        snowballMesh = MeshBuilder.merge(
            listOf(
                MeshBuilder.colorize(MeshBuilder.createIcosahedron(1.28f), 0xFFE0F2FE.toInt()),
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createIcosahedron(0.74f), tx = 0.72f, ty = 0.45f, tz = 0.25f), 0xFFF0F9FF.toInt()),
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createIcosahedron(0.68f), tx = -0.68f, ty = -0.32f, tz = 0.52f), 0xFFBAE6FD.toInt()),
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createIcosahedron(0.66f), tx = 0.15f, ty = -0.55f, tz = -0.78f), 0xFFE0F2FE.toInt()),
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createIcosahedron(0.62f), tx = -0.45f, ty = 0.62f, tz = -0.45f), 0xFFFFFFFF.toInt())
            ),
            forceColors = true
        ).toMesh()

        // 6. Rounded Rural Animals
        animalTorsoCat = MeshBuilder.merge(
            listOf(
                MeshBuilder.colorize(MeshBuilder.createCapsule(0.19f, 0.46f).let { MeshBuilder.transformMesh(it, rx = PI.toFloat() * 0.5f) }, 0xFFF97316.toInt()),
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createSphere(0.20f, 10, 8), ty = 0.20f, tz = 0.36f), 0xFFFDBA74.toInt()),
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCone(0.08f, 0.14f, 6), tx = -0.10f, ty = 0.40f, tz = 0.36f), 0xFFF97316.toInt()),
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCone(0.08f, 0.14f, 6), tx = 0.10f, ty = 0.40f, tz = 0.36f), 0xFFF97316.toInt()),
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCapsule(0.05f, 0.38f), ty = 0.26f, tz = -0.42f, rx = 0.45f), 0xFFF97316.toInt())
            ),
            forceColors = true
        ).toMesh()

        animalTorsoDog = MeshBuilder.merge(
            listOf(
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCapsule(0.25f, 0.58f), rx = PI.toFloat() * 0.5f), 0xFFA16207.toInt()),
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(0.32f, 0.30f, 0.36f), ty = 0.26f, tz = 0.50f), 0xFFD97706.toInt())
            ),
            forceColors = true
        ).toMesh()

        animalTorsoCow = MeshBuilder.merge(
            listOf(
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCapsule(0.50f, 1.15f), rx = PI.toFloat() * 0.5f), 0xFFF8FAFC.toInt()),
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(1.04f, 0.44f, 0.72f), ty = 0.12f, tz = -0.12f), 0xFF18181B.toInt()),
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(0.58f, 0.54f, 0.62f), ty = 0.44f, tz = 1.12f), 0xFF1E293B.toInt())
            ),
            forceColors = true
        ).toMesh()

        animalTorsoHorse = MeshBuilder.merge(
            listOf(
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCapsule(0.42f, 1.25f), rx = PI.toFloat() * 0.5f), 0xFF78350F.toInt()),
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(0.38f, 0.90f, 0.44f), ty = 0.70f, tz = 1.02f, rx = 0.35f), 0xFF78350F.toInt()),
                MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(0.32f, 0.32f, 0.60f), ty = 1.06f, tz = 1.38f, rx = 0.2f), 0xFF451A03.toInt())
            ),
            forceColors = true
        ).toMesh()
    }

    fun drawPickups(
        lit: ShaderProgram,
        unlit: ShaderProgram,
        pickups: List<PowerUpPickup>,
        viewProj: FloatArray,
        camPos: FloatArray,
        raceTime: Float
    ) {
        val m = FloatArray(16)
        val mvp = FloatArray(16)
        for (p in pickups) {
            if (p.respawnTimer > 0f) continue
            val dx = p.x - camPos[0]; val dy = p.y - camPos[1]; val dz = p.z - camPos[2]
            if (dx * dx + dy * dy + dz * dz > 42000f) continue

            val meta = Catalog.POWERUP_META[p.type] ?: continue
            val bob = sin(raceTime * 3.6f + p.rotPhase) * 0.24f
            val r = ((meta.colorHex ushr 16) and 0xFF) / 255f
            val g = ((meta.colorHex ushr 8) and 0xFF) / 255f
            val b = (meta.colorHex and 0xFF) / 255f

            // 1. Ground glow pad
            GLES30.glEnable(GLES30.GL_BLEND)
            GLES30.glDepthMask(false)
            unlit.use()
            Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, p.x, p.y + 0.06f, p.z)
            val auraScale = 0.9f + 0.14f * sin(raceTime * 5f + p.rotPhase)
            Matrix.scaleM(m, 0, auraScale, 1f, auraScale)
            Matrix.multiplyMM(mvp, 0, viewProj, 0, m, 0)
            unlit.setMat4("uMvpMatrix", mvp)
            unlit.setVec2("uUvScale", 1f, 1f)
            unlit.setInt("uUseVertexColor", 0)
            unlit.setInt("uUseTexture", 1)
            unlit.setVec4("uColor", r, g, b, 0.72f)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.glowDiscTexId)
            unlit.setInt("uTexture", 0)
            pickupAuraDiscMesh.draw()
            GLES30.glDepthMask(true)

            // 2. Bespoke rotating 3D icon sculpture + orbital gyro ring
            lit.use()
            Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, p.x, p.y + 1.25f + bob, p.z)
            Matrix.rotateM(m, 0, raceTime * 110f + p.rotPhase * 57f, 0f, 1f, 0f)
            val iconMesh = pickupMeshes[p.type] ?: orbRingMesh
            drawLitColored(lit, iconMesh, m, viewProj, 1f, 1f, 1f, r * 0.65f, g * 0.65f, b * 0.65f, 1f, useVertexColors = true)

            Matrix.rotateM(m, 0, 56f, 1f, 0.45f, 0f)
            Matrix.rotateM(m, 0, raceTime * 135f, 0f, 0f, 1f)
            drawLitColored(lit, orbRingMesh, m, viewProj, r, g, b, r * 1.15f, g * 1.15f, b * 1.15f, 0.88f)

            // 3. Crisp circular Blur medallion billboard hovering right above core (no box!)
            unlit.use()
            val toCamYaw = atan2(camPos[0] - p.x, camPos[2] - p.z)
            Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, p.x, p.y + 2.48f + bob * 0.6f, p.z)
            Matrix.rotateM(m, 0, toCamYaw * 57.29578f, 0f, 1f, 0f)
            Matrix.multiplyMM(mvp, 0, viewProj, 0, m, 0)
            unlit.setMat4("uMvpMatrix", mvp)
            unlit.setVec2("uUvScale", 1f, 1f)
            unlit.setInt("uUseVertexColor", 0)
            unlit.setInt("uUseTexture", 1)
            unlit.setVec4("uColor", 1f, 1f, 1f, 0.96f)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.getPowerUpTexId(p.type))
            unlit.setInt("uTexture", 0)
            GLES30.glDisable(GLES30.GL_CULL_FACE)
            badgeQuadMesh.draw()
            GLES30.glEnable(GLES30.GL_CULL_FACE)
        }
    }

    fun drawProjectiles(
        lit: ShaderProgram,
        unlit: ShaderProgram,
        projectiles: List<ProjectileState>,
        viewProj: FloatArray,
        raceTime: Float
    ) {
        val m = FloatArray(16)
        val mvp = FloatArray(16)
        for (p in projectiles) {
            if (!p.alive) continue
            when (p.kind) {
                ProjectileKind.SHUNT -> {
                    lit.use()
                    Matrix.setIdentityM(m, 0)
                    Matrix.translateM(m, 0, p.x, p.y, p.z)
                    Matrix.rotateM(m, 0, p.heading * 57.29578f, 0f, 1f, 0f)
                    drawLitColored(lit, shuntMesh, m, viewProj, 1f, 1f, 1f, 0.72f, 0.14f, 0.10f, useVertexColors = true)
                    Matrix.rotateM(m, 0, raceTime * 380f, 0f, 0f, 1f)
                    drawLitColored(lit, orbRingMesh, m, viewProj, 1f, 0.35f, 0.2f, 1.3f, 0.35f, 0.15f, 0.85f)
                }
                ProjectileKind.BOLT -> {
                    lit.use()
                    Matrix.setIdentityM(m, 0)
                    Matrix.translateM(m, 0, p.x, p.y, p.z)
                    Matrix.rotateM(m, 0, p.heading * 57.29578f, 0f, 1f, 0f)
                    drawLitColored(lit, boltMesh, m, viewProj, 1f, 1f, 1f, 1.25f, 0.42f, 1.5f, useVertexColors = true)
                }
                ProjectileKind.MINE -> {
                    lit.use()
                    Matrix.setIdentityM(m, 0)
                    Matrix.translateM(m, 0, p.x, p.y - 0.55f, p.z)
                    Matrix.rotateM(m, 0, raceTime * 95f, 0f, 1f, 0f)
                    drawLitColored(lit, mineMesh, m, viewProj, 1f, 1f, 1f, 0.45f, 0.08f, 0.14f, useVertexColors = true)
                    val blink = 0.45f + 0.55f * sin(raceTime * 11f)
                    Matrix.translateM(m, 0, 0f, 0.34f, 0f)
                    drawLitColored(lit, mineBeaconMesh, m, viewProj, 1f, 0.15f, 0.25f, 1.6f * blink, 0.12f, 0.28f)
                    GLES30.glEnable(GLES30.GL_BLEND)
                    GLES30.glDepthMask(false)
                    Matrix.translateM(m, 0, 0f, 2.5f, 0f)
                    drawLitColored(lit, minePillarMesh, m, viewProj, 1f, 0.15f, 0.28f, 1.1f * blink, 0.1f, 0.25f, opacity = 0.30f * blink)
                    GLES30.glDepthMask(true)
                }
                ProjectileKind.SNOWBALL -> {
                    val melt = VehiclePhysics.computeSnowballMeltState(p.life)
                    if (melt.puddleOpacity > 0.02f) {
                        GLES30.glEnable(GLES30.GL_BLEND)
                        GLES30.glDepthMask(false)
                        unlit.use()
                        Matrix.setIdentityM(m, 0)
                        Matrix.translateM(m, 0, p.x, p.y - 1.24f, p.z)
                        Matrix.scaleM(m, 0, melt.puddleScale, 1f, melt.puddleScale)
                        Matrix.multiplyMM(mvp, 0, viewProj, 0, m, 0)
                        unlit.setMat4("uMvpMatrix", mvp)
                        unlit.setVec2("uUvScale", 1f, 1f)
                        unlit.setInt("uUseVertexColor", 0)
                        unlit.setInt("uUseTexture", 1)
                        unlit.setVec4("uColor", 0.78f, 0.94f, 1f, melt.puddleOpacity)
                        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
                        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.waterPuddleTexId)
                        unlit.setInt("uTexture", 0)
                        puddleMesh.draw()
                        GLES30.glDepthMask(true)
                    }
                    if (!melt.isWarning || melt.blinkVisible) {
                        lit.use()
                        Matrix.setIdentityM(m, 0)
                        Matrix.translateM(m, 0, p.x, p.y + melt.iceSinkY, p.z)
                        Matrix.rotateM(m, 0, raceTime * 115f, 0.4f, 1f, 0.2f)
                        Matrix.scaleM(m, 0, p.currentScale * melt.snowScaleXZ, p.currentScale * melt.snowScaleY, p.currentScale * melt.snowScaleXZ)
                        drawLitColored(lit, snowballMesh, m, viewProj, 1f, 1f, 1f, 0.25f + melt.blinkPulse * 0.4f, 0.56f, 0.85f, useVertexColors = true)
                    }
                }
            }
        }
    }

    fun drawCareerRings(lit: ShaderProgram, rings: List<CareerRingState>, viewProj: FloatArray, raceTime: Float) {
        if (rings.isEmpty()) return
        lit.use()
        val m = FloatArray(16)
        for (ring in rings) {
            if (ring.collected) continue
            Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, ring.x, ring.y, ring.z)
            Matrix.rotateM(m, 0, ring.rotY * 57.29578f, 0f, 1f, 0f)
            val pulse = 1f + 0.06f * sin(raceTime * 6f + ring.id)
            Matrix.scaleM(m, 0, pulse, pulse, pulse)
            drawLitColored(lit, careerRingOuterMesh, m, viewProj, 0.98f, 0.78f, 0.14f, 0.95f, 0.65f, 0.08f)
            Matrix.rotateM(m, 0, raceTime * 110f, 0f, 0f, 1f)
            drawLitColored(lit, careerRingInnerMesh, m, viewProj, 1f, 0.95f, 0.5f, 1.2f, 1.0f, 0.25f)
        }
    }

    fun drawRuralAnimals(lit: ShaderProgram, animals: List<RuralAnimalState>, viewProj: FloatArray) {
        if (animals.isEmpty()) return
        lit.use()
        val m = FloatArray(16)
        for (a in animals) {
            val scale = when (a.kind) {
                AnimalKind.CAT, AnimalKind.DOG -> 1.15f
                else -> 1.0f
            }
            val legOffsetY = when (a.kind) {
                AnimalKind.CAT -> 0.42f
                AnimalKind.DOG -> 0.52f
                AnimalKind.COW -> 0.95f
                AnimalKind.HORSE -> 1.1f
            }
            val legSpanX = when (a.kind) {
                AnimalKind.CAT -> 0.14f
                AnimalKind.DOG -> 0.18f
                AnimalKind.COW -> 0.4f
                AnimalKind.HORSE -> 0.34f
            }
            val legSpanZ = when (a.kind) {
                AnimalKind.CAT -> 0.26f
                AnimalKind.DOG -> 0.36f
                AnimalKind.COW -> 0.78f
                AnimalKind.HORSE -> 0.85f
            }
            Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, a.x, a.y + a.airY + legOffsetY, a.z)
            Matrix.rotateM(m, 0, a.heading * 57.29578f, 0f, 1f, 0f)
            if (a.tumbleX != 0f) Matrix.rotateM(m, 0, a.tumbleX * 57.29578f, 1f, 0f, 0f)
            if (a.tumbleZ != 0f) Matrix.rotateM(m, 0, a.tumbleZ * 57.29578f, 0f, 0f, 1f)
            Matrix.scaleM(m, 0, scale, scale, scale)

            val torso = when (a.kind) {
                AnimalKind.CAT -> animalTorsoCat
                AnimalKind.DOG -> animalTorsoDog
                AnimalKind.COW -> animalTorsoCow
                AnimalKind.HORSE -> animalTorsoHorse
            }
            drawLitColored(lit, torso, m, viewProj, 1f, 1f, 1f, useVertexColors = true)

            val swing = sin(a.animPhase) * 32f
            val legScaleY = legOffsetY / 0.68f
            val legs = arrayOf(
                floatArrayOf(-legSpanX, legSpanZ, swing),
                floatArrayOf(legSpanX, legSpanZ, -swing),
                floatArrayOf(-legSpanX, -legSpanZ, -swing),
                floatArrayOf(legSpanX, -legSpanZ, swing)
            )
            for (lg in legs) {
                val lm = FloatArray(16)
                Matrix.setIdentityM(lm, 0)
                Matrix.multiplyMM(lm, 0, m, 0, FloatArray(16).apply { Matrix.setIdentityM(this, 0) }, 0)
                Matrix.translateM(lm, 0, lg[0], -0.25f, lg[1])
                Matrix.rotateM(lm, 0, lg[2], 1f, 0f, 0f)
                Matrix.scaleM(lm, 0, 1f, legScaleY, 1f)
                drawLitColored(lit, animalLegMesh, lm, viewProj, 1f, 1f, 1f, useVertexColors = true)
            }
        }
    }

    fun drawTargetReticle(lit: ShaderProgram, target: RacerState, viewProj: FloatArray, raceTime: Float) {
        lit.use()
        val m = FloatArray(16)
        Matrix.setIdentityM(m, 0)
        Matrix.translateM(m, 0, target.x, target.y + 1.05f, target.z)
        val pulse = 1.0f + 0.14f * sin(raceTime * 10f)
        Matrix.rotateM(m, 0, raceTime * 145f, 0f, 1f, 0f)
        Matrix.scaleM(m, 0, pulse, pulse, pulse)
        val er = if (target.isRival) 1.38f else 1.18f
        val eg = if (target.isRival) 0.32f else 0.78f
        drawLitColored(lit, targetReticleMesh, m, viewProj, er, eg, 0.2f, er, eg, 0.15f)
        Matrix.rotateM(m, 0, -raceTime * 290f, 0f, 1f, 0f)
        drawLitColored(lit, targetInnerReticleMesh, m, viewProj, 1f, 0.9f, 0.35f, 1.3f, 0.9f, 0.2f)
    }

    fun drawBlur3DBag(
        lit: ShaderProgram,
        racer: RacerState,
        viewProj: FloatArray,
        camPos: FloatArray,
        camRight: FloatArray,
        camUp: FloatArray,
        raceTime: Float,
        updateScreenAnchors: Boolean
    ) {
        lit.use()
        val slotOffsets = arrayOf(-1.18f, 0f, 1.18f)
        val fwdX = sin(racer.heading); val fwdZ = cos(racer.heading)
        val rightX = cos(racer.heading); val rightZ = -sin(racer.heading)
        val m = FloatArray(16)
        val clip = FloatArray(4)

        for (i in 0 until 3) {
            val type = racer.slots[i]
            if (type == null) {
                if (updateScreenAnchors) racer.bagScreenSlots[i].visible = false
                continue
            }
            val meta = Catalog.POWERUP_META[type] ?: continue
            val isActive = i == racer.activeSlot
            val bob = sin(raceTime * 5.2f + i * 1.4f) * 0.08f
            val wx = racer.x - fwdX * 2.75f + rightX * slotOffsets[i]
            val wy = racer.y + racer.airHeight + 1.52f + bob + (if (isActive) 0.16f else 0f)
            val wz = racer.z - fwdZ * 2.75f + rightZ * slotOffsets[i]

            if (updateScreenAnchors) {
                Matrix.multiplyMV(clip, 0, viewProj, 0, floatArrayOf(wx, wy, wz, 1f), 0)
                if (clip[3] > 0.1f) {
                    val ndcX = clip[0] / clip[3]
                    val ndcY = clip[1] / clip[3]
                    racer.bagScreenSlots[i].visible = ndcX in -1.1f..1.1f && ndcY in -1.1f..1.1f
                    racer.bagScreenSlots[i].normX = (ndcX + 1f) * 0.5f
                    racer.bagScreenSlots[i].normY = (1f - ndcY) * 0.5f
                } else {
                    racer.bagScreenSlots[i].visible = false
                }
            }

            val r = ((meta.colorHex ushr 16) and 0xFF) / 255f
            val g = ((meta.colorHex ushr 8) and 0xFF) / 255f
            val b = (meta.colorHex and 0xFF) / 255f
            val sc = if (isActive) 1.24f else 0.90f
            Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, wx, wy, wz)
            Matrix.rotateM(m, 0, racer.heading * 57.29578f + sin(raceTime * 2.5f + i) * 18f, 0f, 1f, 0f)
            Matrix.scaleM(m, 0, sc, sc, sc)
            drawLitColored(lit, bagCapsuleMesh, m, viewProj, r, g, b, r * (if (isActive) 1.25f else 0.65f), g * (if (isActive) 1.25f else 0.65f), b * (if (isActive) 1.25f else 0.65f))
            if (isActive) {
                Matrix.rotateM(m, 0, raceTime * 160f, 0f, 1f, 0.35f)
                drawLitColored(lit, bagHaloMesh, m, viewProj, 1f, 1f, 1f, r * 1.4f, g * 1.4f, b * 1.4f)
            }
        }
    }

    fun drawBoltGuideBeam(
        player: RacerState,
        target: RacerState?,
        viewProj: FloatArray,
        unlit: ShaderProgram,
        rightX: Float, rightY: Float, rightZ: Float
    ) {
        val fx = sin(player.heading); val fz = cos(player.heading)
        val endX = target?.x ?: (player.x + fx * 65f)
        val endY = (target?.y ?: player.y) + 0.95f
        val endZ = target?.z ?: (player.z + fz * 65f)
        val startX = player.x + fx * 2.1f
        val startY = player.y + 0.95f
        val startZ = player.z + fz * 2.1f
        val midX = (startX + endX) * 0.5f
        val midY = (startY + endY) * 0.5f
        val midZ = (startZ + endZ) * 0.5f
        val dist = hypot(endX - startX, endZ - startZ).coerceAtLeast(1f)
        val dirX = (endX - startX) / dist
        val dirZ = (endZ - startZ) / dist

        additiveBatch.begin()
        additiveBatch.addGroundQuad(
            midX, midY, midZ,
            dirX, dirZ,
            if (target != null) 0.28f else 0.16f, dist * 0.5f,
            0.9f, 0.35f, 1f, if (target != null) 0.78f else 0.38f
        )
        additiveBatch.flush(unlit, viewProj, textures.glowDiscTexId, additive = true)
    }

    fun drawShockwaves(lit: ShaderProgram, waves: List<ShockwaveData>, viewProj: FloatArray) {
        if (waves.isEmpty()) return
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glDepthMask(false)
        lit.use()
        val m = FloatArray(16)
        for (w in waves) {
            val t = (1f - w.life / w.maxLife).coerceIn(0f, 1f)
            val radius = 0.8f + t * w.maxRadius
            val alpha = (1f - t) * 0.85f
            Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, w.x, w.y + 0.35f, w.z)
            Matrix.scaleM(m, 0, radius, 1f, radius)
            drawLitColored(lit, shockwaveTorusMesh, m, viewProj, w.r, w.g, w.b, w.r * 1.4f, w.g * 1.4f, w.b * 1.4f, opacity = alpha)
            if (radius > 2.0f) {
                Matrix.scaleM(m, 0, 0.65f, 1f, 0.65f)
                drawLitColored(lit, shockwaveTorusMesh, m, viewProj, 1f, 1f, 1f, w.r * 1.6f, w.g * 1.6f, w.b * 1.6f, opacity = alpha * 0.6f)
            }
        }
        GLES30.glDepthMask(true)
    }

    fun drawLightningBolts(unlit: ShaderProgram, bolts: List<LightningBoltData>, viewProj: FloatArray) {
        if (bolts.isEmpty()) return
        var vCount = 0
        for (b in bolts) {
            val alpha = (b.life / b.maxLife).coerceIn(0f, 1f)
            val pts = b.points
            val segs = pts.size / 3 - 1
            for (s in 0 until segs) {
                val i0 = s * 3
                val i1 = (s + 1) * 3
                if (vCount + 2 >= lightningVerts.size / 12) break
                var o = vCount * 12
                lightningVerts[o++] = pts[i0]; lightningVerts[o++] = pts[i0 + 1]; lightningVerts[o++] = pts[i0 + 2]
                lightningVerts[o++] = 0f; lightningVerts[o++] = 1f; lightningVerts[o++] = 0f; lightningVerts[o++] = 0f; lightningVerts[o++] = 0f
                lightningVerts[o++] = 0.85f; lightningVerts[o++] = 0.95f; lightningVerts[o++] = 1f; lightningVerts[o++] = alpha
                lightningVerts[o++] = pts[i1]; lightningVerts[o++] = pts[i1 + 1]; lightningVerts[o++] = pts[i1 + 2]
                lightningVerts[o++] = 0f; lightningVerts[o++] = 1f; lightningVerts[o++] = 0f; lightningVerts[o++] = 1f; lightningVerts[o++] = 1f
                lightningVerts[o++] = 0.72f; lightningVerts[o++] = 0.88f; lightningVerts[o++] = 1f; lightningVerts[o] = alpha
                vCount += 2
            }
        }
        if (vCount > 0) {
            lightningMesh.updateDynamicVertices(lightningVerts, vCount)
            GLES30.glEnable(GLES30.GL_BLEND)
            GLES30.glLineWidth(4.0f)
            unlit.use()
            unlit.setMat4("uMvpMatrix", viewProj)
            unlit.setVec2("uUvScale", 1f, 1f)
            unlit.setVec4("uColor", 1f, 1f, 1f, 1f)
            unlit.setInt("uUseVertexColor", 1)
            unlit.setInt("uUseTexture", 0)
            lightningMesh.draw(GLES30.GL_LINES, vCount)
        }
    }

    fun drawWeatherFlakes(
        weather: WeatherType,
        flakes: List<WeatherFlakeData>,
        camPos: FloatArray,
        camRight: FloatArray,
        camUp: FloatArray,
        unlit: ShaderProgram,
        viewProj: FloatArray
    ) {
        if (weather == WeatherType.CLEAR || weather == WeatherType.NIGHT || weather == WeatherType.FOG || flakes.isEmpty()) return
        alphaBatch.begin()
        val isRain = weather == WeatherType.RAIN || weather == WeatherType.STORM
        val isSnow = weather == WeatherType.SNOW
        val w = if (isRain) 0.048f else if (isSnow) 0.15f else 0.26f
        val h = if (isRain) 1.05f else if (isSnow) 0.15f else 0.18f
        val r = if (isRain) 0.74f else if (isSnow) 0.96f else 0.88f
        val g = if (isRain) 0.88f else if (isSnow) 0.98f else 0.68f
        val b = if (isRain) 1.0f else if (isSnow) 1.0f else 0.42f
        val a = if (isRain) 0.52f else if (isSnow) 0.82f else 0.38f
        for (f in flakes) {
            alphaBatch.addBillboardQuad(
                camPos[0] + f.ox, camPos[1] + f.oy, camPos[2] + f.oz,
                camRight[0], camRight[1], camRight[2],
                camUp[0], camUp[1], camUp[2],
                w * f.size, h * f.size,
                r, g, b, a
            )
        }
        alphaBatch.flush(unlit, viewProj, texId = if (isRain) 0 else textures.glowDiscTexId, additive = false)
    }

    fun drawParticlesSmokeAndSkids(
        particles: List<ParticleData>,
        smoke: List<ParticleData>,
        skids: List<SkidMarkData>,
        camRight: FloatArray,
        camUp: FloatArray,
        unlit: ShaderProgram,
        viewProj: FloatArray
    ) {
        if (skids.isNotEmpty()) {
            alphaBatch.begin()
            for (s in skids) {
                val a = (s.life / s.maxLife).coerceIn(0f, 1f) * 0.55f
                alphaBatch.addGroundQuad(
                    s.x, s.y + 0.045f, s.z,
                    sin(s.heading), cos(s.heading),
                    s.width, 0.55f,
                    0.07f, 0.07f, 0.08f, a
                )
            }
            alphaBatch.flush(unlit, viewProj, texId = 0, additive = false)
        }

        if (smoke.isNotEmpty()) {
            alphaBatch.begin()
            for (p in smoke) {
                val t = 1f - (p.life / p.maxLife).coerceIn(0f, 1f)
                val sz = p.size * (0.7f + t * 1.65f)
                val a = (1f - t) * 0.44f
                alphaBatch.addBillboardQuad(
                    p.x, p.y, p.z,
                    camRight[0], camRight[1], camRight[2],
                    camUp[0], camUp[1], camUp[2],
                    sz, sz,
                    p.r, p.g, p.b, a
                )
            }
            alphaBatch.flush(unlit, viewProj, texId = textures.glowDiscTexId, additive = false)
        }

        if (particles.isNotEmpty()) {
            additiveBatch.begin()
            for (p in particles) {
                val t = (p.life / p.maxLife).coerceIn(0f, 1f)
                val sz = p.size * (0.35f + 0.65f * t)
                additiveBatch.addBillboardQuad(
                    p.x, p.y, p.z,
                    camRight[0], camRight[1], camRight[2],
                    camUp[0], camUp[1], camUp[2],
                    sz, sz,
                    p.r, p.g, p.b, t
                )
            }
            additiveBatch.flush(unlit, viewProj, texId = textures.glowDiscTexId, additive = true)
        }
    }

    private fun drawLitColored(
        lit: ShaderProgram,
        mesh: Mesh,
        modelMat: FloatArray,
        viewProj: FloatArray,
        baseR: Float,
        baseG: Float,
        baseB: Float,
        emissiveX: Float = 0f,
        emissiveY: Float = 0f,
        emissiveZ: Float = 0f,
        opacity: Float = 1f,
        useVertexColors: Boolean = false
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
        lit.setVec2("uUvScale", 1f, 1f)
        lit.setInt("uUseTexture", 0)
        lit.setInt("uUseVertexColor", if (useVertexColors && mesh.hasVertexColors) 1 else 0)
        lit.setVec4("uBaseColor", baseR, baseG, baseB, 1f)
        lit.setVec3("uEmissiveColor", emissiveX, emissiveY, emissiveZ)
        lit.setFloat("uRoughness", 0.25f)
        lit.setFloat("uMetalness", 0.35f)
        lit.setFloat("uHitFlash", 0f)
        lit.setFloat("uOpacity", opacity)
        mesh.draw()
    }

    fun dispose() {
        pickupMeshes.values.forEach { it.dispose() }
        orbRingMesh.dispose()
        pickupAuraDiscMesh.dispose()
        badgeQuadMesh.dispose()
        shuntMesh.dispose()
        boltMesh.dispose()
        mineMesh.dispose()
        mineBeaconMesh.dispose()
        minePillarMesh.dispose()
        snowballMesh.dispose()
        puddleMesh.dispose()
        careerRingOuterMesh.dispose()
        careerRingInnerMesh.dispose()
        targetReticleMesh.dispose()
        targetInnerReticleMesh.dispose()
        shockwaveTorusMesh.dispose()
        bagCapsuleMesh.dispose()
        bagHaloMesh.dispose()
        animalTorsoCat.dispose()
        animalTorsoDog.dispose()
        animalTorsoCow.dispose()
        animalTorsoHorse.dispose()
        animalLegMesh.dispose()
        additiveBatch.dispose()
        alphaBatch.dispose()
        lightningMesh.dispose()
    }
}
