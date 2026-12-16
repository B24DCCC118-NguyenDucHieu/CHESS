package com.nnk.chessena.ui.screens.replay;

import com.nnk.chessena.engine.Move;
import com.nnk.chessena.engine.MoveRecord;
import com.nnk.chessena.engine.Square;

import java.util.Collections;
import java.util.List;

/** Một thế cờ khi xem lại ván: sau [index] nước (0 = thế cờ ban đầu). */
public class ReplayUiState {
    public int index = 0;
    public int total = 0;
    public String[][] board = new String[0][];
    public char turn = 'w';
    public Move lastMove = null;
    public Square checkSquare = null;
    public List<MoveRecord> moves = Collections.emptyList();
    public List<String> whiteLost = Collections.emptyList();
    public List<String> blackLost = Collections.emptyList();
}
