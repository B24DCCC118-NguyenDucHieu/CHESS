package com.nnk.chessena.engine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;

/** Phân tích ván sau khi chơi. */
public class GameAnalysisTest {

    @Test
    public void foolsMate_whiteBlundersAndBlackFindsMate() {
        List<GameAnalysis.MoveNote> notes = GameAnalysis.analyse("f2f3 e7e5 g2g4 d8h4", 3, null);
        assertEquals(4, notes.size());

        GameAnalysis.MoveNote g4 = notes.get(2);
        assertEquals('w', g4.color);
        assertEquals("g4", g4.played);
        assertEquals("g4 để Đen chiếu hết ngay", GameAnalysis.Quality.BLUNDER, g4.quality);
        assertNotNull(g4.bestNotation);

        GameAnalysis.MoveNote qh4 = notes.get(3);
        assertEquals(GameAnalysis.Quality.BEST, qh4.quality);
        assertTrue(qh4.played.startsWith("Qh4"));
        assertEquals(1, GameAnalysis.count(notes, 'w', GameAnalysis.Quality.BLUNDER));
    }

    @Test
    public void hangingQueenIsABlunder() {
        // 1.e4 e5 2.Qh5 Nc6 3.Qxe5+?? Nxe5 – Hậu ăn Tốt được bảo vệ
        List<GameAnalysis.MoveNote> notes = GameAnalysis.analyse("e2e4 e7e5 d1h5 b8c6 h5e5 c6e5", 3, null);
        assertEquals(GameAnalysis.Quality.BLUNDER, notes.get(4).quality);
        assertEquals(GameAnalysis.Quality.BEST, notes.get(5).quality);
    }

    @Test
    public void stopsAtInvalidMoveAndHandlesEmpty() {
        assertEquals(1, GameAnalysis.analyse("e2e4 e2e4", 2, null).size());
        assertTrue(GameAnalysis.analyse("", 2, null).isEmpty());
        assertTrue(GameAnalysis.analyse(null, 2, null).isEmpty());
    }

    @Test
    public void classifyThresholds() {
        assertEquals(GameAnalysis.Quality.BEST, GameAnalysis.classify(0, false));
        assertEquals(GameAnalysis.Quality.BEST, GameAnalysis.classify(40, true));
        assertEquals(GameAnalysis.Quality.GOOD, GameAnalysis.classify(49, false));
        assertEquals(GameAnalysis.Quality.INACCURACY, GameAnalysis.classify(50, false));
        assertEquals(GameAnalysis.Quality.MISTAKE, GameAnalysis.classify(120, false));
        assertEquals(GameAnalysis.Quality.BLUNDER, GameAnalysis.classify(300, false));
    }
}
