package com.remoteshot.ui.server

import android.Manifest
import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.remoteshot.server.ServerService
import com.remoteshot.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerScreen(
    onBack: () -> Unit,
    viewModel: ServerViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    // Permission launcher: Camera + Record Audio
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.CAMERA] == true &&
                      perms[Manifest.permission.RECORD_AUDIO] == true
        if (granted) viewModel.startServer()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(RsBackground, RsPrimary)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier          = Modifier
                    .fillMaxWidth()
                    .padding(top = 48.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = RsTextPrimary)
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text       = "Camera Server",
                    fontSize   = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color      = RsTextPrimary
                )
            }

            Spacer(Modifier.height(12.dp))

            // Status card
            StatusCard(isRunning = uiState.isRunning, message = uiState.statusMessage)

            Spacer(Modifier.height(20.dp))

            // QR code
            AnimatedVisibility(
                visible       = uiState.isRunning && uiState.qrBitmap != null,
                enter         = fadeIn(tween(400)) + expandVertically(tween(400)),
                exit          = fadeOut(tween(250)) + shrinkVertically(tween(250))
            ) {
                uiState.qrBitmap?.let { bmp ->
                    QrCodeCard(bitmap = bmp, url = "http://${uiState.ipAddress}:${uiState.port}")
                }
            }

            Spacer(Modifier.weight(1f))

            // Start / Stop button
            if (!uiState.isRunning) {
                Button(
                    onClick = {
                        permissionLauncher.launch(arrayOf(
                            Manifest.permission.CAMERA,
                            Manifest.permission.RECORD_AUDIO
                        ))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape  = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RsAccent)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Start Server", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            } else {
                OutlinedButton(
                    onClick  = { viewModel.stopServer() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape    = RoundedCornerShape(16.dp),
                    border   = ButtonDefaults.outlinedButtonBorder.copy(),
                    colors   = ButtonDefaults.outlinedButtonColors(contentColor = RsError)
                ) {
                    Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Stop Server", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun StatusCard(isRunning: Boolean, message: String) {
    val bg    = if (isRunning) RsSuccess.copy(alpha = 0.15f) else RsError.copy(alpha = 0.12f)
    val dot   = if (isRunning) RsSuccess else RsError
    val label = if (isRunning) "ONLINE" else "OFFLINE"

    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(16.dp),
        colors    = CardDefaults.cardColors(containerColor = bg)
    ) {
        Row(
            modifier          = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(dot)
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = dot)
                Text(message, fontSize = 13.sp, color = RsTextSecondary)
            }
        }
    }
}

@Composable
private fun QrCodeCard(bitmap: Bitmap, url: String) {
    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(20.dp),
        colors    = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.08f))
    ) {
        Column(
            modifier            = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Scan to Connect",
                fontSize   = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color      = RsTextPrimary
            )
            Spacer(Modifier.height(12.dp))
            Image(
                bitmap             = bitmap.asImageBitmap(),
                contentDescription = "QR Code",
                modifier           = Modifier
                    .size(220.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(2.dp, RsAccent, RoundedCornerShape(12.dp))
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text      = url,
                fontSize  = 12.sp,
                color     = RsTextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
