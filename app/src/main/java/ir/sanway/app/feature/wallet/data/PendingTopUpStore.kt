package ir.sanway.app.feature.wallet.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import ir.sanway.app.feature.wallet.domain.PendingTopUp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PendingTopUpStore(private val dataStore: DataStore<Preferences>) {
    fun observe(accountId: String): Flow<PendingTopUp?> = dataStore.data.map { preferences ->
        val raw = preferences[key(accountId)] ?: return@map null
        val parts = raw.split('\u001F', limit = 2)
        val amount = parts.getOrNull(1)?.toLongOrNull()
        if (parts.size != 2 || parts[0].isBlank() || amount == null) null
        else PendingTopUp(accountId, parts[0], amount)
    }

    suspend fun save(pending: PendingTopUp) {
        dataStore.edit { preferences ->
            preferences[key(pending.accountId)] = pending.requestId + '\u001F' + pending.amount
        }
    }

    suspend fun clear(accountId: String, requestId: String) {
        dataStore.edit { preferences ->
            val stored = preferences[key(accountId)]?.substringBefore('\u001F')
            if (stored == requestId) preferences.remove(key(accountId))
        }
    }

    private fun key(accountId: String) = stringPreferencesKey("pending_top_up_$accountId")
}
