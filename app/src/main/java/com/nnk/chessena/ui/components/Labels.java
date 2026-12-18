package com.nnk.chessena.ui.components;

import android.content.Context;

import com.nnk.chessena.R;
import com.nnk.chessena.data.local.BoardTheme;
import com.nnk.chessena.engine.Difficulty;
import com.nnk.chessena.engine.GameAnalysis;
import com.nnk.chessena.engine.GameOver;

/**
 * Tên hiển thị (theo ngôn ngữ đang chọn) cho các giá trị của engine / cài đặt.
 * Engine là Java thuần nên không tự lấy chuỗi từ resources.
 */
public final class Labels {

    private Labels() {
    }

    /** "Trắng" / "Đen" */
    public static String color(Context c, char color) {
        return c.getString(color == 'w' ? R.string.color_white : R.string.color_black);
    }

    public static String difficulty(Context c, Difficulty d) {
        switch (d) {
            case EASY: return c.getString(R.string.difficulty_easy);
            case MEDIUM: return c.getString(R.string.difficulty_medium);
            case HARD: return c.getString(R.string.difficulty_hard);
            case EXPERT: return c.getString(R.string.difficulty_expert);
            default: return c.getString(R.string.difficulty_master);
        }
    }

    public static String boardTheme(Context c, BoardTheme t) {
        switch (t) {
            case GREEN: return c.getString(R.string.theme_green);
            case BROWN: return c.getString(R.string.theme_brown);
            case BLUE: return c.getString(R.string.theme_blue);
            default: return c.getString(R.string.theme_gray);
        }
    }

    public static String quality(Context c, GameAnalysis.Quality q) {
        switch (q) {
            case BEST: return c.getString(R.string.quality_best);
            case GOOD: return c.getString(R.string.quality_good);
            case INACCURACY: return c.getString(R.string.quality_inaccuracy);
            case MISTAKE: return c.getString(R.string.quality_mistake);
            default: return c.getString(R.string.quality_blunder);
        }
    }

    /** Câu mô tả cách ván kết thúc (ván offline). isAi: đấu với máy */
    public static String gameOver(Context c, GameOver over, boolean isAi) {
        char loser = over.winner == 'w' ? 'b' : 'w';
        switch (over.reason) {
            case CHECKMATE:
                return c.getString(over.winner == 'w' ? R.string.over_checkmate_white : R.string.over_checkmate_black);
            case STALEMATE: return c.getString(R.string.over_stalemate);
            case INSUFFICIENT_MATERIAL: return c.getString(R.string.over_insufficient);
            case FIFTY_MOVES: return c.getString(R.string.over_fifty);
            case REPETITION: return c.getString(R.string.over_repetition);
            case RESIGN: return c.getString(R.string.over_resign, color(c, loser));
            case TIMEOUT: return c.getString(R.string.over_timeout, color(c, loser));
            case AGREED_DRAW: return c.getString(isAi ? R.string.over_ai_agreed : R.string.over_agreed);
            default: return c.getString(R.string.over_no_moves);
        }
    }
}
