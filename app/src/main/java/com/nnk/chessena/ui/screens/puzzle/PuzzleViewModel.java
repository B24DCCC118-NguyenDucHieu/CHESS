package com.nnk.chessena.ui.screens.puzzle;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;

import com.nnk.chessena.data.local.PuzzleProgressStore;
import com.nnk.chessena.engine.ChessEngine;
import com.nnk.chessena.engine.GameOver;
import com.nnk.chessena.engine.Move;
import com.nnk.chessena.engine.MoveResult;
import com.nnk.chessena.engine.Square;
import com.nnk.chessena.ui.components.Event;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class PuzzleViewModel extends AndroidViewModel {

    private final PuzzleProgressStore progress;

    private final ChessEngine engine = new ChessEngine();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int step = 0;
    private boolean opened = false;

    private final MutableLiveData<PuzzleUiState> state = new MutableLiveData<>(new PuzzleUiState());
    private final MutableLiveData<Event<Boolean>> sound = new MutableLiveData<>();

    public PuzzleViewModel(@NonNull Application app) {
        super(app);
        progress = new PuzzleProgressStore(app);
        PuzzleUiState s = new PuzzleUiState();
        s.solvedIds = progress.solvedIds();
        state.setValue(s);
    }

    public LiveData<PuzzleUiState> getState() {
        return state;
    }

    public LiveData<Event<Boolean>> getSound() {
        return sound;
    }

    public boolean isOpened() {
        return opened;
    }

    private PuzzleUiState current() {
        PuzzleUiState s = state.getValue();
        return s != null ? s : new PuzzleUiState();
    }

    public void open(int index) {
        opened = true;
        Puzzle p = Puzzles.PUZZLES.get(index);
        engine.loadPosition(Puzzles.parseFen(p.fen), p.sideToMove);
        step = 0;
        PuzzleUiState s = current().copy();
        s.index = index;
        s.board = snapshot();
        s.selected = null;
        s.hints = Collections.emptyList();
        s.lastMove = null;
        s.status = PuzzleStatus.SOLVING;
        s.busy = false;
        state.setValue(s);
    }

    public void retry() {
        open(current().index);
    }

    public void next() {
        open((current().index + 1) % Puzzles.PUZZLES.size());
    }

    public void onSquareClick(Square sq) {
        PuzzleUiState s = current();
        if (s.status != PuzzleStatus.SOLVING || s.busy) return;
        String piece = engine.getBoard()[sq.r][sq.c];
        Square sel = s.selected;
        PuzzleUiState next = s.copy();
        if (sel != null && s.hints.contains(sq)) {
            tryMove(sel, sq);
            return;
        } else if (piece.length() == 2 && piece.charAt(0) == engine.getTurn()) {
            next.selected = sq;
            next.hints = engine.legalMovesFrom(sq.r, sq.c);
        } else {
            next.selected = null;
            next.hints = Collections.emptyList();
        }
        state.setValue(next);
    }

    private void tryMove(Square from, Square to) {
        Puzzle p = current().puzzle();
        Move expected = Puzzles.parseUci(p.solution.get(step));
        boolean lastStep = step == p.solution.size() - 1;
        boolean ok = expected.equals(new Move(from, to))
                // nước cuối: nước chiếu hết khác với đáp án cũng được tính là đúng
                || (lastStep && isCheckmate(p, step, new Move(from, to)));
        if (!ok) {
            PuzzleUiState s = current().copy();
            s.selected = null;
            s.hints = Collections.emptyList();
            s.status = PuzzleStatus.WRONG;
            state.setValue(s);
            return;
        }
        play(from, to);
        step++;
        if (step >= p.solution.size()) {
            PuzzleUiState s = current().copy();
            s.status = PuzzleStatus.SOLVED;
            Set<Integer> solved = new HashSet<>(s.solvedIds);
            solved.add(p.id);
            s.solvedIds = solved;
            progress.markSolved(p.id);
            long today = Puzzles.today();
            if (current().index == Puzzles.dailyIndex(today)) progress.markDailySolved(today);
            state.setValue(s);
            return;
        }
        // Nước đáp trả tự động của đối phương
        PuzzleUiState busy = current().copy();
        busy.busy = true;
        state.setValue(busy);
        handler.postDelayed(() -> {
            Move reply = Puzzles.parseUci(p.solution.get(step));
            play(reply.from, reply.to);
            step++;
            PuzzleUiState s = current().copy();
            s.busy = false;
            state.setValue(s);
        }, 500);
    }

    /** Đi lại các nước đáp án [0, step) rồi đi thử [move]: có chiếu hết bên kia không */
    private static boolean isCheckmate(Puzzle p, int step, Move move) {
        ChessEngine test = new ChessEngine();
        test.loadPosition(Puzzles.parseFen(p.fen), p.sideToMove);
        for (int i = 0; i < step; i++) {
            Move m = Puzzles.parseUci(p.solution.get(i));
            if (test.movePiece(m.from.r, m.from.c, m.to.r, m.to.c).promotionPos != null) test.promote('q');
        }
        MoveResult r = test.movePiece(move.from.r, move.from.c, move.to.r, move.to.c);
        if (!r.valid) return false;
        if (r.promotionPos != null) test.promote('q');
        GameOver over = test.getGameOver();
        return over != null && !over.isDraw() && over.winner == p.sideToMove;
    }

    private void play(Square from, Square to) {
        MoveResult res = engine.movePiece(from.r, from.c, to.r, to.c);
        if (res.promotionPos != null) engine.promote('q');
        sound.setValue(new Event<>(res.captured != null && !res.captured.equals(ChessEngine.EMPTY)));
        PuzzleUiState s = current().copy();
        s.board = snapshot();
        s.selected = null;
        s.hints = Collections.emptyList();
        s.lastMove = new Move(from, to);
        state.setValue(s);
    }

    private String[][] snapshot() {
        return ChessEngine.deepCopy(engine.getBoard());
    }

    @Override
    protected void onCleared() {
        handler.removeCallbacksAndMessages(null);
    }
}
