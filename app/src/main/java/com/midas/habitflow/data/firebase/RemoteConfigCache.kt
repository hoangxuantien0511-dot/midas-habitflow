package com.midas.habitflow.data.firebase

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.midas.habitflow.data.prefs.PreferenceKeys
import kotlinx.coroutines.flow.first
import java.nio.charset.StandardCharsets
import java.util.Base64
import javax.inject.Inject

interface RemoteConfigCache {
    suspend fun read(): Map<String, String>
    suspend fun write(values: Map<String, String>)
}

object RemoteConfigCacheCodec {
    fun encode(values: Map<String, String>): String =
        values.entries.sortedBy { it.key }.joinToString("\n") { (key, value) ->
            val encoded = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.toByteArray(StandardCharsets.UTF_8))
            "$key:$encoded"
        }

    fun decode(text: String): Map<String, String> {
        if (text.isBlank()) return emptyMap()
        return text.lineSequence().mapNotNull { line ->
            val separator = line.indexOf(':')
            if (separator <= 0) return@mapNotNull null
            val key = line.substring(0, separator)
            val value = runCatching {
                String(Base64.getUrlDecoder().decode(line.substring(separator + 1)), StandardCharsets.UTF_8)
            }.getOrNull() ?: return@mapNotNull null
            key to value
        }.toMap()
    }
}

class DataStoreRemoteConfigCache @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : RemoteConfigCache {
    override suspend fun read(): Map<String, String> =
        RemoteConfigCacheCodec.decode(dataStore.data.first()[PreferenceKeys.RC_LAST_GOOD].orEmpty())

    override suspend fun write(values: Map<String, String>) {
        val encoded = RemoteConfigCacheCodec.encode(values)
        dataStore.edit { it[PreferenceKeys.RC_LAST_GOOD] = encoded }
    }
}
