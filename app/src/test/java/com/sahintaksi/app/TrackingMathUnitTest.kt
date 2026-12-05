package com.sahintaksi.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackingMathUnitTest {
    @Test
    fun etaCalculation_arrivedWithinThreshold_returnsZero() {
        val eta = TrackingMath.computeEtaMinutes(distanceMeters = 50.0, speedKmh = 35.0)
        assertEquals(0, eta)
    }

    @Test
    fun etaCalculation_twoKilometersAtThirtySixKmh_returnsFourMinutes() {
        val eta = TrackingMath.computeEtaMinutes(distanceMeters = 2000.0, speedKmh = 36.0)
        assertTrue(eta in 3..4)
    }

    @Test
    fun bearingCalculation_northEastDirection_withinValidRange() {
        val bearing = TrackingMath.computeBearingDegrees(
            startLat = 41.0000,
            startLng = 28.9700,
            endLat = 41.0100,
            endLng = 28.9800
        )
        assertTrue(bearing in 0f..90f)
    }
}
