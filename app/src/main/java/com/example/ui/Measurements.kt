package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.data.database.UserProfile
import java.text.SimpleDateFormat
import java.util.Locale

internal enum class Measurement(private val imperialPerMetric: Double) {
    HEIGHT(1.0 / 2.54),
    WEIGHT(2.20462);

    fun display(value: Double, isMetric: Boolean) = if (isMetric) value else value * imperialPerMetric
    fun metric(value: Double, isMetric: Boolean) = if (isMetric) value else value / imperialPerMetric
}

internal fun Double.oneDecimal(): String = String.format(Locale.getDefault(), "%.1f", this)

// Accept decimal keyboards and our own localized prefills, but not exponents, NaN or infinity.
internal fun String.measurementOrNull(): Double? {
    val normalized = buildString {
        for (c in this@measurementOrNull.trim()) {
            when {
                c.isDigit() -> append(c.digitToInt())
                c == '.' || c == ',' || c == '٫' -> append('.')
                else -> return null
            }
        }
    }
    return normalized.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
}

internal data class MeasurementInput(
    val text: String,
    val metricValue: Double?,
    val onChange: (String) -> Unit
)

/** A unit toggle changes the presentation, never the original measurement or its precision. */
@Composable
internal fun rememberMeasurementInput(
    type: Measurement,
    isMetric: Boolean,
    initialMetric: Double? = null
): MeasurementInput {
    var input by rememberSaveable(initialMetric) { mutableStateOf<String?>(null) }
    var enteredInMetric by rememberSaveable(initialMetric) { mutableStateOf(isMetric) }
    val raw = input
    val value = if (raw == null) initialMetric else raw.measurementOrNull()?.let {
        type.metric(it, enteredInMetric).takeIf { metric -> metric.isFinite() && metric > 0 }
    }
    val text = when {
        raw != null && (enteredInMetric == isMetric || value == null) -> raw
        value != null -> type.display(value, isMetric).oneDecimal()
        else -> ""
    }
    return MeasurementInput(text, value) {
        input = it
        enteredInMetric = isMetric
    }
}

internal fun goalProgress(startKg: Double, currentKg: Double, targetKg: Double): Float {
    if (startKg == targetKg) return if (currentKg == targetKg) 1f else 0f
    val fraction = (currentKg - startKg) / (targetKg - startKg)
    return if (fraction <= 0) 0f else fraction.toFloat().coerceAtMost(1f)
}

internal fun UserProfile.dateFormatter(short: Boolean = false, includeTime: Boolean = true): SimpleDateFormat {
    val english = language == "en-US"
    val pattern = when {
        dateFormatPattern != "DEFAULT" -> dateFormatPattern
        english -> if (short) "MMM d" else "MMM d, yyyy"
        short -> "M/dd"
        else -> "yyyy年M月d日"
    }
    val date = if (short) pattern.replace("/yyyy", "").replace("yyyy/", "") else pattern
    return SimpleDateFormat(
        if (includeTime) "$date HH:mm" else date,
        if (english) Locale.ENGLISH else Locale.TRADITIONAL_CHINESE
    )
}
