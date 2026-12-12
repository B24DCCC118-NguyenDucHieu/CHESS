package com.nnk.chessena.ui.screens.online;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.nnk.chessena.ChessenaApp;
import com.nnk.chessena.R;
import com.nnk.chessena.data.local.AppSettings;
import com.nnk.chessena.ui.components.ChessBoardView;
import com.nnk.chessena.ui.components.GameWidgets;
import com.nnk.chessena.ui.components.MoveListAdapter;
import com.nnk.chessena.ui.components.PlayerBarView;
import com.nnk.chessena.ui.components.SoundPlayer;
import com.nnk.chessena.ui.navigation.BaseActivity;
import com.nnk.chessena.ui.navigation.Navigator;
import com.nnk.chessena.ui.theme.AppColors;
import com.nnk.chessena.ui.theme.BoardColors;

import java.util.Collections;

/** Chơi trực tuyến qua Socket.IO: chờ ghép trận, chơi, hiện kết quả. */
public class OnlineGameActivity extends BaseActivity {

    private OnlineGameViewModel vm;
    private AppSettings settings = new AppSettings();
    private OnlineUiState state;

    private View panelWaiting;
    private View panelError;
    private View panelGame;
    private TextView tvWaiting;
    private TextView tvErrorMessage;
    private Button btnErrorAction;
    private RecyclerView movesView;
    private final MoveListAdapter moveAdapter = new MoveListAdapter();
    private PlayerBarView barOpponent;
    private PlayerBarView barMe;
    private ChessBoardView board;
    private TextView tvStatus;
    private View btnNewGame;
    private SoundPlayer soundPlayer;

    private AlertDialog promotionDialog;
    private AlertDialog resultDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_online_game);
        vm = new ViewModelProvider(this).get(OnlineGameViewModel.class);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> exit());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                exit();
            }
        });

        panelWaiting = findViewById(R.id.panel_waiting);
        panelError = findViewById(R.id.panel_error);
        panelGame = findViewById(R.id.panel_game);
        tvWaiting = findViewById(R.id.tv_waiting);
        tvErrorMessage = findViewById(R.id.tv_error_message);
        btnErrorAction = findViewById(R.id.btn_error_action);
        movesView = findViewById(R.id.rv_moves);
        movesView.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        movesView.setAdapter(moveAdapter);
        barOpponent = findViewById(R.id.bar_opponent);
        barMe = findViewById(R.id.bar_me);
        board = findViewById(R.id.board);
        board.setOnSquareClickListener(vm::onSquareClick);
        tvStatus = findViewById(R.id.tv_status);
        btnNewGame = findViewById(R.id.btn_new_game);
        btnNewGame.setOnClickListener(v -> vm.playAgain());
        findViewById(R.id.btn_cancel).setOnClickListener(v -> {
            vm.leave();
            finish();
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

    private void exit() {
        if (state != null && state.status == OnlineStatus.PLAYING) {
            GameWidgets.showConfirmDialog(this, "Rời trận?",
                    "Nếu rời trận, đối thủ sẽ được thông báo và ván đấu kết thúc.", "Rời trận", () -> {
                        vm.leave();
                        finish();
                    });
        } else {
            vm.leave();
            finish();
        }
    }

    private void render() {
        OnlineUiState s = state;
        if (s == null) return;

        boolean waiting = s.status == OnlineStatus.CONNECTING || s.status == OnlineStatus.WAITING;
        boolean error = s.status == OnlineStatus.ERROR;
        panelWaiting.setVisibility(waiting ? View.VISIBLE : View.GONE);
        panelError.setVisibility(error ? View.VISIBLE : View.GONE);
        panelGame.setVisibility(!waiting && !error ? View.VISIBLE : View.GONE);

        if (waiting) {
            tvWaiting.setText(s.status == OnlineStatus.CONNECTING ? "Đang kết nối máy chủ..." : "Đang tìm đối thủ...");
        } else if (error) {
            String message = s.message != null ? s.message : "Có lỗi xảy ra";
            boolean needLogin = s.message != null && s.message.contains("đăng nhập");
            tvErrorMessage.setText(message);
            if (needLogin) {
                btnErrorAction.setText("Đăng nhập");
                btnErrorAction.setOnClickListener(v -> {
                    Navigator.openLogin(this);
                    finish();
                });
            } else {
                btnErrorAction.setText("Thử lại");
                btnErrorAction.setOnClickListener(v -> vm.start());
            }
        } else {
            renderGame(s);
        }

        renderPromotion(s);
        renderResult(s);
    }

    private void renderGame(OnlineUiState s) {
        char my = s.myColor != null ? s.myColor : 'w';
        char opp = my == 'w' ? 'b' : 'w';
        boolean playing = s.status == OnlineStatus.PLAYING;
        int whiteAdv = GameWidgets.materialValue(s.blackLost) - GameWidgets.materialValue(s.whiteLost);

        if (moveAdapter.submit(s.moves) && !s.moves.isEmpty()) {
            movesView.smoothScrollToPosition(s.moves.size() - 1);
        }
        barOpponent.bind(s.opponentName, opp == 'w' ? "(Trắng)" : "(Đen)",
                opp == 'w' ? s.blackLost : s.whiteLost, null,
                s.turn == opp && playing, false, opp == 'w' ? whiteAdv : -whiteAdv);
        barMe.bind(s.myName, my == 'w' ? "(Trắng)" : "(Đen)",
                my == 'w' ? s.blackLost : s.whiteLost, null,
                s.turn == my && playing, false, my == 'w' ? whiteAdv : -whiteAdv);

        board.setColors(BoardColors.forTheme(settings.boardTheme));
        board.setBoard(s.board);
        board.setFlipped(my == 'b');
        board.setSelected(s.selected);
        board.setHints(settings.highlightMoves ? s.hints : Collections.emptyList());
        board.setLastMove(s.lastMove);
        board.setShowCoordinates(settings.showCoordinates);
        board.setInputEnabled(playing);

        String text;
        if (s.message != null) text = s.message;
        else if (s.status == OnlineStatus.ENDED) text = "Ván đấu đã kết thúc";
        else if (s.turn == my) text = "Đến lượt bạn";
        else text = "Chờ đối thủ đi...";
        tvStatus.setText(text);
        tvStatus.setTextColor(s.turn == my ? AppColors.PRIMARY : AppColors.TEXT_SECONDARY);

        btnNewGame.setVisibility(s.status == OnlineStatus.ENDED ? View.VISIBLE : View.GONE);
    }

    private void renderPromotion(OnlineUiState s) {
        if (s.promotion != null && promotionDialog == null) {
            char color = s.myColor != null ? s.myColor : 'w';
            promotionDialog = GameWidgets.showPromotionDialog(this, color, piece -> {
                promotionDialog = null;
                vm.onPromote(piece);
            });
        } else if (s.promotion == null && promotionDialog != null) {
            promotionDialog.dismiss();
            promotionDialog = null;
        }
    }

    private void renderResult(OnlineUiState s) {
        if (s.status != OnlineStatus.ENDED) {
            vm.resultDismissed = false;
            if (resultDialog != null) {
                resultDialog.dismiss();
                resultDialog = null;
            }
            return;
        }
        if (s.resultTitle == null || vm.resultDismissed) return;
        String message = s.resultMessage != null ? s.resultMessage : "";
        if (resultDialog != null) {
            // kết quả lưu Elo về sau – cập nhật nội dung hộp thoại đang mở
            resultDialog.setMessage(message);
            return;
        }
        resultDialog = GameWidgets.showGameOverDialog(this, s.resultTitle, message, "Ván mới",
                () -> {
                    resultDialog = null;
                    vm.playAgain();
                },
                () -> {
                    resultDialog = null;
                    vm.resultDismissed = true;
                });
    }

    @Override
    protected void onDestroy() {
        if (promotionDialog != null) promotionDialog.dismiss();
        if (resultDialog != null) resultDialog.dismiss();
        soundPlayer.release();
        super.onDestroy();
    }
}
