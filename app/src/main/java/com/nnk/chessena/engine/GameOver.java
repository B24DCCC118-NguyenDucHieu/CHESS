package com.nnk.chessena.engine;

/** Kết quả ván: [winner] là 'w' hoặc 'b'. */
public final class GameOver {
    public final char winner;
    public final String message;

    public GameOver(char winner, String message) {
        this.winner = winner;
        this.message = message;
    }
}
