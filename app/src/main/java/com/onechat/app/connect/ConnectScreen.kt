package com.onechat.app.connect

import android.text.format.DateUtils
import com.onechat.app.ui.theme.onechatFieldColors
import android.Manifest
import android.os.Build
import android.os.SystemClock
import android.net.Uri
import androidx.core.content.FileProvider
import android.content.pm.PackageManager

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Badge
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.FilledIconButton
import com.onechat.app.ui.theme.OnechatDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.onechat.app.BuildConfig
import com.onechat.app.R
import com.onechat.app.auth.AuthViewModel
import com.onechat.app.jam.parseJam
import com.onechat.app.plans.Plan
import com.onechat.app.plans.PlanCard
import com.onechat.app.plans.PlanDialogs
import com.onechat.app.plans.PlansCalendar
import com.onechat.app.plans.planTime
import com.onechat.app.ui.theme.OcBgInput
import com.onechat.app.ui.theme.OcAccent
import com.onechat.app.ui.theme.OcAccentHover
import com.onechat.app.ui.theme.OcBubbleOutgoingBorder
import com.onechat.app.ui.theme.OcOnline
import com.onechat.app.ui.theme.OnechatAvatar
import com.onechat.app.ui.theme.OnechatMark
import com.onechat.app.ui.theme.OnechatNotice
import com.onechat.app.ui.theme.OcBubbleIncoming
import com.onechat.app.ui.theme.OcBubbleOutgoing
import java.time.Instant
import java.io.File
import kotlin.math.abs
import kotlin.math.sqrt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
    val conversation = model.conversation

    LaunchedEffect(account) {
        snapshotFlow { model.busy }.first { !it }
        if (model.conversation == null) model.refreshHome()
    }

    var confirmDiscardEdit by remember(conversation?.key) { mutableStateOf<Boolean?>(null) }
    fun dismissMessageAction(leaveChat: Boolean = false) {
        if (model.busy) return
        if (BuildConfig.MESSAGE_ACTIONS_ENABLED && model.editHasChanges) confirmDiscardEdit = leaveChat
        else if (leaveChat) model.closeConversation()
        else model.clearMessageAction()
    }
    BackHandler(enabled = conversation != null) {
        if (BuildConfig.MESSAGE_ACTIONS_ENABLED && (model.editTarget != null || model.replyTarget != null)) {
            dismissMessageAction()
        } else model.closeConversation()
    }
    confirmDiscardEdit?.let { leaveChat ->
        OnechatDialog(
            onDismissRequest = { confirmDiscardEdit = null },
            title = { Text("Discard message edit?") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDiscardEdit = null
                    if (leaveChat) model.closeConversation() else model.clearMessageAction()
                }) { Text("Discard") }
            },
            dismissButton = { TextButton(onClick = { confirmDiscardEdit = null }) { Text("Keep editing") } },
        )
    }

    val chatBackground = if (conversation != null) Modifier.background(Color.Black) else Modifier
    Column(Modifier.fillMaxSize().then(chatBackground).safeDrawingPadding()) {
        if (conversation != null) {
            ChatHeader(model, conversation) { dismissMessageAction(leaveChat = true) }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OnechatMark()
                Column(Modifier.weight(1f)) {
                    Text("Onechat", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(model.tab.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
                }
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
            Box(Modifier.weight(1f)) {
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
                Box(Modifier.fillMaxWidth()) {
                    key(conversation.key) { MessageComposer(model) { dismissMessageAction() } }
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
        OnechatDialog(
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
        OnechatDialog(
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
private fun ChatHeader(model: AuthViewModel, conversation: Conversation, onBack: () -> Unit) {
    val context = LocalContext.current
    var actionsOpen by remember(conversation.key) { mutableStateOf(false) }
    val canOpenDetails = !model.busy && !model.chatAccessDenied
    val presence = model.peerPresence
    val status = if (conversation.channel) {
        if (model.offline) "Offline" else model.connectionStatus
    } else when (presence?.online) {
        true -> "Online"
        false -> presence.lastActiveAt?.let {
            val time = DateUtils.formatDateTime(
                context, it.toEpochMilli(), DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME,
            )
            "Offline · Last active $time"
        } ?: "Offline"
        null -> "Presence unavailable"
    }
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IconButton(onClick = onBack, enabled = !model.busy) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
        }
        Row(
            Modifier.weight(1f).clip(MaterialTheme.shapes.medium)
                .clickable(enabled = canOpenDetails, onClickLabel = "Open conversation details", onClick = model::openConversationDetails)
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            Box {
                OnechatAvatar(conversation.name, conversation.channel, 40.dp)
                if (!conversation.channel && presence?.online != null) {
                    val color = if (presence.online) OcOnline else MaterialTheme.colorScheme.outline
                    Box(Modifier.align(Alignment.BottomEnd).size(11.dp).background(color, CircleShape)
                        .border(2.dp, Color.Black, CircleShape))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    conversation.name, style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() }, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Box {
            FilledTonalIconButton(onClick = { actionsOpen = true }, enabled = canOpenDetails, shape = MaterialTheme.shapes.medium) {
                Icon(Icons.Outlined.MoreVert, contentDescription = "Conversation options")
            }
            DropdownMenu(expanded = actionsOpen, onDismissRequest = { actionsOpen = false }) {
                DropdownMenuItem(text = { Text("Conversation details") }, onClick = {
                    actionsOpen = false
                    model.openConversationDetails()
                })
                DropdownMenuItem(text = { Text("Refresh conversation") }, leadingIcon = {
                    Icon(Icons.Outlined.Refresh, contentDescription = null)
                }, onClick = {
                    actionsOpen = false
                    model.refreshHistory()
                })
            }
        }
    }
}

@Composable
private fun OnechatNavigation(selected: ConnectTab, enabled: Boolean, onSelect: (ConnectTab) -> Unit) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        windowInsets = WindowInsets(0, 0, 0, 0),
    ) {
        for (tab in ConnectTab.entries) {
            NavigationBarItem(
                selected = selected == tab,
                enabled = enabled,
                onClick = { onSelect(tab) },
                icon = {
                    Icon(
                        when (tab) {
                            ConnectTab.Chats -> Icons.Outlined.Email
                            ConnectTab.Channels -> Icons.AutoMirrored.Outlined.List
                            ConnectTab.Friends -> Icons.Outlined.Person
                            ConnectTab.Plans -> Icons.Outlined.DateRange
                        },
                        contentDescription = null,
                    )
                },
                label = { Text(tab.title) },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                ),
            )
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
        modifier.fillMaxWidth(),
        state = listState,
    ) {
        items(model.conversations, key = { it.key }) { conversation ->
            Surface(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.large,
            ) {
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
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                conversation.lastMessageAt?.let {
                                    Text(planTime(it), style = MaterialTheme.typography.labelSmall)
                                }
                                val unread = conversation.unread ?: 0
                                if (unread > 0) {
                                    Badge(
                                        modifier = Modifier.semantics { contentDescription = "$unread unread messages" },
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ) {
                                        Text(if (unread > 99) "99+" else unread.toString())
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier.clickable(enabled = !model.busy) { model.openConversation(conversation) },
                )
            }
        }
    }
}

@Composable
private fun MessageComposer(model: AuthViewModel, onClearMessageAction: () -> Unit) {
    val context = LocalContext.current
    val messageFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var composerError by remember { mutableStateOf<String?>(null) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val chatKey = model.conversation?.key
    var recording by remember { mutableStateOf<VoiceRecording?>(null) }

    var recordingLocked by remember { mutableStateOf(false) }
    var discardVoice by remember { mutableStateOf(false) }

    fun startRecording(locked: Boolean) {
        if (recording != null || !lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) ||
            model.conversation?.key != chatKey || model.busy || model.offline ||
            model.chatAccessDenied || model.attachmentDraft != null || model.draft.isNotBlank()
        ) return
        composerError = null
        recordingLocked = locked
        discardVoice = false
        keyboard?.hide()
        recording = runCatching { VoiceRecording.start(context) }.getOrElse {
            composerError = "Could not start recording."
            null
        }
    }

    fun stopRecording(keep: Boolean): Boolean {
        val active = recording ?: return false
        recording = null
        val keepForChat = keep && model.conversation?.key == chatKey
        val file = active.finish(keepForChat)
        if (file != null) return model.selectVoiceRecording(file)
        if (keepForChat) composerError = "Could not save the recording. Try recording again."
        return false
    }

    val microphonePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        composerError = if (granted) "Hold the microphone to start recording."
            else "Microphone permission is needed to record voice messages."
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) stopRecording(keep = false)
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            stopRecording(keep = false)
        }
    }
    var elapsedSeconds by remember(recording) { mutableStateOf(0) }
    var recordingLevels by remember(recording) { mutableStateOf(List(24) { 0f }) }
    LaunchedEffect(recording) {
        val active = recording ?: return@LaunchedEffect
        val startedAt = SystemClock.elapsedRealtime()
        withTimeoutOrNull(5 * 60_000L) {
            while (recording === active) {
                val peak = active.peakAmplitude().coerceIn(0, 32_767)
                val level = (2 * sqrt(peak / 32_767f)).coerceAtMost(1f)
                recordingLevels = recordingLevels.drop(1) + level
                elapsedSeconds = ((SystemClock.elapsedRealtime() - startedAt) / 1_000).toInt()
                delay(100)
            }
        }
        if (recording === active) stopRecording(keep = true)
    }
    BackHandler(enabled = recording != null) { stopRecording(keep = false) }
    var showActions by remember { mutableStateOf(false) }
    var showEmoji by remember { mutableStateOf(false) }
    val messageAction = model.editTarget ?: model.replyTarget
    LaunchedEffect(messageAction?.id, model.editTarget != null, recording == null) {
        if (messageAction != null && recording == null) {
            showActions = false
            messageFocus.requestFocus()
            keyboard?.show()
        }
    }
    var showPollEditor by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = showActions) { showActions = false }
    if (showPollEditor) {
        ChatPollEditor(model) {
            showPollEditor = false
            model.clearNotice()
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
    val photos = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            model.selectAttachment(uri)
            showActions = false
        }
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
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val editingCaption = BuildConfig.MESSAGE_ACTIONS_ENABLED && model.editTarget?.attachment != null
    var confirmDeleteEdit by remember(model.editTarget?.id) { mutableStateOf(false) }
    if (confirmDeleteEdit) model.editTarget?.let { message ->
        OnechatDialog(
            onDismissRequest = { confirmDeleteEdit = false },
            title = { Text("Delete this message for everyone?") },
            confirmButton = {
                TextButton(enabled = !model.busy, onClick = {
                    confirmDeleteEdit = false
                    model.deleteMessage(message, forEveryone = true)
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteEdit = false }) { Text("Cancel") } },
        )
    }
    val showSend = model.draft.isNotEmpty() || hasAttachment || model.editTarget != null
    val layoutDirection = LocalLayoutDirection.current
    val canHoldMic by rememberUpdatedState(!showSend && !model.busy && !model.offline)
    fun beginMic(locked: Boolean) {
        showActions = false
        showEmoji = false
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startRecording(locked)
        } else {
            microphonePermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    val composerOutline by animateColorAsState(
        if (inputFocused && recording == null) MaterialTheme.colorScheme.primary.copy(alpha = .65f)
        else MaterialTheme.colorScheme.outlineVariant,
        label = "Composer focus",
    )
    Column {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 4.dp, end = 12.dp, bottom = 12.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = OcBgInput,
            border = BorderStroke(1.dp, composerOutline),
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp)) {
                composerError?.let {
                    OnechatNotice(it, modifier = Modifier.padding(horizontal = 12.dp))
                }
                if (messageAction != null && recording == null) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (BuildConfig.MESSAGE_ACTIONS_ENABLED && model.replyTarget?.attachment?.canPreview == true) {
                            val thumbnail by produceState<android.graphics.Bitmap?>(null, messageAction.id) {
                                value = withContext(Dispatchers.IO) {
                                    try { model.replyThumbnail(messageAction.id) }
                                    catch (_: java.io.IOException) { null }
                                }
                            }
                            thumbnail?.let {
                                Image(it.asImageBitmap(), contentDescription = null,
                                    modifier = Modifier.padding(end = 8.dp).size(36.dp).clip(MaterialTheme.shapes.small),
                                    contentScale = ContentScale.Crop)
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (model.editTarget != null) "Editing message"
                                else if (messageAction.mine) "Replying to You" else "Replying to ${messageAction.sender ?: model.conversation?.name ?: "message"}",
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Text(
                                if (model.editTarget != null) messageAction.content.ifBlank { "Caption" } else messageAction.quoteText(),
                                maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        IconButton(onClick = onClearMessageAction, enabled = !model.busy) {
                            Icon(Icons.Outlined.Close, contentDescription = "Cancel reply or edit")
                        }
                    }
                }
                if (hasAttachment) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(model.attachmentDisplayName ?: "Attachment selected", Modifier.weight(1f).padding(start = 8.dp),
                            style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        TextButton(onClick = { model.selectAttachment(null) }, enabled = !model.busy) { Text("Remove") }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().pointerInput(chatKey, layoutDirection) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            val micWidth = 48.dp.toPx()
                            val inMic = if (layoutDirection == LayoutDirection.Ltr) {
                                down.position.x >= this.size.width - micWidth
                            } else down.position.x <= micWidth
                            if (!inMic || !canHoldMic || recording != null) return@awaitEachGesture
                            down.consume()
                            beginMic(locked = false)
                            val active = recording ?: return@awaitEachGesture
                            val startedAt = SystemClock.uptimeMillis()
                            var keepRecording = false
                            var verticalDrag = 0f
                            var horizontalDrag = 0f
                            try {
                                while (recording === active && !recordingLocked) {
                                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                    if (change.isConsumed) break
                                    if (!change.pressed) {
                                        keepRecording = !discardVoice && change.uptimeMillis - startedAt >= 2_000L
                                        break
                                    }
                                    verticalDrag += change.position.y - change.previousPosition.y
                                    horizontalDrag += change.position.x - change.previousPosition.x
                                    discardVoice = horizontalDrag <= -56.dp.toPx()
                                    if (!discardVoice && verticalDrag <= -52.dp.toPx()) recordingLocked = true
                                    change.consume()
                                }
                            } finally {
                                if (recording === active && !recordingLocked) stopRecording(keep = keepRecording)
                            }
                        }
                    },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (recording != null) {
                        val discardBackground by animateColorAsState(
                            if (discardVoice) MaterialTheme.colorScheme.error else Color.Transparent,
                            label = "Discard recording",
                        )
                        FilledIconButton(
                            onClick = { stopRecording(keep = false) },
                            shape = MaterialTheme.shapes.medium,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = discardBackground,
                                contentColor = if (discardVoice) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        ) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Discard recording", modifier = Modifier.size(20.dp))
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(Modifier.size(7.dp).background(MaterialTheme.colorScheme.error, CircleShape))
                            if (recordingLocked) Icon(
                                Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                "${elapsedSeconds / 60}:${(elapsedSeconds % 60).toString().padStart(2, '0')}",
                                Modifier.semantics {
                                    contentDescription = if (recordingLocked) "Hands-free recording, $elapsedSeconds seconds"
                                        else "Recording, $elapsedSeconds seconds. Swipe up to lock."
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            )
                        }
                        val waveformColor by animateColorAsState(
                            if (discardVoice) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            label = "Recording waveform",
                        )
                        Canvas(Modifier.weight(1f).padding(horizontal = 4.dp).height(22.dp)) {
                            val spacing = this.size.width / recordingLevels.size
                            val width = spacing * .38f
                            recordingLevels.forEachIndexed { index, level ->
                                val height = (this.size.height * level).coerceAtLeast(2.dp.toPx())
                                drawRoundRect(
                                    color = waveformColor,
                                    topLeft = Offset(index * spacing + (spacing - width) / 2, (this.size.height - height) / 2),
                                    size = Size(width, height),
                                    cornerRadius = CornerRadius(width / 2),
                                )
                            }
                        }
                        ComposerSendButton(
                            label = "Send voice message",
                            enabled = !discardVoice && !model.busy && !model.offline,
                        ) {
                            if (stopRecording(keep = true)) model.sendMessage()
                        }
                    } else {
                        IconButton(
                            onClick = {
                                if (!showActions) {
                                    showEmoji = false
                                    focusManager.clearFocus()
                                    keyboard?.hide()
                                }
                                showActions = !showActions
                            },
                            enabled = !model.busy && model.editTarget == null,
                        ) {
                            Icon(
                                if (showActions) Icons.Outlined.Close else Icons.Outlined.Add,
                                contentDescription = if (showActions) "Close composer actions" else "Composer actions",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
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
                            modifier = Modifier.weight(1f).focusRequester(messageFocus)
                                .onFocusChanged {
                                    inputFocused = it.isFocused
                                    if (it.isFocused) showActions = false
                                }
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
                            onClick = {
                                showActions = false
                                showEmoji = !showEmoji
                                messageFocus.requestFocus()
                                keyboard?.show()
                            },
                            enabled = !model.busy,
                        ) {
                            Icon(Icons.Outlined.Face, contentDescription = "Emoji", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (showSend) {
                            val savingEdit = BuildConfig.MESSAGE_ACTIONS_ENABLED && model.editTarget != null
                            ComposerSendButton(
                                label = if (model.editTarget != null) "Save edit" else "Send",
                                enabled = !model.busy && canAttach && (hasAttachment || size > 0 || editingCaption),
                                saveEdit = savingEdit,
                                onClick = model::sendMessage,
                            )
                        } else {
                            Box(
                                Modifier.size(48.dp).semantics {
                                    contentDescription = "Hold to record voice message. Swipe up to lock."
                                    if (canHoldMic) onClick(label = "Start hands-free recording") {
                                        beginMic(locked = true)
                                        true
                                    }
                                },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(painterResource(R.drawable.ic_mic), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                if (showEmoji && recording == null) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp)) {
                        for (emoji in listOf("😀", "😂", "❤️", "👍", "🎉", "🙌", "🙏", "🔥")) {
                            TextButton(enabled = !model.busy, onClick = { model.updateDraft(model.draft + emoji) }) { Text(emoji) }
                        }
                    }
                }
                if (BuildConfig.MESSAGE_ACTIONS_ENABLED && model.editTarget != null && size == 0 && !editingCaption) {
                    TextButton(enabled = !model.busy && !model.offline, onClick = { confirmDeleteEdit = true }) {
                        Text("Delete message")
                    }
                }
                if (size > 4096) {
                    Text("Message is too long", Modifier.padding(start = 52.dp, bottom = 6.dp),
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
            }
        }
        AnimatedVisibility(
            visible = showActions && !keyboardVisible,
            enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut(),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(Modifier.padding(start = 12.dp, top = 8.dp, end = 12.dp)) {
                    AttachmentGallery(
                        enabled = !model.busy && canAttach,
                        onBrowse = {
                            photos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        },
                        onCamera = {
                            showActions = false
                            composerError = null
                            try {
                                val directory = File(context.cacheDir, "chat-camera").apply { mkdirs() }
                                val photo = File.createTempFile("photo-", ".jpg", directory)
                                pendingPhoto = photo.path
                                camera.launch(FileProvider.getUriForFile(context, "${context.packageName}.chat-camera", photo))
                            } catch (_: android.content.ActivityNotFoundException) {
                                pendingPhoto?.let { File(it).delete() }
                                pendingPhoto = null
                                composerError = "No camera app is available."
                            } catch (_: java.io.IOException) {
                                composerError = "Could not prepare a photo attachment."
                            }
                        },
                        onSelect = { uri ->
                            model.selectAttachment(uri)
                            showActions = false
                        },
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        TextButton(enabled = !model.busy && canAttach, onClick = {
                            showActions = false
                            picker.launch(arrayOf("audio/*"))
                        }) { Text("Audio") }
                        TextButton(enabled = !model.busy, onClick = {
                            showActions = false
                            choosePlace = true
                        }) { Text("Location") }
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 8.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.large)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        AttachmentBarButton(
                            "Photos", painterResource(android.R.drawable.ic_menu_gallery),
                            Modifier.weight(1f), selectedAction = true, enabled = !model.busy && canAttach,
                        ) {
                            photos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        }
                        AttachmentBarButton(
                            "Plan", rememberVectorPainter(Icons.Outlined.DateRange),
                            Modifier.weight(1f), enabled = !model.busy && !model.offline,
                        ) {
                            showActions = false
                            model.startNewPlan()
                        }
                        AttachmentBarButton(
                            "Poll", rememberVectorPainter(Icons.AutoMirrored.Outlined.List),
                            Modifier.weight(1f), enabled = !model.busy && !model.offline,
                        ) {
                            showActions = false
                            model.clearNotice()
                            showPollEditor = true
                        }
                        AttachmentBarButton(
                            "Files", painterResource(android.R.drawable.ic_menu_agenda),
                            Modifier.weight(1f), enabled = !model.busy && canAttach,
                        ) {
                            showActions = false
                            picker.launch(arrayOf("*/*"))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComposerSendButton(label: String, enabled: Boolean, saveEdit: Boolean = false, onClick: () -> Unit) {
    FilledIconButton(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = OcAccent,
            contentColor = Color.White,
        ),
    ) {
        Icon(if (saveEdit) Icons.Outlined.Check else Icons.AutoMirrored.Outlined.Send,
            contentDescription = label, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun AttachmentBarButton(
    label: String,
    icon: Painter,
    modifier: Modifier,
    selectedAction: Boolean? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val tint = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .38f)
        selectedAction == true -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(
        modifier.clip(MaterialTheme.shapes.medium)
            .background(if (selectedAction == true) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { if (selectedAction != null) selected = selectedAction }
            .defaultMinSize(minHeight = 52.dp).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
        Text(label, color = tint, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun ChatHistory(model: AuthViewModel, modifier: Modifier) {
    val history = model.history
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var voiceId by remember { mutableStateOf<String?>(null) }
    var voicePlayer by remember { mutableStateOf<ExoPlayer?>(null) }
    var voicePlaying by remember { mutableStateOf(false) }
    var voicePosition by remember { mutableStateOf(0L) }
    val voiceDurations = remember { mutableStateMapOf<String, Long>() }
    var voiceErrorId by remember { mutableStateOf<String?>(null) }
    val playableId = voiceId?.takeIf { id ->
        !model.chatAccessDenied && history?.messages?.any { it.id == id && it.attachment?.canPlayAudio == true } == true
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) voiceId = null
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(playableId) {
        voicePosition = 0L
        voicePlaying = false
        val id = playableId ?: return@LaunchedEffect
        var file: File? = null
        var player: ExoPlayer? = null
        fun finish(failed: Boolean) {
            if (voiceId == id) {
                if (failed) voiceErrorId = id
                voiceId = null
            }
        }
        try {
            val audio = File.createTempFile("voice-playback-", null, context.cacheDir)
            file = audio
            withContext(Dispatchers.IO) { model.downloadVoice(id, audio) }
            val playback = ExoPlayer.Builder(context)
                .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build(), true)
                .setHandleAudioBecomingNoisy(true)
                .build()
            player = playback
            playback.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(state: Int) {
                    if (state == Player.STATE_READY && voiceId == id) {
                        voicePlayer = playback
                        playback.duration.takeIf { it > 0 }?.let { voiceDurations[id] = it }
                    }
                    if (state == Player.STATE_ENDED) finish(failed = false)
                }

                override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                    if (voiceId == id) voicePlaying = playWhenReady
                }

                override fun onPlayerError(error: PlaybackException) = finish(failed = true)
            })
            playback.setMediaItem(MediaItem.fromUri(Uri.fromFile(audio)))
            playback.prepare()
            playback.play()
            while (voiceId == id) {
                voicePosition = playback.currentPosition
                delay(120)
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            finish(failed = true)
        } finally {
            if (voicePlayer === player) voicePlayer = null
            player?.release()
            file?.delete()
        }
    }
    var downloadId by rememberSaveable { mutableStateOf<String?>(null) }
    val saveFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val id = downloadId
        downloadId = null
        if (uri != null && id != null) model.saveAttachment(id, uri)
    }
    var selectedMessage by remember { mutableStateOf<ChatMessage?>(null) }
    val clipboard = LocalClipboardManager.current
    selectedMessage?.let { selected ->
        val message = if (BuildConfig.MESSAGE_ACTIONS_ENABLED) {
            history?.messages?.firstOrNull { it.id == selected.id }
        } else selected
        if (BuildConfig.MESSAGE_ACTIONS_ENABLED && (message == null || message.deletedAt != selected.deletedAt)) {
            LaunchedEffect(selected.id) { selectedMessage = null }
        } else if (message != null && BuildConfig.MESSAGE_ACTIONS_ENABLED) {
            MessageActionSheet(
                model = model,
                message = message,
                onDismiss = { selectedMessage = null },
                onCopy = {
                    clipboard.setText(AnnotatedString(message.content.chatPoll()?.question ?: readableMessage(message.content)))
                },
                onSaveAudio = { attachment ->
                    downloadId = message.id
                    saveFile.launch(attachment.name)
                },
            )
        } else if (message != null) {
            OnechatDialog(
                onDismissRequest = { selectedMessage = null },
                title = { Text("Message options") },
                text = {
                    Column {
                        TextButton(onClick = {
                            clipboard.setText(AnnotatedString(message.content.chatPoll()?.question ?: readableMessage(message.content)))
                            selectedMessage = null
                        }, enabled = message.content.isNotBlank()) { Text("Copy") }
                        TextButton(onClick = {
                            selectedMessage = null
                            model.replyTo(message)
                        }) {
                            Icon(painterResource(R.drawable.ic_reply), contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Reply")
                        }
                        if (message.canEdit) TextButton(
                            enabled = model.attachmentDraft == null && !model.offline && !model.busy,
                            onClick = {
                                selectedMessage = null
                                model.editChatMessage(message)
                            },
                        ) { Text("Edit") }
                        message.attachment?.takeIf { it.canPlayAudio }?.let { attachment ->
                            TextButton(enabled = !model.busy, onClick = {
                                selectedMessage = null
                                downloadId = message.id
                                saveFile.launch(attachment.name)
                            }) { Text("Save audio") }
                        }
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
    }
    val messagesById = remember(history) { history?.messages.orEmpty().associateBy { it.id } }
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
    val scope = rememberCoroutineScope()
    var jumpTarget by remember { mutableStateOf<String?>(null) }
    var returnTarget by remember { mutableStateOf<String?>(null) }
    var unavailableQuote by remember { mutableStateOf<String?>(null) }
    var locatingQuote by remember { mutableStateOf(false) }
    val jumpIndex = if (jumpTarget == null) -1 else timeline.indexOfFirst { it.key == jumpTarget }
    LaunchedEffect(jumpTarget, jumpIndex) {
        if (jumpIndex >= 0) {
            listState.scrollToItem(jumpIndex)
            delay(1_500)
            jumpTarget = null
        }
    }
    LaunchedEffect(listState, model) {
        snapshotFlow {
            val status = model.connectionStatus
            val selected = model.conversation
            val ids = if (!model.canReportReads || selected == null || (selected.channel && status != "Live")) {
                emptyList()
            } else {
                val visible = listState.layoutInfo.visibleItemsInfo.mapNotNull { it.key as? String }.toSet()
                model.history?.messages.orEmpty().filter {
                    it.deletedAt == null && !it.mine && it.receipt != MessageReceipt.Read && it.id in visible
                }.map { it.id }
            }
            status to ids
        }.collect { (_, ids) -> model.reportVisible(ids) }
    }
    val newest = timeline.firstOrNull()?.key
    LaunchedEffect(newest) {
        if (newest != null && listState.firstVisibleItemIndex <= 1) listState.scrollToItem(0)
    }
    Box(modifier) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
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
                val isAudio = message.attachment?.canPlayAudio == true
                val poll = remember(message.content) { message.content.chatPoll() }
                val density = LocalDensity.current
                val replyThreshold = with(density) { 52.dp.toPx() }
                var replyDrag by remember { mutableStateOf(0f) }
                var gestureEdited by remember { mutableStateOf(false) }
                val canReply = !model.busy && !model.chatAccessDenied && message.deletedAt == null
                val canEdit = message.canEdit && canReply && !model.offline && model.attachmentDraft == null
                val replyReady = abs(replyDrag) >= replyThreshold
                val bubbleOffset by animateFloatAsState(
                    targetValue = abs(replyDrag) * if (message.mine) -.55f else .55f,
                    animationSpec = if (replyDrag == 0f) tween(durationMillis = 160) else snap(),
                    label = "Message swipe",
                )
                val editOnHold = replyReady && canEdit
                LaunchedEffect(editOnHold) {
                    if (editOnHold) {
                        delay(650)
                        gestureEdited = true
                        replyDrag = 0f
                        model.editChatMessage(message)
                    }
                }
                Box(
                    modifier = Modifier.fillMaxWidth().pointerInput(message, canReply, replyThreshold) {
                        if (canReply) detectHorizontalDragGestures(
                            onDragStart = { gestureEdited = false },
                            onDragEnd = {
                                if (!gestureEdited && abs(replyDrag) >= replyThreshold) model.replyTo(message)
                                replyDrag = 0f
                            },
                            onDragCancel = { replyDrag = 0f },
                            onHorizontalDrag = { _, delta ->
                                if (!gestureEdited) {
                                    val dragLimit = replyThreshold * 1.3f
                                    replyDrag = (replyDrag + delta).coerceIn(if (message.mine) -dragLimit else 0f, dragLimit)
                                }
                            },
                        )
                    },
                    contentAlignment = if (message.mine) Alignment.CenterEnd else Alignment.CenterStart,
                ) {
                    Surface(
                        color = when {
                            message.deletedAt != null -> MaterialTheme.colorScheme.surfaceContainer
                            isAudio -> Color.Transparent
                            message.mine -> OcBubbleOutgoing
                            else -> OcBubbleIncoming
                        },
                        shape = RoundedCornerShape(
                            topStart = 14.dp, topEnd = 14.dp,
                            bottomStart = if (message.mine) 14.dp else 4.dp,
                            bottomEnd = if (message.mine) 4.dp else 14.dp,
                        ),
                        contentColor = if (message.mine && !isAudio && message.deletedAt == null) Color.White else MaterialTheme.colorScheme.onSurface,
                        border = if (isAudio) null else BorderStroke(
                            1.dp,
                            if (message.mine) OcBubbleOutgoingBorder else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier.widthIn(max = 320.dp)
                            .then(if (jumpTarget == message.id) Modifier.border(2.dp, OcAccentHover, MaterialTheme.shapes.medium) else Modifier)
                            .graphicsLayer {
                            translationX = bubbleOffset
                        }.combinedClickable(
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
                            message.replyToId?.let { id ->
                                val quoted = messagesById[id]
                                val quoteAuthor = when {
                                    quoted?.mine == true -> "You"
                                    quoted != null -> quoted.sender ?: model.conversation?.name
                                    else -> null
                                }
                                Surface(
                                    modifier = Modifier.padding(bottom = 6.dp).then(
                                        if (BuildConfig.MESSAGE_ACTIONS_ENABLED && unavailableQuote != id && quoted?.deletedAt == null) {
                                            Modifier.clickable(enabled = !locatingQuote, onClickLabel = "Jump to original") {
                                                locatingQuote = true
                                                scope.launch {
                                                    if (model.loadQuotedMessage(id)) {
                                                        returnTarget = message.id
                                                        jumpTarget = id
                                                    } else unavailableQuote = id
                                                    locatingQuote = false
                                                }
                                            }
                                        } else Modifier,
                                    ),
                                    shape = MaterialTheme.shapes.small,
                                    color = Color.Black.copy(alpha = .2f),
                                    contentColor = LocalContentColor.current,
                                ) {
                                    Row(
                                        Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            Modifier.width(3.dp).height(24.dp)
                                                .background(MaterialTheme.colorScheme.primary, CircleShape),
                                        )
                                        Column {
                                            quoteAuthor?.let { Text(it, style = MaterialTheme.typography.labelLarge) }
                                            Text(
                                                when {
                                                    quoted?.deletedAt != null -> "Original message deleted"
                                                    quoted != null -> quoted.quoteText()
                                                    unavailableQuote == id -> "Message unavailable"
                                                    else -> "Earlier message"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                            if (message.deletedAt != null) {
                                Text(if (message.mine) "You deleted this message" else "This message was deleted",
                                    style = MaterialTheme.typography.bodyMedium)
                            } else if (poll != null) {
                                ChatPollCard(model, message.id, poll)
                            } else if (message.content.isNotBlank()) {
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
                            if (poll == null) sharedLinks(message.content).firstOrNull(::isMapLink)?.let { SharedLink(it) }
                            message.attachment?.let { attachment ->
                                if (attachment.canPlayAudio) {
                                    val active = playableId == message.id
                                    VoiceMessagePlayer(
                                        playing = active && voicePlaying && voicePlayer != null,
                                        loading = active && voicePlayer == null,
                                        position = if (active) voicePosition else 0L,
                                        duration = voiceDurations[message.id],
                                        enabled = active || (!model.offline && !model.chatAccessDenied),
                                        onToggle = {
                                            voiceErrorId = null
                                            val readyPlayer = voicePlayer
                                            if (!active) {
                                                voicePlayer = null
                                                voicePlaying = false
                                                voicePosition = 0L
                                                voiceId = message.id
                                            } else if (readyPlayer == null) {
                                                voiceId = null
                                            } else if (readyPlayer.playWhenReady) {
                                                readyPlayer.pause()
                                            } else {
                                                readyPlayer.play()
                                            }
                                        },
                                    )
                                    if (voiceErrorId == message.id) {
                                        Text("Could not play audio. Try again.", style = MaterialTheme.typography.labelMedium)
                                    }
                                } else {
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
                            }
                            if (message.mine && message.removalRequested && message.deletedAt == null) {
                                Text("The group owner asked you to remove this message.",
                                    style = MaterialTheme.typography.labelMedium)
                            }
                            val receipt = if (message.deletedAt == null && message.mine && model.conversation?.channel == false) {
                                when (message.receipt) {
                                    MessageReceipt.Sent -> "Sent"
                                    MessageReceipt.Delivered -> "Delivered"
                                    MessageReceipt.Read -> "Read"
                                }
                            } else null
                            val editedLabel = message.editedAt?.let { stamp ->
                                if (BuildConfig.MESSAGE_ACTIONS_ENABLED) {
                                    runCatching {
                                        val editedTime = DateUtils.formatDateTime(
                                            context, Instant.parse(stamp).toEpochMilli(),
                                            DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME,
                                        )
                                        "Edited $editedTime"
                                    }.getOrDefault("Edited")
                                } else "Edited"
                            }
                            val metadata = listOfNotNull(editedLabel, receipt)
                            if (metadata.isNotEmpty()) {
                                Text(
                                    metadata.joinToString(" · "),
                                    modifier = Modifier.align(Alignment.End).padding(top = 3.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LocalContentColor.current.copy(alpha = .92f),
                                )
                            }
                        }
                    }
                    if (replyReady) ReplySwipeIcon()
                }
            }
            if (history?.olderCursor != null) {
                item {
                    TextButton(onClick = model::loadOlder, enabled = !model.busy) { Text("Load older messages") }
                }
            }
        }
        returnTarget?.let { id ->
            Surface(
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                TextButton(onClick = {
                    jumpTarget = id
                    returnTarget = null
                }) { Text("Back to reply") }
            }
        }
    }
}

@Composable
private fun ReplySwipeIcon() {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
        Icon(
            painterResource(R.drawable.ic_reply),
            contentDescription = "Reply",
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(28.dp).padding(5.dp),
        )
    }
}

@Composable
private fun VoiceMessagePlayer(
    playing: Boolean,
    loading: Boolean,
    position: Long,
    duration: Long?,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    val progress = if (duration == null) 0f else (position.toFloat() / duration).coerceIn(0f, 1f)
    val idleBarColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .66f)
    val playedBarColor = MaterialTheme.colorScheme.primary
    val time = (if (position > 0) position else duration)?.div(1_000)
    Row(
        modifier = Modifier.widthIn(max = 240.dp).defaultMinSize(minWidth = 176.dp)
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(start = 2.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        IconButton(
            enabled = enabled,
            onClick = onToggle,
            modifier = Modifier.semantics {
                contentDescription = when {
                    loading -> "Cancel loading audio"
                    playing -> "Pause voice message"
                    else -> "Play voice message"
                }
            },
        ) {
            Box(
                Modifier.size(34.dp).background(
                    if (enabled) OcAccent else MaterialTheme.colorScheme.surfaceContainerHighest,
                    CircleShape,
                ),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    loading -> CircularProgressIndicator(Modifier.size(15.dp), color = Color.White, strokeWidth = 2.dp)
                    playing -> Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        repeat(2) { Box(Modifier.size(width = 3.dp, height = 12.dp).background(Color.White)) }
                    }
                    else -> Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White)
                }
            }
        }
        Canvas(
            Modifier.weight(1f).height(20.dp).semantics {
                if (duration != null) progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
            },
        ) {
            // These bars show playback progress. Audio attachments do not carry sampled peaks.
            val count = 19
            val step = size.width / count
            val width = (step * .36f).coerceAtMost(2.dp.toPx())
            repeat(count) { bar ->
                val height = (size.height * (minOf(bar, count - 1 - bar) + 2) / 6).coerceAtMost(size.height)
                drawRoundRect(
                    color = if (bar < progress * count) playedBarColor else idleBarColor,
                    topLeft = Offset(bar * step + (step - width) / 2, (size.height - height) / 2),
                    size = Size(width, height),
                    cornerRadius = CornerRadius(width / 2),
                )
            }
        }
        Text(
            text = time?.let { "${it / 60}:${(it % 60).toString().padStart(2, '0')}" } ?: "—",
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
        OnechatDialog(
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
