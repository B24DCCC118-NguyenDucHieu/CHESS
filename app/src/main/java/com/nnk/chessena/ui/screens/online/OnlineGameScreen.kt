package com.nnk.chessena.ui.screens.online

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nnk.chessena.ChessenaApp
import com.nnk.chessena.data.local.AppSettings
import com.nnk.chessena.ui.components.ChessBoard
import com.nnk.chessena.ui.components.ConfirmDialog
import com.nnk.chessena.ui.components.GameOverDialog
import com.nnk.chessena.ui.components.MoveList
import com.nnk.chessena.ui.components.PlayerBar
import com.nnk.chessena.ui.components.PrimaryButton
import com.nnk.chessena.ui.components.PromotionDialog
import com.nnk.chessena.ui.components.SecondaryButton
import com.nnk.chessena.ui.components.materialValue
import com.nnk.chessena.ui.components.rememberSoundPlayer
import com.nnk.chessena.ui.theme.AppColors
import com.nnk.chessena.ui.theme.colors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnlineGameScreen(onExit: () -> Unit, onLogin: () -> Unit) {
    val app = LocalContext.current.applicationContext as ChessenaApp
    val vm: OnlineGameViewModel = viewModel { OnlineGameViewModel(app.newOnlineClient(), app.session, app.repository) }
    val s by vm.state.collectAsState()
    val settings by app.settings.settings.collectAsState(initial = AppSettings())
    val sound = rememberSoundPlayer()
    var confirmLeave by remember { mutableStateOf(false) }
    var resultDismissed by remember { mutableStateOf(false) }

    LaunchedEffect(settings.sound) { vm.sound.collect { if (settings.sound) sound.play(it) } }
    LaunchedEffect(s.status) { if (s.status != OnlineStatus.ENDED) resultDismissed = false }

    fun exit() {
        if (s.status == OnlineStatus.PLAYING) {
            confirmLeave = true
        } else {
            vm.leave()
            onExit()
        }
    }

    BackHandler { exit() }

    Column(
        Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        TopAppBar(
            title = { Text("Chơi trực tuyến", fontWeight = FontWeight.Bold) },
            navigationIcon = { IconButton(onClick = { exit() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại") } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.Surface),
        )

        when (s.status) {
            OnlineStatus.CONNECTING, OnlineStatus.WAITING -> WaitingView(
                text = if (s.status == OnlineStatus.CONNECTING) "Đang kết nối máy chủ..." else "Đang tìm đối thủ...",
                onCancel = { vm.leave(); onExit() },
            )
            OnlineStatus.ERROR -> ErrorView(
                message = s.message ?: "Có lỗi xảy ra",
                needLogin = s.message?.contains("đăng nhập") == true,
                onRetry = vm::start,
                onLogin = onLogin,
            )
            OnlineStatus.PLAYING, OnlineStatus.ENDED -> {
                val my = s.myColor ?: 'w'
                val opp = if (my == 'w') 'b' else 'w'
                val whiteAdv = materialValue(s.blackLost) - materialValue(s.whiteLost)
                MoveList(s.moves)
                Spacer(Modifier.weight(1f))
                PlayerBar(
                    name = s.opponentName,
                    subtitle = if (opp == 'w') "(Trắng)" else "(Đen)",
                    capturedPieces = if (opp == 'w') s.blackLost else s.whiteLost,
                    clockSeconds = null,
                    isActive = s.turn == opp && s.status == OnlineStatus.PLAYING,
                    advantage = if (opp == 'w') whiteAdv else -whiteAdv,
                )
                ChessBoard(
                    board = s.board,
                    colors = settings.boardTheme.colors(),
                    flipped = my == 'b',
                    selected = s.selected,
                    hints = if (settings.highlightMoves) s.hints else emptyList(),
                    lastMove = s.lastMove,
                    showCoordinates = settings.showCoordinates,
                    enabled = s.status == OnlineStatus.PLAYING,
                    onSquareClick = vm::onSquareClick,
                )
                PlayerBar(
                    name = s.myName,
                    subtitle = if (my == 'w') "(Trắng)" else "(Đen)",
                    capturedPieces = if (my == 'w') s.blackLost else s.whiteLost,
                    clockSeconds = null,
                    isActive = s.turn == my && s.status == OnlineStatus.PLAYING,
                    advantage = if (my == 'w') whiteAdv else -whiteAdv,
                )
                Box(Modifier.fillMaxWidth().height(32.dp), contentAlignment = Alignment.Center) {
                    val text = s.message ?: when {
                        s.status == OnlineStatus.ENDED -> "Ván đấu đã kết thúc"
                        s.turn == my -> "Đến lượt bạn"
                        else -> "Chờ đối thủ đi..."
                    }
                    Text(text, color = if (s.turn == my) AppColors.Primary else AppColors.TextSecondary, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.weight(1f))
                if (s.status == OnlineStatus.ENDED) {
                    PrimaryButton("Tìm ván mới", Modifier.padding(16.dp), icon = Icons.Filled.Refresh) { vm.playAgain() }
                }
            }
        }
    }

    s.promotion?.let { PromotionDialog(s.myColor ?: 'w') { vm.onPromote(it) } }

    if (confirmLeave) {
        ConfirmDialog(
            "Rời trận?", "Nếu rời trận, đối thủ sẽ được thông báo và ván đấu kết thúc.", "Rời trận",
            onConfirm = { confirmLeave = false; vm.leave(); onExit() },
            onDismiss = { confirmLeave = false },
        )
    }

    if (s.status == OnlineStatus.ENDED && s.resultTitle != null && !resultDismissed) {
        GameOverDialog(
            title = s.resultTitle!!,
            message = s.resultMessage ?: "",
            onRematch = { vm.playAgain() },
            onExit = { resultDismissed = true },
            rematchLabel = "Ván mới",
        )
    }
}

@Composable
private fun WaitingView(text: String, onCancel: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(Modifier.size(56.dp), color = AppColors.Primary, strokeWidth = 5.dp)
        Spacer(Modifier.height(24.dp))
        Text(text, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text("Ghép trận ngẫu nhiên • Có tính Elo", color = AppColors.TextSecondary, fontSize = 14.sp)
        Spacer(Modifier.height(32.dp))
        SecondaryButton("Huỷ", onClick = onCancel)
    }
}

@Composable
private fun ErrorView(message: String, needLogin: Boolean, onRetry: () -> Unit, onLogin: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(message, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        if (needLogin) PrimaryButton("Đăng nhập", onClick = onLogin)
        else PrimaryButton("Thử lại", onClick = onRetry)
    }
}
