package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.ProgressSummary
import com.example.domain.MathEngine
import com.example.ui.components.ConfettiOverlay
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.ChallengeScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TablesScreen
import com.example.ui.theme.BrandGold
import com.example.ui.theme.LeMultiplicateurTheme
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.PracticeLaunchRequest
import kotlinx.coroutines.launch

enum class AppDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val inBottomBar: Boolean
) {
    ACCUEIL("accueil", "Accueil", Icons.Filled.Home, true),
    TABLES("tables", "Tables", Icons.Filled.GridView, true),
    APPRENDRE("apprendre", "Apprendre", Icons.AutoMirrored.Filled.MenuBook, true),
    ENTRAINER("entrainer", "S'entraîner", Icons.Filled.FitnessCenter, true),
    DEFI("defi", "Défi", Icons.Filled.Timer, false),
    QUIZ("quiz", "Quiz", Icons.Filled.Quiz, false),
    PROGRES("progres", "Progrès", Icons.Filled.BarChart, true),
    COACH_IA("coach_ia", "Coach IA", Icons.Filled.AutoAwesome, false),
    PARAMETRES("parametres", "Paramètres", Icons.Filled.Settings, false)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeMultiplicateurApp(
    viewModel: AppViewModel = viewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val progress by viewModel.progressSummary.collectAsStateWithLifecycle()
    val confettiKey by viewModel.confettiTrigger.collectAsStateWithLifecycle()
    val visualPair by viewModel.visualPair.collectAsStateWithLifecycle()
    val practiceLaunchRequest by viewModel.practiceLaunchRequest.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppDestination.ACCUEIL.route
    val currentDestination = AppDestination.entries.firstOrNull { it.route == currentRoute } ?: AppDestination.ACCUEIL

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openSmartReview() {
        viewModel.requestSmartReviewLaunch()
        navigateTo(AppDestination.ENTRAINER.route)
    }

    LeMultiplicateurTheme(themeMode = settings.themeMode) {
        Box(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideScreen = maxWidth >= 840.dp

                if (isWideScreen) {
                    PermanentNavigationDrawer(
                        drawerContent = {
                            PermanentDrawerSheet(
                                modifier = Modifier.width(268.dp),
                                drawerContainerColor = MaterialTheme.colorScheme.surface
                            ) {
                                DrawerMenuContent(
                                    currentRoute = currentRoute,
                                    progress = progress,
                                    onSelect = { dest -> navigateTo(dest.route) }
                                )
                            }
                        }
                    ) {
                        Scaffold(
                            containerColor = MaterialTheme.colorScheme.background,
                            topBar = {
                                TopAppBar(
                                    title = {
                                        Text(
                                            text = currentDestination.label,
                                            style = MaterialTheme.typography.titleLarge
                                        )
                                    },
                                    actions = {
                                        HeaderStarsPill(
                                            stars = progress.totalStars,
                                            onClick = { navigateTo(AppDestination.PROGRES.route) }
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                    },
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.surface
                                    )
                                )
                            }
                        ) { innerPadding ->
                            AppNavHost(
                                navController = navController,
                                viewModel = viewModel,
                                settings = settings,
                                progress = progress,
                                visualPair = visualPair,
                                practiceLaunchRequest = practiceLaunchRequest,
                                onNavigate = ::navigateTo,
                                onStartSmartReview = ::openSmartReview,
                                modifier = Modifier
                                    .padding(innerPadding)
                                    .consumeWindowInsets(innerPadding)
                            )
                        }
                    }
                } else {
                    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
                    val scope = rememberCoroutineScope()

                    ModalNavigationDrawer(
                        drawerState = drawerState,
                        drawerContent = {
                            ModalDrawerSheet(
                                modifier = Modifier.width(292.dp),
                                drawerContainerColor = MaterialTheme.colorScheme.surface
                            ) {
                                DrawerMenuContent(
                                    currentRoute = currentRoute,
                                    progress = progress,
                                    onSelect = { dest ->
                                        scope.launch { drawerState.close() }
                                        navigateTo(dest.route)
                                    }
                                )
                            }
                        }
                    ) {
                        Scaffold(
                            containerColor = MaterialTheme.colorScheme.background,
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            topBar = {
                                TopAppBar(
                                    navigationIcon = {
                                        IconButton(
                                            onClick = { scope.launch { drawerState.open() } },
                                            modifier = Modifier.testTag("btn_open_drawer")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Menu,
                                                contentDescription = "Ouvrir le menu de navigation"
                                            )
                                        }
                                    },
                                    title = {
                                        Text(
                                            text = if (currentDestination == AppDestination.ACCUEIL) {
                                                "Le Multiplicateur"
                                            } else {
                                                currentDestination.label
                                            },
                                            style = MaterialTheme.typography.titleLarge
                                        )
                                    },
                                    actions = {
                                        HeaderStarsPill(
                                            stars = progress.totalStars,
                                            onClick = { navigateTo(AppDestination.PROGRES.route) }
                                        )
                                        IconButton(
                                            onClick = { navigateTo(AppDestination.PARAMETRES.route) },
                                            modifier = Modifier.testTag("btn_top_settings")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Settings,
                                                contentDescription = "Paramètres"
                                            )
                                        }
                                    },
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.surface
                                    )
                                )
                            },
                            bottomBar = {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ) {
                                    AppDestination.entries.filter { it.inBottomBar }.forEach { dest ->
                                        NavigationBarItem(
                                            selected = currentRoute == dest.route,
                                            onClick = { navigateTo(dest.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = dest.icon,
                                                    contentDescription = dest.label
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = dest.label,
                                                    maxLines = 1,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            },
                                            modifier = Modifier.testTag("bottom_nav_${dest.route}")
                                        )
                                    }
                                }
                            }
                        ) { innerPadding ->
                            AppNavHost(
                                navController = navController,
                                viewModel = viewModel,
                                settings = settings,
                                progress = progress,
                                visualPair = visualPair,
                                practiceLaunchRequest = practiceLaunchRequest,
                                onNavigate = ::navigateTo,
                                onStartSmartReview = ::openSmartReview,
                                modifier = Modifier
                                    .padding(innerPadding)
                                    .consumeWindowInsets(innerPadding)
                            )
                        }
                    }
                }
            }

            // Global celebration confetti overlay
            ConfettiOverlay(triggerKey = confettiKey)
        }
    }
}

@Composable
private fun HeaderStarsPill(
    stars: Int,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = "Étoiles",
                tint = BrandGold,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "$stars",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun DrawerMenuContent(
    currentRoute: String,
    progress: ProgressSummary,
    onSelect: (AppDestination) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Le Multiplicateur",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Niv. ${progress.level.levelNumber} • ${progress.level.title}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        AppDestination.entries.forEach { dest ->
            NavigationDrawerItem(
                label = {
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.titleSmall
                    )
                },
                icon = {
                    Icon(
                        imageVector = dest.icon,
                        contentDescription = dest.label
                    )
                },
                selected = currentRoute == dest.route,
                onClick = { onSelect(dest) },
                modifier = Modifier
                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                    .testTag("drawer_nav_${dest.route}")
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun AppNavHost(
    navController: NavHostController,
    viewModel: AppViewModel,
    settings: com.example.data.local.UserSettings,
    progress: ProgressSummary,
    visualPair: Pair<Int, Int>,
    practiceLaunchRequest: PracticeLaunchRequest?,
    onNavigate: (String) -> Unit,
    onStartSmartReview: () -> Unit,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = AppDestination.ACCUEIL.route,
        modifier = modifier
    ) {
        composable(AppDestination.ACCUEIL.route) {
            HomeScreen(
                progress = progress,
                onNavigate = onNavigate,
                onStartSmartReview = onStartSmartReview
            )
        }

        composable(AppDestination.TABLES.route) {
            TablesScreen(
                onVisualizePair = { a, b ->
                    viewModel.setVisualPair(a, b)
                    onNavigate(AppDestination.APPRENDRE.route)
                },
                onPracticeTable = { table ->
                    viewModel.requestPracticeForTables(setOf(table))
                    onNavigate(AppDestination.ENTRAINER.route)
                }
            )
        }

        composable(AppDestination.APPRENDRE.route) {
            LearnScreen(
                initialA = visualPair.first,
                initialB = visualPair.second,
                onVisualExplored = { viewModel.recordVisualLessonExplored() }
            )
        }

        composable(AppDestination.ENTRAINER.route) {
            PracticeScreen(
                launchRequest = practiceLaunchRequest,
                onConsumeLaunchRequest = { viewModel.consumePracticeLaunchRequest(it) },
                missedFacts = progress.missedFacts,
                timerEnabled = settings.timerEnabled,
                onRepeatQuestion = { a, b -> viewModel.speakQuestion(a, b) },
                onAnswerRecorded = { factorA, factorB, isCorrect, streak ->
                    viewModel.recordAnswer(factorA, factorB, isCorrect, streak)
                },
                onStreakMilestone = { viewModel.triggerCelebration() },
                onSaveSession = { score, total, correct, wrong, durationSec, tablesLabel, bestStreak ->
                    val accuracy = MathEngine.calculateAccuracyPercent(correct, total)
                    viewModel.recordSession(
                        mode = "ENTRAINEMENT",
                        score = score,
                        totalQuestions = total,
                        correctCount = correct,
                        wrongCount = wrong,
                        durationSeconds = durationSec,
                        tablesLabel = tablesLabel,
                        categoryKey = null,
                        categoryLabel = null,
                        bonusPoints = correct * 3,
                        starsEarned = MathEngine.calculateStarsForAccuracy(accuracy),
                        bestStreak = bestStreak
                    )
                },
                onVisualizePair = { a, b ->
                    viewModel.setVisualPair(a, b)
                    onNavigate(AppDestination.APPRENDRE.route)
                }
            )
        }

        composable(AppDestination.QUIZ.route) {
            QuizScreen(
                defaultQuestionCount = settings.defaultQuestionCount,
                timerEnabled = settings.timerEnabled,
                onRepeatQuestion = { a, b -> viewModel.speakQuestion(a, b) },
                onAnswerRecorded = { factorA, factorB, isCorrect, streak ->
                    viewModel.recordAnswer(factorA, factorB, isCorrect, streak)
                },
                onQuizCompleted = { total, correct, wrong, durationSec, tablesLabel, bestStreak, onRecord ->
                    val accuracy = MathEngine.calculateAccuracyPercent(correct, total)
                    val stars = MathEngine.calculateStarsForAccuracy(accuracy)
                    val bonus = correct * 5 + if (wrong == 0) 40 else 0
                    viewModel.recordSession(
                        mode = "QUIZ",
                        score = correct,
                        totalQuestions = total,
                        correctCount = correct,
                        wrongCount = wrong,
                        durationSeconds = durationSec,
                        tablesLabel = "$tablesLabel ($total q.)",
                        categoryKey = "quiz_$total",
                        categoryLabel = "Quiz $total questions",
                        bonusPoints = bonus,
                        starsEarned = stars,
                        bestStreak = bestStreak,
                        onResult = onRecord
                    )
                },
                onVisualizePair = { a, b ->
                    viewModel.setVisualPair(a, b)
                    onNavigate(AppDestination.APPRENDRE.route)
                }
            )
        }

        composable(AppDestination.DEFI.route) {
            ChallengeScreen(
                bestScores = progress.bestScores,
                onRepeatQuestion = { a, b -> viewModel.speakQuestion(a, b) },
                onAnswerRecorded = { factorA, factorB, isCorrect, streak ->
                    viewModel.recordAnswer(factorA, factorB, isCorrect, streak)
                },
                onChallengeCompleted = { catKey, catLabel, durationSec, correct, wrong, tablesLabel, bestStreak, onRecord ->
                    val total = correct + wrong
                    val stars = MathEngine.calculateStarsForChallenge(correct)
                    viewModel.recordSession(
                        mode = "DEFI",
                        score = correct,
                        totalQuestions = total,
                        correctCount = correct,
                        wrongCount = wrong,
                        durationSeconds = durationSec,
                        tablesLabel = "$catLabel • $tablesLabel",
                        categoryKey = catKey,
                        categoryLabel = catLabel,
                        bonusPoints = correct * 6,
                        starsEarned = stars,
                        bestStreak = bestStreak,
                        onResult = onRecord
                    )
                }
            )
        }

        composable(AppDestination.PROGRES.route) {
            ProgressScreen(
                progress = progress,
                onPracticeTable = { table ->
                    viewModel.requestPracticeForTables(setOf(table))
                    onNavigate(AppDestination.ENTRAINER.route)
                },
                onStartSmartReview = onStartSmartReview
            )
        }

        composable(AppDestination.COACH_IA.route) {
            AiCoachScreen(
                progress = progress,
                onAnswerRecorded = { factorA, factorB, isCorrect ->
                    viewModel.recordAnswer(factorA, factorB, isCorrect, if (isCorrect) 1 else 0)
                },
                onVisualizePair = { a, b ->
                    viewModel.setVisualPair(a, b)
                    onNavigate(AppDestination.APPRENDRE.route)
                }
            )
        }

        composable(AppDestination.PARAMETRES.route) {
            SettingsScreen(
                settings = settings,
                onSoundChanged = { enabled ->
                    viewModel.setSoundEnabled(enabled)
                    if (enabled) viewModel.playTapSound()
                },
                onTimerChanged = { viewModel.setTimerEnabled(it) },
                onDefaultQuestionCountChanged = { viewModel.setDefaultQuestionCount(it) },
                onThemeModeChanged = { viewModel.setThemeMode(it) },
                onResetProgressConfirmed = { viewModel.resetAllProgress() }
            )
        }
    }
}
