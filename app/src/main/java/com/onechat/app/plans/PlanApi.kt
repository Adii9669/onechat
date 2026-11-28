package com.onechat.app.plans

import com.onechat.app.auth.AuthFailure
import com.onechat.app.auth.AuthSession
import com.onechat.app.connect.Conversation
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

internal data class Plan(
    val id: String,
    val title: String,
    val description: String?,
    val startAt: String,
    val endAt: String?,
    val location: String?,
    val status: String,
    val creatorId: String,
    val createdAt: String,
    val updatedAt: String,
) {
    val acceptsResponses get() = status == "open" || status == "confirmed"
}

internal data class PlanInput(
    val title: String,
    val description: String,
    val startAt: String,
    val endAt: String?,
    val location: String,
)

internal data class PlanCounts(val going: Int, val maybe: Int, val declined: Int)

internal data class PlanParticipant(val id: String, val name: String, val response: String?)
internal data class PlanParticipation(
    val inCount: Int,
    val maybeCount: Int,
    val cantMakeItCount: Int,
    val pendingCount: Int,
    val people: List<PlanParticipant>,
)
internal data class PlanPollOption(val id: String, val text: String, val votes: Int, val selected: Boolean)
internal data class PlanPoll(val id: String, val question: String, val options: List<PlanPollOption>)
internal data class PlanDetail(val plan: Plan, val participation: PlanParticipation, val poll: PlanPoll?)

internal class PlanApi(private val session: AuthSession) {
    fun mine() = list("/api/plans/mine")
    fun forConversation(conversation: Conversation) = list(conversationPath(conversation))

    fun open(id: String) = decode {
        val path = planPath(id)
        val plan = readPlan(JSONObject(session.get(path)))
        val participants = participation(JSONObject(session.get("$path/participants")))
        val poll = try {
            poll(JSONObject(session.get("$path/poll")))
        } catch (error: AuthFailure) {
            if (error.status != 404) throw error
            null
        }
        PlanDetail(plan, participants, poll)
    }

    fun counts(id: String) = decode {
        val json = JSONObject(session.get("${planPath(id)}/participants"))
        PlanCounts(json.getInt("inCount"), json.getInt("maybeCount"), json.getInt("cantMakeItCount"))
    }

    fun create(conversation: Conversation, input: PlanInput) = decode {
        readPlan(JSONObject(session.post(conversationPath(conversation), input.json())))
    }

    fun update(id: String, revision: String, input: PlanInput) = decode {
        val body = input.json().put("expectedUpdatedAt", revision)
        readPlan(JSONObject(session.put(planPath(id), body)))
    }

    fun setStatus(plan: Plan, status: String) = decode {
        val body = JSONObject().put("status", status).put("expectedUpdatedAt", plan.updatedAt)
        readPlan(JSONObject(session.put("${planPath(plan.id)}/status", body)))
    }

    fun delete(id: String) {
        session.mutate(planPath(id), "DELETE")
    }

    fun rsvp(planId: String, response: String) = decode {
        val body = JSONObject().put("response", response)
        participation(JSONObject(session.put("${planPath(planId)}/response", body)))
    }

    fun createPoll(planId: String, question: String, options: List<String>) = decode {
        val body = JSONObject().put("question", question).put("options", JSONArray(options))
        poll(JSONObject(session.post("${planPath(planId)}/poll", body)))
    }

    fun vote(planId: String, ids: Set<String>) = decode {
        val body = JSONObject().put("optionIds", JSONArray(ids.toList()))
        poll(JSONObject(session.put("${planPath(planId)}/poll/votes", body)))
    }

    private fun list(path: String) = decode { JSONArray(session.get(path)).objects(::readPlan) }

    private fun planPath(id: String) = "/api/plans/$id"

    private fun conversationPath(conversation: Conversation): String {
        val kind = if (conversation.channel) "channel" else "dm"
        return "/api/chats/$kind/${conversation.id}/plans"
    }

    private fun PlanInput.json() = JSONObject()
        .put("title", title)
        .put("description", description.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
        .put("startAt", startAt)
        .put("endAt", endAt ?: JSONObject.NULL)
        .put("location", location.takeIf { it.isNotBlank() } ?: JSONObject.NULL)

    private fun readPlan(json: JSONObject) = Plan(
        id = json.getString("id"),
        title = json.getString("title"),
        description = json.text("description"),
        startAt = json.getString("startAt"),
        endAt = json.text("endAt"),
        location = json.text("location"),
        status = json.getString("status"),
        creatorId = json.getString("creatorId"),
        createdAt = json.getString("createdAt"),
        updatedAt = json.getString("updatedAt"),
    )

    private fun participation(json: JSONObject) = PlanParticipation(
        inCount = json.getInt("inCount"),
        maybeCount = json.getInt("maybeCount"),
        cantMakeItCount = json.getInt("cantMakeItCount"),
        pendingCount = json.getInt("pendingResponseCount"),
        people = json.getJSONArray("participants").objects {
            PlanParticipant(it.getString("userId"), it.getString("name"), it.text("response"))
        },
    )

    private fun poll(json: JSONObject) = PlanPoll(
        id = json.getString("id"),
        question = json.getString("question"),
        options = json.getJSONArray("options").objects {
            PlanPollOption(it.getString("id"), it.getString("text"), it.getInt("voteCount"), it.getBoolean("selectedByMe"))
        },
    )

    private fun <T> JSONArray.objects(map: (JSONObject) -> T) = List(length()) { map(getJSONObject(it)) }

    private fun JSONObject.text(key: String) = optString(key).takeUnless { isNull(key) || it.isBlank() }

    private fun <T> decode(read: () -> T): T = try {
        read()
    } catch (_: JSONException) {
        throw AuthFailure("Onechat returned an unexpected plan response. Try refreshing.")
    }
}
