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
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Badge
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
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
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.sqrt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ConnectScreen(model: AuthViewModel, account: String) {
    val context = LocalContext.current
    val askNotificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) model.setNotifications(true) else model.notificationPermissionDenied()
    }
    var createChannel by rememberSaveable { mutableStateOf(false) }
    var showFriendRequests by rememberSaveable { mutableStateOf(false) }
    var showAccount by rememberSaveable { mutableStateOf(false) }
    var inboxSearching by remember { mutableStateOf(false) }
    var friendToRemove by remember { mutableStateOf<Conversation?>(null) }
    val screenState = rememberSaveableStateHolder()
    val conversation = model.conversation
    val tab = model.tab
    var previousTab by remember { mutableStateOf(tab) }
    val tabMotion = remember(tab) { Animatable(if (tab == previousTab) 1f else 0f) }
    val tabDirection = remember(tab) { if (tab.ordinal >= previousTab.ordinal) 1 else -1 }
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) tabDirection else -tabDirection
    val moveTab = Modifier.graphicsLayer {
        alpha = tabMotion.value
        translationX = (1 - tabMotion.value) * 18.dp.toPx() * direction
    }
    LaunchedEffect(tab) {
        previousTab = tab
        tabMotion.animateTo(1f, tween(200))
    }
    var closingChat by remember(conversation?.key) { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val navigation = updateTransition(if (closingChat) null else conversation, label = "Chat navigation")

    fun slideBack() {
        if (model.busy || closingChat || conversation == null) return
        keyboard?.hide()
        closingChat = true
    }

    LaunchedEffect(closingChat) {
        if (closingChat) {
            // Chat content reads from the model, so keep it intact until it slides off-screen.
            snapshotFlow { navigation.currentState == null && !navigation.isRunning && !model.busy }.first { it }
            model.closeConversation()
        }
    }

    LaunchedEffect(account) {
        snapshotFlow { model.busy }.first { !it }
        if (model.conversation == null) model.refreshHome()
    }

    var confirmDiscardEdit by remember(conversation?.key) { mutableStateOf<Boolean?>(null) }
    fun dismissMessageAction(leaveChat: Boolean = false) {
        if (model.busy || closingChat) return
        if (BuildConfig.MESSAGE_ACTIONS_ENABLED && model.editHasChanges) confirmDiscardEdit = leaveChat
        else if (leaveChat) slideBack()
        else model.clearMessageAction()
    }
    BackHandler(enabled = conversation != null) {
        if (BuildConfig.MESSAGE_ACTIONS_ENABLED && (model.editTarget != null || model.replyTarget != null)) {
            dismissMessageAction()
        } else slideBack()
    }
    confirmDiscardEdit?.let { leaveChat ->
        OnechatDialog(
            onDismissRequest = { confirmDiscardEdit = null },
            title = { Text("Discard message edit?") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDiscardEdit = null
                    if (leaveChat) slideBack() else model.clearMessageAction()
                }) { Text("Discard") }
            },
            dismissButton = { TextButton(onClick = { confirmDiscardEdit = null }) { Text("Keep editing") } },
        )
    }

    val exitFromEdge by rememberUpdatedState { dismissMessageAction(leaveChat = true) }
    navigation.AnimatedContent(
        modifier = Modifier.fillMaxSize().clipToBounds()
            .pointerInput(conversation?.key, closingChat) {
                if (closingChat) awaitPointerEventScope {
                    while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                }
                if (conversation != null && !closingChat) awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (down.position.x > 24.dp.toPx()) return@awaitEachGesture
                    var swiping = false
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (change.isConsumed) break
                        val dx = change.position.x - down.position.x
                        val dy = kotlin.math.abs(change.position.y - down.position.y)
                        if (!change.pressed) {
                            if (swiping && dx >= 60.dp.toPx()) exitFromEdge()
                            break
                        }
                        if (!swiping) {
                            if (dy > viewConfiguration.touchSlop || dx < -viewConfiguration.touchSlop) break
                            swiping = dx > viewConfiguration.touchSlop
                        }
                        if (swiping) change.consume()
                    }
                }
            },
        transitionSpec = {
            if (initialState != null && targetState == null) {
                (EnterTransition.None togetherWith slideOutHorizontally(tween(260)) { width -> width })
                    .apply { targetContentZIndex = -1f }
            } else {
                EnterTransition.None togetherWith ExitTransition.None
            }
        },
        contentKey = { it?.key },
    ) { conversation ->
        val chatsHome = conversation == null && model.tab == ConnectTab.Chats
        val background = if (conversation != null) Color.Black else MaterialTheme.colorScheme.surface
        Column(
            Modifier.fillMaxSize().background(background)
                .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
                .then(if (conversation == null) Modifier.imePadding() else Modifier),
        ) {
            if (conversation != null) {
                ChatHeader(model, conversation) { dismissMessageAction(leaveChat = true) }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().then(moveTab)
                        .background(if (chatsHome) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (chatsHome) {
                        Text("Chats", Modifier.weight(1f).semantics { heading() },
                            style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    } else {
                        OnechatMark()
                        Column(Modifier.weight(1f)) {
                            Text("Onechat", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(model.tab.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
                        }
                    }
                    IconButton(onClick = model::refreshHome, enabled = !model.busy) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Refresh")
                    }
                }
            }
            if (!chatsHome) HorizontalDivider()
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
                Column(Modifier.weight(1f).fillMaxWidth().then(moveTab)) {
                    if (model.tab == ConnectTab.Channels) {
                        Button(
                            onClick = { createChannel = true },
                            enabled = !model.busy,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        ) { Text("Create channel") }
                    }
                    if (!inboxSearching && BuildConfig.GROUP_INVITES_ENABLED && model.tab in setOf(ConnectTab.Chats, ConnectTab.Channels)) {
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
                                if (chatsHome && (model.conversations.isNotEmpty() ||
                                        (!model.busy && !model.offline && model.notice == null))
                                ) {
                                    ChatsInbox(model) { inboxSearching = it }
                                } else HomeList(model, Modifier.fillMaxSize()) { friendToRemove = it }
                            }
                        }
                    }
                }
                if (!inboxSearching) {
                    OnechatNavigation(model.tab, !model.busy, account, showAccount, model::selectTab) { showAccount = true }
                }
            }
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
        val accountSheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val scope = rememberCoroutineScope()
        ModalBottomSheet(
            onDismissRequest = { showAccount = false },
            sheetState = accountSheet,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OnechatAvatar(account, size = 48.dp)
                    Text(account, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    IconButton(onClick = {
                        scope.launch {
                            accountSheet.hide()
                            showAccount = false
                        }
                    }) { Icon(Icons.Outlined.Close, contentDescription = "Close profile") }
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
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Version ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                    TextButton(enabled = !model.busy, onClick = {
                        showAccount = false
                        model.signOut()
                    }) { Text("Sign out") }
                }
            }
        }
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
private fun OnechatNavigation(
    selected: ConnectTab,
    enabled: Boolean,
    account: String,
    accountOpen: Boolean,
    onSelect: (ConnectTab) -> Unit,
    onAccount: () -> Unit,
) {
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
        NavigationBarItem(
            selected = accountOpen,
            enabled = enabled,
            onClick = onAccount,
            icon = {
                Box(Modifier.clearAndSetSemantics {}) { OnechatAvatar(account, size = 26.dp) }
            },
            label = { Text("You") },
        )
    }
}

private enum class InboxFilter(val title: String) {
    All("All"), Unread("Unread"), Groups("Groups");

    fun matches(chat: Conversation): Boolean = when (this) {
        All -> true
        Unread -> (chat.unread ?: 0) > 0
        Groups -> chat.channel
    }
}

private data class CustomChatList(val id: String, val name: String, val chatKeys: Set<String>)

@Composable
private fun ChatsInbox(model: AuthViewModel, onSearchActive: (Boolean) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var searchRevealed by rememberSaveable { mutableStateOf(false) }
    var searchActive by remember { mutableStateOf(false) }
    var filter by rememberSaveable { mutableStateOf(InboxFilter.All) }
    val context = LocalContext.current
    val accountId = model.account?.id ?: return
    val preferences = remember(context, accountId) {
        context.getSharedPreferences("onechat-chat-pins-$accountId", android.content.Context.MODE_PRIVATE)
    }
    var recentSearches by remember(preferences) {
        mutableStateOf(runCatching {
            val entries = JSONArray(preferences.getString("recentSearches", "[]") ?: "[]")
            List(entries.length()) { entries.getString(it) }
        }.getOrDefault(emptyList()))
    }
    var pinnedKeys by remember(preferences) {
        mutableStateOf(preferences.getStringSet("pinned", emptySet()).orEmpty().toSet())
    }
    var customLists by remember(preferences) {
        mutableStateOf(runCatching {
            val records = JSONArray(preferences.getString("customLists", "[]") ?: "[]")
            List(records.length()) { index ->
                val record = records.getJSONObject(index)
                val keys = record.getJSONArray("chatKeys")
                CustomChatList(record.getString("id"), record.getString("name"),
                    List(keys.length()) { keys.getString(it) }.toSet())
            }
        }.getOrDefault(emptyList()))
    }
    var selectedListId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingListId by rememberSaveable { mutableStateOf<String?>(null) }
    var showListEditor by rememberSaveable { mutableStateOf(false) }
    val selectedList = customLists.firstOrNull { it.id == selectedListId }
    var optionsKey by remember { mutableStateOf<String?>(null) }
    val conversations = model.conversations
    val search = query.trim()
    val visible = remember(conversations, search, filter, pinnedKeys, selectedList) {
        conversations.filter {
            (selectedList?.let { list -> it.key in list.chatKeys } ?: filter.matches(it)) &&
                it.name.contains(search, ignoreCase = true)
        }.sortedBy { it.key !in pinnedKeys }
    }
    val listState = rememberLazyListState()
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    fun rememberSearch() {
        val term = query.trim()
        if (term.isEmpty()) return
        recentSearches = (listOf(term) + recentSearches.filterNot { it.equals(term, ignoreCase = true) }).take(8)
        preferences.edit().putString("recentSearches", JSONArray(recentSearches).toString()).apply()
    }

    fun leaveSearch() {
        searchActive = false
        onSearchActive(false)
        query = ""
        focus.clearFocus()
        keyboard?.hide()
        listState.requestScrollToItem(0)
    }

    val reportSearchActive by rememberUpdatedState(onSearchActive)
    DisposableEffect(Unit) { onDispose { reportSearchActive(false) } }
    BackHandler(enabled = searchActive) { leaveSearch() }

    val revealThreshold = with(LocalDensity.current) { 36.dp.toPx() }
    val pullToSearch = remember(listState, revealThreshold) {
        object : NestedScrollConnection {
            private var pull = 0f

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                if (!searchRevealed && !listState.canScrollBackward && available.y > 0f) {
                    pull += available.y
                    if (pull >= revealThreshold) {
                        searchRevealed = true
                        pull = 0f
                    }
                } else if (consumed.y != 0f || available.y < 0f) {
                    pull = 0f
                    if (searchRevealed && query.isBlank() && !searchActive && listState.canScrollBackward) {
                        searchRevealed = false
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                pull = 0f
                return Velocity.Zero
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = searchRevealed,
            enter = expandVertically(expandFrom = Alignment.Top, animationSpec = tween(220)) +
                slideInVertically(tween(220)) { -it / 3 } + fadeIn(tween(180)),
            exit = shrinkVertically(shrinkTowards = Alignment.Top, animationSpec = tween(160)) +
                slideOutVertically(tween(160)) { -it / 3 } + fadeOut(tween(120)),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    if (query.trim() != it.trim()) listState.requestScrollToItem(0)
                    query = it
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    .onFocusChanged {
                        if (it.isFocused && !searchActive) {
                            searchActive = true
                            onSearchActive(true)
                            listState.requestScrollToItem(0)
                        }
                    },
                leadingIcon = {
                    if (searchActive) IconButton(onClick = ::leaveSearch) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Close search")
                    } else Icon(Icons.Outlined.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = {
                            listState.requestScrollToItem(0)
                            query = ""
                        }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                label = { Text("Search chats") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    rememberSearch()
                    keyboard?.hide()
                }),
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                colors = onechatFieldColors(),
            )
        }
        if (!searchActive) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (option in InboxFilter.entries) {
                        FilterChip(
                            selected = selectedList == null && filter == option,
                            onClick = {
                                focus.clearFocus()
                                keyboard?.hide()
                                if (filter != option || selectedList != null) listState.requestScrollToItem(0)
                                selectedListId = null
                                filter = option
                            },
                            label = { Text(option.title) },
                        )
                    }
                    for (list in customLists) {
                        FilterChip(
                            selected = selectedListId == list.id,
                            onClick = {
                                focus.clearFocus()
                                keyboard?.hide()
                                if (selectedListId != list.id) listState.requestScrollToItem(0)
                                selectedListId = list.id
                            },
                            label = { Text(list.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.widthIn(max = 176.dp),
                        )
                    }
                }
                if (selectedList != null) IconButton(onClick = {
                    editingListId = selectedList.id
                    showListEditor = true
                }) { Icon(Icons.Outlined.Edit, contentDescription = "Edit chat list") }
                IconButton(onClick = {
                    editingListId = null
                    showListEditor = true
                }) { Icon(Icons.Outlined.Add, contentDescription = "Create chat list") }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .55f))
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth().nestedScroll(pullToSearch).semantics {
                if (!searchRevealed) customActions = listOf(CustomAccessibilityAction("Show search") {
                    searchRevealed = true
                    true
                })
            },
            state = listState,
        ) {
            if (searchActive && search.isEmpty()) {
                item {
                    Text(
                        if (recentSearches.isEmpty()) "No recent searches" else "Recent searches",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp).semantics { heading() },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                items(recentSearches, key = { it }) { term ->
                    ListItem(
                        headlineContent = { Text(term, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingContent = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        modifier = Modifier.clickable {
                            query = term
                            listState.requestScrollToItem(0)
                        },
                    )
                }
                return@LazyColumn
            }
            if (visible.isEmpty()) item {
                Box(Modifier.fillParentMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        if (search.isNotEmpty()) "No matching chats"
                        else if (selectedList != null) "No chats in this list"
                        else if (filter == InboxFilter.Unread) "You’re all caught up"
                        else if (filter == InboxFilter.Groups) "No group chats"
                        else "No conversations yet",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
            items(visible, key = { it.key }) { chat ->
                val pinned = chat.key in pinnedKeys
                val pinLabel = if (pinned) "Unpin chat" else "Pin chat"
                val unread = chat.unread ?: 0
                val preview = remember(chat.preview) {
                    chat.preview?.trim()?.takeIf(String::isNotEmpty)?.let {
                        readableMessage(it.chatPollPreview())
                    } ?: "No messages yet"
                }
                val stamp = remember(context, chat.lastMessageAt) {
                    chat.lastMessageAt?.let { chatListTime(context, it) }
                }
                Box {
                    Row(
                        Modifier.fillMaxWidth().combinedClickable(
                            enabled = !model.busy,
                            role = Role.Button,
                            onLongClickLabel = "Chat options",
                            onLongClick = if (searchActive) null else { { optionsKey = chat.key } },
                            onClick = {
                                if (searchActive) {
                                    rememberSearch()
                                    leaveSearch()
                                } else {
                                    focus.clearFocus()
                                    keyboard?.hide()
                                }
                                model.openConversation(chat)
                            },
                        ).defaultMinSize(minHeight = 72.dp).padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OnechatAvatar(chat.name, chat.channel, size = 46.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(chat.name, style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (unread > 0) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(preview, style = MaterialTheme.typography.bodyMedium,
                                color = if (unread > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (stamp != null || unread > 0 || pinned) {
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                if (stamp != null) Text(stamp, style = MaterialTheme.typography.labelSmall,
                                    color = if (unread > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                if (pinned) Icon(painterResource(R.drawable.ic_chat_pin), contentDescription = "Pinned chat",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                                if (unread > 0) Badge(
                                    modifier = Modifier.semantics { contentDescription = "$unread unread messages" },
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ) { Text(if (unread > 99) "99+" else unread.toString()) }
                            }
                        }
                    }
                    DropdownMenu(expanded = optionsKey == chat.key, onDismissRequest = { optionsKey = null }) {
                        DropdownMenuItem(
                            text = { Text(pinLabel) },
                            leadingIcon = { Icon(painterResource(R.drawable.ic_chat_pin), contentDescription = null) },
                            onClick = {
                                optionsKey = null
                                val updated = if (pinned) pinnedKeys - chat.key else pinnedKeys + chat.key
                                preferences.edit().putStringSet("pinned", updated).apply()
                                if (!pinned) listState.requestScrollToItem(0)
                                pinnedKeys = updated
                            },
                        )
                    }
                }
                HorizontalDivider(
                    Modifier.padding(start = 74.dp, end = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .4f),
                )
            }
        }
    }

    if (showListEditor) {
        val editing = customLists.firstOrNull { it.id == editingListId }
        fun saveLists(lists: List<CustomChatList>) {
            query = ""
            val json = JSONArray()
            for (list in lists) {
                json.put(JSONObject().put("id", list.id).put("name", list.name)
                    .put("chatKeys", JSONArray(list.chatKeys.toList())))
            }
            preferences.edit().putString("customLists", json.toString()).apply()
            customLists = lists
            showListEditor = false
            listState.requestScrollToItem(0)
        }
        ChatListEditor(
            editing = editing,
            conversations = conversations,
            onDismiss = { showListEditor = false },
            onSave = { name, chatKeys ->
                val updated = CustomChatList(editing?.id ?: UUID.randomUUID().toString(), name, chatKeys)
                saveLists(if (editing == null) customLists + updated
                    else customLists.map { if (it.id == updated.id) updated else it })
                selectedListId = updated.id
            },
            onDelete = {
                if (editing != null) {
                    saveLists(customLists.filterNot { it.id == editing.id })
                    selectedListId = null
                    filter = InboxFilter.All
                }
            },
        )
    }
}

@Composable
private fun ChatListEditor(
    editing: CustomChatList?,
    conversations: List<Conversation>,
    onDismiss: () -> Unit,
    onSave: (String, Set<String>) -> Unit,
    onDelete: () -> Unit,
) {
    var name by rememberSaveable(editing?.id) { mutableStateOf(editing?.name.orEmpty()) }
    var keys by rememberSaveable(editing?.id) { mutableStateOf(ArrayList(editing?.chatKeys.orEmpty())) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    OnechatDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing == null) "New chat list" else "Edit chat list") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    singleLine = true,
                    label = { Text("List name") },
                    colors = onechatFieldColors(),
                )
                if (conversations.isEmpty()) Text("No chats to add yet.")
                else LazyColumn(Modifier.heightIn(max = 220.dp)) {
                    items(conversations, key = { it.key }) { chat ->
                        val checked = chat.key in keys
                        Row(
                            Modifier.fillMaxWidth().toggleable(
                                value = checked, role = Role.Checkbox,
                                onValueChange = { keys = ArrayList(if (it) keys + chat.key else keys - chat.key) },
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked, onCheckedChange = null, modifier = Modifier.padding(12.dp))
                            Text(chat.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (editing != null) TextButton(onClick = { confirmDelete = true }) {
                    Text("Delete list", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name.trim(), keys.toSet()) }, enabled = name.isNotBlank()) {
                Text(if (editing == null) "Create" else "Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
    if (confirmDelete) OnechatDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete this chat list?") },
        text = { Text("Your conversations will still be available in Chats.") },
        confirmButton = { TextButton(onClick = onDelete) { Text("Delete list") } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
    )
}

private fun chatListTime(context: android.content.Context, value: String): String? {
    val instant = runCatching { Instant.parse(value) }.getOrNull() ?: return null
    val today = LocalDate.now()
    val date = instant.atZone(ZoneId.systemDefault()).toLocalDate()
    return when (date) {
        today -> DateUtils.formatDateTime(context, instant.toEpochMilli(), DateUtils.FORMAT_SHOW_TIME)
        today.minusDays(1) -> "Yesterday"
        else -> DateUtils.formatDateTime(
            context, instant.toEpochMilli(),
            DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH,
        )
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

@OptIn(ExperimentalLayoutApi::class)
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
    var handingOffToKeyboard by remember { mutableStateOf(false) }
    var openingFromKeyboard by remember { mutableStateOf(false) }
    var showEmoji by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val ime = WindowInsets.ime
    val imeTarget = WindowInsets.imeAnimationTarget

    fun hideActionsForKeyboard() {
        if (!showActions) return
        handingOffToKeyboard = true
        showActions = false
    }

    LaunchedEffect(handingOffToKeyboard) {
        if (handingOffToKeyboard) {
            withTimeoutOrNull(650) {
                snapshotFlow {
                    val target = imeTarget.getBottom(density)
                    target > 0 && ime.getBottom(density) >= target
                }.first { it }
            }
            handingOffToKeyboard = false
        }
    }
    val messageAction = model.editTarget ?: model.replyTarget
    LaunchedEffect(messageAction?.id, model.editTarget != null, recording == null) {
        if (messageAction != null && recording == null) {
            hideActionsForKeyboard()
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
    val attachmentUri = model.attachmentDraft
    val hasAttachment = attachmentUri != null
    var inputFocused by remember { mutableStateOf(false) }
    val canAttach = !model.offline && size <= 4096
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
                    val replying = model.editTarget == null
                    Row(
                        Modifier.fillMaxWidth().then(
                            if (replying) Modifier
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.shapes.medium)
                            else Modifier,
                        ).padding(start = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (replying) Box(
                            Modifier.padding(end = 10.dp).width(3.dp).height(32.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape),
                        )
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
                                else if (messageAction.mine) "You" else messageAction.sender ?: model.conversation?.name ?: "Reply",
                                color = if (replying) MaterialTheme.colorScheme.primary else LocalContentColor.current,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                if (model.editTarget != null) messageAction.content.ifBlank { "Caption" } else messageAction.quoteText(),
                                maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        IconButton(onClick = onClearMessageAction, enabled = !model.busy) {
                            Icon(Icons.Outlined.Close, contentDescription = if (replying) "Cancel reply" else "Cancel edit")
                        }
                    }
                }
                if (attachmentUri != null) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 8.dp, top = 6.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        key(attachmentUri) {
                            val thumbnail by produceState<android.graphics.Bitmap?>(null, attachmentUri) {
                                value = withContext(Dispatchers.IO) {
                                    try {
                                        attachmentThumbnail(context.contentResolver, attachmentUri)
                                    } catch (_: java.io.IOException) {
                                        null
                                    } catch (_: SecurityException) {
                                        null
                                    }
                                }
                            }
                            thumbnail?.let {
                                Image(
                                    it.asImageBitmap(),
                                    contentDescription = "Selected image preview",
                                    modifier = Modifier.size(56.dp).clip(MaterialTheme.shapes.small)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                    contentScale = ContentScale.Fit,
                                )
                            }
                        }
                        Text(model.attachmentDisplayName ?: "Attachment selected", Modifier.weight(1f),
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
                                showActions = !showActions
                                handingOffToKeyboard = false
                                if (showActions) {
                                    openingFromKeyboard = ime.getBottom(density) > 0
                                    showEmoji = false
                                    focusManager.clearFocus()
                                    keyboard?.hide()
                                }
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
                                    if (it.isFocused) hideActionsForKeyboard()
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
                                hideActionsForKeyboard()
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
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
            Spacer(Modifier.windowInsetsBottomHeight(ime))
            androidx.compose.animation.AnimatedVisibility(
                visible = showActions || handingOffToKeyboard,
                enter = fadeIn(tween(180)) + if (openingFromKeyboard) {
                    slideInVertically(tween(220)) { it / 3 }
                } else {
                    expandVertically(expandFrom = Alignment.Bottom, animationSpec = tween(220))
                },
                exit = shrinkVertically(shrinkTowards = Alignment.Bottom, animationSpec = tween(180)) + fadeOut(tween(140)),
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
        val message = history?.messages?.firstOrNull { it.id == selected.id }
        if (message == null || message.deletedAt != selected.deletedAt) {
            LaunchedEffect(selected.id) { selectedMessage = null }
        } else {
            MessageActionSheet(
                model = model,
                message = message,
                onDismiss = { selectedMessage = null },
                onCopy = { clipboard.setText(AnnotatedString(readableMessage(message.content.chatPollPreview()))) },
                onSaveAudio = { attachment ->
                    downloadId = message.id
                    saveFile.launch(attachment.name)
                },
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
                Box(
                    modifier = Modifier.fillMaxWidth(),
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
                            .combinedClickable(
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
