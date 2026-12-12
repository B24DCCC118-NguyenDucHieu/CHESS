package com.nnk.chessena.ui.screens.online

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nnk.chessena.data.ChessRepository
import com.nnk.chessena.data.local.SessionStore
import com.nnk.chessena.data.socket.OnlineEvent
import com.nnk.chessena.data.socket.OnlineGameClient
import com.nnk.chessena.engine.EMPTY
import com.nnk.chessena.engine.MoveRecord
import com.nnk.chessena.engine.Square
import com.nnk.chessena.engine.INITIAL_BOARD
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class OnlineStatus { CONNECTING, WAITING, PLAYING, ENDED, ERROR }

data class OnlineUiState(
    val status: OnlineStatus = OnlineStatus.CONNECTING,
    val board: List<List<String>> = INITIAL_BOARD,
    val turn: Char = 'w',
    val myColor: Char? = null,
    val myName: String = "Bạn",
    val opponentName: String = "Đối thủ",
    val selected: Square? = null,
    val hints: List<Square> = emptyList(),
    val lastMove: Pair<Square, Square>? = null,
    val moves: List<MoveRecord> = emptyList(),
    val whiteLost: List<String> = emptyList(),
    val blackLost: List<String> = emptyList(),
    val promotion: Square? = null,
    val resultTitle: String? = null,
    val resultMessage: String? = null,
    val message: String? = null,
)

/**
 * Logic giống OnlineGamePage.tsx + ChessOnlineCanvas.tsx của bản web:
 * server giữ ván cờ (ChessEngine.js), client chỉ gửi yêu cầu và vẽ lại bàn cờ server trả về.
 */
class OnlineGameViewModel(
    private val client: OnlineGameClient,
    private val session: SessionStore,
    private val repository: ChessRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(OnlineUiState())
    val state: StateFlow<OnlineUiState> = _state.asStateFlow()

    private val _sound = MutableSharedFlow<Boolean>(extraBufferCapacity = 8)
    val sound: SharedFlow<Boolean> = _sound

    private var joined = false

    init {
        viewModelScope.launch { client.events.collect(::onEvent) }
        start()
    }

    fun start() {
        viewModelScope.launch {
            val s = session.load()
            if (!s.isLoggedIn) {
                _state.value = OnlineUiState(status = OnlineStatus.ERROR, message = "Bạn cần đăng nhập để chơi online")
                return@launch
            }
            joined = false
            _state.value = OnlineUiState(status = OnlineStatus.CONNECTING, myName = s.username ?: "Bạn")
            client.connect(s.token!!)
        }
    }

    private fun onEvent(e: OnlineEvent) {
        when (e) {
            OnlineEvent.Connected -> if (!joined) {
                joined = true
                client.joinGame()
            }
            is OnlineEvent.ConnectError -> _state.update {
                if (it.status == OnlineStatus.PLAYING) it.copy(message = "Mất kết nối, đang thử lại...")
                else it.copy(status = OnlineStatus.ERROR, message = "Không kết nối được server: ${e.message}")
            }
            OnlineEvent.Disconnected -> _state.update {
                if (it.status == OnlineStatus.PLAYING) it.copy(message = "Mất kết nối với server") else it
            }
            is OnlineEvent.PlayerColor -> _state.update { it.copy(myColor = e.color) }
            is OnlineEvent.StartGame -> _state.update { it.copy(board = e.board, turn = e.turn) }
            OnlineEvent.WaitingForOpponent -> _state.update { it.copy(status = OnlineStatus.WAITING) }
            OnlineEvent.BothPlayersJoined -> _state.update { it.copy(status = OnlineStatus.PLAYING, message = null) }
            is OnlineEvent.ValidMoves -> _state.update { if (it.selected != null) it.copy(hints = e.moves) else it }
            is OnlineEvent.MoveBroadcast -> {
                val mover = e.board[e.to.r][e.to.c].firstOrNull() ?: (if (e.turn == 'w') 'b' else 'w')
                val cap = e.captured?.takeIf { it != EMPTY }
                _sound.tryEmit(cap != null)
                _state.update {
                    it.copy(
                        board = e.board,
                        turn = e.turn,
                        selected = null,
                        hints = emptyList(),
                        lastMove = e.from to e.to,
                        moves = it.moves + MoveRecord(e.notation ?: "?", mover),
                        whiteLost = if (cap != null && cap[0] == 'w') it.whiteLost + cap else it.whiteLost,
                        blackLost = if (cap != null && cap[0] == 'b') it.blackLost + cap else it.blackLost,
                        message = null,
                    )
                }
            }
            is OnlineEvent.PromotionRequired -> _state.update { it.copy(promotion = e.pos) }
            is OnlineEvent.PromotionDone -> _state.update { it.copy(board = e.board, turn = e.turn, promotion = null) }
            is OnlineEvent.InvalidMove -> _state.update { it.copy(selected = null, hints = emptyList(), message = e.reason) }
            is OnlineEvent.GameOverEvent -> {
                val my = _state.value.myColor
                val winnerColor = when (e.winner.lowercase()) { "white" -> 'w'; "black" -> 'b'; else -> null }
                _state.update {
                    it.copy(
                        status = OnlineStatus.ENDED,
                        resultTitle = when (winnerColor) { null -> "Hoà"; my -> "Bạn thắng!"; else -> "Bạn thua" },
                        resultMessage = "${if (winnerColor == 'w') "Trắng" else "Đen"} đã ăn được Vua",
                    )
                }
            }
            is OnlineEvent.MatchResult -> {
                val st = _state.value
                val opp = if (st.myColor == 'w') e.blackUsername else e.whiteUsername
                _state.update { it.copy(opponentName = opp ?: it.opponentName) }
                // Bản web: CẢ HAI client đều POST kết quả -> Elo có thể bị cộng 2 lần.
                // Ở app: chỉ người cầm Trắng gửi kết quả.
                if (st.myColor == 'w' && e.whiteUsername != null && e.blackUsername != null) {
                    viewModelScope.launch {
                        val r = repository.postResult(e.whiteUsername, e.blackUsername, e.winnerCode)
                        _state.update {
                            it.copy(resultMessage = (it.resultMessage ?: "") +
                                if (r.isSuccess) "\nĐã lưu kết quả & cập nhật Elo" else "\nKhông lưu được kết quả: ${r.exceptionOrNull()?.message}")
                        }
                    }
                } else {
                    _state.update { it.copy(resultMessage = (it.resultMessage ?: "") + "\nKết quả đã được lưu vào lịch sử") }
                }
            }
            OnlineEvent.OpponentLeft -> _state.update {
                if (it.status == OnlineStatus.PLAYING)
                    it.copy(status = OnlineStatus.ENDED, resultTitle = "Đối thủ đã rời trận", resultMessage = "Ván đấu kết thúc do đối thủ thoát.")
                else it
            }
        }
    }

    fun onSquareClick(sq: Square) {
        val s = _state.value
        val my = s.myColor ?: return
        if (s.status != OnlineStatus.PLAYING || s.turn != my || s.promotion != null) return
        val piece = s.board[sq.r][sq.c]
        when {
            s.selected != null && s.hints.contains(sq) -> {
                client.requestMove(s.selected, sq)
                _state.update { it.copy(selected = null, hints = emptyList()) }
            }
            piece.length == 2 && piece[0] == my -> {
                _state.update { it.copy(selected = sq, hints = emptyList()) }
                client.requestValidMoves(sq)
            }
            else -> _state.update { it.copy(selected = null, hints = emptyList()) }
        }
    }

    fun onPromote(piece: Char) {
        val pos = _state.value.promotion ?: return
        client.promote(piece, pos)
        _state.update { it.copy(promotion = null) }
    }

    /** Ghép trận mới */
    fun playAgain() {
        client.disconnect()
        start()
    }

    fun leave() {
        client.disconnect()
    }

    override fun onCleared() {
        client.disconnect()
    }
}
