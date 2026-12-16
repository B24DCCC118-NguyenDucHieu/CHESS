package com.nnk.chessena.ui.screens.play;

import com.nnk.chessena.engine.GameOver;
import com.nnk.chessena.engine.Move;
import com.nnk.chessena.engine.MoveRecord;
import com.nnk.chessena.engine.Square;

import java.util.Collections;
import java.util.List;

/** Trạng thái màn hình chơi cờ offline mà GameViewModel phát ra cho GameActivity. */
public class GameUiState {
    public String[][] board = new String[0][];
    public char turn = 'w';
    public Square selected = null;
    public List<Square> hints = Collections.emptyList();
    public Move lastMove = null;
    public List<MoveRecord> moves = Collections.emptyList();
    public List<String> whiteLost = Collections.emptyList();
    public List<String> blackLost = Collections.emptyList();
    public long whiteMillis = 0;
    public long blackMillis = 0;
    public boolean timed = true;
    public Square promotion = null;
    public char promotionColor = 'w';
    public GameOver gameOver = null;
    public boolean aiThinking = false;
    public Square checkSquare = null;
    public char playerColor = 'w';
    public boolean flipped = false;
    public boolean canUndo = false;

    public GameUiState copy() {
        GameUiState s = new GameUiState();
        s.board = board;
        s.turn = turn;
        s.selected = selected;
        s.hints = hints;
        s.lastMove = lastMove;
        s.moves = moves;
        s.whiteLost = whiteLost;
        s.blackLost = blackLost;
        s.whiteMillis = whiteMillis;
        s.blackMillis = blackMillis;
        s.timed = timed;
        s.promotion = promotion;
        s.promotionColor = promotionColor;
        s.gameOver = gameOver;
        s.aiThinking = aiThinking;
        s.checkSquare = checkSquare;
        s.playerColor = playerColor;
        s.flipped = flipped;
        s.canUndo = canUndo;
        return s;
    }
}
