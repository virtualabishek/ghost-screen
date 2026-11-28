package com.example.domain

import com.example.data.BlockZone
import com.example.data.TouchSample
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

data class DetectedCluster(
    val centroidX: Float,
    val centroidY: Float,
    val maxDistancePx: Float,
    val eventCount: Int,
    val recommendedRadiusPx: Int
)

/**
 * Density-based spatial clustering (DBSCAN) for grouping repeated ghost touch events
 * while discarding isolated stray touches.
 */
object TouchClusterer {

    const val DEFAULT_EPS_PX = 80f
    const val DEFAULT_MIN_POINTS = 5
    const val SAFETY_PADDING_PX = 40f
    const val MIN_RECOMMENDED_RADIUS_PX = 80f

    fun cluster(
        samples: List<TouchSample>,
        epsPx: Float = DEFAULT_EPS_PX,
        minPoints: Int = DEFAULT_MIN_POINTS
    ): List<DetectedCluster> {
        if (samples.size < minPoints) return emptyList()

        val n = samples.size
        // -1 = unvisited, 0 = noise, >0 = clusterId
        val labels = IntArray(n) { -1 }
        var currentClusterId = 0

        for (i in 0 until n) {
            if (labels[i] != -1) continue

            val neighbors = regionQuery(samples, i, epsPx)
            if (neighbors.size < minPoints) {
                labels[i] = 0
                continue
            }

            currentClusterId++
            labels[i] = currentClusterId

            val queue = ArrayDeque<Int>()
            val queued = BooleanArray(n)
            for (neighborIdx in neighbors) {
                if (neighborIdx != i) {
                    queue.addLast(neighborIdx)
                    queued[neighborIdx] = true
                }
            }

            while (queue.isNotEmpty()) {
                val pointIdx = queue.removeFirst()
                if (labels[pointIdx] == 0) {
                    labels[pointIdx] = currentClusterId
                }
                if (labels[pointIdx] != -1) continue

                labels[pointIdx] = currentClusterId
                val pointNeighbors = regionQuery(samples, pointIdx, epsPx)
                if (pointNeighbors.size >= minPoints) {
                    for (nextIdx in pointNeighbors) {
                        if (!queued[nextIdx] && (labels[nextIdx] == -1 || labels[nextIdx] == 0)) {
                            queue.addLast(nextIdx)
                            queued[nextIdx] = true
                        }
                    }
                }
            }
        }

        val grouped = mutableMapOf<Int, MutableList<TouchSample>>()
        for (i in 0 until n) {
            val cid = labels[i]
            if (cid > 0) {
                grouped.getOrPut(cid) { mutableListOf() }.add(samples[i])
            }
        }

        return grouped.values
            .filter { it.size >= minPoints }
            .map { clusterPoints ->
                val cx = clusterPoints.map { it.x }.average().toFloat()
                val cy = clusterPoints.map { it.y }.average().toFloat()
                var maxDist = 0f
                for (p in clusterPoints) {
                    val d = hypot(p.x - cx, p.y - cy)
                    if (d > maxDist) maxDist = d
                }
                val radius = max(maxDist + SAFETY_PADDING_PX, MIN_RECOMMENDED_RADIUS_PX)
                    .roundToInt()
                    .coerceIn(BlockZone.MIN_RADIUS_PX, BlockZone.MAX_RADIUS_PX)

                DetectedCluster(
                    centroidX = cx,
                    centroidY = cy,
                    maxDistancePx = maxDist,
                    eventCount = clusterPoints.size,
                    recommendedRadiusPx = radius
                )
            }
            .sortedByDescending { it.eventCount }
    }

    fun clustersToBlockZones(
        clusters: List<DetectedCluster>,
        screenWidthPx: Int,
        screenHeightPx: Int
    ): List<BlockZone> {
        return clusters.mapIndexed { index, cluster ->
            BlockZone(
                label = "Ghost Zone #${index + 1}",
                centerX = cluster.centroidX.roundToInt().coerceIn(0, screenWidthPx),
                centerY = cluster.centroidY.roundToInt().coerceIn(0, screenHeightPx),
                radiusPx = cluster.recommendedRadiusPx,
                enabled = true,
                detectedEventCount = cluster.eventCount,
                calibrationWidthPx = screenWidthPx,
                calibrationHeightPx = screenHeightPx
            )
        }
    }

    private fun regionQuery(samples: List<TouchSample>, index: Int, epsPx: Float): List<Int> {
        val origin = samples[index]
        val epsSquared = epsPx * epsPx
        val result = mutableListOf<Int>()
        for (j in samples.indices) {
            val dx = samples[j].x - origin.x
            val dy = samples[j].y - origin.y
            if (dx * dx + dy * dy <= epsSquared) {
                result.add(j)
            }
        }
        return result
    }
}
