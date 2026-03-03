package com.remoteshot.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.remoteshot.ui.theme.*

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToServer: () -> Unit,
    onNavigateToClient: () -> Unit
) {
    val isServerMode by viewModel.isServerMode.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(RsBackground, RsPrimary, RsSecondary)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(40.dp))
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(RsAccent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector        = Icons.Filled.CameraAlt,
                        contentDescription = "App icon",
                        tint               = RsAccent,
                        modifier           = Modifier.size(44.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text       = "RemoteShot",
                    fontSize   = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color      = RsTextPrimary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text      = "Control your camera remotely over WiFi",
                    fontSize  = 14.sp,
                    color     = RsTextSecondary,
                    textAlign = TextAlign.Center
                )
            }

            // Mode Selector Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape    = RoundedCornerShape(24.dp),
                colors   = CardDefaults.cardColors(containerColor = RsSurface.copy(alpha = 0.6f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text       = "Select Role",
                        fontSize   = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color      = RsTextPrimary
                    )
                    Spacer(Modifier.height(20.dp))

                    // Toggle row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(RsBackground.copy(alpha = 0.5f))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ModeTab(
                            label      = "📷  Server",
                            subtitle   = "Camera Phone",
                            selected   = isServerMode,
                            onClick    = { viewModel.setMode(true) },
                            modifier   = Modifier.weight(1f)
                        )
                        ModeTab(
                            label      = "🎮  Client",
                            subtitle   = "Controller Phone",
                            selected   = !isServerMode,
                            onClick    = { viewModel.setMode(false) },
                            modifier   = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    // Info text
                    val infoText = if (isServerMode)
                        "This phone will act as the camera.\nRun on your Android 12 phone."
                    else
                        "This phone will control the camera.\nRun on your Android 8/9 phone."

                    Text(
                        text      = infoText,
                        fontSize  = 13.sp,
                        color     = RsTextSecondary,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    )
                }
            }

            // Continue Button
            val targetColor by animateColorAsState(
                targetValue = if (isServerMode) RsAccent else Color(0xFF1565C0),
                animationSpec = tween(300), label = "btnColor"
            )

            Button(
                onClick  = { if (isServerMode) onNavigateToServer() else onNavigateToClient() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .shadow(8.dp, RoundedCornerShape(16.dp)),
                shape    = RoundedCornerShape(16.dp),
                colors   = ButtonDefaults.buttonColors(containerColor = targetColor)
            ) {
                Icon(
                    imageVector        = if (isServerMode) Icons.Filled.CameraAlt else Icons.Filled.PhoneAndroid,
                    contentDescription = null,
                    modifier           = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text       = if (isServerMode) "Open Camera Server" else "Open Controller",
                    fontSize   = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ModeTab(
    label: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue   = if (selected) RsAccent else Color.Transparent,
        animationSpec = tween(250),
        label         = "tabBg"
    )
    val elevation by animateDpAsState(
        targetValue   = if (selected) 6.dp else 0.dp,
        animationSpec = tween(250),
        label         = "tabElev"
    )

    Surface(
        onClick    = onClick,
        modifier   = modifier
            .clip(RoundedCornerShape(12.dp))
            .shadow(elevation, RoundedCornerShape(12.dp)),
        color      = bgColor,
        shape      = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier            = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text       = label,
                fontSize   = 15.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color      = if (selected) Color.White else RsTextSecondary
            )
            Text(
                text     = subtitle,
                fontSize = 11.sp,
                color    = if (selected) Color.White.copy(alpha = 0.8f) else RsTextSecondary.copy(alpha = 0.6f)
            )
        }
    }
}
