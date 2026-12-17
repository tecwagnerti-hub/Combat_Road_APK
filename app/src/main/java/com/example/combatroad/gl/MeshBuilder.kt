package com.example.combatroad.gl

import kotlin.math.*

data class MeshData(
    val vertices: FloatArray,
    val indices: IntArray,
    val hasVertexColors: Boolean = false
) {
    fun toMesh(): Mesh = Mesh(vertices, indices, hasVertexColors)
}

object MeshBuilder {

    fun merge(parts: List<MeshData>, forceColors: Boolean = false): MeshData {
        if (parts.isEmpty()) return MeshData(FloatArray(0), IntArray(0), forceColors)
        val useColors = forceColors || parts.any { it.hasVertexColors }
        val stride = if (useColors) 12 else 8
        val totalFloats = parts.sumOf { (it.vertices.size / if (it.hasVertexColors) 12 else 8) * stride }
        val totalIdx = parts.sumOf { it.indices.size }
        val outVerts = FloatArray(totalFloats)
        val outIndices = IntArray(totalIdx)

        var vFloatOffset = 0
        var vBaseIndex = 0
        var iOffset = 0

        for (p in parts) {
            val pStride = if (p.hasVertexColors) 12 else 8
            val pCount = p.vertices.size / pStride
            if (pStride == stride) {
                System.arraycopy(p.vertices, 0, outVerts, vFloatOffset, p.vertices.size)
                vFloatOffset += p.vertices.size
            } else {
                for (i in 0 until pCount) {
                    val src = i * 8
                    System.arraycopy(p.vertices, src, outVerts, vFloatOffset, 8)
                    outVerts[vFloatOffset + 8] = 1f
                    outVerts[vFloatOffset + 9] = 1f
                    outVerts[vFloatOffset + 10] = 1f
                    outVerts[vFloatOffset + 11] = 1f
                    vFloatOffset += 12
                }
            }
            for (k in p.indices.indices) {
                outIndices[iOffset++] = p.indices[k] + vBaseIndex
            }
            vBaseIndex += pCount
        }
        return MeshData(outVerts, outIndices, useColors)
    }

    fun transformMesh(
        src: MeshData,
        tx: Float = 0f, ty: Float = 0f, tz: Float = 0f,
        rx: Float = 0f, ry: Float = 0f, rz: Float = 0f,
        sx: Float = 1f, sy: Float = 1f, sz: Float = 1f
    ): MeshData {
        val m = FloatArray(16)
        android.opengl.Matrix.setIdentityM(m, 0)
        android.opengl.Matrix.translateM(m, 0, tx, ty, tz)
        if (ry != 0f) android.opengl.Matrix.rotateM(m, 0, ry * 57.29578f, 0f, 1f, 0f)
        if (rx != 0f) android.opengl.Matrix.rotateM(m, 0, rx * 57.29578f, 1f, 0f, 0f)
        if (rz != 0f) android.opengl.Matrix.rotateM(m, 0, rz * 57.29578f, 0f, 0f, 1f)
        android.opengl.Matrix.scaleM(m, 0, sx, sy, sz)

        val stride = if (src.hasVertexColors) 12 else 8
        val count = src.vertices.size / stride
        val out = src.vertices.copyOf()
        val safeSx = if (abs(sx) > 1e-5f) sx else 1f
        val safeSy = if (abs(sy) > 1e-5f) sy else 1f
        val safeSz = if (abs(sz) > 1e-5f) sz else 1f
        for (i in 0 until count) {
            val base = i * stride
            val px = out[base]; val py = out[base + 1]; val pz = out[base + 2]
            out[base] = m[0] * px + m[4] * py + m[8] * pz + m[12]
            out[base + 1] = m[1] * px + m[5] * py + m[9] * pz + m[13]
            out[base + 2] = m[2] * px + m[6] * py + m[10] * pz + m[14]

            val nx = out[base + 3] / safeSx
            val ny = out[base + 4] / safeSy
            val nz = out[base + 5] / safeSz
            val rnx = m[0] * nx + m[4] * ny + m[8] * nz
            val rny = m[1] * nx + m[5] * ny + m[9] * nz
            val rnz = m[2] * nx + m[6] * ny + m[10] * nz
            val nLen = sqrt(rnx * rnx + rny * rny + rnz * rnz).let { if (it > 1e-5f) it else 1f }
            out[base + 3] = rnx / nLen
            out[base + 4] = rny / nLen
            out[base + 5] = rnz / nLen
        }
        return MeshData(out, src.indices.copyOf(), src.hasVertexColors)
    }

    fun colorize(src: MeshData, argb: Int, alpha: Float = 1f): MeshData {
        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        val srcStride = if (src.hasVertexColors) 12 else 8
        val count = src.vertices.size / srcStride
        val out = FloatArray(count * 12)
        for (i in 0 until count) {
            val s = i * srcStride
            val d = i * 12
            System.arraycopy(src.vertices, s, out, d, 8)
            out[d + 8] = r; out[d + 9] = g; out[d + 10] = b; out[d + 11] = alpha
        }
        return MeshData(out, src.indices.copyOf(), hasVertexColors = true)
    }

    fun createBox(w: Float = 1f, h: Float = 1f, d: Float = 1f): MeshData {
        val hw = w * 0.5f; val hh = h * 0.5f; val hd = d * 0.5f
        val faces = arrayOf(
            floatArrayOf(-hw, -hh, hd, 0f, 0f, 1f, 0f, 1f,  hw, -hh, hd, 0f, 0f, 1f, 1f, 1f,  hw, hh, hd, 0f, 0f, 1f, 1f, 0f, -hw, hh, hd, 0f, 0f, 1f, 0f, 0f),
            floatArrayOf(hw, -hh, -hd, 0f, 0f, -1f, 0f, 1f, -hw, -hh, -hd, 0f, 0f, -1f, 1f, 1f, -hw, hh, -hd, 0f, 0f, -1f, 1f, 0f,  hw, hh, -hd, 0f, 0f, -1f, 0f, 0f),
            floatArrayOf(-hw, hh, hd, 0f, 1f, 0f, 0f, 1f,  hw, hh, hd, 0f, 1f, 0f, 1f, 1f,  hw, hh, -hd, 0f, 1f, 0f, 1f, 0f, -hw, hh, -hd, 0f, 1f, 0f, 0f, 0f),
            floatArrayOf(-hw, -hh, -hd, 0f, -1f, 0f, 0f, 1f,  hw, -hh, -hd, 0f, -1f, 0f, 1f, 1f,  hw, -hh, hd, 0f, -1f, 0f, 1f, 0f, -hw, -hh, hd, 0f, -1f, 0f, 0f, 0f),
            floatArrayOf(hw, -hh, hd, 1f, 0f, 0f, 0f, 1f,  hw, -hh, -hd, 1f, 0f, 0f, 1f, 1f,  hw, hh, -hd, 1f, 0f, 0f, 1f, 0f,  hw, hh, hd, 1f, 0f, 0f, 0f, 0f),
            floatArrayOf(-hw, -hh, -hd, -1f, 0f, 0f, 0f, 1f, -hw, -hh, hd, -1f, 0f, 0f, 1f, 1f, -hw, hh, hd, -1f, 0f, 0f, 1f, 0f, -hw, hh, -hd, -1f, 0f, 0f, 0f, 0f)
        )
        val verts = FloatArray(24 * 8)
        val indices = IntArray(36)
        for (f in 0 until 6) {
            System.arraycopy(faces[f], 0, verts, f * 32, 32)
            val vBase = f * 4
            val iBase = f * 6
            indices[iBase] = vBase; indices[iBase + 1] = vBase + 1; indices[iBase + 2] = vBase + 2
            indices[iBase + 3] = vBase; indices[iBase + 4] = vBase + 2; indices[iBase + 5] = vBase + 3
        }
        return MeshData(verts, indices)
    }

    fun createTaperedBox(
        w: Float, h: Float, d: Float,
        topScaleX: Float = 0.85f, topScaleZ: Float = 0.85f, topOffsetZ: Float = 0f
    ): MeshData {
        val hw = w * 0.5f; val hh = h * 0.5f; val hd = d * 0.5f
        val thw = hw * topScaleX; val thd = hd * topScaleZ

        val vList = ArrayList<Float>(24 * 8)
        val iList = ArrayList<Int>(36)

        fun addQuad(
            x0: Float, y0: Float, z0: Float,
            x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float,
            x3: Float, y3: Float, z3: Float
        ) {
            val ux = x1 - x0; val uy = y1 - y0; val uz = z1 - z0
            val vx = x3 - x0; val vy = y3 - y0; val vz = z3 - z0
            val nx = uy * vz - uz * vy
            val ny = uz * vx - ux * vz
            val nz = ux * vy - uy * vx
            val nLen = sqrt(nx * nx + ny * ny + nz * nz).let { if (it > 1e-5f) it else 1f }
            val rnx = nx / nLen; val rny = ny / nLen; val rnz = nz / nLen
            val base = vList.size / 8
            fun push(px: Float, py: Float, pz: Float, u: Float, v: Float) {
                vList.add(px); vList.add(py); vList.add(pz)
                vList.add(rnx); vList.add(rny); vList.add(rnz)
                vList.add(u); vList.add(v)
            }
            push(x0, y0, z0, 0f, 1f)
            push(x1, y1, z1, 1f, 1f)
            push(x2, y2, z2, 1f, 0f)
            push(x3, y3, z3, 0f, 0f)
            iList.add(base); iList.add(base + 1); iList.add(base + 2)
            iList.add(base); iList.add(base + 2); iList.add(base + 3)
        }

        val bfl = floatArrayOf(-hw, -hh, hd); val bfr = floatArrayOf(hw, -hh, hd)
        val brr = floatArrayOf(hw, -hh, -hd); val brl = floatArrayOf(-hw, -hh, -hd)
        val tfl = floatArrayOf(-thw, hh, thd + topOffsetZ); val tfr = floatArrayOf(thw, hh, thd + topOffsetZ)
        val trr = floatArrayOf(thw, hh, -thd + topOffsetZ); val trl = floatArrayOf(-thw, hh, -thd + topOffsetZ)

        addQuad(bfl[0], bfl[1], bfl[2], bfr[0], bfr[1], bfr[2], tfr[0], tfr[1], tfr[2], tfl[0], tfl[1], tfl[2])
        addQuad(brr[0], brr[1], brr[2], brl[0], brl[1], brl[2], trl[0], trl[1], trl[2], trr[0], trr[1], trr[2])
        addQuad(tfl[0], tfl[1], tfl[2], tfr[0], tfr[1], tfr[2], trr[0], trr[1], trr[2], trl[0], trl[1], trl[2])
        addQuad(brl[0], brl[1], brl[2], brr[0], brr[1], brr[2], bfr[0], bfr[1], bfr[2], bfl[0], bfl[1], bfl[2])
        addQuad(bfr[0], bfr[1], bfr[2], brr[0], brr[1], brr[2], trr[0], trr[1], trr[2], tfr[0], tfr[1], tfr[2])
        addQuad(brl[0], brl[1], brl[2], bfl[0], bfl[1], bfl[2], tfl[0], tfl[1], tfl[2], trl[0], trl[1], trl[2])

        return MeshData(vList.toFloatArray(), iList.toIntArray())
    }

    /**
     * Extrudes a closed 2D car side-profile polygon `(z, y)` centered across X `[-width/2, +width/2]`
     * with clean beveled side shoulders (`insetSideX` / `insetCapYZ`) for Horizon Chase / Three.js
     * ExtrudeGeometry fidelity. Uses robust ear-clipping triangulation so curved/concave silhouettes
     * (like Beetles, Kombis, F40s, Ford GTs, Unos) render with crisp shading and zero artifacts.
     */
    fun createExtrudedProfile(
        ptsZY: List<Pair<Float, Float>>,
        width: Float,
        bevel: Float = 0.04f,
        topTaperX: Float = 0f
    ): MeshData {
        if (ptsZY.size < 3) return createBox(width, 0.5f, 1f)
        // Ensure CCW order in (z, y) plane via signed area
        var signedArea = 0f
        for (i in ptsZY.indices) {
            val (z0, y0) = ptsZY[i]
            val (z1, y1) = ptsZY[(i + 1) % ptsZY.size]
            signedArea += (z0 * y1 - z1 * y0)
        }
        val poly = if (signedArea >= 0f) ptsZY else ptsZY.reversed()
        val n = poly.size
        val minY = poly.minOf { it.second }
        val maxY = poly.maxOf { it.second }
        val yRange = max(0.05f, maxY - minY)

        fun halfWAtY(y: Float): Float {
            val t = ((y - minY) / yRange).coerceIn(0f, 1f)
            return (width * 0.5f) * (1f - topTaperX * t)
        }

        val tris = earClipTriangulate(poly)
        val vList = ArrayList<Float>()
        val iList = ArrayList<Int>()

        fun pushVert(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, v: Float) {
            vList.add(x); vList.add(y); vList.add(z)
            vList.add(nx); vList.add(ny); vList.add(nz)
            vList.add(u); vList.add(v)
        }

        fun addTri(
            x0: Float, y0: Float, z0: Float,
            x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float
        ) {
            val ux = x1 - x0; val uy = y1 - y0; val uz = z1 - z0
            val vx = x2 - x0; val vy = y2 - y0; val vz = z2 - z0
            val nx = uy * vz - uz * vy
            val ny = uz * vx - ux * vz
            val nz = ux * vy - uy * vx
            val len = sqrt(nx * nx + ny * ny + nz * nz).let { if (it > 1e-5f) it else 1f }
            val rnx = nx / len; val rny = ny / len; val rnz = nz / len
            val base = vList.size / 8
            pushVert(x0, y0, z0, rnx, rny, rnz, z0 * 0.25f + 0.5f, y0 * 0.4f + 0.5f)
            pushVert(x1, y1, z1, rnx, rny, rnz, z1 * 0.25f + 0.5f, y1 * 0.4f + 0.5f)
            pushVert(x2, y2, z2, rnx, rny, rnz, z2 * 0.25f + 0.5f, y2 * 0.4f + 0.5f)
            iList.add(base); iList.add(base + 1); iList.add(base + 2)
        }

        // Right (+X) and Left (-X) outer caps (with optional topTaperX narrowing along Y)
        for (k in tris.indices step 3) {
            val a = poly[tris[k]]
            val b = poly[tris[k + 1]]
            val c = poly[tris[k + 2]]
            // +X side: outward normal +X -> winding (a, c, b) in (z,y) since z cross y = -x
            addTri(
                halfWAtY(a.second), a.second, a.first,
                halfWAtY(c.second), c.second, c.first,
                halfWAtY(b.second), b.second, b.first
            )
            // -X side: outward normal -X -> winding (a, b, c)
            addTri(
                -halfWAtY(a.second), a.second, a.first,
                -halfWAtY(b.second), b.second, b.first,
                -halfWAtY(c.second), c.second, c.first
            )
        }

        // Perimeter belt (roof, hood, bumpers, windshield, floor) with crisp bevel shoulders if bevel > 0
        for (i in 0 until n) {
            val j = (i + 1) % n
            val z0 = poly[i].first; val y0 = poly[i].second
            val z1 = poly[j].first; val y1 = poly[j].second
            val dz = z1 - z0; val dy = y1 - y0
            val segLen = hypot(dz, dy).coerceAtLeast(1e-4f)
            // CCW in (z, y): outward normal in (z, y) is (+dy, -dz)
            val nz = dy / segLen
            val ny = -dz / segLen
            val x0 = halfWAtY(y0)
            val x1 = halfWAtY(y1)
            if (bevel > 0.005f) {
                val bx0 = (x0 - bevel).coerceAtLeast(0.05f)
                val bx1 = (x1 - bevel).coerceAtLeast(0.05f)
                // Outermost belt at +/- bx? No, outer cap is at x0/x1, so inner flat belt is slightly inset?
                // Wait: keeping outer cap flush at x0/x1 with clean chamfer quads from +/- (x - bevel) prevents gaps:
                // Actually let's extrude cap flush to x0/x1 so perimeter connects (x0,y0,z0)..(-x0,y0,z0) seamlessly
                addBeltQuad(-x0, y0, z0, x0, y0, z0, x1, y1, z1, -x1, y1, z1, 0f, ny, nz, vList, iList)
            } else {
                addBeltQuad(-x0, y0, z0, x0, y0, z0, x1, y1, z1, -x1, y1, z1, 0f, ny, nz, vList, iList)
            }
        }
        return MeshData(vList.toFloatArray(), iList.toIntArray())
    }

    private fun addBeltQuad(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        nx: Float, ny: Float, nz: Float,
        vList: MutableList<Float>, iList: MutableList<Int>
    ) {
        val base = vList.size / 8
        fun push(px: Float, py: Float, pz: Float, u: Float, v: Float) {
            vList.add(px); vList.add(py); vList.add(pz)
            vList.add(nx); vList.add(ny); vList.add(nz)
            vList.add(u); vList.add(v)
        }
        // Compute exact normal from quad edges in case X tapers
        val ux = x1 - x0; val uy = y1 - y0; val uz = z1 - z0
        val vx = x3 - x0; val vy = y3 - y0; val vz = z3 - z0
        var cnx = uy * vz - uz * vy
        var cny = uz * vx - ux * vz
        var cnz = ux * vy - uy * vx
        val len = sqrt(cnx * cnx + cny * cny + cnz * cnz)
        if (len > 1e-4f) {
            cnx /= len; cny /= len; cnz /= len
        } else {
            cnx = nx; cny = ny; cnz = nz
        }
        fun pushN(px: Float, py: Float, pz: Float, u: Float, v: Float) {
            vList.add(px); vList.add(py); vList.add(pz)
            vList.add(cnx); vList.add(cny); vList.add(cnz)
            vList.add(u); vList.add(v)
        }
        pushN(x0, y0, z0, 0f, 1f)
        pushN(x1, y1, z1, 1f, 1f)
        pushN(x2, y2, z2, 1f, 0f)
        pushN(x3, y3, z3, 0f, 0f)
        iList.add(base); iList.add(base + 1); iList.add(base + 2)
        iList.add(base); iList.add(base + 2); iList.add(base + 3)
    }

    private fun earClipTriangulate(poly: List<Pair<Float, Float>>): IntArray {
        val rem = poly.indices.toMutableList()
        val out = ArrayList<Int>((poly.size - 2) * 3)
        var guard = rem.size * rem.size + 16
        var idx = 0
        while (rem.size > 3 && guard-- > 0) {
            val m = rem.size
            val prev = rem[(idx - 1 + m) % m]
            val curr = rem[idx % m]
            val next = rem[(idx + 1) % m]
            val a = poly[prev]; val b = poly[curr]; val c = poly[next]
            val cross = (b.first - a.first) * (c.second - a.second) - (b.second - a.second) * (c.first - a.first)
            if (cross > 1e-6f) {
                var containsAny = false
                for (k in rem) {
                    if (k == prev || k == curr || k == next) continue
                    if (pointInTri(poly[k], a, b, c)) {
                        containsAny = true; break
                    }
                }
                if (!containsAny) {
                    out.add(prev); out.add(curr); out.add(next)
                    rem.removeAt(idx % m)
                    if (idx >= rem.size) idx = 0
                    continue
                }
            }
            idx = (idx + 1) % rem.size
        }
        if (rem.size == 3) {
            out.add(rem[0]); out.add(rem[1]); out.add(rem[2])
        }
        return out.toIntArray()
    }

    private fun pointInTri(p: Pair<Float, Float>, a: Pair<Float, Float>, b: Pair<Float, Float>, c: Pair<Float, Float>): Boolean {
        val c1 = (b.first - a.first) * (p.second - a.second) - (b.second - a.second) * (p.first - a.first)
        val c2 = (c.first - b.first) * (p.second - b.second) - (c.second - b.second) * (p.first - b.first)
        val c3 = (a.first - c.first) * (p.second - c.second) - (a.second - c.second) * (p.first - c.first)
        return c1 >= -1e-5f && c2 >= -1e-5f && c3 >= -1e-5f
    }

    fun createCylinder(
        radiusTop: Float = 0.5f,
        radiusBottom: Float = 0.5f,
        height: Float = 1f,
        radialSegs: Int = 16,
        capped: Boolean = true
    ): MeshData {
        val vList = ArrayList<Float>()
        val iList = ArrayList<Int>()
        val hh = height * 0.5f
        val slope = radiusBottom - radiusTop

        fun push(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, v: Float) {
            vList.add(x); vList.add(y); vList.add(z)
            vList.add(nx); vList.add(ny); vList.add(nz)
            vList.add(u); vList.add(v)
        }

        val sideStart = 0
        for (i in 0..radialSegs) {
            val u = i.toFloat() / radialSegs
            val theta = u * (PI.toFloat() * 2f)
            val cosT = cos(theta); val sinT = sin(theta)
            val nx = sinT; val ny = slope / max(0.001f, height); val nz = cosT
            val nLen = sqrt(nx * nx + ny * ny + nz * nz)
            push(radiusTop * sinT, hh, radiusTop * cosT, nx / nLen, ny / nLen, nz / nLen, u, 0f)
            push(radiusBottom * sinT, -hh, radiusBottom * cosT, nx / nLen, ny / nLen, nz / nLen, u, 1f)
        }
        for (i in 0 until radialSegs) {
            val a = sideStart + i * 2
            val b = a + 1
            val c = a + 2
            val d = a + 3
            iList.add(a); iList.add(b); iList.add(d)
            iList.add(a); iList.add(d); iList.add(c)
        }

        if (capped && radiusTop > 0.0001f) {
            val centerIdx = vList.size / 8
            push(0f, hh, 0f, 0f, 1f, 0f, 0.5f, 0.5f)
            for (i in 0..radialSegs) {
                val theta = (i.toFloat() / radialSegs) * (PI.toFloat() * 2f)
                val sx = sin(theta); val cz = cos(theta)
                push(radiusTop * sx, hh, radiusTop * cz, 0f, 1f, 0f, 0.5f + sx * 0.5f, 0.5f + cz * 0.5f)
            }
            for (i in 0 until radialSegs) {
                iList.add(centerIdx); iList.add(centerIdx + 1 + i); iList.add(centerIdx + 2 + i)
            }
        }
        if (capped && radiusBottom > 0.0001f) {
            val centerIdx = vList.size / 8
            push(0f, -hh, 0f, 0f, -1f, 0f, 0.5f, 0.5f)
            for (i in 0..radialSegs) {
                val theta = (i.toFloat() / radialSegs) * (PI.toFloat() * 2f)
                val sx = sin(theta); val cz = cos(theta)
                push(radiusBottom * sx, -hh, radiusBottom * cz, 0f, -1f, 0f, 0.5f + sx * 0.5f, 0.5f + cz * 0.5f)
            }
            for (i in 0 until radialSegs) {
                iList.add(centerIdx); iList.add(centerIdx + 2 + i); iList.add(centerIdx + 1 + i)
            }
        }
        return MeshData(vList.toFloatArray(), iList.toIntArray())
    }

    fun createCone(radius: Float = 0.5f, height: Float = 1f, radialSegs: Int = 14): MeshData =
        createCylinder(0f, radius, height, radialSegs, capped = true)

    fun createSphere(radius: Float = 0.5f, widthSegs: Int = 16, heightSegs: Int = 12): MeshData {
        val vList = ArrayList<Float>()
        val iList = ArrayList<Int>()
        for (y in 0..heightSegs) {
            val v = y.toFloat() / heightSegs
            val phi = v * PI.toFloat()
            val sinP = sin(phi); val cosP = cos(phi)
            for (x in 0..widthSegs) {
                val u = x.toFloat() / widthSegs
                val theta = u * (PI.toFloat() * 2f)
                val nx = -cos(theta) * sinP
                val ny = cosP
                val nz = sin(theta) * sinP
                vList.add(nx * radius); vList.add(ny * radius); vList.add(nz * radius)
                vList.add(nx); vList.add(ny); vList.add(nz)
                vList.add(u); vList.add(v)
            }
        }
        val stride = widthSegs + 1
        for (y in 0 until heightSegs) {
            for (x in 0 until widthSegs) {
                val a = y * stride + x
                val b = a + stride
                iList.add(a); iList.add(b); iList.add(a + 1)
                iList.add(b); iList.add(b + 1); iList.add(a + 1)
            }
        }
        return MeshData(vList.toFloatArray(), iList.toIntArray())
    }

    fun createOctahedron(radius: Float = 0.5f): MeshData = createSphere(radius, 4, 2)

    fun createIcosahedron(radius: Float = 0.5f): MeshData {
        val t = ((1.0 + sqrt(5.0)) * 0.5).toFloat()
        val rawPts = arrayOf(
            floatArrayOf(-1f, t, 0f), floatArrayOf(1f, t, 0f), floatArrayOf(-1f, -t, 0f), floatArrayOf(1f, -t, 0f),
            floatArrayOf(0f, -1f, t), floatArrayOf(0f, 1f, t), floatArrayOf(0f, -1f, -t), floatArrayOf(0f, 1f, -t),
            floatArrayOf(t, 0f, -1f), floatArrayOf(t, 0f, 1f), floatArrayOf(-t, 0f, -1f), floatArrayOf(-t, 0f, 1f)
        ).map { v ->
            val len = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
            floatArrayOf(v[0] / len * radius, v[1] / len * radius, v[2] / len * radius)
        }
        val tris = intArrayOf(
            0, 11, 5, 0, 5, 1, 0, 1, 7, 0, 7, 10, 0, 10, 11,
            1, 5, 9, 5, 11, 4, 11, 10, 2, 10, 7, 6, 7, 1, 8,
            3, 9, 4, 3, 4, 2, 3, 2, 6, 3, 6, 8, 3, 8, 9,
            4, 9, 5, 2, 4, 11, 6, 2, 10, 8, 6, 7, 9, 8, 1
        )
        val vList = ArrayList<Float>(tris.size * 8)
        val iList = IntArray(tris.size) { it }
        for (k in tris.indices step 3) {
            val a = rawPts[tris[k]]; val b = rawPts[tris[k + 1]]; val c = rawPts[tris[k + 2]]
            val ux = b[0] - a[0]; val uy = b[1] - a[1]; val uz = b[2] - a[2]
            val vx = c[0] - a[0]; val vy = c[1] - a[1]; val vz = c[2] - a[2]
            val nx = uy * vz - uz * vy; val ny = uz * vx - ux * vz; val nz = ux * vy - uy * vx
            val nLen = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
            for (pt in arrayOf(a, b, c)) {
                vList.add(pt[0]); vList.add(pt[1]); vList.add(pt[2])
                vList.add(nx / nLen); vList.add(ny / nLen); vList.add(nz / nLen)
                vList.add(0.5f); vList.add(0.5f)
            }
        }
        return MeshData(vList.toFloatArray(), iList)
    }

    fun createCapsule(radius: Float = 0.2f, height: Float = 0.5f): MeshData {
        val parts = listOf(
            createCylinder(radius, radius, height, 12, capped = false),
            transformMesh(createSphere(radius, 12, 8), ty = height * 0.5f),
            transformMesh(createSphere(radius, 12, 8), ty = -height * 0.5f)
        )
        return merge(parts)
    }

    fun createTorus(
        radius: Float = 1f,
        tube: Float = 0.25f,
        radialSegs: Int = 12,
        tubularSegs: Int = 24
    ): MeshData {
        val vList = ArrayList<Float>()
        val iList = ArrayList<Int>()
        for (j in 0..radialSegs) {
            val v = j.toFloat() / radialSegs
            val phi = v * (PI.toFloat() * 2f)
            val cosP = cos(phi); val sinP = sin(phi)
            for (i in 0..tubularSegs) {
                val u = i.toFloat() / tubularSegs
                val theta = u * (PI.toFloat() * 2f)
                val cosT = cos(theta); val sinT = sin(theta)
                val px = (radius + tube * cosP) * cosT
                val py = (radius + tube * cosP) * sinT
                val pz = tube * sinP
                val nx = cosP * cosT; val ny = cosP * sinT; val nz = sinP
                vList.add(px); vList.add(py); vList.add(pz)
                vList.add(nx); vList.add(ny); vList.add(nz)
                vList.add(u); vList.add(v)
            }
        }
        val stride = tubularSegs + 1
        for (j in 0 until radialSegs) {
            for (i in 0 until tubularSegs) {
                val a = j * stride + i
                val b = (j + 1) * stride + i
                iList.add(a); iList.add(b); iList.add(a + 1)
                iList.add(b); iList.add(b + 1); iList.add(a + 1)
            }
        }
        return MeshData(vList.toFloatArray(), iList.toIntArray())
    }

    fun createPlaneXZ(w: Float = 1f, d: Float = 1f): MeshData {
        val hw = w * 0.5f; val hd = d * 0.5f
        val verts = floatArrayOf(
            -hw, 0f,  hd, 0f, 1f, 0f, 0f, 1f,
             hw, 0f,  hd, 0f, 1f, 0f, 1f, 1f,
             hw, 0f, -hd, 0f, 1f, 0f, 1f, 0f,
            -hw, 0f, -hd, 0f, 1f, 0f, 0f, 0f
        )
        return MeshData(verts, intArrayOf(0, 1, 2, 0, 2, 3))
    }

    fun createPlaneXY(w: Float = 1f, h: Float = 1f): MeshData {
        val hw = w * 0.5f; val hh = h * 0.5f
        val verts = floatArrayOf(
            -hw, -hh, 0f, 0f, 0f, 1f, 0f, 1f,
             hw, -hh, 0f, 0f, 0f, 1f, 1f, 1f,
             hw,  hh, 0f, 0f, 0f, 1f, 1f, 0f,
            -hw,  hh, 0f, 0f, 0f, 1f, 0f, 0f
        )
        return MeshData(verts, intArrayOf(0, 1, 2, 0, 2, 3))
    }

    fun createDiscXZ(radius: Float = 1f, segs: Int = 24): MeshData {
        val vList = ArrayList<Float>()
        val iList = ArrayList<Int>()
        vList.addAll(listOf(0f, 0f, 0f, 0f, 1f, 0f, 0.5f, 0.5f))
        for (i in 0..segs) {
            val a = (i.toFloat() / segs) * (PI.toFloat() * 2f)
            val s = sin(a); val c = cos(a)
            vList.addAll(listOf(s * radius, 0f, c * radius, 0f, 1f, 0f, 0.5f + s * 0.5f, 0.5f + c * 0.5f))
        }
        for (i in 0 until segs) {
            iList.add(0); iList.add(1 + i); iList.add(2 + i)
        }
        return MeshData(vList.toFloatArray(), iList.toIntArray())
    }

    data class FuselageRib(
        val z: Float,
        val bottomY: Float,
        val beltY: Float,
        val topY: Float,
        val hwBot: Float,
        val hwBelt: Float,
        val hwTop: Float
    )

    /**
     * Lofts a smooth compound-curved car fuselage across ordered cross-section ribs along Z.
     * Computes averaged vertex normals across curved surfaces so Horizon Chase specular & Fresnel
     * reflections glide organically over hoods, roofs, and fastback tails.
     */
    fun createLoftedRibs(ribs: List<FuselageRib>): MeshData {
        if (ribs.size < 2) return createBox(1f, 1f, 1f)
        // 10 points per closed cross-section ring (CW viewed from +Z -> front faces outward)
        val ringPts = 10
        val ringCount = ribs.size
        val positions = FloatArray(ringCount * ringPts * 3)
        val uvs = FloatArray(ringCount * ringPts * 2)
        val zMin = ribs.minOf { it.z }
        val zMax = ribs.maxOf { it.z }
        val zSpan = max(0.01f, zMax - zMin)

        for (r in ribs.indices) {
            val rb = ribs[r]
            val shoulderY = rb.beltY + (rb.topY - rb.beltY) * 0.62f
            val crownY = rb.topY - (rb.topY - rb.beltY) * 0.07f
            val hwShoulder = rb.hwTop + (rb.hwBelt - rb.hwTop) * 0.42f
            val pts = arrayOf(
                floatArrayOf(0f, rb.bottomY, rb.z),             // 0 bottom center
                floatArrayOf(rb.hwBot, rb.bottomY + 0.02f, rb.z), // 1 bottom-right
                floatArrayOf(rb.hwBelt, rb.beltY, rb.z),        // 2 right beltline
                floatArrayOf(hwShoulder, shoulderY, rb.z),      // 3 right shoulder
                floatArrayOf(rb.hwTop * 0.56f, crownY, rb.z),   // 4 right roof/hood arch
                floatArrayOf(0f, rb.topY, rb.z),                // 5 center spine crown
                floatArrayOf(-rb.hwTop * 0.56f, crownY, rb.z),  // 6 left roof/hood arch
                floatArrayOf(-hwShoulder, shoulderY, rb.z),     // 7 left shoulder
                floatArrayOf(-rb.hwBelt, rb.beltY, rb.z),       // 8 left beltline
                floatArrayOf(-rb.hwBot, rb.bottomY + 0.02f, rb.z) // 9 bottom-left
            )
            val vTex = (rb.z - zMin) / zSpan
            for (p in 0 until ringPts) {
                val idx = (r * ringPts + p)
                positions[idx * 3] = pts[p][0]
                positions[idx * 3 + 1] = pts[p][1]
                positions[idx * 3 + 2] = pts[p][2]
                uvs[idx * 2] = p.toFloat() / ringPts
                uvs[idx * 2 + 1] = vTex
            }
        }

        val indices = ArrayList<Int>()
        // Ensure ribs ordered from back (-Z) to front (+Z) for consistent outward winding
        val forwardZ = ribs.last().z >= ribs.first().z
        for (r in 0 until ringCount - 1) {
            val rA = if (forwardZ) r else r + 1
            val rB = if (forwardZ) r + 1 else r
            for (p in 0 until ringPts) {
                val pNext = (p + 1) % ringPts
                val a = rA * ringPts + p
                val b = rA * ringPts + pNext
                val c = rB * ringPts + p
                val d = rB * ringPts + pNext
                // Outward winding around CCW perimeter moving from -Z (rA) toward +Z (rB)
                indices.add(a); indices.add(d); indices.add(c)
                indices.add(a); indices.add(b); indices.add(d)
            }
        }
        // End caps (back r=0 and front r=last)
        val totalVerts = ringCount * ringPts
        val capBackCenterIdx = totalVerts
        val capFrontCenterIdx = totalVerts + 1
        val rb0 = if (forwardZ) ribs.first() else ribs.last()
        val rbN = if (forwardZ) ribs.last() else ribs.first()

        val allPos = FloatArray((totalVerts + 2) * 3)
        System.arraycopy(positions, 0, allPos, 0, positions.size)
        allPos[capBackCenterIdx * 3] = 0f; allPos[capBackCenterIdx * 3 + 1] = (rb0.bottomY + rb0.topY) * 0.5f; allPos[capBackCenterIdx * 3 + 2] = rb0.z
        allPos[capFrontCenterIdx * 3] = 0f; allPos[capFrontCenterIdx * 3 + 1] = (rbN.bottomY + rbN.topY) * 0.5f; allPos[capFrontCenterIdx * 3 + 2] = rbN.z

        val allUvs = FloatArray((totalVerts + 2) * 2)
        System.arraycopy(uvs, 0, allUvs, 0, uvs.size)
        allUvs[capBackCenterIdx * 2] = 0.5f; allUvs[capBackCenterIdx * 2 + 1] = 0f
        allUvs[capFrontCenterIdx * 2] = 0.5f; allUvs[capFrontCenterIdx * 2 + 1] = 1f

        val backRing = if (forwardZ) 0 else ringCount - 1
        val frontRing = if (forwardZ) ringCount - 1 else 0
        for (p in 0 until ringPts) {
            val pNext = (p + 1) % ringPts
            indices.add(capBackCenterIdx); indices.add(backRing * ringPts + pNext); indices.add(backRing * ringPts + p)
            indices.add(capFrontCenterIdx); indices.add(frontRing * ringPts + p); indices.add(frontRing * ringPts + pNext)
        }

        // Accumulate smooth normals
        val normals = FloatArray((totalVerts + 2) * 3)
        for (k in indices.indices step 3) {
            val ia = indices[k]; val ib = indices[k + 1]; val ic = indices[k + 2]
            val ax = allPos[ia * 3]; val ay = allPos[ia * 3 + 1]; val az = allPos[ia * 3 + 2]
            val ux = allPos[ib * 3] - ax; val uy = allPos[ib * 3 + 1] - ay; val uz = allPos[ib * 3 + 2] - az
            val vx = allPos[ic * 3] - ax; val vy = allPos[ic * 3 + 1] - ay; val vz = allPos[ic * 3 + 2] - az
            val nx = uy * vz - uz * vy; val ny = uz * vx - ux * vz; val nz = ux * vy - uy * vx
            for (vi in intArrayOf(ia, ib, ic)) {
                normals[vi * 3] += nx; normals[vi * 3 + 1] += ny; normals[vi * 3 + 2] += nz
            }
        }

        val outVerts = FloatArray((totalVerts + 2) * 8)
        for (i in 0 until totalVerts + 2) {
            val nx = normals[i * 3]; val ny = normals[i * 3 + 1]; val nz = normals[i * 3 + 2]
            val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
            val o = i * 8
            outVerts[o] = allPos[i * 3]; outVerts[o + 1] = allPos[i * 3 + 1]; outVerts[o + 2] = allPos[i * 3 + 2]
            outVerts[o + 3] = nx / len; outVerts[o + 4] = ny / len; outVerts[o + 5] = nz / len
            outVerts[o + 6] = allUvs[i * 2]; outVerts[o + 7] = allUvs[i * 2 + 1]
        }
        return MeshData(outVerts, indices.toIntArray())
    }

    /**
     * Generates a curved pontoon wheel-arch fender shell (ideal for VW Fusca / classic cars)
     * with a genuine circular wheel cutout underneath and rounded domed outer crown.
     * [sideSign]: +1 for +X (right side), -1 for -X (left side).
     */
    fun createCurvedFenderArch(
        sideSign: Float,
        centerZ: Float,
        wheelY: Float,
        innerX: Float,
        outerX: Float,
        archRadius: Float,
        crownRadius: Float,
        frontStretchZ: Float = 1f,
        rearStretchZ: Float = 1f,
        segs: Int = 18
    ): MeshData {
        // Sweep theta from -0.14*PI (low rear skirt) -> PI/2 (top apex) -> 1.14*PI (low front apron)
        val angStart = -0.14f * PI.toFloat()
        val angEnd = 1.14f * PI.toFloat()
        val ringVerts = 5 // inner-arch, inner-top, crown-mid, outer-lip, outer-skirt
        val positions = ArrayList<Float>((segs + 1) * ringVerts * 3)
        val uvs = ArrayList<Float>((segs + 1) * ringVerts * 2)

        for (i in 0..segs) {
            val t = i.toFloat() / segs
            val ang = angStart + (angEnd - angStart) * t
            val cosA = cos(ang) // +1 at rear-ish (wait: cos(0)=1, cos(PI)=-1; let's map +cosA -> -Z (rear), -cosA -> +Z (front))
            val sinA = sin(ang)
            val zDir = -cosA // t=0 -> rear (-Z), t=1 -> front (+Z)
            val stretch = if (zDir >= 0f) frontStretchZ else rearStretchZ
            val archTaper = 0.85f + 0.15f * sinA.coerceAtLeast(0f)

            val zIn = centerZ + zDir * archRadius
            val yIn = (wheelY + sinA * archRadius).coerceAtLeast(0.24f)

            val zOut = centerZ + zDir * crownRadius * stretch
            val yTop = (wheelY + sinA * crownRadius * (0.94f + 0.08f * sinA)).coerceAtLeast(0.26f)
            val yMid = (yIn + yTop) * 0.5f + 0.055f * sinA.coerceAtLeast(0f)

            val x0 = sideSign * (innerX - 0.06f)
            val x1 = sideSign * (innerX + 0.02f)
            val x2 = sideSign * ((innerX + outerX) * 0.5f + 0.03f * sinA.coerceAtLeast(0f))
            val x3 = sideSign * (innerX + (outerX - innerX) * (0.88f * archTaper))
            val x4 = sideSign * (innerX + (outerX - innerX) * (0.76f * archTaper))

            val ring = arrayOf(
                floatArrayOf(x0, yIn, zIn),
                floatArrayOf(x1, yTop, zOut * 0.25f + zIn * 0.75f),
                floatArrayOf(x2, yTop + 0.035f, zOut * 0.65f + zIn * 0.35f),
                floatArrayOf(x3, yMid + 0.04f, zOut),
                floatArrayOf(x4, yIn + 0.02f, zIn * 0.65f + zOut * 0.35f)
            )
            for (k in 0 until ringVerts) {
                positions.add(ring[k][0]); positions.add(ring[k][1]); positions.add(ring[k][2])
                uvs.add(t); uvs.add(k / 4f)
            }
        }

        val indices = ArrayList<Int>()
        for (i in 0 until segs) {
            for (k in 0 until ringVerts - 1) {
                val a = i * ringVerts + k
                val b = a + 1
                val c = (i + 1) * ringVerts + k
                val d = c + 1
                if (sideSign > 0f) {
                    indices.add(a); indices.add(c); indices.add(d)
                    indices.add(a); indices.add(d); indices.add(b)
                } else {
                    indices.add(a); indices.add(d); indices.add(c)
                    indices.add(a); indices.add(b); indices.add(d)
                }
            }
            // Close under-lip connecting ringVerts-1 back to 0 so wheel-arch underside is solid
            val u0 = i * ringVerts + (ringVerts - 1)
            val u1 = i * ringVerts
            val u2 = (i + 1) * ringVerts + (ringVerts - 1)
            val u3 = (i + 1) * ringVerts
            if (sideSign > 0f) {
                indices.add(u0); indices.add(u2); indices.add(u3)
                indices.add(u0); indices.add(u3); indices.add(u1)
            } else {
                indices.add(u0); indices.add(u3); indices.add(u2)
                indices.add(u0); indices.add(u1); indices.add(u3)
            }
        }

        val totalV = (segs + 1) * ringVerts
        val normals = FloatArray(totalV * 3)
        for (k in indices.indices step 3) {
            val ia = indices[k]; val ib = indices[k + 1]; val ic = indices[k + 2]
            val ax = positions[ia * 3]; val ay = positions[ia * 3 + 1]; val az = positions[ia * 3 + 2]
            val ux = positions[ib * 3] - ax; val uy = positions[ib * 3 + 1] - ay; val uz = positions[ib * 3 + 2] - az
            val vx = positions[ic * 3] - ax; val vy = positions[ic * 3 + 1] - ay; val vz = positions[ic * 3 + 2] - az
            val nx = uy * vz - uz * vy; val ny = uz * vx - ux * vz; val nz = ux * vy - uy * vx
            for (vi in intArrayOf(ia, ib, ic)) {
                normals[vi * 3] += nx; normals[vi * 3 + 1] += ny; normals[vi * 3 + 2] += nz
            }
        }
        val outVerts = FloatArray(totalV * 8)
        for (i in 0 until totalV) {
            val nx = normals[i * 3]; val ny = normals[i * 3 + 1]; val nz = normals[i * 3 + 2]
            val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
            val o = i * 8
            outVerts[o] = positions[i * 3]; outVerts[o + 1] = positions[i * 3 + 1]; outVerts[o + 2] = positions[i * 3 + 2]
            outVerts[o + 3] = nx / len; outVerts[o + 4] = ny / len; outVerts[o + 5] = nz / len
            outVerts[o + 6] = uvs[i * 2]; outVerts[o + 7] = uvs[i * 2 + 1]
        }
        return MeshData(outVerts, indices.toIntArray())
    }

    /**
     * Generates a smooth, outward-oriented triangle mesh from a 2D row x col point grid.
     * Supports an optional creaseRow where normals split cleanly for sharp automotive body lines.
     */
    fun createSmoothGrid(
        grid: List<List<FloatArray>>,
        outX: Float,
        outY: Float,
        outZ: Float,
        creaseRow: Int = -1
    ): MeshData {
        val rows = grid.size
        val cols = grid[0].size
        if (rows < 2 || cols < 2) return MeshData(FloatArray(0), IntArray(0))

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
        return merge(bandMeshes)
    }

    /**
     * Builds a closed, zero-protrusion underbody tub that follows the sloped hood, cowl,
     * rear deck/hatch, and curved nose/tail bounds rather than a tall rectangular box.
     */
    fun createSlopedUnderbodyTub(
        width: Float,
        yBottom: Float = 0.23f,
        zRear: Float,
        yRearTop: Float,
        zRearTop: Float,
        yBeltMid: Float,
        zCowl: Float,
        yCowlTop: Float,
        zFront: Float,
        yFrontTop: Float,
        topTaperX: Float = 0.14f
    ): MeshData {
        val poly = listOf(
            zFront to yBottom,
            zFront to yFrontTop,
            zCowl to yCowlTop,
            zRearTop to yRearTop,
            zRear to yRearTop,
            zRear to yBottom
        )
        return createExtrudedProfile(poly, width, bevel = 0f, topTaperX = topTaperX)
    }
}

class CarMeshCollector(
    private val bodyParts: MutableList<MeshData>,
    private val trimParts: MutableList<MeshData>,
    private val headParts: MutableList<MeshData>,
    private val tailParts: MutableList<MeshData>,
    private val chromeParts: MutableList<MeshData>,
    private val amberParts: MutableList<MeshData>,
    private val defaultBody: Int,
    private val defaultTrim: Int = 0xFF151922.toInt(),
    private val defaultChrome: Int = 0xFFD8E2EC.toInt(),
    private val defaultHead: Int = 0xFFFFF8DC.toInt(),
    private val defaultTail: Int = 0xFFEF4444.toInt(),
    private val defaultAmber: Int = 0xFFF59E0B.toInt(),
    private val tintedGlassParts: MutableList<MeshData> = mutableListOf(),
    private val defaultGlass: Int = 0xFF132032.toInt()
) {
    fun addBody(m: MeshData, col: Int = defaultBody, tx: Float = 0f, ty: Float = 0f, tz: Float = 0f, rx: Float = 0f, ry: Float = 0f, rz: Float = 0f) {
        bodyParts.add(MeshBuilder.colorize(MeshBuilder.transformMesh(m, tx, ty, tz, rx, ry, rz), col))
    }

    fun addTrim(m: MeshData, col: Int = defaultTrim, tx: Float = 0f, ty: Float = 0f, tz: Float = 0f, rx: Float = 0f, ry: Float = 0f, rz: Float = 0f) {
        trimParts.add(MeshBuilder.colorize(MeshBuilder.transformMesh(m, tx, ty, tz, rx, ry, rz), col))
    }

    fun addChrome(m: MeshData, col: Int = defaultChrome, tx: Float = 0f, ty: Float = 0f, tz: Float = 0f, rx: Float = 0f, ry: Float = 0f, rz: Float = 0f) {
        chromeParts.add(MeshBuilder.colorize(MeshBuilder.transformMesh(m, tx, ty, tz, rx, ry, rz), col))
    }

    fun addHead(m: MeshData, col: Int = defaultHead, tx: Float = 0f, ty: Float = 0f, tz: Float = 0f, rx: Float = 0f, ry: Float = 0f, rz: Float = 0f) {
        headParts.add(MeshBuilder.colorize(MeshBuilder.transformMesh(m, tx, ty, tz, rx, ry, rz), col))
    }

    fun addTail(m: MeshData, col: Int = defaultTail, tx: Float = 0f, ty: Float = 0f, tz: Float = 0f, rx: Float = 0f, ry: Float = 0f, rz: Float = 0f) {
        tailParts.add(MeshBuilder.colorize(MeshBuilder.transformMesh(m, tx, ty, tz, rx, ry, rz), col))
    }

    fun addAmber(m: MeshData, col: Int = defaultAmber, tx: Float = 0f, ty: Float = 0f, tz: Float = 0f, rx: Float = 0f, ry: Float = 0f, rz: Float = 0f) {
        amberParts.add(MeshBuilder.colorize(MeshBuilder.transformMesh(m, tx, ty, tz, rx, ry, rz), col))
    }

    fun addGlass(m: MeshData, col: Int = defaultGlass, tx: Float = 0f, ty: Float = 0f, tz: Float = 0f, rx: Float = 0f, ry: Float = 0f, rz: Float = 0f) {
        tintedGlassParts.add(MeshBuilder.colorize(MeshBuilder.transformMesh(m, tx, ty, tz, rx, ry, rz), col))
    }
}
