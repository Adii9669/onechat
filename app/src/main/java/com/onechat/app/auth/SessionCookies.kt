package com.onechat.app.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import android.util.Base64
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.ProviderException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl

internal class SessionCookies(context: Context, private val origin: HttpUrl) : CookieJar {
    private val file = AtomicFile(File(context.noBackupFilesDir, "session-${origin.scheme}-${origin.host}-${origin.port}"))
    private val cookies = linkedMapOf<String, Cookie>()

    init {
        try {
            val lines = file.readFully().toString(Charsets.UTF_8).lineSequence().toList()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, decode(lines[0])))
            val plaintext = cipher.doFinal(decode(lines[1])).toString(Charsets.UTF_8)
            plaintext.lineSequence().mapNotNull { Cookie.parse(origin, it) }
                .filter { it.expiresAt > System.currentTimeMillis() }
                .forEach { cookies[it.name] = it }
        } catch (_: java.io.FileNotFoundException) {
            // First launch or a signed-out session.
        } catch (_: GeneralSecurityException) {
            file.delete()
        } catch (_: IllegalArgumentException) {
            file.delete()
        } catch (_: IndexOutOfBoundsException) {
            file.delete()
        }
    }

    @Synchronized
    override fun loadForRequest(url: HttpUrl): List<Cookie> =
        if (sameOrigin(url)) cookies.values.filter { it.expiresAt > System.currentTimeMillis() && it.matches(url) }
        else emptyList()

    @Synchronized
    override fun saveFromResponse(url: HttpUrl, incoming: List<Cookie>) {
        if (!sameOrigin(url)) return
        for (cookie in incoming) {
            val path = when (cookie.name) {
                "access_token" -> "/"
                "refresh_token" -> "/auth/refresh"
                else -> continue
            }
            if (!cookie.hostOnly || cookie.path != path || !cookie.httpOnly) continue
            if (origin.isHttps && !cookie.secure) continue
            if (cookie.expiresAt > System.currentTimeMillis()) cookies[cookie.name] = cookie
            else cookies.remove(cookie.name)
        }
        try {
            persist()
        } catch (error: Exception) {
            if (error !is IOException && error !is GeneralSecurityException && error !is ProviderException) throw error
            cookies.clear()
            file.delete()
            throw AuthFailure("Android could not save your secure Onechat session. Try again.")
        }
    }

    @Synchronized
    fun clear() {
        cookies.clear()
        file.delete()
    }

    private fun sameOrigin(url: HttpUrl) =
        url.scheme == origin.scheme && url.host == origin.host && url.port == origin.port

    private fun persist() {
        if (cookies.isEmpty()) {
            file.delete()
            return
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val plaintext = cookies.values.joinToString("\n").toByteArray()
        val encoded = encode(cipher.iv) + "\n" + encode(cipher.doFinal(plaintext))
        val stream = file.startWrite()
        try {
            stream.write(encoded.toByteArray())
            file.finishWrite(stream)
        } catch (error: Exception) {
            file.failWrite(stream)
            throw error
        }
    }

    private fun key(): SecretKey {
        val alias = "onechat-session"
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(
                KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .build(),
            )
        }.generateKey()
    }

    private fun encode(value: ByteArray) = Base64.encodeToString(value, Base64.NO_WRAP)
    private fun decode(value: String) = Base64.decode(value, Base64.NO_WRAP)
}
