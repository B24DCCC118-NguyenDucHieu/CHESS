# Chessena – App cờ vua Android (Java + XML)

App cờ vua Android phong cách chess.com: chơi với máy, hai người, trực tuyến, câu đố, học cờ.

## Chức năng

| Màn hình | Chức năng |
|---|---|
| Trang chủ | Lối tắt chơi online / đấu máy / 2 người / câu đố / học, hiển thị Elo, thống kê |
| Đấu với máy | 5 mức độ (độ sâu 1–5), chọn màu quân, đồng hồ, gợi ý nước, lật bàn, đầu hàng, phong cấp |
| Hai người chơi | Chơi chung một máy, có đồng hồ |
| Chơi trực tuyến | Ghép trận, hiện tên đối thủ, đồng hồ 10 phút/bên (server tính giờ), xin hoà, đầu hàng, đấu lại (đổi màu), mất mạng được vào lại ván trong 30 giây, rời trận bị xử thua, lưu kết quả + cập nhật Elo |
| Đăng nhập / Đăng ký | JWT lưu bằng SharedPreferences, kiểm tra dữ liệu nhập |
| Hồ sơ | Thông tin, Elo, thắng/hoà/thua, lịch sử đấu, đăng xuất |
| Xếp hạng | Bảng xếp hạng Elo, làm nổi bật người dùng |
| Câu đố | 8 câu đố chiến thuật, đối thủ tự đáp trả |
| Học cờ | Chọn quân để xem cách đi trên bàn cờ, luật chơi |
| Cài đặt | 4 theme bàn cờ, âm thanh, toạ độ, gợi ý nước đi |

## Cấu trúc code

```
app/src/main/java/com/nnk/chessena/
├── engine/              ← LOGIC CỜ
│   ├── ChessEngine.java getMoves, canCastle, movePiece, promote, toChessNotation
│   ├── ChessAI.java     evaluateBoard (giá trị quân + PST + độ cơ động), negamax alpha-beta
│   └── Square, Move, MoveResult, GameOver, Difficulty...
├── data/
│   ├── remote/          Retrofit: ApiService (Spring Boot :8080), DTO
│   ├── socket/          OnlineGameClient (Socket.IO :3001)
│   ├── local/           SessionStore (token, username), SettingsStore (SharedPreferences)
│   └── ChessRepository.java
├── ChessenaApp.java     Application: giữ SessionStore, SettingsStore, ChessRepository
├── MainActivity.java    BottomNavigationView + 5 Fragment (Trang chủ, Câu đố, Học, Xếp hạng, Hồ sơ)
└── ui/
    ├── components/      ChessBoardView (custom View vẽ bằng Canvas), PlayerBarView, MoveListAdapter, dialog, âm thanh
    ├── navigation/      BaseActivity (edge-to-edge), Navigator (mở các Activity bằng Intent)
    ├── screens/         home, play, online, auth, profile, ranking, puzzle, learn, settings
    └── theme/           AppColors, BoardColors

app/src/main/res/layout/ ← giao diện XML: activity_*.xml, fragment_*.xml, item_*.xml
```

Kiến trúc **MVVM**: Activity/Fragment (XML) → ViewModel (LiveData) → Repository/Engine.

## Chạy app

1. Mở thư mục này bằng **Android Studio** (bản Ladybug 2024.2 trở lên) → đợi Gradle sync
   (Gradle JDK chọn JDK 17: Settings → Build Tools → Gradle → Gradle JDK).
2. Chạy backend:
   - MySQL: tạo database trống một lần: `CREATE DATABASE chessdb;` (bảng do Hibernate tự tạo)
   - Spring Boot: `cd chess-backend && mvn spring-boot:run` (cổng 8080).
     Nếu chạy file jar thì phải build lại trước (`mvn -DskipTests package`), jar cũ trong `target/`
     thiếu API lịch sử đấu / xếp hạng nên mọi API trừ đăng nhập đều trả 403.
   - Socket server: `cd chess-online-server && npm install && node server.js` (cổng 3001).
     Đổi thời gian mỗi bên bằng biến môi trường `TIME_CONTROL_MS` (mặc định 600000 = 10 phút),
     thời gian chờ người mất mạng vào lại bằng `RECONNECT_GRACE_MS` (mặc định 30000 = 30 giây).
3. Địa chỉ server nằm trong `app/build.gradle.kts`:
   ```
   buildConfigField("String", "API_BASE_URL", "\"http://10.0.2.2:8080/\"")
   buildConfigField("String", "SOCKET_URL", "\"http://10.0.2.2:3001\"")
   ```
   - **Emulator**: giữ nguyên `10.0.2.2` (= localhost của máy tính).
   - **Điện thoại thật** (cùng Wi-Fi với máy tính): đổi thành IP LAN của máy tính, ví dụ `192.168.1.10`,
     và mở cổng 8080/3001 trên firewall. Khi demo cho thầy nên deploy server lên Render/Railway/VPS.
4. Chế độ **Đấu máy, 2 người, Câu đố, Học cờ** chạy offline, không cần server.

> Lưu ý: JWT_SECRET của socket server phải giống secret mà Spring Boot dùng để ký token,
> nếu không socket sẽ báo `Invalid token`.

## Ghi chú kỹ thuật (cần biết khi bảo vệ)

- Luật: **ăn được Vua là thắng** (chưa có chiếu hết, hết nước đi, bắt tốt qua đường).
  App có cảnh báo "Chiếu!" khi Vua bị đe doạ (chỉ là hiển thị, không đổi luật).
- `canCastle` kiểm tra việc Vua và Xe thật sự còn ở ô gốc (tránh lỗi nhập thành khi Xe đã bị ăn).
- Ký hiệu nước đi: `Nxe5`, `exd5`, `O-O`, `a8=Q`.
- Chỉ người cầm Trắng gửi `POST /api/match/result` để Elo không bị cập nhật 2 lần;
  riêng khi đối thủ rời trận thì người còn lại gửi.
- Giao thức socket server:
  - `bothPlayersJoined` gửi kèm tên 2 người chơi và đồng hồ; `move_broadcast` gửi kèm đồng hồ.
  - Event: `resign`, `offer_draw` → `draw_offered`, `respond_draw` → `draw_declined`,
    `offer_rematch` → `rematch_offered`, `respond_rematch` → `rematch_declined` / `rematch_unavailable`,
    `rejoin_game` → `resume_game` / `rejoin_failed`, `opponent_disconnected`, `opponent_reconnected`.
  - `game_over` / `match_result` có `reason`: `king` | `resign` | `timeout` | `abandon` | `draw`.
  - Chủ động rời trận hoặc hết giờ thì bị xử thua ngay. Mất mạng giữa ván thì server giữ chỗ 30 giây:
    app tự kết nối lại và vào lại ván (cả khi app bị tắt rồi mở lại), quá hạn mới bị xử thua.
  - Chặn đi quân của đối thủ, không ghép người mới vào phòng đã kết thúc.
- AI chạy trên luồng nền (`ExecutorService`) với bản sao engine để không làm đứng giao diện.

## Gợi ý chia module (nhóm 4 người)

| Thành viên | Module app | Việc tiếp theo nên làm |
|---|---|---|
| A | `engine/`, `ui/screens/play/`, `ChessBoardView` | Thêm chiếu hết / hết nước đi / bắt tốt qua đường, hoàn tác nước đi |
| B | `data/socket/`, `ui/screens/online/` | Thách đấu bạn bè theo tên, chọn thời gian ván, xem người khác đấu |
| C | `data/remote/`, `auth/`, `profile/`, `ranking/` | Sửa hồ sơ, ảnh đại diện, xem lại ván đấu (cần lưu PGN ở backend) |
| D | `puzzle/`, `learn/`, `settings/`, `home/` | Nạp thêm câu đố (Room DB), bạn bè + thách đấu, thông báo |

## Kiểm thử

- Unit test engine: `app/src/test/java/com/nnk/chessena/engine/ChessEngineTest.java`
  (chuột phải → Run, hoặc `gradlew test`).
