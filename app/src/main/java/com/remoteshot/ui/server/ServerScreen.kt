package com.remoteshot.ui.server

import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.remoteshot.utils.QrGenerator

@Composable
fun ServerScreen(
    onBack: () -> Unit,
    viewModel: ServerViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val cameraController by viewModel.cameraController.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Keep a reference to the PreviewView so we can pass its surfaceProvider later
    var previewView by remember { mutableStateOf<PreviewView?>(null) }

    LaunchedEffect(Unit) {
        viewModel.startServer(lifecycleOwner)
    }

    // Re-bind CameraX every time the controller changes (i.e. when service connects/reconnects)
    LaunchedEffect(cameraController, previewView) {
        val ctrl = cameraController ?: return@LaunchedEffect
        val pv   = previewView   ?: return@LaunchedEffect
        ctrl.bindCamera(lifecycleOwner, pv.surfaceProvider)
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.stopServer() }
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
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text(
                    text = "📷  Server Mode",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Spacer(Modifier.weight(1f))
                // Status indicator
                Box(
                    modifier = Modifier
                        .background(
                            if (uiState.isRunning) Color(0xFF1B5E20) else Color(0xFF4E342E),
                            RoundedCornerShape(20.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (uiState.isRunning) "● LIVE" else "○ OFF",
                        color = if (uiState.isRunning) Color(0xFF69F0AE) else Color(0xFFFF7043),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // ─ Camera preview (local) ─────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color.Black)
            ) {
                // CameraX PreviewView — capture reference for the LaunchedEffect
                AndroidView(
                    factory = { ctx ->
                        PreviewView(ctx).apply {
                            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                            previewView = this
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Recording indicator
                AnimatedVisibility(
                    visible = uiState.cameraState.isRecording,
                    enter = fadeIn(), exit = fadeOut(),
                    modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .background(Color(0xCCB71C1C), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Videocam, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("REC", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }

            // ─ Server info + QR ───────────────────────────────────────────────
            if (uiState.isRunning) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF111827))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Scan QR on controller phone",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 13.sp
                    )

                    // QR Code
                    val qrBitmap: Bitmap? = remember(uiState.qrContent) {
                        if (uiState.qrContent.isNotEmpty()) QrGenerator.generate(uiState.qrContent, 256)
                        else null
                    }
                    qrBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "QR Code",
                            modifier = Modifier
                                .size(180.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Fit
                        )
                    }

                    Text(
                        text = "http://${uiState.ipAddress}:8080",
                        color = Color(0xFF4FC3F7),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                // Loading state
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color(0xFF4FC3F7))
                }
            }
        }
    }
}
