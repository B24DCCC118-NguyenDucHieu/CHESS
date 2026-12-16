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
                    "7k/8/6K1/8/8/8/Q7/8", 'w', Arrays.asList("a2a8"), 700),
            new Puzzle(3, "Ăn Hậu miễn phí", "Hậu Đen không được bảo vệ. Hãy bắt lấy nó!",
                    "4k3/p7/8/3q4/8/4N3/7P/4K3", 'w', Arrays.asList("e3d5"), 650),
            new Puzzle(4, "Thế cờ Học trò", "Đen vừa đi Mf6?? – trừng phạt bằng một nước chiếu hết.",
                    "r1bqkb1r/pppp1ppp/2n2n2/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR", 'w', Arrays.asList("h5f7"), 800),
            new Puzzle(5, "Mã chĩa đôi", "Một nước Mã tấn công cùng lúc Vua và Xe. Sau đó ăn Xe.",
                    "r3k3/7p/8/3N4/8/8/P7/4K3", 'w', Arrays.asList("d5c7", "e8d7", "c7a8"), 900),
            new Puzzle(6, "Xiên Vua lấy Hậu", "Chiếu Vua bằng Tượng, khi Vua tránh thì Hậu phía sau mất.",
                    "8/p6B/4k3/8/8/1q6/7P/7K", 'w', Arrays.asList("h7g8", "e6e5", "g8b3"), 1000),
            new Puzzle(7, "Xe ăn Hậu", "Đen để Hậu trên cột mở. Tìm nước thắng quân.",
                    "3q2k1/8/8/8/8/8/8/3RK3", 'w', Arrays.asList("d1d8"), 600),
            new Puzzle(8, "Tốt phong cấp", "Đẩy tốt lên cuối bàn và phong Hậu.",
                    "8/1P6/8/8/8/8/6k1/4K3", 'w', Arrays.asList("b7b8"), 550),
            new Puzzle(9, "Chiếu ngạt", "Vua Đen bị chính quân mình vây kín. Dùng Mã chiếu hết!",
                    "6rk/6pp/8/6N1/8/8/8/6K1", 'w', Arrays.asList("g5f7"), 950),
            new Puzzle(10, "Xe và Mã (thế Ả Rập)", "Mã giữ ô thoát, Xe vào chiếu hết.",
                    "7k/R7/5N2/8/8/8/8/6K1", 'w', Arrays.asList("a7h7"), 850),
            new Puzzle(11, "Hai Xe chiếu hết", "Một Xe đã khoá hàng 7. Xe còn lại chiếu hết ở hàng cuối.",
                    "k7/7R/8/8/8/8/8/K5R1", 'w', Arrays.asList("g1g8"), 650),
            new Puzzle(12, "Mã chĩa Vua và Hậu", "Chiếu Vua bằng Mã, đồng thời đe doạ Hậu. Sau đó ăn Hậu.",
                    "3k4/7p/8/N1q5/8/8/P7/4K3", 'w', Arrays.asList("a5b7", "d8e7", "b7c5"), 950),
            new Puzzle(13, "Xe xiên Hậu", "Chiếu Vua theo cột, Vua tránh thì Hậu phía sau mất.",
                    "3q4/8/8/3k4/8/8/R7/7K", 'w', Arrays.asList("a2d2", "d5e6", "d2d8"), 900),
            new Puzzle(14, "Hậu và Tượng cùng đường chéo", "Tượng đứng sau Hậu trên đường chéo dài. Tìm nước chiếu hết!",
                    "6k1/5p1p/6p1/8/8/2Q5/1B6/6K1", 'w', Arrays.asList("c3g7"), 800),
            new Puzzle(15, "Hậu và Mã phối hợp", "Mã bảo vệ ô trước mặt Vua Đen. Hậu vào chiếu hết.",
                    "6k1/5p1p/8/5N2/8/2Q5/8/6K1", 'w', Arrays.asList("c3g7"), 850),
            new Puzzle(16, "Xe và Vua dồn ra mép bàn", "Vua Trắng giữ các ô thoát, Xe chiếu hết ở hàng cuối.",
                    "k7/8/1K6/8/8/8/8/7R", 'w', Arrays.asList("h1h8"), 600),
            new Puzzle(17, "Tượng ghim Hậu", "Ghim Hậu Đen vào Vua. Hậu không chạy được, đành đổi lấy Tượng.",
                    "6k1/p5pp/4q3/8/8/1P6/5PPP/5BK1", 'w', Arrays.asList("f1c4", "e6c4", "b3c4"), 1100),
            new Puzzle(18, "Hy sinh Hậu", "Thí Hậu để kéo Hậu Đen đi, rồi Xe chiếu hết hàng cuối (chiếu hết sau 2 nước).",
                    "3qr1k1/5ppp/8/8/8/8/4QPPP/4R1K1", 'w', Arrays.asList("e2e8", "d8e8", "e1e8"), 1200),
            new Puzzle(19, "Đen đi: chiếu hết hàng cuối", "Lần này bạn cầm Đen. Vua Trắng bị tốt nhà chặn, tìm nước chiếu hết!",
                    "r5k1/5ppp/8/8/8/8/5PPP/6K1", 'b', Arrays.asList("a8a1"), 600),
            new Puzzle(20, "Đen đi: Mã chĩa đôi", "Bạn cầm Đen. Mã chiếu Vua và nhắm vào Hậu Trắng cùng lúc.",
                    "4k3/p7/8/8/3n4/Q7/7P/4K3", 'b', Arrays.asList("d4c2", "e1e2", "c2a3"), 950),
            new Puzzle(21, "Thang Xe", "Hai Xe thay nhau đẩy Vua ra mép bàn rồi chiếu hết (chiếu hết sau 2 nước).",
                    "8/4k3/1R6/8/8/8/8/R5K1", 'w', Arrays.asList("a1a7", "e7e8", "b6b8"), 1000),
            new Puzzle(22, "Tốt chiếu hết", "Vua Trắng giữ ô thoát. Một nước Tốt là đủ để chiếu hết!",
                    "7k/5K1p/6P1/8/8/8/8/8", 'w', Arrays.asList("g6g7"), 750),
            new Puzzle(23, "Xe và Mã dồn Vua cột h", "Mã khoá các ô g6, g8. Xe chiếu hết theo cột h.",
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

    /** "e2e4" -> Move(e2, e4) */
    public static Move parseUci(String m) {
        return new Move(square(m.charAt(0), m.charAt(1)), square(m.charAt(2), m.charAt(3)));
    }

    private static Square square(char file, char rank) {
        return new Square(8 - (rank - '0'), file - 'a');
    }
}
