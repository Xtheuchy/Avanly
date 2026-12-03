package com.theuchy.avanly.core.designsystem.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.theuchy.avanly.core.common.DateTimeFormatterUtil
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
private fun buildBoundedSelectableDates(
    minDate: LocalDate?,
    maxDate: LocalDate?
): SelectableDates = object : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long): Boolean {
        val candidate = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate()
        val afterMin = minDate == null || !candidate.isBefore(minDate)
        val beforeMax = maxDate == null || !candidate.isAfter(maxDate)
        return afterMin && beforeMax
    }

    override fun isSelectableYear(year: Int): Boolean {
        val afterMin = minDate == null || year >= minDate.year
        val beforeMax = maxDate == null || year <= maxDate.year
        return afterMin && beforeMax
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvanlyDatePickerModal(
    initialMillis: Long?,
    onDateSelected: (Long) -> Unit,
    onDismiss: () -> Unit,
    allowClear: Boolean = false,
    onClear: (() -> Unit)? = null,
    minDateMillis: Long? = null,
    maxDateMillis: Long? = null
) {
    val minLocal = remember(minDateMillis) {
        minDateMillis?.let { DateTimeFormatterUtil.millisToLocalDate(it) }
    }
    val maxLocal = remember(maxDateMillis) {
        maxDateMillis?.let { DateTimeFormatterUtil.millisToLocalDate(it) }
    }
    val selectableDates = remember(minLocal, maxLocal) {
        buildBoundedSelectableDates(minLocal, maxLocal)
    }

    val initialUtcMillis = initialMillis?.let { localMillis ->
        val localDate = DateTimeFormatterUtil.millisToLocalDate(localMillis)
        localDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialUtcMillis,
        selectableDates = selectableDates
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val utcMillis = datePickerState.selectedDateMillis
                    if (utcMillis != null) {
                        val selectedDate = Instant.ofEpochMilli(utcMillis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                        onDateSelected(DateTimeFormatterUtil.localDateToStartOfDayMillis(selectedDate))
                    }
                    onDismiss()
                }
            ) {
                Text("Aceptar")
            }
        },
        dismissButton = {
            if (allowClear && onClear != null) {
                TextButton(
                    onClick = {
                        onClear()
                        onDismiss()
                    }
                ) {
                    Text("Quitar fecha")
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Cancelar")
                }
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvanlyLocalDatePickerModal(
    initialDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    minDateMillis: Long? = null,
    maxDateMillis: Long? = null
) {
    val minLocal = remember(minDateMillis) {
        minDateMillis?.let { DateTimeFormatterUtil.millisToLocalDate(it) }
    }
    val maxLocal = remember(maxDateMillis) {
        maxDateMillis?.let { DateTimeFormatterUtil.millisToLocalDate(it) }
    }
    val selectableDates = remember(minLocal, maxLocal) {
        buildBoundedSelectableDates(minLocal, maxLocal)
    }

    val initialUtcMillis = initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialUtcMillis,
        selectableDates = selectableDates
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val utcMillis = datePickerState.selectedDateMillis
                    if (utcMillis != null) {
                        val selectedDate = Instant.ofEpochMilli(utcMillis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                        onDateSelected(selectedDate)
                    }
                    onDismiss()
                }
            ) {
                Text("Aceptar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvanlyTimePickerModal(
    initialTime: LocalTime,
    onTimeSelected: (LocalTime) -> Unit,
    onDismiss: () -> Unit
) {
    val timePickerState = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
        is24Hour = false
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Seleccionar hora") },
        text = {
            TimePicker(state = timePickerState)
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onTimeSelected(LocalTime.of(timePickerState.hour, timePickerState.minute))
                    onDismiss()
                }
            ) {
                Text("Aceptar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
