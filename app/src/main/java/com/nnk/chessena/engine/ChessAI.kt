package com.nnk.chessena.engine

import kotlin.random.Random

/**
 * Port AI từ chess.tsx: negamax + alpha-beta, đánh giá = giá trị quân + bảng vị trí (PST) + độ cơ động.
 * Bản web dùng SEARCH_DEPTH = 5; ở app chia thành nhiều mức độ khó.
 */
enum class Difficulty(val label: String, val depth: Int) {
    EASY("Dễ", 1),
    MEDIUM("Trung bình", 2),
    HARD("Khó", 3),
    EXPERT("Chuyên gia", 4),
    MASTER("Kiện tướng (như bản web)", 5),
}

object ChessAI {

    private val PIECE_VALUE = mapOf('p' to 100, 'n' to 320, 'b' to 330, 'r' to 500, 'q' to 900, 'k' to 20000)

    private val PST_PAWN = arrayOf(
        intArrayOf(0, 0, 0, 0, 0, 0, 0, 0),
        intArrayOf(10, 10, 10, 10, 10, 10, 10, 10),
        intArrayOf(5, 5, 10, 15, 15, 10, 5, 5),
        intArrayOf(0, 0, 0, 20, 20, 0, 0, 0),
        intArrayOf(5, -5, -10, 25, 25, -10, -5, 5),
        intArrayOf(5, 10, 10, 20, 20, 10, 10, 5),
        intArrayOf(50, 50, 50, 50, 50, 50, 50, 50),
        intArrayOf(0, 0, 0, 0, 0, 0, 0, 0),
    )
    private val PST_KNIGHT = arrayOf(
        intArrayOf(-50, -40, -30, -30, -30, -30, -40, -50),
        intArrayOf(-40, -20, 0, 5, 5, 0, -20, -40),
        intArrayOf(-30, 5, 10, 15, 15, 10, 5, -30),
        intArrayOf(-30, 0, 15, 20, 20, 15, 0, -30),
        intArrayOf(-30, 5, 15, 20, 20, 15, 5, -30),
        intArrayOf(-30, 0, 10, 15, 15, 10, 0, -30),
        intArrayOf(-40, -20, 0, 0, 0, 0, -20, -40),
        intArrayOf(-50, -40, -30, -30, -30, -30, -40, -50),
    )
    private val PST_BISHOP = PST_KNIGHT
    private val PST_ROOK = arrayOf(
        intArrayOf(0, 0, 0, 5, 5, 0, 0, 0),
        intArrayOf(0, 0, 0, 10, 10, 0, 0, 0),
        intArrayOf(0, 0, 0, 10, 10, 0, 0, 0),
        intArrayOf(0, 0, 0, 10, 10, 0, 0, 0),
        intArrayOf(0, 0, 0, 10, 10, 0, 0, 0),
        intArrayOf(0, 0, 0, 10, 10, 0, 0, 0),
        intArrayOf(25, 25, 25, 25, 25, 25, 25, 25),
        intArrayOf(0, 0, 0, 0, 0, 0, 0, 0),
    )
    private val PST_QUEEN = PST_ROOK
    private val PST_KING = arrayOf(
        intArrayOf(-30, -40, -40, -50, -50, -40, -40, -30),
        intArrayOf(-30, -40, -40, -50, -50, -40, -40, -30),
        intArrayOf(-30, -40, -40, -50, -50, -40, -40, -30),
        intArrayOf(-30, -40, -40, -50, -50, -40, -40, -30),
        intArrayOf(-20, -30, -30, -40, -40, -30, -30, -20),
        intArrayOf(-10, -20, -20, -20, -20, -20, -20, -10),
        intArrayOf(20, 20, 0, 0, 0, 0, 20, 20),
        intArrayOf(20, 30, 10, 0, 0, 10, 30, 20),
    )

    private fun pstValue(pieceChar: Char, row: Int, col: Int, color: Char): Int {
        val r = if (color == 'b') row else 7 - row
        return when (pieceChar) {
            'p' -> PST_PAWN[r][col]
            'n' -> PST_KNIGHT[r][col]
            'b' -> PST_BISHOP[r][col]
            'r' -> PST_ROOK[r][col]
            'q' -> PST_QUEEN[r][col]
            'k' -> PST_KING[r][col]
            else -> 0
        }
    }

    /** Port evaluateBoard(): điểm dương có lợi cho Trắng. */
    fun evaluateBoard(engine: ChessEngine): Int {
        val board = engine.board
        var score = 0
        var mobilityWhite = 0
        var mobilityBlack = 0
        for (r in 0..7) for (c in 0..7) {
            val p = board[r][c]
            if (p == EMPTY) continue
            val color = p[0]
            val piece = p[1]
            val v = (PIECE_VALUE[piece] ?: 0) + pstValue(piece, r, c, color)
            if (color == 'w') score += v else score -= v
            val n = engine.getMoves(p, r, c).size
            if (color == 'w') mobilityWhite += n else mobilityBlack += n
        }
        score += 5 * (mobilityWhite - mobilityBlack)
        return score
    }

    private class Candidate(val from: Square, val to: Square, val isCapture: Boolean)

    private fun generate(engine: ChessEngine): List<Candidate> {
        val board = engine.board
        val side = engine.turn
        val moves = ArrayList<Candidate>(48)
        for (r in 0..7) for (c in 0..7) {
            val p = board[r][c]
            if (p == EMPTY || p[0] != side) continue
            for (m in engine.getMoves(p, r, c)) {
                moves.add(Candidate(Square(r, c), m, board[m.r][m.c] != EMPTY))
            }
        }
        // Ưu tiên nước ăn quân trước (giống bản web) để alpha-beta cắt tỉa tốt hơn
        moves.sortByDescending { it.isCapture }
        return moves
    }

    /** Port negamax(): trả về điểm theo góc nhìn bên đang tới lượt. */
    private fun negamax(engine: ChessEngine, depth: Int, alphaIn: Int, beta: Int): Int {
        val sign = if (engine.turn == 'w') 1 else -1
        if (depth == 0) return evaluateBoard(engine) * sign

        val moves = generate(engine)
        if (moves.isEmpty()) return evaluateBoard(engine) * sign

        var alpha = alphaIn
        var value = Int.MIN_VALUE + 1
        for (mv in moves) {
            // Ăn được vua thì kết thúc luôn (luật bản web) – không cần tìm sâu hơn
            val target = engine.board[mv.to.r][mv.to.c]
            val score = if (target.length == 2 && target[1] == 'k') {
                KING_CAPTURE_SCORE + depth
            } else {
                engine.pushSnapshot()
                engine.applyMoveSilent(mv.from.r, mv.from.c, mv.to.r, mv.to.c)
                val s = -negamax(engine, depth - 1, -beta, -alpha)
                engine.popSnapshot()
                s
            }
            if (score > value) value = score
            if (score > alpha) alpha = score
            if (alpha >= beta) break
        }
        return value
    }

    /**
     * Port makeAIMove(): thử mọi nước của bên đang tới lượt, chọn nước có điểm cao nhất
     * (cộng thêm nhiễu ngẫu nhiên ±4 như bản web để AI không đi lặp lại).
     * Chạy trên bản sao của engine nên an toàn khi gọi từ luồng nền.
     */
    fun findBestMove(source: ChessEngine, difficulty: Difficulty, random: Random = Random.Default): Pair<Square, Square>? {
        val engine = source.copyForSearch()
        val all = generate(engine)
        if (all.isEmpty()) return null

        var bestScore = Double.NEGATIVE_INFINITY
        var best = all[random.nextInt(all.size)]
        for (cand in all) {
            val target = engine.board[cand.to.r][cand.to.c]
            val score = if (target.length == 2 && target[1] == 'k') {
                (KING_CAPTURE_SCORE * 2).toDouble()
            } else {
                engine.pushSnapshot()
                engine.applyMoveSilent(cand.from.r, cand.from.c, cand.to.r, cand.to.c)
                val s = -negamax(engine, difficulty.depth - 1, -INF, INF)
                engine.popSnapshot()
                s.toDouble()
            }
            val adjusted = score + (random.nextDouble() * 8 - 4)
            if (adjusted > bestScore) {
                bestScore = adjusted
                best = cand
            }
        }
        return best.from to best.to
    }

    private const val INF = 999_999
    private const val KING_CAPTURE_SCORE = 100_000
}
