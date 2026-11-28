package com.onechat.app.connect

import android.Manifest
import android.os.Build
import android.content.pm.PackageManager

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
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
import com.onechat.app.jam.JamMiniPlayer
import com.onechat.app.jam.JamScreen
import com.onechat.app.jam.JamState
import com.onechat.app.jam.parseJam
import com.onechat.app.jam.rememberJam
import com.onechat.app.plans.Plan
import com.onechat.app.plans.PlanCard
import com.onechat.app.plans.PlanDialogs
import com.onechat.app.plans.PlansCalendar
import com.onechat.app.plans.planTime
import com.onechat.app.ui.theme.OcBgSidebar
import com.onechat.app.ui.theme.OnechatNotice
import com.onechat.app.ui.theme.OcBubbleIncoming
import com.onechat.app.ui.theme.OcBubbleOutgoing
import java.time.Instant

@Composable
internal fun ConnectScreen(model: AuthViewModel, account: String) {
    val context = LocalContext.current
    val askNotificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) model.setNotifications(true) else model.notificationPermissionDenied()
    }
    val jam = rememberJam(model.account?.id.orEmpty())
    var createChannel by rememberSaveable { mutableStateOf(false) }
    var showFriendRequests by rememberSaveable { mutableStateOf(false) }
    var showAccount by rememberSaveable { mutableStateOf(false) }
    var friendToRemove by remember { mutableStateOf<Conversation?>(null) }
    val screenState = rememberSaveableStateHolder()
    var conversationActions by remember { mutableStateOf(false) }
    val conversation = model.conversation

    LaunchedEffect(account) {
        if (model.conversation == null) model.refreshHome()
    }

    BackHandler(enabled = conversation != null) { model.closeConversation() }

    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (conversation != null) {
                TextButton(onClick = model::closeConversation, enabled = !model.busy) { Text("Back") }
            }
            Text(
                text = conversation?.name ?: "Onechat",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f).semantics { heading() },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (conversation != null) {
                Box {
                    TextButton(onClick = { conversationActions = true }, enabled = !model.busy && !model.chatAccessDenied) {
                        Text("Options")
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
                TextButton(onClick = model::refreshHome, enabled = !model.busy && model.tab != ConnectTab.Jam) { Text("Refresh") }
                TextButton(onClick = { showAccount = true }, enabled = !model.busy) { Text("Account") }
            }
        }
        HorizontalDivider()
        if (model.offline) OnechatNotice(
            "Offline · showing saved conversations",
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
            Text(
                model.connectionStatus,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            Box(Modifier.weight(1f)) {
                screenState.SaveableStateProvider(conversation.key) {
                    ChatHistory(model, jam, Modifier.fillMaxSize())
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
                TextButton(
                    onClick = model::startPlanEditor,
                    enabled = !model.busy,
                    modifier = Modifier.padding(horizontal = 12.dp),
                ) { Text("Create plan") }
                jam.activeTrack?.let { track ->
                    TextButton(
                        onClick = { model.shareJam(track.share()) },
                        enabled = !model.busy && !model.offline,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    ) { Text("Share Jam") }
                }
                MessageComposer(model)
                JamMiniPlayer(jam)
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
                ConnectTab.Jam -> JamScreen(jam, Modifier.weight(1f))
                else -> Box(Modifier.weight(1f)) {
                    screenState.SaveableStateProvider(model.tab.name) {
                        HomeList(model, Modifier.fillMaxSize()) { friendToRemove = it }
                    }
                }
            }
            JamMiniPlayer(jam)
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
                    Text("Signed in as $account")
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
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showAccount = false
                    jam.stop()
                    model.signOut()
                }) { Text("Sign out") }
            },
            dismissButton = { TextButton(onClick = { showAccount = false }) { Text("Close") } },
        )
    }
}

@Composable
private fun OnechatNavigation(selected: ConnectTab, enabled: Boolean, onSelect: (ConnectTab) -> Unit) {
    Surface(color = OcBgSidebar) {
        Row(Modifier.fillMaxWidth().selectableGroup().padding(horizontal = 4.dp, vertical = 4.dp)) {
            for (tab in ConnectTab.entries) {
                val active = selected == tab
                Surface(
                    color = if (active) MaterialTheme.colorScheme.secondaryContainer else OcBgSidebar,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.weight(1f).padding(horizontal = 2.dp),
                ) {
                    Box(
                        Modifier.defaultMinSize(minHeight = 48.dp)
                            .selectable(selected = active, enabled = enabled, role = Role.Tab, onClick = { onSelect(tab) })
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            tab.title,
                            color = if (active) MaterialTheme.colorScheme.onSecondaryContainer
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

@Composable
private fun HomeList(model: AuthViewModel, modifier: Modifier, onRemoveFriend: (Conversation) -> Unit) {
    if (model.conversations.isEmpty() && model.busy) {
        Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text("Loading conversations…", modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        return
    }
    if (model.conversations.isEmpty() && !model.busy && model.notice == null) {
        Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(
                when (model.tab) {
                    ConnectTab.Chats -> "No conversations yet"
                    ConnectTab.Channels -> "No channels yet"
                    ConnectTab.Friends -> "No friends yet"
                    ConnectTab.Plans -> "No plans yet"
                    ConnectTab.Jam -> "No tracks yet"
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    LazyColumn(modifier.fillMaxWidth()) {
        items(model.conversations, key = { it.key }) { conversation ->
            ListItem(
                headlineContent = { Text(conversation.name) },
                supportingContent = {
                    val preview = conversation.preview?.let {
                        parseJam(it)?.name ?: if (it.startsWith("[onechat:jam]")) "Shared Jam" else it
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
                                Text("${conversation.unread} unread", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                },
                modifier = Modifier.clickable(enabled = !model.busy) { model.openConversation(conversation) },
            )
            HorizontalDivider()
        }
    }
}

@Composable
private fun MessageComposer(model: AuthViewModel) {
    var choosePlace by rememberSaveable(model.conversation?.key) { mutableStateOf(false) }
    if (choosePlace) PlacePicker(onDismiss = { choosePlace = false }) { place ->
        choosePlace = false
        model.updateDraft(listOf(place, model.draft.trim()).filter(String::isNotBlank).joinToString("\n"))
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) model.selectAttachment(uri)
    }
    val size = model.draft.trim().toByteArray().size
    val hasAttachment = model.attachmentDraft != null
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
            if (hasAttachment) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        model.attachmentDisplayName ?: "Attachment selected",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    TextButton(onClick = { model.selectAttachment(null) }, enabled = !model.busy) { Text("Remove") }
                }
            }
            OutlinedTextField(
                value = model.draft,
                onValueChange = model::updateDraft,
                label = { Text(if (hasAttachment) "Caption" else "Message") },
                supportingText = if (size > 4096) ({ Text("Message is too long") }) else null,
                isError = size > 4096,
                enabled = !model.busy,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { picker.launch("*/*") }, enabled = !model.busy && !model.offline && size <= 4096) {
                        Text("Attach")
                    }
                    TextButton(onClick = { choosePlace = true }, enabled = !model.busy) { Text("Share place") }
                }
                Button(onClick = model::sendMessage,
                    enabled = !model.busy && !model.offline && size <= 4096 && (hasAttachment || size > 0)) {
                    Text("Send")
                }
            }
        }
    }
}

@Composable
private fun ChatHistory(model: AuthViewModel, jam: JamState, modifier: Modifier) {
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
                        clipboard.setText(AnnotatedString(message.content))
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
            if (model.connectionStatus != "Live" || model.offline || model.conversation == null) {
                emptyList()
            } else {
                val visible = listState.layoutInfo.visibleItemsInfo.mapNotNull { it.key as? String }.toSet()
                model.history?.messages.orEmpty().filter {
                    !it.mine && it.receipt != MessageReceipt.Read && it.id in visible
                }.map { it.id }
            }
        }.collect { model.reportVisible(it) }
    }
    val newest = timeline.firstOrNull()?.key
    LaunchedEffect(newest) {
        if (newest != null && listState.firstVisibleItemIndex <= 1) listState.scrollToItem(0)
    }
    LazyColumn(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp),
        state = listState,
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
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.widthIn(max = 320.dp).combinedClickable(
                        enabled = !model.busy && !model.chatAccessDenied,
                        onLongClickLabel = "Message options",
                        onLongClick = { selectedMessage = message },
                        onClick = {},
                    ),
                ) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        message.sender?.takeIf { it.isNotBlank() }?.let {
                            Text(it, style = MaterialTheme.typography.labelMedium)
                        }
                        val track = remember(message.content) { parseJam(message.content) }
                        if (track != null) {
                            Text(track.name, style = MaterialTheme.typography.titleSmall)
                            if (track.artist.isNotBlank()) Text(track.artist)
                            TextButton(onClick = { jam.play(track) }, enabled = jam.player != null) { Text("Tune in") }
                        } else {
                            if (message.content.isNotBlank()) Text(message.content)
                            sharedLinks(message.content).firstOrNull(::isMapLink)?.let { SharedLink(it) }
                        }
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
                                color = if (message.receipt == MessageReceipt.Read) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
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
