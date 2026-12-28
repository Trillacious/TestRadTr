package com.trillai.trillestradio.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trillai.trillestradio.R
import com.trillai.trillestradio.audio.SplashSoundEffects
import com.trillai.trillestradio.ui.theme.CursiveBrandFont
import com.trillai.trillestradio.ui.theme.DispatchCrimson
import com.trillai.trillestradio.ui.theme.FuturisticDisplayFont
import com.trillai.trillestradio.ui.theme.ObsidianBg
import com.trillai.trillestradio.ui.theme.SurfaceDeck
import com.trillai.trillestradio.ui.theme.TextPrimary
import com.trillai.trillestradio.ui.theme.TextSecondary

/**
 * Full-screen lockout splash rendered over the live bouncing handcuffs when an Admin bans a user.
 */
@Composable
fun BannedLockoutScreen(
    banReason: String,
    userEmail: String?,
    onSignOut: () -> Unit,
    soundEffects: SplashSoundEffects? = null,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(Unit) {
        soundEffects?.playLockout()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.56f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SurfaceDeck.copy(alpha = 0.90f),
            border = BorderStroke(2.dp, DispatchCrimson.copy(alpha = 0.78f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("banned_lockout_card"),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.cuffs_red),
                    contentDescription = "Red handcuffs lockout graphic",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(136.dp),
                )
                Text(
                    text = "Trill Safe Hood",
                    fontFamily = CursiveBrandFont,
                    fontSize = 36.sp,
                    color = DispatchCrimson,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.banned_title),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = FuturisticDisplayFont,
                        letterSpacing = 0.6.sp,
                    ),
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("banned_headline"),
                )
                Text(
                    text = stringResource(R.string.banned_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                )
                if (banReason.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DispatchCrimson.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, DispatchCrimson.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "REASON",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FuturisticDisplayFont),
                                color = DispatchCrimson,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = banReason,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                            )
                        }
                    }
                }
                if (!userEmail.isNullOrBlank()) {
                    Text(
                        text = userEmail,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = DispatchCrimson, contentColor = TextPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("banned_sign_out_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("Sign Out", fontFamily = FuturisticDisplayFont, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
