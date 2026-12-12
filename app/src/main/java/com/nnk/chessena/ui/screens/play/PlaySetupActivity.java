package com.nnk.chessena.ui.screens.play;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.nnk.chessena.R;
import com.nnk.chessena.engine.Difficulty;
import com.nnk.chessena.ui.components.GameWidgets;
import com.nnk.chessena.ui.navigation.BaseActivity;
import com.nnk.chessena.ui.navigation.Navigator;
import com.nnk.chessena.ui.theme.AppColors;

import java.util.ArrayList;
import java.util.List;

/** Chọn cấu hình ván đấu (đấu máy hoặc 2 người) trước khi vào bàn cờ. */
public class PlaySetupActivity extends BaseActivity {

    public static final String EXTRA_MODE = "mode";

    private static final int[] MINUTES = {1, 3, 5, 10, 30, 0};
    private static final String[] MINUTE_LABELS = {"1 phút", "3 phút", "5 phút", "10 phút", "30 phút", "Không giới hạn"};

    private GameMode mode;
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
        mode = m != null ? GameMode.valueOf(m) : GameMode.AI;
        if (savedInstanceState != null) {
            difficulty = savedInstanceState.getInt("difficulty", difficulty);
            color = savedInstanceState.getChar("color", color);
            minutes = savedInstanceState.getInt("minutes", minutes);
        }

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(mode == GameMode.AI ? "Chơi với máy" : "Hai người chơi");
        toolbar.setNavigationOnClickListener(v -> finish());

        findViewById(R.id.section_ai).setVisibility(mode == GameMode.AI ? View.VISIBLE : View.GONE);

        ChipGroup diffGroup = findViewById(R.id.chips_difficulty);
        for (Difficulty d : Difficulty.values()) {
            Chip chip = createChip(d.label);
            chip.setOnClickListener(v -> {
                difficulty = d.ordinal();
                renderChips();
            });
            diffGroup.addView(chip);
            difficultyChips.add(chip);
        }

        ChipGroup timeGroup = findViewById(R.id.chips_time);
        for (int i = 0; i < MINUTES.length; i++) {
            final int value = MINUTES[i];
            Chip chip = createChip(MINUTE_LABELS[i]);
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
        setupChoice(choiceWhite, R.drawable.piece_wk, "Trắng", false, 'w');
        setupChoice(choiceRandom, 0, "Ngẫu nhiên", true, 'r');
        setupChoice(choiceBlack, R.drawable.piece_bk, "Đen", false, 'b');

        findViewById(R.id.btn_start).setOnClickListener(v ->
                Navigator.openGame(this, new GameConfig(mode, Difficulty.values()[difficulty], color, minutes)));

        renderChips();
        renderChoices();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("difficulty", difficulty);
        outState.putChar("color", color);
        outState.putInt("minutes", minutes);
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
        for (int i = 0; i < timeChips.size(); i++) styleChip(timeChips.get(i), MINUTES[i] == minutes);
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
