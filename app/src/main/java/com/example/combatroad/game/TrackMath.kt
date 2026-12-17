package com.example.combatroad.game

import com.example.combatroad.model.*
import kotlin.math.*

data class BuildTrackOptions(
    val viaductZones: List<TrackZoneRange> = emptyList(),
    val tunnelZones: List<TrackZoneRange> = emptyList(),
    val loopZones: List<TrackLoopZone> = emptyList(),
    val seedKey: String = "",
    val isPointToPoint: Boolean = false,
    val includeStrategicBoostArrows: Boolean = false
)

object TrackMath {

    private fun catmullRom(p0: Float, p1: Float, p2: Float, p3: Float, t: Float): Float {
        val t2 = t * t
        val t3 = t2 * t
        return 0.5f * (
            2f * p1 +
                (-p0 + p2) * t +
                (2f * p0 - 5f * p1 + 4f * p2 - p3) * t2 +
                (-p0 + 3f * p1 - 3f * p2 + p3) * t3
            )
    }

    fun getFinishProgress(track: BuiltTrack): Float = if (track.isPointToPoint) 0.9f else 1.0f

    fun getP2PStartArchIdx(sampleCount: Int): Int = min(max(4, sampleCount - 10), 42)

    fun getP2PFinishArchIdx(sampleCount: Int): Int {
        val startArchIdx = getP2PStartArchIdx(sampleCount)
        return max(startArchIdx + 10, ((sampleCount - 1) * 0.9f).roundToInt())
    }

    private data class DenseTrackPt(
        val x: Float, val y: Float, val z: Float,
        val isLoop: Boolean, val loopU: Float,
        val loopTx: Float, val loopTz: Float
    )

    fun buildTrackData(
        controlPoints: List<TrackControlPoint>,
        roadWidth: Float,
        sampleCount: Int = 360,
        options: BuildTrackOptions = BuildTrackOptions()
    ): BuiltTrack {
        val n = controlPoints.size
        require(n >= 3) { "Track requires at least 3 control points" }

        val isPointToPoint = options.isPointToPoint
        val denseCount = sampleCount * 4
        val densePts = ArrayList<DenseTrackPt>(denseCount + 64)

        if (isPointToPoint) {
            val denom = max(1, denseCount - 1).toFloat()
            for (i in 0 until denseCount) {
                val u = (i / denom) * (n - 1)
                val seg = min(n - 2, floor(u).toInt())
                val localT = u - seg
                val p0 = controlPoints[max(0, seg - 1)]
                val p1 = controlPoints[seg]
                val p2 = controlPoints[seg + 1]
                val p3 = controlPoints[min(n - 1, seg + 2)]
                densePts.add(
                    DenseTrackPt(
                        catmullRom(p0.x, p1.x, p2.x, p3.x, localT),
                        catmullRom(p0.y, p1.y, p2.y, p3.y, localT),
                        catmullRom(p0.z, p1.z, p2.z, p3.z, localT),
                        false, 0f, 0f, 1f
                    )
                )
            }
        } else if (options.loopZones.isNotEmpty()) {
            val loopSegMap = mutableMapOf<Int, TrackLoopZone>()
            for (lz in options.loopZones) {
                val raw = lz.anchorSegmentIndex ?: (((lz.start + lz.end) * 0.5f) * n).roundToInt()
                val segIdx = ((raw % n) + n) % n
                loopSegMap[segIdx] = lz
            }
            val baseSegSteps = max(18, (denseCount.toFloat() / n).roundToInt())
            val loopSegSteps = max(260, (denseCount * 0.22f).roundToInt())

            for (seg in 0 until n) {
                val lz = loopSegMap[seg]
                if (lz != null) {
                    val pPrev = controlPoints[(seg - 1 + n) % n]
                    val p0 = controlPoints[seg]
                    val p1 = controlPoints[(seg + 1) % n]
                    val pNext = controlPoints[(seg + 2) % n]
                    val e0x = p0.x - pPrev.x
                    val e0z = p0.z - pPrev.z
                    val e0Len = hypot(e0x, e0z).let { if (it > 1e-4f) it else 1f }
                    val t0x = e0x / e0Len
                    val t0z = e0z / e0Len

                    val e1x = pNext.x - p1.x
                    val e1z = pNext.z - p1.z
                    val e1Len = hypot(e1x, e1z).let { if (it > 1e-4f) it else 1f }
                    val t1x = e1x / e1Len
                    val t1z = e1z / e1Len

                    val radius = lz.radius
                    for (k in 0 until loopSegSteps) {
                        val u = k.toFloat() / loopSegSteps
                        val theta = (PI * 2.0 * u).toFloat()
                        val sHerm = u - sin(theta) / (PI.toFloat() * 2f)
                        val mixX = t0x * (1f - sHerm) + t1x * sHerm
                        val mixZ = t0z * (1f - sHerm) + t1z * sHerm
                        val mixLen = hypot(mixX, mixZ).let { if (it > 1e-4f) it else 1f }
                        val txL = mixX / mixLen
                        val tzL = mixZ / mixLen
                        val bx = p0.x + (p1.x - p0.x) * sHerm
                        val by = p0.y + (p1.y - p0.y) * sHerm
                        val bz = p0.z + (p1.z - p0.z) * sHerm
                        densePts.add(
                            DenseTrackPt(
                                bx + radius * sin(theta) * txL,
                                by + radius * (1f - cos(theta)),
                                bz + radius * sin(theta) * tzL,
                                true, u, txL, tzL
                            )
                        )
                    }
                } else {
                    val rawP0 = controlPoints[(seg - 1 + n) % n]
                    val p1 = controlPoints[seg]
                    val p2 = controlPoints[(seg + 1) % n]
                    val rawP3 = controlPoints[(seg + 2) % n]
                    val p0 = if (loopSegMap.containsKey((seg - 1 + n) % n)) {
                        TrackControlPoint(2f * p1.x - p2.x, 2f * p1.y - p2.y, 2f * p1.z - p2.z)
                    } else rawP0
                    val p3 = if (loopSegMap.containsKey((seg + 1) % n)) {
                        TrackControlPoint(2f * p2.x - p1.x, 2f * p2.y - p1.y, 2f * p2.z - p1.z)
                    } else rawP3
                    for (k in 0 until baseSegSteps) {
                        val localT = k.toFloat() / baseSegSteps
                        densePts.add(
                            DenseTrackPt(
                                catmullRom(p0.x, p1.x, p2.x, p3.x, localT),
                                catmullRom(p0.y, p1.y, p2.y, p3.y, localT),
                                catmullRom(p0.z, p1.z, p2.z, p3.z, localT),
                                false, 0f, 0f, 1f
                            )
                        )
                    }
                }
            }
        } else {
            for (i in 0 until denseCount) {
                val u = (i.toFloat() / denseCount) * n
                val seg = floor(u).toInt() % n
                val localT = u - floor(u)
                val p0 = controlPoints[(seg - 1 + n) % n]
                val p1 = controlPoints[seg]
                val p2 = controlPoints[(seg + 1) % n]
                val p3 = controlPoints[(seg + 2) % n]
                densePts.add(
                    DenseTrackPt(
                        catmullRom(p0.x, p1.x, p2.x, p3.x, localT),
                        catmullRom(p0.y, p1.y, p2.y, p3.y, localT),
                        catmullRom(p0.z, p1.z, p2.z, p3.z, localT),
                        false, 0f, 0f, 1f
                    )
                )
            }
        }

        val totalDense = densePts.size
        val cumLengths = FloatArray(totalDense + 1)
        var totalLength = 0f
        val maxCumIdx = if (isPointToPoint) totalDense - 1 else totalDense
        for (i in 1..maxCumIdx) {
            val prev = densePts[i - 1]
            val curr = if (isPointToPoint) densePts[i] else densePts[i % totalDense]
            val dx = curr.x - prev.x
            val dy = curr.y - prev.y
            val dz = curr.z - prev.z
            totalLength += sqrt(dx * dx + dy * dy + dz * dz)
            cumLengths[i] = totalLength
        }

        val uniformPts = ArrayList<DenseTrackPt>(sampleCount)
        var denseIdx = 0
        val maxDenseIdx = if (isPointToPoint) totalDense - 2 else totalDense - 1
        for (s in 0 until sampleCount) {
            val targetLen = if (isPointToPoint) {
                (s.toFloat() / max(1, sampleCount - 1)) * totalLength
            } else {
                (s.toFloat() / sampleCount) * totalLength
            }
            while (denseIdx < maxDenseIdx && cumLengths[denseIdx + 1] < targetLen) {
                denseIdx++
            }
            val l0 = cumLengths[denseIdx]
            val l1 = cumLengths.getOrElse(denseIdx + 1) { l0 }
            val alpha = if (l1 > l0) (targetLen - l0) / (l1 - l0) else 0f
            val a = densePts[denseIdx]
            val b = if (isPointToPoint) densePts[min(totalDense - 1, denseIdx + 1)]
            else densePts[(denseIdx + 1) % totalDense]
            val isLoop = a.isLoop || b.isLoop
            val loopUa = if (a.isLoop) a.loopU else if (b.loopU > 0.5f) 1f else 0f
            val loopUb = if (b.isLoop) b.loopU else if (a.loopU > 0.5f) 1f else 0f
            val txL = if (a.isLoop) a.loopTx else b.loopTx
            val tzL = if (a.isLoop) a.loopTz else b.loopTz
            val bxL = if (b.isLoop) b.loopTx else a.loopTx
            val bzL = if (b.isLoop) b.loopTz else a.loopTz
            val mTx = txL + (bxL - txL) * alpha
            val mTz = tzL + (bzL - tzL) * alpha
            val mLen = hypot(mTx, mTz).let { if (it > 1e-4f) it else 1f }
            uniformPts.add(
                DenseTrackPt(
                    a.x + (b.x - a.x) * alpha,
                    a.y + (b.y - a.y) * alpha,
                    a.z + (b.z - a.z) * alpha,
                    isLoop,
                    loopUa + (loopUb - loopUa) * alpha,
                    mTx / mLen,
                    mTz / mLen
                )
            )
        }

        val samples = ArrayList<TrackSample>(sampleCount)
        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minZ = Float.POSITIVE_INFINITY
        var maxZ = Float.NEGATIVE_INFINITY

        val segDenom = if (isPointToPoint) max(1, sampleCount - 1) else sampleCount
        val segLen = (totalLength / segDenom).let { if (it > 1e-4f) it else 1f }

        for (i in 0 until sampleCount) {
            val prev = if (isPointToPoint) uniformPts[max(0, i - 1)] else uniformPts[(i - 1 + sampleCount) % sampleCount]
            val curr = uniformPts[i]
            val next = if (isPointToPoint) uniformPts[min(sampleCount - 1, i + 1)] else uniformPts[(i + 1) % sampleCount]

            val dx = next.x - prev.x
            val dy = next.y - prev.y
            val dz = next.z - prev.z
            val len = sqrt(dx * dx + dy * dy + dz * dz).let { if (it > 1e-4f) it else 1f }
            val tx = dx / len
            val ty = dy / len
            val tz = dz / len

            var ux = 0f
            var uy = 1f
            var uz = 0f
            var rx: Float
            var ry = 0f
            var rz: Float

            if (curr.isLoop) {
                val theta = curr.loopU * (PI.toFloat() * 2f)
                val uRawX = -sin(theta) * curr.loopTx
                val uRawY = cos(theta)
                val uRawZ = -sin(theta) * curr.loopTz
                val dotUT = uRawX * tx + uRawY * ty + uRawZ * tz
                val uOrthoX = uRawX - dotUT * tx
                val uOrthoY = uRawY - dotUT * ty
                val uOrthoZ = uRawZ - dotUT * tz
                val uLen = sqrt(uOrthoX * uOrthoX + uOrthoY * uOrthoY + uOrthoZ * uOrthoZ).let { if (it > 1e-4f) it else 1f }
                ux = uOrthoX / uLen
                uy = uOrthoY / uLen
                uz = uOrthoZ / uLen

                val crx = uy * tz - uz * ty
                val cry = uz * tx - ux * tz
                val crz = ux * ty - uy * tx
                val rLen = sqrt(crx * crx + cry * cry + crz * crz).let { if (it > 1e-4f) it else 1f }
                rx = crx / rLen
                ry = cry / rLen
                rz = crz / rLen
            } else {
                val hLen = hypot(dx, dz).let { if (it > 1e-4f) it else 1f }
                val htx = dx / hLen
                val htz = dz / hLen
                rx = htz
                rz = -htx
            }

            val v1x = curr.x - prev.x
            val v1z = curr.z - prev.z
            val v2x = next.x - curr.x
            val v2z = next.z - curr.z
            val crossY = v1x * v2z - v1z * v2x
            val curvature = if (curr.isLoop || (isPointToPoint && (i == 0 || i == sampleCount - 1))) {
                0f
            } else {
                crossY / (segLen * segLen)
            }

            if (curr.x < minX) minX = curr.x
            if (curr.x > maxX) maxX = curr.x
            if (curr.z < minZ) minZ = curr.z
            if (curr.z > maxZ) maxZ = curr.z

            samples.add(
                TrackSample(
                    curr.x, curr.y, curr.z,
                    tx, ty, tz,
                    rx, ry, rz,
                    ux, uy, uz,
                    curr.isLoop,
                    (i.toFloat() / segDenom) * totalLength,
                    curvature
                )
            )
        }

        val builtLoopZones = mutableListOf<TrackZoneRange>()
        var activeLoopStart = -1
        for (i in 0 until sampleCount) {
            if (samples[i].inLoop && activeLoopStart < 0) {
                activeLoopStart = i
            } else if (!samples[i].inLoop && activeLoopStart >= 0) {
                builtLoopZones.add(TrackZoneRange(activeLoopStart.toFloat() / segDenom, (i - 1).toFloat() / segDenom))
                activeLoopStart = -1
            }
        }
        if (activeLoopStart >= 0) {
            builtLoopZones.add(TrackZoneRange(activeLoopStart.toFloat() / segDenom, (sampleCount - 1).toFloat() / segDenom))
        }

        val pillarOffset = roadWidth * 0.5f + 3.2f
        val gantryPillars = mutableListOf<GantryPillar>()
        val p2pStartArchIdx = getP2PStartArchIdx(sampleCount)
        val p2pFinishArchIdx = getP2PFinishArchIdx(sampleCount)
        if (isPointToPoint) {
            for (archIdx in listOf(p2pStartArchIdx, p2pFinishArchIdx)) {
                val archS = samples.getOrNull(archIdx) ?: continue
                gantryPillars.add(GantryPillar(archS.x - archS.rx * pillarOffset, archS.y, archS.z - archS.rz * pillarOffset, 0.9f))
                gantryPillars.add(GantryPillar(archS.x + archS.rx * pillarOffset, archS.y, archS.z + archS.rz * pillarOffset, 0.9f))
            }
        } else {
            val s0 = samples.firstOrNull()
            if (s0 != null) {
                gantryPillars.add(GantryPillar(s0.x - s0.rx * pillarOffset, s0.y, s0.z - s0.rz * pillarOffset, 0.9f))
                gantryPillars.add(GantryPillar(s0.x + s0.rx * pillarOffset, s0.y, s0.z + s0.rz * pillarOffset, 0.9f))
            }
        }

        var seed = 1337L
        for (ch in options.seedKey) {
            seed = (seed * 31L + ch.code.toLong()) % 2147483647L
        }
        fun nextRand(): Float {
            seed = (seed * 16807L) % 2147483647L
            return (seed - 1L).toFloat() / 2147483646f
        }

        fun isTooCloseToOtherSegment(wx: Float, wy: Float, wz: Float, sourceIdx: Int, minClearXZ: Float): Boolean {
            val minClearSq = minClearXZ * minClearXZ
            val idxGap = max(12, (sampleCount * 0.04f).roundToInt())
            for (i in 0 until sampleCount step 2) {
                val dIdx = if (isPointToPoint) abs(i - sourceIdx) else min(abs(i - sourceIdx), sampleCount - abs(i - sourceIdx))
                if (dIdx < idxGap) continue
                val other = samples[i]
                if (abs(other.y - wy) > 8.5f) continue
                val dx = other.x - wx
                val dz = other.z - wz
                if (dx * dx + dz * dz < minClearSq) return true
            }
            return false
        }

        val roadsideObstacles = mutableListOf<RoadsideObstacle>()
        val halfRoad = roadWidth * 0.5f
        val obsCount = min(168, max(72, (totalLength / 26f).roundToInt()))
        for (k in 0 until obsCount) {
            val sIdx = ((k.toFloat() / obsCount) * sampleCount).toInt()
            if (isPointToPoint) {
                if (sIdx <= p2pStartArchIdx + 8 || abs(sIdx - p2pFinishArchIdx) <= 8 || sIdx > sampleCount - 8) continue
            } else if (sIdx < 12 || sIdx > sampleCount - 36) {
                continue
            }
            val prog = sIdx.toFloat() / sampleCount
            if (isProgressInZones(prog, options.tunnelZones)) continue
            val s = samples[sIdx]
            if (s.inLoop) continue
            val inViaduct = isProgressInZones(prog, options.viaductZones)
            val baseYaw = atan2(s.tx, s.tz)

            for (side in intArrayOf(-1, 1)) {
                val rRoll = nextRand()
                if (!inViaduct && rRoll < 0.14f) continue
                val kind = if (inViaduct) {
                    if ((k + (if (side > 0) 1 else 0)) % 3 == 0) RoadsideObstacleKind.BARRIER else RoadsideObstacleKind.PILLAR
                } else {
                    val pick = nextRand()
                    when {
                        pick < 0.34f -> RoadsideObstacleKind.ROCK
                        pick < 0.68f -> RoadsideObstacleKind.BARRIER
                        else -> RoadsideObstacleKind.PILLAR
                    }
                }
                val sideOffset = when (kind) {
                    RoadsideObstacleKind.ROCK -> halfRoad + 3.45f + nextRand() * 0.45f
                    RoadsideObstacleKind.BARRIER -> halfRoad + 3.38f
                    RoadsideObstacleKind.PILLAR -> halfRoad + 3.36f
                }
                val radius = when (kind) {
                    RoadsideObstacleKind.ROCK -> 0.82f
                    RoadsideObstacleKind.BARRIER -> 0.72f
                    RoadsideObstacleKind.PILLAR -> 0.56f
                }
                val rotY = if (kind == RoadsideObstacleKind.ROCK) nextRand() * (PI.toFloat() * 2f) else baseYaw
                val ox = s.x + s.rx * side * sideOffset
                val oz = s.z + s.rz * side * sideOffset
                if (isTooCloseToOtherSegment(ox, s.y, oz, sIdx, halfRoad + 2.2f)) continue
                roadsideObstacles.add(RoadsideObstacle(ox, s.y, oz, rotY, radius, kind))
            }
        }

        // Horizon Chase chevron curve signs
        val curveSigns = mutableListOf<CurveChevronSign>()
        val minPeakGap = max(16, (sampleCount * 0.036f).roundToInt())
        val usedPeakIndices = mutableListOf<Int>()
        val curvatureThreshold = 0.0042f

        fun sampleIdxAt(idx: Int): Int =
            if (isPointToPoint) idx.coerceIn(0, sampleCount - 1) else ((idx % sampleCount) + sampleCount) % sampleCount

        val smoothCurvature = FloatArray(sampleCount) { idx ->
            var acc = 0f
            for (d in -2..2) acc += abs(samples[sampleIdxAt(idx + d)].curvature)
            acc / 5f
        }

        data class Cand(val idx: Int, val mag: Float)
        val candidates = mutableListOf<Cand>()
        val candStart = if (isPointToPoint) 5 else 0
        val candEnd = if (isPointToPoint) sampleCount - 5 else sampleCount
        for (i in candStart until candEnd) {
            val prevM = smoothCurvature[sampleIdxAt(i - 1)]
            val currM = smoothCurvature[i]
            val nextM = smoothCurvature[sampleIdxAt(i + 1)]
            if (currM >= curvatureThreshold && currM >= prevM && currM >= nextM) {
                candidates.add(Cand(i, currM))
            }
        }
        candidates.sortByDescending { it.mag }

        for (cand in candidates) {
            val tooClose = usedPeakIndices.any { u ->
                val diff = abs(cand.idx - u)
                (if (isPointToPoint) diff else min(diff, sampleCount - diff)) < minPeakGap
            }
            if (tooClose) continue
            if (samples[cand.idx].inLoop) continue
            if (isProgressInZones(cand.idx.toFloat() / sampleCount, options.tunnelZones)) continue
            usedPeakIndices.add(cand.idx)

            val prevS = samples[sampleIdxAt(cand.idx - 4)]
            val nextS = samples[sampleIdxAt(cand.idx + 4)]
            val apexS = samples[cand.idx]
            val bx = nextS.tx - prevS.tx
            val bz = nextS.tz - prevS.tz
            val insideDot = bx * apexS.rx + bz * apexS.rz
            val isLeftTurn = insideDot >= 0f
            val outerSide = if (isLeftTurn) -1 else 1
            val turnDir = if (isLeftTurn) -1 else 1

            for (off in intArrayOf(-6, -2, 2)) {
                val idx = sampleIdxAt(cand.idx + off)
                if (isProgressInZones(idx.toFloat() / sampleCount, options.tunnelZones)) continue
                val s = samples[idx]
                val signDist = halfRoad + 3.72f
                val sx = s.x + s.rx * outerSide * signDist
                val sz = s.z + s.rz * outerSide * signDist
                if (isTooCloseToOtherSegment(sx, s.y, sz, idx, halfRoad + 2.4f)) continue
                curveSigns.add(
                    CurveChevronSign(sx, s.y, sz, atan2(-s.tx, -s.tz) + outerSide * 0.14f, turnDir)
                )
            }
        }

        // Strategic Speed Boost Arrows
        val boostArrows = mutableListOf<TrackBoostArrow>()
        if ((isPointToPoint || options.includeStrategicBoostArrows) && sampleCount >= 60) {
            val targetFracs = floatArrayOf(0.16f, 0.34f, 0.52f, 0.69f, 0.83f)
            val laneFracs = floatArrayOf(0f, -0.26f, 0.26f, -0.22f, 0f)
            val minSample = if (isPointToPoint) min(sampleCount - 12, p2pStartArchIdx + 14) else max(14, (sampleCount * 0.08f).roundToInt())
            val maxSample = if (isPointToPoint) max(minSample + 8, p2pFinishArchIdx - 12) else min(sampleCount - 14, (sampleCount * 0.92f).roundToInt())

            for (b in targetFracs.indices) {
                val baseIdx = (targetFracs[b] * (sampleCount - 1)).roundToInt().coerceIn(minSample, maxSample)
                var chosenIdx = baseIdx
                var bestScore = Float.POSITIVE_INFINITY
                val searchSpan = max(8, (sampleCount * 0.045f).roundToInt())
                for (off in -searchSpan..searchSpan) {
                    val candIdx = (baseIdx + off).coerceIn(minSample, maxSample)
                    val candProg = candIdx.toFloat() / max(1, sampleCount - 1)
                    val inTunnel = isProgressInZones(candProg, options.tunnelZones)
                    val inLoop = isProgressInZones(candProg, builtLoopZones)
                    val score = smoothCurvature[candIdx] * 1200f + abs(off) * 0.25f +
                        (if (inTunnel) 500f else 0f) + (if (inLoop) 900f else 0f)
                    if (score < bestScore) {
                        bestScore = score
                        chosenIdx = candIdx
                    }
                }
                val s = samples[chosenIdx]
                val maxLane = max(1.8f, roadWidth * 0.5f - 2.4f)
                val laneOffset = (laneFracs[b] * roadWidth).coerceIn(-maxLane, maxLane)
                boostArrows.add(
                    TrackBoostArrow(
                        id = b,
                        sampleIndex = chosenIdx,
                        progress = chosenIdx.toFloat() / max(1, sampleCount - 1),
                        laneOffset = laneOffset,
                        x = s.x + s.rx * laneOffset,
                        y = s.y,
                        z = s.z + s.rz * laneOffset,
                        tx = s.tx, ty = s.ty, tz = s.tz,
                        rotY = atan2(s.tx, s.tz)
                    )
                )
            }
        }

        if (builtLoopZones.isNotEmpty()) {
            var nextArrowId = boostArrows.size
            for (lz in builtLoopZones) {
                val startSampleIdx = max(2, floor(lz.start * segDenom).toInt())
                val entryIdx = if (isPointToPoint) max(1, startSampleIdx - 2) else (startSampleIdx - 2 + sampleCount) % sampleCount
                val s = samples[entryIdx]
                boostArrows.add(
                    TrackBoostArrow(
                        id = nextArrowId++,
                        sampleIndex = entryIdx,
                        progress = entryIdx.toFloat() / max(1, segDenom),
                        laneOffset = 0f,
                        isLoopEntry = true,
                        widthScale = 4.35f,
                        x = s.x, y = s.y, z = s.z,
                        tx = s.tx, ty = s.ty, tz = s.tz,
                        rotY = atan2(s.tx, s.tz)
                    )
                )
            }
        }

        return BuiltTrack(
            samples = samples,
            totalLength = totalLength,
            roadWidth = roadWidth,
            isPointToPoint = isPointToPoint,
            bounds = TrackBounds2D(minX, maxX, minZ, maxZ),
            gantryPillars = gantryPillars,
            roadsideObstacles = roadsideObstacles,
            curveSigns = curveSigns,
            boostArrows = boostArrows,
            loopZones = builtLoopZones
        )
    }

    fun isProgressInZones(progress: Float, zones: List<TrackZoneRange>): Boolean {
        if (zones.isEmpty()) return false
        val p = if (progress == 1f) 1f else ((progress % 1f) + 1f) % 1f
        for (zone in zones) {
            if (zone.start <= zone.end) {
                if (p in zone.start..zone.end) return true
            } else {
                if (p >= zone.start || p <= zone.end) return true
            }
        }
        return false
    }

    fun isWorldPosInTunnel(
        track: BuiltTrack,
        zones: List<TrackZoneRange>,
        x: Float,
        z: Float,
        hintIndex: Int? = null,
        worldY: Float? = null
    ): Boolean {
        if (zones.isEmpty()) return false
        val proj = projectPointToTrack(track, x, z, hintIndex, worldY)
        if (abs(proj.lateralOffset) > track.roadWidth * 0.5f + 5.6f) return false
        if (worldY != null && abs(worldY - proj.nearestY) > 10.5f) return false
        return isProgressInZones(proj.progress, zones)
    }

    fun projectPointToTrack(
        track: BuiltTrack,
        x: Float,
        z: Float,
        hintIndex: Int? = null,
        y: Float? = null
    ): TrackProjection {
        val samples = track.samples
        val n = samples.size
        val isOpen = track.isPointToPoint
        val use3d = y != null
        val wy = y ?: 0f
        var bestIdx = 0
        var bestDistSq = Float.POSITIVE_INFINITY

        if (hintIndex != null && hintIndex in 0 until n) {
            val window = 22
            for (offset in -window..window) {
                var idx = hintIndex + offset
                if (isOpen) {
                    if (idx < 0 || idx >= n) continue
                } else {
                    idx = (idx + n) % n
                }
                val s = samples[idx]
                val dx = x - s.x
                val dz = z - s.z
                val dy = if (use3d) wy - s.y else 0f
                val dSq = dx * dx + dy * dy + dz * dz
                if (dSq < bestDistSq) {
                    bestDistSq = dSq
                    bestIdx = idx
                }
            }
            if (bestDistSq > track.roadWidth * track.roadWidth * 6f) {
                bestDistSq = Float.POSITIVE_INFINITY
                for (i in 0 until n) {
                    val s = samples[i]
                    val dx = x - s.x
                    val dz = z - s.z
                    val dy = if (use3d) wy - s.y else 0f
                    val dSq = dx * dx + dy * dy + dz * dz
                    if (dSq < bestDistSq) {
                        bestDistSq = dSq
                        bestIdx = i
                    }
                }
            }
        } else {
            for (i in 0 until n) {
                val s = samples[i]
                val dx = x - s.x
                val dz = z - s.z
                val dy = if (use3d) wy - s.y else 0f
                val dSq = dx * dx + dy * dy + dz * dz
                if (dSq < bestDistSq) {
                    bestDistSq = dSq
                    bestIdx = i
                }
            }
        }

        val s = samples[bestIdx]
        val dx = x - s.x
        val dyS = if (use3d) wy - s.y else 0f
        val dz = z - s.z
        val alongOffset = dx * s.tx + dyS * s.ty + dz * s.tz

        val segLen = (track.totalLength / (if (isOpen) max(1, n - 1) else n)).let { if (it > 1e-4f) it else 1f }
        val neighborIdx = if (isOpen) {
            if (alongOffset >= 0f) min(n - 1, bestIdx + 1) else max(0, bestIdx - 1)
        } else {
            if (alongOffset >= 0f) (bestIdx + 1) % n else (bestIdx - 1 + n) % n
        }
        val s2 = samples[neighborIdx]
        val alpha = (abs(alongOffset) / segLen).coerceIn(0f, 1f)

        val nearestX = s.x + (s2.x - s.x) * alpha
        val nearestY = s.y + (s2.y - s.y) * alpha
        val nearestZ = s.z + (s2.z - s.z) * alpha

        val rawTx = s.tx + (s2.tx - s.tx) * alpha
        val rawTy = s.ty + (s2.ty - s.ty) * alpha
        val rawTz = s.tz + (s2.tz - s.tz) * alpha
        val tLen = sqrt(rawTx * rawTx + rawTy * rawTy + rawTz * rawTz).let { if (it > 1e-4f) it else 1f }
        val tx = rawTx / tLen
        val ty = rawTy / tLen
        val tz = rawTz / tLen

        val rawRx = s.rx + (s2.rx - s.rx) * alpha
        val rawRy = s.ry + (s2.ry - s.ry) * alpha
        val rawRz = s.rz + (s2.rz - s.rz) * alpha
        val rLen = sqrt(rawRx * rawRx + rawRy * rawRy + rawRz * rawRz).let { if (it > 1e-4f) it else 1f }
        val rx = rawRx / rLen
        val ry = rawRy / rLen
        val rz = rawRz / rLen

        val rawUx = s.ux + (s2.ux - s.ux) * alpha
        val rawUy = s.uy + (s2.uy - s.uy) * alpha
        val rawUz = s.uz + (s2.uz - s.uz) * alpha
        val uLen = sqrt(rawUx * rawUx + rawUy * rawUy + rawUz * rawUz).let { if (it > 1e-4f) it else 1f }
        val ux = rawUx / uLen
        val uy = rawUy / uLen
        val uz = rawUz / uLen

        val pdy = if (use3d) wy - nearestY else 0f
        val lateralOffset = (x - nearestX) * rx + pdy * ry + (z - nearestZ) * rz

        val rawDist = s.arcLength + alongOffset
        val wrappedDist = if (isOpen) rawDist.coerceIn(0f, track.totalLength)
        else ((rawDist % track.totalLength) + track.totalLength) % track.totalLength
        val progress = if (track.totalLength > 0f) wrappedDist / track.totalLength else 0f

        return TrackProjection(
            bestIdx, lateralOffset, progress, wrappedDist,
            nearestX, nearestY, nearestZ,
            tx, ty, tz, rx, ry, rz, ux, uy, uz,
            s.inLoop || s2.inLoop
        )
    }

    fun normalizeAngle(angle: Float): Float {
        var a = angle
        val twoPi = (PI * 2.0).toFloat()
        val piF = PI.toFloat()
        while (a > piF) a -= twoPi
        while (a < -piF) a += twoPi
        return a
    }

    fun computeRaceRankings(racers: List<RacerState>): List<RacerState> {
        val competitors = racers.filter { !it.isPolice }
        val policeUnits = racers.filter { it.isPolice }
        val sorted = competitors.sortedWith { a, b ->
            if (a.finished && b.finished) {
                val timeDiff = a.finishTime - b.finishTime
                if (abs(timeDiff) > 1e-5f) return@sortedWith timeDiff.compareTo(0f)
                val orderDiff = a.finishOrder.compareTo(b.finishOrder)
                if (orderDiff != 0) return@sortedWith orderDiff
                return@sortedWith b.totalDistance.compareTo(a.totalDistance)
            }
            if (a.finished) return@sortedWith -1
            if (b.finished) return@sortedWith 1
            b.totalDistance.compareTo(a.totalDistance)
        }
        sorted.forEachIndexed { idx, r -> r.rank = idx + 1 }
        policeUnits.forEach { it.rank = 0 }
        return sorted
    }
}
