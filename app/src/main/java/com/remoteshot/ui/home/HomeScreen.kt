package com.remoteshot.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun HomeScreen(
    onNavigateToServer: () -> Unit,
    onNavigateToClient: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val isServerMode by viewModel.isServerMode.collectAsState()

    val gradientColors = if (isServerMode) {
        listOf(Color(0xFF0D1B2A), Color(0xFF1B3A6B), Color(0xFF0D2954))
    } else {
        listOf(Color(0xFF0D1B2A), Color(0xFF2D0B5C), Color(0xFF1A0640))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(gradientColors))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(32.dp)
        ) {
            // ─ App Logo ───────────────────────────────────────────────────────
            AppHeader()

            // ─ Mode card ──────────────────────────────────────────────────────
            ModeToggleCard(
                isServerMode = isServerMode,
                onToggle = { viewModel.setServerMode(it) }
            )

            // ─ Launch button ──────────────────────────────────────────────────
            LaunchButton(
                isServerMode = isServerMode,
                onClick = if (isServerMode) onNavigateToServer else onNavigateToClient
            )

            // ─ Hint text ──────────────────────────────────────────────────────
            AnimatedVisibility(
                visible = true,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Text(
                    text = if (isServerMode)
                        "This phone streams camera & waits for commands"
                    else
                        "This phone discovers & controls the camera phone",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun AppHeader() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .shadow(16.dp, CircleShape)
                .background(
                    Brush.radialGradient(listOf(Color(0xFF4FC3F7), Color(0xFF0288D1))),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Camera,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(40.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = "RemoteShot",
            fontSize = 32.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White
        )
        Text(
            text = "Solo Creator Camera Remote",
            fontSize = 13.sp,
            color = Color.White.copy(alpha = 0.6f)
        )
    }
}

@Composable
private fun ModeToggleCard(isServerMode: Boolean, onToggle: (Boolean) -> Unit) {
    val alpha by animateFloatAsState(
        targetValue = if (isServerMode) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium), label = "alpha"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.08f)
    ) {
        Column(Modifier.padding(24.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isServerMode) "📷  Server Mode" else "🎮  Client Mode",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = if (isServerMode) "Camera Phone" else "Controller Phone",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.55f)
                    )
                }
                Switch(
                    checked = isServerMode,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF4FC3F7),
                        checkedTrackColor = Color(0xFF01579B),
                        uncheckedThumbColor = Color(0xFFCE93D8),
                        uncheckedTrackColor = Color(0xFF4A148C)
                    )
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ModeChip(
                    label = "Server",
                    icon = Icons.Default.Camera,
                    selected = isServerMode,
                    selectedColor = Color(0xFF4FC3F7),
                    onClick = { onToggle(true) },
                    modifier = Modifier.weight(1f)
                )
                ModeChip(
                    label = "Client",
                    icon = Icons.Default.PhoneAndroid,
                    selected = !isServerMode,
                    selectedColor = Color(0xFFCE93D8),
                    onClick = { onToggle(false) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ModeChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    selectedColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (selected) selectedColor.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f)
    val borderColor = if (selected) selectedColor else Color.White.copy(alpha = 0.15f)

    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = bgColor),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            borderColor
        )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) selectedColor else Color.White.copy(alpha = 0.5f),
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            color = if (selected) selectedColor else Color.White.copy(alpha = 0.5f),
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = 14.sp
        )
    }
}

@Composable
private fun LaunchButton(isServerMode: Boolean, onClick: () -> Unit) {
    val colors = if (isServerMode) {
        Brush.horizontalGradient(listOf(Color(0xFF0288D1), Color(0xFF4FC3F7)))
    } else {
        Brush.horizontalGradient(listOf(Color(0xFF6A1B9A), Color(0xFFCE93D8)))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .shadow(12.dp, RoundedCornerShape(16.dp))
            .background(colors, RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        Button(
            onClick = onClick,
            modifier = Modifier.fillMaxSize(),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(16.dp),
            elevation = ButtonDefaults.buttonElevation(0.dp)
        ) {
            Text(
                text = if (isServerMode) "Start as Server →" else "Launch Controller →",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}
