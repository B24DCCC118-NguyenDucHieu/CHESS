package com.nnk.chessena.ui.screens.puzzle;

import androidx.annotation.StringRes;

import java.util.List;

/**
 * Câu đố được viết dưới dạng FEN (phần xếp quân) + chuỗi nước đi dạng "e2e4".
 * Nước ở vị trí chẵn (0,2,4...) là của người giải, vị trí lẻ là nước đáp trả tự động.
 */
public final class Puzzle {
    public final int id;
    /** Tên và mô tả (id chuỗi trong strings.xml, để đổi được ngôn ngữ) */
    @StringRes
    public final int title;
    @StringRes
    public final int description;
    /** Lời giải kết thúc bằng chiếu hết */
    public final boolean mate;
    public final String fen;
    public final char sideToMove;
    public final List<String> solution;
    public final int rating;

    public Puzzle(int id, @StringRes int title, @StringRes int description, boolean mate, String fen, char sideToMove,
                  List<String> solution, int rating) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.mate = mate;
        this.fen = fen;
        this.sideToMove = sideToMove;
        this.solution = solution;
        this.rating = rating;
    }
}
