package com.nnk.chessena.ui.screens.ranking

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nnk.chessena.ChessenaApp
import com.nnk.chessena.data.ChessRepository
import com.nnk.chessena.data.remote.RankingItem
import com.nnk.chessena.ui.components.Avatar
import com.nnk.chessena.ui.components.PrimaryButton
import com.nnk.chessena.ui.theme.AppColors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class RankingUiState(val loading: Boolean = true, val items: List<RankingItem> = emptyList(), val error: String? = null)

class RankingViewModel(private val repo: ChessRepository) : ViewModel() {
    private val _state = MutableStateFlow(RankingUiState())
    val state: StateFlow<RankingUiState> = _state

    init { load() }

    fun load() {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            repo.ranking()
                .onSuccess { _state.value = RankingUiState(false, it) }
                .onFailure { _state.value = RankingUiState(false, emptyList(), it.message) }
        }
    }
}

@Composable
fun RankingScreen(myUsername: String?, onLogin: () -> Unit) {
    val app = LocalContext.current.applicationContext as ChessenaApp
    val vm: RankingViewModel = viewModel { RankingViewModel(app.repository) }
    val s by vm.state.collectAsState()

    Column(Modifier.fillMaxSize().background(AppColors.Background)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.EmojiEvents, null, tint = AppColors.Gold)
            Spacer(Modifier.width(8.dp))
            Text("Bảng xếp hạng Elo", style = MaterialTheme.typography.headlineMedium)
        }
        when {
            myUsername == null -> Column(Modifier.padding(24.dp)) {
                Text("Đăng nhập để xem bảng xếp hạng", color = AppColors.TextSecondary)
                Spacer(Modifier.padding(8.dp))
                PrimaryButton("Đăng nhập", onClick = onLogin)
            }
            s.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = AppColors.Primary) }
            s.error != null -> Column(Modifier.padding(24.dp)) {
                Text(s.error!!, color = AppColors.Danger)
                Spacer(Modifier.padding(8.dp))
                PrimaryButton("Thử lại", onClick = vm::load)
            }
            else -> LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(s.items) { i, item ->
                    val me = item.username.equals(myUsername, ignoreCase = true)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (me) AppColors.PrimaryDark else AppColors.Surface)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val medal = when (i) { 0 -> Color(0xFFFFD700); 1 -> Color(0xFFC0C0C0); 2 -> Color(0xFFCD7F32); else -> null }
                        Box(Modifier.width(36.dp), contentAlignment = Alignment.Center) {
                            if (medal != null) Icon(Icons.Filled.EmojiEvents, null, tint = medal)
                            else Text("#${i + 1}", color = AppColors.TextSecondary, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(8.dp))
                        Avatar(item.username, 36)
                        Spacer(Modifier.width(12.dp))
                        Text(item.username + if (me) " (bạn)" else "", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        Text("${item.elo}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = AppColors.Gold)
                    }
                }
            }
        }
    }
}
