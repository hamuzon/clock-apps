package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alarm.RingingAlarmInfo
import com.example.data.WorldCityCatalog
import com.example.ui.LocalAppStrings
import com.example.ui.theme.ClockBlack
import com.example.ui.theme.ClockWhite
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SlowestCoral
import com.example.ui.theme.SurfaceBlackVariant
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.TimeZone

@Composable
fun AlarmRingingScreen(
    alarm: RingingAlarmInfo,
    use24HourFormat: Boolean,
    onStop: () -> Unit,
    onSnooze: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (isActive) {
            nowMillis = System.currentTimeMillis()
            val delayMs = 1_000L - (nowMillis % 1_000L)
            delay(delayMs.coerceIn(100L, 1_000L))
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "alarmPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "alarmIconPulse",
    )

    val tz = TimeZone.getDefault()
    val timeText = WorldCityCatalog.formatTime(
        epochMillis = nowMillis,
        tz = tz,
        showSeconds = false,
        use24Hour = use24HourFormat,
    )
    val dateText = WorldCityCatalog.formatShortDate(
        epochMillis = nowMillis,
        tz = tz,
        isEnglish = s.isEnglish,
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ClockBlack)
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        val isLandscape = maxWidth >= 500.dp && maxWidth > maxHeight

        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 860.dp),
                horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = SlowestCoral.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, SlowestCoral.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .size(62.dp)
                                .scale(pulseScale),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                GoogleSymbolIcon(
                                    symbol = GoogleSymbols.Alarm,
                                    contentDescription = s.alarmRingingTitle,
                                    tint = SlowestCoral,
                                    size = 30.dp,
                                )
                            }
                        }

                        if (alarm.isSnooze) {
                            Surface(
                                shape = CircleShape,
                                color = SurfaceBlackVariant,
                                border = BorderStroke(0.8.dp, OutlineSubtle),
                            ) {
                                Text(
                                    text = s.alarmRingingSnoozedBadge,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ClockWhite,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = timeText,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 56.sp,
                        color = ClockWhite,
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = alarm.label.ifBlank { s.alarmRingingTitle },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = ClockWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(0.85f)
                        .widthIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Button(
                        onClick = onStop,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SlowestCoral,
                            contentColor = ClockWhite,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(72.dp)
                            .testTag("ringing_alarm_stop_button"),
                    ) {
                        GoogleSymbolIcon(
                            symbol = GoogleSymbols.Stop,
                            contentDescription = null,
                            tint = ClockWhite,
                            size = 28.dp,
                        )
                        Text(
                            text = s.alarmRingingStop,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 10.dp),
                        )
                    }

                    Surface(
                        onClick = onSnooze,
                        shape = CircleShape,
                        color = SurfaceBlackVariant,
                        border = BorderStroke(0.8.dp, OutlineSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .testTag("ringing_alarm_snooze_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = s.alarmRingingSnooze,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                color = ClockWhite,
                            )
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 440.dp)
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 18.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = SlowestCoral.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, SlowestCoral.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .size(84.dp)
                            .scale(pulseScale),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            GoogleSymbolIcon(
                                symbol = GoogleSymbols.Alarm,
                                contentDescription = s.alarmRingingTitle,
                                tint = SlowestCoral,
                                size = 38.dp,
                            )
                        }
                    }

                    if (alarm.isSnooze) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            shape = CircleShape,
                            color = SurfaceBlackVariant,
                            border = BorderStroke(0.8.dp, OutlineSubtle),
                        ) {
                            Text(
                                text = s.alarmRingingSnoozedBadge,
                                style = MaterialTheme.typography.labelLarge,
                                color = ClockWhite,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = timeText,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 68.sp,
                        color = ClockWhite,
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = alarm.label.ifBlank { s.alarmRingingTitle },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = ClockWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Button(
                        onClick = onStop,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SlowestCoral,
                            contentColor = ClockWhite,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(76.dp)
                            .testTag("ringing_alarm_stop_button"),
                    ) {
                        GoogleSymbolIcon(
                            symbol = GoogleSymbols.Stop,
                            contentDescription = null,
                            tint = ClockWhite,
                            size = 28.dp,
                        )
                        Text(
                            text = s.alarmRingingStop,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 10.dp),
                        )
                    }

                    Surface(
                        onClick = onSnooze,
                        shape = CircleShape,
                        color = SurfaceBlackVariant,
                        border = BorderStroke(0.8.dp, OutlineSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .testTag("ringing_alarm_snooze_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = s.alarmRingingSnooze,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                color = ClockWhite,
                            )
                        }
                    }
                }
            }
        }
    }
}
