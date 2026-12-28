package com.trillai.trillestradio

import com.trillai.trillestradio.ui.motion.BouncingCuffsPhysics
import com.trillai.trillestradio.ui.motion.TruckWheelPhysics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BouncingCuffsPhysicsTest {

    @Test
    fun bouncesOffRightEdgeAndCyclesColor() {
        val physics = BouncingCuffsPhysics(
            initialX = 295f,
            initialY = 100f,
            initialVx = 200f,
            initialVy = 50f,
            colorCount = 7,
        )
        val hit = physics.step(
            deltaSeconds = 0.05f,
            boundsWidth = 400f,
            boundsHeight = 600f,
            itemWidth = 100f,
            itemHeight = 80f,
        )
        assertTrue(hit)
        assertEquals(300f, physics.x, 0.01f)
        assertTrue(physics.vx < 0f)
        assertEquals(1, physics.colorIndex)
        assertEquals(1, physics.bounceCount)
    }

    @Test
    fun wrapsColorIndexAfterLastCuffColor() {
        val physics = BouncingCuffsPhysics(
            initialX = 298f,
            initialY = 100f,
            initialVx = 200f,
            initialVy = 0f,
            colorCount = 7,
        )
        repeat(7) {
            while (!physics.step(0.05f, 120f, 600f, 100f, 80f)) {
                // advance until next border hit
            }
        }
        assertEquals(7, physics.bounceCount)
        assertEquals(0, physics.colorIndex)
    }

    @Test
    fun noBounceInOpenSpaceKeepsColor() {
        val physics = BouncingCuffsPhysics(
            initialX = 100f,
            initialY = 100f,
            initialVx = 100f,
            initialVy = 80f,
            colorCount = 7,
        )
        val hit = physics.step(
            deltaSeconds = 0.05f,
            boundsWidth = 500f,
            boundsHeight = 700f,
            itemWidth = 100f,
            itemHeight = 80f,
        )
        assertFalse(hit)
        assertEquals(0, physics.colorIndex)
        assertEquals(105f, physics.x, 0.01f)
    }

    @Test
    fun truckWheelCompletesOneFullRotationPerCircumference() {
        val radius = 49f
        val circumference = (2.0 * Math.PI * radius).toFloat()
        val deg = TruckWheelPhysics.rotationDegrees(distancePx = circumference, wheelRadiusPx = radius)
        assertEquals(360f, deg, 0.05f)
    }
}
