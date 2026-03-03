package com.remoteshot

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.remoteshot.ui.client.ClientScreen
import com.remoteshot.ui.home.HomeScreen
import com.remoteshot.ui.home.HomeViewModel
import com.remoteshot.ui.server.ServerScreen
import com.remoteshot.ui.theme.RemoteShotTheme
import dagger.hilt.android.AndroidEntryPoint

sealed class Screen(val route: String) {
    object Home   : Screen("home")
    object Server : Screen("server")
    object Client : Screen("client")
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RemoteShotTheme {
                val navController        = rememberNavController()
                val homeViewModel: HomeViewModel = hiltViewModel()
                val isServerMode by homeViewModel.isServerMode.collectAsState(initial = true)

                NavHost(
                    navController    = navController,
                    startDestination = Screen.Home.route,
                    enterTransition  = {
                        slideIntoContainer(
                            AnimatedContentTransitionScope.SlideDirection.Left,
                            animationSpec = tween(300)
                        )
                    },
                    exitTransition = {
                        slideOutOfContainer(
                            AnimatedContentTransitionScope.SlideDirection.Left,
                            animationSpec = tween(300)
                        )
                    },
                    popEnterTransition = {
                        slideIntoContainer(
                            AnimatedContentTransitionScope.SlideDirection.Right,
                            animationSpec = tween(300)
                        )
                    },
                    popExitTransition = {
                        slideOutOfContainer(
                            AnimatedContentTransitionScope.SlideDirection.Right,
                            animationSpec = tween(300)
                        )
                    }
                ) {
                    composable(Screen.Home.route) {
                        HomeScreen(
                            viewModel    = homeViewModel,
                            onNavigateToServer = { navController.navigate(Screen.Server.route) },
                            onNavigateToClient = { navController.navigate(Screen.Client.route) }
                        )
                    }
                    composable(Screen.Server.route) {
                        ServerScreen(onBack = { navController.popBackStack() })
                    }
                    composable(Screen.Client.route) {
                        ClientScreen(onBack = { navController.popBackStack() })
                    }
                }
            }
        }
    }
}
