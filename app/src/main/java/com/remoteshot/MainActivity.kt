package com.remoteshot

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.remoteshot.ui.client.ClientScreen
import com.remoteshot.ui.home.HomeScreen
import com.remoteshot.ui.server.ServerScreen
import dagger.hilt.android.AndroidEntryPoint

private object Routes {
    const val HOME = "home"
    const val SERVER = "server"
    const val CLIENT = "client"
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val requiredPermissions: Array<String> get() {
        val base = arrayOf(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO
        )
        val storage = if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else emptyArray()
        val notifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.POST_NOTIFICATIONS)
        } else emptyArray()
        return base + storage + notifications
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* proceed regardless – we check at use-time */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        permissionLauncher.launch(requiredPermissions)
        setContent {
            RemoteShotTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    RemoteShotNavGraph()
                }
            }
        }
    }
}

@Composable
private fun RemoteShotNavGraph() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                onNavigateToServer = { navController.navigate(Routes.SERVER) },
                onNavigateToClient = { navController.navigate(Routes.CLIENT) }
            )
        }
        composable(Routes.SERVER) {
            ServerScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.CLIENT) {
            ClientScreen(onBack = { navController.popBackStack() })
        }
    }
}

@Composable
private fun RemoteShotTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = androidx.compose.material3.darkColorScheme(
            primary = androidx.compose.ui.graphics.Color(0xFF4FC3F7),
            background = androidx.compose.ui.graphics.Color(0xFF0A0E1A),
            surface = androidx.compose.ui.graphics.Color(0xFF111827),
            onBackground = androidx.compose.ui.graphics.Color.White,
            onSurface = androidx.compose.ui.graphics.Color.White
        ),
        content = content
    )
}
