package com.example.combatroad.gl

import com.example.combatroad.model.*
import kotlin.math.*
import kotlin.random.Random

data class SceneryChunkData(
    val cx: Float,
    val cy: Float,
    val cz: Float,
    val radius: Float,
    val structMesh: Mesh?,
    val emissiveMesh: Mesh?,
    val buildingMesh: Mesh?,
    val copacabanaMesh: Mesh?
) {
    fun dispose() {
        structMesh?.dispose()
        emissiveMesh?.dispose()
        buildingMesh?.dispose()
        copacabanaMesh?.dispose()
    }
}

data class TerrainPatch(
    val cx: Float,
    val cy: Float,
    val cz: Float,
    val radius: Float,
    val mesh: Mesh
) {
    fun dispose() = mesh.dispose()
}

object TrackLandmarks {

    /**
     * Generates spatially-chunked local terrain patches bounded around the track (+/- 240m instead
     * of a single giant 2600x2600 quad), shaped with subtle off-road Horizon Chase hills/valleys
     * while clearing the immediate road corridor.
     */
    fun buildTerrainPatches(spec: TrackSpec, track: BuiltTrack): Pair<List<TerrainPatch>, List<TerrainPatch>> {
        val samples = track.samples
        val pad = 240f
        val minX = track.bounds.minX - pad
        val maxX = track.bounds.maxX + pad
        val minZ = track.bounds.minZ - pad
        val maxZ = track.bounds.maxZ + pad
        val baseY = samples.minOf { it.y } - 3.8f
        val patchSize = 200f

        val hillAmp = when (spec.theme) {
            TrackTheme.ALPINE, TrackTheme.SERRA_RASTRO -> 38f
            TrackTheme.CANYON -> 28f
            TrackTheme.FOREST, TrackTheme.RIO_COAST -> 20f
            TrackTheme.INTERLAGOS, TrackTheme.COASTAL -> 11f
            else -> 4f
        }
        val baseRgb = spec.groundHex
        val r0 = ((baseRgb ushr 16) and 0xFF) / 255f
        val g0 = ((baseRgb ushr 8) and 0xFF) / 255f
        val b0 = (baseRgb and 0xFF) / 255f

        val groundPatches = mutableListOf<TerrainPatch>()
        val waterPatches = mutableListOf<TerrainPatch>()
        val hasWater = spec.theme in listOf(TrackTheme.COASTAL, TrackTheme.RIO_COAST, TrackTheme.NATAL_BRIDGE)

        val subs = 3
        var x = minX
        while (x < maxX) {
            var z = minZ
            while (z < maxZ) {
                val x1 = (x + patchSize).coerceAtMost(maxX)
                val z1 = (z + patchSize).coerceAtMost(maxZ)
                val cx = (x + x1) * 0.5f
                val cz = (z + z1) * 0.5f

                // Compute nearest sample distance in O(n/8) coarse check so distant empty patches don't bloat memory
                var minDistSq = Float.MAX_VALUE
                var nearY = baseY
                for (i in samples.indices step 8) {
                    val s = samples[i]
                    val dx = s.x - cx; val dz = s.z - cz
                    val d2 = dx * dx + dz * dz
                    if (d2 < minDistSq) {
                        minDistSq = d2
                        nearY = s.y
                    }
                }
                if (minDistSq <= 340f * 340f) {
                    val vList = ArrayList<Float>((subs + 1) * (subs + 1) * 12)
                    val iList = ArrayList<Int>(subs * subs * 6)
                    for (iz in 0..subs) {
                        val fz = iz.toFloat() / subs
                        val wz = z + (z1 - z) * fz
                        for (ix in 0..subs) {
                            val fx = ix.toFloat() / subs
                            val wx = x + (x1 - x) * fx
                            // Nearest track point distance for flattening corridor
                            var dRoadSq = Float.MAX_VALUE
                            var roadY = nearY
                            for (i in samples.indices step 10) {
                                val s = samples[i]
                                val d2 = (s.x - wx) * (s.x - wx) + (s.z - wz) * (s.z - wz)
                                if (d2 < dRoadSq) {
                                    dRoadSq = d2; roadY = s.y
                                }
                            }
                            val dRoad = sqrt(dRoadSq)
                            val blend = ((dRoad - (track.roadWidth + 16f)) / 58f).coerceIn(0f, 1f)
                            val ridge = (0.5f + 0.5f * sin(wx * 0.017f) * cos(wz * 0.019f)) +
                                0.35f * sin(wx * 0.033f + wz * 0.029f)
                            val wy = baseY + (roadY - baseY - 2.2f) * (1f - blend * 0.45f) + ridge * hillAmp * blend
                            val shade = (0.86f + 0.24f * (ridge * 0.6f)).coerceIn(0.72f, 1.18f)
                            vList.add(wx); vList.add(wy); vList.add(wz)
                            vList.add(0f); vList.add(1f); vList.add(0f)
                            vList.add(fx * 2f); vList.add(fz * 2f)
                            vList.add((r0 * shade).coerceIn(0f, 1f))
                            vList.add((g0 * shade).coerceIn(0f, 1f))
                            vList.add((b0 * shade).coerceIn(0f, 1f))
                            vList.add(1f)
                        }
                    }
                    val rowStride = subs + 1
                    for (iz in 0 until subs) {
                        for (ix in 0 until subs) {
                            val a = iz * rowStride + ix
                            val b = a + 1
                            val c = a + rowStride
                            val d = c + 1
                            iList.add(a); iList.add(c); iList.add(d)
                            iList.add(a); iList.add(d); iList.add(b)
                        }
                    }
                    val radius = hypot(x1 - x, z1 - z) * 0.58f
                    groundPatches.add(
                        TerrainPatch(
                            cx, baseY + hillAmp * 0.4f, cz, radius,
                            Mesh(vList.toFloatArray(), iList.toIntArray(), hasVertexColors = true)
                        )
                    )
                    if (hasWater) {
                        val waterColor = if (spec.theme == TrackTheme.RIO_COAST) 0xFF0284C7.toInt() else 0xFF0369A1.toInt()
                        val wMesh = MeshBuilder.colorize(
                            MeshBuilder.transformMesh(
                                MeshBuilder.createPlaneXZ(x1 - x, z1 - z),
                                tx = cx, ty = baseY + 1.15f, tz = cz
                            ),
                            waterColor
                        ).toMesh()
                        waterPatches.add(TerrainPatch(cx, baseY + 1.15f, cz, radius, wMesh))
                    }
                }
                z += patchSize
            }
            x += patchSize
        }
        return groundPatches to waterPatches
    }

    /**
     * Builds spatially chunked Horizon Chase scenery & iconic track landmarks per theme.
     */
    fun buildChunkedScenery(spec: TrackSpec, track: BuiltTrack): List<SceneryChunkData> {
        val samples = track.samples
        val n = samples.size
        val halfW = track.roadWidth * 0.5f
        val rng = Random(spec.id.hashCode())
        val isUrban = spec.theme in listOf(TrackTheme.NEON, TrackTheme.CYBERPUNK, TrackTheme.PAULISTA, TrackTheme.BRASILIA_EIXAO, TrackTheme.VIADUCT)
        val isCoastal = spec.theme in listOf(TrackTheme.COASTAL, TrackTheme.RIO_COAST, TrackTheme.NATAL_BRIDGE)
        val isForest = spec.theme in listOf(TrackTheme.FOREST, TrackTheme.SERRA_RASTRO, TrackTheme.ALPINE)

        val chunkSize = 24
        val outChunks = mutableListOf<SceneryChunkData>()

        var startIdx = 0
        while (startIdx < n) {
            val endIdx = minOf(n, startIdx + chunkSize)
            val sMid = samples[(startIdx + endIdx) / 2]
            val structs = mutableListOf<MeshData>()
            val emissives = mutableListOf<MeshData>()
            val buildings = mutableListOf<MeshData>()
            val copaWalks = mutableListOf<MeshData>()

            // 1. Trackside scenic props within chunk
            for (i in startIdx until endIdx step 5) {
                val s = samples[i]
                if (s.inLoop) continue
                val yaw = atan2(s.tx, s.tz)

                // Copacabana mosaic sidewalk + beach umbrellas on Rio Coast
                if (spec.theme == TrackTheme.RIO_COAST) {
                    copaWalks.add(
                        MeshBuilder.transformMesh(
                            MeshBuilder.createPlaneXZ(6.5f, 18f),
                            tx = s.x - s.rx * (halfW + 6.8f), ty = s.y + 0.06f, tz = s.z - s.rz * (halfW + 6.8f), ry = yaw
                        )
                    )
                    if (i % 15 == 0) {
                        val ux = s.x - s.rx * (halfW + 14.5f)
                        val uz = s.z - s.rz * (halfW + 14.5f)
                        val umbCol = if ((i / 15) % 2 == 0) 0xFFEF4444.toInt() else 0xFFFACC15.toInt()
                        structs.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCylinder(0.12f, 0.14f, 3.0f, 6), tx = ux, ty = s.y + 1.5f, tz = uz), 0xFFF8FAFC.toInt()))
                        structs.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCone(2.1f, 0.85f, 8), tx = ux, ty = s.y + 3.1f, tz = uz), umbCol))
                    }
                }

                // Loop glowing Horizon Chase neon rings
                if (s.inLoop && i % 5 == 0) {
                    emissives.add(
                        MeshBuilder.colorize(
                            MeshBuilder.transformMesh(
                                MeshBuilder.createTorus(halfW + 4.2f, 0.24f, 8, 22),
                                tx = s.x, ty = s.y + 3.8f, tz = s.z, ry = yaw
                            ),
                            spec.accentLightHex
                        )
                    )
                }

                for (side in floatArrayOf(-1f, 1f)) {
                    val dist = halfW + 14.5f + rng.nextFloat() * 19f
                    val px = s.x + s.rx * side * dist
                    val pz = s.z + s.rz * side * dist
                    val py = s.y - 0.5f
                    when {
                        isUrban -> {
                            val bw = 8.5f + rng.nextFloat() * 8f
                            val bh = 18f + rng.nextFloat() * 40f
                            val bd = 8.5f + rng.nextFloat() * 8f
                            buildings.add(
                                MeshBuilder.transformMesh(
                                    MeshBuilder.createBox(bw, bh, bd),
                                    tx = px, ty = py + bh * 0.5f, tz = pz, ry = yaw
                                )
                            )
                            if (spec.theme == TrackTheme.CYBERPUNK || spec.theme == TrackTheme.NEON) {
                                val trimCol = if (side > 0f) spec.accentLightHex else 0xFFEC4899.toInt()
                                emissives.add(
                                    MeshBuilder.colorize(
                                        MeshBuilder.transformMesh(
                                            MeshBuilder.createBox(bw + 0.4f, 0.55f, bd + 0.4f),
                                            tx = px, ty = py + bh + 0.2f, tz = pz, ry = yaw
                                        ),
                                        trimCol
                                    )
                                )
                            }
                        }
                        isCoastal -> {
                            // Stylized Horizon Chase Palm Trees
                            if (side > 0f || spec.theme != TrackTheme.RIO_COAST) {
                                val trunkH = 5.5f + rng.nextFloat() * 3.0f
                                structs.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCylinder(0.24f, 0.42f, trunkH, 6), tx = px, ty = py + trunkH * 0.5f, tz = pz, rz = side * 0.14f), 0xFF78350F.toInt()))
                                for (frond in 0 until 4) {
                                    val ang = frond * PI.toFloat() * 0.5f + rng.nextFloat() * 0.4f
                                    structs.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createTaperedBox(1.1f, 0.22f, 3.2f, 0.4f, 0.8f), tx = px + cos(ang) * 1.1f, ty = py + trunkH, tz = pz + sin(ang) * 1.1f, ry = -ang, rx = 0.28f), 0xFF16A34A.toInt()))
                                }
                            }
                        }
                        isForest -> {
                            val trunkH = 3.2f + rng.nextFloat() * 2.2f
                            structs.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCylinder(0.32f, 0.45f, trunkH, 6), tx = px, ty = py + trunkH * 0.5f, tz = pz), 0xFF5C4033.toInt()))
                            val crownCol = if (spec.theme == TrackTheme.ALPINE) 0xFF1E3A34.toInt() else 0xFF15803D.toInt()
                            structs.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCone(2.6f + rng.nextFloat(), 6.2f + rng.nextFloat() * 2.5f, 7), tx = px, ty = py + trunkH + 2.6f, tz = pz), crownCol))
                            if (spec.theme == TrackTheme.ALPINE && i % 15 == 0) {
                                val peakH = 26f + rng.nextFloat() * 22f
                                structs.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCone(14f, peakH, 6), tx = px + side * 26f, ty = py + peakH * 0.5f - 2f, tz = pz), 0xFF475569.toInt()))
                                structs.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCone(6.8f, peakH * 0.42f, 6), tx = px + side * 26f, ty = py + peakH * 0.80f - 2f, tz = pz), 0xFFF8FAFC.toInt()))
                            }
                        }
                        spec.theme == TrackTheme.CANYON -> {
                            if (i % 10 == 0) {
                                val mH = 18f + rng.nextFloat() * 24f
                                structs.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCylinder(9f, 13f, mH, 7), tx = px + side * 14f, ty = py + mH * 0.5f, tz = pz), 0xFFB45309.toInt()))
                                structs.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCylinder(9.2f, 10.5f, mH * 0.25f, 7), tx = px + side * 14f, ty = py + mH * 0.7f, tz = pz), 0xFFEA580C.toInt()))
                            } else {
                                structs.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCapsule(0.32f, 2.2f), tx = px, ty = py + 1.4f, tz = pz), 0xFF15803D.toInt()))
                            }
                        }
                        spec.theme == TrackTheme.INTERLAGOS -> {
                            if (i % 15 == 0) {
                                val stMatX = s.x + s.rx * side * (halfW + 17f)
                                val stMatZ = s.z + s.rz * side * (halfW + 17f)
                                structs.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createTaperedBox(6.5f, 5.2f, 18f, 0.75f, 0.96f), tx = stMatX, ty = py + 2.6f, tz = stMatZ, ry = yaw), 0xFF334155.toInt()))
                                structs.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(7.2f, 0.4f, 18.4f), tx = stMatX, ty = py + 6.2f, tz = stMatZ, ry = yaw), if (side > 0f) 0xFFDC2626.toInt() else 0xFFFACC15.toInt()))
                            }
                        }
                    }
                }
            }

            // 2. Signature Hero Landmarks placed accurately at milestone chunks
            val progressMid = ((startIdx + endIdx) * 0.5f) / max(1, n - 1)
            val sHero = sMid
            val heroYaw = atan2(sHero.tx, sHero.tz)
            if (spec.theme == TrackTheme.RIO_COAST && startIdx == 0) {
                // Cristo Redentor on Corcovado Peak + Pão de Açúcar
                val cx = sHero.x + sHero.rx * 65f; val cz = sHero.z + sHero.rz * 65f
                structs.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCone(28f, 44f, 9), tx = cx, ty = sHero.y + 20f, tz = cz), 0xFF15803D.toInt()))
                structs.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(6f, 6f, 6f), tx = cx, ty = sHero.y + 42f, tz = cz), 0xFFE2E8F0.toInt()))
                structs.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCylinder(1.6f, 2.1f, 14f, 8), tx = cx, ty = sHero.y + 51f, tz = cz), 0xFFF8FAFC.toInt()))
                structs.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(15f, 1.8f, 1.8f), tx = cx, ty = sHero.y + 55f, tz = cz, ry = heroYaw), 0xFFF8FAFC.toInt()))
                // Pão de Açúcar granite monolith
                val px2 = sHero.x - sHero.rx * 78f; val pz2 = sHero.z - sHero.rz * 78f
                structs.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createCapsule(22f, 38f), tx = px2, ty = sHero.y + 18f, tz = pz2), 0xFF64748B.toInt()))
            } else if (spec.theme == TrackTheme.PAULISTA && abs(progressMid - 0.35f) < 0.12f) {
                // MASP iconic crimson structural gantry museum
                val mx = sHero.x + sHero.rx * (halfW + 20f); val mz = sHero.z + sHero.rz * (halfW + 20f)
                structs.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(16f, 11f, 34f), tx = mx, ty = sHero.y + 16f, tz = mz, ry = heroYaw), 0xFF334155.toInt()))
                structs.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(19f, 2.4f, 36f), tx = mx, ty = sHero.y + 23f, tz = mz, ry = heroYaw), 0xFFDC2626.toInt()))
                structs.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(19f, 2.4f, 36f), tx = mx, ty = sHero.y + 9f, tz = mz, ry = heroYaw), 0xFFDC2626.toInt()))
            } else if (spec.theme == TrackTheme.BRASILIA_EIXAO && abs(progressMid - 0.45f) < 0.12f) {
                // Congresso Nacional H-towers + twin bowls
                val bx = sHero.x + sHero.rx * (halfW + 32f); val bz = sHero.z + sHero.rz * (halfW + 32f)
                buildings.add(MeshBuilder.transformMesh(MeshBuilder.createBox(6f, 44f, 12f), tx = bx, ty = sHero.y + 22f, tz = bz, ry = heroYaw))
                buildings.add(MeshBuilder.transformMesh(MeshBuilder.createBox(6f, 44f, 12f), tx = bx + sHero.tx * 9f, ty = sHero.y + 22f, tz = bz + sHero.tz * 9f, ry = heroYaw))
                structs.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createSphere(9f, 14, 8), tx = bx - sHero.tx * 14f, ty = sHero.y + 4f, tz = bz - sHero.tz * 14f, sy = 0.55f), 0xFFF8FAFC.toInt()))
            } else if (spec.theme == TrackTheme.NATAL_BRIDGE && abs(progressMid - 0.50f) < 0.14f) {
                // Ponte Newton Navarro towering cable-stayed A-pylon
                for (side in floatArrayOf(-1f, 1f)) {
                    structs.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(2.8f, 52f, 3.6f), tx = sHero.x + sHero.rx * side * (halfW + 3.5f), ty = sHero.y + 25f, tz = sHero.z + sHero.rz * side * (halfW + 3.5f), rz = -side * 0.14f, ry = heroYaw), 0xFFE2E8F0.toInt()))
                }
                emissives.add(MeshBuilder.colorize(MeshBuilder.transformMesh(MeshBuilder.createBox(track.roadWidth + 8f, 1.4f, 2.2f), tx = sHero.x, ty = sHero.y + 46f, tz = sHero.z, ry = heroYaw), 0xFF38BDF8.toInt()))
            }

            if (structs.isNotEmpty() || emissives.isNotEmpty() || buildings.isNotEmpty() || copaWalks.isNotEmpty()) {
                outChunks.add(
                    SceneryChunkData(
                        cx = sMid.x, cy = sMid.y, cz = sMid.z,
                        radius = 125f,
                        structMesh = if (structs.isNotEmpty()) MeshBuilder.merge(structs, forceColors = true).toMesh() else null,
                        emissiveMesh = if (emissives.isNotEmpty()) MeshBuilder.merge(emissives, forceColors = true).toMesh() else null,
                        buildingMesh = if (buildings.isNotEmpty()) MeshBuilder.merge(buildings).toMesh() else null,
                        copacabanaMesh = if (copaWalks.isNotEmpty()) MeshBuilder.merge(copaWalks).toMesh() else null
                    )
                )
            }
            startIdx = endIdx
        }
        return outChunks
    }
}
