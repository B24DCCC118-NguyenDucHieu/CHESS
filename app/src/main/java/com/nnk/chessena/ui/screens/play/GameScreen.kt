package com.nnk.chessena.ui.screens.play

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
import com.nnk.chessena.ui.components.PromotionDialog
import com.nnk.chessena.ui.components.materialValue
import com.nnk.chessena.ui.components.rememberSoundPlayer
import com.nnk.chessena.ui.theme.AppColors
import com.nnk.chessena.ui.theme.colors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(config: GameConfig, onExit: () -> Unit) {
    val vm: GameViewModel = viewModel(key = config.toString()) { GameViewModel(config) }
    val s by vm.state.collectAsState()
    val app = LocalContext.current.applicationContext as ChessenaApp
    val settings by app.settings.settings.collectAsState(initial = AppSettings())
    val sound = rememberSoundPlayer()
    var confirmResign by remember { mutableStateOf(false) }
    var dismissedGameOver by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(settings.sound) {
        vm.sound.collect { capture -> if (settings.sound) sound.play(capture) }
    }
    LaunchedEffect(s.gameOver) { if (s.gameOver == null) dismissedGameOver = false }

    val isAi = config.mode == GameMode.AI
    val bottomColor = if (s.flipped) 'b' else 'w'
    val topColor = if (bottomColor == 'w') 'b' else 'w'
    val whiteAdv = materialValue(s.blackLost) - materialValue(s.whiteLost)

    @Composable
    fun bar(color: Char) {
        val bot = isAi && color != s.playerColor
        PlayerBar(
            name = when {
                bot -> "Máy"
                isAi -> "Bạn"
                else -> if (color == 'w') "Trắng" else "Đen"
            },
            subtitle = if (bot) "(${config.difficulty.label})" else null,
            capturedPieces = if (color == 'w') s.blackLost else s.whiteLost,
            clockSeconds = if (s.timed) (((if (color == 'w') s.whiteMillis else s.blackMillis) + 999) / 1000).toInt() else null,
            isActive = s.turn == color && s.gameOver == null,
            isBot = bot,
            advantage = if (color == 'w') whiteAdv else -whiteAdv,
        )
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        TopAppBar(
            title = { Text(if (isAi) "Chơi với máy" else "Hai người chơi", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onExit) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại") }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.Surface),
        )
        MoveList(s.moves)
        Spacer(Modifier.weight(1f))

        bar(topColor)
        Box {
            ChessBoard(
                board = s.board,
                colors = settings.boardTheme.colors(),
                flipped = s.flipped,
                selected = s.selected,
                hints = if (settings.highlightMoves) s.hints else emptyList(),
                lastMove = s.lastMove,
                checkSquare = s.checkSquare,
                showCoordinates = settings.showCoordinates,
                enabled = s.gameOver == null,
                onSquareClick = vm::onSquareClick,
            )
        }
        bar(bottomColor)

        Box(Modifier.fillMaxWidth().height(28.dp), contentAlignment = Alignment.Center) {
            when {
                s.aiThinking -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = AppColors.Primary)
                    Text("  Máy đang suy nghĩ...", color = AppColors.TextSecondary, fontSize = 13.sp)
                }
                s.checkSquare != null -> Text("Chiếu! Hãy bảo vệ Vua", color = AppColors.Danger, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.weight(1f))

        Row(
            Modifier
                .fillMaxWidth()
                .background(AppColors.Surface)
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            ActionItem(Icons.Filled.Add, "Ván mới") { vm.newGame() }
            ActionItem(Icons.Filled.Lightbulb, "Gợi ý") { vm.showHint() }
            ActionItem(Icons.Filled.SwapVert, "Lật bàn") { vm.flipBoard() }
            ActionItem(Icons.Filled.Flag, "Đầu hàng") { if (s.gameOver == null) confirmResign = true }
        }
    }

    s.promotion?.let { PromotionDialog(s.promotionColor) { vm.onPromote(it) } }

    if (confirmResign) {
        ConfirmDialog(
            "Đầu hàng?", "Bạn chắc chắn muốn xin thua ván này?", "Đầu hàng",
            onConfirm = { confirmResign = false; vm.resign() },
            onDismiss = { confirmResign = false },
        )
    }

    val over = s.gameOver
    if (over != null && !dismissedGameOver) {
        val title = when {
            !isAi -> if (over.winner == 'w') "Trắng thắng" else "Đen thắng"
            over.winner == s.playerColor -> "Bạn thắng!"
            else -> "Bạn thua"
        }
        GameOverDialog(
            title = title,
            message = over.message + " • ${s.moves.size} nước",
            onRematch = { vm.newGame() },
            onExit = { dismissedGameOver = true },
            rematchLabel = "Chơi lại",
        )
    }
}

@Composable
private fun ActionItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, label, tint = AppColors.TextSecondary)
        Text(label, fontSize = 12.sp, color = AppColors.TextSecondary)
    }
}
