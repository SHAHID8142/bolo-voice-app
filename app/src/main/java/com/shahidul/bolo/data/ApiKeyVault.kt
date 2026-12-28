package com.shahidul.bolo.data

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.StreamingAead
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import com.google.crypto.tink.streamingaead.StreamingAeadConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

data class StoredApiKey(
    val id: String,
    val label: String,
    val apiKey: String,
    val addedAtMs: Long,
) {
    val maskedPreview: String get() = maskApiKey(apiKey)

    // Never leak plaintext API key through toString() or accidental logs
    override fun toString(): String = "StoredApiKey(id=$id, label=$label, key=$maskedPreview)"
}

fun maskApiKey(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.length <= 8) return "\u2022\u2022\u2022\u2022"
    return "${trimmed.take(4)}\u2022\u2022\u2022\u2022${trimmed.takeLast(4)}"
}

/**
 * Encrypted API key storage backed by Jetpack DataStore + Google Tink StreamingAead + Android Keystore.
 * Strictly replaces deprecated EncryptedSharedPreferences (Contract §2.1, PLAN §4.3).
 */
class ApiKeyVault(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val streamingAeadLazy: Lazy<StreamingAead> = lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        StreamingAeadConfig.register()
        val keysetHandle = AndroidKeysetManager.Builder()
            .withSharedPref(appContext, KEYSET_NAME, KEYSET_PREFS_NAME)
            .withKeyTemplate(KeyTemplates.get("AES256_GCM_HKDF_4KB"))
            .withMasterKeyUri(MASTER_KEY_URI)
            .build()
            .keysetHandle
        @Suppress("DEPRECATION")
        keysetHandle.getPrimitive(StreamingAead::class.java)
    }

    private val dataStore: DataStore<List<StoredApiKey>> by lazy {
        DataStoreFactory.create(
            serializer = TinkApiKeysSerializer(streamingAeadLazy),
            corruptionHandler = ReplaceFileCorruptionHandler { emptyList() },
            scope = scope,
            produceFile = { File(appContext.filesDir, "datastore/$DATASTORE_FILE_NAME") },
        )
    }

    val keys: StateFlow<List<StoredApiKey>> by lazy {
        dataStore.data.stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList(),
        )
    }

    suspend fun currentKeys(): List<StoredApiKey> = runCatching { dataStore.data.first() }.getOrDefault(emptyList())

    suspend fun addKey(label: String, rawApiKey: String): Boolean {
        val cleanKey = rawApiKey.trim()
        if (cleanKey.length < 16) return false
        val cleanLabel = label.trim().ifBlank { "Gemini Key" }
        dataStore.updateData { list ->
            val deduped = list.filterNot { it.apiKey == cleanKey }
            deduped + StoredApiKey(
                id = UUID.randomUUID().toString().take(8),
                label = cleanLabel.take(32),
                apiKey = cleanKey,
                addedAtMs = System.currentTimeMillis(),
            )
        }
        return true
    }

    suspend fun removeKey(id: String) {
        dataStore.updateData { list -> list.filterNot { it.id == id } }
    }

    suspend fun moveKey(id: String, delta: Int) {
        dataStore.updateData { list ->
            val idx = list.indexOfFirst { it.id == id }
            if (idx < 0) return@updateData list
            val target = (idx + delta).coerceIn(0, list.lastIndex)
            if (target == idx) return@updateData list
            val mutable = list.toMutableList()
            val item = mutable.removeAt(idx)
            mutable.add(target, item)
            mutable
        }
    }

    companion object {
        private const val KEYSET_NAME = "bolo_api_keys_keyset"
        private const val KEYSET_PREFS_NAME = "bolo_tink_keyset_prefs"
        private const val MASTER_KEY_URI = "android-keystore://bolo_api_keys_master_key"
        private const val DATASTORE_FILE_NAME = "bolo_api_keys.enc"
        internal val ASSOCIATED_DATA = "com.shahidul.bolo.api_keys.v1".toByteArray(Charsets.UTF_8)
    }
}

private class TinkApiKeysSerializer(
    private val streamingAeadLazy: Lazy<StreamingAead>,
) : Serializer<List<StoredApiKey>> {
    override val defaultValue: List<StoredApiKey> = emptyList()

    override suspend fun readFrom(input: InputStream): List<StoredApiKey> {
        val rawBytes = input.readBytes()
        if (rawBytes.isEmpty()) return emptyList()
        return try {
            val plaintext = streamingAeadLazy.value
                .newDecryptingStream(rawBytes.inputStream(), ApiKeyVault.ASSOCIATED_DATA)
                .use { it.bufferedReader(Charsets.UTF_8).readText() }
            decodeJson(plaintext)
        } catch (err: Exception) {
            throw CorruptionException("Cannot decrypt API key vault.", err)
        }
    }

    override suspend fun writeTo(t: List<StoredApiKey>, output: OutputStream) {
        val json = encodeJson(t)
        streamingAeadLazy.value.newEncryptingStream(output, ApiKeyVault.ASSOCIATED_DATA).use { enc ->
            enc.write(json.toByteArray(Charsets.UTF_8))
            enc.flush()
        }
    }

    private fun encodeJson(items: List<StoredApiKey>): String {
        val arr = JSONArray()
        items.forEach { k ->
            arr.put(
                JSONObject()
                    .put("id", k.id)
                    .put("label", k.label)
                    .put("apiKey", k.apiKey)
                    .put("addedAtMs", k.addedAtMs)
            )
        }
        return arr.toString()
    }

    private fun decodeJson(text: String): List<StoredApiKey> {
        if (text.isBlank()) return emptyList()
        val arr = JSONArray(text)
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").trim()
                val key = obj.optString("apiKey", "").trim()
                if (id.isNotEmpty() && key.isNotEmpty()) {
                    add(
                        StoredApiKey(
                            id = id,
                            label = obj.optString("label", "Gemini Key"),
                            apiKey = key,
                            addedAtMs = obj.optLong("addedAtMs", 0L),
                        )
                    )
                }
            }
        }
    }
}
