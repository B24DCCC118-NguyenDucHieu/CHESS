package com.nnk.chessena.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nnk.chessena.ChessenaApp
import com.nnk.chessena.data.local.Session
import com.nnk.chessena.engine.Difficulty
import com.nnk.chessena.ui.screens.auth.LoginScreen
import com.nnk.chessena.ui.screens.auth.RegisterScreen
import com.nnk.chessena.ui.screens.home.HomeScreen
import com.nnk.chessena.ui.screens.learn.LearnScreen
import com.nnk.chessena.ui.screens.online.OnlineGameScreen
import com.nnk.chessena.ui.screens.play.GameConfig
import com.nnk.chessena.ui.screens.play.GameMode
import com.nnk.chessena.ui.screens.play.GameScreen
import com.nnk.chessena.ui.screens.play.PlaySetupScreen
import com.nnk.chessena.ui.screens.profile.ProfileScreen
import com.nnk.chessena.ui.screens.puzzle.PuzzleListScreen
import com.nnk.chessena.ui.screens.puzzle.PuzzleScreen
import com.nnk.chessena.ui.screens.ranking.RankingScreen
import com.nnk.chessena.ui.screens.settings.SettingsScreen
import com.nnk.chessena.ui.theme.AppColors

object Routes {
    const val HOME = "home"
    const val PUZZLES = "puzzles"
    const val LEARN = "learn"
    const val RANKING = "ranking"
    const val PROFILE = "profile"
    const val LOGIN = "login?info={info}"
    const val REGISTER = "register"
    const val SETUP = "setup/{mode}"
    const val GAME = "game/{mode}/{difficulty}/{color}/{minutes}"
    const val ONLINE = "online"
    const val PUZZLE = "puzzle/{index}"
    const val SETTINGS = "settings"

    fun login(info: String? = null) = if (info == null) "login" else "login?info=${android.net.Uri.encode(info)}"
    fun setup(mode: GameMode) = "setup/${mode.name}"
    fun game(c: GameConfig) = "game/${c.mode.name}/${c.difficulty.name}/${c.playerColor}/${c.minutes}"
    fun puzzle(i: Int) = "puzzle/$i"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab(Routes.HOME, "Trang chủ", Icons.Filled.Home),
    Tab(Routes.PUZZLES, "Câu đố", Icons.Filled.Extension),
    Tab(Routes.LEARN, "Học", Icons.Filled.School),
    Tab(Routes.RANKING, "Xếp hạng", Icons.Filled.EmojiEvents),
    Tab(Routes.PROFILE, "Hồ sơ", Icons.Filled.Person),
)

/**
 * Chuyển tab ở thanh dưới. Về Trang chủ thì chỉ pop về HOME: nếu navigate(HOME) với
 * restoreState = true, Navigation sẽ khôi phục lại back stack vừa lưu (tab cũ) nên kẹt ở tab đó.
 */
private fun NavHostController.navigateToTab(route: String) {
    if (route == Routes.HOME) {
        popBackStack(Routes.HOME, inclusive = false)
        return
    }
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChessenaNavHost(nav: NavHostController = rememberNavController()) {
    val app = LocalContext.current.applicationContext as ChessenaApp
    val session by app.session.session.collectAsState(initial = Session(null, null))
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    val showBottomBar = TABS.any { it.route == current }

    Scaffold(
        containerColor = AppColors.Background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = AppColors.Surface) {
                    TABS.forEach { tab ->
                        NavigationBarItem(
                            selected = current == tab.route,
                            onClick = { nav.navigateToTab(tab.route) },
                            icon = { Icon(tab.icon, tab.label) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = AppColors.Primary,
                                selectedTextColor = AppColors.Primary,
                                indicatorColor = AppColors.SurfaceHigh,
                                unselectedIconColor = AppColors.TextSecondary,
                                unselectedTextColor = AppColors.TextSecondary,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).consumeWindowInsets(padding)) {
            NavHost(navController = nav, startDestination = Routes.HOME) {
                composable(Routes.HOME) {
                    HomeScreen(
                        onPlayOnline = { nav.navigate(if (session.isLoggedIn) Routes.ONLINE else Routes.login()) },
                        onPlayBot = { nav.navigate(Routes.setup(GameMode.AI)) },
                        onPlayLocal = { nav.navigate(Routes.setup(GameMode.LOCAL)) },
                        onPuzzle = { nav.navigateToTab(Routes.PUZZLES) },
                        onLearn = { nav.navigateToTab(Routes.LEARN) },
                        onLogin = { nav.navigate(Routes.login()) },
                        onProfile = { nav.navigateToTab(Routes.PROFILE) },
                    )
                }
                composable(Routes.PUZZLES) { PuzzleListScreen(onOpen = { nav.navigate(Routes.puzzle(it)) }) }
                composable(Routes.LEARN) { LearnScreen() }
                composable(Routes.RANKING) { RankingScreen(session.username, onLogin = { nav.navigate(Routes.login()) }) }
                composable(Routes.PROFILE) {
                    ProfileScreen(onLogin = { nav.navigate(Routes.login()) }, onSettings = { nav.navigate(Routes.SETTINGS) })
                }

                composable(
                    Routes.LOGIN,
                    arguments = listOf(navArgument("info") { type = NavType.StringType; nullable = true; defaultValue = null }),
                ) { entry ->
                    LoginScreen(
                        onLoggedIn = { nav.popBackStack() },
                        onRegister = { nav.navigate(Routes.REGISTER) },
                        onBack = { nav.popBackStack() },
                        registeredInfo = entry.arguments?.getString("info"),
                    )
                }
                composable(Routes.REGISTER) {
                    RegisterScreen(
                        onRegistered = { info ->
                            nav.navigate(Routes.login(info)) { popUpTo(Routes.HOME) }
                        },
                        onBack = { nav.popBackStack() },
                    )
                }

                composable(Routes.SETUP, arguments = listOf(navArgument("mode") { type = NavType.StringType })) { entry ->
                    val mode = GameMode.valueOf(entry.arguments?.getString("mode") ?: GameMode.AI.name)
                    PlaySetupScreen(
                        mode = mode,
                        onBack = { nav.popBackStack() },
                        onStart = { cfg -> nav.navigate(Routes.game(cfg)) },
                    )
                }
                composable(
                    Routes.GAME,
                    arguments = listOf(
                        navArgument("mode") { type = NavType.StringType },
                        navArgument("difficulty") { type = NavType.StringType },
                        navArgument("color") { type = NavType.StringType },
                        navArgument("minutes") { type = NavType.IntType },
                    ),
                ) { entry ->
                    val a = entry.arguments
                    val cfg = GameConfig(
                        mode = GameMode.valueOf(a?.getString("mode") ?: GameMode.AI.name),
                        difficulty = Difficulty.valueOf(a?.getString("difficulty") ?: Difficulty.MEDIUM.name),
                        playerColor = a?.getString("color")?.firstOrNull() ?: 'w',
                        minutes = a?.getInt("minutes") ?: 10,
                    )
                    GameScreen(cfg, onExit = { nav.popBackStack() })
                }
                composable(Routes.ONLINE) {
                    OnlineGameScreen(
                        onExit = { nav.popBackStack() },
                        onLogin = { nav.navigate(Routes.login()) { popUpTo(Routes.HOME) } },
                    )
                }
                composable(Routes.PUZZLE, arguments = listOf(navArgument("index") { type = NavType.IntType })) { entry ->
                    PuzzleScreen(entry.arguments?.getInt("index") ?: 0, onBack = { nav.popBackStack() })
                }
                composable(Routes.SETTINGS) { SettingsScreen(onBack = { nav.popBackStack() }) }
            }
        }
    }
}
