package com.onechat.app.connect

import com.onechat.app.auth.AuthFailure
import com.onechat.app.auth.AuthSession
import java.io.IOException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.callbackFlow
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject

internal sealed interface ChatEvent {
    data class Connected(val send: (JSONObject) -> Boolean) : ChatEvent
    data class Typing(val userId: String, val active: Boolean) : ChatEvent
    data class InvitesChanged(val channelId: String) : ChatEvent
    data class PlanChanged(val id: String, val eventId: String) : ChatEvent
    data class Receipt(val id: String, val status: MessageReceipt) : ChatEvent
    data class Message(val message: ChatMessage) : ChatEvent
    data class Deleted(val id: String) : ChatEvent
}

internal fun AuthSession.chatEvents(conversation: Conversation?, userId: String) = callbackFlow {
    val joinDeadline = launch {
        delay(15_000)
        close(IOException("Live chat join timed out."))
    }
    val socket = openSocket(object : WebSocketListener() {
        private fun offer(socket: WebSocket, event: ChatEvent) {
            if (event is ChatEvent.Connected) joinDeadline.cancel()
            if (trySend(event).isFailure) {
                close(IOException("Live chat needs to catch up."))
                socket.cancel()
            }
        }

        override fun onOpen(webSocket: WebSocket, response: Response) {
            if (conversation?.channel == true) {
                val join = JSONObject().put("type", "join_channel").put("channelId", conversation.id)
                if (!webSocket.send(join.toString())) close(IOException("Could not join the channel."))
            } else {
                offer(webSocket, ChatEvent.Connected { webSocket.send(it.toString()) })
            }
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            val envelope = runCatching { JSONObject(text) }.getOrNull() ?: return
            when (val type = envelope.optString("type")) {
                "typing_start", "typing_stop" -> {
                    val sender = envelope.optString("user_id")
                    if (conversation?.channel == true && envelope.optString("channelId") == conversation.id &&
                        sender.isNotBlank() && sender != userId
                    ) offer(webSocket, ChatEvent.Typing(sender, type == "typing_start"))
                    return
                }
                "message.status" -> {
                    if (conversation?.channel != false) return
                    val id = envelope.optString("message_id")
                    val status = MessageReceipt.parse(envelope.optString("status")) ?: return
                    if (id.isNotBlank()) offer(webSocket, ChatEvent.Receipt(id, status))
                    return
                }
            }
            val data = envelope.optJSONObject("data") ?: return
            val kind = envelope.optString("event")
            if (kind == "group_invites.changed") {
                val channelId = data.optString("channelId")
                if (channelId.isNotBlank()) offer(webSocket, ChatEvent.InvitesChanged(channelId))
                return
            }
            if (kind in planEvents && belongsToPlan(conversation, userId, data)) {
                val planId = data.optString("planId")
                val eventId = data.optString("eventId")
                if (planId.isNotBlank() && eventId.isNotBlank()) {
                    offer(webSocket, ChatEvent.PlanChanged(planId, eventId))
                }
                return
            }
            when (envelope.optString("event")) {
                "channel.joined" -> if (conversation?.channel == true && data.optString("channelId") == conversation.id) {
                    offer(webSocket, ChatEvent.Connected { webSocket.send(it.toString()) })
                }
                "channel.join_denied" -> if (conversation?.channel == true && data.optString("channelId") == conversation.id) {
                    close(AuthFailure("You no longer have access to this channel.", 403))
                }
                "message", "message.deleted" -> {
                    val sender = data.optJSONObject("sender")?.optString("id") ?: data.optString("senderId")
                    if (conversation == null || !belongsToConversation(conversation, userId, sender, data)) return
                    if (envelope.optString("event") == "message.deleted") {
                        val id = data.optString("messageId")
                        if (id.isNotBlank()) offer(webSocket, ChatEvent.Deleted(id))
                    } else {
                        val id = data.optString("id")
                        if (id.isBlank()) return
                        offer(
                            webSocket,
                            ChatEvent.Message(chatMessage(data, mine = sender == userId)),
                        )
                    }
                }
            }
        }

        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
            close(IOException("Live chat disconnected."))
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            val status = response?.code
            response?.close()
            close(AuthFailure("Live chat disconnected.", status))
        }
    })
    awaitClose {
        joinDeadline.cancel()
        socket.cancel()
    }
}

private fun belongsToConversation(conversation: Conversation, userId: String, sender: String, data: JSONObject): Boolean {
    val channel = data.optString("channelId")
    if (conversation.channel) return channel == conversation.id
    if (channel.isNotBlank() && !data.isNull("channelId")) return false
    val receiver = data.optString("receiverId")
    return (sender == userId && receiver == conversation.id) ||
        (sender == conversation.id && receiver == userId)
}

private val planEvents = setOf(
    "plan.created", "plan.updated", "plan.deleted", "plan.response_changed",
    "plan.status_changed", "plan.poll_changed", "plan.confirmed", "plan.cancelled",
)

private fun belongsToPlan(conversation: Conversation?, userId: String, data: JSONObject): Boolean {
    if (conversation == null) {
        // The backend publishes plan events only to authorized recipients.
        return true
    }
    if (conversation.channel) return data.optString("channelId") == conversation.id
    val low = data.optString("dmUserLowId")
    val high = data.optString("dmUserHighId")
    return (low == userId && high == conversation.id) || (high == userId && low == conversation.id)
}
