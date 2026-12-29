package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.database.UserProfile
import com.example.data.database.WeightLog
import com.example.ui.Measurement
import com.example.ui.dateFormatter
import com.example.ui.goalProgress
import com.example.ui.oneDecimal
import com.example.ui.theme.*
import com.example.ui.viewmodel.AiSuggestionState
import java.util.*

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun DashboardScreen(
    profile: UserProfile,
    logs: List<WeightLog>,
    onSaveLog: (WeightLog) -> Unit
) {
    val latestLog = logs.firstOrNull()
    val t = { key: String -> com.example.ui.components.Localization.get(key, profile.language) }

    var showLogDialog by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 80.dp)
    ) {
        // Welcome Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = t("welcome_back"),
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Text(
                        text = t("today_health_status"),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                // Quick Add button
                Button(
                    onClick = { showLogDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.height(38.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = t("add_record"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Circular Gauge Card
        item {
            BmiGaugeCard(latestLog = latestLog, profile = profile)
        }

        // Weight Goal Tracker Progress Bar
        item {
            GoalTrackerCard(latestLog, logs.lastOrNull()?.weightKg, profile)
        }
    }

    // Modal dialogue for custom log inputs (with smart pre-filling!)
    if (showLogDialog) {
        LogWeightDialog(
            profile = profile,
            logs = logs,
            allowDateSelection = false,
            onDismiss = { showLogDialog = false },
            onSave = { log ->
                onSaveLog(log)
                showLogDialog = false
            }
        )
    }
}

@Composable
fun BmiGaugeCard(latestLog: WeightLog?, profile: UserProfile) {
    val isMetric = profile.isMetricUnit
    val weightUnit = if (isMetric) "kg" else "lb"
    val t = { key: String -> com.example.ui.components.Localization.get(key, profile.language) }
    val heightUnit = if (isMetric) "cm" else t("unit_inch")

    val currentWeightDisplay = if (latestLog != null) {
        Measurement.WEIGHT.display(latestLog.weightKg, isMetric)
    } else 0.0

    val currentBmi = latestLog?.bmi ?: 0.0

    // Determine status text & colors based on Taiwan Health promotion guidelines
    val (statusLabel, statusColor) = when {
        currentBmi == 0.0 -> t("unrecorded") to MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
        currentBmi < 18.5 -> t("bmi_underweight") to CreamAccentBlue
        currentBmi >= 18.5 && currentBmi < 24.0 -> t("bmi_normal") to CreamAccentGreen
        currentBmi >= 24.0 && currentBmi < 27.0 -> t("bmi_overweight") to CreamAccentGold
        else -> t("bmi_obese") to CreamAccentRed
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = t("body_status_gauge"),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Large Circular Gauge mockup in Compose
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(160.dp)
                    .border(
                        width = 8.dp,
                        color = statusColor.copy(alpha = 0.15f),
                        shape = CircleShape
                    )
                    .padding(8.dp)
                    .border(
                        width = 4.dp,
                        color = statusColor,
                        shape = CircleShape
                    )
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (latestLog == null) {
                        Text(
                            text = t("unrecorded"),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Text(
                            text = String.format(Locale.getDefault(), "%.1f", currentWeightDisplay),
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = weightUnit,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "BMI ${String.format(Locale.getDefault(), "%.1f", currentBmi)}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = statusColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Status chip badge
            Box(
                modifier = Modifier
                    .background(statusColor.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(
                    text = statusLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = statusColor
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Detail Row: Height info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                val heightDisplay = Measurement.HEIGHT.display(profile.heightCm, isMetric)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = t("current_height"),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                    Text(
                        text = "${String.format(Locale.getDefault(), "%.1f", heightDisplay)} $heightUnit",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = t("update_time"),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                    val formattedDate = remember(latestLog?.timestamp, profile.dateFormatPattern, profile.language) {
                        latestLog?.let { profile.dateFormatter(short = true).format(Date(it.timestamp)) } ?: "--/--"
                    }
                    Text(
                        text = formattedDate,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun GoalTrackerCard(latestLog: WeightLog?, startKg: Double?, profile: UserProfile) {
    val isMetric = profile.isMetricUnit
    val weightUnit = if (isMetric) "kg" else "lb"
    val t = { key: String -> com.example.ui.components.Localization.get(key, profile.language) }

    val currentWeight = latestLog?.weightKg ?: 0.0
    val targetWeight = profile.targetWeightKg

    val displayWeight = Measurement.WEIGHT.display(currentWeight, isMetric)
    val displayTarget = Measurement.WEIGHT.display(targetWeight, isMetric)

    val difference = kotlin.math.round((displayWeight - displayTarget) * 10) / 10

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = CreamAccentGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = t("health_goal_progress"),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = "${t("target_weight_label")}: ${String.format(Locale.getDefault(), "%.1f", displayTarget)} $weightUnit",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (latestLog == null) {
                Text(
                    text = if (profile.language == "en-US") "Set your weight target and log to begin your amazing journey!" else "設定目標並開始記錄，分析今日體重與奮鬥方向！",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            } else {
                val distance = kotlin.math.abs(difference).oneDecimal()
                val motivationText = when {
                    difference > 0 -> t("difference_above_target").format(distance, weightUnit)
                    difference < 0 -> t("difference_below_target").format(distance, weightUnit)
                    else -> t("difference_equal_target")
                }
                Text(
                    text = motivationText,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                )

                Spacer(modifier = Modifier.height(12.dp))
                val progress = goalProgress(startKg ?: currentWeight, currentWeight, targetWeight)
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                    color = CreamAccentGold,
                    trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@Composable
fun FastLogShortcutBar(
    latestLog: WeightLog?,
    profile: UserProfile,
    onLogInstant: (Double) -> Unit,
    onManualLogClicked: () -> Unit
) {
    val isMetric = profile.isMetricUnit
    val weightUnit = if (isMetric) "kg" else "lb"
    val t = { key: String -> com.example.ui.components.Localization.get(key, profile.language) }

    // Automated default value logic: grab previous weight, or default to 65.0 or raw target weight
    val baseWeightInKg = latestLog?.weightKg ?: profile.targetWeightKg

    val displayBaseWeight = Measurement.WEIGHT.display(baseWeightInKg, isMetric)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = t("one_sec_shortcut"),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            val baseWStr = String.format(Locale.getDefault(), "%.1f", displayBaseWeight)
            Text(
                text = String.format(t("shortcut_desc"), baseWStr, weightUnit),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Faster adjustment increments
                listOf(-0.5, -0.1, 0.1, 0.5).forEach { offset ->
                    val sign = if (offset > 0) "+" else ""
                    val targetWeight = displayBaseWeight + offset
                    val weightInKgToLog = Measurement.WEIGHT.metric(targetWeight, isMetric)

                    Button(
                        onClick = { onLogInstant(weightInKgToLog) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                    ) {
                        Text(
                            text = "$sign$offset",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Pre-fill log equal to base
            Button(
                onClick = { 
                    onLogInstant(baseWeightInKg)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), contentColor = MaterialTheme.colorScheme.primary)
            ) {
                val yesterStr = String.format(Locale.getDefault(), "%.1f", displayBaseWeight)
                Text(
                    text = String.format(t("same_as_yesterday"), yesterStr, weightUnit),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun AiCoachCard(
    aiState: AiSuggestionState,
    profile: UserProfile,
    onTriggerAi: () -> Unit
) {
    val t = { key: String -> com.example.ui.components.Localization.get(key, profile.language) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = t("ai_coach_title"),
                        tint = CreamAccentRed,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = t("ai_coach_title"),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (aiState is AiSuggestionState.Success) {
                    IconButton(onClick = onTriggerAi, modifier = Modifier.size(24.dp)) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = t("retry"),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Crossfade(targetState = aiState) { state ->
                when (state) {
                    is AiSuggestionState.Idle -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = t("ai_coach_tip"),
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onTriggerAi,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(t("btn_generate_ai"), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    is AiSuggestionState.Loading -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = t("ai_loading_message"),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    }
                    is AiSuggestionState.Success -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(
                                text = state.advice,
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                    is AiSuggestionState.Error -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = t("ai_error_prefix") + state.error,
                                fontSize = 13.sp,
                                color = CreamAccentRed
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(onClick = onTriggerAi, shape = RoundedCornerShape(12.dp)) {
                                Text(t("retry"), fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
