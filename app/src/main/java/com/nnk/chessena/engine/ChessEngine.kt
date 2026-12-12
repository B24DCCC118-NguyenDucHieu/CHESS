package com.nnk.chessena.engine

/**
 * Port từ dự án web kì trước:
 *  - chesswebsite/src/components/chess.tsx  (getMoves, canCastle, movePiece, promote, toChessNotation)
 *  - chess-online-server/ChessEngine.js     (cấu trúc class, movePiece trả về kết quả)
 *
 * Giữ nguyên cách biểu diễn bàn cờ của bản web:
 *   board[row][col] là String 2 ký tự: màu ('w'/'b') + loại quân ('p','r','n','b','q','k'),
 *   ô trống là "__". Hàng 0 là phía quân Đen, hàng 7 là phía quân Trắng.
 *
 * Giữ nguyên luật như bản web: ván kết thúc khi một bên ĂN ĐƯỢC VUA của đối phương.
 */

typealias Board = Array<Array<String>>

const val EMPTY = "__"

data class Square(val r: Int, val c: Int)

data class MoveRecord(val notation: String, val color: Char)

/** Cờ "đã di chuyển" dùng cho nhập thành – giống movedRef trong chess.tsx */
data class MovedFlags(
    var wk: Boolean = false, var bk: Boolean = false,
    var wr1: Boolean = false, var wr2: Boolean = false,
    var br1: Boolean = false, var br2: Boolean = false,
)

enum class CastleSide { KINGSIDE, QUEENSIDE }

data class GameOver(val winner: Char, val message: String)

data class MoveResult(
    val valid: Boolean,
    val captured: String? = null,
    val notation: String? = null,
    val castle: CastleSide? = null,
    /** != null khi tốt đi tới hàng cuối và đang chờ người chơi chọn quân phong cấp */
    val promotionPos: Square? = null,
    val gameOver: GameOver? = null,
) {
    companion object {
        val INVALID = MoveResult(valid = false)
    }
}

val INITIAL_BOARD: List<List<String>> = listOf(
    listOf("br", "bn", "bb", "bq", "bk", "bb", "bn", "br"),
    listOf("bp", "bp", "bp", "bp", "bp", "bp", "bp", "bp"),
    listOf(EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY),
    listOf(EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY),
    listOf(EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY),
    listOf(EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY),
    listOf("wp", "wp", "wp", "wp", "wp", "wp", "wp", "wp"),
    listOf("wr", "wn", "wb", "wq", "wk", "wb", "wn", "wr"),
)

fun initialBoard(): Board = Array(8) { r -> Array(8) { c -> INITIAL_BOARD[r][c] } }

fun Board.deepCopy(): Board = Array(8) { r -> this[r].copyOf() }

fun boardFromRows(rows: List<List<String>>): Board = Array(8) { r -> Array(8) { c -> rows[r][c] } }

class ChessEngine {

    var board: Board = initialBoard()
        private set
    var turn: Char = 'w'
        private set
    var moved = MovedFlags()
        private set
    val moveHistory = mutableListOf<MoveRecord>()
    /** Quân Trắng đã bị ăn (giống whiteLost trong bản web) */
    val whiteLost = mutableListOf<String>()
    /** Quân Đen đã bị ăn */
    val blackLost = mutableListOf<String>()

    var pendingPromotion: Square? = null
        private set
    var gameOver: GameOver? = null
        private set

    fun reset() {
        board = initialBoard()
        turn = 'w'
        moved = MovedFlags()
        moveHistory.clear()
        whiteLost.clear()
        blackLost.clear()
        pendingPromotion = null
        gameOver = null
    }

    /** Dùng cho Puzzle: nạp một thế cờ bất kì. */
    fun loadPosition(rows: List<List<String>>, sideToMove: Char, movedFlags: MovedFlags = MovedFlags(
        wk = true, bk = true, wr1 = true, wr2 = true, br1 = true, br2 = true
    )) {
        reset()
        board = boardFromRows(rows)
        turn = sideToMove
        moved = movedFlags
    }

    fun inBounds(r: Int, c: Int) = r in 0..7 && c in 0..7

    // ------------------------------------------------------------------
    //  getMoves – port 1:1 từ chess.tsx / ChessEngine.js
    // ------------------------------------------------------------------
    fun getMoves(piece: String, r: Int, c: Int): List<Square> {
        val moves = ArrayList<Square>(28)
        if (piece.length < 2 || piece == EMPTY || !inBounds(r, c)) return moves

        val type = piece[1]
        val color = piece[0]
        val b = board

        fun isEmpty(rr: Int, cc: Int) = inBounds(rr, cc) && b[rr][cc] == EMPTY
        fun isEnemy(rr: Int, cc: Int) = inBounds(rr, cc) && b[rr][cc] != EMPTY && b[rr][cc][0] != color

        fun add(dr: Int, dc: Int, repeat: Boolean) {
            var row = r + dr
            var col = c + dc
            while (inBounds(row, col)) {
                if (isEmpty(row, col)) moves.add(Square(row, col))
                else {
                    if (isEnemy(row, col)) moves.add(Square(row, col))
                    break
                }
                if (!repeat) break
                row += dr; col += dc
            }
        }

        when (type) {
            'p' -> {
                val dir = if (color == 'w') -1 else 1
                val startRow = if (color == 'w') 6 else 1
                val one = r + dir
                if (inBounds(one, c) && isEmpty(one, c)) {
                    moves.add(Square(one, c))
                    val two = r + 2 * dir
                    if (r == startRow && inBounds(two, c) && isEmpty(two, c)) moves.add(Square(two, c))
                }
                for (dc in intArrayOf(-1, 1)) {
                    val nr = r + dir
                    val nc = c + dc
                    if (inBounds(nr, nc) && isEnemy(nr, nc)) moves.add(Square(nr, nc))
                }
            }
            'r' -> ROOK_DIRS.forEach { add(it[0], it[1], true) }
            'b' -> BISHOP_DIRS.forEach { add(it[0], it[1], true) }
            'q' -> QUEEN_DIRS.forEach { add(it[0], it[1], true) }
            'k' -> {
                QUEEN_DIRS.forEach { add(it[0], it[1], false) }
                if (canCastle(r, CastleSide.KINGSIDE)) moves.add(Square(r, 6))
                if (canCastle(r, CastleSide.QUEENSIDE)) moves.add(Square(r, 2))
            }
            'n' -> KNIGHT_JUMPS.forEach {
                val nr = r + it[0]
                val nc = c + it[1]
                if (inBounds(nr, nc) && (isEmpty(nr, nc) || isEnemy(nr, nc))) moves.add(Square(nr, nc))
            }
        }
        return moves
    }

    /** Port từ canCastle() – điều kiện nhập thành giống hệt bản web. */
    fun canCastle(row: Int, side: CastleSide): Boolean {
        val b = board
        val m = moved
        if (turn == 'w' && row == 7) {
            return if (side == CastleSide.KINGSIDE)
                !m.wk && !m.wr2 && b[7][5] == EMPTY && b[7][6] == EMPTY && b[7][4] == "wk" && b[7][7] == "wr"
            else
                !m.wk && !m.wr1 && b[7][1] == EMPTY && b[7][2] == EMPTY && b[7][3] == EMPTY && b[7][4] == "wk" && b[7][0] == "wr"
        }
        if (turn == 'b' && row == 0) {
            return if (side == CastleSide.KINGSIDE)
                !m.bk && !m.br2 && b[0][5] == EMPTY && b[0][6] == EMPTY && b[0][4] == "bk" && b[0][7] == "br"
            else
                !m.bk && !m.br1 && b[0][1] == EMPTY && b[0][2] == EMPTY && b[0][3] == EMPTY && b[0][4] == "bk" && b[0][0] == "br"
        }
        return false
    }

    /** Nước đi hợp lệ của quân tại (r,c) – chỉ khi đến lượt màu đó. */
    fun legalMovesFrom(r: Int, c: Int): List<Square> {
        if (!inBounds(r, c) || gameOver != null || pendingPromotion != null) return emptyList()
        val piece = board[r][c]
        if (piece == EMPTY || piece[0] != turn) return emptyList()
        return getMoves(piece, r, c)
    }

    fun allMovesFor(color: Char): List<Pair<Square, Square>> {
        val res = ArrayList<Pair<Square, Square>>(40)
        for (r in 0..7) for (c in 0..7) {
            val p = board[r][c]
            if (p != EMPTY && p[0] == color) {
                for (m in getMoves(p, r, c)) res.add(Square(r, c) to m)
            }
        }
        return res
    }

    /**
     * Bổ sung cho giao diện (không đổi luật): vua màu [color] có đang bị quân đối phương nhắm tới không.
     * Dùng để tô đỏ ô vua và hiện chữ "Chiếu!" – vì theo luật bản web, để vua bị ăn là thua.
     */
    fun isKingUnderAttack(color: Char): Boolean {
        val b = board
        var kr = -1
        var kc = -1
        for (r in 0..7) for (c in 0..7) if (b[r][c] == "${color}k") { kr = r; kc = c }
        if (kr < 0) return false
        for (r in 0..7) for (c in 0..7) {
            val p = b[r][c]
            if (p != EMPTY && p[0] != color && getMoves(p, r, c).any { it.r == kr && it.c == kc }) return true
        }
        return false
    }

    fun kingSquare(color: Char): Square? {
        for (r in 0..7) for (c in 0..7) if (board[r][c] == "${color}k") return Square(r, c)
        return null
    }

    // ------------------------------------------------------------------
    //  movePiece – port từ chess.tsx (bản offline có chọn quân phong cấp)
    // ------------------------------------------------------------------
    fun movePiece(fromRow: Int, fromCol: Int, toRow: Int, toCol: Int): MoveResult {
        if (gameOver != null || pendingPromotion != null) return MoveResult.INVALID
        if (!inBounds(fromRow, fromCol) || !inBounds(toRow, toCol)) return MoveResult.INVALID

        val b = board
        val piece = b[fromRow][fromCol]
        if (piece == EMPTY || piece[0] != turn) return MoveResult.INVALID

        val isValid = getMoves(piece, fromRow, fromCol).any { it.r == toRow && it.c == toCol }
        if (!isValid) return MoveResult.INVALID

        val captured = b[toRow][toCol]
        val notation = toChessNotation(fromRow, fromCol, toRow, toCol, piece, captured)
        moveHistory.add(MoveRecord(notation, piece[0]))

        if (captured != EMPTY) {
            if (captured[0] == 'w') whiteLost.add(captured) else blackLost.add(captured)
        }

        val castle = applyCastleAndFlags(piece, fromCol, toRow, toCol)

        b[fromRow][fromCol] = EMPTY
        b[toRow][toCol] = piece

        // Luật của bản web: ăn được vua là thắng
        if (captured == "wk" || captured == "bk") {
            val winner = if (captured == "wk") 'b' else 'w'
            val over = GameOver(winner, if (winner == 'w') "Trắng thắng!" else "Đen thắng!")
            gameOver = over
            return MoveResult(true, captured, notation, castle, null, over)
        }

        // checkPromotion – chờ người chơi chọn quân (promote())
        var promoPos: Square? = null
        if ((piece == "wp" && toRow == 0) || (piece == "bp" && toRow == 7)) {
            promoPos = Square(toRow, toCol)
            pendingPromotion = promoPos
        }

        turn = if (turn == 'w') 'b' else 'w'
        return MoveResult(true, captured, notation, castle, promoPos, null)
    }

    /** Port từ promote(newPiece): newPiece là 'q','r','b','n'. */
    fun promote(newPiece: Char): Boolean {
        val pos = pendingPromotion ?: return false
        if (newPiece !in "qrbn") return false
        val color = board[pos.r][pos.c][0]
        board[pos.r][pos.c] = "$color$newPiece"
        pendingPromotion = null
        if (moveHistory.isNotEmpty()) {
            val last = moveHistory.removeAt(moveHistory.lastIndex)
            moveHistory.add(last.copy(notation = last.notation + "=" + newPiece.uppercaseChar()))
        }
        return true
    }

    /** Hết giờ / đầu hàng – kết thúc ván từ bên ngoài. */
    fun endGame(winner: Char, message: String) {
        gameOver = GameOver(winner, message)
    }

    // ------------------------------------------------------------------
    //  Dùng cho AI: applyMoveSilent + snapshot (port từ chess.tsx)
    // ------------------------------------------------------------------
    internal data class Snapshot(val board: Board, val moved: MovedFlags, val turn: Char)

    private val snapshotStack = ArrayList<Snapshot>()

    internal fun pushSnapshot() {
        snapshotStack.add(Snapshot(board.deepCopy(), moved.copy(), turn))
    }

    internal fun popSnapshot() {
        val s = snapshotStack.removeLastOrNull() ?: return
        board = s.board
        moved = s.moved
        turn = s.turn
    }

    /** Đi quân "im lặng" (không lịch sử, không âm thanh), tự động phong Hậu. */
    internal fun applyMoveSilent(fromRow: Int, fromCol: Int, toRow: Int, toCol: Int) {
        val b = board
        val piece = b[fromRow][fromCol]
        applyCastleAndFlags(piece, fromCol, toRow, toCol)
        b[fromRow][fromCol] = EMPTY
        b[toRow][toCol] = if ((piece == "wp" && toRow == 0) || (piece == "bp" && toRow == 7)) "${piece[0]}q" else piece
        turn = if (turn == 'w') 'b' else 'w'
    }

    /** Bản sao độc lập để AI tính toán trên luồng nền mà không đụng vào ván đang hiển thị. */
    fun copyForSearch(): ChessEngine {
        val e = ChessEngine()
        e.board = board.deepCopy()
        e.turn = turn
        e.moved = moved.copy()
        return e
    }

    private fun applyCastleAndFlags(piece: String, fromCol: Int, toRow: Int, toCol: Int): CastleSide? {
        val b = board
        var castle: CastleSide? = null
        if (piece == "wk") {
            if (!moved.wk && toRow == 7 && toCol == 6) {
                b[7][5] = b[7][7]; b[7][7] = EMPTY; moved.wr2 = true; castle = CastleSide.KINGSIDE
            } else if (!moved.wk && toRow == 7 && toCol == 2) {
                b[7][3] = b[7][0]; b[7][0] = EMPTY; moved.wr1 = true; castle = CastleSide.QUEENSIDE
            }
            moved.wk = true
        } else if (piece == "bk") {
            if (!moved.bk && toRow == 0 && toCol == 6) {
                b[0][5] = b[0][7]; b[0][7] = EMPTY; moved.br2 = true; castle = CastleSide.KINGSIDE
            } else if (!moved.bk && toRow == 0 && toCol == 2) {
                b[0][3] = b[0][0]; b[0][0] = EMPTY; moved.br1 = true; castle = CastleSide.QUEENSIDE
            }
            moved.bk = true
        }
        if (piece == "wr" && fromCol == 0) moved.wr1 = true
        if (piece == "wr" && fromCol == 7) moved.wr2 = true
        if (piece == "br" && fromCol == 0) moved.br1 = true
        if (piece == "br" && fromCol == 7) moved.br2 = true
        return castle
    }

    companion object {
        val ROOK_DIRS = arrayOf(intArrayOf(1, 0), intArrayOf(-1, 0), intArrayOf(0, 1), intArrayOf(0, -1))
        val BISHOP_DIRS = arrayOf(intArrayOf(1, 1), intArrayOf(-1, -1), intArrayOf(1, -1), intArrayOf(-1, 1))
        val QUEEN_DIRS = ROOK_DIRS + BISHOP_DIRS
        val KNIGHT_JUMPS = arrayOf(
            intArrayOf(2, 1), intArrayOf(2, -1), intArrayOf(-2, 1), intArrayOf(-2, -1),
            intArrayOf(1, 2), intArrayOf(1, -2), intArrayOf(-1, 2), intArrayOf(-1, -2),
        )
        private val FILES = "abcdefgh"
        private val RANKS = "87654321"

        /** Port từ toChessNotation(): "e4", "Nf3", bổ sung 'x' khi ăn quân, O-O khi nhập thành. */
        fun toChessNotation(fromRow: Int, fromCol: Int, toRow: Int, toCol: Int, piece: String, captured: String): String {
            if (piece[1] == 'k' && kotlin.math.abs(toCol - fromCol) == 2) return if (toCol == 6) "O-O" else "O-O-O"
            val to = "${FILES[toCol]}${RANKS[toRow]}"
            val isPawn = piece[1] == 'p'
            val pieceChar = if (isPawn) "" else piece[1].uppercaseChar().toString()
            val capture = if (captured != EMPTY) (if (isPawn) "${FILES[fromCol]}x" else "x") else ""
            return pieceChar + capture + to
        }

        fun squareName(r: Int, c: Int) = "${FILES[c]}${RANKS[r]}"
    }
}
