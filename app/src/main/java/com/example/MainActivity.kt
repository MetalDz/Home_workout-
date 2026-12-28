package com.example

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.CoachContextSnapshot
import com.example.ai.PulseCoachViewModel
import com.example.ai.configureAppCheck
import com.example.data.CalorieEntryType
import com.example.data.DateKeyUtils
import com.example.data.PulseHomeRepository
import com.example.data.UiState
import com.example.data.WorkoutRoutine
import com.example.reminders.SleepReminderScheduler
import com.example.reminders.WaterReminderScheduler
import com.example.sensor.StepCounterManager
import com.example.ui.PulseHomeViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutFromPulseHome
import com.example.ui.components.CoachSheetTab
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ManualStepsDialog
import com.example.ui.components.PulseCoachSheet
import com.example.ui.components.SleepReminderDialog
import com.example.ui.components.WaterReminderDialog
import com.example.widget.PulseHomeWidgetHelper
import com.example.widget.PulseHomeWidgetProvider
import com.example.widget.WidgetSnapshot
import com.example.ui.screens.CaloriesScreen
import com.example.ui.screens.HabitsScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.RestTimerScreen
import com.example.ui.screens.RoutineDetailScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.screens.WorkoutPlayerScreen
import com.example.ui.screens.WorkoutsScreen
import com.example.ui.theme.PulseHomeTheme
import kotlinx.coroutines.launch
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.example.ui.icons.PulseIcons

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check with launch intent before any UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            PulseHomeTheme {
                AppContent()
            }
        }
    }
}

private enum class PulseTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    TODAY("Today", Icons.Rounded.Home, Icons.Outlined.Home, "nav_today"),
    WORKOUTS("Workouts", PulseIcons.Rounded.FitnessCenter, PulseIcons.Outlined.FitnessCenter, "nav_workouts"),
    CALORIES("Calories", PulseIcons.Rounded.LocalFireDepartment, PulseIcons.Outlined.LocalFireDepartment, "nav_calories"),
    HABITS("Habits", Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle, "nav_habits"),
    PROGRESS("Progress", PulseIcons.Rounded.BarChart, PulseIcons.Outlined.BarChart, "nav_progress")
}

private sealed interface OverlayRoute {
    data object None : OverlayRoute
    data class RoutineDetail(val routine: WorkoutRoutine) : OverlayRoute
    data class WorkoutPlayer(val routine: WorkoutRoutine) : OverlayRoute
    data object RestTimer : OverlayRoute
}

@Composable
private fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            PulseHomeApp(
                currentUserId = user.uid,
                userDisplayName = user.displayName ?: "Athlete",
                userEmail = user.email
            )
        }
    }
}

@Composable
private fun PulseHomeApp(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?
) {
    val vm: PulseHomeViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PulseHomeViewModel(
                    repository = PulseHomeRepository(db),
                    currentUserId = currentUserId,
                    defaultDisplayName = userDisplayName
                )
            }
        }
    )

    val dashboardState by vm.dashboardState.collectAsStateWithLifecycle()
    val selectedCalorieDate by vm.selectedCalorieDate.collectAsStateWithLifecycle()
    val selectedHabitDate by vm.selectedHabitDate.collectAsStateWithLifecycle()

    val coachVm: PulseCoachViewModel = viewModel(key = "coach_$currentUserId")
    val coachMessages by coachVm.messages.collectAsStateWithLifecycle()
    val coachUiState by coachVm.uiState.collectAsStateWithLifecycle()
    val coachInsightState by coachVm.insightState.collectAsStateWithLifecycle()
    val coachCustomPlanState by coachVm.customPlanState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val stepCounterManager = remember(context) { StepCounterManager(context) }
    val sensorState by stepCounterManager.state.collectAsStateWithLifecycle()

    var hasNotificationPermission by remember {
        mutableStateOf(WaterReminderScheduler.hasNotificationPermission(context))
    }

    val stepPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        stepCounterManager.refreshPermissionAndStart()
        scope.launch {
            snackbarHostState.showSnackbar(
                if (granted) "Step counter enabled."
                else "Activity permission denied. You can still log steps manually."
            )
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        scope.launch {
            snackbarHostState.showSnackbar(
                if (granted) "Reminder notifications enabled."
                else "Notification permission denied. Enable it in Settings to receive alerts."
            )
        }
    }

    var todayKey by remember { mutableStateOf(DateKeyUtils.todayKey()) }

    DisposableEffect(lifecycleOwner, stepCounterManager) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    todayKey = DateKeyUtils.todayKey()
                    stepCounterManager.refreshPermissionAndStart()
                    hasNotificationPermission = WaterReminderScheduler.hasNotificationPermission(context)
                }
                Lifecycle.Event.ON_PAUSE -> stepCounterManager.stop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            stepCounterManager.stop()
        }
    }

    LaunchedEffect(vm) {
        vm.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var currentTab by remember { mutableStateOf(PulseTab.TODAY) }
    var overlay by remember { mutableStateOf<OverlayRoute>(OverlayRoute.None) }
    var showManualStepsDialog by remember { mutableStateOf(false) }
    var showWaterReminderDialog by remember { mutableStateOf(false) }
    var showSleepReminderDialog by remember { mutableStateOf(false) }
    var showCoachSheet by remember { mutableStateOf(false) }
    var coachInitialTab by remember { mutableStateOf(CoachSheetTab.CHAT) }

    val loadedData = (dashboardState as? UiState.Success)?.data
    val voiceCoachEnabled = loadedData?.profile?.voiceCoachEnabled ?: true
    val defaultRestSeconds = (loadedData?.profile?.restTimerSeconds ?: 45L).toInt()
    val remoteTodaySteps = remember(loadedData?.dailyActivities, todayKey) {
        (loadedData?.dailyActivities
            ?.firstOrNull { it.dateKey == todayKey }
            ?.stepsCount ?: 0L).toInt()
    }

    var lastSyncedSteps by remember { mutableStateOf(0) }
    var lastStepSyncMillis by remember { mutableStateOf(0L) }

    LaunchedEffect(todayKey) {
        lastSyncedSteps = 0
        lastStepSyncMillis = 0L
    }

    // Sync real hardware/carryover/offset steps upward to Firestore (throttled to avoid per-step writes)
    LaunchedEffect(loadedData != null, todayKey, sensorState.totalTodaySteps, remoteTodaySteps) {
        if (loadedData == null) return@LaunchedEffect
        val totalSteps = sensorState.totalTodaySteps
        if (totalSteps <= remoteTodaySteps) return@LaunchedEffect
        val now = System.currentTimeMillis()
        val delta = totalSteps - maxOf(remoteTodaySteps, lastSyncedSteps)
        val shouldSyncNow = delta >= 15 || (now - lastStepSyncMillis) >= 15_000L
        if (shouldSyncNow) {
            lastSyncedSteps = totalSteps
            lastStepSyncMillis = now
            vm.setTodaySteps(totalSteps)
        } else {
            kotlinx.coroutines.delay(5_000L)
            if (sensorState.totalTodaySteps > remoteTodaySteps) {
                lastSyncedSteps = sensorState.totalTodaySteps
                lastStepSyncMillis = System.currentTimeMillis()
                vm.setTodaySteps(sensorState.totalTodaySteps)
            }
        }
    }

    // Flush any unsynced sensor steps when app leaves foreground (observer registered once)
    val latestLoadedData by rememberUpdatedState(loadedData)
    val latestRemoteSteps by rememberUpdatedState(remoteTodaySteps)
    val latestSensorSteps by rememberUpdatedState(sensorState.totalTodaySteps)
    DisposableEffect(lifecycleOwner, stepCounterManager, vm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE && latestLoadedData != null && latestSensorSteps > latestRemoteSteps) {
                stepCounterManager.flush(sync = false)
                vm.setTodaySteps(latestSensorSteps)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Keep AlarmManager water reminder schedule in sync with saved profile settings
    LaunchedEffect(
        loadedData?.profile?.waterReminderEnabled,
        loadedData?.profile?.waterReminderIntervalMinutes,
        loadedData?.profile?.waterReminderStartHour,
        loadedData?.profile?.waterReminderEndHour
    ) {
        val profile = loadedData?.profile ?: return@LaunchedEffect
        WaterReminderScheduler.schedule(
            context = context,
            enabled = profile.waterReminderEnabled,
            intervalMinutes = profile.waterReminderIntervalMinutes.toInt(),
            startHour = profile.waterReminderStartHour.toInt(),
            endHour = profile.waterReminderEndHour.toInt()
        )
    }

    // Keep AlarmManager sleep & wake-up schedule in sync with saved profile settings
    LaunchedEffect(
        loadedData?.profile?.sleepReminderEnabled,
        loadedData?.profile?.sleepHour,
        loadedData?.profile?.sleepMinute,
        loadedData?.profile?.wakeReminderEnabled,
        loadedData?.profile?.wakeHour,
        loadedData?.profile?.wakeMinute
    ) {
        val profile = loadedData?.profile ?: return@LaunchedEffect
        SleepReminderScheduler.schedule(
            context = context,
            sleepEnabled = profile.sleepReminderEnabled,
            sleepHour = profile.sleepHour.toInt(),
            sleepMinute = profile.sleepMinute.toInt(),
            wakeEnabled = profile.wakeReminderEnabled,
            wakeHour = profile.wakeHour.toInt(),
            wakeMinute = profile.wakeMinute.toInt()
        )
    }

    // Memoize today's aggregate totals so per-step sensor updates don't rescan all logs
    val widgetBaseSnapshot = remember(loadedData, todayKey) {
        val d = loadedData ?: return@remember null
        val activity = d.dailyActivities.firstOrNull { it.dateKey == todayKey }
        var consumed = 0L
        var burnedManual = 0L
        val mealWire = CalorieEntryType.MEAL.wireValue
        val burnWire = CalorieEntryType.BURN.wireValue
        for (log in d.calorieLogs) {
            if (log.dateKey == todayKey) {
                if (log.entryType == mealWire) consumed += log.calories
                else if (log.entryType == burnWire) burnedManual += log.calories
            }
        }
        var burnedWorkouts = 0L
        for (workout in d.workoutLogs) {
            if (workout.dateKey == todayKey) burnedWorkouts += workout.caloriesBurned
        }
        var habitsDone = 0
        for (check in d.habitChecks) {
            if (check.dateKey == todayKey && check.completed) habitsDone++
        }
        val kcalLeft = (d.profile.dailyCalorieGoal.toInt() - consumed.toInt() + burnedWorkouts.toInt() + burnedManual.toInt()).coerceAtLeast(0)
        WidgetSnapshot(
            steps = (activity?.stepsCount ?: 0L).toInt(),
            stepsGoal = d.profile.dailyStepsGoal.toInt(),
            waterGlasses = (activity?.waterGlasses ?: 0L).toInt(),
            waterGoalGlasses = d.profile.dailyWaterGoalGlasses.toInt(),
            caloriesLeft = kcalLeft,
            habitsDone = habitsDone,
            habitsTotal = d.habits.size,
            sleepEnabled = d.profile.sleepReminderEnabled,
            sleepHour = d.profile.sleepHour.toInt(),
            sleepMinute = d.profile.sleepMinute.toInt(),
            wakeEnabled = d.profile.wakeReminderEnabled,
            wakeHour = d.profile.wakeHour.toInt(),
            wakeMinute = d.profile.wakeMinute.toInt()
        )
    }

    // Push live summary snapshot to any placed PulseHome home screen widgets
    LaunchedEffect(widgetBaseSnapshot, sensorState.totalTodaySteps) {
        val base = widgetBaseSnapshot ?: return@LaunchedEffect
        PulseHomeWidgetHelper.updateSnapshot(
            context = context,
            snapshot = base.copy(steps = maxOf(base.steps, sensorState.totalTodaySteps))
        )
    }

    val requestPinWidget: () -> Unit = {
        val requested = runCatching {
            val manager = AppWidgetManager.getInstance(context)
            val provider = ComponentName(context, PulseHomeWidgetProvider::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
                manager.requestPinAppWidget(provider, null, null)
            } else {
                false
            }
        }.getOrDefault(false)
        if (!requested) {
            scope.launch {
                snackbarHostState.showSnackbar("Long-press your home screen and add the PulseHome widget.")
            }
        }
    }

    val requestStepPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            stepPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        } else {
            stepCounterManager.refreshPermissionAndStart()
        }
    }

    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            hasNotificationPermission = WaterReminderScheduler.hasNotificationPermission(context)
        }
    }

    when (val activeOverlay = overlay) {
        is OverlayRoute.RoutineDetail -> {
            RoutineDetailScreen(
                routine = activeOverlay.routine,
                voiceCoachEnabled = voiceCoachEnabled,
                onBack = { overlay = OverlayRoute.None },
                onStartWorkout = { overlay = OverlayRoute.WorkoutPlayer(activeOverlay.routine) }
            )
            return
        }
        is OverlayRoute.WorkoutPlayer -> {
            WorkoutPlayerScreen(
                routine = activeOverlay.routine,
                initialVoiceCoachEnabled = voiceCoachEnabled,
                defaultRestSeconds = defaultRestSeconds,
                onVoiceCoachChanged = { vm.toggleVoiceCoach(it) },
                onWorkoutFinished = { elapsed, calories, count ->
                    vm.recordCompletedWorkout(
                        routineId = activeOverlay.routine.id,
                        routineTitle = activeOverlay.routine.title,
                        category = activeOverlay.routine.category,
                        durationSeconds = elapsed,
                        caloriesBurned = calories,
                        exercisesCompleted = count
                    )
                },
                onExit = { overlay = OverlayRoute.None }
            )
            return
        }
        OverlayRoute.RestTimer -> {
            RestTimerScreen(
                initialRestSeconds = defaultRestSeconds,
                voiceCoachEnabled = voiceCoachEnabled,
                onBack = { overlay = OverlayRoute.None }
            )
            return
        }
        OverlayRoute.None -> Unit
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        PulseTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(24.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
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
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets(0, 0, 0, 0))
                    ) {
                        PulseTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (val state = dashboardState) {
                        UiState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        is UiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                EmptyStateCard(
                                    icon = PulseIcons.Rounded.FitnessCenter,
                                    title = "Sync paused",
                                    subtitle = state.message
                                )
                            }
                        }
                        is UiState.Success -> {
                            val data = state.data
                            val workoutStreak = remember(data.workoutLogs, todayKey) {
                                vm.computeWorkoutStreak(data.workoutLogs, todayKey)
                            }
                            when (currentTab) {
                                PulseTab.TODAY -> TodayScreen(
                                    data = data,
                                    todayKey = todayKey,
                                    workoutStreak = workoutStreak,
                                    sensorState = sensorState,
                                    onRequestStepPermission = requestStepPermission,
                                    onOpenManualSteps = { showManualStepsDialog = true },
                                    onAdjustWater = vm::setTodayWater,
                                    onOpenWaterReminderSettings = { showWaterReminderDialog = true },
                                    onOpenSleepReminders = { showSleepReminderDialog = true },
                                    onOpenRoutine = { overlay = OverlayRoute.RoutineDetail(it) },
                                    onStartRoutine = { overlay = OverlayRoute.WorkoutPlayer(it) },
                                    onOpenRestTimer = { overlay = OverlayRoute.RestTimer },
                                    onNavigateWorkouts = { currentTab = PulseTab.WORKOUTS },
                                    onNavigateCalories = { currentTab = PulseTab.CALORIES },
                                    onNavigateHabits = { currentTab = PulseTab.HABITS },
                                    onHabitQuickStep = { habit, next ->
                                        vm.updateHabitProgress(habit, todayKey, next)
                                    },
                                    onLoadStarterHabits = { vm.loadStarterHabits() },
                                    onOpenCoach = {
                                        coachInitialTab = CoachSheetTab.CHAT
                                        showCoachSheet = true
                                    }
                                )
                                PulseTab.WORKOUTS -> WorkoutsScreen(
                                    onOpenRoutine = { overlay = OverlayRoute.RoutineDetail(it) },
                                    onStartRoutine = { overlay = OverlayRoute.WorkoutPlayer(it) },
                                    onOpenRestTimer = { overlay = OverlayRoute.RestTimer },
                                    onOpenCoach = {
                                        coachInitialTab = CoachSheetTab.CHAT
                                        showCoachSheet = true
                                    },
                                    onOpenAiBuilder = {
                                        coachInitialTab = CoachSheetTab.BUILD_PLAN
                                        showCoachSheet = true
                                    }
                                )
                                PulseTab.CALORIES -> CaloriesScreen(
                                    data = data,
                                    selectedDateKey = selectedCalorieDate,
                                    onSelectDate = vm::selectCalorieDate,
                                    onAddEntry = { type, title, cat, kcal, p, c, f ->
                                        vm.addCalorieEntry(type, title, cat, kcal, p, c, f, selectedCalorieDate)
                                    },
                                    onUpdateEntry = vm::updateCalorieEntry,
                                    onDeleteEntry = vm::deleteCalorieEntry
                                )
                                PulseTab.HABITS -> HabitsScreen(
                                    data = data,
                                    todayKey = todayKey,
                                    selectedDateKey = selectedHabitDate,
                                    onSelectDate = vm::selectHabitDate,
                                    computeStreak = vm::computeHabitStreak,
                                    onUpdateProgress = vm::updateHabitProgress,
                                    onAddHabit = vm::addHabit,
                                    onUpdateHabit = vm::updateHabit,
                                    onDeleteHabit = vm::deleteHabit,
                                    onLoadStarterHabits = vm::loadStarterHabits,
                                    onAdjustTodayWater = vm::setTodayWater,
                                    onOpenWaterReminderSettings = { showWaterReminderDialog = true },
                                    onOpenSleepReminders = { showSleepReminderDialog = true }
                                )
                                PulseTab.PROGRESS -> {
                                    val trends = remember(data, todayKey) { vm.buildSevenDayTrends(data, todayKey) }
                                    ProgressScreen(
                                        data = data,
                                        userEmail = userEmail,
                                        workoutStreak = workoutStreak,
                                        trends = trends,
                                        onToggleVoiceCoach = vm::toggleVoiceCoach,
                                        onSaveGoals = vm::saveGoals,
                                        onDeleteWorkoutLog = vm::deleteWorkoutLog,
                                        onOpenRestTimer = { overlay = OverlayRoute.RestTimer },
                                        onOpenWaterReminderSettings = { showWaterReminderDialog = true },
                                        onOpenSleepReminders = { showSleepReminderDialog = true },
                                        onPinWidget = requestPinWidget,
                                        onSignOut = {
                                            signOutFromPulseHome(
                                                credentialManager = credentialManager,
                                                scope = scope
                                            )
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

    if (showManualStepsDialog && loadedData != null) {
        val currentSteps = maxOf(remoteTodaySteps, sensorState.totalTodaySteps)
        ManualStepsDialog(
            currentSteps = currentSteps,
            sensorState = sensorState,
            onDismiss = { showManualStepsDialog = false },
            onSave = { targetTotal, strideCm ->
                stepCounterManager.setManualTotalSteps(targetTotal)
                stepCounterManager.setStrideCm(strideCm)
                lastSyncedSteps = targetTotal
                lastStepSyncMillis = System.currentTimeMillis()
                vm.setTodaySteps(targetTotal)
                showManualStepsDialog = false
                scope.launch { snackbarHostState.showSnackbar("Steps updated to $targetTotal (stride $strideCm cm).") }
            },
            onResetOffset = {
                stepCounterManager.resetManualOffset()
                val sensorOnly = stepCounterManager.state.value.totalTodaySteps
                lastSyncedSteps = sensorOnly
                lastStepSyncMillis = System.currentTimeMillis()
                vm.setTodaySteps(sensorOnly)
                showManualStepsDialog = false
                scope.launch { snackbarHostState.showSnackbar("Manual offset reset to $sensorOnly sensor steps.") }
            }
        )
    }

    if (showWaterReminderDialog && loadedData != null) {
        WaterReminderDialog(
            profile = loadedData.profile,
            hasNotificationPermission = hasNotificationPermission,
            onRequestNotificationPermission = requestNotificationPermission,
            onSendTestNotification = {
                if (!WaterReminderScheduler.hasNotificationPermission(context)) {
                    requestNotificationPermission()
                } else {
                    val sent = WaterReminderScheduler.sendNotificationNow(context)
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (sent) "Test water reminder sent!"
                            else "Could not post notification. Check app notification settings."
                        )
                    }
                }
            },
            onDismiss = { showWaterReminderDialog = false },
            onSave = { enabled, intervalMinutes, startHour, endHour, goalGlasses ->
                vm.saveWaterReminderSettings(
                    enabled = enabled,
                    intervalMinutes = intervalMinutes,
                    startHour = startHour,
                    endHour = endHour,
                    dailyWaterGoalGlasses = goalGlasses
                )
                WaterReminderScheduler.schedule(
                    context = context,
                    enabled = enabled,
                    intervalMinutes = intervalMinutes,
                    startHour = startHour,
                    endHour = endHour,
                    forceReschedule = true
                )
                showWaterReminderDialog = false
            }
        )
    }

    if (showSleepReminderDialog && loadedData != null) {
        SleepReminderDialog(
            profile = loadedData.profile,
            hasNotificationPermission = hasNotificationPermission,
            onRequestNotificationPermission = requestNotificationPermission,
            onSendTestSleepNotification = {
                if (!WaterReminderScheduler.hasNotificationPermission(context)) {
                    requestNotificationPermission()
                } else {
                    val sent = SleepReminderScheduler.sendNotificationNow(context, isWakeUp = false)
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (sent) "Test bedtime alert sent!"
                            else "Could not post notification. Check app notification settings."
                        )
                    }
                }
            },
            onSendTestWakeNotification = {
                if (!WaterReminderScheduler.hasNotificationPermission(context)) {
                    requestNotificationPermission()
                } else {
                    val sent = SleepReminderScheduler.sendNotificationNow(context, isWakeUp = true)
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (sent) "Test wake-up alert sent!"
                            else "Could not post notification. Check app notification settings."
                        )
                    }
                }
            },
            onDismiss = { showSleepReminderDialog = false },
            onSave = { sleepEnabled, sleepHour, sleepMinute, wakeEnabled, wakeHour, wakeMinute ->
                vm.saveSleepWakeSettings(
                    sleepEnabled = sleepEnabled,
                    sleepHour = sleepHour,
                    sleepMinute = sleepMinute,
                    wakeEnabled = wakeEnabled,
                    wakeHour = wakeHour,
                    wakeMinute = wakeMinute
                )
                SleepReminderScheduler.schedule(
                    context = context,
                    sleepEnabled = sleepEnabled,
                    sleepHour = sleepHour,
                    sleepMinute = sleepMinute,
                    wakeEnabled = wakeEnabled,
                    wakeHour = wakeHour,
                    wakeMinute = wakeMinute,
                    forceReschedule = true
                )
                showSleepReminderDialog = false
            }
        )
    }

    if (showCoachSheet && loadedData != null) {
        val streak = remember(loadedData.workoutLogs, todayKey) {
            vm.computeWorkoutStreak(loadedData.workoutLogs, todayKey)
        }
        val timeLabel = remember(showCoachSheet, todayKey) { DateKeyUtils.formatCurrentTimeLabel() }
        // Memoize daily log totals separately from step ticks to avoid rescanning logs while walking.
        val coachBase = remember(loadedData, todayKey) {
            val activity = loadedData.dailyActivities.firstOrNull { it.dateKey == todayKey }
            var consumedSum = 0L
            var burnedManualSum = 0L
            val mealWire = CalorieEntryType.MEAL.wireValue
            val burnWire = CalorieEntryType.BURN.wireValue
            for (log in loadedData.calorieLogs) {
                if (log.dateKey == todayKey) {
                    if (log.entryType == mealWire) consumedSum += log.calories
                    else if (log.entryType == burnWire) burnedManualSum += log.calories
                }
            }
            var burnedWorkoutsSum = 0L
            var durationSum = 0L
            for (workout in loadedData.workoutLogs) {
                if (workout.dateKey == todayKey) {
                    burnedWorkoutsSum += workout.caloriesBurned
                    durationSum += workout.durationSeconds
                }
            }
            var habitsDone = 0
            for (check in loadedData.habitChecks) {
                if (check.dateKey == todayKey && check.completed) habitsDone++
            }
            val consumed = consumedSum.toInt()
            val burnedTotal = (burnedWorkoutsSum + burnedManualSum).toInt()
            val calGoal = loadedData.profile.dailyCalorieGoal.toInt().coerceAtLeast(800)
            CoachContextSnapshot(
                firstName = loadedData.profile.displayName.trim().substringBefore(" ").ifBlank { "Athlete" },
                activeMinutesToday = (durationSum / 60L).toInt(),
                activeMinutesGoal = loadedData.profile.dailyWorkoutMinutesGoal.toInt(),
                caloriesConsumed = consumed,
                caloriesBurned = burnedTotal,
                caloriesLeft = (calGoal - consumed + burnedTotal).coerceAtLeast(0),
                caloriesGoal = calGoal,
                stepsToday = (activity?.stepsCount ?: 0L).toInt(),
                stepsGoal = loadedData.profile.dailyStepsGoal.toInt(),
                waterGlasses = (activity?.waterGlasses ?: 0L).toInt(),
                waterGoalGlasses = loadedData.profile.dailyWaterGoalGlasses.toInt(),
                habitsDone = habitsDone,
                habitsTotal = loadedData.habits.size,
                sleepReminderEnabled = loadedData.profile.sleepReminderEnabled,
                sleepHour = loadedData.profile.sleepHour.toInt(),
                sleepMinute = loadedData.profile.sleepMinute.toInt(),
                wakeReminderEnabled = loadedData.profile.wakeReminderEnabled,
                wakeHour = loadedData.profile.wakeHour.toInt(),
                wakeMinute = loadedData.profile.wakeMinute.toInt()
            )
        }
        val snapshot = remember(coachBase, sensorState, streak, timeLabel) {
            val resolvedSteps = maxOf(coachBase.stepsToday, sensorState.totalTodaySteps)
            val strideCm = sensorState.strideCm.coerceIn(50, 110)
            coachBase.copy(
                workoutStreakDays = streak,
                stepsToday = resolvedSteps,
                distanceKm = resolvedSteps * (strideCm / 100_000.0),
                stepCalories = (resolvedSteps * (0.04 * (strideCm / 76.0))).toInt(),
                stepSourceLabel = sensorState.source.label,
                manualStepOffset = sensorState.manualOffset,
                strideCm = strideCm,
                paceStepsPerMin = sensorState.paceStepsPerMin,
                currentTimeLabel = timeLabel
            )
        }
        PulseCoachSheet(
            snapshot = snapshot,
            messages = coachMessages,
            uiState = coachUiState,
            insightState = coachInsightState,
            customPlanState = coachCustomPlanState,
            initialTab = coachInitialTab,
            onSendMessage = { text -> coachVm.sendMessage(text, snapshot) },
            onRetryChat = coachVm::retryLastMessage,
            onClearChat = coachVm::clearChat,
            onGenerateBrief = { coachVm.generateDailyBrief(snapshot) },
            onRetryBrief = coachVm::retryDailyBrief,
            onGenerateCustomPlan = { req -> coachVm.generateCustomWorkout(req, snapshot) },
            onRetryCustomPlan = coachVm::retryCustomWorkout,
            onOpenRoutine = { routine ->
                showCoachSheet = false
                overlay = OverlayRoute.RoutineDetail(routine)
            },
            onStartRoutine = { routine ->
                showCoachSheet = false
                overlay = OverlayRoute.WorkoutPlayer(routine)
            },
            onDismiss = { showCoachSheet = false }
        )
    }
}
