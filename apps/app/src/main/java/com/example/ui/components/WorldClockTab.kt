package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.WorldCityCatalog
import com.example.data.WorldCityInfo
import com.example.data.WorldClockDisplayMode
import com.example.ui.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorldClockTab(
    nowMillis: Long,
    worldCityIds: List<String>,
    displayMode: WorldClockDisplayMode,
    use24HourFormat: Boolean,
    hideModeBar: Boolean,
    onSelectDisplayMode: (WorldClockDisplayMode) -> Unit,
    onAddCity: (String) -> Unit,
    onRemoveCity: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    val localTz = remember { TimeZone.getDefault() }
    var showAddSheet by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val isWideLandscape = maxWidth >= 500.dp && maxWidth > maxHeight

        Box(
            modifier = Modifier
                .widthIn(max = if (isWideLandscape) 980.dp else 680.dp)
                .fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (isWideLandscape) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text(
                            text = s.worldTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        if (!hideModeBar) {
                            SingleChoiceSegmentedButtonRow(
                                modifier = Modifier.weight(1f),
                            ) {
                                val modes = WorldClockDisplayMode.entries
                                modes.forEachIndexed { index, mode ->
                                    SegmentedButton(
                                        selected = displayMode == mode,
                                        onClick = { onSelectDisplayMode(mode) },
                                        shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                                        modifier = Modifier.testTag("world_mode_${mode.id}"),
                                    ) {
                                        Text(text = mode.label(s.isEnglish), maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = s.worldTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (!hideModeBar) {
                            Spacer(modifier = Modifier.height(12.dp))

                            SingleChoiceSegmentedButtonRow(
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                val modes = WorldClockDisplayMode.entries
                                modes.forEachIndexed { index, mode ->
                                    SegmentedButton(
                                        selected = displayMode == mode,
                                        onClick = { onSelectDisplayMode(mode) },
                                        shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                                        modifier = Modifier.testTag("world_mode_${mode.id}"),
                                    ) {
                                        Text(text = mode.label(s.isEnglish), maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (isWideLandscape) 10.dp else 14.dp))

                if (worldCityIds.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            GoogleSymbolIcon(
                                symbol = GoogleSymbols.Public,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                size = 52.dp,
                            )
                            Text(
                                text = s.worldEmptyTitle,
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = s.worldEmptySubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else if (isWideLandscape) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 88.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(worldCityIds, key = { it }) { zoneId ->
                            WorldCityCard(
                                zoneId = zoneId,
                                nowMillis = nowMillis,
                                localTz = localTz,
                                displayMode = displayMode,
                                use24HourFormat = use24HourFormat,
                                onRemoveCity = onRemoveCity,
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(worldCityIds, key = { it }) { zoneId ->
                            WorldCityCard(
                                zoneId = zoneId,
                                nowMillis = nowMillis,
                                localTz = localTz,
                                displayMode = displayMode,
                                use24HourFormat = use24HourFormat,
                                onRemoveCity = onRemoveCity,
                            )
                        }
                    }
                }
            }

            FloatingActionButton(
                onClick = { showAddSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
                    .testTag("add_world_city_fab"),
            ) {
                GoogleSymbolIcon(
                    symbol = GoogleSymbols.Add,
                    contentDescription = s.worldAddCityDesc,
                    size = 24.dp,
                )
            }
        }
    }

    if (showAddSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var searchQuery by remember { mutableStateOf("") }
        val filteredCities = remember(searchQuery, worldCityIds) {
            WorldCityCatalog.searchTimeZones(
                query = searchQuery,
                excludedZoneIds = worldCityIds.toSet(),
            )
        }

        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            sheetState = sheetState,
            sheetMaxWidth = 860.dp,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isLandscapeSheet = maxWidth >= 560.dp
                val listMaxHeight = if (constraints.hasBoundedHeight) {
                    (maxHeight * if (isLandscapeSheet) 0.65f else 0.55f).coerceIn(140.dp, 360.dp)
                } else {
                    if (isLandscapeSheet) 260.dp else 360.dp
                }

                if (isLandscapeSheet) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .imePadding()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.42f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = s.worldAddSheetTitle,
                                style = MaterialTheme.typography.titleLarge,
                            )
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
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
                                    .testTag("search_city_input"),
                            )
                        }

                        Box(modifier = Modifier.weight(0.58f)) {
                            if (filteredCities.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(180.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = s.worldNoResults,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.heightIn(min = 140.dp, max = listMaxHeight),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(filteredCities, key = { it.zoneId }) { city ->
                                        WorldCityPickerRow(
                                            city = city,
                                            nowMillis = nowMillis,
                                            use24HourFormat = use24HourFormat,
                                            onSelect = {
                                                onAddCity(city.zoneId)
                                                showAddSheet = false
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .align(Alignment.Center)
                            .imePadding()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = s.worldAddSheetTitle,
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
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
                                .testTag("search_city_input"),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        if (filteredCities.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = s.worldNoResults,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.heightIn(min = 140.dp, max = listMaxHeight),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(filteredCities, key = { it.zoneId }) { city ->
                                    WorldCityPickerRow(
                                        city = city,
                                        nowMillis = nowMillis,
                                        use24HourFormat = use24HourFormat,
                                        onSelect = {
                                            onAddCity(city.zoneId)
                                            showAddSheet = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorldCityCard(
    zoneId: String,
    nowMillis: Long,
    localTz: TimeZone,
    displayMode: WorldClockDisplayMode,
    use24HourFormat: Boolean,
    onRemoveCity: (String) -> Unit,
) {
    val s = LocalAppStrings.current
    val info = remember(zoneId) { WorldCityCatalog.findByZoneId(zoneId) }
    val tz = remember(zoneId) { WorldCityCatalog.getTimeZone(zoneId) }
    val minuteBucket = nowMillis / 60_000L
    val isDay = remember(zoneId, minuteBucket) {
        WorldCityCatalog.isDaytime(tz, nowMillis)
    }
    val timeText = WorldCityCatalog.formatTime(
        epochMillis = nowMillis,
        tz = tz,
        showSeconds = true,
        use24Hour = use24HourFormat,
    )
    val dateText = remember(zoneId, minuteBucket, s.isEnglish) {
        WorldCityCatalog.formatShortDate(nowMillis, tz, isEnglish = s.isEnglish)
    }
    val subtitleText = remember(zoneId, localTz.id, minuteBucket, displayMode, s.isEnglish) {
        val diffLabel = WorldCityCatalog.formatDiffFromLocal(tz, localTz, nowMillis, isEnglish = s.isEnglish)
        val utcOffset = WorldCityCatalog.formatUtcOffset(tz, nowMillis)
        val abbr = WorldCityCatalog.formatZoneAbbreviation(tz, nowMillis)
        val dstLabel = if (WorldCityCatalog.isDaylightSavingActive(tz, nowMillis)) " • DST" else ""
        when (displayMode) {
            WorldClockDisplayMode.DATE -> "${info.displayCountry(s.isEnglish)} • $abbr • $utcOffset$dstLabel"
            WorldClockDisplayMode.DATE_AND_DIFF -> "$diffLabel • $abbr • $utcOffset$dstLabel"
            WorldClockDisplayMode.TIME_ONLY -> "$abbr • $utcOffset$dstLabel"
        }
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("world_city_card_$zoneId"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        GoogleSymbolIcon(
                            symbol = if (isDay) GoogleSymbols.WbSunny else GoogleSymbols.Bedtime,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            size = 20.dp,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = info.displayName(s.isEnglish),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = timeText,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFeatureSettings = "tnum",
                        ),
                    )
                    if (displayMode != WorldClockDisplayMode.TIME_ONLY) {
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(
                    onClick = { onRemoveCity(zoneId) },
                    modifier = Modifier.testTag("remove_city_$zoneId"),
                ) {
                    GoogleSymbolIcon(
                        symbol = GoogleSymbols.Close,
                        contentDescription = s.worldDeleteDesc,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        size = 18.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun WorldCityPickerRow(
    city: WorldCityInfo,
    nowMillis: Long,
    use24HourFormat: Boolean,
    onSelect: () -> Unit,
) {
    val s = LocalAppStrings.current
    val tz = remember(city.zoneId) { WorldCityCatalog.getTimeZone(city.zoneId) }
    val cityTime = WorldCityCatalog.formatTime(
        epochMillis = nowMillis,
        tz = tz,
        showSeconds = false,
        use24Hour = use24HourFormat,
    )
    Surface(
        onClick = onSelect,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pick_city_${city.zoneId}"),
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
                    text = city.displayName(s.isEnglish),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${city.zoneId} • ${WorldCityCatalog.formatUtcOffset(tz, nowMillis)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = cityTime,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = WorldCityCatalog.formatShortDate(nowMillis, tz, isEnglish = s.isEnglish),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
