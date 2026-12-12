package com.nnk.chessena.ui.screens.online;

import com.nnk.chessena.engine.ChessEngine;
import com.nnk.chessena.engine.Move;
import com.nnk.chessena.engine.MoveRecord;
import com.nnk.chessena.engine.Square;

import java.util.Collections;
import java.util.List;

/** Trạng thái màn hình chơi online. */
public class OnlineUiState {
    public OnlineStatus status = OnlineStatus.CONNECTING;
    public String[][] board = ChessEngine.initialBoard();
    public char turn = 'w';
    /** null khi server chưa báo màu quân */
    public Character myColor = null;
    public String myName = "Bạn";
    public String opponentName = "Đối thủ";
    public Square selected = null;
    public List<Square> hints = Collections.emptyList();
    public Move lastMove = null;
    public List<MoveRecord> moves = Collections.emptyList();
    public List<String> whiteLost = Collections.emptyList();
    public List<String> blackLost = Collections.emptyList();
    public Square promotion = null;
    public String resultTitle = null;
    public String resultMessage = null;
    public String message = null;

    public OnlineUiState copy() {
        OnlineUiState s = new OnlineUiState();
        s.status = status;
        s.board = board;
        s.turn = turn;
        s.myColor = myColor;
        s.myName = myName;
        s.opponentName = opponentName;
        s.selected = selected;
        s.hints = hints;
        s.lastMove = lastMove;
        s.moves = moves;
        s.whiteLost = whiteLost;
        s.blackLost = blackLost;
        s.promotion = promotion;
        s.resultTitle = resultTitle;
        s.resultMessage = resultMessage;
        s.message = message;
        return s;
    }
}
