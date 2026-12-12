package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.example.data.ClockSettings
import com.example.data.WorldCityCatalog
import com.example.ui.LocalAppStrings
import com.example.ui.theme.ClockBlack
import com.example.ui.theme.ClockWhite
import com.example.ui.theme.ClockWhiteMuted
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.PottaOneFontFamily
import com.example.ui.theme.TextSecondary
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@Composable
fun OnlineClockTab(
    getEpochMillis: () -> Long,
    settings: ClockSettings,
    overlayVisible: Boolean,
    onSelectClockTimeZone: (String) -> Unit,
    onTapScreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    var nowEpochMs by remember { mutableLongStateOf(getEpochMillis()) }
    var showTimeZoneSheet by remember { mutableStateOf(false) }

    LaunchedEffect(getEpochMillis) {
        while (true) {
            val current = getEpochMillis()
            nowEpochMs = current
            val msToNextSecond = (1000L - (current % 1000L)).coerceIn(25L, 1000L)
            kotlinx.coroutines.delay(msToNextSecond)
        }
    }

    val view = LocalView.current
    DisposableEffect(view, settings.keepScreenOn) {
        view.keepScreenOn = settings.keepScreenOn
        onDispose {
            view.keepScreenOn = false
        }
    }

    val activeTimeZone = remember(settings.clockTimeZoneId) {
        if (settings.clockTimeZoneId.isNotBlank()) {
            TimeZone.getTimeZone(settings.clockTimeZoneId)
        } else {
            TimeZone.getDefault()
        }
    }
    val activeZoneInfo = remember(activeTimeZone.id) {
        WorldCityCatalog.findByZoneId(activeTimeZone.id)
    }
    val offsetLabel = remember(activeTimeZone.id, nowEpochMs / 60_000L) {
        WorldCityCatalog.formatUtcOffset(activeTimeZone, nowEpochMs)
    }
    val zoneChipLabel = if (settings.clockTimeZoneId.isBlank()) {
        if (s.isEnglish) {
            "Local (${activeZoneInfo.displayName(true)}) • $offsetLabel"
        } else {
            "現在地・端末 (${activeZoneInfo.displayName(false)}) • $offsetLabel"
        }
    } else {
        "${activeZoneInfo.displayName(s.isEnglish)} • $offsetLabel"
    }

    val cal = remember(nowEpochMs / 1000L, activeTimeZone) {
        Calendar.getInstance(activeTimeZone).apply { timeInMillis = nowEpochMs }
    }
    val hourValue = if (settings.use24HourFormat) {
        cal.get(Calendar.HOUR_OF_DAY)
    } else {
        cal.get(Calendar.HOUR).let { if (it == 0) 12 else it }
    }
    val minuteValue = cal.get(Calendar.MINUTE)
    val secondValue = cal.get(Calendar.SECOND)

    val timeText = if (settings.showSeconds) {
        String.format(Locale.US, "%02d:%02d:%02d", hourValue, minuteValue, secondValue)
    } else {
        String.format(Locale.US, "%02d:%02d", hourValue, minuteValue)
    }

    val dateBase = String.format(
        Locale.US,
        "%02d/%02d/%02d",
        cal.get(Calendar.YEAR) % 100,
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH),
    )
    val dateText = if (settings.use24HourFormat) {
        dateBase
    } else {
        val amPm = if (cal.get(Calendar.AM_PM) == Calendar.AM) "AM" else "PM"
        "$dateBase $amPm"
    }

    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ClockBlack)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onTapScreen,
            )
            .testTag("online_clock_surface"),
    ) {
        val w = maxWidth
        val height = maxHeight
        val isLandscape = w > height

        val widthFactor = if (settings.showSeconds) {
            if (isLandscape) 0.145f else 0.17f
        } else {
            if (isLandscape) 0.21f else 0.25f
        }
        val targetTimeDp = if (isLandscape) {
            min(w * widthFactor, height * 0.38f)
        } else {
            min(w * widthFactor, height * 0.22f)
        }
        val targetDateDp = if (isLandscape) {
            targetTimeDp * 0.46f
        } else {
            targetTimeDp * 0.50f
        }

        val animatedTimeDp by animateDpAsState(
            targetValue = targetTimeDp,
            animationSpec = tween(durationMillis = 240),
            label = "timeSizeTransition",
        )
        val animatedDateDp by animateDpAsState(
            targetValue = targetDateDp,
            animationSpec = tween(durationMillis = 240),
            label = "dateSizeTransition",
        )

        val minuteTick = (nowEpochMs / 60_000L).toInt()
        val burnInEnabled = settings.burnInProtection
        val burnInOffsetX by animateDpAsState(
            targetValue = if (burnInEnabled) ((minuteTick % 5) - 2).dp else 0.dp,
            animationSpec = tween(durationMillis = 800),
            label = "burnInX",
        )
        val burnInOffsetY by animateDpAsState(
            targetValue = if (burnInEnabled) (((minuteTick / 5) % 3) - 1).dp else 0.dp,
            animationSpec = tween(durationMillis = 800),
            label = "burnInY",
        )

        val timeSp = with(density) { animatedTimeDp.toSp() }
        val dateSp = with(density) { animatedDateDp.toSp() }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = w * 0.04f)
                    .offset(x = burnInOffsetX, y = burnInOffsetY),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = timeText,
                    color = ClockWhite,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(
                        fontFamily = PottaOneFontFamily,
                        fontSize = timeSp,
                        lineHeight = timeSp,
                    ),
                    modifier = Modifier.testTag("clock_time_text"),
                )

                if (settings.showDate) {
                    Text(
                        text = dateText,
                        color = ClockWhiteMuted,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        style = TextStyle(
                            fontFamily = PottaOneFontFamily,
                            fontSize = dateSp,
                            lineHeight = dateSp * 1.5f,
                        ),
                        modifier = Modifier.testTag("clock_date_text"),
                    )
                }

                if (settings.clockTimeZoneId.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .clip(CircleShape)
                            .clickable { showTimeZoneSheet = true }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("clock_active_tz_badge"),
                    ) {
                        GoogleSymbolIcon(
                            symbol = GoogleSymbols.Public,
                            contentDescription = null,
                            tint = TextSecondary,
                            size = 16.dp,
                        )
                        Text(
                            text = zoneChipLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Top quick-pick timezone pill (shown when bar is revealed or auto-hide is off)
            AnimatedVisibility(
                visible = overlayVisible || !settings.autoHideClockBar,
                enter = slideInVertically(tween(220)) { -it } + fadeIn(tween(220)),
                exit = slideOutVertically(tween(220)) { -it } + fadeOut(tween(220)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 14.dp, start = 16.dp, end = 16.dp),
            ) {
                Surface(
                    onClick = { showTimeZoneSheet = true },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, OutlineSubtle.copy(alpha = 0.8f)),
                    modifier = Modifier.testTag("clock_timezone_pill"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        GoogleSymbolIcon(
                            symbol = GoogleSymbols.Public,
                            contentDescription = null,
                            tint = ClockWhite,
                            size = 18.dp,
                        )
                        Text(
                            text = zoneChipLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = ClockWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(modifier = Modifier.padding(0.dp))
                        GoogleSymbolIcon(
                            symbol = GoogleSymbols.ExpandMore,
                            contentDescription = s.settingsTimezoneSheetTitle,
                            tint = TextSecondary,
                            size = 18.dp,
                        )
                    }
                }
            }
        }
    }

    if (showTimeZoneSheet) {
        ClockTimeZonePickerSheet(
            currentZoneId = settings.clockTimeZoneId,
            use24HourFormat = settings.use24HourFormat,
            nowMs = nowEpochMs,
            onSelectZoneId = onSelectClockTimeZone,
            onDismiss = { showTimeZoneSheet = false },
        )
    }
}
