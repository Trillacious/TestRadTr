package com.trillai.trillestradio.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trillai.trillestradio.R
import com.trillai.trillestradio.audio.SplashSoundEffects
import com.trillai.trillestradio.ui.motion.TruckWheelPhysics
import com.trillai.trillestradio.ui.theme.CursiveBrandFont
import com.trillai.trillestradio.ui.theme.FuturisticDisplayFont
import com.trillai.trillestradio.ui.theme.ObsidianBg
import com.trillai.trillestradio.ui.theme.RadarCyan
import com.trillai.trillestradio.ui.theme.RadarCyanContainer
import com.trillai.trillestradio.ui.theme.SignalAmber
import com.trillai.trillestradio.ui.theme.SurfaceDeck
import com.trillai.trillestradio.ui.theme.SurfaceElevated
import com.trillai.trillestradio.ui.theme.TextInverse
import com.trillai.trillestradio.ui.theme.TextPrimary
import com.trillai.trillestradio.ui.theme.TextSecondary

/**
 * First-run onboarding and truck loading experience for Trill Safe Hood.
 * Transparent backdrop lets the root-level bouncing handcuffs continue moving smoothly
 * across every transition. Clean flat wheels rotate using exact no-slip physics (distance / radius).
 */
@Composable
fun TrillestRadioSplashScreen(
    onAcceptTerms: () -> Unit,
    soundEffects: SplashSoundEffects? = null,
    modifier: Modifier = Modifier,
) {
    var showBrandIntro by rememberSaveable { mutableStateOf(true) }
    if (showBrandIntro) {
        TrillBrandIntroScreen(
            onFinished = { showBrandIntro = false },
            soundEffects = soundEffects,
            modifier = modifier,
        )
        return
    }

    val loading = remember { Animatable(0f) }
    var agreed by rememberSaveable { mutableStateOf(false) }
    val loadingComplete = loading.value >= 1f
    val lightTransition = rememberInfiniteTransition(label = "truck_lights")
    val lightPhase by lightTransition.animateFloat(
        initialValue = 0.15f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "strobe",
    )

    LaunchedEffect(Unit) {
        soundEffects?.playWhoosh()
        loading.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 4_200, easing = LinearEasing),
        )
        soundEffects?.playChime()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ObsidianBg.copy(alpha = 0.65f),
                        ObsidianBg.copy(alpha = 0.32f),
                        ObsidianBg.copy(alpha = 0.78f),
                    ),
                ),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Trill Safe Hood",
            fontFamily = CursiveBrandFont,
            fontSize = 48.sp,
            lineHeight = 54.sp,
            color = RadarCyan,
            modifier = Modifier.testTag("onboarding_title"),
        )
        Text(
            text = "OFFICIAL TRILL PRODUCTIONS · CLEVELAND, TN",
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = FuturisticDisplayFont,
                letterSpacing = 1.sp,
            ),
            color = SignalAmber,
        )
        Text(
            text = if (loadingComplete) {
                "Unit parked · ready for launch"
            } else {
                "Rolling into Cleveland with live safety monitoring…"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )

        TruckLoadingCanvas(
            progress = loading.value,
            lightPhase = lightPhase,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(640f / 245f)
                .testTag("onboarding_truck_animation"),
        )

        LinearProgressIndicator(
            progress = { loading.value },
            color = RadarCyan,
            trackColor = RadarCyanContainer,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
        )
        Text(
            text = if (loadingComplete) {
                "Vehicle stopped · ready for terms"
            } else {
                CLEVELAND_SAFETY_MESSAGES[((loading.value * 3f).toInt()) % CLEVELAND_SAFETY_MESSAGES.size]
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (loadingComplete) RadarCyan else SignalAmber,
        )

        if (loadingComplete) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceDeck.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "TERMS OF SERVICE",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = FuturisticDisplayFont),
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Trill Safe Hood is a Trill Productions receiver for Admin-managed live radio streams, " +
                            "publicly available Bradley County arrest records, NWS weather alerts, and community safety maps. " +
                            "It is not an official service of any police department, fire department, or government agency. " +
                            "Do not rely on it for emergency dispatch.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Start,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = agreed,
                            onCheckedChange = {
                                agreed = it
                                soundEffects?.playClick()
                            },
                            colors = CheckboxDefaults.colors(checkedColor = RadarCyan),
                            modifier = Modifier.testTag("onboarding_terms_checkbox"),
                        )
                        Text(
                            text = "I agree to the Terms of Service",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Button(
                        onClick = {
                            soundEffects?.playChime()
                            onAcceptTerms()
                        },
                        enabled = agreed,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RadarCyan,
                            contentColor = TextInverse,
                            disabledContainerColor = SurfaceElevated,
                            disabledContentColor = TextSecondary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("onboarding_continue_button"),
                    ) {
                        Text(
                            text = if (agreed) "Agree & Continue" else "Check the box to continue",
                            fontFamily = FuturisticDisplayFont,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        } else {
            Text(
                text = "Please wait for the vehicle to stop.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun TruckLoadingCanvas(
    progress: Float,
    lightPhase: Float,
    modifier: Modifier = Modifier,
) {
    val body = ImageBitmap.imageResource(R.drawable.truck_body)
    val cleanWheel = ImageBitmap.imageResource(R.drawable.truck_wheel_clean)

    Canvas(modifier = modifier) {
        val truckWidth = size.width * 0.54f
        val scale = truckWidth / 640f
        val truckHeight = 223f * scale
        val travel = (size.width - truckWidth).coerceAtLeast(0f)
        val truckX = travel * progress
        val truckY = (size.height - truckHeight) * 0.42f

        // Clean flat vector wheel rotates with true no-slip rolling physics: angle = distance / radius
        val wheelDiameter = 98f * scale
        val wheelRadius = wheelDiameter / 2f
        val wheelRotation = TruckWheelPhysics.rotationDegrees(distancePx = truckX, wheelRadiusPx = wheelRadius)

        // Subtle moving road line below the tires
        val roadY = truckY + 216f * scale
        drawLine(
            color = RadarCyan.copy(alpha = 0.35f),
            start = Offset(0f, roadY),
            end = Offset(size.width, roadY),
            strokeWidth = 3f,
        )
        val dashSpacing = 44f
        val dashCount = (size.width / dashSpacing).toInt() + 1
        for (i in 0 until dashCount) {
            val startX = i * dashSpacing
            drawLine(
                color = SignalAmber.copy(alpha = 0.25f),
                start = Offset(startX, roadY + 10f),
                end = Offset(startX + 18f, roadY + 10f),
                strokeWidth = 2f,
            )
        }

        fun drawWheel(centerX: Float, centerY: Float) {
            val left = centerX - wheelRadius
            val top = centerY - wheelRadius
            rotate(degrees = wheelRotation, pivot = Offset(centerX, centerY)) {
                drawImage(
                    image = cleanWheel,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(cleanWheel.width, cleanWheel.height),
                    dstOffset = IntOffset(left.toInt(), top.toInt()),
                    dstSize = IntSize(wheelDiameter.toInt(), wheelDiameter.toInt()),
                )
            }
        }

        // Draw wheels slightly behind wheel arches of truck_body.png (640x223)
        drawWheel(truckX + 143f * scale, truckY + 170f * scale)
        drawWheel(truckX + 537f * scale, truckY + 170f * scale)

        drawImage(
            image = body,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(body.width, body.height),
            dstOffset = IntOffset(truckX.toInt(), truckY.toInt()),
            dstSize = IntSize(truckWidth.toInt(), truckHeight.toInt()),
        )

        // Alternating blue & white emergency lightbar pulses above the cab
        val blueCenter = Offset(truckX + 330f * scale, truckY + 24f * scale)
        val whiteCenter = Offset(truckX + 366f * scale, truckY + 24f * scale)
        val lightRadius = (7f * scale).coerceAtLeast(2.5f)
        drawCircle(
            color = Color(0xFF2196F3).copy(alpha = 0.25f + 0.75f * lightPhase),
            radius = lightRadius * 2.4f,
            center = blueCenter,
        )
        drawCircle(
            color = Color(0xFF2196F3),
            radius = lightRadius,
            center = blueCenter,
            alpha = 0.35f + 0.65f * lightPhase,
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.25f + 0.75f * (1f - lightPhase)),
            radius = lightRadius * 2.4f,
            center = whiteCenter,
        )
        drawCircle(
            color = Color.White,
            radius = lightRadius,
            center = whiteCenter,
            alpha = 0.35f + 0.65f * (1f - lightPhase),
        )
    }
}
