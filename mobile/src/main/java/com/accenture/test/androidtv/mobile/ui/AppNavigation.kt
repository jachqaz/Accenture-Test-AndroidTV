/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.accenture.test.androidtv.mobile.R
import com.accenture.test.androidtv.mobile.ui.detail.DetailScreen
import com.accenture.test.androidtv.mobile.ui.home.HomeScreen
import com.accenture.test.androidtv.mobile.ui.player.PlayerScreen
import com.accenture.test.androidtv.mobile.ui.search.SearchScreen
import com.accenture.test.androidtv.mobile.ui.theme.Night
import com.accenture.test.androidtv.mobile.ui.theme.Panel
import com.accenture.test.androidtv.mobile.ui.theme.Teal

object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val ID_ARG = "id"
    const val DETAIL = "detail/{$ID_ARG}"
    const val PLAYER = "player/{$ID_ARG}"

    fun detail(id: String) = "detail/${android.net.Uri.encode(id)}"
    fun player(id: String) = "player/${android.net.Uri.encode(id)}"
}

private enum class TopDestination(val route: String, val labelRes: Int, val icon: ImageVector) {
    Home(Routes.HOME, R.string.nav_home, Icons.Filled.Home),
    Search(Routes.SEARCH, R.string.nav_search, Icons.Filled.Search),
}

@Composable
fun AppNavigation(navController: NavHostController = rememberNavController()) {
    val idArg = listOf(navArgument(Routes.ID_ARG) { type = NavType.StringType })
    val route by navController.currentBackStackEntryAsState()
    val current = route?.destination?.route
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Night,
        contentWindowInsets = WindowInsets(0),
        bottomBar = { if (TopDestination.entries.any { it.route == current }) BottomBar(current, navController) },
    ) { padding ->
        NavHost(
            navController,
            startDestination = Routes.HOME,
            modifier = Modifier.fillMaxSize().background(Night).padding(padding),
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    onOpenDetail = { navController.navigate(Routes.detail(it)) },
                    onPlay = { navController.navigate(Routes.player(it)) },
                )
            }
            composable(Routes.SEARCH) {
                SearchScreen(onOpenDetail = { navController.navigate(Routes.detail(it)) })
            }
            composable(Routes.DETAIL, idArg) { entry ->
                DetailScreen(
                    titleId = entry.arguments?.getString(Routes.ID_ARG).orEmpty(),
                    onPlay = { navController.navigate(Routes.player(it)) },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.PLAYER, idArg) { entry ->
                PlayerScreen(
                    titleId = entry.arguments?.getString(Routes.ID_ARG).orEmpty(),
                    onExit = { navController.popBackStack() },
                )
            }
        }
    }
}

@Composable
private fun BottomBar(current: String?, navController: NavHostController) {
    NavigationBar(containerColor = Panel) {
        TopDestination.entries.forEach { destination ->
            val label = stringResource(destination.labelRes)
            NavigationBarItem(
                selected = destination.route == current,
                onClick = {
                    if (destination.route != current) {
                        navController.navigate(destination.route) {
                            popUpTo(Routes.HOME) { inclusive = destination == TopDestination.Home }
                            launchSingleTop = true
                        }
                    }
                },
                icon = { Icon(destination.icon, contentDescription = null) },
                label = { Text(label) },
                colors = NavigationBarItemDefaults.colors(indicatorColor = Teal.copy(alpha = 0.25f)),
            )
        }
    }
}
