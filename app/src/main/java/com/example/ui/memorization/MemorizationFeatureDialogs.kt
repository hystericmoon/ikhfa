package com.example.ui.memorization

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SurahInfo
import com.example.ui.localization.LocalLocalizedResources
import com.example.ui.localization.lString
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomChoice
import com.example.ui.room.RoomSheet
import com.example.ui.room.RoomTextField
import com.example.ui.room.RoomType
import com.example.ui.room.roomColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePacePlanDialog(
    surahMap: Map<Int, SurahInfo>,
    onCreateJuzPlan: (juz: Int, days: Int, title: String) -> Unit,
    onCreateSurahPlan: (surah: Int, days: Int, title: String) -> Unit,
    onDismiss: () -> Unit
) {
    val localizedResources = LocalLocalizedResources.current
    var isJuzMode by rememberSaveable { mutableStateOf(true) }
    var numberInput by rememberSaveable { mutableStateOf("30") }
    var daysInput by rememberSaveable { mutableStateOf("60") }
    var titleInput by rememberSaveable { mutableStateOf("") }

    RoomSheet(
        onDismiss = onDismiss,
        title = lString(R.string.pace_planner_new_title),
        action = {
            RoomButton(
                text = lString(R.string.action_done),
                onClick = {
                    val days = (daysInput.toIntOrNull() ?: 30).coerceIn(1, 365)
                    if (isJuzMode) {
                        val juz = (numberInput.toIntOrNull() ?: 30).coerceIn(1, 30)
                        onCreateJuzPlan(juz, days, titleInput.trim())
                    } else {
                        val sNum = (numberInput.toIntOrNull() ?: 67).coerceIn(1, 114)
                        val fallbackTitle = surahMap[sNum]?.transliteration
                            ?: localizedResources.getString(R.string.surah_fallback_name, sNum)
                        onCreateSurahPlan(sNum, days, titleInput.trim().ifBlank { fallbackTitle })
                    }
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_plan_confirm_btn")
            )
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            RoomChoice(
                options = listOf(
                    lString(R.string.pace_planner_type_juz),
                    lString(R.string.pace_planner_type_surah)
                ),
                selected = if (isJuzMode) 0 else 1,
                onSelect = { idx ->
                    isJuzMode = idx == 0
                    numberInput = if (isJuzMode) "30" else "67"
                },
                testTags = listOf("plan_type_juz", "plan_type_surah")
            )

            RoomTextField(
                value = numberInput,
                onValueChange = { numberInput = it.filter(Char::isDigit).take(3) },
                label = if (isJuzMode) {
                    lString(R.string.pace_planner_juz_hint)
                } else {
                    lString(R.string.pace_planner_surah_hint)
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            RoomTextField(
                value = daysInput,
                onValueChange = { daysInput = it.filter(Char::isDigit).take(3) },
                label = lString(R.string.pace_planner_days_hint),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            RoomTextField(
                value = titleInput,
                onValueChange = { titleInput = it.take(40) },
                label = lString(R.string.pace_planner_label_hint),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateSalahPresetDialog(
    surahMap: Map<Int, SurahInfo>,
    onSave: (title: String, r1S: Int, r1Start: Int, r1End: Int, r2S: Int, r2Start: Int, r2End: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var title by rememberSaveable { mutableStateOf("Fajr") }
    var r1Surah by rememberSaveable { mutableStateOf("87") }
    var r1Start by rememberSaveable { mutableStateOf("1") }
    var r1End by rememberSaveable { mutableStateOf("19") }
    var r2Surah by rememberSaveable { mutableStateOf("88") }
    var r2Start by rememberSaveable { mutableStateOf("1") }
    var r2End by rememberSaveable { mutableStateOf("26") }
    val colors = roomColors()

    RoomSheet(
        onDismiss = onDismiss,
        title = lString(R.string.salah_preset_new_title),
        action = {
            RoomButton(
                text = lString(R.string.action_done),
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
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_salah_confirm_btn")
            )
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            RoomTextField(
                value = title,
                onValueChange = { title = it.take(36) },
                label = lString(R.string.salah_preset_name_hint),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = lString(R.string.salah_rakah_1_short),
                style = RoomType.Button.copy(fontWeight = FontWeight.SemiBold),
                color = colors.ink
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RoomTextField(
                    value = r1Surah,
                    onValueChange = { r1Surah = it.filter(Char::isDigit).take(3) },
                    label = lString(R.string.pace_planner_type_surah),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                RoomTextField(
                    value = r1Start,
                    onValueChange = { r1Start = it.filter(Char::isDigit).take(3) },
                    label = lString(R.string.audio_from_ayah),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                RoomTextField(
                    value = r1End,
                    onValueChange = { r1End = it.filter(Char::isDigit).take(3) },
                    label = lString(R.string.audio_to_ayah),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = lString(R.string.salah_rakah_2_short),
                style = RoomType.Button.copy(fontWeight = FontWeight.SemiBold),
                color = colors.ink
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RoomTextField(
                    value = r2Surah,
                    onValueChange = { r2Surah = it.filter(Char::isDigit).take(3) },
                    label = lString(R.string.pace_planner_type_surah),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                RoomTextField(
                    value = r2Start,
                    onValueChange = { r2Start = it.filter(Char::isDigit).take(3) },
                    label = lString(R.string.audio_from_ayah),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                RoomTextField(
                    value = r2End,
                    onValueChange = { r2End = it.filter(Char::isDigit).take(3) },
                    label = lString(R.string.audio_to_ayah),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
