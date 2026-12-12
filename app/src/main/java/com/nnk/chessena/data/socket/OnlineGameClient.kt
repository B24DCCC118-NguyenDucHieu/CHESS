package com.nnk.chessena.data.socket

import com.nnk.chessena.BuildConfig
import com.nnk.chessena.engine.Square
import io.socket.client.IO
import io.socket.client.Socket
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Client Socket.IO nói chuyện với chess-online-server (server.js của bản web, cổng 3001).
 * Tên event giữ nguyên như bản web: joinGame, get_valid_moves, req_move, promote,
 * playerColor, startGame, waitingForOpponent, bothPlayersJoined, valid_moves,
 * move_broadcast, promotion_required, promotion_done, invalidMove, game_over, match_result, opponentLeft.
 */
sealed interface OnlineEvent {
    data object Connected : OnlineEvent
    data class ConnectError(val message: String) : OnlineEvent
    data object Disconnected : OnlineEvent
    data class PlayerColor(val color: Char) : OnlineEvent
    data class StartGame(val board: List<List<String>>, val turn: Char) : OnlineEvent
    data object WaitingForOpponent : OnlineEvent
    data object BothPlayersJoined : OnlineEvent
    data class ValidMoves(val moves: List<Square>) : OnlineEvent
    data class MoveBroadcast(
        val from: Square, val to: Square, val captured: String?, val notation: String?,
        val board: List<List<String>>, val turn: Char,
    ) : OnlineEvent
    data class PromotionRequired(val pos: Square) : OnlineEvent
    data class PromotionDone(val board: List<List<String>>, val turn: Char) : OnlineEvent
    data class InvalidMove(val reason: String) : OnlineEvent
    data class GameOverEvent(val winner: String) : OnlineEvent
    data class MatchResult(val winnerCode: String, val whiteUsername: String?, val blackUsername: String?) : OnlineEvent
    data object OpponentLeft : OnlineEvent
}

class OnlineGameClient {

    private var socket: Socket? = null

    private val _events = MutableSharedFlow<OnlineEvent>(
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val events: SharedFlow<OnlineEvent> = _events

    fun connect(token: String) {
        disconnect()
        val opts = IO.Options().apply {
            auth = mapOf("token" to token)
            reconnection = true
            forceNew = true
        }
        val s = IO.socket(BuildConfig.SOCKET_URL, opts)
        socket = s

        s.on(Socket.EVENT_CONNECT) { emit(OnlineEvent.Connected) }
        s.on(Socket.EVENT_CONNECT_ERROR) { args ->
            val msg = (args.firstOrNull() as? Exception)?.message
                ?: (args.firstOrNull() as? JSONObject)?.optString("message")
                ?: args.firstOrNull()?.toString() ?: "Không kết nối được"
            emit(OnlineEvent.ConnectError(msg))
        }
        s.on(Socket.EVENT_DISCONNECT) { emit(OnlineEvent.Disconnected) }

        s.on("playerColor") { args ->
            val c = args.firstOrNull()?.toString()?.firstOrNull() ?: return@on
            emit(OnlineEvent.PlayerColor(c))
        }
        s.on("startGame") { args ->
            val o = args.firstOrNull() as? JSONObject ?: return@on
            emit(OnlineEvent.StartGame(o.getJSONArray("board").toBoard(), o.optString("turn", "w")[0]))
        }
        s.on("waitingForOpponent") { emit(OnlineEvent.WaitingForOpponent) }
        s.on("bothPlayersJoined") { emit(OnlineEvent.BothPlayersJoined) }
        s.on("valid_moves") { args ->
            val o = args.firstOrNull() as? JSONObject ?: return@on
            val arr = o.optJSONArray("moves") ?: JSONArray()
            emit(OnlineEvent.ValidMoves((0 until arr.length()).map { arr.getJSONObject(it).toSquare() }))
        }
        s.on("move_broadcast") { args ->
            val o = args.firstOrNull() as? JSONObject ?: return@on
            val result = o.optJSONObject("result")
            emit(
                OnlineEvent.MoveBroadcast(
                    from = o.getJSONObject("from").toSquare(),
                    to = o.getJSONObject("to").toSquare(),
                    captured = result?.optString("captured")?.takeIf { it.isNotEmpty() && it != "null" },
                    notation = result?.optString("notation")?.takeIf { it.isNotEmpty() && it != "null" },
                    board = o.getJSONArray("board").toBoard(),
                    turn = o.optString("turn", "w")[0],
                )
            )
        }
        s.on("promotion_required") { args ->
            val o = args.firstOrNull() as? JSONObject ?: return@on
            emit(OnlineEvent.PromotionRequired(o.getJSONObject("pos").toSquare()))
        }
        s.on("promotion_done") { args ->
            val o = args.firstOrNull() as? JSONObject ?: return@on
            emit(OnlineEvent.PromotionDone(o.getJSONArray("board").toBoard(), o.optString("turn", "w")[0]))
        }
        s.on("invalidMove") { args ->
            val o = args.firstOrNull() as? JSONObject
            emit(OnlineEvent.InvalidMove(o?.optString("reason")?.takeIf { it.isNotEmpty() } ?: "Nước đi không hợp lệ"))
        }
        s.on("game_over") { args ->
            val o = args.firstOrNull() as? JSONObject ?: return@on
            val winner = o.optJSONObject("result")?.optString("winner") ?: ""
            emit(OnlineEvent.GameOverEvent(winner))
        }
        s.on("match_result") { args ->
            val o = args.firstOrNull() as? JSONObject ?: return@on
            emit(
                OnlineEvent.MatchResult(
                    winnerCode = o.optString("winnerCode", o.optString("winner", "DRAW")),
                    whiteUsername = o.optString("whiteUsername").takeIf { it.isNotEmpty() && it != "null" },
                    blackUsername = o.optString("blackUsername").takeIf { it.isNotEmpty() && it != "null" },
                )
            )
        }
        s.on("opponentLeft") { emit(OnlineEvent.OpponentLeft) }

        s.connect()
    }

    fun joinGame() {
        socket?.emit("joinGame")
    }

    fun requestValidMoves(sq: Square) {
        socket?.emit("get_valid_moves", sq.toJson())
    }

    fun requestMove(from: Square, to: Square) {
        socket?.emit("req_move", JSONObject().put("from", from.toJson()).put("to", to.toJson()))
    }

    fun promote(piece: Char, pos: Square) {
        socket?.emit("promote", JSONObject().put("piece", piece.toString()).put("pos", pos.toJson()))
    }

    fun disconnect() {
        socket?.off()
        socket?.disconnect()
        socket = null
    }

    private fun emit(e: OnlineEvent) {
        _events.tryEmit(e)
    }

    private fun Square.toJson() = JSONObject().put("r", r).put("c", c)
    private fun JSONObject.toSquare() = Square(getInt("r"), getInt("c"))
    private fun JSONArray.toBoard(): List<List<String>> = (0 until length()).map { r ->
        val row = getJSONArray(r)
        (0 until row.length()).map { c -> row.getString(c) }
    }
}
