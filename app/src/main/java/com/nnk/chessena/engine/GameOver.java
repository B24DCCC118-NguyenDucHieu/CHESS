package com.nnk.chessena.engine;

/** Kết quả ván: [winner] là 'w', 'b' hoặc 'd' (hoà). */
public final class GameOver {
    public static final char DRAW = 'd';

    public final char winner;
    public final String message;

    public GameOver(char winner, String message) {
        this.winner = winner;
        this.message = message;
    }

    public static GameOver draw(String message) {
        return new GameOver(DRAW, message);
    }

    public boolean isDraw() {
        return winner == DRAW;
    }
}
