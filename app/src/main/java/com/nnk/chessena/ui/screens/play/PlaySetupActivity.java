package com.nnk.chessena.ui.screens.play;

import com.nnk.chessena.ui.components.Labels;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.nnk.chessena.ChessenaApp;
import com.nnk.chessena.R;
import com.nnk.chessena.engine.Difficulty;
import com.nnk.chessena.ui.components.GameWidgets;
import com.nnk.chessena.ui.navigation.BaseActivity;
import com.nnk.chessena.ui.navigation.Navigator;
import com.nnk.chessena.ui.theme.AppColors;

import java.util.ArrayList;
import java.util.List;

/** Chọn cấu hình ván đấu (đấu máy, 2 người hoặc trực tuyến) trước khi vào bàn cờ. */
public class PlaySetupActivity extends BaseActivity {

    public static final String EXTRA_MODE = "mode";
    /** Giá trị EXTRA_MODE cho chơi trực tuyến (không phải một GameMode) */
    public static final String MODE_ONLINE = "ONLINE";

    private static final int[] MINUTES = {1, 3, 5, 10, 30, 0};
        /** Trực tuyến: server chỉ nhận 3 / 5 / 10 phút */
    private static final int[] ONLINE_MINUTES = {3, 5, 10};
    
    private GameMode mode;
    private boolean online;
    private boolean friendMode;
    private int[] minuteValues;
    private final List<Chip> opponentChips = new ArrayList<>();
    private TextInputEditText etFriend;
    private TextInputLayout tilFriend;
    private int difficulty = Difficulty.MEDIUM.ordinal();
    private char color = 'w';
    private int minutes = 10;

    private final List<Chip> difficultyChips = new ArrayList<>();
    private final List<Chip> timeChips = new ArrayList<>();
    private View choiceWhite;
    private View choiceRandom;
    private View choiceBlack;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_play_setup);

        String m = getIntent().getStringExtra(EXTRA_MODE);
        online = MODE_ONLINE.equals(m);
        mode = m != null && !online ? GameMode.valueOf(m) : GameMode.AI;
        if (savedInstanceState != null) {
            difficulty = savedInstanceState.getInt("difficulty", difficulty);
            color = savedInstanceState.getChar("color", color);
            minutes = savedInstanceState.getInt("minutes", minutes);
            friendMode = savedInstanceState.getBoolean("friend", false);
        }

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(online ? getString(R.string.home_play_online)
                : getString(mode == GameMode.AI ? R.string.mode_ai : R.string.mode_local));
        toolbar.setNavigationOnClickListener(v -> finish());

        findViewById(R.id.section_ai).setVisibility(mode == GameMode.AI && !online ? View.VISIBLE : View.GONE);
        if (online) setupOnline();

        ChipGroup diffGroup = findViewById(R.id.chips_difficulty);
        for (Difficulty d : Difficulty.values()) {
            Chip chip = createChip(Labels.difficulty(this, d));
            chip.setOnClickListener(v -> {
                difficulty = d.ordinal();
                renderChips();
            });
            diffGroup.addView(chip);
            difficultyChips.add(chip);
        }

        ChipGroup timeGroup = findViewById(R.id.chips_time);
        minuteValues = online ? ONLINE_MINUTES : MINUTES;
                for (int i = 0; i < minuteValues.length; i++) {
            final int value = minuteValues[i];
            Chip chip = createChip(value == 0 ? getString(R.string.minutes_unlimited) : getString(R.string.minutes_n, value));
            chip.setOnClickListener(v -> {
                minutes = value;
                renderChips();
            });
            timeGroup.addView(chip);
            timeChips.add(chip);
        }

        choiceWhite = findViewById(R.id.choice_white);
        choiceRandom = findViewById(R.id.choice_random);
        choiceBlack = findViewById(R.id.choice_black);
        setupChoice(choiceWhite, R.drawable.piece_wk, getString(R.string.color_white), false, 'w');
        setupChoice(choiceRandom, 0, getString(R.string.color_random), true, 'r');
        setupChoice(choiceBlack, R.drawable.piece_bk, getString(R.string.color_black), false, 'b');

        findViewById(R.id.btn_start).setOnClickListener(v -> {
            if (online) startOnline();
            else Navigator.openGame(this, new GameConfig(mode, Difficulty.values()[difficulty], color, minutes));
        });

        renderChips();
        renderChoices();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("difficulty", difficulty);
        outState.putChar("color", color);
        outState.putInt("minutes", minutes);
        outState.putBoolean("friend", friendMode);
    }

    /** Chọn đối thủ: ghép ngẫu nhiên hoặc thách đấu bạn bè theo tên đăng nhập */
    private void setupOnline() {
        findViewById(R.id.section_online).setVisibility(View.VISIBLE);
        String me = myUsername();
        ((TextView) findViewById(R.id.tv_friend_help)).setText(getString(R.string.setup_friend_help, me));
        tilFriend = findViewById(R.id.til_friend);
        etFriend = findViewById(R.id.et_friend);
        GameWidgets.latinKeyboard(etFriend);
        etFriend.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tilFriend.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        ChipGroup group = findViewById(R.id.chips_opponent);
        String[] labels = {getString(R.string.setup_opponent_random), getString(R.string.setup_opponent_friend)};
        for (int i = 0; i < labels.length; i++) {
            final boolean friend = i == 1;
            Chip chip = createChip(labels[i]);
            chip.setOnClickListener(v -> {
                friendMode = friend;
                renderChips();
            });
            group.addView(chip);
            opponentChips.add(chip);
        }
    }

    private String myUsername() {
        String name = ChessenaApp.from(this).getSession().load().username;
        return name != null ? name : "";
    }

    /** Lỗi khi nhập tên bạn bè, null nếu hợp lệ */
    static String friendError(String friend, String me) {
        if (friend == null || friend.trim().isEmpty()) return "required";
        if (friend.trim().equalsIgnoreCase(me)) return "self";
        return null;
    }

    private void startOnline() {
        String friend = null;
        if (friendMode) {
            friend = etFriend.getText() != null ? etFriend.getText().toString().trim() : "";
            String error = friendError(friend, myUsername());
            if (error != null) {
                tilFriend.setError(getString("self".equals(error)
                        ? R.string.setup_friend_self : R.string.setup_friend_required));
                return;
            }
        }
        Navigator.openOnlineGame(this, minutes, friend);
        finish();
    }

    private Chip createChip(String label) {
        Chip chip = new Chip(this);
        chip.setText(label);
        chip.setTextColor(Color.WHITE);
        chip.setChipStrokeWidth(0);
        chip.setShapeAppearanceModel(chip.getShapeAppearanceModel().withCornerSize(GameWidgets.dp(this, 8)));
        chip.setChipMinHeight(GameWidgets.dp(this, 44));
        chip.setTextStartPadding(GameWidgets.dp(this, 8));
        chip.setTextEndPadding(GameWidgets.dp(this, 8));
        chip.setCheckable(false);
        return chip;
    }

    private void styleChip(Chip chip, boolean selected) {
        chip.setChipBackgroundColor(ColorStateList.valueOf(selected ? AppColors.PRIMARY : AppColors.SURFACE));
        chip.setTypeface(null, selected ? Typeface.BOLD : Typeface.NORMAL);
    }

    private void renderChips() {
        for (int i = 0; i < difficultyChips.size(); i++) styleChip(difficultyChips.get(i), i == difficulty);
        for (int i = 0; i < timeChips.size(); i++) styleChip(timeChips.get(i), minuteValues[i] == minutes);
        for (int i = 0; i < opponentChips.size(); i++) styleChip(opponentChips.get(i), (i == 1) == friendMode);
        if (online) findViewById(R.id.group_friend).setVisibility(friendMode ? View.VISIBLE : View.GONE);
    }

    private void setupChoice(View root, int icon, String label, boolean half, char value) {
        ImageView iv = root.findViewById(R.id.iv_piece);
        TextView question = root.findViewById(R.id.tv_question);
        MaterialCardView card = root.findViewById(R.id.card);
        ((TextView) root.findViewById(R.id.tv_label)).setText(label);
        card.setCardBackgroundColor(half ? AppColors.SURFACE_HIGH : AppColors.SURFACE);
        if (half) {
            iv.setVisibility(View.GONE);
            question.setVisibility(View.VISIBLE);
        } else {
            iv.setImageResource(icon);
            iv.setContentDescription(label);
        }
        card.setOnClickListener(v -> {
            color = value;
            renderChoices();
        });
    }

    private void renderChoices() {
        renderChoice(choiceWhite, color == 'w');
        renderChoice(choiceRandom, color == 'r');
        renderChoice(choiceBlack, color == 'b');
    }

    private void renderChoice(View root, boolean selected) {
        MaterialCardView card = root.findViewById(R.id.card);
        card.setStrokeColor(selected ? AppColors.PRIMARY : Color.TRANSPARENT);
        ((TextView) root.findViewById(R.id.tv_label)).setTextColor(selected ? Color.WHITE : AppColors.TEXT_SECONDARY);
    }
}
