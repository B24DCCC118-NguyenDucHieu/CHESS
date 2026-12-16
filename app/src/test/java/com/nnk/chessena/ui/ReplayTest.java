package com.nnk.chessena.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import com.nnk.chessena.engine.ChessEngine;
import com.nnk.chessena.ui.screens.replay.ReplayUiState;
import com.nnk.chessena.ui.screens.replay.ReplayViewModel;

import org.junit.Test;

import java.util.List;

/** Dựng lại các thế cờ từ chuỗi nước đi đã lưu (màn Xem lại ván). */
public class ReplayTest {

    @Test
    public void foolsMateReplay() {
        List<ReplayUiState> p = ReplayViewModel.buildPositions("f2f3 e7e5 g2g4 d8h4");
        assertEquals(5, p.size());
        assertEquals(4, p.get(0).total);
        assertNull(p.get(0).lastMove);
        assertEquals("wp", p.get(0).board[6][5]);          // thế cờ ban đầu: Tốt f2 còn nguyên
        assertEquals("bq", p.get(4).board[4][7]);          // Hậu Đen ở h4
        assertNotNull(p.get(4).checkSquare);               // Vua Trắng bị chiếu
        assertEquals("Qh4#", p.get(4).moves.get(3).notation);
    }

    @Test
    public void promotionPieceIsKept() {
        // Trắng phong Mã ở nước cuối
        String moves = "a2a4 b7b5 a4b5 a7a6 b5a6 c8b7 a6b7 h7h6 b7a8n";
        List<ReplayUiState> p = ReplayViewModel.buildPositions(moves);
        assertEquals(10, p.size());
        assertEquals("wn", p.get(9).board[0][0]);
    }

    @Test
    public void emptyOrBrokenDataStopsSafely() {
        assertEquals(1, ReplayViewModel.buildPositions(null).size());
        assertEquals(1, ReplayViewModel.buildPositions("").size());
        // nước thứ 2 sai luật -> chỉ giữ thế cờ ban đầu + 1 nước hợp lệ
        List<ReplayUiState> p = ReplayViewModel.buildPositions("e2e4 e2e5 g1f3");
        assertEquals(2, p.size());
        assertEquals(ChessEngine.EMPTY, p.get(1).board[6][4]);
    }
}
