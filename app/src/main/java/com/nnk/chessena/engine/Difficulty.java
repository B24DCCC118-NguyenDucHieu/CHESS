package com.nnk.chessena.engine;

/**
 * Bản web dùng SEARCH_DEPTH = 5; ở app chia thành nhiều mức độ khó.
 * depth = số nửa nước AI tính trước.
 */
public enum Difficulty {
    EASY("Dễ", 1),
    MEDIUM("Trung bình", 2),
    HARD("Khó", 3),
    EXPERT("Chuyên gia", 4),
    MASTER("Kiện tướng (như bản web)", 5);

    public final String label;
    public final int depth;

    Difficulty(String label, int depth) {
        this.label = label;
        this.depth = depth;
    }
}
