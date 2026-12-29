package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.database.UserProfile
import com.example.data.database.WeightLog
import com.example.ui.Measurement
import com.example.ui.components.BmiChart
import com.example.ui.dateFormatter
import com.example.ui.theme.*
import java.util.*

// Header, chart and record count precede the current page's rows in the LazyColumn.
private const val FIRST_LOG_INDEX = 3

@Composable
fun HistoryScreen(
    profile: UserProfile,
    logs: List<WeightLog>,
    onSaveLog: (WeightLog) -> Unit,
    onDeleteLog: (WeightLog) -> Unit
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val targetWeight = profile.targetWeightKg
    val isMetric = profile.isMetricUnit
    val t = { key: String -> com.example.ui.components.Localization.get(key, profile.language) }

    val dateFormat = remember(profile.dateFormatPattern, profile.language) { profile.dateFormatter() }
    val itemsPerPage = profile.itemsPerPage.coerceAtLeast(1)
    var requestedPage by rememberSaveable { mutableIntStateOf(0) }
    val totalPages = (logs.size - 1).coerceAtLeast(0) / itemsPerPage + 1
    val currentPage = requestedPage.coerceIn(0, totalPages - 1)
    val startIndex = currentPage * itemsPerPage
    val paginatedLogs = logs.subList(startIndex, minOf(startIndex + itemsPerPage, logs.size))
    LaunchedEffect(currentPage, requestedPage) {
        if (requestedPage != currentPage) requestedPage = currentPage
    }

    fun goToPage(page: Int) {
        requestedPage = page
        listState.requestScrollToItem(FIRST_LOG_INDEX - 1)
    }

    var deleteLogId by rememberSaveable { mutableStateOf<Int?>(null) }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var highlightedLogId by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(highlightedLogId) {
        if (highlightedLogId != null) {
            kotlinx.coroutines.delay(3500)
            highlightedLogId = null
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 80.dp)
    ) {
        // Track Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = t("trending_and_stats"),
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Text(
                        text = t("history_track"),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (logs.isNotEmpty()) {
                    Button(
                        onClick = { exportAndShareReport(context, profile, logs) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = t("export_report"), 
                                fontSize = 12.sp, 
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // Bmi Chart Container
        item {
            BmiChart(
                logs = logs,
                targetWeight = targetWeight,
                isMetric = isMetric,
                language = profile.language,
                weekStartDay = profile.weekStartDay,
                onLogDoubleClicked = { targetLog ->
                    val index = logs.indexOfFirst { it.id == targetLog.id }
                    if (index >= 0) {
                        requestedPage = index / itemsPerPage
                        highlightedLogId = targetLog.id
                        listState.requestScrollToItem(FIRST_LOG_INDEX + index % itemsPerPage)
                    }
                }
            )
        }

        // Timeline separator
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    modifier = Modifier.weight(1f),
                    text = if (profile.language == "en-US") "${t("all_history")} (${logs.size})" else "${t("all_history")} (${logs.size} 筆)",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                
                Button(
                    onClick = { showAddDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(t("add_record"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Logs items
        if (logs.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = t("no_history"),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = t("no_history_desc"),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                            lineHeight = 18.sp,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        } else {
            items(paginatedLogs, key = { it.id }) { log ->
                val displayWeight = Measurement.WEIGHT.display(log.weightKg, isMetric)
                val weightUnit = if (isMetric) "kg" else "lb"

                val (bmiStatusLabel, bmiColor) = when {
                    log.bmi < 18.5 -> t("bmi_underweight") to CreamAccentBlue
                    log.bmi >= 18.5 && log.bmi < 24.0 -> t("bmi_normal") to CreamAccentGreen
                    log.bmi >= 24.0 && log.bmi < 27.0 -> t("bmi_overweight") to CreamAccentGold
                    else -> t("bmi_obese") to CreamAccentRed
                }

                val isHighlighted = log.id == highlightedLogId
                val borderStroke = if (isHighlighted) {
                    BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                } else {
                    null
                }
                val cardBgColor = if (isHighlighted) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBgColor),
                    border = borderStroke,
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val logDate = remember(log.timestamp, dateFormat) { dateFormat.format(Date(log.timestamp)) }
                            Text(
                                text = logDate,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            // Weight Display
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = String.format(Locale.getDefault(), "%.1f", displayWeight) + " $weightUnit",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                               )

                                Spacer(modifier = Modifier.width(12.dp))

                                // BMI status indicator
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(bmiColor.copy(alpha = 0.15f))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "BMI ${String.format(Locale.getDefault(), "%.1f", log.bmi)} ($bmiStatusLabel)",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = bmiColor
                                    )
                                }
                            }

                            if (log.note.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "📝 " + log.note,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                        }

                        // Trash Deletion Button
                        IconButton(onClick = { deleteLogId = log.id }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = t("delete_record_tooltip"),
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        if (logs.isNotEmpty() && totalPages > 1) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Previous Button
                    Button(
                        onClick = { goToPage(currentPage - 1) },
                        enabled = currentPage > 0,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                            contentColor = MaterialTheme.colorScheme.primary,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Text(
                            text = if (profile.language == "en-US") "Prev" else "上一頁",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Page Indicator String
                    val pageStr = if (profile.language == "en-US") {
                        "Page ${currentPage + 1} of $totalPages"
                    } else {
                        "第 ${currentPage + 1} / $totalPages 頁"
                    }
                    Text(
                        text = pageStr,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )

                    // Next Button
                    Button(
                        onClick = { goToPage(currentPage + 1) },
                        enabled = currentPage < totalPages - 1,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                            contentColor = MaterialTheme.colorScheme.primary,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Text(
                            text = if (profile.language == "en-US") "Next" else "下一頁",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    // Deletion confirmation dialog
    deleteLogId?.let { id -> logs.firstOrNull { it.id == id } }?.let { logToDelete ->
        val displayWeight = Measurement.WEIGHT.display(logToDelete.weightKg, isMetric)
        val weightUnitStr = if (isMetric) "kg" else "lb"

        AlertDialog(
            onDismissRequest = { deleteLogId = null },
            title = { Text(t("delete_confirm_title")) },
            text = {
                val formattedTime = dateFormat.format(Date(logToDelete.timestamp))
                val weightValStr = String.format(Locale.getDefault(), "%.1f", displayWeight)
                val detailDesc = if (profile.language == "en-US") {
                    String.format(t("delete_confirm_detail"), weightValStr, weightUnitStr, formattedTime)
                } else {
                    String.format(t("delete_confirm_detail"), formattedTime, weightValStr, weightUnitStr)
                }
                Text(detailDesc)
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteLog(logToDelete)
                        deleteLogId = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CreamAccentRed)
                ) {
                    Text(t("delete_confirm_btn"))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteLogId = null }) {
                    Text(t("cancel"), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }

    // Add Record dialog
    if (showAddDialog) {
        LogWeightDialog(
            profile = profile,
            logs = logs,
            allowDateSelection = true,
            onDismiss = { showAddDialog = false },
            onSave = { log ->
                onSaveLog(log)
                showAddDialog = false
            }
        )
    }
}

// Share Intent Report Exporter
fun exportAndShareReport(context: Context, profile: UserProfile, logs: List<WeightLog>) {
    val isMetric = profile.isMetricUnit
    val weightUnit = if (isMetric) "kg" else "lb"
    val heightUnit = if (isMetric) "cm" else (if (profile.language == "en-US") "in" else "吋")

    val displayHeight = Measurement.HEIGHT.display(profile.heightCm, isMetric)
    val displayTarget = Measurement.WEIGHT.display(profile.targetWeightKg, isMetric)

    val latestLog = logs.firstOrNull()
    val currentWeightDisplay = if (latestLog != null) {
        Measurement.WEIGHT.display(latestLog.weightKg, isMetric)
    } else 0.0

    val dateFormat = profile.dateFormatter()

    val isEn = profile.language == "en-US"
    val reportText = StringBuilder().apply {
        if (isEn) {
            append("✦ BMI Assistant Health Report ✦\n")
            append("Export Date: ${profile.dateFormatter(includeTime = false).format(Date())}\n")
            append("═══════════════════════════\n")
            append("[Key Health Metrics]\n")
            append("- Current Height: ${String.format(Locale.getDefault(), "%.1f", displayHeight)} $heightUnit\n")
            append("- Target Weight: ${String.format(Locale.getDefault(), "%.1f", displayTarget)} $weightUnit\n")
            if (latestLog != null) {
                append("- Latest Weight: ${String.format(Locale.getDefault(), "%.1f", currentWeightDisplay)} $weightUnit\n")
                append("- Latest BMI: ${String.format(Locale.getDefault(), "%.1f", latestLog.bmi)}\n")
            }
            append("═══════════════════════════\n")
            append("[Historical Track Logs]\n")
            logs.take(30).forEach { log ->
                val w = Measurement.WEIGHT.display(log.weightKg, isMetric)
                val dateStr = dateFormat.format(Date(log.timestamp))
                val noteStr = if (log.note.isNotEmpty()) " (Notes: ${log.note})" else ""
                append("- $dateStr -> ${String.format(Locale.getDefault(), "%.1f", w)} $weightUnit | BMI: ${String.format(Locale.getDefault(), "%.1f", log.bmi)}$noteStr\n")
            }
            if (logs.size > 30) {
                append("- (Only showing recent 30 records)\n")
            }
            append("═══════════════════════════\n")
            append("Health Tip: Regular weight tracking helps support dynamic metabolic awareness. Sleep well and eat clean-rich dietary fiber!\n")
            append("Report generated by BMI Assistant.")
        } else {
            append("✦ BMI 助理體重健康報告 ✦\n")
            append("產出日期: ${profile.dateFormatter(includeTime = false).format(Date())}\n")
            append("═══════════════════════════\n")
            append("【基本健康數據指標】\n")
            append("- 目前身高: ${String.format(Locale.getDefault(), "%.1f", displayHeight)} $heightUnit\n")
            append("- 目標體重: ${String.format(Locale.getDefault(), "%.1f", displayTarget)} $weightUnit\n")
            if (latestLog != null) {
                append("- 最新體重: ${String.format(Locale.getDefault(), "%.1f", currentWeightDisplay)} $weightUnit\n")
                append("- 最新 BMI: ${String.format(Locale.getDefault(), "%.1f", latestLog.bmi)}\n")
            }
            append("═══════════════════════════\n")
            append("【歷史量測軌跡】\n")
            logs.take(30).forEach { log ->
                val w = Measurement.WEIGHT.display(log.weightKg, isMetric)
                val dateStr = dateFormat.format(Date(log.timestamp))
                val noteStr = if (log.note.isNotEmpty()) " (備註: ${log.note})" else ""
                append("- $dateStr -> ${String.format(Locale.getDefault(), "%.1f", w)} $weightUnit | BMI: ${String.format(Locale.getDefault(), "%.1f", log.bmi)}$noteStr\n")
            }
            if (logs.size > 30) {
                append("- (系統僅列出最近 30 筆紀錄)\n")
            }
            append("═══════════════════════════\n")
            append("健康提醒：定時定分記錄體重有助於掌控新陳代謝狀態，配合睡眠與膳食纖維更棒唷！\n")
            append("報告由《BMI 助理》生成。")
        }
    }.toString()

    val shareSubject = if (isEn) "BMI Assistant Health Report" else "BMI 助理體重健康報告"
    val chooserTitle = if (isEn) "Share health report to..." else "分享您的體重報告到..."

    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, shareSubject)
        putExtra(Intent.EXTRA_TEXT, reportText)
    }

    context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
}
