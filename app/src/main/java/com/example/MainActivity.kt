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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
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
import com.example.alarm.ActiveAlarmRingController
import com.example.alarm.AlarmControllerActions
import com.example.alarm.AlarmNotificationHelper
import com.example.ui.AppStrings
import com.example.ui.ClockViewModel
import com.example.ui.LocalAppStrings
import com.example.ui.components.AlarmRingingScreen
import com.example.ui.components.AlarmTab
import com.example.ui.components.GoogleSymbolIcon
import com.example.ui.components.GoogleSymbols
import com.example.ui.components.OnlineClockTab
import com.example.ui.components.SettingsTab
import com.example.ui.components.StopwatchTab
import com.example.ui.components.TimerTab
import com.example.ui.components.WorldClockTab
import com.example.ui.stringsForLanguage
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
    val labelSelector: (AppStrings) -> String,
    val selectedSymbol: String,
    val unselectedSymbol: String,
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
    val multiTimerState by viewModel.multiTimerState.collectAsStateWithLifecycle()
    val stopwatchState by viewModel.stopwatchState.collectAsStateWithLifecycle()
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()
    val previewingAlarmId by viewModel.previewingAlarmId.collectAsStateWithLifecycle()
    val previewingSoundUri by viewModel.previewingSoundUri.collectAsStateWithLifecycle()
    val ringingAlarm by ActiveAlarmRingController.ringingAlarm.collectAsStateWithLifecycle()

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
            ClockTabDestination(ClockRoutes.CLOCK, { it.navClock }, GoogleSymbols.Schedule, GoogleSymbols.Schedule),
            ClockTabDestination(ClockRoutes.WORLD, { it.navWorld }, GoogleSymbols.Public, GoogleSymbols.Public),
            ClockTabDestination(ClockRoutes.TIMER, { it.navTimer }, GoogleSymbols.HourglassBottom, GoogleSymbols.HourglassEmpty),
            ClockTabDestination(ClockRoutes.STOPWATCH, { it.navStopwatch }, GoogleSymbols.Timer, GoogleSymbols.Timer),
            ClockTabDestination(ClockRoutes.ALARM, { it.navAlarm }, GoogleSymbols.Alarm, GoogleSymbols.Alarm),
            ClockTabDestination(ClockRoutes.SETTINGS, { it.navSettings }, GoogleSymbols.Settings, GoogleSymbols.Settings),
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
    val appStrings = stringsForLanguage(clockSettings.appLanguage)

    CompositionLocalProvider(LocalAppStrings provides appStrings) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = (maxWidth > maxHeight && maxWidth >= 500.dp) || maxWidth >= 600.dp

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
                            applySafeDrawingInsets = false,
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
                                overlayVisible = clockOverlayVisible,
                                onSelectClockTimeZone = { zoneId ->
                                    viewModel.updateClockSettings { it.copy(clockTimeZoneId = zoneId) }
                                },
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
                                state = multiTimerState,
                                onSelectPreset = viewModel::setTimerPreset,
                                onAppendDigits = viewModel::appendTimerDigits,
                                onBackspace = viewModel::backspaceTimerDigit,
                                onClearInput = viewModel::clearTimerInput,
                                onCreateAndStartTimer = {
                                    requestNotificationPermissionIfNeeded()
                                    viewModel.createAndStartTimer()
                                },
                                onOpenAddPad = viewModel::openAddTimerPad,
                                onCloseAddPad = viewModel::closeAddTimerPad,
                                onPauseTimer = viewModel::pauseTimer,
                                onResumeTimer = { timerId ->
                                    requestNotificationPermissionIfNeeded()
                                    viewModel.resumeTimer(timerId)
                                },
                                onResetTimer = viewModel::resetTimer,
                                onAddOneMinute = viewModel::addOneMinuteToTimer,
                                onDeleteTimer = viewModel::deleteTimer,
                                onUpdateTimerLabel = viewModel::updateTimerLabel,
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
                                previewingSoundUri = previewingSoundUri,
                                use24HourFormat = clockSettings.use24HourFormat,
                                defaultAlertSoundUri = clockSettings.defaultAlertSoundUri,
                                defaultAlertSoundName = clockSettings.defaultAlertSoundName,
                                onToggleAlarm = viewModel::toggleAlarmEnabled,
                                onSaveAlarm = viewModel::saveAlarm,
                                onDeleteAlarm = viewModel::deleteAlarm,
                                onTogglePreview = viewModel::toggleAlarmPreview,
                                onToggleSoundUriPreview = viewModel::toggleSoundUriPreview,
                                onStopPreview = viewModel::stopAlarmPreview,
                                onRequestNotificationPermission = requestNotificationPermissionIfNeeded,
                            )
                        }
                        composable(ClockRoutes.SETTINGS) {
                            BackHandler { navigateToTab(ClockRoutes.CLOCK) }
                            SettingsTab(
                                settings = clockSettings,
                                worldDisplayMode = worldDisplayMode,
                                syncStatus = syncStatus,
                                previewingSoundUri = previewingSoundUri,
                                onToggleSoundUriPreview = viewModel::toggleSoundUriPreview,
                                onStopPreview = viewModel::stopAlarmPreview,
                                onUpdateSettings = viewModel::updateClockSettings,
                                onSelectWorldDisplayMode = viewModel::setWorldDisplayMode,
                                onSelectTimeSyncSource = viewModel::selectTimeSyncSource,
                                onSaveCustomNtpDomain = viewModel::saveAndSyncCustomNtpDomain,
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
                        applySafeDrawingInsets = true,
                    )
                }
            }

            ringingAlarm?.let { activeAlarm ->
                AlarmRingingScreen(
                    alarm = activeAlarm,
                    use24HourFormat = clockSettings.use24HourFormat,
                    onStop = {
                        AlarmControllerActions.stopRingingAlarm(context, activeAlarm.alarmId)
                    },
                    onSnooze = {
                        AlarmControllerActions.snoozeRingingAlarm(context, activeAlarm)
                    },
                    modifier = Modifier.fillMaxSize(),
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
    val strings = LocalAppStrings.current
    Surface(
        color = ClockBlack.copy(alpha = 0.96f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = OutlineSubtle, thickness = 0.5.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .height(74.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                destinations.forEach { dest ->
                    val selected = currentRoute == dest.route
                    val label = dest.labelSelector(strings)
                    val tabWeight = when {
                        dest.route == ClockRoutes.STOPWATCH -> 1.56f
                        dest.route == ClockRoutes.SETTINGS && strings.isEnglish -> 1.15f
                        dest.route == ClockRoutes.TIMER || dest.route == ClockRoutes.ALARM -> 0.96f
                        else -> 0.84f
                    }
                    val interactionSource = remember { MutableInteractionSource() }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(tabWeight)
                            .fillMaxHeight()
                            .minimumInteractiveComponentSize()
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(bounded = false, color = ClockWhite),
                                role = Role.Tab,
                                onClick = { onNavigate(dest.route) },
                            )
                            .testTag("nav_tab_${dest.route}"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) Color(0xFF1F1F23) else Color.Transparent)
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                        ) {
                            GoogleSymbolIcon(
                                symbol = if (selected) dest.selectedSymbol else dest.unselectedSymbol,
                                contentDescription = label,
                                tint = if (selected) ClockWhite else TextSecondary,
                                size = 22.dp,
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = label,
                            color = if (selected) ClockWhite else TextSecondary,
                            fontSize = if (label.length >= 7) 9.sp else 10.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            letterSpacing = (-0.25).sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClockSideNavRail(
    destinations: List<ClockTabDestination>,
    currentRoute: String,
    onNavigate: (String) -> Unit,
    applySafeDrawingInsets: Boolean,
) {
    val strings = LocalAppStrings.current
    Surface(
        color = ClockBlack.copy(alpha = 0.96f),
        modifier = Modifier.fillMaxHeight(),
    ) {
        Row(modifier = Modifier.fillMaxHeight()) {
            val insetModifier = if (applySafeDrawingInsets) {
                Modifier.windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start),
                )
            } else {
                Modifier
            }
            BoxWithConstraints(
                modifier = insetModifier
                    .fillMaxHeight()
                    .width(78.dp),
            ) {
                val isCompactHeight = maxHeight < 460.dp
                val verticalPadding = if (isCompactHeight) 6.dp else 12.dp
                val itemSpacing = if (isCompactHeight) 2.dp else 6.dp
                val minItemHeight = if (isCompactHeight) 48.dp else 56.dp

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = verticalPadding, horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(itemSpacing, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    destinations.forEach { dest ->
                        val selected = currentRoute == dest.route
                        val label = dest.labelSelector(strings)
                        val interactionSource = remember { MutableInteractionSource() }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(minItemHeight)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = ripple(bounded = true, color = ClockWhite),
                                    role = Role.Tab,
                                    onClick = { onNavigate(dest.route) },
                                )
                                .testTag("rail_tab_${dest.route}"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(width = 48.dp, height = if (isCompactHeight) 26.dp else 30.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) Color(0xFF1F1F23) else Color.Transparent),
                            ) {
                                GoogleSymbolIcon(
                                    symbol = if (selected) dest.selectedSymbol else dest.unselectedSymbol,
                                    contentDescription = label,
                                    tint = if (selected) ClockWhite else TextSecondary,
                                    size = if (isCompactHeight) 20.dp else 22.dp,
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = label,
                                color = if (selected) ClockWhite else TextSecondary,
                                fontSize = if (label.length >= 7) 8.5.sp else 9.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                letterSpacing = (-0.25).sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            VerticalDivider(color = OutlineSubtle, thickness = 0.5.dp)
        }
    }
}
