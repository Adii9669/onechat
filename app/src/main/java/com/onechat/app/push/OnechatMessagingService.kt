package com.onechat.app.push

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.google.android.gms.tasks.Tasks
import com.onechat.app.MainActivity
import com.onechat.app.auth.AuthFailure
import com.onechat.app.auth.AuthSession
import java.util.UUID
import java.util.concurrent.TimeUnit
import org.json.JSONObject

private const val MESSAGES = "onechat_messages"
private const val PLANS = "onechat_plans"
private const val KIND = "onechat.push.kind"
private const val TARGET = "onechat.push.target"
private const val ACCOUNT = "onechat.push.account"

internal data class PushTarget(val kind: String, val accountId: String, val targetId: String) {
    fun intent(context: Context) = Intent(context, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        .setData(Uri.parse("onechat-notification://$kind/$accountId/$targetId"))
        .putExtra(KIND, kind)
        .putExtra(ACCOUNT, accountId)
        .putExtra(TARGET, targetId)

    companion object {
        fun from(intent: Intent): PushTarget? =
            parse(intent.getStringExtra(KIND), intent.getStringExtra(ACCOUNT), intent.getStringExtra(TARGET))

        fun parse(kind: String?, account: String?, target: String?): PushTarget? {
            if (kind == null || kind !in setOf("dm", "channel", "plan")) return null
            return PushTarget(kind, uuid(account) ?: return null, uuid(target) ?: return null)
        }

        private fun uuid(value: String?): String? =
            runCatching { UUID.fromString(value).toString().takeIf { it == value } }.getOrNull()
    }
}

internal class PushRegistration(private val context: Context) {
    private val prefs = context.getSharedPreferences("onechat-push", Context.MODE_PRIVATE)
    private val manager = checkNotNull(context.getSystemService(NotificationManager::class.java))

    fun enabled(account: String) = prefs.getString("owner", null) == account

    fun localOwner() = prefs.getString("owner", null)

    fun canNotify(): Boolean = manager.areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)

    fun enable(account: String, session: AuthSession) {
        if (!canNotify()) throw AuthFailure("Allow Onechat notifications in Android Settings first.")
        val firebase = messaging() ?: throw AuthFailure("Notifications are unavailable in this build.")
        val token = fetchToken(firebase)
        synchronized(PushRegistration::class.java) {
            register(account, token, session)
            if (!prefs.edit().putString("owner", account).commit()) {
                throw AuthFailure("Could not save notification settings.")
            }
            firebase.isAutoInitEnabled = true
        }
    }

    fun sync(account: String, session: AuthSession, rotated: String? = null) {
        if (!enabled(account) || !canNotify()) return
        val firebase = messaging() ?: return
        val token = rotated ?: fetchToken(firebase)
        synchronized(PushRegistration::class.java) {
            if (enabled(account)) register(account, token, session)
        }
    }

    fun disable(account: String, session: AuthSession): Boolean = synchronized(PushRegistration::class.java) {
        if (!enabled(account)) return@synchronized true
        clearLocal(account)
        val id = prefs.getString("installation", null) ?: return@synchronized true
        runCatching {
            session.delete("/api/devices/push-token", JSONObject().put("installationId", id))
        }.isSuccess
    }

    fun clearLocal(account: String) {
        synchronized(PushRegistration::class.java) {
            if (!enabled(account)) return
            prefs.edit().remove("owner").commit()
            messaging()?.isAutoInitEnabled = false
            manager.activeNotifications.filter { it.notification.channelId in setOf(MESSAGES, PLANS) }
                .forEach { manager.cancel(it.tag, it.id) }
        }
    }

    private fun fetchToken(firebase: FirebaseMessaging): String = try {
        Tasks.await(firebase.token, 15, TimeUnit.SECONDS)
    } catch (_: java.util.concurrent.ExecutionException) {
        throw AuthFailure("Could not register for notifications. Try again.")
    } catch (_: java.util.concurrent.TimeoutException) {
        throw AuthFailure("Notification registration timed out. Try again.")
    }

    private fun messaging(): FirebaseMessaging? =
        if (FirebaseApp.getApps(context).isEmpty()) null else FirebaseMessaging.getInstance()

    private fun register(account: String, token: String, session: AuthSession) {
        val id = prefs.getString("installation", null) ?: UUID.randomUUID().toString().also {
            if (!prefs.edit().putString("installation", it).commit()) throw AuthFailure("Could not identify this installation.")
        }
        session.registerDevice(account, JSONObject().put("installationId", id).put("token", token).put("platform", "android"))
    }
}

internal class OnechatMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        val registration = PushRegistration(this)
        val owner = registration.localOwner() ?: return
        runCatching { registration.sync(owner, AuthSession.shared(applicationContext), token) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        val target = PushTarget.parse(data["kind"], data["accountId"], data["targetId"]) ?: return
        val registration = PushRegistration(this)
        if (!registration.enabled(target.accountId) || !registration.canNotify()) return
        val manager = checkNotNull(getSystemService(NotificationManager::class.java))
        manager.createNotificationChannels(listOf(
            NotificationChannel(MESSAGES, "Messages", NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(PLANS, "Plans", NotificationManager.IMPORTANCE_DEFAULT),
        ))
        val plan = target.kind == "plan"
        val tag = "${target.kind}:${target.targetId}"
        val open = PendingIntent.getActivity(this, tag.hashCode(), target.intent(this),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notification = Notification.Builder(this, if (plan) PLANS else MESSAGES)
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle("Onechat")
            .setContentText(
                if (plan) "A plan changed"
                else data["replySender"]?.takeIf { it.isNotBlank() }?.let { "$it replied to you" } ?: "New message",
            )
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        if (registration.enabled(target.accountId)) manager.notify(tag, 1, notification)
    }
}
