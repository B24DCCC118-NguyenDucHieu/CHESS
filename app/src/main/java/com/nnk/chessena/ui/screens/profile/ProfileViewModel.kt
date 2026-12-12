package com.nnk.chessena.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nnk.chessena.data.ChessRepository
import com.nnk.chessena.data.local.SessionStore
import com.nnk.chessena.data.remote.MatchItem
import com.nnk.chessena.data.remote.UserDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val loggedIn: Boolean = false,
    val loading: Boolean = false,
    val username: String? = null,
    val user: UserDto? = null,
    val history: List<MatchItem> = emptyList(),
    val error: String? = null,
) {
    val wins get() = history.count { outcomeFor(it, username) == 1 }
    val losses get() = history.count { outcomeFor(it, username) == -1 }
    val draws get() = history.count { outcomeFor(it, username) == 0 }
}

/** 1 = thắng, -1 = thua, 0 = hoà (theo góc nhìn [me]) */
fun outcomeFor(m: MatchItem, me: String?): Int {
    val iAmWhite = m.playerWhiteUsername.equals(me, ignoreCase = true)
    return when (m.result.uppercase()) {
        "WHITE_WIN" -> if (iAmWhite) 1 else -1
        "BLACK_WIN" -> if (iAmWhite) -1 else 1
        else -> 0
    }
}

/** Dùng chung cho Trang chủ và Hồ sơ: thông tin tài khoản (/api/user/me) + lịch sử đấu. */
class ProfileViewModel(
    private val repo: ChessRepository,
    private val session: SessionStore,
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            session.session.distinctUntilChanged().collect { s ->
                if (s.isLoggedIn) {
                    _state.update { it.copy(loggedIn = true, username = s.username) }
                    refresh()
                } else {
                    _state.value = ProfileUiState(loggedIn = false)
                }
            }
        }
    }

    fun refresh() {
        val username = _state.value.username ?: return
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val me = repo.me()
            val hist = repo.history(username)
            _state.update {
                it.copy(
                    loading = false,
                    user = me.getOrNull() ?: it.user,
                    history = hist.getOrNull() ?: it.history,
                    error = me.exceptionOrNull()?.message ?: hist.exceptionOrNull()?.message,
                )
            }
        }
    }

    fun logout() {
        viewModelScope.launch { repo.logout() }
    }
}
