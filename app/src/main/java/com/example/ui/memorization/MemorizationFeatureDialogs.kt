package com.example.ui.memorization

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SurahInfo
import com.example.ui.components.ikhfaFilterChipColors
import com.example.ui.localization.lString

@Composable
fun CreatePacePlanDialog(
    surahMap: Map<Int, SurahInfo>,
    onCreateJuzPlan: (juz: Int, days: Int, title: String) -> Unit,
    onCreateSurahPlan: (surah: Int, days: Int, title: String) -> Unit,
    onDismiss: () -> Unit
) {
    var isJuzMode by rememberSaveable { mutableStateOf(true) }
    var numberInput by rememberSaveable { mutableStateOf("30") }
    var daysInput by rememberSaveable { mutableStateOf("60") }
    var titleInput by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(lString(R.string.pace_planner_new_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isJuzMode,
                        onClick = {
                            isJuzMode = true
                            numberInput = "30"
                        },
                        label = { Text(lString(R.string.pace_planner_type_juz)) },
                        colors = ikhfaFilterChipColors(),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                    FilterChip(
                        selected = !isJuzMode,
                        onClick = {
                            isJuzMode = false
                            numberInput = "67"
                        },
                        label = { Text(lString(R.string.pace_planner_type_surah)) },
                        colors = ikhfaFilterChipColors(),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }

                OutlinedTextField(
                    value = numberInput,
                    onValueChange = { numberInput = it.filter(Char::isDigit).take(3) },
                    label = {
                        Text(
                            if (isJuzMode) lString(R.string.pace_planner_juz_hint)
                            else lString(R.string.pace_planner_surah_hint)
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = daysInput,
                    onValueChange = { daysInput = it.filter(Char::isDigit).take(3) },
                    label = { Text(lString(R.string.pace_planner_days_hint)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it.take(40) },
                    label = { Text(lString(R.string.pace_planner_label_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val days = (daysInput.toIntOrNull() ?: 30).coerceIn(1, 365)
                    if (isJuzMode) {
                        val juz = (numberInput.toIntOrNull() ?: 30).coerceIn(1, 30)
                        onCreateJuzPlan(juz, days, titleInput.trim())
                    } else {
                        val sNum = (numberInput.toIntOrNull() ?: 67).coerceIn(1, 114)
                        val fallbackTitle = surahMap[sNum]?.transliteration ?: "Surah $sNum"
                        onCreateSurahPlan(sNum, days, titleInput.trim().ifBlank { fallbackTitle })
                    }
                    onDismiss()
                },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(lString(R.string.action_done))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                Text(lString(R.string.action_close))
            }
        }
    )
}

@Composable
fun CreateSalahPresetDialog(
    surahMap: Map<Int, SurahInfo>,
    onSave: (title: String, r1S: Int, r1Start: Int, r1End: Int, r2S: Int, r2Start: Int, r2End: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var title by rememberSaveable { mutableStateOf("Fajr") }
    var r1Surah by rememberSaveable { mutableStateOf("87") } // Al-A'la
    var r1Start by rememberSaveable { mutableStateOf("1") }
    var r1End by rememberSaveable { mutableStateOf("19") }
    var r2Surah by rememberSaveable { mutableStateOf("88") } // Al-Ghashiyah
    var r2Start by rememberSaveable { mutableStateOf("1") }
    var r2End by rememberSaveable { mutableStateOf("26") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(lString(R.string.salah_preset_new_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(36) },
                    label = { Text(lString(R.string.salah_preset_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = lString(R.string.salah_rakah_label, 1),
                    style = MaterialTheme.typography.labelLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = r1Surah,
                        onValueChange = { r1Surah = it.filter(Char::isDigit).take(3) },
                        label = { Text(lString(R.string.pace_planner_type_surah)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = r1Start,
                        onValueChange = { r1Start = it.filter(Char::isDigit).take(3) },
                        label = { Text(lString(R.string.audio_from_ayah)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = r1End,
                        onValueChange = { r1End = it.filter(Char::isDigit).take(3) },
                        label = { Text(lString(R.string.audio_to_ayah)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = lString(R.string.salah_rakah_label, 2),
                    style = MaterialTheme.typography.labelLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = r2Surah,
                        onValueChange = { r2Surah = it.filter(Char::isDigit).take(3) },
                        label = { Text(lString(R.string.pace_planner_type_surah)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = r2Start,
                        onValueChange = { r2Start = it.filter(Char::isDigit).take(3) },
                        label = { Text(lString(R.string.audio_from_ayah)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = r2End,
                        onValueChange = { r2End = it.filter(Char::isDigit).take(3) },
                        label = { Text(lString(R.string.audio_to_ayah)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val s1 = (r1Surah.toIntOrNull() ?: 87).coerceIn(1, 114)
                    val max1 = surahMap[s1]?.ayahCount ?: 7
                    val a1s = (r1Start.toIntOrNull() ?: 1).coerceIn(1, max1)
                    val a1e = (r1End.toIntOrNull() ?: max1).coerceIn(a1s, max1)

                    val s2 = (r2Surah.toIntOrNull() ?: 88).coerceIn(1, 114)
                    val max2 = surahMap[s2]?.ayahCount ?: 7
                    val a2s = (r2Start.toIntOrNull() ?: 1).coerceIn(1, max2)
                    val a2e = (r2End.toIntOrNull() ?: max2).coerceIn(a2s, max2)

                    onSave(title.trim(), s1, a1s, a1e, s2, a2s, a2e)
                    onDismiss()
                },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(lString(R.string.action_done))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                Text(lString(R.string.action_close))
            }
        }
    )
}
