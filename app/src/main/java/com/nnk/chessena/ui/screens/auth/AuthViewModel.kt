package com.nnk.chessena.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nnk.chessena.data.ChessRepository
import com.nnk.chessena.data.remote.RegisterRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val success: Boolean = false,
    val info: String? = null,
)

class AuthViewModel(private val repo: ChessRepository) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun login(username: String, password: String) {
        if (username.isBlank() || password.isBlank()) {
            _state.value = AuthUiState(error = "Vui lòng nhập tên đăng nhập và mật khẩu")
            return
        }
        _state.value = AuthUiState(loading = true)
        viewModelScope.launch {
            repo.login(username, password)
                .onSuccess { _state.value = AuthUiState(success = true) }
                .onFailure { _state.value = AuthUiState(error = it.message) }
        }
    }

    fun register(username: String, email: String, password: String, confirm: String, nationality: String, birthYear: String) {
        val err = validate(username, email, password, confirm, birthYear)
        if (err != null) {
            _state.value = AuthUiState(error = err)
            return
        }
        _state.value = AuthUiState(loading = true)
        viewModelScope.launch {
            repo.register(
                RegisterRequest(
                    username = username.trim(),
                    email = email.trim(),
                    password = password,
                    nationality = nationality.trim().ifBlank { null },
                    birthYear = birthYear.trim().toIntOrNull(),
                )
            ).onSuccess {
                _state.value = AuthUiState(success = true, info = "Đăng ký thành công! Hãy đăng nhập.")
            }.onFailure { _state.value = AuthUiState(error = it.message) }
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }

    companion object {
        private val EMAIL = Regex("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$")

        fun validate(username: String, email: String, password: String, confirm: String, birthYear: String): String? = when {
            username.trim().length < 3 -> "Tên đăng nhập phải có ít nhất 3 ký tự"
            !EMAIL.matches(email.trim()) -> "Email không hợp lệ"
            password.length < 6 -> "Mật khẩu phải có ít nhất 6 ký tự"
            password != confirm -> "Mật khẩu nhập lại không khớp"
            birthYear.isNotBlank() && (birthYear.toIntOrNull() ?: 0) !in 1900..2025 -> "Năm sinh không hợp lệ"
            else -> null
        }
    }
}
