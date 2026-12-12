package com.nnk.chessena.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore by preferencesDataStore(name = "session")

data class Session(val token: String?, val username: String?) {
    val isLoggedIn get() = !token.isNullOrBlank()
}

/** Thay cho localStorage("token"/"username") của bản web. */
class SessionStore(private val context: Context) {
    private val TOKEN = stringPreferencesKey("token")
    private val USERNAME = stringPreferencesKey("username")

    @Volatile
    var cachedToken: String? = null
        private set

    val session: Flow<Session> = context.sessionDataStore.data.map {
        Session(it[TOKEN], it[USERNAME]).also { s -> cachedToken = s.token }
    }

    suspend fun load(): Session = session.first()

    suspend fun save(token: String, username: String) {
        cachedToken = token
        context.sessionDataStore.edit {
            it[TOKEN] = token
            it[USERNAME] = username
        }
    }

    suspend fun clear() {
        cachedToken = null
        context.sessionDataStore.edit { it.clear() }
    }
}
