package com.nnk.chessena.ui.theme;

import com.nnk.chessena.data.local.BoardTheme;

/** Màu của bàn cờ theo từng theme. */
public final class BoardColors {
    public final int light;
    public final int dark;
    public final int lastMove;
    public final int selected;
    public final int hint;

    public BoardColors(int light, int dark, int lastMove, int selected, int hint) {
        this.light = light;
        this.dark = dark;
        this.lastMove = lastMove;
        this.selected = selected;
        this.hint = hint;
    }

    public static BoardColors forTheme(BoardTheme theme) {
        switch (theme) {
            case BROWN:
                return new BoardColors(0xFFF0D9B5, 0xFFB58863, 0x99CDD26A, 0xAACDD26A, 0x33000000);
            case BLUE:
                return new BoardColors(0xFFDEE3E6, 0xFF8CA2AD, 0x99C3D888, 0xAAC3D888, 0x33000000);
            case GRAY:
                return new BoardColors(0xFFEEEEEE, 0xFF555555, 0x9981B64C, 0xAA81B64C, 0x44000000);
            case GREEN:
            default:
                return new BoardColors(0xFFEBECD0, 0xFF739552, 0x99F5F682, 0xAAF5F682, 0x33000000);
        }
    }
}
