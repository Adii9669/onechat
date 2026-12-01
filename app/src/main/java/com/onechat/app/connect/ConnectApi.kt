package com.onechat.app.connect

import com.onechat.app.BuildConfig
import com.onechat.app.auth.AuthFailure
import com.onechat.app.auth.AuthSession
import java.io.IOException
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

internal enum class ConnectTab(val title: String) {
    Chats("Chats"), Channels("Channels"), Friends("Friends"), Plans("Plans"),
}

internal data class Conversation(
    val id: String,
    val name: String,
    val channel: Boolean,
    val preview: String? = null,
    val lastMessageAt: String? = null,
    val unread: Int? = null,
) {
    val key get() = if (channel) "channel:$id" else "dm:$id"
}

internal data class ChatMessage(
    val id: String,
    val content: String,
    val sender: String?,
    val createdAt: String,
    val mine: Boolean,
    val attachment: ChatAttachment?,
    val receipt: MessageReceipt,
    val replyToId: String? = null,
    val editedAt: String? = null,
    val deletedAt: String? = null,
    val removalRequested: Boolean = false,
)
internal enum class MessageReceipt {
    Sent, Delivered, Read;

    companion object {
        fun parse(value: String): MessageReceipt? = entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
    }
}

internal data class MessageEditVersion(val content: String, val editedAt: String?, val conflict: Boolean)

internal data class MessageActions(
    val reply: Boolean,
    val edit: Boolean,
    val copy: Boolean,
    val deleteForMe: Boolean,
    val deleteForEveryone: Boolean,
    val requestRemoval: Boolean,
)

internal data class ChatPage(val messages: List<ChatMessage>, val olderCursor: String?)

internal data class ChannelMember(val id: String, val name: String, val role: String)
internal data class ChannelDetails(val members: List<ChannelMember>, val eligibleFriends: List<Conversation>)

internal data class ConversationList(val items: List<Conversation>, val unavailable: String? = null)

internal class ConnectApi(private val session: AuthSession) {
    fun summaries(): List<Conversation> = decode {
        JSONArray(session.getConversationSummaries()).objects {
            Conversation(
                id = it.getString("id"),
                name = it.getString("name"),
                channel = it.getString("kind") == "channel",
                preview = it.optString("preview").takeUnless { value -> value.isBlank() || it.isNull("preview") }?.chatPollPreview(),
                lastMessageAt = it.optString("lastMessageAt").takeUnless { value -> value.isBlank() || it.isNull("lastMessageAt") },
                unread = if (it.isNull("unread")) null else it.getInt("unread"),
            )
        }
    }

    fun chats(): ConversationList {
        val friends = try {
            friends()
        } catch (failure: IOException) {
            val channels = try {
                channels()
            } catch (channelFailure: IOException) {
                if ((failure as? AuthFailure)?.status == 401) throw failure
                throw channelFailure
            }
            return ConversationList(channels, "Direct messages are unavailable. Refresh to retry.")
        }
        return try {
            ConversationList(friends + channels())
        } catch (_: IOException) {
            ConversationList(friends, "Channels are unavailable. Refresh to retry.")
        }
    }

    fun channels() = decode {
        val array = JSONObject(session.get("/api/channels/")).optJSONArray("channels") ?: JSONArray()
        array.objects { Conversation(it.getString("id"), it.getString("name"), channel = true) }
    }

    fun friends() = decode {
        JSONArray(session.get("/api/friends"))
            .objects { Conversation(it.getString("id"), it.getString("name"), channel = false) }
    }

    fun searchFriends(username: String) = decode {
        val matches = JSONObject(session.get("/api/users", mapOf("username" to username))).getJSONArray("users")
            .objects { Conversation(it.getString("id"), it.getString("username"), channel = false) }
        if (matches.isEmpty()) return@decode matches

        val unavailable = (friends() + friendRequests(outgoing = false) + friendRequests(outgoing = true))
            .mapTo(hashSetOf()) { it.id }
        matches.filterNot { it.id in unavailable }
    }

    fun friendRequests(outgoing: Boolean) = decode {
        val type = if (outgoing) "outgoing" else "incoming"
        JSONObject(session.get("/api/friend-requests/", mapOf("type" to type))).getJSONArray("send")
            .objects { Conversation(it.getString("id"), it.getString("name"), channel = false) }
    }

    fun removeFriend(person: Conversation) {
        session.mutate("/api/friends/${person.id}", "DELETE")
    }

    fun channelDetails(channel: Conversation, accountId: String) = decode {
        val body = JSONObject(session.get("/api/channels/${channel.id}/members/"))
        val members = body.getJSONObject("members").getJSONArray("members").objects {
            ChannelMember(it.getString("userID"), it.getString("username"), it.getString("role"))
        }
        val role = members.firstOrNull { it.id == accountId }?.role
        val memberIds = members.mapTo(hashSetOf()) { it.id }
        val eligible = if (role == "owner" || role == "admin") friends().filter { it.id !in memberIds }
        else emptyList()
        ChannelDetails(members, eligible)
    }

    fun renameChannel(channel: Conversation, name: String) {
        session.put("/api/channels/${channel.id}/", JSONObject().put("name", name))
    }

    fun addChannelMember(channel: Conversation, member: Conversation) {
        session.post("/api/channels/${channel.id}/members/${member.id}", JSONObject())
    }

    fun removeChannelMember(channel: Conversation, member: ChannelMember) {
        session.mutate("/api/channels/${channel.id}/members/${member.id}/", "DELETE")
    }

    fun updateChannelRole(channel: Conversation, member: ChannelMember, role: String) {
        session.put("/api/channels/${channel.id}/members/${member.id}/role", JSONObject().put("role", role))
    }

    fun sendFriendRequest(person: Conversation) {
        session.post("/api/friend-requests/", JSONObject().put("userId", person.id))
    }

    fun cancelFriendRequest(person: Conversation) {
        session.mutate("/api/friend-requests/${person.id}/outgoing", "DELETE")
    }

    fun respondToFriendRequest(person: Conversation, accept: Boolean) {
        val path = "/api/friend-requests/${person.id}"
        if (accept) session.put("$path/accept", JSONObject().put("userId", person.id))
        else session.mutate("$path/", "DELETE")
    }

    fun createChannel(name: String) = decode {
        val channel = JSONObject(session.post("/api/channels/", JSONObject().put("name", name)))
        Conversation(channel.getString("id"), channel.getString("name"), channel = true)
    }

    fun history(conversation: Conversation, cursor: String? = null) = decode {
        val kind = if (conversation.channel) "channel" else "dm"
        val query = buildMap {
            put("limit", "50")
            put("cursorFormat", "stable")
            if (cursor != null) put("cursor", cursor)
        }
        val json = JSONObject(session.get("/api/chats/$kind/${conversation.id}", query))
        val messages = json.optJSONArray("messages") ?: JSONArray()
        ChatPage(
            messages.objects { chatMessage(it) }.asReversed().distinctBy { it.id },
            json.optString("nextCursor").takeIf {
                json.optBoolean("hasMore") && !json.isNull("nextCursor") && it.isNotBlank() && it != cursor
            },
        )
    }

    fun markChannelRead(channel: Conversation, messageId: String) {
        session.put("/api/chats/channel/${channel.id}/read", JSONObject().put("messageId", messageId))
    }

    fun markDmRead(conversation: Conversation, messageId: String) {
        session.put("/api/chats/dm/${conversation.id}/read", JSONObject().put("messageId", messageId))
    }

    fun sendMessage(conversation: Conversation, text: String, replyToId: String? = null) = decode {
        val kind = if (conversation.channel) "channel" else "dm"
        val target = if (conversation.channel) "channelId" else "receiverId"
        val body = JSONObject().put("type", kind).put(target, conversation.id).put("content", text).put("replyToId", replyToId)
        chatMessage(JSONObject(session.post("/api/messages", body)))
    }

    fun messageActions(id: String): MessageActions = decode {
        val json = JSONObject(session.get("/api/messages/$id/actions"))
        MessageActions(
            reply = json.getBoolean("reply"),
            edit = json.getBoolean("edit"),
            copy = json.getBoolean("copy"),
            deleteForMe = json.getBoolean("deleteForMe"),
            deleteForEveryone = json.getBoolean("deleteForEveryone"),
            requestRemoval = json.optBoolean("requestRemoval"),
        )
    }

    fun editMessage(id: String, content: String): ChatEvent.Edited = decode {
        val updated = JSONObject(session.put("/api/messages/$id", JSONObject().put("content", content)))
        ChatEvent.Edited(id, updated.getString("content"), updated.getString("editedAt"))
    }

    fun reviseMessage(message: ChatMessage, content: String): MessageEditVersion = decode {
        val body = JSONObject().put("content", content).put("expectedEditedAt", message.editedAt ?: JSONObject.NULL)
        var conflict = false
        val response = try {
            session.patch("/api/messages/${message.id}", body)
        } catch (error: AuthFailure) {
            if (error.status != 409 || error.conflictBody == null) throw error
            conflict = true
            error.conflictBody
        }
        val json = JSONObject(response)
        MessageEditVersion(
            json.getString("content"),
            json.optString("editedAt").takeUnless { json.isNull("editedAt") },
            conflict,
        )
    }

    fun chatPollVotes(messageId: String, choices: Set<Int>?): ChatPollVotes = decode {
        val path = "/api/messages/$messageId/poll"
        val response = if (choices == null) session.get(path)
            else session.put(path, JSONObject().put("choices", JSONArray(choices.toList())))
        ChatPollVotes.decode(JSONObject(response))
    }

    fun deleteMessage(message: ChatMessage, forEveryone: Boolean): String? {
        val scope = if (forEveryone) "everyone" else "me"
        val resultQuery = if (BuildConfig.MESSAGE_ACTIONS_ENABLED) "?result=1" else ""
        val body = session.delete("/api/messages/${message.id}$resultQuery", JSONObject().put("scope", scope))
        return body.takeIf { it.isNotBlank() }?.let { decode { JSONObject(it).optString("deletedAt").takeIf(String::isNotBlank) } }
    }

    fun requestRemoval(id: String) {
        session.post("/api/messages/$id/removal-request", JSONObject())
    }

    private fun <T> JSONArray.objects(map: (JSONObject) -> T): List<T> =
        List(length()) { map(getJSONObject(it)) }

    private fun <T> decode(read: () -> T): T = try {
        read()
    } catch (_: JSONException) {
        throw AuthFailure("Onechat returned an unexpected response. Try refreshing.")
    }
}

internal fun enrichChats(chats: List<Conversation>, summaries: List<Conversation>): List<Conversation> {
    val byKey = chats.associateBy { it.key }
    val enriched = summaries.mapNotNull { summary ->
        byKey[summary.key]?.copy(
            preview = summary.preview,
            lastMessageAt = summary.lastMessageAt,
            unread = summary.unread,
        )
    }.distinctBy { it.key }
    val enrichedKeys = enriched.mapTo(hashSetOf()) { it.key }
    return enriched + chats.filterNot { it.key in enrichedKeys }
}

internal fun chatMessage(json: JSONObject, mine: Boolean = json.optBoolean("isMine")) = ChatMessage(
    id = json.getString("id"),
    content = json.optString("content").takeUnless { json.isNull("content") }.orEmpty(),
    sender = json.optJSONObject("sender")?.optString("name"),
    createdAt = json.optString("createdAt"),
    mine = mine,
    attachment = json.chatAttachment(),
    receipt = MessageReceipt.parse(json.optString("status")) ?: MessageReceipt.Sent,
    replyToId = json.optString("replyToId").takeUnless { json.isNull("replyToId") },
    editedAt = json.optString("editedAt").takeUnless { json.isNull("editedAt") },
    deletedAt = json.optString("deletedAt").takeIf { BuildConfig.MESSAGE_ACTIONS_ENABLED && it.isNotBlank() },
    removalRequested = BuildConfig.MESSAGE_ACTIONS_ENABLED && json.optBoolean("removalRequested"),
)

internal val ChatMessage.canEdit: Boolean get() = mine && deletedAt == null && when {
    attachment != null -> BuildConfig.MESSAGE_ACTIONS_ENABLED && !attachment.canPlayAudio
    else -> content.isNotBlank() && content.chatPoll() == null
}
internal fun ChatMessage.quoteText(): String =
    content.chatPoll()?.question ?: when {
        attachment?.canPlayAudio == true -> "Voice message"
        attachment?.canPreview == true -> "Photo"
        attachment != null -> attachment.name
        content.isNotBlank() -> content.trim()
        else -> "Message"
    }

internal fun ChatMessage.withReplyReferenceFrom(incoming: ChatMessage): ChatMessage =
    if (id == incoming.id && deletedAt == null && replyToId == null && incoming.replyToId != null) {
        copy(replyToId = incoming.replyToId)
    } else this
