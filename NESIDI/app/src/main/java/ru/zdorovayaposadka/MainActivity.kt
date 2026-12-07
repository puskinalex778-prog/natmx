package ru.zdorovayaposadka

import android.content.Intent
import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ru.zdorovayaposadka.ui.*

class MainActivity : ComponentActivity() {
    private var pendingRoute by mutableStateOf<String?>(null)
    private val viewModel: HealthyViewModel by viewModels()
    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { viewModel.syncReminders() }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingRoute = intent?.getStringExtra("route")
        setContent {
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            val dark = prefs.theme == "dark" || (prefs.theme == "system" && androidx.compose.foundation.isSystemInDarkTheme())
            HealthyTheme(dark) { AppContent(viewModel, pendingRoute, onRouteHandled = { pendingRoute = null }, requestNotifications = {
                if (Build.VERSION.SDK_INT >= 33 && androidx.core.content.ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }) }
        }
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingRoute = intent.getStringExtra("route")
    }
    override fun onResume() {
        super.onResume()
        ru.zdorovayaposadka.session.SessionController.reconcile(this)
    }
}

@Composable private fun AppContent(vm: HealthyViewModel, pendingRoute: String?, onRouteHandled: () -> Unit, requestNotifications: () -> Unit) {
    val nav = rememberNavController()
    val route = nav.currentBackStackEntryAsState().value?.destination?.route.orEmpty()
    val prefs by vm.preferences.collectAsStateWithLifecycle()
    val exercises by vm.exercises.collectAsStateWithLifecycle()
    val programs by vm.programs.collectAsStateWithLifecycle()
    val links by vm.programExercises.collectAsStateWithLifecycle()
    val goals by vm.goals.collectAsStateWithLifecycle()
    val completions by vm.completions.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val reminders by vm.reminders.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val tabs = listOf("home", "exercises", "atlas", "progress", "profile")
    val names = listOf("Главная", "Упражнения", "Атлас", "Прогресс", "Профиль")
    val icons = listOf(Icons.Outlined.Home, Icons.Outlined.FitnessCenter, Icons.Outlined.MenuBook, Icons.Outlined.Insights, Icons.Outlined.PersonOutline)
    if (!prefs.loaded) {
        Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) { CircularProgressIndicator() }
        return
    }
    if (!prefs.onboardingComplete) {
        AlinaOnboardingScreen(onFinish = { vm.completeOnboarding() })
        return
    }
    LaunchedEffect(pendingRoute) {
        if (pendingRoute in setOf("session", "exercises")) nav.navigate(pendingRoute!!) { launchSingleTop = true }
        if (pendingRoute != null) onRouteHandled()
    }
    LaunchedEffect(reminders, prefs.quietMode) { vm.syncReminders() }
    if (!prefs.noticeAccepted) AlertDialog(
        onDismissRequest = {},
        title = { Text("Перед началом") },
        text = { Text("Приложение предназначено исключительно для информационных и профилактических целей. Оно не является медицинским изделием, не устанавливает диагнозы и не заменяет консультацию врача. При боли или ухудшении самочувствия остановитесь.") },
        confirmButton = { TextButton(onClick = vm::acceptNotice) { Text("Понятно") } }
    )
    Scaffold(containerColor = MaterialTheme.colorScheme.background, bottomBar = {
        if (route in tabs) NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
            tabs.forEachIndexed { index, tab ->
                NavigationBarItem(selected = route == tab, onClick = { if (route != tab) nav.navigate(tab) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = true } }, icon = { Icon(icons[index], contentDescription = names[index]) }, label = { Text(if (index == 1) "Движение" else names[index], maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }, alwaysShowLabel = false)
            }
        }
    }) { padding ->
        NavHost(navController = nav, startDestination = "home", modifier = Modifier.padding(padding)) {
            composable("home") { HomeScreen(prefs, goals, completions, reminders, onStart = { nav.navigate("program/desk") }, onNavigate = nav::navigate, onGoal = vm::completeGoal, onUndoGoal = vm::undoGoal, requestNotifications = requestNotifications) }
            composable("session") { WorkSessionScreen(onBack = { nav.popBackStack() }, onExercises = { nav.navigate("exercises") }, requestNotifications = requestNotifications) }
            composable("category/{name}", arguments = listOf(navArgument("name") { type = NavType.StringType })) { entry ->
                Column { BackHeader(entry.arguments?.getString("name").orEmpty()) { nav.popBackStack() }
                    ExercisesScreen(exercises, favorites, onOpen = { nav.navigate("exercise/$it") }, onFavorite = vm::toggleFavorite, initialFilter = entry.arguments?.getString("name") ?: "Все")
                }
            }
            composable("exercises") { ExercisesScreen(exercises, favorites, onOpen = { nav.navigate("exercise/$it") }, onFavorite = vm::toggleFavorite) }
            composable("atlas") { SpineSchoolScreen(onExercises = { nav.navigate("exercises") }, onDetailed = { nav.navigate("atlas-details") }) }
            composable("spine-school") { SpineSchoolScreen(onBack = { nav.popBackStack() }, onExercises = { nav.navigate("exercises") }, onDetailed = { nav.navigate("atlas-details") }) }
            composable("atlas-details") { Column { BackHeader("Подробный атлас") { nav.popBackStack() }; AtlasScreen(exercises, onExercise = { nav.navigate("exercise/$it") }, onProgram = { nav.navigate("program/$it") }, onGuide = { nav.navigate("guide") }) } }
            composable("onboarding") { AlinaOnboardingScreen(onFinish = { nav.popBackStack() }) }
            composable("progress") { ProgressScreen(goals, completions, history, onGoals = { nav.navigate("goals") }) }
            composable("profile") { ProfileScreen(prefs, onNavigate = nav::navigate, setName = vm::setName, setTheme = vm::setTheme, setReduceMotion = vm::setReduceMotion) }
            composable("goals") { GoalsScreen(goals, completions, onBack = { nav.popBackStack() }, onTarget = vm::setGoalTarget, onComplete = vm::completeGoal, onUndo = vm::undoGoal) }
            composable("programs") { ProgramsScreen(programs, onBack = { nav.popBackStack() }, onOpen = { nav.navigate("program/$it") }) }
            composable("program/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { entry ->
                val program = programs.find { it.id == entry.arguments?.getString("id") }
                if (program != null) ProgramScreen(program, exercises, links, onBack = { nav.popBackStack() }, onExercise = { nav.navigate("exercise/$it") }, onComplete = vm::completeProgram)
            }
            composable("exercise/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { entry ->
                val exercise = exercises.find { it.id == entry.arguments?.getString("id") }
                if (exercise != null) ExerciseScreen(exercise, favorites.any { it.itemId == exercise.id && it.itemType == "exercise" }, onBack = { nav.popBackStack() }, onFavorite = { vm.toggleFavorite(exercise.id, "exercise", it) }, onStart = { nav.navigate("timer/${exercise.id}") })
            }
            composable("timer/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { entry ->
                val exercise = exercises.find { it.id == entry.arguments?.getString("id") }
                if (exercise != null) TimerScreen(exercise, onBack = { nav.popBackStack() }, onComplete = { vm.completeExercise(exercise); if (!nav.popBackStack("exercises", false)) nav.navigate("exercises") { launchSingleTop = true } })
            }
            composable("massage") { MassageScreen(onBack = { nav.popBackStack() }) }
            composable("videos") { VideosScreen(onBack = { nav.popBackStack() }) }
            composable("reminders") { RemindersScreen(reminders, prefs.quietMode, onBack = { nav.popBackStack() }, onSave = vm::saveReminder, onDelete = vm::deleteReminder, onQuiet = vm::setQuietMode, requestPermission = requestNotifications) }
            composable("guide") { GuideScreen(onBack = { nav.popBackStack() }) }
            composable("privacy") { LegalScreen(onBack = { nav.popBackStack() }) }
        }
    }
}
