package com.nnk.chessena.ui.screens.puzzle

import com.nnk.chessena.engine.EMPTY
import com.nnk.chessena.engine.Square

/**
 * Câu đố được viết dưới dạng FEN (phần xếp quân) + chuỗi nước đi dạng "e2e4".
 * Nước ở vị trí chẵn (0,2,4...) là của người giải, vị trí lẻ là nước đáp trả tự động.
 */
data class Puzzle(
    val id: Int,
    val title: String,
    val description: String,
    val fen: String,
    val sideToMove: Char,
    val solution: List<String>,
    val rating: Int,
)

val PUZZLES = listOf(
    Puzzle(1, "Chiếu hết hàng cuối", "Vua Đen bị chính các con tốt nhốt lại. Tìm nước chiếu hết!",
        "6k1/5ppp/8/8/8/8/5PPP/R5K1", 'w', listOf("a1a8"), 600),
    Puzzle(2, "Hậu và Vua phối hợp", "Dùng Hậu để chiếu hết, Vua Trắng đã khoá các ô thoát.",
        "7k/8/6K1/8/8/8/8/Q7", 'w', listOf("a1a8"), 700),
    Puzzle(3, "Ăn Hậu miễn phí", "Hậu Đen không được bảo vệ. Hãy bắt lấy nó!",
        "4k3/8/8/3q4/8/4N3/8/4K3", 'w', listOf("e3d5"), 650),
    Puzzle(4, "Thế cờ Học trò", "Đen vừa đi Mf6?? – trừng phạt ngay lập tức.",
        "r1bqkb1r/pppp1ppp/2n2n2/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR", 'w', listOf("h5f7"), 800),
    Puzzle(5, "Mã chĩa đôi", "Một nước Mã tấn công cùng lúc Vua và Xe. Sau đó ăn Xe.",
        "r3k3/8/8/3N4/8/8/8/4K3", 'w', listOf("d5c7", "e8d7", "c7a8"), 900),
    Puzzle(6, "Xiên Vua lấy Hậu", "Chiếu Vua bằng Tượng, khi Vua tránh thì Hậu phía sau mất.",
        "8/7B/4k3/8/8/1q6/8/7K", 'w', listOf("h7g8", "e6e5", "g8b3"), 1000),
    Puzzle(7, "Xe ăn Hậu", "Đen để Hậu trên cột mở. Tìm nước thắng quân.",
        "3qk3/8/8/8/8/8/8/3RK3", 'w', listOf("d1d8"), 600),
    Puzzle(8, "Tốt phong cấp", "Đẩy tốt lên cuối bàn và phong Hậu.",
        "8/1P6/8/8/8/8/6k1/4K3", 'w', listOf("b7b8"), 550),
)

fun parseFen(placement: String): List<List<String>> =
    placement.split('/').map { rank ->
        buildList {
            for (ch in rank) {
                if (ch.isDigit()) repeat(ch.digitToInt()) { add(EMPTY) }
                else add((if (ch.isUpperCase()) "w" else "b") + ch.lowercaseChar())
            }
        }
    }

fun parseUci(m: String): Pair<Square, Square> {
    fun sq(f: Char, r: Char) = Square(8 - r.digitToInt(), f - 'a')
    return sq(m[0], m[1]) to sq(m[2], m[3])
}
