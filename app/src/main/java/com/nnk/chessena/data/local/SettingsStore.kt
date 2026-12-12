package com.nnk.chessena.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

enum class BoardTheme(val label: String) { GREEN("Xanh lá"), BROWN("Nâu gỗ (như bản web)"), BLUE("Xanh dương"), GRAY("Xám") }

data class AppSettings(
    val boardTheme: BoardTheme = BoardTheme.GREEN,
    val sound: Boolean = true,
    val showCoordinates: Boolean = true,
    val highlightMoves: Boolean = true,
)

class SettingsStore(private val context: Context) {
    private val THEME = stringPreferencesKey("board_theme")
    private val SOUND = booleanPreferencesKey("sound")
    private val COORDS = booleanPreferencesKey("coords")
    private val HIGHLIGHT = booleanPreferencesKey("highlight")

    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { p ->
        AppSettings(
            boardTheme = p[THEME]?.let { name -> BoardTheme.entries.firstOrNull { it.name == name } } ?: BoardTheme.GREEN,
            sound = p[SOUND] ?: true,
            showCoordinates = p[COORDS] ?: true,
            highlightMoves = p[HIGHLIGHT] ?: true,
        )
    }

    suspend fun setTheme(t: BoardTheme) = context.settingsDataStore.edit { it[THEME] = t.name }
    suspend fun setSound(v: Boolean) = context.settingsDataStore.edit { it[SOUND] = v }
    suspend fun setCoordinates(v: Boolean) = context.settingsDataStore.edit { it[COORDS] = v }
    suspend fun setHighlight(v: Boolean) = context.settingsDataStore.edit { it[HIGHLIGHT] = v }
}
