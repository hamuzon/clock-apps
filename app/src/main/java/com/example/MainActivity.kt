package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.alarm.AlarmNotificationHelper
import com.example.ui.ClockViewModel
import com.example.ui.components.AlarmTab
import com.example.ui.components.OnlineClockTab
import com.example.ui.components.SettingsTab
import com.example.ui.components.StopwatchTab
import com.example.ui.components.TimerTab
import com.example.ui.components.WorldClockTab
import com.example.ui.theme.ClockAppTheme
import com.example.ui.theme.ClockBlack
import com.example.ui.theme.ClockWhite
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AlarmNotificationHelper.ensureChannel(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        setContent {
            ClockAppTheme {
                ClockAppRoot()
            }
        }
    }
}

private data class ClockTabDestination(
    val route: String,
    val labelResId: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private object ClockRoutes {
    const val CLOCK = "clock"
    const val WORLD = "world"
    const val TIMER = "timer"
    const val STOPWATCH = "stopwatch"
    const val ALARM = "alarm"
    const val SETTINGS = "settings"
}

@Composable
fun ClockAppRoot(
    viewModel: ClockViewModel = viewModel(),
) {
    val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
    val clockSettings by viewModel.clockSettings.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val worldCityIds by viewModel.worldCityIds.collectAsStateWithLifecycle()
    val worldDisplayMode by viewModel.worldDisplayMode.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val stopwatchState by viewModel.stopwatchState.collectAsStateWithLifecycle()
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()
    val previewingAlarmId by viewModel.previewingAlarmId.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    val requestNotificationPermissionIfNeeded = remember(context) {
        {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ClockRoutes.CLOCK

    val destinations = remember {
        listOf(
            ClockTabDestination(ClockRoutes.CLOCK, R.string.nav_clock, Icons.Filled.Schedule, Icons.Outlined.Schedule),
            ClockTabDestination(ClockRoutes.WORLD, R.string.nav_world, Icons.Filled.Public, Icons.Outlined.Public),
            ClockTabDestination(ClockRoutes.TIMER, R.string.nav_timer, Icons.Filled.HourglassBottom, Icons.Outlined.HourglassEmpty),
            ClockTabDestination(ClockRoutes.STOPWATCH, R.string.nav_stopwatch, Icons.Filled.Timer, Icons.Outlined.Timer),
            ClockTabDestination(ClockRoutes.ALARM, R.string.nav_alarm, Icons.Filled.Alarm, Icons.Outlined.Alarm),
            ClockTabDestination(ClockRoutes.SETTINGS, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings),
        )
    }

    // 1unarw/clock_app-inspired auto-hide bar on the initial Clock screen:
    // hidden by default; tapping the clock reveals the bar for a few seconds.
    var clockOverlayVisible by remember { mutableStateOf(false) }
    var clockOverlayTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(currentRoute) {
        if (currentRoute != ClockRoutes.CLOCK) {
            clockOverlayVisible = false
        }
    }

    LaunchedEffect(
        clockOverlayVisible,
        clockOverlayTrigger,
        clockSettings.autoHideClockBar,
        clockSettings.barAutoHideSeconds,
        currentRoute,
    ) {
        if (
            clockOverlayVisible &&
            currentRoute == ClockRoutes.CLOCK &&
            clockSettings.autoHideClockBar
        ) {
            delay(clockSettings.barAutoHideSeconds * 1000L)
            clockOverlayVisible = false
        }
    }

    val navigateToTab: (String) -> Unit = { route ->
        if (route == ClockRoutes.CLOCK) {
            clockOverlayVisible = false
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val isClockTab = currentRoute == ClockRoutes.CLOCK
    val isClockImmersiveMode = isClockTab && clockSettings.autoHideClockBar

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = ClockBlack,
                contentWindowInsets = if (isClockImmersiveMode) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
                bottomBar = {
                    if (!useNavRail && !isClockImmersiveMode) {
                        ClockBottomNavBar(
                            destinations = destinations,
                            currentRoute = currentRoute,
                            onNavigate = navigateToTab,
                        )
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useNavRail && !isClockImmersiveMode) {
                        ClockSideNavRail(
                            destinations = destinations,
                            currentRoute = currentRoute,
                            onNavigate = navigateToTab,
                        )
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ClockRoutes.CLOCK,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        composable(ClockRoutes.CLOCK) {
                            OnlineClockTab(
                                getEpochMillis = viewModel::currentEpochMillis,
                                settings = clockSettings,
                                onTapScreen = {
                                    if (clockSettings.autoHideClockBar) {
                                        if (clockOverlayVisible) {
                                            clockOverlayVisible = false
                                        } else {
                                            clockOverlayVisible = true
                                            clockOverlayTrigger++
                                        }
                                    }
                                },
                            )
                        }
                        composable(ClockRoutes.WORLD) {
                            BackHandler { navigateToTab(ClockRoutes.CLOCK) }
                            WorldClockTab(
                                nowMillis = nowMillis,
                                worldCityIds = worldCityIds,
                                displayMode = worldDisplayMode,
                                use24HourFormat = clockSettings.use24HourFormat,
                                hideModeBar = clockSettings.hideWorldClockModeBar,
                                onSelectDisplayMode = viewModel::setWorldDisplayMode,
                                onAddCity = viewModel::addWorldCity,
                                onRemoveCity = viewModel::removeWorldCity,
                            )
                        }
                        composable(ClockRoutes.TIMER) {
                            BackHandler { navigateToTab(ClockRoutes.CLOCK) }
                            TimerTab(
                                state = timerState,
                                onSelectPreset = viewModel::setTimerPreset,
                                onAppendDigits = viewModel::appendTimerDigits,
                                onBackspace = viewModel::backspaceTimerDigit,
                                onClearInput = viewModel::clearTimerInput,
                                onStartOrResume = {
                                    requestNotificationPermissionIfNeeded()
                                    viewModel.startOrResumeTimer()
                                },
                                onPause = viewModel::pauseTimer,
                                onReset = viewModel::resetTimer,
                                onAddOneMinute = viewModel::addOneMinuteToTimer,
                                onStopAlert = viewModel::stopTimerAlert,
                            )
                        }
                        composable(ClockRoutes.STOPWATCH) {
                            BackHandler { navigateToTab(ClockRoutes.CLOCK) }
                            StopwatchTab(
                                state = stopwatchState,
                                onToggleRun = viewModel::toggleStopwatch,
                                onLap = viewModel::recordStopwatchLap,
                                onReset = viewModel::resetStopwatch,
                            )
                        }
                        composable(ClockRoutes.ALARM) {
                            BackHandler { navigateToTab(ClockRoutes.CLOCK) }
                            AlarmTab(
                                alarms = alarms,
                                nowMillis = nowMillis,
                                previewingAlarmId = previewingAlarmId,
                                use24HourFormat = clockSettings.use24HourFormat,
                                onToggleAlarm = viewModel::toggleAlarmEnabled,
                                onSaveAlarm = viewModel::saveAlarm,
                                onDeleteAlarm = viewModel::deleteAlarm,
                                onTogglePreview = viewModel::toggleAlarmPreview,
                                onRequestNotificationPermission = requestNotificationPermissionIfNeeded,
                            )
                        }
                        composable(ClockRoutes.SETTINGS) {
                            BackHandler { navigateToTab(ClockRoutes.CLOCK) }
                            SettingsTab(
                                settings = clockSettings,
                                worldDisplayMode = worldDisplayMode,
                                syncStatus = syncStatus,
                                onUpdateSettings = viewModel::updateClockSettings,
                                onSelectWorldDisplayMode = viewModel::setWorldDisplayMode,
                                onResyncNow = viewModel::resyncTimeNow,
                                onResetSettings = viewModel::resetClockSettings,
                            )
                        }
                    }
                }
            }

            // Overlay navigation bar when on the immersive Clock tab so the centered clock never jumps
            if (isClockImmersiveMode && !useNavRail) {
                AnimatedVisibility(
                    visible = clockOverlayVisible,
                    enter = slideInVertically(animationSpec = tween(220)) { it } + fadeIn(tween(220)),
                    exit = slideOutVertically(animationSpec = tween(220)) { it } + fadeOut(tween(220)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                ) {
                    ClockBottomNavBar(
                        destinations = destinations,
                        currentRoute = currentRoute,
                        onNavigate = navigateToTab,
                    )
                }
            }

            if (isClockImmersiveMode && useNavRail) {
                AnimatedVisibility(
                    visible = clockOverlayVisible,
                    enter = slideInHorizontally(animationSpec = tween(220)) { -it } + fadeIn(tween(220)),
                    exit = slideOutHorizontally(animationSpec = tween(220)) { -it } + fadeOut(tween(220)),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxHeight(),
                ) {
                    ClockSideNavRail(
                        destinations = destinations,
                        currentRoute = currentRoute,
                        onNavigate = navigateToTab,
                    )
                }
            }
        }
    }
}

@Composable
private fun ClockBottomNavBar(
    destinations: List<ClockTabDestination>,
    currentRoute: String,
    onNavigate: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(color = OutlineSubtle, thickness = 0.5.dp)
        NavigationBar(
            containerColor = ClockBlack.copy(alpha = 0.94f),
            windowInsets = WindowInsets.navigationBars,
        ) {
            destinations.forEach { dest ->
                val selected = currentRoute == dest.route
                val label = stringResource(dest.labelResId)
                NavigationBarItem(
                    selected = selected,
                    onClick = { onNavigate(dest.route) },
                    icon = {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = label,
                        )
                    },
                    label = {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = ClockWhite,
                        selectedTextColor = ClockWhite,
                        indicatorColor = Color(0xFF1F1F23),
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary,
                    ),
                    modifier = Modifier.testTag("nav_tab_${dest.route}"),
                )
            }
        }
    }
}

@Composable
private fun ClockSideNavRail(
    destinations: List<ClockTabDestination>,
    currentRoute: String,
    onNavigate: (String) -> Unit,
) {
    Row(modifier = Modifier.fillMaxHeight()) {
        NavigationRail(
            containerColor = ClockBlack.copy(alpha = 0.94f),
            modifier = Modifier
                .fillMaxHeight()
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            Spacer(modifier = Modifier.weight(1f))
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                destinations.forEach { dest ->
                    val selected = currentRoute == dest.route
                    val label = stringResource(dest.labelResId)
                    NavigationRailItem(
                        selected = selected,
                        onClick = { onNavigate(dest.route) },
                        icon = {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = label,
                            )
                        },
                        label = {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = ClockWhite,
                            selectedTextColor = ClockWhite,
                            indicatorColor = Color(0xFF1F1F23),
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary,
                        ),
                        modifier = Modifier.testTag("rail_tab_${dest.route}"),
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
        }
        VerticalDivider(color = OutlineSubtle, thickness = 0.5.dp)
    }
}
