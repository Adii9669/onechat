package com.onechat.app.auth

import android.content.Context
import com.onechat.app.BuildConfig
import java.io.IOException
import java.util.concurrent.TimeUnit
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

internal class AuthSession private constructor(context: Context) {
    companion object {
        private var instance: AuthSession? = null

        @Synchronized
        fun shared(context: Context): AuthSession =
            instance ?: AuthSession(context.applicationContext).also { instance = it }
    }
    private val origin = BuildConfig.API_BASE_URL.toHttpUrlOrNull()
        ?.takeIf { it.isHttps || BuildConfig.DEBUG }
        ?: throw AuthFailure("Configure a Onechat backend URL for this build.")
    private val cookies = SessionCookies(context, origin)
    private val client = OkHttpClient.Builder()
        .cookieJar(cookies)
        .followRedirects(false)
        .retryOnConnectionFailure(false)
        .readTimeout(40, TimeUnit.SECONDS)
        .callTimeout(45, TimeUnit.SECONDS)
        .build()
    private val transfers = client.newBuilder()
        .callTimeout(3, TimeUnit.MINUTES)
        .build()
    private val authClient = client.newBuilder()
        .readTimeout(90, TimeUnit.SECONDS)
        .callTimeout(100, TimeUnit.SECONDS)
        .build()
    private val chatSummaryClient = client.newBuilder()
        .callTimeout(5, TimeUnit.SECONDS)
        .build()
    private val objectStorage = transfers.newBuilder()
        .cookieJar(okhttp3.CookieJar.NO_COOKIES)
        .build()

    @Synchronized
    fun hasStoredSession(): Boolean =
        cookies.loadForRequest(checkNotNull(origin.resolve("/auth/refresh"))).isNotEmpty()

    @Synchronized
    fun restore(): Account? {
        if (!hasStoredSession()) return null
        return try {
            account(authorized("/api/me", http = authClient))
        } catch (error: AuthFailure) {
            if (error.status != 401) throw error
            cookies.clear()
            null
        }
    }

    @Synchronized
    fun signIn(username: String, password: String): Account {
        cookies.clear()
        val response = request(
            "/auth/login",
            JSONObject().put("username", username).put("password", password),
            authClient,
        )
        requireSuccess(response)
        return restore() ?: throw AuthFailure("The server did not establish a session.")
    }

    fun signUp(username: String, email: String, password: String) {
        requireSuccess(
            request("/auth/register", JSONObject().put("username", username).put("email", email).put("password", password)),
        )
    }

    @Synchronized
    fun signOut(): Boolean = try {
        authorized("/api/logout", JSONObject()).code in 200..299
    } catch (_: IOException) {
        false
    } finally {
        cookies.clear()
    }

    fun get(path: String, query: Map<String, String> = emptyMap()): String =
        authorized(path, query = query).body

    fun getConversationSummaries(): String =
        request("/api/conversations", body = null, http = chatSummaryClient).also(::requireSuccess).body

    fun post(path: String, body: JSONObject): String = authorized(path, body).body

    @Synchronized
    fun registerDevice(accountId: String, body: JSONObject) {
        if (restore()?.id != accountId) throw AuthFailure("Sign in again before enabling notifications.", 401)
        post("/api/devices/push-token", body)
    }

    fun put(path: String, body: JSONObject): String = authorized(path, body, method = "PUT").body

    fun patch(path: String, body: JSONObject): String = authorized(path, body, method = "PATCH").body

    fun delete(path: String, body: JSONObject): String = authorized(path, body, method = "DELETE").body

    fun mutate(path: String, method: String) {
        authorized(path, method = method)
    }

    fun openSocket(listener: WebSocketListener): WebSocket {
        val url = runCatching {
            Request.Builder().url(BuildConfig.WS_BASE_URL).build().url
        }.getOrNull()?.takeIf {
            it.scheme == origin.scheme && it.host == origin.host && it.port == origin.port
        } ?: throw AuthFailure("The WebSocket must use the same origin as the Onechat API.")
        return client.newWebSocket(
            Request.Builder().url(checkNotNull(url.resolve("/api/ws"))).build(),
            listener,
        )
    }

    @Synchronized
    fun clear() = cookies.clear()

    fun upload(body: RequestBody): String {
        val request = Request.Builder().url(checkNotNull(origin.resolve("/api/files/upload"))).post(body).build()
        return authorizedResponse(request, transfers).use { response ->
            response.toReply().also(::requireSuccess).body
        }
    }

    fun <T> attachment(path: String, read: (Response) -> T): T {
        val request = Request.Builder().url(checkNotNull(origin.resolve(path))).build()
        val redirect = authorizedResponse(request, transfers).use { response ->
            if (response.code == 200 && request.url.queryParameter("stream") == "1") return read(response)
            if (response.code != 307) {
                requireSuccess(response.toReply())
                throw AuthFailure("Onechat did not provide an attachment URL.")
            }
            response.header("Location")
        }
        val url = redirect?.let(origin::resolve)?.takeIf {
            it.username.isEmpty() && it.password.isEmpty() &&
                (it.isHttps || (BuildConfig.DEBUG && !origin.isHttps && it.host == origin.host))
        } ?: throw AuthFailure("Onechat returned an invalid attachment URL.")
        val download = Request.Builder().url(url).build()
        return objectStorage.newCall(download).execute().use { response ->
            if (!response.isSuccessful) throw AuthFailure("Attachment unavailable. Try again.")
            read(response)
        }
    }

    private fun authorized(
        path: String,
        body: JSONObject? = null,
        query: Map<String, String> = emptyMap(),
        method: String = if (body == null) "GET" else "POST",
        http: OkHttpClient = client,
    ): Reply = authorizedResponse(buildRequest(path, body, query, method), http).use {
        it.toReply().also(::requireSuccess)
    }

    // Serialize authenticated calls through response headers to keep refresh single-flight.
    @Synchronized
    private fun authorizedResponse(outgoing: Request, http: OkHttpClient): Response {
        val first = http.newCall(outgoing).execute()
        if (first.code != 401 || first.header("X-Token-Expired") != "true") return first
        first.close()
        if (cookies.loadForRequest(checkNotNull(origin.resolve("/auth/refresh"))).none { it.name == "refresh_token" }) {
            throw AuthFailure("Please sign in again.", 401)
        }
        requireSuccess(request("/auth/refresh", JSONObject(), authClient))
        return http.newCall(outgoing).execute()
    }

    private fun request(path: String, body: JSONObject?, http: OkHttpClient = client): Reply {
        val method = if (body == null) "GET" else "POST"
        return http.newCall(buildRequest(path, body, emptyMap(), method)).execute().use { it.toReply() }
    }

    private fun buildRequest(path: String, body: JSONObject?, query: Map<String, String>, method: String): Request {
        val url = checkNotNull(origin.resolve(path)).newBuilder().apply {
            query.forEach { (name, value) -> addQueryParameter(name, value) }
        }.build()
        return Request.Builder().url(url).apply {
            when (method) {
                "POST", "PUT", "PATCH" -> method(method, (body?.toString() ?: "{}").toRequestBody("application/json".toMediaType()))
                "DELETE" -> delete(body?.toString()?.toRequestBody("application/json".toMediaType()))
            }
        }.build()
    }

    private fun Response.toReply() = Reply(code, body?.string().orEmpty())

    private fun requireSuccess(reply: Reply) {
        if (reply.code in 200..299) return
        val message = when {
            reply.code >= 500 -> "Onechat is temporarily unavailable. Try again."
            reply.body.isBlank() -> "Request failed (${reply.code})."
            else -> runCatching {
                val json = JSONObject(reply.body)
                json.optString("message").ifBlank {
                    if (json.has("validationError")) "Check your username, email and password." else ""
                }
            }.getOrDefault(reply.body).trim().take(200).ifBlank { "Request failed (${reply.code})." }
        }
        throw AuthFailure(message, reply.code, reply.body.takeIf { reply.code == 409 })
    }

    private fun account(reply: Reply): Account {
        return runCatching {
            val user = JSONObject(reply.body).getJSONObject("user")
            Account(user.getString("id"), user.getString("name"))
        }
            .getOrElse { throw AuthFailure("The server returned an invalid account response.") }
    }

    private data class Reply(val code: Int, val body: String)
}

internal data class Account(val id: String, val name: String)

internal class AuthFailure(
    message: String,
    val status: Int? = null,
    val conflictBody: String? = null,
) : IOException(message)
