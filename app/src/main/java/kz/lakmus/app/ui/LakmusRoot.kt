package kz.lakmus.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kz.lakmus.app.ui.check.CheckScreen
import kz.lakmus.app.ui.guide.GuideScreen
import kz.lakmus.app.ui.guide.QuizScreen
import kz.lakmus.app.ui.history.HistoryScreen
import kz.lakmus.app.ui.result.ResultScreen
import kz.lakmus.app.ui.settings.SettingsScreen
import kz.lakmus.app.ui.settings.WelcomeScreen
import kz.lakmus.app.ui.stats.StatsScreen

private data class Tab(val route: String, val label: String, val icon: ImageVector, val selected: ImageVector)

private val tabs = listOf(
    Tab("check", "Проверка", Icons.Outlined.Shield, Icons.Filled.Shield),
    Tab("history", "История", Icons.Outlined.History, Icons.Filled.History),
    Tab("stats", "Статистика", Icons.Outlined.BarChart, Icons.Filled.BarChart),
    Tab("guide", "Справочник", Icons.Outlined.MenuBook, Icons.Filled.MenuBook),
)

fun NavHostController.openTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

@Composable
fun LakmusRoot(openRequest: String?, onOpenHandled: () -> Unit) {
    val nav = rememberNavController()
    val a = app()
    val settings by a.settings.state.collectAsStateWithLifecycle()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val showBar = route in tabs.map { it.route }
    val start = remember { if (settings.onboarded) "check" else "welcome" }

    LaunchedEffect(openRequest, route) {
        if (openRequest != null && route != null && route != "welcome") {
            when (openRequest) {
                "quiz" -> nav.navigate("quiz")
                else -> nav.openTab(openRequest)
            }
            onOpenHandled()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            AnimatedVisibility(showBar, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    tabs.forEach { t ->
                        val sel = route == t.route
                        NavigationBarItem(
                            selected = sel,
                            onClick = { nav.openTab(t.route) },
                            icon = { Icon(if (sel) t.selected else t.icon, null) },
                            label = { Text(t.label) },
                            colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer),
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = start,
            modifier = Modifier.padding(padding),
            enterTransition = { fadeIn() },
            exitTransition = { fadeOut() },
        ) {
            composable("welcome") {
                WelcomeScreen(onDone = {
                    nav.navigate("check") { popUpTo("welcome") { inclusive = true } }
                })
            }
            composable("check") {
                CheckScreen(
                    openResult = { id -> nav.navigate("result/$id") },
                    openSettings = { nav.navigate("settings") },
                    openHistory = { nav.openTab("history") },
                )
            }
            composable("history") {
                HistoryScreen(openResult = { id -> nav.navigate("result/$id") })
            }
            composable("stats") { StatsScreen(openCheck = { nav.openTab("check") }) }
            composable("guide") { GuideScreen(openQuiz = { nav.navigate("quiz") }) }
            composable(
                "result/{id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
                enterTransition = { slideInHorizontally { it / 3 } + fadeIn() },
                popExitTransition = { slideOutHorizontally { it / 3 } + fadeOut() },
            ) { e ->
                ResultScreen(id = e.arguments!!.getLong("id"), onBack = { nav.popBackStack() })
            }
            composable(
                "quiz",
                enterTransition = { slideInVertically { it / 4 } + fadeIn() },
                popExitTransition = { slideOutVertically { it / 4 } + fadeOut() },
            ) { QuizScreen(onBack = { nav.popBackStack() }) }
            composable(
                "settings",
                enterTransition = { slideInHorizontally { it / 3 } + fadeIn() },
                popExitTransition = { slideOutHorizontally { it / 3 } + fadeOut() },
            ) { SettingsScreen(onBack = { nav.popBackStack() }) }
        }
    }
}
