package com.onechat.app.connect

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import com.onechat.app.BuildConfig
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import com.onechat.app.R
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.onechat.app.auth.AuthViewModel
import com.onechat.app.ui.theme.OnechatDialog
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MessageActionSheet(
    model: AuthViewModel,
    message: ChatMessage,
    onDismiss: () -> Unit,
    onCopy: () -> Unit,
    onSaveAudio: (ChatAttachment) -> Unit,
) {
    var actions by remember(message.id) { mutableStateOf<MessageActions?>(null) }
    var failed by remember(message.id) { mutableStateOf(false) }
    var copyFeedback by remember(message.id) { mutableStateOf<String?>(null) }
    var confirmRemoval by remember(message.id) { mutableStateOf(false) }
    var deleteForEveryone by remember(message.id) { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(message.id, message.editedAt, message.deletedAt, model.offline) {
        actions = null
        failed = model.offline
        if (!BuildConfig.MESSAGE_ACTIONS_ENABLED) {
            actions = MessageActions(
                reply = true,
                edit = message.canEdit && !model.offline,
                copy = message.content.isNotBlank(),
                deleteForMe = true,
                deleteForEveryone = message.mine,
                requestRemoval = false,
            )
        } else if (!model.offline) {
            try {
                actions = withContext(Dispatchers.IO) { model.messageActions(message.id) }
            } catch (_: IOException) {
                failed = true
            }
        }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
            Text("Message actions", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 8.dp))
            val allowed = actions
            if (allowed == null) {
                Text(if (failed) "Actions unavailable" else "Loading actions…", Modifier.padding(vertical = 12.dp))
            } else {
                if (allowed.reply) MessageMenuRow("Reply", painterResource(R.drawable.ic_reply), !model.busy) {
                    onDismiss()
                    model.replyTo(message)
                }
                if (allowed.edit) MessageMenuRow("Edit", rememberVectorPainter(Icons.Outlined.Edit),
                    !model.busy && model.attachmentDraft == null) {
                    onDismiss()
                    model.editChatMessage(message)
                }
                if (allowed.copy) MessageMenuRow("Copy", painterResource(R.drawable.ic_copy), !model.busy) {
                    copyFeedback = if (runCatching(onCopy).isSuccess) "Copied" else "Could not copy message."
                }
                copyFeedback?.let { Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 16.dp)) }
                message.attachment?.takeIf { it.canPlayAudio }?.let { audio ->
                    MessageMenuRow("Save audio", painterResource(android.R.drawable.ic_menu_save), !model.busy) {
                        onDismiss()
                        onSaveAudio(audio)
                    }
                }
                if (allowed.requestRemoval) MessageMenuRow("Request removal",
                    rememberVectorPainter(Icons.Outlined.Warning), !model.busy) {
                    confirmRemoval = true
                }
                if (allowed.deleteForMe && (allowed.reply || allowed.edit || allowed.copy || allowed.requestRemoval)) {
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                }
                if (allowed.deleteForMe) MessageMenuRow("Delete for me",
                    rememberVectorPainter(Icons.Outlined.Delete), !model.busy, destructive = true) {
                    deleteForEveryone = false
                }
                if (allowed.deleteForEveryone) MessageMenuRow("Delete for everyone",
                    rememberVectorPainter(Icons.Outlined.Delete), !model.busy, destructive = true) {
                    deleteForEveryone = true
                }
            }
        }
    }
    if (confirmRemoval) {
        OnechatDialog(
            onDismissRequest = { confirmRemoval = false },
            title = { Text("Request removal?") },
            text = { Text("The author will see your request on this message.") },
            confirmButton = {
                TextButton(enabled = !model.busy, onClick = {
                    onDismiss()
                    model.requestRemoval(message)
                }) { Text("Send request") }
            },
            dismissButton = { TextButton(onClick = { confirmRemoval = false }) { Text("Cancel") } },
        )
    }
    deleteForEveryone?.let { everyone ->
        OnechatDialog(
            onDismissRequest = { deleteForEveryone = null },
            title = { Text(if (everyone) "Delete for everyone?" else "Delete for you?") },
            text = { Text(if (everyone) "Everyone in this chat will lose access to the message." else "Others in this chat will still see the message.") },
            confirmButton = {
                TextButton(enabled = !model.busy, onClick = {
                    onDismiss()
                    model.deleteMessage(message, forEveryone = everyone)
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteForEveryone = null }) { Text("Cancel") } },
        )
    }
}


@Composable
private fun MessageMenuRow(
    label: String,
    icon: Painter,
    enabled: Boolean,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    val color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    val contentColor = if (enabled) color else color.copy(alpha = .38f)
    ListItem(
        headlineContent = { Text(label) },
        leadingContent = { Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp)) },
        colors = ListItemDefaults.colors(
            containerColor = Color.Transparent,
            headlineColor = contentColor,
            leadingIconColor = contentColor,
        ),
        modifier = Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    )
}
