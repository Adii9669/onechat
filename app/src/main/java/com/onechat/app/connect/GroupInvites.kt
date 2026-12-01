package com.onechat.app.connect

import com.onechat.app.ui.theme.onechatFieldColors
import com.onechat.app.ui.theme.OnechatNotice
import com.onechat.app.ui.theme.OnechatPanel
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.onechat.app.ui.theme.OnechatDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.onechat.app.auth.AuthFailure
import com.onechat.app.auth.AuthSession
import com.onechat.app.auth.AuthViewModel
import com.onechat.app.plans.planTime
import java.util.UUID
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

internal data class GroupInvite(val id: String, val channelName: String, val inviterName: String, val inviteeName: String, val expiresAt: String)
internal data class InviteTarget(val id: String, val name: String, val publicId: String, val relationship: String)

internal class GroupInviteApi(private val session: AuthSession) {
    fun list(channel: Conversation?) = decode {
        val path = channel?.let { "/api/channels/${it.id}/invites" } ?: "/api/me/invites"
        val rows = JSONArray(session.get(path))
        List(rows.length()) {
            val row = rows.getJSONObject(it)
            GroupInvite(row.getString("id"), row.getString("channelName"),
                row.getString("inviterName"), row.getString("inviteeName"), row.getString("expiresAt"))
        }
    }

    fun lookup(channel: Conversation, publicId: String) = decode {
        val target = JSONObject(session.post("/api/users/lookup", JSONObject().put("groupId", channel.id).put("publicId", publicId)))
        InviteTarget(target.getString("id"), target.getString("name"), target.getString("publicId"), target.getString("relationship"))
    }

    fun invite(channel: Conversation, target: InviteTarget) {
        session.post("/api/channels/${channel.id}/invites", JSONObject().put("publicId", target.publicId))
    }

    fun respond(invite: GroupInvite, accept: Boolean): Conversation? = decode {
        val action = if (accept) "accept" else "decline"
        val response = session.post("/api/invites/${invite.id}/$action", JSONObject())
        if (!accept) null else JSONObject(response).getJSONObject("channel").let {
            Conversation(it.getString("id"), it.getString("name"), channel = true)
        }
    }

    fun cancel(invite: GroupInvite) {
        session.mutate("/api/invites/${invite.id}", "DELETE")
    }

    private fun <T> decode(action: () -> T): T = try {
        action()
    } catch (_: JSONException) {
        throw AuthFailure("Onechat returned an unexpected invitation response.")
    }
}

@Composable
internal fun GroupInviteDialog(model: AuthViewModel) {
    val channel = model.inviteChannel
    var publicId by rememberSaveable(channel?.key) { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current
    val target = model.inviteTarget
    val validId = runCatching { UUID.fromString(publicId.trim()).toString() == publicId.trim().lowercase() }.getOrDefault(false)
    OnechatDialog(
        onDismissRequest = model::closeInvites,
        title = { Text(if (channel == null) "Group invites" else "Invite to ${channel.name}") },
        text = {
            Column(Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (channel == null) {
                    model.account?.id?.let { id ->
                        OnechatPanel {
                            Text("Your user ID", style = MaterialTheme.typography.titleSmall)
                            Text(id, style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = { clipboard.setText(AnnotatedString(id)) }) { Text("Copy ID") }
                        }
                    }
                } else {
                    OutlinedTextField(publicId, {
                        publicId = it.take(36)
                        model.clearInviteTarget()
                    }, label = { Text("Exact user ID") }, singleLine = true, enabled = !model.busy, colors = onechatFieldColors())
                    TextButton(onClick = { model.lookupInvite(publicId.trim()) }, enabled = validId && !model.busy) { Text("Find user") }
                    if (target != null) {
                        Text(target.name)
                        when (target.relationship) {
                            "none" -> TextButton(onClick = { model.createInvite(target) }, enabled = !model.busy) { Text("Send invite") }
                            "connection" -> TextButton(onClick = { model.addInvitedConnection(target) }, enabled = !model.busy) { Text("Add connection") }
                            "member" -> Text("Already a member")
                            "invited" -> Text("Invite pending")
                        }
                    }
                }
                if (model.groupInvites.isEmpty() && !model.busy && model.notice == null) Text("No pending invites.")
                model.groupInvites.forEach { invite ->
                    OnechatPanel {
                        Text(if (channel == null) invite.channelName else invite.inviteeName, style = MaterialTheme.typography.titleSmall)
                        if (channel == null) Text("Invited by ${invite.inviterName}", style = MaterialTheme.typography.bodySmall)
                        Text("Expires ${planTime(invite.expiresAt)}", style = MaterialTheme.typography.bodySmall)
                        Row {
                            if (channel == null) {
                                TextButton(onClick = { model.respondToInvite(invite, true) }, enabled = !model.busy) { Text("Accept") }
                                TextButton(onClick = { model.respondToInvite(invite, false) }, enabled = !model.busy) { Text("Decline") }
                            } else {
                                TextButton(onClick = { model.cancelInvite(invite) }, enabled = !model.busy) { Text("Cancel invite") }
                            }
                        }
                    }
                }
                if (model.busy) Text("Working…")
                model.notice?.let { OnechatNotice(it) }
            }
        },
        confirmButton = { TextButton(onClick = model::closeInvites, enabled = !model.busy) { Text("Done") } },
        dismissButton = { TextButton(onClick = model::refreshInvites, enabled = !model.busy) { Text("Refresh") } },
    )
}
