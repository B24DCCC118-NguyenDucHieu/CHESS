package com.nnk.chessena.ui.screens.puzzle;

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
            new Puzzle(1, "Chiếu hết hàng cuối", "Vua Đen bị chính các con tốt nhốt lại. Tìm nước chiếu hết!",
                    "6k1/5ppp/8/8/8/8/5PPP/R5K1", 'w', Arrays.asList("a1a8"), 600),
            new Puzzle(2, "Hậu và Vua phối hợp", "Dùng Hậu để chiếu hết, Vua Trắng đã khoá các ô thoát.",
                    "7k/8/6K1/8/8/8/8/Q7", 'w', Arrays.asList("a1a8"), 700),
            new Puzzle(3, "Ăn Hậu miễn phí", "Hậu Đen không được bảo vệ. Hãy bắt lấy nó!",
                    "4k3/8/8/3q4/8/4N3/8/4K3", 'w', Arrays.asList("e3d5"), 650),
            new Puzzle(4, "Thế cờ Học trò", "Đen vừa đi Mf6?? – trừng phạt ngay lập tức.",
                    "r1bqkb1r/pppp1ppp/2n2n2/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR", 'w', Arrays.asList("h5f7"), 800),
            new Puzzle(5, "Mã chĩa đôi", "Một nước Mã tấn công cùng lúc Vua và Xe. Sau đó ăn Xe.",
                    "r3k3/8/8/3N4/8/8/8/4K3", 'w', Arrays.asList("d5c7", "e8d7", "c7a8"), 900),
            new Puzzle(6, "Xiên Vua lấy Hậu", "Chiếu Vua bằng Tượng, khi Vua tránh thì Hậu phía sau mất.",
                    "8/7B/4k3/8/8/1q6/8/7K", 'w', Arrays.asList("h7g8", "e6e5", "g8b3"), 1000),
            new Puzzle(7, "Xe ăn Hậu", "Đen để Hậu trên cột mở. Tìm nước thắng quân.",
                    "3qk3/8/8/8/8/8/8/3RK3", 'w', Arrays.asList("d1d8"), 600),
            new Puzzle(8, "Tốt phong cấp", "Đẩy tốt lên cuối bàn và phong Hậu.",
                    "8/1P6/8/8/8/8/6k1/4K3", 'w', Arrays.asList("b7b8"), 550)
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

    /** "e2e4" -> Move(e2, e4) */
    public static Move parseUci(String m) {
        return new Move(square(m.charAt(0), m.charAt(1)), square(m.charAt(2), m.charAt(3)));
    }

    private static Square square(char file, char rank) {
        return new Square(8 - (rank - '0'), file - 'a');
    }
}
