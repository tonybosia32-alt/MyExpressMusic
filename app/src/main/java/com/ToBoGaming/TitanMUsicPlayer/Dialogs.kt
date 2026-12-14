package com.ToBoGaming.TitanMUsicPlayer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ToBoGaming.TitanMUsicPlayer.NeonCyan
import com.ToBoGaming.TitanMUsicPlayer.NeonPink
import com.ToBoGaming.TitanMUsicPlayer.NeonGreen
import com.ToBoGaming.TitanMUsicPlayer.LcdDark

@Composable
fun LanguageDialog(viewModel: MusicViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val currentLang by viewModel.currentLanguage.collectAsState()
    val languages = remember {
        listOf(
            "English",
            "Mandarin (Chinese)",
            "French",
            "Germany",
            "Spanish",
            "Hindi",
            "Russian",
            "Arabic",
            "Italiano"
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.neonBorder(2.dp, RoundedCornerShape(28.dp)),
        containerColor = LcdDark,
        title = { Text(stringResource(R.string.select_language), color = NeonCyan) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                languages.forEach { name ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.setLanguage(name, context)
                                onDismiss()
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currentLang == name,
                            onClick = {
                                viewModel.setLanguage(name, context)
                                onDismiss()
                            },
                            colors = RadioButtonDefaults.colors(selectedColor = NeonPink, unselectedColor = NeonCyan)
                        )
                        Text(name, color = Color.White, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = NeonCyan) }
        }
    )
}

@Composable
fun PlaylistPickerDialog(
    playlists: List<String>,
    onPlaylistSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.neonBorder(2.dp, RoundedCornerShape(28.dp)),
        containerColor = LcdDark,
        title = { Text(stringResource(R.string.add_to_playlist), color = NeonCyan) },
        text = {
            LazyColumn {
                items(playlists) { name ->
                    Text(
                        text = name,
                        color = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPlaylistSelected(name) }
                            .padding(16.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = NeonPink)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EqualizerDialog(
    viewModel: MusicViewModel,
    bands: List<Int>,
    levels: List<Int>,
    presets: List<String>,
    currentSoundEffect: String,
    sleepTimer: Long?,
    onLevelChange: (Int, Int) -> Unit,
    onPresetSelect: (Int) -> Unit,
    onEffectSelect: (String) -> Unit,
    onSleepTimerChange: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.neonBorder(2.dp, RoundedCornerShape(28.dp)),
        containerColor = LcdDark,
        title = { 
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Tune, contentDescription = null, tint = NeonCyan)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.settings_eq_title), color = NeonCyan)
            }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.sleep_timer_title), style = MaterialTheme.typography.labelLarge, color = NeonGreen, modifier = Modifier.padding(bottom = 8.dp))
                val timerText = if (sleepTimer != null && sleepTimer > 0) {
                    val totalSec = sleepTimer / 1000
                    val min = totalSec / 60
                    val sec = totalSec % 60
                    "Active: %02d:%02d".format(min, sec)
                } else "Off"
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(timerText, color = Color.White, modifier = Modifier.weight(1f))
                    Row {
                        listOf(0, 15, 30, 60).forEach { mins ->
                            Text(
                                text = if(mins == 0) "OFF" else "${mins}m",
                                color = if ((sleepTimer ?: 0) / 60000 == mins.toLong()) NeonGreen else NeonCyan,
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .clickable { onSleepTimerChange(mins) },
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Text(stringResource(R.string.equalizer_presets_title), style = MaterialTheme.typography.labelLarge, color = NeonPink, modifier = Modifier.padding(bottom = 8.dp))
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    presets.forEachIndexed { index, name ->
                        Text(
                            text = name,
                            color = NeonPink,
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .neonBorder(1.dp, RoundedCornerShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .clickable { onPresetSelect(index) },
                            fontSize = 10.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(stringResource(R.string.special_effects_title), style = MaterialTheme.typography.labelLarge, color = NeonGreen, modifier = Modifier.padding(bottom = 8.dp))
                val effects = listOf("Electronic tube", "3D Rotate", "Tone low", "Surround sound", "Magic sound", "Live Treble", "Concert Hall", "Deep Bass", "Crystal Clear", "None")
                FlowRow(modifier = Modifier.fillMaxWidth()) {
                    effects.forEach { effect ->
                        val isSelected = currentSoundEffect == effect
                        Text(
                            text = effect,
                            color = if (isSelected) LcdDark else NeonGreen,
                            modifier = Modifier
                                .padding(4.dp)
                                .background(if (isSelected) NeonGreen else Color.Transparent, RoundedCornerShape(4.dp))
                                .neonBorder(1.dp, RoundedCornerShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .clickable { onEffectSelect(effect) },
                            fontSize = 10.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(stringResource(R.string.bass_boost_title), style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                val currentBass by viewModel.bassLevel.collectAsState()
                Slider(
                    value = currentBass.toFloat(),
                    onValueChange = { viewModel.updateBassBoost(it.toInt()) },
                    valueRange = 0f..1000f,
                    colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                )

                Text(stringResource(R.string.virtualizer_title), style = MaterialTheme.typography.labelLarge, color = NeonPink)
                val currentVirt by viewModel.virtualizerLevel.collectAsState()
                Slider(
                    value = currentVirt.toFloat(),
                    onValueChange = { viewModel.updateVirtualizer(it.toInt()) },
                    valueRange = 0f..1000f,
                    colors = SliderDefaults.colors(thumbColor = NeonPink, activeTrackColor = NeonPink)
                )

                Spacer(modifier = Modifier.height(16.dp))
                
                Text(stringResource(R.string.manual_bands_title), style = MaterialTheme.typography.labelLarge, color = NeonPink, modifier = Modifier.padding(bottom = 8.dp))
                if (bands.isEmpty()) {
                    Text(stringResource(R.string.eq_not_available), color = Color.Gray, fontSize = 12.sp)
                }
                bands.forEachIndexed { index, freq ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${freq}Hz", modifier = Modifier.width(60.dp), color = Color.White, fontSize = 10.sp)
                        Slider(
                            value = levels[index].toFloat(),
                            onValueChange = { onLevelChange(index, it.toInt()) },
                            valueRange = -1500f..1500f,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(thumbColor = NeonPink, activeTrackColor = NeonPink)
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                Text(stringResource(R.string.visualization_title), style = MaterialTheme.typography.labelLarge, color = NeonCyan, modifier = Modifier.padding(bottom = 8.dp))
                Text(stringResource(R.string.visualization_desc), color = Color.LightGray, fontSize = 12.sp)
            }
        },
        confirmButton = { 
            TextButton(onClick = onDismiss) { 
                Text(stringResource(R.string.done), color = NeonCyan, fontWeight = FontWeight.Bold)
            } 
        }
    )
}

@Composable
fun RingtoneCutterDialog(
    song: Song,
    onConfirm: (Long, Long) -> Unit,
    onDismiss: () -> Unit
) {
    var startRange by remember { mutableFloatStateOf(0f) }
    var endRange by remember { mutableFloatStateOf(30000f.coerceAtMost(song.duration.toFloat())) }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.neonBorder(2.dp, RoundedCornerShape(28.dp)),
        containerColor = LcdDark,
        title = { Text(stringResource(R.string.set_ringtone_range), color = NeonCyan) },
        text = {
            Column {
                Text(song.title, color = Color.White, maxLines = 1)
                Spacer(modifier = Modifier.height(16.dp))
                Text(stringResource(R.string.start_time, formatTime(startRange.toLong())), color = NeonGreen, fontSize = 12.sp)
                Slider(
                    value = startRange,
                    onValueChange = { startRange = it.coerceAtMost(endRange - 1000) },
                    valueRange = 0f..song.duration.toFloat(),
                    colors = SliderDefaults.colors(thumbColor = NeonGreen, activeTrackColor = NeonGreen)
                )
                Text(stringResource(R.string.end_time, formatTime(endRange.toLong())), color = NeonPink, fontSize = 12.sp)
                Slider(
                    value = endRange,
                    onValueChange = { endRange = it.coerceAtLeast(startRange + 1000) },
                    valueRange = 0f..song.duration.toFloat(),
                    colors = SliderDefaults.colors(thumbColor = NeonPink, activeTrackColor = NeonPink)
                )
                Text(stringResource(R.string.range_time, formatTime((endRange - startRange).toLong())), color = Color.Gray, fontSize = 10.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(startRange.toLong(), endRange.toLong()) }) {
                Text(stringResource(R.string.set_as_ringtone), color = NeonCyan)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = Color.Gray)
            }
        }
    )
}
