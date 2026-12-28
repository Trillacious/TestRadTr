package com.trillai.trillestradio.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.trillai.trillestradio.R
import com.trillai.trillestradio.ui.motion.BouncingCuffsPhysics
import kotlin.math.min
import kotlin.math.roundToInt

private val CUFF_TINT_COLORS = listOf(
    Color(0xFFCFD8DC), // silver
    Color(0xFF4FC3F7), // sky
    Color(0xFFFF5252), // red
    Color(0xFFFFD54F), // gold
    Color(0xFFBA68C8), // purple
    Color(0xFF69F0AE), // green
    Color(0xFF448AFF), // blue
)

/**
 * Root-level persistent DVD-logo bouncing handcuffs layer.
 * Mount once at the root Box in MainActivity so its path and color NEVER reset across
 * splash transitions, main tabs, or the banned lockout screen.
 */
@Composable
fun BouncingCuffsBackground(
    physics: BouncingCuffsPhysics,
    alpha: Float,
    playBounceSound: Boolean,
    onBounce: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cuffBitmaps = listOf(
        ImageBitmap.imageResource(R.drawable.cuffs_silver),
        ImageBitmap.imageResource(R.drawable.cuffs_sky),
        ImageBitmap.imageResource(R.drawable.cuffs_red),
        ImageBitmap.imageResource(R.drawable.cuffs_gold),
        ImageBitmap.imageResource(R.drawable.cuffs_purple),
        ImageBitmap.imageResource(R.drawable.cuffs_green),
        ImageBitmap.imageResource(R.drawable.cuffs_blue),
    )

    var frameTick by remember { mutableLongStateOf(0L) }
    var lastCanvasWidth by remember { mutableIntStateOf(0) }
    var lastCanvasHeight by remember { mutableIntStateOf(0) }

    LaunchedEffect(physics, playBounceSound) {
        var lastNanos = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = now
            if (lastCanvasWidth > 0 && lastCanvasHeight > 0) {
                val itemW = min(lastCanvasWidth, lastCanvasHeight) * 0.30f
                val itemH = itemW * (348f / 474f)
                val hit = physics.step(
                    deltaSeconds = dt,
                    boundsWidth = lastCanvasWidth.toFloat(),
                    boundsHeight = lastCanvasHeight.toFloat(),
                    itemWidth = itemW,
                    itemHeight = itemH,
                )
                if (hit && playBounceSound) {
                    onBounce()
                }
            }
            frameTick = now
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        // Reading frameTick forces smooth redraw each vsync without recreating physics state.
        val tick = frameTick
        if (tick < 0L) return@Canvas
        lastCanvasWidth = size.width.roundToInt()
        lastCanvasHeight = size.height.roundToInt()

        val itemW = min(size.width, size.height) * 0.30f
        val itemH = itemW * (348f / 474f)
        val clampedAlpha = alpha.coerceIn(0f, 1f)
        val idx = physics.colorIndex.coerceIn(0, cuffBitmaps.lastIndex)
        val bitmap = cuffBitmaps[idx]
        val glow = CUFF_TINT_COLORS[idx]

        val centerX = physics.x + itemW / 2f
        val centerY = physics.y + itemH / 2f
        drawCircle(
            color = glow.copy(alpha = 0.16f * clampedAlpha),
            radius = itemW * 0.68f,
            center = Offset(centerX, centerY),
        )
        drawImage(
            image = bitmap,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(bitmap.width, bitmap.height),
            dstOffset = IntOffset(physics.x.roundToInt(), physics.y.roundToInt()),
            dstSize = IntSize(itemW.roundToInt(), itemH.roundToInt()),
            alpha = clampedAlpha,
        )
    }
}
