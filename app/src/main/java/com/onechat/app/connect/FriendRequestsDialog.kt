package com.onechat.app.connect

import com.onechat.app.ui.theme.OnechatNotice
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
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
    AlertDialog(
        onDismissRequest = { if (!model.busy) onDismiss() },
        title = { Text("Add friends") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row {
                    for (destination in FriendDirectory.entries) {
                        TextButton(
                            onClick = { model.openFriendDirectory(destination) },
                            enabled = !model.busy && destination != directory,
                        ) { Text(destination.title) }
                    }
                }
                if (directory == FriendDirectory.Search) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("Username") },
                        singleLine = true,
                        enabled = !model.busy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { model.searchFriends(query.trim()) },
                        enabled = !model.busy && query.trim().length in 2..40,
                    ) { Text("Search") }
                }
                if (model.busy) Text("Loading…")
                model.notice?.let { OnechatNotice(it) }
                if (!model.busy && model.directoryLoaded && model.directoryPeople.isEmpty()) {
                    Text(if (directory == FriendDirectory.Search) "No matching users" else "No requests")
                }
                LazyColumn(Modifier.heightIn(max = 240.dp)) {
                    items(model.directoryPeople, key = { it.id }) { person ->
                        Column {
                            Text(person.name)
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
