package com.nnk.chessena.data.local;

public enum BoardTheme {
    GREEN("Xanh lá"),
    BROWN("Nâu gỗ"),
    BLUE("Xanh dương"),
    GRAY("Xám");

    public final String label;

    BoardTheme(String label) {
        this.label = label;
    }
}
