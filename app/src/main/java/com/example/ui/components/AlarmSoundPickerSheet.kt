package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.alarm.AlarmSoundOption
import com.example.alarm.AlertSoundPlayer
import com.example.ui.LocalAppStrings
import com.example.ui.theme.OutlineSubtle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmSoundPickerSheet(
    currentSoundEnabled: Boolean,
    currentSoundUri: String,
    currentSoundName: String,
    allowSilentOption: Boolean,
    previewingSoundUri: String?,
    onTogglePreviewUri: (String) -> Unit,
    onStopPreview: () -> Unit,
    onSelectSound: (soundEnabled: Boolean, uri: String, title: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val s = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val soundOptions = remember(context, s.alarmDefaultSound) {
        AlertSoundPlayer.loadSystemAlarmSounds(context, s.alarmDefaultSound)
    }

    val systemPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            val pickedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            onStopPreview()
            if (pickedUri == null) {
                if (allowSilentOption) {
                    onSelectSound(false, "", s.alarmSilent)
                } else {
                    onSelectSound(true, "", s.alarmDefaultSound)
                }
            } else {
                val uriStr = pickedUri.toString()
                val title = AlertSoundPlayer.resolveSoundTitle(context, uriStr, s.alarmDefaultSound)
                onSelectSound(true, uriStr, title)
            }
            onDismiss()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onStopPreview()
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            onStopPreview()
            onDismiss()
        },
        sheetState = sheetState,
        sheetMaxWidth = 860.dp,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        val launchSystemPicker = {
            onStopPreview()
            val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, allowSilentOption)
                putExtra(
                    RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
                    currentSoundUri.takeIf { it.isNotBlank() }?.let { Uri.parse(it) },
                )
            }
            systemPickerLauncher.launch(intent)
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isLandscapeSheet = maxWidth >= 560.dp
            val listMaxHeight = if (constraints.hasBoundedHeight) {
                (maxHeight * if (isLandscapeSheet) 0.68f else 0.58f).coerceIn(140.dp, 360.dp)
            } else {
                if (isLandscapeSheet) 260.dp else 360.dp
            }

            if (isLandscapeSheet) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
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
                            text = s.alarmSoundSelectTitle,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        OutlinedButton(
                            onClick = launchSystemPicker,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("alarm_system_sound_picker_button"),
                        ) {
                            GoogleSymbolIcon(
                                symbol = GoogleSymbols.MusicNote,
                                contentDescription = null,
                                size = 18.dp,
                            )
                            Text(
                                text = s.alarmSoundSystemPicker,
                                modifier = Modifier.padding(start = 8.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    AlarmSoundOptionsList(
                        soundOptions = soundOptions,
                        currentSoundEnabled = currentSoundEnabled,
                        currentSoundUri = currentSoundUri,
                        currentSoundName = currentSoundName,
                        allowSilentOption = allowSilentOption,
                        previewingSoundUri = previewingSoundUri,
                        onTogglePreviewUri = onTogglePreviewUri,
                        onStopPreview = onStopPreview,
                        onSelectSound = onSelectSound,
                        onDismiss = onDismiss,
                        modifier = Modifier
                            .weight(0.58f)
                            .heightIn(min = 140.dp, max = listMaxHeight),
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 24.dp),
                ) {
                    Text(
                        text = s.alarmSoundSelectTitle,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )

                    OutlinedButton(
                        onClick = launchSystemPicker,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("alarm_system_sound_picker_button"),
                    ) {
                        GoogleSymbolIcon(
                            symbol = GoogleSymbols.MusicNote,
                            contentDescription = null,
                            size = 18.dp,
                        )
                        Text(
                            text = s.alarmSoundSystemPicker,
                            modifier = Modifier.padding(start = 8.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    AlarmSoundOptionsList(
                        soundOptions = soundOptions,
                        currentSoundEnabled = currentSoundEnabled,
                        currentSoundUri = currentSoundUri,
                        currentSoundName = currentSoundName,
                        allowSilentOption = allowSilentOption,
                        previewingSoundUri = previewingSoundUri,
                        onTogglePreviewUri = onTogglePreviewUri,
                        onStopPreview = onStopPreview,
                        onSelectSound = onSelectSound,
                        onDismiss = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = listMaxHeight),
                    )
                }
            }
        }
    }
}

@Composable
private fun AlarmSoundOptionsList(
    soundOptions: List<AlarmSoundOption>,
    currentSoundEnabled: Boolean,
    currentSoundUri: String,
    currentSoundName: String,
    allowSilentOption: Boolean,
    previewingSoundUri: String?,
    onTogglePreviewUri: (String) -> Unit,
    onStopPreview: () -> Unit,
    onSelectSound: (soundEnabled: Boolean, uri: String, title: String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    LazyColumn(modifier = modifier) {
        if (allowSilentOption) {
            item(key = "silent_option") {
                val selected = !currentSoundEnabled
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onStopPreview()
                            onSelectSound(false, "", s.alarmSilent)
                            onDismiss()
                        }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = {
                            onStopPreview()
                            onSelectSound(false, "", s.alarmSilent)
                            onDismiss()
                        },
                    )
                    GoogleSymbolIcon(
                        symbol = GoogleSymbols.VolumeOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        size = 20.dp,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                    Text(
                        text = s.alarmSilent,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                }
                HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.45f))
            }
        }

        // If user picked a custom URI not in the standard alarm list, show it at top
        if (currentSoundEnabled && currentSoundUri.isNotBlank() && soundOptions.none { it.uriString == currentSoundUri }) {
            item(key = "custom_current_uri") {
                val isPreviewing = previewingSoundUri == currentSoundUri
                SoundOptionRow(
                    title = currentSoundName.ifBlank { s.alarmDefaultSound },
                    selected = true,
                    isPreviewing = isPreviewing,
                    onSelect = { onDismiss() },
                    onTogglePreview = { onTogglePreviewUri(currentSoundUri) },
                    stopDesc = s.alarmStopDesc,
                    previewDesc = s.alarmPreviewDesc,
                )
                HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.45f))
            }
        }

        items(soundOptions, key = { it.uriString.ifBlank { "default_alarm" } }) { option ->
            val selected = currentSoundEnabled && currentSoundUri == option.uriString
            val isPreviewing = previewingSoundUri == option.uriString
            SoundOptionRow(
                title = option.title,
                selected = selected,
                isPreviewing = isPreviewing,
                onSelect = {
                    onSelectSound(
                        true,
                        option.uriString,
                        if (option.isDefault) "" else option.title,
                    )
                    onTogglePreviewUri(option.uriString)
                },
                onTogglePreview = { onTogglePreviewUri(option.uriString) },
                stopDesc = s.alarmStopDesc,
                previewDesc = s.alarmPreviewDesc,
            )
            HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.35f))
        }
    }
}

@Composable
private fun SoundOptionRow(
    title: String,
    selected: Boolean,
    isPreviewing: Boolean,
    onSelect: () -> Unit,
    onTogglePreview: () -> Unit,
    stopDesc: String,
    previewDesc: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(
                selected = selected,
                onClick = onSelect,
            )
            GoogleSymbolIcon(
                symbol = GoogleSymbols.MusicNote,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                size = 20.dp,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(
            onClick = onTogglePreview,
            modifier = Modifier.size(48.dp),
        ) {
            GoogleSymbolIcon(
                symbol = if (isPreviewing) GoogleSymbols.Stop else GoogleSymbols.VolumeUp,
                contentDescription = if (isPreviewing) stopDesc else previewDesc,
                tint = if (isPreviewing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                size = 22.dp,
            )
        }
    }
}
