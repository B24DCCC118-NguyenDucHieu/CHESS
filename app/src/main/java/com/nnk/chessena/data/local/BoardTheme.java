package com.nnk.chessena.data.local;

public enum BoardTheme {
    GREEN("Xanh lá"),
    BROWN("Nâu gỗ (như bản web)"),
    BLUE("Xanh dương"),
    GRAY("Xám");

    public final String label;

    BoardTheme(String label) {
        this.label = label;
    }
}
