package com.nnk.chessena.engine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.nnk.chessena.ui.screens.puzzle.Puzzle;
import com.nnk.chessena.ui.screens.puzzle.Puzzles;

import org.junit.Test;

import java.util.List;

/** Chạy: chuột phải thư mục test → Run 'Tests in engine' (không cần emulator). */
public class ChessEngineTest {

    /** Tạo bàn cờ trống rồi đặt quân theo cặp ("e8", "bk"), ("e1", "wq")... */
    private static String[][] emptyRows(String... squareAndPiece) {
        String[][] rows = new String[8][8];
        for (String[] row : rows) java.util.Arrays.fill(row, ChessEngine.EMPTY);
        for (int i = 0; i < squareAndPiece.length; i += 2) {
            String sq = squareAndPiece[i];
            rows[8 - (sq.charAt(1) - '0')][sq.charAt(0) - 'a'] = squareAndPiece[i + 1];
        }
        return rows;
    }

    private static MoveRecord last(List<MoveRecord> list) {
        return list.get(list.size() - 1);
    }

    @Test
    public void openingHas20Moves() {
        assertEquals(20, new ChessEngine().allMovesFor('w').size());
    }

    @Test
    public void cannotMoveTwiceInARow() {
        ChessEngine e = new ChessEngine();
        assertTrue(e.movePiece(6, 4, 4, 4).valid);
        assertFalse(e.movePiece(6, 3, 4, 3).valid);
        assertEquals("e4", last(e.getMoveHistory()).notation);
    }

    @Test
    public void kingsideCastling() {
        ChessEngine e = new ChessEngine();
        int[][] moves = {{6, 4, 4, 4}, {1, 4, 3, 4}, {7, 6, 5, 5}, {0, 1, 2, 2}, {7, 5, 4, 2}, {0, 6, 2, 5}};
        for (int[] m : moves) assertTrue(e.movePiece(m[0], m[1], m[2], m[3]).valid);
        MoveResult r = e.movePiece(7, 4, 7, 6);
        assertEquals(CastleSide.KINGSIDE, r.castle);
        assertEquals("wr", e.getBoard()[7][5]);
        assertEquals("O-O", last(e.getMoveHistory()).notation);
    }

    @Test
    public void capturingKingEndsGame() {
        ChessEngine e = new ChessEngine();
        e.loadPosition(emptyRows("e8", "bk", "e1", "wq", "h1", "wk"), 'w');
        MoveResult r = e.movePiece(7, 4, 0, 4);
        assertNotNull(r.gameOver);
        assertEquals('w', r.gameOver.winner);
        assertFalse(e.movePiece(0, 4, 1, 4).valid);
    }

    @Test
    public void promotionWaitsForChoice() {
        ChessEngine e = new ChessEngine();
        e.loadPosition(emptyRows("a7", "wp", "h1", "wk", "h8", "bk"), 'w');
        MoveResult r = e.movePiece(1, 0, 0, 0);
        assertEquals(new Square(0, 0), r.promotionPos);
        assertFalse(e.movePiece(0, 7, 0, 6).valid);
        assertTrue(e.promote('n'));
        assertEquals("wn", e.getBoard()[0][0]);
    }

    @Test
    public void aiReturnsLegalMove() {
        ChessEngine e = new ChessEngine();
        e.movePiece(6, 4, 4, 4);
        Move mv = ChessAI.findBestMove(e, Difficulty.HARD);
        assertNotNull(mv);
        assertTrue(e.legalMovesFrom(mv.from.r, mv.from.c).contains(mv.to));
    }

    @Test
    public void aiCapturesFreeQueen() {
        ChessEngine e = new ChessEngine();
        e.loadPosition(emptyRows("e8", "bk", "d5", "wq", "e6", "bp", "a1", "wk"), 'b');
        Move mv = ChessAI.findBestMove(e, Difficulty.MEDIUM);
        assertNotNull(mv);
        assertEquals(new Square(3, 3), mv.to);
    }

    @Test
    public void allPuzzlesAreSolvable() {
        for (Puzzle p : Puzzles.PUZZLES) {
            ChessEngine e = new ChessEngine();
            e.loadPosition(Puzzles.parseFen(p.fen), p.sideToMove);
            for (String m : p.solution) {
                Move mv = Puzzles.parseUci(m);
                MoveResult r = e.movePiece(mv.from.r, mv.from.c, mv.to.r, mv.to.c);
                assertTrue("Câu đố " + p.id + " sai ở nước " + m, r.valid);
                if (r.promotionPos != null) e.promote('q');
            }
        }
    }
}
