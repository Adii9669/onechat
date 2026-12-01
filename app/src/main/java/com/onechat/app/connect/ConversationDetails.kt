package com.onechat.app.connect

import com.onechat.app.ui.theme.onechatFieldColors
import com.onechat.app.ui.theme.OnechatNotice
import com.onechat.app.ui.theme.OnechatAvatar
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.onechat.app.ui.theme.OnechatDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.onechat.app.BuildConfig
import com.onechat.app.auth.AuthViewModel
import com.onechat.app.plans.PlanCard
import com.onechat.app.plans.planStatus

private enum class DetailTab { About, Plans, Files, Links, Media }

@Composable
internal fun ConversationDetails(model: AuthViewModel, chat: Conversation) {
    var tab by rememberSaveable(chat.key) { mutableStateOf(DetailTab.About.name) }
    var downloadId by rememberSaveable(chat.key) { mutableStateOf<String?>(null) }
    val saveFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) {
        val id = downloadId
        downloadId = null
        if (it != null && id != null) model.saveAttachment(id, it)
    }
    val messages = model.history?.messages.orEmpty()
    OnechatDialog(
        onDismissRequest = model::closeConversationDetails,
        title = {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OnechatAvatar(chat.name, chat.channel)
                Text(chat.name, style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DetailTab.entries.forEach {
                        FilterChip(selected = tab == it.name, onClick = { tab = it.name }, label = { Text(it.name) })
                    }
                }
                Column(
                    Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    when (DetailTab.valueOf(tab)) {
                        DetailTab.About -> AboutConversation(model, chat)
                        DetailTab.Plans -> {
                            if (model.conversationPlans.isEmpty()) Text("No plans in this conversation.")
                            model.conversationPlans.forEach { plan ->
                                PlanCard(plan, !model.busy, model.timelinePlanCounts[plan.id]) {
                                    model.closeConversationDetails()
                                    model.openPlan(plan.id)
                                }
                            }
                        }
                        DetailTab.Files, DetailTab.Media -> {
                            val mediaOnly = tab == DetailTab.Media.name
                            val files = messages.filter { it.attachment != null && (!mediaOnly || it.attachment.isMedia) }
                            if (files.isEmpty()) Text(if (mediaOnly) "No media in loaded messages." else "No files in loaded messages.")
                            files.forEach { message ->
                                val attachment = checkNotNull(message.attachment)
                                Text(attachment.name, style = MaterialTheme.typography.bodyMedium)
                                Row {
                                    if (attachment.canPreview) TextButton(
                                        onClick = { model.previewAttachment(message) },
                                        enabled = !model.busy,
                                    ) { Text("Preview") }
                                    TextButton(onClick = {
                                        downloadId = message.id
                                        saveFile.launch(attachment.name)
                                    }, enabled = !model.busy) { Text("Save") }
                                }
                                HorizontalDivider()
                            }
                        }
                        DetailTab.Links -> {
                            val links = messages.flatMap { sharedLinks(it.content) }.distinct()
                            if (links.isEmpty()) Text("No links in loaded messages.")
                            links.forEach { SharedLink(it) }
                        }
                    }
                    model.notice?.let { OnechatNotice(it) }
                    if (model.busy) Text("Working…")
                }
            }
        },
        confirmButton = { TextButton(onClick = model::closeConversationDetails, enabled = !model.busy) { Text("Done") } },
        dismissButton = {
            if (chat.channel && tab == DetailTab.About.name) {
                TextButton(onClick = model::refreshConversationDetails, enabled = !model.busy) { Text("Refresh") }
            }
        },
    )
}

@Composable
private fun AboutConversation(model: AuthViewModel, chat: Conversation) {
    var prompt by rememberSaveable(chat.key) { mutableStateOf<String?>(null) }
    var rename by rememberSaveable(chat.key) { mutableStateOf(chat.name) }
    val detail = model.channelDetails
    val role = detail?.members?.firstOrNull { it.id == model.account?.id }?.role
    val canManage = role == "owner" || role == "admin"

    if (!chat.channel) {
        Text("Direct message")
        TextButton(onClick = { prompt = "remove-friend" }, enabled = !model.busy) { Text("Remove friend") }
    } else {
        Text(if (role == null) "Channel" else "Your role · ${planStatus(role)}")
        if (canManage) {
            if (BuildConfig.GROUP_INVITES_ENABLED) {
                TextButton(onClick = { model.openInvites(chat) }, enabled = !model.busy) { Text("Group invites") }
            }
            Row {
                TextButton(onClick = {
                    rename = chat.name
                    prompt = "rename"
                }, enabled = !model.busy) { Text("Rename") }
                TextButton(onClick = { prompt = "add" }, enabled = !model.busy) { Text("Add member") }
            }
        }
        if (detail != null) {
            Text("Members · ${detail.members.size}", style = MaterialTheme.typography.titleSmall)
            detail.members.forEach { member ->
                Text("${member.name} · ${planStatus(member.role)}")
                if (canManage && member.id != model.account?.id && member.role != "owner") {
                    Row {
                        if (role == "owner") TextButton(onClick = { model.updateMemberRole(member, if (member.role == "admin") "member" else "admin") },
                            enabled = !model.busy,
                        ) { Text(if (member.role == "admin") "Make member" else "Make admin") }
                        if (role == "owner" || member.role == "member") TextButton(
                            onClick = { prompt = "remove:${member.id}" }, enabled = !model.busy,
                        ) { Text("Remove") }
                    }
                }
            }
        }
    }

    when (val action = prompt) {
        "rename" -> OnechatDialog(
            onDismissRequest = { prompt = null },
            title = { Text("Rename channel") },
            text = { OutlinedTextField(rename, { rename = it }, label = { Text("Name") }, singleLine = true, colors = onechatFieldColors()) },
            confirmButton = {
                TextButton(enabled = rename.isNotBlank() && !model.busy, onClick = {
                    prompt = null
                    model.renameConversation(rename)
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { prompt = null }) { Text("Cancel") } },
        )
        "add" -> OnechatDialog(
            onDismissRequest = { prompt = null },
            title = { Text("Add a friend to the channel") },
            text = {
                Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    val eligible = detail?.eligibleFriends.orEmpty()
                    if (eligible.isEmpty()) Text("No friends available to add.")
                    eligible.forEach { person ->
                        TextButton(onClick = {
                            prompt = null
                            model.addMember(person)
                        }, enabled = !model.busy) { Text(person.name) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { prompt = null }) { Text("Done") } },
        )
        "remove-friend" -> ConfirmRemoval(chat.name, { prompt = null }) {
            prompt = null
            model.removeFriend(chat)
        }
        else -> if (action?.startsWith("remove:") == true) {
            val member = detail?.members?.firstOrNull { it.id == action.substringAfter(':') }
            if (member != null) ConfirmRemoval(member.name, { prompt = null }) {
                prompt = null
                model.removeMember(member)
            }
        }
    }
}

@Composable
internal fun ConfirmRemoval(name: String, dismiss: () -> Unit, remove: () -> Unit) {
    OnechatDialog(
        onDismissRequest = dismiss,
        title = { Text("Remove $name?") },
        confirmButton = { TextButton(onClick = remove) { Text("Remove") } },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } },
    )
}

private val linkPattern = Regex("https?://[^\\s<>\"]+", RegexOption.IGNORE_CASE)

internal fun isSharedAudioMessage(text: String): Boolean = text.startsWith("[onechat:jam]")

internal fun sharedLinks(text: String): List<String> =
    sharedLinkRanges(text).map { text.substring(it) }.distinct().toList()

internal fun sharedLinkRanges(text: String): Sequence<IntRange> {
    if (isSharedAudioMessage(text)) return emptySequence()
    return linkPattern.findAll(text).mapNotNull { match ->
        val url = match.value.trimEnd('.', ',', ')', ']', '!', ';')
        val uri = Uri.parse(url)
        if (uri.scheme?.lowercase() in setOf("http", "https") && !uri.host.isNullOrBlank() && uri.userInfo == null) {
            match.range.first until match.range.first + url.length
        } else null
    }
}

internal fun isMapLink(url: String): Boolean {
    val uri = Uri.parse(url)
    val host = uri.host?.lowercase()
    return host == "maps.app.goo.gl" || host == "maps.google.com" ||
        (host in setOf("google.com", "www.google.com") && uri.path?.startsWith("/maps") == true)
}

@Composable
internal fun SharedLink(url: String) {
    val handler = LocalUriHandler.current
    var failed by rememberSaveable(url) { mutableStateOf(false) }
    TextButton(onClick = {
        failed = runCatching { handler.openUri(url) }.isFailure
    }, modifier = Modifier.fillMaxWidth()) {
        Text(if (isMapLink(url)) "Open in Maps" else url, modifier = Modifier.padding(horizontal = 2.dp))
    }
    if (failed) Text("No app could open this link.")
}
