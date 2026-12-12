package com.nnk.chessena.ui.screens.puzzle;

import com.nnk.chessena.engine.Move;
import com.nnk.chessena.engine.Square;

import java.util.Collections;
import java.util.List;
import java.util.Set;

public class PuzzleUiState {
    public int index = 0;
    public String[][] board = new String[0][];
    public Square selected = null;
    public List<Square> hints = Collections.emptyList();
    public Move lastMove = null;
    public PuzzleStatus status = PuzzleStatus.SOLVING;
    public Set<Integer> solvedIds = Collections.emptySet();
    public boolean busy = false;

    public Puzzle puzzle() {
        return Puzzles.PUZZLES.get(index);
    }

    public PuzzleUiState copy() {
        PuzzleUiState s = new PuzzleUiState();
        s.index = index;
        s.board = board;
        s.selected = selected;
        s.hints = hints;
        s.lastMove = lastMove;
        s.status = status;
        s.solvedIds = solvedIds;
        s.busy = busy;
        return s;
    }
}
