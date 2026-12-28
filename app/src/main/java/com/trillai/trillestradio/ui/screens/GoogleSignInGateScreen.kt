package com.trillai.trillestradio.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.trillai.trillestradio.R
import com.trillai.trillestradio.audio.SplashSoundEffects
import com.trillai.trillestradio.ui.components.attemptAutoGoogleSignIn
import com.trillai.trillestradio.ui.components.launchGoogleSignIn
import com.trillai.trillestradio.ui.theme.CursiveBrandFont
import com.trillai.trillestradio.ui.theme.FuturisticDisplayFont
import com.trillai.trillestradio.ui.theme.RadarCyan
import com.trillai.trillestradio.ui.theme.SignalAmber
import com.trillai.trillestradio.ui.theme.SignalEmerald
import com.trillai.trillestradio.ui.theme.TextInverse
import com.trillai.trillestradio.ui.theme.TextPrimary
import com.trillai.trillestradio.ui.theme.TextSecondary

/**
 * Mandatory Google Sign-In gate rendered over the persistent live bouncing handcuffs.
 * Automatically tries silent sign-in once and presents the interactive Google button otherwise.
 */
@Composable
fun GoogleSignInGateScreen(
    onSignedIn: () -> Unit,
    soundEffects: SplashSoundEffects? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    val pulseTransition = rememberInfiniteTransition(label = "gate_pulse")
    val emblemScale by pulseTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1_600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "emblem_scale",
    )

    LaunchedEffect(Unit) {
        soundEffects?.playWhoosh()
        attemptAutoGoogleSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = {
                soundEffects?.playChime()
                onSignedIn()
            },
            onUnauthenticated = {},
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0x88061224),
                        Color(0x990A1C33),
                        Color(0xAA081529),
                    ),
                ),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xE60E1D33),
            border = BorderStroke(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    listOf(RadarCyan, Color(0xFF9C7CFF), SignalAmber),
                ),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .testTag("google_signin_gate_card"),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Futuristic TP emblem
                Box(
                    modifier = Modifier
                        .scale(emblemScale)
                        .size(76.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF00E5FF), Color(0xFF7C4DFF), Color(0xFFFFB300)),
                            ),
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF091426),
                        modifier = Modifier.size(68.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "T P",
                                fontFamily = FuturisticDisplayFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 22.sp,
                                color = RadarCyan,
                            )
                        }
                    }
                }

                Text(
                    text = "Trill Safe Hood",
                    fontFamily = CursiveBrandFont,
                    fontSize = 42.sp,
                    color = Color(0xFF66F0FF),
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = stringResource(R.string.google_signin_gate_title).uppercase(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FuturisticDisplayFont,
                        letterSpacing = 1.2.sp,
                    ),
                    color = SignalAmber,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = stringResource(R.string.google_signin_gate_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                )

                // Feature highlights in vivid full color
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    GateFeatureChip(Icons.Filled.Radio, "Radio", RadarCyan)
                    GateFeatureChip(Icons.Filled.Palette, "Full Color", SignalAmber)
                    GateFeatureChip(Icons.Filled.Map, "Live Map", SignalEmerald)
                    GateFeatureChip(Icons.Filled.Shield, "Safe Hood", Color(0xFFB388FF))
                }

                if (!authError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0x33FF4D5A),
                        border = BorderStroke(1.dp, Color(0xAAFF4D5A)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = authError.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFB4BA),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick = {
                        isSigningIn = true
                        authError = null
                        launchGoogleSignIn(
                            context = context,
                            credentialManager = credentialManager,
                            scope = scope,
                            onAuthSuccess = {
                                isSigningIn = false
                                soundEffects?.playChime()
                                onSignedIn()
                            },
                            onAuthError = { err ->
                                isSigningIn = false
                                authError = err
                            },
                            onAuthCancelled = {
                                isSigningIn = false
                            },
                        )
                    },
                    enabled = !isSigningIn,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RadarCyan,
                        contentColor = TextInverse,
                        disabledContainerColor = RadarCyan.copy(alpha = 0.5f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("app_google_signin_gate_button"),
                ) {
                    if (isSigningIn) {
                        CircularProgressIndicator(
                            color = TextInverse,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.size(10.dp))
                        Text(
                            text = "Signing in…",
                            fontFamily = FuturisticDisplayFont,
                            fontWeight = FontWeight.Bold,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Login,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.size(10.dp))
                        Text(
                            text = stringResource(R.string.google_signin_button),
                            fontFamily = FuturisticDisplayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                    }
                }

                Text(
                    text = "First account signed in becomes Admin.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary.copy(alpha = 0.65f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun GateFeatureChip(
    icon: ImageVector,
    label: String,
    accent: Color,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = accent.copy(alpha = 0.18f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
