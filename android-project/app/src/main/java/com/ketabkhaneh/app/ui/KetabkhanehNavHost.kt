package com.ketabkhaneh.app.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.ketabkhaneh.app.designsystem.LocalKetabkhanehColors
import com.ketabkhaneh.app.designsystem.ReadingWorldBackdrop
import com.ketabkhaneh.app.ui.screens.*

sealed class AppRoute(val route: String, val label: String = "") {
    data object Home : AppRoute("home", "خانه")
    data object Library : AppRoute("library", "کتابخانه")
    data object Timer : AppRoute("timer", "مطالعه")
    data object Notebook : AppRoute("notebook", "دفترچه")
    data object Profile : AppRoute("profile", "پروفایل")
    data object Search : AppRoute("search")
    data object Settings : AppRoute("settings")
    data object Stats : AppRoute("stats")
    data object Goals : AppRoute("goals")
    data object Aurelius : AppRoute("aurelius")
    data object ReadingRoom : AppRoute("reading_room")
    data object Diary : AppRoute("diary")
    data object BookDetail : AppRoute("book_detail/{bookId}") {
        fun create(bookId: Long) = "book_detail/$bookId"
    }
    data object PdfReader : AppRoute("pdf_reader/{bookId}") {
        fun create(bookId: Long) = "pdf_reader/$bookId"
    }
}

@Composable
fun KetabkhanehNavHost(viewModel: MainViewModel) {
    val c = LocalKetabkhanehColors.current
    val navController = rememberNavController()
    val prefs by viewModel.preferences.collectAsState()
    val profiles by viewModel.profiles.collectAsState()
    val activeProfile by viewModel.activeProfile.collectAsState()
    val books by viewModel.books.collectAsState()
    val pdfStorageBytes by viewModel.pdfStorageBytes.collectAsState()
    val sessions by viewModel.sessions.collectAsState()
    val notes by viewModel.notes.collectAsState()
    val goals by viewModel.goals.collectAsState()
    val challenges by viewModel.challenges.collectAsState()
    val achievements by viewModel.achievements.collectAsState()
    val diaryEntries by viewModel.diaryEntries.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val timerState by viewModel.timerState.collectAsState()
    val sleepTimerMinutes by viewModel.sleepTimerMinutes.collectAsState()
    val sleepTimerRemainingSeconds by viewModel.sleepTimerRemainingSeconds.collectAsState()
    val pageTurnTrigger by viewModel.pageTurnTrigger.collectAsState()
    val environmentTimePhase by viewModel.environmentTimePhase.collectAsState()
    val systemReducedOrBatterySave by viewModel.systemReducedOrBatterySave.collectAsState()
    val effectiveReducedMotion = prefs.reducedMotion || systemReducedOrBatterySave

    var openAddBookOnLibrary by remember { mutableStateOf(false) }

    if (!prefs.onboardingCompleted) {
        OnboardingScreen(
            onComplete = viewModel::completeOnboarding
        )
        return
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val bottomNavRoutes = listOf(
        AppRoute.Home,
        AppRoute.Library,
        AppRoute.Timer,
        AppRoute.Notebook,
        AppRoute.Profile
    )

    ReadingWorldBackdrop(
        animationIntensity = prefs.animationIntensity,
        particlesEnabled = prefs.particlesEnabled,
        lightingEffectsEnabled = prefs.lightingEffectsEnabled,
        rainIntensity = prefs.rainIntensity,
        reducedMotion = effectiveReducedMotion,
        lightningEnabled = prefs.rainLightningEnabled,
        pageTurnTrigger = pageTurnTrigger
    ) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
        bottomBar = {
            if (currentRoute in bottomNavRoutes.map { it.route }) {
                NavigationBar(containerColor = c.surface) {
                    bottomNavRoutes.forEach { dest ->
                        val selected = currentRoute == dest.route
                        val icon = when (dest) {
                            AppRoute.Home -> Icons.Outlined.Home
                            AppRoute.Library -> Icons.Outlined.MenuBook
                            AppRoute.Timer -> Icons.Outlined.AutoStories
                            AppRoute.Notebook -> Icons.Outlined.EditNote
                            AppRoute.Profile -> Icons.Outlined.Person
                            else -> Icons.Outlined.Home
                        }
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(AppRoute.Home.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(icon, contentDescription = dest.label) },
                            label = {
                                Text(
                                    text = dest.label,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = c.primaryGold,
                                selectedTextColor = c.primaryGold,
                                unselectedIconColor = c.secondaryText,
                                unselectedTextColor = c.secondaryText,
                                indicatorColor = c.elevatedSurface
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppRoute.Home.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            composable(AppRoute.Home.route) {
                HomeScreen(
                    profile = activeProfile,
                    books = books,
                    stats = stats,
                    diaryEntries = diaryEntries,
                    prefs = prefs,
                    effectiveReducedMotion = effectiveReducedMotion,
                    onToggleTheme = viewModel::toggleTheme,
                    onOpenSearch = { navController.navigate(AppRoute.Search.route) },
                    onNavigateLibrary = { navController.navigate(AppRoute.Library.route) },
                    onNavigateTimer = { navController.navigate(AppRoute.Timer.route) },
                    onNavigateNotebook = { navController.navigate(AppRoute.Notebook.route) },
                    onNavigateProfile = { navController.navigate(AppRoute.Profile.route) },
                    onOpenAddBook = {
                        openAddBookOnLibrary = true
                        navController.navigate(AppRoute.Library.route)
                    },
                    onOpenBookDetail = { id -> navController.navigate(AppRoute.BookDetail.create(id)) },
                    onOpenAurelius = { navController.navigate(AppRoute.Aurelius.route) },
                    onHeroInteract = viewModel::triggerPageTurnEffect
                )
            }
            composable(AppRoute.Library.route) {
                LibraryScreen(
                    books = books,
                    prefs = prefs,
                    onAddBook = viewModel::addBook,
                    onInspectPdfUri = viewModel::inspectPdfUri,
                    onImportPdfBook = viewModel::importPdfBook,
                    onOpenBookDetail = { id -> navController.navigate(AppRoute.BookDetail.create(id)) },
                    onOpenPdfReader = { id -> navController.navigate(AppRoute.PdfReader.create(id)) },
                    onOpenSearch = { navController.navigate(AppRoute.Search.route) },
                    showAddDialogInitially = openAddBookOnLibrary,
                    onDismissInitialAdd = { openAddBookOnLibrary = false }
                )
            }
            composable(AppRoute.Timer.route) {
                TimerScreen(
                    timerState = timerState,
                    books = books,
                    prefs = prefs,
                    onTogglePlayPause = viewModel::toggleTimerPlayPause,
                    onReset = viewModel::resetTimer,
                    onStopAndSave = viewModel::requestStopTimer,
                    onTogglePomodoro = viewModel::togglePomodoroMode,
                    onSelectBook = viewModel::selectTimerBook,
                    onConfirmSaveSession = viewModel::confirmSaveReadingSession,
                    onDismissConfirmation = viewModel::resetTimer
                )
            }
            composable(AppRoute.Notebook.route) {
                NotebookScreen(
                    notes = notes,
                    prefs = prefs,
                    onSaveNote = viewModel::saveNote,
                    onTrashNote = viewModel::trashNote,
                    onOpenSearch = { navController.navigate(AppRoute.Search.route) }
                )
            }
            composable(AppRoute.Profile.route) {
                ProfileScreen(
                    activeProfile = activeProfile,
                    allProfiles = profiles,
                    stats = stats,
                    unlockedAchievementCount = achievements.size,
                    prefs = prefs,
                    onCreateProfile = viewModel::createProfileValidated,
                    onUpdateProfile = viewModel::updateProfileValidated,
                    onUpdateProfilePhoto = viewModel::updateActiveProfilePhoto,
                    onDeleteProfile = viewModel::deleteProfile,
                    onSwitchProfile = viewModel::switchProfile,
                    onOpenGoals = { navController.navigate(AppRoute.Goals.route) },
                    onOpenStats = { navController.navigate(AppRoute.Stats.route) },
                    onOpenSettings = { navController.navigate(AppRoute.Settings.route) },
                    onOpenAurelius = { navController.navigate(AppRoute.Aurelius.route) },
                    onOpenReadingRoom = { navController.navigate(AppRoute.ReadingRoom.route) },
                    onOpenDiary = { navController.navigate(AppRoute.Diary.route) }
                )
            }
            composable(AppRoute.Search.route) {
                SearchScreen(
                    onSearch = viewModel::searchAll,
                    onOpenBook = { id -> navController.navigate(AppRoute.BookDetail.create(id)) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AppRoute.Settings.route) {
                SettingsScreen(
                    prefs = prefs,
                    pdfStorageBytes = pdfStorageBytes,
                    onToggleTheme = viewModel::toggleTheme,
                    onLeaveReadingWorld = viewModel::leaveReadingWorld,
                    onTogglePersianDigits = viewModel::setPersianDigits,
                    onFontScaleChange = viewModel::setFontScale,
                    onToggleReminder = viewModel::setDailyReminder,
                    onExportBackup = viewModel::exportProfileBackup,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AppRoute.Stats.route) {
                StatisticsScreen(stats = stats, sessions = sessions, prefs = prefs, onBack = { navController.popBackStack() })
            }
            composable(AppRoute.Goals.route) {
                GoalsAndChallengesScreen(
                    goals = goals,
                    challenges = challenges,
                    achievements = achievements,
                    prefs = prefs,
                    onCreateGoal = viewModel::createGoal,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AppRoute.Aurelius.route) {
                AureliusScreen(onAsk = viewModel::askAurelius, onBack = { navController.popBackStack() })
            }
            composable(AppRoute.ReadingRoom.route) {
                ReadingRoomScreen(
                    prefs = prefs,
                    environmentTimePhase = environmentTimePhase,
                    effectiveReducedMotion = effectiveReducedMotion,
                    sleepTimerMinutes = sleepTimerMinutes,
                    sleepTimerRemainingSeconds = sleepTimerRemainingSeconds,
                    onSelectWorld = viewModel::selectReadingWorld,
                    onSelectAnimationIntensity = viewModel::setAnimationIntensity,
                    onToggleParticles = viewModel::setParticlesEnabled,
                    onToggleLightingEffects = viewModel::setLightingEffectsEnabled,
                    onRainIntensityChange = viewModel::setRainIntensity,
                    onToggleRainLightning = viewModel::setRainLightningEnabled,
                    onTriggerPageTurn = viewModel::triggerPageTurnEffect,
                    onTogglePlayPause = viewModel::toggleAmbientAudioPlaying,
                    onToggleMute = viewModel::toggleAmbientAudioMuted,
                    onMasterVolumeChange = viewModel::setAmbientMasterVolume,
                    onToggleSoundChannel = viewModel::setSoundChannelEnabled,
                    onSoundVolumeChange = viewModel::setSoundChannelVolume,
                    onSelectSleepTimer = viewModel::setAmbientSleepTimer,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AppRoute.Diary.route) {
                DiaryScreen(entries = diaryEntries, prefs = prefs, onBack = { navController.popBackStack() })
            }
            composable(
                route = AppRoute.BookDetail.route,
                arguments = listOf(navArgument("bookId") { type = NavType.LongType })
            ) { entry ->
                val bookId = entry.arguments?.getLong("bookId") ?: -1L
                val book = books.firstOrNull { it.id == bookId }
                val bookSessions = sessions.filter { it.bookId == bookId }
                BookDetailScreen(
                    book = book,
                    sessions = bookSessions,
                    prefs = prefs,
                    onUpdateStatus = viewModel::updateBookStatus,
                    onDeleteBook = viewModel::deleteBook,
                    onStartTimerForBook = {
                        viewModel.selectTimerBook(it)
                        navController.navigate(AppRoute.Timer.route)
                    },
                    onOpenPdfReader = { id -> navController.navigate(AppRoute.PdfReader.create(id)) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = AppRoute.PdfReader.route,
                arguments = listOf(navArgument("bookId") { type = NavType.LongType })
            ) { entry ->
                val bookId = entry.arguments?.getLong("bookId") ?: -1L
                val book = books.firstOrNull { it.id == bookId }
                PdfReaderScreen(
                    book = book,
                    pdfStorage = viewModel.pdfStorage,
                    prefs = prefs,
                    onSaveProgress = viewModel::savePdfProgress,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
    }
}
