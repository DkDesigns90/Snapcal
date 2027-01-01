package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.FoodAiScanner
import com.example.data.NutritionRepository
import com.example.data.ThemeMode
import com.example.data.ThemePreferences
import com.example.data.VoiceReader
import com.example.firebase.authStateFlow
import com.example.firebase.configureAppCheck
import com.example.firebase.signOut
import com.example.ui.components.FloatingLiquidNavBar
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.LiquidNavItem
import com.example.ui.components.LocalBatterySaver
import com.example.ui.screens.AppDemoScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HealthProfileScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.ScanScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.LocalSemanticPalette
import com.example.ui.theme.SnapCalTheme
import com.example.viewmodel.SnapCalViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    TODAY("Today", Icons.Rounded.Home, Icons.Outlined.Home, "nav_today"),
    SCAN("Scan", Icons.Rounded.CameraAlt, Icons.Outlined.CameraAlt, "nav_scan"),
    CHART("Chart", Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_chart"),
    GOALS("Goals", Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_goals")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure App Check with launch intent before any UI or Firebase operations.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val themePrefs = remember { ThemePreferences(applicationContext) }
            val prefs by themePrefs.appPrefs.collectAsStateWithLifecycle(initialValue = null)
            val themeMode = prefs?.themeMode ?: ThemeMode.SYSTEM
            val batterySaverMode = prefs?.batterySaverMode ?: false
            val hasSeenIntroDemo = prefs?.hasSeenIntroDemo
            val appScope = rememberCoroutineScope()
            var splashDone by remember { mutableStateOf(false) }
            var showingManualDemo by remember { mutableStateOf(false) }
            val voiceReader = remember { VoiceReader(applicationContext) }
            DisposableEffect(Unit) {
                onDispose { voiceReader.shutdown() }
            }

            SnapCalTheme(themeMode = themeMode) {
                CompositionLocalProvider(LocalBatterySaver provides batterySaverMode) {
                    val gateState = when {
                        !splashDone || hasSeenIntroDemo == null -> "splash"
                        !hasSeenIntroDemo || showingManualDemo -> "demo"
                        else -> "app"
                    }
                    when (gateState) {
                        "splash" -> SplashScreen(
                            readyToAdvance = hasSeenIntroDemo != null,
                            onFinished = { splashDone = true }
                        )
                        "demo" -> AppDemoScreen(
                            isReplay = showingManualDemo,
                            onSpeakText = { voiceReader.speak(it) },
                            onSkipOrDone = {
                                voiceReader.stop()
                                showingManualDemo = false
                                if (hasSeenIntroDemo != true) {
                                    appScope.launch { themePrefs.setHasSeenIntroDemo(true) }
                                }
                            }
                        )
                        else -> SnapCalRoot(
                            themeMode = themeMode,
                            batterySaverMode = batterySaverMode,
                            voiceReader = voiceReader,
                            onSetThemeMode = { mode ->
                                appScope.launch { themePrefs.setThemeMode(mode) }
                            },
                            onToggleBatterySaver = { enabled ->
                                appScope.launch { themePrefs.setBatterySaverMode(enabled) }
                            },
                            onWatchDemo = { showingManualDemo = true }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SnapCalRoot(
    themeMode: ThemeMode,
    batterySaverMode: Boolean,
    voiceReader: VoiceReader,
    onSetThemeMode: (ThemeMode) -> Unit,
    onToggleBatterySaver: (Boolean) -> Unit,
    onWatchDemo: () -> Unit
) {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(
            onSpeakIntro = { text -> voiceReader.speak(text) },
            onAuthSuccess = {}
        )
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedSnapCalApp(
                currentUserId = uid,
                userDisplayName = user.displayName,
                userEmail = user.email,
                themeMode = themeMode,
                batterySaverMode = batterySaverMode,
                onSetThemeMode = onSetThemeMode,
                onToggleBatterySaver = onToggleBatterySaver,
                onWatchDemo = onWatchDemo,
                voiceReader = voiceReader
            )
        }
    }
}

@Composable
private fun AuthenticatedSnapCalApp(
    currentUserId: String,
    userDisplayName: String?,
    userEmail: String?,
    themeMode: ThemeMode,
    batterySaverMode: Boolean,
    onSetThemeMode: (ThemeMode) -> Unit,
    onToggleBatterySaver: (Boolean) -> Unit,
    onWatchDemo: () -> Unit,
    voiceReader: VoiceReader
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: SnapCalViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                SnapCalViewModel(
                    repository = NutritionRepository(db),
                    aiScanner = FoodAiScanner(),
                    currentUserId = currentUserId,
                    initialDisplayName = userDisplayName
                )
            }
        }
    )

    val snapshot by viewModel.dashboardState.collectAsStateWithLifecycle()
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    val coachState by viewModel.coachState.collectAsStateWithLifecycle()
    val isSavingHealth by viewModel.isSavingHealthProfile.collectAsStateWithLifecycle()
    var activeTab by remember { mutableStateOf(AppTab.TODAY) }
    var skippedHealthOnboarding by remember { mutableStateOf(false) }
    var editingHealthProfile by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.toastEvent.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.undoPromptEvent.collect { message ->
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = "Undo",
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoLastDelete()
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.speakEvent.collect { spoken ->
            voiceReader.speak(spoken)
        }
    }

    LaunchedEffect(snapshot.errorMessage) {
        val err = snapshot.errorMessage
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
            viewModel.clearError()
        }
    }

    val showHealthOnboarding = snapshot.profileLoaded && !snapshot.profile.healthProfileCompleted && !skippedHealthOnboarding
    if (showHealthOnboarding || editingHealthProfile) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            HealthProfileScreen(
                existingProfile = snapshot.profile,
                isEditing = editingHealthProfile,
                isSaving = isSavingHealth,
                onSpeakText = { voiceReader.speak(it) },
                onSave = { age, height, weight, targetW, sex, activity, goal, tags, skinGoals, hairGoals, sleepHours, stress ->
                    viewModel.completeHealthProfile(
                        ageYears = age,
                        heightCm = height,
                        currentWeightKg = weight,
                        targetWeightKg = targetW,
                        sex = sex,
                        activity = activity,
                        goal = goal,
                        healthTags = tags,
                        skinGoals = skinGoals,
                        hairGoals = hairGoals,
                        sleepHours = sleepHours,
                        stressLevel = stress,
                        onDone = {
                            editingHealthProfile = false
                            skippedHealthOnboarding = true
                        }
                    )
                },
                onSkipOrClose = {
                    if (editingHealthProfile) {
                        editingHealthProfile = false
                    } else {
                        skippedHealthOnboarding = true
                    }
                }
            )
        }
        return
    }

    if (activeTab != AppTab.TODAY) {
        BackHandler { activeTab = AppTab.TODAY }
    }

    val sem = LocalSemanticPalette.current
    val navItems = remember {
        AppTab.entries.map {
            LiquidNavItem(
                label = it.label,
                selectedIcon = it.selectedIcon,
                unselectedIcon = it.unselectedIcon,
                testTag = it.testTag
            )
        }
    }

    LiquidGlassBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        FloatingLiquidNavBar(
                            items = navItems,
                            selectedIndex = activeTab.ordinal,
                            onSelect = { activeTab = AppTab.entries[it] }
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = sem.glassSurfaceStrong,
                            modifier = Modifier
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets.safeDrawing)
                        ) {
                            Spacer(modifier = Modifier.weight(1f))
                            AppTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { activeTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = null
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }

                    Box(
                        contentAlignment = Alignment.TopCenter,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 680.dp)
                        ) {
                            val systemDark = isSystemInDarkTheme()
                            val isDarkNow = when (themeMode) {
                                ThemeMode.SYSTEM -> systemDark
                                ThemeMode.LIGHT -> false
                                ThemeMode.DARK -> true
                            }
                            when (activeTab) {
                                    AppTab.TODAY -> HomeScreen(
                                        snapshot = snapshot,
                                        coachState = coachState,
                                        isDarkTheme = isDarkNow,
                                        onToggleTheme = {
                                            onSetThemeMode(if (isDarkNow) ThemeMode.LIGHT else ThemeMode.DARK)
                                        },
                                        onPrevDay = viewModel::goToPreviousDay,
                                        onNextDay = viewModel::goToNextDay,
                                        onOpenScan = { activeTab = AppTab.SCAN },
                                        onAskAiCoach = viewModel::generateAiCoachPlan,
                                        onOpenHealthProfile = { editingHealthProfile = true },
                                        onSpeakText = { voiceReader.speak(it) },
                                        onSpeakDailySummary = { voiceReader.speak(viewModel.buildDailySummarySpeech()) },
                                        onSetWater = viewModel::setWaterGlasses,
                                        onAdjustWalk = viewModel::adjustWalkMinutes,
                                        onUpdateMeal = viewModel::updateExistingMeal,
                                        onDeleteMeal = viewModel::deleteMeal,
                                        onRepeatMeal = viewModel::repeatMeal
                                    )

                                    AppTab.SCAN -> ScanScreen(
                                        snapshot = snapshot,
                                        scanState = scanState,
                                        onBitmapCaptured = { bmp ->
                                            viewModel.scanFoodBitmap(bmp, batterySaver = batterySaverMode)
                                        },
                                        onVoiceCaptured = viewModel::analyzeSpokenMeal,
                                        onPresetSelected = viewModel::selectPresetFood,
                                        onFavoriteSelected = viewModel::selectFavoriteFood,
                                        onSpeakFood = { food, mult ->
                                            voiceReader.speak(viewModel.buildSpokenFoodMessage(food, mult))
                                        },
                                        onSaveMeal = { food, type, mult, label, fav ->
                                            viewModel.saveScannedMeal(
                                                result = food,
                                                mealType = type,
                                                portionMultiplier = mult,
                                                portionLabel = label,
                                                saveAsFavorite = fav,
                                                onSaved = { activeTab = AppTab.TODAY }
                                            )
                                        },
                                        onDismissResult = viewModel::dismissScanResult,
                                        onNotify = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        },
                                        onLogWalkMinutes = { mins ->
                                            viewModel.adjustWalkMinutes(mins)
                                        },
                                        onOpenHealthProfile = { editingHealthProfile = true },
                                        onSpeakGuide = { msg -> voiceReader.speak(msg) }
                                    )

                                    AppTab.CHART -> ProgressScreen(
                                        snapshot = snapshot,
                                        onSpeakText = { voiceReader.speak(it) }
                                    )

                                    AppTab.GOALS -> SettingsScreen(
                                        snapshot = snapshot,
                                        userEmail = userEmail,
                                        themeMode = themeMode,
                                        onSelectThemeMode = onSetThemeMode,
                                        onSpeakText = { voiceReader.speak(it) },
                                        onToggleVoice = { enabled ->
                                            viewModel.saveProfileGoals(voiceReadoutEnabled = enabled)
                                        },
                                        onToggleSimpleMode = { enabled ->
                                            viewModel.saveProfileGoals(simpleModeEnabled = enabled)
                                        },
                                        batterySaverMode = batterySaverMode,
                                        onToggleBatterySaver = onToggleBatterySaver,
                                        onSelectGoal = { goal ->
                                            viewModel.saveProfileGoals(
                                                preferredGoal = goal,
                                                dailyCalorieGoal = goal.defaultKcal.toLong()
                                            )
                                        },
                                        onChangeCalorieGoal = { kcal ->
                                            viewModel.saveProfileGoals(dailyCalorieGoal = kcal)
                                        },
                                        onChangeWaterGoal = { cups ->
                                            viewModel.saveProfileGoals(dailyWaterGoal = cups)
                                        },
                                        onChangeCurrentWeight = { kg ->
                                            viewModel.saveProfileGoals(currentWeightKg = kg)
                                        },
                                        onChangeTargetWeight = { kg ->
                                            viewModel.saveProfileGoals(targetWeightKg = kg)
                                        },
                                        onEditHealthProfile = { editingHealthProfile = true },
                                        onWatchDemo = onWatchDemo,
                                        onDeleteFavorite = viewModel::removeFavorite,
                                        onSignOut = {
                                            voiceReader.stop()
                                            signOut(CredentialManager.create(context), scope)
                                        }
                                    )
                            }
                        }
                    }
                }
            }
        }
    }
}
