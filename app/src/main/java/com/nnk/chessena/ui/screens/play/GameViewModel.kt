package com.nnk.chessena.ui.screens.play

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nnk.chessena.engine.ChessAI
import com.nnk.chessena.engine.ChessEngine
import com.nnk.chessena.engine.Difficulty
import com.nnk.chessena.engine.GameOver
import com.nnk.chessena.engine.MoveRecord
import com.nnk.chessena.engine.Square
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

enum class GameMode { AI, LOCAL }

data class GameConfig(
    val mode: GameMode,
    val difficulty: Difficulty = Difficulty.MEDIUM,
    /** 'w', 'b' hoặc 'r' (ngẫu nhiên) – màu quân của người chơi khi đấu máy */
    val playerColor: Char = 'w',
    /** 0 = không giới hạn thời gian */
    val minutes: Int = 10,
)

data class GameUiState(
    val board: List<List<String>> = emptyList(),
    val turn: Char = 'w',
    val selected: Square? = null,
    val hints: List<Square> = emptyList(),
    val lastMove: Pair<Square, Square>? = null,
    val moves: List<MoveRecord> = emptyList(),
    val whiteLost: List<String> = emptyList(),
    val blackLost: List<String> = emptyList(),
    val whiteMillis: Long = 0,
    val blackMillis: Long = 0,
    val timed: Boolean = true,
    val promotion: Square? = null,
    val promotionColor: Char = 'w',
    val gameOver: GameOver? = null,
    val aiThinking: Boolean = false,
    val checkSquare: Square? = null,
    val playerColor: Char = 'w',
    val flipped: Boolean = false,
)

class GameViewModel(val config: GameConfig) : ViewModel() {

    private val engine = ChessEngine()
    private val playerColor: Char =
        if (config.playerColor == 'r') (if (Random.nextBoolean()) 'w' else 'b') else config.playerColor

    private var whiteMillis = config.minutes * 60_000L
    private var blackMillis = config.minutes * 60_000L
    private var clockJob: Job? = null
    private var aiJob: Job? = null
    private var flipped = config.mode == GameMode.AI && playerColor == 'b'

    private val _state = MutableStateFlow(GameUiState())
    val state: StateFlow<GameUiState> = _state.asStateFlow()

    /** Phát âm thanh: true = ăn quân */
    private val _sound = MutableSharedFlow<Boolean>(extraBufferCapacity = 8)
    val sound: SharedFlow<Boolean> = _sound

    init {
        newGame()
    }

    fun newGame() {
        aiJob?.cancel()
        clockJob?.cancel()
        engine.reset()
        whiteMillis = config.minutes * 60_000L
        blackMillis = config.minutes * 60_000L
        publish(selected = null, hints = emptyList(), lastMove = null, aiThinking = false)
        if (config.minutes > 0) startClock()
        maybeAiMove()
    }

    private fun isHumanTurn(): Boolean =
        config.mode == GameMode.LOCAL || engine.turn == playerColor

    fun onSquareClick(sq: Square) {
        val s = _state.value
        if (s.gameOver != null || s.promotion != null || s.aiThinking || !isHumanTurn()) return

        val piece = engine.board[sq.r][sq.c]
        val sel = s.selected
        when {
            sel != null && s.hints.contains(sq) -> doMove(sel, sq)
            piece.length == 2 && piece[0] == engine.turn ->
                publish(selected = sq, hints = engine.legalMovesFrom(sq.r, sq.c), lastMove = s.lastMove)
            else -> publish(selected = null, hints = emptyList(), lastMove = s.lastMove)
        }
    }

    private fun doMove(from: Square, to: Square) {
        val mover = engine.turn
        val res = engine.movePiece(from.r, from.c, to.r, to.c)
        if (!res.valid) return
        _sound.tryEmit(res.captured != null && res.captured != "__")

        if (res.promotionPos != null && config.mode == GameMode.AI && mover != playerColor) {
            engine.promote('q') // AI luôn phong Hậu (giống applyMoveSilent bản web)
        }
        if (res.gameOver != null) clockJob?.cancel()
        publish(selected = null, hints = emptyList(), lastMove = from to to, aiThinking = false)
        if (engine.pendingPromotion == null) maybeAiMove()
    }

    fun onPromote(piece: Char) {
        if (engine.promote(piece)) {
            publish(selected = null, hints = emptyList(), lastMove = _state.value.lastMove)
            maybeAiMove()
        }
    }

    private fun maybeAiMove() {
        if (config.mode != GameMode.AI || engine.gameOver != null || engine.turn == playerColor) return
        aiJob?.cancel()
        _state.value = _state.value.copy(aiThinking = true)
        aiJob = viewModelScope.launch {
            delay(350) // cho người chơi kịp thấy nước vừa đi (bản web dùng setTimeout 500ms)
            val best = withContext(Dispatchers.Default) { ChessAI.findBestMove(engine, config.difficulty) }
            if (!isActive) return@launch
            if (best == null) {
                engine.endGame(playerColor, "Máy hết nước đi – bạn thắng!")
                clockJob?.cancel()
                publish(selected = null, hints = emptyList(), lastMove = _state.value.lastMove, aiThinking = false)
            } else {
                doMove(best.first, best.second)
            }
        }
    }

    /** Gợi ý: dùng chính AI để tìm nước tốt cho người chơi. */
    fun showHint() {
        val s = _state.value
        if (s.gameOver != null || s.aiThinking || !isHumanTurn()) return
        viewModelScope.launch {
            val best = withContext(Dispatchers.Default) { ChessAI.findBestMove(engine, Difficulty.HARD) } ?: return@launch
            publish(selected = best.first, hints = listOf(best.second), lastMove = s.lastMove)
        }
    }

    fun resign() {
        if (engine.gameOver != null) return
        val loser = if (config.mode == GameMode.AI) playerColor else engine.turn
        val winner = if (loser == 'w') 'b' else 'w'
        engine.endGame(winner, "${colorName(loser)} xin thua")
        aiJob?.cancel()
        clockJob?.cancel()
        publish(selected = null, hints = emptyList(), lastMove = _state.value.lastMove, aiThinking = false)
    }

    fun flipBoard() {
        flipped = !flipped
        _state.value = _state.value.copy(flipped = flipped)
    }

    private fun startClock() {
        clockJob?.cancel()
        clockJob = viewModelScope.launch {
            var last = System.currentTimeMillis()
            while (isActive && engine.gameOver == null) {
                delay(200)
                val now = System.currentTimeMillis()
                val elapsed = now - last
                last = now
                if (engine.pendingPromotion != null) continue
                if (engine.turn == 'w') whiteMillis -= elapsed else blackMillis -= elapsed
                if (whiteMillis <= 0 || blackMillis <= 0) {
                    val loser = if (whiteMillis <= 0) 'w' else 'b'
                    whiteMillis = whiteMillis.coerceAtLeast(0); blackMillis = blackMillis.coerceAtLeast(0)
                    engine.endGame(if (loser == 'w') 'b' else 'w', "${colorName(loser)} hết giờ")
                    aiJob?.cancel()
                    publish(selected = null, hints = emptyList(), lastMove = _state.value.lastMove, aiThinking = false)
                    break
                }
                _state.value = _state.value.copy(whiteMillis = whiteMillis, blackMillis = blackMillis)
            }
        }
    }

    private fun publish(selected: Square?, hints: List<Square>, lastMove: Pair<Square, Square>?, aiThinking: Boolean? = null) {
        val promo = engine.pendingPromotion
        val check = if (engine.gameOver == null && engine.isKingUnderAttack(engine.turn)) engine.kingSquare(engine.turn) else null
        _state.value = GameUiState(
            board = engine.board.map { it.toList() },
            turn = engine.turn,
            selected = selected,
            hints = hints,
            lastMove = lastMove,
            moves = engine.moveHistory.toList(),
            whiteLost = engine.whiteLost.toList(),
            blackLost = engine.blackLost.toList(),
            whiteMillis = whiteMillis,
            blackMillis = blackMillis,
            timed = config.minutes > 0,
            promotion = promo,
            promotionColor = promo?.let { engine.board[it.r][it.c][0] } ?: 'w',
            gameOver = engine.gameOver,
            aiThinking = aiThinking ?: _state.value.aiThinking,
            checkSquare = check,
            playerColor = playerColor,
            flipped = flipped,
        )
    }

    override fun onCleared() {
        aiJob?.cancel()
        clockJob?.cancel()
    }

    companion object {
        fun colorName(c: Char) = if (c == 'w') "Trắng" else "Đen"
    }
}
