package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.database.UserProfile
import com.example.data.database.WeightLog
import com.example.ui.Measurement
import com.example.ui.components.Localization
import com.example.ui.dateFormatter
import com.example.ui.measurementOrNull
import com.example.ui.oneDecimal
import com.example.ui.rememberMeasurementInput
import java.util.Calendar
import java.util.Date

internal fun List<WeightLog>.firstOnDay(timestamp: Long): WeightLog? {
    val day = Calendar.getInstance().apply {
        timeInMillis = timestamp
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val start = day.timeInMillis
    day.add(Calendar.DAY_OF_MONTH, 1)
    val end = day.timeInMillis
    return firstOrNull { it.timestamp in start until end }
}

@Composable
internal fun LogWeightDialog(
    profile: UserProfile,
    logs: List<WeightLog>,
    allowDateSelection: Boolean,
    onDismiss: () -> Unit,
    onSave: (WeightLog) -> Unit
) {
    val isMetric = profile.isMetricUnit
    val weightUnit = if (isMetric) "kg" else "lb"
    val t = { key: String -> Localization.get(key, profile.language) }
    val baseKg = rememberSaveable { logs.firstOrNull()?.weightKg ?: profile.targetWeightKg }
    val weight = rememberMeasurementInput(Measurement.WEIGHT, isMetric, baseKg)
    var note by rememberSaveable { mutableStateOf("") }
    var timestamp by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    var showError by rememberSaveable { mutableStateOf(false) }
    var overwriteId by rememberSaveable { mutableStateOf<Int?>(null) }
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    val dateText = remember(timestamp, profile.dateFormatPattern, profile.language) {
        profile.dateFormatter(includeTime = !allowDateSelection).format(Date(timestamp))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val focus = LocalFocusManager.current
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth().padding(24.dp)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = t(if (allowDateSelection) "add_record" else "dialog_record_title"),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                if (!allowDateSelection) {
                    val height = Measurement.HEIGHT.display(profile.heightCm, isMetric).oneDecimal()
                    Text(
                        text = t("dialog_prefilled_desc").format(height, if (isMetric) "cm" else t("unit_inch")),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                    )
                }

                OutlinedTextField(
                    value = weight.text,
                    onValueChange = { weight.onChange(it); showError = false },
                    label = { Text("${t("dialog_weight_label")} ($weightUnit)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                    isError = showError,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (showError) {
                    Text(t("please_enter_weight"), color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (offset in listOf(-0.5, -0.1, 0.1, 0.5)) {
                        TextButton(
                            onClick = {
                                val current = weight.text.measurementOrNull() ?: Measurement.WEIGHT.display(baseKg, isMetric)
                                weight.onChange((current + offset).coerceAtLeast(0.1).oneDecimal())
                                showError = false
                            },
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = (if (offset > 0) "+" else "") + offset.oneDecimal(),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(t("weight_note_field")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (allowDateSelection) {
                    OutlinedCard(
                        onClick = { focus.clearFocus(); pickingDate = true },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.outlinedCardColors(containerColor = Color.Transparent)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.DateRange, null, Modifier.size(18.dp), MaterialTheme.colorScheme.primary)
                            Text(t("measurement_date").format(dateText), Modifier.weight(1f), fontSize = 13.sp)
                            Icon(Icons.Default.Edit, null, Modifier.size(16.dp), MaterialTheme.colorScheme.primary)
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DateRange, null, Modifier.size(20.dp), MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(t("dialog_date_label").format(dateText), fontSize = 11.sp)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text(t("cancel")) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val kg = weight.metricValue
                            if (kg == null) {
                                showError = true
                                return@Button
                            }
                            // Quick logs can be taken more than once a day. Backfills check for an existing log.
                            val existing = if (allowDateSelection) logs.firstOnDay(timestamp) else null
                            if (existing != null) {
                                overwriteId = existing.id
                            } else {
                                onSave(WeightLog(weightKg = kg, heightCm = profile.heightCm, timestamp = timestamp, note = note))
                            }
                        },
                        shape = RoundedCornerShape(14.dp)
                    ) { Text(t("dialog_save_btn")) }
                }
            }
        }
    }

    if (pickingDate) {
        val context = LocalContext.current
        DisposableEffect(context) {
            val date = Calendar.getInstance().apply { timeInMillis = timestamp }
            val picker = DatePickerDialog(
                context,
                { _, year, month, day ->
                    date.set(year, month, day)
                    timestamp = date.timeInMillis
                },
                date.get(Calendar.YEAR), date.get(Calendar.MONTH), date.get(Calendar.DAY_OF_MONTH)
            )
            picker.datePicker.maxDate = System.currentTimeMillis()
            picker.setOnDismissListener { pickingDate = false }
            picker.show()
            onDispose { picker.dismiss() }
        }
    }

    if (overwriteId != null) {
        val existing = logs.firstOrNull { it.id == overwriteId }
        AlertDialog(
            onDismissRequest = { overwriteId = null },
            title = { Text(t("duplicate_record_title")) },
            text = { Text(t("duplicate_record_desc")) },
            confirmButton = {
                Button(onClick = {
                    if (existing != null && weight.metricValue != null) {
                        // Keep the original ID, time and height, including for older measurements.
                        onSave(existing.copy(weightKg = weight.metricValue, note = note))
                    }
                    overwriteId = null
                }) { Text(t("overwrite_btn")) }
            },
            dismissButton = { TextButton(onClick = { overwriteId = null }) { Text(t("cancel")) } },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}
