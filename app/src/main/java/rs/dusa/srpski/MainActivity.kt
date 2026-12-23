package rs.dusa.srpski

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import rs.dusa.srpski.ui.screens.ArticleScreen
import rs.dusa.srpski.ui.screens.ChatScreen
import rs.dusa.srpski.ui.screens.CourseScreen
import rs.dusa.srpski.ui.screens.HomeScreen
import rs.dusa.srpski.ui.screens.LessonScreen
import rs.dusa.srpski.ui.screens.LibraryScreen
import rs.dusa.srpski.ui.screens.PronListScreen
import rs.dusa.srpski.ui.screens.PronPracticeScreen
import rs.dusa.srpski.ui.screens.ProgressScreen
import rs.dusa.srpski.ui.screens.ReferenceScreen
import rs.dusa.srpski.ui.screens.ReviewScreen
import rs.dusa.srpski.ui.screens.ScenarioListScreen
import rs.dusa.srpski.ui.screens.SettingsScreen
import rs.dusa.srpski.ui.screens.TranslatorScreen
import rs.dusa.srpski.ui.theme.C
import rs.dusa.srpski.ui.theme.SrpskiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Служебный вход для облачных скриншотов: adb shell am start ... --es screen course
        // В обычной сборке он вырезан: иначе любое приложение на телефоне могло бы открыть нужный экран или уронить это.
        val startScreen = if (BuildConfig.TEST_ENTRY) intent?.getStringExtra("screen") else null
        setContent {
            SrpskiTheme {
                Box(Modifier.fillMaxSize().background(C.Bg)) { AppNav(startScreen) }
            }
        }
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("home", "Сегодня", Icons.Outlined.Home),
    Tab("course", "Курс", Icons.Outlined.Map),
    Tab("chat", "Разговор", Icons.Outlined.ChatBubbleOutline),
    Tab("translator", "Перевод", Icons.Outlined.Translate),
    Tab("reference", "Справочник", Icons.AutoMirrored.Outlined.MenuBook),
    Tab("library", "Видео", Icons.Outlined.VideoLibrary),
)

@Composable
private fun AppNav(startScreen: String?) {
    val nav = rememberNavController()
    LaunchedEffect(startScreen) { if (!startScreen.isNullOrBlank()) runCatching { nav.navigate(startScreen) } }
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val showBar = route in tabs.map { it.route }

    Scaffold(
        containerColor = C.Bg,
        bottomBar = { if (showBar) BottomBar(nav, route) },
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            NavHost(nav, startDestination = "home") {
                composable("home") {
                    HomeScreen(
                        openLesson = { nav.navigate("lesson/$it") },
                        openReview = { nav.navigate("review/due") },
                        openChat = { nav.switchTab("chat") },
                        openTranslator = { nav.switchTab("translator") },
                        openProgress = { nav.navigate("progress") },
                        openPronunciation = { nav.navigate("pron") },
                        openSettings = { nav.navigate("settings") },
                    )
                }
                composable("course") { CourseScreen(openLesson = { nav.navigate("lesson/$it") }) }
                composable("chat") { ScenarioListScreen(openScenario = { nav.navigate("chat/$it") }) }
                composable("translator") { TranslatorScreen(openSettings = { nav.navigate("settings") }) }
                composable("reference") { ReferenceScreen(openArticle = { nav.navigate("article/$it") }) }
                composable("library") { LibraryScreen(openPronunciation = { nav.navigate("pron") }) }
                composable("pron") { PronListScreen(onBack = { nav.popBackStack() }, openSet = { nav.navigate("pron/$it") }) }
                composable("pron/{id}") { e -> PronPracticeScreen(e.arguments?.getString("id") ?: "", onClose = { nav.popBackStack() }) }
                composable("lesson/{id}") { e ->
                    LessonScreen(e.arguments?.getString("id") ?: "", onClose = { nav.popBackStack() }, openReference = { nav.navigate("article/$it") })
                }
                composable("review/{mode}") { e ->
                    ReviewScreen(e.arguments?.getString("mode") ?: "due", onClose = { nav.popBackStack() }, openReference = { nav.navigate("article/$it") })
                }
                composable("chat/{id}") { e ->
                    ChatScreen(e.arguments?.getString("id") ?: "", onBack = { nav.popBackStack() }, openSettings = { nav.navigate("settings") })
                }
                composable("article/{id}") { e -> ArticleScreen(e.arguments?.getString("id") ?: "", onBack = { nav.popBackStack() }) }
                composable("progress") { ProgressScreen(onBack = { nav.popBackStack() }, openWeak = { nav.navigate("review/weak") }) }
                composable("settings") { SettingsScreen(onBack = { nav.popBackStack() }) }
            }
        }
    }
}

private fun NavHostController.switchTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun BottomBar(nav: NavHostController, current: String?) {
    NavigationBar(containerColor = C.Surface) {
        tabs.forEach { t ->
            val selected = current == t.route
            NavigationBarItem(
                selected = selected,
                onClick = { nav.switchTab(t.route) },
                icon = { Icon(t.icon, null) },
                label = { Text(t.label, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold, fontSize = 10.sp, maxLines = 1, softWrap = false) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = C.TerraLight, selectedTextColor = C.TerraLight,
                    unselectedIconColor = C.Muted, unselectedTextColor = C.Muted,
                    indicatorColor = C.TerraSoft,
                ),
            )
        }
    }
}
