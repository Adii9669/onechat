package com.onechat.app.auth

import android.app.Application
import com.onechat.app.BuildConfig
import android.graphics.Bitmap
import android.net.Uri
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.onechat.app.connect.ChannelDetails
import com.onechat.app.connect.ChannelMember
import com.onechat.app.connect.ChatEvent
import com.onechat.app.connect.ChatFiles
import com.onechat.app.connect.ChatMessage
import com.onechat.app.connect.ChatPage
import com.onechat.app.connect.ChatPoll
import com.onechat.app.connect.chatEvents
import com.onechat.app.connect.canEdit
import com.onechat.app.connect.withReplyReferenceFrom
import com.onechat.app.connect.ConnectApi
import com.onechat.app.connect.ConnectTab
import com.onechat.app.connect.Conversation
import com.onechat.app.connect.ConversationList
import com.onechat.app.connect.enrichChats
import com.onechat.app.connect.FriendDirectory
import com.onechat.app.connect.GroupInvite
import com.onechat.app.connect.GroupInviteApi
import com.onechat.app.connect.InviteTarget
import com.onechat.app.plans.Plan
import com.onechat.app.plans.PlanApi
import com.onechat.app.plans.PlanDetail
import com.onechat.app.plans.PlanCounts
import com.onechat.app.plans.PlanInput
import com.onechat.app.connect.MessageReceipt
import com.onechat.app.storage.ConversationCache
import com.onechat.app.push.PushRegistration
import com.onechat.app.push.PushTarget
import java.io.File
import java.io.IOException
import java.io.InterruptedIOException
import java.net.UnknownHostException
import java.time.Instant
import org.json.JSONObject
import java.security.GeneralSecurityException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.yield
import kotlinx.coroutines.flow.collect
import kotlin.random.Random
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val session by lazy { AuthSession.shared(application) }

    private val connect by lazy { ConnectApi(session) }
    private val inviteApi by lazy { GroupInviteApi(session) }
    var invitesOpen by mutableStateOf(false)
        private set
    var inviteChannel by mutableStateOf<Conversation?>(null)
        private set
    var pendingInviteCount by mutableStateOf(0)
        private set
    private var inviteRefresh: Job? = null
    private var inviteExpiry: Job? = null

    var groupInvites by mutableStateOf(emptyList<GroupInvite>())
        private set
    var inviteTarget by mutableStateOf<InviteTarget?>(null)
        private set

    private val planApi by lazy { PlanApi(session) }
    private val files by lazy { ChatFiles(application, session) }
    private val cache by lazy { ConversationCache(application) }
    private var cacheWrite: Job? = null
    private var chatSummaryRefresh: Job? = null
    private val push by lazy { PushRegistration(application) }
    private var pushSync: Job? = null
    private var pendingPush: PushTarget? = null

    var pushEnabled by mutableStateOf(false)
        private set

    var offline by mutableStateOf(false)
        private set

    var uploading by mutableStateOf(false)
        private set
    var attachmentDisplayName by mutableStateOf<String?>(null)
        private set
    private var voiceDraft: File? = null
    var attachmentDraft by mutableStateOf<Uri?>(null)
        private set
    var uploadPercent by mutableStateOf<Int?>(null)
        private set
    var attachmentPreview by mutableStateOf<Pair<String, Bitmap>?>(null)
        private set

    var tab by mutableStateOf(ConnectTab.Chats)
        private set
    var conversations by mutableStateOf(emptyList<Conversation>())
        private set
    var plans by mutableStateOf(emptyList<Plan>())
        private set
    var conversationPlans by mutableStateOf(emptyList<Plan>())
        private set
    var channelDetails by mutableStateOf<ChannelDetails?>(null)
        private set
    var detailsOpen by mutableStateOf(false)
        private set
    var selectedPlanId by mutableStateOf<String?>(null)
        private set
    var planDetail by mutableStateOf<PlanDetail?>(null)
        private set
    var planEditor by mutableStateOf(false)
        private set
    private val planEventIds = linkedSetOf<String>()
    private var planSync: Job? = null
    private var calendarSocket: Job? = null
    private var planRevision = 0
    val timelinePlanCounts = mutableStateMapOf<String, PlanCounts>()
    val timelinePlanCountRevisions = mutableStateMapOf<String, Int>()
    var conversation by mutableStateOf<Conversation?>(null)
        private set
    private val conversationDrafts = linkedMapOf<String, Pair<String, ChatMessage?>>()
    var draft by mutableStateOf("")
        private set
    var peerPresence by mutableStateOf<ChatEvent.Presence?>(null)
        private set
    var connectionStatus by mutableStateOf("Connecting…")
        private set
    var chatAccessDenied by mutableStateOf(false)
        private set
    private var isInForeground by mutableStateOf(false)
    private var socketJob: Job? = null
    private var sendFrame: ((JSONObject) -> Boolean)? = null
    private var lastTyping = 0L
    private var typingStop: Job? = null
    private val typingExpiry = mutableMapOf<String, Job>()
    var typingCount by mutableStateOf(0)
        private set
    private val knownReceipts = linkedMapOf<String, MessageReceipt>()
    private val sentReads = linkedSetOf<String>()
    private var readJob: Job? = null
    private var dmReadJob: Job? = null
    private var pendingDmRead: Pair<String, String>? = null

    val canReportReads: Boolean get() = isInForeground && !offline
    private var chatRevision = 0
    private var accessEpoch = 0
    private val eventTail = ArrayDeque<Pair<Int, ChatEvent>>()

    var history by mutableStateOf<ChatPage?>(null)
        private set

    var friendDirectory by mutableStateOf(FriendDirectory.Search)
        private set
    var directoryPeople by mutableStateOf(emptyList<Conversation>())
        private set
    var directoryLoaded by mutableStateOf(false)
        private set

    var authPassword by mutableStateOf("")
        private set
    fun updateAuthPassword(value: String) { authPassword = value }

    var restoring by mutableStateOf(true)
        private set
    var busy by mutableStateOf(false)
        private set
    var account by mutableStateOf<Account?>(null)
        private set
    var notice by mutableStateOf<String?>(null)
        private set
    var registered by mutableStateOf(false)
        private set

    init {
        restore()
    }

    fun restore() = runRequest({
        try {
            val restored = session.restore()
            if (restored == null) {
                push.localOwner()?.let { push.clearLocal(it) }
                clearOfflineIdentity()
            } else runCatching { cache.remember(restored) }
            restored to false
        } catch (error: IOException) {
            val status = (error as? AuthFailure)?.status
            if (status != null && status < 500) throw error
            if (error is AuthFailure && status == null) throw error
            val cached = if (session.hasStoredSession()) runCatching { cache.knownIdentity() }.getOrNull() else null
            if (cached == null) throw error
            cached to true
        }
    }) { (identity, cached) ->
        account = identity
        offline = cached
        restoring = false
        restorePushPreference()
        updateCalendarSubscription()
    }

    fun signIn(username: String, password: String) = runRequest({
        push.localOwner()?.let { push.clearLocal(it) }
        clearOfflineIdentity()
        session.signIn(username.trim(), password).also { runCatching { cache.remember(it) } }
    }) {
        authPassword = ""
        account = it
        offline = false
        restorePushPreference()
        updateCalendarSubscription()
    }

    private fun clearOfflineIdentity() {
        runCatching { cache.clearIdentity() }
    }

    fun signUp(username: String, email: String, password: String) =
        runRequest({ session.signUp(username.trim(), email.trim(), password) }) {
            registered = true
            notice = "Account created. Sign in to continue."
        }

    fun signOut() {
        val id = account?.id ?: return
        if (busy) return
        pushSync?.cancel()
        runRequest({
            clearOfflineIdentity()
            val removed = runCatching { push.disable(id, session) }.getOrDefault(false)
            val revoked = session.signOut()
            removed && revoked
        }) { revoked ->
            resetHome()
            account = null
            if (!revoked) notice = "Signed out on this phone. Server cleanup could not be confirmed."
        }
    }

    fun notificationPermissionDenied() {
        notice = "Notifications are off. You can allow them in Android Settings."
    }

    fun setNotifications(enabled: Boolean) {
        val id = account?.id ?: return
        if (busy) return
        pushSync?.cancel()
        runRequest({
            if (enabled) {
                push.enable(id, session)
                true
            } else {
                push.disable(id, session)
            }
        }) { completed ->
            pushEnabled = enabled
            notice = if (enabled) "Notifications enabled."
            else if (completed) "Notifications disabled."
            else "Notifications disabled on this phone. Server removal could not be confirmed."
        }
    }

    private fun restorePushPreference() {
        val id = account?.id ?: return
        pushSync?.cancel()
        pushSync = viewModelScope.launch {
            val enabled = withContext(Dispatchers.IO) {
                runCatching { push.enabled(id) && push.canNotify() }.getOrDefault(false)
            }
            if (account?.id != id) return@launch
            pushEnabled = enabled
            if (enabled && !offline) withContext(Dispatchers.IO) {
                runCatching { push.sync(id, session) }
            }
        }
    }

    fun acceptPush(target: PushTarget) {
        pendingPush = target
        openPendingPush()
    }

    private fun openPendingPush() {
        if (busy || restoring) return
        val identity = account ?: return
        val target = pendingPush ?: return
        pendingPush = null
        if (identity.id != target.accountId) return
        closePlan()
        if (conversation != null) closeConversation(force = true)
        if (target.kind == "plan") {
            openPlan(target.targetId)
            return
        }
        runRequest({
            val choices = if (target.kind == "channel") connect.channels() else connect.friends()
            choices.firstOrNull { it.id == target.targetId }
        }) { selected ->
            if (selected == null) notice = "This conversation is no longer available."
            else viewModelScope.launch {
                yield()
                if (account?.id == identity.id && !busy) openConversation(selected)
            }
        }
    }

    fun selectTab(selection: ConnectTab) {
        if (busy || selection == tab) return
        tab = selection
        conversations = emptyList()
        plans = emptyList()
        refreshHome()
        updateCalendarSubscription()
    }

    fun refreshHome() {
        if (busy) return
        chatSummaryRefresh?.cancel()
        if (tab == ConnectTab.Plans) {
            runRequest({ planApi.mine() }) { plans = it }
        } else {
            val selection = tab
            val identity = account ?: return
            runRequest(request = {
                val cached = runCatching { cache.conversations(identity, selection.name) }.getOrNull()
                if (cached != null) withContext(Dispatchers.Main.immediate) {
                    if (account?.id == identity.id && tab == selection) conversations = cached
                }
                val fresh = when (selection) {
                    ConnectTab.Chats -> connect.chats()
                    ConnectTab.Channels -> ConversationList(connect.channels())
                    ConnectTab.Friends -> ConversationList(connect.friends())
                    ConnectTab.Plans -> ConversationList(emptyList())
                }
                if (fresh.unavailable == null) {
                    runCatching { cache.saveConversations(identity, selection.name, fresh.items) }
                }
                fresh
            }, networkRead = true) {
                conversations = it.items
                notice = it.unavailable
                if (selection == ConnectTab.Chats) refreshChatSummaries(identity, it)
            }
        }
    }

    private fun refreshChatSummaries(identity: Account, list: ConversationList? = null) {
        chatSummaryRefresh?.cancel()
        if (list?.items?.isEmpty() == true) return
        val previous = conversations
        val pendingRead = dmReadJob
        chatSummaryRefresh = viewModelScope.launch {
            pendingRead?.join()
            val enriched = try {
                withContext(Dispatchers.IO) {
                    val summaries = connect.summaries()
                    if (list == null) summaries else enrichChats(list.items, summaries)
                }
            } catch (_: IOException) {
                return@launch
            }
            if (account?.id != identity.id || tab != ConnectTab.Chats || conversations !== previous) return@launch
            conversations = enriched
            if (list?.unavailable == null) withContext(Dispatchers.IO) {
                runCatching { cache.saveConversations(identity, ConnectTab.Chats.name, enriched) }
            }
        }
    }

    fun createChannel(name: String) {
        runRequest({ connect.createChannel(name.trim()) }) {
            conversations = (listOf(it) + conversations).distinctBy { item -> item.key }
        }
    }

    fun openConversation(value: Conversation) {
        if (busy) return
        clearMessageAction()
        conversation = value
        val savedDraft = conversationDrafts.remove(value.key)
        draft = savedDraft?.first.orEmpty()
        if (BuildConfig.MESSAGE_ACTIONS_ENABLED) replyTarget = savedDraft?.second
        clearAttachment()
        attachmentPreview = null
        history = null
        chatAccessDenied = false
        eventTail.clear()
        refreshHistory()
        updateCalendarSubscription()
        startLive()
    }

    fun closeConversation() = closeConversation(force = false)

    private fun closeConversation(force: Boolean) {
        if (busy && !force) return
        val savedReply = (if (editTarget == null) replyTarget else replyBeforeEdit)
            .takeIf { BuildConfig.MESSAGE_ACTIONS_ENABLED }
        clearMessageAction()
        if (!force) conversation?.key?.let { key ->
            if (draft.isBlank() && savedReply == null) conversationDrafts.remove(key)
            else conversationDrafts[key] = draft to savedReply
            if (conversationDrafts.size > 20) conversationDrafts.remove(conversationDrafts.keys.first())
        }
        stopLive()
        clearConversationPlans()
        detailsOpen = false
        channelDetails = null
        conversation = null
        draft = ""
        clearAttachment()
        attachmentPreview = null
        history = null
        notice = null
        if (!force && tab == ConnectTab.Chats && !offline) {
            account?.let { refreshChatSummaries(it) }
        }
        updateCalendarSubscription()
    }

    var replyTarget by mutableStateOf<ChatMessage?>(null)
        private set
    var editTarget by mutableStateOf<ChatMessage?>(null)
        private set
    private var draftBeforeEdit = ""
    private var replyBeforeEdit: ChatMessage? = null
    val editHasChanges get() = editTarget?.let { draft.trim() != it.content.trim() } == true

    fun replyTo(message: ChatMessage) {
        if (conversation == null || chatAccessDenied || busy || message.deletedAt != null) return
        clearMessageAction()
        replyTarget = message
    }

    fun editChatMessage(message: ChatMessage) {
        if (conversation == null || chatAccessDenied || busy || offline || !message.canEdit || attachmentDraft != null) return
        if (editTarget != null) clearMessageAction()
        draftBeforeEdit = draft
        replyBeforeEdit = replyTarget.takeIf { BuildConfig.MESSAGE_ACTIONS_ENABLED }
        replyTarget = null
        editTarget = message
        draft = message.content
    }

    fun clearMessageAction() {
        val wasEditing = editTarget != null
        if (wasEditing) draft = draftBeforeEdit
        draftBeforeEdit = ""
        editTarget = null
        replyTarget = replyBeforeEdit.takeIf { wasEditing && BuildConfig.MESSAGE_ACTIONS_ENABLED }
        replyBeforeEdit = null
    }

    fun updateDraft(text: String) {
        draft = text
        if (BuildConfig.MESSAGE_ACTIONS_ENABLED && editTarget != null) return
        val selected = conversation ?: return
        if (!selected.channel || sendFrame == null) return
        if (text.isBlank()) {
            stopTyping()
            return
        }
        val now = SystemClock.elapsedRealtime()
        if (lastTyping == 0L || now - lastTyping >= 2_100) {
            if (typingFrame(selected, "typing_start")) lastTyping = now
        }
        typingStop?.cancel()
        typingStop = viewModelScope.launch {
            delay(2_500)
            stopTyping()
        }
    }

    private fun typingFrame(selected: Conversation, type: String): Boolean =
        sendFrame?.invoke(JSONObject().put("type", type).put("channelId", selected.id)) == true

    private fun stopTyping() {
        typingStop?.cancel()
        typingStop = null
        val selected = conversation
        if (lastTyping != 0L && selected?.channel == true) typingFrame(selected, "typing_stop")
        lastTyping = 0L
    }

    private fun remoteTyping(event: ChatEvent.Typing) {
        typingExpiry.remove(event.userId)?.cancel()
        if (event.active) {
            typingExpiry[event.userId] = viewModelScope.launch {
                delay(5_000)
                typingExpiry.remove(event.userId)
                typingCount = typingExpiry.size
            }
        }
        typingCount = typingExpiry.size
    }

    fun reportVisible(ids: List<String>) {
        readJob?.cancel()
        val selected = conversation ?: return
        if (!canReportReads) return
        if (selected.channel) {
            if (connectionStatus != "Live") return
            val newest = ids.firstOrNull() ?: return
            if (newest in sentReads) return
            readJob = viewModelScope.launch {
                delay(200)
                val saved = withContext(Dispatchers.IO) {
                    runCatching { connect.markChannelRead(selected, newest) }.isSuccess
                }
                if (saved && conversation?.key == selected.key) rememberRead(newest)
            }
            return
        }
        val newest = ids.firstOrNull() ?: return
        val marker = selected.key to newest
        if (newest in sentReads || pendingDmRead == marker) return
        dmReadJob?.cancel()
        pendingDmRead = marker
        // Keep a visible DM's read request alive when the user returns to Chats.
        dmReadJob = viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { connect.markDmRead(selected, newest) }
                if (conversation?.key == selected.key) rememberRead(newest)
            } catch (error: IOException) {
                if ((error as? AuthFailure)?.status == 404 &&
                    conversation?.key == selected.key && connectionStatus == "Live") {
                    for (id in ids) {
                        if (id !in sentReads && sendReceipt("read", id)) {
                            rememberRead(id)
                            delay(125)
                        }
                    }
                }
            } finally {
                if (pendingDmRead == marker) pendingDmRead = null
            }
        }
    }

    private fun rememberRead(id: String) {
        sentReads.add(id)
        if (sentReads.size > 512) sentReads.remove(sentReads.first())
    }

    private fun sendReceipt(type: String, id: String): Boolean =
        sendFrame?.invoke(JSONObject().put("type", type).put("messageId", id)) == true

    fun sendMessage() {
        attachmentDraft?.let {
            uploadAttachment(it)
            return
        }
        val selected = conversation ?: return
        val text = draft.trim()
        val editing = editTarget
        val canEmptyCaption = BuildConfig.MESSAGE_ACTIONS_ENABLED && editing?.attachment != null
        if (chatAccessDenied || offline || (text.isEmpty() && !canEmptyCaption) || text.toByteArray().size > 4096) return
        stopTyping()
        val epoch = accessEpoch
        if (editing != null) {
            if (BuildConfig.MESSAGE_ACTIONS_ENABLED) {
                if (!editHasChanges) {
                    clearMessageAction()
                    return
                }
                runRequest(request = {
                    try {
                        connect.reviseMessage(editing, text)
                    } catch (error: AuthFailure) {
                        if (error.status == 405) {
                            throw AuthFailure("This server needs an update to edit messages. Your changes are still here.", 405)
                        }
                        if (error.status == 404) {
                            withContext(Dispatchers.Main.immediate) {
                                if (editTarget?.id == editing.id) clearMessageAction()
                            }
                            throw AuthFailure("This message is no longer available.", 404)
                        }
                        throw error
                    }
                }) { result ->
                    if (accessEpoch == epoch && conversation?.key == selected.key) {
                        result.editedAt?.let { applyLive(ChatEvent.Edited(editing.id, result.content, it)) }
                        if (result.conflict) {
                            editTarget = editing.copy(content = result.content, editedAt = result.editedAt)
                            notice = "This message changed on another device. Review the latest text and save again."
                        } else clearMessageAction()
                    }
                }
                return
            }
            runRequest({ connect.editMessage(editing.id, text) }) { event ->
                if (accessEpoch == epoch && conversation?.key == selected.key) {
                    applyLive(event)
                    clearMessageAction()
                }
            }
            return
        }
        val replyId = replyTarget?.id
        runRequest(
            request = { sendWithReply(replyId) { connect.sendMessage(selected, text, replyId) } },
            onConnectionError = "Send outcome unknown. Refresh the conversation before retrying.",
        ) { message ->
            if (accessEpoch != epoch) return@runRequest
            applySentMessage(message, replyId)
            draft = ""
        }
    }

    private fun applySentMessage(message: ChatMessage, replyId: String?) {
        applyLive(ChatEvent.Message(message))
        replyTarget = null
        if (BuildConfig.MESSAGE_ACTIONS_ENABLED && replyId != null &&
            history?.messages?.any { it.id == message.id && it.replyToId == replyId } != true
        ) {
            notice = "Message sent without a quote. Update the server to send quoted replies."
        }
    }

    private suspend fun <T> sendWithReply(replyId: String?, request: () -> T): T {
        try {
            return request()
        } catch (error: AuthFailure) {
            if (BuildConfig.MESSAGE_ACTIONS_ENABLED && replyId != null && error.status == 409) {
                withContext(Dispatchers.Main.immediate) {
                    if (replyTarget?.id == replyId) replyTarget = null
                }
                throw AuthFailure("Original message is unavailable. Your draft is still here.", 409)
            }
            throw error
        }
    }

    fun postChatPoll(poll: ChatPoll, onPosted: () -> Unit) {
        val selected = conversation ?: return
        if (chatAccessDenied || offline) return
        val content = poll.encode()
        if (content.toByteArray().size > 4096) {
            notice = "Shorten the question or answers before posting."
            return
        }
        val epoch = accessEpoch
        val replyId = replyTarget?.id
        runRequest(
            request = { sendWithReply(replyId) { connect.sendMessage(selected, content, replyId) } },
            onConnectionError = "Post outcome unknown. Refresh the conversation before retrying.",
        ) { message ->
            if (accessEpoch == epoch) {
                applySentMessage(message, replyId)
                onPosted()
            }
        }
    }

    fun chatPollVotes(messageId: String, choices: Set<Int>? = null) = connect.chatPollVotes(messageId, choices)

    fun selectAttachment(uri: Uri?) {
        val selected = conversation ?: return
        if (busy || chatAccessDenied || editTarget != null) return
        clearAttachment()
        attachmentDraft = uri
        if (uri != null) viewModelScope.launch {
            val name = withContext(Dispatchers.IO) { runCatching { files.displayName(uri) }.getOrNull() }
            if (conversation?.key == selected.key && attachmentDraft == uri) attachmentDisplayName = name
        }
    }

    fun selectVoiceRecording(file: File): Boolean {
        if (conversation == null || chatAccessDenied || attachmentDraft != null) {
            file.delete()
            return false
        }
        val context = getApplication<Application>()
        attachmentDraft = FileProvider.getUriForFile(
            context, "${context.packageName}.chat-camera", file, "Voice message.m4a",
        )
        voiceDraft = file
        attachmentDisplayName = "Voice message"
        return true
    }

    private fun clearAttachment() {
        voiceDraft?.delete()
        voiceDraft = null
        attachmentDraft = null
        attachmentDisplayName = null
    }

    override fun onCleared() {
        clearAttachment()
        super.onCleared()
    }

    private fun uploadAttachment(uri: Uri) {
        val selected = conversation ?: return
        val caption = draft.trim()
        if (busy || chatAccessDenied || offline || caption.toByteArray().size > 4096) return
        stopTyping()
        val epoch = accessEpoch
        val replyId = replyTarget?.id
        uploading = true
        uploadPercent = null
        runRequest(
            request = {
                var lastProgress: Int? = null
                sendWithReply(replyId) {
                    files.upload(selected, uri, caption, replyId) { progress ->
                        if (progress != lastProgress) {
                            lastProgress = progress
                            viewModelScope.launch {
                                if (uploading) uploadPercent = progress
                            }
                        }
                    }
                }
            },
            onConnectionError = "Upload outcome unknown. Refresh the conversation before retrying.",
        ) {
            if (accessEpoch == epoch) {
                applySentMessage(it, replyId)
                clearAttachment()
                draft = ""
            }
        }
    }

    fun downloadVoice(messageId: String, file: File) {
        files.download(messageId) { file.outputStream() }
    }

    fun saveAttachment(messageId: String, destination: Uri) {
        if (chatAccessDenied || history?.messages?.none { it.id == messageId } != false) return
        runRequest(
            request = { files.save(messageId, destination) },
            onConnectionError = "Could not save the attachment. Check the destination before retrying.",
        ) { notice = "Attachment saved." }
    }

    fun previewAttachment(message: ChatMessage) {
        val attachment = message.attachment ?: return
        if (chatAccessDenied || !attachment.canPreview) return
        val epoch = accessEpoch
        runRequest({ files.preview(message.id) }) {
            if (accessEpoch == epoch) attachmentPreview = attachment.name to it
        }
    }

    fun closePreview() {
        attachmentPreview = null
    }

    fun messageActions(id: String) = connect.messageActions(id)

    fun deleteMessage(message: ChatMessage, forEveryone: Boolean) {
        if (chatAccessDenied || (forEveryone && !message.mine)) return
        val epoch = accessEpoch
        runRequest({ connect.deleteMessage(message, forEveryone) }) { deletedAt ->
            if (accessEpoch == epoch) applyLive(ChatEvent.Deleted(message.id, deletedAt))
        }
    }

    fun requestRemoval(message: ChatMessage) {
        runRequest({ connect.requestRemoval(message.id) }) { notice = "Removal request sent." }
    }

    fun refreshHistory() {
        val selected = conversation ?: return
        val identity = account ?: return
        val revision = chatRevision
        val epoch = accessEpoch
        val showCache = history == null
        runRequest(request = {
            if (showCache) {
                val cached = runCatching { cache.history(identity, selected) }.getOrNull()
                if (cached != null) withContext(Dispatchers.Main.immediate) {
                    if (accessEpoch == epoch && conversation?.key == selected.key && history == null) history = cached
                }
            }
            try {
                connect.history(selected)
            } catch (error: AuthFailure) {
                if (error.status == 403) runCatching { cache.forgetChat(identity, selected) }
                throw error
            }
        }, networkRead = true) {
            if (accessEpoch == epoch) replaceHistory(it, revision)
        }
        syncPlansInBackground(selected)
    }

    suspend fun loadQuotedMessage(id: String): Boolean {
        if (history?.messages?.any { it.id == id && it.deletedAt == null } == true) return true
        val selected = conversation ?: return false
        val epoch = accessEpoch
        val revision = chatRevision
        val olderMessages = mutableListOf<ChatMessage>()
        var cursor = history?.olderCursor ?: return false
        var next: String? = cursor
        try {
            withContext(Dispatchers.IO) { connect.messageActions(id) }
            while (conversation?.key == selected.key && accessEpoch == epoch) {
                val page = withContext(Dispatchers.IO) { connect.history(selected, cursor) }
                olderMessages += page.messages
                next = page.olderCursor
                if (page.messages.any { it.id == id } || next == null || next == cursor) break
                cursor = next
            }
        } catch (_: IOException) {
            return false
        }
        if (conversation?.key != selected.key || accessEpoch != epoch || chatAccessDenied) return false
        val current = history ?: return false
        replaceHistory(ChatPage(current.messages + olderMessages, next), revision)
        return history?.messages?.any { it.id == id && it.deletedAt == null } == true
    }

    fun replyThumbnail(messageId: String): Bitmap = files.preview(messageId)

    fun loadOlder() {
        val selected = conversation ?: return
        val page = history ?: return
        val cursor = page.olderCursor ?: return
        val revision = chatRevision
        val epoch = accessEpoch
        runRequest({ connect.history(selected, cursor) }) { older ->
            if (accessEpoch == epoch) {
                val combined = history?.messages.orEmpty() + older.messages
                replaceHistory(ChatPage(combined, older.olderCursor), revision)
            }
        }
    }

    fun setForeground(active: Boolean) {
        isInForeground = active
        if (active) {
            startLive()
            if (account != null && !busy) restorePushPreference()
        } else {
            stopLive()
            inviteRefresh?.cancel()
            inviteExpiry?.cancel()
        }
        updateCalendarSubscription()
    }

    private fun startLive() {
        val selected = conversation ?: return
        val user = account ?: return
        if (!isInForeground || chatAccessDenied || socketJob?.isActive == true) return
        socketJob = viewModelScope.launch {
            var backoff = 1_000L
            while (true) {
                connectionStatus = "Connecting…"
                try {
                    val restored = withContext(Dispatchers.IO) { session.restore() }
                    if (restored?.id != user.id) throw AuthFailure("Your session expired.", 401)
                    session.chatEvents(selected, user.id).collect { event ->
                        when (event) {
                            is ChatEvent.Connected -> {
                                sendFrame = event.send
                                val revision = chatRevision
                                val anchor = history?.messages?.firstOrNull()?.id
                                val page = catchUp(selected, anchor)
                                replaceHistory(page, revision)
                                timelinePlanCounts.clear()
                                syncPlansInBackground(selected)
                                offline = false
                                connectionStatus = "Live"
                                syncInvites()
                                backoff = 1_000L
                            }
                            is ChatEvent.PlanChanged -> {
                                if (rememberPlanEvent(event.eventId)) {
                                    timelinePlanCounts.remove(event.id)
                                    timelinePlanCountRevisions[event.id] = (timelinePlanCountRevisions[event.id] ?: 0) + 1
                                    syncPlansInBackground(selected)
                                }
                            }
                            is ChatEvent.InvitesChanged -> syncInvites(event.channelId)
                            is ChatEvent.Presence -> peerPresence = event
                            is ChatEvent.Typing -> remoteTyping(event)
                            is ChatEvent.Receipt -> applyLive(event)
                            is ChatEvent.Message -> {
                                if (!selected.channel && !event.message.mine) sendReceipt("delivered", event.message.id)
                                applyLive(event)
                            }
                            is ChatEvent.Deleted, is ChatEvent.Edited, is ChatEvent.RemovalRequested -> applyLive(event)
                        }
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: AuthFailure) {
                    resetSocketState()
                    if (error.status == 403 && selected.channel) {
                        clearConversationPlans()
                        detailsOpen = false
                        channelDetails = null
                        chatAccessDenied = true
                        accessEpoch++
                        cacheWrite?.cancelAndJoin()
                        withContext(Dispatchers.IO) { runCatching { cache.forgetChat(user, selected) } }
                        history = null
                        attachmentPreview = null
                        eventTail.clear()
                        connectionStatus = "Channel unavailable"
                        notice = "You no longer have access to this channel."
                        return@launch
                    }
                    if (error.status == 401) {
                        val restored = try {
                            withContext(Dispatchers.IO) { session.restore() }
                        } catch (_: IOException) {
                            user
                        }
                        if (restored == null) {
                            withContext(Dispatchers.IO) {
                                push.clearLocal(user.id)
                                clearOfflineIdentity()
                            }
                            resetHome()
                            account = null
                            notice = "Your session expired. Sign in again."
                            return@launch
                        }
                    }
                } catch (_: IOException) {
                    resetSocketState()
                    // The REST refresh action stays available while the socket reconnects.
                }
                connectionStatus = "Reconnecting…"
                delay(backoff + Random.nextLong(250))
                backoff = (backoff * 2).coerceAtMost(30_000L)
            }
        }
    }

    private fun stopLive() {
        resetSocketState()
        socketJob?.cancel()
        socketJob = null
    }

    private fun resetSocketState() {
        peerPresence = null
        stopTyping()
        sendFrame = null
        readJob?.cancel()
        sentReads.clear()
        typingExpiry.values.forEach { it.cancel() }
        typingExpiry.clear()
        typingCount = 0
    }

    private suspend fun catchUp(selected: Conversation, anchor: String?): ChatPage {
        var page = withContext(Dispatchers.IO) { connect.history(selected) }
        val messages = page.messages.toMutableList()
        // Older pages remain available through the Load older action.
        repeat(19) {
            val cursor = page.olderCursor
            if (anchor == null || cursor == null || messages.any { it.id == anchor }) {
                return ChatPage(messages.distinctBy { it.id }, cursor)
            }
            page = withContext(Dispatchers.IO) { connect.history(selected, cursor) }
            messages += page.messages
        }
        return ChatPage(messages.distinctBy { it.id }, page.olderCursor)
    }

    private fun applyLive(event: ChatEvent) {
        if (event is ChatEvent.Deleted && (replyTarget?.id == event.id || editTarget?.id == event.id)) {
            val removedReply = replyTarget?.id == event.id
            clearMessageAction()
            if (BuildConfig.MESSAGE_ACTIONS_ENABLED) {
                if (replyTarget?.id == event.id) replyTarget = null
                notice = if (removedReply) "Original message was removed. Your draft is still here."
                    else "The message you were editing was deleted."
            }
        }
        if (event is ChatEvent.Receipt) {
            val status = maxOf(knownReceipts[event.id] ?: MessageReceipt.Sent, event.status)
            knownReceipts[event.id] = status
            if (knownReceipts.size > 512) knownReceipts.remove(knownReceipts.keys.first())
        }
        if (event is ChatEvent.Message && eventTail.any { (_, prior) ->
                prior is ChatEvent.Deleted && prior.id == event.message.id
            }) return
        eventTail.addLast(++chatRevision to event)
        if (eventTail.size > 256) eventTail.removeFirst()
        val page = history ?: ChatPage(emptyList(), null)
        history = ChatPage(applyEvent(page.messages, event), page.olderCursor)
        persistRecentHistory()
    }

    private fun replaceHistory(page: ChatPage, revision: Int) {
        if (eventTail.isNotEmpty() && revision < eventTail.first().first - 1) return
        val updated = eventTail.fold(page.messages) { messages, (sequence, event) ->
            if (sequence > revision) applyEvent(messages, event) else messages
        }
        history = ChatPage(updated.distinctBy { it.id }.map(::withReceipt), page.olderCursor)
        persistRecentHistory()
    }

    private fun persistRecentHistory() {
        val identity = account ?: return
        val selected = conversation ?: return
        val page = history ?: return
        cacheWrite?.cancel()
        cacheWrite = viewModelScope.launch(Dispatchers.IO) {
            delay(250)
            runCatching { cache.saveHistory(identity, selected, page) }
        }
    }

    private fun applyEvent(messages: List<ChatMessage>, event: ChatEvent): List<ChatMessage> =
        when (event) {
            is ChatEvent.Message -> {
                val incoming = event.message
                if (messages.none { it.id == incoming.id }) listOf(withReceipt(incoming)) + messages
                else if (incoming.replyToId == null) messages
                else messages.map { it.withReplyReferenceFrom(incoming) }
            }
            is ChatEvent.Edited -> messages.map {
                if (it.id == event.id && it.deletedAt == null && (it.editedAt == null ||
                        Instant.parse(event.editedAt) > Instant.parse(it.editedAt))) {
                    it.copy(content = event.content, editedAt = event.editedAt)
                } else it
            }
            is ChatEvent.Deleted -> if (event.deletedAt == null) messages.filterNot { it.id == event.id }
                else messages.map {
                    if (it.id == event.id) it.copy(content = "", attachment = null, replyToId = null,
                        editedAt = null, deletedAt = event.deletedAt, removalRequested = false)
                    else it
                }
            is ChatEvent.RemovalRequested -> messages.map {
                if (it.id == event.id && it.mine && it.deletedAt == null) it.copy(removalRequested = true) else it
            }
            is ChatEvent.Receipt -> messages.map { if (it.id == event.id) withReceipt(it) else it }
            is ChatEvent.Connected, is ChatEvent.Presence, is ChatEvent.Typing,
            is ChatEvent.PlanChanged, is ChatEvent.InvitesChanged -> messages
        }

    private fun withReceipt(message: ChatMessage): ChatMessage {
        val status = knownReceipts[message.id] ?: return message
        return if (message.mine && status > message.receipt) message.copy(receipt = status) else message
    }

    suspend fun loadTimelinePlanCounts(id: String, revision: Int) {
        if (timelinePlanCounts[id] != null) return
        val chat = conversation ?: return
        try {
            val counts = withContext(Dispatchers.IO) { planApi.counts(id) }
            if (conversation?.key == chat?.key && !chatAccessDenied && (timelinePlanCountRevisions[id] ?: 0) == revision) {
                timelinePlanCounts[id] = counts
            }
        } catch (_: IOException) {
            // A stale card remains usable through its details and refresh actions.
        }
    }

    fun openPlan(id: String) {
        if (busy) return
        selectedPlanId = id
        planDetail = null
        refreshPlan()
    }

    fun refreshPlan() {
        val id = selectedPlanId ?: return
        runRequest({ planApi.open(id) }) { planDetail = it }
    }

    fun closePlan() {
        if (busy) return
        selectedPlanId = null
        planDetail = null
        clearNotice()
    }

    fun startNewPlan() {
        if (!busy && !offline && !chatAccessDenied && conversation != null) {
            closePlan()
            startPlanEditor()
        }
    }

    fun startPlanEditor() {
        if (!busy) {
            clearNotice()
            planEditor = true
        }
    }

    fun cancelPlanEditor() {
        if (!busy) {
            clearNotice()
            planEditor = false
        }
    }

    fun savePlan(input: PlanInput, revision: String?) {
        val current = planDetail?.plan
        val chat = conversation
        if (revision == null && chat == null) return
        if (revision != null && current == null) return
        runRequest({
            if (revision == null) planApi.create(checkNotNull(chat), input)
            else planApi.update(checkNotNull(current).id, revision, input)
        }) { plan ->
            updatePlan(plan)
            planEditor = false
            if (revision == null && chat != null) syncPlansInBackground(chat)
        }
    }

    fun setPlanStatus(status: String) {
        val detail = planDetail ?: return
        runRequest({ planApi.setStatus(detail.plan, status) }) { updatePlan(it) }
    }

    private fun rememberPlanEvent(id: String): Boolean {
        if (!planEventIds.add(id)) return false
        if (planEventIds.size > 256) planEventIds.remove(planEventIds.first())
        return true
    }

    private fun updateCalendarSubscription() {
        val user = account
        if (!isInForeground || conversation != null || user == null) {
            calendarSocket?.cancel()
            calendarSocket = null
            return
        }
        if (calendarSocket?.isActive == true) return
        calendarSocket = viewModelScope.launch {
            var delayMs = 1_000L
            while (true) {
                try {
                    val restored = withContext(Dispatchers.IO) { session.restore() }
                    if (restored?.id != user.id) return@launch
                    session.chatEvents(null, user.id).collect { event ->
                        when (event) {
                            is ChatEvent.Connected -> {
                                delayMs = 1_000L
                                if (tab == ConnectTab.Plans) syncPlansInBackground(null)
                                syncInvites()
                            }
                            is ChatEvent.PlanChanged -> if (tab == ConnectTab.Plans && rememberPlanEvent(event.eventId)) syncPlansInBackground(null)
                            is ChatEvent.InvitesChanged -> syncInvites(event.channelId)
                            else -> Unit
                        }
                    }
                } catch (_: IOException) {
                    // The calendar still offers manual refresh while reconnecting.
                }
                delay(delayMs + Random.nextLong(250))
                delayMs = (delayMs * 2).coerceAtMost(30_000L)
            }
        }
    }

    fun deletePlan() {
        val plan = planDetail?.plan ?: return
        runRequest({ planApi.delete(plan.id) }) {
            planRevision++
            plans = plans.filterNot { it.id == plan.id }
            conversationPlans = conversationPlans.filterNot { it.id == plan.id }
            selectedPlanId = null
            planDetail = null
        }
    }

    fun respondToPlan(response: String) {
        val detail = planDetail ?: return
        runRequest({ planApi.rsvp(detail.plan.id, response) }) {
            planRevision++
            planDetail = detail.copy(participation = it)
            timelinePlanCounts[detail.plan.id] = PlanCounts(it.inCount, it.maybeCount, it.cantMakeItCount)
        }
    }

    fun createPlanPoll(question: String, options: List<String>) {
        val detail = planDetail ?: return
        runRequest({ planApi.createPoll(detail.plan.id, question, options) }) {
            planRevision++
            planDetail = detail.copy(poll = it)
        }
    }

    fun voteOnPlan(ids: Set<String>) {
        val detail = planDetail ?: return
        runRequest({ planApi.vote(detail.plan.id, ids) }) {
            planRevision++
            planDetail = detail.copy(poll = it)
        }
    }

    private fun updatePlan(plan: Plan) {
        planRevision++
        val detail = planDetail
        if (detail?.plan?.id == plan.id) planDetail = detail.copy(plan = plan)
        if (conversation != null) conversationPlans = (listOf(plan) + conversationPlans).distinctBy { it.id }
        if (account?.id == plan.creatorId) plans = (listOf(plan) + plans).distinctBy { it.id }
    }

    private fun syncPlansInBackground(chat: Conversation?) {
        planSync?.cancel()
        planSync = viewModelScope.launch {
            delay(250)
            while (busy) delay(100)
            val revision = planRevision
            fun active() = isInForeground && account != null && conversation?.key == chat?.key &&
                (chat != null && !chatAccessDenied || chat == null && tab == ConnectTab.Plans)
            if (!active()) return@launch
            try {
                val list = withContext(Dispatchers.IO) {
                    if (chat == null) planApi.mine() else planApi.forConversation(chat)
                }
                if (!active() || planRevision != revision) return@launch
                if (chat == null) plans = list else conversationPlans = list
                val openId = selectedPlanId ?: return@launch
                val detail = if (list.any { it.id == openId }) {
                    withContext(Dispatchers.IO) { planApi.open(openId) }
                } else {
                    null
                }
                if (active() && selectedPlanId == openId && !busy && planRevision == revision) {
                    if (detail == null) {
                        selectedPlanId = null
                        planEditor = false
                        notice = "This plan is no longer available."
                    }
                    planDetail = detail
                }
            } catch (_: IOException) {
                // Keep the last successful response and allow the regular refresh action.
            }
        }
    }

    private fun clearConversationPlans() {
        planSync?.cancel()
        conversationPlans = emptyList()
        timelinePlanCounts.clear()
        timelinePlanCountRevisions.clear()
        selectedPlanId = null
        planDetail = null
        planEditor = false
    }

    fun openConversationDetails() {
        if (busy || chatAccessDenied) return
        detailsOpen = true
        refreshConversationDetails()
    }

    fun closeConversationDetails() {
        if (!busy) {
            detailsOpen = false
            clearNotice()
        }
    }

    fun refreshConversationDetails() {
        val selected = conversation ?: return
        val user = account ?: return
        if (!selected.channel) return
        val epoch = accessEpoch
        runRequest({ connect.channelDetails(selected, user.id) }) {
            if (epoch == accessEpoch) channelDetails = it
        }
    }

    fun renameConversation(name: String) {
        val selected = conversation?.takeIf { it.channel } ?: return
        runRequest({ connect.renameChannel(selected, name.trim()) }) {
            val renamed = selected.copy(name = name.trim())
            if (conversation?.id == selected.id && !chatAccessDenied) {
                conversation = renamed
                conversations = conversations.map { if (it.key == renamed.key) renamed else it }
            }
        }
    }

    fun addMember(person: Conversation) {
        val selected = conversation?.takeIf { it.channel } ?: return
        runRequest({ connect.addChannelMember(selected, person) }) {
            if (chatAccessDenied) return@runRequest
            val detail = channelDetails ?: return@runRequest
            channelDetails = detail.copy(
                members = detail.members + ChannelMember(person.id, person.name, "member"),
                eligibleFriends = detail.eligibleFriends.filterNot { it.id == person.id },
            )
        }
    }

    fun removeMember(member: ChannelMember) {
        val selected = conversation?.takeIf { it.channel } ?: return
        runRequest({ connect.removeChannelMember(selected, member) }) {
            val detail = channelDetails ?: return@runRequest
            channelDetails = detail.copy(members = detail.members.filterNot { it.id == member.id })
        }
    }

    fun updateMemberRole(member: ChannelMember, role: String) {
        val selected = conversation?.takeIf { it.channel } ?: return
        runRequest({ connect.updateChannelRole(selected, member, role) }) {
            val detail = channelDetails ?: return@runRequest
            channelDetails = detail.copy(members = detail.members.map {
                if (it.id == member.id) it.copy(role = role) else it
            })
        }
    }

    fun removeFriend(person: Conversation) {
        runRequest({ connect.removeFriend(person) }) {
            conversations = conversations.filterNot { it.key == person.key }
            if (conversation?.key == person.key) closeConversation(force = true)
        }
    }

    private fun syncInvites(changedChannel: String? = null) {
        if (!BuildConfig.GROUP_INVITES_ENABLED) return
        val identity = account ?: return
        inviteRefresh?.cancel()
        inviteRefresh = viewModelScope.launch {
            delay(200)
            while (busy) delay(100)
            val channel = inviteChannel.takeIf { invitesOpen }
            try {
                val inbox = withContext(Dispatchers.IO) { inviteApi.list(null) }
                if (account?.id != identity.id || !isInForeground) return@launch
                updateInviteBadge(inbox)
                val currentTab = tab
                if (changedChannel != null && conversation == null && currentTab in setOf(ConnectTab.Chats, ConnectTab.Channels)) {
                    val updatedConversations = withContext(Dispatchers.IO) {
                        try {
                            if (currentTab == ConnectTab.Chats) {
                                connect.chats().takeIf { it.unavailable == null }?.items
                            } else {
                                connect.channels()
                            }
                        } catch (_: IOException) {
                            null
                        }
                    }
                    if (updatedConversations != null && account?.id == identity.id && tab == currentTab && conversation == null && !busy) {
                        conversations = updatedConversations
                        if (currentTab == ConnectTab.Chats) refreshChatSummaries(identity, ConversationList(updatedConversations))
                    }
                }
                if (!invitesOpen || inviteChannel?.key != channel?.key) return@launch
                val updated = if (channel == null) inbox else if (changedChannel == null || channel.id == changedChannel) {
                    withContext(Dispatchers.IO) { inviteApi.list(channel) }
                } else return@launch
                if (invitesOpen && inviteChannel?.key == channel?.key && account?.id == identity.id && !busy) {
                    groupInvites = updated
                }
            } catch (_: IOException) {
                // Keep the last badge until another event, reconnect or manual refresh.
            }
        }
    }

    private fun updateInviteBadge(inbox: List<GroupInvite>) {
        pendingInviteCount = inbox.size
        inviteExpiry?.cancel()
        val deadline = inbox.mapNotNull { invite ->
            runCatching { Instant.parse(invite.expiresAt).toEpochMilli() }.getOrNull()
        }.minOrNull() ?: return
        inviteExpiry = viewModelScope.launch {
            delay((deadline - System.currentTimeMillis()).coerceAtLeast(1_000))
            if (isInForeground) syncInvites()
        }
    }

    fun openInvites(channel: Conversation? = null) {
        if (busy) return
        inviteChannel = channel
        groupInvites = emptyList()
        inviteTarget = null
        invitesOpen = true
        refreshInvites()
    }

    fun refreshInvites() {
        val selected = inviteChannel
        runRequest({ inviteApi.list(selected) }) {
            groupInvites = it
            if (selected == null) updateInviteBadge(it)
        }
    }

    fun closeInvites() {
        if (busy) return
        invitesOpen = false
        inviteTarget = null
        groupInvites = emptyList()
        clearNotice()
    }

    fun clearInviteTarget() {
        inviteTarget = null
    }

    fun lookupInvite(publicId: String) {
        val channel = inviteChannel ?: return
        inviteTarget = null
        runRequest({ inviteApi.lookup(channel, publicId) }) { inviteTarget = it }
    }

    fun createInvite(target: InviteTarget) {
        val channel = inviteChannel ?: return
        runRequest({
            inviteApi.invite(channel, target)
            runCatching { inviteApi.list(channel) }.getOrNull()
        }) {
            if (it != null) groupInvites = it
            inviteTarget = target.copy(relationship = "invited")
            notice = "Invite sent."
        }
    }

    fun addInvitedConnection(target: InviteTarget) {
        val channel = inviteChannel ?: return
        runRequest({ connect.addChannelMember(channel, Conversation(target.id, target.name, false)) }) {
            inviteTarget = target.copy(relationship = "member")
            notice = "Member added."
            channelDetails = channelDetails?.let { detail ->
                detail.copy(
                    members = (detail.members + ChannelMember(target.id, target.name, "member")).distinctBy { it.id },
                    eligibleFriends = detail.eligibleFriends.filterNot { it.id == target.id },
                )
            }
        }
    }

    fun respondToInvite(invite: GroupInvite, accept: Boolean) {
        runRequest({ inviteApi.respond(invite, accept) }) { channel ->
            groupInvites = groupInvites.filterNot { it.id == invite.id }
            if (channel != null && tab in setOf(ConnectTab.Chats, ConnectTab.Channels)) {
                conversations = (listOf(channel) + conversations).distinctBy { it.key }
            }
            updateInviteBadge(groupInvites)
            notice = if (accept) "Joined the channel." else "Invite declined."
        }
    }

    fun cancelInvite(invite: GroupInvite) {
        runRequest({ inviteApi.cancel(invite) }) {
            groupInvites = groupInvites.filterNot { it.id == invite.id }
            if (inviteTarget?.relationship == "invited") inviteTarget = null
        }
    }

    fun openFriendDirectory(destination: FriendDirectory) {
        if (busy) return
        clearNotice()
        friendDirectory = destination
        directoryPeople = emptyList()
        directoryLoaded = false
        if (destination != FriendDirectory.Search) {
            runRequest({ connect.friendRequests(destination == FriendDirectory.Outgoing) }) {
                directoryPeople = it
                directoryLoaded = true
            }
        }
    }

    fun clearFriendSearch() {
        directoryPeople = emptyList()
        directoryLoaded = false
        clearNotice()
    }

    fun searchFriends(username: String) {
        if (busy) return
        clearFriendSearch()
        runRequest({ connect.searchFriends(username) }) { results ->
            directoryPeople = results
            directoryLoaded = true
        }
    }

    fun sendFriendRequest(person: Conversation) {
        runRequest({ connect.sendFriendRequest(person) }) {
            directoryPeople = directoryPeople.filterNot { it.id == person.id }
            notice = "Request sent to ${person.name}."
        }
    }

    fun cancelFriendRequest(person: Conversation) {
        runRequest({ connect.cancelFriendRequest(person) }) {
            directoryPeople = directoryPeople.filterNot { it.id == person.id }
            notice = "Request to ${person.name} cancelled."
        }
    }

    fun respondToFriendRequest(person: Conversation, accept: Boolean) {
        runRequest({ connect.respondToFriendRequest(person, accept) }) {
            directoryPeople = directoryPeople.filterNot { it.id == person.id }
            if (accept && (tab == ConnectTab.Chats || tab == ConnectTab.Friends)) {
                conversations = (listOf(person) + conversations).distinctBy { it.key }
            }
            notice = if (accept) "Request from ${person.name} accepted." else "Request from ${person.name} declined."
        }
    }

    private fun resetHome() {
        clearMessageAction()
        chatSummaryRefresh?.cancel()
        dmReadJob?.cancel()
        pendingDmRead = null
        offline = false
        conversationDrafts.clear()
        pushEnabled = false
        pushSync?.cancel()
        pendingPush = null
        cacheWrite?.cancel()
        stopLive()
        clearConversationPlans()
        detailsOpen = false
        channelDetails = null
        invitesOpen = false
        inviteRefresh?.cancel()
        inviteExpiry?.cancel()
        pendingInviteCount = 0
        inviteChannel = null
        inviteTarget = null
        groupInvites = emptyList()
        planEventIds.clear()
        calendarSocket?.cancel()
        calendarSocket = null
        eventTail.clear()
        knownReceipts.clear()
        accessEpoch++
        chatAccessDenied = false
        tab = ConnectTab.Chats
        conversations = emptyList()
        plans = emptyList()
        conversation = null
        draft = ""
        clearAttachment()
        attachmentPreview = null
        history = null
        friendDirectory = FriendDirectory.Search
        directoryPeople = emptyList()
        directoryLoaded = false
    }

    fun clearNotice() {
        registered = false
        notice = null
    }

    private fun <T> runRequest(
        request: suspend () -> T,
        networkRead: Boolean = false,
        onConnectionError: String? = null,
        onSuccess: (T) -> Unit,
    ) {
        if (busy) return
        busy = true
        notice = null
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) { request() }
                if (networkRead) offline = false
                onSuccess(result)
            } catch (error: AuthFailure) {
                if (error.status == 401 && account != null && withContext(Dispatchers.IO) {
                    try {
                        session.restore() == null
                    } catch (_: IOException) {
                        false
                    }
                }) {
                    val expiredAccount = account?.id
                    withContext(Dispatchers.IO) {
                        expiredAccount?.let { push.clearLocal(it) }
                        clearOfflineIdentity()
                        session.clear()
                    }
                    resetHome()
                    account = null
                    notice = "Your session expired. Sign in again."
                } else if (error.status == 403 && networkRead && conversation?.channel == true) {
                    stopLive()
                    clearConversationPlans()
                    chatAccessDenied = true
                    accessEpoch++
                    cacheWrite?.cancelAndJoin()
                    val identity = account
                    val chat = conversation
                    if (identity != null && chat != null) withContext(Dispatchers.IO) {
                        runCatching { cache.forgetChat(identity, chat) }
                    }
                    history = null
                    notice = "You no longer have access to this channel."
                } else {
                    if (networkRead && (error.status ?: 0) >= 500) offline = true
                    notice = error.message
                }
            } catch (error: IOException) {
                if (networkRead) offline = true
                notice = onConnectionError ?: when (error) {
                    is UnknownHostException -> "Could not find the Onechat server. Check your internet connection."
                    is InterruptedIOException -> "The Onechat server took too long to respond. Try again."
                    is javax.net.ssl.SSLException -> "Could not establish a secure connection to Onechat."
                    else -> "Could not connect to Onechat. Check your connection and try again."
                }
            } catch (_: GeneralSecurityException) {
                notice = "Secure session storage is unavailable. Try again."
            } catch (_: SecurityException) {
                notice = "Android denied access to the selected file."
            } finally {
                uploading = false
                busy = false
                openPendingPush()
            }
        }
    }
}
