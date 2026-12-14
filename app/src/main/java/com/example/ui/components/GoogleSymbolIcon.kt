package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MaterialSymbolsFontFamily

/**
 * Verified Google Material Symbols Rounded PUA codepoints from res/font/material_symbols_rounded.ttf.
 * Using direct PUA characters avoids OpenType 'liga' vs 'rlig' lookup issues on Android.
 */
object GoogleSymbols {
    const val Schedule = "\uefd6"
    const val Public = "\ue80b"
    const val HourglassBottom = "\uea5c"
    const val HourglassEmpty = "\ue88b"
    const val Timer = "\ue425"
    const val Alarm = "\ue855"
    const val Settings = "\ue8b8"

    const val PlayArrow = "\ue037"
    const val Pause = "\ue034"
    const val Stop = "\ue047"
    const val RestartAlt = "\uf053"
    const val Flag = "\uf0c6"
    const val Backspace = "\ue14a"

    const val Add = "\ue145"
    const val Close = "\ue5cd"
    const val Delete = "\ue92e"
    const val Search = "\uef7a"
    const val WbSunny = "\ue430"
    const val Bedtime = "\uf159"

    const val VolumeUp = "\ue050"
    const val Notifications = "\ue7f5"
    const val NotificationsActive = "\ue7f7"
    const val MobileVibrate = "\uf2cb"

    const val Language = "\uea07"
    const val VisibilityOff = "\ue8f5"
    const val BrightnessHigh = "\ue1ac"
    const val DisplaySettings = "\ueb97"
    const val CalendarToday = "\ue935"
    const val Sync = "\ue627"
    const val CheckCircle = "\uf0be"
    const val Info = "\ue88e"
    const val SettingsBackupRestore = "\ue8ba"

    const val ExpandMore = "\ue5cf"
    const val ExpandLess = "\ue5ce"
    const val MusicNote = "\ue405"
    const val Label = "\ue892"
    const val Edit = "\ue3c9"
    const val VolumeOff = "\ue04f"
    const val Check = "\ue5ca"
    const val ArrowBack = "\ue5c4"
    const val Keyboard = "\ue312"
}

@Composable
fun GoogleSymbolIcon(
    symbol: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = LocalContentColor.current,
) {
    val density = LocalDensity.current
    val iconSp = with(density) { size.toSp() }
    val semanticsModifier = if (contentDescription != null) {
        Modifier.semantics {
            this.contentDescription = contentDescription
            this.role = Role.Image
        }
    } else {
        Modifier.clearAndSetSemantics {}
    }

    Box(
        modifier = modifier
            .size(size)
            .then(semanticsModifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            color = tint,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            style = TextStyle(
                fontFamily = MaterialSymbolsFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = iconSp,
                lineHeight = iconSp,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
    }
}
