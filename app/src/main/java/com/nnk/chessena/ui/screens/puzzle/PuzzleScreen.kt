package com.nnk.chessena.ui.screens.puzzle

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Extension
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nnk.chessena.ChessenaApp
import com.nnk.chessena.data.local.AppSettings
import com.nnk.chessena.engine.ChessEngine
import com.nnk.chessena.engine.Square
import com.nnk.chessena.ui.components.ChessBoard
import com.nnk.chessena.ui.components.PrimaryButton
import com.nnk.chessena.ui.components.SecondaryButton
import com.nnk.chessena.ui.components.rememberSoundPlayer
import com.nnk.chessena.ui.theme.AppColors
import com.nnk.chessena.ui.theme.colors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PuzzleStatus { SOLVING, WRONG, SOLVED }

data class PuzzleUiState(
    val index: Int = 0,
    val board: List<List<String>> = emptyList(),
    val selected: Square? = null,
    val hints: List<Square> = emptyList(),
    val lastMove: Pair<Square, Square>? = null,
    val status: PuzzleStatus = PuzzleStatus.SOLVING,
    val solvedIds: Set<Int> = emptySet(),
    val busy: Boolean = false,
) {
    val puzzle get() = PUZZLES[index]
}

class PuzzleViewModel : ViewModel() {
    private val engine = ChessEngine()
    private var step = 0
    private val _state = MutableStateFlow(PuzzleUiState())
    val state: StateFlow<PuzzleUiState> = _state
    val sound = MutableSharedFlow<Boolean>(extraBufferCapacity = 4)

    fun open(index: Int) {
        val p = PUZZLES[index]
        engine.loadPosition(parseFen(p.fen), p.sideToMove)
        step = 0
        _state.update {
            it.copy(index = index, board = snapshot(), selected = null, hints = emptyList(), lastMove = null,
                status = PuzzleStatus.SOLVING, busy = false)
        }
    }

    fun retry() = open(_state.value.index)
    fun next() = open((_state.value.index + 1) % PUZZLES.size)

    fun onSquareClick(sq: Square) {
        val s = _state.value
        if (s.status != PuzzleStatus.SOLVING || s.busy) return
        val piece = engine.board[sq.r][sq.c]
        val sel = s.selected
        when {
            sel != null && s.hints.contains(sq) -> tryMove(sel, sq)
            piece.length == 2 && piece[0] == engine.turn ->
                _state.update { it.copy(selected = sq, hints = engine.legalMovesFrom(sq.r, sq.c)) }
            else -> _state.update { it.copy(selected = null, hints = emptyList()) }
        }
    }

    private fun tryMove(from: Square, to: Square) {
        val p = _state.value.puzzle
        val expected = parseUci(p.solution[step])
        if (expected != (from to to)) {
            _state.update { it.copy(selected = null, hints = emptyList(), status = PuzzleStatus.WRONG) }
            return
        }
        play(from, to)
        step++
        if (step >= p.solution.size) {
            _state.update { it.copy(status = PuzzleStatus.SOLVED, solvedIds = it.solvedIds + p.id) }
            return
        }
        // Nước đáp trả tự động của đối phương
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            delay(500)
            val (f, t) = parseUci(p.solution[step])
            play(f, t)
            step++
            _state.update { it.copy(busy = false) }
        }
    }

    private fun play(from: Square, to: Square) {
        val res = engine.movePiece(from.r, from.c, to.r, to.c)
        if (res.promotionPos != null) engine.promote('q')
        sound.tryEmit(res.captured != null && res.captured != "__")
        _state.update { it.copy(board = snapshot(), selected = null, hints = emptyList(), lastMove = from to to) }
    }

    private fun snapshot() = engine.board.map { it.toList() }
}

/** Danh sách câu đố */
@Composable
fun PuzzleListScreen(onOpen: (Int) -> Unit) {
    Column(Modifier.fillMaxSize().background(AppColors.Background)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Extension, null, tint = AppColors.Primary)
            Spacer(Modifier.width(8.dp))
            Text("Câu đố", style = MaterialTheme.typography.headlineMedium)
        }
        LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(PUZZLES.withIndex().toList()) { (i, p) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppColors.Surface)
                        .clickable { onOpen(i) }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(AppColors.SurfaceHigh),
                        contentAlignment = Alignment.Center,
                    ) { Text("${i + 1}", fontWeight = FontWeight.Bold) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${if (p.sideToMove == 'w') "Trắng" else "Đen"} đi • ${(p.solution.size + 1) / 2} nước",
                            color = AppColors.TextSecondary, fontSize = 13.sp,
                        )
                    }
                    Text("${p.rating}", color = AppColors.Gold, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** Màn hình giải một câu đố */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PuzzleScreen(startIndex: Int, onBack: () -> Unit) {
    val vm: PuzzleViewModel = viewModel { PuzzleViewModel().also { it.open(startIndex) } }
    val s by vm.state.collectAsState()
    val app = LocalContext.current.applicationContext as ChessenaApp
    val settings by app.settings.settings.collectAsState(initial = AppSettings())
    val soundPlayer = rememberSoundPlayer()
    LaunchedEffect(settings.sound) { vm.sound.collect { if (settings.sound) soundPlayer.play(it) } }

    val p = s.puzzle
    Column(Modifier.fillMaxSize().background(AppColors.Background)) {
        TopAppBar(
            title = { Text("Câu đố #${s.index + 1} • ${p.rating}", fontWeight = FontWeight.Bold) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại") } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.Surface),
        )
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(p.title, style = MaterialTheme.typography.titleLarge)
            Text(p.description, color = AppColors.TextSecondary)
        }
        Spacer(Modifier.weight(1f))
        ChessBoard(
            board = s.board,
            colors = settings.boardTheme.colors(),
            flipped = p.sideToMove == 'b',
            selected = s.selected,
            hints = s.hints,
            lastMove = s.lastMove,
            showCoordinates = settings.showCoordinates,
            onSquareClick = vm::onSquareClick,
        )
        Spacer(Modifier.weight(1f))
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (s.status) {
                PuzzleStatus.SOLVING -> Text(
                    if (s.busy) "Đối thủ đang đi..." else "Đến lượt ${if (p.sideToMove == 'w') "Trắng" else "Đen"} – tìm nước tốt nhất",
                    color = AppColors.TextSecondary, fontWeight = FontWeight.SemiBold,
                )
                PuzzleStatus.WRONG -> {
                    Text("✗ Chưa đúng, thử lại nhé!", color = AppColors.Danger, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    PrimaryButton("Thử lại", onClick = vm::retry)
                }
                PuzzleStatus.SOLVED -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CheckCircle, null, tint = AppColors.Primary)
                        Spacer(Modifier.width(6.dp))
                        Text("Chính xác!", color = AppColors.Primary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                    PrimaryButton("Câu tiếp theo", onClick = vm::next)
                    SecondaryButton("Làm lại", onClick = vm::retry)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
