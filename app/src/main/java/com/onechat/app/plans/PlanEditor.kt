package com.onechat.app.plans

import com.onechat.app.ui.theme.onechatFieldColors
import com.onechat.app.ui.theme.OnechatNotice
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId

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
    var step by rememberSaveable { mutableIntStateOf(0) }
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
    val validTime = startInstant != null && (endsAt == null || (endInstant != null && endInstant.isAfter(startInstant)))
    val steps = listOf("Details", "Time and place", "Participants", "Review")
    val requestClose = { if (!busy) discard = true }

    AlertDialog(
        onDismissRequest = requestClose,
        title = { Text(if (plan == null) "Create plan" else "Edit plan") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(steps[step])
                when (step) {
                    0 -> {
                        OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true, enabled = !busy, colors = onechatFieldColors())
                        OutlinedTextField(description, { description = it }, label = { Text("Description (optional)") }, enabled = !busy, colors = onechatFieldColors())
                    }
                    1 -> {
                        PlanTimeButton("Starts", startsAt, !busy) { start = it.toString() }
                        if (endsAt != null) {
                            PlanTimeButton("Ends", endsAt, !busy) { end = it.toString() }
                            TextButton(onClick = { end = null }, enabled = !busy) { Text("Remove end time") }
                        } else {
                            TextButton(onClick = { end = startsAt.plusHours(1).toString() }, enabled = !busy) { Text("Add end time") }
                        }
                        if (!validTime) Text("Choose valid local times and an end time after the start.")
                        OutlinedTextField(location, { location = it }, label = { Text("Location (optional)") }, enabled = !busy, colors = onechatFieldColors())
                    }
                    2 -> Text(participantLabel)
                    3 -> {
                        Text(title.trim())
                        Text(planTime(startsAt))
                        endsAt?.let { Text("Ends ${planTime(it)}") }
                        if (location.isNotBlank()) Text(location)
                        if (description.isNotBlank()) Text(description)
                        Text(participantLabel)
                    }
                }
                notice?.let { OnechatNotice(it) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && (step != 0 || title.isNotBlank()) && (step < 1 || validTime),
                onClick = {
                    if (step < 3) step++
                    else if (startInstant != null) onSave(
                        PlanInput(title.trim(), description.trim(), startInstant.toString(), endInstant?.toString(), location.trim()),
                        revision,
                    )
                },
            ) { Text(if (step < 3) "Next" else if (plan == null) "Create" else "Save changes") }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = { if (step > 0) step-- else requestClose() }) {
                Text(if (step > 0) "Back" else "Cancel")
            }
        },
    )
    if (discard) {
        AlertDialog(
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
