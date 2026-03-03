package com.remoteshot.ui.client

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.remoteshot.client.QrScanner
import com.remoteshot.ui.theme.*
import androidx.activity.compose.rememberLauncherForActivityResult

@Composable
fun ClientScreen(
    onBack: () -> Unit,
    viewModel: ClientViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    // ZXing QR scanner launcher
    val qrLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        result.contents?.let { url -> viewModel.connectFromQr(url) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RsBackground)
    ) {
        // ── Live Preview (fills whole background when connected) ──────────
        uiState.previewBitmap?.let { bmp ->
            Image(
                bitmap            = bmp.asImageBitmap(),
                contentDescription = "Live preview",
                contentScale      = ContentScale.Fit,
                modifier          = Modifier.fillMaxSize()
            )
            // dim overlay for controls
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ── Top bar ───────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 48.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    viewModel.disconnect()
                    onBack()
                }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = RsTextPrimary)
                }
                Spacer(Modifier.width(8.dp))
                Text("Controller", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = RsTextPrimary)
                Spacer(Modifier.weight(1f))
                // Status dot
                val dotColor = when (uiState.connectionState) {
                    ConnectionState.CONNECTED   -> RsSuccess
                    ConnectionState.DISCOVERING -> RsWarning
                    ConnectionState.ERROR       -> RsError
                    else                        -> RsTextSecondary
                }
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }

            // ── Status message ────────────────────────────────────────────
            Text(
                text      = uiState.statusMessage,
                fontSize  = 13.sp,
                color     = RsTextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.weight(1f))

            // ── Not yet connected: show connect buttons ───────────────────
            AnimatedVisibility(
                visible = uiState.connectionState == ConnectionState.IDLE ||
                          uiState.connectionState == ConnectionState.DISCOVERING ||
                          uiState.connectionState == ConnectionState.ERROR,
                enter = fadeIn(tween(300)),
                exit  = fadeOut(tween(300))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Auto Discover
                    Button(
                        onClick   = { viewModel.startDiscovery() },
                        modifier  = Modifier.fillMaxWidth().height(54.dp),
                        shape     = RoundedCornerShape(14.dp),
                        colors    = ButtonDefaults.buttonColors(containerColor = RsSurface),
                        enabled   = uiState.connectionState != ConnectionState.DISCOVERING
                    ) {
                        if (uiState.connectionState == ConnectionState.DISCOVERING) {
                            CircularProgressIndicator(
                                modifier  = Modifier.size(18.dp),
                                color     = RsAccent,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Filled.Search, null, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            if (uiState.connectionState == ConnectionState.DISCOVERING) "Scanning…" else "Auto Discover",
                            fontSize = 15.sp, fontWeight = FontWeight.Medium
                        )
                    }

                    // Scan QR
                    Button(
                        onClick  = { QrScanner.launch(qrLauncher) },
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        shape    = RoundedCornerShape(14.dp),
                        colors   = ButtonDefaults.buttonColors(containerColor = RsAccent)
                    ) {
                        Icon(Icons.Filled.QrCodeScanner, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Scan QR Code", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            // ── Connected: camera controls ────────────────────────────────
            AnimatedVisibility(
                visible = uiState.connectionState == ConnectionState.CONNECTED,
                enter   = fadeIn(tween(400)) + slideInVertically { it / 2 },
                exit    = fadeOut(tween(200))
            ) {
                Column(
                    modifier            = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Zoom slider
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "Zoom  ×${"%.1f".format(uiState.zoomLevel)}",
                            fontSize = 13.sp, color = RsTextSecondary
                        )
                        Slider(
                            value         = uiState.zoomLevel,
                            onValueChange = { viewModel.setZoom(it) },
                            valueRange    = 1f..5f,
                            colors        = SliderDefaults.colors(thumbColor = RsAccent, activeTrackColor = RsAccent)
                        )
                    }

                    // Control row
                    Row(
                        modifier              = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment     = Alignment.CenterVertically
                    ) {
                        // Flash toggle
                        ControlButton(
                            icon    = when (uiState.flashMode) {
                                "on"   -> Icons.Filled.FlashOn
                                "auto" -> Icons.Filled.FlashAuto
                                else   -> Icons.Filled.FlashOff
                            },
                            label   = uiState.flashMode.replaceFirstChar { it.uppercase() },
                            onClick = { viewModel.cycleFlash() }
                        )

                        // Shutter (big red button)
                        FloatingActionButton(
                            onClick            = { viewModel.shutter() },
                            shape              = CircleShape,
                            containerColor     = RsAccent,
                            contentColor       = Color.White,
                            modifier           = Modifier.size(72.dp)
                        ) {
                            Icon(Icons.Filled.CameraAlt, "Shutter", modifier = Modifier.size(32.dp))
                        }

                        // Flip camera
                        ControlButton(
                            icon    = Icons.Filled.Cameraswitch,
                            label   = if (uiState.useFrontCamera) "Front" else "Back",
                            onClick = { viewModel.flipLens() }
                        )
                    }

                    // Record button
                    val recBg = if (uiState.isRecording) RsError else RsSurface
                    Button(
                        onClick  = { viewModel.toggleRecording() },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape    = RoundedCornerShape(14.dp),
                        colors   = ButtonDefaults.buttonColors(containerColor = recBg)
                    ) {
                        Icon(
                            if (uiState.isRecording) Icons.Filled.Stop else Icons.Filled.Videocam,
                            null, modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (uiState.isRecording) "Stop Recording" else "Start Recording",
                            fontSize = 15.sp, fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Disconnect
                    TextButton(onClick = { viewModel.disconnect() }) {
                        Text("Disconnect", color = RsError, fontSize = 13.sp)
                    }
                }
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun ControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick  = onClick,
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(RsSurface.copy(alpha = 0.7f))
        ) {
            Icon(icon, null, tint = RsTextPrimary, modifier = Modifier.size(24.dp))
        }
        Text(label, fontSize = 11.sp, color = RsTextSecondary)
    }
}
