package com.nnk.chessena.ui.screens.online;

import android.app.Application;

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
 * Logic giống OnlineGamePage.tsx + ChessOnlineCanvas.tsx của bản web:
 * server giữ ván cờ (ChessEngine.js), client chỉ gửi yêu cầu và vẽ lại bàn cờ server trả về.
 */
public class OnlineGameViewModel extends AndroidViewModel {

    private final OnlineGameClient client;
    private final SessionStore session;
    private final ChessRepository repository;

    private final MutableLiveData<OnlineUiState> state = new MutableLiveData<>(new OnlineUiState());
    private final MutableLiveData<Event<Boolean>> sound = new MutableLiveData<>();

    private boolean joined = false;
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
            }
            return;
        } else if (e instanceof OnlineEvent.ConnectError) {
            if (s.status == OnlineStatus.PLAYING) {
                s.message = "Mất kết nối, đang thử lại...";
            } else {
                s.status = OnlineStatus.ERROR;
                s.message = "Không kết nối được server: " + ((OnlineEvent.ConnectError) e).message;
            }
        } else if (e instanceof OnlineEvent.Disconnected) {
            if (s.status != OnlineStatus.PLAYING) return;
            s.message = "Mất kết nối với server";
        } else if (e instanceof OnlineEvent.PlayerColor) {
            s.myColor = ((OnlineEvent.PlayerColor) e).color;
        } else if (e instanceof OnlineEvent.StartGame) {
            OnlineEvent.StartGame ev = (OnlineEvent.StartGame) e;
            s.board = ev.board;
            s.turn = ev.turn;
        } else if (e instanceof OnlineEvent.WaitingForOpponent) {
            s.status = OnlineStatus.WAITING;
        } else if (e instanceof OnlineEvent.BothPlayersJoined) {
            s.status = OnlineStatus.PLAYING;
            s.message = null;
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
        } else if (e instanceof OnlineEvent.GameOverEvent) {
            onGameOver(s, (OnlineEvent.GameOverEvent) e);
        } else if (e instanceof OnlineEvent.MatchResult) {
            onMatchResult(s, (OnlineEvent.MatchResult) e);
            return;
        } else if (e instanceof OnlineEvent.OpponentLeft) {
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
        s.status = OnlineStatus.ENDED;
        if (winnerColor == null) s.resultTitle = "Hoà";
        else if (winnerColor.equals(my)) s.resultTitle = "Bạn thắng!";
        else s.resultTitle = "Bạn thua";
        s.resultMessage = (winnerColor != null && winnerColor == 'w' ? "Trắng" : "Đen") + " đã ăn được Vua";
    }

    private void onMatchResult(OnlineUiState s, OnlineEvent.MatchResult e) {
        Character my = s.myColor;
        String opp = (my != null && my == 'w') ? e.blackUsername : e.whiteUsername;
        if (opp != null) s.opponentName = opp;
        // Bản web: CẢ HAI client đều POST kết quả -> Elo có thể bị cộng 2 lần.
        // Ở app: chỉ người cầm Trắng gửi kết quả.
        if (my != null && my == 'w' && e.whiteUsername != null && e.blackUsername != null) {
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

    /** Ghép trận mới */
    public void playAgain() {
        client.disconnect();
        start();
    }

    public void leave() {
        client.disconnect();
    }

    @Override
    protected void onCleared() {
        client.setListener(null);
        client.disconnect();
    }
}
