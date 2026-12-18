package com.nnk.chessena.ui.screens.puzzle;

import com.nnk.chessena.ui.components.Labels;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.appbar.MaterialToolbar;
import com.nnk.chessena.ChessenaApp;
import com.nnk.chessena.R;
import com.nnk.chessena.data.local.AppSettings;
import com.nnk.chessena.ui.components.ChessBoardView;
import com.nnk.chessena.ui.components.SoundPlayer;
import com.nnk.chessena.ui.navigation.BaseActivity;
import com.nnk.chessena.ui.theme.AppColors;
import com.nnk.chessena.ui.theme.BoardColors;

/** Màn hình giải một câu đố */
public class PuzzleActivity extends BaseActivity {

    public static final String EXTRA_INDEX = "index";

    private PuzzleViewModel vm;
    private AppSettings settings = new AppSettings();
    private PuzzleUiState state;

    private MaterialToolbar toolbar;
    private TextView tvTitle;
    private TextView tvDescription;
    private ChessBoardView board;
    private TextView tvStatus;
    private View btnRetry;
    private View solvedRow;
    private View btnNext;
    private View btnRedo;
    private SoundPlayer soundPlayer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_puzzle);

        vm = new ViewModelProvider(this).get(PuzzleViewModel.class);
        if (!vm.isOpened()) vm.open(getIntent().getIntExtra(EXTRA_INDEX, 0));

        toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        tvTitle = findViewById(R.id.tv_title);
        tvDescription = findViewById(R.id.tv_description);
        board = findViewById(R.id.board);
        board.setOnSquareClickListener(vm::onSquareClick);
        tvStatus = findViewById(R.id.tv_status);
        btnRetry = findViewById(R.id.btn_retry);
        solvedRow = findViewById(R.id.solved_row);
        btnNext = findViewById(R.id.btn_next);
        btnRedo = findViewById(R.id.btn_redo);
        btnRetry.setOnClickListener(v -> vm.retry());
        btnRedo.setOnClickListener(v -> vm.retry());
        btnNext.setOnClickListener(v -> vm.next());

        soundPlayer = new SoundPlayer(this);
        ChessenaApp.from(this).getSettings().getSettings().observe(this, s -> {
            settings = s;
            render();
        });
        vm.getState().observe(this, s -> {
            state = s;
            render();
        });
        vm.getSound().observe(this, event -> {
            Boolean capture = event.getContentIfNotHandled();
            if (capture != null && settings.sound) soundPlayer.play(capture);
        });
    }

    private void render() {
        PuzzleUiState s = state;
        if (s == null) return;
        Puzzle p = s.puzzle();

        toolbar.setTitle(getString(R.string.puzzle_toolbar, s.index + 1, p.rating));
        tvTitle.setText(p.title);
        tvDescription.setText(p.description);

        board.setColors(BoardColors.forTheme(settings.boardTheme));
        board.setBoard(s.board);
        board.setFlipped(p.sideToMove == 'b');
        board.setSelected(s.selected);
        board.setHints(s.hints);
        board.setLastMove(s.lastMove);
        board.setShowCoordinates(settings.showCoordinates);

        String side = Labels.color(this, p.sideToMove);
        btnRetry.setVisibility(s.status == PuzzleStatus.WRONG ? View.VISIBLE : View.GONE);
        solvedRow.setVisibility(s.status == PuzzleStatus.SOLVED ? View.VISIBLE : View.GONE);
        btnNext.setVisibility(s.status == PuzzleStatus.SOLVED ? View.VISIBLE : View.GONE);
        btnRedo.setVisibility(s.status == PuzzleStatus.SOLVED ? View.VISIBLE : View.GONE);
        switch (s.status) {
            case SOLVING:
                tvStatus.setVisibility(View.VISIBLE);
                tvStatus.setText(s.busy ? getString(R.string.puzzle_opponent_moving) : getString(R.string.puzzle_your_turn, side));
                tvStatus.setTextColor(AppColors.TEXT_SECONDARY);
                tvStatus.setTextSize(14);
                tvStatus.setTypeface(null, Typeface.BOLD);
                break;
            case WRONG:
                tvStatus.setVisibility(View.VISIBLE);
                tvStatus.setText(R.string.puzzle_wrong);
                tvStatus.setTextColor(AppColors.DANGER);
                tvStatus.setTextSize(18);
                tvStatus.setTypeface(null, Typeface.BOLD);
                break;
            case SOLVED:
                tvStatus.setVisibility(View.GONE);
                break;
        }
    }

    @Override
    protected void onDestroy() {
        soundPlayer.release();
        super.onDestroy();
    }
}
