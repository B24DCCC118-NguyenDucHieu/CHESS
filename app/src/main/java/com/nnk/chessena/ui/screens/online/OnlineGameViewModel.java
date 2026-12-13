package com.nnk.chessena.ui.screens.online;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.nnk.chessena.ChessenaApp;
import com.nnk.chessena.data.ChessRepository;
import com.nnk.chessena.data.local.Session;
import com.nnk.chessena.data.local.SessionStore;
import com.nnk.chessena.data.socket.OnlineEvent;
import com.nnk.chessena.data.socket.OnlineGameClient;
import com.nnk.chessena.engine.ChessEngine;
import com.nnk.chessena.engine.Move;
import com.nnk.chessena.engine.MoveRecord;
import com.nnk.chessena.engine.Square;
import com.nnk.chessena.ui.components.Event;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Chơi trực tuyến: server giữ ván cờ, client chỉ gửi yêu cầu và vẽ lại bàn cờ server trả về.
 */
public class OnlineGameViewModel extends AndroidViewModel {

    private final OnlineGameClient client;
    private final SessionStore session;
    private final ChessRepository repository;

    private final MutableLiveData<OnlineUiState> state = new MutableLiveData<>(new OnlineUiState());
    private final MutableLiveData<Event<Boolean>> sound = new MutableLiveData<>();

    /** Mất kết nối giữa ván mà sau ngần này vẫn chưa vào lại được thì coi như thua */
    private static final long REJOIN_TIMEOUT_MS = 40_000;

    private boolean joined = false;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable rejoinTimeout = this::onRejoinTimeout;
    /** Người chơi đã đóng hộp thoại kết quả */
    public boolean resultDismissed = false;

    public OnlineGameViewModel(@NonNull Application application) {
        super(application);
        ChessenaApp app = (ChessenaApp) application;
        client = app.newOnlineClient();
        session = app.getSession();
        repository = app.getRepository();
        client.setListener(this::onEvent);
        start();
    }

    public LiveData<OnlineUiState> getState() {
        return state;
    }

    public LiveData<Event<Boolean>> getSound() {
        return sound;
    }

    private OnlineUiState current() {
        OnlineUiState s = state.getValue();
        return s != null ? s : new OnlineUiState();
    }

    public void start() {
        Session s = session.load();
        if (!s.isLoggedIn()) {
            OnlineUiState err = new OnlineUiState();
            err.status = OnlineStatus.ERROR;
            err.message = "Bạn cần đăng nhập để chơi online";
            state.setValue(err);
            return;
        }
        joined = false;
        OnlineUiState connecting = new OnlineUiState();
        connecting.status = OnlineStatus.CONNECTING;
        connecting.myName = s.username != null ? s.username : "Bạn";
        state.setValue(connecting);
        client.connect(s.token);
    }

    private void onEvent(OnlineEvent e) {
        OnlineUiState s = current().copy();

        if (e instanceof OnlineEvent.Connected) {
            if (!joined) {
                joined = true;
                client.joinGame();
            } else if (s.reconnecting) {
                // socket tự kết nối lại sau khi rớt mạng -> xin vào lại ván đang dở
                client.rejoinGame();
            }
            return;
        } else if (e instanceof OnlineEvent.ConnectError) {
            // đang chơi / đã xong ván thì giữ nguyên bàn cờ và kết quả, chỉ báo lỗi khi đang kết nối / chờ ghép
            if (s.status == OnlineStatus.PLAYING || s.status == OnlineStatus.ENDED) return;
            s.status = OnlineStatus.ERROR;
            s.message = ((OnlineEvent.ConnectError) e).message;
        } else if (e instanceof OnlineEvent.Disconnected) {
            if (s.status == OnlineStatus.PLAYING) {
                // server giữ chỗ một lúc; socket tự kết nối lại rồi xin vào lại ván (xem Connected)
                s.reconnecting = true;
                s.selected = null;
                s.hints = Collections.emptyList();
                s.drawOffered = false;
                s.drawPending = false;
                s.message = "Mất kết nối, đang kết nối lại...";
                handler.removeCallbacks(rejoinTimeout);
                handler.postDelayed(rejoinTimeout, REJOIN_TIMEOUT_MS);
            } else if (s.status == OnlineStatus.ENDED) {
                // đã ra khỏi phòng trên server -> không đấu lại được nữa
                s.opponentGone = true;
                s.rematchOffered = false;
                s.rematchPending = false;
            } else {
                return;
            }
        } else if (e instanceof OnlineEvent.PlayerColor) {
            s.myColor = ((OnlineEvent.PlayerColor) e).color;
        } else if (e instanceof OnlineEvent.StartGame) {
            OnlineEvent.StartGame ev = (OnlineEvent.StartGame) e;
            resetGame(s);
            s.board = ev.board;
            s.turn = ev.turn;
        } else if (e instanceof OnlineEvent.WaitingForOpponent) {
            s.status = OnlineStatus.WAITING;
        } else if (e instanceof OnlineEvent.BothPlayersJoined) {
            OnlineEvent.BothPlayersJoined ev = (OnlineEvent.BothPlayersJoined) e;
            s.status = OnlineStatus.PLAYING;
            s.message = null;
            String opp = (s.myColor != null && s.myColor == 'w') ? ev.blackUsername : ev.whiteUsername;
            if (opp != null) s.opponentName = opp;
            setClock(s, ev.clock);
        } else if (e instanceof OnlineEvent.ValidMoves) {
            if (s.selected == null) return;
            s.hints = ((OnlineEvent.ValidMoves) e).moves;
        } else if (e instanceof OnlineEvent.MoveBroadcast) {
            onMoveBroadcast(s, (OnlineEvent.MoveBroadcast) e);
        } else if (e instanceof OnlineEvent.PromotionRequired) {
            s.promotion = ((OnlineEvent.PromotionRequired) e).pos;
        } else if (e instanceof OnlineEvent.PromotionDone) {
            OnlineEvent.PromotionDone ev = (OnlineEvent.PromotionDone) e;
            s.board = ev.board;
            s.turn = ev.turn;
            s.promotion = null;
        } else if (e instanceof OnlineEvent.InvalidMove) {
            s.selected = null;
            s.hints = Collections.emptyList();
            s.message = ((OnlineEvent.InvalidMove) e).reason;
        } else if (e instanceof OnlineEvent.DrawOffered) {
            if (s.status != OnlineStatus.PLAYING) return;
            s.drawOffered = true;
        } else if (e instanceof OnlineEvent.DrawDeclined) {
            s.drawPending = false;
            s.message = "Đối thủ đã từ chối hoà";
        } else if (e instanceof OnlineEvent.RematchOffered) {
            if (s.status != OnlineStatus.ENDED || s.opponentGone) return;
            s.rematchOffered = true;
        } else if (e instanceof OnlineEvent.RematchDeclined) {
            s.rematchPending = false;
            s.message = "Đối thủ không muốn đấu lại";
        } else if (e instanceof OnlineEvent.RematchUnavailable) {
            s.rematchPending = false;
            s.opponentGone = true;
            s.message = "Đối thủ đã rời phòng, hãy tìm ván mới";
        } else if (e instanceof OnlineEvent.OpponentDisconnected) {
            if (s.status != OnlineStatus.PLAYING) return;
            s.opponentAway = true;
            s.drawOffered = false;
            s.drawPending = false;
            s.message = "Đối thủ mất kết nối, chờ tối đa "
                    + (((OnlineEvent.OpponentDisconnected) e).graceMs / 1000) + " giây...";
        } else if (e instanceof OnlineEvent.OpponentReconnected) {
            s.opponentAway = false;
            s.message = "Đối thủ đã kết nối lại";
        } else if (e instanceof OnlineEvent.ResumeGame) {
            onResumeGame(s, (OnlineEvent.ResumeGame) e);
        } else if (e instanceof OnlineEvent.RejoinFailed) {
            handler.removeCallbacks(rejoinTimeout);
            s.reconnecting = false;
            s.status = OnlineStatus.ENDED;
            s.opponentGone = true;
            s.message = null;
            s.resultTitle = "Mất kết nối";
            s.resultMessage = "Ván đấu đã kết thúc trong lúc bạn mất kết nối.";
        } else if (e instanceof OnlineEvent.GameOverEvent) {
            onGameOver(s, (OnlineEvent.GameOverEvent) e);
        } else if (e instanceof OnlineEvent.MatchResult) {
            onMatchResult(s, (OnlineEvent.MatchResult) e);
            return;
        } else if (e instanceof OnlineEvent.OpponentLeft) {
            if (s.status == OnlineStatus.ENDED) {
                s.opponentGone = true;
                s.rematchOffered = false;
                if (s.rematchPending) {
                    s.rematchPending = false;
                    s.message = "Đối thủ đã rời phòng, hãy tìm ván mới";
                }
                state.setValue(s);
                return;
            }
            if (s.status != OnlineStatus.PLAYING) return;
            s.status = OnlineStatus.ENDED;
            s.resultTitle = "Đối thủ đã rời trận";
            s.resultMessage = "Ván đấu kết thúc do đối thủ thoát.";
        }
        state.setValue(s);
    }

    private void onMoveBroadcast(OnlineUiState s, OnlineEvent.MoveBroadcast e) {
        String target = e.board[e.to.r][e.to.c];
        char mover = !target.isEmpty() ? target.charAt(0) : (e.turn == 'w' ? 'b' : 'w');
        String cap = (e.captured != null && !e.captured.equals(ChessEngine.EMPTY)) ? e.captured : null;
        sound.setValue(new Event<>(cap != null));

        s.board = e.board;
        s.turn = e.turn;
        s.selected = null;
        s.hints = Collections.emptyList();
        s.lastMove = new Move(e.from, e.to);
        setClock(s, e.clock);
        // đi một nước thì lời xin hoà đang chờ bị huỷ (server cũng huỷ)
        s.drawOffered = false;
        s.drawPending = false;
        List<MoveRecord> moves = new ArrayList<>(s.moves);
        moves.add(new MoveRecord(e.notation != null ? e.notation : "?", mover));
        s.moves = moves;
        if (cap != null && cap.charAt(0) == 'w') {
            List<String> lost = new ArrayList<>(s.whiteLost);
            lost.add(cap);
            s.whiteLost = lost;
        }
        if (cap != null && cap.charAt(0) == 'b') {
            List<String> lost = new ArrayList<>(s.blackLost);
            lost.add(cap);
            s.blackLost = lost;
        }
        s.message = null;
    }

    private void onGameOver(OnlineUiState s, OnlineEvent.GameOverEvent e) {
        Character my = s.myColor;
        String winner = e.winner.toLowerCase(Locale.ROOT);
        Character winnerColor = winner.equals("white") ? Character.valueOf('w')
                : winner.equals("black") ? Character.valueOf('b') : null;
        boolean iWon = winnerColor != null && winnerColor.equals(my);
        handler.removeCallbacks(rejoinTimeout);
        freezeClock(s);
        s.reconnecting = false;
        s.opponentAway = false;
        s.status = OnlineStatus.ENDED;
        s.drawOffered = false;
        s.drawPending = false;
        s.message = null;
        if (winnerColor == null) s.resultTitle = "Hoà";
        else if (iWon) s.resultTitle = "Bạn thắng!";
        else s.resultTitle = "Bạn thua";

        String reason = e.reason != null ? e.reason : "king";
        switch (reason) {
            case "resign":
                s.resultMessage = iWon ? "Đối thủ đã đầu hàng" : "Bạn đã đầu hàng";
                break;
            case "timeout":
                s.resultMessage = iWon ? "Đối thủ đã hết thời gian" : "Bạn đã hết thời gian";
                break;
            case "abandon":
                s.resultMessage = "Đối thủ đã rời trận";
                s.opponentGone = true;
                break;
            case "draw":
                s.resultMessage = "Hai bên đồng ý hoà";
                break;
            default:
                s.resultMessage = (winnerColor != null && winnerColor == 'w' ? "Trắng" : "Đen") + " đã ăn được Vua";
        }
    }

    /** Xoá dữ liệu ván cũ trước khi bắt đầu ván mới (ghép trận hoặc đấu lại) */
    private void resetGame(OnlineUiState s) {
        s.moves = Collections.emptyList();
        s.whiteLost = Collections.emptyList();
        s.blackLost = Collections.emptyList();
        s.lastMove = null;
        s.selected = null;
        s.hints = Collections.emptyList();
        s.promotion = null;
        s.resultTitle = null;
        s.resultMessage = null;
        s.message = null;
        s.drawOffered = false;
        s.drawPending = false;
        s.rematchOffered = false;
        s.rematchPending = false;
        s.opponentGone = false;
        s.reconnecting = false;
        s.opponentAway = false;
        s.clockWhiteMs = null;
        s.clockBlackMs = null;
        resultDismissed = false;
    }

    /** Vào lại ván đang dở (sau khi rớt mạng hoặc mở lại app): lấy toàn bộ trạng thái từ server */
    private void onResumeGame(OnlineUiState s, OnlineEvent.ResumeGame e) {
        handler.removeCallbacks(rejoinTimeout);
        boolean wasReconnecting = s.reconnecting;
        resetGame(s);
        s.status = OnlineStatus.PLAYING;
        s.myColor = e.color;
        s.board = e.board;
        s.turn = e.turn;
        s.moves = e.moves;
        s.whiteLost = e.whiteLost;
        s.blackLost = e.blackLost;
        s.lastMove = e.lastMove;
        String opp = e.color == 'w' ? e.blackUsername : e.whiteUsername;
        if (opp != null) s.opponentName = opp;
        setClock(s, e.clock);
        s.message = wasReconnecting ? "Đã kết nối lại ván đấu" : "Tiếp tục ván đấu đang dở";
    }

    /** Quá lâu không vào lại được ván (server tắt / mất mạng hẳn) */
    private void onRejoinTimeout() {
        OnlineUiState s = current().copy();
        if (!s.reconnecting) return;
        client.disconnect();
        freezeClock(s);
        s.reconnecting = false;
        s.status = OnlineStatus.ENDED;
        s.opponentGone = true;
        s.message = null;
        s.resultTitle = "Mất kết nối";
        s.resultMessage = "Không kết nối lại được máy chủ, ván đấu bị xử thua.";
        state.setValue(s);
    }

    /** Lưu thời gian còn lại do server gửi, kèm mốc thời gian nhận để đồng hồ tự đếm ngược */
    private static void setClock(OnlineUiState s, OnlineEvent.Clock clock) {
        if (clock == null) return;
        s.clockWhiteMs = clock.whiteMs;
        s.clockBlackMs = clock.blackMs;
        s.clockAt = SystemClock.elapsedRealtime();
    }

    /** Dừng đồng hồ khi ván kết thúc: chốt thời gian còn lại của bên đang đi */
    private static void freezeClock(OnlineUiState s) {
        if (s.status != OnlineStatus.PLAYING) return;
        long now = SystemClock.elapsedRealtime();
        if (s.turn == 'w' && s.clockWhiteMs != null) s.clockWhiteMs = Math.max(0, s.clockWhiteMs - (now - s.clockAt));
        if (s.turn == 'b' && s.clockBlackMs != null) s.clockBlackMs = Math.max(0, s.clockBlackMs - (now - s.clockAt));
        s.clockAt = now;
    }

    private void onMatchResult(OnlineUiState s, OnlineEvent.MatchResult e) {
        Character my = s.myColor;
        String opp = (my != null && my == 'w') ? e.blackUsername : e.whiteUsername;
        if (opp != null) s.opponentName = opp;
        // Để Elo không bị cập nhật 2 lần: chỉ người cầm Trắng gửi kết quả; riêng khi đối thủ rời trận thì người còn lại gửi
        // (vì có thể chính bên Trắng đã thoát).
        boolean iPost = my != null && (my == 'w' || "abandon".equals(e.reason));
        if (iPost && e.whiteUsername != null && e.blackUsername != null) {
            state.setValue(s);
            repository.postResult(e.whiteUsername, e.blackUsername, e.winnerCode, new ChessRepository.Callback<Void>() {
                @Override
                public void onSuccess(Void data) {
                    appendResultMessage("\nĐã lưu kết quả & cập nhật Elo");
                }

                @Override
                public void onError(String message) {
                    appendResultMessage("\nKhông lưu được kết quả: " + message);
                }
            });
        } else {
            state.setValue(s);
            appendResultMessage("\nKết quả đã được lưu vào lịch sử");
        }
    }

    private void appendResultMessage(String text) {
        OnlineUiState s = current().copy();
        s.resultMessage = (s.resultMessage != null ? s.resultMessage : "") + text;
        state.setValue(s);
    }

    public void onSquareClick(Square sq) {
        OnlineUiState s = current();
        Character my = s.myColor;
        if (my == null) return;
        if (s.status != OnlineStatus.PLAYING || s.turn != my || s.promotion != null) return;
        String piece = s.board[sq.r][sq.c];
        OnlineUiState next = s.copy();
        if (s.selected != null && s.hints.contains(sq)) {
            client.requestMove(s.selected, sq);
            next.selected = null;
            next.hints = Collections.emptyList();
        } else if (piece.length() == 2 && piece.charAt(0) == my) {
            next.selected = sq;
            next.hints = Collections.emptyList();
            state.setValue(next);
            client.requestValidMoves(sq);
            return;
        } else {
            next.selected = null;
            next.hints = Collections.emptyList();
        }
        state.setValue(next);
    }

    public void onPromote(char piece) {
        Square pos = current().promotion;
        if (pos == null) return;
        client.promote(piece, pos);
        OnlineUiState s = current().copy();
        s.promotion = null;
        state.setValue(s);
    }

    /** Đầu hàng: server xử thua mình và báo kết quả cho cả hai */
    public void resign() {
        if (current().status == OnlineStatus.PLAYING) client.resign();
    }

    /** Gửi lời xin hoà cho đối thủ */
    public void offerDraw() {
        OnlineUiState s = current();
        if (s.status != OnlineStatus.PLAYING || s.drawPending) return;
        client.offerDraw();
        OnlineUiState next = s.copy();
        next.drawPending = true;
        next.message = "Đã gửi lời xin hoà, chờ đối thủ trả lời...";
        state.setValue(next);
    }

    /** Trả lời lời xin hoà của đối thủ */
    public void respondDraw(boolean accept) {
        OnlineUiState s = current();
        if (!s.drawOffered) return;
        client.respondDraw(accept);
        OnlineUiState next = s.copy();
        next.drawOffered = false;
        state.setValue(next);
    }

    /** Mời đối thủ vừa đấu đánh thêm ván nữa (đổi màu quân) */
    public void offerRematch() {
        OnlineUiState s = current();
        if (s.status != OnlineStatus.ENDED || s.rematchPending) return;
        OnlineUiState next = s.copy();
        if (s.opponentGone) {
            next.message = "Đối thủ đã rời phòng, hãy tìm ván mới";
        } else {
            client.offerRematch();
            next.rematchPending = true;
            next.message = "Đã mời đấu lại, chờ đối thủ trả lời...";
        }
        state.setValue(next);
    }

    /** Trả lời lời mời đấu lại của đối thủ */
    public void respondRematch(boolean accept) {
        OnlineUiState s = current();
        if (!s.rematchOffered) return;
        client.respondRematch(accept);
        OnlineUiState next = s.copy();
        next.rematchOffered = false;
        state.setValue(next);
    }

    /** Ghép trận mới */
    public void playAgain() {
        handler.removeCallbacks(rejoinTimeout);
        client.disconnect();
        start();
    }

    public void leave() {
        client.disconnect();
    }

    @Override
    protected void onCleared() {
        handler.removeCallbacks(rejoinTimeout);
        client.setListener(null);
        client.disconnect();
    }
}
