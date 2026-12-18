package com.nnk.chessena.ui.screens.replay;

import com.nnk.chessena.ui.components.Labels;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.nnk.chessena.ChessenaApp;
import com.nnk.chessena.R;
import com.nnk.chessena.data.local.AppSettings;
import com.nnk.chessena.engine.GameAnalysis;
import com.nnk.chessena.engine.MoveRecord;
import com.nnk.chessena.ui.components.ChessBoardView;
import com.nnk.chessena.ui.components.GameWidgets;
import com.nnk.chessena.ui.components.MoveListAdapter;
import com.nnk.chessena.ui.components.PlayerBarView;
import com.nnk.chessena.ui.navigation.BaseActivity;
import com.nnk.chessena.ui.theme.AppColors;
import com.nnk.chessena.ui.theme.BoardColors;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Xem lại một ván online trong Lịch sử đấu, đi tới / lùi từng nước. */
public class ReplayActivity extends BaseActivity {
    public static final String EXTRA_MOVES = "moves";
    public static final String EXTRA_WHITE = "white";
    public static final String EXTRA_BLACK = "black";
    public static final String EXTRA_RESULT = "result";
    public static final String EXTRA_REASON = "reason";
    /** 'b' nếu người xem cầm Đen (lật bàn cho đúng phía mình) */
    public static final String EXTRA_MY_COLOR = "my_color";
    /** Dòng kết quả có sẵn (ván offline), dùng thay cho EXTRA_RESULT + EXTRA_REASON */
    public static final String EXTRA_RESULT_TEXT = "result_text";
    /** true = bắt đầu phân tích ngay khi mở */
    public static final String EXTRA_AUTO_ANALYSE = "auto_analyse";

    private ReplayViewModel vm;
    private AppSettings settings = new AppSettings();
    private ReplayUiState state;

    private final MoveListAdapter moveAdapter = new MoveListAdapter();
    private RecyclerView movesView;
    private PlayerBarView barTop;
    private PlayerBarView barBottom;
    private ChessBoardView board;
    private TextView tvPosition;
    private TextView tvAnalysis;
    private ReplayAnalysisState analysis;
    private String white;
    private String black;
    private boolean flipped;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_replay);

        white = getIntent().getStringExtra(EXTRA_WHITE);
        black = getIntent().getStringExtra(EXTRA_BLACK);
        flipped = getIntent().getCharExtra(EXTRA_MY_COLOR, 'w') == 'b';

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.replay_title);
        toolbar.setNavigationOnClickListener(v -> finish());

        String fixedResult = getIntent().getStringExtra(EXTRA_RESULT_TEXT);
        ((TextView) findViewById(R.id.tv_result)).setText(fixedResult != null ? fixedResult : resultText(
                getIntent().getStringExtra(EXTRA_RESULT), getIntent().getStringExtra(EXTRA_REASON)));

        movesView = findViewById(R.id.rv_moves);
        movesView.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        movesView.setAdapter(moveAdapter);
        barTop = findViewById(R.id.bar_top);
        barBottom = findViewById(R.id.bar_bottom);
        board = findViewById(R.id.board);
        board.setInputEnabled(false);
        tvPosition = findViewById(R.id.tv_position);

        vm = new ViewModelProvider(this).get(ReplayViewModel.class);
        vm.load(getIntent().getStringExtra(EXTRA_MOVES));

        setupAction(R.id.action_first, R.drawable.ic_first_page, getString(R.string.replay_first), vm::first);
        setupAction(R.id.action_prev, R.drawable.ic_chevron_left, getString(R.string.replay_prev), vm::previous);
        setupAction(R.id.action_next, R.drawable.ic_chevron_right, getString(R.string.replay_next), vm::next);
        setupAction(R.id.action_last, R.drawable.ic_last_page, getString(R.string.replay_last), vm::last);
        setupAction(R.id.action_analyse, R.drawable.ic_lightbulb, getString(R.string.action_analyse), vm::analyse);
        tvAnalysis = findViewById(R.id.tv_analysis);
        if (getIntent().getBooleanExtra(EXTRA_AUTO_ANALYSE, false)) vm.analyse();
        vm.getAnalysis().observe(this, a -> {
            analysis = a;
            render();
        });

        ChessenaApp.from(this).getSettings().getSettings().observe(this, s -> {
            settings = s;
            render();
        });
        vm.getState().observe(this, s -> {
            state = s;
            render();
        });
    }

    private void setupAction(int id, int icon, String label, Runnable onClick) {
        View item = findViewById(id);
        ((ImageView) item.findViewById(R.id.iv_icon)).setImageResource(icon);
        ((TextView) item.findViewById(R.id.tv_label)).setText(label);
        item.setContentDescription(label);
        item.setOnClickListener(v -> onClick.run());
    }

    private void render() {
        ReplayUiState s = state;
        if (s == null) return;
        if (moveAdapter.submit(annotated(s.moves)) && !s.moves.isEmpty()) {
            movesView.scrollToPosition(s.moves.size() - 1);
        }
        int whiteAdv = GameWidgets.materialValue(s.blackLost) - GameWidgets.materialValue(s.whiteLost);
        char bottom = flipped ? 'b' : 'w';
        bindBar(barTop, bottom == 'w' ? 'b' : 'w', s, whiteAdv);
        bindBar(barBottom, bottom, s, whiteAdv);

        board.setColors(BoardColors.forTheme(settings.boardTheme));
        board.setBoard(s.board);
        board.setFlipped(flipped);
        board.setHints(Collections.emptyList());
        board.setLastMove(s.lastMove);
        board.setCheckSquare(s.checkSquare);
        board.setShowCoordinates(settings.showCoordinates);

        tvPosition.setText(s.index == 0
                ? getString(R.string.replay_start_position, s.total)
                : getString(R.string.replay_position, s.index, s.total));
        setEnabled(R.id.action_first, s.index > 0);
        setEnabled(R.id.action_prev, s.index > 0);
        setEnabled(R.id.action_next, s.index < s.total);
        setEnabled(R.id.action_last, s.index < s.total);
        setEnabled(R.id.action_analyse, analysis == null && s.total > 0);
        renderAnalysis(s);
    }

    /** Thêm ký hiệu ?? / ? / ?! vào danh sách nước sau khi đã phân tích. */
    private List<MoveRecord> annotated(List<MoveRecord> moves) {
        if (analysis == null || !analysis.finished) return moves;
        List<MoveRecord> out = new ArrayList<>(moves.size());
        for (int i = 0; i < moves.size(); i++) {
            MoveRecord m = moves.get(i);
            String symbol = i < analysis.notes.size() ? analysis.notes.get(i).quality.symbol : "";
            out.add(symbol.isEmpty() ? m : new MoveRecord(m.notation + symbol, m.color));
        }
        return out;
    }

    private void renderAnalysis(ReplayUiState s) {
        ReplayAnalysisState a = analysis;
        if (a == null) {
            tvAnalysis.setVisibility(s.total > 0 ? View.VISIBLE : View.GONE);
            tvAnalysis.setTextColor(AppColors.TEXT_SECONDARY);
            tvAnalysis.setText(R.string.analysis_hint);
            return;
        }
        tvAnalysis.setVisibility(View.VISIBLE);
        if (a.running) {
            tvAnalysis.setTextColor(AppColors.TEXT_SECONDARY);
            tvAnalysis.setText(getString(R.string.analysis_running, a.done, a.total));
            return;
        }
        if (s.index == 0 || s.index > a.notes.size()) {
            List<GameAnalysis.MoveNote> n = a.notes;
            tvAnalysis.setTextColor(AppColors.TEXT_PRIMARY);
            tvAnalysis.setText(getString(R.string.analysis_summary,
                    GameAnalysis.count(n, 'w', GameAnalysis.Quality.BLUNDER),
                    GameAnalysis.count(n, 'w', GameAnalysis.Quality.MISTAKE),
                    GameAnalysis.count(n, 'w', GameAnalysis.Quality.INACCURACY),
                    GameAnalysis.count(n, 'b', GameAnalysis.Quality.BLUNDER),
                    GameAnalysis.count(n, 'b', GameAnalysis.Quality.MISTAKE),
                    GameAnalysis.count(n, 'b', GameAnalysis.Quality.INACCURACY)));
            return;
        }
        GameAnalysis.MoveNote note = a.notes.get(s.index - 1);
        String text = getString(R.string.analysis_note, note.played, note.quality.symbol, Labels.quality(this, note.quality));
        if (note.bestNotation != null && note.quality != GameAnalysis.Quality.GOOD) {
            text += "\n" + getString(R.string.analysis_better, note.bestNotation);
        }
        tvAnalysis.setText(text);
        tvAnalysis.setTextColor(colorFor(note.quality));
    }

    private static int colorFor(GameAnalysis.Quality q) {
        switch (q) {
            case BLUNDER:
                return AppColors.DANGER;
            case MISTAKE:
                return 0xFFE8913A; // cam
            case INACCURACY:
                return AppColors.GOLD;
            case BEST:
                return AppColors.PRIMARY;
            default:
                return AppColors.TEXT_PRIMARY;
        }
    }

    private void setEnabled(int id, boolean enabled) {
        View v = findViewById(id);
        v.setEnabled(enabled);
        v.setAlpha(enabled ? 1f : 0.4f);
    }

    private void bindBar(PlayerBarView bar, char color, ReplayUiState s, int whiteAdv) {
        bar.bind(
                color == 'w' ? white : black,
                getString(color == 'w' ? R.string.color_white : R.string.color_black),
                color == 'w' ? s.blackLost : s.whiteLost,
                null,
                false,
                false,
                color == 'w' ? whiteAdv : -whiteAdv);
    }

    /** "Trắng thắng • Chiếu hết" */
    private String resultText(String result, String reason) {
        String r = result != null ? result.toUpperCase(Locale.ROOT) : "";
        String who;
        switch (r) {
            case "WHITE_WIN":
                who = getString(R.string.replay_white_won);
                break;
            case "BLACK_WIN":
                who = getString(R.string.replay_black_won);
                break;
            default:
                who = getString(R.string.replay_draw);
        }
        String why = reasonText(reason);
        return why != null ? who + " • " + why : who;
    }

    private String reasonText(String reason) {
        if (reason == null) return null;
        switch (reason) {
            case "checkmate":
                return getString(R.string.reason_checkmate);
            case "resign":
                return getString(R.string.reason_resign);
            case "timeout":
                return getString(R.string.reason_timeout);
            case "abandon":
                return getString(R.string.reason_abandon);
            case "draw":
                return getString(R.string.reason_agreed);
            case "stalemate":
                return getString(R.string.reason_stalemate);
            case "insufficient":
                return getString(R.string.reason_insufficient);
            case "fifty":
                return getString(R.string.reason_fifty);
            case "repetition":
                return getString(R.string.reason_repetition);
            default:
                return null;
        }
    }
}
