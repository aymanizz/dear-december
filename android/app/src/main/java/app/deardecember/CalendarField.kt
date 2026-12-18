package app.deardecember

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxWidth
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

// Material calendar values represent the selected civil day at UTC midnight, even west of UTC.
private const val DAY_MILLIS = 86_400_000L
private fun LocalDate.utcMillis() = toEpochDay() * DAY_MILLIS
private fun Long.civilDate() = LocalDate.ofEpochDay(Math.floorDiv(this, DAY_MILLIS))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarPicker(
    current: LocalDate,
    min: LocalDate? = null,
    max: LocalDate? = null,
    dismiss: () -> Unit,
    select: (LocalDate) -> Unit
) {
    val available = remember(min, max) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val day = utcTimeMillis.civilDate()
                return (min == null || day >= min) && (max == null || day <= max)
            }
        }
    }
    val years = (min?.year ?: minOf(1900, current.year))..(max?.year ?: maxOf(2100, current.year, min?.year ?: 0))
    val valid = (min == null || current >= min) && (max == null || current <= max)
    val state = rememberDatePickerState(
        initialSelectedDateMillis = if (valid) current.utcMillis() else null,
        initialDisplayedMonthMillis = current.coerceIn(min, max).utcMillis(),
        yearRange = years, selectableDates = available
    )
    DatePickerDialog(onDismissRequest = dismiss,
        confirmButton = {
            TextButton(enabled = state.selectedDateMillis?.let(available::isSelectableDate) == true, onClick = {
                state.selectedDateMillis?.let { select(it.civilDate()) }
                dismiss()
            }) { Text("OK") }
        }, dismissButton = { TextButton(dismiss) { Text("Cancel") } }
    ) { DatePicker(state) }
}

@Composable
fun DateButton(
    label: String, current: LocalDate, min: LocalDate? = null, max: LocalDate? = null,
    set: (LocalDate) -> Unit
) {
    var show by rememberSaveable { mutableStateOf(false) }
    OutlinedButton({show = true}, Modifier.fillMaxWidth()) {
        Text("$label · ${current.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))}")
    }
    if (show) CalendarPicker(current, min, max, {show = false}, set)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeButton(title: String, initial: java.time.LocalTime?, save: (java.time.LocalTime) -> Unit) {
    var show by rememberSaveable { mutableStateOf(false) }
    val clock24 = android.text.format.DateFormat.is24HourFormat(androidx.compose.ui.platform.LocalContext.current)
    val format = DateTimeFormatter.ofPattern(if (clock24) "HH:mm" else "h:mm a")
    OutlinedButton({ show = true }, Modifier.fillMaxWidth()) {
        Text("$title · ${initial?.format(format) ?: "Off"}")
    }
    if (show) {
        val state = rememberTimePickerState(initial?.hour ?: 9, initial?.minute ?: 0, clock24)
        AlertDialog(onDismissRequest = { show = false }, title = { Text(title) }, text = {
            TimeInput(state)
        }, confirmButton = {
            TextButton({
                show = false
                save(java.time.LocalTime.of(state.hour, state.minute))
            }) { Text("OK") }
        }, dismissButton = { TextButton({ show = false }) { Text("Cancel") } })
    }
}
