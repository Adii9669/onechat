package com.onechat.app.storage

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.onechat.app.BuildConfig
import com.onechat.app.auth.Account
import com.onechat.app.connect.ChatAttachment
import com.onechat.app.connect.ChatMessage
import com.onechat.app.connect.ChatPage
import com.onechat.app.connect.Conversation
import com.onechat.app.connect.MessageReceipt
import org.json.JSONArray
import org.json.JSONObject

@Entity(primaryKeys = ["accountKey", "entryKey"])
internal data class CachedEntry(val accountKey: String, val entryKey: String, val contents: String, val updatedAt: Long)

@Entity(primaryKeys = ["origin"])
internal data class CachedIdentity(val origin: String, val id: String, val name: String)

@Dao
internal interface CacheDao {
    @Query("SELECT * FROM CachedIdentity WHERE origin = :origin")
    fun identity(origin: String): CachedIdentity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun saveIdentity(identity: CachedIdentity)

    @Query("DELETE FROM CachedIdentity WHERE origin = :origin")
    fun deleteIdentity(origin: String)

    @Query("SELECT contents FROM CachedEntry WHERE accountKey = :owner AND entryKey = :key")
    fun get(owner: String, key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun save(entry: CachedEntry)

    @Query("DELETE FROM CachedEntry WHERE accountKey = :owner AND entryKey = :key")
    fun remove(owner: String, key: String)

    @Query("DELETE FROM CachedEntry WHERE accountKey = :owner")
    fun clear(owner: String)

    @Query("""
        DELETE FROM CachedEntry WHERE accountKey = :owner AND entryKey LIKE 'chat:%'
            AND entryKey NOT IN (
                SELECT entryKey FROM CachedEntry WHERE accountKey = :owner AND entryKey LIKE 'chat:%'
                ORDER BY updatedAt DESC, entryKey LIMIT 40
            )
    """)
    fun trimChats(owner: String)
}

@Database(entities = [CachedEntry::class, CachedIdentity::class], version = 1, exportSchema = false)
internal abstract class OnechatDatabase : RoomDatabase() {
    abstract fun cache(): CacheDao
}

internal class ConversationCache(context: Context) {
    private val origin = BuildConfig.API_BASE_URL
    private val database = Room.databaseBuilder(context, OnechatDatabase::class.java, "onechat-cache.db").build()
    private val dao = database.cache()

    fun knownIdentity(): Account? = dao.identity(origin)?.let { Account(it.id, it.name) }

    fun remember(account: Account) = database.runInTransaction {
        val previous = dao.identity(origin)
        if (previous != null && previous.id != account.id) dao.clear(owner(previous.id))
        dao.saveIdentity(CachedIdentity(origin, account.id, account.name))
    }

    fun clearIdentity() = database.runInTransaction {
        dao.identity(origin)?.let { dao.clear(owner(it.id)) }
        dao.deleteIdentity(origin)
    }

    fun conversations(account: Account, list: String): List<Conversation>? =
        dao.get(owner(account.id), "list:$list")?.let { contents ->
            JSONArray(contents).objects {
                Conversation(
                    it.getString("id"), it.getString("name"), it.getBoolean("channel"),
                    if (it.isNull("preview")) null else it.getString("preview"),
                    if (it.isNull("lastMessageAt")) null else it.getString("lastMessageAt"),
                    if (it.isNull("unread")) null else it.getInt("unread"),
                )
            }
        }

    fun saveConversations(account: Account, list: String, items: List<Conversation>) {
        val contents = JSONArray(items.map {
            JSONObject().put("id", it.id).put("name", it.name).put("channel", it.channel)
                .put("preview", it.preview).put("lastMessageAt", it.lastMessageAt).put("unread", it.unread)
        })
        save(account, "list:$list", contents)
    }

    fun history(account: Account, chat: Conversation): ChatPage? =
        dao.get(owner(account.id), chatKey(chat))?.let { contents ->
            val messages = JSONArray(contents).objects {
                val file = it.optJSONObject("attachment")
                ChatMessage(
                    id = it.getString("id"),
                    content = it.getString("content"),
                    sender = it.optString("sender").takeUnless { _ -> it.isNull("sender") },
                    createdAt = it.getString("createdAt"),
                    mine = it.getBoolean("mine"),
                    attachment = file?.let {
                        ChatAttachment(it.getString("name"), it.getBoolean("preview"), it.getBoolean("media"), it.optBoolean("audio"))
                    },
                    receipt = MessageReceipt.valueOf(it.getString("receipt")),
                    replyToId = it.optString("replyToId").takeUnless { _ -> it.isNull("replyToId") },
                    deletedAt = it.optString("deletedAt").takeIf(String::isNotBlank),
                    removalRequested = it.optBoolean("removalRequested"),
                    editedAt = it.optString("editedAt").takeUnless { _ -> it.isNull("editedAt") },
                )
            }
            ChatPage(messages, null)
        }

    fun saveHistory(account: Account, chat: Conversation, page: ChatPage) {
        val contents = JSONArray(page.messages.take(50).map { message ->
            val file = message.attachment?.let {
                JSONObject().put("name", it.name).put("preview", it.canPreview).put("media", it.isMedia).put("audio", it.audioMimeType)
            } ?: JSONObject.NULL
            JSONObject().put("id", message.id).put("content", message.content)
                .put("sender", message.sender ?: JSONObject.NULL).put("createdAt", message.createdAt)
                .put("replyToId", message.replyToId).put("editedAt", message.editedAt)
                .put("deletedAt", message.deletedAt).put("removalRequested", message.removalRequested)
                .put("mine", message.mine).put("attachment", file).put("receipt", message.receipt.name)
        })
        save(account, chatKey(chat), contents)
    }

    fun forgetChat(account: Account, chat: Conversation) {
        dao.remove(owner(account.id), chatKey(chat))
    }

    private fun save(account: Account, key: String, contents: JSONArray) = database.runInTransaction {
        if (dao.identity(origin)?.id != account.id) return@runInTransaction
        dao.save(CachedEntry(owner(account.id), key, contents.toString(), System.currentTimeMillis()))
        if (key.startsWith("chat:")) dao.trimChats(owner(account.id))
    }

    private fun owner(id: String) = "$origin:$id"

    private fun chatKey(chat: Conversation) = "chat:${chat.key}"

    private fun <T> JSONArray.objects(read: (JSONObject) -> T) = List(length()) { read(getJSONObject(it)) }
}
