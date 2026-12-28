package com.trillai.trillestradio.ui.motion

import kotlin.math.PI

/**
 * DVD-logo-style continuous 2D bouncing physics for the background handcuffs.
 * Lives outside individual splash screens so the path and color state never reset.
 */
class BouncingCuffsPhysics(
    initialX: Float = 24f,
    initialY: Float = 48f,
    initialVx: Float = 155f,
    initialVy: Float = 128f,
    val colorCount: Int = 7,
) {
    var x: Float = initialX
        private set
    var y: Float = initialY
        private set
    var vx: Float = initialVx
        private set
    var vy: Float = initialVy
        private set
    var colorIndex: Int = 0
        private set
    var bounceCount: Int = 0
        private set

    /**
     * Advances position by [deltaSeconds] inside [boundsWidth] x [boundsHeight].
     * Returns true when a border collision occurred and colorIndex advanced.
     */
    fun step(
        deltaSeconds: Float,
        boundsWidth: Float,
        boundsHeight: Float,
        itemWidth: Float,
        itemHeight: Float,
    ): Boolean {
        val dt = deltaSeconds.coerceIn(0f, 0.05f)
        val maxX = (boundsWidth - itemWidth).coerceAtLeast(0f)
        val maxY = (boundsHeight - itemHeight).coerceAtLeast(0f)

        x += vx * dt
        y += vy * dt

        var bounced = false
        if (x <= 0f) {
            x = 0f
            if (vx < 0f) vx = -vx
            bounced = true
        } else if (x >= maxX) {
            x = maxX
            if (vx > 0f) vx = -vx
            bounced = true
        }

        if (y <= 0f) {
            y = 0f
            if (vy < 0f) vy = -vy
            bounced = true
        } else if (y >= maxY) {
            y = maxY
            if (vy > 0f) vy = -vy
            bounced = true
        }

        if (bounced && colorCount > 0) {
            colorIndex = (colorIndex + 1) % colorCount
            bounceCount++
        }
        return bounced
    }
}

/** No-slip rolling rotation math for the truck wheels. */
object TruckWheelPhysics {
    fun rotationDegrees(distancePx: Float, wheelRadiusPx: Float): Float {
        if (wheelRadiusPx <= 0.001f) return 0f
        val radians = distancePx / wheelRadiusPx
        return (radians * (180.0 / PI)).toFloat()
    }
}
