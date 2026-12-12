package com.nnk.chessena.engine

import com.nnk.chessena.ui.screens.puzzle.PUZZLES
import com.nnk.chessena.ui.screens.puzzle.parseFen
import com.nnk.chessena.ui.screens.puzzle.parseUci
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Chạy: chuột phải thư mục test → Run 'Tests in engine' (không cần emulator). */
class ChessEngineTest {

    private fun emptyRows(vararg pieces: Pair<String, String>): List<List<String>> {
        val rows = MutableList(8) { MutableList(8) { EMPTY } }
        for ((sq, p) in pieces) rows[8 - sq[1].digitToInt()][sq[0] - 'a'] = p
        return rows
    }

    @Test fun openingHas20Moves() = assertEquals(20, ChessEngine().allMovesFor('w').size)

    @Test fun cannotMoveTwiceInARow() {
        val e = ChessEngine()
        assertTrue(e.movePiece(6, 4, 4, 4).valid)
        assertFalse(e.movePiece(6, 3, 4, 3).valid)
        assertEquals("e4", e.moveHistory.last().notation)
    }

    @Test fun kingsideCastling() {
        val e = ChessEngine()
        listOf(listOf(6, 4, 4, 4), listOf(1, 4, 3, 4), listOf(7, 6, 5, 5), listOf(0, 1, 2, 2), listOf(7, 5, 4, 2), listOf(0, 6, 2, 5))
            .forEach { assertTrue(e.movePiece(it[0], it[1], it[2], it[3]).valid) }
        val r = e.movePiece(7, 4, 7, 6)
        assertEquals(CastleSide.KINGSIDE, r.castle)
        assertEquals("wr", e.board[7][5])
        assertEquals("O-O", e.moveHistory.last().notation)
    }

    @Test fun capturingKingEndsGame() {
        val e = ChessEngine()
        e.loadPosition(emptyRows("e8" to "bk", "e1" to "wq", "h1" to "wk"), 'w')
        val r = e.movePiece(7, 4, 0, 4)
        assertEquals('w', r.gameOver?.winner)
        assertFalse(e.movePiece(0, 4, 1, 4).valid)
    }

    @Test fun promotionWaitsForChoice() {
        val e = ChessEngine()
        e.loadPosition(emptyRows("a7" to "wp", "h1" to "wk", "h8" to "bk"), 'w')
        val r = e.movePiece(1, 0, 0, 0)
        assertEquals(Square(0, 0), r.promotionPos)
        assertFalse(e.movePiece(0, 7, 0, 6).valid)
        assertTrue(e.promote('n'))
        assertEquals("wn", e.board[0][0])
    }

    @Test fun aiReturnsLegalMove() {
        val e = ChessEngine()
        e.movePiece(6, 4, 4, 4)
        val mv = ChessAI.findBestMove(e, Difficulty.HARD)
        assertNotNull(mv)
        assertTrue(e.legalMovesFrom(mv!!.first.r, mv.first.c).contains(mv.second))
    }

    @Test fun aiCapturesFreeQueen() {
        val e = ChessEngine()
        e.loadPosition(emptyRows("e8" to "bk", "d5" to "wq", "e6" to "bp", "a1" to "wk"), 'b')
        assertEquals(Square(3, 3), ChessAI.findBestMove(e, Difficulty.MEDIUM)?.second)
    }

    @Test fun allPuzzlesAreSolvable() {
        for (p in PUZZLES) {
            val e = ChessEngine()
            e.loadPosition(parseFen(p.fen), p.sideToMove)
            for (m in p.solution) {
                val (f, t) = parseUci(m)
                val r = e.movePiece(f.r, f.c, t.r, t.c)
                assertTrue("Câu đố ${p.id} sai ở nước $m", r.valid)
                if (r.promotionPos != null) e.promote('q')
            }
        }
    }
}
