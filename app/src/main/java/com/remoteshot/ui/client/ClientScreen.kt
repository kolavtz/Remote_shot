package com.remoteshot.ui.client

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.journeyapps.barcodescanner.ScanContract
import com.remoteshot.client.QrScanner

@Composable
fun ClientScreen(
    onBack: () -> Unit,
    viewModel: ClientViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    // QR scanner launcher
    val qrLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        QrScanner.handleResult(result)?.let { server ->
            viewModel.connectToServer(server)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0E1A))
    ) {
        Column(Modifier.fillMaxSize()) {
            // ─ Top bar ────────────────────────────────────────────────────────
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, null, tint = Color.White)
                }
                Text(
                    "🎮  Controller",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Spacer(Modifier.weight(1f))
                ConnectionBadge(uiState.status)
            }

            // ─ Preview area ───────────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color(0xFF060912))
            ) {
                when {
                    uiState.previewFrame != null -> LivePreview(uiState.previewFrame!!)
                    uiState.status == ConnectionStatus.SCANNING -> ScanningOverlay()
                    else -> NoConnectionOverlay(
                        onScanQr = { qrLauncher.launch(QrScanner.buildOptions()) },
                        onAutoDiscover = { viewModel.startAutoDiscover() }
                    )
                }

                // Error snackbar
                uiState.errorMessage?.let { msg ->
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(12.dp),
                        color = Color(0xFFB71C1C),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = msg,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // ─ Controls bar ───────────────────────────────────────────────────
            if (uiState.status == ConnectionStatus.CONNECTED) {
                ControlsBar(
                    uiState = uiState,
                    onShutter = { viewModel.shutter() },
                    onRecord = { viewModel.toggleRecording() },
                    onFlip = { viewModel.flipLens() },
                    onFlash = { viewModel.toggleFlash() },
                    onDisconnect = { viewModel.disconnect() },
                    onZoom = { viewModel.setZoom(it) }
                )
            }
        }
    }
}

@Composable
private fun ConnectionBadge(status: ConnectionStatus) {
    val (label, color) = when (status) {
        ConnectionStatus.IDLE -> "IDLE" to Color(0xFF616161)
        ConnectionStatus.SCANNING -> "SCANNING" to Color(0xFFF9A825)
        ConnectionStatus.CONNECTED -> "CONNECTED" to Color(0xFF2E7D32)
        ConnectionStatus.ERROR -> "ERROR" to Color(0xFFB71C1C)
    }
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
            .padding(horizontal = 10.dp, vertical = 3.dp)
    ) {
        Text(text = "● $label", color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun LivePreview(frame: Bitmap) {
    Image(
        bitmap = frame.asImageBitmap(),
        contentDescription = "Camera preview",
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Fit
    )
}

@Composable
private fun ScanningOverlay() {
    val pulse = rememberInfiniteTransition(label = "pulse")
    val scale by pulse.animateFloat(
        initialValue = 0.9f, targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "scale"
    )
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.Wifi, null,
            tint = Color(0xFF4FC3F7),
            modifier = Modifier
                .size(64.dp)
                .scale(scale)
        )
        Spacer(Modifier.height(16.dp))
        Text("Scanning for servers…", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))
        CircularProgressIndicator(color = Color(0xFF4FC3F7), modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
    }
}

@Composable
private fun NoConnectionOverlay(onScanQr: () -> Unit, onAutoDiscover: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.CameraAlt, null, tint = Color.White.copy(alpha = 0.2f), modifier = Modifier.size(80.dp))
        Spacer(Modifier.height(24.dp))
        Text("No Camera Connected", color = Color.White.copy(alpha = 0.6f), fontSize = 16.sp, fontWeight = FontWeight.Medium)
        Text("Connect to a RemoteShot server on your WiFi", color = Color.White.copy(0.4f), fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(32.dp))
        // QR button
        Button(
            onClick = onScanQr,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF01579B)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.QrCodeScanner, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Scan QR Code")
        }
        Spacer(Modifier.height(12.dp))
        // Auto-discover button
        OutlinedButton(
            onClick = onAutoDiscover,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF4FC3F7)),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF4FC3F7).copy(alpha = 0.5f))
        ) {
            Icon(Icons.Default.Wifi, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Auto Discover")
        }
    }
}

@Composable
private fun ControlsBar(
    uiState: ClientUiState,
    onShutter: () -> Unit,
    onRecord: () -> Unit,
    onFlip: () -> Unit,
    onFlash: () -> Unit,
    onDisconnect: () -> Unit,
    onZoom: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0F172A))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Zoom slider
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.ZoomOut, null, tint = Color.White.copy(0.6f), modifier = Modifier.size(18.dp))
            Slider(
                value = uiState.zoomLevel,
                onValueChange = onZoom,
                valueRange = 1f..8f,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                colors = SliderDefaults.colors(thumbColor = Color(0xFF4FC3F7), activeTrackColor = Color(0xFF4FC3F7))
            )
            Icon(Icons.Default.ZoomIn, null, tint = Color.White.copy(0.6f), modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = "×${String.format("%.1f", uiState.zoomLevel)}",
                color = Color(0xFF4FC3F7),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }

        // Action buttons row
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Flip lens
            ControlIconButton(
                icon = Icons.Default.FlipCameraAndroid,
                label = if (uiState.lensFacing == "back") "Rear" else "Front",
                onClick = onFlip,
                tint = Color(0xFF90CAF9)
            )

            // Record button
            RecordButton(isRecording = uiState.isRecording, onClick = onRecord)

            // Shutter
            ShutterButton(onClick = onShutter)

            // Flash
            ControlIconButton(
                icon = when (uiState.flashMode) {
                    "on" -> Icons.Default.FlashOn
                    "auto" -> Icons.Default.FlashAuto
                    else -> Icons.Default.FlashOff
                },
                label = uiState.flashMode.replaceFirstChar { it.uppercase() },
                onClick = onFlash,
                tint = when (uiState.flashMode) {
                    "on" -> Color(0xFFFFD54F)
                    "auto" -> Color(0xFFFFF176)
                    else -> Color.White.copy(0.4f)
                }
            )

            // Disconnect
            ControlIconButton(
                icon = Icons.Default.LinkOff,
                label = "Disc.",
                onClick = onDisconnect,
                tint = Color(0xFFEF9A9A)
            )
        }
    }
}

@Composable
private fun ShutterButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(72.dp)
            .shadow(8.dp, CircleShape)
            .background(Color.White, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        IconButton(onClick = onClick, modifier = Modifier.fillMaxSize()) {
            Icon(
                Icons.Default.Camera,
                contentDescription = "Shutter",
                tint = Color(0xFF0A0E1A),
                modifier = Modifier.size(36.dp)
            )
        }
    }
}

@Composable
private fun RecordButton(isRecording: Boolean, onClick: () -> Unit) {
    val color by animateColorAsState(
        targetValue = if (isRecording) Color(0xFFE53935) else Color(0x33E53935),
        label = "recordBtn"
    )
    Box(
        modifier = Modifier
            .size(56.dp)
            .shadow(6.dp, CircleShape)
            .background(color, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        IconButton(onClick = onClick, modifier = Modifier.fillMaxSize()) {
            Icon(
                imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Videocam,
                contentDescription = if (isRecording) "Stop" else "Record",
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun ControlIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onClick) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(28.dp))
        }
        Text(label, color = tint, fontSize = 10.sp)
    }
}
