package com.nnk.chessena.ui.screens.online;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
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

    /** Thời gian mỗi bên (phút) */
    public static final String EXTRA_MINUTES = "minutes";
    /** Tên bạn bè được thách đấu, không có = ghép ngẫu nhiên */
    public static final String EXTRA_FRIEND = "friend";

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
    private View actionsEnded;
    private Button btnRematch;
    private View actionsPlaying;
    private TextView tvDrawLabel;
    private SoundPlayer soundPlayer;

    private AlertDialog promotionDialog;
    private AlertDialog resultDialog;
    private AlertDialog drawDialog;
    private AlertDialog rematchDialog;

    /** Đếm ngược đồng hồ trên màn hình (thời gian thật do server quyết định) */
    private final Handler clockHandler = new Handler(Looper.getMainLooper());
    private final Runnable clockTick = new Runnable() {
        @Override
        public void run() {
            OnlineUiState s = state;
            if (s != null && s.status == OnlineStatus.PLAYING) {
                long now = SystemClock.elapsedRealtime();
                Integer w = s.secondsLeft('w', now);
                Integer b = s.secondsLeft('b', now);
                // chỉ vẽ lại khi số giây hiển thị thay đổi
                if (w != null && b != null && (w != shownWhite || b != shownBlack)) renderPlayerBars(s);
            }
            clockHandler.postDelayed(this, 250);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_online_game);
        vm = new ViewModelProvider(this).get(OnlineGameViewModel.class);
        vm.configure(getIntent().getIntExtra(EXTRA_MINUTES, 10), getIntent().getStringExtra(EXTRA_FRIEND));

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
        actionsEnded = findViewById(R.id.actions_ended);
        btnRematch = findViewById(R.id.btn_rematch);
        btnRematch.setOnClickListener(v -> vm.offerRematch());
        actionsPlaying = findViewById(R.id.actions_playing);
        tvDrawLabel = setupAction(R.id.action_draw, R.drawable.ic_draw, getString(R.string.action_offer_draw), () -> {
            if (state != null && state.status == OnlineStatus.PLAYING && !state.drawPending) {
                GameWidgets.showConfirmDialog(this, getString(R.string.online_draw_title), getString(R.string.online_draw_message), getString(R.string.action_offer_draw),
                        () -> vm.offerDraw());
            }
        });
        setupAction(R.id.action_resign, R.drawable.ic_flag, getString(R.string.action_resign), () -> {
            if (state != null && state.status == OnlineStatus.PLAYING) {
                GameWidgets.showConfirmDialog(this, getString(R.string.resign_title),
                        getString(R.string.online_resign_message), getString(R.string.action_resign), () -> vm.resign());
            }
        });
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

    private TextView setupAction(int id, int icon, String label, Runnable onClick) {
        View item = findViewById(id);
        ((ImageView) item.findViewById(R.id.iv_icon)).setImageResource(icon);
        TextView tvLabel = item.findViewById(R.id.tv_label);
        tvLabel.setText(label);
        item.setContentDescription(label);
        item.setOnClickListener(v -> onClick.run());
        return tvLabel;
    }

    @Override
    protected void onStart() {
        super.onStart();
        clockHandler.post(clockTick);
    }

    @Override
    protected void onStop() {
        clockHandler.removeCallbacks(clockTick);
        super.onStop();
    }

    private void exit() {
        if (state != null && state.status == OnlineStatus.PLAYING) {
            GameWidgets.showConfirmDialog(this, getString(R.string.online_leave_title),
                    getString(R.string.online_leave_message), getString(R.string.action_leave), () -> {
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
            if (s.status == OnlineStatus.CONNECTING) tvWaiting.setText(R.string.online_connecting);
            else if (vm.getFriend() != null) tvWaiting.setText(getString(R.string.online_waiting_friend,
                    vm.getFriend(), vm.getMinutes(), s.myName));
            else tvWaiting.setText(getString(R.string.online_searching, vm.getMinutes()));
        } else if (error) {
            String message = s.message != null ? s.message : getString(R.string.error_generic);
            boolean needLogin = s.needLogin;
            tvErrorMessage.setText(message);
            if (needLogin) {
                btnErrorAction.setText(R.string.action_login);
                btnErrorAction.setOnClickListener(v -> {
                    Navigator.openLogin(this);
                    finish();
                });
            } else {
                btnErrorAction.setText(R.string.action_retry);
                btnErrorAction.setOnClickListener(v -> vm.start());
            }
        } else {
            renderGame(s);
        }

        renderPromotion(s);
        renderDrawOffer(s);
        renderRematchOffer(s);
        renderResult(s);
    }

    private int shownWhite = -1;
    private int shownBlack = -1;

    private void renderPlayerBars(OnlineUiState s) {
        char my = s.myColor != null ? s.myColor : 'w';
        char opp = my == 'w' ? 'b' : 'w';
        boolean playing = s.status == OnlineStatus.PLAYING;
        int whiteAdv = GameWidgets.materialValue(s.blackLost) - GameWidgets.materialValue(s.whiteLost);
        long now = SystemClock.elapsedRealtime();
        Integer w = s.secondsLeft('w', now);
        Integer b = s.secondsLeft('b', now);
        shownWhite = w != null ? w : -1;
        shownBlack = b != null ? b : -1;
        barOpponent.bind(s.opponentName, opp == 'w' ? getString(R.string.color_white_paren) : getString(R.string.color_black_paren),
                opp == 'w' ? s.blackLost : s.whiteLost, s.secondsLeft(opp, now),
                s.turn == opp && playing, false, opp == 'w' ? whiteAdv : -whiteAdv);
        barMe.bind(s.myName, my == 'w' ? getString(R.string.color_white_paren) : getString(R.string.color_black_paren),
                my == 'w' ? s.blackLost : s.whiteLost, s.secondsLeft(my, now),
                s.turn == my && playing, false, my == 'w' ? whiteAdv : -whiteAdv);
    }

    private void renderGame(OnlineUiState s) {
        char my = s.myColor != null ? s.myColor : 'w';
        boolean playing = s.status == OnlineStatus.PLAYING;

        if (moveAdapter.submit(s.moves) && !s.moves.isEmpty()) {
            movesView.smoothScrollToPosition(s.moves.size() - 1);
        }
        renderPlayerBars(s);

        board.setColors(BoardColors.forTheme(settings.boardTheme));
        board.setBoard(s.board);
        board.setFlipped(my == 'b');
        board.setSelected(s.selected);
        board.setHints(settings.highlightMoves ? s.hints : Collections.emptyList());
        board.setLastMove(s.lastMove);
        board.setShowCoordinates(settings.showCoordinates);
        board.setInputEnabled(playing && !s.reconnecting);

        String text;
        if (s.message != null) text = s.message;
        else if (s.status == OnlineStatus.ENDED) text = getString(R.string.move_game_over);
        else if (s.turn == my) text = getString(R.string.online_your_turn);
        else text = getString(R.string.online_wait_opponent);
        tvStatus.setText(text);
        tvStatus.setTextColor(s.turn == my ? AppColors.PRIMARY : AppColors.TEXT_SECONDARY);

        boolean ended = s.status == OnlineStatus.ENDED;
        actionsEnded.setVisibility(ended ? View.VISIBLE : View.GONE);
        btnRematch.setEnabled(ended && !s.opponentGone && !s.rematchPending);
        btnRematch.setText(s.opponentGone ? getString(R.string.online_opponent_left_button) : s.rematchPending ? getString(R.string.online_invited) : getString(R.string.action_rematch));
        actionsPlaying.setVisibility(playing && !s.reconnecting ? View.VISIBLE : View.GONE);
        tvDrawLabel.setText(s.drawPending ? getString(R.string.online_draw_offered_label) : getString(R.string.action_offer_draw));
    }

    private void renderRematchOffer(OnlineUiState s) {
        if (s.rematchOffered && rematchDialog == null) {
            // đang mở hộp thoại kết quả thì đóng lại để hiện lời mời
            if (resultDialog != null) {
                resultDialog.dismiss();
                resultDialog = null;
                vm.resultDismissed = true;
            }
            rematchDialog = new MaterialAlertDialogBuilder(this)
                    .setTitle(getString(R.string.online_rematch_title, s.opponentName))
                    .setMessage(R.string.online_rematch_message)
                    .setCancelable(false)
                    .setPositiveButton(R.string.action_rematch, (d, w) -> {
                        rematchDialog = null;
                        vm.respondRematch(true);
                    })
                    .setNegativeButton(R.string.action_decline, (d, w) -> {
                        rematchDialog = null;
                        vm.respondRematch(false);
                    })
                    .show();
        } else if (!s.rematchOffered && rematchDialog != null) {
            rematchDialog.dismiss();
            rematchDialog = null;
        }
    }

    private void renderDrawOffer(OnlineUiState s) {
        if (s.drawOffered && drawDialog == null) {
            drawDialog = new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.online_draw_offer_title)
                    .setMessage(R.string.online_draw_offer_message)
                    .setCancelable(false)
                    .setPositiveButton(R.string.action_accept, (d, w) -> {
                        drawDialog = null;
                        vm.respondDraw(true);
                    })
                    .setNegativeButton(R.string.action_decline, (d, w) -> {
                        drawDialog = null;
                        vm.respondDraw(false);
                    })
                    .show();
        } else if (!s.drawOffered && drawDialog != null) {
            drawDialog.dismiss();
            drawDialog = null;
        }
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
        // đối thủ còn trong phòng thì mời đấu lại, không thì tìm ván mới
        boolean canRematch = !s.opponentGone;
        resultDialog = GameWidgets.showGameOverDialog(this, s.resultTitle, message,
                canRematch ? getString(R.string.action_rematch) : getString(R.string.action_new_game),
                () -> {
                    resultDialog = null;
                    if (canRematch) {
                        vm.resultDismissed = true;
                        vm.offerRematch();
                    } else {
                        vm.playAgain();
                    }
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
        if (drawDialog != null) drawDialog.dismiss();
        if (rematchDialog != null) rematchDialog.dismiss();
        clockHandler.removeCallbacks(clockTick);
        soundPlayer.release();
        super.onDestroy();
    }
}
