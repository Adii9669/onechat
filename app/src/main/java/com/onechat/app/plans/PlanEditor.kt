package com.onechat.app.plans

import com.onechat.app.ui.theme.onechatFieldColors
import com.onechat.app.ui.theme.OnechatNotice
import com.onechat.app.ui.theme.FullScreenEditor
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.onechat.app.ui.theme.OnechatDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
internal fun PlanEditor(
    plan: Plan?,
    participantLabel: String,
    busy: Boolean,
    notice: String?,
    onSave: (PlanInput, String?) -> Unit,
    onClose: () -> Unit,
) {
    val zone = ZoneId.systemDefault()
    var discard by rememberSaveable { mutableStateOf(false) }
    val revision = rememberSaveable(plan?.id) { plan?.updatedAt.orEmpty() }.ifEmpty { null }
    var title by rememberSaveable { mutableStateOf(plan?.title.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(plan?.description.orEmpty()) }
    var location by rememberSaveable { mutableStateOf(plan?.location.orEmpty()) }
    var start by rememberSaveable {
        mutableStateOf(plan?.startAt?.let(::planLocalTime)?.toString()
            ?: LocalDateTime.now(zone).plusHours(1).withSecond(0).withNano(0).toString())
    }
    var end by rememberSaveable { mutableStateOf(plan?.endAt?.let(::planLocalTime)?.toString()) }
    val startsAt = LocalDateTime.parse(start)
    val endsAt = end?.let(LocalDateTime::parse)
    val startInstant = startsAt.toValidOffset(zone, plan?.startAt)
    val endInstant = endsAt?.toValidOffset(zone, plan?.endAt)
    val startUnchanged = plan?.startAt?.let(::planLocalTime) == startsAt
    val validTime = startInstant != null && (startUnchanged || startInstant.isAfter(OffsetDateTime.now())) &&
        (endsAt == null || (endInstant != null && endInstant.isAfter(startInstant)))
    val titleTooLong = title.codePointCount(0, title.length) > 200
    val locationTooLong = location.codePointCount(0, location.length) > 255
    val requestClose = { if (!busy) discard = true }
    FullScreenEditor(
        title = if (plan == null) "Create plan" else "Edit plan",
        action = if (plan == null) "Create" else "Save",
        canSubmit = title.isNotBlank() && !titleTooLong && !locationTooLong && validTime,
        busy = busy,
        onClose = requestClose,
        onSubmit = {
            if (startInstant != null) onSave(
                PlanInput(
                    title.trim(), description.trim(),
                    startInstant.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                    endInstant?.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                    location.trim(),
                ),
                revision,
            )
        },
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Title") },
                singleLine = true, enabled = !busy, isError = titleTooLong,
                supportingText = if (titleTooLong) ({ Text("Use 200 characters or fewer.") }) else null,
                colors = onechatFieldColors())
            OutlinedTextField(description, { description = it }, Modifier.fillMaxWidth(), label = { Text("Description (optional)") },
                enabled = !busy, colors = onechatFieldColors())
            Text("Time and place", style = MaterialTheme.typography.titleMedium)
            PlanTimeButton("Starts", startsAt, !busy) { start = it.toString() }
            if (endsAt != null) {
                PlanTimeButton("Ends", endsAt, !busy) { end = it.toString() }
                TextButton(onClick = { end = null }, enabled = !busy) { Text("Remove end time") }
            } else {
                TextButton(onClick = { end = startsAt.plusHours(1).toString() }, enabled = !busy) { Text("Add end time") }
            }
            if (!validTime) Text("Choose a valid start time and an end time after the start. New start times must be in the future.")
            OutlinedTextField(location, { location = it }, Modifier.fillMaxWidth(), label = { Text("Location (optional)") },
                enabled = !busy, isError = locationTooLong,
                supportingText = if (locationTooLong) ({ Text("Use 255 characters or fewer.") }) else null,
                colors = onechatFieldColors())
            Text("Participants", style = MaterialTheme.typography.titleMedium)
            Text(participantLabel)
            notice?.let { OnechatNotice(it) }
        }
    }
    if (discard) {
        OnechatDialog(
            onDismissRequest = { discard = false },
            title = { Text("Discard changes?") },
            confirmButton = { TextButton(onClick = onClose) { Text("Discard") } },
            dismissButton = { TextButton(onClick = { discard = false }) { Text("Keep editing") } },
        )
    }
}

@Composable
private fun PlanTimeButton(label: String, value: LocalDateTime, enabled: Boolean, update: (LocalDateTime) -> Unit) {
    val context = LocalContext.current
    TextButton(
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        onClick = {
            DatePickerDialog(context, { _, year, month, day ->
                TimePickerDialog(context, { _, hour, minute ->
                    update(LocalDateTime.of(year, month + 1, day, hour, minute))
                }, value.hour, value.minute, DateFormat.is24HourFormat(context)).show()
            }, value.year, value.monthValue - 1, value.dayOfMonth).show()
        },
    ) { Text("$label · ${planTime(value)}") }
}

private fun LocalDateTime.toValidOffset(zone: ZoneId, original: String?): OffsetDateTime? {
    if (original != null && planLocalTime(original) == this) return OffsetDateTime.parse(original)
    return zone.rules.getValidOffsets(this).firstOrNull()?.let { atOffset(it) }
}
