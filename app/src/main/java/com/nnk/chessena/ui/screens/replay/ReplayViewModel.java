package com.nnk.chessena.ui.screens.replay;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.nnk.chessena.engine.ChessEngine;
import com.nnk.chessena.engine.GameAnalysis;
import com.nnk.chessena.engine.Move;
import com.nnk.chessena.engine.MoveResult;
import com.nnk.chessena.ui.screens.puzzle.Puzzles;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Xem lại ván đã đấu: nhận chuỗi nước "e2e4 e7e5 ... a7a8q", cho engine đi lại một lượt
 * để có sẵn mọi thế cờ, sau đó chỉ việc chuyển qua lại giữa các thế cờ.
 */
public class ReplayViewModel extends ViewModel {

    private final List<ReplayUiState> positions = new ArrayList<>();
    private final MutableLiveData<ReplayUiState> state = new MutableLiveData<>();
    private boolean loaded = false;
    private String uciMoves;

    private final MutableLiveData<ReplayAnalysisState> analysis = new MutableLiveData<>();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private volatile boolean cleared = false;

    public LiveData<ReplayAnalysisState> getAnalysis() {
        return analysis;
    }

    /** Phân tích cả ván trên luồng nền (chỉ chạy một lần), cập nhật tiến độ sau mỗi nước. */
    public void analyse() {
        if (analysis.getValue() != null || uciMoves == null) return;
        ReplayAnalysisState start = new ReplayAnalysisState();
        start.running = true;
        start.total = positions.size() - 1;
        analysis.setValue(start);
        final String moves = uciMoves;
        executor.execute(() -> {
            List<GameAnalysis.MoveNote> notes = GameAnalysis.analyse(moves, GameAnalysis.DEFAULT_DEPTH,
                    new GameAnalysis.Listener() {
                        @Override
                        public void onProgress(int done, int total) {
                            ReplayAnalysisState p = new ReplayAnalysisState();
                            p.running = true;
                            p.done = done;
                            p.total = total;
                            analysis.postValue(p);
                        }

                        @Override
                        public boolean isCancelled() {
                            return cleared;
                        }
                    });
            if (cleared) return;
            ReplayAnalysisState end = new ReplayAnalysisState();
            end.finished = true;
            end.done = notes.size();
            end.total = notes.size();
            end.notes = notes;
            analysis.postValue(end);
        });
    }

    @Override
    protected void onCleared() {
        cleared = true;
        executor.shutdownNow();
    }

    public LiveData<ReplayUiState> getState() {
        return state;
    }

    /** Gọi một lần khi mở màn hình (Activity tạo lại thì bỏ qua để giữ nước đang xem). */
    public void load(String uciMoves) {
        if (loaded) return;
        loaded = true;
        this.uciMoves = uciMoves;
        positions.addAll(buildPositions(uciMoves));
        state.setValue(positions.get(positions.size() - 1)); // mở ra ở thế cờ cuối ván
    }

    /** Tách ra để test được trên JVM: mỗi phần tử là thế cờ sau i nước (i = 0..n). */
    public static List<ReplayUiState> buildPositions(String uciMoves) {
        List<ReplayUiState> list = new ArrayList<>();
        ChessEngine engine = new ChessEngine();
        list.add(snapshot(engine, 0, null));
        if (uciMoves != null && !uciMoves.trim().isEmpty()) {
            for (String uci : uciMoves.trim().split("\\s+")) {
                if (uci.length() < 4) break;
                Move m = Puzzles.parseUci(uci);
                MoveResult r = engine.movePiece(m.from.r, m.from.c, m.to.r, m.to.c);
                if (!r.valid) break; // dữ liệu hỏng: dừng ở nước hợp lệ cuối cùng
                if (r.promotionPos != null) engine.promote(uci.length() > 4 ? uci.charAt(4) : 'q');
                list.add(snapshot(engine, list.size(), m));
            }
        }
        int total = list.size() - 1;
        for (ReplayUiState s : list) s.total = total;
        return list;
    }

    private static ReplayUiState snapshot(ChessEngine engine, int index, Move last) {
        ReplayUiState s = new ReplayUiState();
        s.index = index;
        s.board = ChessEngine.deepCopy(engine.getBoard());
        s.turn = engine.getTurn();
        s.lastMove = last;
        s.checkSquare = engine.isKingUnderAttack(engine.getTurn()) ? engine.kingSquare(engine.getTurn()) : null;
        s.moves = new ArrayList<>(engine.getMoveHistory());
        s.whiteLost = new ArrayList<>(engine.getWhiteLost());
        s.blackLost = new ArrayList<>(engine.getBlackLost());
        return s;
    }

    public void goTo(int index) {
        if (positions.isEmpty()) return;
        int i = Math.max(0, Math.min(index, positions.size() - 1));
        state.setValue(positions.get(i));
    }

    private int current() {
        ReplayUiState s = state.getValue();
        return s != null ? s.index : 0;
    }

    public void first() {
        goTo(0);
    }

    public void previous() {
        goTo(current() - 1);
    }

    public void next() {
        goTo(current() + 1);
    }

    public void last() {
        goTo(positions.size() - 1);
    }
}
