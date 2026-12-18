package com.nnk.chessena.ui.screens.replay;

import com.nnk.chessena.engine.GameAnalysis;

import java.util.Collections;
import java.util.List;

/** Trạng thái phân tích ván trong màn Xem lại. */
public class ReplayAnalysisState {
    public boolean running = false;
    public boolean finished = false;
    public int done = 0;
    public int total = 0;
    /** notes.get(i) là nhận xét cho nước thứ i + 1 */
    public List<GameAnalysis.MoveNote> notes = Collections.emptyList();
}
