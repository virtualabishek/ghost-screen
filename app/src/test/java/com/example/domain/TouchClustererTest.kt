package com.example.domain

import com.example.data.TouchSample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TouchClustererTest {

    @Test
    fun detectsSingleRedmiHotspotClusterWithSafetyRadius() {
        val samples = listOf(
            TouchSample(148f, 325f, 100L),
            TouchSample(152f, 329f, 200L),
            TouchSample(145f, 321f, 300L),
            TouchSample(156f, 333f, 400L),
            TouchSample(150f, 327f, 500L),
            TouchSample(149f, 328f, 600L),
            // Isolated stray touch that must be ignored as noise
            TouchSample(800f, 1500f, 700L)
        )

        val clusters = TouchClusterer.cluster(samples)

        assertEquals(1, clusters.size)
        val cluster = clusters.first()
        assertEquals(6, cluster.eventCount)
        assertTrue(cluster.centroidX in 148f..152f)
        assertTrue(cluster.centroidY in 325f..329f)
        // maxDistance (~8.5px) + 40px < 80px -> minimum 80px radius applies
        assertEquals(80, cluster.recommendedRadiusPx)
    }

    @Test
    fun ignoresClusterBelowMinPoints() {
        val samples = listOf(
            TouchSample(150f, 327f, 100L),
            TouchSample(152f, 328f, 200L),
            TouchSample(149f, 326f, 300L),
            TouchSample(151f, 329f, 400L)
        )

        val clusters = TouchClusterer.cluster(samples, epsPx = 80f, minPoints = 5)
        assertTrue(clusters.isEmpty())
    }

    @Test
    fun detectsMultipleClustersAndExpandsRadiusForWideSpread() {
        val clusterA = listOf(
            TouchSample(100f, 300f, 10L),
            TouchSample(150f, 300f, 20L),
            TouchSample(200f, 300f, 30L),
            TouchSample(150f, 250f, 40L),
            TouchSample(150f, 350f, 50L),
            TouchSample(150f, 300f, 60L)
        )
        val clusterB = listOf(
            TouchSample(900f, 1800f, 100L),
            TouchSample(905f, 1802f, 110L),
            TouchSample(898f, 1798f, 120L),
            TouchSample(902f, 1805f, 130L),
            TouchSample(900f, 1800f, 140L)
        )

        val clusters = TouchClusterer.cluster(clusterA + clusterB)
        assertEquals(2, clusters.size)
        // Cluster A has 6 points (sorted first) with maxDist = 50px -> 50 + 40 = 90px
        assertEquals(6, clusters[0].eventCount)
        assertEquals(90, clusters[0].recommendedRadiusPx)
        // Cluster B has 5 points with tiny spread -> min 80px
        assertEquals(5, clusters[1].eventCount)
        assertEquals(80, clusters[1].recommendedRadiusPx)
    }
}
