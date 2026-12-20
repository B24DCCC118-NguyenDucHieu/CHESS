package com.nnk.chessena.ui.screens.play;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.nnk.chessena.data.local.SavedGameStore;
import com.nnk.chessena.engine.ChessAI;
import com.nnk.chessena.engine.ChessEngine;
import com.nnk.chessena.engine.Difficulty;
import com.nnk.chessena.engine.GameOver;
import com.nnk.chessena.engine.Move;
import com.nnk.chessena.engine.MoveResult;
import com.nnk.chessena.engine.Square;
import com.nnk.chessena.ui.components.Event;
import com.nnk.chessena.ui.screens.puzzle.Puzzles;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Logic ván cờ offline: đi quân, AI (chạy trên luồng nền), đồng hồ, gợi ý, hoàn tác, đầu hàng.
 * AI và gợi ý chạy bằng ExecutorService; kết quả đưa về luồng chính bằng Handler.
 */
public class GameViewModel extends ViewModel {

    private final GameConfig config;
    private final SavedGameStore store;
    /** Ván này đang nằm trong bộ nhớ lưu (đã lưu ít nhất một lần, hoặc được mở lại từ đó). */
    private boolean ownsSave = false;
    /** Mã của ván hiện tại (đổi mỗi khi bắt đầu ván mới) */
    private long gameId;
    private final ChessEngine engine = new ChessEngine();
    private final char playerColor;

    private long whiteMillis;
    private long blackMillis;
    private boolean flipped;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private Runnable clockTask = null;
    /** Tăng lên mỗi khi huỷ lượt AI – kết quả AI cũ sẽ bị bỏ qua */
    private int aiGeneration = 0;
    private boolean cleared = false;
    private boolean resigned = false;

    private final MutableLiveData<GameUiState> state = new MutableLiveData<>(new GameUiState());
    /** Phát âm thanh: true = ăn quân */
    private final MutableLiveData<Event<Boolean>> sound = new MutableLiveData<>();

    /** Các nước đã đi (kể cả quân phong cấp) – dùng để hoàn tác bằng cách đi lại từ đầu. */
    private final List<PlayedMove> played = new ArrayList<>();

    private static final class PlayedMove {
        final Square from;
        final Square to;
        char promotion; // 'q','r','b','n' hoặc 0 nếu không phong cấp

        PlayedMove(Square from, Square to) {
            this.from = from;
            this.to = to;
        }
    }

    /** Người chơi đã đóng hộp thoại kết thúc ván (giữ lại khi Activity tạo lại). */
    public boolean gameOverDismissed = false;

    /**
     * @param store nơi lưu ván dở (null = không lưu, dùng trong test)
     * @param saved ván cần mở lại, hoặc null để bắt đầu ván mới
     */
    public GameViewModel(GameConfig config, SavedGameStore store, SavedGameStore.SavedGame saved) {
        this.config = config;
        this.store = store;
        this.playerColor = saved != null ? saved.playerColor
                : config.playerColor == 'r' ? (new Random().nextBoolean() ? 'w' : 'b')
                : config.playerColor;
        this.whiteMillis = config.minutes * 60_000L;
        this.blackMillis = config.minutes * 60_000L;
        this.flipped = config.mode == GameMode.AI && playerColor == 'b';
        if (saved != null) restore(saved);
        else startGame();
    }

    /** Factory để ViewModelProvider tạo GameViewModel có tham số config. */
    public static ViewModelProvider.Factory factory(GameConfig config, SavedGameStore store,
                                                    SavedGameStore.SavedGame saved) {
        return new ViewModelProvider.Factory() {
            @NonNull
            @Override
            @SuppressWarnings("unchecked")
            public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
                return (T) new GameViewModel(config, store, saved);
            }
        };
    }

    public long getGameId() {
        return gameId;
    }

    public GameConfig getConfig() {
        return config;
    }

    public LiveData<GameUiState> getState() {
        return state;
    }

    public LiveData<Event<Boolean>> getSound() {
        return sound;
    }

    private GameUiState current() {
        GameUiState s = state.getValue();
        return s != null ? s : new GameUiState();
    }

    /** Nút "Ván mới" / "Chơi lại": bỏ ván đang lưu rồi bắt đầu lại. */
    public void newGame() {
        if (store != null && ownsSave) store.clear();
        ownsSave = false;
        startGame();
    }

    private void startGame() {
        gameId = new Random().nextLong();
        cancelAi();
        stopClock();
        engine.reset();
        played.clear();
        resigned = false;
        whiteMillis = config.minutes * 60_000L;
        blackMillis = config.minutes * 60_000L;
        publish(null, Collections.emptyList(), null, false);
        if (config.minutes > 0) startClock();
        maybeAiMove();
    }

    /** Mở lại ván đã lưu: đi lại toàn bộ nước từ thế cờ đầu, khôi phục đồng hồ và hướng bàn. */
    private void restore(SavedGameStore.SavedGame saved) {
        ownsSave = true;
        gameId = saved.gameId;
        engine.reset();
        played.clear();
        Move last = null;
        for (String uci : saved.moves.trim().split("\\s+")) {
            if (uci.length() < 4) break;
            Move m = Puzzles.parseUci(uci);
            MoveResult r = engine.movePiece(m.from.r, m.from.c, m.to.r, m.to.c);
            if (!r.valid) break; // dữ liệu hỏng: giữ tới nước hợp lệ cuối cùng
            PlayedMove pm = new PlayedMove(m.from, m.to);
            if (r.promotionPos != null && uci.length() > 4) {
                engine.promote(uci.charAt(4));
                pm.promotion = uci.charAt(4);
            }
            played.add(pm);
            last = m;
        }
        if (config.minutes > 0) {
            whiteMillis = Math.max(1, saved.whiteMillis);
            blackMillis = Math.max(1, saved.blackMillis);
        }
        flipped = saved.flipped;
        publish(null, Collections.emptyList(), last, false);
        if (config.minutes > 0 && engine.getGameOver() == null) startClock();
        if (engine.getPendingPromotion() == null) maybeAiMove();
    }

    /**
     * Ghi ván hiện tại vào bộ nhớ: ván đang dở thì lưu, ván đã kết thúc thì xoá.
     * Gọi sau mỗi nước đi và khi rời màn hình (để lưu cả thời gian còn lại trên đồng hồ).
     */
    public void persist() {
        if (store == null) return;
        if (engine.getGameOver() != null || played.isEmpty()) {
            if (ownsSave) store.clear();
            ownsSave = false;
            return;
        }
        store.save(new SavedGameStore.SavedGame(config.mode.name(), config.difficulty.name(), playerColor,
                config.minutes, uciMoves(), whiteMillis, blackMillis, flipped, gameId));
        ownsSave = true;
    }

    /** Các nước đã đi dạng UCI cách nhau bởi dấu cách – để lưu ván và để phân tích. */
    public String uciMoves() {
        StringBuilder moves = new StringBuilder();
        for (PlayedMove m : played) {
            if (moves.length() > 0) moves.append(' ');
            moves.append(uci(m.from)).append(uci(m.to));
            if (m.promotion != 0) moves.append(m.promotion);
        }
        return moves.toString();
    }

    public char getPlayerColor() {
        return playerColor;
    }

    private static String uci(Square s) {
        return "" + (char) ('a' + s.c) + (char) ('0' + 8 - s.r);
    }

    private boolean isHumanTurn() {
        return config.mode == GameMode.LOCAL || engine.getTurn() == playerColor;
    }

    public void onSquareClick(Square sq) {
        GameUiState s = current();
        if (s.gameOver != null || s.promotion != null || s.aiThinking || !isHumanTurn()) return;

        String piece = engine.getBoard()[sq.r][sq.c];
        Square sel = s.selected;
        if (sel != null && s.hints.contains(sq)) {
            doMove(sel, sq);
        } else if (piece.length() == 2 && piece.charAt(0) == engine.getTurn()) {
            publish(sq, engine.legalMovesFrom(sq.r, sq.c), s.lastMove, null);
        } else {
            publish(null, Collections.emptyList(), s.lastMove, null);
        }
    }

    private void doMove(Square from, Square to) {
        char mover = engine.getTurn();
        MoveResult res = engine.movePiece(from.r, from.c, to.r, to.c);
        if (!res.valid) return;
        played.add(new PlayedMove(from, to));
        sound.setValue(new Event<>(res.captured != null && !res.captured.equals(ChessEngine.EMPTY)));

        if (res.promotionPos != null && config.mode == GameMode.AI && mover != playerColor) {
            engine.promote('q'); // AI luôn phong Hậu
            played.get(played.size() - 1).promotion = 'q';
        }
        if (engine.getGameOver() != null) stopClock();
        publish(null, Collections.emptyList(), new Move(from, to), false);
        if (engine.getPendingPromotion() == null) maybeAiMove();
    }

    public void onPromote(char piece) {
        if (engine.promote(piece)) {
            if (!played.isEmpty()) played.get(played.size() - 1).promotion = piece;
            if (engine.getGameOver() != null) stopClock(); // phong cấp có thể gây chiếu hết / pat
            publish(null, Collections.emptyList(), current().lastMove, null);
            maybeAiMove();
        }
    }

    private void maybeAiMove() {
        if (config.mode != GameMode.AI || engine.getGameOver() != null || engine.getTurn() == playerColor) return;
        cancelAi();
        GameUiState thinking = current().copy();
        thinking.aiThinking = true;
        state.setValue(thinking);

        final int generation = aiGeneration;
        // chờ một chút cho người chơi kịp thấy nước vừa đi
        handler.postDelayed(() -> {
            if (generation != aiGeneration) return;
            final ChessEngine snapshot = engine.copyForSearch();
            executor.execute(() -> {
                Move best = ChessAI.findBestMove(snapshot, config.difficulty);
                handler.post(() -> {
                    if (cleared || generation != aiGeneration) return;
                    if (best == null) {
                        engine.endGame(playerColor, GameOver.Reason.NO_MOVES);
                        stopClock();
                        publish(null, Collections.emptyList(), current().lastMove, false);
                    } else {
                        doMove(best.from, best.to);
                    }
                });
            });
        }, 350);
    }

    /** Gợi ý: dùng chính AI để tìm nước tốt cho người chơi. */
    public void showHint() {
        GameUiState s = current();
        if (s.gameOver != null || s.aiThinking || !isHumanTurn()) return;
        final ChessEngine snapshot = engine.copyForSearch();
        final int plies = played.size();
        final long game = gameId;
        executor.execute(() -> {
            Move best = ChessAI.findBestMove(snapshot, Difficulty.HARD);
            handler.post(() -> {
                if (cleared || best == null) return;
                // người chơi đã đi / hoàn tác / mở ván mới trong lúc máy tính: gợi ý cũ không còn đúng
                if (played.size() != plies || gameId != game || engine.getGameOver() != null) return;
                publish(best.from, Collections.singletonList(best.to), s.lastMove, null);
            });
        });
    }

    /** Kết quả khi xin hoà */
    public enum DrawAnswer { ACCEPTED, DECLINED, TOO_EARLY, NOT_NOW }

    /** Máy chỉ nhận hoà sau ít nhất ngần này nước (mỗi bên 5 nước) */
    static final int DRAW_MIN_PLIES = 10;
    /** Máy nhận hoà nếu nó không hơn quá nửa con Tốt (điểm theo góc nhìn của máy, đơn vị 1/100 Tốt) */
    static final int DRAW_MAX_AI_ADVANTAGE = 50;

    /** Quy tắc nhận hoà của máy – tách riêng để test. */
    static DrawAnswer aiDrawAnswer(int aiAdvantage, int plies) {
        if (plies < DRAW_MIN_PLIES) return DrawAnswer.TOO_EARLY;
        return aiAdvantage <= DRAW_MAX_AI_ADVANTAGE ? DrawAnswer.ACCEPTED : DrawAnswer.DECLINED;
    }

    /**
     * Xin hoà. Hai người chơi: cả hai đã đồng ý ngay trên máy nên hoà luôn.
     * Đấu máy: máy đánh giá thế cờ, chỉ nhận khi nó không đang thắng thế.
     */
    public DrawAnswer offerDraw() {
        GameUiState s = current();
        if (engine.getGameOver() != null || engine.getPendingPromotion() != null || s.aiThinking
                || !isHumanTurn()) {
            return DrawAnswer.NOT_NOW;
        }
        DrawAnswer answer;
        if (config.mode == GameMode.LOCAL) {
            answer = DrawAnswer.ACCEPTED;
        } else {
            char ai = playerColor == 'w' ? 'b' : 'w';
            int eval = ChessAI.evaluateBoard(engine); // dương = Trắng hơn
            answer = aiDrawAnswer(ai == 'w' ? eval : -eval, played.size());
        }
        if (answer == DrawAnswer.ACCEPTED) {
            engine.endGame(GameOver.DRAW, GameOver.Reason.AGREED_DRAW);
            resigned = true; // giống đầu hàng: ván kết thúc theo thoả thuận nên không cho hoàn tác
            cancelAi();
            stopClock();
            publish(null, Collections.emptyList(), current().lastMove, false);
        }
        return answer;
    }

    public void resign() {
        if (engine.getGameOver() != null) return;
        char loser = config.mode == GameMode.AI ? playerColor : engine.getTurn();
        char winner = loser == 'w' ? 'b' : 'w';
        engine.endGame(winner, GameOver.Reason.RESIGN);
        resigned = true;
        cancelAi();
        stopClock();
        publish(null, Collections.emptyList(), current().lastMove, false);
    }

    /**
     * Có hoàn tác được không: chưa đi nước nào, đang chọn quân phong cấp,
     * hay ván đã kết thúc do hết giờ / đầu hàng thì không.
     */
    public boolean canUndo() {
        if (engine.getPendingPromotion() != null) return false;
        if (endedByClockOrResign()) return false;
        return countToUndo() > 0;
    }

    /**
     * Số nước cần lùi. 2 người: 1 nước. Đấu máy: lùi tới hết nước gần nhất của người chơi
     * (thường là 2 nước: nước của máy + nước của mình), để lại đúng lượt người chơi.
     */
    private int countToUndo() {
        int n = played.size();
        if (config.mode == GameMode.LOCAL) return n == 0 ? 0 : 1;
        for (int i = n - 1; i >= 0; i--) {
            char mover = i % 2 == 0 ? 'w' : 'b'; // ván luôn bắt đầu từ thế cờ đầu, Trắng đi trước
            if (mover == playerColor) return n - i;
        }
        return 0; // người chơi chưa đi nước nào (vd cầm Đen, máy mới đi nước đầu)
    }

    private boolean endedByClockOrResign() {
        if (engine.getGameOver() == null) return false;
        // ván kết thúc trên bàn cờ (chiếu hết / pat / hoà) thì vẫn cho lùi để xem lại / đi lại
        boolean timedOut = config.minutes > 0 && (whiteMillis <= 0 || blackMillis <= 0);
        return timedOut || resigned;
    }

    public void undo() {
        if (!canUndo()) return;
        int n = countToUndo();
        cancelAi();
        List<PlayedMove> keep = new ArrayList<>(played.subList(0, played.size() - n));
        // đi lại từ đầu: engine tự tính lại bắt qua đường, quyền nhập thành, lặp thế, luật 50 nước
        engine.reset();
        played.clear();
        for (PlayedMove m : keep) {
            engine.movePiece(m.from.r, m.from.c, m.to.r, m.to.c);
            if (m.promotion != 0) engine.promote(m.promotion);
            played.add(m);
        }
        gameOverDismissed = false;
        Move last = keep.isEmpty() ? null : new Move(keep.get(keep.size() - 1).from, keep.get(keep.size() - 1).to);
        publish(null, Collections.emptyList(), last, false);
        if (config.minutes > 0 && clockTask == null) startClock();
        maybeAiMove();
    }

    public void flipBoard() {
        flipped = !flipped;
        GameUiState s = current().copy();
        s.flipped = flipped;
        state.setValue(s);
    }

    private void cancelAi() {
        aiGeneration++;
    }

    /** Rời màn hình (chuyển app, tắt màn hình): dừng đồng hồ để không bị thua vì hết giờ khi không chơi. */
    public void pauseClock() {
        stopClock();
    }

    /** Quay lại màn hình: chạy tiếp đồng hồ nếu ván có giới hạn thời gian và chưa kết thúc. */
    public void resumeClock() {
        if (config.minutes > 0 && engine.getGameOver() == null && clockTask == null) startClock();
    }

    private void startClock() {
        stopClock();
        clockTask = new Runnable() {
            private long last = System.currentTimeMillis();

            @Override
            public void run() {
                if (engine.getGameOver() != null) return;
                long now = System.currentTimeMillis();
                long elapsed = now - last;
                last = now;
                if (engine.getPendingPromotion() != null) {
                    handler.postDelayed(this, 200);
                    return;
                }
                if (engine.getTurn() == 'w') whiteMillis -= elapsed;
                else blackMillis -= elapsed;
                if (whiteMillis <= 0 || blackMillis <= 0) {
                    char loser = whiteMillis <= 0 ? 'w' : 'b';
                    whiteMillis = Math.max(0, whiteMillis);
                    blackMillis = Math.max(0, blackMillis);
                    engine.endGame(loser == 'w' ? 'b' : 'w', GameOver.Reason.TIMEOUT);
                    cancelAi();
                    publish(null, Collections.emptyList(), current().lastMove, false);
                    return;
                }
                GameUiState s = current().copy();
                s.whiteMillis = whiteMillis;
                s.blackMillis = blackMillis;
                state.setValue(s);
                handler.postDelayed(this, 200);
            }
        };
        handler.postDelayed(clockTask, 200);
    }

    private void stopClock() {
        if (clockTask != null) handler.removeCallbacks(clockTask);
        clockTask = null;
    }

    private void publish(Square selected, List<Square> hints, Move lastMove, Boolean aiThinking) {
        Square promo = engine.getPendingPromotion();
        Square check = (engine.getGameOver() == null && engine.isKingUnderAttack(engine.getTurn()))
                ? engine.kingSquare(engine.getTurn()) : null;
        GameUiState s = new GameUiState();
        s.board = ChessEngine.deepCopy(engine.getBoard());
        s.turn = engine.getTurn();
        s.selected = selected;
        s.hints = hints;
        s.lastMove = lastMove;
        s.moves = new ArrayList<>(engine.getMoveHistory());
        s.whiteLost = new ArrayList<>(engine.getWhiteLost());
        s.blackLost = new ArrayList<>(engine.getBlackLost());
        s.whiteMillis = whiteMillis;
        s.blackMillis = blackMillis;
        s.timed = config.minutes > 0;
        s.promotion = promo;
        s.promotionColor = promo != null ? engine.getBoard()[promo.r][promo.c].charAt(0) : 'w';
        s.gameOver = engine.getGameOver();
        s.aiThinking = aiThinking != null ? aiThinking : current().aiThinking;
        s.checkSquare = check;
        s.playerColor = playerColor;
        s.flipped = flipped;
        s.canUndo = canUndo();
        state.setValue(s);
        if (selected == null) persist(); // chọn quân không đổi thế cờ nên khỏi lưu
    }

    @Override
    protected void onCleared() {
        cleared = true;
        cancelAi();
        stopClock();
        handler.removeCallbacksAndMessages(null);
        executor.shutdownNow();
    }
}
