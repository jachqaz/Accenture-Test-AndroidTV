/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.tv.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.accenture.test.androidtv.tv.R
import com.accenture.test.androidtv.tv.ui.components.ScreenPadding
import com.accenture.test.androidtv.tv.ui.detail.DetailScreen
import com.accenture.test.androidtv.tv.ui.home.HomeScreen
import com.accenture.test.androidtv.tv.ui.player.PlayerScreen
import com.accenture.test.androidtv.tv.ui.search.SearchScreen
import com.accenture.test.androidtv.tv.ui.theme.Night
import com.accenture.test.androidtv.tv.ui.theme.Teal
import com.accenture.test.androidtv.tv.ui.theme.Violet

object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val ID_ARG = "id"
    const val DETAIL = "detail/{$ID_ARG}"
    const val PLAYER = "player/{$ID_ARG}"

    fun detail(id: String) = "detail/${android.net.Uri.encode(id)}"
    fun player(id: String) = "player/${android.net.Uri.encode(id)}"
}

private enum class TopDestination(val route: String, val labelRes: Int) {
    Home(Routes.HOME, R.string.nav_home),
    Search(Routes.SEARCH, R.string.nav_search),
}

@Composable
fun AppNavigation(navController: NavHostController = rememberNavController()) {
    val idArg = listOf(navArgument(Routes.ID_ARG) { type = NavType.StringType })
    NavHost(navController, startDestination = Routes.HOME, modifier = Modifier.fillMaxSize().background(Night)) {
        composable(Routes.HOME) {
            TopLevel(TopDestination.Home, navController) {
                HomeScreen(
                    onOpenDetail = { navController.navigate(Routes.detail(it)) },
                    onPlay = { navController.navigate(Routes.player(it)) },
                )
            }
        }
        composable(Routes.SEARCH) {
            TopLevel(TopDestination.Search, navController) {
                SearchScreen(onOpenDetail = { navController.navigate(Routes.detail(it)) })
            }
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

@Composable
private fun TopLevel(selected: TopDestination, navController: NavHostController, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.padding(horizontal = ScreenPadding, vertical = 16.dp).focusRestorer(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.brand),
                style = MaterialTheme.typography.titleLarge,
                color = Teal,
                modifier = Modifier.padding(end = 24.dp),
            )
            TopDestination.entries.forEach { destination ->
                NavChip(
                    label = stringResource(destination.labelRes),
                    selected = destination == selected,
                    onClick = {
                        if (destination != selected) {
                            navController.navigate(destination.route) {
                                popUpTo(Routes.HOME) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                )
            }
        }
        content()
    }
}

@Composable
private fun NavChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) Violet else Night,
            focusedContainerColor = if (selected) Violet else MaterialTheme.colorScheme.surfaceVariant,
        ),
        border = ClickableSurfaceDefaults.border(focusedBorder = Border(BorderStroke(3.dp, Teal), shape = shape)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )
    }
}
