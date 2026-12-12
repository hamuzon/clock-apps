package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.WorldCityCatalog
import com.example.ui.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClockTimeZonePickerSheet(
    currentZoneId: String,
    use24HourFormat: Boolean,
    nowMs: Long,
    onSelectZoneId: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val filteredZones = remember(query) {
        WorldCityCatalog.searchTimeZones(query = query)
    }
    val deviceTz = remember { TimeZone.getDefault() }
    val deviceCityInfo = remember(deviceTz.id) {
        WorldCityCatalog.findByZoneId(deviceTz.id)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = s.settingsTimezoneSheetTitle,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(s.worldSearchPlaceholder) },
                leadingIcon = {
                    GoogleSymbolIcon(
                        symbol = GoogleSymbols.Search,
                        contentDescription = null,
                        size = 20.dp,
                    )
                },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("clock_timezone_search_input"),
            )
            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                onClick = {
                    onSelectZoneId("")
                    onDismiss()
                },
                shape = MaterialTheme.shapes.medium,
                color = if (currentZoneId.isBlank()) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("clock_timezone_auto"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                    ) {
                        Text(
                            text = s.settingsTimezoneAutoOption,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "${deviceCityInfo.displayName(s.isEnglish)} (${deviceTz.id}) • ${WorldCityCatalog.formatUtcOffset(deviceTz, nowMs)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = WorldCityCatalog.formatTime(
                                epochMillis = nowMs,
                                tz = deviceTz,
                                showSeconds = false,
                                use24Hour = use24HourFormat,
                            ),
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = WorldCityCatalog.formatShortDate(nowMs, deviceTz, isEnglish = s.isEnglish),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.height(320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filteredZones, key = { it.zoneId }) { zone ->
                    val tz = TimeZone.getTimeZone(zone.zoneId)
                    val selected = currentZoneId == zone.zoneId
                    Surface(
                        onClick = {
                            onSelectZoneId(zone.zoneId)
                            onDismiss()
                        },
                        shape = MaterialTheme.shapes.medium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clock_pick_tz_${zone.zoneId}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp),
                            ) {
                                Text(
                                    text = zone.displayName(s.isEnglish),
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${zone.zoneId} • ${WorldCityCatalog.formatUtcOffset(tz, nowMs)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = WorldCityCatalog.formatTime(
                                        epochMillis = nowMs,
                                        tz = tz,
                                        showSeconds = false,
                                        use24Hour = use24HourFormat,
                                    ),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = WorldCityCatalog.formatShortDate(nowMs, tz, isEnglish = s.isEnglish),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
