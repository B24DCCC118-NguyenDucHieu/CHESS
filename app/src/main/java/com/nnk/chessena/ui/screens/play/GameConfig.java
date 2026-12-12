package com.nnk.chessena.ui.screens.play;

import android.content.Intent;

import com.nnk.chessena.engine.Difficulty;

/** Cấu hình một ván offline (đấu máy hoặc 2 người), truyền giữa các màn hình qua Intent. */
public final class GameConfig {
    private static final String EXTRA_MODE = "game_mode";
    private static final String EXTRA_DIFFICULTY = "game_difficulty";
    private static final String EXTRA_COLOR = "game_color";
    private static final String EXTRA_MINUTES = "game_minutes";

    public final GameMode mode;
    public final Difficulty difficulty;
    /** 'w', 'b' hoặc 'r' (ngẫu nhiên) – màu quân của người chơi khi đấu máy */
    public final char playerColor;
    /** 0 = không giới hạn thời gian */
    public final int minutes;

    public GameConfig(GameMode mode, Difficulty difficulty, char playerColor, int minutes) {
        this.mode = mode;
        this.difficulty = difficulty;
        this.playerColor = playerColor;
        this.minutes = minutes;
    }

    public void writeTo(Intent intent) {
        intent.putExtra(EXTRA_MODE, mode.name());
        intent.putExtra(EXTRA_DIFFICULTY, difficulty.name());
        intent.putExtra(EXTRA_COLOR, playerColor);
        intent.putExtra(EXTRA_MINUTES, minutes);
    }

    public static GameConfig fromIntent(Intent intent) {
        String mode = intent.getStringExtra(EXTRA_MODE);
        String difficulty = intent.getStringExtra(EXTRA_DIFFICULTY);
        return new GameConfig(
                mode != null ? GameMode.valueOf(mode) : GameMode.AI,
                difficulty != null ? Difficulty.valueOf(difficulty) : Difficulty.MEDIUM,
                intent.getCharExtra(EXTRA_COLOR, 'w'),
                intent.getIntExtra(EXTRA_MINUTES, 10)
        );
    }
}
