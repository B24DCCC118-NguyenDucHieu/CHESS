package com.nnk.chessena.data.local;

/** Cài đặt của người dùng (giá trị mặc định giống bản Kotlin cũ). */
public final class AppSettings {
    public final BoardTheme boardTheme;
    public final boolean sound;
    public final boolean showCoordinates;
    public final boolean highlightMoves;

    public AppSettings() {
        this(BoardTheme.GREEN, true, true, true);
    }

    public AppSettings(BoardTheme boardTheme, boolean sound, boolean showCoordinates, boolean highlightMoves) {
        this.boardTheme = boardTheme;
        this.sound = sound;
        this.showCoordinates = showCoordinates;
        this.highlightMoves = highlightMoves;
    }
}
