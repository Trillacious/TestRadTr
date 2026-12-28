package com.trillai.trillestradio.ui.screens

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trillai.trillestradio.audio.SplashSoundEffects
import com.trillai.trillestradio.ui.motion.BounceBody2D
import com.trillai.trillestradio.ui.motion.PerspectiveCamera
import com.trillai.trillestradio.ui.motion.Spring2D
import com.trillai.trillestradio.ui.motion.Vec3
import com.trillai.trillestradio.ui.theme.CursiveBrandFont
import com.trillai.trillestradio.ui.theme.FuturisticDisplayFont
import com.trillai.trillestradio.ui.theme.ObsidianBg
import com.trillai.trillestradio.ui.theme.RadarCyan
import com.trillai.trillestradio.ui.theme.SignalAmber
import com.trillai.trillestradio.ui.theme.SurfaceDeck
import com.trillai.trillestradio.ui.theme.TextPrimary
import com.trillai.trillestradio.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

val CLEVELAND_SAFETY_MESSAGES = listOf(
    "Eyes up on Paul Huff Parkway — watch your turn signals and your neighbors.",
    "Lock your doors tonight; even friendly raccoons check handles in Cleveland.",
    "Slow down in school zones — coffee gets cold, tickets get expensive.",
    "Check on your neighbors during storms and keep flashlights handy.",
    "Hands on the wheel, phone on the dash — Cleveland streets thank you.",
    "See a hazard or outage? Pin it on the Trill Safe Hood map in seconds.",
    "Use crosswalks on Ocoee Street — reflective gear beats surprise braking.",
    "Good neighbors wave; Trill neighbors wave and share road alerts.",
)

/**
 * Futuristic 3-scene intro with smooth cursive letter reveals, synthesized SFX,
 * clean lighthearted Cleveland safety messages, and a transparent backdrop so the
 * persistent root-level bouncing handcuffs remain in continuous motion underneath.
 */
@Composable
fun TrillBrandIntroScreen(
    onFinished: () -> Unit,
    soundEffects: SplashSoundEffects? = null,
    modifier: Modifier = Modifier,
) {
    var sceneIndex by remember { mutableIntStateOf(0) }
    var tipIndex by remember { mutableIntStateOf(0) }
    var isMuted by remember { mutableStateOf(soundEffects?.isMuted ?: false) }
    val sceneProgress = remember { Animatable(0f) }
    val cursiveReveal = remember { Animatable(0f) }
    val yawSpring = remember(sceneIndex) { Spring2D(-0.8f) }
    val orb = remember(sceneIndex) {
        BounceBody2D(x = -1.1f, y = -0.65f, vx = 0.85f, vy = 1.65f)
    }
    val view = LocalView.current
    val lightTransition = rememberInfiniteTransition(label = "intro_pulse")
    val lightPhase by lightTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "light_phase",
    )

    fun advance(fromUser: Boolean = true) {
        if (fromUser) {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            soundEffects?.playClick()
        }
        if (sceneIndex < 2) {
            sceneIndex += 1
        } else {
            soundEffects?.playChime()
            onFinished()
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(2_900L)
            tipIndex = (tipIndex + 1) % CLEVELAND_SAFETY_MESSAGES.size
        }
    }

    LaunchedEffect(sceneIndex) {
        soundEffects?.playWhoosh()
        sceneProgress.snapTo(0f)
        cursiveReveal.snapTo(0f)
        val startedAt = withFrameNanos { it }
        var previousFrame = startedAt
        while (sceneProgress.value < 1f) {
            val now = withFrameNanos { it }
            val deltaSeconds = ((now - previousFrame) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
            previousFrame = now
            val p = ((now - startedAt) / 2_600_000_000f).coerceIn(0f, 1f)
            sceneProgress.snapTo(p)
            cursiveReveal.snapTo((p * 1.45f).coerceIn(0f, 1f))
            yawSpring.update(-0.8f + p * 1.6f, deltaSeconds)
            if (sceneIndex == 2) orb.update(deltaSeconds)
        }
        advance(fromUser = false)
    }

    val cursiveHeadlines = listOf(
        "Trill Safe Hood",
        "Trill Productions",
        "Cleveland, Tennessee",
    )
    val titles = listOf(
        "YOUR NEIGHBORHOOD, IN VIEW",
        "BUILT BY TRILL PRODUCTIONS",
        "SIGNAL. MAP. AWARENESS.",
    )
    val descriptions = listOf(
        "Live Admin-synced scanner audio, neighborhood alerts, and clear maps built for Cleveland.",
        "Smooth futuristic motion, cursive branding, and community moderation powered by T P.",
        "Short-call radio transcripts, color Just Busted profiles, and instant safety reporting.",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ObsidianBg.copy(alpha = 0.62f),
                        ObsidianBg.copy(alpha = 0.28f),
                        ObsidianBg.copy(alpha = 0.72f),
                    ),
                ),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 22.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "T P  ·  TRILL PRODUCTIONS",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = FuturisticDisplayFont,
                    letterSpacing = 1.2.sp,
                ),
                fontWeight = FontWeight.Bold,
                color = SignalAmber,
                modifier = Modifier.testTag("intro_production_brand"),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        isMuted = !isMuted
                        soundEffects?.isMuted = isMuted
                    },
                    modifier = Modifier.testTag("intro_mute_button"),
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = if (isMuted) "Unmute splash sound effects" else "Mute splash sound effects",
                        tint = if (isMuted) TextSecondary else RadarCyan,
                    )
                }
                TextButton(
                    onClick = {
                        soundEffects?.playClick()
                        onFinished()
                    },
                    modifier = Modifier.testTag("intro_skip_button"),
                ) {
                    Text("Skip intro", color = TextSecondary)
                }
            }
        }

        // Smooth cursive wipe-reveal brand headline floating over the live cuffs & 3D scene
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = cursiveHeadlines[sceneIndex],
                fontFamily = CursiveBrandFont,
                fontSize = 44.sp,
                lineHeight = 50.sp,
                color = RadarCyan,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .drawWithContent {
                        clipRect(right = size.width * cursiveReveal.value) {
                            this@drawWithContent.drawContent()
                        }
                    }
                    .testTag("intro_cursive_headline"),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("intro_3d_scene")
                .pointerInput(sceneIndex) {
                    detectTapGestures(onTap = { advance() })
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val camera = PerspectiveCamera(
                    yaw = yawSpring.value,
                    pitch = 0.43f + 0.08f * sin((sceneProgress.value * Math.PI)).toFloat(),
                    distance = 6.4f - sceneProgress.value * 0.45f,
                    focalLength = min(size.width, size.height) * 1.18f,
                )
                val centerX = size.width / 2f
                val centerY = size.height * 0.54f
                when (sceneIndex) {
                    0 -> drawNeighborhood(camera, centerX, centerY, sceneProgress.value, lightPhase)
                    1 -> drawProductionMark(camera, centerX, centerY, sceneProgress.value, lightPhase)
                    else -> drawSignalGlobe(camera, centerX, centerY, orb, sceneProgress.value, lightPhase)
                }
            }
            Text(
                text = "0${sceneIndex + 1} / 03",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FuturisticDisplayFont),
                color = RadarCyan,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
            )
        }

        // Clean lighthearted Cleveland safety tip banner
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SurfaceDeck.copy(alpha = 0.78f),
            border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            AnimatedContent(
                targetState = CLEVELAND_SAFETY_MESSAGES[tipIndex],
                transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(240)) },
                label = "safety_tip",
            ) { msg ->
                Text(
                    text = "Safe Hood Tip · $msg",
                    style = MaterialTheme.typography.bodySmall,
                    color = SignalAmber,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = titles[sceneIndex],
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FuturisticDisplayFont,
                    letterSpacing = 0.8.sp,
                ),
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().testTag("intro_scene_title"),
            )
            Text(
                text = descriptions[sceneIndex],
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(3) { index ->
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(if (index == sceneIndex) 10.dp else 7.dp)
                        .background(
                            if (index == sceneIndex) RadarCyan else SurfaceDeck,
                            CircleShape,
                        ),
                )
            }
        }
        Button(
            onClick = { advance() },
            colors = ButtonDefaults.buttonColors(containerColor = RadarCyan, contentColor = ObsidianBg),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("intro_next_button"),
        ) {
            Text(
                text = if (sceneIndex == 2) "Continue to truck" else "Next scene",
                fontFamily = FuturisticDisplayFont,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

private data class Box3D(val center: Vec3, val size: Vec3, val color: Color)
private data class Face3D(val vertices: List<Vec3>, val color: Color)
private data class RenderFace(
    val points: List<Offset>,
    val depth: Float,
    val color: Color,
)

private fun DrawScope.drawNeighborhood(
    camera: PerspectiveCamera,
    centerX: Float,
    centerY: Float,
    progress: Float,
    lightPhase: Float,
) {
    val buildings = listOf(
        Box3D(Vec3(-1.45f, 0.55f, -0.65f), Vec3(0.72f, 1.1f, 0.72f), Color(0xFF167C96)),
        Box3D(Vec3(-0.55f, 0.85f, -1.05f), Vec3(0.65f, 1.7f, 0.65f), Color(0xFF28546F)),
        Box3D(Vec3(0.45f, 0.42f, -0.45f), Vec3(0.72f, 0.84f, 0.72f), Color(0xFF3B7185)),
        Box3D(Vec3(1.35f, 0.7f, -0.9f), Vec3(0.62f, 1.4f, 0.62f), Color(0xFF5C4C83)),
        Box3D(Vec3(-1.15f, 0.3f, 0.75f), Vec3(0.68f, 0.6f, 0.68f), Color(0xFF24485E)),
        Box3D(Vec3(0.05f, 0.32f, 0.9f), Vec3(0.62f, 0.64f, 0.62f), Color(0xFF1B6C7D)),
        Box3D(Vec3(1.15f, 0.38f, 0.65f), Vec3(0.7f, 0.76f, 0.7f), Color(0xFF375C78)),
    )
    drawGroundGrid(camera, centerX, centerY, Color(0x554FC3F7))
    drawBoxes(buildings.map { it.copy(center = it.center.copy(y = it.center.y * (0.3f + progress * 0.7f))) }, camera, centerX, centerY)
    val beacon = camera.project(Vec3(0.45f, 1.25f + lightPhase * 0.12f, -0.45f), centerX, centerY)
    if (beacon.visible) {
        drawCircle(Color(0xFFFFB300).copy(alpha = 0.22f + lightPhase * 0.28f), radius = 24f, center = Offset(beacon.x, beacon.y))
        drawCircle(Color(0xFFFFD54F), radius = 6f, center = Offset(beacon.x, beacon.y))
    }
}

private fun DrawScope.drawProductionMark(
    camera: PerspectiveCamera,
    centerX: Float,
    centerY: Float,
    progress: Float,
    lightPhase: Float,
) {
    drawGroundGrid(camera, centerX, centerY, Color(0x55FFB300))
    val reveal = 0.35f + progress * 0.65f
    // Stylized 3D "T" and "P" pillars for Trill Productions
    val boxes = listOf(
        Box3D(Vec3(-0.75f, 0.72f * reveal, 0f), Vec3(1.15f, 0.34f, 0.42f), Color(0xFF00E5FF)),
        Box3D(Vec3(-0.75f, -0.05f * reveal, 0f), Vec3(0.36f, 1.35f * reveal, 0.42f), Color(0xFF26C6DA)),
        Box3D(Vec3(0.45f, 0.0f * reveal, 0f), Vec3(0.34f, 1.48f * reveal, 0.42f), Color(0xFFFFB300)),
        Box3D(Vec3(0.95f, 0.56f * reveal, 0f), Vec3(0.75f, 0.3f, 0.42f), Color(0xFFFFD54F)),
        Box3D(Vec3(0.95f, 0.14f * reveal, 0f), Vec3(0.75f, 0.28f, 0.42f), Color(0xFFFFD54F)),
        Box3D(Vec3(1.22f, 0.35f * reveal, 0f), Vec3(0.28f, 0.72f * reveal, 0.42f), Color(0xFFFF8A65)),
    )
    drawBoxes(boxes, camera, centerX, centerY)
    val glow = camera.project(Vec3(0f, 1.2f, 0f), centerX, centerY)
    if (glow.visible) {
        drawCircle(Color(0xFF00E5FF).copy(alpha = 0.16f + lightPhase * 0.2f), radius = 42f, center = Offset(glow.x, glow.y))
    }
}

private fun DrawScope.drawSignalGlobe(
    camera: PerspectiveCamera,
    centerX: Float,
    centerY: Float,
    orb: BounceBody2D,
    progress: Float,
    lightPhase: Float,
) {
    val radius = 1.15f
    val lineColor = Color(0xFF00E5FF).copy(alpha = 0.34f + progress * 0.28f)
    for (latitude in -60..60 step 30) {
        val lat = Math.toRadians(latitude.toDouble()).toFloat()
        drawProjectedLineLoop(
            points = (0..360 step 10).map { longitude ->
                val lon = Math.toRadians(longitude.toDouble()).toFloat()
                Vec3(
                    cos(lat) * cos(lon) * radius,
                    sin(lat) * radius,
                    cos(lat) * sin(lon) * radius,
                )
            },
            camera = camera,
            centerX = centerX,
            centerY = centerY,
            color = lineColor,
        )
    }
    for (longitude in 0..150 step 30) {
        val lon = Math.toRadians(longitude.toDouble()).toFloat()
        drawProjectedLineLoop(
            points = (-90..90 step 10).map { latitude ->
                val lat = Math.toRadians(latitude.toDouble()).toFloat()
                Vec3(cos(lat) * cos(lon) * radius, sin(lat) * radius, cos(lat) * sin(lon) * radius)
            },
            camera = camera,
            centerX = centerX,
            centerY = centerY,
            color = lineColor,
        )
    }
    val orbPoint = camera.project(Vec3(orb.x, orb.y, 0.65f), centerX, centerY)
    if (orbPoint.visible) {
        val orbRadius = (camera.focalLength / orbPoint.depth * 0.12f).coerceIn(4f, 24f)
        drawCircle(Color(0xFFFFB300).copy(alpha = 0.18f + lightPhase * 0.22f), orbRadius * 2.2f, Offset(orbPoint.x, orbPoint.y))
        drawCircle(Color(0xFFFFD54F), orbRadius, Offset(orbPoint.x, orbPoint.y))
    }
}

private fun DrawScope.drawGroundGrid(camera: PerspectiveCamera, centerX: Float, centerY: Float, color: Color) {
    for (coordinate in -2..2) {
        drawProjectedLine(
            Vec3(coordinate.toFloat(), 0f, -2f),
            Vec3(coordinate.toFloat(), 0f, 2f),
            camera,
            centerX,
            centerY,
            color,
        )
        drawProjectedLine(
            Vec3(-2f, 0f, coordinate.toFloat()),
            Vec3(2f, 0f, coordinate.toFloat()),
            camera,
            centerX,
            centerY,
            color,
        )
    }
}

private fun DrawScope.drawBoxes(boxes: List<Box3D>, camera: PerspectiveCamera, centerX: Float, centerY: Float) {
    val faces = boxes.flatMap { box -> boxFaces(box) }.mapNotNull { face ->
        val projected = face.vertices.map { camera.project(it, centerX, centerY) }
        if (projected.any { !it.visible }) return@mapNotNull null
        RenderFace(
            points = projected.map { Offset(it.x, it.y) },
            depth = projected.map { it.depth }.average().toFloat(),
            color = face.color,
        )
    }.sortedByDescending { it.depth }
    faces.forEach { face ->
        val path = Path()
        face.points.forEachIndexed { index, point ->
            if (index == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
        }
        path.close()
        drawPath(path, face.color)
        drawPath(path, Color(0x66B3E5FC), style = Stroke(width = 1.2f))
    }
}

private fun boxFaces(box: Box3D): List<Face3D> {
    val half = box.size * 0.5f
    val min = box.center - half
    val max = box.center + half
    fun point(x: Float, y: Float, z: Float) = Vec3(x, y, z)
    val vertices = listOf(
        listOf(point(min.x, min.y, min.z), point(max.x, min.y, min.z), point(max.x, max.y, min.z), point(min.x, max.y, min.z)),
        listOf(point(max.x, min.y, max.z), point(min.x, min.y, max.z), point(min.x, max.y, max.z), point(max.x, max.y, max.z)),
        listOf(point(min.x, min.y, max.z), point(min.x, min.y, min.z), point(min.x, max.y, min.z), point(min.x, max.y, max.z)),
        listOf(point(max.x, min.y, min.z), point(max.x, min.y, max.z), point(max.x, max.y, max.z), point(max.x, max.y, min.z)),
        listOf(point(min.x, max.y, min.z), point(max.x, max.y, min.z), point(max.x, max.y, max.z), point(min.x, max.y, max.z)),
        listOf(point(min.x, min.y, max.z), point(max.x, min.y, max.z), point(max.x, min.y, min.z), point(min.x, min.y, min.z)),
    )
    val shades = listOf(0.82f, 0.62f, 0.72f, 0.52f, 1f, 0.42f)
    return vertices.mapIndexed { index, verticesForFace ->
        Face3D(
            vertices = verticesForFace,
            color = box.color.copy(
                red = (box.color.red * shades[index]).coerceIn(0f, 1f),
                green = (box.color.green * shades[index]).coerceIn(0f, 1f),
                blue = (box.color.blue * shades[index]).coerceIn(0f, 1f),
            ),
        )
    }
}

private fun DrawScope.drawProjectedLineLoop(
    points: List<Vec3>,
    camera: PerspectiveCamera,
    centerX: Float,
    centerY: Float,
    color: Color,
) {
    points.forEachIndexed { index, point ->
        val next = points[(index + 1) % points.size]
        drawProjectedLine(point, next, camera, centerX, centerY, color)
    }
}

private fun DrawScope.drawProjectedLine(
    start: Vec3,
    end: Vec3,
    camera: PerspectiveCamera,
    centerX: Float,
    centerY: Float,
    color: Color,
) {
    val a = camera.project(start, centerX, centerY)
    val b = camera.project(end, centerX, centerY)
    if (a.visible && b.visible) drawLine(color, Offset(a.x, a.y), Offset(b.x, b.y), strokeWidth = 1.2f)
}
