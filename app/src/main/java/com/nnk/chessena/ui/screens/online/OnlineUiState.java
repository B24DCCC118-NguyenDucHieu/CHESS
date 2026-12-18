package com.nnk.chessena.ui.screens.online;

import com.nnk.chessena.R;
import com.nnk.chessena.ChessenaApp;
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
    public String myName = ChessenaApp.text(R.string.you);
    public String opponentName = ChessenaApp.text(R.string.opponent);
    /** Lỗi do chưa đăng nhập -> nút "Đăng nhập" thay cho "Thử lại" */
    public boolean needLogin = false;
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
    /** Thời gian còn lại (ms) tại thời điểm clockAt; null khi server không gửi đồng hồ */
    public Long clockWhiteMs = null;
    public Long clockBlackMs = null;
    /** SystemClock.elapsedRealtime() lúc nhận đồng hồ từ server */
    public long clockAt = 0;
    /** Đối thủ đang xin hoà, chờ mình trả lời */
    public boolean drawOffered = false;
    /** Mình đã xin hoà, chờ đối thủ trả lời */
    public boolean drawPending = false;
    /** Đối thủ mời đấu lại, chờ mình trả lời */
    public boolean rematchOffered = false;
    /** Mình đã mời đấu lại, chờ đối thủ trả lời */
    public boolean rematchPending = false;
    /** Đối thủ đã rời phòng sau khi hết ván -> không đấu lại được */
    public boolean opponentGone = false;
    /** Mình bị mất kết nối giữa ván, đang kết nối lại */
    public boolean reconnecting = false;
    /** Đối thủ bị mất kết nối giữa ván, server đang giữ chỗ */
    public boolean opponentAway = false;

    /** Số giây còn lại của một bên, tính cả thời gian trôi qua từ lúc nhận đồng hồ */
    public Integer secondsLeft(char color, long now) {
        Long base = color == 'w' ? clockWhiteMs : clockBlackMs;
        if (base == null) return null;
        long ms = base;
        if (status == OnlineStatus.PLAYING && turn == color) ms -= now - clockAt;
        return (int) Math.max(0, (ms + 999) / 1000);
    }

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
        s.clockWhiteMs = clockWhiteMs;
        s.clockBlackMs = clockBlackMs;
        s.clockAt = clockAt;
        s.drawOffered = drawOffered;
        s.drawPending = drawPending;
        s.rematchOffered = rematchOffered;
        s.rematchPending = rematchPending;
        s.opponentGone = opponentGone;
        s.reconnecting = reconnecting;
        s.opponentAway = opponentAway;
        return s;
    }
}
