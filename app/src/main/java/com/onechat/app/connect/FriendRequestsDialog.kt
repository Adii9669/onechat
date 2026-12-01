package com.onechat.app.connect

import com.onechat.app.ui.theme.onechatFieldColors
import com.onechat.app.ui.theme.OnechatNotice
import com.onechat.app.ui.theme.OnechatAvatar
import com.onechat.app.ui.theme.OnechatPanel
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.onechat.app.ui.theme.OnechatDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.onechat.app.auth.AuthViewModel

internal enum class FriendDirectory(val title: String) {
    Search("Search"), Incoming("Incoming"), Outgoing("Outgoing"),
}

@Composable
internal fun FriendRequestsDialog(model: AuthViewModel, onDismiss: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val directory = model.friendDirectory
    OnechatDialog(
        onDismissRequest = { if (!model.busy) onDismiss() },
        title = { Text("Add friends") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (destination in FriendDirectory.entries) {
                        FilterChip(
                            selected = destination == directory,
                            onClick = { if (destination != directory) model.openFriendDirectory(destination) },
                            enabled = !model.busy,
                            label = { Text(destination.title) },
                        )
                    }
                }
                if (directory == FriendDirectory.Search) {
                    val username = query.trim()
                    OutlinedTextField(
                        value = query,
                        onValueChange = {
                            query = it
                            model.clearFriendSearch()
                        },
                        label = { Text("Username") },
                        singleLine = true,
                        enabled = !model.busy,
                        modifier = Modifier.fillMaxWidth(),
                        colors = onechatFieldColors(),
                    )
                    Button(
                        onClick = { model.searchFriends(username) },
                        enabled = !model.busy && username.codePointCount(0, username.length) in 2..40,
                    ) { Text("Search") }
                }
                if (model.busy) Text("Loading…")
                model.notice?.let { OnechatNotice(it) }
                if (!model.busy && model.directoryLoaded && model.directoryPeople.isEmpty()) {
                    Text(if (directory == FriendDirectory.Search) "No matching users available to add" else "No requests")
                }
                LazyColumn(Modifier.heightIn(max = 240.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(model.directoryPeople, key = { it.id }) { person ->
                        OnechatPanel {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OnechatAvatar(person.name, size = 34.dp)
                                Text(person.name, style = MaterialTheme.typography.titleSmall)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                when (directory) {
                                    FriendDirectory.Search -> TextButton(
                                        enabled = !model.busy,
                                        onClick = { model.sendFriendRequest(person) },
                                    ) { Text("Send request") }
                                    FriendDirectory.Incoming -> {
                                        TextButton(
                                            enabled = !model.busy,
                                            onClick = { model.respondToFriendRequest(person, true) },
                                        ) { Text("Accept") }
                                        TextButton(
                                            enabled = !model.busy,
                                            onClick = { model.respondToFriendRequest(person, false) },
                                        ) { Text("Decline") }
                                    }
                                    FriendDirectory.Outgoing -> TextButton(
                                        enabled = !model.busy,
                                        onClick = { model.cancelFriendRequest(person) },
                                    ) { Text("Cancel request") }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(enabled = !model.busy, onClick = onDismiss) { Text("Done") } },
    )
}
