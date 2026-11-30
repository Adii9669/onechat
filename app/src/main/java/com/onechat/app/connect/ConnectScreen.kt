package com.onechat.app.connect

import com.onechat.app.ui.theme.onechatFieldColors
import android.Manifest
import android.os.Build
import android.net.Uri
import androidx.core.content.FileProvider
import android.content.pm.PackageManager

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.onechat.app.BuildConfig
import com.onechat.app.auth.AuthViewModel
import com.onechat.app.jam.parseJam
import com.onechat.app.plans.Plan
import com.onechat.app.plans.PlanCard
import com.onechat.app.plans.PlanDialogs
import com.onechat.app.plans.PlansCalendar
import com.onechat.app.plans.planTime
import com.onechat.app.ui.theme.OcBgSidebar
import com.onechat.app.ui.theme.OcChatHeader
import com.onechat.app.ui.theme.OcNavBar
import com.onechat.app.ui.theme.OcAccent
import com.onechat.app.ui.theme.OcAccentHover
import com.onechat.app.ui.theme.OcBgChatCanvas
import com.onechat.app.ui.theme.OcBubbleOutgoingBorder
import com.onechat.app.ui.theme.OcOnline
import com.onechat.app.ui.theme.OnechatAvatar
import com.onechat.app.ui.theme.OnechatMark
import com.onechat.app.ui.theme.OnechatNotice
import com.onechat.app.ui.theme.OcBubbleIncoming
import com.onechat.app.ui.theme.OcBubbleOutgoing
import java.time.Instant
import java.io.File
import kotlinx.coroutines.flow.first

@Composable
internal fun ConnectScreen(model: AuthViewModel, account: String) {
    val context = LocalContext.current
    val askNotificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) model.setNotifications(true) else model.notificationPermissionDenied()
    }
    var createChannel by rememberSaveable { mutableStateOf(false) }
    var showFriendRequests by rememberSaveable { mutableStateOf(false) }
    var showAccount by rememberSaveable { mutableStateOf(false) }
    var friendToRemove by remember { mutableStateOf<Conversation?>(null) }
    val screenState = rememberSaveableStateHolder()
    var conversationActions by remember { mutableStateOf(false) }
    val conversation = model.conversation

    LaunchedEffect(account) {
        snapshotFlow { model.busy }.first { !it }
        if (model.conversation == null) model.refreshHome()
    }

    BackHandler(enabled = conversation != null) { model.closeConversation() }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().background(if (conversation != null) OcChatHeader else OcBgSidebar).padding(horizontal = 12.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (conversation != null) {
                IconButton(onClick = model::closeConversation, enabled = !model.busy) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
                OnechatAvatar(conversation.name, conversation.channel, 36.dp)
            } else OnechatMark()
            Column(Modifier.weight(1f)) {
                if (conversation == null) {
                    Text("Onechat", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                Text(
                    conversation?.name ?: model.tab.title,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (conversation != null) {
                    val (status, indicator) = when {
                        model.offline || model.chatAccessDenied -> "Offline" to MaterialTheme.colorScheme.outline
                        model.connectionStatus == "Live" -> "Active" to OcOnline
                        else -> "Away" to Color(0xFFF59E0B)
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(6.dp).background(indicator, CircleShape))
                        Text(
                            status,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.semantics { contentDescription = "Chat status: $status" },
                        )
                    }
                }
            }
            if (conversation != null) {
                Box {
                    IconButton(onClick = { conversationActions = true }, enabled = !model.busy && !model.chatAccessDenied) {
                        Icon(Icons.Outlined.MoreVert, contentDescription = "Conversation options")
                    }
                    DropdownMenu(expanded = conversationActions, onDismissRequest = { conversationActions = false }) {
                        DropdownMenuItem(text = { Text("Conversation details") }, onClick = {
                            conversationActions = false
                            model.openConversationDetails()
                        })
                        DropdownMenuItem(text = { Text("Refresh conversation") }, onClick = {
                            conversationActions = false
                            model.refreshHistory()
                        })
                    }
                }
            } else {
                IconButton(onClick = model::refreshHome, enabled = !model.busy) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh")
                }
                IconButton(onClick = { showAccount = true }, enabled = !model.busy) {
                    Icon(Icons.Outlined.AccountCircle, contentDescription = "Account")
                }
            }
        }
        HorizontalDivider()
        if (model.offline) OnechatNotice(
            if (conversation == null && model.tab == ConnectTab.Chats && model.conversations.isEmpty()) {
                "Offline · no saved conversations"
            } else {
                "Offline · showing saved conversations"
            },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        val percent = model.uploadPercent
        if (model.uploading && percent != null) {
            LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth())
            Text("Uploading attachment · $percent%", modifier = Modifier.padding(horizontal = 16.dp))
        } else if (model.busy) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            if (model.uploading) Text("Uploading attachment…", modifier = Modifier.padding(horizontal = 16.dp))
        }
        model.notice?.takeUnless { showFriendRequests || model.invitesOpen || model.detailsOpen ||
            model.selectedPlanId != null || model.planEditor }?.let {
            OnechatNotice(it, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        }

        if (conversation != null) {
            Box(Modifier.weight(1f).background(OcBgChatCanvas)) {
                screenState.SaveableStateProvider(conversation.key) {
                    ChatHistory(model, Modifier.fillMaxSize())
                }
            }
            if (model.typingCount > 0) {
                Text(
                    if (model.typingCount == 1) "Someone is typing…" else "${model.typingCount} people are typing…",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            if (!model.chatAccessDenied) {
                Box(Modifier.fillMaxWidth().background(OcBgChatCanvas)) {
                    MessageComposer(model)
                }
            }
        } else {
            if (model.tab == ConnectTab.Channels) {
                Button(
                    onClick = { createChannel = true },
                    enabled = !model.busy,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                ) { Text("Create channel") }
            }
            if (BuildConfig.GROUP_INVITES_ENABLED && model.tab in setOf(ConnectTab.Chats, ConnectTab.Channels)) {
                TextButton(onClick = { model.openInvites() }, enabled = !model.busy,
                    modifier = Modifier.padding(horizontal = 16.dp)) { Text(if (model.pendingInviteCount > 0) "Group invites (${model.pendingInviteCount})" else "Group invites") }
            }
            if (model.tab == ConnectTab.Friends) {
                Button(
                    onClick = {
                        model.openFriendDirectory(FriendDirectory.Search)
                        showFriendRequests = true
                    },
                    enabled = !model.busy,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                ) { Text("Add friends") }
            }
            when (model.tab) {
                ConnectTab.Plans -> Box(Modifier.weight(1f)) {
                    screenState.SaveableStateProvider(ConnectTab.Plans.name) {
                        PlansCalendar(model.plans, !model.busy, model::openPlan, Modifier.fillMaxSize())
                    }
                }
                else -> Box(Modifier.weight(1f)) {
                    screenState.SaveableStateProvider(model.tab.name) {
                        HomeList(model, Modifier.fillMaxSize()) { friendToRemove = it }
                    }
                }
            }
            OnechatNavigation(model.tab, !model.busy, model::selectTab)
        }
    }

    if (model.detailsOpen && conversation != null) ConversationDetails(model, conversation)
    if (model.invitesOpen) GroupInviteDialog(model)
    AttachmentPreview(model)
    PlanDialogs(model)
    friendToRemove?.let { person ->
        ConfirmRemoval(person.name, { friendToRemove = null }) {
            friendToRemove = null
            model.removeFriend(person)
        }
    }

    if (createChannel) {
        var name by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { createChannel = false },
            title = { Text("Create channel") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Channel name") },
                    singleLine = true,
                    colors = onechatFieldColors(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        createChannel = false
                        model.createChannel(name)
                    },
                    enabled = name.isNotBlank() && !model.busy,
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { createChannel = false }) { Text("Cancel") } },
        )
    }
    if (showFriendRequests) {
        FriendRequestsDialog(model) {
            model.clearNotice()
            showFriendRequests = false
        }
    }
    if (showAccount) {
        AlertDialog(
            onDismissRequest = { showAccount = false },
            title = { Text("Account") },
            text = {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OnechatAvatar(account, size = 48.dp)
                        Text(account, style = MaterialTheme.typography.titleLarge)
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(top = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Notifications", style = MaterialTheme.typography.titleSmall)
                            Text("Messages and plan updates", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(
                            checked = model.pushEnabled,
                            onCheckedChange = { enabled ->
                                showAccount = false
                                if (!enabled) model.setNotifications(false)
                                else if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(
                                        Manifest.permission.POST_NOTIFICATIONS,
                                    ) != PackageManager.PERMISSION_GRANTED
                                ) askNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                else model.setNotifications(true)
                            },
                            enabled = !model.busy,
                            modifier = Modifier.semantics { contentDescription = "Notifications" },
                        )
                    }
                    Text(
                        "Version ${BuildConfig.VERSION_NAME}",
                        modifier = Modifier.padding(top = 12.dp),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showAccount = false
                    model.signOut()
                }) { Text("Sign out") }
            },
            dismissButton = { TextButton(onClick = { showAccount = false }) { Text("Close") } },
        )
    }
}

@Composable
private fun OnechatNavigation(selected: ConnectTab, enabled: Boolean, onSelect: (ConnectTab) -> Unit) {
    Surface(color = OcNavBar) {
        Row(Modifier.fillMaxWidth().selectableGroup().padding(horizontal = 4.dp, vertical = 4.dp)) {
            for (tab in ConnectTab.entries) {
                val active = selected == tab
                Surface(
                    color = OcNavBar,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.weight(1f).padding(horizontal = 2.dp),
                ) {
                    Box(
                        Modifier.defaultMinSize(minHeight = 48.dp)
                            .selectable(selected = active, enabled = enabled, role = Role.Tab, onClick = { onSelect(tab) })
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(
                                when (tab) {
                                    ConnectTab.Chats -> Icons.Outlined.Email
                                    ConnectTab.Channels -> Icons.AutoMirrored.Outlined.List
                                    ConnectTab.Friends -> Icons.Outlined.Person
                                    ConnectTab.Plans -> Icons.Outlined.DateRange
                                },
                                contentDescription = null,
                                tint = if (active) OcAccentHover else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                                    .background(if (active) OcAccent.copy(alpha = .25f) else Color(0xFF1E2025), CircleShape)
                                    .padding(7.dp),
                            )
                            Text(
                                tab.title,
                                color = if (active) OcAccentHover
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelMedium,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeList(model: AuthViewModel, modifier: Modifier, onRemoveFriend: (Conversation) -> Unit) {
    val listState = rememberLazyListState()
    if (model.conversations.isEmpty() && model.busy) {
        Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text("Loading conversations…", modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        return
    }
    if (model.conversations.isEmpty() && model.tab == ConnectTab.Chats && (model.offline || model.notice != null)) {
        Box(modifier.fillMaxWidth().padding(22.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Chats couldn’t load", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = model::refreshHome) { Text("Retry") }
            }
        }
        return
    }
    if (model.conversations.isEmpty() && !model.busy && model.notice == null) {
        Box(modifier.fillMaxWidth().padding(22.dp), contentAlignment = Alignment.Center) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    Modifier.padding(horizontal = 28.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        when (model.tab) {
                            ConnectTab.Channels -> Icons.AutoMirrored.Outlined.List
                            ConnectTab.Friends -> Icons.Outlined.Person
                            else -> Icons.Outlined.Email
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp),
                    )
                    Text(
                        when (model.tab) {
                            ConnectTab.Channels -> "No channels yet"
                            ConnectTab.Friends -> "No friends yet"
                            else -> "No conversations yet"
                        },
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        return
    }
    LazyColumn(
        modifier.fillMaxWidth().background(OcBgSidebar),
        state = listState,
    ) {
        items(model.conversations, key = { it.key }) { conversation ->
            Surface(color = OcBgSidebar) {
                ListItem(
                    colors = androidx.compose.material3.ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                    leadingContent = { OnechatAvatar(conversation.name, conversation.channel) },
                    headlineContent = { Text(conversation.name, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium) },
                    supportingContent = {
                        val preview = conversation.preview?.let {
                            readableMessage(it)
                        }
                        Text(
                            preview ?: if (conversation.channel) "Channel" else "Direct message",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    trailingContent = {
                        if (model.tab == ConnectTab.Friends) {
                            TextButton(onClick = { onRemoveFriend(conversation) }, enabled = !model.busy) { Text("Remove") }
                        } else if (conversation.lastMessageAt != null || (conversation.unread ?: 0) > 0) {
                            Column(horizontalAlignment = Alignment.End) {
                                conversation.lastMessageAt?.let {
                                    Text(planTime(it), style = MaterialTheme.typography.labelSmall)
                                }
                                if ((conversation.unread ?: 0) > 0) {
                                    Surface(color = OcAccent, shape = CircleShape) {
                                        Text("${conversation.unread}", Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            .semantics { contentDescription = "${conversation.unread} unread messages" },
                                            color = Color.White, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier.clickable(enabled = !model.busy) { model.openConversation(conversation) },
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun MessageComposer(model: AuthViewModel) {
    val context = LocalContext.current
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var cameraError by remember { mutableStateOf<String?>(null) }
    var focusPoll by remember { mutableStateOf(false) }
    var showActions by remember { mutableStateOf(false) }
    LaunchedEffect(focusPoll, showActions) {
        if (focusPoll && !showActions) {
            focus.requestFocus()
            keyboard?.show()
            focusPoll = false
        }
    }
    var choosePlace by rememberSaveable(model.conversation?.key) { mutableStateOf(false) }
    if (choosePlace) PlacePicker(onDismiss = { choosePlace = false }) { place ->
        choosePlace = false
        model.updateDraft(listOf(place, model.draft.trim()).filter(String::isNotBlank).joinToString("\n"))
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) model.selectAttachment(uri)
    }
    var pendingPhoto by rememberSaveable { mutableStateOf<String?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        pendingPhoto?.let { path ->
            val photo = File(path)
            if (saved) model.selectAttachment(FileProvider.getUriForFile(context, "${context.packageName}.chat-camera", photo))
            else photo.delete()
        }
        pendingPhoto = null
    }
    val size = model.draft.trim().toByteArray().size
    val hasAttachment = model.attachmentDraft != null
    var inputFocused by remember { mutableStateOf(false) }
    val canAttach = !model.offline && size <= 4096
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF191A1E),
        border = BorderStroke(1.dp, if (inputFocused) OcAccentHover else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp)) {
            cameraError?.let {
                OnechatNotice(it, modifier = Modifier.padding(horizontal = 12.dp))
            }
            if (hasAttachment) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(model.attachmentDisplayName ?: "Attachment selected", Modifier.weight(1f).padding(start = 8.dp),
                        style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    TextButton(onClick = { model.selectAttachment(null) }, enabled = !model.busy) { Text("Remove") }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box {
                    IconButton(onClick = { showActions = !showActions }, enabled = !model.busy) {
                        Icon(
                            if (showActions) Icons.Outlined.Close else Icons.Outlined.Add,
                            contentDescription = if (showActions) "Close composer actions" else "Composer actions",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    DropdownMenu(expanded = showActions, onDismissRequest = { showActions = false }) {
                        DropdownMenuItem(text = { Text("Document") }, enabled = canAttach, onClick = {
                            showActions = false
                            picker.launch(arrayOf("application/*", "text/*"))
                        })
                        DropdownMenuItem(text = { Text("Photos & videos") }, enabled = canAttach, onClick = {
                            showActions = false
                            picker.launch(arrayOf("image/*", "video/*"))
                        })
                        DropdownMenuItem(text = { Text("Camera") }, enabled = canAttach, onClick = {
                            showActions = false
                            cameraError = null
                            try {
                                val directory = File(context.cacheDir, "chat-camera").apply { mkdirs() }
                                val photo = File.createTempFile("photo-", ".jpg", directory)
                                pendingPhoto = photo.path
                                camera.launch(FileProvider.getUriForFile(context, "${context.packageName}.chat-camera", photo))
                            } catch (_: android.content.ActivityNotFoundException) {
                                pendingPhoto?.let { File(it).delete() }
                                pendingPhoto = null
                                cameraError = "No camera app is available."
                            } catch (_: java.io.IOException) {
                                cameraError = "Could not prepare a photo attachment."
                            }
                        })
                        DropdownMenuItem(text = { Text("Audio") }, enabled = canAttach, onClick = {
                            showActions = false
                            picker.launch(arrayOf("audio/*"))
                        })
                        DropdownMenuItem(text = { Text("Location") }, onClick = {
                            showActions = false
                            choosePlace = true
                        })
                        DropdownMenuItem(text = { Text("Poll") }, onClick = {
                            showActions = false
                            if (!model.draft.startsWith("Poll: ")) model.updateDraft("Poll: " + model.draft)
                            focusPoll = true
                        })
                        DropdownMenuItem(text = { Text("Event / Plan") }, enabled = !model.offline, onClick = {
                            showActions = false
                            model.startPlanEditor()
                        })
                    }
                }
                val textStyle = MaterialTheme.typography.bodyLarge
                val placeholder = when {
                    hasAttachment -> "Caption"
                    model.conversation?.channel == true -> "Message #${model.conversation?.name.orEmpty()}"
                    else -> "Message @${model.conversation?.name.orEmpty()}"
                }
                BasicTextField(
                    value = model.draft,
                    onValueChange = model::updateDraft,
                    enabled = !model.busy,
                    maxLines = 4,
                    textStyle = textStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(OcAccentHover),
                    modifier = Modifier.weight(1f).focusRequester(focus)
                        .onFocusChanged { inputFocused = it.isFocused }
                        .semantics { contentDescription = if (hasAttachment) "Caption" else "Message" },
                    decorationBox = { field ->
                        Box(Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.CenterStart) {
                            if (model.draft.isEmpty()) {
                                Text(placeholder, style = textStyle, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            field()
                        }
                    },
                )
                IconButton(
                    onClick = model::sendMessage,
                    enabled = !model.busy && !model.offline && size <= 4096 && (hasAttachment || size > 0),
                    colors = IconButtonDefaults.iconButtonColors(contentColor = OcAccentHover),
                ) { Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Send") }
            }
            if (size > 4096) {
                Text("Message is too long", Modifier.padding(start = 52.dp, bottom = 6.dp),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun ChatHistory(model: AuthViewModel, modifier: Modifier) {
    val history = model.history
    var downloadId by rememberSaveable { mutableStateOf<String?>(null) }
    val saveFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val id = downloadId
        downloadId = null
        if (uri != null && id != null) model.saveAttachment(id, uri)
    }
    var selectedMessage by remember { mutableStateOf<ChatMessage?>(null) }
    val clipboard = LocalClipboardManager.current
    selectedMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { selectedMessage = null },
            title = { Text("Message options") },
            text = {
                Column {
                    TextButton(onClick = {
                        clipboard.setText(AnnotatedString(readableMessage(message.content)))
                        selectedMessage = null
                    }, enabled = message.content.isNotBlank()) { Text("Copy") }
                    TextButton(onClick = {
                        selectedMessage = null
                        model.deleteMessage(message, forEveryone = false)
                    }) { Text("Delete for me") }
                    if (message.mine) {
                        TextButton(onClick = {
                            selectedMessage = null
                            model.deleteMessage(message, forEveryone = true)
                        }) { Text("Delete for everyone") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { selectedMessage = null }) { Text("Cancel") } },
        )
    }
    val timeline = remember(history, model.conversationPlans) {
        val messages = history?.messages.orEmpty().map(TimelineItem::Message)
        val plans = model.conversationPlans.map(TimelineItem::Event)
        (messages + plans).sortedByDescending {
            runCatching { Instant.parse(it.createdAt) }.getOrElse { Instant.EPOCH }
        }
    }
    if (timeline.isEmpty() && !model.busy && model.notice == null) {
        Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text("No messages yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    val listState = rememberLazyListState()
    LaunchedEffect(listState, model) {
        snapshotFlow {
            val status = model.connectionStatus
            val selected = model.conversation
            val ids = if (!model.canReportReads || selected == null || (selected.channel && status != "Live")) {
                emptyList()
            } else {
                val visible = listState.layoutInfo.visibleItemsInfo.mapNotNull { it.key as? String }.toSet()
                model.history?.messages.orEmpty().filter {
                    !it.mine && it.receipt != MessageReceipt.Read && it.id in visible
                }.map { it.id }
            }
            status to ids
        }.collect { (_, ids) -> model.reportVisible(ids) }
    }
    val newest = timeline.firstOrNull()?.key
    LaunchedEffect(newest) {
        if (newest != null && listState.firstVisibleItemIndex <= 1) listState.scrollToItem(0)
    }
    LazyColumn(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp),
        state = listState,
        contentPadding = PaddingValues(vertical = 10.dp),
        reverseLayout = true,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(timeline, key = { it.key }) { item ->
            if (item is TimelineItem.Event) {
                val countRevision = model.timelinePlanCountRevisions[item.plan.id] ?: 0
                LaunchedEffect(item.plan.id, countRevision, model.connectionStatus) {
                    model.loadTimelinePlanCounts(item.plan.id, countRevision)
                }
                PlanCard(item.plan, !model.busy, model.timelinePlanCounts[item.plan.id]) {
                    model.openPlan(item.plan.id)
                }
                return@items
            }
            val message = (item as TimelineItem.Message).message
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = if (message.mine) Arrangement.End else Arrangement.Start,
            ) {
                Surface(
                    color = if (message.mine) OcBubbleOutgoing else OcBubbleIncoming,
                    shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp,
                        bottomStart = if (message.mine) 8.dp else 2.dp,
                        bottomEnd = if (message.mine) 2.dp else 8.dp),
                    contentColor = if (message.mine) Color.White else MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(1.dp, if (message.mine) OcBubbleOutgoingBorder else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.widthIn(max = 320.dp).combinedClickable(
                        enabled = !model.busy && !model.chatAccessDenied,
                        onLongClickLabel = "Message options",
                        onLongClick = { selectedMessage = message },
                        onClick = {},
                    ),
                ) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        message.sender?.takeIf { it.isNotBlank() && !message.mine && model.conversation?.channel == true }?.let {
                            Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        if (message.content.isNotBlank()) {
                            val body = remember(message.content) {
                                val content = message.content
                                buildAnnotatedString {
                                    append(readableMessage(content))
                                    val styles = TextLinkStyles(style = SpanStyle(textDecoration = TextDecoration.Underline))
                                    for (range in sharedLinkRanges(content)) {
                                        addLink(LinkAnnotation.Url(content.substring(range), styles), range.first, range.last + 1)
                                    }
                                }
                            }
                            Text(body)
                        }
                        sharedLinks(message.content).firstOrNull(::isMapLink)?.let { SharedLink(it) }
                        message.attachment?.let { attachment ->
                            Text(attachment.name, style = MaterialTheme.typography.bodyMedium)
                            Row {
                                if (attachment.canPreview) {
                                    TextButton(enabled = !model.busy, onClick = { model.previewAttachment(message) }) {
                                        Text("Preview")
                                    }
                                }
                                TextButton(enabled = !model.busy, onClick = {
                                    downloadId = message.id
                                    saveFile.launch(attachment.name)
                                }) { Text("Save") }
                            }
                        }
                        if (message.mine && model.conversation?.channel == false) {
                            Text(
                                when (message.receipt) {
                                    MessageReceipt.Sent -> "Sent"
                                    MessageReceipt.Delivered -> "Delivered"
                                    MessageReceipt.Read -> "Read"
                                },
                                modifier = Modifier.align(Alignment.End),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (message.receipt == MessageReceipt.Read) Color.White else Color.White.copy(alpha = .85f),
                            )
                        }
                    }
                }
            }
        }
        if (history?.olderCursor != null) {
            item {
                TextButton(onClick = model::loadOlder, enabled = !model.busy) { Text("Load older messages") }
            }
        }
    }
}

private sealed interface TimelineItem {
    val key: String
    val createdAt: String

    data class Message(val message: ChatMessage) : TimelineItem {
        override val key get() = message.id
        override val createdAt get() = message.createdAt
    }

    data class Event(val plan: Plan) : TimelineItem {
        override val key get() = "plan:${plan.id}"
        override val createdAt get() = plan.createdAt
    }
}

@Composable
private fun AttachmentPreview(model: AuthViewModel) {
    model.attachmentPreview?.let { (name, bitmap) ->
        AlertDialog(
            onDismissRequest = model::closePreview,
            title = { Text(name) },
            text = {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = name,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp),
                    contentScale = ContentScale.Fit,
                )
            },
            confirmButton = { TextButton(onClick = model::closePreview) { Text("Close") } },
        )
    }
}


private fun readableMessage(content: String): String =
    if (isSharedAudioMessage(content)) parseJam(content)?.name ?: "Shared audio" else content
