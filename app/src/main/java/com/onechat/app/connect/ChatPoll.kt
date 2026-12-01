package com.onechat.app.connect

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.onechat.app.auth.AuthViewModel
import com.onechat.app.ui.theme.FullScreenEditor
import com.onechat.app.ui.theme.OnechatNotice
import com.onechat.app.ui.theme.onechatFieldColors
import java.io.IOException
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private const val pollPrefix = "onechat-poll-v1\n"
private val pollDurations = mapOf(1 to "1 hour", 4 to "4 hours", 24 to "24 hours", 72 to "3 days", 168 to "7 days")

internal data class ChatPoll(val question: String, val options: List<String>, val hours: Int, val multiple: Boolean) {
    fun encode(): String = pollPrefix + JSONObject().put("question", question).put("options", JSONArray(options))
        .put("hours", hours).put("multiple", multiple).toString()
}

internal fun String.chatPoll(): ChatPoll? {
    if (!startsWith(pollPrefix)) return null
    return runCatching {
        val json = JSONObject(removePrefix(pollPrefix))
        val options = json.getJSONArray("options")
        val hours = json.getInt("hours")
        require(options.length() in 2..10 && hours in pollDurations)
        ChatPoll(json.getString("question"), List(options.length()) { options.getString(it) }, hours, json.getBoolean("multiple"))
    }.getOrNull()
}

internal fun String.chatPollPreview(): String =
    if (startsWith(pollPrefix)) chatPoll()?.question ?: "Poll" else this

internal data class ChatPollVotes(val counts: List<Int>, val selected: Set<Int>, val closed: Boolean) {
    companion object {
        fun decode(json: JSONObject): ChatPollVotes {
            val counts = json.getJSONArray("counts")
            val selected = json.getJSONArray("selected")
            return ChatPollVotes(
                List(counts.length()) { counts.getInt(it) },
                List(selected.length()) { selected.getInt(it) }.toSet(),
                json.getBoolean("closed"),
            )
        }
    }
}

@Composable
internal fun ChatPollEditor(model: AuthViewModel, onClose: () -> Unit) {
    var question by rememberSaveable { mutableStateOf("") }
    var answers by rememberSaveable { mutableStateOf(arrayListOf("", "")) }
    var hours by rememberSaveable { mutableStateOf(24) }
    var multiple by rememberSaveable { mutableStateOf(false) }
    var durationsOpen by remember { mutableStateOf(false) }
    val options = answers.map(String::trim)
    val valid = question.isNotBlank() && options.all(String::isNotEmpty) &&
        options.distinctBy { it.lowercase(Locale.ROOT) }.size == options.size
    FullScreenEditor(
        "Create poll", "Post", valid, model.busy, onClose,
        onSubmit = { model.postChatPoll(ChatPoll(question.trim(), options, hours, multiple), onClose) },
    ) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                question, { question = it.take(200) }, Modifier.fillMaxWidth(),
                enabled = !model.busy, label = { Text("Question") }, colors = onechatFieldColors(),
            )
            Text("Answers", style = MaterialTheme.typography.titleMedium)
            answers.forEachIndexed { index, answer ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        answer, { value -> answers = ArrayList(answers).apply { this[index] = value.take(80) } },
                        Modifier.weight(1f), enabled = !model.busy, singleLine = true,
                        label = { Text("Answer ${index + 1}") }, colors = onechatFieldColors(),
                    )
                    IconButton(enabled = answers.size > 2 && !model.busy, onClick = {
                        answers = ArrayList(answers).apply { removeAt(index) }
                    }) { Icon(Icons.Outlined.Delete, contentDescription = "Remove answer ${index + 1}") }
                }
            }
            TextButton(enabled = answers.size < 10 && !model.busy, onClick = { answers = ArrayList(answers + "") }) {
                Text("Add another answer")
            }
            model.notice?.let { OnechatNotice(it) }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Duration", Modifier.weight(1f))
                Column {
                    TextButton(enabled = !model.busy, onClick = { durationsOpen = true }) { Text(pollDurations.getValue(hours)) }
                    DropdownMenu(expanded = durationsOpen, onDismissRequest = { durationsOpen = false }) {
                        pollDurations.forEach { (duration, label) ->
                            DropdownMenuItem(text = { Text(label) }, onClick = { hours = duration; durationsOpen = false })
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Allow multiple answers", Modifier.weight(1f))
                Checkbox(multiple, { multiple = it }, enabled = !model.busy)
            }
        }
    }
}

@Composable
internal fun ChatPollCard(model: AuthViewModel, id: String, poll: ChatPoll) {
    val scope = rememberCoroutineScope()
    var votes by remember { mutableStateOf<ChatPollVotes?>(null) }
    var choices by remember { mutableStateOf(emptySet<Int>()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    suspend fun load(preserveChoices: Boolean = false) {
        try {
            val result = withContext(Dispatchers.IO) { model.chatPollVotes(id) }
            if (preserveChoices && busy) return
            if (!preserveChoices || votes == null || choices == votes?.selected) choices = result.selected
            votes = result
            error = false
        } catch (_: IOException) {
            error = true
        }
    }
    LaunchedEffect(id, model.canReportReads) {
        if (!model.canReportReads) return@LaunchedEffect
        do {
            if (!busy) load(preserveChoices = true)
            delay(30_000)
        } while (votes?.closed != true)
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(poll.question, style = MaterialTheme.typography.titleMedium)
        Text(if (votes?.closed == true) "Poll closed" else if (poll.multiple) "Choose any answers" else "Choose one answer",
            style = MaterialTheme.typography.labelMedium)
        poll.options.forEachIndexed { index, answer ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = index in choices,
                    enabled = votes?.closed == false && !busy && !model.offline,
                    onCheckedChange = { selected ->
                        choices = if (!selected) choices - index else if (poll.multiple) choices + index else setOf(index)
                    },
                )
                Text(answer, Modifier.weight(1f))
                votes?.counts?.getOrNull(index)?.let { Text(it.toString(), Modifier.padding(start = 8.dp)) }
            }
        }
        TextButton(
            enabled = votes?.closed == false && choices != votes?.selected && !busy && !model.offline,
            onClick = {
                busy = true
                scope.launch {
                    try {
                        val result = withContext(Dispatchers.IO) { model.chatPollVotes(id, choices) }
                        votes = result
                        choices = result.selected
                        error = false
                    } catch (_: IOException) {
                        load()
                        error = true
                    } finally {
                        busy = false
                    }
                }
            },
        ) { Text("Save vote") }
        if (error) TextButton(enabled = !busy && !model.offline, onClick = { scope.launch { load() } }) { Text("Reload poll") }
    }
}
