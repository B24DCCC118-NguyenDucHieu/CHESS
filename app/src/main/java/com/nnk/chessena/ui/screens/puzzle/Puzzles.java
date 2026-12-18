package com.nnk.chessena.ui.screens.puzzle;

import com.nnk.chessena.R;

import com.nnk.chessena.engine.ChessEngine;
import com.nnk.chessena.engine.Move;
import com.nnk.chessena.engine.Square;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Danh sách câu đố và các hàm đọc FEN / nước đi "e2e4". */
public final class Puzzles {

    private Puzzles() {
    }

    public static final List<Puzzle> PUZZLES = Collections.unmodifiableList(Arrays.asList(
            new Puzzle(1, R.string.puzzle_1_title, R.string.puzzle_1_desc, true,
                    "6k1/5ppp/8/8/8/8/5PPP/R5K1", 'w', Arrays.asList("a1a8"), 600),
            new Puzzle(2, R.string.puzzle_2_title, R.string.puzzle_2_desc, true,
                    "7k/8/6K1/8/8/8/Q7/8", 'w', Arrays.asList("a2a8"), 700),
            new Puzzle(3, R.string.puzzle_3_title, R.string.puzzle_3_desc, false,
                    "4k3/p7/8/3q4/8/4N3/7P/4K3", 'w', Arrays.asList("e3d5"), 650),
            new Puzzle(4, R.string.puzzle_4_title, R.string.puzzle_4_desc, true,
                    "r1bqkb1r/pppp1ppp/2n2n2/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR", 'w', Arrays.asList("h5f7"), 800),
            new Puzzle(5, R.string.puzzle_5_title, R.string.puzzle_5_desc, false,
                    "r3k3/7p/8/3N4/8/8/P7/4K3", 'w', Arrays.asList("d5c7", "e8d7", "c7a8"), 900),
            new Puzzle(6, R.string.puzzle_6_title, R.string.puzzle_6_desc, false,
                    "8/p6B/4k3/8/8/1q6/7P/7K", 'w', Arrays.asList("h7g8", "e6e5", "g8b3"), 1000),
            new Puzzle(7, R.string.puzzle_7_title, R.string.puzzle_7_desc, false,
                    "3q2k1/8/8/8/8/8/8/3RK3", 'w', Arrays.asList("d1d8"), 600),
            new Puzzle(8, R.string.puzzle_8_title, R.string.puzzle_8_desc, false,
                    "8/1P6/8/8/8/8/6k1/4K3", 'w', Arrays.asList("b7b8"), 550),
            new Puzzle(9, R.string.puzzle_9_title, R.string.puzzle_9_desc, true,
                    "6rk/6pp/8/6N1/8/8/8/6K1", 'w', Arrays.asList("g5f7"), 950),
            new Puzzle(10, R.string.puzzle_10_title, R.string.puzzle_10_desc, true,
                    "7k/R7/5N2/8/8/8/8/6K1", 'w', Arrays.asList("a7h7"), 850),
            new Puzzle(11, R.string.puzzle_11_title, R.string.puzzle_11_desc, true,
                    "k7/7R/8/8/8/8/8/K5R1", 'w', Arrays.asList("g1g8"), 650),
            new Puzzle(12, R.string.puzzle_12_title, R.string.puzzle_12_desc, false,
                    "3k4/7p/8/N1q5/8/8/P7/4K3", 'w', Arrays.asList("a5b7", "d8e7", "b7c5"), 950),
            new Puzzle(13, R.string.puzzle_13_title, R.string.puzzle_13_desc, false,
                    "3q4/8/8/3k4/8/8/R7/7K", 'w', Arrays.asList("a2d2", "d5e6", "d2d8"), 900),
            new Puzzle(14, R.string.puzzle_14_title, R.string.puzzle_14_desc, true,
                    "6k1/5p1p/6p1/8/8/2Q5/1B6/6K1", 'w', Arrays.asList("c3g7"), 800),
            new Puzzle(15, R.string.puzzle_15_title, R.string.puzzle_15_desc, true,
                    "6k1/5p1p/8/5N2/8/2Q5/8/6K1", 'w', Arrays.asList("c3g7"), 850),
            new Puzzle(16, R.string.puzzle_16_title, R.string.puzzle_16_desc, true,
                    "k7/8/1K6/8/8/8/8/7R", 'w', Arrays.asList("h1h8"), 600),
            new Puzzle(17, R.string.puzzle_17_title, R.string.puzzle_17_desc, false,
                    "6k1/p5pp/4q3/8/8/1P6/5PPP/5BK1", 'w', Arrays.asList("f1c4", "e6c4", "b3c4"), 1100),
            new Puzzle(18, R.string.puzzle_18_title, R.string.puzzle_18_desc, true,
                    "3qr1k1/5ppp/8/8/8/8/4QPPP/4R1K1", 'w', Arrays.asList("e2e8", "d8e8", "e1e8"), 1200),
            new Puzzle(19, R.string.puzzle_19_title, R.string.puzzle_19_desc, true,
                    "r5k1/5ppp/8/8/8/8/5PPP/6K1", 'b', Arrays.asList("a8a1"), 600),
            new Puzzle(20, R.string.puzzle_20_title, R.string.puzzle_20_desc, false,
                    "4k3/p7/8/8/3n4/Q7/7P/4K3", 'b', Arrays.asList("d4c2", "e1e2", "c2a3"), 950),
            new Puzzle(21, R.string.puzzle_21_title, R.string.puzzle_21_desc, true,
                    "8/4k3/1R6/8/8/8/8/R5K1", 'w', Arrays.asList("a1a7", "e7e8", "b6b8"), 1000),
            new Puzzle(22, R.string.puzzle_22_title, R.string.puzzle_22_desc, true,
                    "7k/5K1p/6P1/8/8/8/8/8", 'w', Arrays.asList("g6g7"), 750),
            new Puzzle(23, R.string.puzzle_23_title, R.string.puzzle_23_desc, true,
                    "8/4N1pk/8/8/8/3R4/8/K7", 'w', Arrays.asList("d3h3"), 900)
    ));

    /** Đọc phần xếp quân của FEN thành bàn cờ String[8][8]. */
    public static String[][] parseFen(String placement) {
        String[] ranks = placement.split("/");
        String[][] rows = new String[ranks.length][];
        for (int r = 0; r < ranks.length; r++) {
            List<String> row = new ArrayList<>(8);
            for (char ch : ranks[r].toCharArray()) {
                if (Character.isDigit(ch)) {
                    for (int i = 0; i < ch - '0'; i++) row.add(ChessEngine.EMPTY);
                } else {
                    row.add((Character.isUpperCase(ch) ? "w" : "b") + Character.toLowerCase(ch));
                }
            }
            rows[r] = row.toArray(new String[0]);
        }
        return rows;
    }

    /** Số ngày (theo giờ máy) tính từ 1/1/1970 – dùng cho câu đố hằng ngày. */
    public static long today() {
        long now = System.currentTimeMillis();
        return Math.floorDiv(now + java.util.TimeZone.getDefault().getOffset(now), 86_400_000L);
    }

    /** Vị trí câu đố hôm nay: lần lượt đi qua cả danh sách, mỗi ngày một câu. */
    public static int dailyIndex(long day) {
        return (int) Math.floorMod(day * 7, PUZZLES.size()); // nhân 7 (nguyên tố cùng nhau với 23) để xen kẽ độ khó
    }

    /** "e2e4" -> Move(e2, e4) */
    public static Move parseUci(String m) {
        return new Move(square(m.charAt(0), m.charAt(1)), square(m.charAt(2), m.charAt(3)));
    }

    private static Square square(char file, char rank) {
        return new Square(8 - (rank - '0'), file - 'a');
    }
}
