package com.nnk.chessena.data.local;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Lưu ván offline đang chơi dở (SharedPreferences) để thoát app rồi mở lại vẫn chơi tiếp được.
 * Chỉ giữ một ván: ván mới có nước đi sẽ ghi đè ván cũ.
 */
public class SavedGameStore {
    private static final String PREFS = "saved_game";
    private static final String MODE = "mode";
    private static final String DIFFICULTY = "difficulty";
    private static final String COLOR = "player_color";
    private static final String MINUTES = "minutes";
    private static final String MOVES = "moves";
    private static final String WHITE_MILLIS = "white_millis";
    private static final String BLACK_MILLIS = "black_millis";
    private static final String FLIPPED = "flipped";
    private static final String GAME_ID = "game_id";

    /** Dữ liệu một ván đã lưu. moves là chuỗi nước đi dạng UCI cách nhau bởi dấu cách ("e2e4 e7e5 a7a8q"). */
    public static final class SavedGame {
        public final String mode;
        public final String difficulty;
        /** Màu thật của người chơi ('w' hoặc 'b'), đã chọn xong nếu lúc đầu là ngẫu nhiên. */
        public final char playerColor;
        public final int minutes;
        public final String moves;
        public final long whiteMillis;
        public final long blackMillis;
        public final boolean flipped;
        /** Mã ngẫu nhiên của ván, để nhận ra đúng ván khi Android tạo lại màn hình */
        public final long gameId;

        public SavedGame(String mode, String difficulty, char playerColor, int minutes, String moves,
                         long whiteMillis, long blackMillis, boolean flipped, long gameId) {
            this.mode = mode;
            this.difficulty = difficulty;
            this.playerColor = playerColor;
            this.minutes = minutes;
            this.moves = moves;
            this.whiteMillis = whiteMillis;
            this.blackMillis = blackMillis;
            this.flipped = flipped;
            this.gameId = gameId;
        }

        public int moveCount() {
            String m = moves.trim();
            return m.isEmpty() ? 0 : m.split("\\s+").length;
        }
    }

    private final SharedPreferences prefs;

    public SavedGameStore(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void save(SavedGame g) {
        prefs.edit()
                .putString(MODE, g.mode)
                .putString(DIFFICULTY, g.difficulty)
                .putString(COLOR, String.valueOf(g.playerColor))
                .putInt(MINUTES, g.minutes)
                .putString(MOVES, g.moves)
                .putLong(WHITE_MILLIS, g.whiteMillis)
                .putLong(BLACK_MILLIS, g.blackMillis)
                .putBoolean(FLIPPED, g.flipped)
                .putLong(GAME_ID, g.gameId)
                .apply();
    }

    /** Trả về ván đã lưu, hoặc null nếu không có / dữ liệu hỏng. */
    public SavedGame load() {
        String mode = prefs.getString(MODE, null);
        String moves = prefs.getString(MOVES, null);
        String color = prefs.getString(COLOR, "w");
        if (mode == null || moves == null || moves.trim().isEmpty() || color.isEmpty()) return null;
        return new SavedGame(
                mode,
                prefs.getString(DIFFICULTY, "MEDIUM"),
                color.charAt(0),
                prefs.getInt(MINUTES, 0),
                moves,
                prefs.getLong(WHITE_MILLIS, 0),
                prefs.getLong(BLACK_MILLIS, 0),
                prefs.getBoolean(FLIPPED, false),
                prefs.getLong(GAME_ID, 0)
        );
    }

    public void clear() {
        prefs.edit().clear().apply();
    }
}
