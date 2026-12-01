package com.onechat.app.plans

import com.onechat.app.ui.theme.onechatFieldColors
import com.onechat.app.ui.theme.OnechatNotice
import com.onechat.app.ui.theme.OnechatPanel
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material3.Icon
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectable
import com.onechat.app.ui.theme.OnechatDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.onechat.app.auth.AuthViewModel
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private val statuses = listOf("open", "confirmed", "completed", "cancelled")
private val responses = mapOf("in" to "Going", "maybe" to "Maybe", "cant_make_it" to "Can't make it")

@Composable
internal fun PlansCalendar(plans: List<Plan>, enabled: Boolean, onOpen: (String) -> Unit, modifier: Modifier = Modifier) {
    var monthText by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    var selectedDay by rememberSaveable { mutableStateOf<String?>(null) }
    var status by rememberSaveable { mutableStateOf("all") }
    val month = YearMonth.parse(monthText)
    val first = month.atDay(1)
    val days = plans.filter { status == "all" || it.status == status }
        .groupBy { planLocalTime(it.startAt)?.toLocalDate() }
    val shown = days.filterKeys { day ->
        day != null && YearMonth.from(day) == month && (selectedDay == null || day.toString() == selectedDay)
    }.values.flatten().sortedBy { planLocalTime(it.startAt) }
    Column(modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = {
                monthText = month.minusMonths(1).toString()
                selectedDay = null
            }) { Text("Previous") }
            Text(
                month.format(DateTimeFormatter.ofPattern("LLLL yyyy")),
                modifier = Modifier.weight(1f).semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            TextButton(onClick = {
                monthText = month.plusMonths(1).toString()
                selectedDay = null
            }) { Text("Next") }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (value in listOf("all") + statuses) {
                FilterChip(selected = status == value, onClick = { status = value }, label = { Text(planStatus(value)) })
            }
        }
        LazyColumn {
            item {
                Column {
                    val labels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                    Row(Modifier.fillMaxWidth()) {
                        labels.forEach { Text(it, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall) }
                    }
                    for (week in 0..5) {
                        Row(Modifier.fillMaxWidth()) {
                            for (weekday in 0..6) {
                                val number = week * 7 + weekday - first.dayOfWeek.value + 2
                                if (number in 1..month.lengthOfMonth()) {
                                    val date = month.atDay(number)
                                    val count = days[date].orEmpty().size
                                    val active = date.toString() == selectedDay
                                    Surface(
                                        color = if (active) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerLow,
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier.weight(1f).padding(2.dp).heightIn(min = 48.dp)
                                            .selectable(selected = active, enabled = enabled, role = Role.Button) {
                                                selectedDay = date.toString().takeUnless { active }
                                            }.semantics {
                                                val dayLabel = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL))
                                                contentDescription = if (count == 1) "$dayLabel, one plan" else "$dayLabel, $count plans"
                                            },
                                    ) {
                                        Text(
                                            if (count == 0) "$number" else "$number •",
                                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp),
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                } else {
                                    Text("", Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
            if (shown.isEmpty()) item { Text("No plans for this selection.", Modifier.padding(vertical = 12.dp)) }
            items(shown, key = { it.id }) { plan -> PlanCard(plan, enabled) { onOpen(plan.id) } }
        }
    }
}

@Composable
internal fun PlanCard(plan: Plan, enabled: Boolean, counts: PlanCounts? = null, onOpen: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable(enabled = enabled, onClick = onOpen),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.DateRange, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(plan.title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            }
            Text(planTime(plan.startAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.small) {
                Text(planStatus(plan.status), Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.labelMedium)
            }
            plan.location?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            counts?.let {
                Text("${it.going} going · ${it.maybe} maybe · ${it.declined} can't make it", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
internal fun PlanDialogs(model: AuthViewModel) {
    val selected = model.selectedPlanId
    val detail = model.planDetail
    if (model.planEditor) {
        val participantLabel = model.conversation?.let {
            if (it.channel) "Participants are members of ${it.name}." else "Participants are you and ${it.name}."
        }
            ?: "Participants come from the conversation where this plan was created."
        PlanEditor(detail?.plan, participantLabel, model.busy, model.notice, model::savePlan, model::cancelPlanEditor)
    } else if (selected != null) {
        if (detail == null) {
            OnechatDialog(
                onDismissRequest = model::closePlan,
                title = { Text("Plan details") },
                text = { Text(model.notice ?: "Loading plan…") },
                confirmButton = { TextButton(onClick = model::closePlan, enabled = !model.busy) { Text("Close") } },
                dismissButton = { TextButton(onClick = model::refreshPlan, enabled = !model.busy) { Text("Retry") } },
            )
        } else {
            PlanDetailDialog(model, detail)
        }
    }
}

@Composable
private fun PlanDetailDialog(model: AuthViewModel, detail: PlanDetail) {
    val plan = detail.plan
    val creator = plan.creatorId == model.account?.id
    var confirm by rememberSaveable(plan.id) { mutableStateOf<String?>(null) }
    var pollEditor by rememberSaveable(plan.id) { mutableStateOf(false) }
    val myResponse = detail.participation.people.firstOrNull { it.id == model.account?.id }?.response
    OnechatDialog(
        onDismissRequest = model::closePlan,
        title = { Text(plan.title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OnechatPanel {
                    Text(planStatus(plan.status), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                    Text(planTime(plan.startAt), style = MaterialTheme.typography.titleSmall)
                    plan.endAt?.let { Text("Ends ${planTime(it)}") }
                    plan.location?.let { Text(it) }
                    plan.description?.let { Text(it) }
                }
                Text("Participants", style = MaterialTheme.typography.titleSmall)
                val participation = detail.participation
                Text("${participation.inCount} going · ${participation.maybeCount} maybe · ${participation.cantMakeItCount} can't make it · ${participation.pendingCount} pending")
                if (plan.acceptsResponses) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        responses.forEach { (key, label) ->
                            FilterChip(selected = myResponse == key, onClick = { model.respondToPlan(key) }, enabled = !model.busy, label = { Text(label) })
                        }
                    }
                }
                var expanded by rememberSaveable(plan.id) { mutableStateOf(false) }
                TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Hide participants" else "Show participants") }
                if (expanded) for (person in participation.people) {
                    Text("${person.name} · ${responses[person.response] ?: "Awaiting response"}")
                }
                val poll = detail.poll
                if (poll != null) {
                    PlanPollContent(poll, plan.acceptsResponses && !model.busy, model::voteOnPlan)
                } else if (creator && plan.acceptsResponses) {
                    TextButton(onClick = { pollEditor = true }, enabled = !model.busy) { Text("Create poll") }
                }
                if (creator) {
                    if (plan.status != "cancelled") {
                        TextButton(onClick = model::startPlanEditor, enabled = !model.busy) { Text("Edit plan") }
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            statuses.filterNot { it == plan.status }.forEach { next ->
                                TextButton(
                                    onClick = { if (next == "cancelled") confirm = next else model.setPlanStatus(next) },
                                    enabled = !model.busy,
                                ) { Text(if (next == "cancelled") "Cancel plan" else "Mark ${planStatus(next).lowercase()}") }
                            }
                        }
                    }
                    TextButton(onClick = { confirm = "delete" }, enabled = !model.busy) { Text("Delete plan") }
                }
                model.notice?.let { OnechatNotice(it) }
                if (model.busy) Text("Working…")
            }
        },
        confirmButton = { TextButton(onClick = model::closePlan, enabled = !model.busy) { Text("Done") } },
        dismissButton = { TextButton(onClick = model::refreshPlan, enabled = !model.busy) { Text("Refresh") } },
    )
    confirm?.let { action ->
        OnechatDialog(
            onDismissRequest = { confirm = null },
            title = { Text(if (action == "delete") "Delete this plan for everyone?" else "Cancel this plan?") },
            confirmButton = {
                TextButton(onClick = {
                    confirm = null
                    if (action == "delete") model.deletePlan() else model.setPlanStatus(action)
                }) { Text(if (action == "delete") "Delete" else "Cancel plan") }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Keep plan") } },
        )
    }
    if (pollEditor && detail.poll == null) PlanPollEditor(model) { pollEditor = false }
}

@Composable
private fun PlanPollContent(poll: PlanPoll, enabled: Boolean, submit: (Set<String>) -> Unit) {
    val saved = poll.options.filter { it.selected }.map { it.id }
    var picked by rememberSaveable(poll.id, saved.joinToString()) { mutableStateOf(ArrayList(saved)) }
    Text(poll.question, style = MaterialTheme.typography.titleSmall)
    poll.options.forEach { option ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = option.id in picked, enabled = enabled, onCheckedChange = {
                picked = ArrayList(if (it) picked + option.id else picked - option.id)
            })
            Text("${option.text} · ${option.votes}")
        }
    }
    Button(onClick = { submit(picked.toSet()) }, enabled = enabled && picked.toSet() != saved.toSet()) { Text("Save votes") }
}

@Composable
private fun PlanPollEditor(model: AuthViewModel, close: () -> Unit) {
    var question by rememberSaveable { mutableStateOf("") }
    var lines by rememberSaveable { mutableStateOf("") }
    val options = lines.lineSequence().map(String::trim).filter(String::isNotEmpty).toList()
    val valid = question.isNotBlank() && options.size in 2..10 &&
        options.distinctBy { it.lowercase(Locale.ROOT) }.size == options.size
    OnechatDialog(
        onDismissRequest = { if (!model.busy) close() },
        title = { Text("Create poll") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(question, { question = it }, label = { Text("Question") }, enabled = !model.busy, colors = onechatFieldColors())
                OutlinedTextField(lines, { lines = it }, label = { Text("Options, one per line") }, enabled = !model.busy, colors = onechatFieldColors())
                model.notice?.let { OnechatNotice(it) }
            }
        },
        confirmButton = {
            Button(enabled = valid && !model.busy, onClick = { model.createPlanPoll(question.trim(), options) }) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = close, enabled = !model.busy) { Text("Cancel") } },
    )
}

internal fun planStatus(status: String) = status.replaceFirstChar { it.titlecase(Locale.getDefault()) }

internal fun planLocalTime(value: String): LocalDateTime? = runCatching {
    OffsetDateTime.parse(value).atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime()
}.getOrNull()

internal fun planTime(value: String) = planLocalTime(value)?.let(::planTime) ?: value

internal fun planTime(value: LocalDateTime): String =
    value.format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT))
