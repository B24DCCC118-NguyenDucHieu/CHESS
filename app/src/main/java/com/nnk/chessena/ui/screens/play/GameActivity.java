package com.nnk.chessena.ui.screens.play;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.nnk.chessena.ChessenaApp;
import com.nnk.chessena.R;
import com.nnk.chessena.data.local.AppSettings;
import com.nnk.chessena.data.local.SavedGameStore;
import com.nnk.chessena.engine.GameOver;
import com.nnk.chessena.ui.components.ChessBoardView;
import com.nnk.chessena.ui.components.GameWidgets;
import com.nnk.chessena.ui.components.MoveListAdapter;
import com.nnk.chessena.ui.components.PlayerBarView;
import com.nnk.chessena.ui.components.SoundPlayer;
import com.nnk.chessena.ui.navigation.BaseActivity;
import com.nnk.chessena.ui.theme.BoardColors;

import java.util.Collections;

/** Bàn cờ offline: chơi với máy hoặc hai người chơi chung một máy. */
public class GameActivity extends BaseActivity {

    private static final String STATE_GAME_ID = "game_id";

    private GameViewModel vm;
    private GameConfig config;
    private AppSettings settings = new AppSettings();
    private GameUiState state;

    private RecyclerView movesView;
    private final MoveListAdapter moveAdapter = new MoveListAdapter();
    private PlayerBarView barTop;
    private PlayerBarView barBottom;
    private ChessBoardView board;
    private View statusThinking;
    private TextView tvCheck;
    private SoundPlayer soundPlayer;

    private AlertDialog promotionDialog;
    private AlertDialog gameOverDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game);

        SavedGameStore store = new SavedGameStore(this);
        SavedGameStore.SavedGame saved = null;
        config = null;
        if (getIntent().getBooleanExtra(GameConfig.EXTRA_RESUME, false)) {
            saved = store.load();
        } else if (savedInstanceState != null && savedInstanceState.containsKey(STATE_GAME_ID)) {
            // Android đã tắt app khi chạy nền rồi tạo lại màn này: mở lại đúng ván đang chơi
            // (chỉ khi ván đó đã được lưu, tức là đã có ít nhất một nước đi)
            SavedGameStore.SavedGame s = store.load();
            if (s != null && s.gameId == savedInstanceState.getLong(STATE_GAME_ID)) saved = s;
        }
        if (saved != null) config = GameConfig.fromSaved(saved);
        if (config == null) saved = null; // dữ liệu hỏng → bắt đầu ván mới
        if (config == null) config = GameConfig.fromIntent(getIntent());
        vm = new ViewModelProvider(this, GameViewModel.factory(config, store, saved)).get(GameViewModel.class);
        boolean isAi = config.mode == GameMode.AI;

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(isAi ? "Chơi với máy" : "Hai người chơi");
        toolbar.setNavigationOnClickListener(v -> finish());

        movesView = findViewById(R.id.rv_moves);
        movesView.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        movesView.setAdapter(moveAdapter);

        barTop = findViewById(R.id.bar_top);
        barBottom = findViewById(R.id.bar_bottom);
        board = findViewById(R.id.board);
        board.setOnSquareClickListener(vm::onSquareClick);
        statusThinking = findViewById(R.id.status_thinking);
        tvCheck = findViewById(R.id.tv_check);

        setupAction(R.id.action_new, R.drawable.ic_add, "Ván mới", () -> vm.newGame());
        setupAction(R.id.action_undo, R.drawable.ic_undo, "Hoàn tác", () -> vm.undo());
        setupAction(R.id.action_hint, R.drawable.ic_lightbulb, "Gợi ý", () -> vm.showHint());
        setupAction(R.id.action_flip, R.drawable.ic_swap_vert, "Lật bàn", () -> vm.flipBoard());
        setupAction(R.id.action_resign, R.drawable.ic_flag, "Đầu hàng", () -> {
            if (state != null && state.gameOver == null) {
                GameWidgets.showConfirmDialog(this, "Đầu hàng?", "Bạn chắc chắn muốn xin thua ván này?",
                        "Đầu hàng", () -> vm.resign());
            }
        });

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

    private void setupAction(int id, int icon, String label, Runnable onClick) {
        View item = findViewById(id);
        ((ImageView) item.findViewById(R.id.iv_icon)).setImageResource(icon);
        ((TextView) item.findViewById(R.id.tv_label)).setText(label);
        item.setContentDescription(label);
        item.setOnClickListener(v -> onClick.run());
    }

    private void render() {
        GameUiState s = state;
        if (s == null) return;
        boolean isAi = config.mode == GameMode.AI;

        View undo = findViewById(R.id.action_undo);
        undo.setEnabled(s.canUndo);
        undo.setAlpha(s.canUndo ? 1f : 0.4f);

        if (moveAdapter.submit(s.moves) && !s.moves.isEmpty()) {
            movesView.smoothScrollToPosition(s.moves.size() - 1);
        }

        char bottomColor = s.flipped ? 'b' : 'w';
        char topColor = bottomColor == 'w' ? 'b' : 'w';
        int whiteAdv = GameWidgets.materialValue(s.blackLost) - GameWidgets.materialValue(s.whiteLost);
        bindBar(barTop, topColor, s, isAi, whiteAdv);
        bindBar(barBottom, bottomColor, s, isAi, whiteAdv);

        board.setColors(BoardColors.forTheme(settings.boardTheme));
        board.setBoard(s.board);
        board.setFlipped(s.flipped);
        board.setSelected(s.selected);
        board.setHints(settings.highlightMoves ? s.hints : Collections.emptyList());
        board.setLastMove(s.lastMove);
        board.setCheckSquare(s.checkSquare);
        board.setShowCoordinates(settings.showCoordinates);
        board.setInputEnabled(s.gameOver == null);

        statusThinking.setVisibility(s.aiThinking ? View.VISIBLE : View.GONE);
        tvCheck.setVisibility(!s.aiThinking && s.checkSquare != null ? View.VISIBLE : View.GONE);

        renderPromotion(s);
        renderGameOver(s, isAi);
    }

    private void bindBar(PlayerBarView bar, char color, GameUiState s, boolean isAi, int whiteAdv) {
        boolean bot = isAi && color != s.playerColor;
        String name;
        if (bot) name = "Máy";
        else if (isAi) name = "Bạn";
        else name = color == 'w' ? "Trắng" : "Đen";
        Integer clock = null;
        if (s.timed) {
            long millis = color == 'w' ? s.whiteMillis : s.blackMillis;
            clock = (int) ((millis + 999) / 1000);
        }
        bar.bind(
                name,
                bot ? "(" + config.difficulty.label + ")" : null,
                color == 'w' ? s.blackLost : s.whiteLost,
                clock,
                s.turn == color && s.gameOver == null,
                bot,
                color == 'w' ? whiteAdv : -whiteAdv
        );
    }

    private void renderPromotion(GameUiState s) {
        if (s.promotion != null && promotionDialog == null) {
            promotionDialog = GameWidgets.showPromotionDialog(this, s.promotionColor, piece -> {
                promotionDialog = null;
                vm.onPromote(piece);
            });
        } else if (s.promotion == null && promotionDialog != null) {
            promotionDialog.dismiss();
            promotionDialog = null;
        }
    }

    private void renderGameOver(GameUiState s, boolean isAi) {
        GameOver over = s.gameOver;
        if (over == null) {
            vm.gameOverDismissed = false;
            if (gameOverDialog != null) {
                gameOverDialog.dismiss();
                gameOverDialog = null;
            }
            return;
        }
        if (vm.gameOverDismissed || gameOverDialog != null) return;
        String title;
        if (over.isDraw()) title = "Hoà";
        else if (!isAi) title = over.winner == 'w' ? "Trắng thắng" : "Đen thắng";
        else if (over.winner == s.playerColor) title = "Bạn thắng!";
        else title = "Bạn thua";
        gameOverDialog = GameWidgets.showGameOverDialog(this, title,
                over.message + " • " + s.moves.size() + " nước", "Chơi lại",
                () -> {
                    gameOverDialog = null;
                    vm.newGame();
                },
                () -> {
                    gameOverDialog = null;
                    vm.gameOverDismissed = true;
                });
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(STATE_GAME_ID, vm.getGameId());
    }

    @Override
    protected void onPause() {
        super.onPause();
        vm.pauseClock();
        vm.persist(); // lưu cả thời gian còn lại trên đồng hồ
    }

    @Override
    protected void onResume() {
        super.onResume();
        vm.resumeClock();
    }

    @Override
    protected void onDestroy() {
        if (promotionDialog != null) promotionDialog.dismiss();
        if (gameOverDialog != null) gameOverDialog.dismiss();
        soundPlayer.release();
        super.onDestroy();
    }
}
