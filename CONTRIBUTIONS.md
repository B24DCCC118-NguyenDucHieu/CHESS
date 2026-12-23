# Đóng góp của <Nguyễn Đức Hiếu> – Chessena

Bài tập lớn môn Lập trình di động, nhóm 2 người. Trong nhóm, mình phụ trách **module A + D**: toàn bộ phần chơi cờ
chạy offline trên Android (luật cờ, máy chơi, màn chơi, bàn cờ, câu đố, học cờ, cài đặt, trang chủ).

| Mảng | Việc cụ thể | Vị trí trong code |
|---|---|---|
| **Engine luật cờ vua chuẩn (FIDE)** | Sinh nước đi hợp lệ (không để Vua bị chiếu, quân bị ghim), chiếu hết, pat, nhập thành, bắt Tốt qua đường, phong cấp, hoà do thiếu quân / 50 nước / lặp thế 3 lần, ký hiệu nước đi (`Nbd7`, `O-O`, `+`, `#`) | `engine/ChessEngine.java` |
| **Máy chơi cờ** | Negamax + cắt tỉa alpha-beta, hàm đánh giá (giá trị quân + bảng vị trí + độ cơ động), 5 mức độ (độ sâu 1–5), giới hạn thời gian suy nghĩ, chạy luồng nền | `engine/ChessAI.java`, `Difficulty.java` |
| **Tối ưu tốc độ máy** | Đi / hoàn tác nước tại chỗ, sinh nước bằng số nguyên không cấp phát bộ nhớ, MVV-LVA, killer moves. Độ sâu 5 nhanh hơn khoảng 1,8 lần (đo trên JVM máy tính), nước chọn không đổi | `engine/ChessEngine.java`, `ChessAI.java` |
| **Phân tích ván** | Chấm từng nước đã đi so với nước tốt nhất | `engine/GameAnalysis.java` |
| **Màn chơi** | Đấu máy, hai người; đồng hồ, hoàn tác, gợi ý nước, xin hoà, đầu hàng, phong cấp; lưu ván dở để chơi tiếp | `ui/screens/play/` |
| **Bàn cờ** | Custom View vẽ bằng Canvas: quân, nước đi hợp lệ, nước vừa đi, ô bị chiếu | `ui/components/ChessBoardView.java` |
| **Câu đố, học cờ** | 23 câu đố chiến thuật, câu đố hằng ngày + chuỗi ngày liên tiếp; phần học cách đi quân và luật | `ui/screens/puzzle/`, `learn/` |
| **Cài đặt, trang chủ** | Theme bàn cờ, âm thanh, ngôn ngữ Việt / Anh; lối tắt, Elo, tiếp tục ván dở | `ui/screens/settings/`, `home/` |

## Kết quả đo được

- **Perft khớp số liệu chuẩn** trên 5 thế cờ khó (khai cuộc, Kiwipete, bắt Tốt qua đường + quân bị ghim,
  phong cấp + nhập thành, thế cờ số 5), nên sinh nước đi đúng ở các trường hợp biên.
- **Tối ưu không làm đổi AI:** điểm số giống hệt bản chưa tối ưu trên 66 thế cờ, và nước chọn giống hệt trên 792 quyết định
  với cùng seed ngẫu nhiên.
- **Máy tự chơi 40 ván:** 38 ván chiếu hết, 2 ván hoà do lặp thế, không có nước sai luật hay ván bị treo.

## Công nghệ và kỹ thuật mình dùng

**Nền tảng:** Java 11, Android SDK (minSdk 24, compileSdk / targetSdk 35), Gradle (Android Gradle Plugin 8.7.3), Git / GitHub.

**Giao diện:** XML layout, Material Components 1.12, AndroidX AppCompat, RecyclerView, Custom View (Canvas), Fragment + BottomNavigationView.

**Kiến trúc:** MVVM (Activity / Fragment → ViewModel → Engine), LiveData, `ExecutorService` + `Handler` để chạy AI ở luồng nền,
SharedPreferences để lưu ván dở và cài đặt.

**Thuật toán:** Negamax, alpha-beta pruning, sắp xếp nước (MVV-LVA, killer moves), bảng vị trí quân (PST),
make / unmake, bit packing, perft để kiểm chứng sinh nước đi.