package com.nnk.chessena.engine;

/** Kết quả ván: [winner] là 'w', 'b' hoặc 'd' (hoà); [reason] là lý do kết thúc. */
public final class GameOver {
    public static final char DRAW = 'd';

    /** Lý do kết thúc ván – giao diện dựa vào đây để hiện câu thông báo theo ngôn ngữ đang chọn */
    public enum Reason {
        CHECKMATE, STALEMATE, INSUFFICIENT_MATERIAL, FIFTY_MOVES, REPETITION,
        RESIGN, TIMEOUT, AGREED_DRAW, NO_MOVES
    }

    public final char winner;
    public final Reason reason;
    /** Mô tả ngắn bằng tiếng Việt (log / test); giao diện dùng [reason] */
    public final String message;

    public GameOver(char winner, Reason reason) {
        this.winner = winner;
        this.reason = reason;
        this.message = describe(winner, reason);
    }

    public static GameOver draw(Reason reason) {
        return new GameOver(DRAW, reason);
    }

    public boolean isDraw() {
        return winner == DRAW;
    }

    private static String describe(char winner, Reason reason) {
        String loser = winner == 'w' ? "Đen" : "Trắng";
        switch (reason) {
            case CHECKMATE: return winner == 'w' ? "Chiếu hết! Trắng thắng" : "Chiếu hết! Đen thắng";
            case STALEMATE: return "Hoà do hết nước đi (pat)";
            case INSUFFICIENT_MATERIAL: return "Hoà do không đủ quân để chiếu hết";
            case FIFTY_MOVES: return "Hoà theo luật 50 nước";
            case REPETITION: return "Hoà do lặp lại thế cờ 3 lần";
            case RESIGN: return loser + " xin thua";
            case TIMEOUT: return loser + " hết giờ";
            case AGREED_DRAW: return "Hai bên đồng ý hoà";
            default: return loser + " hết nước đi";
        }
    }
}
