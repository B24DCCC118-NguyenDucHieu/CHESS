package com.nnk.chessena.engine;

/**
 * Các mức độ khó của AI.
 * depth = số nửa nước AI tính trước.
 */
public enum Difficulty {
    EASY("Dễ", 1),
    MEDIUM("Trung bình", 2),
    HARD("Khó", 3),
    EXPERT("Chuyên gia", 4),
    MASTER("Kiện tướng", 5);

    public final String label;
    public final int depth;

    Difficulty(String label, int depth) {
        this.label = label;
        this.depth = depth;
    }
}
